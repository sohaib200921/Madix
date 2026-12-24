package com.madixnexus.android.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.components.OrderSheet
import com.madixnexus.android.ui.theme.MadixTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لوحة الترتيب: السحب من المقبض، وأمرا «أعلى» و«أسفل» لقارئ الشاشة، والحفظ بالترتيب الجديد */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi", application = android.app.Application::class)
class OrderSheetTest {

    @get:Rule val compose = createComposeRule()

    private val saved = mutableStateOf<List<Long>?>(null)

    private fun show(count: Int = 4) = compose.setContent {
        MadixTheme(ThemeMode.Light) {
            OrderSheet("ترتيب الباقات", (1L..count).toList(), { it }, { "باقة $it" }, busy = false, onDismiss = {}) { saved.value = it }
        }
    }

    private fun save() = compose.onNodeWithText("حفظ الترتيب")

    @Test
    fun dragMovesTheRowAndSavesTheNewOrder() {
        show()
        save().assertIsNotEnabled()
        // الصف الأول إلى ما بعد الثالث
        compose.onNodeWithTag("grip:1", useUnmergedTree = true).performTouchInput {
            val row = height * 1.12f
            down(center)
            repeat(20) { moveBy(androidx.compose.ui.geometry.Offset(0f, row * 2.1f / 20)) }
            up()
        }
        compose.waitForIdle()
        save().assertIsEnabled().performClick()
        assertEquals(listOf(2L, 3L, 1L, 4L), saved.value)
    }

    @Test
    fun screenReaderMovesOneStep() {
        show(3)
        fun act(row: String, label: String) {
            val node = compose.onNodeWithText(row).fetchSemanticsNode()
            compose.runOnUiThread { node.config[SemanticsActions.CustomActions].first { it.label == label }.action() }
            compose.waitForIdle()
        }
        assertEquals(listOf("أسفل"), compose.onNodeWithText("باقة 1").fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label })
        act("باقة 3", "أعلى")
        act("باقة 1", "أسفل")
        save().performClick()
        assertEquals(listOf(3L, 1L, 2L), saved.value)
    }
}
