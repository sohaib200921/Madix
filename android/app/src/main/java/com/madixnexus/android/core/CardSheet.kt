package com.madixnexus.android.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import androidx.core.graphics.withTranslation
import com.madixnexus.android.R
import com.madixnexus.android.data.CardDesign
import com.madixnexus.android.data.CardElement
import com.madixnexus.android.data.PrintTemplate
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * رسم الكروت بقوالب الموقع كما يرسمها (card-render.js للطباعة وcard-export.js لملف PDF): الشبكة تبدأ من أعلى
 * اليمين، والكرت بخلفيته وصورته وحوافه وإطاره، والعناصر بمواضعها النسبية، والنص يصغر ليتسع لعرضه.
 * الرسم بوحدة جزء من مئة من الملّيمتر، فالرسمة نفسها تصلح لملف PDF (بالنقاط) وللمعاينة على الشاشة (بالبكسل).
 */
object CardSheet {
    /** وحدات الرسم في الملّيمتر */
    const val UNIT = 100f

    /** نقاط PDF في الملّيمتر */
    const val PT_PER_MM = 72f / 25.4f

    /** الملّيمتر في النقطة (مقاس الخط) */
    const val MM_PER_PT = 25.4f / 72f

    /** بكسل CSS واحد بالملّيمتر (هامش التصغير ومسافات الأحرف في الموقع بالبكسل) */
    const val MM_PER_PX = 25.4f / 96f

    /**
     * خط الموقع (IBM Plex Sans Arabic 1.1) يربط اللام بالميم وكلمة الجلالة تلقائياً،
     * والإصدار المضمّن في التطبيق (1.101) نقلها إلى الروابط الاختيارية؛ فتُفعَّل ليطابق الكرت المطبوع من الموقع شكلاً وعرضاً
     */
    const val LIGATURES = "'dlig'"

    private val placeholder = Regex("\\{(\\w+)\\}")
    private val hex = Regex("^#[0-9a-fA-F]{6}$")
    private val spaces = Regex("[ \\t\\r\\n]+")

    /** تعويض المتغيرات {username} وأمثالها؛ ما ليس له قيمة يبقى كما هو */
    fun fill(template: String, data: Map<String, String>): String =
        placeholder.replace(template) { m -> data[m.groupValues[1]] ?: m.value }

    /** النص في سطر واحد كما يعرضه المتصفح: المسافات المتتالية وفواصل الأسطر مسافة واحدة، ولا مسافات في الطرفين */
    fun line(text: String): String = text.replace(spaces, " ").trim(' ')

    /** موضع الكرت رقم index في صفحته (أعلى يساره بالملّيمتر)؛ الأول في أعلى اليمين كما في الموقع */
    fun cell(t: PrintTemplate, index: Int): Pair<Double, Double> {
        val cols = max(1, t.cols)
        val i = index % t.perPage
        val col = i % cols
        val row = i / cols
        val left = t.paperWidth - t.marginRight - (col + 1) * t.cardWidth - col * t.gapX
        val top = t.marginTop + row * (t.cardHeight + t.gapY)
        return left to top
    }

    /** لون #rrggbb، وإلا البديل */
    fun color(value: String?, fallback: Int): Int {
        val h = value?.trim().orEmpty()
        if (!hex.matches(h)) return fallback
        return (0xFF000000 or h.substring(1).toLong(16)).toInt()
    }

