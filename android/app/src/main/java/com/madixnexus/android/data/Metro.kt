package com.madixnexus.android.data

import androidx.compose.runtime.getValue
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.arr
import com.madixnexus.android.core.bool
import com.madixnexus.android.core.long
import com.madixnexus.android.core.str
import com.madixnexus.android.ui.screens.network.matches
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

// ---------------------------------------------------------------------
// مسارات الشبكة: نافذة ساعة من القراءات كما يرسلها الخادم (metro/window)
// ومنطق الموقع نفسه (metro-model.js) لحساب حالة كل برج وحوادث الانقطاع
// المشتركة، ومختبر السعة (metro/capacity).
// ---------------------------------------------------------------------

/** قراءة جهاز: الوقت، الاتصال، الجلسات، التنزيل والرفع (bps). downSince بداية انقطاع متصل */
class MetroMetric(val t: Long, val online: Boolean, val clients: Long?, val rx: Double?, val tx: Double?) {
    var downSince: Long? = null
}

/** قراءة الطاقة: الجهد والحرارة */
class MetroPower(val t: Long, val volt: Double?, val temp: Double?)

/** جودة الرابط: أعلى فقد وأضعف إشارة */
class MetroQuality(val t: Long, val loss: Double?, val dbm: Double?)

/** انقطاع مسجّل. end فارغ ما دام مستمراً */
class MetroOutage(val id: Long, val start: Long, val end: Long?, val cause: String?, val source: String?)

/** نسخة من ضبط التغذية والسعة لموقع، من وقت حفظها */
data class MetroProfile(
    val time: Long,
    val revision: Long = 0,
    val gateway: Long? = null,
    val source: Boolean = false,
    val parent: Long? = null,
    val backup: Long? = null,
    val uncertain: Boolean = false,
    val capacity: Double? = null,
)

/** برج أو موقع. subs فارغ لمن لا يرى المشتركين */
class MetroSite(val id: Long, val name: String, val devices: List<Long>, val profiles: List<MetroProfile>, val subs: Long?)

class MetroDevice(
    val id: Long,
    val name: String,
    val site: Long,
    metrics: List<MetroMetric>,
    val power: List<MetroPower> = emptyList(),
    val quality: List<MetroQuality> = emptyList(),
    val outages: List<MetroOutage> = emptyList(),
) {
    /** بترتيب الوقت: القراءة الحية تصل آخر القائمة */
    val metrics: List<MetroMetric> = metrics.sortedBy { it.t }
}

/** حدث في الساعة المعروضة. device اسم الجهاز إن كان الحدث منه */
data class MetroEvent(val t: Long, val site: Long, val title: String, val device: String? = null)

