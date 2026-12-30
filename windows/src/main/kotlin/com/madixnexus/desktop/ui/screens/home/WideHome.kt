package com.madixnexus.desktop.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.ui.components.FloodEnd
import com.madixnexus.desktop.ui.components.LocalPageWidth

// ---------------------------------------------------------------------
// الرئيسية في النافذة العريضة: أقسامها نفسها على عمودين أو ثلاثة بدل عمود واحد طويل
// ---------------------------------------------------------------------

/** أقل عرض للصفحة تتسع فيه لعمودين، ولثلاثة */
private val TwoColumns = 860.dp
private val ThreeColumns = 1480.dp

/** بين عمود وعمود، وبين بطاقة وبطاقة */
private val Between = 14.dp

/** أعمدة الرئيسية في صفحة بهذا العرض */
internal fun homeColumns(page: Dp): Int = when {
    page >= ThreeColumns -> 3
    page >= TwoColumns -> 2
    else -> 1
}

/** أقصى عرض لأقسام الرئيسية: على الشاشات الكبيرة جداً تتوسط بدل أن تتباعد */
internal val HomeMaxWidth = 2080.dp

/** أين يوضع كل قسم: العمود الأول أعرض، وفيه المتصلون والأجهزة */
private fun placeOf(key: Any?, columns: Int): Int = when (key) {
    "numbers", "money" -> 1
    "cards", "subs", "alerts" -> if (columns == 3) 2 else 1
    else -> 0
}

private class Sections : LazyListScope {
    val all = mutableListOf<Section>()

    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        all += Section(key, content)
    }

    override fun items(count: Int, key: ((index: Int) -> Any)?, contentType: (index: Int) -> Any?, itemContent: @Composable LazyItemScope.(index: Int) -> Unit) {
        repeat(count) { i -> item(key?.invoke(i)) { itemContent(i) } }
    }

    override fun stickyHeader(key: Any?, contentType: Any?, content: @Composable LazyItemScope.(Int) -> Unit) {
        val at = all.size
        item(key) { content(at) }
    }
}

private class Section(val key: Any?, val content: @Composable LazyItemScope.() -> Unit)

/**
 * أقسام [content] موزعة على [columns] أعمدة. و[crown]: للتصميم رأس ملوّن، فتبقى بطاقة المتصلين وأول قسم بعدها والتنبيهات بعرض الصفحة
 * لأن آخر الرأس وحافة الورقة يُحسبان منها.
 */
internal fun LazyListScope.spread(columns: Int, crown: Boolean, content: LazyListScope.() -> Unit) {
    if (columns < 2) return content()
    val all = Sections().apply(content).all
    val whole = if (crown) all.indexOfFirst { it.key == FloodEnd }.let { at -> all.take(at + 2) + all.drop(at + 2).takeWhile { it.key == "focus" || it.key == "platform" } } else emptyList()
    whole.forEach { s -> item(key = s.key) { s.content(this) } }
    val rest = all - whole.toSet()
    val piles = List(columns) { n -> rest.filter { placeOf(it.key, columns) == n } }.filter { it.isNotEmpty() }
    if (piles.isEmpty()) return
    item(key = "columns") {
        val row = this
        val room = LocalPageWidth.current.coerceAtMost(HomeMaxWidth) - PageMargins - Between * (piles.size - 1)
        val shares = piles.indices.map { if (it == 0) 1.36f else 1f }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Between)) {
            piles.forEachIndexed { i, pile ->
                val width = room * (shares[i] / shares.sum())
                CompositionLocalProvider(LocalPageWidth provides width) {
                    Column(Modifier.width(width), verticalArrangement = Arrangement.spacedBy(Between)) {
                        pile.forEach { s -> key(s.key) { s.content(row) } }
                    }
                }
            }
        }
    }
}

/** هامشا الصفحة معاً */
private val PageMargins = 32.dp
