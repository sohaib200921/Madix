package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.gfx.BitmapShader
import com.madixnexus.desktop.gfx.BlurMaskFilter
import com.madixnexus.desktop.gfx.Canvas
import com.madixnexus.desktop.gfx.ComposeShader
import com.madixnexus.desktop.gfx.LinearGradient
import com.madixnexus.desktop.gfx.Matrix
import com.madixnexus.desktop.gfx.Paint
import com.madixnexus.desktop.gfx.PorterDuff
import com.madixnexus.desktop.gfx.RenderEffect
import com.madixnexus.desktop.gfx.RuntimeShader
import com.madixnexus.desktop.gfx.Shader
import com.madixnexus.desktop.gfx.asAndroidPath
import com.madixnexus.desktop.gfx.createBitmap
import com.madixnexus.desktop.gfx.nativeCanvas
import com.madixnexus.desktop.gfx.withClip
import com.madixnexus.desktop.gfx.withSave
import com.madixnexus.desktop.ui.theme.Effects
import com.madixnexus.desktop.ui.theme.Glass
import com.madixnexus.desktop.ui.theme.LocalPalette
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Solid
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** أنواع الأسطح: بطاقة، وزر دائري، وعنصر بارز (زر أو تبويب مختار)، ومقبض ينزلق في مجرى بين خيارات */
enum class Pane(internal val bezel: Float, internal val bend: Float, internal val lift: Float) {
    Card(22f, 32f, 1f),
    Round(14f, 17f, 0.7f),
    Lit(12f, 10f, 0.6f),
    Thumb(12f, 10f, 0.6f);

    internal val bright get() = this == Lit || this == Thumb
}

/**
 * سطح زجاجي: يرى الخلفية من ورائه مموّهة، ومن أندرويد 13 تنثني عند حوافه كالعدسة. فوقها طبقة بيضاء شفافة
 * ولمعة علوية وحد يلمع عند زاويتين. ما كان على زجاج أصلاً ([LocalOnGlass]) يبقى طبقة شفافة فوقه.
 * وفي التصميم المصمت ([Solid]) بطاقة بلونها وظلها الناعم، وما عليها قطعة بدرجة أخرى بلا ظل.
 */
fun Modifier.glass(shape: Shape = CardShape, pane: Pane = Pane.Card, tint: Color = Color.Unspecified, shade: Boolean = true): Modifier =
    this then GlassElement(shape, pane, tint, shade)

/** الخلفية نفسها فوق ما يمرّ تحتها وحافتها تذوب: تخفي المحتوى خلف العنوان بلا حد ظاهر، لأن الخلفية ثابتة مكانها */
fun Modifier.veil(fade: Dp, bottom: Boolean = false, strength: () -> Float = { 1f }): Modifier = this then VeilElement(fade, bottom, strength)

/** سطح التنبيهات وما يطفو فوق صفحة واضحة: جليد مصنفر لا يبين ما خلفه، يُقرأ فوقه أي نص */
fun Modifier.frost(shape: Shape): Modifier = this then FrostElement(shape, clear = false, sink = 0.dp, shade = false)

/**
 * سطح النوافذ: زجاج يشفّ عمّا خلفه، وما خلفه مموّه أصلاً ([hazy]).
 * [sink] ما ينزل منه تحت أسفل الشاشة فلا يظهر له حد هناك، و[shade] ظله حوله.
 */
fun Modifier.window(shape: Shape, sink: Dp = 0.dp, shade: Boolean = false): Modifier = this then FrostElement(shape, clear = true, sink, shade)

/**
 * ما بداخله يُرى من خلف زجاج بقدر [depth]: مموّه وعليه لون الخلفية. صفر كما هو، وواحد كله.
 * [bare]: ما بداخله شفاف فوق الخلفية، فتتموّه هي معه. و[cover] ما تغطيه الخلفية منه، وإلا فما يناسب الوضع.
 */
fun Modifier.hazy(shape: Shape = RectangleShape, bare: Boolean = false, cover: Float = Float.NaN, depth: () -> Float): Modifier =
    this then HazeElement(shape, bare, cover, depth) then Modifier.graphicsLayer {
        val d = depth().coerceIn(0f, 1f)
        val r = blurRadius(HazeSigma.toPx() * d)
        renderEffect = if (LiveBlur && d > 0f) BlurEffect(r, r, TileMode.Clamp) else null
        this.shape = shape
        clip = d > 0f
    }

/** تمويه ما يُرسم حياً: يُحسب من جديد في كل صورة، فلا يُستعمل حيث يرسم المعالج */
internal val LiveBlur get() = !Effects.light

private val HazeSigma = 11.dp

