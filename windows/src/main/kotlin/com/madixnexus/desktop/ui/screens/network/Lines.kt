package com.madixnexus.desktop.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.net.ApiException
import com.madixnexus.desktop.core.str
import com.madixnexus.desktop.data.LineDetail
import com.madixnexus.desktop.data.LineInterface
import com.madixnexus.desktop.data.LineOptions
import com.madixnexus.desktop.data.LineRow
import com.madixnexus.desktop.data.LinesList
import com.madixnexus.desktop.data.PickRouter
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChartSeries
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.InfoRow
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.LocalPageWidth
import com.madixnexus.desktop.ui.components.Meter
import com.madixnexus.desktop.ui.components.NoticeKind
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.SeriesChart
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.StatTile
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.StatusStyle
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.LineFormR
import com.madixnexus.desktop.ui.nav.LineR
import com.madixnexus.desktop.ui.nav.LinesR
import com.madixnexus.desktop.ui.nav.OutageSettingsR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.rememberParamLoader
import com.madixnexus.desktop.ui.s
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Locale

// ---------------------------------------------------------------------
// خطوط الإنترنت: بطاقة لكل خط بحالته وسرعته واستهلاكه، وصفحة الخط، ونموذجه. كما في الموقع.
// ---------------------------------------------------------------------

/** رقم كما يكتبه الموقع: منزلة عشرية واحدة تحت المئة، بلا أصفار زائدة */
internal fun trimNum(x: Double): String {
    val s = String.format(Locale.US, if (x >= 100) "%.0f" else "%.1f", x)
    return if ('.' in s) s.trimEnd('0').trimEnd('.') else s
}

/** سرعة بالميغابت، معزولة الاتجاه حتى تُقرأ «65.5 Mbps» في الواجهة العربية */
internal fun mbps(bps: Long?): String = if (bps == null) "—" else Fmt.ltr(trimNum(bps / 1e6) + " Mbps")

private fun role(priority: Int) = if (priority == 1) "رئيسي" else "احتياطي $priority"

/** الحالة كما تُعرض: الموقوف بلا حالة، وخط جهاز منقطع لا يُعرف حاله */
private fun shown(l: LineRow): String? = when {
    !l.active -> null
    !l.routerOnline -> "unknown"
    else -> l.state
}

@Composable
private fun lineStyle(state: String?): StatusStyle = if (state == null) StatusStyle("موقوف", Theme.c.textFaint) else Status.line(Theme.c, state)

@Composable
private fun wide(min: Dp = 900.dp): Boolean = LocalPageWidth.current.let { it != Dp.Unspecified && it >= min }

@Composable
fun LinesScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val manage = s.can("lines.manage")
    val currency = s.network?.currency ?: "₪"
    val (state, loader) = rememberLoader("lines") { app.repo.lines() }
    val load by state
    var settings by remember { mutableStateOf(false) }
    RefreshOnReturn { loader.refresh(silent = true) }
    // الخطوط تُفحص كل دقيقة على الخادم
    Every(30_000) { loader.refresh(silent = true) }
    val columns = if (wide()) 2 else 1

    Screen(
        "خطوط الإنترنت", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (manage) {
                RoundIcon(Lucide.Bell, { settings = true }, label = "التنبيهات")
                RoundIcon(Lucide.Plus, { nav.navigate(LineFormR()) }, tint = c.primary, label = "خط جديد")
            }
        },
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 160.dp) { d ->
            item(key = "stats") { LinesStats(d, currency, if (wide(720.dp)) 4 else 2) }
            if (d.items.isEmpty()) {
                item(key = "empty") {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        EmptyState(Lucide.Globe, "لا توجد خطوط إنترنت")
                        if (manage) Button("خط جديد", { nav.navigate(LineFormR()) }, icon = Lucide.Plus, height = 46.dp)
                    }
                }
            }
            d.items.groupBy { it.routerId }.forEach { (rid, lines) ->
                item(key = "g$rid") {
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.Router, null, tint = c.textDim, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(lines.first().router.orEmpty(), style = Theme.t.heading, color = c.text)
                        Spacer(Modifier.width(8.dp))
                        Tag(Fmt.int(lines.size), c.textDim)
                    }
                }
                lines.chunked(columns).forEachIndexed { i, row ->
                    item(key = "r$rid-$i") {
                        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { l -> LineCard(l, Modifier.weight(1f).fillMaxHeight()) { nav.navigate(LineR(l.id)) } }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }

    if (settings) load.data?.let { d -> LinesSettingsSheet(d, onDismiss = { settings = false }, onSaved = { settings = false; loader.refresh(silent = true) }) }
}

