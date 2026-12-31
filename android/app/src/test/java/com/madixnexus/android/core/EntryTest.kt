package com.madixnexus.android.core

import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.store.PlainVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

/** ميزات الخادم معروفة مع أول لحظة من الدخول: لوحة التحكم كانت تُفتح قبلها فلا تطلب تفاصيلها */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class EntryTest {
    private val server = MockWebServer()
    private val asked = CopyOnWriteArrayList<String>()
    @Volatile private var info = 200

    private fun json(code: Int, body: String) = MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    @Before
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath
                asked += "$path ${request.headers["Authorization"].orEmpty()}".trim()
                return when (path.substringAfter("/v1/")) {
                    "login" -> json(200, """{"ok":true,"token":"t1","tenant":"galaxy-net","user":{"id":4,"name":"مدير النظام","username":"admin"},"network":{"name":"شبكة النور"}}""")
                    "info" -> json(info, """{"ok":true,"api":3,"features":["dash_details","lines"]}""")
                    else -> json(404, """{"ok":false}""")
                }
            }
        }
        server.start()
    }

    @After fun stop() = server.close()

    /** أول حالة يراها التطبيق بعد نجاح الدخول */
    private fun enter() = runBlocking {
        val app = AppContainer(ApplicationProvider.getApplicationContext(), PlainVault())
        app.session.load()
        app.session.signOut()
        app.session.updateFeatures(0, emptySet())
        val first = async(Dispatchers.Unconfined) { app.session.state.first { it.signedIn } }
        assertEquals(LoginOutcome.Success, app.auth.login(server.url("/").toString(), "admin", "secret"))
        first.await()
    }

    @Test
    fun theFeaturesAreKnownWithTheFirstPage() {
        val s = enter()
        assertTrue(s.has("dash_details"))
        assertTrue(s.has("lines"))
        // تُسأل شبكة المستخدم نفسها وبرمزه
        assertEquals("/galaxy-net/api/app/v1/info Bearer t1", asked.last())
    }

    @Test
    fun aServerThatDoesNotAnswerDoesNotKeepAnyoneOut() {
        info = 500
        assertTrue(enter().signedIn)
    }
}
