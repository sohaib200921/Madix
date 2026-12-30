package com.madixnexus.desktop.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.ui.LocalStill
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.over

val CardShape = RoundedCornerShape(28.dp)
val TileShape = RoundedCornerShape(22.dp)
val ChipShape = RoundedCornerShape(50)

/** رأس صفحة التفاصيل ولوح الرئيسية الكبير: زاوية أوسع من البطاقات */
val HeroShape = RoundedCornerShape(34.dp)

/** بطاقة زجاجية فوق خلفية الجليد؛ وبداخل زجاج غيره طبقة شفافة فوقه. [tint] يصبغها بلون حالة */
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = CardShape,
    padding: PaddingValues = PaddingValues(16.dp),
    tint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val press = remember { MutableInteractionSource() }
    Column(
        modifier
            .then(if (onClick != null) Modifier.sinks(press) else Modifier)
            .glass(shape, tint = tint ?: Color.Unspecified)
            .clip(shape)
            .then(if (onClick != null) Modifier.tap(press, onClick = onClick) else Modifier)
            .padding(padding),
    ) {
        val column = this
        CompositionLocalProvider(LocalOnGlass provides true) { column.content() }
    }
}

/** لوح زجاجي بلا ترتيب لمحتواه، للأسطح التي ترتّب نفسها */
@Composable
fun GlassBox(modifier: Modifier = Modifier, shape: Shape = CardShape, pane: Pane = Pane.Card, tint: Color? = null, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.glass(shape, pane, tint ?: Color.Unspecified).clip(shape)) {
        val box = this
        CompositionLocalProvider(LocalOnGlass provides true) { box.content() }
    }
}

private val EndBubble = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
private val StartBubble = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)

/** فقاعة محادثة: رسالتي بلون التصميم ونص أبيض، وغيرها سطح كالبطاقات. [end] جهتها، وذيلها إليها */
@Composable
fun Modifier.bubble(mine: Boolean, end: Boolean = mine, tint: Color = Color.Unspecified): Modifier {
    val shape = if (end) EndBubble else StartBubble
    return if (mine) clip(shape).background(Brush.linearGradient(Theme.c.skin.said)) else glass(shape, tint = tint, shade = false).clip(shape)
}

/** نقطة حالة؛ النابضة للأجهزة المتصلة */
@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier, pulse: Boolean = false, size: Dp = 8.dp) {
    val dot = Theme.c.mark(color)
    if (!pulse || LocalStill.current) {
        Box(modifier.size(size).clip(CircleShape).background(dot))
        return
    }
    val t = rememberInfiniteTransition(label = "pulse")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "p")
    Box(modifier.size(size * 2.4f), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size * (1f + 1.4f * p))
                .clip(CircleShape)
                .background(dot.copy(alpha = 0.35f * (1f - p))),
        )
        Box(Modifier.size(size).clip(CircleShape).background(dot))
    }
}

/** شفافية صف توقّف أو أُلغي: يبهت كله ويبقى مقروءاً */
const val Faded = 0.72f

/** وسم صغير بلونه، ونصه بدرجة تُقرأ فوق الزجاج أياً كان اللون. [live] بنقطة نابضة بدل الأيقونة، و[solid] مصمت لما ينتظر رداً */
@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier, icon: ImageVector? = null, solid: Boolean = false, live: Boolean = false) {
    val c = Theme.c
    val fg = when {
        solid -> over(color)
        // أرضية الوسم في الداكن أفتح من البطاقة، فكلمته الصغيرة تحتاج تبايناً أعلى
        c.dark -> c.ink(color, 5.4f)
        else -> c.ink(lerp(color, c.text, 0.18f))
    }
    // فوق البطاقة لون شفاف، وعلى الصفحة نفسها حبة زجاج: موجات الخلفية تتغير تحتها
    val ground = when {
        solid -> Modifier.clip(ChipShape).background(color)
        LocalOnGlass.current -> Modifier.clip(ChipShape).background(c.wash(color, chip = true))
        else -> Modifier.glass(ChipShape, Pane.Round, tint = color, shade = false)
    }
    Row(
        modifier.then(ground).padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (live) StatusDot(c.live, pulse = true, size = 6.dp)
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(12.dp))
        Text(text, style = Theme.t.label, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = 6.dp, end = 2.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = Theme.t.title.copy(fontSize = 20.sp, lineHeight = 30.sp), color = Theme.c.text, modifier = Modifier.weight(1f))
        trailing?.invoke(this)
    }
}

