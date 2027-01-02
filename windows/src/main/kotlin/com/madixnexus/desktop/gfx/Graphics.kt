package com.madixnexus.desktop.gfx

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.skiaCanvas
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.PaintStrokeJoin
import org.jetbrains.skia.PathDirection
import org.jetbrains.skia.PathEffect as SkPathEffect
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect as SkRect
import org.jetbrains.skia.SamplingMode

/*
 * رسم ثنائي الأبعاد فوق Skia بواجهة قريبة من android.graphics، فيبقى رسم الكروت والتقارير والفواتير
 * كما هو في تطبيق الأندرويد سطراً بسطر، ويخرج بالشكل نفسه.
 */

class RectF(@JvmField var left: Float = 0f, @JvmField var top: Float = 0f, @JvmField var right: Float = 0f, @JvmField var bottom: Float = 0f) {
    fun width() = right - left
    fun height() = bottom - top
    fun centerX() = (left + right) / 2f
    fun centerY() = (top + bottom) / 2f
    fun set(l: Float, t: Float, r: Float, b: Float) { left = l; top = t; right = r; bottom = b }
    fun inset(dx: Float, dy: Float) { left += dx; top += dy; right -= dx; bottom -= dy }
    internal fun sk() = SkRect.makeLTRB(left, top, right, bottom)
}

class Rect(@JvmField var left: Int = 0, @JvmField var top: Int = 0, @JvmField var right: Int = 0, @JvmField var bottom: Int = 0) {
    fun width() = right - left
    fun height() = bottom - top
}

open class PathEffect internal constructor(internal val sk: SkPathEffect)

class DashPathEffect(intervals: FloatArray, phase: Float) : PathEffect(SkPathEffect.makeDash(intervals, phase))

class Path {
    enum class Direction { CW, CCW }

    private var b = org.jetbrains.skia.PathBuilder()
    private var fixed: org.jetbrains.skia.Path? = null

    constructor()
    internal constructor(ready: org.jetbrains.skia.Path) { fixed = ready }

    /** المسار بشكله الحالي للرسم */
    val sk: org.jetbrains.skia.Path get() = fixed ?: b.snapshot()

    private fun dir(d: Direction) = if (d == Direction.CW) PathDirection.CLOCKWISE else PathDirection.COUNTER_CLOCKWISE

    /** المسار بعد تحويله */
    fun transformed(by: Matrix): Path = Path(org.jetbrains.skia.PathBuilder().addPath(sk, by.m, org.jetbrains.skia.PathAddMode.APPEND).detach())

    fun reset() { b = org.jetbrains.skia.PathBuilder() }
    fun moveTo(x: Float, y: Float) { b.moveTo(x, y) }
    fun lineTo(x: Float, y: Float) { b.lineTo(x, y) }
    fun quadTo(x1: Float, y1: Float, x2: Float, y2: Float) { b.quadTo(x1, y1, x2, y2) }
    fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) { b.cubicTo(x1, y1, x2, y2, x3, y3) }
    fun close() { b.closePath() }
    fun addRect(l: Float, t: Float, r: Float, bottom: Float, d: Direction) { b.addRect(l, t, r, bottom, dir(d), 0) }
    fun addRect(r: RectF, d: Direction) = addRect(r.left, r.top, r.right, r.bottom, d)
    fun addRoundRect(r: RectF, rx: Float, ry: Float, d: Direction) { b.addRRect(RRect.makeLTRB(r.left, r.top, r.right, r.bottom, rx, ry), dir(d), 0) }
    fun addRoundRect(l: Float, t: Float, r: Float, bottom: Float, rx: Float, ry: Float, d: Direction) { b.addRRect(RRect.makeLTRB(l, t, r, bottom, rx, ry), dir(d), 0) }
    fun addCircle(x: Float, y: Float, radius: Float, d: Direction) { b.addCircle(x, y, radius, dir(d)) }
    fun addOval(r: RectF, d: Direction) { b.addOval(r.sk(), dir(d), 0) }
}

