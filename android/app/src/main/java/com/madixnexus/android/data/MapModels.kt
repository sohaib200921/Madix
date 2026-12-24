package com.madixnexus.android.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

// ---------------------------------------------------------------------
// أدوات الخريطة من خادم 2.9.0: العرض المحفوظ، والاستهلاك، وإعادة تشغيل اليوم، والتعديل
// ---------------------------------------------------------------------

/** عرض البداية؛ [saved] اختاره مدير الشبكة، وإلا فالخريطة تُضبط على ما فيها */
@Serializable data class MapView(val lat: Double = 0.0, val lng: Double = 0.0, val zoom: Double = 12.0, val saved: Boolean = false)

/** جهاز MikroTik يمكن وضعه على الخريطة؛ [placed] موضوع عليها الآن */
@Serializable data class MapDevice(val id: Long = 0, val name: String = "", val placed: Boolean = false)
@Serializable data class MapCan(val manage: Boolean = false, val rename: Boolean = false, val subscribers: Boolean = false)

@Serializable
data class MapOptions(
    val view: MapView = MapView(),
    val routers: List<MapDevice> = emptyList(),
    val areas: List<IdName> = emptyList(),
    @SerialName("site_types") val siteTypes: List<KeyLabel> = emptyList(),
    @SerialName("link_types") val linkTypes: List<KeyLabel> = emptyList(),
    val can: MapCan = MapCan(),
)

/** ما لا يظهر على الخريطة لأنه بلا إحداثيات */
@Serializable data class Unplaced(val sites: Int = 0, val routers: Int = 0)

/** حالة جهاز ومروره الآن، من التحديث الدوري الخفيف */
@Serializable data class MapLive(val id: Long = 0, val status: String = "", val clients: Int = 0, val bps: Long = 0)
@Serializable data class MapLiveList(val routers: List<MapLive> = emptyList())

/** البيانات نفسها بآخر حالة للأجهزة */
fun MapData.with(live: Map<Long, MapLive>): MapData =
    if (live.isEmpty()) this
    else copy(routers = routers.map { r -> live[r.id]?.let { r.copy(status = it.status, clients = it.clients, bps = it.bps) } ?: r })

private fun JsonElement?.num(): Double = (this as? JsonPrimitive)?.doubleOrNull ?: 0.0
private fun JsonElement?.whole(): Long = (this as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() } ?: 0L

/** استهلاك المواقع والمناطق في آخر 24 ساعة. يرسلها الخادم صفوفاً مختصرة بلا أسماء حقول */
class MapHeat(val sites: List<Site>, val areas: List<Area>) {
    class Site(val id: Long, val lat: Double, val lng: Double, val bytes: Long)

    /** [name] فارغ لمواقع بلا منطقة */
    class Area(val name: String?, val bytes: Long)

    companion object {
        fun of(o: JsonObject) = MapHeat(
            (o["sites"] as? JsonArray).orEmpty().mapNotNull { it as? JsonArray }.filter { it.size >= 4 }.map { Site(it[0].whole(), it[1].num(), it[2].num(), it[3].whole()) },
            (o["areas"] as? JsonArray).orEmpty().mapNotNull { it as? JsonArray }.filter { it.size >= 2 }.map { Area((it[0] as? JsonPrimitive)?.contentOrNull, it[1].whole()) },
        )
    }
}

/** يوم من قراءات المراقبة: لكل موقع 96 خانة، كل واحدة ربع ساعة */
class MapReplay(val date: String, val min: String, val max: String, val start: Long, private val sites: Map<Long, List<Cell?>>) {

    /** أجهزة الموقع المتصلة والمنقطعة وعدد المتصلين فيه */
    class Cell(val up: Int, val down: Int, val clients: Int) {
        /** حالة الموقع كما ترسمها الخريطة: 1 تعمل، -1 فيها جهاز منقطع */
        val state: Int get() = if (down > 0) -1 else 1
    }

    /** آخر خانة تُعرض: اليوم الحالي ينتهي عند الآن، وربع ساعة بدأ تواً ولم تصل قراءاته يُترك لما قبله */
    fun last(nowMs: Long): Int {
        if (date != max) return SLOTS - 1
        val now = ((nowMs / 1000 - start) / 900).toInt().coerceIn(0, SLOTS - 1)
        return if (now > 0 && !read(now) && read(now - 1)) now - 1 else now
    }

    private fun read(slot: Int) = sites.values.any { it.getOrNull(slot) != null }

    /** null: لا قراءات لهذا الموقع في هذا الوقت */
    fun cell(site: Long, slot: Int): Cell? = sites[site]?.getOrNull(slot)
    fun clients(slot: Int): Int = sites.values.sumOf { it.getOrNull(slot)?.clients ?: 0 }
    fun downSites(slot: Int): Int = sites.values.count { (it.getOrNull(slot)?.down ?: 0) > 0 }

    companion object {
        const val SLOTS = 96

        /** وقت الخانة: 14:30 */
        fun time(slot: Int): String = "%02d:%02d".format(java.util.Locale.US, slot / 4, slot % 4 * 15)

        fun of(o: JsonObject): MapReplay {
            fun text(k: String) = (o[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
            // بلا قراءات يصل مصفوفة فارغة لا كائناً
            val sites = (o["sites"] as? JsonObject).orEmpty().entries.mapNotNull { (id, row) ->
                val key = id.toLongOrNull() ?: return@mapNotNull null
                key to (row as? JsonArray).orEmpty().map { c -> (c as? JsonArray)?.takeIf { it.size >= 3 }?.let { Cell(it[0].whole().toInt(), it[1].whole().toInt(), it[2].whole().toInt()) } }
            }.toMap()
            return MapReplay(text("date"), text("min"), text("max"), o["start"].whole(), sites)
        }
    }
}
