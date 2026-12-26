package com.madixnexus.android.ui

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.app.job.JobScheduler
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.MadixApp
import com.madixnexus.android.core.push.PushPrefs
import com.madixnexus.android.core.push.PushState
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.notify.PushReceiver
import com.madixnexus.android.ui.notify.PushService
import kotlinx.coroutines.launch
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.CopyOnWriteArrayList

/** الخدمة التي تُبقي الإشعارات تصل والتطبيق مغلق: متى تبدأ، ومتى تتوقف، وماذا يبقى منها */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = PushServiceTest.App::class)
class PushServiceTest {
    /** لا مخزن مفاتيح في الاختبارات */
    class App : MadixApp() {
        override fun vault() = PlainVault()
    }

    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val app get() = (context as MadixApp).container
    private val manager get() = context.getSystemService(NotificationManager::class.java)
    private val jobs get() = context.getSystemService(JobScheduler::class.java)
    private val asked = CopyOnWriteArrayList<String>()
    private lateinit var web: MockWebServer
    @Volatile private var live = true

    @Before
    fun serve() {
        web = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.url.encodedPath
                    asked += path
                    return when {
                        path.endsWith("push/open") -> MockResponse(body = """{"ok":true,"live":$live,"ticket":"t","path":"/api/push/stream","beat":120,"cursor":"a1.s1","groups":[{"key":"outages","label":"الانقطاعات"}]}""")
                        path.endsWith("push/stream") -> MockResponse(body = "{\"t\":\"hi\",\"beat\":120}\n{\"t\":\"new\"}\n")
                        path.endsWith("push/inbox") -> MockResponse(body = """{"ok":true,"more":0,"cursor":"a2.s1","groups":[],"items":[{"id":2,"kind":"alert","group":"outages","tag":"router:5","type":"router_down","level":"danger","title":"انقطع"}]}""")
                        else -> MockResponse(body = """{"ok":true}""")
                    }
                }
            }
            start()
        }
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        // الإعدادات المحفوظة واحدة لكل الاختبارات: يبدأ كل منها نظيفاً
        until("loaded", app.scope.launch { app.boot(); app.session.signOut(); app.session.setPush { PushPrefs() } }::isCompleted)
        shadowOf(context as Application).clearStartedServices()
    }

    @After
    fun close() {
        PushService.stop(context)
        web.close()
    }

    private fun until(what: String, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + 8_000
        while (!ok()) {
            assertTrue(what, System.currentTimeMillis() < end)
            ShadowLooper.idleMainLooper()
            Thread.sleep(5)
        }
    }

    private fun signIn(remember: Boolean = false) = until(
        "signed in",
        app.scope.launch {
            app.session.signIn(web.url("/").toString().trimEnd('/'), "galaxy-net", "token", UserInfo(id = 1, isOwner = true), NetworkInfo(), "owner1", remember)
            app.session.updateFeatures(1, setOf("push"))
        }::isCompleted,
    )

    private fun turnOn(instant: Boolean = true) = until("on", app.scope.launch { app.session.setPush { it.copy(on = true, instant = instant) } }::isCompleted)
    private fun started(): Intent? = shadowOf(context as Application).nextStartedService

    @Test
    fun runsWhileItIsOnAndLeavesNothingAfter() {
        signIn()
        assertNull(started())
        turnOn()
        until("asked to start") { started()?.component?.className == PushService::class.java.name }
        val service = Robolectric.buildService(PushService::class.java).create().startCommand(0, 1)
        assertTrue(PushService.running)
        assertNotNull(shadowOf(service.get()).lastForegroundNotification)
        until("alert shown") { manager.activeNotifications.any { it.tag == "alert:router:5" } }
        assertTrue(asked.toString(), asked.containsAll(listOf("/galaxy-net/api/app/v1/push/open", "/api/push/stream", "/galaxy-net/api/app/v1/push/inbox")))
        // المنبّه مضبوط، والفحص كل ربع ساعة احتياط يبقى بعد إعادة تشغيل الهاتف
        assertNotNull(shadowOf(context.getSystemService(AlarmManager::class.java)).peekNextScheduledAlarm())
        val job = jobs.allPendingJobs.single { it.id == 4108 }
        assertTrue(job.isPersisted && job.isPeriodic)

        until("off", app.scope.launch { app.session.setPush { it.copy(on = false) } }::isCompleted)
        until("stopped") { app.push.state.value == PushState.Off }
        assertFalse(PushService.running)
        assertTrue(jobs.allPendingJobs.none { it.id == 4108 })
        assertNull(shadowOf(context.getSystemService(AlarmManager::class.java)).peekNextScheduledAlarm())
    }

    @Test
    fun saverModeNeedsNoService() {
        signIn()
        turnOn(instant = false)
        until("slow") { app.push.state.value == PushState.Slow }
        assertNull(started())
        assertEquals(1, jobs.allPendingJobs.count { it.id == 4108 })
        assertTrue(asked.none { it.endsWith("push/open") })
    }

    @Test
    fun phoneRestartBringsItBack() {
        signIn()
        turnOn()
        until("asked to start") { started() != null }
        PushReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        until("asked again") { started()?.component?.className == PushService::class.java.name }
    }

    @Test
    fun withoutPermissionNothingRuns() {
        shadowOf(manager).setNotificationsEnabled(false)
        signIn()
        turnOn()
        until("denied") { app.push.state.value == PushState.Denied }
        assertNull(started())
        assertTrue(jobs.allPendingJobs.none { it.id == 4108 })
        // أُعطي الإذن من إعدادات الهاتف: تبدأ حين يعود المستخدم إلى التطبيق
        shadowOf(manager).setNotificationsEnabled(true)
        app.push.wake()
        assertNotNull(started())
    }

    @Test
    fun closingTheAppIsAFreshStartAndEndsAnUnrememberedSession() {
        signIn(remember = false)
        turnOn()
        until("asked to start") { started() != null }
        val service = Robolectric.buildService(PushService::class.java).create().startCommand(0, 1)
        app.opened = true
        val opening = app.opening
        service.get().onTaskRemoved(null)
        assertFalse(app.opened)
        assertTrue(app.opening !== opening)
        until("signed out") { !app.session.current.signedIn }
        until("stopped") { !PushService.running }
        until("no trace") { manager.activeNotifications.none { it.tag != null } }
    }

    @Test
    fun aServiceStartedForNothingStopsItself() {
        Robolectric.buildService(PushService::class.java).create().startCommand(0, 1)
        until("stopped") { !PushService.running }
    }
}
