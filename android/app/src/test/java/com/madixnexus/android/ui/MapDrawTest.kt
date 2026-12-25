package com.madixnexus.android.ui

import androidx.compose.animation.core.exponentialDecay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.madixnexus.android.core.map.worldPx
import com.madixnexus.android.data.MapData
import com.madixnexus.android.data.MapEnd
import com.madixnexus.android.data.MapLink
import com.madixnexus.android.data.MapNode
import com.madixnexus.android.data.MapRouter
import com.madixnexus.android.data.MapSite
import com.madixnexus.android.data.MapSub
import com.madixnexus.android.ui.screens.network.MapCamera
import com.madixnexus.android.ui.screens.network.MapLayer
import com.madixnexus.android.ui.screens.network.MapPaint
import com.madixnexus.android.ui.screens.network.MapStage
import com.madixnexus.android.ui.screens.network.Mark
import com.madixnexus.android.ui.screens.network.Scene
import com.madixnexus.android.ui.screens.network.distanceText
import com.madixnexus.android.ui.screens.network.linkBps
import com.madixnexus.android.ui.screens.network.linkFlow
import com.madixnexus.android.ui.screens.network.toSegment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** عناصر الخريطة ومرور روابطها وكاميرتها، بلا شاشة */
class MapDrawTest {

    private fun router(id: Long, site: Long?, status: String = "online", bps: Long = 0, lat: Double = 31.5, lng: Double = 34.4) =
        MapRouter(id = id, name = "ج$id", siteId = site, status = status, bps = bps, lat = lat, lng = lng)

    private val data = MapData(
        sites = listOf(MapSite(id = 1, name = "أ", lat = 31.5, lng = 34.4), MapSite(id = 2, name = "ب", lat = 31.6, lng = 34.5), MapSite(id = 3, name = "بلا مكان")),
        routers = listOf(router(1, 1), router(2, 1, "offline"), router(3, 1, lat = 31.51, lng = 34.41), router(4, 2, "unknown", lat = 31.6, lng = 34.5)),
        subscribers = listOf(MapSub(id = 9, name = "م", lat = 31.52, lng = 34.42)),
        nodes = listOf(MapNode(id = 5, name = "ر", lat = 31.53, lng = 34.43)),
        links = listOf(MapLink(id = "1", a = MapEnd("site", 1, "أ", 31.5, 34.4), b = MapEnd("site", 2, "ب", 31.6, 34.5))),
    )

    @Test
    fun sceneKeepsWhatHasAPlace() {
        val s = Scene(data)
        assertNull(s.find("site:3"))
        assertEquals(setOf("sub:9", "site:1", "site:2", "node:5", "router:1", "router:2", "router:3", "router:4"), s.marks.map { it.key }.toSet())
        assertNotNull(s.find("link:1"))
        // الموقع أحمر بعدد المنقطع من أجهزته، وبلا حالة برقمها كله
        val a = s.find("site:1") as Mark.Site
        assertEquals(Triple(-1, 2, 1), Triple(a.state, a.here, a.badge))
        val b = s.find("site:2") as Mark.Site
        assertEquals(Triple(0, 1, 1), Triple(b.state, b.here, b.badge))
        assertEquals(3, s.routersAt[1]!!.size)
        assertTrue((s.find("router:1") as Mark.Router).atSite)
        assertFalse((s.find("router:3") as Mark.Router).atSite)
    }

    @Test
    fun devicesUnderTheirSiteAreDrawnOnlyWhenNeeded() {
        val s = Scene(data)
        val under = s.find("router:1")!!
        val alone = s.find("router:3")!!
        val open = MapPaint(emptySet(), labels = true)
        assertFalse(open.shows(under))
        assertTrue(open.shows(alone))
        assertTrue(MapPaint(emptySet(), labels = true, selected = under).shows(under))
        assertTrue(MapPaint(setOf(MapLayer.Sites), labels = true).shows(under))
        assertFalse(MapPaint(setOf(MapLayer.Routers), labels = true, selected = under).shows(under))
        // العنصر الذي يُنقل يُخفى من مكانه القديم
        assertFalse(MapPaint(emptySet(), labels = true, ghost = "site:1").shows(s.find("site:1")!!))
    }

