package com.madixnexus.android.data

import com.madixnexus.android.core.AppJson
import kotlinx.serialization.KSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** قراءة ردود الخادم الفعلية (مأخوذة من نسخة اختبار) بنماذج التطبيق */
class NetModelsTest {

    private fun <T> fixture(s: KSerializer<T>, name: String): T {
        val url = requireNotNull(javaClass.classLoader?.getResource("fixtures/net/$name")) { "missing fixture $name" }
        return AppJson.decodeFromString(s, url.readText())
    }

    @Test
    fun routerDetailCarriesAdminBlock() {
        val d = fixture(RouterDetail.serializer(), "router.json")
        assertEquals(7L, d.router.id)
        assertTrue(d.can.manage && d.can.push && d.can.control)
        assertTrue(d.admin.active)
        assertEquals(18728, d.admin.api?.port)
        assertEquals(16, d.admin.tabs.size)
        assertTrue("tasks" in d.admin.tabs && "overview" !in d.admin.tabs)
        assertEquals(200, d.admin.stats.cardsMissing)
        assertTrue(d.admin.ai.offered)
    }

    @Test
    fun routersListIncludesAdminFields() {
        val l = fixture(RoutersList.serializer(), "routers-all.json")
        assertTrue(l.canManage)
        assertTrue(l.items.isNotEmpty())
        val first = l.items.first()
        assertEquals("برج الرمال", first.site)
        assertEquals(3, first.pendingTasks)
        assertTrue(l.items.all { it.id > 0 && it.name.isNotBlank() })
    }

    @Test
    fun formAndOptions() {
        val o = fixture(RouterOptions.serializer(), "options.json")
        assertTrue(o.areas.isNotEmpty() && o.sites.isNotEmpty())
        assertTrue(o.panelOk)
        assertFalse(o.full && o.max == null)
        val f = fixture(RouterFormData.serializer(), "form.json").router
        assertEquals(7L, f.id)
        assertEquals(18728, f.apiPort)
        assertEquals(31.52, f.lat!!, 1e-9)
        assertEquals("ether1", f.wanInterface)
        assertTrue(f.isActive)
    }

    @Test
    fun liveSessionTabs() {
        val a = fixture(TabActive.serializer(), "tab-active.json")
        val h = a.hotspot.first()
        assertEquals("*77", h.id)
        assertEquals(82620L, h.left)
        assertEquals("http-chap", h.loginBy)
        assertNull(h.owner)
        assertTrue(a.ppp.isNotEmpty())

        val hosts = fixture(TabHosts.serializer(), "tab-hosts.json")
        assertTrue(hosts.hosts.isNotEmpty() && hosts.leases.isNotEmpty())
        assertTrue(hosts.hosts.all { it.state in setOf("bypassed", "authorized", "guest") })
    }

    @Test
    fun accountsTabs() {
        val u = fixture(TabUsers.serializer(), "tab-users.json")
        assertTrue(u.users.size <= u.total)
        val office = u.users.first { it.name == "office" }
        assertEquals(10737418240L, office.limitBytes)
        assertTrue(u.profiles.isNotEmpty())

        val p = fixture(TabPpp.serializer(), "tab-ppp.json")
        assertTrue(p.secrets.isNotEmpty() && p.profiles.isNotEmpty())

        val b = fixture(TabBindings.serializer(), "tab-bindings.json")
        assertTrue(b.bindings.all { it.type in setOf("blocked", "bypassed", "regular") })

        val w = fixture(TabWalled.serializer(), "tab-walled.json")
        assertTrue(w.hosts.isNotEmpty() || w.ips.isNotEmpty())
    }

    @Test
    fun deviceTabs() {
        val i = fixture(TabInterfaces.serializer(), "tab-interfaces.json")
        val wan = i.interfaces.first { it.wan }
        assertEquals("ether1", wan.name)
        assertNotNull(wan.locked)
        assertEquals(2, wan.linkDowns)

        val q = fixture(TabQueues.serializer(), "tab-queues.json")
        assertEquals("5M/10M", q.queues.first().maxLimit)
        assertTrue(q.queues.any { it.dynamic })

        assertTrue(fixture(TabNeighbors.serializer(), "tab-neighbors.json").neighbors.isNotEmpty())
        val logs = fixture(TabLogs.serializer(), "tab-logs.json").logs
        assertTrue(logs.isNotEmpty() && logs.all { it.level in setOf("error", "warning", "info") })
        assertTrue(fixture(TabTools.serializer(), "tab-tools.json").services.isNotEmpty())
    }

