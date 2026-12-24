package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.PowerDetail
import com.madixnexus.android.data.PowerRow
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChartSeries
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.InfoCard
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Runner
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.SeriesChart
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Sparkline
import com.madixnexus.android.ui.components.StatPill
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.PowerDetailR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.settings.decimal
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlin.math.max
import kotlin.math.min

/** تصفية القائمة من بلاطات الأرقام: حالة الجهد، أو الحرارة فوق حدّها */
private fun PowerRow.matches(filter: String): Boolean = when (filter) {
    "" -> true
    "hot" -> heat == "warn" || heat == "crit"
    else -> state == filter
}

private fun volts(v: Double?): String = v?.let { Fmt.ltr("${Fmt.one(it)} V") } ?: "—"
private fun degrees(v: Double?): String = v?.let { Fmt.ltr("${Fmt.one(it)}°") } ?: "—"

@Composable
fun PowerScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val (state, loader) = rememberLoader("power") { app.repo.power() }
    val load by state
    var filter by rememberSaveable { mutableStateOf("") }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen("الطاقة", refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 120.dp) { d ->
            fun pick(k: String) { filter = if (filter == k) "" else k }
            item(key = "counts") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill(Lucide.BatteryCharging, Fmt.int(d.counts.ok), "طبيعي", c.success, filter == "ok", Modifier.weight(1f)) { pick("ok") }
                    StatPill(Lucide.BatteryLow, Fmt.int(d.counts.warn), "منخفض", if (d.counts.warn > 0) c.warning else c.textDim, filter == "warn", Modifier.weight(1f)) { pick("warn") }
                    StatPill(Lucide.TriangleAlert, Fmt.int(d.counts.crit), "حرج", if (d.counts.crit > 0) c.danger else c.textDim, filter == "crit", Modifier.weight(1f)) { pick("crit") }
                    d.counts.hot?.let { hot -> StatPill(Lucide.Thermometer, Fmt.int(hot), "حرارة", if (hot > 0) c.danger else c.textDim, filter == "hot", Modifier.weight(1f)) { pick("hot") } }
                }
            }
            val shown = d.items.filter { it.matches(filter) }
            if (shown.isEmpty()) item(key = "empty") { EmptyState(Lucide.BatteryCharging, if (d.items.isEmpty()) "لا توجد قراءات" else "لا توجد أجهزة بهذه الحالة") }
            shown.forEach { r -> item(key = "p${r.id}") { PowerCard(r) { nav.navigate(PowerDetailR(r.id)) } } }
        }
    }
}

@Composable
private fun PowerCard(r: PowerRow, onClick: () -> Unit) {
    val c = Theme.c
    val st = Status.power(c, r.state)
    val heat = Status.heat(c, r.heat)
    val hot = r.matches("hot")
    val tint = when {
        r.state == "crit" || r.state == "warn" -> st.color
        hot -> heat.color
        else -> null
    }
    Glass(Modifier.fillMaxWidth(), onClick = onClick, tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(r.name, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(r.site ?: Status.router(c, r.status).label, style = Theme.t.caption, color = c.textDim, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                FitText(volts(r.voltage), Theme.t.number, st.color)
                Tag(st.label, st.color)
            }
        }
        if (r.spark.size > 1) {
            Spacer(Modifier.height(10.dp))
            Sparkline(r.spark, Modifier.fillMaxWidth().height(34.dp), color = st.color)
        }
        Spacer(Modifier.height(10.dp))
        Chips {
            if (r.min24 != null && r.max24 != null) Tag("24س: ${Fmt.ltr("${Fmt.one(r.min24)} – ${Fmt.one(r.max24)}")}", c.textDim, icon = Lucide.Zap)
            if (r.temperature != null || r.heatMax24 != null) {
                val now = r.temperature?.let { if (hot) "${degrees(it)} ${heat.label}" else degrees(it) }
                val peak = r.heatMax24?.let { "أعلى 24س: ${degrees(it)}" }
                Tag(listOfNotNull(now, peak).dots(), if (hot) heat.color else c.textDim, icon = Lucide.Thermometer)
            }
            r.eta?.let { Tag("نفاد خلال ${Fmt.duration(it)}", c.danger, icon = Lucide.Hourglass) }
        }
    }
}

