package com.madixnexus.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.first
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private fun smoothPath(points: List<Offset>): Path {
    val p = Path()
    if (points.isEmpty()) return p
    p.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) {
        val a = points[i - 1]
        val b = points[i]
        val mx = (a.x + b.x) / 2f
        p.cubicTo(mx, a.y, mx, b.y, b.x, b.y)
    }
    return p
}

/** منحنى ينساب بين نقاطه ويمر بها كلها، ولا يعلو على أعلاها أو ينزل تحت أدناها (ميل فريتش-كارلسون) */
internal fun flowPath(points: List<Offset>): Path {
    val p = Path()
    if (points.isEmpty()) return p
    p.moveTo(points[0].x, points[0].y)
    if (points.size < 3) return p.also { for (q in points.drop(1)) it.lineTo(q.x, q.y) }
    val n = points.size
    val rise = FloatArray(n - 1) { (points[it + 1].y - points[it].y) / (points[it + 1].x - points[it].x).coerceAtLeast(0.001f) }
    val lean = FloatArray(n) { i ->
        when (i) {
            0 -> rise[0]
            n - 1 -> rise[n - 2]
            else -> if (rise[i - 1] * rise[i] <= 0f) 0f else 2f * rise[i - 1] * rise[i] / (rise[i - 1] + rise[i])
        }
    }
    for (i in 0 until n - 1) {
        val a = points[i]
        val b = points[i + 1]
        val third = (b.x - a.x) / 3f
        p.cubicTo(a.x + third, a.y + lean[i] * third, b.x - third, b.y - lean[i + 1] * third, b.x, b.y)
    }
    return p
}