    @Test
    fun managementTabs() {
        val files = fixture(TabFiles.serializer(), "tab-files.json").files
        assertTrue(files.isNotEmpty())
        assertTrue(files.first { it.type == "disk" }.size == null)

        val imp = fixture(TabImport.serializer(), "tab-import.json")
        assertTrue(imp.hotspot.isNotEmpty() && imp.categories.isNotEmpty() && imp.plans.isNotEmpty())

        val setup = fixture(TabSetup.serializer(), "tab-setup.json")
        assertTrue(setup.script.startsWith("#"))
        assertEquals(32, setup.key.length)

        assertTrue(fixture(TabTasks.serializer(), "tab-tasks.json").tasks.isEmpty())

        val hs = fixture(TabHotspot.serializer(), "tab-hotspot.json")
        assertEquals("hs1", hs.servers.first().name)
        assertEquals("flash/hotspot", hs.dir)
        assertTrue(hs.files.any { it.role == "login" })
    }

    @Test
    fun connectWizard() {
        val info = fixture(ConnectInfo.serializer(), "connect-info.json")
        assertEquals(10L, info.router.id)
        assertFalse(info.tunnel)
        assertFalse(info.ready)
        assertTrue(info.command!!.startsWith("/tool fetch"))
        assertNotNull(info.expires)
        assertEquals("madix-nexus.rsc", info.file)

        val st = fixture(ConnectStatus.serializer(), "connect-status.json")
        assertTrue(st.done)
        assertEquals(setOf("fetched", "api", "cards"), st.steps.keys)
        assertTrue(st.steps.values.all { it.state == "done" })
        assertEquals("MADIX-Lab", st.router.identity)
    }

    @Test
    fun sitesAndLinks() {
        val l = fixture(SitesList.serializer(), "sites.json")
        assertTrue(l.items.isNotEmpty() && l.canManage)
        assertEquals(listOf("tower", "station", "office", "box", "other"), l.types.map { it.key })
        assertEquals(setOf("wireless", "fiber", "cable", "other"), l.linkTypes.map { it.key }.toSet())
        assertTrue(l.items.all { it.id > 0 && it.name.isNotBlank() })

        val d = fixture(SiteDetail.serializer(), "site.json")
        assertEquals("station", d.site.type)
        assertNull(d.site.lat)
        val link = d.links.single()
        assertEquals(1L, link.otherId)
        assertEquals("1 Gbps", link.capacity)
        assertTrue(d.sites.any { it.id == 1L })

        val main = fixture(SiteDetail.serializer(), "site1.json")
        assertTrue(main.site.lat != null && main.site.lng != null)
    }

    @Test
    fun tunnels() {
        val off = AppJson.decodeFromString(TunnelsList.serializer(), """{"ok":true,"available":false,"items":[]}""")
        assertFalse(off.available)
        val on = AppJson.decodeFromString(
            TunnelsList.serializer(),
            """{"ok":true,"available":true,"items":[{"id":3,"name":"برج الواحة","address":"10.99.0.3","connected":true,"handshake":"2026-12-06 08:00:00","rx":1024,"tx":2048,"router_id":null,"router":null}]}""",
        )
        val t = on.items.single()
        assertTrue(t.connected)
        assertNull(t.routerId)
        val created = AppJson.decodeFromString(TunnelScript.serializer(), """{"ok":true,"id":3,"name":"برج الواحة","address":"10.99.0.3","script":"/interface wireguard add"}""")
        assertEquals(3L, created.id)
        assertTrue(created.script.startsWith("/interface"))
    }

    @Test
    fun subscriberLocation() {
        val d = AppJson.decodeFromString(
            SubscriberDetail.serializer(),
            """{"ok":true,"subscriber":{"id":20,"name":"مازن فارس","username":"u20","plan_id":1,"site_id":4,"site":"برج النصيرات","lat":31.4167123,"lng":34.3500456}}""",
        ).subscriber
        assertEquals(4L, d.siteId)
        assertEquals("برج النصيرات", d.site)
        assertEquals(31.4167123, d.lat!!, 1e-9)
        val bare = AppJson.decodeFromString(SubscriberDetail.serializer(), """{"ok":true,"subscriber":{"id":21,"name":"x","site_id":null,"lat":null}}""").subscriber
        assertNull(bare.siteId)
        assertNull(bare.lng)
        val o = AppJson.decodeFromString(
            SubscriberOptions.serializer(),
            """{"ok":true,"plans":[],"areas":[],"routers":[],"sites":[{"id":1,"name":"برج الرمال"},{"id":4,"name":"برج النصيرات"}],"methods":[]}""",
        )
        assertEquals(listOf(1L, 4L), o.sites.map { it.id })
        assertTrue(AppJson.decodeFromString(SubscriberOptions.serializer(), """{"ok":true}""").sites.isEmpty())
    }

    @Test
    fun actionResultIdentifiesTargets() {
        val obj = AppJson.parseToJsonElement("""{"ok":true,"message":"تم","redirect":"/jobs/42"}""") as kotlinx.serialization.json.JsonObject
        val r = ActionResult("تم", null, "/jobs/42", obj)
        assertEquals(42L, r.jobId)
        val created = ActionResult(null, null, "/routers/9", obj)
        assertEquals(9L, created.newId)
        assertNull(created.jobId)
    }
}