class MetroWindow(
    val start: Long,
    val end: Long,
    val live: Boolean,
    val ttl: Long,
    val powerTtl: Long?,
    val linkTtl: Long?,
    val manage: Boolean,
    val zone: String,
    val stamp: String,
    val target: Long,
    /** بترتيب الأرقام كما يعرضها الموقع */
    val sites: Map<Long, MetroSite>,
    val devices: Map<Long, MetroDevice>,
    val events: List<MetroEvent>,
    /** لكل موقع: رقم الرابط ← الموقع في طرفه الآخر */
    val links: Map<Long, Map<Long, Long>>,
) {
    companion object {
        fun parse(o: JsonObject): MetroWindow {
            val sites = o.entries("sites").mapNotNull { (k, v) ->
                val s = v as? JsonObject ?: return@mapNotNull null
                val id = s.long("id") ?: k.toLongOrNull() ?: return@mapNotNull null
                MetroSite(
                    id = id,
                    name = s.str("name").orEmpty(),
                    devices = s.arr("devices").orEmpty().mapNotNull { it.num()?.toLong() },
                    profiles = s.arr("profiles").orEmpty().mapNotNull { p -> (p as? JsonObject)?.let(::profile) },
                    subs = s.long("subs"),
                )
            }.sortedBy { it.id }.associateBy { it.id }
            val devices = o.entries("devices").mapNotNull { (k, v) ->
                val d = v as? JsonObject ?: return@mapNotNull null
                val id = k.toLongOrNull() ?: return@mapNotNull null
                MetroDevice(
                    id = id,
                    name = d.str("name").orEmpty(),
                    site = d.long("site") ?: 0,
                    metrics = d.rows("metrics").mapNotNull { r ->
                        val t = r.at(0)?.toLong() ?: return@mapNotNull null
                        MetroMetric(t, (r.at(1) ?: 0.0) != 0.0, r.at(2)?.toLong(), r.at(3), r.at(4))
                    },
                    power = d.rows("power").mapNotNull { r -> r.at(0)?.let { MetroPower(it.toLong(), r.at(1), r.at(2)) } },
                    quality = d.rows("quality").mapNotNull { r -> r.at(0)?.let { MetroQuality(it.toLong(), r.at(1), r.at(2)) } },
                    outages = d.rows("outages").mapNotNull { r ->
                        val id2 = r.at(0)?.toLong() ?: return@mapNotNull null
                        val start = r.at(1)?.toLong() ?: return@mapNotNull null
                        MetroOutage(id2, start, r.at(2)?.toLong(), r.text(3), r.text(4))
                    },
                )
            }.sortedBy { it.id }.associateBy { it.id }
            val events = o.arr("events").orEmpty().mapNotNull { e ->
                val r = e as? JsonArray ?: return@mapNotNull null
                val t = r.at(0)?.toLong() ?: return@mapNotNull null
                MetroEvent(t, r.at(1)?.toLong() ?: 0, r.text(2).orEmpty())
            }
            val links = o.entries("links").mapNotNull { (k, v) ->
                val site = k.toLongOrNull() ?: return@mapNotNull null
                val m = (v as? JsonObject)?.entries?.mapNotNull { (lk, lv) ->
                    val link = lk.toLongOrNull() ?: return@mapNotNull null
                    val other = lv.num()?.toLong() ?: return@mapNotNull null
                    link to other
                }?.sortedBy { it.first }?.toMap().orEmpty()
                site to m
            }.toMap()
            val end = o.long("end") ?: 0
            return MetroWindow(
                start = o.long("start") ?: (end - 3600),
                end = end,
                live = o.bool("live"),
                ttl = o.long("ttl") ?: 600,
                powerTtl = o.long("powerTtl"),
                linkTtl = o.long("linkTtl"),
                manage = o.bool("manage"),
                zone = o.str("zone").orEmpty(),
                stamp = o.str("stamp").orEmpty(),
                target = o.long("target") ?: end,
                sites = sites,
                devices = devices,
                events = events,
                links = links,
            ).also { MetroModel.prepare(it) }
        }

        private fun profile(p: JsonObject) = MetroProfile(
            time = p.long("time") ?: 0,
            revision = p.long("revision") ?: 0,
            gateway = p.long("gateway"),
            source = p.bool("source"),
            parent = p.long("parent"),
            backup = p.long("backup"),
            uncertain = p.bool("uncertain"),
            capacity = p["capacity"].num(),
        )
    }
}

/** سطر في مختبر السعة: برج («r» + رقم الجهاز) أو خط إنترنت («l» + رقمه) */
class CapacityRow(
    val key: String,
    val name: String,
    val site: Long?,
    /** التاريخ، أعلى تنزيل (Mbps)، عدد الساعات التي فيها قراءات */
    val days: List<Triple<String, Double, Int>>,
    val capacity: Double?,
    val source: Boolean,
    val upstream: Long?,
) {
    val isLine: Boolean get() = key.startsWith("l")
    val peak: Double? get() = days.maxOfOrNull { it.second }
}

class MetroCapacity(val rows: List<CapacityRow>, val today: String) {
    val byKey: Map<String, CapacityRow> by lazy { rows.associateBy { it.key } }

