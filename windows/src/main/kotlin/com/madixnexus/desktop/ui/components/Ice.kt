package com.madixnexus.desktop.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.gfx.BitmapShader
import com.madixnexus.desktop.gfx.BlurMaskFilter
import com.madixnexus.desktop.gfx.Canvas
import com.madixnexus.desktop.gfx.LinearGradient
import com.madixnexus.desktop.gfx.Matrix
import com.madixnexus.desktop.gfx.Paint
import com.madixnexus.desktop.gfx.RadialGradient
import com.madixnexus.desktop.gfx.RectF
import com.madixnexus.desktop.gfx.Shader
import com.madixnexus.desktop.gfx.asAndroidPath
import com.madixnexus.desktop.gfx.bounds
import com.madixnexus.desktop.gfx.createBitmap
import com.madixnexus.desktop.gfx.scale
import com.madixnexus.desktop.gfx.withTranslation
import com.madixnexus.desktop.ui.theme.Effects
import com.madixnexus.desktop.ui.theme.Mist
import com.madixnexus.desktop.ui.theme.Theme
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خلفية التطبيق: طيّات ضوء بلون الجليد، ثابتة والصفحات تمرّ فوقها. تُرسم مرة لكل مقاس ووضع في صورة،
 * ومعها نسخة ضبابية منها يراها الزجاج من خلفه: لا يُحسب ضباب أثناء التمرير، والشكل واحد على كل إصدارات أندرويد.
 */
class Ice internal constructor(sharp: Bitmap, soft: Bitmap, val size: Size) {
    internal val softened = soft
    val image = sharp.asImageBitmap()
    internal val soft = soft.asImageBitmap()

