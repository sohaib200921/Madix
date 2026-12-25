package com.madixnexus.android.ui.screens.cards

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.CardRow
import com.madixnexus.android.data.Category
import com.madixnexus.android.data.RouterRow
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.DataUnits
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.SkeletonList
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TimeUnits
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.UnitField
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex

// ---------------------------------------------------------------------
// بطاقة الكرت في القوائم: تذكرة بفتحتين وخط قطع، وكعب جانبي للمعلومة الأهم
// ---------------------------------------------------------------------

/** شكل تذكرة: زوايا مستديرة وفتحتان نصف دائريتين عند خط القطع قبل الكعب */
class TicketShape(private val stub: Dp, private val radius: Dp = 20.dp, private val notch: Dp = 7.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { radius.toPx() }
        val n = with(density) { notch.toPx() }
        val cut = with(density) { stub.toPx() }
        val x = if (layoutDirection == LayoutDirection.Ltr) size.width - cut else cut
        val body = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))) }
        val holes = Path().apply {
            addOval(Rect(Offset(x, 0f), n))
            addOval(Rect(Offset(x, size.height), n))
        }
        return Outline.Generic(Path.combine(PathOperation.Difference, body, holes))
    }

    override fun equals(other: Any?) = other is TicketShape && other.stub == stub && other.radius == radius && other.notch == notch
    override fun hashCode() = (stub.value * 31 + radius.value) .hashCode() * 31 + notch.value.hashCode()
}

private val StubWidth = 96.dp

