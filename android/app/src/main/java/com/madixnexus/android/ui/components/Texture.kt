package com.madixnexus.android.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * خلفية الصفحات كما يختارها المسؤول من صفحة التصاميم (قسم «خلفية تطبيق الأندرويد»):
 * لون (أبيض سادة، رمادي فاتح، ملوّنة بلطف) وملمس فوقه بلوني الهوية، بالقيم نفسها في ملف تنسيق الموقع.
 * الأسود الكامل بلا ملمس كما في الموقع.
 */
@Immutable
data class PageSurface(
    val background: String = "white",
    val texture: String = "mesh",
    /** لون الهوية ولونها الثاني في الوضع الحالي (فاتح أو داكن) */
    val primary: Color = Color(0xFF2453D6),
    val accent2: Color = Color(0xFF7C3AED),
    val black: Boolean = false,
)

val LocalPageSurface = staticCompositionLocalOf { PageSurface() }

/** ألوان الخلفية الثلاثة: الفاتح كالموقع، والداكن يبقى كحلياً إلا «ملوّنة بلطف» */
fun pageBase(background: String, dark: Boolean, black: Boolean, primary: Color, darkBase: Color): Color = when {
    black -> Color.Black
    dark -> if (background == "tinted") lerp(darkBase, primary, 0.08f) else darkBase
    background == "plain" -> Color(0xFFF3F5F9)
    background == "tinted" -> lerp(Color(0xFFF3F5F9), primary, 0.06f)
    else -> Color.White
}

/** طبقة الملمس فوق لون الخلفية؛ لا شيء لـ «بلا» وللأسود الكامل */
@Composable
fun PageTexture(modifier: Modifier = Modifier) {
    val s = LocalPageSurface.current
    val c = com.madixnexus.android.ui.theme.Theme.c
    if (s.black || s.texture == "none" || s.texture !in Textures) return
    val dark = c.dark
    val density = LocalDensity.current
    val spec = remember(s.texture, dark) { textureSpec(s.texture, dark) }
    val tile = remember(s.texture, dark, density.density, c.text, s.primary) { spec.tile?.let { buildTile(it, density.density, c.text, s.primary) } }
    Spacer(
        modifier.drawWithCache {
            val glows = spec.glows
            val brush = tile?.let { ShaderBrush(ImageShader(it, TileMode.Repeated, TileMode.Repeated)) }
            val tint = spec.tile?.let { t -> if (t.mask) ColorFilter.tint(spec.color(s.primary), BlendMode.SrcIn) else null }
            val step = 10f * density.density * 1.41421356f
            val stripe = s.primary.copy(alpha = if (dark) 0.07f else 0.05f)
            onDrawBehind {
                glows.forEach { drawGlow(it, s.primary, s.accent2) }
                if (s.texture == "pinstripe") {
                    // repeating-linear-gradient(135deg, ... 0 1px, transparent 1px 10px): خطوط مائلة كل 10 نقاط
                    var k = 0f
                    val w = density.density
                    while (k <= size.width + size.height) {
                        drawLine(stripe, Offset(k, 0f), Offset(0f, k), w)
                        k += step
                    }
                }
                if (brush != null) drawRect(brush, colorFilter = tint)
            }
        },
    )
}

// ---------------------------------------------------------------------
// التوهّجات: radial-gradient(W% H% at X% Y%, لون نسبته 0%, شفاف عند stop)
// ---------------------------------------------------------------------

private enum class Hue { Primary, Accent, Mid, Moon }

private class Glow(val w: Float, val h: Float, val x: Float, val y: Float, val hue: Hue, val alpha: Float, val stop: Float = 0.7f)

private fun DrawScope.drawGlow(g: Glow, primary: Color, accent2: Color) {
    val rx = g.w * size.width
    val ry = g.h * size.height
    if (rx <= 0f || ry <= 0f) return
    val base = when (g.hue) {
        Hue.Primary -> primary
        Hue.Accent -> accent2
        Hue.Mid -> lerp(primary, accent2, 0.5f)
        Hue.Moon -> Color(0xFFEAF2FF)
    }
    val color = base.copy(alpha = g.alpha)
    withTransform({
        translate(g.x * size.width, g.y * size.height)
        scale(1f, ry / rx, pivot = Offset.Zero)
    }) {
        drawCircle(
            Brush.radialGradient(0f to color, g.stop to color.copy(alpha = 0f), center = Offset.Zero, radius = rx),
            radius = rx, center = Offset.Zero,
        )
    }
}

// ---------------------------------------------------------------------
// البلاطة المتكررة: صورة (نقاط، شبكة، حبيبات) أو قناع يُلوَّن بلون الملمس
// ---------------------------------------------------------------------

