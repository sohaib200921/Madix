package com.madixnexus.android.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.ui.theme.Theme
import java.time.LocalDate

/** فاصل يوم في القوائم الزمنية: اليوم، أمس، أو التاريخ */
@Composable
fun DayHeader(at: String?, modifier: Modifier = Modifier, top: Dp = 6.dp) {
    val day = Fmt.parse(at)?.toLocalDate()
    val today = LocalDate.now()
    val label = when (day) {
        null -> "—"
        today -> "اليوم"
        today.minusDays(1) -> "أمس"
        else -> Fmt.date(at)
    }
    Text(label, style = Theme.t.label, color = Theme.c.textDim, modifier = modifier.padding(start = 4.dp, top = top, bottom = 8.dp))
}

/** معرّفات أول عنصر من كل يوم في قائمة مرتبة زمنياً، ليوضع فاصل اليوم فوقه */
fun <T> dayHeads(items: List<T>, id: (T) -> Long, at: (T) -> String?): Set<Long> {
    val firsts = mutableSetOf<Long>()
    var last: String? = null
    items.distinctBy(id).forEach { row ->
        val day = at(row)?.take(10)
        if (day != last) {
            firsts += id(row)
            last = day
        }
    }
    return firsts
}
