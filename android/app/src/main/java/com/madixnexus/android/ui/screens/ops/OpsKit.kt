package com.madixnexus.android.ui.screens.ops

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme

/** أيقونة من اسمها في الخادم (أسماء Lucide بالشرطات) */
internal fun lucideIcon(name: String): ImageVector = when (name) {
    "banknote" -> Lucide.Banknote
    "trending-up" -> Lucide.TrendingUp
    "trending-down" -> Lucide.TrendingDown
    "ticket" -> Lucide.Ticket
    "activity" -> Lucide.Activity
    "clock" -> Lucide.Clock
    "users" -> Lucide.Users
    "router" -> Lucide.Router
    "user-cog" -> Lucide.UserCog
    "warehouse" -> Lucide.Warehouse
    "refresh-cw" -> Lucide.RefreshCw
    "wallet" -> Lucide.Wallet
    "receipt" -> Lucide.Receipt
    "percent" -> Lucide.Percent
    "wand-sparkles" -> Lucide.WandSparkles
    "log-in" -> Lucide.LogIn
    "hourglass" -> Lucide.Hourglass
    "package" -> Lucide.Package
    "package-plus" -> Lucide.PackagePlus
    "package-minus" -> Lucide.PackageMinus
    "database" -> Lucide.Database
    "timer" -> Lucide.Timer
    "smartphone" -> Lucide.Smartphone
    "circle-check" -> Lucide.CircleCheck
    "circle-x" -> Lucide.CircleX
    "wifi" -> Lucide.Wifi
    "wifi-off" -> Lucide.WifiOff
    "triangle-alert" -> Lucide.TriangleAlert
    "moon" -> Lucide.Moon
    "calendar-days" -> Lucide.CalendarDays
    "radio-tower" -> Lucide.RadioTower
    "network" -> Lucide.Network
    "cable" -> Lucide.Cable
    "plug" -> Lucide.Plug
    "zap" -> Lucide.Zap
    "wrench" -> Lucide.Wrench
    "sliders-horizontal" -> Lucide.SlidersHorizontal
    "undo-2" -> Lucide.Undo2
    else -> Lucide.ChartColumn
}

/** لون نغمة من الخادم (info, success, danger...) */
internal fun toneColor(p: Palette, tone: String): Color = when (tone) {
    "info" -> p.info
    "success" -> p.success
    "danger" -> p.danger
    "warning" -> p.warning
    "violet" -> p.violet
    else -> p.primary
}

/** شريط اختيار أفقي بشرائح؛ المختار ممتلئ بتدرج العلامة ويُمرَّر إليه تلقائياً */
@Composable
internal fun <T> Rail(
    items: List<T>,
    selected: (T) -> Boolean,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: ((T) -> ImageVector)? = null,
    small: Boolean = false,
) {
    val c = Theme.c
    val state = rememberLazyListState()
    val index = items.indexOfFirst(selected)
    LaunchedEffect(index) { if (index > 0) state.animateScrollToItem((index - 1).coerceAtLeast(0)) }
    LazyRow(modifier, state = state, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(items) { _, it ->
            val on = selected(it)
            Row(
                Modifier
                    .clip(ChipShape)
                    .background(if (on) c.brandBrush else SolidColor(c.surface))
                    .border(1.dp, if (on) Color.Transparent else c.stroke, ChipShape)
                    .pressable { onSelect(it) }
                    .padding(horizontal = if (small) 12.dp else 14.dp, vertical = if (small) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Icon(icon(it), null, tint = if (on) Color.White else c.textDim, modifier = Modifier.size(if (small) 14.dp else 16.dp))
                    Spacer(Modifier.width(7.dp))
                }
                Text(label(it), style = Theme.t.label, color = if (on) Color.White else c.text, maxLines = 1)
            }
        }
    }
}