/** أصغر مستطيل يحيط بالمسار */
fun Path.bounds(into: RectF) { sk.computeTightBounds().let { into.set(it.left, it.top, it.right, it.bottom) } }

/** تحويل مستوٍ (3×3) كما تفهمه Compose */
fun flat(v: FloatArray): androidx.compose.ui.graphics.Matrix = androidx.compose.ui.graphics.Matrix(
    floatArrayOf(v[0], v[3], 0f, v[6], v[1], v[4], 0f, v[7], 0f, 0f, 1f, 0f, v[2], v[5], 0f, v[8]),
)

class Matrix {
    internal var m: Matrix33 = Matrix33.IDENTITY

    fun reset() { m = Matrix33.IDENTITY }
    fun setScale(sx: Float, sy: Float) { m = Matrix33.makeScale(sx, sy) }
    fun set(o: Matrix) { m = o.m }
    fun setValues(v: FloatArray) { m = Matrix33(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8]) }
    fun getValues(v: FloatArray) { m.mat.copyInto(v) }
    fun setTranslate(dx: Float, dy: Float) { m = Matrix33.makeTranslate(dx, dy) }
    fun postScale(sx: Float, sy: Float, px: Float, py: Float) { postTranslate(-px, -py); postScale(sx, sy); postTranslate(px, py) }
    fun setRotate(deg: Float) { m = Matrix33.makeRotate(deg) }
    fun postScale(sx: Float, sy: Float) { m = Matrix33.makeScale(sx, sy).makeConcat(m) }
    fun postRotate(deg: Float) { m = Matrix33.makeRotate(deg).makeConcat(m) }
    fun postTranslate(dx: Float, dy: Float) { m = Matrix33.makeTranslate(dx, dy).makeConcat(m) }
    fun preScale(sx: Float, sy: Float) { m = m.makeConcat(Matrix33.makeScale(sx, sy)) }

    /** صورة المستطيل بعد التحويل (أصغر مستطيل يحيط بها) */
    fun mapRect(r: RectF) {
        val pts = floatArrayOf(r.left, r.top, r.right, r.top, r.right, r.bottom, r.left, r.bottom)
        val a = m.mat
        val xs = FloatArray(4)
        val ys = FloatArray(4)
        for (i in 0 until 4) {
            val x = pts[i * 2]
            val y = pts[i * 2 + 1]
            xs[i] = a[0] * x + a[1] * y + a[2]
            ys[i] = a[3] * x + a[4] * y + a[5]
        }
        r.set(xs.min(), ys.min(), xs.max(), ys.max())
    }
}

/** الخطوط المضمّنة في التطبيق (Plex للنص وAlexandria للعناوين)، محمّلة مرة واحدة */
class Typeface private constructor(internal val sk: org.jetbrains.skia.Typeface, internal val family: String) {
    companion object {
        private val provider = org.jetbrains.skia.paragraph.TypefaceFontProvider()
        internal val collection = org.jetbrains.skia.paragraph.FontCollection().apply {
            setAssetFontManager(provider)
            setDefaultFontManager(org.jetbrains.skia.FontMgr.default)
        }
        private val cache = HashMap<String, Typeface>()

        @Synchronized
        fun asset(name: String): Typeface = cache.getOrPut(name) {
            val bytes = Typeface::class.java.getResourceAsStream("/font/$name.ttf")?.use { it.readBytes() } ?: error("font $name")
            val tf = org.jetbrains.skia.FontMgr.default.makeFromData(org.jetbrains.skia.Data.makeFromBytes(bytes)) ?: error("font $name")
            val family = "madix-$name"
            provider.registerTypeface(tf, family)
            Typeface(tf, family)
        }

        val DEFAULT: Typeface get() = asset("plex_regular")
        val DEFAULT_BOLD: Typeface get() = asset("plex_bold")
    }
}

