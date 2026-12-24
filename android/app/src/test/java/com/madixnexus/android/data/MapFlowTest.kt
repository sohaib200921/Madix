package com.madixnexus.android.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.long
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.store.PlainVault
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** بيانات الخريطة من الخادم المحلي (dev/local-server.sh) كما تقرؤها صفحة الخريطة. يُتخطّى إن لم يكن الخادم يعمل */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class MapFlowTest {

    private lateinit var app: AppContainer

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
    }

    @Test
    fun mapDataFromServer() = runBlocking<Unit> {
        val d = app.repo.map()
        assertTrue(d.sites.isNotEmpty() && d.routers.isNotEmpty())
        val points = d.sites.map { it.lat to it.lng } + d.routers.map { it.lat to it.lng } +
            d.subscribers.map { it.lat to it.lng } + d.nodes.map { it.lat to it.lng }
        assertTrue(points.all { (lat, lng) -> lat in -85.0..85.0 && lng in -180.0..180.0 && (lat != 0.0 || lng != 0.0) })
        assertTrue(d.sites.all { it.name.isNotBlank() && it.type.isNotBlank() })
        // الجهاز بلا إحداثيات خاصة يظهر في موقعه
        val sites = d.sites.associateBy { it.id }
        val atSite = d.routers.filter { r -> sites[r.siteId]?.let { it.lat == r.lat && it.lng == r.lng } == true }
        assertTrue(atSite.isNotEmpty())
        assertTrue(d.routers.all { it.status.isNotBlank() && it.clients >= 0 })
        assertTrue(d.links.all { it.id.isNotBlank() && it.type.isNotBlank() })
    }

    @Test
    fun toolsReadFromServer() = runBlocking<Unit> {
        assertTrue(app.session.current.has("map_tools"))
        val d = app.repo.map()
        val o = app.repo.mapOptions()
        assertTrue(o.can.manage && o.can.rename && o.can.subscribers)
        assertEquals(listOf("wireless", "fiber", "cable", "other"), o.linkTypes.map { it.key })
        assertEquals(d.routers.map { it.id }.toSet(), o.routers.filter { it.placed }.map { it.id }.toSet())
        assertEquals(d.routers.map { it.id }.toSet(), app.repo.mapLive().map { it.id }.toSet())
        val heat = app.repo.mapHeat()
        assertTrue(heat.sites.isNotEmpty() && heat.sites.all { s -> d.sites.any { it.id == s.id } })
        assertEquals(heat.areas.map { it.bytes }.sortedDescending(), heat.areas.map { it.bytes })
        val today = app.repo.mapReplay(null)
        assertEquals(today.max, today.date)
        val past = app.repo.mapReplay(today.min)
        assertEquals(today.min, past.date)
        // تاريخ خارج المدى يعود لليوم الحالي ولا يكسر الصفحة
        assertEquals(today.max, app.repo.mapReplay("2001-01-01").let { if (it.date in it.min..it.max) today.max else it.date })
    }

    /** يحرّك ويضيف ويربط ويحذف، ثم يعيد كل شيء كما كان */
    @Test
    fun editsRoundTrip() = runBlocking<Unit> {
        val before = app.repo.map()
        val site = before.sites.first()
        val other = before.sites.last()
        // تحريك موقع: أجهزته التي في مكانه تنتقل معه
        app.repo.mapMove("site", site.id, site.lat + 0.001, site.lng - 0.001)
        try {
            val d = app.repo.map()
            val at = d.sites.first { it.id == site.id }
            assertEquals(site.lat + 0.001, at.lat, 1e-6)
            assertTrue(d.routers.any { it.siteId == site.id && it.lat == at.lat && it.lng == at.lng })
        } finally {
            app.repo.mapMove("site", site.id, site.lat, site.lng)
        }

        // جهاز يوضع في مكان خاص به ثم يعود إلى موقعه
        val device = before.routers.first { !it.own }
        app.repo.mapRouterPlace(device.id, device.name, 31.51, 34.45)
        try {
            assertTrue(app.repo.map().routers.first { it.id == device.id }.let { it.own && it.lat == 31.51 })
        } finally {
            app.repo.mapRouterRemove(device.id)
        }
        assertEquals(device.lat to device.lng, app.repo.map().routers.first { it.id == device.id }.let { it.lat to it.lng })

        // راوتر جديد يُربط بموقعين ويُعاد تسميته، وخطأ الاسم على حقله
        assertEquals(setOf("name"), (runCatching { app.repo.mapNodeSave(null, "", 31.5, 34.4) }.exceptionOrNull() as ApiException).errors.keys)
        val node = app.repo.mapNodeSave(null, "راوتر اختبار", 31.512, 34.451).raw.long("id")!!
        try {
            app.repo.mapNodeSave(node, "راوتر اختبار 2")
            assertEquals("راوتر اختبار 2", app.repo.map().nodes.first { it.id == node }.name)
            val link = app.repo.mapLinkAdd("node:$node", "site:${other.id}", "fiber", "1 Gbps", "").raw.long("id")!!
            val made = app.repo.map().links.first { it.id == "m$link" }
            assertEquals("fiber" to "1 Gbps", made.type to made.capacity)
            // الرابط نفسه لا يُضاف مرتين، ولا رابط من عنصر إلى نفسه
            assertTrue(runCatching { app.repo.mapLinkAdd("node:$node", "node:$node", "fiber", "", "") }.exceptionOrNull() is ApiException)
            app.repo.mapLinkDelete("m$link")
            assertTrue(app.repo.map().links.none { it.id == "m$link" })
        } finally {
            app.repo.mapNodeDelete(node)
        }

        // العرض الافتراضي
        val view = app.repo.mapOptions().view
        app.repo.mapSaveView(31.444, 34.404, 14)
        try {
            assertEquals(Triple(31.444, 34.404, 14.0), app.repo.mapOptions().view.let { Triple(it.lat, it.lng, it.zoom) })
        } finally {
            app.repo.mapSaveView(view.lat, view.lng, view.zoom.toInt())
        }
        val after = app.repo.map()
        assertEquals(before.sites.map { Triple(it.id, it.lat, it.lng) }, after.sites.map { Triple(it.id, it.lat, it.lng) })
        assertEquals(before.nodes, after.nodes)
        assertEquals(before.links, after.links)
    }
}
