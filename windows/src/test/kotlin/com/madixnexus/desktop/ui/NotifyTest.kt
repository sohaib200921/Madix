package com.madixnexus.desktop.ui

import com.madixnexus.desktop.TestContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.navigation.compose.rememberNavController
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.core.push.PushPrefs
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.data.UserInfo
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.notify.NotifyScreen
import com.madixnexus.desktop.ui.notify.PushInvite
import com.madixnexus.desktop.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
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

/** دعوة الإشعارات أول مرة، وصفحة إعداداتها: ما يختاره المستخدم يُحفظ ويصل إلى الخادم */
@Window(412, 915)
class NotifyTest {

    @get:Rule val compose = WindowRule()

    private val server = MockWebServer()
    private val asked = mutableListOf<String>()
    private lateinit var app: AppContainer
    private val toaster = FakeToaster()

    @Before
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath.substringAfter("/api/app/v1/")
                synchronized(asked) { asked += path }
                val body = when (path) {
                    "push/inbox" -> """{"ok":true,"cursor":"1","items":[],"groups":[{"key":"outages","label":"الانقطاعات"},{"key":"sales","label":"المبيعات الكبيرة"}]}"""
                    "push/test" -> """{"ok":true,"message":"تم"}"""
                    else -> """{"ok":false}"""
                }
                return MockResponse.Builder().code(if (body.contains("true")) 200 else 404).addHeader("Content-Type", "application/json").body(body).build()
            }
        }
        server.start()
    }

    @After fun stop() = server.close()

    private fun open(prefs: PushPrefs, features: Set<String> = setOf("push"), invite: Boolean = false) {
        val address = server.url("/").toString().trimEnd('/')
        app = AppContainer(TestContext.app, PlainVault(), toaster = toaster)
        app.push.start()
        runBlocking {
            app.session.load()
            app.session.signOut()
            app.session.signIn(address, "galaxy-net", "token", UserInfo(id = 1, isOwner = true), NetworkInfo(name = "شبكة النور", currency = "₪"), "owner1")
            app.session.updateFeatures(3, features)
            app.session.setPush { prefs }
        }
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController()) { MadixTheme { if (invite) PushInvite() else NotifyScreen() } }
        }
        compose.waitForIdle()
    }

    /** ما يُحفظ ويصل يعمل على خيط الواجهة خارج الصفحة */
    private fun until(what: String, ok: () -> Boolean) = compose.waitUntil(what, 10_000, ok)

    private fun shown(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    private val push get() = app.session.current.push

    @Test
    fun invitesOnceAndTurnsOn() {
        open(PushPrefs(), invite = true)
        assertFalse(shown("إشعارات شبكتك"))
        compose.mainClock.advanceTimeBy(2_000)
        until("invited") { shown("إشعارات شبكتك") }
        compose.onNodeWithText("تفعيل").performClick()
        until("on") { push.on && push.asked }
        until("closed") { !shown("إشعارات شبكتك") }
        // ويبقى التطبيق قرب الساعة بعد إغلاق نافذته
        assertTrue(app.push.wanted)
        compose.mainClock.advanceTimeBy(5_000)
        compose.waitForIdle()
        assertFalse(shown("إشعارات شبكتك"))
    }

    @Test
    fun laterIsNotAskedAgain() {
        open(PushPrefs(), invite = true)
        compose.mainClock.advanceTimeBy(2_000)
        until("invited") { shown("إشعارات شبكتك") }
        compose.onNodeWithText("لاحقاً").performClick()
        until("remembered") { push.asked }
        assertFalse(push.on)
        compose.mainClock.advanceTimeBy(5_000)
        compose.waitForIdle()
        assertFalse(shown("إشعارات شبكتك"))
    }

    @Test
    fun olderServerInvitesNobody() {
        open(PushPrefs(), features = setOf("widget"), invite = true)
        compose.mainClock.advanceTimeBy(5_000)
        compose.waitForIdle()
        assertFalse(shown("إشعارات شبكتك"))
    }

    @Test
    fun whatIsChosenIsKept() {
        open(PushPrefs(on = true, asked = true))
        until("groups") { shown("الانقطاعات") }
        compose.onNodeWithText("موفّر").performClick()
        until("saver") { !push.instant }
        compose.onNodeWithText("فوري").performClick()
        until("instant") { push.instant }
        // المفتاح الأول للإشعارات كلها، والثاني للانقطاعات
        compose.onAllNodes(isToggleable())[1].performClick()
        until("off") { "outages" in push.off }
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("إشعار تجريبي"))
        compose.onNodeWithText("إشعار تجريبي").assertExists()
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("إشعارات ويندوز"))
        compose.onAllNodes(isToggleable()).onFirst().performClick()
        until("all off") { !push.on }
        until("only the switch") { !shown("الانقطاعات") }
        assertEquals(setOf("outages"), push.off)
    }

    @Test
    fun whenWindowsForbidsThemItSaysSo() {
        toaster.on = false
        open(PushPrefs(on = true, asked = true))
        until("denied") { shown("إشعارات Madix Nexus ممنوعة في إعدادات ويندوز.") }
        compose.onNodeWithText("السماح").assertExists()
        compose.onNodeWithText("إشعار تجريبي").assertIsNotEnabled()
    }
}
