package com.madixnexus.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.first
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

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
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .then(
                if (interactive && values.size > 1) Modifier
                    .pointerInput(values) {
                        detectDragGestures(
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
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.34f), color.copy(alpha = 0.0f)), top, size.height))
            drawPath(line, color.copy(alpha = 0.25f), style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))
            drawPath(line, color, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
        }
        if (anim.value >= 1f) {
            val last = pts.last()
            drawCircle(color.copy(alpha = 0.25f), 9.dp.toPx(), last)
            drawCircle(color, 4.5.dp.toPx(), last)
            drawCircle(Color.White, 2.dp.toPx(), last)
        }
        touch?.let { i ->
            val p = pts[i]
            drawLine(c.textFaint, Offset(p.x, top), Offset(p.x, size.height), 1.dp.toPx())
            drawCircle(color, 5.dp.toPx(), p)
            drawCircle(Color.White, 2.2.dp.toPx(), p)
            val label = (labels.getOrNull(i)?.let { "$it  ·  " } ?: "") + format(values[i])
            bubble(measurer, label, p, t.label.copy(color = c.text), c.surfaceHigh, c.strokeStrong)
        }
    }
}

private fun idx(x: Float, w: Float, n: Int): Int = ((x / w) * (n - 1)).toInt().coerceIn(0, n - 1).let {
    // تقريب لأقرب نقطة
    val exact = (x / w) * (n - 1)
    if (exact - it > 0.5f && it < n - 1) it + 1 else it
}

private fun DrawScope.bubble(measurer: TextMeasurer, text: String, at: Offset, style: androidx.compose.ui.text.TextStyle, bg: Color, border: Color) {
    val layout = measurer.measure(text, style)
    val padH = 10.dp.toPx()
    val padV = 6.dp.toPx()
    val w = layout.size.width + padH * 2
    val h = layout.size.height + padV * 2
    val x = (at.x - w / 2).coerceIn(0f, size.width - w)
    val y = 0f
    drawRoundRect(bg, Offset(x, y), Size(w, h), CornerRadius(h / 2))
    drawRoundRect(border, Offset(x, y), Size(w, h), CornerRadius(h / 2), style = Stroke(1.dp.toPx()))
    drawText(layout, topLeft = Offset(x + padH, y + padV))
}

@Composable
fun Sparkline(values: List<Double>, modifier: Modifier = Modifier, color: Color = Theme.c.primary, strokeWidth: Dp = 2.dp) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val lo = values.min()
        val hi = values.max()
        val range = (hi - lo).takeIf { it > 0 } ?: 1.0
        val stepX = size.width / (values.size - 1)
        val pts = values.mapIndexed { i, v -> Offset(i * stepX, (size.height - ((v - lo) / range * size.height * 0.9) - size.height * 0.05).toFloat()) }
        val line = smoothPath(pts)
        val fill = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(line, color, style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round))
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
        val top = 26.dp.toPx()
        val chartH = size.height - labelH - top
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
            val y = top + chartH - h
            val active = touch == i || (touch == null && highlightLast && i == values.lastIndex)
            drawRoundRect(c.stroke, Offset(x, top), Size(barW, chartH), CornerRadius(barW / 2))
            drawRoundRect(
                if (active) Brush.verticalGradient(listOf(c.accent, color)) else Brush.verticalGradient(listOf(color.copy(alpha = 0.75f), color.copy(alpha = 0.45f))),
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
    val track = Theme.c.stroke
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = thickness.toPx()
            val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: 0.0
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            if (total <= 0) return@Canvas
            val gap = if (slices.count { it.value > 0 } > 1) 6f else 0f
            var start = -90f
            slices.forEach { s ->
                val sweep = (s.value / total * 360f).toFloat() * anim.value
                if (sweep > gap) drawArc(s.color, start + gap / 2, sweep - gap, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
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
    val primary = Theme.c.primary
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = thickness.toPx()
            val inset = stroke / 2
            val arc = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 135f, 270f, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(Brush.sweepGradient(listOf(primary, color, primary)), 135f, 270f * anim.value, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        center()
    }
}

/** شريط تقدم أفقي رفيع */
@Composable
fun Meter(fraction: Float, modifier: Modifier = Modifier, color: Color = Theme.c.primary, height: Dp = 6.dp) {
    val track = Theme.c.stroke
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        val w = size.width * fraction.coerceIn(0f, 1f)
        // يمتلئ من اليمين في الواجهة العربية
        if (w > 0) drawRoundRect(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color)), Offset(size.width - w, 0f), Size(w, size.height), r)
    }
}
