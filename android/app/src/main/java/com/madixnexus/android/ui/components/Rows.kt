package com.madixnexus.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme

/** صف قائمة زجاجي: أيقونة أو شارة، عنوان وتفاصيل، وعنصر جانبي */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tint: Color = Theme.c.primary,
    leading: (@Composable () -> Unit)? = null,
    meta: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = Theme.c
    Glass(modifier.fillMaxWidth(), onClick = onClick, shape = TileShape, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (accent != null) {
                Box(Modifier.width(3.dp).height(34.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                Spacer(Modifier.width(10.dp))
            }
            when {
                leading != null -> { leading(); Spacer(Modifier.width(12.dp)) }
                icon != null -> { IconOrb(icon, tint); Spacer(Modifier.width(12.dp)) }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (meta != null) {
                    Spacer(Modifier.height(5.dp))
                    Chips(meta)
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                trailing()
            }
        }
    }
}

/** قيمة جانبية: رقم كبير مع تسمية صغيرة */
@Composable
fun Trail(value: String, label: String? = null, color: Color = Theme.c.text) {
    Column(horizontalAlignment = Alignment.End) {
        FitText(value, Theme.t.heading, color)
        if (label != null) Text(label, style = Theme.t.caption, color = Theme.c.textFaint, maxLines = 1)
    }
}

/** رقم أو مبلغ في سطر واحد: يصغر حتى يظهر كاملاً بوحدته وعملته، فلا يُقطع منه شيء */
@Composable
fun FitText(value: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) = Text(
    value, modifier, color = color, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis,
    autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize),
)