private class Tile(val w: Float, val h: Float, val mask: Boolean, val noise: Float = 0f, val draw: DrawScope.(ink: Color, primary: Color) -> Unit = { _, _ -> })

private class TextureSpec(val glows: List<Glow>, val tile: Tile?, val tx: Float) {
    fun color(primary: Color) = primary.copy(alpha = tx)
}

val Textures = setOf("none", "mesh", "dots", "grid", "waves", "arabesque", "grain", "pinstripe", "leaves", "ferns", "petals", "stars", "ember")

private fun textureSpec(key: String, dark: Boolean): TextureSpec = when (key) {
    "mesh" -> TextureSpec(
        if (dark) listOf(Glow(.6f, .6f, .08f, 0f, Hue.Primary, .26f), Glow(.55f, .55f, 1f, .12f, Hue.Accent, .234f), Glow(.7f, .6f, .55f, 1.1f, Hue.Mid, .208f))
        else listOf(Glow(.6f, .6f, .08f, 0f, Hue.Primary, .20f), Glow(.55f, .55f, 1f, .12f, Hue.Accent, .18f), Glow(.7f, .6f, .55f, 1.1f, Hue.Mid, .16f)),
        null, 0f,
    )
    "dots" -> TextureSpec(emptyList(), Tile(22f, 22f, false) { ink, _ ->
        drawCircle(ink.copy(alpha = if (dark) 0.13f else 0.11f), radius = 1.35f, center = Offset(11f, 11f))
    }, 0f)
    "grid" -> TextureSpec(emptyList(), Tile(28f, 28f, false) { ink, _ ->
        val col = ink.copy(alpha = if (dark) 0.06f else 0.05f)
        drawRect(col, Offset.Zero, Size(28f, 1f))
        drawRect(col, Offset.Zero, Size(1f, 28f))
    }, 0f)
    "waves" -> TextureSpec(emptyList(), Tile(120f, 40f, true) { _, _ ->
        drawPath(svgPath("M0 20 Q15 8 30 20 T60 20 T90 20 T120 20"), Color.Black, style = Stroke(1.4f))
        drawPath(svgPath("M0 34 Q15 22 30 34 T60 34 T90 34 T120 34"), Color.Black, style = Stroke(1f))
    }, if (dark) 0.16f else 0.12f)
    "arabesque" -> TextureSpec(emptyList(), Tile(64f, 64f, true) { _, _ ->
        val ink = MarkInk(0.225f, 1f)
        rect(18f, 18f, 28f, 28f, 0f, 0f, 0f, ink)
        rect(18f, 18f, 28f, 28f, 45f, 32f, 32f, ink)
        circle(32f, 32f, 5f, ink)
        drawPath(svgPath("M0 0l8 8M64 0l-8 8M0 64l8-8M64 64l-8-8M32 0v6M32 64v-6M0 32h6M64 32h-6"), Color.Black, style = Stroke(1f))
    }, if (dark) 0.22f else 0.20f)
    "grain" -> TextureSpec(emptyList(), Tile(160f, 160f, false, noise = if (dark) 0.09f else 0.06f), 0f)
    "ember" -> TextureSpec(
        if (dark) listOf(Glow(.58f, .62f, 0f, 0f, Hue.Primary, .26f), Glow(.46f, .58f, 1f, 1f, Hue.Accent, .221f), Glow(.42f, .48f, 0f, 1f, Hue.Mid, .156f, .72f))
        else listOf(Glow(.58f, .62f, 0f, 0f, Hue.Primary, .32f), Glow(.46f, .58f, 1f, 1f, Hue.Accent, .272f), Glow(.42f, .48f, 0f, 1f, Hue.Mid, .192f, .72f)),
        Tile(160f, 160f, false, noise = if (dark) 0.07f else 0.05f), 0f,
    )
    "pinstripe" -> TextureSpec(emptyList(), null, 0f)
    "leaves" -> TextureSpec(emptyList(), Tile(112f, 112f, true) { _, _ ->
        val ink = MarkInk(0.27f, 1f)
        listOf(Triple(18f, 30f, -24f), Triple(92f, 84f, 156f)).forEach { (x, y, r) ->
            group(x, y, r) {
                drawPath(svgPath("M0 0C6 6 14 10 25 12"), Color.Black, style = Stroke(1f, cap = StrokeCap.Round))
                ellipse(7f, -1f, 5.2f, 2.1f, -28f, ink)
                ellipse(11f, 9f, 5.2f, 2.1f, 38f, ink)
                ellipse(17.5f, 4.5f, 5.2f, 2.1f, -18f, ink)
                ellipse(21f, 15.5f, 5f, 2f, 42f, ink)
                circle(26.5f, 12.3f, 2f, ink)
            }
        }
    }, if (dark) 0.16f else 0.15f)
    "ferns" -> TextureSpec(
        if (dark) listOf(Glow(.55f, .45f, .92f, 0f, Hue.Accent, .16f), Glow(.6f, .55f, 0f, 1f, Hue.Primary, .20f, .72f))
        else listOf(Glow(.55f, .45f, .92f, 0f, Hue.Accent, .30f), Glow(.6f, .55f, 0f, 1f, Hue.Primary, .26f, .72f)),
        Tile(128f, 128f, true) { _, _ ->
            val ink = MarkInk(0.33f, 0.9f)
            group(30f, 96f, -22f) {
                drawPath(svgPath("M0 0Q3 -29 0 -58"), Color.Black, style = Stroke(0.9f, cap = StrokeCap.Round))
                FernA.forEach { (cy, rx, ry) ->
                    ellipse(-rx, cy, rx, ry, 32f, ink)
                    ellipse(rx, cy, rx, ry, -32f, ink)
                }
            }
            group(100f, 40f, 148f, 0.72f) {
                drawPath(svgPath("M0 0Q3 -25 0 -50"), Color.Black, style = Stroke(0.9f, cap = StrokeCap.Round))
                FernB.forEach { (cy, rx, ry) ->
                    ellipse(-rx, cy, rx, ry, 32f, ink)
                    ellipse(rx, cy, rx, ry, -32f, ink)
                }
            }
        },
        if (dark) 0.17f else 0.15f,
    )
    "petals" -> TextureSpec(
        if (dark) listOf(Glow(.5f, .45f, 1f, 0f, Hue.Primary, .18f), Glow(.55f, .5f, 0f, 1f, Hue.Accent, .14f, .72f), Glow(.4f, .35f, .45f, .55f, Hue.Mid, .06f))
        else listOf(Glow(.5f, .45f, 1f, 0f, Hue.Primary, .34f), Glow(.55f, .5f, 0f, 1f, Hue.Accent, .36f, .72f), Glow(.4f, .35f, .45f, .55f, Hue.Mid, .14f)),
        Tile(136f, 136f, true) { _, _ ->
            val ink = MarkInk(0.35f, 0.9f)
            val center = MarkInk(1f, 0.9f)
            group(34f, 38f, 12f) {
                for (k in 0 until 5) group(0f, 0f, k * 72f) { ellipse(0f, -8f, 5f, 8f, 0f, ink) }
                circle(0f, 0f, 2.6f, center)
            }
            group(104f, 100f, -20f) {
                for (k in 0 until 5) group(0f, 0f, k * 72f) { ellipse(0f, -6f, 3.7f, 6f, 0f, ink) }
                circle(0f, 0f, 1.9f, center)
            }
            ellipse(92f, 30f, 3.2f, 5.4f, 40f, ink)
            ellipse(58f, 84f, 3.2f, 5.4f, -35f, ink)
            ellipse(16f, 112f, 3.2f, 5.4f, 70f, ink)
            ellipse(120f, 64f, 3.2f, 5.4f, -60f, ink)
        },
        0.20f,
    )
    "stars" -> TextureSpec(
        if (dark) listOf(Glow(.3f, .3f, .88f, .06f, Hue.Moon, .20f), Glow(.6f, .5f, .1f, 0f, Hue.Primary, .26f), Glow(.7f, .55f, .6f, 1.1f, Hue.Accent, .22f))
        else listOf(Glow(.3f, .3f, .88f, .06f, Hue.Mid, .40f), Glow(.6f, .5f, .1f, 0f, Hue.Primary, .30f), Glow(.7f, .55f, .6f, 1.1f, Hue.Accent, .24f)),
        Tile(150f, 150f, true) { _, _ ->
            val star = svgPath("M0 -5C.7 -.7 .7 -.7 5 0C.7 .7 .7 .7 0 5C-.7 .7 -.7 .7 -5 0C-.7 -.7 -.7 -.7 0 -5Z")
            listOf(Triple(38f, 30f, 0.9f), Triple(112f, 88f, 0.62f), Triple(64f, 118f, 0.48f)).forEach { (x, y, k) ->
                group(x, y, 0f, k) { drawPath(star, Color.Black) }
            }
            val dot = Color.Black.copy(alpha = 0.66f)
            listOf(Triple(22f, 64f, .9f), Triple(70f, 18f, .7f), Triple(118f, 50f, 1.1f), Triple(96f, 126f, .8f), Triple(40f, 132f, .6f), Triple(140f, 96f, .7f), Triple(8f, 12f, .6f))
                .forEach { (x, y, r) -> drawCircle(dot, r, Offset(x, y)) }
        },
        if (dark) 0.55f else 0.32f,
    )
    else -> TextureSpec(emptyList(), null, 0f)
}

