package com.madixnexus.android.ui

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.KeyResult
import com.madixnexus.android.core.Passkeys
import com.madixnexus.android.core.obj
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.str
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.screens.auth.LoginScreen
import com.madixnexus.android.ui.screens.settings.PasskeysScreen
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** مفتاح المرور: دخول هاتف جديد به، وإنشاؤه من الإعدادات، وحذفه من الحساب ومن الهاتف */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ar-w412dp-h915dp-xhdpi", application = android.app.Application::class)
class PasskeyTest {

    private val compose = createAndroidComposeRule<FragmentActivity>()

    /** نافذة الهاتف تُفتح من نشاط بصمة التطبيق، وليس في بيان الاختبارات */
    @get:Rule val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val _ = shadowOf(context.packageManager).addActivityIfNotPresent(ComponentName(context, FragmentActivity::class.java))
        }
    }).around(compose)

    /** نافذة الهاتف: ما يُطلب منها وما تجيب به */
    private class Phone(override val supported: Boolean = true) : Passkeys {
        var answer: KeyResult = KeyResult.None
        val asked = mutableListOf<String>()
        override suspend fun create(activity: Activity, options: String) = answer.also { asked += "create $options" }
        override suspend fun get(activity: Activity, options: String, quiet: Boolean) = answer.also { asked += (if (quiet) "quiet " else "get ") + options }
        override suspend fun forget(options: String, credentialId: String) { asked += "forget $credentialId" }
        override suspend fun keepOnly(accepted: String) { asked += "keep $accepted" }
    }

    private val server = MockWebServer()
    private val sent = mutableListOf<Pair<String, JsonObject>>()
    private var phone = Phone()
    private lateinit var app: AppContainer
    @Volatile private var features = """["passkeys"]"""
    @Volatile private var keys = "[]"
    @Volatile private var login = 200 to """{"ok":true,"token":"t1","tenant":"galaxy-net","user":{"id":4,"name":"مدير النظام","username":"admin"},"network":{"name":"شبكة النور"}}"""

    private fun json(code: Int, body: String) = MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    @Before
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath.substringAfter("/api/app/v1/")
                if (request.method == "POST") synchronized(sent) { sent += request.url.encodedPath to AppJson.parseToJsonElement(request.body!!.utf8()).jsonObject }
                return when (path) {
                    "info" -> json(200, """{"ok":true,"api":3,"features":$features}""")
                    "passkey/request" -> json(200, """{"ok":true,"flow":"f1","options":{"challenge":"abc","rpId":"madix.org"}}""")
                    "passkey/login" -> json(login.first, login.second)
                    "account" -> json(200, """{"ok":true,"passkeys":$keys}""")
                    "account/passkeys/options" -> if ("صحيحة" in sent.last().second.str("password").orEmpty()) json(200, """{"ok":true,"flow":"f2","options":{"challenge":"xyz"}}""")
                    else json(422, """{"ok":false,"message":"كلمة المرور غير صحيحة."}""")
                    "account/passkeys" -> { keys = KEY; json(200, """{"ok":true,"id":3}""") }
                    "account/passkeys/3/delete" -> { keys = "[]"; json(200, """{"ok":true,"message":"تم","signal":{"rpId":"madix.org","userId":"u","allAcceptedCredentialIds":[]}}""") }
                    else -> json(404, """{"ok":false}""")
                }
            }
        }
        server.start()
    }

    @After fun stop() = server.close()

    private fun open(signedIn: Boolean = false) {
        val address = server.url("/").toString().trimEnd('/')
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault(), phone)
        runBlocking {
            app.session.load()
            app.session.signOut()
            app.session.setServer(address)
            app.session.setLoginLang("ar")
            if (signedIn) app.session.signIn(address, "galaxy-net", "token", UserInfo(id = 4, username = "admin"), NetworkInfo(name = "شبكة النور"), "admin")
        }
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController()) { MadixTheme { if (signedIn) PasskeysScreen() else LoginScreen() } }
        }
        compose.waitForIdle()
    }

    private fun until(what: String, ok: () -> Boolean) = compose.waitUntil(what, 10_000, ok)
    private fun await(text: String) = until(text) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun touch() = compose.onNodeWithContentDescription("الدخول بالبصمة").performScrollTo().performClick()

    @Test
    fun aNewPhoneSignsInByItself() {
        phone.answer = KeyResult.Ok("""{"id":"k9","rawId":"k9","response":{"userHandle":"u"}}""")
        open()
        until("signed in") { app.session.current.signedIn }
        assertEquals("""quiet {"challenge":"abc","rpId":"madix.org"}""", phone.asked.single())
        val (path, body) = sent.last { it.first.endsWith("passkey/login") }
        assertEquals("/api/app/v1/passkey/login", path)
        assertEquals("f1", body.str("flow"))
        assertEquals("k9", body.obj("credential")?.str("id"))
        assertEquals("galaxy-net", app.session.current.tenant)
        assertEquals("admin", app.session.current.lastUsername)
    }

    @Test
    fun nothingShowsWithoutAKeyUntilItIsAsked() {
        open()
        until("offered quietly") { phone.asked.size == 1 }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("لا يوجد مفتاح مرور", substring = true).fetchSemanticsNodes().isEmpty())
        touch()
        await("لا يوجد مفتاح مرور على هذا الهاتف")
        assertEquals(listOf("quiet", "get"), phone.asked.map { it.substringBefore(' ') })
        // ألغى المستخدم نافذة الهاتف: لا رسالة ولا انتظار
        phone.answer = KeyResult.Cancelled
        touch()
        until("asked again") { phone.asked.size == 3 }
        until("free") { compose.onAllNodesWithText("لا يوجد مفتاح مرور", substring = true).fetchSemanticsNodes().isEmpty() }
        phone.answer = KeyResult.Error("حدّث خدمات Google Play على الهاتف ثم حاول مرة أخرى.")
        touch()
        await("حدّث خدمات Google Play")
        assertFalse(app.session.current.signedIn)
    }

    @Test
    fun aDeletedKeyLeavesThePhoneToo() {
        login = 422 to """{"ok":false,"gone":true,"message":"هذا المفتاح لم يعد مرتبطاً بالحساب. سجّل الدخول بكلمة المرور."}"""
        phone.answer = KeyResult.Ok("""{"id":"k9"}""")
        open()
        await("هذا المفتاح لم يعد مرتبطاً بالحساب")
        assertEquals("forget k9", phone.asked.last())
        assertFalse(app.session.current.signedIn)
    }

    @Test
    fun noButtonWhereItCannotWork() {
        features = """["cards_admin"]"""
        open()
        until("info") { server.requestCount > 0 }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("الدخول بالبصمة").assertDoesNotExist()
        assertTrue(phone.asked.isEmpty())
    }

    @Test
    fun anOldPhoneHasNoButton() {
        phone = Phone(supported = false)
        open()
        until("info") { server.requestCount > 0 }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("الدخول بالبصمة").assertDoesNotExist()
        assertTrue(phone.asked.isEmpty())
    }

    @Test
    fun makesAKeyAfterThePasswordAndDeletesIt() {
        open(signedIn = true)
        await("غير مفعّل")
        compose.onNodeWithText("تفعيل").performClick()
        await("كلمة المرور")
        fun password(p: String) {
            compose.onNode(hasSetTextAction()).performTextInput(p)
            compose.onAllNodesWithText("تفعيل").let { it[it.fetchSemanticsNodes().lastIndex] }.performClick()
        }
        password("خطأ")
        await("كلمة المرور غير صحيحة.")
        assertTrue(phone.asked.isEmpty())
        // نافذة الهاتف أُلغيت: تبقى نافذة كلمة المرور للمحاولة مرة أخرى
        phone.answer = KeyResult.Cancelled
        password(" صحيحة")
        until("cancelled") { phone.asked.size == 1 }
        phone.answer = KeyResult.Ok("""{"id":"k1","response":{}}""")
        compose.waitForIdle()
        compose.onAllNodesWithText("تفعيل").let { it[it.fetchSemanticsNodes().lastIndex] }.performClick()
        await("هاتف التجربة")
        assertEquals("""create {"challenge":"xyz"}""", phone.asked.last())
        val body = sent.last { it.first.endsWith("/account/passkeys") }.second
        assertEquals("f2", body.str("flow"))
        assertEquals("k1", body.obj("credential")?.str("id"))
        await("ينتقل مع حسابك")
        compose.onNodeWithContentDescription("حذف").performScrollTo().performClick()
        await("حذف مفتاح المرور؟")
        compose.onNodeWithText("حذف").performClick()
        await("غير مفعّل")
        assertEquals("""keep {"rpId":"madix.org","userId":"u","allAcceptedCredentialIds":[]}""", phone.asked.last())
    }

    private companion object {
        const val KEY = """[{"id":3,"name":"هاتف التجربة","synced":true,"created_at":"2026-12-26 10:00:00","last_used_at":null}]"""
    }
}
