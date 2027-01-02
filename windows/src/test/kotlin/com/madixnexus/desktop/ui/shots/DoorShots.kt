package com.madixnexus.desktop.ui.shots

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.TestContext
import com.madixnexus.desktop.compat.BackDispatcher
import com.madixnexus.desktop.compat.LocalBack
import com.madixnexus.desktop.core.KeyResult
import com.madixnexus.desktop.core.Passkeys
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.data.AccountBlocked
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.data.UserInfo
import com.madixnexus.desktop.ui.CodeServer
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.NoticeHost
import com.madixnexus.desktop.ui.components.NoticeKind
import com.madixnexus.desktop.ui.components.NoticeState
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.opening.IntroScreen
import com.madixnexus.desktop.ui.opening.Opening
import com.madixnexus.desktop.ui.opening.OpeningStage
import com.madixnexus.desktop.ui.screens.auth.LockScreen
import com.madixnexus.desktop.ui.screens.auth.LoginScreen
import com.madixnexus.desktop.ui.screens.platform.BlockedScreen
import com.madixnexus.desktop.ui.screens.settings.AccountScreen
import com.madixnexus.desktop.ui.theme.Design
import com.madixnexus.desktop.ui.theme.Designs
import com.madixnexus.desktop.ui.theme.MadixTheme
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.widget.CardFace
import com.madixnexus.desktop.ui.widget.Placed
import com.madixnexus.desktop.ui.widget.WidgetData
import com.madixnexus.desktop.ui.widget.WidgetKind
import com.madixnexus.desktop.ui.widget.WidgetPainter
import com.madixnexus.desktop.ui.widget.WidgetState
import com.madixnexus.desktop.ui.widget.sizeOf
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import kotlin.math.roundToInt

/**
 * صور ما قبل التطبيق وما حوله: الإقلاع والتعريف والدخول ورموز التحقق والقفل والتوقف والتنبيهات وبطاقات سطح المكتب.
 * تعمل بطلب: DOORS أسماء الأجزاء، وDOOR_SIZES المقاسات (1440x900@1)، وTOUR_DESIGN التصاميم وTOUR_MODE الأوضاع.
 * الصور في build/shots/doors/، ومع كل جزء ما تداخل أو انقطع من نصوصه.
 */
abstract class DoorPictures {

    private fun env(name: String) = System.getenv(name)?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    private lateinit var ui: SkikoComposeUiTest
    private lateinit var app: AppContainer
    private lateinit var size: String
    private val notes = StringBuilder()
    private var look by mutableStateOf(Designs.Ice to ThemeMode.Light)

    private object Hello : Passkeys {
        override val supported = true
        override suspend fun create(options: String) = KeyResult.None
        override suspend fun get(options: String, quiet: Boolean) = KeyResult.None
        override suspend fun forget(options: String, credentialId: String) = Unit
        override suspend fun keepOnly(accepted: String) = Unit
    }

    /** نصيب [part] من التصاميم في كل مقاس مطلوب */
    private fun shoot(part: String, share: Int = 0, of: Int = 1, server: CodeServer? = null, signedIn: Boolean = false, content: @Composable () -> Unit, take: (String) -> Unit) {
        assumeTrue("بلا DOORS", part in env("DOORS"))
        val modes = env("TOUR_MODE").ifEmpty { listOf("light", "dark") }
        val designs = Designs.all.filter { d -> env("TOUR_DESIGN").let { "all" in it || d.key in it.ifEmpty { listOf("ice") } } }
        val looks = designs.flatMap { d -> ThemeMode.entries.filter { it.name.lowercase() in modes }.map { d to it } }.filterIndexed { i, _ -> i % of == share }
        if (looks.isEmpty()) return
        for (s in env("DOOR_SIZES").ifEmpty { listOf("1440x900@1") }) {
            size = s
            val (w, h, scale) = checkNotNull(Regex("""(\d+)x(\d+)@([\d.]+)""").matchEntire(s)) { s }.destructured
            app = AppContainer(TestContext.app, PlainVault(), Hello)
            runBlocking {
                app.session.load()
                app.session.signOut()
                app.session.setLoginLang("ar")
                val url = server?.url ?: "http://127.0.0.1:9"
                if (signedIn) app.session.signIn(url, "north-net", "x", UserInfo(id = 1, name = "مدير النظام", isOwner = true), NetworkInfo(name = "شبكة الشمال"), "admin")
                else app.session.setServer(url)
            }
            SkikoComposeUiTest((w.toInt() * scale.toFloat()).roundToInt(), (h.toInt() * scale.toFloat()).roundToInt(), density = Density(scale.toFloat())).runTest {
                ui = this
                look = looks.first()
                setContent {
                    CompositionLocalProvider(
                        LocalApp provides app, LocalContext provides TestContext.app, LocalBack provides BackDispatcher(),
                        LocalNav provides rememberNavController(), LocalLayoutDirection provides LayoutDirection.Rtl,
                    ) { key(look) { MadixTheme(look.second, design = look.first) { content() } } }
                }
                looks.forEach { l ->
                    look = l
                    settle()
                    runCatching { take("$part/$s/${l.first.key}-${l.second.name.lowercase()}") }.onFailure { notes.appendLine("$part $s ${l.first.key}: [فشل] ${it.toString().lineSequence().first()}"); if (looks.size == 1) throw it }
                }
            }
            File("build/shots/doors").mkdirs()
            File("build/shots/doors/$part-$s-$share.txt").writeText(notes.toString())
            notes.clear()
        }
    }

