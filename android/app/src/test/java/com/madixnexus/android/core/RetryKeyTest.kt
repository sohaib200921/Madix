package com.madixnexus.android.core

import com.madixnexus.android.core.net.ApiClient
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.Endpoint
import com.madixnexus.android.core.net.OfflineException
import com.madixnexus.android.core.net.Upload
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** أمر ضاع رده بانقطاع النت يُعاد بمفتاحه نفسه، فلا يُنفّذ مرتين على الخادم؛ وكل أمر غيره بمفتاح جديد */
class RetryKeyTest {

    private val server = MockWebServer()
    private lateinit var api: ApiClient

    @Before
    fun start() {
        server.start()
        api = ApiClient { Endpoint(server.url("/").toString(), "galaxy-net", "token") }
    }

    @After
    fun stop() = server.close()

    private fun json(code: Int, body: String) = MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    /** الخادم استلم الطلب كاملاً ثم انقطع الاتصال قبل الرد */
    private fun lost() = MockResponse.Builder().onResponseStart(SocketEffect.CloseSocket()).build()

    private fun key(): String = server.takeRequest().headers["Idempotency-Key"].orEmpty()

    private suspend fun offline(block: suspend () -> Unit) = assertTrue(runCatching { block() }.exceptionOrNull() is OfflineException)

    @Test
    fun lostCommandIsRepeatedWithTheSameKey() = runBlocking<Unit> {
        val sale = mapOf("distributor_id" to 3, "quantity" to 20)
        server.enqueue(lost())
        server.enqueue(json(200, """{"ok":true,"message":"تم البيع."}"""))
        server.enqueue(json(200, """{"ok":true,"message":"تم البيع."}"""))
        offline { api.post("sales", sale) }
        api.post("sales", sale)
        api.post("sales", sale)
        val first = key()
        assertTrue(first.length >= 16)
        assertEquals(first, key())
        // وصل الرد: البيع التالي المطابق بيع جديد
        assertNotEquals(first, key())
    }

    @Test
    fun anotherCommandGetsItsOwnKey() = runBlocking<Unit> {
        server.enqueue(lost())
        server.enqueue(json(200, """{"ok":true}"""))
        server.enqueue(json(200, """{"ok":true}"""))
        offline { api.post("sales", mapOf("quantity" to 20)) }
        api.post("sales", mapOf("quantity" to 21))
        api.post("sales/7/void", mapOf("quantity" to 20))
        assertEquals(3, setOf(key(), key(), key()).size)
    }

    @Test
    fun commandStillRunningOnTheServerKeepsItsKey() = runBlocking<Unit> {
        server.enqueue(lost())
        server.enqueue(json(409, """{"ok":false,"pending":true,"message":"هذا الطلب أُرسل من قبل وما زال قيد التنفيذ."}"""))
        server.enqueue(json(200, """{"ok":true}"""))
        offline { api.post("sales", mapOf("quantity" to 5)) }
        assertEquals(409, (runCatching { api.post("sales", mapOf("quantity" to 5)) }.exceptionOrNull() as ApiException).status)
        api.post("sales", mapOf("quantity" to 5))
        assertEquals(1, setOf(key(), key(), key()).size)
    }

    @Test
    fun uploadsFollowTheSameRule() = runBlocking<Unit> {
        fun photo(last: Byte) = listOf(Upload("photo", "a.jpg", "image/jpeg", byteArrayOf(1, 2, last)))
        server.enqueue(lost())
        server.enqueue(json(200, """{"ok":true}"""))
        server.enqueue(json(200, """{"ok":true}"""))
        offline { api.upload("maintenance/1/report", listOf("note" to "تم"), photo(3)) }
        api.upload("maintenance/1/report", listOf("note" to "تم"), photo(3))
        api.upload("maintenance/1/report", listOf("note" to "تم"), photo(4))
        val first = key()
        assertEquals(first, key())
        assertNotEquals(first, key())
    }
}
