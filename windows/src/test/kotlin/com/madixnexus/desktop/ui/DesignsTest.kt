package com.madixnexus.desktop.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.compose.rememberNavController
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.TestContext
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.core.store.SessionStore
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.data.AppDesigns
import com.madixnexus.desktop.data.Info
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.data.UserInfo
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.NoticeHost
import com.madixnexus.desktop.ui.components.NoticeState
import com.madixnexus.desktop.ui.screens.designs.DesignsScreen
import com.madixnexus.desktop.ui.screens.designs.TrialPill
import com.madixnexus.desktop.ui.theme.Designs
import com.madixnexus.desktop.ui.theme.Looked
import com.madixnexus.desktop.ui.theme.Trial
import com.madixnexus.desktop.ui.theme.dayDesign
import com.madixnexus.desktop.ui.theme.houseDesign
import com.madixnexus.desktop.ui.theme.modeWith
import com.madixnexus.desktop.ui.theme.newDesigns
import com.madixnexus.desktop.ui.theme.nightDesign
import com.madixnexus.desktop.ui.theme.ownDesign
import com.madixnexus.desktop.ui.theme.shownMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** مكتبة التصاميم: الاعتماد والتراجع والتجربة والمفضلة، وما يُحفظ في الجهاز */
@Window(400, 860)
class DesignsTest {

    @get:Rule val compose = WindowRule()

    private val context: Context = TestContext.app

    private fun container() = AppContainer(context, PlainVault()).also { app ->
        runBlocking {
            app.session.signIn("http://127.0.0.1:9", "net", "t", UserInfo(isOwner = true), NetworkInfo(name = "شبكة"), "owner")
            app.session.setTheme(ThemeMode.Light)
            app.session.setDesigns("ice", null)
            app.session.setDesignHouse("")
            app.session.current.designFav.forEach { app.session.setDesignFav(it, false) }
        }
    }

