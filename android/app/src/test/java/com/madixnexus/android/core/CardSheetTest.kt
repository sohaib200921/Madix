package com.madixnexus.android.core

import android.content.Context
import android.graphics.Bitmap
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.madixnexus.android.R
import com.madixnexus.android.data.CardDesign
import com.madixnexus.android.data.CardElement
import com.madixnexus.android.data.CardStyle
import com.madixnexus.android.data.PrintTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

/** رسم الكروت للطباعة: المقاسات والمواضع كما يحسبها الموقع، والمتغيرات، والألوان، واتجاه الصور، ورموز QR مقروءة */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CardSheetTest {

    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    /** قالب الموقع الأساسي: A4 بأربعة أعمدة وعشرة صفوف وهوامش 8 ومسافات 2 */
    private val a4 = PrintTemplate(id = 1, name = "اختبار")

    private val sample = mapOf(
        "username" to "83920571", "password" to "5521", "price" to "\u20665 ₪\u2069", "category" to "باقة يوم",
        "validity" to "يوم", "network" to "شبكة المجرة", "serial" to "000017",
    )

    @Test
    fun cardSizeAndCellsMatchTheWebsite() {
        // (210 - 8 - 8 - 2×3) ÷ 4 و(297 - 8 - 8 - 2×9) ÷ 10 مقرّبان لجزء من مئة
        assertEquals(47.0, a4.cardWidth, 1e-9)
        assertEquals(26.3, a4.cardHeight, 1e-9)
        assertEquals(40, a4.perPage)
        assertEquals(0, a4.pages(0))
        assertEquals(1, a4.pages(40))
        assertEquals(2, a4.pages(41))
        // الأول في أعلى اليمين، والتالي إلى يساره، والخامس أول الصف الثاني
        assertEquals(155.0 to 8.0, a4.round(CardSheet.cell(a4, 0)))
        assertEquals(106.0 to 8.0, a4.round(CardSheet.cell(a4, 1)))
        assertEquals(8.0 to 8.0, a4.round(CardSheet.cell(a4, 3)))
        assertEquals(155.0 to 36.3, a4.round(CardSheet.cell(a4, 4)))
        // الكرت الحادي والأربعون أول الصفحة التالية
        assertEquals(CardSheet.cell(a4, 0), CardSheet.cell(a4, 40))
        // التقريب كما في الموقع: (100 - 0 - 0 - 0) ÷ 3
        val third = PrintTemplate(paperWidth = 100.0, paperHeight = 100.0, cols = 3, rows = 1, marginTop = 0.0, marginRight = 0.0, marginBottom = 0.0, marginLeft = 0.0, gapX = 0.0, gapY = 0.0)
        assertEquals(33.33, third.cardWidth, 1e-9)
        assertTrue(PrintTemplate(paperWidth = 30.0, cols = 20, marginLeft = 8.0, marginRight = 8.0).cardWidth >= 1.0)
    }

    private fun PrintTemplate.round(p: Pair<Double, Double>) = (p.first * 100).roundToInt() / 100.0 to (p.second * 100).roundToInt() / 100.0

    @Test
    fun placeholdersAndLines() {
        assertEquals("83920571 / 5521", CardSheet.fill("{username} / {password}", sample))
        // ما لا قيمة له يبقى كما هو، والقيم تُدرج حرفياً
        assertEquals("{nothing} \$5", CardSheet.fill("{nothing} {cost}", mapOf("cost" to "\$5")))
        assertEquals("", CardSheet.fill("{ext}", mapOf("ext" to "")))
        assertEquals("a b c", CardSheet.line("  a \n\t b   c  "))
        assertEquals(0xFF2453D6.toInt(), CardSheet.color("#2453d6", 0))
        assertEquals(0xFF2453D6.toInt(), CardSheet.color(" #2453D6 ", 0))
        assertEquals(7, CardSheet.color("#2453d", 7))
        assertEquals(7, CardSheet.color("2453d6", 7))
        assertEquals(7, CardSheet.color(null, 7))
        val design = CardDesign(
            CardStyle(image = "uploads/card-bg.png"),
            listOf(CardElement(type = "logo"), CardElement(type = "image", src = "uploads/a.png"), CardElement(type = "image", src = null)),
        )
        assertEquals(setOf("uploads/card-bg.png", "uploads/a.png", "uploads/logo.png"), CardSheet.imagesOf(design, "uploads/logo.png"))
        assertEquals(setOf("uploads/card-bg.png", "uploads/a.png"), CardSheet.imagesOf(design, null))
    }

    @Test
    fun exifOrientationOfCameraPhotos() {
        assertEquals(6, Exif.orientation(jpeg(6, littleEndian = true)))
        assertEquals(8, Exif.orientation(jpeg(8, littleEndian = false)))
        assertEquals(3, Exif.orientation(jpeg(3, littleEndian = true, jfif = false)))
        assertEquals(1, Exif.orientation(jpeg(null, littleEndian = true)))
        // ملف مقطوع، أو PNG، أو قيمة غير صالحة
        assertEquals(1, Exif.orientation(jpeg(6, littleEndian = true).copyOf(24)))
        assertEquals(1, Exif.orientation(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)))
        assertEquals(1, Exif.orientation(jpeg(12, littleEndian = true)))
        assertEquals(1, Exif.orientation(ByteArray(0)))

        val wide = createBitmap(4, 2)
        val turned = Exif.apply(wide, 6)
        assertEquals(2, turned.width)
        assertEquals(4, turned.height)
        assertEquals(4, Exif.apply(wide, 3).width)
        assertTrue(Exif.apply(wide, 1) === wide)
    }

    /** ترويسة JPEG صغيرة بوسم الاتجاه (أو دونه) كما تكتبها الكاميرات */
    private fun jpeg(orientation: Int?, littleEndian: Boolean, jfif: Boolean = true): ByteArray {
        val out = ByteArrayOutputStream()
        fun u16(v: Int, le: Boolean = littleEndian) = if (le) byteArrayOf(v.toByte(), (v shr 8).toByte()) else byteArrayOf((v shr 8).toByte(), v.toByte())
        fun u32(v: Int) = if (littleEndian) u16(v) + u16(v shr 16) else u16(v shr 16) + u16(v)
        out.write(byteArrayOf(0xFF.toByte(), 0xD8.toByte()))
        if (jfif) {
            val body = "JFIF".toByteArray() + byteArrayOf(0, 1, 1, 0, 0, 1, 0, 1, 0, 0)
            out.write(byteArrayOf(0xFF.toByte(), 0xE0.toByte()) + u16(body.size + 2, le = false) + body)
        }
        if (orientation != null) {
            val tiff = ByteArrayOutputStream()
            tiff.write(if (littleEndian) "II".toByteArray() else "MM".toByteArray())
            tiff.write(u16(42))
            tiff.write(u32(8))
            tiff.write(u16(1))
            tiff.write(u16(0x0112) + u16(3) + u32(1) + u16(orientation) + u16(0))
            tiff.write(u32(0))
            val body = "Exif".toByteArray() + byteArrayOf(0, 0) + tiff.toByteArray()
            out.write(byteArrayOf(0xFF.toByte(), 0xE1.toByte()) + u16(body.size + 2, le = false) + body)
        }
        // بداية بيانات الصورة
        out.write(byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0, 2))
        return out.toByteArray()
    }

    @Test
    fun pageDrawsCardsFromTheTopRight() {
        val t = a4.copy(design = DefaultTestDesign)
        val bmp = CardSheet.pageBitmap(CardPainter(context, emptyMap(), null), t, List(t.perPage) { sample }, 2100)
        val px = bmp.width / t.paperWidth
        fun at(xMm: Double, yMm: Double) = bmp.getPixel((xMm * px).toInt(), (yMm * px).toInt())
        // هامش الصفحة أبيض
        assertEquals(WHITE, at(3.0, 3.0))
        assertEquals(WHITE, at(205.0, 290.0))
        // شريط الكرت الأول (أعلى اليمين) بلونه تحت النصوص، وكذلك آخر كرت (أسفل اليسار)
        assertEquals(BLUE, at(155.0 + 47 * 0.5, 8.0 + 26.3 * 0.21))
        assertEquals(BLUE, at(8.0 + 47 * 0.5, 8.0 + 9 * 28.3 + 26.3 * 0.21))
        // المسافة بين عمودين بيضاء
        assertEquals(WHITE, at(154.0, 8.0 + 26.3 * 0.21))
        // الإطار داخل حافة الكرت
        assertEquals(BORDER, at(155.0 + 0.12, 8.0 + 26.3 * 0.6))
        // رقم الكرت مرسوم بلون الحبر في منتصف الكرت
        val ink = (0 until 47 * 4).count { i -> at(155.0 + i / 4.0, 8.0 + 26.3 * 0.36 + 2.2) != WHITE }
        assertTrue("لم يُرسم رقم الكرت", ink > 20)
    }

    @Test
    fun qrCodesScanBackToTheirText() {
        for (value in listOf("83920571", "user-ab12", "http://login.net/login?u=83920571&p=5521", "كرت شبكة المجرة 83920571")) {
            val design = CardDesign(elements = listOf(CardElement(id = "q", type = "qr", data = "{username}", x = 30.0, y = 5.0, w = 40.0, color = "#0f172a")))
            val t = PrintTemplate(paperWidth = 60.0, paperHeight = 60.0, cols = 1, rows = 1, marginTop = 0.0, marginRight = 0.0, marginBottom = 0.0, marginLeft = 0.0, design = design)
            val bmp = CardSheet.cardBitmap(CardPainter(context, emptyMap(), null), t, mapOf("username" to value), 900)
            assertEquals(value, scan(bmp))
        }
    }

    private fun scan(bmp: Bitmap): String {
        val pixels = IntArray(bmp.width * bmp.height)
        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        val source = RGBLuminanceSource(bmp.width, bmp.height, pixels)
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)), mapOf(DecodeHintType.TRY_HARDER to true)).text
    }

    @Test
    fun longTextShrinksToItsWidth() {
        val painter = CardPainter(context, emptyMap(), null)
        val el = CardElement(type = "text", text = "{network}", w = 30.0, size = 12.0, weight = 700)
        val long = mapOf("network" to "شبكة المجرة للإنترنت السريع")
        val short = mapOf("network" to "نت")
        val box = 0.3f * 47f * CardSheet.UNIT
        val fitted = painter.textHeight(el, long, box)
        val natural = painter.textHeight(el, short, box)
        assertEquals(12f * CardSheet.MM_PER_PT * CardSheet.UNIT * 1.25f, natural, 0.5f)
        assertTrue(fitted < natural)
        // دون التصغير يبقى بحجمه، ومع الخلفية يزيد الهامش
        assertEquals(natural, painter.textHeight(el.copy(fit = false), long, box), 0.5f)
        assertEquals(natural + 0.8f * CardSheet.UNIT, painter.textHeight(el.copy(bg = "#ffffff"), short, box), 0.5f)
        // الحد الأدنى 3 نقاط
        val tiny = painter.textHeight(el.copy(w = 1.0), long, 0.01f * 47f * CardSheet.UNIT)
        assertEquals(3f * CardSheet.MM_PER_PT * CardSheet.UNIT * 1.25f, tiny, 0.5f)
        // المصمّم يعرض صيغة النص الفارغ بدل إخفائه
        val empty = CardElement(type = "text", text = "{ext}", w = 40.0)
        val editable = CardPainter(context, emptyMap(), null, editable = true)
        assertTrue(editable.textHeight(empty, mapOf("ext" to ""), box) > 0f)
        assertEquals(0.5f, painter.aspect(CardElement(type = "image")), 1e-6f)
    }

    @Test
    fun arabicLigaturesMatchTheWebsiteFont() {
        // اللام والميم حرف واحد كما في خط الموقع: عرضه 412 من 1000، و915 لو انفصلا
        val paint = TextPaint().apply {
            typeface = ResourcesCompat.getFont(context, R.font.plex_regular)
            textSize = 1000f
        }
        assertEquals(915f, paint.measureText("لم"), 1f)
        paint.fontFeatureSettings = CardSheet.LIGATURES
        assertEquals(412f, paint.measureText("لم"), 1f)
        // فكلمة «المجرة» بخط 12 نقطة (8.2 ملم، و10.4 دون الربط) تتسع في 9 ملم دون تصغير كما في الموقع
        val el = CardElement(type = "text", text = "{network}", size = 12.0)
        val natural = 12f * CardSheet.MM_PER_PT * CardSheet.UNIT * 1.25f
        assertEquals(natural, CardPainter(context, emptyMap(), null).textHeight(el, mapOf("network" to "المجرة"), 9f * CardSheet.UNIT), 0.5f)
    }

    @Test
    fun cutMarksAndRoundedCorners() {
        val design = DefaultTestDesign.copy(card = DefaultTestDesign.card.copy(cutMarks = true, radius = 4.0, border = false))
        val t = a4.copy(design = design)
        val bmp = CardSheet.pageBitmap(CardPainter(context, emptyMap(), null), t, List(t.perPage) { sample }, 4200)
        val px = bmp.width / t.paperWidth
        // الزاوية المستديرة تكشف الورق الأبيض، وخط القص على بعد 0.6 ملم خارج الكرت
        assertEquals(WHITE, bmp.getPixel((155.2 * px).toInt(), (8.2 * px).toInt()))
        val row = (8.0 + 26.3 / 2) * px
        val marks = ((155.0 - 0.9) * px).toInt()..((155.0 - 0.3) * px).toInt()
        assertTrue("لا خط قص يسار الكرت", marks.any { x -> bmp.getPixel(x, row.toInt()) != WHITE } || dashedNearby(bmp, marks, row))
        assertNotEquals(WHITE, bmp.getPixel(((155.0 + 23.5) * px).toInt(), ((8.0 + 26.3 * 0.21) * px).toInt()))
    }

    /** الخط متقطع: يكفي أن يظهر في أي نقطة قريبة على الطول نفسه */
    private fun dashedNearby(bmp: Bitmap, xs: IntRange, row: Double): Boolean =
        (-60..60).any { dy -> xs.any { x -> bmp.getPixel(x, (row + dy).toInt()) != WHITE } }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLUE = 0xFF2453D6.toInt()
        const val BORDER = 0xFF94A3B8.toInt()

        /** تصميم الموقع الأساسي (PrintTemplates::defaultDesign) */
        val DefaultTestDesign = CardDesign(
            CardStyle(bg = "#ffffff", border = true, borderColor = "#94a3b8", radius = 2.0),
            listOf(
                CardElement(id = "e1", type = "rect", x = 0.0, y = 0.0, w = 100.0, h = 26.0, bg = "#2453d6"),
                CardElement(id = "e2", type = "text", text = "{network}", x = 40.0, y = 3.0, w = 56.0, size = 7.0, weight = 700, color = "#ffffff", align = "right"),
                CardElement(id = "e3", type = "text", text = "{price}", x = 4.0, y = 3.0, w = 34.0, size = 7.0, weight = 700, color = "#ffffff", align = "left"),
                CardElement(id = "e4", type = "text", text = "{username}", x = 4.0, y = 36.0, w = 92.0, size = 13.0, weight = 700, color = "#0f172a", font = "mono", ls = 1.0),
                CardElement(id = "e5", type = "text", text = "{category} · {validity}", x = 4.0, y = 72.0, w = 92.0, size = 6.0, weight = 500, color = "#475569"),
            ),
        )
    }
}