/** خطوط التطبيق بأسمائها في الأندرويد (R.font.*) */
object Fonts {
    val plexRegular get() = Typeface.asset("plex_regular")
    val plexMedium get() = Typeface.asset("plex_medium")
    val plexSemibold get() = Typeface.asset("plex_semibold")
    val plexBold get() = Typeface.asset("plex_bold")
    val alexandriaBold get() = Typeface.asset("alexandria_bold")
    val alexandriaSemibold get() = Typeface.asset("alexandria_semibold")
}

open class Paint(flags: Int = 0) {
    enum class Style { FILL, STROKE, FILL_AND_STROKE }
    enum class Align { LEFT, CENTER, RIGHT }
    enum class Cap { BUTT, ROUND, SQUARE }
    enum class Join { MITER, ROUND, BEVEL }

    class FontMetrics {
        @JvmField var ascent = 0f
        @JvmField var descent = 0f
        @JvmField var top = 0f
        @JvmField var bottom = 0f
        @JvmField var leading = 0f
    }

    var color: Int = 0xFF000000.toInt()
    var alpha: Int
        get() = (color ushr 24) and 0xFF
        set(v) { color = (color and 0x00FFFFFF) or ((v.coerceIn(0, 255)) shl 24) }
    var style = Style.FILL
    var strokeWidth = 0f
    var strokeCap = Cap.BUTT
    var strokeJoin = Join.MITER
    var isAntiAlias = flags and ANTI_ALIAS_FLAG != 0
    var isFilterBitmap = flags and FILTER_BITMAP_FLAG != 0
    var isDither = flags and DITHER_FLAG != 0
    var pathEffect: PathEffect? = null
    var textSize = 12f
    var typeface: Typeface? = null
    var textAlign = Align.LEFT
    /** مسافة الأحرف بنسبة من حجم الخط (em) كما في الأندرويد */
    var letterSpacing = 0f
    var fontFeatureSettings: String? = null
    var isFakeBoldText = false
    var shader: Shader? = null
    var maskFilter: BlurMaskFilter? = null

    /** ما يمرّ به المرسوم كله قبل أن يصل (تمويه صورة) */
    var effect: RenderEffect? = null
    var xfermode: PorterDuffXfermode? = null
    var colorFilter: org.jetbrains.skia.ColorFilter? = null

    fun reset() { set(Blank); isFakeBoldText = false }

    fun set(o: Paint) {
        color = o.color; style = o.style; strokeWidth = o.strokeWidth; strokeCap = o.strokeCap; strokeJoin = o.strokeJoin
        isAntiAlias = o.isAntiAlias; isFilterBitmap = o.isFilterBitmap; pathEffect = o.pathEffect; textSize = o.textSize
        typeface = o.typeface; textAlign = o.textAlign; letterSpacing = o.letterSpacing; fontFeatureSettings = o.fontFeatureSettings
        shader = o.shader; maskFilter = o.maskFilter; effect = o.effect; xfermode = o.xfermode; colorFilter = o.colorFilter; isDither = o.isDither
    }

    internal fun sk(): org.jetbrains.skia.Paint = org.jetbrains.skia.Paint().also {
        it.color = color
        it.isAntiAlias = isAntiAlias
        it.mode = when (style) {
            Style.FILL -> PaintMode.FILL
            Style.STROKE -> PaintMode.STROKE
            Style.FILL_AND_STROKE -> PaintMode.STROKE_AND_FILL
        }
        it.strokeWidth = strokeWidth
        it.strokeCap = when (strokeCap) { Cap.BUTT -> PaintStrokeCap.BUTT; Cap.ROUND -> PaintStrokeCap.ROUND; Cap.SQUARE -> PaintStrokeCap.SQUARE }
        it.strokeJoin = when (strokeJoin) { Join.MITER -> PaintStrokeJoin.MITER; Join.ROUND -> PaintStrokeJoin.ROUND; Join.BEVEL -> PaintStrokeJoin.BEVEL }
        it.pathEffect = pathEffect?.sk
        if (isDither) it.isDither = true
        shader?.let { s -> it.shader = s.sk() }
        maskFilter?.let { m -> it.maskFilter = m.sk }
        effect?.let { e -> it.imageFilter = e.sk }
        xfermode?.let { x -> it.blendMode = x.mode.sk }
        colorFilter?.let { f -> it.colorFilter = f }
    }