@Composable
private fun LinesStats(d: LinesList, currency: String, columns: Int) {
    val c = Theme.c
    val n = d.counts
    val bad = n.down + n.degraded
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        { m -> StatTile(Lucide.Globe, "خطوط تعمل", Fmt.ltr("${n.up} / ${n.all}"), c.success, m) },
        { m -> StatTile(Lucide.Unplug, "منقطعة أو ضعيفة", Fmt.int(bad), if (n.down > 0) c.danger else if (n.degraded > 0) c.warning else c.textDim, m) },
        { m -> StatTile(Lucide.Gauge, "التنزيل الآن", mbps(n.rx), c.info, m, foot = "الرفع ${mbps(n.tx)}") },
        { m ->
            StatTile(
                Lucide.ChartColumn, "استهلاك الشهر", Fmt.bytes(n.month), c.violet, m,
                foot = if (n.cost > 0) "الاشتراكات ${Fmt.money(n.cost, currency)}" else null,
            )
        },
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { it(Modifier.weight(1f)) } }
        }
    }
}

@Composable
private fun LineCard(l: LineRow, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val state = shown(l)
    val st = lineStyle(state)
    val offline = !l.routerOnline
    val down = l.downMbps
    val rx = l.rx
    val pct = if (down != null && down > 0 && !offline && rx != null) ((rx / (down * 1e6)) * 100).toInt().coerceIn(0, 100) else null
    val quota = l.quotaGb
    val qpct = if (quota != null && quota > 0) ((l.month / (quota * 1e9)) * 100).toInt().coerceIn(0, 100) else null
    Glass(modifier, onClick = onClick, tint = if (state == "down" || state == "degraded") st.color else null) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(l.name, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(l.provider?.takeIf { it.isNotBlank() }, Fmt.ltr(l.iface)).joinToString(" · "),
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Tag(st.label, st.color)
        }
        Spacer(Modifier.height(14.dp))
        Row {
            Speed("تنزيل", if (offline) "—" else mbps(l.rx), Modifier.weight(1f))
            Speed("رفع", if (offline) "—" else mbps(l.tx), Modifier.weight(1f))
            Speed("ping", if (!offline && l.rtt != null) Fmt.ltr(trimNum(l.rtt) + " ms") else "—", Modifier.weight(1f))
        }
        if (pct != null && down != null) {
            Spacer(Modifier.height(12.dp))
            Meter(pct / 100f, color = if (pct >= 90) c.danger else if (pct >= 70) c.warning else c.success)
            Spacer(Modifier.height(4.dp))
            Text("${Fmt.ltr("$pct%")} من ${Fmt.ltr(trimNum(down) + " Mbps")}", style = Theme.t.caption, color = c.textDim)
        }
        Spacer(Modifier.height(12.dp))
        Hairline()
        Spacer(Modifier.height(10.dp))
        Row {
            Fact("اليوم", Fmt.bytes(l.today), Modifier.weight(1f))
            Fact(
                "هذا الشهر", Fmt.bytes(l.month) + (qpct?.let { "  ${Fmt.ltr("$it%")}" } ?: ""), Modifier.weight(1f),
                color = if (qpct != null && qpct >= 90) c.danger else c.text,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row {
            Fact("الدور", role(l.priority), Modifier.weight(1f))
            val (fo, foColor) = failoverText(l)
            Fact("التحويل التلقائي", fo, Modifier.weight(1f), color = foColor)
        }
        if (l.active && !offline && !l.error.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.TriangleAlert, null, tint = c.warning, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(l.error, style = Theme.t.caption, color = c.warning, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun failoverText(l: LineRow): Pair<String, Color> {
    val c = Theme.c
    return when {
        !l.failover -> "مطفأ" to c.textDim
        !l.applyError.isNullOrBlank() -> "لم يُطبّق" to c.danger
        l.appliedAt != null -> "مطبّق" to c.success
        else -> "لم يُطبّق" to c.warning
    }
}

@Composable
private fun Speed(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = Theme.t.caption, color = Theme.c.textFaint)
        Text(value, style = Theme.t.bodyStrong, color = Theme.c.text, maxLines = 1)
    }
}

@Composable
private fun Fact(label: String, value: String, modifier: Modifier, color: Color = Theme.c.text) {
    Column(modifier) {
        Text(label, style = Theme.t.caption, color = Theme.c.textFaint)
        Text(value, style = Theme.t.body.copy(fontWeight = FontWeight.SemiBold), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun LinesSettingsSheet(d: LinesList, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    var alerts by remember { mutableStateOf(d.settings.alerts) }
    var sms by remember { mutableStateOf(d.settings.sms) }
    Sheet("تنبيهات خطوط الإنترنت", onDismiss = onDismiss) {
        ToggleRow("تنبيه عند انقطاع خط أو عودته أو تراجعه", alerts, { alerts = it }, icon = Lucide.Bell)
        Spacer(Modifier.height(10.dp))
        ToggleRow("رسالة نصية لأرقام التنبيه الفوري", sms, { sms = it }, icon = Lucide.MessageSquare)
        if (!d.settings.smsReady) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.clip(RoundedCornerShape(10.dp)).pressable { onDismiss(); nav.navigate(OutageSettingsR) }) {
                Tag("لا أرقام للتنبيه الفوري", c.warning, icon = Lucide.TriangleAlert)
            }
        }
        Spacer(Modifier.height(16.dp))
        Button("حفظ", { run.run(onDone = { onSaved() }) { app.repo.linesSettings(alerts, sms) } }, Modifier.fillMaxWidth(), icon = Lucide.Check, loading = run.busy != null)
    }
}

// ---------------------------------------------------------------------
// صفحة الخط
// ---------------------------------------------------------------------

@Composable
fun LineScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val manage = s.can("lines.manage")
    val currency = s.network?.currency ?: "₪"
    val loader = rememberParamLoader("line:$id", mapOf("range" to "24h")) { p -> app.repo.line(id, p.s("range").ifBlank { "24h" }) }
    val load by loader.state.collectAsState()
    val p by loader.params.collectAsState()
    RefreshOnReturn { loader.refresh(silent = true) }
    Every(60_000) { loader.refresh(silent = true) }
    val twoColumns = wide(980.dp)

    Screen(
        load.data?.line?.name ?: "خط الإنترنت", subtitle = "خطوط الإنترنت", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            val l = load.data?.line
            if (manage && l != null) {
                if (l.failover) {
                    RoundIcon(Lucide.RefreshCw, { run.run("apply", onDone = { loader.refresh(silent = true) }) { app.repo.lineApply(id) } }, label = "تطبيق على الجهاز")
                }
                RoundIcon(Lucide.Pencil, { nav.navigate(LineFormR(id)) }, label = "تعديل")
            }
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 140.dp) { d ->
            val l = d.line
            item(key = "stats") { LineStats(d, if (wide(720.dp)) 4 else 2) }
            if (l.active && l.routerOnline && !l.error.isNullOrBlank()) item(key = "err") { Notice(Lucide.CircleAlert, l.error, c.warning) }
            if (l.failover && !l.applyError.isNullOrBlank()) {
                item(key = "apply") { Notice(Lucide.TriangleAlert, "لم يُطبّق التحويل التلقائي على جهاز MikroTik: ${l.applyError}", c.danger) }
            }
            val range = p.s("range").ifBlank { "24h" }
            val main: @Composable ColumnScope.() -> Unit = {
                QualityPanel(d, range) { loader.set("range", it) }
                DailyPanel(d)
            }
            val side: @Composable ColumnScope.() -> Unit = {
                InfoPanel(d, currency, onRouter = { nav.navigate(RouterR(l.routerId)) })
                FailoverPanel(d, onLine = { nav.navigate(LineR(it)) })
                EventsPanel(d)
            }
            if (twoColumns) {
                item(key = "body") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1.55f), verticalArrangement = Arrangement.spacedBy(12.dp), content = main)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = side)
                    }
                }
            } else {
                item(key = "main") { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = main) }
                item(key = "side") { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = side) }
            }
        }
    }
}

