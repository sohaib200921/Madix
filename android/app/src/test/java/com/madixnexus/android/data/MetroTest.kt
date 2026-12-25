package com.madixnexus.android.data

import com.madixnexus.android.core.Fmt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * منطق «مسارات الشبكة» بالحالات نفسها التي يتحقق منها الموقع (dev/verify-metro.js):
 * حالة كل برج، تجميع الانقطاعات على مسار واحد، المحاكاة، وتوقّع الاختناق.
 */
class MetroTest {

    /** ستة مواقع: 1 مصدر، 2 و5 تحته، 3 و4 تحت 2، و6 تحت 5. الأجهزة 2 و3 و4 تنقطع تباعاً */
    private class Fixture {
        val parents = mapOf(1L to null, 2L to 1L, 3L to 2L, 4L to 2L, 5L to 1L, 6L to 5L)
        val profiles = parents.mapValues { (id, parent) ->
            mutableListOf(MetroProfile(time = 50, parent = parent, gateway = id, source = parent == null))
        }
        val subs = mutableMapOf<Long, Long?>(1L to 0, 2L to 0, 3L to 48, 4L to 36, 5L to 5, 6L to 7)
        var metrics3: List<LongArray>? = null
        var outages3: Boolean = true

        private fun metrics(id: Long): List<MetroMetric> {
            if (id == 3L) metrics3?.let { rows -> return rows.map { MetroMetric(it[0], it[1] != 0L, null, null, null) } }
            val list = mutableListOf(
                MetroMetric(100, true, 20, 1e6, 2e6),
                MetroMetric(200, true, 18, 2e6, 1e6),
            )
            if (id in 2..4) list.add(MetroMetric(200 + id, false, null, null, null))
            list.add(MetroMetric(300 + id, true, 10, 3e6, 1e6))
            return list
        }

        fun data(): MetroWindow {
            val sites = parents.keys.map { id -> MetroSite(id, "موقع $id", listOf(id), profiles.getValue(id).toList(), subs[id]) }
            val devices = parents.keys.map { id ->
                val down = id in 2..4 && (id != 3L || outages3)
                MetroDevice(
                    id = id, name = "جهاز $id", site = id, metrics = metrics(id),
                    power = if (id == 2L) listOf(MetroPower(106, 12.8, 30.0), MetroPower(168, 10.7, 31.0)) else emptyList(),
                    quality = if (id == 2L) listOf(MetroQuality(187, 18.0, -70.0)) else emptyList(),
                    outages = if (down) listOf(MetroOutage(id, 200 + id, 300 + id, "unknown", "auto")) else emptyList(),
                )
            }
            return window(sites, devices, ttl = 120, powerTtl = 120, linkTtl = 120)
        }

        fun at(t: Long) = MetroModel.scene(data(), t)
    }

    private fun Fixture.node(t: Long, id: Long) = at(t).nodes.getValue(id)

    @Test
    fun readingsFollowTheTimeline() {
        val f = Fixture()
        assertEquals("no future sample", "unknown", f.node(99, 2).state)
        assertEquals("complete session total", 120L, MetroModel.clients(f.data(), 100))
        assertEquals("pre-event voltage", 12.8, f.node(150, 2).reading.power!!.volt!!, 0.0)
        assertEquals("loss event", 18.0, f.node(188, 2).reading.link!!.loss!!, 0.0)
        assertEquals("before outage", 0, f.at(201).groups.size)
        assertEquals("ordered progression", listOf(2L, 3L), f.at(203).groups[0].members)
        val one = f.at(205).groups
        assertEquals("one incident", 1, one.size)
        assertEquals(2L, one[0].id)
        assertEquals(listOf(2L, 3L, 4L), one[0].members)
        assertEquals(202L, one[0].since)
        assertEquals("84 subscriptions", 84L, one[0].subs)
        assertTrue(one[0].likely)
        assertEquals("independent path stays online", "up", f.node(205, 5).state)
        assertNull("incomplete session count is not zero", MetroModel.clients(f.data(), 205))
        assertEquals("end of outage excluded", 0, f.node(302, 2).reading.outages.size)
        assertEquals("recovered download rate", 3.0, f.node(305, 4).reading.rx!!, 0.0)
        assertEquals("fully recovered", 0, f.at(310).groups.size)
        assertEquals("stale is not down", "unknown", f.node(500, 2).state)
        assertNull("expire old voltage", f.node(500, 2).reading.power)
    }

    @Test
    fun rolesNameTheLikelyOrigin() {
        val s = Fixture().at(205)
        assertEquals("suspect", s.nodes.getValue(2).status)
        assertEquals("branch", s.nodes.getValue(3).status)
        assertEquals("up", s.nodes.getValue(1).status)
        assertEquals(listOf(2L, 5L), s.nodes.getValue(1).children)
    }