/** تصغير ما يُموَّه مرة واحدة */
private const val SMALLER = 4f

// ---------------------------------------------------------------------
// ألوان الزجاج في كل وضع
// ---------------------------------------------------------------------

internal class Look(
    val fill: IntArray, val lit: IntArray, val rim: IntArray, val gloss: Int, val pool: Int,
    val shade: Color, val shadeAlpha: Float, val frost: IntArray, val solid: Int? = null,
    // النوافذ: لون زجاجها، ثم ما يغطي ما تحتها من لون الخلفية ومن الظل
    val pane: IntArray, val cover: Float, val dusk: Color,
)

private fun white(a: Float) = Color.White.copy(alpha = a).toArgb()

internal val LightLook = Look(
    fill = intArrayOf(white(0.58f), white(0.32f), white(0.42f)),
    lit = intArrayOf(white(0.96f), white(0.72f), white(0.60f)),
    rim = intArrayOf(white(1f), white(0.34f), white(0.22f), white(0.95f)),
    gloss = white(0.75f), pool = white(0.34f),
    shade = Color(0xFF0A3278), shadeAlpha = 0.46f,
    frost = intArrayOf(white(0.80f), white(0.66f), white(0.72f)),
    pane = intArrayOf(white(0.78f), white(0.58f), white(0.66f)), cover = 0.44f, dusk = Color(0x1A0B2B66),
)
internal val DarkLook = Look(
    fill = intArrayOf(white(0.115f), white(0.045f), white(0.07f)),
    lit = intArrayOf(white(0.21f), white(0.13f), white(0.10f)),
    rim = intArrayOf(white(0.44f), white(0.11f), white(0.06f), white(0.30f)),
    gloss = white(0.20f), pool = white(0.04f),
    shade = Color.Black, shadeAlpha = 0.62f,
    frost = intArrayOf(Color(0xE6152847).toArgb(), Color(0xEB0D1B36).toArgb(), Color(0xEB0F1F3D).toArgb()),
    pane = intArrayOf(Color(0xB81C335C).toArgb(), Color(0xC20E1D3B).toArgb(), Color(0xBD142547).toArgb()), cover = 0.42f, dusk = Color(0x4D000814),
)
internal val BlackLook = Look(
    fill = intArrayOf(white(0.10f), white(0.055f), white(0.07f)),
    lit = intArrayOf(white(0.26f), white(0.15f), white(0.12f)),
    rim = intArrayOf(white(0.30f), white(0.10f), white(0.06f), white(0.20f)),
    gloss = white(0.12f), pool = 0,
    shade = Color.Black, shadeAlpha = 0f,
    frost = intArrayOf(Color(0xFF141A26).toArgb(), Color(0xFF0C1019).toArgb(), Color(0xFF0E131D).toArgb()),
    solid = Color.Black.toArgb(),
    pane = intArrayOf(Color(0xD61A2130).toArgb(), Color(0xE00E131D).toArgb(), Color(0xDB131924).toArgb()), cover = 0f, dusk = Color(0x99000000),
)

internal val Palette.black get() = dark && bg == Color.Black

internal fun lookOf(p: Palette): Look {
    val glass = p.skin.glass ?: return if (p.black) BlackLook else if (p.dark) DarkLook else LightLook
    return if (p.black) OwnBlack.getOrPut(glass) { BlackLook.toned(glass, dark = true) } else OwnLooks.getOrPut(glass) { (if (p.dark) DarkLook else LightLook).toned(glass, p.dark) }
}

private val OwnLooks = ConcurrentHashMap<Glass, Look>()
private val OwnBlack = ConcurrentHashMap<Glass, Look>()

/** الزجاج نفسه بصبغة تصميمه: بياضه وظله في الفاتح، ولون نوافذه في الداكن. وفي الأسود يغمق فوق السواد */
private fun Look.toned(g: Glass, dark: Boolean): Look {
    // نوافذه أكثر بياضاً: ما خلفها ملوّن، فلا يتسخ بما يمرّ وراءها
    if (!dark) return Look(g.milk.map(::white).toIntArray(), lit, rim, gloss, pool, g.shade, shadeAlpha, frost, solid, intArrayOf(white(0.86f), white(0.72f), white(0.78f)), 0.54f, g.shade.copy(alpha = 0.10f))
    fun night(like: IntArray, black: Float) = IntArray(like.size) { i -> lerp(g.night[i], Color.Black, black).copy(alpha = Color(like[i]).alpha).toArgb() }
    val deep = if (solid == null) 0f else 0.45f
    // المختار أهدأ قليلاً: صفحته ملوّنة، وفوقه كلمة بلون التصميم
    val chosen = if (solid == null) IntArray(lit.size) { i -> Color(lit[i]).let { it.copy(alpha = it.alpha * 0.8f) }.toArgb() } else lit
    return Look(fill, chosen, rim, gloss, pool, shade, shadeAlpha, night(frost, deep), solid, night(pane, deep), cover, dusk)
}

