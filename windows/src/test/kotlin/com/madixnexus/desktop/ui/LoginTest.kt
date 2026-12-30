package com.madixnexus.desktop.ui

import com.madixnexus.desktop.TestContext
import com.madixnexus.desktop.compat.BackDispatcher
import com.madixnexus.desktop.compat.LocalBack
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.core.AppJson
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.ui.screens.auth.LoginScreen
import com.madixnexus.desktop.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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

/** الدخول كما يرد الخادم: كلمة خطأ، ثم اختيار الشبكة، ثم رمز التحقق، ثم الجلسة */
@Window(412, 915)
class LoginTest {

    @get:Rule val compose = WindowRule()

    private val server = MockWebServer()
    private val sent = mutableListOf<Map<String, String?>>()
    private lateinit var app: AppContainer
    private lateinit var back: BackDispatcher

    private fun json(code: Int, body: String) = MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    /** صاحب شبكتين، والثانية محمية بخطوتين */
    private fun login(form: Map<String, String?>): MockResponse = when {
        form["password"] != "صحيحة 1" -> json(422, """{"ok":false,"message":"اسم المستخدم أو كلمة المرور غير صحيحة."}""")
        form["tenant"] == null -> json(
            200,
            """{"ok":false,"choose":true,"message":"اختر الشبكة.","networks":[
                {"slug":"north-net","name":"شبكة الشمال","usable":true,"owner":true},{"slug":"south-net","name":"شبكة الجنوب","usable":true,"owner":false}]}""",
        )
        form["code"] == null -> json(422, """{"ok":false,"two_factor":true,"message":"اكتب رمز تطبيق المصادقة (6 أرقام) مباشرة بعد كلمة المرور."}""")
        form["code"] != "123456" -> json(422, """{"ok":false,"two_factor":true,"message":"رمز التحقق غير صحيح."}""")
        else -> json(200, """{"ok":true,"token":"t1","tenant":"south-net","user":{"id":4,"name":"مدير النظام","username":"admin"},"network":{"name":"شبكة الجنوب"}}""")
    }

    @Before
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when {
                request.url.encodedPath.endsWith("/login") -> {
                    val form = AppJson.parseToJsonElement(request.body!!.utf8()).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.content.takeIf { it != "null" } }
                    synchronized(sent) { sent += form }
                    login(form)
                }
                request.url.encodedPath.endsWith("/info") -> json(200, """{"ok":true,"api":3,"features":["cards_admin"]}""")
                else -> json(404, """{"ok":false}""")
            }
        }
        server.start()
        app = AppContainer(TestContext.app, PlainVault())
        runBlocking {
            app.session.load()
            app.session.signOut()
            app.session.setServer(server.url("/").toString().trimEnd('/'))
            app.session.setLoginLang("ar")
        }
    }

    @After
    fun stop() = server.close()

    private fun show() {
        compose.setContent {
            back = LocalBack.current
            CompositionLocalProvider(LocalApp provides app) { MadixTheme { LoginScreen() } }
        }
        compose.waitForIdle()
    }

    private fun await(text: String) = compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    /** بدل ما فيه لا بعده: اسم المستخدم يأتي مكتوباً من آخر دخول، ولو كان في اختبار آخر من العملية نفسها */
    private fun type(field: Int, text: String) = compose.onAllNodes(hasSetTextAction())[field].performTextReplacement(text)

    private fun signIn(password: String) {
        type(1, password)
        compose.onNodeWithText("تسجيل الدخول").performScrollTo().performClick()
    }

    /** النموذج أطول من الشاشة: الصفحة تتمرّر إليه كاملاً، ولا ينضغط زره ولا حقوله على ما بقي منها */
    private fun formKeepsItsSize() {
        show()
        type(0, "admin")
        signIn("خطأ")
        await("اسم المستخدم أو كلمة المرور غير صحيحة.")
        listOf("تسجيل الدخول", "تذكّرني", "أنشئ حسابًا جديدًا").forEach { compose.onNodeWithText(it, substring = true).performScrollTo().assertIsDisplayed() }
        val button = compose.onNodeWithText("تسجيل الدخول").getUnclippedBoundsInRoot()
        assertTrue("زر الدخول ${button.height}", button.height >= 48.dp)
        val fields = compose.onAllNodes(hasSetTextAction())
        repeat(2) { fields[it].performScrollTo().assertIsDisplayed() }
    }

    @Test
    @Window(480, 420)
    fun signsInInASmallWindow() = formKeepsItsSize()

    @Test
    fun wrongPasswordThenNetworkThenCode() {
        show()
        // حقل فارغ لا يصل إلى الخادم
        compose.onNodeWithText("تسجيل الدخول").performClick()
        compose.waitForIdle()
        assertEquals(0, sent.size)

        type(0, "admin")
        signIn("خطأ")
        await("اسم المستخدم أو كلمة المرور غير صحيحة.")
        assertFalse(app.session.current.signedIn)

        // الرسالة تزول مع الكتابة، ثم الشبكتان
        compose.onAllNodes(hasSetTextAction())[1].performTextClearance()
        signIn("صحيحة 1")
        await("شبكة الجنوب")
        compose.onNodeWithText("شبكة الشمال").assertIsDisplayed()
        compose.onNodeWithText("شبكة الجنوب").performClick()

        // رمز التحقق في حقله: نص الشاشة لا نص الخادم المكتوب للتطبيقات القديمة
        await("الرمز المكوّن من ستة أرقام في تطبيق المصادقة")
        compose.onNodeWithText("مباشرة بعد كلمة المرور", substring = true).assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("000000")
        await("رمز التحقق غير صحيح.")
        compose.onNode(hasSetTextAction()).performTextInput("١٢٣٤٥٦")
        // أقسام الخادم تصل بعد الجلسة مباشرة
        compose.waitUntil(10_000) { app.session.current.has("cards_admin") }

        assertEquals("south-net", app.session.current.tenant)
        assertEquals("مدير النظام", app.session.current.user?.name)
        assertTrue(app.session.current.signedIn)
        val last = sent.last()
        assertEquals(listOf("admin", "صحيحة 1", "south-net"), listOf(last["username"], last["password"], last["tenant"]))
    }

    @Test
    fun phoneBackReturnsToTheFirstStep() {
        show()
        type(0, "admin")
        signIn("صحيحة 1")
        await("اختر الشبكة")
        compose.runOnIdle { back.dispatch() }
        await("مرحبًا بعودتك")
        // ومن خطوة الرمز كذلك، والشبكة تُختار من جديد
        compose.onNodeWithText("تسجيل الدخول").performClick()
        await("شبكة الجنوب")
        compose.onNodeWithText("شبكة الجنوب").performClick()
        await("رمز التحقق")
        compose.runOnIdle { back.dispatch() }
        await("مرحبًا بعودتك")
        assertFalse(app.session.current.signedIn)
    }

    @Test
    fun noConnectionIsSaidPlainly() {
        show()
        server.close()
        type(0, "admin")
        signIn("صحيحة 1")
        compose.waitUntil(15_000) { compose.onAllNodesWithText("تعذّر", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("تسجيل الدخول").assertIsDisplayed()
    }
}
