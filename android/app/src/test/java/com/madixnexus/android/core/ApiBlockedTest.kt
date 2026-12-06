package com.madixnexus.android.core

import com.madixnexus.android.core.net.ApiClient
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.Endpoint
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** رد الخادم بأن الحساب كله متوقف يصل إلى التطبيق مع سببه، ولا يُخلط برفض الصلاحية العادي */
class ApiBlockedTest {

    private fun json(code: Int, body: String) = MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    @Test
    fun stoppedAccountReachesTheHandlerWithItsReason() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(
                json(
                    403,
                    """{"ok":false,"message":"الحساب موقوف","blocked":true,"title":"الحساب موقوف","reason":"لتفعيل حسابك تواصل معنا.","severe":true,"whatsapp":"https://wa.me/970000000000"}""",
                ),
            )
            server.enqueue(json(403, """{"ok":false,"message":"لا تملك صلاحية لهذا الإجراء."}"""))
            server.start()
            val api = ApiClient { Endpoint(server.url("/").toString(), "galaxy-net", "token") }
            var seen: JsonObject? = null
            api.onBlocked = { seen = it }

            val stopped = runCatching { api.get("me") }.exceptionOrNull() as ApiException
            assertTrue(stopped.blocked)
            assertEquals("الحساب موقوف", seen?.str("title"))
            assertEquals("لتفعيل حسابك تواصل معنا.", seen?.str("reason"))
            assertTrue(seen?.bool("severe") == true)
            assertEquals("https://wa.me/970000000000", seen?.str("whatsapp"))

            seen = null
            val denied = runCatching { api.get("me") }.exceptionOrNull() as ApiException
            assertFalse(denied.blocked)
            assertEquals(403, denied.status)
            assertNull(seen)
        } finally {
            server.close()
        }
    }
}