    /** «كل الشبكة» والبطاقة باقية: عن يمين الخريطة والهاتف بالعرض، وأسفلها وهو بالطول */
    @Test
    fun wholeNetworkStaysClearOfAnOpenCard() {
        val marks = Scene(data).marks
        fun fitted(low: Boolean, size: IntSize): MapStage = MapStage(MapCamera(), CoroutineScope(Dispatchers.Unconfined), exponentialDecay(), 1f, low).apply {
            area = size
            top = 60
            cover(true, still = true)
            cam.fit(marks, frame, w, h, tile)
        }
        val side = fitted(low = true, IntSize(860, 400))
        val below = fitted(low = false, IntSize(400, 860))
        for (m in marks) {
            assertTrue("${m.key} بالعرض ${side.at(m)}", side.at(m).x in 0f..side.w - side.side && side.at(m).y in 60f..304f)
            assertTrue("${m.key} بالطول ${below.at(m)}", below.at(m).x in 76f..400f && below.at(m).y in 60f..860 * 0.55f)
        }
        // بلا بطاقة تأخذ الشبكة عرض الشاشة كله
        side.cover(false, still = true)
        assertEquals(side.w - side.pad, side.frame.right, 0.01f)
    }

    @Test
    fun linkTrafficIsTheLowerEnd() {
        val r = listOf(router(1, 1, bps = 30), router(2, 1, bps = 20), router(4, 2, bps = 45))
        fun link(a: MapEnd, b: MapEnd) = MapLink(id = "m1", a = a, b = b)
        assertEquals(45, linkBps(link(MapEnd("site", 1), MapEnd("site", 2)), r))
        assertEquals(20, linkBps(link(MapEnd("site", 1), MapEnd("router", 2)), r))
        // الراوتر بلا قراءة، والموقع بلا أجهزة كذلك
        assertEquals(50, linkBps(link(MapEnd("node", 5), MapEnd("site", 1)), r))
        assertEquals(30, linkBps(link(MapEnd("router", 1), MapEnd("site", 8)), r))
        assertEquals(0, linkBps(link(MapEnd("node", 5), MapEnd("node", 6)), r))
    }

    @Test
    fun flowGetsFasterWithTraffic() {
        assertNull(linkFlow(0, 200f))
        assertNull(linkFlow(1_000_000, 10f))
        val slow = linkFlow(1_000_000, 300f)!!
        val fast = linkFlow(500_000_000, 300f)!!
        assertTrue(fast.ms < slow.ms)
        assertEquals(2, linkFlow(1_000_000, 60f)!!.dots)
        assertEquals(6, linkFlow(1_000_000, 4000f)!!.dots)
    }

    @Test
    fun distanceToSegment() {
        val a = Offset(0f, 0f)
        val b = Offset(10f, 0f)
        assertEquals(3f, toSegment(Offset(5f, 3f), a, b), 1e-4f)
        assertEquals(5f, toSegment(Offset(-3f, 4f), a, b), 1e-4f)
        assertEquals(5f, toSegment(Offset(3f, 4f), a, a), 1e-4f)
        assertEquals("850 م", distanceText(851.0))
        assertEquals("2.4 كم", distanceText(2444.0))
        assertEquals("1 كم", distanceText(996.0))
    }

    @Test
    fun cameraFitsEverythingInItsFrame() {
        val s = Scene(data)
        val w = 1080f
        val h = 2300f
        val tile = 768f
        val frame = Rect(230f, 420f, 960f, 2180f)
        val cam = MapCamera().apply { fit(s.marks, frame, w, h, tile) }
        val world = worldPx(cam.zoom, tile)
        s.marks.forEach { m ->
            val x = (m.x - cam.x) * world + w / 2
            val y = (m.y - cam.y) * world + h / 2
            assertTrue("${m.key} $x,$y", x in 229.0..961.0 && y in 419.0..2181.0)
        }
        // تكبير حول نقطة يُبقيها مكانها
        val before = cam.x + (200 - w / 2) / worldPx(cam.zoom, tile)
        cam.zoomAt(cam.zoom + 2, 200f, 900f, w, h, tile)
        assertEquals(before, cam.x + (200 - w / 2) / worldPx(cam.zoom, tile), 1e-9)
    }
}
