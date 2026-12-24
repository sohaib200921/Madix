package com.madixnexus.android.data

import com.madixnexus.android.core.AppJson
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** ما تقرؤه الخريطة من الخادم: الاستهلاك، وإعادة تشغيل اليوم، والحالة الحية */
class MapModelsTest {

    private fun json(s: String) = AppJson.parseToJsonElement(s) as JsonObject

    @Test
    fun heatReadsShortRows() {
        val h = MapHeat.of(json("""{"ok":true,"sites":[[1,31.5,34.4,123456789012],[2,"31.6","34.5",5],[3,1]],"areas":[["الرمال",15],[null,3]]}"""))
        assertEquals(listOf(1L, 2L), h.sites.map { it.id })
        assertEquals(123456789012L, h.sites[0].bytes)
        assertEquals(31.6, h.sites[1].lat, 0.0)
        assertEquals(listOf("الرمال", null), h.areas.map { it.name })
        assertTrue(MapHeat.of(json("""{"ok":true}""")).sites.isEmpty())
    }

    /** يوم فيه موقعان: قراءات في الخانات المذكورة فقط */
    private fun day(date: String, vararg slots: Int): MapReplay {
        val row = (0 until 96).joinToString(",") { if (it in slots) "[2,${if (it == 5) 1 else 0},${it + 1}]" else "null" }
        return MapReplay.of(json("""{"ok":true,"date":"$date","min":"2026-11-25","max":"2026-12-24","start":1000000,"sites":{"1":[$row],"4":[$row]}}"""))
    }

    @Test
    fun replaySumsSites() {
        val d = day("2026-12-20", 4, 5)
        assertEquals(12, d.clients(5))
        assertEquals(2, d.downSites(5))
        assertEquals(0, d.downSites(4))
        assertEquals(-1, d.cell(1, 5)!!.state)
        assertEquals(1, d.cell(4, 4)!!.state)
        assertNull(d.cell(1, 6))
        assertNull(d.cell(9, 5))
        assertEquals(0, d.clients(6))
        assertEquals(listOf("00:00", "14:30", "23:45"), listOf(0, 58, 95).map(MapReplay::time))
        // بلا قراءات يصل مصفوفة فارغة
        assertEquals(0, MapReplay.of(json("""{"date":"2026-12-20","min":"","max":"2026-12-24","start":0,"sites":[]}""")).clients(3))
    }

    @Test
    fun todayEndsNow() {
        fun ms(slot: Int) = (1_000_000L + slot * 900 + 30) * 1000
        // يوم مضى كامل
        assertEquals(95, day("2026-12-20", 1).last(ms(3)))
        // اليوم: عند ربع الساعة الحالي، وإن بدأ تواً بلا قراءات فالذي قبله
        assertEquals(6, day("2026-12-24", 5, 6).last(ms(6)))
        assertEquals(6, day("2026-12-24", 5, 6).last(ms(7)))
        // توقفت المراقبة من زمن: يبقى الوقت الحالي وتظهر الفجوة
        assertEquals(20, day("2026-12-24", 5, 6).last(ms(20)))
        assertEquals(0, day("2026-12-24").last(0))
        assertEquals(95, day("2026-12-24").last(ms(400)))
    }

    @Test
    fun liveUpdatesOnlyWhatArrived() {
        val d = MapData(routers = listOf(MapRouter(id = 1, name = "أ", status = "online", clients = 3, bps = 10), MapRouter(id = 2, name = "ب", status = "online")))
        assertTrue(d.with(emptyMap()) === d)
        val n = d.with(mapOf(2L to MapLive(2, "offline", 7, 99), 5L to MapLive(5, "online")))
        assertEquals(listOf("online", "offline"), n.routers.map { it.status })
        assertEquals(listOf(3, 7), n.routers.map { it.clients })
        assertEquals("ب", n.routers[1].name)
        assertEquals(99L, n.routers[1].bps)
    }
}
