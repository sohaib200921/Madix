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
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.SearchR
import com.madixnexus.android.ui.screens.more.Module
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
import kotlin.math.hypot

/** قوس الاختصارات: هزة لكل عنصر عند وصوله، وأماكن لا يختلط فيها اسم بعنصر آخر على أي هاتف */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w600dp-h900dp-xhdpi", application = android.app.Application::class)
class QuickArcTest {

    @get:Rule val compose = createComposeRule()

    private val short = listOf("بيع", "فحص كرت", "توليد", "مشترك", "MikroTik", "بحث")
    private val long = listOf("العمولات والأهداف", "الدخول إلى الأجهزة", "النسخ الاحتياطي", "الانقطاعات", "الفواتير والعقود", "الأبراج والمواقع")

    private fun modules(names: List<String>) = names.map { Module(it, Lucide.Search, Color.Blue, SearchR) }

    @Test
    fun everyItemIsFelt() {
        val felt = mutableListOf<Pair<HapticFeedbackType, Long>>()
        val haptic = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                felt += hapticFeedbackType to compose.mainClock.currentTime
            }
        }
        var open by mutableStateOf(false)
        val opened = mutableListOf<String>()
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptic, LocalLayoutDirection provides LayoutDirection.Rtl) {
                MadixTheme { QuickActions(open, modules(short), 140.dp, onOpen = { opened += it.label }, onArrange = {}) { open = false } }
            }
        }
        compose.waitForIdle()
        assertTrue(felt.isEmpty())
        compose.onNodeWithContentDescription("بيع").assertDoesNotExist()

        open = true
        compose.waitForIdle()
        assertEquals(List(6) { HapticFeedbackType.LongPress }, felt.map { it.first })
        // متباعدة: كل هزة تُحسّ وحدها
        val gaps = felt.zipWithNext { a, b -> b.second - a.second }
        assertTrue("$gaps", gaps.all { it in 48L..96L })

        // الإغلاق بلا هزات، واسم العنصر يفتحه كما تفتحه دائرته
        felt.clear()
        compose.onNodeWithText("توليد").performClick()
        compose.waitForIdle()
        assertEquals(listOf("توليد"), opened)
        assertFalse(open)
        assertTrue(felt.isEmpty())
        compose.onNodeWithContentDescription("بيع").assertDoesNotExist()

        open = true
        compose.waitForIdle()
        assertEquals(6, felt.size)
    }

    @Test
    fun nothingTouchesOnAnyPhone() {
        var width by mutableStateOf(360.dp)
        var height by mutableStateOf(760.dp)
        var names by mutableStateOf(short)
        var side by mutableStateOf(LayoutDirection.Rtl)
        var scale by mutableStateOf(1f)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides side, LocalDensity provides Density(2f, scale)) {
                MadixTheme { Box(Modifier.requiredSize(width, height)) { QuickActions(true, modules(names), 140.dp, {}, {}, {}) } }
            }
        }
        for (w in listOf(320.dp, 360.dp, 393.dp, 412.dp, 480.dp)) for (all in listOf(short, long)) for (n in 1..6) for (dir in LayoutDirection.entries) {
            width = w
            names = all.take(n)
            side = dir
            check(all.take(n), w, "$w $n $dir")
        }
        // خط أكبر، وهاتف بالعرض
        side = LayoutDirection.Rtl
        width = 412.dp
        scale = 1.15f
        names = short
        check(short, width, "خط أكبر")
        scale = 1f
        width = 600.dp
        height = 360.dp
        names = long
        check(long, width, "بالعرض")
    }

    private fun check(names: List<String>, width: Dp, case: String) {
        compose.waitForIdle()
        // ما بين العناصر انتظار بلا حركة، فلا يكفي سكون الشاشة
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
        val icons = names.map { compose.onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot to it }
        val texts = names.map { compose.onNodeWithText(it).fetchSemanticsNode().boundsInRoot to it }
        val button = compose.onNodeWithContentDescription("تخصيص").fetchSemanticsNode().boundsInRoot
        val slack = 3f
        icons.forEachIndexed { i, (a, name) ->
            icons.drop(i + 1).forEach { (b, other) -> assertTrue("$case: $name / $other", hypot(a.center.x - b.center.x, a.center.y - b.center.y) >= a.width) }
            texts.forEach { (t, other) -> if (other != name) assertTrue("$case: دائرة $name فوق اسم $other", gap(a.center, t) + slack >= a.width / 2) }
        }
        texts.forEachIndexed { i, (a, name) ->
            texts.drop(i + 1).forEach { (b, other) ->
                val over = a.intersect(b)
                assertTrue("$case: $name / $other $over", over.width <= 2 * slack || over.height <= 2 * slack)
            }
            assertTrue("$case: $name فوق زر التخصيص", gap(button.center, a) + slack >= button.width / 2)
        }
        val span = icons.maxOf { it.first.right } - icons.minOf { it.first.left }
        assertTrue("$case: أعرض من الشاشة", span <= width.value * 2)
    }

    private fun gap(p: Offset, r: Rect): Float {
        val x = maxOf(r.left - p.x, 0f, p.x - r.right)
        val y = maxOf(r.top - p.y, 0f, p.y - r.bottom)
        return hypot(x, y)
    }
}