/** أوراق السرخس: (موضعها على الساق، نصف قطرها الطويل، والقصير) */
private val FernA = listOf(Triple(-6.4f, 8.1f, 3.1f), Triple(-12.9f, 7.4f, 2.8f), Triple(-19.3f, 6.6f, 2.5f), Triple(-25.8f, 5.9f, 2.2f), Triple(-32.2f, 5.2f, 2.0f), Triple(-38.7f, 4.5f, 1.7f), Triple(-45.1f, 3.8f, 1.4f), Triple(-51.6f, 3.0f, 1.1f))
private val FernB = listOf(Triple(-6.2f, 8.0f, 3.0f), Triple(-12.5f, 7.2f, 2.7f), Triple(-18.8f, 6.4f, 2.4f), Triple(-25.0f, 5.6f, 2.1f), Triple(-31.2f, 4.8f, 1.8f), Triple(-37.5f, 4.0f, 1.5f), Triple(-43.8f, 3.2f, 1.2f))

/** تعبئة شفافة جزئياً وحد كامل (fill-opacity وstroke-width في ملف SVG) */
private class MarkInk(val fill: Float, val stroke: Float)

private fun DrawScope.group(x: Float, y: Float, deg: Float, scale: Float = 1f, block: DrawScope.() -> Unit) {
    withTransform({
        translate(x, y)
        if (deg != 0f) rotate(deg, pivot = Offset.Zero)
        if (scale != 1f) scale(scale, scale, pivot = Offset.Zero)
    }, block)
}

