package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------
// قوائم البطاقات في النافذة العريضة: بطاقتان في السطر بدل بطاقة بعرض الصفحة كلها
// ---------------------------------------------------------------------

/** أقل عرض للمحتوى تتسع فيه بطاقتان متجاورتان */
private val TwoCards = 820.dp

/** بين بطاقة والتي بجانبها */
private val CellGap = 12.dp

internal fun cardColumns(content: Dp): Int = if (content >= TwoCards) 2 else 1

/** محتوى الصفحة ومعه عدد البطاقات التي يتسع لها السطر، وعرض البطاقة الواحدة */
internal class PageRows(rows: LazyListScope, content: Dp) : LazyListScope by rows {
    val columns = cardColumns(content)
    val width = (content - CellGap * (columns - 1)) / columns
}

/** سطر من القائمة: بطاقاته، وما يسبقها إن كانت أول يوم جديد */
internal fun <T> rowsOf(list: List<T>, columns: Int, starts: (T) -> Boolean): List<List<T>> {
    val rows = ArrayList<MutableList<T>>()
    for (x in list) {
        val last = rows.lastOrNull()
        if (last == null || last.size == columns || starts(x)) rows += mutableListOf(x) else last += x
    }
    return rows
}

/** بطاقات [list] على عرض الصفحة. [starts]: هذه أول بطاقات مجموعة جديدة (يوم)، و[head] عنوانها فوق سطرها */
fun <T> LazyListScope.cells(
    list: List<T>,
    key: (T) -> Any,
    starts: (T) -> Boolean = { false },
    head: @Composable (T) -> Unit = {},
    item: @Composable LazyItemScope.(T) -> Unit,
) {
    val page = this as? PageRows
    if (page == null || page.columns < 2) {
        items(list.size, key = { key(list[it]) }) { i ->
            val x = list[i]
            if (starts(x)) Column { head(x); item(x) } else item(x)
        }
        return
    }
    val rows = rowsOf(list, page.columns, starts)
    items(rows.size, key = { key(rows[it].first()) }) { i ->
        val cell = this
        val row = rows[i]
        Column(Modifier.fillMaxWidth()) {
            if (starts(row.first())) head(row.first())
            CompositionLocalProvider(LocalPageWidth provides page.width) {
                Row(horizontalArrangement = Arrangement.spacedBy(CellGap)) {
                    row.forEach { x -> key(key(x)) { Box(Modifier.weight(1f)) { cell.item(x) } } }
                    repeat(page.columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
