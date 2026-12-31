package com.madixnexus.desktop.ui

import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.TestContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.data.UserInfo
import com.madixnexus.desktop.ui.opening.Opening
import com.madixnexus.desktop.ui.opening.OpeningStage
import com.madixnexus.desktop.ui.opening.Plan
import com.madixnexus.desktop.ui.theme.Looked
import com.madixnexus.desktop.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val Nowhere = "http://127.0.0.1:9"

/** شاشة الإقلاع تنتهي وحدها وتسلّم الصفحة كما هي، والصفحات التعريفية لا تظهر إلا في أول فتح بعد التثبيت */
@Window(400, 860)
class OpeningTest {

    @get:Rule val compose = WindowRule()

    private val context: Context = TestContext.app

    @Before
    fun justInstalled() = context.prefs("madix").edit { clear() }

    private fun exists(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** تتقدم الساعة إطاراً بعد آخر، والمشهد يُرسم خارج خيط الواجهة بالوقت الحقيقي */
    private fun until(check: () -> Boolean) {
        val end = System.currentTimeMillis() + 40_000
        while (!check()) {
            assertTrue("لم يحدث", System.currentTimeMillis() < end)
            // المهل لا تتقدم بها الساعة وحدها كما تتقدم مع الحركة
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            Thread.sleep(3)
        }
    }

    @Test
    fun handsOverThePageItStartedWith() {
        val opening = Opening().apply { begin() }
        var built = 0
        var touched = 0
        compose.setContent {
            MadixTheme {
                OpeningStage(opening) {
                    LaunchedEffect(Unit) { built++ }
                    Box(Modifier.fillMaxSize().clickable { touched++ }) { Text("الصفحة") }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        // الصفحة خلفه لا تُقرأ ولا تُلمس قبل أن تظهر
        until { opening.ready }
        assertFalse(opening.revealed)
        assertFalse(exists("الصفحة"))
        compose.onRoot().performTouchInput { click() }
        compose.mainClock.autoAdvance = true
        until { !opening.playing }
        compose.waitForIdle()
        assertEquals(0, touched)
        assertTrue(exists("الصفحة"))
        assertEquals("أُعيد بناء الصفحة", 1, built)
        compose.onRoot().performTouchInput { click() }
        compose.waitForIdle()
        assertEquals(1, touched)
    }

    @Test
    fun touchHurriesIt() {
        fun length(touch: Boolean): Long {
            val opening = Opening().apply { begin() }
            current = opening
            compose.waitForIdle()
            until { opening.ready }
            val from = compose.mainClock.currentTime
            if (touch) compose.onRoot().performTouchInput { click() }
            until { !opening.playing }
            return compose.mainClock.currentTime - from
        }
        compose.mainClock.autoAdvance = false
        compose.setContent { MadixTheme { current?.let { key(it) { OpeningStage(it) { } } } } }
        val whole = length(touch = false)
        val hurried = length(touch = true)
        assertTrue("$whole", whole in 3_400..4_800)
        assertTrue("$hurried من $whole", hurried < whole - 1_200)
    }

    private var current by mutableStateOf<Opening?>(null)

    private var app by mutableStateOf<AppContainer?>(null)

    private fun show() = compose.setContent {
        val now = app ?: return@setContent
        key(now) {
            val s by now.session.state.collectAsState()
            CompositionLocalProvider(LocalApp provides now) { Looked(s, now.looks) { if (s.loaded) MadixRoot() } }
        }
    }

    /** فتح جديد للتطبيق بما حُفظ في الجهاز */
    private fun launch(signIn: Boolean = false): AppContainer {
        val next = AppContainer(context, PlainVault())
        next.opening.begin()
        runBlocking { next.session.load() }
        first = next.session.current.intro
        app = next
        // العنوان يُضبط بعد التحميل: كان الجهاز فارغاً حين فُتح التطبيق
        if (!first) runBlocking { next.session.setServer(Nowhere) }
        if (signIn) runBlocking { next.session.signIn(Nowhere, "net", "t", UserInfo(id = 4, name = "مدير النظام"), NetworkInfo(name = "شبكة"), "admin") }
        until { !next.opening.playing }
        compose.waitForIdle()
        return next
    }

    private var first = false

    private fun pagesShown() = compose.onAllNodesWithContentDescription("الصفحة 1 من 3").fetchSemanticsNodes().isNotEmpty()

    @Test
    fun pagesAreForTheFirstOpeningOnly() {
        show()
        val installed = launch()
        assertTrue(first)
        assertTrue(pagesShown())
        assertFalse(exists("تسجيل الدخول"))
        until { runBlocking { !AppContainer(context, PlainVault()).session.run { load(); current.intro } } }

        // أُغلق التطبيق وهي ظاهرة: لا تعود، ولا في أي فتح بعده
        repeat(3) {
            val _ = launch()
            assertFalse("فتح ${it + 2}", first)
            assertFalse(pagesShown())
            assertTrue(exists("تسجيل الدخول"))
        }
        assertTrue(installed.session.current.intro)
    }

    @Test
    fun pagesLeadToSigningIn() {
        show()
        val app = launch()
        runBlocking { app.session.setServer(Nowhere) }
        compose.onNodeWithText("شبكتك كلها أمامك").assertExists()
        compose.onNodeWithText("التالي").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("التالي").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("ابدأ الآن").performClick()
        until { exists("تسجيل الدخول") && !exists("ابدأ الآن") }
        assertFalse(app.session.current.intro)
        // الخروج من الحساب لا يعيدها
        runBlocking { app.session.signOut() }
        compose.waitForIdle()
        assertFalse(exists("تخطي"))
        assertTrue(exists("تسجيل الدخول"))
    }

    @Test
    fun skippingEndsThem() {
        show()
        val app = launch()
        runBlocking { app.session.setServer(Nowhere) }
        compose.onNodeWithText("تخطي").performClick()
        until { exists("تسجيل الدخول") && !exists("تخطي") }
        val _ = launch()
        assertFalse(first)
        assertFalse(exists("تخطي"))
    }

    /** من حدّث التطبيق أو بدّل فيه شيئاً قبل اليوم */
    @Test
    fun updatingDoesNotShowThem() {
        runBlocking { AppContainer(context, PlainVault()).session.setTheme(ThemeMode.Dark) }
        show()
        val _ = launch()
        assertFalse(first)
        assertFalse(pagesShown())
        assertTrue(exists("تسجيل الدخول"))
    }

    /** ويندوز يعطي النافذة مقاسها بعد أول رسم: على مقاس صفر كان التطبيق يتوقف قبل أن يظهر */
    @Test
    fun aWindowWithoutASizeYetStillDraws() {
        for ((w, h) in listOf(0.dp to 0.dp, 1.dp to 900.dp, 1360.dp to 0.dp)) assertTrue(Plan(w, h, 0.dp).k > 0.1f)
    }
}
