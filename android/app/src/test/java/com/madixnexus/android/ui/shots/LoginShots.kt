package com.madixnexus.android.ui.shots

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.screens.auth.LoginScreen
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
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
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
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

    private fun shot(name: String, mode: ThemeMode = ThemeMode.Light, english: Boolean = false) {
        if (english) runBlocking { app.session.setLoginLang("en") }
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app) {
                MadixTheme(mode) { LoginScreen() }
            }
        }
        // صورة المشهد تُفكّ خارج خيط الواجهة
        compose.waitForIdle()
        Thread.sleep(1500)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/shots/login/$name.png")
    }
}