    /** الصورتان فرشاتين بإحداثيات الخلفية على الشاشة */
    private val clearScale = Matrix().apply { setScale(size.width / sharp.width, size.height / sharp.height) }
    private val hazeScale = Matrix().apply { setScale(size.width / soft.width, size.height / soft.height) }
    private val clear = BitmapShader(sharp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    internal val haze = BitmapShader(soft, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(hazeScale) }
    private val moved = BitmapShader(soft, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val matrix = Matrix()

    /** الخلفية كما يراها سطح مكانه [at] على الشاشة */
    internal fun clearAt(at: Offset) = clear.also { it.place(clearScale, at) }

    internal fun hazeAt(at: Offset) = moved.also { it.place(hazeScale, at) }

    /** الخلفية مكبّرة [zoom] حول [pivot] */
    internal fun closer(zoom: Float, pivot: Offset): Shader = clear.also {
        matrix.set(clearScale)
        matrix.postScale(zoom, zoom, pivot.x, pivot.y)
        it.setLocalMatrix(matrix)
    }

    private fun Shader.place(scale: Matrix, at: Offset) {
        matrix.set(scale)
        matrix.postTranslate(-at.x, -at.y)
        setLocalMatrix(matrix)
    }
}

/**
 * ما تختلف به خلفية عن أخرى: المقاس، والوضع، واختيار المسؤول من صفحة التصاميم.
 * ولمشهد الإقلاع في تصميم بلا جليد: [hue] درجة لونه بدل الأزرق، و[black] أرضية سوداء.
 * و[mist] صفحة التصميم الملوّنة بدل الجليد كله.
 */
@Immutable
internal data class IceKey(
    val width: Int, val height: Int, val dark: Boolean, val plain: Boolean, val folds: Boolean, val tint: Color,
    val hue: Color = Color.Unspecified, val black: Boolean = false, val mist: Mist? = null,
    /** بمقاس الشاشة نقطة بنقطة: تُنسخ كما هي ولا يمدّها المعالج مع كل رسم */
    val full: Boolean = false,
)

internal fun iceKey(size: IntSize, dark: Boolean, page: PageSurface, mist: Mist? = null): IceKey? = when {
    page.black || size.width <= 0 || size.height <= 0 -> null
    mist != null -> IceKey(size.width, size.height, dark, page.background == "plain", folds = false, tint = Color.Unspecified, mist = mist)
    else -> IceKey(
        size.width, size.height, dark, page.background == "plain", page.texture == "mesh",
        if (page.background == "tinted") page.primary else Color.Unspecified,
    )
}

/** الخلفيات المرسومة، مشتركة بين الشاشات ومعاينات مكتبة التصاميم */
internal object Ices {
    private const val KEPT = 5

    /** ما هو بمقاس الشاشة كبير: الحالي والذي قبله */
    private const val KEPT_FULL = 2
    private val made = ConcurrentHashMap<IceKey, Ice>()
    private val order = ArrayDeque<IceKey>()

    /** ظهرت أول خلفية في هذا التشغيل: شاشة الإقلاع تنتظرها، فيُفتح التطبيق عليها جاهزة */
    @Volatile
    var started = false

    fun ready(key: IceKey): Ice? = made[key]

    /** خارج خيط الواجهة: عشرات أجزاء الثانية في أول مرة لكل مقاس ووضع */
    @Synchronized
    fun make(key: IceKey): Ice = made[key] ?: drawIce(key).also {
        made[key] = it
        order.addLast(key)
        while (order.size > KEPT) made.remove(order.removeFirst())
        order.filter { it.full }.dropLast(KEPT_FULL).forEach { old -> order.remove(old); made.remove(old) }
    }
}

/** المشهد الذي يطفو فوقه الزجاج: الخلفية ومكانها على الشاشة */
@Stable
class Scene internal constructor(ready: Ice?) {
    var ice by mutableStateOf(ready)
        internal set
    internal var place: LayoutCoordinates? = null
}

val LocalScene = staticCompositionLocalOf<Scene?> { null }

/** المحتوى فوق سطح زجاجي أصلاً: ما فيه من زجاج طبقة شفافة فوقه، لا نافذة ثانية على الخلفية */
val LocalOnGlass = staticCompositionLocalOf { false }

/**
 * جزء من شاشة له صفحته الملوّنة [mist] بدل صفحة التصميم: يراها ما بداخله من ستائر وأسطح شفافة، وتبقى ثابتة وهو يمرّ فوقها.
 * بلا [mist] يبقى على صفحة التصميم.
 */
@Composable
internal fun Scenic(mist: Mist?, content: @Composable BoxScope.() -> Unit) {
    val dark = Theme.c.dark
    val outer = LocalScene.current
    val key = mist?.let { iceKey(LocalWindowInfo.current.containerSize, dark, PageSurface(), it)?.copy(full = Effects.light) }
    val scene = remember(key) { key?.let { Scene(Ices.ready(it)) } }
    LaunchedEffect(key) { if (key != null && scene != null && scene.ice == null) scene.ice = withContext(Dispatchers.Default) { Ices.make(key) } }
    CompositionLocalProvider(LocalScene provides (scene ?: outer)) {
        Box(
            Modifier.fillMaxSize().onPlaced { scene?.place = it }.drawBehind {
                if (scene == null || mist == null) return@drawBehind
                val ice = scene.ice
                if (ice == null) drawRect(mistBrush(mist, mist.base, size)) else drawImage(ice.image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Low)
            },
            content = content,
        )
    }
}

/**
 * خلفية الشاشات. الأولى ترسم الجليد، وما بداخلها من شاشات شفاف فوقه؛ فتتبدل الصفحات والخلفية ثابتة مكانها.
 * [solid]: ترسمه ولو كان خلفها مثله، لما يغطي التطبيق كله (كشاشة توقف الحساب).
 * وهي ما تُفتح النوافذ فوقه ([Floor])؛ و[above] ما يبقى واضحاً فوقها حينئذ. [size] مقاسها إن لم تملأ النافذة (معاينة مصغّرة).
 */
@Composable
fun Backdrop(modifier: Modifier = Modifier, solid: Boolean = false, size: IntSize? = null, above: @Composable BoxScope.() -> Unit = {}, content: @Composable BoxScope.() -> Unit) {
    if (LocalScene.current != null && !solid) {
        Box(modifier.fillMaxSize()) {
            content()
            above()
        }
        return
    }
    val dark = Theme.c.dark
    val page = LocalPageSurface.current
    // التصميم المصمت صفحته لون واحد أو تدرّج خاص به، والأسود لون واحد دائماً
    val skin = Theme.c.skin
    val flat = page.black || skin.solid != null && skin.mist == null
    val ground = Theme.c.bg
    val key = if (flat) null else iceKey(size ?: LocalWindowInfo.current.containerSize, dark, page, skin.mist)?.copy(full = Effects.light)
    val scene = remember(key) { Scene(key?.let(Ices::ready)) }
    val shown = remember(key) { Animatable(if (scene.ice != null) 1f else 0f) }
    LaunchedEffect(key) {
        if (key != null && scene.ice == null) {
            scene.ice = withContext(Dispatchers.Default) { Ices.make(key) }
            if (Ices.started) shown.animateTo(1f, tween(420)) else shown.snapTo(1f)
        }
        if (key != null || flat) Ices.started = true
    }
    val base = remember(key) { key?.let(::baseStops) }
    val floor = rememberFloor()
    CompositionLocalProvider(LocalScene provides scene, LocalOnGlass provides false, LocalFloor provides floor) {
        Box(modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .hazy { floor.depth }
                    .onPlaced { scene.place = it }
                    .drawBehind {
                        if (base == null) {
                            drawRect(ground)
                            return@drawBehind
                        }
                        val ice = scene.ice
                        if (ice == null || shown.value < 1f) drawRect(key?.mist?.let { mistBrush(it, base, this.size) } ?: iceBrush(base, this.size))
                        if (ice != null) {
                            drawImage(ice.image, dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()), alpha = shown.value, filterQuality = FilterQuality.Low)
                        }
                    },
            ) {
                if (page.texture != "mesh") PageTexture(Modifier.matchParentSize())
                content()
            }
            above()
        }
    }
}

