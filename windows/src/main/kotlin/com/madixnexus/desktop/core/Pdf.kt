package com.madixnexus.desktop.core

import com.madixnexus.desktop.gfx.BrandMark
import com.madixnexus.desktop.gfx.Fonts
import com.madixnexus.desktop.gfx.Printing


import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.gfx.Canvas
import com.madixnexus.desktop.gfx.Paint
import com.madixnexus.desktop.gfx.RectF
import com.madixnexus.desktop.gfx.Typeface
import com.madixnexus.desktop.gfx.PdfDocument
import com.madixnexus.desktop.gfx.Layout
import com.madixnexus.desktop.gfx.StaticLayout
import com.madixnexus.desktop.gfx.TextDirectionHeuristics
import com.madixnexus.desktop.gfx.TextPaint
import com.madixnexus.desktop.gfx.TextUtils
import com.madixnexus.desktop.gfx.createBitmap
import com.madixnexus.desktop.gfx.withTranslation
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream

/**
 * مستندات PDF أصلية بمقاس A4 (بالنقاط): تُرسم بخطوط التطبيق مع تشكيل العربية والاتجاهين،
 * وتُعرض في التطبيق صورةً بالرسم نفسه، وتُحفظ أو تُشارك أو تُطبع.
 */
object Pdf {
    const val WIDTH = 595f
    const val HEIGHT = 842f

    /** مستند من صفحة أو أكثر */
    fun build(context: Context, pages: Int = 1, draw: PdfCanvas.(page: Int) -> Unit): ByteArray {
        val doc = PdfDocument()
        try {
            val fonts = PdfFonts(context)
            for (i in 0 until pages) {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(WIDTH.toInt(), HEIGHT.toInt(), i + 1).create())
                PdfCanvas(context, page.canvas, fonts).draw(i)
                doc.finishPage(page)
            }
            return ByteArrayOutputStream().use { out -> doc.writeTo(out); out.toByteArray() }
        } finally {
            doc.close()
        }
    }

    /** الصفحة نفسها صورةً للمعاينة داخل التطبيق */
    fun bitmap(context: Context, scale: Float = 2f, draw: PdfCanvas.() -> Unit): Bitmap {
        val bmp = createBitmap((WIDTH * scale).toInt(), (HEIGHT * scale).toInt())
        val canvas = Canvas(bmp)
        canvas.drawColor(0xFFFFFFFF.toInt())
        canvas.scale(scale, scale)
        PdfCanvas(context, canvas, PdfFonts(context)).draw()
        return bmp
    }

    /**
     * طباعة ملف PDF جاهز عبر نافذة الطباعة في ويندوز (أي طابعة، أو Microsoft Print to PDF)، بمقاس ورقه بالملّيمتر.
     * ترجع false إن ألغى المستخدم أو تعذّرت الطباعة.
     */
    fun print(@Suppress("UNUSED_PARAMETER") context: Context, name: String, bytes: ByteArray, widthMm: Double = 210.0, heightMm: Double = 297.0): Boolean =
        Printing.print(name, bytes, widthMm, heightMm)
}

/** خطوط التطبيق للرسم خارج Compose */
class PdfFonts(@Suppress("UNUSED_PARAMETER") context: Context) {
    val regular = Fonts.plexRegular
    val medium = Fonts.plexMedium
    val bold = Fonts.plexBold
    val display = Fonts.alexandriaBold
}

/** أدوات الرسم على الصفحة: نص يلتف بالاتجاه المطلوب، ومستطيلات وخطوط وشعار */
class PdfCanvas(@Suppress("unused") private val context: Context, val canvas: Canvas, val fonts: PdfFonts) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    /**
     * نص داخل عرض محدد يبدأ من (x, y) أعلى اليسار؛ يرجع ارتفاعه.
     * align: بداية السطر حسب الاتجاه (NORMAL)، نهايته (OPPOSITE)، أو الوسط.
     */
    fun text(
        text: String,
        x: Float,
        y: Float,
        width: Float,
        size: Float,
        color: Int = 0xFF0F172A.toInt(),
        face: Typeface = fonts.regular,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        rtl: Boolean = true,
        maxLines: Int = Int.MAX_VALUE,
        spacing: Float = 1.15f,
    ): Float {
        if (text.isEmpty() || width <= 0f) return 0f
        val layout = layout(text, width, size, color, face, align, rtl, maxLines, spacing)
        canvas.withTranslation(x, y) { layout.draw(this) }
        return layout.height.toFloat()
    }

    /** ارتفاع النص نفسه دون رسمه (لرسم الخلفيات قبل محتواها) */
    fun height(
        text: String,
        width: Float,
        size: Float,
        face: Typeface = fonts.regular,
        rtl: Boolean = true,
        maxLines: Int = Int.MAX_VALUE,
        spacing: Float = 1.15f,
    ): Float = if (text.isEmpty() || width <= 0f) 0f
    else layout(text, width, size, 0, face, Layout.Alignment.ALIGN_NORMAL, rtl, maxLines, spacing).height.toFloat()

    private fun layout(
        text: String,
        width: Float,
        size: Float,
        color: Int,
        face: Typeface,
        align: Layout.Alignment,
        rtl: Boolean,
        maxLines: Int,
        spacing: Float,
    ): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = face
        }
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
            .setAlignment(align)
            .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setLineSpacing(0f, spacing)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(if (maxLines == Int.MAX_VALUE) null else TextUtils.TruncateAt.END)
            .build()
    }

    /** عرض نص بسطر واحد (لترتيب العناصر بجانب بعضها) */
    fun measure(text: String, size: Float, face: Typeface = fonts.regular): Float =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; typeface = face }.measureText(text)

    fun rect(left: Float, top: Float, right: Float, bottom: Float, color: Int, radius: Float = 0f) {
        fill.color = color
        canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, fill)
    }

    fun frame(left: Float, top: Float, right: Float, bottom: Float, color: Int, radius: Float = 0f, width: Float = 1f) {
        stroke.color = color
        stroke.strokeWidth = width
        canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, stroke)
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float = 1f) {
        stroke.color = color
        stroke.strokeWidth = width
        canvas.drawLine(x1, y1, x2, y2, stroke)
    }

    fun circle(cx: Float, cy: Float, r: Float, color: Int) {
        fill.color = color
        canvas.drawCircle(cx, cy, r, fill)
    }

    /** شعار التطبيق (رسم متجهي) في مربع */
    fun mark(left: Float, top: Float, size: Float) {
        BrandMark.draw(canvas, left, top, size)
    }
}
