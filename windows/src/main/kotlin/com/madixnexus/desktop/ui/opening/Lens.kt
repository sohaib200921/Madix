package com.madixnexus.desktop.ui.opening

import com.madixnexus.desktop.gfx.Paint
import com.madixnexus.desktop.gfx.RadialGradient
import com.madixnexus.desktop.gfx.Shader
import com.madixnexus.desktop.gfx.SweepGradient
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.madixnexus.desktop.gfx.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.ui.components.Scenery
import com.madixnexus.desktop.ui.components.paint
import com.madixnexus.desktop.ui.theme.Theme
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** الطيّات استقرت مكانها، والمشهد صار خلفية التطبيق نفسها */
private const val SETTLED = 2.2f

private val Rise = CubicBezierEasing(0.08f, 0.62f, 0.12f, 1f)
private val Haze = CubicBezierEasing(0.4f, 0f, 0.4f, 1f)
private val Widen = CubicBezierEasing(0.52f, 0f, 0.24f, 1f)

private fun opened(t: Float) = part(t, EXIT, END - EXIT, Widen)

/** المشهد خلف الشعار: لون شاشة النظام، ثم الأرضية وأضواؤها، والطيّات ترتفع من أسفل. وحين تنفتح العدسة يبتعد ويتموّه */
@Composable
internal fun View(opening: Opening, scenery: Scenery?) {
    val c = Theme.c
    val textured = textured()
    Canvas(Modifier.fillMaxSize()) {
        val t = opening.time
        val still = if (opening.ground == Color.Unspecified) scenery?.still ?: Scenery.still(c.dark) else opening.ground
        if (scenery == null) return@Canvas drawRect(still)
        val full = IntSize(size.width.roundToInt(), size.height.roundToInt())
        val open = opened(t)
        when {
            open >= 1f -> Unit
            t < SETTLED -> {
                val fade = if (textured) 1 - part(t, SETTLED - 0.25f, 0.25f, LinearEasing) else 1f
                val canvas = drawContext.canvas.nativeCanvas
                val saved = if (fade < 1f) canvas.saveLayerAlpha(0f, 0f, size.width, size.height, (fade * 255).roundToInt()) else canvas.save()
                drawRect(still)
                drawImage(scenery.ground, dstSize = full, alpha = part(t, 0f, 0.7f, LinearEasing))
                val spare = size.width * Scenery.SPARE
                scenery.waves.forEachIndexed { i, wave ->
                    val k = part(t, 0.06f + i * 0.1f, 1.9f, Rise)
                    val x = (1 - k) * spare * (if (i % 2 == 0) 0.95f else -0.95f)
                    val y = (1 - k) * size.height * (0.30f + 0.10f * i)
                    drawImage(
                        wave, dstOffset = IntOffset((x - spare).roundToInt(), y.roundToInt()), dstSize = IntSize((size.width + spare * 2).roundToInt(), full.height),
                        alpha = part(t, 0.06f + i * 0.1f, 0.6f, LinearEasing),
                    )
                }
                canvas.restoreToCount(saved)
            }
            t < EXIT -> if (scenery.own) drawImage(scenery.whole.image, dstSize = full)
            else -> {
                val k = part(t, EXIT, 0.5f, Haze)
                val zoom = mix(1f, 1.10f, open)
                withTransform({ scale(zoom, zoom, Offset(size.width / 2, size.height * 0.42f)) }) {
                    drawImage(scenery.whole.image, dstSize = full, alpha = if (textured) part(t, EXIT, 0.12f, LinearEasing) else 1f)
                    drawImage(scenery.whole.soft, dstSize = full, alpha = k)
                }
                drawRect(scenery.tone(if (c.dark) Color(0xFF020817) else Color(0xFF2A6BDD)).copy(alpha = (if (c.dark) 0.20f else 0.11f) * k))
            }
        }
    }
}

/**
 * عدسة زجاج تكبر من قلب الشعار حتى تملأ الشاشة، والصفحة بداخلها. عند حافتها تنثني الخلفية ويلمع الضوء، وحولها ظل ناعم.
 * [ground] لون الصفحة في التصميم المصمت والأسود.
 */
