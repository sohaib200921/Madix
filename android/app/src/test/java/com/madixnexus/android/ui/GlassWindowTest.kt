package com.madixnexus.android.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DateDialog
import com.madixnexus.android.ui.components.Floor
import com.madixnexus.android.ui.components.LocalFloor
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.NoticeHost
import com.madixnexus.android.ui.components.NoticeState
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.theme.MadixTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** النوافذ الزجاجية: ما تحتها مموّه ما دامت مفتوحة، وتنبيهاتها تظهر فيها، ولمس ما حولها يغلقها */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi", application = android.app.Application::class)
class GlassWindowTest {

    @get:Rule val compose = createComposeRule()

    private val notice = NoticeState()
    private lateinit var page: Floor
    private lateinit var inside: Floor
    private var sheet by mutableStateOf(false)
    private var ask by mutableStateOf(false)
    private var beside by mutableStateOf(false)
    private var date by mutableStateOf(false)
    private var picked = ""

    @Before
    fun open() = compose.setContent {
        MadixTheme(ThemeMode.Light) {
            CompositionLocalProvider(LocalNotice provides notice) {
                Backdrop(above = { NoticeHost(notice) }) {
                    page = LocalFloor.current!!
                    if (sheet) {
                        Sheet("نافذة", { sheet = false }) {
                            inside = LocalFloor.current!!
                            Button("حذف", { ask = true })
                            if (ask) Confirm("متأكد؟", onDismiss = { ask = false }) { ask = false }
                        }
                    }
                    if (beside) Confirm("مفاتيح جديدة؟", onDismiss = { beside = false }) { beside = false }
                    if (date) DateDialog("2026-12-25", { picked = it; date = false }, { date = false })
                }
            }
        }
    }

    private fun change(block: () -> Unit) {
        compose.runOnIdle(block)
        compose.waitForIdle()
    }

    /** نافذة النص: الصفحة نفسها، أو النافذة التي فوقها */
    private fun windowOf(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().root
    private fun window(at: Int) = compose.onAllNodes(isRoot())[at].fetchSemanticsNode().root
    private fun open(text: String) = compose.onAllNodesWithText(text).assertCountEquals(1)
    private fun closed(text: String) = compose.onAllNodesWithText(text).assertCountEquals(0)

    @Test
    fun whatIsBehindAWindowIsHazedUntilItCloses() {
        assertEquals(0f, page.depth)
        change { sheet = true }
        assertEquals(1f, page.depth)
        assertEquals(0f, inside.depth)
        change { ask = true }
        assertEquals("النافذة السفلية خلف نافذة التأكيد", 1f, inside.depth)
        change { ask = false }
        assertEquals(0f, inside.depth)
        assertEquals("ما تزال خلف نافذتها", 1f, page.depth)
        change { sheet = false }
        assertEquals(0f, page.depth)
    }

    /** تأكيد كتبته الشاشة بجانب لوحتها لا داخلها */
    @Test
    fun aWindowOpenedByThePageHazesTheSheetUnderIt() {
        change { sheet = true }
        change { beside = true }
        assertEquals(1f, inside.depth)
        change { beside = false }
        assertEquals(0f, inside.depth)
        assertEquals(1f, page.depth)
        // تنغلق السفلية أولاً فتبقى الصفحة خلف التي فوقها
        change { beside = true }
        change { sheet = false }
        assertEquals(1f, page.depth)
        change { beside = false }
        assertEquals(0f, page.depth)
    }

    @Test
    fun noticeShowsInTheWindowOnTop() {
        change { sheet = true }
        change { notice.error("الاسم مطلوب") }
        assertSame(window(1), windowOf("الاسم مطلوب"))
        change { ask = true }
        change { notice.error("تعذّر الحذف") }
        assertSame(window(2), windowOf("تعذّر الحذف"))
        // أُغلقت النوافذ والتنبيه ما يزال قائماً: ينتقل إلى الصفحة
        change { ask = false; sheet = false }
        assertSame(window(0), windowOf("تعذّر الحذف"))
        change { notice.dismiss() }
        closed("تعذّر الحذف")
    }

    @Test
    fun noticeOfAFinishedWindowShowsOnThePage() {
        change { sheet = true }
        change { notice.show("تم الحفظ"); sheet = false }
        assertSame(window(0), windowOf("تم الحفظ"))
    }

    @Test
    fun touchingAroundADialogClosesIt() {
        change { sheet = true; ask = true }
        assertNotSame(windowOf("نافذة"), windowOf("متأكد؟"))
        compose.onNodeWithText("متأكد؟").performTouchInput { down(center); up() }
        open("متأكد؟")
        compose.onAllNodes(isRoot())[2].performTouchInput { down(Offset(center.x, 40f)); up() }
        closed("متأكد؟")
        open("نافذة")
    }

    @Test
    fun touchingAboveASheetClosesIt() {
        change { sheet = true }
        compose.onNodeWithText("نافذة").performTouchInput { down(center); up() }
        open("نافذة")
        compose.onAllNodes(isRoot())[1].performTouchInput { down(Offset(center.x, 40f)); up() }
        closed("نافذة")
        assertEquals(0f, page.depth)
    }

    @Test
    fun dateIsWrittenAndPickedAsInTheApp() {
        change { date = true }
        open("الجمعة")
        open("25 ديسمبر 2026")
        open("ديسمبر 2026")
        // اليوم يُنطق كاملاً لمن يستعمل قارئ الشاشة
        compose.onNodeWithText("السبت 12 ديسمبر 2026").performClick()
        open("السبت")
        compose.onNodeWithText("اختيار").performClick()
        compose.waitForIdle()
        assertEquals("2026-12-12", picked)
        assertEquals(0f, page.depth)
    }
}
