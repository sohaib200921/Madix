package com.madixnexus.android.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import com.madixnexus.android.R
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
        canvas.drawColor(Color.WHITE)
        canvas.scale(scale, scale)
        PdfCanvas(context, canvas, PdfFonts(context)).draw()
        return bmp
    }

    /** طباعة ملف PDF جاهز عبر خدمة الطباعة في النظام (طابعة أو حفظ PDF)، بمقاس ورقه بالملّيمتر */
    fun print(context: Context, name: String, bytes: ByteArray, widthMm: Double = 210.0, heightMm: Double = 297.0): Boolean = runCatching {
        val manager = ContextCompat.getSystemService(context, PrintManager::class.java) ?: return false
        manager.print(name, BytesAdapter(name, bytes), PrintAttributes.Builder().setMediaSize(media(widthMm, heightMm)).build())
        true
    }.getOrDefault(false)

    /** مقاس الورق للطابعة: A4 وأخواته بأسمائها، وغيرها مقاس مخصص بالألف من البوصة */
    private fun media(widthMm: Double, heightMm: Double): PrintAttributes.MediaSize {
        val portrait = widthMm <= heightMm
        val short = minOf(widthMm, heightMm)
        val long = maxOf(widthMm, heightMm)
        fun near(a: Double, b: Double) = kotlin.math.abs(a - b) < 0.6
        val known = when {
            near(short, 210.0) && near(long, 297.0) -> PrintAttributes.MediaSize.ISO_A4
            near(short, 148.0) && near(long, 210.0) -> PrintAttributes.MediaSize.ISO_A5
            near(short, 297.0) && near(long, 420.0) -> PrintAttributes.MediaSize.ISO_A3
            near(short, 215.9) && near(long, 279.4) -> PrintAttributes.MediaSize.NA_LETTER
            else -> null
        }
        if (known != null) return if (portrait) known.asPortrait() else known.asLandscape()
        val mils = { mm: Double -> (mm / 25.4 * 1000).toInt() }
        val label = "${widthMm.toInt()} × ${heightMm.toInt()} mm"
        return PrintAttributes.MediaSize("madix_${mils(widthMm)}_${mils(heightMm)}", label, mils(widthMm), mils(heightMm))
    }

    private class BytesAdapter(private val name: String, private val bytes: ByteArray) : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?,
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            callback.onLayoutFinished(PrintDocumentInfo.Builder(name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(), oldAttributes != newAttributes)
        }

        override fun onWrite(pages: Array<out PageRange>?, destination: ParcelFileDescriptor, cancellationSignal: CancellationSignal?, callback: WriteResultCallback) {
            runCatching { FileOutputStream(destination.fileDescriptor).use { it.write(bytes) } }
                .onSuccess { callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) }
                .onFailure { callback.onWriteFailed(it.message) }
        }
    }
}

/** خطوط التطبيق للرسم خارج Compose */
class PdfFonts(context: Context) {
    private fun font(context: Context, id: Int): Typeface = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT
    val regular = font(context, R.font.plex_regular)
    val medium = font(context, R.font.plex_medium)
    val bold = font(context, R.font.plex_bold)
    val display = font(context, R.font.alexandria_bold)
}

/** أدوات الرسم على الصفحة: نص يلتف بالاتجاه المطلوب، ومستطيلات وخطوط وشعار */
class PdfCanvas(private val context: Context, val canvas: Canvas, val fonts: PdfFonts) {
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
        ContextCompat.getDrawable(context, R.drawable.brand_mark)?.apply {
            setBounds(left.toInt(), top.toInt(), (left + size).toInt(), (top + size).toInt())
            draw(canvas)
        }
    }
}