    private fun show(app: AppContainer) {
        compose.setContent {
            val s by app.session.state.collectAsState()
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController(), LocalNotice provides Notice) {
                Looked(s, app.looks) {
                    Backdrop {
                        DesignsScreen()
                        TrialPill(true)
                        NoticeHost(Notice)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private val Notice = NoticeState()

    private fun pick(name: String) {
        compose.onNode(hasContentDescription(name) and isSelectable()).performClick()
        compose.waitForIdle()
        compose.onNode(hasContentDescription(name) and isSelectable()).assertIsSelected()
    }

    private fun until(check: () -> Boolean) = compose.waitUntil(8_000) { check() }

    @Test
    fun adoptingChangesTheAppAndCanBeUndone() {
        val app = container()
        show(app)
        compose.onNode(hasText("معتمد") and hasClickAction()).assertIsNotEnabled()
        pick("الفيروزي")
        compose.onNodeWithText("اعتماد").assertIsEnabled().performClick()
        until { app.session.current.design == "teal" }
        compose.waitForIdle()
        assertEquals("teal", app.session.current.nightDesign.key)
        // محفوظ في الجهاز
        assertEquals("teal", SessionStore(context, PlainVault()).let { runBlocking { it.load() }; it.current.design })
        compose.onNodeWithText("تراجع").performClick()
        until { app.session.current.design == "ice" }
        assertEquals(ThemeMode.Light, app.session.current.theme)
    }

    /** صف الألوان أطول من الشاشة: قرص المختار ظاهر عند الفتح مهما كان موضعه، ويتبعه الصف عند الاختيار */
    @Test
    fun theChosenDotIsAlwaysInView() {
        val app = container()
        val last = Designs.all.last()
        runBlocking { app.session.setDesigns(last.key, null) }
        show(app)
        fun dot(name: String) = compose.onNode(hasContentDescription(name) and isSelectable())
        dot(last.name).assertIsSelected().assertIsDisplayed()
        dot(Designs.all[Designs.all.size - 5].name).performClick()
        compose.waitForIdle()
        dot(Designs.all[2].name).performScrollTo().performClick()
        compose.waitForIdle()
        dot(Designs.all[2].name).assertIsSelected().assertIsDisplayed()
        dot(Designs.all.first().name).assertIsDisplayed()
    }

    /** المعاينة الحية داخلها قائمة جانبية تُظهر قسمها المفتوح: لا تسحب المكتبة إلى تصميم آخر */
    @Test
    @Window(1280, 800)
    fun thePickedDesignStaysWhileItsPreviewLoads() {
        show(container())
        pick(Designs.all[8].name)
        repeat(20) { compose.mainClock.advanceTimeBy(250); compose.waitForIdle() }
        compose.onNode(hasContentDescription(Designs.all[8].name) and isSelectable()).assertIsSelected()
    }

    @Test
    fun adoptingWhatWasSeenDarkTurnsTheAppDark() {
        val app = container()
        show(app)
        pick("الفيروزي")
        compose.onNodeWithContentDescription("معاينة الوضع الداكن").performClick()
        compose.onNodeWithText("اعتماد").performClick()
        until { app.session.current.theme == ThemeMode.Dark }
        assertEquals("teal", app.session.current.design)
    }

    @Test
    fun trialShowsOverTheAppWithoutSaving() {
        val app = container()
        show(app)
        compose.onNodeWithText("تجربة").assertExists()
        compose.runOnUiThread { app.looks.start(Designs.Teal, dark = true) }
        until { app.looks.trial != null }
        compose.waitForIdle()
        assertEquals("ice", app.session.current.design)
        assertEquals(ThemeMode.Light, app.session.current.theme)
        compose.onNodeWithContentDescription("إنهاء التجربة").performClick()
        until { app.looks.trial == null }
        assertEquals("ice", app.session.current.design)
    }

    @Test
    fun favouritesFilterTheLibrary() {
        val app = container()
        show(app)
        pick("الفيروزي")
        compose.onNodeWithContentDescription("إضافة إلى المفضلة").performClick()
        until { app.session.current.designFav == setOf("teal") }
        compose.onNodeWithContentDescription("المفضلة").performClick()
        compose.waitForIdle()
        // واحد فقط: لا أقراص للاختيار، والتصميم هو نفسه
        compose.onNode(hasContentDescription("الجليدي") and isSelectable()).assertDoesNotExist()
        compose.onAllNodesWithText("الفيروزي").fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        compose.onNodeWithContentDescription("إزالة من المفضلة").performClick()
        until { app.session.current.designFav.isEmpty() }
        compose.waitForIdle()
        // المفضلة فرغت: تعود كل التصاميم
        compose.onNode(hasContentDescription("الجليدي") and isSelectable()).assertExists()
    }

    @Test
    fun eachModeHasItsOwnDesign() {
        val app = container()
        runBlocking { app.session.setDesigns("ice", "teal") }
        val s = app.session.current
        assertEquals("teal", s.nightDesign.key)
        assertEquals("teal", s.designNight)
        runBlocking { app.session.setDesigns("teal", "teal") }
        assertNull(app.session.current.designNight)
        // تصميم حُذف من التطبيق: يعود إلى الأصلي
        assertEquals(Designs.Ice, Designs.of("قديم"))
    }

    private fun Session.looks() = dayDesign.key to nightDesign.key

    /** من لم يختر يتبع ما اختاره المسؤول، ومن اختار يبقى على اختياره */
    @Test
    fun theHouseDesignIsForThoseWhoDidNotChoose() {
        assertEquals("ice" to "ice", Session().looks())
        val house = Session(designHouse = "ruby")
        assertEquals("ruby" to "ruby", house.looks())
        assertFalse(house.ownDesign)
        assertEquals("teal" to "teal", house.copy(design = "teal").looks())
        assertEquals("ruby" to "teal", house.copy(designNight = "teal").looks())
        // تصميم أحدث من هذا الإصدار
        assertEquals("ice" to "ice", Session(designHouse = "غد").looks())
        assertNull(Session().houseDesign)
    }

    @Test
    @Window(700, 1500)
    fun theHouseDesignChangesTheAppWhileItIsOpen() {
        val app = container()
        runBlocking { app.session.setDesigns("", null) }
        show(app)
        compose.runOnUiThread { app.auth.onInfo(Info(designs = AppDesigns("teal"))) }
        until { app.session.current.dayDesign.key == "teal" }
        // محفوظ: يُفتح به التطبيق بلا انتظار الخادم
        assertEquals("teal", SessionStore(context, PlainVault()).let { runBlocking { it.load() }; it.current.dayDesign.key })
        // اختار بنفسه: تغيير المسؤول لا يمسّه
        pick("الياقوتي")
        compose.onNodeWithText("اعتماد").performClick()
        until { app.session.current.design == "ruby" }
        compose.runOnUiThread { app.auth.onInfo(Info(designs = AppDesigns("mint"))) }
        until { app.session.current.designHouse == "mint" }
        assertEquals("ruby", app.session.current.dayDesign.key)
        // يعود إلى الافتراضي، ثم يتراجع
        compose.onNodeWithText("العودة إلى التصميم الافتراضي").performScrollTo().performClick()
        until { app.session.current.dayDesign.key == "mint" && !app.session.current.ownDesign }
        compose.waitForIdle()
        compose.onNodeWithText("العودة إلى التصميم الافتراضي").assertDoesNotExist()
        compose.onNodeWithText("تراجع").performClick()
        until { app.session.current.design == "ruby" }
        // خادم أقدم لا يحدد تصميماً: تعود الافتراضية إلى الأصل
        runBlocking { app.session.setDesigns("", null) }
        compose.runOnUiThread { app.auth.onInfo(Info()) }
        until { app.session.current.dayDesign.key == "ice" }
    }

    /** اختيار تصميم للوضع الداكن وحده لا يثبّت الفاتح على ما كان افتراضياً */
    @Test
    fun choosingForNightKeepsTheDayFollowing() {
        val app = container()
        runBlocking { app.session.setDesigns("", null); app.session.setDesignHouse("ruby") }
        show(app)
        compose.runOnUiThread { val _ = app.looks.adopt(Designs.Teal, day = false) }
        until { app.session.current.looks() == ("ruby" to "teal") }
        runBlocking { app.session.setDesignHouse("mint") }
        assertEquals("mint" to "teal", app.session.current.looks())
    }

    @Test
    fun modesFollowWhatIsShown() {
        val s = Session(theme = ThemeMode.Black)
        assertEquals(ThemeMode.Black, s.shownMode(Trial(Designs.Teal, dark = true)))
        assertEquals(ThemeMode.Light, s.shownMode(Trial(Designs.Teal, dark = false)))
        assertEquals(ThemeMode.Black, s.shownMode(null))
        assertNull(s.modeWith(dark = true, darkNow = true))
        assertEquals(ThemeMode.Light, s.modeWith(dark = false, darkNow = true))
        assertNull(Session(theme = ThemeMode.System).modeWith(dark = true, darkNow = false))
        // كل ما أضيف بعد الأصلي جديد حتى يُفتح أو يُعتمد
        val added = Designs.all.map { it.key }.toSet() - "ice"
        assertEquals(added, Session().newDesigns())
        assertEquals(added - "teal", Session(designSeen = setOf("teal")).newDesigns())
        assertEquals(added - "teal", Session(design = "teal").newDesigns())
        assertEquals(emptySet<String>(), Session(designSeen = added).newDesigns())
    }

    /** الانتقال في منتصفه: القديم حول الدائرة والجديد داخلها */
    @Test
    fun revealOpensFromTheTouch() {
        val app = container()
        show(app)
        compose.mainClock.autoAdvance = false
        app.looks.start(Designs.Teal, dark = true, from = Offset(400f, 1500f))
        // حتى تلتقط صورة الشاشة ويبدأ الانفتاح
        repeat(26) {
            compose.mainClock.advanceTimeBy(16)
        }
        // التصميم الجديد تحتها قبل أن تنفتح كلها
        assertEquals(Designs.Teal, app.looks.trial?.design)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