    /** الخلفية تُرسم خارج خيط الواجهة */
    protected fun settle() {
        repeat(3) {
            ui.waitForIdle()
            Thread.sleep(90)
            ui.mainClock.advanceTimeBy(600)
        }
        ui.waitForIdle()
    }

    protected fun save(path: String, checked: Boolean = true) {
        settle()
        val file = File("build/shots/doors/$path.png")
        file.parentFile.mkdirs()
        file.writeBytes(checkNotNull(Image.makeFromBitmap(ui.captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)).bytes)
        if (!checked) return
        fun note(s: String) = notes.appendLine("$path: ${s.replace('\n', ' ')}")
        ui.overlaps().distinct().forEach(::note)
        ui.texts().let { t ->
            // نص حقل المربعات نفسه لا يُرسم، ومكانه نقطة
            t.filter { cutOff(it) && it.layoutInput.style.color.alpha > 0f }.map { it.layoutInput.text.text }.distinct().forEach { note("[مقطوع] $it") }
            t.mapNotNull(::brokenWord).distinct().forEach { note("[كلمة مكسورة] $it") }
        }
    }

    /** الرسم البرمجي بطيء على نافذة كاملة: تُقدَّم الحركة بخطوات واسعة لا لقطة لقطة */
    private fun until(what: String, met: () -> Boolean) {
        val end = System.currentTimeMillis() + 150_000
        ui.waitForIdle()
        while (!met()) {
            check(System.currentTimeMillis() < end) { "لم يظهر «$what»" }
            Thread.sleep(25)
            ui.mainClock.advanceTimeBy(250)
            ui.waitForIdle()
        }
    }

