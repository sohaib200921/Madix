package com.madixnexus.desktop.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.TestContext
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.data.CardCounts
import com.madixnexus.desktop.data.Category
import com.madixnexus.desktop.data.Dashboard
import com.madixnexus.desktop.data.HeatRow
import com.madixnexus.desktop.data.Heatmap
import com.madixnexus.desktop.data.HourPoint
import com.madixnexus.desktop.data.Kpi
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.data.UserInfo
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.barsOf
import com.madixnexus.desktop.ui.screens.cards.CardsScreen
import com.madixnexus.desktop.ui.screens.cards.PackTiles
import com.madixnexus.desktop.ui.screens.home.HomeScreen
import com.madixnexus.desktop.ui.screens.home.dayOf
import com.madixnexus.desktop.ui.screens.home.weekOf
import com.madixnexus.desktop.ui.screens.network.PingContent
import com.madixnexus.desktop.ui.theme.Design
import com.madixnexus.desktop.ui.theme.Designs
import com.madixnexus.desktop.ui.theme.MadixTheme
import com.madixnexus.desktop.ui.theme.Pile
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.absoluteValue

/** الرئيسية على خادم وهمي، بأي تصميم */
abstract class HomeStage {

    @get:Rule val compose = WindowRule()

    protected val server = MockWebServer()
    protected val dashboard = CountDownLatch(1)
    protected val asked = java.util.concurrent.CopyOnWriteArrayList<String>()
    protected lateinit var app: AppContainer

    private fun json(body: String) = MockResponse.Builder().code(200).addHeader("Content-Type", "application/json").body(body).build()

    /** الإعلان يزيح ما تحته متى وصل: لا يصل إلا لمن يختبره */
    @Volatile protected var announced = false

    @Before
    fun start() {
        val day = (0..47).joinToString(",") { """{"time":"${it / 2}:00","cpu":10,"users":${40 + it % 9}}""" }
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath
                asked += path
                return when {
                    path.endsWith("/platform/status") -> json(if (announced) """{"ok":true,"announcement":{"text":"إعلان وصل قبل الأرقام","level":"info"}}""" else """{"ok":true}""")
                    path.endsWith("/dashboard/details") -> details?.let { json(it) } ?: MockResponse.Builder().code(500).body("{}").build()
                    path.endsWith("/categories") -> json("""{"ok":true,"items":[${packs.joinToString(",") { """{"id":${it.id},"name":"${it.name}","price":${it.price},"available":${it.available}}""" }}]}""")
                    path.endsWith("/cards") -> json("""{"ok":true,"page":1,"total":2,"items":[{"id":11,"username":"40701680","status":"new"},{"id":12,"username":"40701673","status":"sold"}],"counts":{"new":24,"sold":65,"active":14}}""")
                    path.endsWith("/reports/run") -> heat?.let { json("""{"ok":true,"report":{"heatmap":{"rows":[$it]}}}""") } ?: MockResponse.Builder().code(500).body("{}").build()
                    path.endsWith("/dashboard") -> {
                        val _ = dashboard.await(20, TimeUnit.SECONDS)
                        json(
                            """{"ok":true,"kpi":{"online":180,"online_hotspot":150,"online_ppp":30,"routers_total":3,"routers_online":2,"cards_available":87$kpis},
                                "routers":[$routers],"online24":[$online24]}""",
                        )
                    }
                    path.contains("/routers/") -> json("""{"ok":true,"router":{"id":1,"name":"برج"},"metrics":[$day]}""")
                    else -> MockResponse.Builder().code(404).body("""{"ok":false}""").build()
                }
            }
        }
        server.start()
        app = AppContainer(TestContext.app, PlainVault())
        runBlocking {
            app.session.signIn(server.url("/").toString().trimEnd('/'), "net", "t", UserInfo(id = 9, name = "مدير النظام", isOwner = true), NetworkInfo(name = "شبكة"), "owner")
            app.session.updateFeatures(3, setOf("billing"))
        }
    }

    @After
    fun stop() {
        dashboard.countDown()
        server.close()
    }

    protected val packs = listOf(Category(1, "ساعة", 1.0, available = 21), Category(2, "يوم", 3.0, available = 2), Category(3, "أسبوع", 15.0, available = 1), Category(4, "شهر", 50.0, available = 0))

    protected var design by mutableStateOf(Designs.Ruby)

    /** null: الخادم يفشل في تفاصيل الرئيسية */
    @Volatile protected var details: String? = """{"ok":true}"""
    protected var routers = """{"id":1,"name":"برج أ","status":"online","hotspot":40},{"id":2,"name":"برج ب","status":"online","hotspot":140},{"id":3,"name":"برج ج","status":"offline"}"""
    protected var online24 = ""
    protected var kpis = ""
    protected var heat: String? = null

    /** الخادم يرسل تفاصيل الرئيسية وفيها هذه الباقات */
    protected fun stocked(vararg packs: Pair<String, Int>) {
        details = """{"ok":true,"rx":438000000,"tx":65000000,"stock":[${packs.withIndex().joinToString(",") { (i, p) -> """{"id":${i + 1},"name":"${p.first}","available":${p.second},"low_stock":10}""" }}]}"""
        runBlocking { app.session.updateFeatures(3, setOf("billing", "dash_details")) }
    }

    protected fun show(first: Design) {
        design = first
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController()) {
                MadixTheme(ThemeMode.Light, design = design) { HomeScreen() }
            }
        }
    }

    protected fun await(text: String) = compose.waitUntil(15_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    protected fun top(text: String) = compose.onAllNodesWithText(text)[0].getBoundsInRoot().top

    protected fun day(points: Int) = (0 until points).joinToString(",") { """{"hour":"$it","value":${100 + it}}""" }

    protected fun live() {
        details = """{"ok":true,"rx":438000000,"tx":65000000,"live":[{"ago":2,"online":170,"rx":1,"tx":1},{"ago":1,"online":175,"rx":2,"tx":1},{"ago":0,"online":180,"rx":3,"tx":1}]}"""
        runBlocking { app.session.updateFeatures(3, setOf("billing", "dash_details")) }
        online24 = day(24)
        dashboard.countDown()
    }
}