    internal fun face(): Typeface = typeface ?: Typeface.DEFAULT

    /** عرض النص بسطر واحد بعد التشكيل (العربية المتصلة والروابط) */
    fun measureText(text: String): Float = if (text.isEmpty()) 0f else TextShaper.line(text, this).width

    fun measureText(text: CharSequence, start: Int, end: Int): Float = measureText(text.subSequence(start, end).toString())

    val fontMetrics: FontMetrics
        get() {
            val f = org.jetbrains.skia.Font(face().sk, textSize)
            val m = f.metrics
            return FontMetrics().also {
                it.ascent = m.ascent
                it.descent = m.descent
                it.top = m.top
                it.bottom = m.bottom
                it.leading = m.leading
            }
        }

    companion object {
        private val Blank = Paint()

        const val ANTI_ALIAS_FLAG = 1
        const val FILTER_BITMAP_FLAG = 2
        const val SUBPIXEL_TEXT_FLAG = 4
        const val LINEAR_TEXT_FLAG = 8
        const val DITHER_FLAG = 16
    }
}

open class TextPaint(flags: Int = 0) : Paint(flags)

/** صورة نقطية في الذاكرة (ARGB) */
class Bitmap internal constructor(val sk: org.jetbrains.skia.Bitmap) {
    enum class Config { ARGB_8888, RGB_565, HARDWARE, ALPHA_8 }
    enum class CompressFormat { PNG, JPEG, WEBP, WEBP_LOSSY, WEBP_LOSSLESS }

    val width: Int get() = sk.width
    val height: Int get() = sk.height
    val config: Config get() = Config.ARGB_8888
    var isRecycled = false
        private set

    fun hasAlpha(): Boolean = !sk.computeIsOpaque()

    fun recycle() {
        isRecycled = true
    }

    fun copy(@Suppress("UNUSED_PARAMETER") config: Config, @Suppress("UNUSED_PARAMETER") mutable: Boolean): Bitmap {
        val b = org.jetbrains.skia.Bitmap()
        b.allocPixels(sk.imageInfo)
        b.installPixels(sk.readPixels() ?: ByteArray(0))
        return Bitmap(b)
    }

    fun eraseColor(color: Int) { sk.erase(color) }

    /** لون نقطة واحدة بصيغة ARGB كما في الأندرويد */
    fun getPixel(x: Int, y: Int): Int = sk.getColor(x, y)

    fun getPixels(pixels: IntArray, offset: Int, stride: Int, x: Int, y: Int, width: Int, height: Int) {
        for (row in 0 until height) for (col in 0 until width) pixels[offset + row * stride + col] = sk.getColor(x + col, y + row)
    }

    fun compress(format: CompressFormat, quality: Int, out: OutputStream): Boolean {
        val img = Image.makeFromBitmap(sk)
        val f = when (format) {
            CompressFormat.PNG -> EncodedImageFormat.PNG
            CompressFormat.JPEG -> EncodedImageFormat.JPEG
            else -> EncodedImageFormat.WEBP
        }
        val data = img.encodeToData(f, quality) ?: return false
        out.write(data.bytes)
        return true
    }

    /** صورة للعرض في Compose */
    fun asImageBitmap(): ImageBitmap = sk.asComposeImageBitmap()

    fun image(): Image = Image.makeFromBitmap(sk)

    /** اكتمل رسمها: [image] بعدها هي نفسها بلا نسخة في كل مرة */
    fun keep() {
        val _ = sk.setImmutable()
    }