private val FillStops = floatArrayOf(0f, 0.6f, 1f)
private val RampStops = floatArrayOf(0f, 1f)
internal val RimStops = floatArrayOf(0f, 0.3f, 0.62f, 1f)

/** تدرّج بزاوية كما في CSS: طرفاه عند زوايا المستطيل */
internal fun slope(w: Float, h: Float, degrees: Double, colors: IntArray, stops: FloatArray): LinearGradient {
    val a = Math.toRadians(degrees)
    val dx = sin(a).toFloat()
    val dy = -cos(a).toFloat()
    val half = (abs(w * dx) + abs(h * dy)) / 2f
    return LinearGradient(w / 2 - dx * half, h / 2 - dy * half, w / 2 + dx * half, h / 2 + dy * half, colors, stops, Shader.TileMode.CLAMP)
}

/** الرسم كله على خيط الواجهة، وقائمة الرسم تنسخ الفرشاة عند تسجيلها؛ فتكفي واحدة مشتركة */
@PublishedApi
internal val brush = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

internal inline fun paint(block: Paint.() -> Unit): Paint = brush.apply {
    shader = null
    maskFilter = null
    style = Paint.Style.FILL
    color = 0xFF000000.toInt()
    block()
}

/** شكل السطح محسوباً: مستطيل مدوّر واحد إن أمكن (أسرع رسماً)، وإلا مسار */
private class Cut(outline: Outline, val size: Size) {
    val radii = FloatArray(4)
    val radius: Float
    val path: com.madixnexus.desktop.gfx.Path?
    val round = outline is Outline.Rounded || outline is Outline.Rectangle

    init {
        if (outline is Outline.Rounded) outline.roundRect.run {
            radii[0] = topLeftCornerRadius.x
            radii[1] = topRightCornerRadius.x
            radii[2] = bottomRightCornerRadius.x
            radii[3] = bottomLeftCornerRadius.x
        }
        radius = radii[0]
        path = if (round && radii.all { it == radius }) null else Path().apply { addOutline(outline) }.asAndroidPath()
    }

    fun fill(canvas: com.madixnexus.desktop.gfx.Canvas, p: Paint) {
        if (path == null) canvas.drawRoundRect(0f, 0f, size.width, size.height, radius, radius, p) else canvas.drawPath(path, p)
    }

    /** خط على الحافة من داخلها */
    fun edge(canvas: com.madixnexus.desktop.gfx.Canvas, width: Float, p: Paint) {
        val i = width / 2
        p.style = Paint.Style.STROKE
        if (path == null) {
            p.strokeWidth = width
            canvas.drawRoundRect(i, i, size.width - i, size.height - i, radius - i, radius - i, p)
        } else {
            // خط ضعف العرض محصور داخل الشكل: يبقى نصفه الداخلي
            p.strokeWidth = width * 2
            canvas.withClip(path) { drawPath(path, p) }
        }
    }
}

private abstract class Placed : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode, CompositionLocalConsumerModifierNode {
    protected var at = Offset.Zero
        private set

    /** مكان السطح فوق الخلفية: يُعاد رسمه وحده حين يتغير */
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val ground = currentValueOf(LocalScene)?.place?.takeIf { it.isAttached } ?: return
        // النوافذ والأوراق شجرة رسم أخرى: مكانها يُعرف من الشاشة لا من الصفحة
        val now = if (coordinates.findRootCoordinates() == ground.findRootCoordinates()) ground.localPositionOf(coordinates, Offset.Zero)
        else coordinates.positionOnScreen() - ground.positionOnScreen()
        if (now != at) {
            at = now
            invalidateDraw()
        }
    }
}

// ---------------------------------------------------------------------
// السطح الزجاجي
// ---------------------------------------------------------------------

private data class GlassElement(val shape: Shape, val pane: Pane, val tint: Color, val shade: Boolean) : ModifierNodeElement<GlassNode>() {
    override fun create() = GlassNode(shape, pane, tint, shade)
    override fun update(node: GlassNode) = node.set(shape, pane, tint, shade)
    override fun InspectorInfo.inspectableProperties() {
        name = "glass"
    }
}

private class GlassNode(var shape: Shape, var pane: Pane, var tint: Color, var shade: Boolean) : Placed() {
    private var painter = PanePainter(shape, pane)

