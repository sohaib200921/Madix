package com.madixnexus.android.core.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/** هندسة الخريطة المائلة: المكان على الشاشة وعكسه، ومصفوفة الرسم، وتغطية البلاطات، وقص الخطوط */
class TiltTest {

    private val w = 1080f
    private val h = 2300f
    private val views = listOf(MAP_PITCH to MAP_BEARING, MAP_PITCH to 135f, 35f to -90f, 12f to 179f, 0f to 40f, 0f to 0f)
    private val screens = listOf(w to h, h to w, 900f to 900f)

    private fun each(block: (Tilt, Float, Float) -> Unit) = screens.forEach { (w, h) -> views.forEach { (p, b) -> block(Tilt(w, h, p, b), w, h) } }

    private fun grid(w: Float, h: Float) = (0..10).flatMap { i -> (0..10).map { j -> w * i / 10 to h * j / 10 } }

    @Test
    fun flatViewIsThePlainMap() {
        val v = Tilt(w, h, 0f, 0f)
        listOf(0.0 to 0.0, 300.0 to -700.0, -512.5 to 1100.25).forEach { (x, y) ->
            val s = v.at(x, y)
            assertEquals(w / 2 + x, s.x.toDouble(), 1e-3)
            assertEquals(h / 2 + y, s.y.toDouble(), 1e-3)
            assertEquals(1f, s.scale, 1e-6f)
        }
    }

    @Test
    fun screenPointsGoToTheGroundAndBack() = each { v, w, h ->
        assertEquals(1f, v.at(0.0, 0.0).scale, 1e-6f)
        grid(w, h).forEach { (x, y) ->
            val g = v.ground(x, y)
            val s = v.at(g.x, g.y)
            assertEquals("${v.pitch}/${v.bearing}", x, s.x, 0.02f)
            assertEquals("${v.pitch}/${v.bearing}", y, s.y, 0.02f)
        }
        val back = v.turn(120.0, -45.0).let { v.back(it.x, it.y) }
        assertEquals(120.0, back.x, 1e-9)
        assertEquals(-45.0, back.y, 1e-9)
    }

    @Test
    fun nearGrowsFarShrinksAndHeightGoesUp() {
        val v = Tilt(w, h, MAP_PITCH, MAP_BEARING)
        assertTrue(v.ground(w / 2, 0f).let { v.at(it.x, it.y) }.scale < 0.6f)
        assertTrue(v.ground(w / 2, h).let { v.at(it.x, it.y) }.scale > 1.4f)
        // الشمال أعلى الشاشة إلا قليلاً: دوران −20 يميله يميناً
        val north = v.at(0.0, -500.0)
        assertTrue(north.y < h / 2 && north.x > w / 2)
        val top = v.at(0.0, 0.0, 400.0)
        assertEquals(w / 2, top.x, 0.01f)
        assertTrue(top.y < h / 2 - 300 && top.scale > 1f)
    }

    /** البلاطات تُرسم بالمصفوفة والعلامات بـ at: لا بد أن يتطابقا */
    @Test
    fun matrixDrawsWherePointsAre() = each { v, w, h ->
        val m = v.matrix().map { it.toDouble() }
        grid(w, h).forEach { (x, y) ->
            val g = v.ground(x, y)
            val d = m[6] * g.x + m[7] * g.y + m[8]
            assertEquals(x.toDouble(), (m[0] * g.x + m[1] * g.y + m[2]) / d, 0.1)
            assertEquals(y.toDouble(), (m[3] * g.x + m[4] * g.y + m[5]) / d, 0.1)
        }
    }

    @Test
    fun tilesCoverTheScreenOnce() = each { v, w, h ->
        val tile = 768f
        listOf(12f, 14.4f, 16.5f).forEach { zoom ->
            val cx = 0.6912
            val cy = 0.4087
            val world = worldPx(zoom, tile)
            val cells = v.cover(cx, cy, zoom, tile)
            assertTrue("${cells.size}", cells.size in 1..160)
            assertTrue(cells.all { it.z <= zoom.roundToInt() })
            grid(w, h).forEach { (x, y) ->
                val g = v.ground(x, y)
                val over = cells.filter { g.x >= it.left && g.x < it.left + it.size && g.y >= it.top && g.y < it.top + it.size }
                assertEquals("${v.pitch}/${v.bearing} z$zoom at $x,$y", 1, over.size)
                // ومكانها على الأرض هو مكانها من العالم
                val t = over[0]
                assertEquals(t.x.toDouble() / (1 shl t.z), cx + t.left / world, 1e-9)
                assertEquals(t.y.toDouble() / (1 shl t.z), cy + t.top / world, 1e-9)
            }
            // الأقرب لوسط الشاشة أولاً
            assertTrue(cells[0].let { 0.0 in it.left..it.left + it.size && 0.0 in it.top..it.top + it.size })
        }
    }

    @Test
    fun linesAreCutBehindTheCamera() {
        val v = Tilt(w, h, MAP_PITCH, 0f)
        val near = Ground(100.0, 200.0)
        val far = Ground(-300.0, -4000.0)
        val whole = v.line(near, far)!!
        assertEquals(near.x to near.y, whole.first.x to whole.first.y)
        assertEquals(far.x to far.y, whole.second.x to whole.second.y)

        // طرف خلف الكاميرا: يُقص قبلها، وما بقي على الخط نفسه
        val behind = Ground(900.0, 60_000.0)
        assertEquals(0f, v.at(behind.x, behind.y).scale, 0f)
        for (cut in listOf(v.line(far, behind)!!.second, v.line(behind, far)!!.first)) {
            assertTrue(v.at(cut.x, cut.y).scale > 0f)
            val cross = (behind.x - far.x) * (cut.y - far.y) - (behind.y - far.y) * (cut.x - far.x)
            assertTrue(abs(cross) / hypot(behind.x - far.x, behind.y - far.y) < 1e-6)
        }
        assertNull(v.line(behind, Ground(0.0, 50_000.0)))
        // بلا ميل لا شيء خلف الكاميرا
        assertNotNull(Tilt(w, h, 0f, 0f).line(behind, Ground(0.0, 50_000.0)))
    }
}
