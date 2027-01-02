package com.madixnexus.desktop.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.ui.components.PageRefresh
import com.madixnexus.desktop.ui.components.Refreshable
import com.madixnexus.desktop.ui.theme.MadixTheme
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** تحديث الصفحات على الكمبيوتر: بـ F5، ولا تبقى دائرته معلّقة من لفّ العجلة */
@OptIn(ExperimentalTestApi::class)
@Window(400, 600)
class RefreshTest {

    @get:Rule
    val rule = WindowRule()

    private val spinning = SemanticsMatcher("دائرة التحديث") { it.config.getOrNullRange() == ProgressBarRangeInfo.Indeterminate }

    private fun androidx.compose.ui.semantics.SemanticsConfiguration.getOrNullRange() = if (SemanticsProperties.ProgressBarRangeInfo in this) this[SemanticsProperties.ProgressBarRangeInfo] else null

    private fun pixels() = rule.onRoot().captureToImage().let { i -> IntArray(i.width * i.height).also { i.readPixels(it) } }

    @Test
    fun theWheelAtTheTopLeavesNothingBehind() {
        var asked = 0
        var busy by mutableStateOf(false)
        rule.setContent {
            MadixTheme(ThemeMode.Light) {
                Refreshable(busy, { asked++ }, 60.dp) {
                    LazyColumn(Modifier.fillMaxSize().testTag("list")) { items(40) { Text("صف $it", Modifier.height(40.dp)) } }
                }
            }
        }
        rule.waitForIdle()
        val before = pixels()
        rule.onNodeWithTag("list").performMouseInput { moveTo(center); repeat(8) { scroll(-3f) } }
        rule.waitForIdle()
        assertArrayEquals(before, pixels())
        assertEquals(0, asked)
        // والتحديث الفعلي دائرته ظاهرة
        rule.runOnIdle { assertTrue(PageRefresh.run()) }
        assertEquals(1, asked)
        rule.mainClock.autoAdvance = false
        busy = true
        rule.mainClock.advanceTimeBy(600)
        rule.onNode(spinning).assertExists()
        busy = false
        rule.mainClock.advanceTimeBy(1200)
        rule.onNode(spinning).assertDoesNotExist()
    }

    @Test
    fun theKeyRefreshesThePageInFront() {
        val log = ArrayList<String>()
        var second by mutableStateOf(false)
        var still by mutableStateOf(false)
        rule.setContent {
            MadixTheme(ThemeMode.Light) {
                Refreshable(false, { log += "أ" }, 60.dp) { }
                if (second) Refreshable(false, { log += "ب" }, 60.dp) { }
                // معاينة تصميم ليست صفحة
                if (still) CompositionLocalProvider(LocalStill provides true) { Refreshable(false, { log += "معاينة" }, 60.dp) { } }
            }
        }
        rule.runOnIdle { PageRefresh.run() }
        second = true
        still = true
        rule.runOnIdle { PageRefresh.run() }
        second = false
        rule.runOnIdle { PageRefresh.run() }
        assertEquals(listOf("أ", "ب", "أ"), log)
    }

    @Test
    fun aPageWithNothingToRefreshIgnoresTheKey() {
        rule.setContent { MadixTheme(ThemeMode.Light) { Text("صفحة") } }
        rule.runOnIdle { assertFalse(PageRefresh.run()) }
    }
}
