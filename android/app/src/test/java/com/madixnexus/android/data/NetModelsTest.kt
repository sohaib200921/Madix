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
    fun cablesIndexAndPorts() {
        val i = fixture(CablesIndex.serializer(), "cables.json")
        assertEquals(8, i.routers.size)
        assertEquals(1L, i.selected)
        assertEquals(2, i.stats.bad)
        assertEquals(8, i.stats.checks)
        assertTrue(i.settings.auto)
        assertEquals(6, i.settings.intervalHours)
        assertEquals(20, i.settings.errorsMin)
        assertNull(i.lastScan)
        assertTrue(i.canDeep)
        val link = i.links.first()
        assertEquals(7L, link.check)
        assertEquals(2L, link.to.id)
        assertEquals("ether5", link.to.port)
        assertEquals(41, link.length)
        assertEquals(4, link.pairs.size)
        assertNull(i.links.first { it.to.kind == "host" }.to.id)
        val h = i.history.first()
        assertEquals(7L, h.routerId)
        assertEquals("deep", h.source)
        assertEquals(23, h.length)

        val p = fixture(CablePorts.serializer(), "cable-ports.json")
        assertEquals(7L, p.router.id)
        assertEquals(6, p.ports.size)
        assertEquals("ether1", p.ports.single { it.wan }.name)
        val e2 = p.ports.first { it.name == "ether2" }
        assertEquals(420L, e2.errors)
        assertEquals("neighbor", e2.peer?.kind)
        assertEquals("bad", e2.last?.level)
        assertEquals(14, p.ports.first { it.name == "ether3" }.linkDowns)
        assertTrue(p.ports.first { it.name == "ether4" }.disabled)
        assertTrue(p.ports.single { it.sfp }.name.startsWith("sfp"))
    }

    @Test
    fun cableResults() {
        val cut = fixture(CableResultReply.serializer(), "cable-test-cut.json").result
        assertEquals("bad", cut.level)
        assertEquals(52, cut.length)
        assertNull(cut.peer)
        assertNull(cut.deepOffer)
        val broken = cut.pairs.single { it.cls == "bad" }
        assertEquals(3, broken.no)
        assertEquals(18, broken.m)
        assertEquals(listOf(4, 5), cut.wires.filter { it.cls == "bad" }.map { it.pin })
        assertEquals("cut", cut.findings.first().code)

        val link = fixture(CableResultReply.serializer(), "cable-test-link.json").result
        assertTrue(link.pairs.isEmpty())
        assertEquals(2L, link.peer?.system?.id)
        assertEquals("ether5", link.peer?.remotePort)
        val offer = requireNotNull(link.deepOffer)
        assertTrue(offer.ok)
        assertFalse(offer.poe)
        assertEquals(listOf("السرعة", "100 ميغا من أصل 1 جيجا"), link.link[1])
        val fcs = link.counters.first { it.key == "rx-fcs-error" }
        assertEquals(357L, fcs.total)
        assertEquals(3L, fcs.now)
        assertNull(fcs.since)

        val sfp = fixture(CableResultReply.serializer(), "cable-test-sfp.json").result
        assertEquals("ok", sfp.level)
        assertEquals(5, sfp.sfp.size)
        assertTrue(sfp.pairs.isEmpty())

        val deep = fixture(CableResultReply.serializer(), "cable-deep.json").result
        assertTrue(deep.deep)
        assertEquals(41, deep.length)
        assertTrue(deep.pairs.all { it.m == 41 && it.cls == "ok" })

        val saved = fixture(CableResultReply.serializer(), "cable-check.json").result
        assertEquals(7L, saved.id)
        assertEquals(7L, saved.routerId)
        assertEquals("deep", saved.saved?.source)
        assertNull(CableResult().routerId)
    }

    /** بيانات الخريطة بصيغة الخادم: روابط المواقع برقم، وروابط الخريطة بين أي نقطتين برقم نصي */
    @Test
    fun mapDataWithNodesAndMapLinks() {
        val json = """
            {"ok":true,
             "sites":[{"id":1,"name":"برج الرمال","type":"tower","lat":31.5017,"lng":34.4668,"area":"الرمال","height":30,"address":null,"notes":null,
                       "area_id":2,"routers":2,"subscribers":40,"units":3},
                      {"id":2,"name":"محطة الشاطئ","type":"station","lat":31.53,"lng":34.45,"area":null,"height":null,"address":null,"notes":null,
                       "area_id":null,"routers":1,"subscribers":0,"units":0}],
             "routers":[{"id":7,"name":"راوتر البرج","status":"online","lat":31.5017,"lng":34.4668,"own":false,"clients":25,"cpu":12,
                         "site":"برج الرمال","site_id":1,"bps":1500000},
                        {"id":9,"name":"راوتر منفرد","status":"offline","lat":31.51,"lng":34.47,"own":true,"clients":0,"cpu":null,
                         "site":null,"site_id":null,"bps":0}],
             "nodes":[{"id":3,"name":"راوتر الحي","lat":31.52,"lng":34.46}],
             "subscribers":[{"id":20,"name":"مشترك تجريبي","plan":"10M","site":"برج الرمال","state":"active","online":true,"lat":31.5,"lng":34.466}],
             "links":[{"id":5,"type":"fiber","capacity":"1 Gbps","label":null,
                       "a":{"of":"site","id":1,"name":"برج الرمال","lat":31.5017,"lng":34.4668},"b":{"of":"site","id":2,"name":"محطة الشاطئ","lat":31.53,"lng":34.45}},
                      {"id":"m3","type":"wireless","capacity":null,"label":"خط الحي",
                       "a":{"of":"router","id":9,"name":"راوتر منفرد","lat":31.51,"lng":34.47},"b":{"of":"node","id":3,"name":"راوتر الحي","lat":31.52,"lng":34.46}}],
             "unplaced":{"sites":1,"routers":0}}
        """.trimIndent()
        val d = AppJson.decodeFromString(MapData.serializer(), json)
        assertEquals(2, d.sites.size)
        assertEquals(1L, d.routers.first().siteId)
        assertNull(d.routers.last().siteId)
        assertNull(d.routers.last().cpu)
        assertEquals(MapNode(3, "راوتر الحي", 31.52, 34.46), d.nodes.single())
        assertTrue(d.subscribers.single().online)
        assertEquals(listOf("5", "m3"), d.links.map { it.id })
        val mapLink = d.links.last()
        assertEquals("router" to "node", mapLink.a.of to mapLink.b.of)
        assertEquals(3L, mapLink.b.id)
        assertEquals("خط الحي", mapLink.label)
        // خادم أقدم بلا راوترات على الخريطة
        assertTrue(AppJson.decodeFromString(MapData.serializer(), """{"sites":[],"routers":[],"subscribers":[],"links":[]}""").nodes.isEmpty())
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