@Composable
private fun LineStats(d: LineDetail, columns: Int) {
    val c = Theme.c
    val l = d.line
    val state = shown(l)
    val st = lineStyle(state)
    val offline = !l.routerOnline
    val quota = l.quotaGb
    val qpct = if (quota != null && quota > 0) ((l.month / (quota * 1e9)) * 100).toInt().coerceIn(0, 100) else null
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        { m -> StatTile(Lucide.Globe, "الحالة", st.label, st.color, m, foot = if (l.active) l.stateChangedAt?.let { Fmt.ago(it) } else null) },
        { m -> StatTile(Lucide.Gauge, "التنزيل الآن", if (offline) "—" else mbps(l.rx), c.info, m, foot = "الرفع ${if (offline) "—" else mbps(l.tx)}") },
        { m ->
            StatTile(
                Lucide.Activity, "ping", if (!offline && l.rtt != null) Fmt.ltr(trimNum(l.rtt) + " ms") else "—", c.primary, m,
                foot = "الفقد ${if (!offline && l.loss != null) Fmt.ltr(trimNum(l.loss) + "%") else "—"}",
            )
        },
        { m ->
            StatTile(
                Lucide.ChartColumn, "استهلاك الشهر", Fmt.bytes(l.month), c.violet, m,
                foot = if (qpct != null && quota != null) "${Fmt.ltr("$qpct%")} من ${Fmt.ltr(trimNum(quota) + " GB")}" else "اليوم ${Fmt.bytes(l.today)}",
            )
        },
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { it(Modifier.weight(1f)) } }
        }
    }
}