internal fun Modifier.lens(opening: Opening, plan: Plan, scenery: Scenery?, dark: Boolean, ground: Color) = drawWithContent {
    val t = opening.time
    if (t < EXIT) return@drawWithContent
    val open = opened(t)
    if (open >= 1f || scenery == null) return@drawWithContent drawContent()
    val at = Offset(size.width / 2, plan.hub.toPx())
    val far = hypot(size.width / 2, max(at.y, size.height - at.y)) * 1.12f
    val r = mix(2.4f / 64f * 98.dp.toPx() * plan.k, far, open)
    val rim = 1 - part(open, 0.62f, 0.38f, LinearEasing)
    val band = minOf(34.dp.toPx(), r * 0.42f)
    val ice = scenery.whole
    val canvas = drawContext.canvas.nativeCanvas

    /** حلقة من [inner] إلى [outer]: لا يُرسم إلا ما يُرى */
    fun ring(center: Offset, inner: Float, outer: Float, brush: Shader, alpha: Float = 1f) = canvas.drawCircle(
        center.x, center.y, (inner + outer) / 2,
        paint {
            style = Paint.Style.STROKE
            strokeWidth = outer - inner
            shader = brush
            this.alpha = (alpha * 255).roundToInt()
        },
    )

    fun radial(center: Offset, radius: Float, vararg stops: Pair<Float, Color>) =
        RadialGradient(center.x, center.y, radius, IntArray(stops.size) { stops[it].second.toArgb() }, FloatArray(stops.size) { stops[it].first }, Shader.TileMode.CLAMP)

    if (rim > 0f) {
        val low = at + Offset(0f, 8.dp.toPx() * rim)
        val cast = 46.dp.toPx() * minOf(1f, r / 60.dp.toPx())
        val shade = if (dark) Color.Black.copy(alpha = 0.60f * rim) else scenery.tone(Color(0xFF0A3278)).copy(alpha = 0.34f * rim)
        val brush = radial(
            low, r + cast,
            0f to shade, r / (r + cast) to shade, (r + cast * 0.4f) / (r + cast) to shade.copy(alpha = shade.alpha * 0.36f), 1f to shade.copy(alpha = 0f),
        )
        ring(low, max(0f, r - 10.dp.toPx()), r + cast, brush)
    }
    val zoom = mix(1.22f, 1f, open)
    canvas.drawCircle(at.x, at.y, r, paint { if (scenery.own) color = ground.toArgb() else shader = ice.closer(zoom, at) })
    clipPath(Path().apply { addOval(Rect(at, r)) }) { this@drawWithContent.drawContent() }
    if (rim <= 0f) return@drawWithContent
    // سماكة الزجاج: الخلفية أكثر انثناءً كلما اقتربت من الحافة
    repeat(6) { i -> ring(at, r - band * (1f - i / 6f), r, ice.closer(zoom + (0.05f + 0.075f * i) * (1 - open), at), 0.30f * rim) }
    val glow = if (dark) scenery.tone(Color(0xFF9CC8FF)) else Color.White
    val shine = radial(
        at, r,
        0f to glow.copy(alpha = 0f), (r - band) / r to glow.copy(alpha = 0f),
        (r - band * 0.3f) / r to glow.copy(alpha = (if (dark) 0.14f else 0.40f) * rim), 1f to glow.copy(alpha = (if (dark) 0.50f else 0.92f) * rim),
    )
    ring(at, r - band, r, shine)
    // حد يلمع عند زاويتين، كحد البطاقات
    val bright = Color.White.copy(alpha = rim).toArgb()
    val soft = Color.White.copy(alpha = (if (dark) 0.28f else 0.55f) * rim).toArgb()
    val edge = 1.1f.dp.toPx()
    ring(at, r - edge, r + edge, SweepGradient(at.x, at.y, intArrayOf(soft, bright, soft, soft, bright, soft, soft), floatArrayOf(0f, 0.10f, 0.22f, 0.50f, 0.62f, 0.76f, 1f)))
    canvas.drawCircle(
        at.x, at.y, r - 2.6f.dp.toPx(),
        paint {
            style = Paint.Style.STROKE
            strokeWidth = 1.dp.toPx()
            color = scenery.tone(Color(0xFF35C3F0)).copy(alpha = 0.40f * rim).toArgb()
        },
    )
}
