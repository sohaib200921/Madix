package com.madixnexus.android.ui

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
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
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.core.store.SessionStore
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.NoticeHost
import com.madixnexus.android.ui.components.NoticeState
import com.madixnexus.android.ui.screens.designs.DesignsScreen
import com.madixnexus.android.ui.screens.designs.TrialPill
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.Looked
import com.madixnexus.android.ui.theme.Trial
import com.madixnexus.android.ui.theme.modeWith
import com.madixnexus.android.ui.theme.newDesigns
import com.madixnexus.android.ui.theme.nightDesign
import com.madixnexus.android.ui.theme.shownMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** مكتبة التصاميم: الاعتماد والتراجع والتجربة والمفضلة، وما يُحفظ في الجهاز */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", application = android.app.Application::class)
class DesignsTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun container() = AppContainer(context, PlainVault()).also { app ->
        runBlocking {
            app.session.signIn("http://127.0.0.1:9", "net", "t", UserInfo(isOwner = true), NetworkInfo(name = "شبكة"), "owner")
            app.session.setTheme(ThemeMode.Light)
            app.session.setDesigns("ice", null)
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
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            compose.mainClock.advanceTimeBy(16)
        }
        compose.onRoot().captureRoboImage("build/shots/reveal/mid.png")
        // التصميم الجديد تحتها قبل أن تنفتح كلها
        assertEquals(Designs.Teal, app.looks.trial?.design)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/shots/reveal/end.png")
    }
}