@Composable
fun PowerDetailScreen(id: Long) {
    val app = LocalApp.current
    val run = rememberRunner()
    val c = Theme.c
    val loader = rememberParamLoader("power:$id", mapOf("range" to "24h")) { p -> app.repo.powerDetail(id, p.s("range").ifBlank { "24h" }) }
    val load by loader.state.collectAsState()
    val p by loader.params.collectAsState()
    var edit by remember { mutableStateOf(false) }

    Screen(
        load.data?.router?.name ?: "الطاقة", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.can?.manage == true) RoundIcon(Lucide.SlidersHorizontal, { edit = true }, label = "الحدود") },
    ) {
        loaded(load, { loader.refresh() }) { d ->
            val r = d.router
            val s = d.series
            item(key = "now") { PowerNow(d) }
            item(key = "range") {
                val ranges = d.ranges.ifEmpty { listOf("24h", "7d", "30d") }
                val labels = ranges.map { when (it) { "24h" -> "24 ساعة"; "7d" -> "7 أيام"; "30d" -> "30 يوماً"; else -> it } }
                Segmented(labels, ranges.indexOf(p.s("range").ifBlank { "24h" }).coerceAtLeast(0), { loader.set("range", ranges[it]) })
            }
            if (s.avg.size > 1) {
                item(key = "chart") {
                    HistoryChart(
                        Lucide.Zap, "الجهد", c.accent, volts(s.low), volts(s.high), s.labels,
                        pair(ChartSeries("متوسط الجهد", s.avg, c.accent), ChartSeries("أدنى جهد", s.min, c.info)), r.warn, r.crit,
                    ) { "${Fmt.one(it)} V" }
                }
            } else item(key = "nochart") { EmptyState(Lucide.ChartLine, "لا توجد قراءات في هذه الفترة") }
            if (s.heatAvg.size > 1) {
                item(key = "temp") {
                    HistoryChart(
                        Lucide.Thermometer, "الحرارة", c.violet, degrees(s.heatLow), degrees(s.heatHigh), s.heatLabels,
                        pair(ChartSeries("متوسط الحرارة", s.heatAvg, c.violet), ChartSeries("أعلى حرارة", s.heatMax, c.info)), d.heat?.limits?.getOrNull(0), d.heat?.limits?.getOrNull(1),
                    ) { "${Fmt.one(it)}°" }
                }
            } else {
                // خادم أقدم: قراءات الحرارة بلا حدود
                val temps = s.temp.filterNotNull()
                if (d.heat == null && temps.size > 1) {
                    item(key = "temp") {
                        HistoryChart(Lucide.Thermometer, "الحرارة", c.violet, degrees(temps.min()), degrees(temps.max()), s.labels, listOf(ChartSeries("الحرارة", s.temp, c.violet)), null, null) { "${Fmt.one(it)}°" }
                    }
                }
            }
            item(key = "info") {
                InfoCard(listOf("عدد القراءات" to Fmt.int(s.count), "آخر قراءة" to Fmt.dateTime(d.last?.createdAt)))
            }
        }
    }

    if (edit) load.data?.let { d ->
        PowerLimits(d, run, { edit = false }) { body ->
            run.run(onDone = { edit = false; loader.refresh() }) { app.repo.powerUpdate(id, body) }
        }
    }
}

/** القراءة الآن: الجهد والحرارة جنباً إلى جنب، وحدودهما تحتهما */
@Composable
private fun PowerNow(d: PowerDetail) {
    val c = Theme.c
    val r = d.router
    val st = Status.power(c, r.state)
    val heat = Status.heat(c, r.heat)
    Glass(Modifier.fillMaxWidth(), tint = if (r.matches("hot") && r.state == "ok") heat.color else st.color) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Reading(Lucide.Zap, "الجهد", r.voltage, "V", st.color, st.label, Modifier.weight(1f))
            if (r.temperature != null || r.heat != null) {
                Box(Modifier.padding(horizontal = 14.dp).width(1.dp).fillMaxHeight().background(c.stroke))
                Reading(Lucide.Thermometer, "الحرارة", r.temperature, "°C", if (r.heat == null) c.warning else heat.color, heat.label.takeIf { r.heat != null }, Modifier.weight(1f))
            }
        }
        val limits = d.heat?.limits.orEmpty()
        if (r.warn != null || r.crit != null || d.eta != null || limits.size == 2) {
            Spacer(Modifier.height(12.dp))
            Chips {
                r.warn?.let { Tag("تحذير عند ${volts(it)}", c.warning, icon = Lucide.Zap) }
                r.crit?.let { Tag("خطر عند ${volts(it)}", c.danger, icon = Lucide.Zap) }
                if (limits.size == 2) {
                    Tag("تحذير عند ${degrees(limits[0])}", c.warning, icon = Lucide.Thermometer)
                    Tag("خطر عند ${degrees(limits[1])}", c.danger, icon = Lucide.Thermometer)
                }
                d.eta?.let { Tag("نفاد خلال ${Fmt.duration(it)}", c.danger, icon = Lucide.Hourglass) }
            }
        }
    }
}