    @Test
    fun longPathsSplitIntoSuccessiveIncidents() {
        // أرقام الفروع قبل أرقام آبائها هنا. الدقائق الخمس تبدأ من الجذر لا من كل قفزة.
        fun chain(rootTime: Long): MetroWindow {
            val rows = listOf(Triple(1L, 2L, 700L), Triple(2L, 3L, 640L), Triple(3L, 4L, 400L), Triple(4L, null, 200L))
            val sites = rows.map { (id, parent, _) ->
                val time = if (id == 4L) rootTime else 50
                MetroSite(id, "موقع $id", listOf(id), listOf(MetroProfile(time = time, gateway = id, parent = parent, source = parent == null)), id)
            }
            val devices = rows.map { (id, _, since) -> MetroDevice(id, "جهاز $id", id, listOf(MetroMetric(since, false, null, null, null))) }
            return window(sites, devices, ttl = 120, powerTtl = null, linkTtl = null)
        }
        val incidents = MetroModel.scene(chain(50), 710).groups
        assertEquals("successive incidents on a long path", listOf(4L to 7L, 2L to 3L), incidents.map { it.id to it.subs })
        assertTrue("origin belongs to its own incident", incidents.all { it.id in it.members })
        assertEquals("late child starts a new time window", 640L, incidents[1].since)
        assertFalse("feed confirmation after onset cannot establish the origin", MetroModel.scene(chain(250), 710).groups[0].likely)
    }

    @Test
    fun feedChangesAndGapsAreRespected() {
        val f = Fixture()
        f.profiles.getValue(3).add(MetroProfile(time = 202, gateway = 3, parent = 2, backup = 5))
        assertEquals("alternate feed excluded from attribution", listOf<Long?>(36, 48), f.at(205).groups.map { it.subs })
        f.profiles.getValue(3).removeAt(1)

        f.profiles.getValue(2)[0] = f.profiles.getValue(2)[0].copy(uncertain = true)
        assertFalse("unverified upstream cannot be a likely origin", f.at(205).groups[0].likely)
        f.profiles.getValue(2)[0] = f.profiles.getValue(2)[0].copy(uncertain = false)

        f.profiles.getValue(3)[0] = f.profiles.getValue(3)[0].copy(time = 206)
        assertEquals("later feed configuration cannot rewrite history", listOf(2L, 4L), f.at(205).groups[0].members)
        f.profiles.getValue(3)[0] = f.profiles.getValue(3)[0].copy(time = 50)

        f.metrics3 = emptyList()
        assertEquals("outage log without a poll is distinct", "record", f.node(205, 3).state)
        f.outages3 = false
        assertEquals("measurement gap", "unknown", f.node(205, 3).state)
        assertEquals("unknown excluded from impact", 36L, f.at(205).groups[0].subs)
        f.subs[2] = null
        assertNull("no subscriber permission", f.at(205).groups[0].subs)
    }

    @Test
    fun simulationMatchesTheWebsite() {
        assertEquals("market 20", Simulation(240.0, 80.0, 60.0, 15.0, 5, "safe"), MetroModel.simulate(180.0, 300.0, 85.0, 20.0, 3.0))
        assertEquals("market 45", Simulation(315.0, 105.0, -15.0, -60.0, 0, "excess"), MetroModel.simulate(180.0, 300.0, 85.0, 45.0, 3.0))
        assertEquals("only margin exceeded", "margin", MetroModel.simulate(180.0, 300.0, 85.0, 30.0, 3.0)!!.state)
        assertEquals("exact threshold", 0L, MetroModel.simulate(180.0, 300.0, 85.0, 25.0, 3.0)!!.slots)
        assertNull("absent peak", MetroModel.simulate(null, 300.0, 85.0, 25.0, 3.0))
        assertEquals("measured zero", 0.0, MetroModel.simulate(0.0, 300.0, 85.0, 0.0, 3.0)!!.load, 0.0)
        assertNull("zero capacity rejected", MetroModel.simulate(100.0, 0.0, 85.0, 20.0, 3.0))
        assertNull("noninteger subscriber count", MetroModel.simulate(100.0, 300.0, 85.0, 1.5, 3.0))
        assertNull("zero demand rejected", MetroModel.simulate(100.0, 300.0, 85.0, 1.0, 0.0))
    }

    @Test
    fun forecastMatchesTheWebsite() {
        val days = (0 until 8).map { Triple("2026-04-0${it + 1}", 100.0 + it * 5, 20) }
        fun forecast(d: List<Triple<String, Double, Int>>, limit: Double = 165.0) = MetroModel.forecast(d, "2026-04-09", limit)
        assertEquals("trend uses calendar days", 5L, forecast(days).eta)
        assertEquals("few days", "sparse", forecast(days.drop(2)).status)
        assertEquals("low hourly coverage", "sparse", forecast(days.map { it.copy(third = 1) }).status)
        assertEquals("existing pressure", "reached", forecast(days, 120.0).status)
        assertEquals("flat trend", "stable", forecast(days.map { Triple(it.first, 50.0, 24) }).status)
        assertEquals("forecast horizon", "far", forecast(days, 900.0).status)
        assertEquals("unreliable fit", "irregular", forecast(days.mapIndexed { i, d -> Triple(d.first, if (i % 2 == 1) 140.0 else 70.0, 20) }).status)
        assertEquals("no limit", "noLimit", forecast(days, 0.0).status)
    }

