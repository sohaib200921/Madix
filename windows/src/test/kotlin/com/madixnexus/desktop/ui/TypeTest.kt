package com.madixnexus.desktop.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.madixnexus.desktop.ui.theme.MadixTheme
import com.madixnexus.desktop.ui.theme.Type
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** العناوين العربية القصيرة تبقى على سطر واحد بكل أنماط النص (لا تنكسر «الشبكة» إلى «الشبك» ثم «ة») */
class TypeTest {

    @get:Rule val compose = createComposeRule()

    @Test
    fun arabicWordsStayOnOneLine() {
        val t = Type()
        val styles = listOf("hero" to t.hero, "display" to t.display, "title" to t.title, "heading" to t.heading, "number" to t.number, "bodyStrong" to t.bodyStrong)
        val words = listOf("الشبكة", "المشتركون", "المبيعات", "المزيد", "الإعدادات", "التقارير", "3ي 5س", "120 م")
        val lines = mutableMapOf<String, Int>()
        compose.setContent {
            MadixTheme {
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
