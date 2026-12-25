package com.madixnexus.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.first
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * سلسلة في رسم زمني: خط تنقطع حيث لا قراءة، أو أعمدة. right: على المحور الأيمن بوحدته (الفقد % مثلاً).
 * limit: خط متقطع ثابت للحد المسموح، لا يدخل في قيم اللحظة.
 */
data class ChartSeries(
    val label: String,
    val values: List<Double?>,
    val color: Color,
    val bars: Boolean = false,
    val right: Boolean = false,
    val limit: Boolean = false,
)

/**
 * رسم زمني لعدة سلاسل كما في صفحات الموقع (التنزيل والرفع، ping والفقد).
 * يُرسم من اليسار إلى اليمين لأن الزمن يتقدم مع المحور، واللمس أو السحب أفقياً يُظهر قيم تلك اللحظة.
 */
@Composable
fun SeriesChart(
    series: List<ChartSeries>,
    labels: List<String>,
    format: (Double) -> String,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp,
    formatRight: (Double) -> String = format,
    /** false للقيم التي لا تبدأ من الصفر، كالإشارة بالسالب */
    fromZero: Boolean = true,
) {
    val c = Theme.c
    val t = Theme.t
    val lines = remember(series, c.dark) { series.map { it.copy(color = c.mark(it.color)) } }
    val measurer = rememberTextMeasurer()
    val anim = remember { Animatable(0f) }
    LaunchedEffect(series) { anim.snapTo(0f); anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    var touched by remember { mutableStateOf<Int?>(null) }
    val n = max(labels.size, series.maxOfOrNull { it.values.size } ?: 0)
    val hasRight = series.any { it.right }
    val axisLeft = 58.dp
    val axisRight = if (hasRight) 42.dp else 10.dp

    Column(modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            lines.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (s.limit) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) { Box(Modifier.size(width = 4.dp, height = 2.dp).clip(RoundedCornerShape(1.dp)).background(s.color)) }
                        }
                    } else {
                        Box(
                            Modifier
                                .size(width = if (s.bars) 9.dp else 14.dp, height = if (s.bars) 9.dp else 3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(s.color),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(s.label, style = t.caption, color = c.textDim)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .then(
                    if (n == 0) Modifier else Modifier
                        // السحب الأفقي يتنقل بين اللحظات، والعمودي يبقى لتمرير الصفحة
                        .pointerInput(n, hasRight) {
                            detectHorizontalDragGestures(
                                onDragStart = { touched = moment(it.x, size.width - axisRight.toPx(), axisLeft.toPx(), n) },
                                onDragEnd = { touched = null },
                                onDragCancel = { touched = null },
                            ) { change, _ -> touched = moment(change.position.x, size.width - axisRight.toPx(), axisLeft.toPx(), n) }
                        }
                        .pointerInput(n, hasRight) {
                            detectTapGestures(onPress = {
                                touched = moment(it.x, size.width - axisRight.toPx(), axisLeft.toPx(), n)
                                tryAwaitRelease()
                                touched = null
                            })
                        },
                ),
        ) {
            if (n == 0) return@Canvas
            val left = axisLeft.toPx()
            val right = axisRight.toPx()
            val top = 8.dp.toPx()
            val bottom = size.height - 24.dp.toPx()
            val w = size.width - left - right
            val h = bottom - top
            val leftScale = Scale.of(lines.filter { !it.right }.flatMap { it.values }, fromZero)
            val rightScale = Scale.of(lines.filter { it.right }.flatMap { it.values }, true)
            fun x(i: Int): Float = if (n == 1) left + w / 2 else left + w * i / (n - 1)
            fun y(v: Double, s: Scale): Float = (bottom - ((v - s.lo) / (s.hi - s.lo)) * h).toFloat()

            // خطوط الإرشاد وقيم المحورين
            val axisStyle = t.caption.copy(color = c.textFaint)
            for (g in 0..4) {
                val yy = bottom - h * g / 4f
                drawLine(c.stroke, Offset(left, yy), Offset(size.width - right, yy), 1f, pathEffect = if (g == 0) null else PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
                val l = measurer.measure(format(leftScale.at(g)), axisStyle, layoutDirection = LayoutDirection.Ltr)
                drawText(l, topLeft = Offset(left - l.size.width - 8.dp.toPx(), (yy - l.size.height / 2f).coerceIn(0f, size.height - l.size.height)))
                if (hasRight) {
                    val r = measurer.measure(formatRight(rightScale.at(g)), axisStyle, layoutDirection = LayoutDirection.Ltr)
                    drawText(r, topLeft = Offset(size.width - right + 8.dp.toPx(), (yy - r.size.height / 2f).coerceIn(0f, size.height - r.size.height)))
                }
            }

            clipRect(right = left + (w + 8.dp.toPx()) * anim.value) {
                // الأعمدة أولاً لتبقى الخطوط فوقها
                lines.filter { it.bars }.forEach { s ->
                    val scale = if (s.right) rightScale else leftScale
                    val bw = min(w / n * 0.6f, 8.dp.toPx()).coerceAtLeast(1.5f)
                    s.values.forEachIndexed { i, v ->
                        if (v == null || v <= 0.0 || i >= n) return@forEachIndexed
                        val yy = y(v, scale)
                        drawRoundRect(s.color.copy(alpha = 0.55f), Offset(x(i) - bw / 2, yy), Size(bw, bottom - yy), CornerRadius(min(bw / 2, 3.dp.toPx())))
                    }
                }
                lines.filter { it.limit }.forEach { s ->
                    val scale = if (s.right) rightScale else leftScale
                    segments(s.values.take(n)).forEach { seg ->
                        val a = Offset(x(seg.first()), y(s.values[seg.first()]!!, scale))
                        val b = Offset(if (seg.size == 1) size.width - right else x(seg.last()), y(s.values[seg.last()]!!, scale))
                        drawLine(s.color.copy(alpha = 0.75f), a, b, 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                    }
                }
                lines.filter { !it.bars && !it.limit }.forEachIndexed { index, s ->
                    val scale = if (s.right) rightScale else leftScale
                    segments(s.values.take(n)).forEach { seg ->
                        val pts = seg.map { i -> Offset(x(i), y(s.values[i]!!, scale)) }
                        if (pts.size == 1) {
                            drawCircle(s.color, 2.5.dp.toPx(), pts[0])
                            return@forEach
                        }
                        val path = smooth(pts)
                        // تعبئة خفيفة تحت السلسلة الأولى فقط حتى لا تتداخل الألوان
                        if (index == 0) {
                            val fill = Path().apply {
                                addPath(path)
                                lineTo(pts.last().x, bottom)
                                lineTo(pts.first().x, bottom)
                                close()
                            }
                            drawPath(fill, Brush.verticalGradient(listOf(s.color.copy(alpha = 0.20f), s.color.copy(alpha = 0f)), top, bottom))
                        }
                        drawPath(path, s.color.copy(alpha = 0.18f), style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(path, s.color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }

            // تسميات المحور الأفقي: متباعدة بالتساوي بقدر ما يتسع له العرض دون تزاحم، وثماني على الأكثر
            val widest = labels.maxByOrNull { it.length }?.let { measurer.measure(it, t.caption, layoutDirection = LayoutDirection.Ltr).size.width } ?: 0
            val labelGap = 14.dp.toPx()
            val spread = 6.dp.toPx()
            val fits = if (widest == 0) 8 else ((size.width - left - right) / (widest + labelGap)).toInt()
            fun labelAt(i: Int) = (x(i) - widest / 2f).coerceIn(left - spread, size.width - right - widest + spread)
            var step = max(1, (n + fits.coerceIn(2, 8) - 1) / fits.coerceIn(2, 8))
            // الأولى والأخيرة تنزاحان إلى داخل الرسم: تُباعَد الباقية حتى لا تُحذف واحدة من بينها
            while (step < n && (step until n step step).any { labelAt(it) < labelAt(it - step) + widest + labelGap }) step++
            for (i in 0 until n step step) {
                val raw = labels.getOrNull(i) ?: continue
                val l = measurer.measure(raw, t.caption.copy(color = if (touched == i) c.text else c.textFaint), layoutDirection = LayoutDirection.Ltr)
                drawText(l, topLeft = Offset(labelAt(i) + (widest - l.size.width) / 2f, size.height - l.size.height))
            }

            // قيم اللحظة تحت الإصبع
            val i = touched ?: return@Canvas
            val hx = x(i)
            drawLine(c.textFaint.copy(alpha = 0.7f), Offset(hx, top), Offset(hx, bottom), 1.dp.toPx())
            lines.filter { !it.bars && !it.limit }.forEach { s ->
                val v = s.values.getOrNull(i) ?: return@forEach
                val p = Offset(hx, y(v, if (s.right) rightScale else leftScale))
                drawCircle(s.color, 5.dp.toPx(), p)
                drawCircle(Color.White, 2.dp.toPx(), p)
            }
            val rows = lines.filter { !it.limit }.map { s ->
                val v = s.values.getOrNull(i)
                Triple(s, measurer.measure(s.label, t.caption.copy(color = c.textDim)), measurer.measure(v?.let { if (s.right) formatRight(it) else format(it) } ?: "—", t.label.copy(color = c.text), layoutDirection = LayoutDirection.Ltr))
            }
            val head = measurer.measure(labels.getOrNull(i).orEmpty(), t.caption.copy(color = c.textFaint), layoutDirection = LayoutDirection.Ltr)
            val pad = 10.dp.toPx()
            val gap = 18.dp.toPx()
            val dot = 8.dp.toPx()
            val lineH = rows.maxOf { max(it.second.size.height, it.third.size.height) }.toFloat() + 4.dp.toPx()
            val boxW = max(head.size.width.toFloat(), rows.maxOf { dot + 6.dp.toPx() + it.second.size.width + gap + it.third.size.width }) + pad * 2
            val boxH = head.size.height + 4.dp.toPx() + lineH * rows.size + pad * 2
            val bx = if (hx + 14.dp.toPx() + boxW <= size.width - right) hx + 14.dp.toPx() else (hx - 14.dp.toPx() - boxW).coerceAtLeast(left)
            val by = top
            drawRoundRect(c.raised, Offset(bx, by), Size(boxW, boxH), CornerRadius(12.dp.toPx()))
            drawRoundRect(c.strokeStrong, Offset(bx, by), Size(boxW, boxH), CornerRadius(12.dp.toPx()), style = Stroke(1.dp.toPx()))
            // صفوف بقراءة عربية: الاسم ونقطته في اليمين، والقيمة في اليسار
            drawText(head, topLeft = Offset(bx + boxW - pad - head.size.width, by + pad))
            rows.forEachIndexed { r, (s, name, value) ->
                val ry = by + pad + head.size.height + 4.dp.toPx() + lineH * r
                val cy = ry + lineH / 2f
                drawCircle(s.color, dot / 2, Offset(bx + boxW - pad - dot / 2, cy))
                drawText(name, topLeft = Offset(bx + boxW - pad - dot - 6.dp.toPx() - name.size.width, cy - name.size.height / 2f))
                drawText(value, topLeft = Offset(bx + pad, cy - value.size.height / 2f))
            }
        }
    }
}

/** اللحظة الأقرب لموضع اللمس بين حدّي الرسم */
private fun moment(x: Float, right: Float, left: Float, n: Int): Int? =
    if (n == 0 || right <= left) null else if (n == 1) 0 else (((x - left) / (right - left)) * (n - 1)).roundToInt().coerceIn(0, n - 1)

/** حدّا المحور بخطوات مستديرة (1، 2، 2.5، 5 × قوة العشرة) حتى تكون قيم الإرشاد مقروءة */
private class Scale(val lo: Double, val hi: Double) {
    /** قيمة خط الإرشاد g من 0 إلى 4 */
    fun at(g: Int): Double = lo + (hi - lo) * g / 4

    companion object {
        fun of(values: List<Double?>, fromZero: Boolean): Scale {
            val known = values.filterNotNull()
            if (fromZero || known.isEmpty()) {
                val top = known.maxOrNull() ?: 0.0
                if (top <= 0.0) return Scale(0.0, 4.0)
                return Scale(0.0, nice(top / 4) * 4)
            }
            val min = known.min()
            val max = known.max()
            var step = nice(max((max - min) / 4, 0.5))
            var lo = floor(min / step) * step
            while (lo + step * 4 < max) {
                step = nice(step * 1.01)
                lo = floor(min / step) * step
            }
            return Scale(lo, lo + step * 4)
        }

    }
}

/** أصغر خطوة مستديرة لمحور لا تقل عن v: 1 أو 2 أو 2.5 أو 5 × قوة العشرة */
internal fun nice(v: Double): Double {
    val mag = 10.0.pow(floor(log10(v)))
    val f = v / mag
    val n = when {
        f <= 1.0 -> 1.0
        f <= 2.0 -> 2.0
        f <= 2.5 -> 2.5
        f <= 5.0 -> 5.0
        else -> 10.0
    }
    return n * mag
}

/** مثلها للأحجام: مستديرة داخل وحدتها (1024)، فيُكتب المحور 5 GB و256 MB لا 4.7 GB */
internal fun niceBytes(v: Double): Double {
    var unit = 1.0
    while (v >= unit * 1024) unit *= 1024
    val x = v / unit
    return (listOf(1, 2, 5, 10, 20, 50, 100, 256, 512).firstOrNull { it >= x } ?: 1024) * unit
}

/** مقاطع النقاط المتصلة (تنقطع السلسلة عند القراءة المفقودة) */
private fun segments(values: List<Double?>): List<List<Int>> {
    val out = mutableListOf<List<Int>>()
    var cur = mutableListOf<Int>()
    values.forEachIndexed { i, v ->
        if (v == null) {
            if (cur.isNotEmpty()) out += cur
            cur = mutableListOf()
        } else cur += i
    }
    if (cur.isNotEmpty()) out += cur
    return out
}

private fun smooth(points: List<Offset>): Path {
    val p = Path()
    p.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) {
        val a = points[i - 1]
        val b = points[i]
        val mx = (a.x + b.x) / 2f
        p.cubicTo(mx, a.y, mx, b.y, b.x, b.y)
    }
    return p
}
