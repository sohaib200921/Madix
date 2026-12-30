package com.madixnexus.desktop.ui

import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.push.PushGroup
import com.madixnexus.desktop.core.push.PushItem
import com.madixnexus.desktop.core.push.pushOwner
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.data.UserInfo
import com.madixnexus.desktop.ui.nav.AlertsR
import com.madixnexus.desktop.ui.nav.NotifyR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.SaleR
import com.madixnexus.desktop.ui.notify.Landing
import com.madixnexus.desktop.ui.notify.Links
import com.madixnexus.desktop.ui.notify.Notices
import com.madixnexus.desktop.ui.notify.Tap
import com.madixnexus.desktop.ui.notify.Toast
import com.madixnexus.desktop.ui.theme.Designs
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
import org.w3c.dom.Element
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import javax.xml.parsers.DocumentBuilderFactory

/** إشعارات ويندوز: كل خبر مرة واحدة في مكانه، بصوته، ويفتح مصدره */
class NoticesTest {
    private val context = Context(Files.createTempDirectory("madix-notices").toFile().apply { deleteOnExit() })
    private val windows = FakeToaster()
    private val notices = Notices(context, windows) { Designs.Ice }
    private val groups = listOf(PushGroup("outages", "الانقطاعات"), PushGroup("power", "البطاريات والطاقة"), PushGroup("sales", "المبيعات الكبيرة"))

    private fun down(id: Long, router: Long = 5) = PushItem(
        id, group = "outages", tag = "router:$router", type = "router_down", level = "danger", title = "انقطع الاتصال بجهاز الرمال", message = "لا يرد منذ دقيقتين", routerId = router,
        createdAt = "2026-12-26 10:00:00", typeLabel = "انقطاع جهاز",
    )

    private fun battery(id: Long) = PushItem(id, group = "power", tag = "power:$id", type = "power", level = "warning", title = "بطارية منخفضة $id")

    private fun show(vararg items: PushItem, more: Int = 0, hushed: Boolean = false) = runBlocking { notices.show(items.toList(), more, "me", groups, hushed) }

    private fun xml(t: Toast): Element = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(t.xml.byteInputStream()).documentElement
    private fun Element.all(name: String) = getElementsByTagName(name).let { l -> List(l.length) { l.item(it) as Element } }
    private fun rings(t: Toast) = xml(t).all("audio").single().getAttribute("silent") != "true"

    @Test
    fun saysWhatHappenedWithItsSectionAndIcon() {
        show(down(1))
        val x = xml(windows.shown.single())
        assertEquals(listOf("انقطع الاتصال بجهاز الرمال", "لا يرد منذ دقيقتين", "الانقطاعات"), x.all("text").map { it.textContent })
        assertEquals("ToastGeneric", x.all("binding").single().getAttribute("template"))
        assertTrue(File(URI(x.all("image").single().getAttribute("src"))).length() > 500)
        assertEquals(listOf("تمت القراءة", "فتح"), x.all("action").map { it.getAttribute("content") })
        assertEquals("ms-winsoundevent:Notification.Reminder", x.all("audio").single().getAttribute("src"))
        // ما يكتبه المستخدم في الأسماء لا يكسر الإشعار ولا يزيد عليه
        show(battery(4).copy(title = "برج <b>\"أ\" & 'ب'</b>\u0001", message = "</text><action/>"))
        val odd = xml(windows.shown.last())
        assertEquals(listOf("برج <b>\"أ\" & 'ب'</b>", "</text><action/>", "البطاريات والطاقة"), odd.all("text").map { it.textContent })
        assertEquals(2, odd.all("action").size)
    }

    @Test
    fun outageAndReturnShareOnePlace() {
        show(down(1))
        show(down(2).copy(type = "router_up", level = "success", title = "عاد جهاز الرمال"))
        assertEquals("عاد جهاز الرمال", windows.shown.single().title)
    }

    @Test
    fun manyAtOnceRingOnce() {
        show(battery(1), down(2), battery(3), battery(4), battery(6), more = 4)
        val all = windows.shown
        assertEquals(listOf("alert:power:1", "alert:router:5", "alert:power:3", "alert:power:4", "alert:power:6", "more"), all.map { it.tag })
        // يرنّ الأخطر وحده، وما قبل الثلاثة الأخيرة في مركز الإشعارات
        assertEquals(listOf("alert:router:5"), all.filter(::rings).map { it.tag })
        assertEquals(listOf("alert:power:1", "more"), all.filter { it.quiet }.map { it.tag })
        assertEquals("وتنبيهات أخرى: 4", all.last().title)
    }

    @Test
    fun onlyDangerRingsInQuietHours() {
        show(battery(1), hushed = true)
        assertTrue(windows.shown.single().let { it.quiet && !rings(it) })
        show(down(2), hushed = true)
        assertTrue(windows.shown.single { it.tag == "alert:router:5" }.let { !it.quiet && rings(it) })
    }