    companion object {
        /** صورة من نقاط ARGB جاهزة */
        fun createBitmap(pixels: IntArray, width: Int, height: Int, @Suppress("UNUSED_PARAMETER") config: Config = Config.ARGB_8888): Bitmap {
            val bytes = ByteArray(width * height * 4)
            for (i in 0 until width * height) {
                val p = pixels[i]
                val a = p ushr 24
                fun part(shift: Int) = (((p ushr shift) and 0xFF) * a + 127) / 255
                bytes[i * 4] = part(0).toByte()
                bytes[i * 4 + 1] = part(8).toByte()
                bytes[i * 4 + 2] = part(16).toByte()
                bytes[i * 4 + 3] = a.toByte()
            }
            val b = org.jetbrains.skia.Bitmap()
            b.installPixels(ImageInfo(width, height, org.jetbrains.skia.ColorType.BGRA_8888, ColorAlphaType.PREMUL), bytes, width * 4)
            return Bitmap(b)
        }

        fun createBitmap(width: Int, height: Int, @Suppress("UNUSED_PARAMETER") config: Config = Config.ARGB_8888): Bitmap {
            val b = org.jetbrains.skia.Bitmap()
            b.allocPixels(ImageInfo.makeN32(max(1, width), max(1, height), ColorAlphaType.PREMUL))
            b.erase(0)
            return Bitmap(b)
        }

        /** جزء من الصورة بعد تحويل (تدوير أو قلب)، كما في Bitmap.createBitmap في الأندرويد */
        fun createBitmap(src: Bitmap, x: Int, y: Int, w: Int, h: Int, m: Matrix?, filter: Boolean): Bitmap {
            val bounds = RectF(0f, 0f, w.toFloat(), h.toFloat())
            m?.mapRect(bounds)
            val out = createBitmap(bounds.width().roundToInt(), bounds.height().roundToInt())
            val c = Canvas(out)
            c.translate(-bounds.left, -bounds.top)
            if (m != null) c.sk.concat(m.m)
            val p = Paint(if (filter) Paint.FILTER_BITMAP_FLAG else 0)
            c.drawBitmap(src, Rect(x, y, x + w, y + h), RectF(0f, 0f, w.toFloat(), h.toFloat()), p)
            return out
        }

        fun createScaledBitmap(src: Bitmap, w: Int, h: Int, filter: Boolean): Bitmap = src.scale(w, h, filter)
    }
}

fun createBitmap(width: Int, height: Int, config: Bitmap.Config = Bitmap.Config.ARGB_8888): Bitmap = Bitmap.createBitmap(width, height, config)

fun Bitmap.scale(width: Int, height: Int, filter: Boolean = true): Bitmap {
    val out = Bitmap.createBitmap(width, height)
    Canvas(out).drawBitmap(this, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), Paint(if (filter) Paint.FILTER_BITMAP_FLAG else 0))
    return out
}

fun ImageBitmap.asBitmap(): Bitmap = Bitmap(asSkiaBitmap())

object BitmapFactory {
    class Options {
        @JvmField var inJustDecodeBounds = false
        @JvmField var inSampleSize = 1
        @JvmField var outWidth = -1
        @JvmField var outHeight = -1
        @JvmField var outMimeType: String? = null
    }

    fun decodeByteArray(bytes: ByteArray, offset: Int, length: Int, opts: Options? = null): Bitmap? = runCatching {
        val data = if (offset == 0 && length == bytes.size) bytes else bytes.copyOfRange(offset, offset + length)
        val img = Image.makeFromEncoded(data)
        if (opts != null) {
            opts.outWidth = img.width
            opts.outHeight = img.height
            if (opts.inJustDecodeBounds) return@runCatching null
        }
        val sample = max(1, opts?.inSampleSize ?: 1)
        if (sample == 1) {
            org.jetbrains.skia.Bitmap.makeFromImage(img).let(::Bitmap)
        } else {
            val w = max(1, img.width / sample)
            val h = max(1, img.height / sample)
            val out = Bitmap.createBitmap(w, h)
            org.jetbrains.skia.Canvas(out.sk).drawImageRect(
                img, SkRect.makeWH(img.width.toFloat(), img.height.toFloat()), SkRect.makeWH(w.toFloat(), h.toFloat()),
                SamplingMode.LINEAR, null, true,
            )
            out
        }
    }.getOrElse {
        opts?.let { o -> o.outWidth = -1; o.outHeight = -1 }
        null
    }