// ---------------------------------------------------------------------
// الرسم: مساحة 412×915 تتمدد على مقاس الشاشة
// ---------------------------------------------------------------------

private const val W = 412f
private const val H = 915f

private class Light(val x: Float, val y: Float, val rx: Float, val ry: Float, val color: Color)

private class Fold(path: String, val from: Color, val to: Color) {
    val path = PathParser().parsePathString(path).toPath().asAndroidPath()
}

private const val FOLD_A = "M-40 250C80 130 210 330 460 120V330C250 470 120 270-40 440z"
private const val FOLD_B = "M-40 300C90 190 220 400 460 190V300C260 440 110 270-40 420z"
private const val FOLD_C = "M-40 590C110 450 230 690 460 500V690C260 830 130 620-40 760z"
private const val FOLD_D = "M-40 640C110 520 250 740 460 560V650C260 790 120 610-40 740z"
private const val FOLD_E = "M-40 850C130 720 260 940 460 790V960H-40z"
private const val FOLD_F = "M-40 890C130 770 280 970 460 840V900C290 1010 130 830-40 960z"

private val LightBase = listOf(Color(0xFFEEF6FF), Color(0xFFC3DEFC), Color(0xFF9FC9F8))
private val PlainBase = listOf(Color(0xFFF4F7FB), Color(0xFFDDE6F1), Color(0xFFC6D5E6))
private val DarkBase = listOf(Color(0xFF14315F), Color(0xFF0A1C3D), Color(0xFF050D1F))

private fun ink(rgb: Long, alpha: Float) = Color(rgb or 0xFF000000).copy(alpha = alpha)

private fun IceKey.tone(color: Color) = if (hue == Color.Unspecified) color.toward(tint) else color.toward(hue, 1f)

private fun baseStops(key: IceKey): List<Color> = key.mist?.base ?:
    if (key.black) List(3) { Color.Black } else (if (key.dark) DarkBase else if (key.plain) PlainBase else LightBase).map(key::tone)

private fun iceBrush(stops: List<Color>, size: Size) = Brush.linearGradient(
    0f to stops[0], 0.45f to stops[1], 1f to stops[2],
    start = Offset(size.width * 0.9f, 0f), end = Offset(size.width * 0.1f, size.height),
)

private fun mistBrush(mist: Mist, stops: List<Color>, size: Size) = Brush.verticalGradient(stops, 0f, size.height * mist.end)

private val LightGlows = listOf(
    Light(380f, 60f, 190f, 130f, ink(0xFFFFFF, 0.8f)),
    Light(20f, 420f, 170f, 150f, ink(0x6AAAF6, 0.45f)),
    Light(400f, 640f, 170f, 140f, ink(0x84D4F5, 0.5f)),
)
private val DarkGlows = listOf(
    Light(380f, 60f, 190f, 130f, ink(0x3F7FEA, 0.34f)),
    Light(20f, 420f, 170f, 150f, ink(0x1C56C4, 0.34f)),
    Light(400f, 640f, 170f, 140f, ink(0x1493BE, 0.26f)),
)

