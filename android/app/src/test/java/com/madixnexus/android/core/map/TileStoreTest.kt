package com.madixnexus.android.core.map

import android.graphics.Bitmap
import android.os.Looper
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Request
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

/** عميل البلاطات ومخزنها مقابل خادم محلي: التعريف بالتطبيق بلا رمز دخول، والحفظ أسبوعاً، والطلب مرة واحدة، والإلغاء */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TileStoreTest {

    private val server = MockWebServer()
    private val dir = Files.createTempDirectory("tiles").toFile()

    /** مسارات الطلبات التي وصلت للخادم */
    private val hits = CopyOnWriteArrayList<String>()

    private fun served(path: String) = hits.count { it == path }

    @After
    fun close() {
        server.close()
        dir.deleteRecursively()
    }

    private fun png(): Buffer {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFF2EFE9.toInt()) }
        return Buffer().write(ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray())
    }

    private fun serve(block: (RecordedRequest) -> MockResponse) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                hits += request.target
                return block(request)
            }
        }
        server.start()
    }

    /** ينتظر الردود وتنفيذها على الخيط الرئيسي */
    private fun TileStore.await() {
        val end = System.currentTimeMillis() + 10_000
        while (pending > 0 && System.currentTimeMillis() < end) {
            Thread.sleep(20)
            shadowOf(Looper.getMainLooper()).idle()
        }
        assertEquals(0, pending)
    }

    @Test
    fun clientIdentifiesTheAppAndKeepsTilesAWeek() {
        serve { MockResponse.Builder().addHeader("Cache-Control", "max-age=60").addHeader("Content-Type", "image/png").body(png()).build() }
        val client = TileStore.client(dir, "MadixNexus/test (Android)")
        val url = server.url("/12/2431/1663.png")
        client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            assertEquals(200, r.code)
            assertTrue(r.body.bytes().isNotEmpty())
            assertEquals(7 * 24 * 3600, r.cacheControl.maxAgeSeconds)
        }
        val sent = server.takeRequest()
        assertEquals("MadixNexus/test (Android)", sent.headers["User-Agent"])
        // عميل منفصل عن عميل الخادم: لا يحمل رمز الدخول
        assertNull(sent.headers["Authorization"])
        // المرة الثانية من القرص بلا شبكة، ولو قالت الخوادم دقيقة واحدة
        client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            assertEquals(200, r.code)
            assertTrue(r.body.bytes().isNotEmpty())
            assertNotNull(r.cacheResponse)
            assertNull(r.networkResponse)
        }
        assertEquals(1, server.requestCount)
    }

    @Test
    fun storeFetchesOnceRemembersFailuresAndCancelsOffscreen() {
        serve { r ->
            when {
                r.target.startsWith("/slow") -> MockResponse.Builder().headersDelay(5, TimeUnit.SECONDS).body(png()).build()
                r.target.startsWith("/missing") -> MockResponse.Builder().code(404).build()
                else -> MockResponse.Builder().addHeader("Content-Type", "image/png").body(png()).build()
            }
        }
        val store = TileStore(TileStore.client(dir, "MadixNexus/test"))
        val a = server.url("/3/1/2.png").toString()
        val b = server.url("/3/2/2.png").toString()
        val missing = server.url("/missing/3/0/0.png").toString()
        store.want(listOf(a, b, missing))
        assertEquals(3, store.pending)
        // طلبها مرة أخرى قبل وصولها لا يكررها
        store.want(listOf(a, b, missing))
        assertEquals(3, store.pending)
        store.await()
        assertEquals(256, store[a]?.width)
        assertNotNull(store[b])
        assertNull(store[missing])
        assertEquals(2, store.version)
        // الفاشلة جُرّبت من القرص بلا شبكة
        assertEquals(3, server.requestCount)

        // الموجود لا يُطلب، والفاشل لا يُعاد قبل مهلته
        store.want(listOf(a, b, missing))
        assertEquals(0, store.pending)
        assertEquals(3, server.requestCount)

        // ما خرج من الشاشة يُلغى طلبه، ووصوله بعد الإلغاء لا يُحسب.
        // قد يصل الطلب للخادم قبل الإلغاء أو لا يصل، فالعدّ بعده لكل مسار وحده
        val slow = server.url("/slow/3/3/3.png").toString()
        store.want(listOf(slow))
        assertEquals(1, store.pending)
        store.want(emptyList())
        assertEquals(0, store.pending)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(store[slow])
        assertEquals(2, store.version)

        // بعد مغادرة الخريطة تُنسى الأخطاء فتُطلب من جديد، والموجود لا يُطلب
        store.release()
        store.want(listOf(missing))
        assertEquals(1, store.pending)
        store.await()
        assertEquals(2, served("/missing/3/0/0.png"))
        assertEquals(1, served("/3/1/2.png"))
        assertEquals(1, served("/3/2/2.png"))
    }
}