    /** مسارات الصور التي يحتاجها التصميم (خلفية الكرت، وعناصر الصور، والشعار إن وُجد عنصره) */
    fun imagesOf(design: CardDesign, logo: String?): Set<String> = buildSet {
        design.card.image?.takeIf { it.isNotBlank() }?.let { add(it) }
        design.elements.forEach { e ->
            when (e.type) {
                "image" -> e.src?.takeIf { it.isNotBlank() }?.let { add(it) }
                "logo" -> logo?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
        }
    }

    /** صورة من بايتاتها بحجم معقول للطباعة (أطول ضلع حتى 1600 بكسل تقريباً)، مدوّرة حسب EXIF كما في المتصفح */
    fun decode(bytes: ByteArray, edge: Int = 1600): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= edge) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return@runCatching null
        Exif.apply(bmp, Exif.orientation(bytes))
    }.getOrNull()

    /**
     * ملف PDF بمقاس ورق القالب، كل صفحة بعدد كروت القالب؛ onPage يُستدعى بعد كل صفحة (للتقدّم).
     * النصوص والرموز تبقى رسماً متجهاً (لا صورة) فتخرج حادة بأي طابعة.
     */
    fun pdf(painter: CardPainter, t: PrintTemplate, cards: List<Map<String, String>>, out: OutputStream, onPage: (Int) -> Unit = {}) {
        val doc = PdfDocument()
        try {
            val w = (t.paperWidth * PT_PER_MM).roundToInt()
            val h = (t.paperHeight * PT_PER_MM).roundToInt()
            cards.chunked(t.perPage).forEachIndexed { i, page ->
                val p = doc.startPage(PdfDocument.PageInfo.Builder(w, h, i + 1).create())
                p.canvas.scale(PT_PER_MM / UNIT, PT_PER_MM / UNIT)
                painter.page(p.canvas, t, page)
                doc.finishPage(p)
                onPage(i + 1)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    /** صفحة واحدة صورةً للمعاينة بعرض width بكسل */
    fun pageBitmap(painter: CardPainter, t: PrintTemplate, cards: List<Map<String, String>>, width: Int): Bitmap {
        val scale = width / (t.paperWidth.toFloat() * UNIT)
        val bmp = createBitmap(width, max(1, (t.paperHeight.toFloat() * UNIT * scale).roundToInt()))
        val canvas = Canvas(bmp)
        canvas.scale(scale, scale)
        painter.page(canvas, t, cards)
        return bmp
    }

    /** كرت واحد صورةً بعرض width بكسل (معاينة القالب) */
    fun cardBitmap(painter: CardPainter, t: PrintTemplate, data: Map<String, String>, width: Int, design: CardDesign = t.design): Bitmap {
        val w = t.cardWidth.toFloat() * UNIT
        val h = t.cardHeight.toFloat() * UNIT
        val scale = width / w
        val bmp = createBitmap(width, max(1, (h * scale).roundToInt()))
        val canvas = Canvas(bmp)
        canvas.scale(scale, scale)
        painter.card(canvas, design, data, w, h)
        return bmp
    }
}

/**
 * رسم الكرت والصفحة: الخطوط والصور محمّلة مسبقاً، ورموز QR محفوظة لإعادة الرسم.
 * في المصمّم ([editable]) يظهر النص الفارغ بصيغته باهتاً، والصورة التي لم تُختر بإطار متقطع، كما في الموقع.
 */
class CardPainter(context: Context, private val images: Map<String, Bitmap>, private val logo: String?, private val editable: Boolean = false) {
    private val regular = font(context, R.font.plex_regular)
    private val medium = font(context, R.font.plex_medium)
    private val semibold = font(context, R.font.plex_semibold)
    private val bold = font(context, R.font.plex_bold)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val picture = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val ink = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG)
    private val qrCache = object : LinkedHashMap<String, Pair<Path, Int>?>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Path, Int>?>?) = size > 300
    }

    private val u = CardSheet.UNIT

    /** صفحة كاملة: أعلى يسارها عند (0,0) والوحدة جزء من مئة من الملّيمتر */
    fun page(canvas: Canvas, t: PrintTemplate, cards: List<Map<String, String>>) {
        val pw = t.paperWidth.toFloat() * u
        val ph = t.paperHeight.toFloat() * u
        val w = t.cardWidth.toFloat() * u
        val h = t.cardHeight.toFloat() * u
        canvas.withSave {
            clipRect(0f, 0f, pw, ph)
            fill.color = WHITE
            drawRect(0f, 0f, pw, ph, fill)
            cards.take(t.perPage).forEachIndexed { i, data ->
                val (left, top) = CardSheet.cell(t, i)
                withTranslation(left.toFloat() * u, top.toFloat() * u) {
                    card(this, t.design, data, w, h)
                    // خطوط القص حول الكرت بعد رسمه كما في ملف PDF في الموقع
                    if (t.design.card.cutMarks) cutMarks(this, w, h)
                }
            }
        }
    }

    /** كرت بعرض w وارتفاع h (بالوحدات) أعلى يساره عند (0,0) */
    fun card(canvas: Canvas, design: CardDesign, data: Map<String, String>, w: Float, h: Float) {
        val c = design.card
        val r = min(c.radius.toFloat() * u, min(w, h) / 2f)
        val bounds = RectF(0f, 0f, w, h)
        canvas.withSave {
            clipPath(Path().apply { addRoundRect(bounds, r, r, Path.Direction.CW) })
            fill.color = CardSheet.color(c.bg, WHITE)
            drawRect(bounds, fill)
            c.image?.let { images[it] }?.let { cover(this, it, w, h) }
            design.elements.forEach { element(this, it, data, w, h) }
        }
        if (c.border) {
            // إطار بسماكة 0.25 ملم داخل حافة الكرت
            val line = 0.25f * u
            stroke.color = CardSheet.color(c.borderColor, BORDER)
            stroke.strokeWidth = line
            stroke.pathEffect = null
            val inset = line / 2f
            val ir = max(0f, r - inset)
            canvas.drawRoundRect(RectF(inset, inset, w - inset, h - inset), ir, ir, stroke)
        }
    }

    /** ارتفاع عنصر النص كما يُرسم (بالوحدات): سطر بارتفاع 1.25 من الخط بعد تصغيره، وهامش الخلفية إن وُجدت */
    fun textHeight(el: CardElement, data: Map<String, String>, boxW: Float): Float {
        val pt = fitted(el, shown(el, data), boxW)
        return pt * CardSheet.MM_PER_PT * u * 1.25f + if (el.bg.isNotBlank()) 0.8f * u else 0f
    }

    /** نسبة ارتفاع الصورة أو الشعار إلى عرضه (نصف العرض لمكان صورة لم تُختر) */
    fun aspect(el: CardElement): Float =
        bitmapOf(el)?.let { it.height.toFloat() / it.width } ?: 0.5f

    private fun bitmapOf(el: CardElement): Bitmap? =
        (if (el.type == "logo") logo else el.src)?.let { images[it] }?.takeIf { it.width > 0 && it.height > 0 }

    private fun cutMarks(canvas: Canvas, w: Float, h: Float) {
        val o = 0.6f * u
        stroke.color = CUT
        stroke.strokeWidth = 0.2f * u
        stroke.pathEffect = DashPathEffect(floatArrayOf(1.2f * u, 0.8f * u), 0f)
        canvas.drawRect(-o, -o, w + o, h + o, stroke)
        stroke.pathEffect = null
    }

    /** صورة الخلفية تغطي الكرت كله من المنتصف */
    private fun cover(canvas: Canvas, bmp: Bitmap, w: Float, h: Float) {
        if (bmp.width <= 0 || bmp.height <= 0) return
        val s = max(w / bmp.width, h / bmp.height)
        val dw = bmp.width * s
        val dh = bmp.height * s
        canvas.drawBitmap(bmp, null, RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f), picture)
    }

    private fun element(canvas: Canvas, el: CardElement, data: Map<String, String>, w: Float, h: Float) {
        val left = (el.x / 100.0 * w).toFloat()
        val top = (el.y / 100.0 * h).toFloat()
        val bw = (el.w / 100.0 * w).toFloat()
        when (el.type) {
            "text" -> text(canvas, el, data, left, top, bw)
            "qr" -> qr(canvas, CardSheet.fill(el.data, data), el.color, left, top, bw)
            "logo", "image" -> {
                val bmp = bitmapOf(el)
                if (bmp != null) canvas.drawBitmap(bmp, null, RectF(left, top, left + bw, top + bw * bmp.height / bmp.width), picture)
                else if (editable) placeholder(canvas, if (el.type == "logo") "الشعار" else "صورة", left, top, bw)
            }
            "rect" -> {
                val rh = (el.h / 100.0 * h).toFloat()
                val r = el.radius.toFloat() * u
                fill.color = CardSheet.color(el.bg, RECT)
                canvas.drawRoundRect(RectF(left, top, left + bw, top + rh), r, r, fill)
            }
        }
    }

    private fun style(pt: Float, el: CardElement) {
        ink.textSize = pt * CardSheet.MM_PER_PT * u
        ink.typeface = when {
            el.weight >= 700 -> bold
            el.weight >= 600 -> semibold
            el.weight >= 500 -> medium
            else -> regular
        }
        ink.color = CardSheet.color(el.color, INK)
        ink.textAlign = Paint.Align.LEFT
        // مسافة الأحرف في الموقع بالبكسل (البكسل 0.75 نقطة)، وهنا بنسبة من حجم الخط
        ink.letterSpacing = if (pt > 0f) (el.ls.toFloat() * 0.75f / pt) else 0f
        // الخط الثابت في الموقع هو الخط نفسه بأرقام متساوية العرض
        ink.fontFeatureSettings = if (el.font == "mono") "${CardSheet.LIGATURES}, 'tnum'" else CardSheet.LIGATURES
    }

    /** النص المعروض: بقيم المتغيرات في سطر واحد؛ وفي المصمّم يظهر الفارغ بصيغته (أو «—») */
    private fun shown(el: CardElement, data: Map<String, String>): String {
        val value = CardSheet.line(CardSheet.fill(el.text, data))
        return if (value.isEmpty() && editable) CardSheet.line(el.text).ifEmpty { "—" } else value
    }

    /**
     * حجم الخط (بالنقطة) بعد تصغيره ليتسع لعرضه كما يفعل الموقع: إن زاد النص مع هامشه عن العرض
     * صغُر بنسبة الزيادة (حتى 3 نقاط). يترك القلم مضبوطاً على الحجم الناتج.
     */
    private fun fitted(el: CardElement, value: String, boxW: Float): Float {
        var pt = el.size.toFloat()
        style(pt, el)
        if (el.fit && value.isNotEmpty() && boxW > 0f) {
            val pad = if (el.bg.isNotBlank()) 1.6f * u else 0f
            val sw = ink.measureText(value) + pad
            if (sw > boxW + CardSheet.MM_PER_PX * u) {
                pt = max(3f, pt * (boxW / sw) * 0.97f)
                style(pt, el)
            }
        }
        return pt
    }

    /**
     * نص بسطر واحد بارتفاع سطر 1.25 من حجم الخط؛ مع خلفية يُضاف هامش 0.4×0.8 ملم. اتجاهه من أول حرف
     * له اتجاه، وما لا يتسع (دون تصغير) يبدأ من بداية السطر حسب اتجاهه ويُقص عند حدوده إن كان التصغير مفعّلاً.
     */
    private fun text(canvas: Canvas, el: CardElement, data: Map<String, String>, left: Float, top: Float, boxW: Float) {
        val value = shown(el, data)
        if (value.isEmpty()) return
        fitted(el, value, boxW)
        if (editable && CardSheet.line(CardSheet.fill(el.text, data)).isEmpty()) ink.color = EMPTY
        val hasBg = el.bg.isNotBlank()
        val padX = if (hasBg) 0.8f * u else 0f
        val padY = if (hasBg) 0.4f * u else 0f
        val lineH = ink.textSize * 1.25f
        val boxH = lineH + 2f * padY
        if (hasBg) {
            val r = el.radius.toFloat() * u
            fill.color = CardSheet.color(el.bg, WHITE)
            canvas.drawRoundRect(RectF(left, top, left + boxW, top + boxH), r, r, fill)
        }
        val tw = ink.measureText(value)
        val contentW = boxW - 2f * padX
        val rtl = TextDirectionHeuristics.FIRSTSTRONG_LTR.isRtl(value, 0, value.length)
        val x = when {
            tw > contentW -> if (rtl) left + padX + contentW - tw else left + padX
            el.align == "right" -> left + padX + contentW - tw
            el.align == "left" -> left + padX
            else -> left + padX + (contentW - tw) / 2f
        }
        val fm = ink.fontMetrics
        val baseline = top + padY + (lineH - (fm.descent - fm.ascent)) / 2f - fm.ascent
        canvas.withSave {
            if (el.fit) clipRect(left, top, left + boxW, top + boxH)
            // الاتجاه من أول حرف له اتجاه (الافتراضي من اليسار) كما في الموقع
            drawText(value, x, baseline, ink)
        }
    }

    /** مكان صورة لم تُختر بعد (في المصمّم فقط): إطار متقطع بنسبة 2:1 واسمها في وسطه */
    private fun placeholder(canvas: Canvas, label: String, left: Float, top: Float, bw: Float) {
        val bh = bw / 2f
        val line = 0.3f * u
        stroke.color = BORDER
        stroke.strokeWidth = line
        stroke.pathEffect = DashPathEffect(floatArrayOf(line * 3f, line * 2f), 0f)
        canvas.drawRect(left + line / 2f, top + line / 2f, left + bw - line / 2f, top + bh - line / 2f, stroke)
        stroke.pathEffect = null
        ink.textSize = 7f * CardSheet.MM_PER_PT * u
        ink.typeface = regular
        ink.textAlign = Paint.Align.LEFT
        ink.letterSpacing = 0f
        ink.fontFeatureSettings = CardSheet.LIGATURES
        ink.color = PLACEHOLDER
        val fm = ink.fontMetrics
        canvas.drawText(label, left + (bw - ink.measureText(label)) / 2f, top + bh / 2f - (fm.ascent + fm.descent) / 2f, ink)
    }

    /** رمز QR مربع بعرض العنصر على خلفية بيضاء، بدقة متوسطة لتصحيح الأخطاء ودون هامش */
    private fun qr(canvas: Canvas, value: String, hex: String, left: Float, top: Float, size: Float) {
        if (size <= 0f) return
        fill.color = WHITE
        canvas.drawRect(left, top, left + size, top + size, fill)
        val (path, n) = qrPath(value.ifEmpty { " " }) ?: return
        canvas.withTranslation(left, top) {
            scale(size / n, size / n)
            fill.color = CardSheet.color(hex, BLACK)
            drawPath(path, fill)
        }
    }

    /** مربعات الرمز مجمّعة صفوفاً في مسار واحد (أصغر في الملف وبلا خطوط بين المربعات)؛ ولا شيء لنص أطول من سعته */
    private fun qrPath(value: String): Pair<Path, Int>? = qrCache.getOrPut(value) {
        val qr = QrCode.encode(value) ?: return@getOrPut null
        val n = qr.size
        val path = Path()
        for (y in 0 until n) {
            var x = 0
            while (x < n) {
                if (qr.isDark(y, x)) {
                    val start = x
                    while (x < n && qr.isDark(y, x)) x++
                    path.addRect(start.toFloat(), y.toFloat(), x.toFloat(), (y + 1).toFloat(), Path.Direction.CW)
                } else {
                    x++
                }
            }
        }
        path to n
    }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
        const val INK = 0xFF111111.toInt()
        const val BORDER = 0xFF94A3B8.toInt()
        const val RECT = 0xFFE2E8F0.toInt()
        const val CUT = 0xFF9AA5B5.toInt()
        const val EMPTY = 0xFF94A3B8.toInt()
        const val PLACEHOLDER = 0xFF64748B.toInt()

        fun font(context: Context, id: Int): Typeface = runCatching { ResourcesCompat.getFont(context, id) }.getOrNull() ?: Typeface.DEFAULT
    }
}