/** الرئيسية والباقات في تصاميم المكتبة: ترتيبها، وما يحدث حين تصل البيانات متأخرة، واختيار باقة */
@Window(400, 860)
class HomeDesignTest : HomeStage() {

    /** الإعلان يصل قبل الأرقام، على شاشة عريضة بلا سطر بحث: الصفحة تبقى من أولها */
    @Test
    @Window(800, 1000)
    fun lateNumbersDoNotScrollTheHeaderAway() = late(Designs.Ruby)

    @Test
    @Window(800, 1000)
    fun lateNumbersDoNotScrollTheSheetAway() = late(Designs.Violet)

    private fun late(d: Design) {
        announced = true
        show(d)
        await("إعلان وصل قبل الأرقام")
        dashboard.countDown()
        await("المتصلون الآن")
        compose.waitForIdle()
        assertTrue("${top("المتصلون الآن")}", top("المتصلون الآن") in 60.dp..140.dp)
        // الإعلان بعد أرقام الرأس، والمتوقف بعده
        assertTrue(top("الكروت") < top("إعلان وصل قبل الأرقام"))
        assertTrue(top("إعلان وصل قبل الأرقام") < top("أجهزة MikroTik"))
    }

    /** تصميم يبدأ برأس ملوّن يضيف أقساماً فوق الأعمدة: من كان في أول الصفحة يبقى فيه، قبل البيانات وبعدها، بإعلان وبلا إعلان */
    @Test
    @Window(1150, 800)
    fun anotherDesignKeepsThePageAtItsTop() = switches(banner = false, before = false)

    @Test
    @Window(1150, 800)
    fun anotherDesignKeepsThePageWithItsNoticeAtItsTop() = switches(banner = true, before = false)

    @Test
    @Window(1150, 800)
    fun anotherDesignBeforeTheNumbersKeepsThePageAtItsTop() = switches(banner = false, before = true)

    @Test
    @Window(1150, 800)
    fun anotherDesignBeforeTheNumbersKeepsTheNoticeAtItsTop() = switches(banner = true, before = true)

    private fun switches(banner: Boolean, before: Boolean) {
        announced = banner
        show(Designs.Ice)
        if (banner) await("إعلان وصل قبل الأرقام")
        if (before) {
            design = Designs.Ruby
            compose.waitForIdle()
        }
        dashboard.countDown()
        await("المتصلون الآن")
        (if (before) listOf(Designs.Ruby) else listOf(Designs.Ice, Designs.Ruby, Designs.Ice, Designs.Violet, Designs.Teal, Designs.Fuchsia, Designs.Ivory)).forEach { d ->
            design = d
            compose.waitForIdle()
            val at = top("المتصلون الآن")
            assertTrue("${d.key} $at", at in 60.dp..(if (banner) 230.dp else 140.dp))
        }
    }

    /** الأجهزة: الأكثر متصلين أولاً، والمتوقف آخرها، ولا يُطلب يوم جهاز متوقف */
    @Test
    fun devicesAreOrderedAndLoadTheirDay() {
        dashboard.countDown()
        show(Designs.Ruby)
        await("المتصلون الآن")
        await("برج ب")
        compose.waitForIdle()
        val b = compose.onNodeWithText("برج ب", useUnmergedTree = true).getBoundsInRoot()
        val a = compose.onNodeWithText("برج أ", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("الأكثر أولاً من اليمين", b.left > a.right)
        compose.waitUntil(10_000) { asked.any { it.endsWith("/routers/2") } && asked.any { it.endsWith("/routers/1") } }
        assertFalse(asked.any { it.endsWith("/routers/3") })
    }

    /** نافذة بطاقة لم تصل تفاصيلها: الخطأ وزر الإعادة لا انتظار بلا نهاية، والإعادة تجلبها */
    @Test
    @Window(400, 2400)
    fun aCardWindowOffersARetryWhenItsDetailsFail() {
        stocked("شهر" to 22)
        val late = details
        details = null
        dashboard.countDown()
        show(Designs.Ice)
        await("المتصلون الآن")
        await("أجهزة تعمل")
        compose.onNode(hasText("أجهزة تعمل") and hasClickAction()).performClick()
        await("إعادة المحاولة")
        details = late
        compose.onNodeWithText("إعادة المحاولة").performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("إعادة المحاولة").fetchSemanticsNodes().isEmpty() }
        // النافذة نفسها امتلأت، لا أُغلقت
        assertTrue(compose.onAllNodes(isRoot()).fetchSemanticsNodes().size > 1)
    }

    /** ساعة الهاتف بيضاء فوق الرأس الملوّن وحده، وتعود مع تصميم بلا رأس */
    @Test
    fun phoneClockFollowsTheHeader() {
        show(Designs.Ruby)
        compose.waitForIdle()
        assertTrue(app.looks.deepTop)
        design = Designs.Teal
        compose.waitForIdle()
        assertFalse(app.looks.deepTop)
    }