    fun set(shape: Shape, pane: Pane, tint: Color, shade: Boolean) {
        if (shape != this.shape || pane != this.pane) painter = PanePainter(shape, pane)
        this.shape = shape
        this.pane = pane
        this.tint = tint
        this.shade = shade
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        if (size.minDimension <= 0f) return drawContent()
        val palette = currentValueOf(LocalPalette)
        val onGlass = currentValueOf(LocalOnGlass)
        val ice = if (onGlass) null else currentValueOf(LocalScene)?.ice
        painter.under(this, size, at, palette, ice, onGlass, tint, shade)
        drawContent()
        painter.over(this, tint, palette)
    }
}

/** أكبر طلاء يُحفظ، بالنقاط */
private const val BAKED_MOST = 3_000_000L

/** رسم لوح الزجاج نفسه: ما تحت محتواه، ثم الحد اللامع فوقه */
private class PanePainter(private val shape: Shape, private val pane: Pane) {
    private var figure: Cut? = null
    private var key: Any? = null
    private var fill: Shader? = null
    private var rim: Shader? = null
    private var pool: Shader? = null
    private var gloss: Shader? = null
    private var ramp: Shader? = null
    private var rampFor: Any? = null

    // للتأثيرات الخفيفة: طلاء السطح محفوظاً، وما رُسم له
    private var baked: Bitmap? = null
    private var bakedFor: Any? = null

    private fun prepare(scope: DrawScope, size: Size, look: Look, lit: Boolean): Cut {
        val dp = scope.density
        val now = listOf(size, scope.layoutDirection, dp, look, lit)
        figure?.takeIf { key == now }?.let { return it }
        val w = size.width
        val h = size.height
        fill = slope(w, h, 155.0, if (lit) look.lit else look.fill, FillStops)
        rim = slope(w, h, 135.0, look.rim, RimStops)
        gloss = LinearGradient(0f, 0f, 0f, min(h, 14 * dp), look.gloss, look.gloss and 0xFFFFFF, Shader.TileMode.CLAMP)
        val deep = min(h * 0.4f, 18 * dp)
        pool = if (look.pool == 0) null else LinearGradient(0f, h - deep, 0f, h, look.pool and 0xFFFFFF, look.pool, Shader.TileMode.CLAMP)
        key = now
        return Cut(shape.createOutline(size, scope.layoutDirection, scope), size).also { figure = it }
    }

    fun under(scope: DrawScope, size: Size, at: Offset, palette: Palette, ice: Ice?, onGlass: Boolean, tint: Color, shade: Boolean) {
        val look = lookOf(palette)
        // في الداكن لا يُضاء الملوّن: يضيع نصه الفاتح فوق البياض
        val f = prepare(scope, size, look, lit = pane.bright && (tint == Color.Unspecified || !palette.dark))
        val dp = scope.density
        val canvas = scope.drawContext.canvas.nativeCanvas
        val solid = palette.skin.solid
        val page = ice?.takeIf { palette.skin.mist != null }
        // ما رُسم يُعاد كما هو مع كل صورة للنافذة: ما خلف السطح يتبع مكانه، وما عداه صورة واحدة تُنسخ
        val m = margin(dp, onGlass, shade)
        val whole = if (!Effects.light) null else listOf(key, palette, onGlass, tint, shade).let { now ->
            if (now != bakedFor) {
                bakedFor = now
                baked = bake(f, m) { to ->
                    if (solid != null) plain(to, f, solid, palette, null, onGlass, tint, shade, dp, hollow = true) else coat(to, f, look, palette, null, Offset.Zero, onGlass, tint, shade, dp, hollow = true)
                }
            }
            baked
        }
        if (whole != null) {
            when {
                solid == null -> ice?.let { f.fill(canvas, paint { shader = it.hazeAt(at) }) }
                solid.card.alpha < 1f && !onGlass && page != null -> f.fill(canvas, paint { shader = page.clearAt(at) })
            }
            canvas.drawBitmap(whole, -m, -m, paint { })
            return
        }
        if (solid != null) plain(canvas, f, solid, palette, page?.clearAt(at), onGlass, tint, shade, dp) else coat(canvas, f, look, palette, ice, at, onGlass, tint, shade, dp)
    }

    /** طلاء السطح صورةً بهامش [m] لظله، وnull لما هو أكبر من أن يُحفظ */
    private fun bake(f: Cut, m: Float, draw: (com.madixnexus.desktop.gfx.Canvas) -> Unit): Bitmap? {
        val w = ceil(f.size.width + 2 * m).toInt()
        val h = ceil(f.size.height + 2 * m).toInt()
        if (w.toLong() * h > BAKED_MOST) return null
        return createBitmap(w, h).also { b -> draw(Canvas(b).apply { translate(m, m) }); b.keep() }
    }