/** يرسم من اليسار إلى اليمين دائماً: الزمن يتقدم مع اتجاه المحور حتى في الواجهة العربية */
@Composable
fun AreaChart(
    values: List<Double>,
    modifier: Modifier = Modifier,
    color: Color = Theme.c.primary,
    height: Dp = 140.dp,
    labels: List<String> = emptyList(),
    format: (Double) -> String = { it.toLong().toString() },
    baseline: Double? = null,
    threshold: Double? = null,
    thresholdColor: Color = Theme.c.danger,
    interactive: Boolean = true,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(values) { anim.snapTo(0f); anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    var touch by remember { mutableStateOf<Int?>(null) }
    val measurer = rememberTextMeasurer()
    val c = Theme.c
    val t = Theme.t
    val ink = c.mark(color)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .then(
                if (interactive && values.size > 1) Modifier
                    .pointerInput(values) {
                        detectHorizontalDragGestures(
                            onDragStart = { touch = idx(it.x, size.width.toFloat(), values.size) },
                            onDragEnd = { touch = null },
                            onDragCancel = { touch = null },
                        ) { change, _ -> touch = idx(change.position.x, size.width.toFloat(), values.size) }
                    }
                    .pointerInput(values) { detectTapGestures(onPress = { touch = idx(it.x, size.width.toFloat(), values.size); tryAwaitRelease(); touch = null }) }
                else Modifier,
            ),
    ) {
        if (values.size < 2) return@Canvas
        val top = 10.dp.toPx()
        val bottom = size.height - 6.dp.toPx()
        val lo = min(baseline ?: values.min(), threshold ?: Double.MAX_VALUE).coerceAtMost(values.min())
        val hi = max(values.max(), threshold ?: Double.MIN_VALUE)
        val range = (hi - lo).takeIf { it > 0 } ?: 1.0
        val stepX = size.width / (values.size - 1)
        val pts = values.mapIndexed { i, v -> Offset(i * stepX, (bottom - ((v - lo) / range * (bottom - top))).toFloat()) }
        // خطوط إرشاد أفقية خافتة
        for (g in 1..3) {
            val y = top + (bottom - top) * g / 4f
            drawLine(c.stroke, Offset(0f, y), Offset(size.width, y), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
        }
        if (threshold != null) {
            val y = (bottom - ((threshold - lo) / range * (bottom - top))).toFloat()
            drawLine(thresholdColor.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        }
        val line = smoothPath(pts)
        val fill = Path().apply {
            addPath(line)
            lineTo(pts.last().x, size.height)
            lineTo(pts.first().x, size.height)
            close()
        }
        clipRect(right = size.width * anim.value) {
            drawPath(fill, Brush.verticalGradient(listOf(ink.copy(alpha = 0.30f), ink.copy(alpha = 0f)), top, size.height))
            drawPath(line, ink.copy(alpha = 0.16f), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
            drawPath(line, ink, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
        }
        if (anim.value >= 1f) {
            val last = pts.last()
            drawCircle(ink.copy(alpha = 0.25f), 9.dp.toPx(), last)
            drawCircle(ink, 4.5.dp.toPx(), last)
            drawCircle(Color.White, 2.dp.toPx(), last)
        }
        touch?.let { i ->
            val p = pts[i]
            drawLine(c.textFaint, Offset(p.x, top), Offset(p.x, size.height), 1.dp.toPx())
            drawCircle(ink, 5.dp.toPx(), p)
            drawCircle(Color.White, 2.2.dp.toPx(), p)
            val label = (labels.getOrNull(i)?.let { "$it  ·  " } ?: "") + format(values[i])
            bubble(measurer, label, p, t.label.copy(color = c.text), c.raised, c.strokeStrong)
        }
    }
}

/**
 * رسم بطاقة الرئيسية: خط يلمع وتحته ضوؤه، وقيمة أعلى نقطة فوقها، وآخره «الآن» بنقطة بيضاء تنزل إلى المحور.
 * السحب الأفقي عليه يقرأ أي نقطة، والعمودي يبقى لتمرير الصفحة. يُرسم من اليسار إلى اليمين دائماً.
 */
@Composable
fun PulseChart(values: List<Double>, labels: List<String>, modifier: Modifier = Modifier, height: Dp = 152.dp, key: Any? = null, flow: Boolean = false, format: (Double) -> String) {
    val c = Theme.c
    val t = Theme.t
    val measurer = rememberTextMeasurer()
    // يظهر مرة لكل رسم، والتحديث الصامت يبدّل الخط بلا إعادة الحركة
    val anim = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    var touch by remember { mutableStateOf<Int?>(null) }
    val ink = c.skin.pulse
    val deep = ink.deep
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(values) {
                val room = size.width - PulseEnd.toPx()
                detectHorizontalDragGestures(onDragEnd = { touch = null }, onDragCancel = { touch = null }) { change, _ ->
                    if (values.size > 1) touch = idx(change.position.x.coerceIn(0f, room), room, values.size)
                }
            },
    ) {
        if (values.size < 2) return@Canvas
        val small = t.caption.copy(color = c.textDim)
        val axis = measurer.measure("0", small).size.height
        val floor = size.height - axis - 16.dp.toPx()
        val top = 36.dp.toPx()
        val right = size.width - PulseEnd.toPx()
        val hi = values.max()
        val lo = (values.min() - (hi - values.min()) * 0.3).coerceAtLeast(0.0)
        val range = (hi - lo).takeIf { it > 0 } ?: 1.0
        val low = floor - 14.dp.toPx()
        val pts = values.mapIndexed { i, v -> Offset(right * i / (values.size - 1), if (hi <= lo) low else (low - (v - lo) / range * (low - top)).toFloat()) }
        val line = if (flow) flowPath(pts) else smoothPath(pts)
        val fill = Path().apply {
            addPath(line)
            lineTo(right, floor)
            lineTo(0f, floor)
            close()
        }
        val now = pts.last()
        clipRect(right = if (anim.value >= 1f) size.width else right * anim.value) {
            val tint = ink.fill
            drawPath(fill, Brush.verticalGradient(listOf(tint.copy(alpha = 0.30f), tint.copy(alpha = 0f)), pts.minOf { it.y }, floor))
            // ضوء الخط ينزل قليلاً تحته
            translate(top = 5.dp.toPx()) {
                drawPath(line, tint.copy(alpha = 0.08f), style = Stroke(11.dp.toPx(), cap = StrokeCap.Round))
                drawPath(line, tint.copy(alpha = 0.10f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            }
            drawPath(line, Brush.horizontalGradient(ink.line, 0f, right), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        }
        fun note(text: String, x: Float, y: Float, style: TextStyle, edge: Float = 12.dp.toPx()): Float {
            val l = measurer.measure(text, style, maxLines = 1)
            val at = (x - l.size.width / 2f).coerceIn(edge, (size.width - edge - l.size.width).coerceAtLeast(edge))
            drawText(l, topLeft = Offset(at, y))
            return at
        }
        val base = size.height - axis - 4.dp.toPx()
        // الساعات تحت الرسم، وما يزاحم «الآن» لا يُكتب
        val nowX = note("الآن", now.x, base, small.copy(color = c.text, fontWeight = FontWeight.SemiBold))
        var free = 14.dp.toPx()
        for (k in 0..3) {
            val i = ((values.size - 1) * (0.10f + 0.225f * k)).roundToInt()
            val text = labels.getOrNull(i) ?: continue
            val w = measurer.measure(text, small).size.width
            val x = pts[i].x.coerceAtLeast(free + w / 2f)
            if (x + w / 2 + 10.dp.toPx() > nowX) break
            note(text, x, base, small)
            free = x + w / 2 + 12.dp.toPx()
        }
        if (anim.value < 1f) return@Canvas
        drawLine(deep.copy(alpha = 0.45f), Offset(now.x, now.y + 7.dp.toPx()), Offset(now.x, floor), 1.dp.toPx())
        drawCircle(deep.copy(alpha = 0.18f), 11.dp.toPx(), now)
        drawCircle(ink.core, 7.5.dp.toPx(), now)
        drawCircle(deep, 4.6.dp.toPx(), now)
        val strong = t.label.copy(color = c.text, fontWeight = FontWeight.SemiBold)
        val i = touch?.takeIf { it < pts.size }
        if (i != null) {
            val p = pts[i]
            drawLine(c.strokeStrong, Offset(p.x, top - 8.dp.toPx()), Offset(p.x, floor), 1.dp.toPx())
            drawCircle(ink.core, 5.5.dp.toPx(), p)
            drawCircle(deep, 5.5.dp.toPx(), p, style = Stroke(2.2.dp.toPx()))
            bubble(measurer, (labels.getOrNull(i)?.let { "$it  ·  " } ?: "") + format(values[i]), p, t.label.copy(color = c.text), c.raised, c.strokeStrong, BubbleSide)
        } else if (hi > values.min()) {
            val p = pts[values.indexOf(hi)]
            if (p != now) {
                drawCircle(ink.core, 3.6.dp.toPx(), p)
                drawCircle(deep, 3.6.dp.toPx(), p, style = Stroke(1.8.dp.toPx()))
            }
            val high = measurer.measure("0", strong).size.height
            note(format(hi), p.x, p.y - high - (if (p == now) 12 else 7).dp.toPx(), strong)
        }
    }
}

/**
 * رسم بطاقة الرئيسية أعمدةً من الصفر: آخرها «الآن» بلون الكتابة وقيمته فوقه، وما قبله باهت.
 * و[capsules]: كل عمود يمتلئ داخل أنبوبه، والقيمة فوق آخرها في فقاعة.
 * السحب الأفقي عليه يقرأ أي عمود، والقراءات الكثيرة تُجمع حتى يبقى لكل عمود عرضه. يُرسم من اليسار إلى اليمين دائماً.
 */
@Composable
fun PulseBars(values: List<Double>, labels: List<String>, modifier: Modifier = Modifier, height: Dp = 152.dp, key: Any? = null, capsules: Boolean = false, format: (Double) -> String) {
    val c = Theme.c
    val t = Theme.t
    val measurer = rememberTextMeasurer()
    val anim = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val bars = remember(values, labels, capsules) { barsOf(values, labels, if (capsules) MostCapsules else MostBars) }
    var touch by remember { mutableStateOf<Int?>(null) }
    val ink = c.skin.pulse
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(bars) {
                val edge = BarEdge.toPx()
                detectHorizontalDragGestures(onDragEnd = { touch = null }, onDragCancel = { touch = null }) { change, _ ->
                    if (bars.isNotEmpty()) touch = ((change.position.x - edge) / (size.width - 2 * edge) * bars.size).toInt().coerceIn(0, bars.lastIndex)
                }
            },
    ) {
        if (bars.size < 2) return@Canvas
        val small = t.caption.copy(color = c.textDim)
        val strong = t.label.copy(color = c.text, fontWeight = FontWeight.SemiBold)
        val axis = measurer.measure("0", small).size.height
        val floor = size.height - axis - 10.dp.toPx()
        val top = measurer.measure("0", strong).size.height + 14.dp.toPx()
        val edge = BarEdge.toPx()
        val hi = bars.maxOf { it.value }.takeIf { it > 0 } ?: 1.0
        val step = (size.width - 2 * edge) / bars.size
        val gap = if (capsules) maxOf(step * 0.42f, step - 18.dp.toPx()) else (step * 0.28f).coerceIn(2.dp.toPx(), 6.dp.toPx())
        val round = CornerRadius(if (capsules) (step - gap) / 2 else minOf(4.dp.toPx(), (step - gap) / 2))
        fun center(i: Int) = edge + step * (i + 0.5f)
        fun rise(i: Int) = ((bars[i].value / hi).toFloat() * (floor - top)).coerceAtLeast(if (capsules) step - gap else 3.dp.toPx())
        val at = touch?.takeIf { it < bars.size }
        bars.indices.forEach { i ->
            val h = rise(i) * anim.value
            val left = center(i) - (step - gap) / 2
            val lit = i == (at ?: bars.lastIndex)
            if (capsules) {
                val wide = step - gap
                drawRoundRect(ink.fill.copy(alpha = 0.16f), Offset(left, top), Size(wide, floor - top), round)
                val tall = maxOf(h, wide * anim.value)
                drawRoundRect(if (lit) SolidColor(ink.deep) else Brush.verticalGradient(listOf(ink.fill, ink.from), floor - tall, floor), Offset(left, floor - tall), Size(wide, tall), round)
                return@forEach
            }
            val bar = Path().apply { addRoundRect(RoundRect(Rect(left, floor - h, left + step - gap, floor), topLeft = round, topRight = round)) }
            drawPath(bar, if (lit) ink.deep else ink.fill)
        }
        fun note(text: String, x: Float, y: Float, style: TextStyle): ClosedFloatingPointRange<Float> {
            val l = measurer.measure(text, style, maxLines = 1)
            val from = (x - l.size.width / 2f).coerceIn(edge / 2, (size.width - edge / 2 - l.size.width).coerceAtLeast(edge / 2))
            drawText(l, topLeft = Offset(from, y))
            return from..from + l.size.width
        }
        // الساعات تحت أعمدتها، وما يزاحم «الآن» أو ما قبله لا يُكتب
        val base = size.height - axis - 3.dp.toPx()
        val now = note("الآن", center(bars.lastIndex), base, small.copy(color = c.text, fontWeight = FontWeight.SemiBold))
        val space = 10.dp.toPx()
        var free = 0f
        for (k in 0..3) {
            val i = (bars.size * (0.055f + 0.25f * k)).roundToInt().coerceAtMost(bars.lastIndex)
            val text = bars[i].label
            val w = measurer.measure(text, small).size.width
            val x = center(i).coerceAtLeast(maxOf(edge, free) + w / 2f)
            if (text.isEmpty() || x + w / 2 + space > now.start) continue
            free = note(text, x, base, small).endInclusive + space
        }
        if (anim.value < 1f) return@Canvas
        if (at == null && capsules) bubble(measurer, format(bars.last().value), Offset(center(bars.lastIndex), floor - rise(bars.lastIndex)), t.label.copy(color = ink.core, fontWeight = FontWeight.Bold), ink.deep, Color.Transparent, BubbleSide)
        else if (at == null) note(format(bars.last().value), center(bars.lastIndex), floor - rise(bars.lastIndex) - top + 9.dp.toPx(), strong)
        else bubble(measurer, bars[at].label.let { if (it.isEmpty()) "" else "$it  ·  " } + format(bars[at].value), Offset(center(at), floor - rise(at)), t.label.copy(color = c.text), c.raised, c.strokeStrong, BubbleSide)
    }
}

/** ما بين فقاعة القيمة وحافة البطاقة */
private val BubbleSide = 9.dp

/** ما بين الأعمدة وحافتي البطاقة */
private val BarEdge = 20.dp

/** أكثر ما يُرسم من الأعمدة: 24 ساعة تقع على 25 ساعة من ساعات اليوم، فلا يتبدّل عددها بين ساعة وأخرى */
private const val MostBars = 25

/** الأنابيب أعرض: ساعتان في كل واحد */
private const val MostCapsules = 13

internal class Bar(val value: Double, val label: String)

/** أعمدة الرسم: كل عمود متوسط ما جُمع فيه وباسم أوله، وآخرها القراءة الأخيرة وحدها */
internal fun barsOf(values: List<Double>, labels: List<String>, most: Int = MostBars): List<Bar> {
    if (values.size < 2) return emptyList()
    val before = values.lastIndex
    val each = (before + most - 2) / (most - 1)
    // الناقص في أول المدة لا في آخرها
    val short = before % each
    val starts = (if (short > 0) listOf(0) else emptyList()) + (short until before step each)
    return starts.mapIndexed { i, from ->
        val to = starts.getOrElse(i + 1) { before }
        Bar(values.subList(from, to).average(), labels.getOrElse(from) { "" })
    } + Bar(values.last(), labels.getOrElse(before) { "" })
}

/** ما يبقى بعد نقطة «الآن» حتى حافة البطاقة */
private val PulseEnd = 34.dp

private fun idx(x: Float, w: Float, n: Int): Int = ((x / w) * (n - 1)).toInt().coerceIn(0, n - 1).let {
    // تقريب لأقرب نقطة
    val exact = (x / w) * (n - 1)
    if (exact - it > 0.5f && it < n - 1) it + 1 else it
}

/** فقاعة القيمة فوق نقطتها، ولا تلامس حافة الرسم: [side] ما يبقى بينهما، ورسم الرئيسية يمتد إلى حافتي بطاقته */
private fun DrawScope.bubble(measurer: TextMeasurer, text: String, at: Offset, style: TextStyle, bg: Color, border: Color, side: Dp = 0.dp) {
    val layout = measurer.measure(text, style)
    val padH = 10.dp.toPx()
    val padV = 6.dp.toPx()
    val w = layout.size.width + padH * 2
    val h = layout.size.height + padV * 2
    val inset = minOf(side.toPx(), (size.width - w) / 2)
    val x = (at.x - w / 2).coerceIn(inset, size.width - w - inset)
    val y = 0f
    drawRoundRect(bg, Offset(x, y), Size(w, h), CornerRadius(h / 2))
    drawRoundRect(border, Offset(x, y), Size(w, h), CornerRadius(h / 2), style = Stroke(1.dp.toPx()))
    drawText(layout, topLeft = Offset(x + padH, y + padV))
}

@Composable
fun Sparkline(values: List<Double>, modifier: Modifier = Modifier, color: Color = Theme.c.primary, strokeWidth: Dp = 2.dp) {
    val ink = Theme.c.mark(color)
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val lo = values.min()
        val hi = values.max()
        val range = (hi - lo).takeIf { it > 0 } ?: 1.0
        val stepX = size.width / (values.size - 1)
        val pts = values.mapIndexed { i, v -> Offset(i * stepX, (size.height - ((v - lo) / range * size.height * 0.9) - size.height * 0.05).toFloat()) }
        val line = smoothPath(pts)
        val fill = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(fill, Brush.verticalGradient(listOf(ink.copy(alpha = 0.22f), ink.copy(alpha = 0f))))
        drawPath(line, ink, style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round))
    }
}

/** موجة تملأ أسفل بطاقتها من حافة إلى حافة: خط يومها ولونه يخفّ تحته. تُرسم من اليسار إلى اليمين، ولا شيء بلا قراءات */
@Composable
fun DayWave(values: List<Double>, modifier: Modifier = Modifier, color: Color = Theme.c.skin.pulse.fill, line: Color = Theme.c.skin.pulse.deep) {
    val shown by animateFloatAsState(if (values.size > 1) 1f else 0f, tween(500), label = "wave")
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val hi = values.max()
        val lo = values.min()
        val top = 4.dp.toPx()
        // جهاز ثابت العدد خطه في الوسط، والصفر أسفل البطاقة
        val range = (hi - lo).takeIf { it > 0 }
        val low = size.height * 0.72f
        val pts = values.mapIndexed { i, v -> Offset(size.width * i / (values.size - 1), if (range == null) (top + low) / 2 else (low - (v - lo) / range * (low - top)).toFloat()) }
        val path = flowPath(pts)
        val fill = Path().apply {
            addPath(path)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.34f), color.copy(alpha = 0.04f)), 0f, size.height), alpha = shown)
        drawPath(path, line, alpha = shown, style = Stroke(2.dp.toPx()))
    }
}

