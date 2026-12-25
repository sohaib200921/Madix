package com.madixnexus.android.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import com.madixnexus.android.ui.theme.MadixTheme
import com.madixnexus.android.ui.theme.Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** العناوين العربية القصيرة تبقى على سطر واحد بكل أنماط النص (لا تنكسر «الشبكة» إلى «الشبك» ثم «ة») */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xxhdpi", application = android.app.Application::class)
class TypeTest {

    @get:Rule val compose = createComposeRule()

    @Test
    fun arabicWordsStayOnOneLine() {
        var styles = emptyList<Pair<String, TextStyle>>()
        val words = listOf("الشبكة", "المشتركون", "المبيعات", "المزيد", "الإعدادات", "التقارير", "3ي 5س", "120 م")
        val lines = mutableMapOf<String, Int>()
        compose.setContent {
            MadixTheme {
                val t = Theme.t
                styles = listOf("hero" to t.hero, "display" to t.display, "title" to t.title, "heading" to t.heading, "number" to t.number, "bodyStrong" to t.bodyStrong)
                Column {
                    styles.forEach { (name, style) ->
                        words.forEach { w -> Text(w, style = style, maxLines = 2, onTextLayout = { lines["$name · $w"] = it.lineCount }) }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(styles.size * words.size, lines.size)
        assertEquals(emptyMap<String, Int>(), lines.filterValues { it != 1 })
    }
}
