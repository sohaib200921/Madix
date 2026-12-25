package com.madixnexus.android.ui

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.screens.ops.IconTabs
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** سطر الفلاتر: الشريحة المختارة ظاهرة كاملة دائماً، والصفحة نفسها لا تتحرك */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi", application = android.app.Application::class)
class ChipTrackTest {

    @get:Rule val compose = createComposeRule()

    private val chosen = mutableStateOf("9")
    private val options = (1..9).map { "$it" to "الخيار $it" }

    private fun chips(direction: LayoutDirection) = compose.setContent {
        MadixTheme(ThemeMode.Light) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) { FilterChips(options, chosen.value, { chosen.value = it }) }
        }
    }

    private fun assertWhole(label: String) {
        compose.waitForIdle()
        val at = compose.onNodeWithText(label).getUnclippedBoundsInRoot()
        assertTrue("$label: ${at.left}..${at.right}", at.left >= 0.dp && at.right <= 360.dp)
    }

    private fun walk(direction: LayoutDirection) {
        chips(direction)
        assertWhole("الخيار 9")
        listOf("1", "5", "2", "8", "1").forEach { chosen.value = it; assertWhole("الخيار $it") }
    }

    @Test fun chosenChipIsVisibleInArabic() = walk(LayoutDirection.Rtl)

    @Test fun chosenChipIsVisibleInEnglish() = walk(LayoutDirection.Ltr)

    @Test
    fun thePageStaysWhereTheUserScrolledIt() {
        val list = LazyListState()
        val tabs = (1..7).map { Triple("$it", "التبويب $it", Lucide.Activity) }
        compose.setContent {
            MadixTheme(ThemeMode.Light) {
                LazyColumn(state = list) {
                    item { IconTabs(tabs, "6") {} }
                    items(60) { Text("سطر $it", Modifier.height(48.dp)) }
                }
            }
        }
        assertWhole("التبويب 6")
        // رجوع إلى أعلى القائمة ونصف التبويبات خارج الشاشة
        compose.runOnIdle { runBlocking { list.scrollToItem(30) } }
        compose.waitForIdle()
        compose.runOnIdle { runBlocking { list.scrollToItem(0, 30) } }
        compose.waitForIdle()
        assertEquals(0 to 30, list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset)
        assertWhole("التبويب 6")
    }
}
