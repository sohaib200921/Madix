package com.madixnexus.android.ui.shots

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.CodeServer
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.screens.auth.LoginScreen
import com.madixnexus.android.ui.screens.settings.AccountScreen
import com.madixnexus.android.ui.theme.Design
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.concurrent.CountDownLatch

/**
 * خطوات رموز التحقق بكل تصميم ووضع ومقاس: استعادة كلمة المرور من شاشة الدخول، وتغيير الرقم من الحساب.
 * الصور في app/build/shots/code/، ومعها ملف ما تداخل أو انقطع من نصوصها. تُتخطّى التصاميم غير المذكورة في TOUR_DESIGN.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xhdpi", application = android.app.Application::class)
abstract class CodePictures {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var server: CodeServer
    private lateinit var app: AppContainer
    private val notes = StringBuilder()
    private var look by mutableStateOf(Designs.Ice to ThemeMode.Light)

    @Before
    fun start() {
        server = CodeServer()
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
    }

    @After
    fun stop() = server.close()

    private fun show(signedIn: Boolean, scale: Float, content: @Composable () -> Unit) {
        runBlocking {
            app.session.load()
            app.session.signOut()
            app.session.setLoginLang("ar")
            if (signedIn) app.session.signIn(server.url, "north-net", "x", UserInfo(id = 1, name = "مدير النظام", isOwner = true), NetworkInfo(name = "شبكة الشمال"), "admin")
            else app.session.setServer(server.url)
        }
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController(), LocalDensity provides Density(LocalDensity.current.density, scale)) {
                key(look) { MadixTheme(look.second, design = look.first) { Backdrop { content() } } }
            }
        }
    }

    /** الخلفية تُرسم خارج خيط الواجهة */
    private fun settle() = repeat(2) {
        compose.waitForIdle()
        Thread.sleep(110)
        compose.mainClock.advanceTimeBy(500)
    }

    private fun await(text: String) {
        compose.waitUntil(20_000) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }

    private fun press(text: String) {
        val button = compose.onNode(hasText(text, substring = true) and hasClickAction())
        val _ = runCatching { button.performScrollTo() }
        button.performClick()
    }

    private fun lastField() = compose.onAllNodes(hasSetTextAction()).let { it[it.fetchSemanticsNodes().lastIndex] }

    /** «تغيير» الهاتف، بعد أن يصير صفه بين العنوان وزر الحفظ الثابت لا تحت أحدهما */
    private fun pressChange() {
        val row = compose.onAllNodesWithText("تغيير")[0]
        val page = compose.onNode(hasScrollToNodeAction())
        repeat(6) {
            val all = page.fetchSemanticsNode().boundsInRoot
            val by = row.fetchSemanticsNode().let { it.positionInRoot.y + it.size.height / 2f } - (all.top + all.height * 0.45f)
            if (by < all.height * 0.15f) return@repeat
            page.performTouchInput { down(center); repeat(10) { moveBy(Offset(0f, -by / 10), 30) }; repeat(4) { moveBy(Offset.Zero, 30) }; up() }
            compose.waitForIdle()
        }
        row.performClick()
    }

    private fun take(path: String) {
        settle()
        shoot(path)
        fun note(s: String) = notes.appendLine("$path: ${s.replace('\n', ' ')}")
        compose.overlaps().distinct().forEach(::note)
        compose.texts().let { t ->
            // نص حقل المربعات نفسه لا يُرسم، ومكانه نقطة
            t.filter { cutOff(it) && it.layoutInput.style.color.alpha > 0f }.map { it.layoutInput.text.text }.distinct().forEach { note("[مقطوع] $it") }
            t.mapNotNull(::brokenWord).distinct().forEach { note("[كلمة مكسورة] $it") }
        }
    }

    private fun shoot(path: String) {
        val file = "build/shots/code/$path.png"
        if (compose.onAllNodes(isRoot()).fetchSemanticsNodes().size > 1) captureScreenRoboImage(file) else compose.onAllNodes(isRoot())[0].captureRoboImage(file)
    }

    protected fun recovery(size: String, scale: Float = 1f, looks: List<Pair<Design, ThemeMode>> = looks()) {
        show(false, scale) { LoginScreen() }
        looks.forEach { l ->
            look = l
            val at = "$size/${l.first.key}-${l.second.name.lowercase()}"
            await("نسيت كلمة المرور؟")
            press("نسيت كلمة المرور؟")
            await("استعادة كلمة المرور")
            compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("admin")
            take("$at-1-find")
            compose.onAllNodes(hasSetTextAction())[1].performTextReplacement("0599111222")
            press("إرسال رمز التحقق")
            await("تفقّد رسائلك")
            take("$at-2-code")
            lastField().performTextInput("482")
            take("$at-3-typing")
            lastField().performTextReplacement("000000")
            await("رمز التحقق غير صحيح")
            compose.waitUntil(20_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
            take("$at-4-wrong")
            // الرد متأخر: المربعات في حلقتها
            server.hold = CountDownLatch(1)
            lastField().performTextInput("482105")
            take("$at-5-checking")
            server.hold?.countDown()
            await("رقم الهاتف مؤكَّد")
            take("$at-6-passed")
            press("متابعة")
            await("كلمة مرور جديدة")
            compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("secret-12")
            take("$at-7-password")
            compose.onAllNodes(hasSetTextAction())[1].performTextReplacement("secret-12")
            press("حفظ كلمة المرور")
            await("تم تغيير كلمة المرور")
            take("$at-8-changed")
        }
        report("recovery-$size")
    }

    protected fun change(size: String, scale: Float = 1f, looks: List<Pair<Design, ThemeMode>> = looks()) {
        show(true, scale) { AccountScreen() }
        looks.forEachIndexed { i, l ->
            look = l
            val at = "$size/${l.first.key}-${l.second.name.lowercase()}"
            await("تغيير")
            take("$at-a-account")
            pressChange()
            await("رقم الهاتف الجديد")
            lastField().performTextInput("0599777${800 + i}")
            take("$at-b-ask")
            press("إرسال رمز التحقق")
            await("تأكيد الرقم المسجّل")
            lastField().performTextInput("48")
            take("$at-c-old")
            lastField().performTextInput("2105")
            await("تأكيد الرقم الجديد")
            compose.waitUntil(20_000) { compose.onAllNodesWithText("تأكيد الرقم المسجّل").fetchSemanticsNodes().isEmpty() }
            take("$at-d-new")
            lastField().performTextInput("117733")
            await("تم تغيير رقم الهاتف")
            take("$at-e-done")
            compose.onNode(hasText("تم") and hasClickAction()).performClick()
            compose.waitUntil(20_000) { compose.onAllNodes(isRoot()).fetchSemanticsNodes().size == 1 }
        }
        report("change-$size")
    }

    /** لحظات الحركة كلها من آخر رقم يُكتب إلى وجه النجاح، كل ستين جزءاً من الألف */
    protected fun film(mode: ThemeMode) {
        look = Designs.Ice to mode
        show(false, 1f) { LoginScreen() }
        await("نسيت كلمة المرور؟")
        press("نسيت كلمة المرور؟")
        await("استعادة كلمة المرور")
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("admin")
        compose.onAllNodes(hasSetTextAction())[1].performTextReplacement("0599111222")
        press("إرسال رمز التحقق")
        await("تفقّد رسائلك")
        lastField().performTextInput("48210")
        settle()
        compose.mainClock.autoAdvance = false
        lastField().performTextInput("5")
        repeat(90) { i ->
            compose.mainClock.advanceTimeBy(60)
            // الرد يصل من خيط الشبكة
            if (i in 12..24) Thread.sleep(40)
            shoot("film/${mode.name.lowercase()}/${i.toString().padStart(3, '0')}")
        }
    }

    private fun report(name: String) {
        val folder = File("build/shots/code").apply { mkdirs() }
        File(folder, "$name-${javaClass.simpleName}.txt").writeText(notes.toString())
    }

    protected companion object {
        /** نصيب هذا الجزء من التصاميم، فتعمل الأجزاء معاً */
        fun looks(part: Int = 0, of: Int = 1, modes: List<ThemeMode> = listOf(ThemeMode.Light, ThemeMode.Dark, ThemeMode.Black)) =
            Designs.all.filter { d -> System.getenv("TOUR_DESIGN")?.split(",")?.contains(d.key) ?: true }.filterIndexed { i, _ -> i % of == part }.flatMap { d -> modes.map { d to it } }

        val One get() = listOf(Designs.Ice to ThemeMode.Light)
    }
}