    @Test
    fun parsesTheServerReply() {
        // الأرقام قد تصل نصوصاً، والكائن الفارغ يصل [] من PHP
        val json = Json.parseToJsonElement(
            """{"start":1000,"end":4600,"live":true,"ttl":600,"powerTtl":600,"linkTtl":240,
            "sites":{"3":{"id":3,"name":"ب","devices":[7],"profiles":[{"time":10,"revision":"4","gateway":7,"source":true,"parent":null,"backup":null,"uncertain":false,"capacity":"120.50"}],"subs":3},
                     "1":{"id":1,"name":"أ","devices":[],"profiles":[],"subs":null}},
            "devices":{"7":{"name":"ج","site":3,"metrics":[[4590,1,"12","2500000",null],[4500,0,null,null,null]],
                "power":[[4500,"12.80","31"]],"quality":[],"outages":[[9,4400,null,"power","auto"]]}},
            "events":[[4550,3,"تنبيه"]],"links":[],"manage":false,"zone":"Asia/Gaza","stamp":"2026-12-20T20:17","target":4600}""",
        ).jsonObject
        val w = MetroWindow.parse(json)
        assertEquals("sites in id order", listOf(1L, 3L), w.sites.keys.toList())
        assertEquals(120.5, w.sites.getValue(3).profiles[0].capacity!!, 0.0)
        assertEquals(4L, w.sites.getValue(3).profiles[0].revision)
        assertNull(w.sites.getValue(1).subs)
        val d = w.devices.getValue(7)
        assertEquals("metrics sorted by time", listOf(4500L, 4590L), d.metrics.map { it.t })
        assertEquals(12L, d.metrics[1].clients)
        assertEquals(12.8, d.power[0].volt!!, 0.0)
        assertTrue(w.links.isEmpty())
        val n = MetroModel.scene(w, 4600).nodes.getValue(3)
        assertEquals("up", n.state)
        assertEquals(2.5, n.reading.rx!!, 1e-9)
        assertEquals("unknown", MetroModel.scene(w, 4600).nodes.getValue(1).state)

        val cap = MetroCapacity.parse(
            Json.parseToJsonElement(
                """{"rows":{"r7":{"name":"ب · ج","site":3,"days":[["2026-12-19",94.6,24],["2026-12-20","100",3]],"capacity":null,"source":true},
                "l2":{"name":"خط","site":null,"days":[],"capacity":50}},"today":"2026-12-20"}""",
            ).jsonObject,
        )
        assertEquals(listOf("r7", "l2"), cap.rows.map { it.key })
        assertEquals(100.0, cap.byKey.getValue("r7").peak!!, 0.0)
        assertTrue(cap.byKey.getValue("l2").isLine)
        assertNull(cap.byKey.getValue("l2").peak)
    }

    @Test
    fun eventsAndTextsMatchTheWebsite() {
        val f = Fixture()
        val w = f.data().let {
            MetroWindow(0, 400, false, it.ttl, it.powerTtl, it.linkTtl, false, "UTC", "", 400, it.sites, it.devices, emptyList(), emptyMap())
        }
        val titles = MetroModel.events(w).filter { it.site == 2L }.map { it.t to it.title }
        assertEquals(
            listOf(168L to "انخفاض الجهد · \u206610.7 V\u2069", 187L to "فقد الحزم · \u206618%\u2069", 202L to "بدء الانقطاع ${Fmt.id(2)}", 302L to "انتهاء الانقطاع ${Fmt.id(2)}"),
            titles,
        )
        assertEquals("1,234.57", MetroModel.number(1234.567))
        assertEquals("0", MetroModel.number(-0.0001))
        assertEquals("2 ساعة و5 دقيقة", MetroModel.span(7500))
        assertEquals("1 يوم و3 ساعة", MetroModel.span(97_500))
        assertEquals("40 ثانية", MetroModel.span(40))
    }
}

private fun window(sites: List<MetroSite>, devices: List<MetroDevice>, ttl: Long, powerTtl: Long?, linkTtl: Long?) =
    MetroWindow(
        start = 0, end = 1000, live = true, ttl = ttl, powerTtl = powerTtl, linkTtl = linkTtl, manage = false,
        zone = "UTC", stamp = "", target = 1000,
        sites = sites.associateBy { it.id }, devices = devices.associateBy { it.id }, events = emptyList(), links = emptyMap(),
    ).also { MetroModel.prepare(it) }
