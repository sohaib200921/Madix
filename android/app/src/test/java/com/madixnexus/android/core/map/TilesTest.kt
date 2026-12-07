package com.madixnexus.android.core.map

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

/** إسقاط الخريطة وحساب البلاطات بصيغة بلاطات OpenStreetMap، ومصفوفة الوضع الداكن */
class TilesTest {

    /** معادلة البلاطة في توثيق OpenStreetMap */
    private fun osmTile(lat: Double, lng: Double, z: Int): Pair<Int, Int> {
        val n = 1 shl z
        val r = lat * PI / 180
        return floor((lng + 180) / 360 * n).toInt() to floor((1 - ln(tan(r) + 1 / cos(r)) / PI) / 2 * n).toInt()
    }

    @Test
    fun projectionMatchesOsmTiles() {
        assertEquals(0.0, mercX(-180.0), 1e-12)
        assertEquals(0.5, mercX(0.0), 1e-12)
        assertEquals(1.0, mercX(180.0), 1e-12)
        assertEquals(0.5, mercY(0.0), 1e-12)
        // حد ميركاتور، وما بعده يُقصّ إليه
        assertEquals(0.0, mercY(85.05112878), 1e-6)
        assertEquals(1.0, mercY(-85.05112878), 1e-6)
        assertEquals(mercY(85.05112878), mercY(90.0), 1e-12)
        // بلاطة لندن المعروفة 10/511/340
        assertEquals(511, floor(mercX(-0.1278) * 1024).toInt())
        assertEquals(340, floor(mercY(51.5074) * 1024).toInt())
        for ((lat, lng) in listOf(31.5017 to 34.4668, 31.447 to 34.393, -33.86 to 151.21, 40.71 to -74.0)) {
            for (z in listOf(3, 10, 15, 19)) {
                val n = 1 shl z
                assertEquals(osmTile(lat, lng, z), floor(mercX(lng) * n).toInt() to floor(mercY(lat) * n).toInt())
            }
        }
    }

    @Test
    fun tileRangeCoversScreen() {
        // العالم كله في شاشة 1024 عند تكبير 2: كل البلاطات الست عشرة
        assertEquals(TileRange(2, 0, 3, 0, 3), tileRange(0.5, 0.5, 2f, 1024f, 1024f, 256f))
        // مستوى البلاطات أقرب عدد صحيح للتكبير
        assertEquals(2, tileRange(0.5, 0.5, 2.4f, 800f, 800f, 256f).z)
        assertEquals(3, tileRange(0.5, 0.5, 2.6f, 800f, 800f, 256f).z)
        assertEquals(MAP_MAX_ZOOM, tileRange(0.5, 0.5, 22f, 800f, 800f, 256f).z)
        // شاشة 1080 × 2340 حول غزة عند 15: البلاطات حول بلاطة المركز
        val x = mercX(34.4668)
        val y = mercY(31.5017)
        val r = tileRange(x, y, 15f, 1080f, 2340f, 256f * 3)
        val (cx, cy) = osmTile(31.5017, 34.4668, 15)
        assertTrue(cx in r.x0..r.x1 && cy in r.y0..r.y1)
        // عرض الشاشة 1080 وكل بلاطة 768: بلاطتان أو ثلاث، وطولها 2340: أربع أو خمس
        assertTrue(r.x1 - r.x0 + 1 in 2..3)
        assertTrue(r.y1 - r.y0 + 1 in 4..5)
        // عند حافة العالم لا تخرج الأرقام منه
        val edge = tileRange(0.0, 0.0, 3f, 2000f, 2000f, 256f)
        assertEquals(0, edge.x0)
        assertEquals(0, edge.y0)
    }

    @Test
    fun fitZoomShowsAllPoints() {
        // نقطة واحدة تُعرض بتكبير 15 كالموقع
        assertEquals(15f, fitZoom(0.0, 0.0, 1080f, 1800f, 768f))
        // مدى بلاطة واحدة عند 10 في شاشة عرضها أربع بلاطات: تكبير 12
        assertEquals(12f, fitZoom(1.0 / 1024, 0.0, 1024f, 1024f, 256f))
        // الأصغر من بين العرض والطول
        assertEquals(11f, fitZoom(1.0 / 1024, 2.0 / 1024, 1024f, 1024f, 256f))
        // لا يتجاوز 16 للنقاط المتقاربة ولا ينزل عن أصغر تكبير
        assertEquals(16f, fitZoom(1e-9, 1e-9, 1080f, 1800f, 768f))
        assertEquals(MAP_MIN_ZOOM, fitZoom(1.0, 1.0, 256f, 256f, 256f))
        // مواقع الخادم المحلي: كلها داخل الشاشة بعد الحساب
        val sx = mercX(34.462) - mercX(34.393)
        val sy = mercY(31.447) - mercY(31.53)
        val z = fitZoom(sx, sy, 1000f, 1500f, 768f)
        assertTrue(sx * worldPx(z, 768f) <= 1000 && sy * worldPx(z, 768f) <= 1500)
        assertTrue(sx * worldPx(z + 1, 768f) > 1000 || sy * worldPx(z + 1, 768f) > 1500)
    }

    /** لون بعد المصفوفة، مقصوصاً إلى 0..255 كما يفعل المرشّح */
    private fun apply(m: FloatArray, r: Float, g: Float, b: Float): List<Float> = (0 until 3).map { row ->
        (m[row * 5] * r + m[row * 5 + 1] * g + m[row * 5 + 2] * b + m[row * 5 + 3] * 255 + m[row * 5 + 4]).coerceIn(0f, 255f)
    }

    @Test
    fun darkMatrixInvertsMapColors() {
        val identity = floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
        val m = darkTileMatrix(black = false)
        assertArrayEquals(m, chainColors(identity, m), 1e-4f)
        assertArrayEquals(m, chainColors(m, identity), 1e-4f)
        // الأرض الفاتحة تصير داكنة، والطرق البيضاء أغمق شيء، والنص الأسود فاتحاً
        val land = apply(m, 242f, 239f, 233f)
        assertTrue(land.all { it < 40f })
        assertEquals(12.75f, apply(m, 255f, 255f, 255f)[0], 0.01f)
        assertTrue(apply(m, 0f, 0f, 0f).all { it > 200f })
        // الشفافية كما هي
        assertArrayEquals(floatArrayOf(0f, 0f, 0f, 1f, 0f), m.copyOfRange(15, 20), 0f)
        // تدوير الصبغة يعيد الأزرق أزرق بعد القلب: الماء يبقى مائلاً للأزرق
        val water = apply(m, 170f, 211f, 223f)
        assertTrue(water[2] > water[0])
        // مع الأسود الكامل تصير الأرض أسود تقريباً
        assertTrue(apply(darkTileMatrix(black = true), 242f, 239f, 233f).all { it < 12f })
    }
}