    /** ما يبلغه الظل خارج السطح، نقاطاً صحيحة كي تُنسخ الصورة في مكانها بلا تنعيم */
    private fun margin(dp: Float, onGlass: Boolean, shade: Boolean) = ceil((if (!shade) 1f else if (onGlass || pane == Pane.Round) 14f else 76f) * dp)

    private fun coat(canvas: com.madixnexus.desktop.gfx.Canvas, f: Cut, look: Look, palette: Palette, ice: Ice?, at: Offset, onGlass: Boolean, tint: Color, shade: Boolean, dp: Float, hollow: Boolean = ice == null) {
        // الظل: عريض تحت البطاقة، وخفيف حولها. ما على زجاج لا يلقي ظلاً عريضاً
        if (shade) shadow(canvas, f, look.shade, look.shadeAlpha, dp, wide = !onGlass && pane != Pane.Round, lift = pane.lift, hollow = hollow)
        when {
            ice != null -> f.fill(
                canvas,
                paint {
                    shader = if (f.round && !Effects.light) Lens.over(ice, at, f, pane.bezel * dp, pane.bend * dp) else ice.hazeAt(at)
                },
            )
            look.solid != null && !onGlass -> f.fill(canvas, paint { color = look.solid })
        }
        f.fill(canvas, paint { shader = fill })
        if (tint != Color.Unspecified) f.fill(canvas, paint { color = palette.wash(tint).toArgb() })
        pool?.let { f.fill(canvas, paint { shader = it }) }
        f.edge(canvas, 1.6f * dp, paint { shader = gloss })
    }

    /** السطح المصمت: ظله، ثم لونه حسب مكانه ونوعه، ثم مسحة لون حالته */
    private fun plain(canvas: com.madixnexus.desktop.gfx.Canvas, f: Cut, solid: Solid, palette: Palette, page: Shader?, onCard: Boolean, tint: Color, shade: Boolean, dp: Float, hollow: Boolean = false) {
        val sheer = solid.card.alpha < 1f
        val ring = ringed(solid, tint)
        if (shade && !ring && (!onCard || pane == Pane.Thumb)) shadow(canvas, f, solid.shade, solid.shadeAlpha, dp, wide = !onCard && pane != Pane.Round, lift = pane.lift, hollow = sheer || hollow)
        // البطاقة الشفافة تُرى منها الصفحة، لا ما يمرّ تحتها
        if (sheer && !onCard && page != null) f.fill(canvas, paint { shader = page })
        val body = when {
            pane == Pane.Thumb -> solid.thumb
            ring -> if (onCard) solid.inner else palette.bg
            !onCard || tint != Color.Unspecified -> solid.card
            pane == Pane.Lit -> solid.lit
            else -> solid.inner
        }
        if (body == solid.card && solid.fade != Color.Unspecified) f.fill(canvas, paint { shader = ramp(f.size, solid) }) else f.fill(canvas, paint { color = body.toArgb() })
        if (tint != Color.Unspecified) f.fill(canvas, paint { color = palette.wash(tint, chip = pane.bright).toArgb() })
    }

    private fun ringed(solid: Solid, tint: Color) = solid.ring != Color.Unspecified && pane == Pane.Round && tint == Color.Unspecified

    private fun ramp(size: Size, solid: Solid): Shader = ramp?.takeIf { rampFor == size to solid } ?: slope(size.width, size.height, 165.0, intArrayOf(solid.card.toArgb(), solid.fade.toArgb()), RampStops).also {
        ramp = it
        rampFor = size to solid
    }

    fun over(scope: DrawScope, tint: Color, palette: Palette) {
        val f = figure ?: return
        val dp = scope.density
        val canvas = scope.drawContext.canvas.nativeCanvas
        palette.skin.solid?.let { solid ->
            // المختار بلون التصميم يحمل حداً منه، وما عداه حدّه خفيف في الداكن وحده
            val edge = if (tint != Color.Unspecified && pane.bright) palette.mark(tint).copy(alpha = 0.55f) else if (ringed(solid, tint)) solid.ring else solid.line
            if (edge.alpha > 0f) f.edge(canvas, 1.1f * dp, paint { color = edge.toArgb() })
            return
        }
        f.edge(canvas, 1.2f * dp, paint { shader = rim })
        if (tint != Color.Unspecified) f.edge(canvas, 1f * dp, paint { color = palette.mark(tint).copy(alpha = if (palette.dark) 0.42f else 0.34f).toArgb() })
    }
}

