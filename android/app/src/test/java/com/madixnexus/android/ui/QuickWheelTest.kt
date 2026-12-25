package com.madixnexus.android.ui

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
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.SearchR
import com.madixnexus.android.ui.screens.more.Module
import com.madixnexus.android.ui.shell.OrbSize
import com.madixnexus.android.ui.shell.QuickActions
import com.madixnexus.android.ui.theme.MadixTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val DockHeight = 140.dp

/** عجلة الاختصارات: لفة الإصبع تُخرج العناصر واحداً بعد آخر ومع كل منها هزة، ولا يختلط فيها اسم بعنصر آخر على أي هاتف */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w600dp-h900dp-xhdpi", application = android.app.Application::class)
class QuickWheelTest {

    @get:Rule val compose = createComposeRule()

    private val short = listOf("بيع", "فحص كرت", "توليد", "مشترك", "MikroTik", "بحث", "زيارة", "إعلان")
    private val long = listOf("العمولات والأهداف", "الدخول إلى الأجهزة", "النسخ الاحتياطي", "الانقطاعات", "الفواتير والعقود", "الأبراج والمواقع", "المدفوعات الإلكترونية", "إعدادات الهوتسبوت")

    private val felt = mutableListOf<HapticFeedbackType>()
    private val haptic = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            felt += hapticFeedbackType
        }
    }
    private var open by mutableStateOf(true)
    private val opened = mutableListOf<String>()

    private fun modules(names: List<String>) = names.map { Module(it, Lucide.Search, Color.Blue, SearchR) }

    private fun show(names: List<String>, side: LayoutDirection = LayoutDirection.Rtl) {
        compose.setContent {
            // الثيم يجعل الواجهة عربية: الاتجاه يُبدَّل داخله
            MadixTheme {
                CompositionLocalProvider(LocalHapticFeedback provides haptic, LocalLayoutDirection provides side) {
                    QuickActions(open, modules(names), DockHeight, onOpen = { opened += it.label }, onArrange = { opened += "تخصيص" }) { open = false }
                }
            }
        }
        compose.waitForIdle()
    }

    private val wheel get() = compose.onNodeWithContentDescription("الاختصارات")

    private fun top() = wheel.fetchSemanticsNode().config[SemanticsProperties.StateDescription]

    private fun visible(name: String) = compose.onAllNodesWithContentDescription(name).fetchSemanticsNodes().isNotEmpty()

    /** إصبع يدور حول الزر [degrees] درجة، والموجب مع عقارب الساعة، ثم يقف قبل أن يُرفع */
    private fun turn(degrees: Float) {
        fun TouchInjectionScope.at(part: Float): Offset {
            val a = Math.toRadians(degrees * (part - 0.5))
            val center = Offset(width / 2f, height - (DockHeight - OrbSize / 2).toPx())
            return center + Offset(sin(a).toFloat(), -cos(a).toFloat()) * 150.dp.toPx()
        }
        wheel.performTouchInput { down(at(0f)) }
        val steps = 24
        // إطاراً بعد آخر كما في الهاتف، فتصل كل هزة في وقتها
        for (i in 1..steps) {
            wheel.performTouchInput { moveTo(at(i / steps.toFloat()), 16) }
            compose.waitForIdle()
        }
        wheel.performTouchInput {
            repeat(12) { move(16) }
            up()
        }
        compose.waitForIdle()
    }

    @Test
    fun everyTurnBringsAnItemAndIsFelt() {
        show(short)
        assertEquals("بيع", top())
        assertTrue(felt.isNotEmpty())
        // يبدأ وحوله جيرانه، والباقي خلف الشريط
        listOf("بيع", "فحص كرت", "إعلان").forEach { assertTrue(it, visible(it)) }
        listOf("مشترك", "MikroTik", "بحث").forEach { assertFalse(it, visible(it)) }

        // العربية من اليمين: التالي على اليسار، ويصعد مع عقارب الساعة
        felt.clear()
        turn(130f)
        assertEquals("مشترك", top())
        assertEquals(List(3) { HapticFeedbackType.LongPress }, felt)
        assertTrue(visible("MikroTik"))
        assertFalse(visible("بيع"))

        // ثم رجوعاً، ولا أول لها ولا آخر
        felt.clear()
        turn(-170f)
        assertEquals("إعلان", top())
        assertEquals(4, felt.size)
        turn(40f)
        assertEquals("بيع", top())
        assertTrue(open)
        assertTrue(opened.isEmpty())
    }

    @Test
    fun leftToRightTurnsTheOtherWay() {
        show(short, LayoutDirection.Ltr)
        turn(-90f)
        assertEquals("توليد", top())
    }

    @Test
    fun fewItemsStopAtTheEnds() {
        show(short.take(3))
        assertEquals("فحص كرت", top())
        turn(170f)
        assertEquals("توليد", top())
        turn(170f)
        assertEquals("توليد", top())
        turn(-170f)
        turn(-170f)
        assertEquals("بيع", top())
        listOf("بيع", "فحص كرت", "توليد").forEach { assertTrue(it, visible(it)) }
    }

    @Test
    fun touchOpensAndOutsideCloses() {
        show(short)
        // اسم العنصر يفتحه كما تفتحه دائرته
        felt.clear()
        compose.onNodeWithText("فحص كرت").performClick()
        compose.waitForIdle()
        assertEquals(listOf("فحص كرت"), opened)
        assertFalse(open)
        assertTrue(felt.isEmpty())
        assertFalse(visible("بيع"))

        // ما لم يكتمل خروجه يأتي إلى الأعلى أولاً، ثم يُفتح
        open = true
        compose.waitForIdle()
        opened.clear()
        compose.onNodeWithContentDescription("توليد").performClick()
        compose.waitForIdle()
        assertTrue(opened.isEmpty())
        assertEquals("توليد", top())
        compose.onNodeWithContentDescription("توليد").performClick()
        compose.waitForIdle()
        assertEquals(listOf("توليد"), opened)

        open = true
        compose.waitForIdle()
        compose.onNodeWithContentDescription("تخصيص").performClick()
        compose.waitForIdle()
        assertEquals("تخصيص", opened.last())

        wheel.performTouchInput { click(Offset(width / 2f, 40f)) }
        compose.waitForIdle()
        assertFalse(open)
        assertFalse(visible("بيع"))
    }

    @Test
    fun nothingTouchesOnAnyPhone() {
        var width by mutableStateOf(360.dp)
        var height by mutableStateOf(760.dp)
        var names by mutableStateOf(short)
        var side by mutableStateOf(LayoutDirection.Rtl)
        var scale by mutableStateOf(1f)
        compose.setContent {
            MadixTheme {
                CompositionLocalProvider(LocalLayoutDirection provides side, LocalDensity provides Density(2f, scale)) {
                    Box(Modifier.requiredSize(width, height)) { QuickActions(true, modules(names), DockHeight, {}, {}, {}) }
                }
            }
        }
        fun round(case: String) {
            compose.waitForIdle()
            check(names, width, case)
            if (names.size > 1) for (i in names.indices) {
                wheel.performSemanticsAction(SemanticsActions.SetProgress) { val _ = it(i.toFloat()) }
                compose.waitForIdle()
                assertEquals("$case $i", names[i], top())
                check(names, width, "$case، الأعلى ${names[i]}")
            }
        }
        for (w in listOf(320.dp, 360.dp, 393.dp, 412.dp, 480.dp)) for (all in listOf(short, long)) for (n in listOf(1, 2, 4, 8)) for (dir in LayoutDirection.entries) {
            width = w
            names = all.take(n)
            side = dir
            round("$w $n $dir")
        }
        // خط أكبر، وهاتف قصير، وهاتف بالعرض
        side = LayoutDirection.Rtl
        width = 360.dp
        for (s in listOf(1.15f, 1.3f)) for (all in listOf(short, long)) {
            scale = s
            names = all
            round("خط $s")
        }
        scale = 1f
        width = 320.dp
        height = 520.dp
        round("هاتف قصير")
        width = 600.dp
        height = 360.dp
        round("بالعرض")
    }

    private fun check(names: List<String>, width: Dp, case: String) {
        val icons = names.filter(::visible).map { compose.onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot to it }
        val middle = wheel.fetchSemanticsNode().boundsInRoot
        val center = Offset(middle.center.x, middle.bottom - (DockHeight.value - OrbSize.value / 2) * 2)
        val top = center.y - icons.minOf { it.first.center.y }
        // أسماء ما علا عن الشريط؛ وما دونه بلا اسم ظاهر
        val named = icons.filter { (b, _) -> (center.y - b.center.y) / top > 0.5f }.map { it.second }
        val texts = named.map { compose.onNodeWithText(it).fetchSemanticsNode().boundsInRoot to it }
        val slack = 3f
        icons.forEachIndexed { i, (a, name) ->
            icons.drop(i + 1).forEach { (b, other) -> assertTrue("$case: $name / $other", hypot(a.center.x - b.center.x, a.center.y - b.center.y) >= (a.width + b.width) / 2) }
            texts.forEach { (t, other) -> if (other != name) assertTrue("$case: دائرة $name فوق اسم $other", gap(a.center, t) + slack >= a.width / 2) }
            assertTrue("$case: $name خارج الشاشة", a.left >= middle.center.x - width.value - slack && a.right <= middle.center.x + width.value + slack && a.top >= 0f)
        }
        texts.forEachIndexed { i, (a, name) ->
            texts.drop(i + 1).forEach { (b, other) ->
                val over = a.intersect(b)
                assertTrue("$case: $name / $other $over", over.width <= 2 * slack || over.height <= 2 * slack)
            }
        }
        val button = compose.onNodeWithContentDescription("تخصيص").fetchSemanticsNode().boundsInRoot
        texts.forEach { (a, name) -> assertTrue("$case: $name فوق زر التخصيص", gap(button.center, a) + slack >= button.width / 2) }
        icons.forEach { (a, name) -> assertTrue("$case: دائرة $name فوق زر التخصيص", hypot(button.center.x - a.center.x, button.center.y - a.center.y) >= (a.width + button.width) / 2) }
    }

    private fun gap(p: Offset, r: Rect): Float {
        val x = maxOf(r.left - p.x, 0f, p.x - r.right)
        val y = maxOf(r.top - p.y, 0f, p.y - r.bottom)
        return hypot(x, y)
    }
}