@Composable
private fun Reading(icon: ImageVector, label: String, value: Double?, unit: String, color: Color, state: String?, modifier: Modifier) {
    val c = Theme.c
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = Theme.t.label, color = c.textDim)
        }
        Spacer(Modifier.height(6.dp))
        // القيمة ووحدتها تُقرآن من اليسار إلى اليمين
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.End) {
                FitText(value?.let { Fmt.one(it) } ?: "—", Theme.t.display, color)
                Spacer(Modifier.width(5.dp))
                Text(unit, style = Theme.t.heading, color = c.textDim, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
        if (state != null) {
            Spacer(Modifier.height(4.dp))
            Tag(state, color)
        }
    }
}

/** المتوسط وطرفه: حين تكون لكل لحظة قراءة واحدة يتطابقان فيكفي أحدهما */
private fun pair(main: ChartSeries, edge: ChartSeries): List<ChartSeries> = if (edge.values == main.values) listOf(main) else listOf(main, edge)

/** سجل قراءة في المدة: أدناها وأعلاها، والرسم مع خطي التحذير والخطر */
@Composable
private fun HistoryChart(
    icon: ImageVector, title: String, color: Color, low: String, high: String, labels: List<String>,
    series: List<ChartSeries>, warn: Double?, crit: Double?, format: (Double) -> String,
) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, color, size = 32.dp)
            Spacer(Modifier.width(10.dp))
            Text(title, style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("الأدنى $low", style = Theme.t.caption, color = c.textDim)
                Text("الأعلى $high", style = Theme.t.caption, color = c.textDim)
            }
        }
        Spacer(Modifier.height(12.dp))
        SeriesChart(
            series + listOfNotNull(
                warn?.let { v -> ChartSeries("حد التحذير", labels.map { v }, c.warning, limit = true) },
                crit?.let { v -> ChartSeries("حد الخطر", labels.map { v }, c.danger, limit = true) },
            ),
            labels, format = format, height = 180.dp, fromZero = false,
        )
    }
}

/** حدود الجهد والحرارة لهذا الجهاز؛ حقل الحرارة الفارغ يعني الحد العام الظاهر داخله */
@Composable
private fun PowerLimits(d: PowerDetail, run: Runner, onDismiss: () -> Unit, onSave: (Map<String, Any?>) -> Unit) {
    val r = d.router
    val general = d.heat?.general.orEmpty()
    var warn by rememberSaveable { mutableStateOf(r.warn?.let { Fmt.one(it) } ?: "") }
    var crit by rememberSaveable { mutableStateOf(r.crit?.let { Fmt.one(it) } ?: "") }
    var heatWarn by rememberSaveable { mutableStateOf(r.heatWarn?.let { Fmt.one(it) } ?: "") }
    var heatCrit by rememberSaveable { mutableStateOf(r.heatCrit?.let { Fmt.one(it) } ?: "") }

    @Composable
    fun Limit(value: String, onChange: (String) -> Unit, label: String, unit: String, error: String?, hint: String?, modifier: Modifier) {
        Field(
            value, { onChange(decimal(it, 3)) }, label, modifier, keyboard = KeyboardType.Decimal, ltr = true, error = error, placeholder = hint,
            trailing = { Text(Fmt.unit(unit), style = Theme.t.label, color = Theme.c.textDim) },
        )
    }

    Sheet(if (d.heat == null) "حدود الجهد" else "الحدود", onDismiss) {
        if (d.heat != null) LimitTitle(Lucide.Zap, "الجهد")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Limit(warn, { warn = it }, "حد التحذير", "V", run.err("voltage_warn"), null, Modifier.weight(1f))
            Limit(crit, { crit = it }, "حد الخطر", "V", run.err("voltage_crit"), null, Modifier.weight(1f))
        }
        if (d.heat != null) {
            Spacer(Modifier.height(18.dp))
            LimitTitle(Lucide.Thermometer, "الحرارة")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Limit(heatWarn, { heatWarn = it }, "حد التحذير", "°C", run.err("temp_warn"), general.getOrNull(0)?.let { Fmt.one(it) }, Modifier.weight(1f))
                Limit(heatCrit, { heatCrit = it }, "حد الخطر", "°C", run.err("temp_crit"), general.getOrNull(1)?.let { Fmt.one(it) }, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(18.dp))
        Button("حفظ", {
            onSave(buildMap {
                put("voltage_warn", warn.trim())
                put("voltage_crit", crit.trim())
                if (d.heat != null) {
                    put("temp_form", 1)
                    put("temp_warn", heatWarn.trim())
                    put("temp_crit", heatCrit.trim())
                }
            })
        }, Modifier.fillMaxWidth(), icon = Lucide.Save, loading = run.busy != null)
    }
}

@Composable
private fun LimitTitle(icon: ImageVector, text: String) {
    val c = Theme.c
    Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = c.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = Theme.t.bodyStrong, color = c.text)
    }
}