private val LightFolds by lazy {
    listOf(
        Fold(FOLD_A, ink(0x3B8AF0, 0.62f), ink(0x9FD4FB, 0.05f)),
        Fold(FOLD_B, ink(0xFFFFFF, 0.95f), ink(0x8FC2FA, 0.1f)),
        Fold(FOLD_C, ink(0x2A74DD, 0.52f), ink(0x6FC8F2, 0.1f)),
        Fold(FOLD_D, ink(0xEAF6FF, 0.95f), ink(0x5EA6F3, 0.15f)),
        Fold(FOLD_E, ink(0x3B8AF0, 0.62f), ink(0x9FD4FB, 0.05f)),
        Fold(FOLD_F, ink(0xFFFFFF, 0.9f), ink(0xA5D5FA, 0.05f)),
    )
}
private val DarkFolds by lazy {
    listOf(
        Fold(FOLD_A, ink(0x2C77EE, 0.40f), ink(0x3FA9F0, 0.03f)),
        Fold(FOLD_B, ink(0xA9CDFF, 0.17f), ink(0x2F74D6, 0.05f)),
        Fold(FOLD_C, ink(0x1F62D0, 0.40f), ink(0x23A3D0, 0.06f)),
        Fold(FOLD_D, ink(0x9CC6FF, 0.15f), ink(0x2C6FD0, 0.06f)),
        Fold(FOLD_E, ink(0x2C77EE, 0.34f), ink(0x3FA9F0, 0.03f)),
        Fold(FOLD_F, ink(0xA9CDFF, 0.18f), ink(0x2F7AD0, 0.03f)),
    )
}

/** اللون بصبغة الهوية: إضاءته وشدته كما هما، ودرجته تميل إلى درجتها بقدر [k] */
private fun Color.toward(tint: Color, k: Float = 0.45f): Color {
    if (tint == Color.Unspecified) return this
    val own = convert(ColorSpaces.Oklab)
    val goal = tint.convert(ColorSpaces.Oklab)
    val reach = hypot(goal.green, goal.blue)
    if (reach < 0.02f) return this
    val chroma = hypot(own.green, own.blue)
    return Color(
        own.red,
        own.green + (goal.green / reach * chroma - own.green) * k,
        own.blue + (goal.blue / reach * chroma - own.blue) * k,
        own.alpha, ColorSpaces.Oklab,
    ).convert(ColorSpaces.Srgb)
}

/** نصف قطر BlurMaskFilter لانتشار غاوسي معلوم */
internal fun blurRadius(sigma: Float) = max(0.05f, (sigma - 0.5f) / 0.57735f)

/** يرسم الخلفية بمقاسها في الصورة: نحو 560 نقطة للضلع الأقصر تكفي، فحواف الطيّات ناعمة أصلاً والصورة تتمدد على الشاشة */
private class IcePainter(private val key: IceKey) {
    private val k = min(1f, 560f / min(key.width, key.height))
    val w = max(1, (key.width * k).roundToInt())
    val h = max(1, (key.height * k).roundToInt())
    private val sx = w / W
    private val sy = h / H
    val unit = min(sx, sy)
    private val strength = if (key.plain) 0.45f else 1f
    val folds get() = if (!key.folds) emptyList() else if (key.dark) DarkFolds else LightFolds

    private fun shade(c: Color, by: Float = strength) = key.tone(c).let { it.copy(alpha = it.alpha * by) }.toArgb()

    fun ground(canvas: Canvas) {
        val base = baseStops(key).map { it.toArgb() }.toIntArray()
        canvas.drawPaint(
            Paint(Paint.DITHER_FLAG).apply { shader = LinearGradient(w * 0.9f, 0f, w * 0.1f, h.toFloat(), base, floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP) },
        )
        val glow = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { maskFilter = BlurMaskFilter(blurRadius(16f * unit), BlurMaskFilter.Blur.NORMAL) }
        (if (key.dark) DarkGlows else LightGlows).forEach { g ->
            glow.color = shade(g.color, if (key.black) strength * 0.5f else strength)
            canvas.drawOval((g.x - g.rx) * sx, (g.y - g.ry) * sy, (g.x + g.rx) * sx, (g.y + g.ry) * sy, glow)
        }
    }