/** سطر معلومة: تسمية وقيمة. القيمة تأخذ ما تحتاجه، وحين يضيق السطر تلتفان معاً فلا تُسحق التسمية */
@Composable
fun InfoRow(label: String, value: String?, modifier: Modifier = Modifier, mono: Boolean = false, valueColor: Color? = null, onClick: (() -> Unit)? = null) {
    Layout(
        content = {
            Text(label, style = Theme.t.body, color = Theme.c.textDim)
            Text(
                value?.takeIf { it.isNotBlank() }?.let { Fmt.iso(it) } ?: "—",
                style = if (mono) Theme.t.mono else Theme.t.bodyStrong,
                color = valueColor ?: Theme.c.text,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(vertical = 9.dp),
    ) { (name, text), space ->
        val room = (space.maxWidth - 12.dp.roundToPx()).coerceAtLeast(0)
        val nameWidth = name.maxIntrinsicWidth(space.maxHeight)
        val textWidth = text.maxIntrinsicWidth(space.maxHeight)
        val left = if (nameWidth + textWidth <= room) nameWidth else maxOf(minOf(nameWidth, room * 2 / 5), room - textWidth)
        val n = name.measure(Constraints(maxWidth = left))
        val t = text.measure(Constraints(maxWidth = room - left))
        val height = maxOf(n.height, t.height)
        layout(space.maxWidth, height) {
            n.placeRelative(0, (height - n.height) / 2)
            t.placeRelative(space.maxWidth - t.width, (height - t.height) / 2)
        }
    }
}

/** رقم في رأس صفحة: تسميته فوقه، وعرضه من السطر بقدر [weight] */
class Fact(val label: String, val value: String, val color: Color? = null, val weight: Float = 1f)

/** أرقام الرأس في سطر واحد، كل منها على طبقة زجاج أفتح من اللوح */
@Composable
fun Facts(items: List<Fact>, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { f ->
            Column(Modifier.weight(f.weight).fillMaxHeight().glass(shape, shade = false).padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(f.label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                FitText(f.value, Theme.t.bodyStrong.copy(fontSize = 15.5.sp), f.color ?: Theme.c.text)
            }
        }
    }
}

/** أرقام القسم في أعلاه، كل رقم بلونه وتسميته تحته. [live] مكان الرقم الذي يتغير الآن: بجانبه نقطة نابضة */
@Composable
fun Figures(vararg items: Triple<String, String, Color>, live: Int = -1) {
    val tight = items.size > 3
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(if (tight) 8.dp else 10.dp)) {
        items.forEachIndexed { i, (value, label, color) ->
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .glass(RoundedCornerShape(20.dp), Pane.Round)
                    .padding(horizontal = if (tight) 10.dp else 13.dp, vertical = 10.dp),
                // رقم صغّره ضيق مكانه لا يرفع تسميته عن جارتها
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FitText(value, Theme.t.number, color, Modifier.weight(1f, fill = false))
                    if (i == live) {
                        Spacer(Modifier.width(6.dp))
                        StatusDot(Theme.c.live, pulse = true, size = 6.dp)
                    }
                }
                Text(label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** شريط تنبيه: زجاج بمسحة من لونه، أيقونة ونص، وزر اختياري */
@Composable
fun Banner(icon: ImageVector, text: String, color: Color, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().glass(TileShape, tint = color, shade = false).padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = Theme.t.body, color = Theme.c.text, modifier = Modifier.weight(1f))
        if (action != null) {
            Spacer(Modifier.width(8.dp))
            action()
        }
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Theme.c.stroke))
}

/** شبكة معلومات من عمودين داخل بطاقة */
@Composable
fun InfoCard(rows: List<Pair<String, String?>>, modifier: Modifier = Modifier, title: String? = null) {
    Glass(modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
        if (title != null) {
            Text(title, style = Theme.t.heading, color = Theme.c.text, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        }
        rows.forEachIndexed { i, (k, v) ->
            InfoRow(k, v)
            if (i < rows.lastIndex) Hairline()
        }
    }
}

/** هامش الصفحة من الجانبين */
val PageSide = 16.dp

/** يمتد من حافة الشاشة إلى حافتها داخل قائمة لها هامش [side] */
fun Modifier.edgeToEdge(side: Dp = PageSide): Modifier = layout { measurable, constraints ->
    val extra = side.roundToPx()
    val wide = constraints.maxWidth + 2 * extra
    val p = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
    layout(constraints.maxWidth, p.height) { p.place(-extra, 0) }
}

/** تبويبات نصية فوق خط رفيع، وتحت المختار خط أزرق؛ تُسحب أفقياً إن لم تتسع */
@Composable
fun TextTabs(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, counts: Map<String, Int> = emptyMap()) {
    val c = Theme.c
    val track = rememberChipTrack(selected, options.size)
    Box(modifier.fillMaxWidth()) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(c.stroke))
        Row(Modifier.fillMaxWidth().sideScroll(track.scroll), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { (key, label) ->
                val on = key == selected
                val line by animateFloatAsState(if (on) 1f else 0f, label = "line")
                Row(
                    Modifier
                        .chipSpot(track, key)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        .clickable(role = Role.Tab) { onSelect(key) }
                        .drawBehind {
                            val w = size.width - 20.dp.toPx()
                            val h = 2.5.dp.toPx()
                            if (line > 0f) drawRoundRect(c.primary, Offset(10.dp.toPx() + w * (1 - line) / 2, size.height - h), Size(w * line, h), CornerRadius(h / 2))
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(label, style = Theme.t.bodyStrong.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium), color = if (on) c.text else c.textDim, maxLines = 1)
                    counts[key]?.let { Text(it.toString(), style = Theme.t.caption, color = c.textDim, maxLines = 1) }
                }
            }
        }
    }
}
