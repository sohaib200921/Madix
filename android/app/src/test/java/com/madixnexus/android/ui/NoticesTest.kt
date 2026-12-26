package com.madixnexus.android.ui

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.push.PushGroup
import com.madixnexus.android.core.push.PushItem
import com.madixnexus.android.core.push.PushState
import com.madixnexus.android.core.push.pushOwner
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.nav.AlertsR
import com.madixnexus.android.ui.nav.NotifyR
import com.madixnexus.android.ui.nav.RouterR
import com.madixnexus.android.ui.nav.SaleR
import com.madixnexus.android.ui.notify.Landing
import com.madixnexus.android.ui.notify.Notices
import com.madixnexus.android.ui.theme.Designs
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.CopyOnWriteArrayList

/** إشعارات الهاتف: كل خبر مرة واحدة في مكانه، بصوته، ويفتح مصدره */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class NoticesTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val manager get() = context.getSystemService(NotificationManager::class.java)
    private val notices by lazy { Notices(context) { Designs.Ice } }
    private val groups = listOf(PushGroup("outages", "الانقطاعات"), PushGroup("power", "البطاريات والطاقة"), PushGroup("sales", "المبيعات الكبيرة"))

    private fun down(id: Long, router: Long = 5) = PushItem(
        id, group = "outages", tag = "router:$router", type = "router_down", level = "danger", title = "انقطع الاتصال بجهاز الرمال", message = "لا يرد منذ دقيقتين", routerId = router,
        createdAt = "2026-12-26 10:00:00", typeLabel = "انقطاع جهاز",
    )

    private fun battery(id: Long) = PushItem(id, group = "power", tag = "power:$id", type = "power", level = "warning", title = "بطارية منخفضة $id")
    private fun shown() = manager.activeNotifications.filter { it.id == 72 }
    private fun title(n: Notification) = n.extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    /** بلا صوت ولا اهتزاز: مجموعته ترنّ بعنوانها، وعنوانها صامت */
    private fun silent(n: Notification) = n.groupAlertBehavior == Notification.GROUP_ALERT_SUMMARY

    @Test
    fun outageAndReturnShareOnePlace() {
        notices.show(listOf(down(1)), 0, "me", groups, hushed = false)
        val n = shown().single().notification
        assertEquals("انقطع الاتصال بجهاز الرمال", title(n))
        assertEquals("outages", n.channelId)
        assertFalse(silent(n))
        // الوقت منذ الانقطاع يعدّ وحده
        assertTrue(n.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertEquals("تمت القراءة", n.actions.single().title)
        // شاشة القفل: القسم فقط
        assertEquals("الانقطاعات", n.publicVersion.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        notices.show(listOf(down(2).copy(type = "router_up", level = "success", title = "عاد جهاز الرمال")), 0, "me", groups, hushed = false)
        val back = shown().single().notification
        assertEquals("عاد جهاز الرمال", title(back))
        assertFalse(back.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
    }

    @Test
    fun everySectionHasItsChannel() {
        notices.channels(groups)
        val outages = manager.getNotificationChannel("outages")
        assertEquals("الانقطاعات", outages.name)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, outages.importance)
        assertTrue(outages.shouldVibrate() && outages.sound != null)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, manager.getNotificationChannel("sales").importance)
        notices.line(PushState.Live, "me")
        assertEquals(NotificationManager.IMPORTANCE_MIN, manager.getNotificationChannel("line").importance)
    }

    @Test
    fun manyAtOnceRingOnce() {
        notices.show(listOf(battery(1), down(2), battery(3)), 4, "me", groups, hushed = false)
        val all = shown().associateBy { it.tag }
        assertEquals(setOf("alert:power:1", "alert:router:5", "alert:power:3", "more"), all.keys)
        // يرنّ الأخطر وحده
        assertEquals(listOf("alert:router:5"), all.filter { !silent(it.value.notification) }.keys.toList())
        assertEquals("وتنبيهات أخرى: 4", title(all.getValue("more").notification))
        val head = manager.activeNotifications.single { it.id == 73 }.notification
        assertTrue(head.flags and Notification.FLAG_GROUP_SUMMARY != 0)
    }

    @Test
    fun onlyDangerRingsInQuietHours() {
        notices.show(listOf(battery(1)), 0, "me", groups, hushed = true)
        assertTrue(silent(shown().single().notification))
        notices.show(listOf(down(2)), 0, "me", groups, hushed = true)
        assertFalse(silent(shown().single { it.tag == "alert:router:5" }.notification))
    }

    @Test
    fun readElsewhereDisappears() {
        val sale = PushItem(1, kind = "sale", group = "sales", tag = "sale:1", type = "sale", level = "success", title = "بيعة")
        notices.show(listOf(down(1), battery(7), sale), 0, "me", groups, hushed = false)
        notices.read(setOf(1, 99))
        assertEquals(setOf("alert:power:7", "sale:sale:1"), shown().map { it.tag }.toSet())
        notices.clearAlerts()
        assertEquals(listOf("sale:sale:1"), shown().map { it.tag })
        assertTrue(manager.activeNotifications.none { it.id == 73 })
        notices.clear()
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test
    fun nothingWhenThePhoneForbidsIt() {
        shadowOf(manager).setNotificationsEnabled(false)
        assertFalse(notices.allowed)
        notices.show(listOf(down(1)), 0, "me", groups, hushed = false)
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test
    fun opensItsSource() {
        val owner = UserInfo(id = 1, isOwner = true)
        val s = Session(token = "t", user = owner)
        val item = down(3)
        val intent = Landing.intent(context, Landing("me", item))
        assertEquals(item, Landing.read(intent)?.item)
        assertEquals(RouterR(5), landingRoute(Landing("me", item), s))
        assertEquals(AlertsR, landingRoute(Landing("me", item), s.copy(user = owner.copy(isOwner = false))))
        assertEquals(SaleR(9), landingRoute(Landing("me", PushItem(9, kind = "sale")), s))
        assertEquals(NotifyR, landingRoute(Landing("me", page = Notices.PAGE_PUSH), s))
        // نيّتان مختلفتان لا تحل إحداهما محل الأخرى
        assertFalse(intent.filterEquals(Landing.intent(context, Landing("me", battery(4)))))
        // فتح التطبيق من قائمة التطبيقات الأخيرة لا يعيد فتح الإشعار نفسه
        assertNull(Landing.read(intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)))
        assertNull(Landing.read(Intent(Intent.ACTION_MAIN)))
    }

    @Test
    fun inboxStartsFromNowAndNeverRepeats() {
        val asked = CopyOnWriteArrayList<String>()
        var body = """{"ok":true,"items":[],"more":0,"cursor":"a10.s1","groups":[{"key":"outages","label":"الانقطاعات"}]}"""
        val web = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    asked += request.url.encodedPath.substringAfter("v1/") + "?" + request.url.query.orEmpty()
                    return MockResponse(body = body)
                }
            }
            start()
        }
        val vault = PlainVault()
        val app = AppContainer(context, vault)
        fun wait(block: suspend () -> Unit) {
            val job = app.scope.launch { block() }
            val end = System.currentTimeMillis() + 10_000
            while (!job.isCompleted && System.currentTimeMillis() < end) {
                ShadowLooper.idleMainLooper()
                Thread.sleep(5)
            }
            assertTrue(job.isCompleted)
        }
        wait {
            app.session.load()
            app.session.signIn(web.url("/").toString().trimEnd('/'), "galaxy-net", "token", UserInfo(id = 1, isOwner = true), NetworkInfo(), "owner1")
            app.session.updateFeatures(1, setOf("push"))
        }
        // متوقفة: لا يُسأل الخادم
        wait { app.push.check() }
        assertTrue(asked.none { it.startsWith("push") })
        wait { app.session.setPush { it.copy(on = true, instant = false, off = setOf("power", "bills"), saleMin = 300) } }
        ShadowLooper.idleMainLooper()
        wait { app.push.check() }
        assertTrue(asked.toString(), asked.any { it == "push/inbox?off=bills,power&sale_min=300" })
        assertTrue(shown().isEmpty())
        val who = app.session.current.pushOwner()
        assertNotNull(who)
        runBlocking { assertEquals("a10.s1", app.session.pushCursor(who!!)) }
        body = """{"ok":true,"items":[{"id":11,"kind":"alert","group":"outages","tag":"router:5","type":"router_down","level":"danger","title":"انقطع","created_at":"2026-12-26 10:00:00"}],"more":0,"cursor":"a11.s1","groups":[]}"""
        wait { app.push.check() }
        assertTrue(asked.last().endsWith("&cursor=a10.s1"))
        assertEquals("انقطع", title(shown().single().notification))
        wait { app.push.check() }
        assertTrue(asked.last().endsWith("&cursor=a11.s1"))
        // حساب آخر لا يرث مؤشره، ولا تبقى إشعاراته على الشاشة
        wait { app.session.signIn(app.session.current.server, "nour-net", "token", UserInfo(id = 1, isOwner = true), NetworkInfo(), "owner1") }
        repeat(3) { ShadowLooper.idleMainLooper() }
        runBlocking { assertNull(app.session.pushCursor(app.session.current.pushOwner()!!)) }
        assertTrue(shown().isEmpty())
        web.close()
    }
}