    /** المفتاح يبيّن وضع الصفحة لا لون رأسها الداكن دائماً، ويبدّله من أول ضغطة */
    @Test
    fun modeSwitchFollowsThePage() {
        runBlocking { app.session.setTheme(ThemeMode.Light) }
        show(Designs.Ruby)
        for (d in Designs.all) {
            design = d
            compose.waitForIdle()
            compose.onNodeWithContentDescription("الوضع الفاتح").assertIsSelected()
            compose.onNodeWithContentDescription("الوضع الداكن").assertIsNotSelected()
        }
        compose.onNodeWithContentDescription("الوضع الداكن").performClick()
        // ينفّذه الانتقال بين الشكلين، وهو فوق التطبيق كله
        compose.waitForIdle()
        runBlocking { app.looks.changes.tryReceive().getOrThrow().apply() }
        assertEquals(ThemeMode.Dark, app.session.current.theme)
    }

    /** الرزمة: الأمامية وحدها تُقرأ، والسحب يأتي بالتالية، والضغط يختارها، وما اختير من التصفية يأتي إلى الأمام */
    @Test
    fun theDeckTurnsAndPicks() = turns(Designs.Violet)

    /** المروحة تُقلَّب كالرزمة، على الهاتف وعلى شاشة عريضة لا تملؤها */
    @Test
    fun theFanTurnsAndPicks() = turns(Designs.Coral)

    @Test
    @Window(1000, 700)
    fun theFanTurnsOnAWideScreen() = turns(Designs.Coral)

    private fun turns(d: Design) {
        var picked by mutableStateOf<Long?>(null)
        compose.setContent {
            MadixTheme(ThemeMode.Light, design = d) { Column { PackTiles(packs, d.board!!.packs(false), d.board.pile, picked, "₪") { picked = it } } }
        }
        fun front() = compose.onNode(hasText("باقة") and hasClickAction())
        front().assert(hasText("شهر"))
        front().performTouchInput { swipeRight() }
        compose.waitForIdle()
        front().assert(hasText("أسبوع"))
        assertNull(picked)
        front().performClick()
        compose.waitForIdle()
        assertEquals(3L, picked)
        front().performTouchInput { swipeRight() }
        compose.waitForIdle()
        assertEquals(2L, picked)
        picked = 4L
        compose.waitForIdle()
        front().assert(hasText("شهر"))
        front().performClick()
        compose.waitForIdle()
        assertNull(picked)
        // تدور من أولها إلى آخرها
        front().performTouchInput { swipeLeft() }
        compose.waitForIdle()
        front().assert(hasText("ساعة"))
    }