    /** الصفحة الملوّنة: تدرّجها، ثم كل ضوء دائرة تُمدّ على مقاسه، ثم الحبيبات */
    fun mist(canvas: Canvas, mist: Mist) {
        val base = mist.base.map { it.toArgb() }.toIntArray()
        canvas.drawPaint(Paint(Paint.DITHER_FLAG).apply { shader = LinearGradient(0f, 0f, 0f, h * mist.end, base, null, Shader.TileMode.CLAMP) })
        // الحرير بكثافة طياته على الهاتف مهما كان المقاس: لا يتمدد على الشاشات العريضة
        mist.silk?.let { silk ->
            val short = min(w, h) / W
            val sheet = silk.weave(w / short, h / short, 3f).bitmap()
            canvas.drawBitmap(sheet, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply { alpha = (strength * 255).roundToInt() })
        }
        val glow = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        mist.glows.forEach { g ->
            val from = g.color.copy(alpha = g.color.alpha * strength)
            // كما في التصميم: يخفّ بانتظام حتى يذوب
            glow.shader = RadialGradient(0f, 0f, 1f, intArrayOf(from.toArgb(), from.copy(alpha = from.alpha * 0.44f).toArgb(), from.copy(alpha = 0f).toArgb()), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            canvas.withTranslation(g.x * w, g.y * h) {
                scale(g.rx * w, g.ry * h)
                drawCircle(0f, 0f, 1f, glow)
            }
        }
        if (mist.grain > 0f) canvas.drawPaint(Paint().apply { shader = BitmapShader(GrainTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT); alpha = (mist.grain * 255).roundToInt() })
    }

    fun folds(canvas: Canvas, list: List<Fold>) {
        val fold = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { maskFilter = BlurMaskFilter(blurRadius(max(1f, 1.3f * unit)), BlurMaskFilter.Blur.NORMAL) }
        val stretch = Matrix().apply { setScale(sx, sy) }
        val box = RectF()
        list.forEach { f ->
            val path = f.path.transformed(stretch)
            path.bounds(box)
            fold.shader = LinearGradient(box.left, box.top, box.right, box.bottom, shade(f.from), shade(f.to), Shader.TileMode.CLAMP)
            canvas.drawPath(path, fold)
        }
    }
}

private fun drawIce(key: IceKey): Ice {
    val painter = IcePainter(key)
    val sharp = createBitmap(painter.w, painter.h)
    val canvas = Canvas(sharp)
    if (key.mist != null) painter.mist(canvas, key.mist) else painter.ground(canvas)
    if (key.folds) painter.folds(canvas, painter.folds)
    val soft = soften(sharp, 9f * painter.unit, if (key.dark || key.mist?.silk != null) 1.15f else 1.5f, if (key.dark) 64f else null)
    fun fit(b: Bitmap) = if (key.full) b.scale(key.width, key.height).also { it.keep() } else b
    return Ice(fit(sharp), fit(soft), Size(key.width.toFloat(), key.height.toFloat()))
}

/** الخلفية المموّهة وحدها، لما يُرسم خارج شاشات التطبيق (بطاقات الشاشة الرئيسية): لا تُحفظ بين الخلفيات */
internal fun haze(key: IceKey): Bitmap = drawIce(key).softened

/**
 * مشهد الإقلاع: الخلفية نفسها مفكوكة، أرضيتها بأضوائها ثم طيّاتها زوجاً زوجاً. فوق بعضها في مكانها تطابق [whole] تماماً.
 * [own] المشهد له وحده، وما بعده صفحة بلون واحد (التصميم المصمت والأسود). [still] اللون السادة الذي يبدأ منه، كشاشة النظام قبله.
 */
internal class Scenery(val whole: Ice, val ground: ImageBitmap, val waves: List<ImageBitmap>, val own: Boolean, val still: Color, private val key: IceKey) {
    /** لون من ألوان المشهد بدرجة التصميم */
    fun tone(color: Color) = key.tone(color)