    @Test
    fun readElsewhereDisappears() = runBlocking {
        val sale = PushItem(1, kind = "sale", group = "sales", tag = "sale:1", type = "sale", level = "success", title = "بيعة")
        show(down(1), battery(7), sale)
        notices.read(setOf(1, 99))
        assertEquals(setOf("alert:power:7", "sale:sale:1"), windows.shown.map { it.tag }.toSet())
        // قُرئ الانقطاع القديم، وللجهاز نفسه انقطاع أحدث ما زال ظاهراً
        show(down(8)); show(down(9))
        notices.read(setOf(8))
        assertTrue(windows.shown.any { it.tag == "alert:router:5" })
        notices.clearAlerts()
        assertEquals(listOf("sale:sale:1"), windows.shown.map { it.tag })
        notices.clear()
        assertTrue(windows.shown.isEmpty())
    }

    @Test
    fun nothingWhenWindowsForbidsIt() {
        windows.on = false
        runBlocking { notices.look() }
        assertFalse(notices.allowed)
        show(down(1))
        assertTrue(windows.shown.isEmpty())
    }

    @Test
    fun opensItsSource() {
        val owner = UserInfo(id = 1, isOwner = true)
        val s = Session(token = "t", user = owner)
        val item = down(3)
        show(item)
        val x = xml(windows.shown.single())
        assertEquals("protocol", x.getAttribute("activationType"))
        assertEquals(Tap.Open(Landing("me", item)), notices.tap(x.getAttribute("launch")))
        assertEquals(Tap.Read(3, "me"), notices.tap(x.all("action").first().getAttribute("arguments")))
        assertEquals(RouterR(5), landingRoute(Landing("me", item), s))
        assertEquals(AlertsR, landingRoute(Landing("me", item), s.copy(user = owner.copy(isOwner = false))))
        assertEquals(SaleR(9), landingRoute(Landing("me", PushItem(9, kind = "sale")), s))
        assertEquals(NotifyR, landingRoute(Landing("me", page = Notices.PAGE_PUSH), s))
        // رابط من موقع أو جهاز آخر لا يفتح شيئاً
        assertNull(notices.tap(Links("other").open(Landing("me", item))))
        listOf("madix-nexus:", "madix-nexus:open", "madix-nexus:open/a/b/c/d", "https://madix.org", "").forEach { assertNull(it, notices.tap(it)) }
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
        val app = AppContainer(context, PlainVault(), toaster = windows)
        fun wait(block: suspend () -> Unit) = runBlocking { app.scope.launch { block() }.join() }
        wait {
            app.session.load()
            app.session.signIn(web.url("/").toString().trimEnd('/'), "galaxy-net", "token", UserInfo(id = 1, isOwner = true), NetworkInfo(), "owner1")
            app.session.updateFeatures(1, setOf("push"))
        }
        app.push.start()
        // متوقفة: لا يُسأل الخادم
        wait { app.push.check() }
        assertTrue(asked.none { it.startsWith("push") })
        wait { app.session.setPush { it.copy(on = true, instant = false, off = setOf("power", "bills"), saleMin = 300) } }
        wait { app.push.check() }
        assertTrue(asked.toString(), asked.any { it == "push/inbox?off=bills,power&sale_min=300" })
        assertTrue(windows.shown.isEmpty())
        val who = app.session.current.pushOwner()
        assertNotNull(who)
        runBlocking { assertEquals("a10.s1", app.session.pushCursor(who!!)) }
        body = """{"ok":true,"items":[{"id":11,"kind":"alert","group":"outages","tag":"router:5","type":"router_down","level":"danger","title":"انقطع","created_at":"2026-12-26 10:00:00"}],"more":0,"cursor":"a11.s1","groups":[]}"""
        wait { app.push.check() }
        assertTrue(asked.last().endsWith("&cursor=a10.s1"))
        assertEquals("انقطع", windows.shown.single().title)
        wait { app.push.check() }
        assertTrue(asked.last().endsWith("&cursor=a11.s1"))
        // حساب آخر لا يرث مؤشره، ولا تبقى إشعاراته على الشاشة
        wait { app.session.signIn(app.session.current.server, "nour-net", "token", UserInfo(id = 1, isOwner = true), NetworkInfo(), "owner1") }
        val end = System.currentTimeMillis() + 5_000
        while (windows.shown.isNotEmpty() && System.currentTimeMillis() < end) Thread.sleep(10)
        assertTrue(windows.shown.isEmpty())
        runBlocking { assertNull(app.session.pushCursor(app.session.current.pushOwner()!!)) }
        web.close()
    }
}