    /** بطاقة يظهر أعلاها تأتي إلى الأمام حين تُختار، والضغط عليها ثانية يعيد الكل */
    @Test
    fun aPackComesForwardWhenPicked() {
        var picked by mutableStateOf<Long?>(null)
        compose.setContent {
            MadixTheme(ThemeMode.Light, design = Designs.Ruby) { Column { PackTiles(packs, Designs.Ruby.board!!.packs(false), Pile.Wallet, picked, "₪") { picked = it } } }
        }
        // من الأغلى إلى الأرخص، والأمامية وحدها بعدد كروتها
        assertTrue(top("شهر") < top("أسبوع"))
        assertTrue(top("يوم") < top("ساعة"))
        compose.onNodeWithText("كرتاً متاحاً", useUnmergedTree = true).assertExists()
        fun tap(name: String) {
            compose.onNode(hasText(name) and hasClickAction()).performTouchInput { click(Offset(centerX, 20f)) }
            compose.waitForIdle()
        }
        tap("أسبوع")
        assertEquals(3L, picked)
        compose.onNodeWithText("كرت متاح", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("كرتاً متاحاً", useUnmergedTree = true).assertDoesNotExist()
        assertTrue(top("أسبوع") > top("ساعة"))
        tap("شهر")
        assertEquals(4L, picked)
        compose.onNodeWithText("كروت متاحة", useUnmergedTree = true).assertExists()
        tap("شهر")
        assertNull(picked)
        assertTrue(top("ساعة") > top("شهر"))
    }

    /** الأشرطة: من الأغلى إلى الأرخص بعدد كروت كل واحد، والضغط يختاره والضغط ثانية يعيد الكل */
    @Test
    fun stripsListEveryPackAndPickOne() {
        var picked by mutableStateOf<Long?>(null)
        compose.setContent {
            MadixTheme(ThemeMode.Light, design = Designs.Ivory) { Column { PackTiles(packs, Designs.Ivory.board!!.packs(false), Pile.Strips, picked, "₪") { picked = it } } }
        }
        assertTrue(top("شهر") < top("أسبوع") && top("أسبوع") < top("يوم") && top("يوم") < top("ساعة"))
        for (count in listOf("0 كروت متاحة", "1 كرت متاح", "2 كرتان متاحان", "21 كرتاً متاحاً")) compose.onNodeWithText(count, useUnmergedTree = true).assertExists()
        val before = top("ساعة")
        compose.onNode(hasText("أسبوع") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(3L, picked)
        assertEquals("الاختيار لا يحرّك ما تحته", before, top("ساعة"))
        compose.onNode(hasText("أسبوع") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertNull(picked)
    }

    /** المرجاني: كبسولتان تحت العدد، ثم الإجراءات، ثم مربعان متجاوران بما يُعرض من أرقام، ثم المتوقف والأجهزة */
    @Test
    fun pillsActionsThenTwoTiles() {
        dashboard.countDown()
        show(Designs.Coral)
        await("المتصلون الآن")
        await("برج ب")
        compose.waitForIdle()
        fun bounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("هوتسبوت أولاً من اليمين", bounds("هوتسبوت").left > bounds("PPPoE").right)
        assertTrue(top("المتصلون الآن") < bounds("150").top && bounds("150").top < top("توليد"))
        // بلا صلاحية المبيعات والسرعة: الكروت والأجهزة مكانهما
        val cards = bounds("كروت متاحة")
        val devices = bounds("أجهزة تعمل")
        assertEquals("في صف واحد", cards.top, devices.top)
        assertTrue(cards.left > devices.right && top("توليد") < cards.top && cards.top < top("أجهزة MikroTik"))
    }

    /** اللافندر: الأرقام على الزجاج، والكروت المتاحة مربع طويل بعمود لكل باقة وبجانبه السرعة والأجهزة، ثم المتوقف والأجهزة */
    @Test
    fun cardsStandAsColumnsPerPack() {
        stocked("ساعة" to 21, "يوم" to 22, "أسبوع" to 4, "شهر" to 0, "سنة" to 5)
        dashboard.countDown()
        show(Designs.Lavender)
        await("المتصلون الآن")
        await("أسبوع")
        compose.waitForIdle()
        fun bounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()
        val cards = bounds("كروت متاحة")
        val speed = bounds("السرعة")
        val devices = bounds("أجهزة تعمل")
        assertTrue("الطويل من اليمين", cards.left > speed.right && cards.left > devices.right)
        assertTrue("${cards.top} ${speed.top} ${devices.top}", (cards.top - speed.top).value.absoluteValue < 1f && speed.top < devices.top)
        assertTrue("الأسماء في صف واحد ومن اليمين", bounds("ساعة").left > bounds("يوم").right && bounds("ساعة").top == bounds("شهر").top)
        assertTrue("الأعداد في صف واحد فوق أعمدتها", bounds("21").top == bounds("22").top && bounds("21").bottom < bounds("ساعة").top)
        compose.onAllNodesWithText("سنة").assertCountEquals(0)
        assertTrue(top("المتصلون الآن") < cards.top && cards.top < top("أجهزة MikroTik"))
    }

    /** اللافندر على خادم أقدم لا يرسل الباقات: مربعات الأرقام بلا أعمدة ولا فراغ */
    @Test
    fun cardsWithoutPacksStayTiles() {
        dashboard.countDown()
        show(Designs.Lavender)
        await("المتصلون الآن")
        await("برج ب")
        compose.waitForIdle()
        compose.onNodeWithText("كروت متاحة", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("أجهزة تعمل", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("السرعة").assertCountEquals(0)
    }

    /** النعناعي: حصة كل جهاز من الأكثر متصلين وبعد الخامس معاً، والرسم في بطاقة وحده تحت الإجراءات */
    @Test
    @Window(420, 1600)
    fun devicesShareTheOnline() {
        routers = listOf("أ" to 3, "ب" to 90, "ج" to 25, "د" to 0, "هـ" to 47, "و" to 11, "ز" to 6, "ح" to 5).withIndex()
            .joinToString(",") { (i, r) -> """{"id":${i + 1},"name":"${r.first}","status":"${if (r.second > 0) "online" else "offline"}","hotspot":${r.second - r.second / 3},"ppp":${r.second / 3}}""" }
        online24 = day(24)
        dashboard.countDown()
        show(Designs.Mint)
        await("المتصلون الآن")
        await("أجهزة أخرى")
        compose.waitForIdle()
        fun at(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true)[0].getBoundsInRoot()
        assertTrue("الأكثر من اليمين، والثالث تحته", at("ب").left > at("هـ").right && at("ج").top > at("ب").bottom)
        assertTrue("الباقون معاً في الآخر", at("أجهزة أخرى").top > at("ج").bottom && at("8").top < at("أجهزة أخرى").bottom)
        for (count in listOf("90", "47", "25", "11", "6", "8")) compose.onAllNodesWithText(count, useUnmergedTree = true)[0].assertExists()
        assertTrue("الرسم وحده تحت الحصص", at("المتصلون").top > at("أجهزة أخرى").bottom)
        assertTrue(at("المتصلون").top < at("أجهزة MikroTik").top)
    }

    /** النعناعي بلا أجهزة عليها متصلون: الرسم في البطاقة الكبيرة نفسها، بلا بطاقة ثانية */
    @Test
    @Window(420, 1600)
    fun withoutDevicesTheChartStaysInTheHero() {
        routers = """{"id":3,"name":"برج ج","status":"offline"}"""
        online24 = day(24)
        dashboard.countDown()
        show(Designs.Mint)
        await("المتصلون الآن")
        await("برج ج")
        compose.waitForIdle()
        compose.onAllNodesWithText("المتصلون").assertCountEquals(0)
        assertTrue(compose.onNode(hasText("المتصلون الآن") and hasClickAction()).getBoundsInRoot().let { it.bottom - it.top }.value > 300f)
    }

    /** خيار السرعة: البطاقة كلها لها، العدد الكبير والتنزيل والرفع ونافذتها. والعودة إلى اليوم تعيد المتصلين */
    @Test
    @Window(360, 1600)
    fun theSpeedTabTurnsTheWholeCard() {
        live()
        show(Designs.Opal)
        for (d in Designs.all.filter { it.board?.tabs == true }) {
            design = d
            await("آخر ساعة")
            compose.waitForIdle()
            fun has(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            assertTrue(d.key, has("المتصلون الآن") && has("180") && !has("السرعة الآن"))
            val tall = compose.onNode(hasText("المتصلون الآن") and hasClickAction()).getBoundsInRoot().let { it.bottom - it.top }
            // والرقم في الشريط أو المربعات اسمه «السرعة» أيضاً، وهو تحت خيارات الرسم
            compose.onAllNodesWithText("السرعة", useUnmergedTree = true)[0].performClick()
            compose.waitForIdle()
            assertTrue(d.key, has("السرعة الآن") && has("503") && has("438\u00A0ميغابت") && has("65\u00A0ميغابت") && !has("المتصلون الآن"))
            assertEquals(d.key, tall.value, compose.onNode(hasText("السرعة الآن") and hasClickAction()).getBoundsInRoot().let { it.bottom - it.top }.value, 1f)
            compose.onAllNodesWithText("24 ساعة", useUnmergedTree = true)[0].performClick()
            compose.waitForIdle()
            assertTrue(d.key, has("المتصلون الآن") && !has("السرعة الآن"))
        }
    }

    /** الكريستالي: يوم وساعة والسرعة خيارات ظاهرة فوق الرسم، والضغط يبدّله بلا أن يفتح صفحة المتصلين */
    @Test
    @Window(420, 1600)
    fun chartsStandAsTabs() {
        live()
        show(Designs.Crystal)
        await("آخر ساعة")
        compose.waitForIdle()
        fun at(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true)[0].getBoundsInRoot()
        assertTrue("في صف واحد ومن اليمين", at("24 ساعة").left > at("آخر ساعة").right && at("24 ساعة").top == at("السرعة").top)
        assertTrue("تحت العدد وتوزيعه", at("24 ساعة").top > at("هوتسبوت").bottom && at("هوتسبوت").top > at("المتصلون الآن").bottom)
        compose.onAllNodesWithContentDescription("تبديل الرسم").assertCountEquals(0)
        compose.onAllNodesWithText("آخر ساعة", useUnmergedTree = true)[0].performClick()
        compose.waitForIdle()
        assertTrue("ما زالت في الرئيسية", at("المتصلون الآن").top < at("آخر ساعة").top)
    }

    /** الكريستالي: الأغلى كبيرة، وتحتها ثلاث صغيرة في صف، والضغط يختار بلا أن يتغيّر مكان شيء والضغط ثانية يعيد الكل */
    @Test
    fun firstPackIsLargeAndTheRestSmall() {
        var picked by mutableStateOf<Long?>(null)
        compose.setContent {
            MadixTheme(ThemeMode.Light, design = Designs.Crystal) { Column { PackTiles(packs, Designs.Crystal.board!!.packs(false), Pile.First, picked, "₪") { picked = it } } }
        }
        fun at(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true)[0].getBoundsInRoot()
        assertTrue(at("أسبوع").top > at("شهر").bottom && at("أسبوع").top == at("يوم").top && at("يوم").top == at("ساعة").top)
        assertTrue(at("أسبوع").left > at("يوم").right && at("يوم").left > at("ساعة").right)
        val before = at("ساعة")
        compose.onNode(hasText("ساعة") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(packs.first { it.name == "ساعة" }.id, picked)
        assertTrue((at("ساعة").top - before.top).value.absoluteValue < 6f)
        compose.onNode(hasText("شهر") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(packs.first { it.name == "شهر" }.id, picked)
        compose.onNode(hasText("شهر") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(null, picked)
    }

    /** الجليدي العادي: الأرقام أربعة مربعات متساوية بعد المتوقف */
    @Test
    @Window(420, 1600)
    fun numbersAreFourEqualTiles() {
        stocked("ساعة" to 21, "يوم" to 22)
        dashboard.countDown()
        show(Designs.Frost)
        await("المتصلون الآن")
        await("السرعة")
        compose.waitForIdle()
        fun tile(text: String) = compose.onNode(hasText(text) and hasClickAction()).getBoundsInRoot()
        val (speed, cards, devices) = listOf("السرعة", "كروت متاحة", "أجهزة تعمل").map(::tile)
        assertTrue(speed.top == cards.top && speed.left > cards.right && devices.top > cards.bottom)
        assertTrue((speed.right - speed.left - (cards.right - cards.left)).value.absoluteValue <= 1f)
        assertTrue(speed.top > top("جهاز برج ج متوقف") && devices.bottom < top("أجهزة MikroTik"))
    }

    /** الصف: الأمامية في الوسط، والسحب يأتي بالتالية ونقطتها، وباقتان لا تتكرران */
    @Test
    fun slidingTheRowBringsTheNext() {
        compose.setContent {
            MadixTheme(ThemeMode.Light, design = Designs.Frost) { Column { PackTiles(packs, Designs.Frost.board!!.packs(false), Pile.Slide, null, "₪") {} } }
        }
        compose.onNode(hasText("شهر") and hasClickAction()).assertExists()
        val mid = compose.onNode(hasText("شهر") and hasClickAction()).getBoundsInRoot().let { (it.left + it.right) / 2 }
        compose.onNode(hasText("شهر") and hasClickAction()).performTouchInput { swipeRight() }
        compose.waitForIdle()
        val next = compose.onNode(hasText("أسبوع") and hasClickAction()).getBoundsInRoot().let { (it.left + it.right) / 2 }
        assertTrue("$mid $next", (mid - next).value.absoluteValue < 1f)
    }

    /** الحلقات: الباقات كلها في صف واحد من الأغلى إلى الأرخص، والضغط يختار بلا أن يتحرك شيء والضغط ثانية يعيد الكل */
    @Test
    fun ringsShareOneCardAndPickOne() {
        var picked by mutableStateOf<Long?>(null)
        compose.setContent {
            MadixTheme(ThemeMode.Light, design = Designs.Lavender) { Column { PackTiles(packs, Designs.Lavender.board!!.packs(false), Pile.Rings, picked, "₪") { picked = it } } }
        }
        fun left(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot().left
        assertTrue(top("ساعة") == top("شهر"))
        assertTrue(listOf("شهر", "أسبوع", "يوم", "ساعة").map(::left).zipWithNext().all { (a, b) -> a > b })
        for (count in listOf("0 كروت متاحة", "1 كرت متاح", "2 كرتان متاحان", "21 كرتاً متاحاً")) compose.onNodeWithContentDescription(count, useUnmergedTree = true).assertExists()
        val before = left("ساعة")
        compose.onNode(hasText("أسبوع") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(3L, picked)
        assertEquals("الاختيار لا يحرّك ما حوله", before, left("ساعة"))
        compose.onNode(hasText("أسبوع") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertNull(picked)
    }

    /** أعمدة الرسم: قراءات اليوم كما هي، والأكثر منها متوسطات، وآخرها دائماً القراءة الأخيرة وحدها */
    @Test
    fun barsKeepTheLastReading() {
        assertTrue(barsOf(listOf(5.0), listOf("1:00")).isEmpty())
        val day = barsOf(List(24) { it.toDouble() }, List(24) { "$it:00" })
        assertEquals(List(24) { it.toDouble() }, day.map { it.value })
        assertEquals("0:00", day.first().label)
        // يوم يبدأ في منتصف ساعة: 25 قراءة، وكل واحدة بعمودها
        assertEquals(25, barsOf(List(25) { it.toDouble() }, List(25) { "$it:00" }).size)
        for (n in 2..150) {
            val bars = barsOf(List(n) { it.toDouble() }, List(n) { "$it" })
            assertTrue("$n قراءة: ${bars.size} عموداً", bars.size in 2..25)
            assertEquals(n - 1.0, bars.last().value, 0.0)
            assertEquals("0", bars.first().label)
            assertTrue(bars.zipWithNext().all { (a, b) -> a.value < b.value })
        }
    }

    /** العمود الأخير اسمه «الآن»: عدد المتصلين نفسه، لا متوسط ساعته. والخط كما وصل */
    @Test
    fun theLastBarIsTheLiveCount() {
        val d = Dashboard(kpi = Kpi(online = 40), online24 = listOf(HourPoint("5", 90.0), HourPoint("6", 43.0)))
        assertEquals(listOf(90.0, 40.0), dayOf(d, bars = true))
        assertEquals(listOf(90.0, 43.0), dayOf(d, bars = false))
        assertTrue(dayOf(Dashboard(), bars = true).isEmpty())
    }

    /** الأنابيب: يوم كامل في ثلاثة عشر، وآخرها القراءة الأخيرة وحدها */
    @Test
    fun capsulesPairTheHours() {
        for (n in 24..25) {
            val bars = barsOf(List(n) { it.toDouble() }, List(n) { "$it" }, 13)
            assertEquals(13, bars.size)
            assertEquals(n - 1.0, bars.last().value, 0.0)
        }
    }

    /** الخوخي: العدد داخل الحلقة، وتحتها كل جهاز بعدده، والرسم في بطاقة وحده بعد الأرقام */
    @Test
    @Window(420, 1600)
    fun theRingHoldsTheNumber() {
        online24 = day(24)
        dashboard.countDown()
        show(Designs.Peach)
        await("المتصلون الآن")
        await("المتصلون")
        compose.waitForIdle()
        fun at(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true)[0].getBoundsInRoot()
        fun mid(text: String) = at(text).let { (it.left + it.right).value / 2 }
        assertEquals("في الوسط", 210f, mid("المتصلون الآن"), 2f)
        assertTrue(at("المتصلون الآن").bottom < at("PPPoE").top && at("PPPoE").bottom < at("برج ب").top)
        assertTrue("الأكثر من اليمين", at("برج ب").left > at("برج أ").right)
        assertTrue(top("مشترك") < top("جهاز برج ج متوقف") && top("جهاز برج ج متوقف") < top("المتصلون") && top("المتصلون") < top("أجهزة MikroTik"))
    }

    /** الخوخي بلا متصلين على أي جهاز: لا حلقة فارغة، والرسم مكانها */
    @Test
    @Window(420, 1600)
    fun withoutDevicesTheRingGivesWay() {
        routers = """{"id":3,"name":"برج ج","status":"offline"}"""
        online24 = day(24)
        dashboard.countDown()
        show(Designs.Peach)
        await("المتصلون الآن")
        await("برج ج")
        compose.waitForIdle()
        compose.onAllNodesWithText("المتصلون").assertCountEquals(0)
    }

    private fun week() = (0..6).joinToString(",") { d -> """{"label":"$d","values":[${(0..23).joinToString(",") { h -> if (h % 5 == 4) "null" else "${100 * d + h}" }}]}""" }

    /** العسلي: ستة أيام ثم اليوم، ورسم اليوم في بطاقة وحده */
    @Test
    @Window(420, 1600)
    fun theWeekEndsToday() {
        online24 = day(24)
        heat = week()
        dashboard.countDown()
        show(Designs.Honey)
        await("المتصلون الآن")
        await("اليوم")
        compose.waitForIdle()
        val days = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
        assertEquals("ستة بأسمائها، واليوم مرة", 6, days.sumOf { compose.onAllNodesWithText(it, useUnmergedTree = true).fetchSemanticsNodes().size })
        val today = compose.onNodeWithText("اليوم", useUnmergedTree = true).getBoundsInRoot()
        assertTrue(days.flatMap { n -> compose.onAllNodesWithText(n, useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot.top } }.all { it < with(compose.density) { today.top.toPx() } })
        assertTrue("الرسم بعد الأرقام", top("المتصلون") > top("مشترك"))
    }

    /** العسلي لمن لا يرى التقارير، أو على خادم لم يرسلها: رسم اليوم في البطاقة نفسها، ولا يتكرر تحتها */
    @Test
    @Window(420, 1600)
    fun withoutTheWeekTheDayStays() {
        online24 = day(24)
        dashboard.countDown()
        show(Designs.Honey)
        await("المتصلون الآن")
        compose.waitUntil(10_000) { asked.any { it.endsWith("/reports/run") } && compose.onAllNodesWithText("اليوم", useUnmergedTree = true).fetchSemanticsNodes().isEmpty() }
        compose.waitForIdle()
        compose.onAllNodesWithText("المتصلون").assertCountEquals(0)
        assertTrue(compose.onNode(hasText("المتصلون الآن") and hasClickAction()).getBoundsInRoot().let { it.bottom - it.top }.value > 300f)
    }

    @Test
    @Window(420, 1600)
    fun theWeekIsNotAskedWithoutPermission() {
        runBlocking { app.session.signIn(server.url("/").toString().trimEnd('/'), "net", "t", UserInfo(id = 9, name = "مدير النظام", permissions = listOf("routers.view", "sessions.view")), NetworkInfo(name = "شبكة"), "owner") }
        online24 = day(24)
        dashboard.countDown()
        show(Designs.Honey)
        await("المتصلون الآن")
        compose.waitForIdle()
        assertFalse(asked.any { it.endsWith("/reports/run") })
        compose.onAllNodesWithText("اليوم", useUnmergedTree = true).assertCountEquals(0)
    }

    /** خريطة الأسبوع: تبدأ من غد الأسبوع الماضي وتنتهي باليوم، وما لم يأتِ من اليوم فارغ، وما لم يُقرأ لا يُحسب صفراً */
    @Test
    fun weekStartsAfterTodayLastWeek() {
        val map = Heatmap(rows = List(7) { d -> HeatRow("$d", List(24) { h -> if (d == 2 && h < 2) null else (100 * d + h).toDouble() }) })
        val week = weekOf(map, weekday = 3, hour = 9)!!
        assertEquals(listOf("الخميس", "الجمعة", "السبت", "الأحد", "الاثنين", "الثلاثاء", "اليوم"), week.names)
        assertEquals(400.5, week.cells[0][0]!!, 0.0)
        assertEquals(300.5, week.cells[6][0]!!, 0.0)
        assertEquals("الساعة 9 داخل مربعها", 308.5, week.cells[6][4]!!, 0.0)
        assertTrue(week.cells[6].drop(5).all { it == null })
        assertNull(week.cells[5][0])
        assertEquals(0f, week.heat(0.5), 0f)
        assertEquals(1f, week.heat(622.5), 0f)
        assertNull(weekOf(null, 3, 9))
        assertNull(weekOf(Heatmap(rows = List(7) { HeatRow("", List(24) { null }) }), 3, 9))
        assertNull(weekOf(Heatmap(rows = List(6) { HeatRow("", List(24) { 1.0 }) }), 3, 9))
    }

    /** الوردي السماوي: العدد وتحته هوتسبوت وPPPoE وبجانبهما الحلقة، ثم الأجهزة ببطاقاتها الملوّنة، والرسم وحده في الآخر */
    @Test
    @Window(420, 1600)
    fun theSplitStandsBesideTheNumber() {
        online24 = day(24)
        dashboard.countDown()
        show(Designs.Candy)
        await("المتصلون الآن")
        await("المتصلون")
        compose.waitForIdle()
        fun at(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true)[0].getBoundsInRoot()
        assertTrue(at("المتصلون الآن").bottom < at("هوتسبوت").top && at("هوتسبوت").bottom < at("PPPoE").top)
        assertTrue("مكان الحلقة على اليسار", at("هوتسبوت").left.value > 180f)
        assertTrue(top("أجهزة MikroTik") < top("جهاز برج ج متوقف") && top("جهاز برج ج متوقف") < top("مشترك") && top("مشترك") < top("المتصلون"))
        assertTrue(at("برج ب").left > at("برج أ").right)
    }

    /** الفوشيا: الباقات على الصفحة الملوّنة بساعة هاتف بيضاء، والأرقام والكروت على الورقة تحتها. وقائمة دفعة وحدها كبقية الصفحات */
    @Test
    @Window(420, 1600)
    fun cardsStandOnTheColouredPage() {
        val card = Fmt.ltr("40701680")
        var root by mutableStateOf(true)
        design = Designs.Fuchsia
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController()) {
                MadixTheme(ThemeMode.Light, design = design) { CardsScreen(batch = if (root) null else 5, root = root) }
            }
        }
        await(card)
        compose.waitUntil(10_000) { compose.onAllNodesWithText("شهر", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        assertTrue(app.looks.deepTop)
        fun at(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true)[0].getBoundsInRoot()
        assertTrue(at("شهر").bottom < at("متاحة").top && at("متاحة").bottom < at(card).top)
        // أيقونات الرأس كلها بلونه الأبيض، لا بلون كتابة الصفحة الغامق
        listOf("بحث", "تصفية", "المزيد").forEach { label ->
            val shot = compose.onAllNodesWithContentDescription(label)[0].captureToImage().toPixelMap()
            val middle = (shot.width / 4 until shot.width * 3 / 4).flatMap { x -> (shot.height / 4 until shot.height * 3 / 4).map { y -> shot[x, y].luminance() } }
            assertTrue("$label: ${middle.min()}", middle.min() > 0.06f && middle.max() > 0.9f)
        }
        design = Designs.Coral
        compose.waitForIdle()
        assertFalse("تصميم بلا رأس في الكروت", app.looks.deepTop)
        design = Designs.Fuchsia
        root = false
        await(card)
        compose.waitForIdle()
        assertFalse(app.looks.deepTop)
    }

    /** الخيار المختار يُكتب بحبر التصميم: غامقاً على العسلي والأوبال الداكن الفاتحين، لا أبيض ثابتاً */
    @Test
    fun theChosenPingCountIsReadable() {
        design = Designs.Honey
        var mode by mutableStateOf(ThemeMode.Light)
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController()) {
                MadixTheme(mode, design = design) { Column { PingContent(1) } }
            }
        }
        listOf(Designs.Honey to ThemeMode.Light, Designs.Honey to ThemeMode.Dark, Designs.Opal to ThemeMode.Dark).forEach { (d, m) ->
            design = d
            mode = m
            compose.waitForIdle()
            val shot = compose.onNodeWithText("4 مرات", useUnmergedTree = true).captureToImage().toPixelMap()
            val tones = (0 until shot.width).flatMap { x -> (0 until shot.height).map { y -> shot[x, y].luminance() } }
            assertTrue("${d.key} $m: ${tones.min()} ${tones.max()}", tones.min() < 0.12f && tones.max() > 0.3f)
        }
    }

    /** الأعمدة: كل باقة بعدد كروتها فوق اسمها، والضغط يختار بلا أن يتحرك شيء والضغط ثانية يعيد الكل */
    @Test
    fun tubesStandInOneRowAndPickOne() {
        var picked by mutableStateOf<Long?>(null)
        compose.setContent {
            MadixTheme(ThemeMode.Light, design = Designs.Peach) { Column { PackTiles(packs, Designs.Peach.board!!.packs(false), Pile.Levels, picked, "₪") { picked = it } } }
        }
        fun at(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()
        assertTrue(listOf("شهر", "أسبوع", "يوم", "ساعة").map { at(it).left }.zipWithNext().all { (a, b) -> a > b })
        assertTrue(at("21").bottom < at("ساعة").top && at("0").bottom < at("شهر").top && at("ساعة").top == at("شهر").top)
        val before = at("ساعة")
        compose.onNode(hasText("أسبوع") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(3L, picked)
        assertEquals(before, at("ساعة"))
        compose.onNode(hasText("أسبوع") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertNull(picked)
    }

    /** الصفوف: العدد كله فوقها، وباختيار باقة يصير عددها هي، والضغط ثانية يعيده */
    @Test
    fun barsShowTheTotalThenThePicked() {
        var picked by mutableStateOf<Long?>(null)
        compose.setContent {
            MadixTheme(ThemeMode.Light, design = Designs.Honey) {
                Column { PackTiles(packs, Designs.Honey.board!!.packs(false), Pile.Bars, picked, "₪", CardCounts(new = 26, sold = 30, active = 12, expired = 170, available = 24)) { picked = it } }
            }
        }
        compose.onNodeWithText("24", useUnmergedTree = true).assertExists()
        // المتاح والنشط والمباع: مجموع الأرقام التي تحته، بلا المنتهي ولا المعطّل
        compose.onNodeWithText("من 66 كرتاً", useUnmergedTree = true).assertExists()
        assertTrue(top("شهر") < top("أسبوع") && top("أسبوع") < top("يوم") && top("يوم") < top("ساعة"))
        val before = top("ساعة")
        compose.onNode(hasText("يوم") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(2L, picked)
        compose.onAllNodesWithText("2", useUnmergedTree = true).assertCountEquals(2)
        assertEquals("الاختيار لا يحرّك ما تحته", before, top("ساعة"))
        compose.onNode(hasText("يوم") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertNull(picked)
        compose.onNodeWithText("24", useUnmergedTree = true).assertExists()
    }

    /** أرقام على الصفحة نفسها: الاسم بلا صورة، ثم العدد، ثم الأرقام الثلاثة، ثم زرّان فالمتوقف فالأجهزة */
    @Test
    fun openNumbersLeadToTwoButtons() {
        dashboard.countDown()
        show(Designs.Ivory)
        await("المتصلون الآن")
        await("برج ب")
        compose.waitForIdle()
        assertFalse("الساعة فوق صفحة فاتحة", app.looks.deepTop)
        compose.onNode(hasText("مدير النظام") and hasClickAction()).assertExists()
        val make = compose.onNodeWithText("توليد كروت", useUnmergedTree = true).getBoundsInRoot()
        val check = compose.onNodeWithText("فحص كرت", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("الأساسي أولاً من اليمين", make.left > check.right)
        assertTrue(top("المتصلون الآن") < top("الكروت") && top("الكروت") < make.top && make.top < top("أجهزة MikroTik"))
        design = Designs.Ruby
        compose.waitForIdle()
        compose.onAllNodesWithText("توليد كروت").assertCountEquals(0)
    }
}