/** ظل عريض تحت السطح ([wide]) وآخر خفيف حوله؛ و[hollow]: تحت زجاج شفاف لا يُرى إلا خارج حدوده */
private fun shadow(canvas: com.madixnexus.desktop.gfx.Canvas, f: Cut, shade: Color, strength: Float, dp: Float, wide: Boolean, lift: Float, hollow: Boolean) {
    if (strength <= 0f) return
    canvas.withSave {
        val w = f.size.width
        val h = f.size.height
        if (hollow) {
            val hole = f.path ?: com.madixnexus.desktop.gfx.Path().apply { addRoundRect(0f, 0f, w, h, f.radius, f.radius, com.madixnexus.desktop.gfx.Path.Direction.CW) }
            clipOutPath(hole)
        }
        val inset = min(22f * dp, w * 0.22f)
        if (wide && h > 30 * dp) {
            val top = min(inset, h * 0.4f)
            val r = (f.radius - inset * 0.4f).coerceAtLeast(6 * dp)
            drawRoundRect(
                inset, top + 22 * dp, w - inset, h - top + 22 * dp, r, r,
                paint {
                    color = shade.copy(alpha = strength * lift).toArgb()
                    maskFilter = Blur.wide(dp)
                },
            )
        }
        drawRoundRect(
            0f, 2 * dp, w, h + 2 * dp, f.radius, f.radius,
            paint {
                color = shade.copy(alpha = 0.10f).toArgb()
                maskFilter = Blur.near(dp)
            },
        )
    }
}

/**
 * لوح زجاج واحد خلف عناصر متتالية من قائمة كسولة: من العنصر [first] إلى [last]، وما بينهما [inside].
 * يُحسب مكانه عند الرسم من ترتيب القائمة نفسها، فيتحرك مع صفوفه بلا تأخر. [pad] ما يزيد عنها يميناً ويساراً.
 */
fun Modifier.glassGroup(state: LazyListState, first: Any, last: Any, pad: Dp, inside: (Any) -> Boolean): Modifier =
    this then GroupElement(state, first, last, pad, inside)

private data class GroupElement(val state: LazyListState, val first: Any, val last: Any, val pad: Dp, val inside: (Any) -> Boolean) : ModifierNodeElement<GroupNode>() {
    override fun create() = GroupNode(this)
    override fun update(node: GroupNode) {
        node.group = this
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "glassGroup"
    }
}

private class GroupNode(var group: GroupElement) : Placed() {
    private val painter = PanePainter(CardShape, Pane.Card)

    override fun ContentDrawScope.draw() {
        val info = group.state.layoutInfo
        val rows = info.visibleItemsInfo.filter { it.key == group.first || it.key == group.last || group.inside(it.key) }
        if (rows.isNotEmpty()) {
            // حافة لم تظهر بعد تُرسم خارج الشاشة
            val beyond = 90.dp.toPx()
            val start = info.viewportStartOffset
            val top = rows.first().let { if (it.key == group.first) (it.offset - start).toFloat() else -beyond }
            val bottom = rows.last().let { if (it.key == group.last) (it.offset + it.size - start).toFloat() else size.height + beyond }
            val side = group.pad.toPx()
            val box = Size(size.width - 2 * side, bottom - top)
            val palette = currentValueOf(LocalPalette)
            val ice = currentValueOf(LocalScene)?.ice
            translate(side, top) {
                painter.under(this, box, at + Offset(side, top), palette, ice, onGlass = false, Color.Unspecified, shade = true)
                painter.over(this, Color.Unspecified, palette)
            }
        }
        drawContent()
    }
}

/** أقنعة الضباب محفوظة لكثافة الشاشة الحالية */
private object Blur {
    private var density = 0f
    private var wide: BlurMaskFilter? = null
    private var near: BlurMaskFilter? = null

    private fun at(dp: Float) {
        if (dp == density) return
        density = dp
        wide = BlurMaskFilter(blurRadius(17 * dp), BlurMaskFilter.Blur.NORMAL)
        near = BlurMaskFilter(blurRadius(3.5f * dp), BlurMaskFilter.Blur.NORMAL)
    }

    fun wide(dp: Float) = at(dp).let { wide }
    fun near(dp: Float) = at(dp).let { near }
}