/** أعمدة بزوايا مستديرة تنمو عند الظهور */
@Composable
fun BarChart(
    values: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    color: Color = Theme.c.primary,
    height: Dp = 150.dp,
    highlightLast: Boolean = true,
    format: (Double) -> String = { it.toLong().toString() },
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(values) { anim.snapTo(0f); anim.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val measurer = rememberTextMeasurer()
    val c = Theme.c
    val t = Theme.t
    var touch by remember { mutableStateOf<Int?>(null) }
    val ink = c.mark(color)
    val top = lerp(ink, Color.White, if (c.dark) 0.35f else 0.22f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(values) {
                detectTapGestures(onPress = {
                    if (values.isNotEmpty()) touch = ((it.x / size.width) * values.size).toInt().coerceIn(0, values.size - 1)
                    tryAwaitRelease()
                    touch = null
                })
            },
    ) {
        if (values.isEmpty()) return@Canvas
        val labelH = 18.dp.toPx()
        val head = 26.dp.toPx()
        val chartH = size.height - labelH - head
        val hi = values.max().takeIf { it > 0 } ?: 1.0
        val slot = size.width / values.size
        val barW = min(slot * 0.52f, 26.dp.toPx())
        // تُكتب تسمية كل عمود إن اتسع لها، وإلا فواحدة كل عدة أعمدة ابتداءً من الأخير
        val widest = labels.maxOfOrNull { if (it.isEmpty()) 0 else measurer.measure(it, t.caption).size.width } ?: 0
        val every = ceil((widest + 6.dp.toPx()) / slot).toInt().coerceAtLeast(1)
        val shown = touch ?: values.lastIndex
        values.forEachIndexed { i, v ->
            val h = (v / hi * chartH * anim.value).toFloat().coerceAtLeast(3.dp.toPx())
            val x = slot * i + (slot - barW) / 2
            val y = head + chartH - h
            val active = touch == i || (touch == null && highlightLast && i == values.lastIndex)
            drawRoundRect(c.stroke, Offset(x, head), Size(barW, chartH), CornerRadius(barW / 2))
            drawRoundRect(
                if (active) Brush.verticalGradient(listOf(top, ink), y, y + h) else Brush.verticalGradient(listOf(ink.copy(alpha = 0.66f), ink.copy(alpha = 0.42f)), y, y + h),
                Offset(x, y), Size(barW, h), CornerRadius(barW / 2),
            )
            val lbl = labels.getOrNull(i) ?: ""
            if (lbl.isNotEmpty() && (shown - i) % every == 0) {
                val layout = measurer.measure(lbl, t.caption.copy(color = if (active) c.text else c.textFaint))
                val at = (x + barW / 2 - layout.size.width / 2).coerceIn(0f, max(0f, size.width - layout.size.width))
                drawText(layout, topLeft = Offset(at, size.height - layout.size.height))
            }
            if (active && anim.value >= 1f) {
                val layout = measurer.measure(format(v), t.label.copy(color = c.text))
                drawText(layout, topLeft = Offset((x + barW / 2 - layout.size.width / 2).coerceIn(0f, size.width - layout.size.width), (y - layout.size.height - 4.dp.toPx()).coerceAtLeast(0f)))
            }
        }
    }
}

data class Slice(val value: Double, val color: Color, val label: String = "")

/** حلقة بشرائح منفصلة ومحتوى في المنتصف */
@Composable
fun Donut(slices: List<Slice>, modifier: Modifier = Modifier, size: Dp = 140.dp, thickness: Dp = 16.dp, center: @Composable BoxScope.() -> Unit = {}) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(slices) { anim.snapTo(0f); anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val c = Theme.c
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = thickness.toPx()
            val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: 0.0
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(c.stroke, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            if (total <= 0) return@Canvas
            val gap = if (slices.count { it.value > 0 } > 1) 6f else 0f
            var start = -90f
            slices.forEach { s ->
                val sweep = (s.value / total * 360f).toFloat() * anim.value
                if (sweep > gap) drawArc(c.mark(s.color), start + gap / 2, sweep - gap, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                start += sweep
            }
        }
        center()
    }
}

/** مقياس دائري لنسبة واحدة (صحة الشبكة، الحمل) */
@Composable
fun RingGauge(fraction: Float, modifier: Modifier = Modifier, size: Dp = 120.dp, thickness: Dp = 10.dp, color: Color = Theme.c.accent, center: @Composable BoxScope.() -> Unit = {}) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(fraction) { anim.animateTo(fraction.coerceIn(0f, 1f), tween(1100, easing = FastOutSlowInEasing)) }
    val track = Theme.c.stroke
    val ink = Theme.c.mark(color)
    // ضوء خفيف في أول القوس، فتبقى الحلقة بلون واحد
    val glow = lerp(ink, Color.White, 0.30f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = thickness.toPx()
            val inset = stroke / 2
            val arc = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 135f, 270f, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(Brush.linearGradient(listOf(glow, ink)), 135f, 270f * anim.value, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        center()
    }
}

/** شريط تقدم أفقي رفيع */
@Composable
fun Meter(fraction: Float, modifier: Modifier = Modifier, color: Color = Theme.c.primary, height: Dp = 6.dp) {
    val track = Theme.c.stroke
    val ink = Theme.c.mark(color)
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        val w = size.width * fraction.coerceIn(0f, 1f)
        // يمتلئ من اليمين في الواجهة العربية
        if (w > 0) drawRoundRect(Brush.horizontalGradient(listOf(ink.copy(alpha = 0.72f), ink)), Offset(size.width - w, 0f), Size(w, size.height), r)
    }
}
