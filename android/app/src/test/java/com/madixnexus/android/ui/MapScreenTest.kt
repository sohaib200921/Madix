package com.madixnexus.android.ui

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.map.TileStore
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.screens.network.LocalTiles
import com.madixnexus.android.ui.screens.network.MapScreen
import com.madixnexus.android.ui.shots.FakeTiles
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * صفحة الخريطة ببيانات الخادم المحلي (dev/local-server.sh) وبلاطات مولّدة: فتحها على موقع، والوصول من بطاقته
 * لأجهزته المرسومة فوقه، والرجوع لموقع الجهاز من بطاقته، والضغط على العلامة وعلى مكان فارغ.
 * يُتخطّى إن لم يكن الخادم يعمل.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xxhdpi", application = android.app.Application::class)
class MapScreenTest {

    @get:Rule val compose = createComposeRule()

    private lateinit var app: AppContainer
    private val tiles by lazy { TileStore(OkHttpClient.Builder().addInterceptor(FakeTiles).build()) }

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
    }

    /** ينتظر بيانات الخادم والبلاطات ثم الحركات */
    private fun settle() {
        val calls = app.api.http.dispatcher
        val end = System.currentTimeMillis() + 20_000
        var quiet = 0
        while (quiet < 4 && System.currentTimeMillis() < end) {
            compose.waitForIdle()
            Thread.sleep(60)
            quiet = if (calls.runningCallsCount() == 0 && calls.queuedCallsCount() == 0 && tiles.pending == 0) quiet + 1 else 0
        }
        compose.mainClock.advanceTimeBy(900)
        compose.waitForIdle()
    }

    /** ضغطة على نسبة من الشاشة، تُعتمد بعد مهلة الضغط المزدوج */
    private fun tap(x: Float, y: Float) {
        compose.onRoot().performTouchInput { click(Offset(width * x, height * y)) }
        compose.mainClock.advanceTimeBy(600)
        settle()
    }

    @Test
    fun siteCardReachesStackedDevicesAndBack() {
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController(), LocalTiles provides tiles) {
                MadixTheme { MapScreen("site:1") }
            }
        }
        settle()
        // الموقع المطلوب مختار، وفي بطاقته أجهزته المرسومة فوقه
        compose.onNodeWithText("تفاصيل الموقع").assertExists()
        compose.onNodeWithText("الرمال الرئيسي").assertExists()
        compose.onNodeWithText("خانيونس الشرقي").performClick()
        settle()
        compose.onNodeWithText("تفاصيل الجهاز").assertExists()
        // وموقع الجهاز من بطاقته
        compose.onNodeWithText("برج الرمال").performClick()
        settle()
        compose.onNodeWithText("تفاصيل الموقع").assertExists()
        // الموقع في وسط العرض و42% من الطول: الضغط عليه يختار الجهاز المرسوم فوقه، كما في الموقع
        tap(0.5f, 0.42f)
        compose.onNodeWithText("تفاصيل الجهاز").assertExists()
        compose.onNodeWithText("خانيونس الشرقي").assertExists()
        // مكان فارغ يغلق البطاقة
        tap(0.8f, 0.3f)
        compose.onAllNodesWithText("تفاصيل الجهاز").assertCountEquals(0)
        compose.onAllNodesWithText("تفاصيل الموقع").assertCountEquals(0)
    }
}
