package com.madixnexus.desktop.ui.opening

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.ui.components.LocalScene
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.Scene
import com.madixnexus.desktop.ui.components.Scenery
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.theme.Effects
import com.madixnexus.desktop.ui.theme.Theme
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** مقاس النقطة التي تبدأ منها الحركة: هي نفسها في `splash_dot` على شاشة النظام */
private const val DOT = 24f

/** مقاسا مربع الشعار ولوح الزجاج تحته، واستدارة اللوح من ضلعه */
private const val TILE = 98f
private const val PLATE = 132f
private const val PLATE_ROUND = 0.32f

private val Brand = arrayOf(0f to Color(0xFF1E3A8A), 0.52f to Color(0xFF2563EB), 1f to Color(0xFF06B6D4))

private val Dive = CubicBezierEasing(0.55f, 0f, 0.85f, 0.5f)
private val Ripple = CubicBezierEasing(0.1f, 0.6f, 0.2f, 1f)

/** نابض يتجاوز هدفه قليلاً ثم يستقر */
private fun bounce(t: Float, from: Float, speed: Float, calm: Float): Float {
    val x = t - from
    if (x <= 0f) return 0f
    val w = speed * sqrt(1 - calm * calm)
    return 1f - exp(-calm * speed * x) * (cos(w * x) + calm * speed / w * sin(w * x))
}

/** ضلع مربع الشعار (قبل مقاس الشاشة [k])، وما صعده من وسط الشاشة إلى مكانه، وظهور لوح الزجاج */
private fun tile(t: Float, k: Float) = mix(DOT, TILE * k, bounce(t, 0.08f, 10.5f, 0.66f))
private fun lift(t: Float) = part(t, 0.92f, 0.78f, Glide)
private fun gone(t: Float) = part(t, EXIT - 0.08f, 0.26f, LinearEasing)

/** الشعار واسم النظام وما تحتهما، ثم اندفاعه نحو العين حين تنفتح العدسة من قلبه */
@Composable
internal fun Emblem(opening: Opening, plan: Plan, scenery: Scenery?) {
    val c = Theme.c
    val k = plan.k
    // مشهد التصميم الأسود له وحده: الزجاج تحت الشعار يراه بدل الصفحة السوداء
    val own = remember(scenery) { if (scenery?.own == true) Scene(scenery.whole) else null }
    val density = LocalDensity.current.density
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Ltr,
        // صورة بمقاس الشاشة: حجم الخط المختار في الهاتف لا يخرجها عن مكانها
        LocalDensity provides Density(density, 1f),
        LocalScene provides (own ?: LocalScene.current),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onPlaced { own?.place = it }
                .graphicsLayer {
                    val t = opening.time
                    alpha = 1 - part(t, EXIT + 0.07f, 0.24f, LinearEasing)
                    val squeeze = part(t, EXIT - 0.2f, 0.16f, Glide) - part(t, EXIT - 0.02f, 0.14f, LinearEasing)
                    scaleX = mix(1f, 2.5f, part(t, EXIT, 0.46f, Dive)) * (1 - 0.05f * squeeze.coerceIn(0f, 1f))
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0.5f, plan.hub / plan.height)
                }
                .clearAndSetSemantics { },
            contentAlignment = AbsoluteAlignment.TopLeft,
        ) {
            val light = if (c.dark) c.glow.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.8f)
            Canvas(Modifier.fillMaxSize()) { halo(opening.time, plan, light, if (c.dark) scenery?.tone(Color(0xFF9CC8FF)) ?: Color.White else Color.White) }
            val plate = PLATE.dp * k
            Box(
                Modifier
                    .absoluteOffset(plan.width / 2 - plate / 2, plan.mark - plate / 2)
                    .size(plate)
                    .graphicsLayer {
                        val t = opening.time
                        alpha = part(t, 0.86f, 0.24f, LinearEasing)
                        // دون طبقة منفصلة: ظله خارج حدوده لا يُقص وهو يظهر
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        translationY = (plan.middle - plan.mark).toPx() * (1 - lift(t))
                        scaleX = mix(74f, PLATE, bounce(t, 0.86f, 11f, 0.6f)) / PLATE * tile(t, k) / (TILE * k)
                        scaleY = scaleX
                    }
                    .glass(RoundedCornerShape(plate * PLATE_ROUND), Pane.Lit),
            )
            val glyph = remember { Glyph() }
            Canvas(Modifier.fillMaxSize()) {
                val t = opening.time
                logo(t, plan, glyph, if (c.dark) 0.42f else 0.72f)
                progress(plan, c.track, c.primary, show = part(t, 1.3f, 0.5f) * (1 - gone(t)), fill = part(t, 1.4f, 1f, CubicBezierEasing(0.5f, 0.1f, 0.3f, 1f)))
            }
            Letters(opening, plan, c.text, c.primary)
            val type = Theme.t
            Line(opening, plan, remember { AnnotatedString("نظام إدارة الشبكات") }, type.body.copy(fontSize = 17.sp * k, lineHeight = 26.sp * k), c.textDim, plan.line, 1.5f)
            Line(opening, plan, By, type.label, if (c.dark) c.textDim else c.text, plan.by, 1.45f)
        }
    }
}

