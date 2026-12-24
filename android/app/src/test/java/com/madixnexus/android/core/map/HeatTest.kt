package com.madixnexus.android.core.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** طبقة الاستهلاك ومقاييس الأرض على الخريطة */
class HeatTest {

    private fun alpha(argb: Int) = argb ushr 24

    @Test
    fun strengthsFollowTheWebsite() {
        assertEquals(emptyList<Float>(), heatStrengths(emptyList()))
        // بين الأقل والأعلى من 0.3 إلى 1، والمتساوية 0.8، وبلا استهلاك لا شيء
        assertEquals(listOf(1f, 0.65f, 0.3f), heatStrengths(listOf(200L, 100L, 0L)))
        assertEquals(listOf(0.8f, 0.8f), heatStrengths(listOf(7L, 7L)))
        assertEquals(listOf(0f, 0f), heatStrengths(listOf(0L, 0L)))
        // قيم أكبر من Int
        assertEquals(0.65f, heatStrengths(listOf(0L, 5_000_000_000_000L, 10_000_000_000_000L))[1], 1e-4f)
    }

    @Test
    fun radiusIsFifteenHundredMetersWithinLimits() {
        val tile = 256f * 3
        val lat = 31.5
        val z = 13f
        assertEquals((1500 / metersPerPx(lat, z, tile)).toFloat(), heatRadius(lat, z, tile, 3f), 0.01f)
        assertEquals(40f * 3, heatRadius(lat, 8f, tile, 3f), 0f)
        assertEquals(170f * 3, heatRadius(lat, 18f, tile, 3f), 0f)
    }

    @Test
    fun pixelsAreHottestAtTheCentreAndEmptyOutside() {
        val px = heatPixels(listOf(HeatSpot(20f, 20f, 1f)), 60, 40, 12f)
        assertEquals(60 * 40, px.size)
        val centre = px[20 * 60 + 20]
        assertEquals(0xEF4444, centre and 0xFFFFFF)
        assertEquals(205, alpha(centre))
        assertEquals(0, px[20 * 60 + 40])
        // تبرد مع البعد
        assertTrue(alpha(px[20 * 60 + 30]) < alpha(px[20 * 60 + 26]))
        // بقعتان متراكبتان أسخن من واحدة، وما خرج من الصورة لا يكسرها
        fun at(spots: List<HeatSpot>) = alpha(heatPixels(spots, 60, 40, 12f)[20 * 60 + 26])
        assertTrue(at(listOf(HeatSpot(20f, 20f, 0.5f), HeatSpot(32f, 20f, 0.5f))) > at(listOf(HeatSpot(20f, 20f, 0.5f))))
        assertTrue(heatPixels(listOf(HeatSpot(-5f, -5f, 1f), HeatSpot(500f, 500f, 1f)), 60, 40, 12f).any { it != 0 })
    }

    @Test
    fun metersOnTheGround() {
        // درجة عرض واحدة نحو 111.2 كم، ومن مكان لنفسه صفر
        assertEquals(111_195.0, metersBetween(31.0, 34.4, 32.0, 34.4), 200.0)
        assertEquals(0.0, metersBetween(31.5, 34.4, 31.5, 34.4), 1e-9)
        // عند خط الاستواء وتكبير 0: محيط الأرض على بلاطة واحدة
        assertEquals(40_075_016.0 / 256, metersPerPx(0.0, 0f, 256f), 60.0)
        // الإسقاط وعكسه
        for ((lat, lng) in listOf(31.5017 to 34.4668, -33.86 to 151.21)) {
            assertEquals(lat, latOf(mercY(lat)), 1e-9)
            assertEquals(lng, lngOf(mercX(lng)), 1e-9)
        }
    }
}