    companion object {
        fun parse(o: JsonObject) = MetroCapacity(
            rows = o.entries("rows").mapNotNull { (k, v) ->
                val r = v as? JsonObject ?: return@mapNotNull null
                CapacityRow(
                    key = k,
                    name = r.str("name").orEmpty(),
                    site = r.long("site"),
                    days = r.rows("days").mapNotNull { d ->
                        val date = d.text(0) ?: return@mapNotNull null
                        val peak = d.at(1) ?: return@mapNotNull null
                        Triple(date, peak, d.at(2)?.toInt() ?: 0)
                    },
                    capacity = r["capacity"].num(),
                    source = r.bool("source"),
                    upstream = r.long("upstream"),
                )
            },
            today = o.str("today") ?: Fmt.today().toString(),
        )
    }
}

// قراءة مرنة: الخادم يرسل الأرقام نصوصاً أحياناً، والقائمة الفارغة [] بدل الكائن الفارغ {}

private fun JsonObject.entries(key: String): Set<Map.Entry<String, JsonElement>> = (this[key] as? JsonObject)?.entries ?: emptySet()

private fun JsonObject.rows(key: String): List<JsonArray> = arr(key).orEmpty().mapNotNull { it as? JsonArray }

private fun JsonElement?.num(): Double? {
    val p = this as? JsonPrimitive ?: return null
    if (p is JsonNull) return null
    p.booleanOrNull?.let { return if (it) 1.0 else 0.0 }
    return (p.doubleOrNull ?: p.content.toDoubleOrNull())?.takeIf { it.isFinite() }
}

private fun JsonArray.at(i: Int): Double? = getOrNull(i).num()