private val By = buildAnnotatedString {
    append("by ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Sohaib") }
}

/** ضوء خلف الشعار، وموجتان من حوله حين يكتمل */
private fun DrawScope.halo(t: Float, plan: Plan, light: Color, ink: Color) {
    val at = Offset(size.width / 2, mix(plan.middle.toPx(), plan.mark.toPx(), lift(t)))
    val halo = part(t, 0.7f, 0.9f)
    if (halo > 0f) {
        val r = 224.dp.toPx() * plan.k * mix(0.5f, 1f, halo)
        drawCircle(Brush.radialGradient(listOf(light.copy(alpha = light.alpha * halo), light.copy(alpha = 0f)), at, r), r, at)
    }
    repeat(2) { i ->
        val k = part(t, 0.94f + i * 0.17f, 1.25f, Ripple)
        if (k > 0f && k < 1f) {
            val s = PLATE.dp.toPx() * plan.k * mix(0.96f, 2.5f, k)
            drawRoundRect(ink.copy(alpha = (1 - k) * 0.75f), at - Offset(s / 2, s / 2), Size(s, s), CornerRadius(s * PLATE_ROUND), style = Stroke(mix(2.4f, 0.6f, k).dp.toPx()))
        }
    }
}

/** النقطة تكبر إلى مربع الشعار، والحرف يرسم نفسه فيه، ثم لمعة تمرّ عليه مرة */
private fun DrawScope.logo(t: Float, plan: Plan, glyph: Glyph, shine: Float) {
    val at = Offset(size.width / 2, mix(plan.middle.toPx(), plan.mark.toPx(), lift(t)))
    val s = tile(t, plan.k).dp.toPx()
    val u = s / 64f
    val from = at - Offset(s / 2, s / 2)
    val box = Path().apply { addRoundRect(RoundRect(Rect(from, Size(s, s)), CornerRadius(s * mix(0.5f, 0.25f, part(t, 0.1f, 0.5f))))) }
    drawPath(box, Brush.linearGradient(*Brand, start = from + Offset(6 * u, 4 * u), end = from + Offset(58 * u, 60 * u)))
    clipPath(box) {
        drawRect(Brush.radialGradient(listOf(Color(0x38FFFFFF), Color(0x00FFFFFF)), from + Offset(32 * u, 34 * u), 30 * u), from, Size(s, s))
        // خطوط الحرف تذوب قبل أن تكبر العدسة من مركزه، فلا تبقى أطرافه خلفها
        val ink = 1 - part(t, EXIT, 0.15f, LinearEasing)
        if (ink > 0f) {
            if (ink < 1f) drawContext.canvas.saveLayer(Rect(from, Size(s, s)), Paint().apply { alpha = ink })
            withTransform({ translate(from.x, from.y); scale(u, u, Offset.Zero) }) { glyph.draw(this, t) }
            if (ink < 1f) drawContext.canvas.restore()
        }
    }
    val k = part(t, 1.42f, 0.85f, CubicBezierEasing(0.4f, 0f, 0.3f, 1f))
    if (k <= 0f || k >= 1f) return
    val p = PLATE.dp.toPx() * plan.k
    val o = at - Offset(p / 2, p / 2)
    val m = mix(-0.7f, 1.7f, k) * p
    clipPath(Path().apply { addRoundRect(RoundRect(Rect(o, Size(p, p)), CornerRadius(p * PLATE_ROUND))) }) {
        val clear = Color.White.copy(alpha = 0f)
        drawRect(Brush.linearGradient(listOf(clear, Color.White.copy(alpha = shine), clear), o + Offset(m - p * 0.26f, 0f), o + Offset(m + p * 0.26f, p * 0.2f)), o, Size(p, p))
    }
}

private fun DrawScope.progress(plan: Plan, track: Color, bar: Color, show: Float, fill: Float) {
    if (show <= 0f) return
    val w = 132.dp.toPx() * mix(0.3f, 1f, show)
    val h = 3.dp.toPx()
    val x = (size.width - w) / 2
    val y = plan.bar.toPx()
    drawRoundRect(track.copy(alpha = track.alpha * show), Offset(x, y), Size(w, h), CornerRadius(h))
    if (fill > 0f) drawRoundRect(bar.copy(alpha = show), Offset(x + w * (1 - fill), y), Size(w * fill, h), CornerRadius(h))
}

/** حرف الشعار في إحداثياته 64×64: خطّاه يخرجان من مركزه، والعقد تظهر حين يصلانها */
private class Glyph {
    private class Stretch(path: Path) {
        private val measure = PathMeasure().apply { setPath(path, false) }
        private val out = Path()
        fun upTo(k: Float) = out.apply {
            rewind()
            measure.getSegment(0f, measure.length * k, this, true)
        }
    }

