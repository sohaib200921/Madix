package com.madixnexus.android.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.NoticeHost
import com.madixnexus.android.ui.components.NoticeState
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.theme.MadixTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** التنبيه أعلى الشاشة: يُسحب إلى أي جهة فيختفي، ويعود إن لم يُسحب كفاية، ولا يختفي وهو ممسوك */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi", application = android.app.Application::class)
class NoticeTest {

    @get:Rule val compose = createComposeRule()

    private val notice = NoticeState()
    private var sheet by mutableStateOf(false)
    private var ask by mutableStateOf(false)
    private var undone = 0

    @Before
    fun open() = compose.setContent {
        MadixTheme(ThemeMode.Light) {
            CompositionLocalProvider(LocalNotice provides notice) {
                Backdrop(above = { NoticeHost(notice) }) {
                    if (sheet) Sheet("نافذة", { sheet = false }) {}
                    if (ask) Confirm("متأكد؟", onDismiss = { ask = false }) { ask = false }
                }
            }
        }
    }

    private fun show(text: String = "تم الحفظ") {
        compose.runOnIdle { notice.show(text, action = "تراجع") { undone++ } }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText(text).assertExists()
    }

    private fun pull(text: String = "تم الحفظ", block: TouchInjectionScope.() -> Unit) {
        compose.onNodeWithText(text).performTouchInput(block)
        compose.mainClock.advanceTimeBy(900)
        compose.waitForIdle()
    }

    /** سحبة بطيئة من وسط التنبيه: بلا دفعة، فالمسافة وحدها تحسم */
    private fun TouchInjectionScope.slow(x: Int, y: Int, release: Boolean = true) {
        down(center)
        repeat(12) { moveBy(Offset(x.dp.toPx() / 12, y.dp.toPx() / 12), 40) }
        repeat(4) { moveBy(Offset.Zero, 40) }
        if (release) up()
    }

    private fun flick(x: Int, y: Int): TouchInjectionScope.() -> Unit = {
        down(center)
        repeat(4) { moveBy(Offset(x.dp.toPx() / 4, y.dp.toPx() / 4), 12) }
        up()
    }

    private fun gone(text: String = "تم الحفظ") {
        assertNull(notice.current)
        compose.onNodeWithText(text).assertDoesNotExist()
    }

    @Test
    fun aPullToAnySideSendsItAway() {
        listOf(150 to 0, -150 to 0, 0 to -110, 0 to 150, 90 to 90).forEach { (x, y) ->
            show()
            pull { slow(x, y) }
            gone()
        }
        assertEquals(0, undone)
    }

    @Test
    fun aQuickFlickIsEnough() {
        listOf(48 to 0, -48 to 0, 0 to -48, 0 to 48).forEach { (x, y) ->
            show()
            pull(block = flick(x, y))
            gone()
        }
    }

    @Test
    fun aSmallPullBringsItBack() {
        show()
        pull { slow(30, 12) }
        assertNotNull(notice.current)
        val at = compose.onNodeWithText("تم الحفظ").fetchSemanticsNode().boundsInRoot
        pull { slow(-30, -10) }
        assertEquals(at.left, compose.onNodeWithText("تم الحفظ").fetchSemanticsNode().boundsInRoot.left, 1f)
        // ثم يختفي من نفسه
        compose.mainClock.advanceTimeBy(6_500)
        compose.waitForIdle()
        gone()
    }

    @Test
    fun itStaysWhileHeld() {
        show()
        compose.onNodeWithText("تم الحفظ").performTouchInput { slow(20, 0, release = false) }
        compose.mainClock.advanceTimeBy(20_000)
        compose.waitForIdle()
        assertNotNull(notice.current)
        pull { up() }
        assertNotNull(notice.current)
    }

    @Test
    fun undoAndTouchStillWork() {
        show()
        compose.onNodeWithText("تراجع").performClick()
        compose.mainClock.advanceTimeBy(600)
        assertEquals(1, undone)
        gone()
        show()
        compose.onNodeWithText("تم الحفظ").performClick()
        compose.mainClock.advanceTimeBy(600)
        gone()
        assertEquals(1, undone)
    }

    @Test
    fun aNewOneTakesThePlaceOfTheOld() {
        show()
        show("تم الحذف")
        compose.onNodeWithText("تم الحفظ").assertDoesNotExist()
        pull("تم الحذف") { slow(0, -110) }
        gone("تم الحذف")
        // وسحب الأول ينتهي بعد وصول الثاني: لا يأخذه معه
        show()
        compose.onNodeWithText("تم الحفظ").performTouchInput(flick(60, 0))
        compose.runOnIdle { notice.show("تمت الطباعة") }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals("تمت الطباعة", notice.current?.text)
        compose.onNodeWithText("تمت الطباعة").assertExists()
    }

    @Test
    fun insideWindowsThePullMovesTheNoticeAlone() {
        compose.runOnIdle { sheet = true }
        compose.waitForIdle()
        show()
        pull { slow(0, 150) }
        gone()
        compose.onNodeWithText("نافذة").assertExists()
        compose.runOnIdle { ask = true }
        compose.waitForIdle()
        show("تعذّر الحذف")
        pull("تعذّر الحذف") { slow(-150, 0) }
        gone("تعذّر الحذف")
        compose.onNodeWithText("متأكد؟").assertExists()
    }

    @Test
    fun screenReadersCanDismissIt() {
        show()
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)).performSemanticsAction(SemanticsActions.Dismiss)
        compose.mainClock.advanceTimeBy(600)
        gone()
    }
}
