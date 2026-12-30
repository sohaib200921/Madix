package com.madixnexus.desktop.ui

import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.data.UserInfo
import com.madixnexus.desktop.ui.notify.Notices
import com.madixnexus.desktop.ui.widget.WidgetKind
import com.madixnexus.desktop.ui.widget.pageAt
import com.madixnexus.desktop.ui.widget.sizeOf
import com.madixnexus.desktop.ui.widget.spoken
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

/** بطاقات سطح المكتب: ما تعرضه لكل حساب، ومتى تسأل الخادم، وإلى أين يأخذ الضغط على كل جزء منها، وأين تبقى */
class WidgetsTest {
    private val context = Context(Files.createTempDirectory("madix-cards").toFile().apply { deleteOnExit() })
    private val asked = AtomicInteger()
    private val web = MockWebServer()
    private val app = AppContainer(context, PlainVault(), toaster = FakeToaster())
    @Volatile private var body = FULL

    @Before
    fun serve() {
        web.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.url.encodedPath.endsWith("/widget")) asked.incrementAndGet()
                return MockResponse(body = body)
            }
        }
        web.start()
        wait { app.session.load() }
        app.widgets.start()
    }

    @After fun close() = web.close()

    private fun wait(block: suspend () -> Unit) = runBlocking { app.scope.launch { block() }.join() }

    private fun until(what: String, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!ok()) {
            assertTrue(what, System.currentTimeMillis() < end)
            Thread.sleep(5)
        }
    }

    private fun signIn(tenant: String = "galaxy-net", vararg features: String = arrayOf("widget")) = wait {
        app.session.signIn(web.url("/").toString().trimEnd('/'), tenant, "token", UserInfo(id = 1, isOwner = true), NetworkInfo(name = "شبكة النور"), "owner1")
        app.session.updateFeatures(1, features.toSet())
    }

    private val state get() = app.widgets.state.value

    @Test
    fun eachPartOpensItsPage() {
        signIn()
        wait { app.widgets.refresh() }
        assertEquals(408, state.data?.people?.online)
        assertEquals("شبكة النور: 408 متصل الآن", spoken(WidgetKind.Network, state))
        fun at(kind: WidgetKind, large: Boolean, x: Float, y: Float) = sizeOf(kind, large).let { pageAt(kind, state, it, DpOffset(it.width * x, it.height * y)) }
        assertEquals(Notices.PAGE_SESSIONS, at(WidgetKind.Network, false, 0.8f, 0.6f))
        assertEquals(Notices.PAGE_SALES, at(WidgetKind.Network, false, 0.1f, 0.4f))
        assertEquals(Notices.PAGE_ROUTERS, at(WidgetKind.Network, false, 0.1f, 0.9f))
        assertEquals(Notices.PAGE_SESSIONS, at(WidgetKind.Network, true, 0.5f, 0.5f))
        // الكبيرة: المبيعات يمين الأسفل والأجهزة يساره
        assertEquals(Notices.PAGE_SALES, at(WidgetKind.Network, true, 0.9f, 0.95f))
        assertEquals(Notices.PAGE_ROUTERS, at(WidgetKind.Network, true, 0.1f, 0.95f))
        for (large in listOf(false, true)) {
            assertEquals(Notices.PAGE_SALES, at(WidgetKind.Sales, large, 0.5f, 0.5f))
            assertEquals(Notices.PAGE_ROUTERS, at(WidgetKind.Devices, large, 0.5f, 0.5f))
        }
    }

    @Test
    fun onlyWhatTheAccountMaySee() {
        body = """{"ok":true,"network":"شبكة النور","people":{"online":7,"hotspot":7,"ppp":0,"day":[]},"devices":null,"sales":null}"""
        signIn()
        wait { app.widgets.refresh() }
        val size = sizeOf(WidgetKind.Network, false)
        assertEquals(Notices.PAGE_SESSIONS, pageAt(WidgetKind.Network, state, size, DpOffset(10.dp, 170.dp)))
        body = """{"ok":true,"network":"شبكة النور","people":null,"devices":{"total":2,"online":2,"down":[]},"sales":null}"""
        wait { app.widgets.refresh() }
        assertNull(pageAt(WidgetKind.Network, state, size, DpOffset(340.dp, 20.dp)))
    }

    @Test
    fun asksOnlyWhileACardIsShown() {
        signIn()
        Thread.sleep(300)
        assertEquals(0, asked.get())
        app.widgets.add(WidgetKind.Sales)
        until("asked") { asked.get() == 1 && state.data != null }
        // خادم أقدم لا يعرف البطاقات
        signIn("nour-net", "push")
        until("other account") { !state.supported }
        val before = asked.get()
        wait { app.widgets.refresh() }
        assertEquals(before, asked.get())
        assertNull(state.data)
    }

    @Test
    fun numbersStayWithoutAConnectionAndLeaveWithTheAccount() {
        signIn()
        wait { app.widgets.refresh() }
        body = "<html>"
        wait { app.widgets.refresh() }
        assertTrue(state.stale)
        assertEquals(408, state.data?.people?.online)
        // حساب آخر لا يرى أرقام الذي قبله، ولا تبقى بعد الخروج
        signIn("nour-net")
        until("other account") { state.data == null }
        wait { app.session.signOut() }
        until("signed out") { !state.signedIn }
        assertEquals("المبيعات اليوم: سجّل الدخول".substringAfter(':'), spoken(WidgetKind.Sales, state).substringAfter(':'))
        assertFalse(context.filesDir.resolve("widgets.json").exists())
    }

    @Test
    fun placesAreKept() {
        app.widgets.add(WidgetKind.Network, large = true)
        app.widgets.add(WidgetKind.Network)
        app.widgets.add(WidgetKind.Sales)
        assertEquals(listOf(WidgetKind.Network, WidgetKind.Sales), app.widgets.placed.value.map { it.kind })
        assertTrue(app.widgets.placed.value.all { it.fresh })
        // شاشة ثانية يسار الأولى: مكانها بالسالب
        app.widgets.change(WidgetKind.Sales) { it.copy(x = -412.5f, y = 80f, top = true) }
        val again = AppContainer(Context(context.home), PlainVault(), toaster = FakeToaster()).widgets.placed.value.associateBy { it.kind }
        assertTrue(again.getValue(WidgetKind.Network).let { it.fresh && it.large && !it.top })
        assertTrue(again.getValue(WidgetKind.Sales).let { it.x == -412.5f && it.y == 80f && it.top })
        app.widgets.remove(WidgetKind.Network)
        assertFalse(app.widgets.has(WidgetKind.Network))
    }

    private companion object {
        const val FULL = """{"ok":true,"time":1,"network":"شبكة النور","people":{"online":408,"hotspot":312,"ppp":96,"day":[{"hour":"10","value":300},{"hour":"11","value":350},{"hour":"12","value":408}]},"devices":{"total":7,"online":6,"down":[{"name":"الرمال","since":null}]},"sales":{"total":1250.5,"count":42,"currency":"₪"}}"""
    }
}