/** بلاطة إحصائية للشبكات (Bento)، و[name] لقيمة هي اسم لا رقم */
@Composable
fun StatTile(icon: ImageVector, label: String, value: String, tint: Color, modifier: Modifier = Modifier, foot: String? = null, name: Boolean = false, onClick: (() -> Unit)? = null) {
    val c = Theme.c
    Glass(modifier, onClick = onClick, shape = TileShape, padding = PaddingValues(14.dp), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, tint, size = 32.dp)
            Spacer(Modifier.weight(1f))
            if (onClick != null) Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(12.dp))
        if (name) {
            Text(value, style = Theme.t.heading, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        } else {
            FitText(value, Theme.t.number, c.text)
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (foot != null) Text(foot, style = Theme.t.caption, color = tint, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** بلاطات إحصائية في صفوف، وبلاطات الصف الواحد بارتفاع واحد. الأخيرة المفردة في عمودين تأخذ عرض الصف */
@Composable
fun TileRows(tiles: List<@Composable (Modifier) -> Unit>, columns: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(columns).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
                if (columns > 2) repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** رقم في بلاطة صغيرة يصفّي القائمة تحته: أيقونته وقيمته وتسميته، وإطار بلونه حين يكون مختاراً */
@Composable
fun StatPill(icon: ImageVector, value: String, label: String, tint: Color, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(c.surface)
            .background(tint.copy(alpha = if (on) 0.20f else if (c.dark) 0.08f else 0.06f))
            .border(if (on) 1.5.dp else 1.dp, if (on) tint.copy(alpha = 0.7f) else c.stroke, shape)
            .pressable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(8.dp))
        FitText(value, Theme.t.number, c.text)
        Text(label, style = Theme.t.caption, color = if (on) tint else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** شبكة من عمودين لبلاطات متساوية */
@Composable
fun <T> Grid(items: List<T>, columns: Int = 2, spacing: Int = 10, cell: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.dp)) {
                row.forEach { cell(it, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * خط ملوّن بكامل ارتفاع المحتوى، يبعد [at] عن بدايته ويبدأ بعد [top] من أعلاه.
 * يُرسم خلف المحتوى ولا يوضع عموداً بجانبه: العمود يحتاج ارتفاعاً محسوباً سلفاً (IntrinsicSize)، وهذا يُسقط الشرائح التي تنزل إلى سطر جديد.
 */
fun Modifier.sideLine(color: Color, width: Dp, at: Dp = 0.dp, top: Dp = 0.dp): Modifier = drawBehind {
    val w = width.toPx()
    val y = top.toPx()
    drawRect(color, Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - at.toPx() - w else at.toPx(), y), Size(w, size.height - y))
}

/** شرائح صغيرة متتابعة */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** زر إجراء مدمج داخل البطاقات */
@Composable
fun ActionChip(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Theme.c.primary, enabled: Boolean = true) {
    Row(
        modifier
            .clip(ChipShape)
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.25f), ChipShape)
            .pressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = Theme.t.label, color = tint, maxLines = 1)
    }
}

/** شبكة أزرار إجراءات بأيقونات (للشاشات التفصيلية) */
@Composable
fun ActionGrid(actions: List<Act>, columns: Int = 4) {
    val c = Theme.c
    Grid(actions, columns = columns, spacing = 8) { a, m ->
        Column(
            m
                .clip(TileShape)
                .background(c.surface)
                .border(1.dp, c.stroke, TileShape)
                .pressable(enabled = a.enabled, onClick = a.onClick)
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconOrb(a.icon, a.tint, size = 44.dp, dim = !a.enabled)
            Spacer(Modifier.height(7.dp))
            Text(a.label, style = Theme.t.caption, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

data class Act(val label: String, val icon: ImageVector, val tint: Color, val enabled: Boolean = true, val onClick: () -> Unit)

/** رقم كبير مع تسمية: لرؤوس البطاقات */
@Composable
fun Figure(value: String, label: String, modifier: Modifier = Modifier, color: Color = Theme.c.text) {
    Column(modifier.widthIn(min = 60.dp)) {
        FitText(value, Theme.t.number, color)
        Text(label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------------
// الحالات: تسميات وألوان موحّدة
// ---------------------------------------------------------------------

data class StatusStyle(val label: String, val color: Color)

object Status {
    fun card(p: Palette, status: String, disabled: Boolean = false): StatusStyle = if (disabled) StatusStyle("معطّل", p.textFaint) else when (status) {
        "new" -> StatusStyle("جديد", p.info)
        "sold" -> StatusStyle("مباع", p.violet)
        "active" -> StatusStyle("نشط", p.success)
        "expired" -> StatusStyle("منتهي", p.danger)
        "depleted" -> StatusStyle("مستنفد", p.warning)
        else -> StatusStyle(status, p.textDim)
    }

    fun subscriber(p: Palette, state: String): StatusStyle = when (state) {
        "active" -> StatusStyle("فعّال", p.success)
        "expiring" -> StatusStyle("ينتهي قريباً", p.warning)
        "expired" -> StatusStyle("منتهي", p.danger)
        "suspended" -> StatusStyle("موقوف", p.textFaint)
        "new" -> StatusStyle("جديد", p.info)
        "online" -> StatusStyle("متصل", p.accent)
        "debt" -> StatusStyle("عليه دين", p.violet)
        else -> StatusStyle(state, p.textDim)
    }

    fun router(p: Palette, status: String): StatusStyle = when (status) {
        "online" -> StatusStyle("متصل", p.success)
        "offline" -> StatusStyle("غير متصل", p.danger)
        else -> StatusStyle("غير معروف", p.textFaint)
    }

    /** حالة خط الإنترنت كما في الموقع */
    fun line(p: Palette, state: String): StatusStyle = when (state) {
        "up" -> StatusStyle("يعمل", p.success)
        "degraded" -> StatusStyle("ضعيف", p.warning)
        "down" -> StatusStyle("منقطع", p.danger)
        else -> StatusStyle("لم يُفحص", p.textFaint)
    }

    /** جودة الرابط كما في الموقع */
    fun link(p: Palette, state: String): StatusStyle = when (state) {
        "good" -> StatusStyle("جيدة", p.success)
        "degraded" -> StatusStyle("متراجعة", p.danger)
        else -> StatusStyle("بلا قراءة", p.textFaint)
    }

    fun level(p: Palette, level: String): Color = when (level) {
        "success" -> p.success
        "warning", "warn" -> p.warning
        "danger", "bad", "crit", "critical" -> p.danger
        else -> p.info
    }

    fun job(p: Palette, status: String): StatusStyle = when (status) {
        "pending" -> StatusStyle("بالانتظار", p.textDim)
        "running" -> StatusStyle("قيد التنفيذ", p.info)
        "done" -> StatusStyle("مكتملة", p.success)
        "failed" -> StatusStyle("فشلت", p.danger)
        "cancelled" -> StatusStyle("ملغاة", p.textFaint)
        else -> StatusStyle(status, p.textDim)
    }

    fun task(p: Palette, status: String): StatusStyle = when (status) {
        "new" -> StatusStyle("جديدة", p.info)
        "in_progress" -> StatusStyle("قيد التنفيذ", p.warning)
        "done" -> StatusStyle("منتهية", p.success)
        "cancelled" -> StatusStyle("ملغاة", p.textFaint)
        else -> StatusStyle(status, p.textDim)
    }

    fun priority(p: Palette, priority: String): StatusStyle = when (priority) {
        "urgent" -> StatusStyle("عاجلة", p.danger)
        "high" -> StatusStyle("مرتفعة", p.warning)
        else -> StatusStyle("عادية", p.textDim)
    }

    fun sms(p: Palette, status: String): StatusStyle = when (status) {
        "queued" -> StatusStyle("بالانتظار", p.textDim)
        "sending" -> StatusStyle("قيد الإرسال", p.info)
        "done" -> StatusStyle("أُرسلت", p.success)
        "failed" -> StatusStyle("فشلت", p.danger)
        else -> StatusStyle(status, p.textDim)
    }

    fun power(p: Palette, state: String): StatusStyle = when (state) {
        "ok" -> StatusStyle("طبيعي", p.success)
        "warn" -> StatusStyle("منخفض", p.warning)
        "crit" -> StatusStyle("حرج", p.danger)
        "unsupported" -> StatusStyle("غير مدعوم", p.textFaint)
        else -> StatusStyle("لا قراءة", p.textFaint)
    }

    fun heat(p: Palette, state: String?): StatusStyle = when (state) {
        "ok" -> StatusStyle("طبيعية", p.success)
        "warn" -> StatusStyle("مرتفعة", p.warning)
        "crit" -> StatusStyle("خطرة", p.danger)
        else -> StatusStyle("لا قراءة", p.textFaint)
    }

    fun service(service: String): String = when (service) {
        "hotspot" -> "هوتسبوت"
        "ppp", "pppoe" -> "PPPoE"
        else -> service
    }
}

/** صفوف طويلة داخل لوحة: يظهر أولها، والباقي بضغطة */
@Composable
fun <T> FoldedRows(rows: List<T>, first: Int, row: @Composable (T) -> Unit) {
    var all by rememberSaveable { mutableStateOf(false) }
    val fold = rows.size > first + 2
    (if (all || !fold) rows else rows.take(first)).forEachIndexed { i, r ->
        if (i > 0) Hairline()
        row(r)
    }
    if (fold) {
        Spacer(Modifier.height(10.dp))
        Button(
            if (all) "عرض أقل" else "عرض الكل (${Fmt.int(rows.size)})", { all = !all }, Modifier.fillMaxWidth(),
            icon = if (all) Lucide.ChevronUp else Lucide.ChevronDown, tone = Tone.Neutral, height = 42.dp,
        )
    }
}
