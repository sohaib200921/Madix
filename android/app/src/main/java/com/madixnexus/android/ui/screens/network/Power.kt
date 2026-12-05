package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.PowerRow
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.AreaChart
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.InfoCard
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Sparkline
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.PowerDetailR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Theme

@Composable
fun PowerScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val (state, loader) = rememberLoader("power") { app.repo.power() }
    val load by state

    Screen("الطاقة", refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 120.dp) { d ->
            item(key = "counts") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Count("طبيعي", d.counts.ok, c.success, Modifier.weight(1f))
                    Count("منخفض", d.counts.warn, c.warning, Modifier.weight(1f))
                    Count("حرج", d.counts.crit, c.danger, Modifier.weight(1f))
                }
            }
            if (d.items.isEmpty()) item(key = "empty") { EmptyState(Lucide.BatteryCharging, "لا توجد قراءات") }
            d.items.forEach { r -> item(key = "p${r.id}") { PowerCard(r) { nav.navigate(PowerDetailR(r.id)) } } }
        }
    }
}

@Composable
private fun Count(label: String, value: Int, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(color.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(Fmt.int(value), style = Theme.t.number, color = color)
        Text(label, style = Theme.t.caption, color = Theme.c.textDim)
    }
}

@Composable
private fun PowerCard(r: PowerRow, onClick: () -> Unit) {
    val c = Theme.c
    val st = Status.power(c, r.state)
    Glass(Modifier.fillMaxWidth(), onClick = onClick, tint = if (r.state == "crit" || r.state == "warn") st.color else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(r.name, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(r.site ?: Status.router(c, r.status).label, style = Theme.t.caption, color = c.textDim, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(r.voltage?.let { "${Fmt.one(it)} V" } ?: "—", style = Theme.t.number, color = st.color)
                Tag(st.label, st.color)
            }
        }
        if (r.spark.size > 1) {
            Spacer(Modifier.height(10.dp))
            Sparkline(r.spark, Modifier.fillMaxWidth().height(34.dp), color = st.color)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (r.min24 != null && r.max24 != null) Tag("24س: ${Fmt.one(r.min24)} – ${Fmt.one(r.max24)}", c.textDim)
            r.temperature?.let { Tag("${Fmt.one(it)}°", c.warning, icon = Lucide.Thermometer) }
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
        actions = { if (load.data?.can?.manage == true) RoundIcon(Lucide.SlidersHorizontal, { edit = true }) },
    ) {
        loaded(load, { loader.refresh() }) { d ->
            val r = d.router
            val st = Status.power(c, r.state)
            item(key = "now") {
                Glass(Modifier.fillMaxWidth(), tint = st.color) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(r.voltage?.let { Fmt.one(it) } ?: "—", style = Theme.t.hero, color = st.color)
                        Spacer(Modifier.width(6.dp))
                        Text("V", style = Theme.t.title, color = c.textDim, modifier = Modifier.padding(bottom = 6.dp))
                        Spacer(Modifier.weight(1f))
                        Tag(st.label, st.color)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        r.warn?.let { Tag("تنبيه عند ${Fmt.one(it)}", c.warning) }
                        r.crit?.let { Tag("حرج عند ${Fmt.one(it)}", c.danger) }
                        d.eta?.let { Tag("نفاد خلال ${Fmt.duration(it)}", c.danger, icon = Lucide.Hourglass) }
                    }
                }
            }
            item(key = "range") {
                val ranges = d.ranges.ifEmpty { listOf("24h", "7d", "30d") }
                val labels = ranges.map { when (it) { "24h" -> "24 ساعة"; "7d" -> "7 أيام"; "30d" -> "30 يوماً"; else -> it } }
                Segmented(labels, ranges.indexOf(p.s("range").ifBlank { "24h" }).coerceAtLeast(0), { loader.set("range", ranges[it]) })
            }
            val series = d.series
            if (series.avg.size > 1) {
                item(key = "chart") {
                    Glass(Modifier.fillMaxWidth()) {
                        Text("الجهد", style = Theme.t.heading, color = c.text)
                        Spacer(Modifier.height(10.dp))
                        AreaChart(
                            series.avg, color = c.accent, height = 170.dp, labels = series.labels,
                            format = { "${Fmt.one(it)} V" }, threshold = r.crit, thresholdColor = c.danger,
                        )
                    }
                }
            } else item(key = "nochart") { EmptyState(Lucide.ChartLine, "لا توجد قراءات في هذه الفترة") }
            val temps = series.temp.filterNotNull()
            if (temps.size > 1) {
                item(key = "temp") {
                    Glass(Modifier.fillMaxWidth()) {
                        Text("الحرارة", style = Theme.t.heading, color = c.text)
                        Spacer(Modifier.height(10.dp))
                        AreaChart(temps, color = c.warning, height = 130.dp, format = { "${Fmt.one(it)}°" })
                    }
                }
            }
            item(key = "info") {
                InfoCard(
                    listOfNotNull(
                        "أدنى قيمة" to series.low?.let { "${Fmt.one(it)} V" },
                        "أعلى قيمة" to series.high?.let { "${Fmt.one(it)} V" },
                        "عدد القراءات" to Fmt.int(series.count),
                        "آخر قراءة" to Fmt.dateTime(d.last?.createdAt),
                    ),
                )
            }
        }
    }

    if (edit) load.data?.router?.let { r ->
        var warn by remember { mutableStateOf(r.warn?.let { Fmt.one(it) } ?: "") }
        var crit by remember { mutableStateOf(r.crit?.let { Fmt.one(it) } ?: "") }
        Sheet("حدود الجهد", onDismiss = { edit = false }) {
            Field(warn, { warn = it }, "حد التنبيه (V)", icon = Lucide.TriangleAlert, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("voltage_warn"))
            Spacer(Modifier.height(12.dp))
            Field(crit, { crit = it }, "الحد الحرج (V)", icon = Lucide.Zap, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("voltage_crit"))
            Spacer(Modifier.height(16.dp))
            Button("حفظ", {
                run.run(onDone = { edit = false; loader.refresh() }) { app.repo.powerUpdate(id, warn.trim(), crit.trim()) }
            }, Modifier.fillMaxWidth(), icon = Lucide.Save, loading = run.busy != null)
        }
    }
}
