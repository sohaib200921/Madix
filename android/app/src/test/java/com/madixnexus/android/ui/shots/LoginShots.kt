package com.madixnexus.android.ui.shots

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.KeyResult
import com.madixnexus.android.core.Passkeys
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.screens.auth.LoginScreen
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * لقطات صفحة الدخول بمقاسات التصميم: الهاتف والهاتف القصير واللوحي والشاشة العريضة، بالفاتح والداكن والإنجليزية.
 * تُتخطّى إن لم يكن الخادم المحلي يعمل (dev/local-server.sh). الصور في app/build/shots/login/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi", application = android.app.Application::class)
class LoginShots {

    @get:Rule val compose = createComposeRule()

    private lateinit var app: AppContainer

    @Before
    fun signedOut() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        start(AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault()))
    }

    private fun start(container: AppContainer) {
        app = container
        runBlocking {
            app.session.load()
            app.session.signOut()
            app.session.setServer(LocalServer.URL)
            app.session.setLoginLang("ar")
        }
    }

    @Test fun phone() = shot("phone")

    @Test fun phoneDark() = shot("phone_dark", ThemeMode.Dark)

    @Test fun phoneEnglish() = shot("phone_en", english = true)

    @Test @Config(qualifiers = "w360dp-h700dp-xxhdpi")
    fun phoneShort() = shot("phone_short")

    @Test @Config(qualifiers = "w700dp-h1000dp-xhdpi")
    fun tablet() = shot("tablet")

    @Test @Config(qualifiers = "w1100dp-h700dp-mdpi")
    fun wideShort() = shot("wide_short")

    @Test @Config(qualifiers = "w1440dp-h900dp-mdpi")
    fun wide() = shot("wide")

    @Test @Config(qualifiers = "w1440dp-h900dp-mdpi")
    fun wideDark() = shot("wide_dark", ThemeMode.Dark)

    @Test @Config(qualifiers = "w860dp-h400dp-land-xhdpi")
    fun phoneSideways() = shot("sideways")

    @Test @Config(qualifiers = "w320dp-h500dp-xhdpi")
    fun phoneSmall() = shot("small")

    /** زر البصمة لمن عنده مفتاح مرور: على خادم يعرفه، وهاتف يدعمه */
    @Test fun passkey() = passkey("passkey")

    @Test fun passkeyDark() = passkey("passkey_dark", ThemeMode.Dark)

    @Test fun passkeyEnglish() = passkey("passkey_en", english = true)

    @Test @Config(qualifiers = "w320dp-h500dp-xhdpi")
    fun passkeySmall() = passkey("passkey_small")

    private fun passkey(name: String, mode: ThemeMode = ThemeMode.Light, english: Boolean = false) {
        start(AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault(), object : Passkeys {
            override val supported = true
            override suspend fun create(activity: Activity, options: String) = KeyResult.None
            override suspend fun get(activity: Activity, options: String, quiet: Boolean) = KeyResult.None
            override suspend fun forget(options: String, credentialId: String) = Unit
            override suspend fun keepOnly(accepted: String) = Unit
        }))
        shot(name, mode, english) { compose.onAllNodes(hasContentDescription(if (english) "Sign in with fingerprint" else "الدخول بالبصمة")).fetchSemanticsNodes().isNotEmpty() }
    }

    /** ما بعد كلمة المرور: خطأ، ثم اختيار الشبكة، ثم رمز التحقق */
    @Test fun steps() = MockWebServer().use { server ->
        val answers = ArrayDeque(
            listOf(
                422 to """{"ok":false,"message":"اسم المستخدم أو كلمة المرور غير صحيحة."}""",
                200 to """{"ok":false,"choose":true,"message":"اختر الشبكة.","networks":[
                    {"slug":"north-net","name":"شبكة الشمال","usable":true,"owner":true},{"slug":"south-net","name":"شبكة الجنوب","usable":true,"owner":false},
                    {"slug":"east-net","name":"شبكة الشرق","usable":false,"owner":false}]}""",
                422 to """{"ok":false,"two_factor":true,"message":"اكتب رمز تطبيق المصادقة."}""",
            ),
        )
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val (code, body) = if (request.url.encodedPath.endsWith("/login")) synchronized(answers) { answers.removeFirst() } else 200 to """{"ok":true,"api":3,"forgot":true}"""
                return MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()
            }
        }
        server.start()
        runBlocking { app.session.setServer(server.url("/").toString().trimEnd('/')) }
        shot("empty")
        fun await(text: String) = compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("تسجيل الدخول").performClick()
        capture("missing")
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("admin")
        compose.onAllNodes(hasSetTextAction())[1].performTextReplacement("secret-1")
        capture("typed")
        compose.onNodeWithText("تسجيل الدخول").performClick()
        await("اسم المستخدم أو كلمة المرور غير صحيحة.")
        capture("wrong")
        compose.onNodeWithText("تسجيل الدخول").performClick()
        await("شبكة الجنوب")
        capture("choose")
        compose.onNodeWithText("شبكة الجنوب").performClick()
        await("رمز التحقق")
        compose.onNode(hasSetTextAction()).performTextInput("4821")
        capture("code")
    }

    private fun shot(name: String, mode: ThemeMode = ThemeMode.Light, english: Boolean = false, ready: () -> Boolean = { true }) {
        if (english) runBlocking { app.session.setLoginLang("en") }
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app) {
                MadixTheme(mode) { LoginScreen() }
            }
        }
        compose.waitUntil(10_000, ready)
        capture(name)
    }

    private fun capture(name: String) {
        // الخلفية تُرسم خارج خيط الواجهة
        compose.waitForIdle()
        Thread.sleep(700)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/shots/login/$name.png")
    }
}