private fun DrawScope.ellipse(cx: Float, cy: Float, rx: Float, ry: Float, deg: Float, ink: MarkInk) {
    group(cx, cy, deg) {
        val tl = Offset(-rx, -ry)
        val sz = Size(rx * 2, ry * 2)
        if (ink.fill > 0f) drawOval(Color.Black.copy(alpha = ink.fill), tl, sz)
        if (ink.stroke > 0f) drawOval(Color.Black, tl, sz, style = Stroke(ink.stroke))
    }
}

private fun DrawScope.circle(cx: Float, cy: Float, r: Float, ink: MarkInk) {
    if (ink.fill > 0f) drawCircle(Color.Black.copy(alpha = ink.fill), r, Offset(cx, cy))
    if (ink.stroke > 0f) drawCircle(Color.Black, r, Offset(cx, cy), style = Stroke(ink.stroke))
}

private fun DrawScope.rect(x: Float, y: Float, w: Float, h: Float, deg: Float, px: Float, py: Float, ink: MarkInk) {
    withTransform({ if (deg != 0f) rotate(deg, pivot = Offset(px, py)) }) {
        if (ink.fill > 0f) drawRect(Color.Black.copy(alpha = ink.fill), Offset(x, y), Size(w, h))
        if (ink.stroke > 0f) drawRect(Color.Black, Offset(x, y), Size(w, h), style = Stroke(ink.stroke))
    }
}

private fun svgPath(d: String) = PathParser().parsePathString(d).toPath()

/** رسم البلاطة مرة بدقة الشاشة؛ الحبيبات ضجيج ثابت (لا يتغير بين التشغيلات) */
private fun buildTile(t: Tile, density: Float, ink: Color, primary: Color): ImageBitmap {
    val w = ceil(t.w * density).roundToInt().coerceAtLeast(1)
    val h = ceil(t.h * density).roundToInt().coerceAtLeast(1)
    val bmp = ImageBitmap(w, h)
    val canvas = Canvas(bmp)
    if (t.noise > 0f) {
        // حبيبات: نقاط سوداء بشفافية متفاوتة (feTurbulence بشفافية 5–9٪ في الموقع)
        noise(canvas, w, h, t.noise)
        return bmp
    }
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(w.toFloat(), h.toFloat())) {
        scaled(w / t.w, h / t.h) { t.draw(this, ink, primary) }
    }
    return bmp
}

private fun noise(canvas: Canvas, w: Int, h: Int, alpha: Float) {
    val rnd = Random(2026)
    val levels = 12
    val buckets = Array(levels) { ArrayList<Offset>(w * h / levels + 8) }
    for (y in 0 until h) for (x in 0 until w) {
        val v = (rnd.nextFloat() + rnd.nextFloat()) / 2f
        buckets[(v * levels).toInt().coerceIn(0, levels - 1)].add(Offset(x + 0.5f, y + 0.5f))
    }
    val paint = Paint().apply { strokeWidth = 1f; strokeCap = StrokeCap.Square }
    buckets.forEachIndexed { i, pts ->
        paint.color = Color.Black.copy(alpha = alpha * (i + 0.5f) / levels)
        canvas.drawPoints(PointMode.Points, pts, paint)
    }
}

private fun DrawScope.scaled(sx: Float, sy: Float, block: DrawScope.() -> Unit) =
    withTransform({ scale(sx, sy, pivot = Offset.Zero) }, block)
