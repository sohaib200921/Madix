package com.madixnexus.android.ui.screens.ops

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.dots
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.data.Repo
import com.madixnexus.android.data.SubLookup
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.delay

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
    "sparkles" -> Lucide.Sparkles
    "layers" -> Lucide.Layers
    "user-x" -> Lucide.UserX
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

/** فلتر فعّال يُزال بلمسة */
@Composable
internal fun ClearChip(label: String, tint: Color, modifier: Modifier = Modifier, icon: ImageVector? = null, onClear: () -> Unit) {
    Row(
        modifier
            .clip(ChipShape)
            .background(tint.copy(alpha = 0.14f))
            .pressable(onClick = onClear)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = Theme.t.label, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(6.dp))
        Icon(Lucide.X, null, tint = tint, modifier = Modifier.size(14.dp))
    }
}

/** اسم وحدة القياس */
internal fun unitLabel(unit: String): String = when (unit) {
    "piece" -> "قطعة"
    "meter" -> "متر"
    "box" -> "علبة"
    "roll" -> "لفّة"
    else -> unit
}

/** معرّف المشترك: المختار من الاقتراحات، وإلا المطابق تماماً لما كُتب (اسم الدخول أو الهاتف) */
internal suspend fun Repo.subscriberId(text: String, picked: Long?, field: String = "subscriber"): Long? {
    if (picked != null) return picked
    val q = text.trim()
    if (q.isEmpty()) return null
    return subscriberLookup(q).items.firstOrNull { it.username.equals(q, ignoreCase = true) || it.phone == q }?.id
        ?: throw ApiException(422, "المشترك غير موجود.", mapOf(field to "المشترك غير موجود."))
}

/** حقل المشترك: اسم الدخول أو الهاتف، مع اقتراحات من الخادم أثناء الكتابة */
@Composable
internal fun SubscriberField(
    text: String,
    onText: (String) -> Unit,
    onPick: (SubLookup?) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "المشترك",
    error: String? = null,
) {
    val app = LocalApp.current
    val c = Theme.c
    var results by remember { mutableStateOf<List<SubLookup>>(emptyList()) }
    var chosen by remember { mutableStateOf<String?>(null) }
    var focused by remember { mutableStateOf(false) }
    // البحث أثناء الكتابة فقط: لا اقتراحات عند تعبئة الحقل من بيانات محفوظة
    LaunchedEffect(text, focused) {
        val q = text.trim()
        if (!focused || q.length < 2 || q == chosen) {
            results = emptyList()
            return@LaunchedEffect
        }
        delay(320)
        results = runCatching { app.repo.subscriberLookup(q).items }.getOrDefault(emptyList())
    }
    Column(modifier.fillMaxWidth()) {
        Field(
            text, { onText(it); onPick(null); chosen = null }, label,
            Modifier.onFocusChanged { focused = it.hasFocus }, icon = Lucide.User, ltr = true, error = error,
        )
        AnimatedVisibility(results.isNotEmpty()) {
            Column(
                Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surfaceHigh)
                    .border(1.dp, c.stroke, RoundedCornerShape(16.dp)),
            ) {
                val shown = results.take(6)
                shown.forEachIndexed { i, r ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .pressable(haptic = false) {
                                chosen = r.username
                                results = emptyList()
                                onText(r.username)
                                onPick(r)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Lucide.User, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.name.ifBlank { r.username }, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(r.username, r.phone?.takeIf { it.isNotBlank() }).dots(), style = Theme.t.caption, color = c.textDim, maxLines = 1)
                        }
                    }
                    if (i < shown.lastIndex) Hairline()
                }
            }
        }
    }
}