@Composable
internal fun Notice(icon: ImageVector, text: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = Theme.t.body, color = Theme.c.text)
    }
}

private val Ranges = listOf("24h" to "24 ساعة", "7d" to "7 أيام", "30d" to "30 يوماً")

@Composable
private fun QualityPanel(d: LineDetail, range: String, onRange: (String) -> Unit) {
    val c = Theme.c
    val s = d.series
    Panel(Lucide.ChartLine, "السرعة والجودة") {
        Segmented(Ranges.map { it.second }, Ranges.indexOfFirst { it.first == range }.coerceAtLeast(0), { onRange(Ranges[it].first) })
        Spacer(Modifier.height(16.dp))
        if (s.count == 0) {
            EmptyState(Lucide.ChartLine, "لا توجد قراءات في هذه المدة")
            return@Panel
        }
        Text("التنزيل والرفع", style = Theme.t.label, color = c.textDim)
        Spacer(Modifier.height(8.dp))
        SeriesChart(
            listOf(ChartSeries("تنزيل", s.rx, c.primary), ChartSeries("رفع", s.tx, c.violet)),
            s.labels, format = { trimNum(it) + " Mbps" }, height = 190.dp,
        )
        Spacer(Modifier.height(18.dp))
        Text("ping والفقد", style = Theme.t.label, color = c.textDim)
        Spacer(Modifier.height(8.dp))
        SeriesChart(
            listOf(ChartSeries("ping", s.rtt, c.info), ChartSeries("الفقد", s.loss, c.warning, bars = true, right = true)),
            s.labels, format = { trimNum(it) + " ms" }, formatRight = { trimNum(it) + "%" }, height = 170.dp,
        )
    }
}