    companion object {
        /** ما يزيد من كل طيّة عن جانبي الشاشة، من عرضها */
        const val SPARE = 40f / W

        /** لون شاشة النظام: مطابق لـ `splash_*` في الموارد */
        fun still(dark: Boolean, hue: Color = Color.Unspecified, black: Boolean = false): Color = when {
            black -> Color.Black
            hue == Color.Unspecified -> if (dark) Color(0xFF0C2146) else Color(0xFFD5E7FC)
            else -> still(dark).toward(hue, 1f)
        }

        /** مفتاح المشهد: خلفية التطبيق إن كان لها جليد، وإلا فمشهد بدرجة لون التصميم [hue] */
        fun key(size: IntSize, dark: Boolean, page: PageSurface, hue: Color): IceKey? = when {
            size.width <= 0 || size.height <= 0 -> null
            hue == Color.Unspecified && !page.black -> iceKey(size, dark, page)
            else -> IceKey(size.width, size.height, dark, plain = false, folds = true, tint = Color.Unspecified, hue = hue, black = page.black)
        }

        /** خارج خيط الواجهة */
        fun draw(key: IceKey): Scenery {
            val own = key.black || key.hue != Color.Unspecified
            val painter = IcePainter(key)
            val spare = (painter.w * SPARE).roundToInt()
            val ground = createBitmap(painter.w, painter.h).also { painter.ground(Canvas(it)) }
            val waves = painter.folds.chunked(2).map { pair ->
                createBitmap(painter.w + spare * 2, painter.h).also { b ->
                    painter.folds(Canvas(b).apply { translate(spare.toFloat(), 0f) }, pair)
                }
            }
            return Scenery(
                if (own) drawIce(key) else Ices.make(key), ground.asImageBitmap(), waves.map { it.asImageBitmap() },
                own, still(key.dark, key.hue, key.black), key,
            )
        }
    }
}

/**
 * نسخة صغيرة ضبابية أزهى قليلاً: ما يظهر خلف الزجاج. [ceiling] سقف إضاءتها يقترب منه أفتحها ولا يبلغه،
 * فلا يفتح الزجاج الداكن فوق طيّة مضيئة حتى يضيع نصه.
 */
private fun soften(sharp: Bitmap, sigma: Float, vivid: Float, ceiling: Float?): Bitmap {
    val half = sharp.scale(max(2, sharp.width / 2), max(2, sharp.height / 2))
    val w = max(2, sharp.width / 4)
    val h = max(2, sharp.height / 4)
    val small = half.scale(w, h)
    val px = IntArray(w * h)
    small.getPixels(px, 0, w, 0, 0, w, h)
    val channels = Array(3) { c -> FloatArray(px.size) { i -> (px[i] shr (16 - 8 * c) and 0xFF).toFloat() } }
    // ثلاث مرات بمتوسط متحرك تقارب الضباب الغاوسي
    val s = sigma / 4f
    val r = max(1, ((sqrt(4f * s * s + 1f) - 1f) / 2f).roundToInt())
    val spare = FloatArray(px.size)
    channels.forEach { a -> repeat(3) { average(a, spare, w, h, r); average(spare, a, h, w, r) } }
    val (red, green, blue) = channels
    for (i in px.indices) {
        val grey = red[i] * 0.2126f + green[i] * 0.7152f + blue[i] * 0.0722f
        val dim = if (ceiling == null || grey < 1f) 1f else ceiling * (1 - exp(-grey / ceiling)) / grey
        fun out(v: Float) = ((grey + (v - grey) * vivid) * dim).roundToInt().coerceIn(0, 255)
        px[i] = (0xFF shl 24) or (out(red[i]) shl 16) or (out(green[i]) shl 8) or out(blue[i])
    }
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}

/** متوسط متحرك لكل صف، والناتج مقلوب الصفوف والأعمدة لتعمل المرة التالية على الاتجاه الآخر */
private fun average(from: FloatArray, to: FloatArray, w: Int, h: Int, r: Int) {
    val span = 2 * r + 1
    for (y in 0 until h) {
        val row = y * w
        var sum = 0f
        for (k in -r..r) sum += from[row + k.coerceIn(0, w - 1)]
        for (x in 0 until w) {
            to[x * h + y] = sum / span
            sum += from[row + min(w - 1, x + r + 1)] - from[row + max(0, x - r)]
        }
    }
}