    fun decodeStream(input: InputStream?, @Suppress("UNUSED_PARAMETER") padding: Rect? = null, opts: Options? = null): Bitmap? {
        val bytes = input?.readBytes() ?: return null
        return decodeByteArray(bytes, 0, bytes.size, opts)
    }

    fun decodeFile(path: String, opts: Options? = null): Bitmap? = runCatching { java.io.File(path).readBytes() }.getOrNull()?.let { decodeByteArray(it, 0, it.size, opts) }
}

class Canvas(val sk: org.jetbrains.skia.Canvas, private val target: Bitmap? = null) {
    constructor(bitmap: Bitmap) : this(org.jetbrains.skia.Canvas(bitmap.sk), bitmap)

    val width: Int get() = target?.width ?: 0
    val height: Int get() = target?.height ?: 0

    fun drawColor(color: Int) { sk.clear(color) }
    fun drawRect(l: Float, t: Float, r: Float, b: Float, p: Paint) { sk.drawRect(SkRect.makeLTRB(l, t, r, b), p.sk()) }
    fun drawRect(r: RectF, p: Paint) = drawRect(r.left, r.top, r.right, r.bottom, p)
    fun drawRoundRect(r: RectF, rx: Float, ry: Float, p: Paint) { sk.drawRRect(RRect.makeLTRB(r.left, r.top, r.right, r.bottom, rx, ry), p.sk()) }
    fun drawRoundRect(l: Float, t: Float, r: Float, b: Float, rx: Float, ry: Float, p: Paint) { sk.drawRRect(RRect.makeLTRB(l, t, r, b, rx, ry), p.sk()) }
    fun drawLine(x1: Float, y1: Float, x2: Float, y2: Float, p: Paint) { sk.drawLine(x1, y1, x2, y2, p.sk().also { if (p.style == Paint.Style.FILL) it.mode = PaintMode.STROKE }) }
    fun drawCircle(cx: Float, cy: Float, r: Float, p: Paint) { sk.drawCircle(cx, cy, r, p.sk()) }
    fun drawOval(l: Float, t: Float, r: Float, b: Float, p: Paint) { sk.drawOval(SkRect.makeLTRB(l, t, r, b), p.sk()) }
    fun drawOval(r: RectF, p: Paint) { sk.drawOval(r.sk(), p.sk()) }
    fun drawArc(r: RectF, start: Float, sweep: Float, useCenter: Boolean, p: Paint) { sk.drawArc(r.left, r.top, r.right, r.bottom, start, sweep, useCenter, p.sk()) }
    fun drawPath(path: Path, p: Paint) { sk.drawPath(path.sk, p.sk()) }

    private fun sampling(p: Paint?) = if (p == null || p.isFilterBitmap) SamplingMode.CATMULL_ROM else SamplingMode.DEFAULT

    fun drawBitmap(b: Bitmap, left: Float, top: Float, p: Paint?) {
        val img = b.image()
        sk.drawImageRect(img, SkRect.makeWH(b.width.toFloat(), b.height.toFloat()), SkRect.makeXYWH(left, top, b.width.toFloat(), b.height.toFloat()), sampling(p), p?.sk(), true)
    }

    fun drawBitmap(b: Bitmap, src: Rect?, dst: RectF, p: Paint?) {
        val img = b.image()
        val s = src?.let { SkRect.makeLTRB(it.left.toFloat(), it.top.toFloat(), it.right.toFloat(), it.bottom.toFloat()) }
            ?: SkRect.makeWH(b.width.toFloat(), b.height.toFloat())
        // التصغير الكبير (صورة كبيرة في كرت صغير) يحتاج طبقات mipmap حتى لا تتكسّر الحواف
        val big = dst.width() < s.width / 2f
        val mode = if (p == null || p.isFilterBitmap) (if (big) FilterMipmap(FilterMode.LINEAR, MipmapMode.LINEAR) else sampling(p)) else SamplingMode.DEFAULT
        sk.drawImageRect(img, s, dst.sk(), mode, p?.sk()?.also { it.color = (p.alpha shl 24) or 0xFFFFFF }, true)
    }