class CodeShots1 : CodePictures() {
    @Test fun recovery() = recovery("phone", looks = looks(0, 4))
    @Test fun change() = change("phone", looks = looks(0, 4))
}

class CodeShots2 : CodePictures() {
    @Test fun recovery() = recovery("phone", looks = looks(1, 4))
    @Test fun change() = change("phone", looks = looks(1, 4))
}

class CodeShots3 : CodePictures() {
    @Test fun recovery() = recovery("phone", looks = looks(2, 4))
    @Test fun change() = change("phone", looks = looks(2, 4))
}

class CodeShots4 : CodePictures() {
    @Test fun recovery() = recovery("phone", looks = looks(3, 4))
    @Test fun change() = change("phone", looks = looks(3, 4))
}

/** المقاسات الأخرى والخط الكبير وأندرويد الأقدم بالتصميم الأساسي */
class CodeSizeShots : CodePictures() {
    @Test @Config(qualifiers = "w320dp-h500dp-xhdpi") fun recoverySmall() = recovery("small", looks = One)
    @Test @Config(qualifiers = "w320dp-h500dp-xhdpi") fun changeSmall() = change("small", looks = One)
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun recoveryShort() = recovery("short", looks = One)
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun changeShort() = change("short", looks = One)
    @Test @Config(qualifiers = "w860dp-h400dp-land-xhdpi") fun recoverySideways() = recovery("land", looks = One)
    @Test @Config(qualifiers = "w860dp-h400dp-land-xhdpi") fun changeSideways() = change("land", looks = One)
}

class CodeWideShots : CodePictures() {
    @Test @Config(qualifiers = "w800dp-h1180dp-hdpi") fun recoveryTablet() = recovery("tablet", looks = One)
    @Test @Config(qualifiers = "w800dp-h1180dp-hdpi") fun changeTablet() = change("tablet", looks = One)
    @Test fun recoveryBigText() = recovery("big-text", 1.4f, One)
    @Test fun changeBigText() = change("big-text", 1.4f, One)
    @Test @Config(sdk = [30]) fun recoveryOld() = recovery("old", looks = One)
    @Test @Config(sdk = [30]) fun changeOld() = change("old", looks = One)
}

class CodeFilm : CodePictures() {
    @Test fun light() = film(ThemeMode.Light)
    @Test fun dark() = film(ThemeMode.Dark)
}
