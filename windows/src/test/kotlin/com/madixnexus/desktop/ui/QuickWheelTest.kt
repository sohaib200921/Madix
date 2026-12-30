package com.madixnexus.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseInjectionScope
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.compat.BackDispatcher
import com.madixnexus.desktop.compat.LocalBack
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.SearchR
import com.madixnexus.desktop.ui.screens.more.Module
import com.madixnexus.desktop.ui.shell.QuickActions
import com.madixnexus.desktop.ui.theme.MadixTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

/** عجلة الاختصارات: تدور بعجلة الفأرة وبالسحب وبالأسهم، وتفتح ما يُضغط، ولا يختلط فيها اسم بعنصر آخر في أي نافذة */
@OptIn(ExperimentalTestApi::class)
class QuickWheelTest {

    @get:Rule val compose = WindowRule()

    private val short = listOf("بيع", "فحص كرت", "توليد", "مشترك", "MikroTik", "بحث", "زيارة", "إعلان")
    private val long = listOf("العمولات والأهداف", "الدخول إلى الأجهزة", "النسخ الاحتياطي", "الانقطاعات", "الفواتير والعقود", "الأبراج والمواقع", "المدفوعات الإلكترونية", "إعدادات الهوتسبوت")

    private var open by mutableStateOf(true)
    private val opened = mutableListOf<String>()
    private val back = BackDispatcher()

    private fun show(names: List<String>, width: Dp = 1000.dp, height: Dp = 720.dp, scale: Float = 1f, side: LayoutDirection = LayoutDirection.Rtl) {
        val modules = names.map { Module(it, Lucide.Search, Color.Blue, SearchR) }
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(scale), LocalBack provides back) {
                MadixTheme {
                    CompositionLocalProvider(LocalLayoutDirection provides side) {
                        Box(Modifier.requiredSize(width, height)) {
                            QuickActions(open, modules, Offset(40f, 40f), onOpen = { opened += it.label }, onArrange = { opened += "تخصيص" }) { open = false }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private val wheel get() = compose.onNodeWithContentDescription("الاختصارات")
    private fun top() = wheel.fetchSemanticsNode().config[SemanticsProperties.StateDescription]

    private fun after(block: () -> Unit): String {
        block()
        compose.waitForIdle()
        return top()
    }

    private fun scroll(by: Float) = after { wheel.performMouseInput { moveTo(center); scroll(by) } }
    private fun press(key: Key) = after { wheel.performKeyInput { pressKey(key) } }

    @Test
    fun turnsWithTheMouseWheelAndTheArrows() {
        show(short)
        assertEquals("بيع", top())
        assertEquals("فحص كرت", scroll(1f))
        assertEquals("توليد", scroll(1f))
        assertEquals("فحص كرت", scroll(-1f))
        // العربية من اليمين: التالي على اليسار
        assertEquals("توليد", press(Key.DirectionLeft))
        assertEquals("فحص كرت", press(Key.DirectionRight))
        assertEquals("توليد", press(Key.DirectionDown))
        assertEquals("فحص كرت", press(Key.DirectionUp))
        assertEquals("بيع", press(Key.DirectionUp))
        // لا أول لها ولا آخر
        assertEquals("إعلان", press(Key.DirectionUp))
    }

    @Test
    fun theNextOneIsOnTheRightInEnglish() {
        show(short, side = LayoutDirection.Ltr)
        assertEquals("فحص كرت", press(Key.DirectionRight))
        assertEquals("بيع", press(Key.DirectionLeft))
    }

    /** الفأرة تدور حول الوسط [degrees] درجة، والموجب مع عقارب الساعة، ثم تقف قبل أن تُترك */
    private fun drag(degrees: Float) = after {
        fun MouseInjectionScope.at(part: Float): Offset {
            val a = Math.toRadians(degrees * (part - 0.5))
            return center + Offset(sin(a).toFloat(), -cos(a).toFloat()) * 170f
        }
        wheel.performMouseInput { moveTo(at(0f)); press() }
        for (i in 1..24) wheel.performMouseInput { moveTo(at(i / 24f), 16) }
        wheel.performMouseInput { repeat(12) { advanceEventTime(16); moveTo(at(1f), 0) }; release() }
    }

    @Test
    fun turnsWithADragAndOpensNothingByIt() {
        show(short)
        assertEquals("مشترك", drag(135f))
        assertEquals("بيع", drag(-135f))
        assertEquals(emptyList<String>(), opened)
        assertTrue(open)
    }

    @Test
    fun opensWhatIsPressed() {
        show(short)
        compose.onNodeWithContentDescription("مشترك").performClick()
        compose.waitForIdle()
        assertEquals(listOf("مشترك"), opened)
        assertFalse(open)
    }

    @Test
    fun enterOpensTheTopAndEscapeCloses() {
        show(short)
        press(Key.DirectionLeft)
        wheel.performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals(listOf("فحص كرت"), opened)
        assertFalse(open)
        open = true
        compose.waitForIdle()
        assertTrue(back.dispatch())
        compose.waitForIdle()
        assertFalse(open)
        wheel.assertDoesNotExist()
        assertFalse(back.dispatch())
    }

    @Test
    fun arrangingIsBelowTheCenter() {
        show(short)
        compose.onNodeWithText("تخصيص").performClick()
        assertEquals(listOf("تخصيص"), opened)
    }

    private fun clear(width: Int, height: Int, scale: Float) {
        for (names in listOf(long)) {
            show(names, width.dp, height.dp, scale)
            val room = Rect(0f, 0f, width * scale, height * scale)
            fun box(node: androidx.compose.ui.test.SemanticsMatcher) = compose.onNode(node, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            repeat(3) {
                val icons = names.associateWith { box(hasContentDescription(it)) }
                val words = names.associateWith { box(hasText(it)) } + ("تخصيص" to box(hasText("تخصيص")))
                val origin = wheel.fetchSemanticsNode().boundsInRoot.topLeft
                words.forEach { (a, r) ->
                    assertTrue("$a خارج نافذة $width×$height: $r", r.translate(-origin).let { it.left >= 0 && it.top >= 0 && it.right <= room.right && it.bottom <= room.bottom })
                    words.forEach { (b, q) -> if (a < b) assertFalse("$a فوق $b في $width×$height", r.deflate(1f).overlaps(q)) }
                    icons.forEach { (b, q) -> assertFalse("$a فوق أيقونة $b في $width×$height", r.deflate(1f).overlaps(q)) }
                }
                scroll(1f)
            }
        }
    }

    @Test fun namesStayClear() = clear(1000, 740, 1f)
    @Test fun namesStayClearInTheSmallestWindow() = clear(820, 560, 1f)
    @Test fun namesStayClearOnASharpScreen() = clear(660, 500, 1.5f)
}