@Composable
private fun DailyPanel(d: LineDetail) {
    val c = Theme.c
    Panel(Lucide.ChartColumn, "الاستهلاك اليومي") {
        if (d.daily.isEmpty()) {
            EmptyState(Lucide.ChartColumn, "لا يوجد استهلاك مسجّل بعد")
            return@Panel
        }
        Row(Modifier.padding(bottom = 6.dp)) {
            Text("اليوم", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(1.2f))
            Text("التنزيل", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(1f))
            Text("الرفع", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(1f))
            Text("المجموع", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(1f))
        }
        d.daily.forEachIndexed { i, day ->
            if (i > 0) Hairline()
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Fmt.date(day.day), style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1.2f))
                Text(Fmt.bytes(day.rx), style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
                Text(Fmt.bytes(day.tx), style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
                Text(Fmt.bytes(day.rx + day.tx), style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun InfoPanel(d: LineDetail, currency: String, onRouter: () -> Unit) {
    val c = Theme.c
    val l = d.line
    Panel(Lucide.Globe, "بيانات الخط") {
        InfoRow("جهاز MikroTik", l.router.orEmpty() + if (!l.routerOnline) " · غير متصل" else "", valueColor = c.primary, onClick = onRouter)
        InfoRow("الواجهة", Fmt.ltr(l.iface))
        InfoRow("المزوّد", l.provider)
        InfoRow(
            "السرعة المشترك بها",
            if (l.downMbps != null || l.upMbps != null) Fmt.ltr("${l.downMbps?.let { trimNum(it) } ?: "—"} / ${l.upMbps?.let { trimNum(it) } ?: "—"} Mbps") else null,
        )
        InfoRow("الحجم الشهري", l.quotaGb?.let { Fmt.ltr(trimNum(it) + " GB") } ?: "غير محدود")
        InfoRow("الاشتراك الشهري", l.monthlyCost?.let { Fmt.money(it, currency) })
        InfoRow("آخر فحص", l.checkedAt?.let { Fmt.ago(it) })
        if (!l.notes.isNullOrBlank()) InfoRow("ملاحظات", l.notes)
    }
}

@Composable
private fun FailoverPanel(d: LineDetail, onLine: (Long) -> Unit) {
    val c = Theme.c
    val l = d.line
    Panel(Lucide.Shuffle, "التحويل التلقائي") {
        val (fo, foColor) = failoverText(l)
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("الحالة", style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
            Tag(fo, foColor)
        }
        InfoRow("الدور", role(l.priority))
        InfoRow("البوابة", l.gateway?.let { Fmt.ltr(it) })
        InfoRow("عنوان الفحص", l.checkIp?.let { Fmt.ltr(it) })
        if (l.failover && l.appliedAt != null) InfoRow("طُبّق", Fmt.ago(l.appliedAt))
        if (d.siblings.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            d.siblings.forEach { sib ->
                val ss = if (!sib.active) null else if (!l.routerOnline) "unknown" else sib.state
                val st = lineStyle(ss)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surfaceHigh)
                        .pressable { onLine(sib.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(sib.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(role(sib.priority), style = Theme.t.caption, color = c.textDim)
                    }
                    Tag(st.label, st.color)
                }
            }
        }
    }
}

@Composable
private fun EventsPanel(d: LineDetail) {
    val c = Theme.c
    Panel(Lucide.Bell, "الانقطاع والعودة") {
        if (d.events.isEmpty()) {
            EmptyState(Lucide.CircleCheck, "لا توجد أحداث")
            return@Panel
        }
        d.events.forEachIndexed { i, ev ->
            if (i > 0) Hairline()
            val ref = ev.ref.orEmpty()
            val (label, color) = when {
                ref.startsWith("line:up:") -> "عاد" to c.success
                ref.startsWith("line:down:") -> "انقطع" to c.danger
                ref.startsWith("line:quota:") -> "الحجم" to c.warning
                else -> "ضعيف" to c.warning
            }
            Row(Modifier.padding(vertical = 9.dp), verticalAlignment = Alignment.Top) {
                Tag(label, color)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(Fmt.dateTime(ev.createdAt), style = Theme.t.body, color = c.text)
                    if (ev.message.isNotBlank()) Text(ev.message, style = Theme.t.caption, color = c.textDim)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// نموذج الخط
// ---------------------------------------------------------------------

class LineFormModel : ViewModel() {
    var ready by mutableStateOf(false)
    var name by mutableStateOf("")
    var provider by mutableStateOf("")
    var routerId by mutableStateOf<Long?>(null)
    var iface by mutableStateOf("")
    var down by mutableStateOf("")
    var up by mutableStateOf("")
    var quota by mutableStateOf("")
    var cost by mutableStateOf("")
    var notes by mutableStateOf("")
    var active by mutableStateOf(true)
    var failover by mutableStateOf(false)
    var gateway by mutableStateOf("")
    var checkIp by mutableStateOf("")
    var priority by mutableStateOf(1)
    var found by mutableStateOf<List<LineInterface>?>(null)

    fun fill(l: LineRow) {
        name = l.name
        provider = l.provider.orEmpty()
        routerId = l.routerId
        iface = l.iface
        down = Fmt.plain(l.downMbps)
        up = Fmt.plain(l.upMbps)
        quota = Fmt.plain(l.quotaGb)
        cost = Fmt.plain(l.monthlyCost)
        notes = l.notes.orEmpty()
        active = l.active
        failover = l.failover
        gateway = l.gateway.orEmpty()
        checkIp = l.checkIp.orEmpty()
        priority = l.priority
    }

    /** أول عنوان فحص مقترح غير مستعمل على الجهاز */
    fun suggestCheck(o: LineOptions) {
        if (checkIp.isNotBlank()) return
        val used = o.used[routerId?.toString()].orEmpty()
        o.checkIps.firstOrNull { it !in used }?.let { checkIp = it }
    }

    private fun number(s: String): String = Fmt.toDouble(s)?.let { Fmt.plain(it) } ?: s.trim()

    fun body(): Map<String, Any?> = mapOf(
        "name" to name.trim(), "provider" to provider.trim(), "router_id" to routerId, "interface" to iface.trim(),
        "down_mbps" to number(down), "up_mbps" to number(up), "quota_gb" to number(quota), "monthly_cost" to number(cost),
        "notes" to notes.trim(), "is_active" to active, "failover" to failover, "gateway" to gateway.trim(),
        "check_ip" to checkIp.trim(), "priority" to priority,
    )
}

private data class LineFormLoad(val options: LineOptions, val line: LineRow?)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LineFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val run = rememberRunner()
    val c = Theme.c
    val currency = app.session.current.network?.currency ?: "₪"
    val vm: LineFormModel = viewModel(key = "line-form:$id") { LineFormModel() }
    val (state, loader) = rememberLoader("line-form:$id") {
        coroutineScope {
            val o = async { app.repo.lineOptions(id) }
            val l = async { id?.let { app.repo.line(it, "24h").line } }
            LineFormLoad(o.await(), l.await())
        }
    }
    val load by state
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        d.line?.let { vm.fill(it) }
    }

    /** الخط يُحفظ حتى لو تعذّر تطبيق التحويل على الجهاز: يُفتح عندها مع رسالة الخطأ */
    fun opened(path: String?) {
        val saved = path?.removePrefix("/lines/")?.toLongOrNull()
        if (id == null && saved != null) nav.navigate(LineR(saved)) { popUpTo<LineFormR> { inclusive = true } } else nav.popBackStack()
    }

    fun save() {
        run.run("save", onDone = { r -> app.changed(); opened(r.redirect) }, onError = { e ->
            notice.error(e.friendly())
            val path = (e as? ApiException)?.body?.str("redirect")
            if (e is ApiException && e.errors.isEmpty() && path != null && path.startsWith("/lines/")) { app.changed(); opened(path) }
        }) { app.repo.lineSave(id, vm.body()) }
    }

    Screen(
        if (id == null) "خط جديد" else "تعديل الخط",
        subtitle = load.data?.line?.name ?: "خطوط الإنترنت",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (id != null && load.data != null) RoundIcon(Lucide.Trash2, { confirmDelete = true }, tint = c.danger, label = "حذف") },
        bottomBar = if (load.data != null) ({
            ActionBar {
                Button(
                    if (id == null) "إضافة الخط" else "حفظ", { save() }, Modifier.weight(1f), icon = if (id == null) Lucide.Plus else Lucide.Save,
                    loading = run.isBusy("save"), enabled = run.busy == null,
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 2, skeletonHeight = 180.dp) { d ->
            val o = d.options
            item(key = "info") {
                Panel(Lucide.Globe, "بيانات الخط") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Field(vm.name, { vm.name = it.take(100) }, "الاسم", Modifier.weight(1f), icon = Lucide.Globe, error = run.err("name"))
                        Field(vm.provider, { vm.provider = it.take(100) }, "المزوّد", Modifier.weight(1f), icon = Lucide.Building2, error = run.err("provider"))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Picker(
                            "جهاز MikroTik", o.routers, o.routers.firstOrNull { it.id == vm.routerId }, ::routerText,
                            { r -> vm.routerId = r.id; vm.found = null; vm.suggestCheck(o) }, Modifier.weight(1f), icon = Lucide.Router, error = run.err("router_id"),
                        )
                        Field(vm.iface, { vm.iface = it.take(64) }, "الواجهة", Modifier.weight(1f), icon = Lucide.Cable, ltr = true, error = run.err("interface"))
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        "اكتشاف واجهات الجهاز", {
                            val rid = vm.routerId
                            if (rid == null) notice.error("اختر جهاز MikroTik.") else run.fetch("discover", block = { app.repo.linesDiscover(rid) }) { r ->
                                vm.found = r.interfaces
                                if (r.interfaces.isEmpty()) notice.show("لم يُعثر على واجهات.", NoticeKind.Warning)
                            }
                        },
                        icon = Lucide.ScanLine, tone = Tone.Neutral, height = 44.dp, loading = run.isBusy("discover"),
                    )
                    vm.found?.takeIf { it.isNotEmpty() }?.let { list ->
                        Spacer(Modifier.height(10.dp))
                        Text("واجهات الجهاز", style = Theme.t.label, color = c.textDim)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            list.forEach { i -> InterfaceChip(i, picked = vm.iface == i.name) { vm.iface = i.name; i.gateway?.let { g -> vm.gateway = g } } }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Field(vm.down, { vm.down = it.take(12) }, "سرعة التنزيل (Mbps)", Modifier.weight(1f), icon = Lucide.ArrowDown, ltr = true, error = run.err("down_mbps"))
                        Field(vm.up, { vm.up = it.take(12) }, "سرعة الرفع (Mbps)", Modifier.weight(1f), icon = Lucide.ArrowUp, ltr = true, error = run.err("up_mbps"))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Field(vm.quota, { vm.quota = it.take(12) }, "حجم الباقة الشهري (GB)", Modifier.weight(1f), icon = Lucide.Database, ltr = true, error = run.err("quota_gb"))
                        Field(vm.cost, { vm.cost = it.take(14) }, "الاشتراك الشهري ($currency)", Modifier.weight(1f), icon = Lucide.Wallet, ltr = true, error = run.err("monthly_cost"))
                    }
                    Spacer(Modifier.height(12.dp))
                    Field(vm.notes, { vm.notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, error = run.err("notes"))
                    Spacer(Modifier.height(12.dp))
                    ToggleRow("المراقبة مفعّلة", vm.active, { vm.active = it }, icon = Lucide.Activity)
                }
            }
            item(key = "failover") {
                Panel(Lucide.Route, "التحويل التلقائي") {
                    ToggleRow("تحويل الشبكة إلى خط آخر عند انقطاع هذا الخط (على جهاز MikroTik)", vm.failover, { vm.failover = it }, icon = Lucide.Shuffle)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Field(vm.gateway, { vm.gateway = it.take(64) }, "البوابة", Modifier.weight(1f), icon = Lucide.Network, ltr = true, error = run.err("gateway"))
                        Field(vm.checkIp, { vm.checkIp = it.take(45) }, "عنوان الفحص", Modifier.weight(1f), icon = Lucide.Crosshair, ltr = true, error = run.err("check_ip"))
                    }
                    Spacer(Modifier.height(12.dp))
                    val levels = (1..9).toList()
                    Picker(
                        "الأولوية", levels, vm.priority, { if (it == 1) "1 · رئيسي" else "$it · احتياطي" }, { vm.priority = it },
                        icon = Lucide.ListOrdered, error = run.err("priority"),
                    )
                }
            }
        }
    }

    if (confirmDelete && id != null) {
        Confirm("حذف الخط وسجل استهلاكه؟", confirm = "حذف", danger = true, onDismiss = { confirmDelete = false }) {
            confirmDelete = false
            run.run("delete", onDone = {
                app.changed()
                nav.navigate(LinesR) { popUpTo<LinesR> { inclusive = true } }
            }) { app.repo.lineDelete(id) }
        }
    }
}

private fun routerText(r: PickRouter) = r.name + if (r.status == "offline") " (غير متصل)" else ""

@Composable
private fun InterfaceChip(i: LineInterface, picked: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    val color = if (picked) c.primary else c.text
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (picked) c.primary.copy(alpha = 0.12f) else c.surfaceHigh)
            .pressable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(Fmt.ltr(i.name), style = Theme.t.bodyStrong, color = if (i.running) color else c.textFaint)
        (i.gateway ?: i.type)?.let { Text(Fmt.ltr(it), style = Theme.t.caption, color = c.textDim) }
    }
}
