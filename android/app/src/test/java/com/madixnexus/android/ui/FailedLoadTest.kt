package com.madixnexus.android.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.screens.cards.AccountsScreen
import com.madixnexus.android.ui.screens.cards.CardsScreen
import com.madixnexus.android.ui.screens.subs.SubscribersScreen
import com.madixnexus.android.ui.theme.Design
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** قائمة فشل تحميلها: لا تبقى فوقها بطاقة فارغة محجوزة لأرقام لن تصل */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", application = android.app.Application::class)
class FailedLoadTest {

    @get:Rule val compose = createComposeRule()

    private val server = MockWebServer()
    private val answer = CountDownLatch(1)
    private lateinit var app: AppContainer

    @Before
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val _ = answer.await(20, TimeUnit.SECONDS)
                return MockResponse.Builder().code(500).body("{}").build()
            }
        }
        server.start()
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking {
            app.session.signIn(server.url("/").toString().trimEnd('/'), "net", "t", UserInfo(id = 9, name = "مدير النظام", isOwner = true), NetworkInfo(name = "شبكة"), "owner")
        }
    }

    @After
    fun stop() {
        answer.countDown()
        server.close()
    }

    @Test fun cards() = closesUp(Designs.Ice) { CardsScreen(root = true) }

    @Test fun cardsWithPacks() = closesUp(Designs.Coral) { CardsScreen(root = true) }

    @Test fun subscribers() = closesUp(Designs.Ice) { SubscribersScreen() }

    @Test fun accounts() = closesUp(Designs.Ice) { AccountsScreen() }

    /** «الكل» أول الحالات تحت البطاقة: ترتفع مكانها حين يفشل التحميل */
    private fun closesUp(design: Design, screen: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController()) { MadixTheme(ThemeMode.Light, design = design) { screen() } }
        }
        compose.waitForIdle()
        val waiting = top()
        answer.countDown()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("إعادة المحاولة").fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        assertTrue("قبل $waiting وبعد ${top()}", top() < waiting - 70.dp)
    }

    private fun top() = compose.onAllNodesWithText("الكل")[0].getBoundsInRoot().top
}