    private fun await(text: String) = until(text) { ui.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun press(text: String) {
        val button = ui.onNode(hasText(text, substring = true) and hasClickAction())
        val _ = runCatching { button.performScrollTo() }
        button.performClick()
    }

    private fun lastField() = ui.onAllNodes(hasSetTextAction()).let { it[it.fetchSemanticsNodes().lastIndex] }

    // الأجزاء ---------------------------------------------------------

    /** لحظات الإقلاع من النقطة إلى ما بعد العدسة، والصفحة تحته أولى صفحات التعريف */
    protected fun splash(share: Int, of: Int) {
        val opening = Opening().apply { begin() }
        var time by mutableFloatStateOf(0f)
        shoot("splash", share, of, content = {
            LaunchedEffect(time) { opening.hold(time) }
            Backdrop { OpeningStage(opening, running = false) { IntroScreen { } } }
        }) { at ->
            listOf(0f, 0.9f, 1.6f, 2.4f, 2.7f, 2.9f, 3.1f, 3.7f).forEach {
                time = it
                save("$at-${(it * 100).toInt().toString().padStart(3, '0')}", checked = false)
            }
        }
    }

    protected fun intro(share: Int, of: Int) = shoot("intro", share, of, content = { Backdrop { IntroScreen { } } }) { at ->
        repeat(3) {
            save("$at-${it + 1}")
            if (it < 2) press("التالي")
        }
    }

    protected fun login(share: Int, of: Int) = CodeServer().use { s ->
        shoot("login", share, of, s, content = { Backdrop { LoginScreen() } }) { at ->
            await("نسيت كلمة المرور؟")
            save("$at-1")
            press("تسجيل الدخول")
            save("$at-2-missing")
        }
    }

    protected fun inEnglish() = CodeServer().use { s ->
        shoot("english", server = s, content = { Backdrop { LoginScreen() } }) { at ->
            runBlocking { app.session.setLoginLang("en") }
            await("Sign in")
            save(at)
        }
    }

    protected fun recovery(share: Int, of: Int) = CodeServer().use { s ->
        shoot("recovery", share, of, s, content = { Backdrop { LoginScreen() } }) { at ->
            await("نسيت كلمة المرور؟")
            press("نسيت كلمة المرور؟")
            await("استعادة كلمة المرور")
            ui.onAllNodes(hasSetTextAction())[0].performTextReplacement("admin")
            save("$at-1-find")
            ui.onAllNodes(hasSetTextAction())[1].performTextReplacement("0599111222")
            press("إرسال رمز التحقق")
            await("تفقّد رسائلك")
            lastField().performTextInput("482")
            save("$at-2-typing")
            lastField().performTextReplacement("000000")
            await("رمز التحقق غير صحيح")
            until("حقل الرمز") { ui.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
            save("$at-3-wrong")
            s.hold = CountDownLatch(1)
            lastField().performTextInput("482105")
            save("$at-4-checking")
            s.hold?.countDown()
            await("رقم الهاتف مؤكَّد")
            save("$at-5-passed")
            press("متابعة")
            await("كلمة مرور جديدة")
            ui.onAllNodes(hasSetTextAction())[0].performTextReplacement("secret-12")
            save("$at-6-password")
            ui.onAllNodes(hasSetTextAction())[1].performTextReplacement("secret-12")
            press("حفظ كلمة المرور")
            await("تم تغيير كلمة المرور")
            save("$at-7-changed")
        }
    }

    protected fun change(share: Int, of: Int) = CodeServer().use { s ->
        var turn = 0
        shoot("change", share, of, s, signedIn = true, content = { Backdrop { AccountScreen() } }) { at ->
            await("تغيير")
            save("$at-1-account")
            ui.onAllNodesWithText("تغيير")[0].performScrollTo().performClick()
            await("رقم الهاتف الجديد")
            lastField().performTextInput("0599777${800 + turn++}")
            save("$at-2-ask")
            press("إرسال رمز التحقق")
            await("تأكيد الرقم المسجّل")
            lastField().performTextInput("48")
            save("$at-3-old")
            lastField().performTextInput("2105")
            await("تأكيد الرقم الجديد")
            until("الخطوة التالية") { ui.onAllNodesWithText("تأكيد الرقم المسجّل").fetchSemanticsNodes().isEmpty() }
            save("$at-4-new")
            lastField().performTextInput("117733")
            await("تم تغيير رقم الهاتف")
            save("$at-5-done")
            ui.onNode(hasText("تم") and hasClickAction()).performClick()
            until("إغلاق النافذة") { ui.onAllNodes(isRoot()).fetchSemanticsNodes().size == 1 }
        }
    }

    protected fun lock(share: Int, of: Int) = shoot("lock", share, of, signedIn = true, content = { Backdrop { LockScreen() } }) { save(it) }

    protected fun blocked(share: Int, of: Int) = shoot("blocked", share, of, signedIn = true, content = {
        Backdrop { BlockedScreen(AccountBlocked("الحساب موقوف مؤقتاً", "انتهى الاشتراك في 2026/12/20. جدّد الاشتراك ليعود الحساب كما كان.", true, "970590000000")) }
    }) { save(it) }

    protected fun notice(share: Int, of: Int) {
        var notice by mutableStateOf(NoticeState())
        shoot("notice", share, of, signedIn = true, content = {
            CompositionLocalProvider(LocalNotice provides notice) { Backdrop(above = { NoticeHost(notice) }) { AccountScreen() } }
        }) { at ->
            NoticeKind.entries.forEach { kind ->
                notice = NoticeState()
                ui.waitForIdle()
                ui.runOnUiThread { notice.show(if (kind == NoticeKind.Error) "تعذّر الاتصال بالخادم. تحقق من الشبكة ثم أعد المحاولة." else "تم اعتماد الفيروزي", kind, action = "تراجع".takeIf { kind == NoticeKind.Success }) {} }
                ui.mainClock.advanceTimeBy(900)
                val file = File("build/shots/doors/$at-${kind.name.lowercase()}.png").apply { parentFile.mkdirs() }
                file.writeBytes(checkNotNull(Image.makeFromBitmap(ui.captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)).bytes)
            }
        }
    }

    /** البطاقات كلها فوق خلفية سطح مكتب: المقاسان، والأزرار، وحالات بلا بيانات */
    @OptIn(ExperimentalLayoutApi::class)
    protected fun cards(share: Int, of: Int) = shoot("cards", share, of, signedIn = true, content = {
        val wall = if (Theme.c.dark) listOf(Color(0xFF1B2A41), Color(0xFF402B5C), Color(0xFF0B1320)) else listOf(Color(0xFFF7C9A8), Color(0xFFE8D9C5), Color(0xFF9CC6D8))
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(wall))) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                listOf(false, true).forEach { large ->
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        WidgetKind.entries.forEach { k -> Face(k, sizeOf(k, large), Good) }
                        if (!large) {
                            Face(WidgetKind.Sales, sizeOf(WidgetKind.Sales, false), Calm)
                            Face(WidgetKind.Devices, sizeOf(WidgetKind.Devices, false), Calm)
                        } else Face(WidgetKind.Network, sizeOf(WidgetKind.Network, true), WidgetState())
                    }
                }
                CardFace(app, Placed(WidgetKind.Network, 0f, 0f), sizeOf(WidgetKind.Network, false), clear = true, drag = Modifier, onOpen = {}, controls = true)
            }
        }
    }) { save(it, checked = false) }

    @Composable
    private fun Face(kind: WidgetKind, size: DpSize, state: WidgetState) {
        val painter = WidgetPainter(Theme.design, Theme.c, clear = true)
        Canvas(Modifier.size(size)) { painter.run { paint(kind, state) } }
    }

    private companion object {
        val Now = System.currentTimeMillis()
        val Day = listOf(212, 178, 141, 96, 71, 58, 63, 94, 148, 203, 241, 268, 287, 301, 312, 305, 298, 321, 347, 372, 391, 402, 398, 384, 408)
        val Good = WidgetState(
            signedIn = true, network = "شبكة الشمال", at = Now,
            data = WidgetData(
                WidgetData.People(408, 312, 96, Day.mapIndexed { i, v -> WidgetData.Hour(((i + 11) % 24).toString().padStart(2, '0'), v) }),
                WidgetData.Devices(12, 11, listOf(WidgetData.Down("برج الرمال الرئيسي", "2026-12-26 09:40:00"))),
                WidgetData.Sales(1240.0, 48, 1105.0, "₪"), "شبكة الشمال", Now / 1000,
            ),
        )
        val Calm = Good.copy(stale = true, data = Good.data!!.copy(devices = WidgetData.Devices(12, 12), sales = null))
    }
}

class DoorShots1 : DoorPictures() {
    @Test fun splash() = splash(0, 2)
    @Test fun recovery() = recovery(0, 4)
    @Test fun change() = change(0, 4)
    @Test fun lock() = lock(0, 1)
}

class DoorShots2 : DoorPictures() {
    @Test fun splash() = splash(1, 2)
    @Test fun recovery() = recovery(1, 4)
    @Test fun change() = change(1, 4)
    @Test fun blocked() = blocked(0, 1)
}

class DoorShots3 : DoorPictures() {
    @Test fun intro() = intro(0, 1)
    @Test fun recovery() = recovery(2, 4)
    @Test fun change() = change(2, 4)
    @Test fun notice() = notice(0, 1)
}

class DoorShots4 : DoorPictures() {
    @Test fun login() = login(0, 1)
    @Test fun english() = inEnglish()
    @Test fun recovery() = recovery(3, 4)
    @Test fun change() = change(3, 4)
    @Test fun cards() = cards(0, 1)
}
