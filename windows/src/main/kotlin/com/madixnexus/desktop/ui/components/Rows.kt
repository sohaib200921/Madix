package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Theme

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
    /** لون الصف كله لما يحتاج انتباهاً الآن */
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = Theme.c
    Glass(modifier.fillMaxWidth(), onClick = onClick, shape = TileShape, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp), tint = accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            when {
                leading != null -> { leading(); Spacer(Modifier.width(12.dp)) }
                icon != null -> { IconOrb(icon, tint); Spacer(Modifier.width(12.dp)) }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (meta != null) {
                    Spacer(Modifier.height(5.dp))
                    Chips(content = meta)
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
    Glass(modifier, onClick = onClick, shape = TileShape, padding = PaddingValues(14.dp)) {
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
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .glass(shape, if (on) Pane.Lit else Pane.Card, tint = if (on) tint else Color.Unspecified)
            .clip(shape)
            .then(if (on) Modifier.border(1.5.dp, c.mark(tint).copy(alpha = 0.72f), shape) else Modifier)
            .pressable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(8.dp))
        FitText(value, Theme.t.number, c.text)
        Text(label, style = Theme.t.caption, color = if (on) tint else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** باقة أو فئة تُختار من صف يُسحب: زجاج بمسحة من لونها، وعليه اسمها وسعرها، وعلامة زرقاء على المختارة */
@Composable
fun PickTile(name: String, value: String, foot: String, color: Color, on: Boolean, modifier: Modifier = Modifier, icon: ImageVector = Lucide.Ticket, enabled: Boolean = true, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .width(154.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .glass(shape, if (on) Pane.Lit else Pane.Card, tint = color, shade = false)
            .clip(shape)
            .then(if (on) Modifier.border(2.dp, c.primary, shape) else Modifier)
            .pressable(enabled = enabled, onClick = onClick)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, c.ink(color), size = 36.dp)
            Spacer(Modifier.weight(1f))
            if (on) Box(Modifier.size(24.dp).gleam(CircleShape, glow = 0.dp), contentAlignment = Alignment.Center) {
                Icon(Lucide.Check, null, tint = c.skin.ink, modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        FitText(name, Theme.t.bodyStrong, c.text)
        FitText(value, Theme.t.number, c.text)
        Spacer(Modifier.height(2.dp))
        Text(foot, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * شبكة من عمودين لبلاطات متساوية العرض. [fill] يمدّ آخر صف ناقص بلا فراغ بجانبه. [even] يوحّد ارتفاع بلاطات الصف حين يلتف نص إحداها؛
 * لا يصلح لبلاطة فيها شرائح تنزل إلى سطر جديد: حساب ارتفاعها المسبق يُسقط السطر الثاني.
 */
@Composable
fun <T> Grid(items: List<T>, columns: Int = 2, spacing: Int = 10, even: Boolean = false, fill: Boolean = false, cell: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing.dp)) {
        items.chunked(columns).forEach { row ->
            Row(if (even) Modifier.height(IntrinsicSize.Min) else Modifier, horizontalArrangement = Arrangement.spacedBy(spacing.dp)) {
                row.forEach { cell(it, if (even) Modifier.weight(1f).fillMaxHeight() else Modifier.weight(1f)) }
                if (!fill) repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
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
fun Chips(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** زر إجراء مدمج داخل البطاقات */
@Composable
fun ActionChip(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Theme.c.primary, enabled: Boolean = true) {
    Row(
        modifier
            .glass(ChipShape, Pane.Lit, tint = tint, shade = false)
            .clip(ChipShape)
            .pressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = Theme.t.label, color = tint, maxLines = 1)
    }
}

/** أزرار إجراءات دائرية من زجاج، اسم كل منها تحته (للشاشات التفصيلية). و[plate] شكلها حين تكون قطعاً بلون التصميم */
@Composable
fun ActionGrid(actions: List<Act>, columns: Int = 4, plate: Shape? = null) {
    val c = Theme.c
    Grid(actions, columns = columns, spacing = 8) { a, m ->
        val press = remember { MutableInteractionSource() }
        Column(
            m
                .clickable(press, null, enabled = a.enabled, onClick = a.onClick)
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(58.dp)
                    .sinks(press, a.enabled, scaleTo = 0.92f)
                    .graphicsLayer { alpha = if (a.enabled) 1f else 0.5f }
                    .then(if (plate != null) Modifier.iconPlate(a.tint, plate) else Modifier.glass(CircleShape, Pane.Round).clip(CircleShape))
                    .indication(press, ripple(color = c.primary)),
                contentAlignment = Alignment.Center,
            ) { Icon(a.icon, null, tint = if (a.enabled) a.tint else c.textFaint, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.height(8.dp))
            Text(a.label, style = Theme.t.label, color = if (a.enabled) c.text else c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis, autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = Theme.t.label.fontSize))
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
        "new" -> StatusStyle("جديد", if (p.skin.own) p.success else p.info)
        "sold" -> StatusStyle("مباع", p.violet)
        "active" -> StatusStyle("نشط", if (p.skin.own) p.primary else p.success)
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