    fun drawText(text: String, x: Float, y: Float, p: Paint) {
        if (text.isEmpty()) return
        val line = TextShaper.line(text, p)
        val dx = when (p.textAlign) {
            Paint.Align.LEFT -> 0f
            Paint.Align.CENTER -> -line.width / 2f
            Paint.Align.RIGHT -> -line.width
        }
        line.draw(sk, x + dx, y, p)
    }

    fun drawPaint(p: Paint) { sk.drawPaint(p.sk()) }
    fun concat(m: Matrix) { sk.concat(m.m) }
    fun saveLayer(l: Float, t: Float, r: Float, b: Float, p: Paint?): Int = sk.saveLayer(SkRect.makeLTRB(l, t, r, b), p?.sk())
    fun saveLayerAlpha(l: Float, t: Float, r: Float, b: Float, alpha: Int): Int = saveLayer(l, t, r, b, Paint().also { it.alpha = alpha })
    fun clipOutPath(path: Path): Boolean { sk.clipPath(path.sk, org.jetbrains.skia.ClipMode.DIFFERENCE, true); return true }
    fun save(): Int = sk.save()
    fun restore() { sk.restore() }
    fun restoreToCount(n: Int) { sk.restoreToCount(n) }
    fun translate(dx: Float, dy: Float) { sk.translate(dx, dy) }
    fun scale(sx: Float, sy: Float) { sk.scale(sx, sy) }
    fun scale(sx: Float, sy: Float, px: Float, py: Float) { translate(px, py); scale(sx, sy); translate(-px, -py) }
    fun rotate(deg: Float) { sk.rotate(deg) }
    fun rotate(deg: Float, px: Float, py: Float) { translate(px, py); rotate(deg); translate(-px, -py) }
    fun clipRect(l: Float, t: Float, r: Float, b: Float): Boolean { sk.clipRect(SkRect.makeLTRB(l, t, r, b), true); return true }
    fun clipRect(r: RectF): Boolean = clipRect(r.left, r.top, r.right, r.bottom)
    fun clipPath(path: Path): Boolean { sk.clipPath(path.sk, true); return true }
}

inline fun Canvas.withSave(block: Canvas.() -> Unit) {
    val n = save()
    try { block() } finally { restoreToCount(n) }
}

inline fun Canvas.withTranslation(x: Float = 0f, y: Float = 0f, block: Canvas.() -> Unit) {
    val n = save()
    translate(x, y)
    try { block() } finally { restoreToCount(n) }
}

inline fun Canvas.withScale(x: Float = 1f, y: Float = 1f, pivotX: Float = 0f, pivotY: Float = 0f, block: Canvas.() -> Unit) {
    val n = save()
    scale(x, y, pivotX, pivotY)
    try { block() } finally { restoreToCount(n) }
}

inline fun Canvas.withClip(left: Float, top: Float, right: Float, bottom: Float, block: Canvas.() -> Unit) {
    val n = save()
    clipRect(left, top, right, bottom)
    try { block() } finally { restoreToCount(n) }
}

inline fun Canvas.withClip(r: RectF, block: Canvas.() -> Unit) = withClip(r.left, r.top, r.right, r.bottom, block)

inline fun Canvas.withClip(path: Path, block: Canvas.() -> Unit) {
    val n = save()
    clipPath(path)
    try { block() } finally { restoreToCount(n) }
}

/** لوح Compose على سطح المكتب يرسم بـ Skia مباشرة */
fun androidx.compose.ui.graphics.Canvas.native(): Canvas = Canvas(skiaCanvas)
