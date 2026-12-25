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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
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
import com.madixnexus.android.ui.components.GlassBox
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.SkeletonList
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.TileShape
import com.madixnexus.android.ui.components.TimeUnits
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.UnitField
import com.madixnexus.android.ui.components.choice
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import com.madixnexus.android.ui.theme.over

// ---------------------------------------------------------------------
// الكرت في القوائم: مربع بلون حالته، ورقمه وباقته، وأهم معلومة عنه في الطرف
// ---------------------------------------------------------------------

/** المعلومة الأهم حسب حالة الكرت */
private fun noteOf(card: CardRow): String = when {
    card.disabled -> card.distributor?.let { Fmt.iso(it) } ?: Fmt.date(card.createdAt)
    card.status == "active" && card.expiresAt != null -> Fmt.until(card.expiresAt).let { if (it.startsWith("بعد ")) "متبقٍ ${it.removePrefix("بعد ")}" else it }
    card.status == "active" -> "استخدام ${Fmt.duration(card.usedSeconds)}"
    card.status == "expired" || card.status == "depleted" -> Fmt.date(card.expiresAt ?: card.lastLogin)
    card.password.isNotBlank() && card.password != card.username -> "كلمة المرور ${Fmt.ltr(card.password)}"
    card.status == "sold" && card.distributor != null -> Fmt.iso(card.distributor)
    else -> Fmt.date(card.createdAt)
}

/** كرت وحده في لوح زجاجي */
@Composable
fun CardItem(card: CardRow, onClick: () -> Unit) {
    GlassBox(Modifier.fillMaxWidth(), TileShape) { CardLine(card, onClick = onClick) }
}

/** سطر الكرت بلا سطح: داخل لوح القائمة. [line] خط يفصله عما فوقه */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CardLine(card: CardRow, selected: Boolean = false, selecting: Boolean = false, line: Boolean = false, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val c = Theme.c
    val haptic = LocalHapticFeedback.current
    val st = Status.card(c, card.status, card.disabled)
    val quiet = card.disabled || card.status == "expired" || card.status == "depleted"
    Box(Modifier.fillMaxWidth()) {
        if (line) Box(Modifier.align(Alignment.TopEnd).padding(start = 72.dp, end = 16.dp).fillMaxWidth().height(1.dp).background(c.stroke))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (selected) c.wash(c.primary, chip = true) else Color.Transparent)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick?.let { long -> { haptic.performHapticFeedback(HapticFeedbackType.LongPress); long() } },
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selecting) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(24.dp).clip(CircleShape).background(if (selected) c.primary else Color.Transparent)
                            .border(1.5.dp, if (selected) c.primary else c.strokeStrong, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { if (selected) Icon(Lucide.Check, null, tint = over(c.primary), modifier = Modifier.size(14.dp)) }
                }
            } else {
                IconOrb(Lucide.Ticket, if (quiet) c.textDim else st.color, size = 44.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        Fmt.ltr(card.username), style = Theme.t.bodyStrong.copy(fontSize = 15.5.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    card.shortCode?.let {
                        Spacer(Modifier.width(7.dp))
                        Text(Fmt.id(it), style = Theme.t.caption, color = c.textDim, maxLines = 1)
                    }
                    if (card.printed) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Lucide.Printer, "مطبوع", tint = c.textDim, modifier = Modifier.size(14.dp))
                    }
                    Spacer(Modifier.weight(0.001f).widthIn(min = 10.dp))
                }
                Spacer(Modifier.height(1.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (card.category.isNotBlank()) {
                        StatusDot(hex(card.color, c.primary), size = 7.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(card.category, style = Theme.t.label, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(st.label, style = Theme.t.label.copy(fontWeight = FontWeight.SemiBold), color = if (quiet) c.textDim else st.color, maxLines = 1)
                Spacer(Modifier.height(1.dp))
                Text(noteOf(card), style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 168.dp))
            }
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
                    OptionRow(cat.name, Fmt.money(cat.price, app.session.current.network?.currency ?: "₪"), hex(cat.color), picked == cat.id) { picked = cat.id }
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
    val ink = c.mark(color)
    Row(
        Modifier.fillMaxWidth().choice(on, color, RoundedCornerShape(16.dp)).pressable(haptic = false, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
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
            Modifier.size(22.dp).clip(mark).background(if (on) ink else Color.Transparent).border(1.5.dp, if (on) ink else c.strokeStrong, mark),
            contentAlignment = Alignment.Center,
        ) { if (on) Icon(Lucide.Check, null, tint = over(ink), modifier = Modifier.size(14.dp)) }
    }
}