/** انثناء الخلفية عند حافة الزجاج: كل نقطة قرب الحافة ترى ما هو أقرب إلى الوسط، كعدسة سميكة الطرف */
private object Lens {
    private val shader = RuntimeShader(
        """
        uniform shader ice;
        uniform float2 size;
        uniform float2 at;
        uniform float4 radii;
        uniform float bezel;
        uniform float bend;

        half4 main(float2 p) {
            float2 c = p - size * 0.5;
            float r = c.x < 0.0 ? (c.y < 0.0 ? radii.x : radii.w) : (c.y < 0.0 ? radii.y : radii.z);
            float2 q = abs(c) - size * 0.5 + r;
            float2 n;
            float d;
            if (q.x > 0.0 && q.y > 0.0) {
                float l = max(length(q), 0.001);
                d = r - l;
                n = q / l;
            } else if (q.x > q.y) {
                d = r - q.x;
                n = float2(1.0, 0.0);
            } else {
                d = r - q.y;
                n = float2(0.0, 1.0);
            }
            n *= sign(c);
            float t = clamp(1.0 - d / bezel, 0.0, 1.0);
            float k = 1.0 - sqrt(max(0.0, 1.0 - t * t));
            return ice.eval(p + at - n * k * bend);
        }
        """,
    )

    fun over(ice: Ice, at: Offset, f: Cut, bezel: Float, bend: Float): Shader = shader.apply {
        setInputShader("ice", ice.haze)
        setFloatUniform("size", f.size.width, f.size.height)
        setFloatUniform("at", at.x, at.y)
        setFloatUniform("radii", f.radii[0], f.radii[1], f.radii[2], f.radii[3])
        // في الأسطح القصيرة لا تلتقي الحافتان
        val most = f.size.minDimension / 2
        setFloatUniform("bezel", min(bezel, most))
        setFloatUniform("bend", bend)
    }
}

// ---------------------------------------------------------------------
// ستارة الخلفية فوق المحتوى
// ---------------------------------------------------------------------

private data class VeilElement(val fade: Dp, val bottom: Boolean, val strength: () -> Float) : ModifierNodeElement<VeilNode>() {
    override fun create() = VeilNode(fade, bottom, strength)
    override fun update(node: VeilNode) {
        node.fade = fade
        node.bottom = bottom
        node.strength = strength
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "veil"
    }
}

private class VeilNode(var fade: Dp, var bottom: Boolean, var strength: () -> Float) : Placed() {
    override fun ContentDrawScope.draw() {
        val alpha = strength().coerceIn(0f, 1f)
        val h = size.height
        if (alpha > 0f && h > 0f) {
            val c = currentValueOf(LocalPalette)
            val ice = currentValueOf(LocalScene)?.ice
            val soft = (fade.toPx() / h).coerceIn(0f, 1f)
            val ground = (if (ice == null) c.bg else Color.Black).toArgb()
            val clear = ground and 0xFFFFFF
            // ذوبان بلا حافة: نصفه الأول بطيء
            val mask = if (bottom) LinearGradient(0f, 0f, 0f, h, intArrayOf(clear, half(ground), ground, ground), floatArrayOf(0f, soft * 0.5f, soft, 1f), Shader.TileMode.CLAMP)
            else LinearGradient(0f, 0f, 0f, h, intArrayOf(ground, ground, half(ground), clear), floatArrayOf(0f, 1f - soft, 1f - soft * 0.5f, 1f), Shader.TileMode.CLAMP)
            drawContext.canvas.nativeCanvas.drawRect(
                0f, 0f, size.width, h,
                paint {
                    shader = if (ice == null) mask else ComposeShader(mask, ice.clearAt(at), PorterDuff.Mode.SRC_IN)
                    this.alpha = (alpha * 255).toInt()
                },
            )
        }
        drawContent()
    }

    private fun half(c: Int) = (c and 0xFFFFFF) or (((c ushr 24) * 0.62f).toInt() shl 24)
}

// ---------------------------------------------------------------------
// ما تحت النوافذ، وأسطح النوافذ نفسها
// ---------------------------------------------------------------------

private data class HazeElement(val shape: Shape, val bare: Boolean, val cover: Float, val depth: () -> Float) : ModifierNodeElement<HazeNode>() {
    override fun create() = HazeNode(shape, bare, cover, depth)
    override fun update(node: HazeNode) {
        node.shape = shape
        node.bare = bare
        node.cover = cover
        node.depth = depth
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "hazy"
    }
}

