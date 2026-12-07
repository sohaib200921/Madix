package com.madixnexus.android.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.store.PlainVault
import kotlinx.coroutines.runBlocking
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
}