/** المعلومة الأهم في كعب التذكرة حسب حالة الكرت */
private fun stubOf(card: CardRow): Pair<String, String> = when {
    card.disabled -> "—" to "معطّل"
    card.status == "active" && card.expiresAt != null -> Fmt.until(card.expiresAt).removePrefix("بعد ") to "متبقٍ"
    card.status == "active" -> Fmt.duration(card.usedSeconds) to "استخدام"
    card.status == "expired" || card.status == "depleted" -> Fmt.date(card.expiresAt ?: card.lastLogin) to "انتهى"
    card.password.isNotBlank() && card.password != card.username -> card.password to "كلمة المرور"
    card.status == "sold" && card.distributor != null -> card.distributor to "مباع"
    else -> Fmt.date(card.createdAt) to "أُنشئ"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CardItem(card: CardRow, selected: Boolean = false, selecting: Boolean = false, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val c = Theme.c
    val haptic = LocalHapticFeedback.current
    val st = Status.card(c, card.status, card.disabled)
    val color = hex(card.color)
    val shape = remember { TicketShape(StubWidth) }
    val perforation = c.strokeStrong
    val (big, small) = stubOf(card)
    Row(
        Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(shape)
            .background(if (selected) c.primary.copy(alpha = 0.12f) else c.surface)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) c.primary else c.stroke, shape)
            .drawBehind {
                val cut = StubWidth.toPx()
                val x = if (layoutDirection == LayoutDirection.Ltr) size.width - cut else cut
                val gap = 7.dp.toPx() + 4.dp.toPx()
                drawLine(
                    perforation, Offset(x, gap), Offset(x, size.height - gap), strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                )
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick?.let { long -> { haptic.performHapticFeedback(HapticFeedbackType.LongPress); long() } },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(color))
        Spacer(Modifier.width(12.dp))
        if (selecting) {
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(if (selected) c.primary else Color.Transparent)
                    .border(1.5.dp, if (selected) c.primary else c.strokeStrong, CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (selected) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.username, style = Theme.t.mono.copy(fontSize = 17.sp, letterSpacing = 1.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                card.shortCode?.let {
                    Spacer(Modifier.width(8.dp))
                    Text("#$it", style = Theme.t.mono, color = c.textFaint, maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (card.category.isNotBlank()) Tag(card.category, color)
                Tag(st.label, st.color)
                if (card.printed) Icon(Lucide.Printer, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
            }
        }
        Column(Modifier.width(StubWidth).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(big, style = if (big.length > 9) Theme.t.label else Theme.t.heading, color = if (card.disabled) c.textFaint else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(small, style = Theme.t.caption, color = c.textFaint, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------------
// نوافذ الإجراءات المشتركة بين الكرت الواحد والإجراءات الجماعية
// ---------------------------------------------------------------------

@Stable
class ExtendState {
    var time by mutableStateOf("")
    var timeUnit by mutableStateOf("hour")
    var data by mutableStateOf("")
    var dataUnit by mutableStateOf("GB")
    var validity by mutableStateOf("")
    var validityUnit by mutableStateOf("day")
    val valid: Boolean get() = listOf(time, data, validity).any { (it.toDoubleOrNull() ?: 0.0) > 0 }
    fun body(): Map<String, Any?> = mapOf(
        "add_time" to time, "add_time_unit" to timeUnit,
        "add_data" to data, "add_data_unit" to dataUnit,
        "add_validity" to validity, "add_validity_unit" to validityUnit,
    )
}

@Composable
fun ExtendSheet(title: String, busy: Boolean, onDismiss: () -> Unit, onSubmit: (Map<String, Any?>) -> Unit) {
    val f = remember { ExtendState() }
    Sheet(title, onDismiss) {
        UnitField(f.time, { f.time = it }, "وقت إضافي", TimeUnits, f.timeUnit, { f.timeUnit = it }, icon = Lucide.Timer)
        Spacer(Modifier.height(12.dp))
        UnitField(f.data, { f.data = it }, "بيانات إضافية", DataUnits, f.dataUnit, { f.dataUnit = it }, icon = Lucide.Database)
        Spacer(Modifier.height(12.dp))
        UnitField(f.validity, { f.validity = it }, "صلاحية إضافية", TimeUnits.drop(1), f.validityUnit, { f.validityUnit = it }, icon = Lucide.CalendarClock)
        Spacer(Modifier.height(18.dp))
        Button("تمديد", { onSubmit(f.body()) }, Modifier.fillMaxWidth(), icon = Lucide.Hourglass, loading = busy, enabled = f.valid)
    }
}

@Composable
fun ReasonSheet(title: String, action: String, busy: Boolean, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    Sheet(title, onDismiss) {
        Field(reason, { reason = it }, "السبب", icon = Lucide.FileText, imeAction = ImeAction.Done, onDone = { onSubmit(reason.trim()) })
        Spacer(Modifier.height(16.dp))
        Button(action, { onSubmit(reason.trim()) }, Modifier.fillMaxWidth(), icon = Lucide.Ban, tone = Tone.Danger, loading = busy)
    }
}

@Composable
fun MoveSheet(title: String, busy: Boolean, onDismiss: () -> Unit, onSubmit: (Long) -> Unit) {
    val app = LocalApp.current
    var cats by remember { mutableStateOf<List<Category>?>(null) }
    var picked by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(Unit) { cats = runCatching { app.repo.categories().items }.getOrDefault(emptyList()) }
    Sheet(title, onDismiss) {
        val list = cats
        when {
            list == null -> SkeletonList(3, 58.dp)
            list.isEmpty() -> EmptyState(Lucide.Layers, "لا توجد فئات")
            else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { cat ->
                    OptionRow(cat.name, Fmt.amount(cat.price), hex(cat.color), picked == cat.id) { picked = cat.id }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button("نقل", { picked?.let(onSubmit) }, Modifier.fillMaxWidth(), icon = Lucide.ArrowRightLeft, loading = busy, enabled = picked != null)
    }
}

@Composable
fun PushSheet(title: String, busy: Boolean, onDismiss: () -> Unit, onSubmit: (List<Long>) -> Unit) {
    val app = LocalApp.current
    val c = Theme.c
    var routers by remember { mutableStateOf<List<RouterRow>?>(null) }
    var picked by remember { mutableStateOf(setOf<Long>()) }
    LaunchedEffect(Unit) { routers = runCatching { app.repo.routers().items }.getOrDefault(emptyList()) }
    Sheet(title, onDismiss) {
        val list = routers
        when {
            list == null -> SkeletonList(3, 58.dp)
            list.isEmpty() -> EmptyState(Lucide.Router, "لا توجد أجهزة")
            else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { r ->
                    val online = Status.router(c, r.status)
                    OptionRow(r.name, r.host ?: online.label, online.color, r.id in picked, multi = true) {
                        picked = if (r.id in picked) picked - r.id else picked + r.id
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button("رفع", { onSubmit(picked.toList()) }, Modifier.fillMaxWidth(), icon = Lucide.CloudUpload, loading = busy, enabled = picked.isNotEmpty())
    }
}

@Composable
fun ShortSheet(title: String, busy: Boolean, onDismiss: () -> Unit, onSubmit: (Map<String, Any?>) -> Unit) {
    var mode by remember { mutableStateOf("random") }
    var length by remember { mutableIntStateOf(6) }
    var start by remember { mutableStateOf("") }
    var withPass by remember { mutableStateOf(false) }
    var pass by remember { mutableIntStateOf(4) }
    var overwrite by remember { mutableStateOf(false) }
    Sheet(title, onDismiss) {
        ChoiceRow("الطريقة", listOf("random", "tail", "sequence"), mode, { ShortModes[it] ?: it }, { mode = it })
        Spacer(Modifier.height(12.dp))
        Stepper(length, { length = it }, "طول الرقم", min = 3, max = 16)
        if (mode == "sequence") {
            Spacer(Modifier.height(12.dp))
            Field(start, { v -> start = v.filter { it.isDigit() }.take(12) }, "البداية", icon = Lucide.Hash, keyboard = KeyboardType.Number, ltr = true)
        }
        Spacer(Modifier.height(12.dp))
        ToggleRow("كلمة مرور مختصرة", withPass, { withPass = it }, icon = Lucide.KeyRound)
        if (withPass) {
            Spacer(Modifier.height(12.dp))
            Stepper(pass, { pass = it }, "طول كلمة المرور", min = 3, max = 16)
        }
        Spacer(Modifier.height(10.dp))
        ToggleRow("استبدال الأرقام الحالية", overwrite, { overwrite = it }, icon = Lucide.RefreshCw)
        Spacer(Modifier.height(18.dp))
        Button("تخصيص", {
            onSubmit(
                mapOf(
                    "short_length" to length.coerceIn(3, 16), "short_mode" to mode,
                    "short_start" to start.takeIf { mode == "sequence" && it.isNotBlank() },
                    "short_password_length" to if (withPass) pass.coerceIn(3, 16) else 0,
                    "overwrite" to overwrite,
                ),
            )
        }, Modifier.fillMaxWidth(), icon = Lucide.Hash, loading = busy)
    }
}

val ShortModes = mapOf("random" to "عشوائي", "tail" to "آخر أرقام الاسم", "sequence" to "تسلسلي")

/** صف اختيار بلون ونقطة: لفئة أو جهاز */
@Composable
fun OptionRow(title: String, subtitle: String?, color: Color, on: Boolean, multi: Boolean = false, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (on) color.copy(alpha = 0.12f) else c.surfaceHigh)
            .border(if (on) 1.5.dp else 1.dp, if (on) color.copy(alpha = 0.7f) else c.stroke, shape)
            .pressable(haptic = false, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(color, size = 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) Text(subtitle, style = Theme.t.caption, color = c.textDim, maxLines = 1)
        }
        val mark = RoundedCornerShape(if (multi) 7.dp else 11.dp)
        Box(
            Modifier.size(22.dp).clip(mark).background(if (on) color else Color.Transparent).border(1.5.dp, if (on) color else c.strokeStrong, mark),
            contentAlignment = Alignment.Center,
        ) { if (on) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
    }
}
