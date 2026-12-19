package com.madixnexus.desktop.gfx

import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import java.awt.image.BufferedImage
import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * مستند PDF بصفحات تُرسم بـ Skia (بديل android.graphics.pdf.PdfDocument).
 * كل صفحة تُرسم بدقة 300 نقطة في البوصة ثم توضع في الملف بمقاسها الحقيقي بالنقاط،
 * فيبقى التشكيل العربي والخطوط كما تظهر في التطبيق تماماً، وتخرج حادة في الطباعة.
 */
class PdfDocument(private val dpi: Float = 300f) {
    class PageInfo(val pageWidth: Int, val pageHeight: Int, val pageNumber: Int) {
        class Builder(private val w: Int, private val h: Int, private val n: Int) {
            fun create() = PageInfo(w, h, n)
        }
    }

    class Page internal constructor(val info: PageInfo, internal val bitmap: Bitmap, val canvas: Canvas)

    private val doc = PDDocument()

    fun startPage(info: PageInfo): Page {
        val s = dpi / 72f
        val bmp = Bitmap.createBitmap((info.pageWidth * s).roundToInt(), (info.pageHeight * s).roundToInt())
        bmp.eraseColor(0xFFFFFFFF.toInt())
        val c = Canvas(bmp)
        c.scale(s, s)
        return Page(info, bmp, c)
    }

    fun finishPage(page: Page) {
        val img = toAwt(page.bitmap)
        val pd = PDPage(PDRectangle(page.info.pageWidth.toFloat(), page.info.pageHeight.toFloat()))
        doc.addPage(pd)
        val x = LosslessFactory.createFromImage(doc, img)
        PDPageContentStream(doc, pd).use { it.drawImage(x, 0f, 0f, page.info.pageWidth.toFloat(), page.info.pageHeight.toFloat()) }
    }

    val pages: Int get() = doc.numberOfPages

    fun writeTo(out: OutputStream) = doc.save(out)

    fun close() = doc.close()

    companion object {
        /** الصورة بألوانها (الصفحة معتمة بخلفية بيضاء) لـ Java2D */
        fun toAwt(b: Bitmap): BufferedImage {
            val w = b.width
            val h = b.height
            val info = ImageInfo(w, h, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL)
            val bytes = b.sk.readPixels(info, w * 4, 0, 0) ?: ByteArray(w * h * 4)
            val out = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
            val row = IntArray(w)
            for (y in 0 until h) {
                var i = y * w * 4
                for (x in 0 until w) {
                    val bl = bytes[i].toInt() and 0xFF
                    val g = bytes[i + 1].toInt() and 0xFF
                    val r = bytes[i + 2].toInt() and 0xFF
                    val a = bytes[i + 3].toInt() and 0xFF
                    // ما بقي شفافاً يُمزج مع الأبيض
                    row[x] = if (a == 255) (r shl 16) or (g shl 8) or bl
                    else {
                        val k = 255 - a
                        ((r * a / 255 + k) shl 16) or ((g * a / 255 + k) shl 8) or (bl * a / 255 + k)
                    }
                    i += 4
                }
                out.setRGB(0, y, w, 1, row, 0, w)
            }
            return out
        }
    }
}

/** الشعار (SVG) مرسوماً بـ Skia في مربع */
object BrandMark {
    private val svg: ByteArray by lazy { BrandMark::class.java.getResourceAsStream("/img/brand_mark.svg")!!.use { it.readBytes() } }

    fun draw(canvas: Canvas, left: Float, top: Float, size: Float) {
        val dom = org.jetbrains.skia.svg.SVGDOM(org.jetbrains.skia.Data.makeFromBytes(svg))
        dom.setContainerSize(size, size)
        canvas.withTranslation(left, top) {
            canvas.sk.save()
            canvas.sk.scale(size / 64f, size / 64f)
            dom.setContainerSize(64f, 64f)
            dom.render(canvas.sk)
            canvas.sk.restore()
        }
    }

    fun bitmap(size: Int): Bitmap = Bitmap.createBitmap(size, size).also { draw(Canvas(it), 0f, 0f, size.toFloat()) }
}