    private fun path(vararg points: Pair<Float, Float>) = Path().apply { points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) } }

    private val arms = listOf(-15f, 15f).map { Stretch(path(32f to 36f, 32f + it to 19f, 32f + it to 46f)) }
    private val stem = Stretch(path(32f to 36f, 32f to 50f))
    private val feet = listOf(-15f, 15f).map { Stretch(path(32f to 50f, 32f + it to 46f)) }
    private val line = Stroke(4.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val thin = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val run = CubicBezierEasing(0.35f, 0f, 0.15f, 1f)

    fun draw(scope: DrawScope, t: Float) = with(scope) {
        val faint = Color.White.copy(alpha = 0.45f)
        part(t, SUB, 0.2f, LinearEasing).let { if (it > 0f) drawPath(stem.upTo(it), faint, style = thin) }
        part(t, SUB + 0.18f, 0.26f).let { k -> if (k > 0f) feet.forEach { drawPath(it.upTo(k), faint, style = thin) } }
        part(t, TRACE, LONG, run).let { k -> if (k > 0f) arms.forEach { drawPath(it.upTo(k), Color.White, style = line) } }
        fun knot(from: Float, r: Float, x: Float, y: Float, alpha: Float = 1f) {
            val s = bounce(t, from, 17f, 0.5f)
            if (s > 0f) drawCircle(Color.White.copy(alpha = alpha), r * s, Offset(x, y))
        }
        listOf(17f, 47f).forEach { x ->
            knot(TRACE + LONG * 0.36f, 4f, x, 19f)
            knot(TRACE + LONG * 0.86f, 4f, x, 46f)
        }
        knot(SUB + 0.16f, 2.6f, 32f, 50f, alpha = 0.8f)
        val hub = bounce(t, 0.34f, 16f, 0.52f)
        if (hub > 0f) {
            drawCircle(Color.White, 5.6f * hub, Offset(32f, 36f))
            drawCircle(Brand.last().second, 2.4f * hub, Offset(32f, 36f))
        }
    }

    private companion object {
        const val TRACE = 0.44f
        const val LONG = 0.62f
        const val SUB = TRACE + LONG * 0.72f
    }
}

/** من الضباب إلى الوضوح (من أندرويد 12)، وقبله ظهور وحده */
private fun mist(radius: Float) = if (radius > 0.3f && !Effects.light) BlurEffect(radius, radius, TileMode.Decal) else null

private const val NAME = "Madix Nexus"

/** الاسم حرفاً حرفاً */
@Composable
private fun Letters(opening: Opening, plan: Plan, first: Color, second: Color) {
    val style = Theme.t.display.copy(fontSize = 44.sp * plan.k, lineHeight = 56.sp * plan.k)
    val measurer = rememberTextMeasurer()
    val sizes = remember(style, measurer) { measurer.measure(NAME, style) }
    val density = LocalDensity.current
    val (w, h) = with(density) { sizes.size.width.toDp() to sizes.size.height.toDp() }
    Box(
        Modifier.absoluteOffset(plan.width / 2 - w / 2, plan.name - h / 2).size(w, h).graphicsLayer {
            val t = opening.time
            val out = gone(t)
            alpha = 1 - out
            compositingStrategy = CompositingStrategy.ModulateAlpha
            translationY = (mix(14.5f, 0f, lift(t)) - out * 8f).dp.toPx() * plan.k
            scaleX = mix(1f, 0.97f, out)
            scaleY = scaleX
        },
        contentAlignment = AbsoluteAlignment.TopLeft,
    ) {
        NAME.forEachIndexed { i, letter ->
            if (letter == ' ') return@forEachIndexed
            val from = 1.05f + i * 0.036f
            Text(
                letter.toString(), style = style, color = if (i < 5) first else second, softWrap = false,
                modifier = Modifier.absoluteOffset(with(density) { sizes.getBoundingBox(i).left.toDp() }, 0.dp).graphicsLayer {
                    val t = opening.time
                    val k = part(t, from, 0.62f)
                    alpha = part(t, from, 0.4f, LinearEasing)
                    translationY = (1 - k) * 26.dp.toPx()
                    scaleX = mix(1.18f, 1f, k)
                    scaleY = scaleX
                    renderEffect = mist((1 - k) * 9.dp.toPx())
                },
            )
        }
    }
}

/** سطر في وسط الشاشة، وسطه عند [y] */
@Composable
private fun Line(opening: Opening, plan: Plan, text: AnnotatedString, style: TextStyle, color: Color, y: Dp, from: Float) {
    Box(Modifier.absoluteOffset(0.dp, y - 20.dp).size(plan.width, 40.dp), contentAlignment = Alignment.Center) {
        Text(
            text, style = style, color = color, softWrap = false,
            modifier = Modifier.graphicsLayer {
                val t = opening.time
                val k = part(t, from, 0.6f)
                val out = gone(t)
                alpha = k * (1 - out)
                translationY = (1 - k) * 14.dp.toPx() - out * 10.dp.toPx()
                renderEffect = mist((1 - k) * 6.dp.toPx())
            },
        )
    }
}