private fun JsonArray.text(i: Int): String? = (getOrNull(i) as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content

// ---------------------------------------------------------------------
// المنطق
// ---------------------------------------------------------------------

/** حالة الجهاز في لحظة: up متصل، down منقطع، record انقطاع مسجّل بلا قراءة، unknown بلا قراءة */
class MetroReading(
    val state: String,
    val sample: MetroMetric?,
    val outages: List<MetroOutage>,
    val since: Long?,
    val power: MetroPower?,
    val link: MetroQuality?,
    val clients: Long?,
    /** Mbps */
    val rx: Double?,
    val tx: Double?,
) {
    companion object {
        val Unknown = MetroReading("unknown", null, emptyList(), null, null, null, null, null, null)
    }
}

class MetroGroup(val id: Long, val since: Long?) {
    val members = mutableListOf<Long>()
    var subs: Long? = 0
    var likely = false
}

class MetroNode(val site: MetroSite, val reading: MetroReading, val profile: MetroProfile?, val gateway: Long?) {
    val id: Long get() = site.id
    val name: String get() = site.name
    val parent: Long? get() = profile?.parent
    val backup: Long? get() = profile?.backup
    val state: String get() = reading.state
    val since: Long? get() = reading.since
    val subs: Long? get() = site.subs
    val children = mutableListOf<Long>()
    var group: MetroGroup? = null
        internal set
    /** suspect نقطة مرجّحة، branch متأثر، down منقطع: لأعضاء حادثة فقط */
    var role: String? = null
        internal set
    val status: String get() = role ?: state
}

class MetroScene(val nodes: Map<Long, MetroNode>, val groups: List<MetroGroup>)

/** نتيجة المحاكاة. state: excess فوق السعة، margin فوق حد التخطيط، safe ضمنه */
data class Simulation(val load: Double, val ratio: Double, val spare: Double, val margin: Double, val slots: Long, val state: String)

/** توقّع الاختناق. status: sparse, noLimit, reached, stable, irregular, eta, far */
data class Forecast(val n: Int, val status: String, val slope: Double? = null, val fit: Double? = null, val eta: Long? = null)

object MetroModel {

    private fun <T> latest(rows: List<T>, t: Long, time: (T) -> Long): T? {
        var lo = 0
        var hi = rows.size
        while (lo < hi) {
            val i = (lo + hi) ushr 1
            if (time(rows[i]) <= t) lo = i + 1 else hi = i
        }
        return rows.getOrNull(lo - 1)
    }

    private fun <T> fresh(rows: List<T>, t: Long, ttl: Long?, time: (T) -> Long): T? {
        val row = latest(rows, t, time) ?: return null
        return if (ttl != null && t - time(row) <= ttl) row else null
    }

    /** يحدد بداية كل انقطاع متصل */
    fun prepare(data: MetroWindow) {
        val gap = max(660, data.ttl)
        for (d in data.devices.values) {
            var lastDown: MetroMetric? = null
            for (m in d.metrics) {
                if (m.online) {
                    lastDown = null
                    continue
                }
                val contiguous = lastDown != null && m.t - lastDown.t <= gap
                m.downSince = m.downSince ?: if (contiguous) lastDown.downSince else m.t
                lastDown = m
            }
        }
    }

    fun reading(d: MetroDevice, data: MetroWindow, t: Long): MetroReading {
        val recent = latest(d.metrics, t) { it.t }
        val sample = recent?.takeIf { t - it.t <= if (it.online) data.ttl else max(660, data.ttl) }
        val outages = d.outages.filter { it.start <= t && (it.end == null || it.end > t) }
        val down = sample != null && !sample.online
        val state = when {
            sample != null -> if (down) "down" else "up"
            outages.isNotEmpty() -> "record"
            else -> "unknown"
        }
        val since = if (down) {
            (listOf(sample.t, sample.downSince ?: sample.t) + outages.filter { it.source == "auto" }.map { it.start }).min()
        } else null
        val up = state == "up"
        return MetroReading(
            state = state,
            sample = sample,
            outages = outages,
            since = since,
            power = fresh(d.power, t, data.powerTtl) { it.t },
            link = fresh(d.quality, t, data.linkTtl) { it.t },
            clients = if (up) sample!!.clients else null,
            rx = if (up) sample!!.rx?.div(1e6) else null,
            tx = if (up) sample!!.tx?.div(1e6) else null,
        )
    }

    /** حالة كل موقع، وتجميع الانقطاعات المتتالية خلال خمس دقائق على مسار تغذية واحد */
    fun scene(data: MetroWindow, t: Long): MetroScene {
        val nodes = LinkedHashMap<Long, MetroNode>()
        val groups = LinkedHashMap<Long, MetroGroup>()
        for (s in data.sites.values) {
            val profile = latest(s.profiles, t) { it.time }
            val gateway = if (profile != null) profile.gateway else s.devices.singleOrNull()
            val device = gateway?.let { data.devices[it] }
            val stats = if (device != null) reading(device, data, t) else MetroReading.Unknown
            nodes[s.id] = MetroNode(s, stats, profile, gateway)
        }
        for (n in nodes.values) {
            n.parent?.let { nodes[it] }?.children?.add(n.id)
            if (n.state != "down" || n.group != null) continue
            var top = n
            val path = mutableListOf(n)
            val seen = mutableSetOf(top.id)
            while (top.group == null && top.parent != null && top.backup == null && top.profile?.uncertain != true) {
                val parent = nodes[top.parent] ?: break
                val ts = top.since ?: break
                val ps = parent.since
                if (parent.id in seen || parent.state != "down" || (top.profile?.time ?: 0) > ts ||
                    ps == null || ps > ts || ts - ps > 300
                ) break
                top = parent
                if (top.group == null) path.add(top)
                seen.add(top.id)
            }
            var group = top.group
            while (path.isNotEmpty()) {
                val node = path.removeAt(path.lastIndex)
                val g = group
                if (g == null || (node.since ?: 0) - (g.since ?: 0) > 300) {
                    group = MetroGroup(node.id, node.since).also { groups[node.id] = it }
                }
                val cur = group
                cur.members.add(node.id)
                cur.subs = cur.subs?.let { a -> node.subs?.let { a + it } }
                node.group = cur
            }
        }
        for (g in groups.values) {
            val n = nodes.getValue(g.id)
            val p = n.profile
            g.likely = g.members.size > 1 && n.backup == null && p != null && !p.uncertain &&
                n.since != null && p.time <= n.since!! &&
                (p.source || n.parent?.let { nodes[it] }?.state == "up")
            for (id in g.members) nodes.getValue(id).role = if (id != g.id) "branch" else if (g.likely) "suspect" else "down"
        }
        val sorted = groups.values.sortedWith(compareByDescending<MetroGroup> { it.members.size }.thenBy { it.since ?: 0 })
        return MetroScene(nodes, sorted)
    }

    /** مجموع الجلسات المتصلة. فارغ إن نقصت قراءة جهاز واحد: النقص ليس صفراً */
    fun clients(data: MetroWindow, t: Long): Long? {
        var total = 0L
        var count = 0
        for (d in data.devices.values) {
            val m = fresh(d.metrics, t, data.ttl) { it.t }
            if (m == null || !m.online || m.clients == null) return null
            total += m.clients
            count++
        }
        return if (count > 0) total else null
    }

    fun simulate(peak: Double?, capacity: Double?, limit: Double?, added: Double?, demand: Double?): Simulation? {
        if (peak == null || capacity == null || limit == null || added == null || demand == null) return null
        if (!listOf(peak, capacity, limit, added, demand).all { it.isFinite() }) return null
        if (peak < 0 || capacity <= 0 || limit <= 0 || limit > 100 || added < 0 || added != floor(added) ||
            added > 9007199254740991.0 || demand <= 0
        ) return null
        val load = peak + added * demand
        val target = capacity * limit / 100
        return Simulation(
            load = load,
            ratio = load / capacity * 100,
            spare = capacity - load,
            margin = target - load,
            slots = max(0.0, floor((target - load + 1e-9) / demand)).toLong(),
            state = when {
                load > capacity + 1e-9 -> "excess"
                load > target + 1e-9 -> "margin"
                else -> "safe"
            },
        )
    }

    private fun day(s: String): Long? = runCatching { LocalDate.parse(s).toEpochDay() }.getOrNull()

    /** متى تبلغ الذروة اليومية حد التخطيط: انحدار خطي على الأيام المكتملة القراءات */
    fun forecast(days: List<Triple<String, Double, Int>>, today: String, target: Double?): Forecast {
        val now = day(today) ?: return Forecast(0, "sparse")
        val points = days.mapNotNull { (date, peak, hours) ->
            val d = day(date) ?: return@mapNotNull null
            if (hours >= 18 && d < now) (d - now).toDouble() to peak else null
        }
        val n = points.size
        val out = Forecast(n, "sparse")
        if (n < 7 || points[n - 1].first < -2 || points[0].first < -2.0 * n) return out
        fun avg(f: (Pair<Double, Double>) -> Double) = points.sumOf(f) / n
        val x = avg { it.first }
        val y = avg { it.second }
        val vx = avg { (it.first - x) * (it.first - x) }
        val vy = avg { (it.second - y) * (it.second - y) }
        val slope = avg { (it.first - x) * (it.second - y) } / vx
        val fit = if (vy != 0.0) slope * slope * vx / vy else 0.0
        val base = out.copy(slope = slope, fit = fit)
        if (target == null || !target.isFinite() || target == 0.0) return base.copy(status = "noLimit")
        if (points[n - 1].second >= target) return base.copy(status = "reached")
        if (slope <= 0) return base.copy(status = "stable")
        if (fit < 0.5) return base.copy(status = "irregular")
        val eta = max(0.0, ceil((target - y) / slope + x)).toLong()
        return base.copy(status = if (eta <= 90) "eta" else "far", eta = eta)
    }

    /** أحداث الساعة: من التنبيهات، وبدء الانقطاع وانتهاؤه، وتغيّر الاتصال، وانخفاض الجهد، وفقد الحزم */
    fun events(data: MetroWindow): List<MetroEvent> {
        val out = data.events.toMutableList()
        for (d in data.devices.values) {
            fun add(t: Long?, title: String) {
                if (t != null && t != 0L && t >= data.start && t <= data.end) out.add(MetroEvent(t, d.site, title, d.name))
            }
            for (o in d.outages) {
                add(o.start, "بدء الانقطاع #${o.id}")
                add(o.end, "انتهاء الانقطاع #${o.id}")
            }
            d.metrics.forEachIndexed { i, m ->
                if ((i == 0 && m.online) || (i > 0 && d.metrics[i - 1].online == m.online) ||
                    d.outages.any { it.start == m.t || it.end == m.t }
                ) return@forEachIndexed
                add(m.t, if (m.online) "عودة الاتصال" else "انقطاع الاتصال")
            }
            d.power.forEachIndexed { i, p ->
                val prev = d.power.getOrNull(i - 1) ?: return@forEachIndexed
                val ttl = data.powerTtl ?: return@forEachIndexed
                val v = p.volt ?: return@forEachIndexed
                val pv = prev.volt ?: return@forEachIndexed
                if (p.t - prev.t <= ttl && pv - v >= 0.5) add(p.t, "انخفاض الجهد · \u2066${number(v)} V\u2069")
            }
            d.quality.forEachIndexed { i, q ->
                val loss = q.loss ?: return@forEachIndexed
                val before = d.quality.getOrNull(i - 1)?.loss
                if (loss >= 5 && !(before != null && before >= 5)) add(q.t, "فقد الحزم · \u2066${number(loss)}%\u2069")
            }
        }
        return out.sortedBy { it.t }
    }

    /** رقم بفاصل الآلاف وحتى منزلتين عشريتين، كما في الموقع */
    fun number(v: Double): String {
        val r = BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP)
        return DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US)).format(if (r.signum() == 0) BigDecimal.ZERO else r)
    }

    /** مدة بالعربية بأكبر وحدتين، مثل «2 ساعة و5 دقيقة» */
    fun span(sec: Long): String {
        val s = max(0, sec)
        val d = s / 86400
        val h = s % 86400 / 3600
        val m = s % 3600 / 60
        val parts = mutableListOf<String>()
        if (d > 0) parts.add("$d يوم")
        if (h > 0) parts.add("$h ساعة")
        if (m > 0 && d == 0L) parts.add("$m دقيقة")
        if (parts.isEmpty()) parts.add("$s ثانية")
        return parts.take(2).joinToString(" و")
    }

    internal fun clamp(t: Long, data: MetroWindow): Long = min(data.end, max(data.start, t))

    /**
     * أقل هامش على المسار المقاس: من البرج المختار صعوداً عبر التغذية الرئيسية حتى المصدر.
     * uncertain حين ينقطع المسار (بلا سعة أو قراءات، أو له تغذية بديلة)
     */
    fun tightest(cap: MetroCapacity, row: CapacityRow, sim: Simulation, limit: Double, added: Double, demand: Double): Tightest {
        val chain = mutableListOf(row to sim)
        var at = row
        var uncertain = false
        val seen = mutableSetOf(row.key)
        while (at.site != null && !at.source) {
            val up = at.upstream?.let { cap.byKey["r$it"] }
            val upCap = up?.capacity
            val next = if (up == null || upCap == null || upCap == 0.0 || up.days.isEmpty() || up.key in seen) null
            else simulate(up.peak, upCap, limit, added, demand)
            if (up == null || next == null) {
                uncertain = true
                break
            }
            seen.add(up.key)
            chain.add(up to next)
            at = up
        }
        val (r, s) = chain.minBy { it.second.margin }
        return Tightest(r, s, uncertain)
    }

    /** قيمة حقل رقمي كما يقبلها الموقع: ضمن الحدين، وعدد صحيح حيث يلزم. الأرقام العربية مقبولة */
    fun input(raw: String, min: Double, max: Double, integer: Boolean = false): Double? {
        val s = latin(raw).trim()
        if (!Regex("^(\\d+\\.?\\d*|\\.\\d+)$").matches(s)) return null
        val v = s.toDoubleOrNull() ?: return null
        if (v < min || v > max || (integer && v != floor(v))) return null
        return v
    }

    fun latin(raw: String): String = buildString {
        for (ch in raw) append(
            when (ch) {
                in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
                in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
                '\u066B' -> '.'
                else -> ch
            },
        )
    }

    /** قيمة رقمية في حقل نصي بلا أصفار زائدة */
    fun plain(v: Double?): String = v?.let { BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }.orEmpty()
}

class Tightest(val row: CapacityRow, val sim: Simulation, val uncertain: Boolean)