private class HazeNode(var shape: Shape, var bare: Boolean, var cover: Float, var depth: () -> Float) : Placed() {
    /** ما بداخله مموّهاً، محسوباً على ربع مقاسه */
    private fun ContentDrawScope.blurred(): Shader {
        val w = max(1, (size.width / SMALLER).roundToInt())
        val h = max(1, (size.height / SMALLER).roundToInt())
        val small = createBitmap(w, h)
        draw(this, layoutDirection, androidx.compose.ui.graphics.Canvas(small.asImageBitmap()).apply { scale(w / size.width, h / size.height) }, size) { this@blurred.drawContent() }
        small.keep()
        val r = blurRadius(HazeSigma.toPx() / SMALLER)
        val soft = createBitmap(w, h).also { Canvas(it).drawBitmap(small, 0f, 0f, Paint().apply { effect = RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP) }); it.keep() }
        return BitmapShader(soft, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(Matrix().apply { setScale(size.width / w, size.height / h) }) }
    }

    override fun ContentDrawScope.draw() {
        val d = depth().coerceIn(0f, 1f)
        if (d <= 0f || size.minDimension <= 0f) return drawContent()
        val palette = currentValueOf(LocalPalette)
        val look = lookOf(palette)
        val solid = palette.skin.solid
        val ice = currentValueOf(LocalScene)?.ice
        val f = Cut(shape.createOutline(size, layoutDirection, this), size)
        val canvas = drawContext.canvas.nativeCanvas
        fun ground(strength: Float) {
            if (solid != null && (palette.skin.mist == null || ice == null)) f.fill(canvas, paint { color = palette.bg.copy(alpha = strength * d).toArgb() })
            else if (ice != null) f.fill(canvas, paint { shader = ice.hazeAt(at); alpha = (strength * d * 255).roundToInt() })
        }
        if (bare) ground(1f)
        // بلا تمويه حي: تُرسم الصفحة مصغّرة وتُموَّه مرة، وتظهر فوق الواضحة حتى تحل محلها
        val still = if (LiveBlur) null else blurred()
        if (still == null || d < 1f) drawContent()
        still?.let { f.fill(canvas, paint { shader = it; alpha = (d * 255).roundToInt() }) }
        ground(if (!cover.isNaN()) cover else solid?.cover ?: look.cover)
        val dusk = solid?.dusk ?: look.dusk
        f.fill(canvas, paint { color = dusk.copy(alpha = dusk.alpha * d).toArgb() })
    }
}

private data class FrostElement(val shape: Shape, val clear: Boolean, val sink: Dp, val shade: Boolean) : ModifierNodeElement<FrostNode>() {
    override fun create() = FrostNode(shape, clear, sink, shade)
    override fun update(node: FrostNode) = node.set(shape, clear, sink, shade)
    override fun InspectorInfo.inspectableProperties() {
        name = "frost"
    }
}

private class FrostNode(var shape: Shape, var clear: Boolean, var sink: Dp, var shade: Boolean) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private var figure: Cut? = null
    private var key: Any? = null
    private var fill: Shader? = null
    private var rim: Shader? = null
    private var gloss: Shader? = null

    fun set(shape: Shape, clear: Boolean, sink: Dp, shade: Boolean) {
        this.shape = shape
        this.clear = clear
        this.sink = sink
        this.shade = shade
        key = null
        invalidateDraw()
    }

    private fun DrawScope.prepare(look: Look): Cut {
        val now = listOf(size, layoutDirection, density, look)
        figure?.takeIf { key == now }?.let { return it }
        val box = Size(size.width, size.height + sink.toPx())
        fill = slope(box.width, box.height, 165.0, if (clear) look.pane else look.frost, FillStops)
        rim = slope(box.width, box.height, 135.0, look.rim, RimStops)
        gloss = LinearGradient(0f, 0f, 0f, 16 * density, look.gloss, look.gloss and 0xFFFFFF, Shader.TileMode.CLAMP)
        key = now
        return Cut(shape.createOutline(box, layoutDirection, this), box).also { figure = it }
    }

    override fun ContentDrawScope.draw() {
        if (size.minDimension <= 0f) return drawContent()
        val palette = currentValueOf(LocalPalette)
        val look = lookOf(palette)
        val f = prepare(look)
        val canvas = drawContext.canvas.nativeCanvas
        val solid = palette.skin.solid
        if (solid != null) {
            if (shade) shadow(canvas, f, solid.shade, solid.shadeAlpha, density, wide = true, lift = 1f, hollow = false)
            f.fill(canvas, paint { color = palette.raised.toArgb() })
            drawContent()
            if (solid.line.alpha > 0f) f.edge(canvas, 1.1f * density, paint { color = solid.line.toArgb() })
            return
        }
        if (shade) shadow(canvas, f, look.shade, look.shadeAlpha, density, wide = true, lift = 1f, hollow = clear)
        if (!clear) {
            f.fill(canvas, paint { color = palette.raised.toArgb() })
            // أسفل الخلفية هو ما تجلس عليه النوافذ عادة
            val ice = currentValueOf(LocalScene)?.ice
            if (ice != null) f.fill(canvas, paint { shader = ice.hazeAt(Offset(0f, (ice.size.height - size.height).coerceAtLeast(0f))) })
        }
        f.fill(canvas, paint { shader = fill })
        if (clear) f.edge(canvas, 1.6f * density, paint { shader = gloss })
        drawContent()
        f.edge(canvas, 1.2f * density, paint { shader = rim })
    }
}
