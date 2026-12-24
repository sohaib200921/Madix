package com.madixnexus.android.ui.screens.network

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.LinkDetail
import com.madixnexus.android.data.LinkDiscovery
import com.madixnexus.android.data.LinkOptions
import com.madixnexus.android.data.LinkRow
import com.madixnexus.android.data.LinksList
import com.madixnexus.android.data.PickItem
import com.madixnexus.android.data.PickRouter
import com.madixnexus.android.data.body
import com.madixnexus.android.ui.Every
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChartSeries
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FoldedRows
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.InfoRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.NoticeKind
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.SeriesChart
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Sparkline
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.StatusStyle
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileRows
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.LinkFormR
import com.madixnexus.android.ui.nav.LinkR
import com.madixnexus.android.ui.nav.LinksR
import com.madixnexus.android.ui.nav.OutageSettingsR
import com.madixnexus.android.ui.nav.RouterR
import com.madixnexus.android.ui.nav.SiteR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.map

// ---------------------------------------------------------------------
// جودة الروابط: الروابط اللاسلكية بين الأبراج بإشارتها وزمن الاستجابة والفقد، كما في الموقع.
// ---------------------------------------------------------------------

private fun dbm(v: Number?): String = if (v == null) "—" else Fmt.ltr("${v.toInt()} dBm")

private fun ms(v: Double?): String = if (v == null) "—" else Fmt.ltr(trimNum(v) + " ms")

private fun pct(v: Double?): String = if (v == null) "—" else Fmt.ltr(trimNum(v) + "%")

/** الحالة كما تُعرض: الموقوف بلا حالة */
@Composable
private fun linkStyle(l: LinkRow): StatusStyle = if (!l.active) StatusStyle("موقوف", Theme.c.textFaint) else Status.link(Theme.c, l.state)

@Composable
fun LinksScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val manage = s.can("links.manage")
    val (state, loader) = rememberLoader("links") { app.repo.links() }
    val load by state
    var settings by remember { mutableStateOf(false) }
    RefreshOnReturn { loader.refresh(silent = true) }
    Every(60_000) { loader.refresh(silent = true) }
    val columns = if (pageWiderThan(900.dp)) 2 else 1

    Screen(
        "جودة الروابط", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            RoundIcon(Lucide.SlidersHorizontal, { settings = true }, label = "الحدود والتنبيه")
            if (manage) RoundIcon(Lucide.Plus, { nav.navigate(LinkFormR()) }, tint = c.primary, label = "رابط جديد")
        },
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 150.dp) { d ->
            item(key = "stats") { LinksStats(d, if (pageWiderThan(720.dp)) 4 else 2) }
            if (d.items.isEmpty()) {
                item(key = "empty") {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        EmptyState(Lucide.Signal, "لا توجد روابط مراقبة")
                        if (manage) Button("رابط جديد", { nav.navigate(LinkFormR()) }, icon = Lucide.Plus, height = 46.dp)
                    }
                }
            }
            // كما في الموقع: قائمة واحدة، والبرج في سطر كل رابط
            d.items.chunked(columns).forEachIndexed { i, row ->
                item(key = "r$i") {
                    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { l -> LinkCard(l, Modifier.weight(1f).fillMaxHeight()) { nav.navigate(LinkR(l.id)) } }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

    if (settings) load.data?.let { d -> LinksSettingsSheet(d, manage, onDismiss = { settings = false }, onSaved = { settings = false; loader.refresh(silent = true) }) }
}

@Composable
private fun LinksStats(d: LinksList, columns: Int) {
    val c = Theme.c
    val n = d.counts
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        { m -> StatTile(Lucide.Signal, "الروابط المراقبة", Fmt.int(n.all), c.primary, m) },
        { m -> StatTile(Lucide.CircleCheck, "جودة جيدة", Fmt.int(n.good), c.success, m) },
        { m -> StatTile(Lucide.TriangleAlert, "متراجعة", Fmt.int(n.degraded), if (n.degraded > 0) c.danger else c.textDim, m) },
        { m -> StatTile(Lucide.CircleHelp, "بلا قراءة", Fmt.int(n.unknown), c.textDim, m) },
    )
    TileRows(tiles, columns)
}

@Composable
private fun LinkCard(l: LinkRow, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val st = linkStyle(l)
    val lim = l.limits
    val weakSignal = l.signal != null && lim.signal != null && l.signal < lim.signal
    val slowPing = l.rtt != null && lim.ping != null && l.rtt > lim.ping
    val lossy = l.loss != null && lim.loss != null && l.loss > lim.loss
    Glass(modifier, onClick = onClick, tint = if (l.active && l.state == "degraded") st.color else null) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(l.name, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(l.router?.takeIf { it.isNotBlank() }, l.address.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) }).dots(),
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                l.site?.takeIf { it.isNotBlank() }?.let { site ->
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.RadioTower, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(site, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Tag(st.label, st.color)
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Reading("الإشارة", dbm(l.signal), Modifier.weight(1f), if (weakSignal) c.danger else c.text)
            Reading("ping", ms(l.rtt), Modifier.weight(1f), if (slowPing) c.danger else c.text)
            Reading("الفقد", pct(l.loss), Modifier.weight(1f), if (lossy) c.danger else c.text)
        }
        val spark = l.spark?.values?.filterNotNull().orEmpty()
        if (spark.size >= 2) {
            Spacer(Modifier.height(12.dp))
            Sparkline(spark, Modifier.fillMaxWidth().height(34.dp), color = if (l.active && l.state == "degraded") c.danger else if (l.spark?.kind == "signal") c.primary else c.info)
        }
        val note = if (l.active && l.state == "degraded" && !l.reasons.isNullOrBlank()) Fmt.readings(l.reasons) else l.error?.takeIf { it.isNotBlank() }
        if (note != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.TriangleAlert, null, tint = if (l.state == "degraded") c.danger else c.warning, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(note, style = Theme.t.caption, color = if (l.state == "degraded") c.danger else c.warning, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun Reading(label: String, value: String, modifier: Modifier, color: Color) {
    Column(modifier) {
        Text(label, style = Theme.t.caption, color = Theme.c.textFaint)
        Text(value, style = Theme.t.bodyStrong, color = color, maxLines = 1)
    }
}

@Composable
private fun UnitText(text: String) = Text(Fmt.ltr(text), style = Theme.t.caption, color = Theme.c.textFaint, maxLines = 1)

@Composable
private fun LinksSettingsSheet(d: LinksList, manage: Boolean, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    val st = d.settings
    var signal by remember { mutableStateOf(st.signalMin.toString()) }
    var ping by remember { mutableStateOf(Fmt.plain(st.pingMax)) }
    var loss by remember { mutableStateOf(Fmt.plain(st.lossMax)) }
    var confirm by remember { mutableStateOf(st.confirm.toString()) }
    var interval by remember { mutableStateOf((st.interval / 60).coerceAtLeast(1).toString()) }
    var alert by remember { mutableStateOf(st.alertEnabled) }
    var back by remember { mutableStateOf(st.alertBack) }
    Sheet("الحدود والتنبيه", onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Field(signal, { signal = it.take(5) }, "أضعف إشارة", Modifier.weight(1f), ltr = true, trailing = { UnitText("dBm") }, enabled = manage, error = run.err("signal_min"))
            Field(ping, { ping = it.take(5) }, "أعلى ping", Modifier.weight(1f), ltr = true, trailing = { UnitText("ms") }, enabled = manage, error = run.err("ping_max"))
            Field(loss, { loss = it.take(3) }, "أعلى فقد", Modifier.weight(1f), ltr = true, trailing = { UnitText("%") }, enabled = manage, error = run.err("loss_max"))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Field(confirm, { confirm = it.take(2) }, "التراجع بعد قراءات متتالية", Modifier.weight(1f), ltr = true, enabled = manage, error = run.err("confirm"))
            Field(interval, { interval = it.take(2) }, "القياس كل (دقيقة)", Modifier.weight(1f), ltr = true, enabled = manage, error = run.err("interval"))
        }
        Spacer(Modifier.height(16.dp))
        ToggleRow("رسالة عند تراجع الجودة", alert, { if (manage) alert = it }, icon = Lucide.Bell)
        run.err("alert_enabled")?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = Theme.t.caption, color = c.danger)
        }
        Spacer(Modifier.height(10.dp))
        ToggleRow("رسالة عند تحسّنها", back, { if (manage) back = it }, icon = Lucide.CircleCheck)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("المستلمون", style = Theme.t.caption, color = c.textDim)
            Spacer(Modifier.width(8.dp))
            if (st.recipients > 0) Tag(Fmt.int(st.recipients), c.info, icon = Lucide.Send)
            else {
                Row(Modifier.clip(RoundedCornerShape(10.dp)).pressable { onDismiss(); nav.navigate(OutageSettingsR) }) {
                    Tag("غير مضبوطين", c.warning, icon = Lucide.TriangleAlert)
                }
            }
        }
        if (manage) {
            Spacer(Modifier.height(16.dp))
            Button(
                "حفظ", {
                    run.run(onDone = { onSaved() }) {
                        app.repo.linksSettings(
                            mapOf(
                                "signal_min" to signal.trim(), "ping_max" to ping.trim(), "loss_max" to loss.trim(), "confirm" to confirm.trim(),
                                "interval" to interval.trim(), "alert_enabled" to alert, "alert_back" to back,
                            ),
                        )
                    }
                },
                Modifier.fillMaxWidth(), icon = Lucide.Check, loading = run.busy != null,
            )
        }
    }
}

// ---------------------------------------------------------------------
// صفحة الرابط
// ---------------------------------------------------------------------

private val LinkRanges = listOf("24h" to "24 ساعة", "7d" to "7 أيام", "30d" to "30 يوماً")

@Composable
fun LinkScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val manage = s.can("links.manage")
    val loader = rememberParamLoader("link:$id", mapOf("range" to "24h")) { p -> app.repo.link(id, p.s("range").ifBlank { "24h" }) }
    val load by loader.state.collectAsState()
    val p by loader.params.collectAsState()
    RefreshOnReturn { loader.refresh(silent = true) }
    Every(60_000) { loader.refresh(silent = true) }
    val twoColumns = pageWiderThan(980.dp)

    Screen(
        load.data?.link?.name ?: "الرابط", subtitle = "جودة الروابط", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            val l = load.data?.link
            if (l != null && l.active) {
                RoundIcon(
                    Lucide.RefreshCw, { run.run("check", onDone = { loader.refresh(silent = true) }) { app.repo.linkCheck(id) } },
                    tint = if (run.isBusy("check")) c.textFaint else c.text, label = "قياس الآن",
                )
            }
            if (manage && l != null) RoundIcon(Lucide.Pencil, { nav.navigate(LinkFormR(id)) }, label = "تعديل")
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 140.dp) { d ->
            val l = d.link
            item(key = "stats") { LinkStats(d, if (pageWiderThan(720.dp)) 4 else 2) }
            if (l.active && l.state == "degraded" && !l.reasons.isNullOrBlank()) item(key = "why") { Notice(Lucide.TriangleAlert, Fmt.readings(l.reasons), c.danger) }
            else if (!l.error.isNullOrBlank()) item(key = "err") { Notice(Lucide.CircleAlert, l.error, c.warning) }
            val range = p.s("range").ifBlank { "24h" }
            val main: @Composable ColumnScope.() -> Unit = {
                LinkQualityPanel(d, range) { loader.set("range", it) }
                LinkHistoryPanel(d)
            }
            val side: @Composable ColumnScope.() -> Unit = {
                LinkInfoPanel(d, onSite = { sid -> nav.navigate(SiteR(sid)) }, onRouter = { nav.navigate(RouterR(l.routerId)) })
                LinkEventsPanel(d)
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
private fun LinkStats(d: LinkDetail, columns: Int) {
    val c = Theme.c
    val l = d.link
    val st = linkStyle(l)
    val lim = l.limits
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        { m -> StatTile(Lucide.Signal, "الحالة", st.label, st.color, m, foot = l.checkedAt?.let { "آخر قياس ${Fmt.ago(it)}" }) },
        { m ->
            StatTile(
                Lucide.Wifi, "الإشارة", if (d.wireless) dbm(l.signal) else "—", c.info, m,
                foot = if (d.wireless) "الحد ${dbm(lim.signal)}" else "لا تُقرأ",
            )
        },
        { m -> StatTile(Lucide.Activity, "ping", ms(l.rtt), c.primary, m, foot = "الحد ${ms(lim.ping)}") },
        { m -> StatTile(Lucide.Gauge, "الفقد", pct(l.loss), c.warning, m, foot = "الحد ${pct(lim.loss)}") },
    )
    TileRows(tiles, columns)
}

@Composable
private fun LinkQualityPanel(d: LinkDetail, range: String, onRange: (String) -> Unit) {
    val c = Theme.c
    val s = d.series
    val l = d.link
    val lim = l.limits
    Panel(Lucide.ChartLine, "الجودة") {
        Segmented(LinkRanges.map { it.second }, LinkRanges.indexOfFirst { it.first == range }.coerceAtLeast(0), { onRange(LinkRanges[it].first) })
        Spacer(Modifier.height(16.dp))
        if (s.count == 0) {
            EmptyState(Lucide.ChartLine, "لا توجد قراءات في هذه المدة")
        } else {
            if (d.wireless) {
                Text("الإشارة", style = Theme.t.label, color = c.textDim)
                Spacer(Modifier.height(8.dp))
                SeriesChart(
                    listOfNotNull(
                        ChartSeries("الإشارة", s.signal, c.primary),
                        lim.signal?.let { v -> ChartSeries("الحد", s.labels.map { v.toDouble() }, c.danger, limit = true) },
                    ),
                    s.labels, format = { "${it.toInt()} dBm" }, height = 180.dp, fromZero = false,
                )
                Spacer(Modifier.height(18.dp))
            }
            if (l.address.isNotBlank()) {
                Text("ping والفقد", style = Theme.t.label, color = c.textDim)
                Spacer(Modifier.height(8.dp))
                SeriesChart(
                    listOfNotNull(
                        ChartSeries("ping", s.rtt, c.info),
                        ChartSeries("الفقد", s.loss, c.warning, bars = true, right = true),
                        lim.ping?.let { v -> ChartSeries("حد ping", s.labels.map { v }, c.danger, limit = true) },
                    ),
                    s.labels, format = { trimNum(it) + " ms" }, formatRight = { trimNum(it) + "%" }, height = 170.dp,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        val st = s.stats
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (d.wireless) LinkFact("أضعف إشارة", dbm(st.signalMin))
            LinkFact("متوسط ping", ms(st.rttAvg))
            LinkFact("أعلى ping", ms(st.rttMax))
            LinkFact("متوسط الفقد", pct(st.lossAvg))
            LinkFact("وقت الجودة الجيدة", pct(st.goodPct))
        }
    }
}

@Composable
private fun LinkFact(label: String, value: String) {
    val c = Theme.c
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceHigh)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(label, style = Theme.t.caption, color = c.textFaint)
        Text(value, style = Theme.t.bodyStrong, color = c.text)
    }
}

@Composable
private fun LinkHistoryPanel(d: LinkDetail) {
    val c = Theme.c
    Panel(Lucide.History, "السجل") {
        if (d.samples.isEmpty()) {
            EmptyState(Lucide.History, "لا توجد قراءات بعد")
            return@Panel
        }
        if (!pageWiderThan(700.dp)) {
            LinkHistoryPhone(d)
            return@Panel
        }
        val cols = buildList {
            add("الوقت" to 1.5f)
            if (d.wireless) {
                add("الإشارة" to 1f)
                add("SNR" to 0.8f)
                add("CCQ" to 0.8f)
            }
            add("ping" to 0.9f)
            add("أعلى ping" to 0.9f)
            add("الفقد" to 0.8f)
        }
        Row(Modifier.padding(bottom = 6.dp)) {
            cols.forEach { (label, w) -> Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(w), maxLines = 1) }
        }
        d.samples.forEachIndexed { i, r ->
            if (i > 0) Hairline()
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (r.bad) c.danger.copy(alpha = 0.07f) else Color.Transparent)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val cells = buildList {
                    add(Fmt.dateTime(r.at))
                    if (d.wireless) {
                        add(dbm(r.signal))
                        add(r.snr?.let { Fmt.ltr("$it dB") } ?: "—")
                        add(r.ccq?.let { Fmt.ltr("$it%") } ?: "—")
                    }
                    add(ms(r.rtt))
                    add(ms(r.rttMax))
                    add(pct(r.loss))
                }
                cells.forEachIndexed { k, v ->
                    Text(
                        v, style = Theme.t.body, color = if (k == 0) c.textDim else if (r.bad) c.danger else c.text,
                        modifier = Modifier.weight(cols[k].second), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** سجل القراءات على الهاتف: الوقت والإشارة وping والفقد، وتفاصيلها بخط أصغر تحتها */
@Composable
private fun LinkHistoryPhone(d: LinkDetail) {
    val c = Theme.c
    val heads = listOfNotNull("الوقت", if (d.wireless) "الإشارة" else null, "ping", "الفقد")
    val weight = { k: Int -> if (k == heads.lastIndex) 0.7f else 1f }
    Row(Modifier.padding(bottom = 6.dp)) {
        heads.forEachIndexed { k, label -> Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(weight(k)), maxLines = 1) }
    }
    FoldedRows(d.samples, 12) { r ->
        val main = if (r.bad) c.danger else c.text
        val radio = listOfNotNull(r.snr?.let { "$it dB" }, r.ccq?.let { "$it%" }).dots()
        val cells = listOfNotNull(
            Fmt.time(r.at) to Fmt.ltr(Fmt.dayMonth(r.at)),
            if (d.wireless) dbm(r.signal) to (if (radio.isEmpty()) null else Fmt.ltr(radio)) else null,
            ms(r.rtt) to r.rttMax?.let { "أعلى ${ms(it)}" },
            pct(r.loss) to null,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (r.bad) c.danger.copy(alpha = 0.07f) else Color.Transparent)
                .padding(vertical = 8.dp),
        ) {
            cells.forEachIndexed { k, (value, note) ->
                Column(Modifier.weight(weight(k))) {
                    Text(value, style = Theme.t.body, color = if (k == 0) c.textDim else main, maxLines = 1)
                    if (note != null) Text(note, style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LinkInfoPanel(d: LinkDetail, onSite: (Long) -> Unit, onRouter: () -> Unit) {
    val c = Theme.c
    val l = d.link
    Panel(Lucide.RadioTower, "الرابط") {
        val sid = l.siteId
        if (sid != null) InfoRow("البرج", l.site, valueColor = c.primary, onClick = { onSite(sid) }) else InfoRow("البرج", null)
        InfoRow("يُقاس من", l.router.orEmpty() + if (!l.routerOnline) " · غير متصل" else "", valueColor = c.primary, onClick = onRouter)
        InfoRow("الطرف الآخر", l.address.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) })
        if (d.wireless) {
            InfoRow("الواجهة", l.iface?.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) })
            InfoRow("MAC", l.remoteMac?.takeIf { it.isNotBlank() }, mono = true)
            InfoRow("السرعة", l.rate?.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) })
        }
        InfoRow("حدود خاصة", if (l.signalMin != null || l.pingMax != null || l.lossMax != null) "نعم" else "الحدود العامة")
    }
}

@Composable
private fun LinkEventsPanel(d: LinkDetail) {
    val c = Theme.c
    Panel(Lucide.Bell, "التراجع والتحسن") {
        if (d.events.isEmpty()) {
            EmptyState(Lucide.CircleCheck, "لا توجد أحداث")
            return@Panel
        }
        d.events.forEachIndexed { i, ev ->
            if (i > 0) Hairline()
            val better = ev.level == "success"
            Row(Modifier.padding(vertical = 9.dp), verticalAlignment = Alignment.Top) {
                Tag(if (better) "تحسّنت" else "تراجعت", if (better) c.success else c.danger)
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
// نموذج الرابط
// ---------------------------------------------------------------------

class LinkFormModel : ViewModel() {
    var ready by mutableStateOf(false)
    var name by mutableStateOf("")
    var siteId by mutableStateOf<Long?>(null)
    var routerId by mutableStateOf<Long?>(null)
    var address by mutableStateOf("")
    var iface by mutableStateOf("")
    var mac by mutableStateOf("")
    var active by mutableStateOf(true)
    var signal by mutableStateOf("")
    var ping by mutableStateOf("")
    var loss by mutableStateOf("")
    var found by mutableStateOf<LinkDiscovery?>(null)
    var picked by mutableStateOf<String?>(null)

    fun fill(l: LinkRow) {
        name = l.name
        siteId = l.siteId
        routerId = l.routerId
        address = l.address
        iface = l.iface.orEmpty()
        mac = l.remoteMac.orEmpty()
        active = l.active
        signal = l.signalMin?.toString().orEmpty()
        ping = Fmt.plain(l.pingMax)
        loss = Fmt.plain(l.lossMax)
    }

    fun body(): Map<String, Any?> = mapOf(
        "name" to name.trim(), "site_id" to siteId, "router_id" to routerId, "address" to address.trim(), "interface" to iface.trim(),
        "remote_mac" to mac.trim(), "signal_min" to signal.trim(), "ping_max" to ping.trim(), "loss_max" to loss.trim(), "is_active" to active,
    )
}

private data class LinkFormLoad(val options: LinkOptions, val link: LinkRow?)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinkFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val run = rememberRunner()
    val c = Theme.c
    val vm: LinkFormModel = viewModel(key = "link-form:$id") { LinkFormModel() }
    val (state, loader) = rememberLoader("link-form:$id") {
        coroutineScope {
            val o = async { app.repo.linkOptions() }
            val l = async { id?.let { app.repo.link(it, "24h").link } }
            LinkFormLoad(o.await(), l.await())
        }
    }
    val load by state
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        d.link?.let { vm.fill(it) }
    }

    fun save() {
        run.run("save", onDone = { r ->
            app.changed()
            val saved = r.redirect?.removePrefix("/links/")?.toLongOrNull()
            if (id == null && saved != null) nav.navigate(LinkR(saved)) { popUpTo<LinkFormR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.linkSave(id, vm.body()) }
    }

    Screen(
        if (id == null) "رابط جديد" else "تعديل الرابط",
        subtitle = load.data?.link?.name ?: "جودة الروابط",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (id != null && load.data != null) RoundIcon(Lucide.Trash2, { confirmDelete = true }, tint = c.danger, label = "حذف") },
        bottomBar = if (load.data != null) ({
            ActionBar {
                Button(
                    if (id == null) "إضافة الرابط" else "حفظ", { save() }, Modifier.weight(1f), icon = if (id == null) Lucide.Plus else Lucide.Save,
                    loading = run.isBusy("save"), enabled = run.busy == null,
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 2, skeletonHeight = 180.dp) { d ->
            val o = d.options
            val g = o.defaults
            item(key = "link") {
                Panel(Lucide.Signal, "الرابط") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Field(vm.name, { vm.name = it.take(120) }, "الاسم", Modifier.weight(1f), icon = Lucide.Signal, error = run.err("name"))
                        Picker(
                            "البرج", o.sites, o.sites.firstOrNull { it.id == vm.siteId }, PickItem::name, { vm.siteId = it.id }, Modifier.weight(1f),
                            icon = Lucide.RadioTower, error = run.err("site_id"), allowNone = "—", onNone = { vm.siteId = null },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Picker(
                        "يُقاس من جهاز MikroTik", o.routers, o.routers.firstOrNull { it.id == vm.routerId }, ::linkRouterText,
                        { r ->
                            vm.routerId = r.id
                            vm.found = null
                            vm.picked = null
                            // البرج يتبع الجهاز ما لم يُختر
                            if (vm.siteId == null) r.siteId?.takeIf { sid -> o.sites.any { it.id == sid } }?.let { vm.siteId = it }
                        },
                        icon = Lucide.Router, error = run.err("router_id"),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        "اكتشاف", {
                            val rid = vm.routerId
                            if (rid == null) notice.error("اختر جهاز MikroTik.") else run.fetch("discover", block = { app.repo.linksDiscover(rid) }) { r ->
                                vm.found = r
                                vm.picked = null
                                if (r.wireless.isEmpty() && r.neighbors.isEmpty()) notice.show("لم يُعثر على أطراف لاسلكية أو أجهزة مجاورة.", NoticeKind.Warning)
                            }
                        },
                        icon = Lucide.ScanLine, tone = Tone.Neutral, height = 44.dp, loading = run.isBusy("discover"),
                    )
                    vm.found?.let { f ->
                        if (f.wireless.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text("الأطراف اللاسلكية", style = Theme.t.label, color = c.textDim)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                f.wireless.forEachIndexed { i, w ->
                                    val key = "w$i"
                                    FoundChip(
                                        listOfNotNull(w.signal?.let { dbm(it) } ?: w.mac, w.iface?.let { Fmt.ltr(it) }).dots(),
                                        w.ip ?: w.mac, vm.picked == key,
                                    ) {
                                        vm.picked = key
                                        w.iface?.takeIf { it.isNotBlank() }?.let { vm.iface = it }
                                        w.mac?.takeIf { it.isNotBlank() }?.let { vm.mac = it }
                                        w.ip?.takeIf { it.isNotBlank() }?.let { vm.address = it }
                                    }
                                }
                            }
                        }
                        if (f.neighbors.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text("الأجهزة المجاورة", style = Theme.t.label, color = c.textDim)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                f.neighbors.forEachIndexed { i, n ->
                                    val key = "n$i"
                                    val main = n.identity?.takeIf { it.isNotBlank() } ?: n.board?.takeIf { it.isNotBlank() } ?: n.address.orEmpty()
                                    FoundChip(main, n.address, vm.picked == key) {
                                        vm.picked = key
                                        n.address?.takeIf { it.isNotBlank() }?.let { vm.address = it }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Field(vm.address, { vm.address = it.take(64) }, "عنوان الطرف الآخر (ping)", icon = Lucide.Crosshair, ltr = true, error = run.err("address"))
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Field(vm.iface, { vm.iface = it.take(64) }, "الواجهة اللاسلكية", Modifier.weight(1f), icon = Lucide.Wifi, ltr = true, error = run.err("interface"))
                        Field(vm.mac, { vm.mac = it.take(17) }, "MAC الطرف الآخر", Modifier.weight(1f), icon = Lucide.Fingerprint, ltr = true, error = run.err("remote_mac"))
                    }
                    Spacer(Modifier.height(12.dp))
                    ToggleRow("المراقبة مفعّلة", vm.active, { vm.active = it }, icon = Lucide.Activity)
                }
            }
            item(key = "limits") {
                Panel(Lucide.SlidersHorizontal, "حدود خاصة بهذا الرابط") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        // الفارغ يتبع الحد العام الظاهر فيه
                        Field(
                            vm.signal, { vm.signal = it.take(4) }, "أضعف إشارة", Modifier.weight(1f), ltr = true, trailing = { UnitText("dBm") }, error = run.err("signal_min"),
                            placeholder = g.signalMin.toString(),
                        )
                        Field(
                            vm.ping, { vm.ping = it.take(5) }, "أعلى ping", Modifier.weight(1f), ltr = true, trailing = { UnitText("ms") }, error = run.err("ping_max"),
                            placeholder = Fmt.plain(g.pingMax),
                        )
                        Field(
                            vm.loss, { vm.loss = it.take(3) }, "أعلى فقد", Modifier.weight(1f), ltr = true, trailing = { UnitText("%") }, error = run.err("loss_max"),
                            placeholder = Fmt.plain(g.lossMax),
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete && id != null) {
        Confirm("حذف الرابط ${load.data?.link?.name.orEmpty()} وسجل قراءاته؟", confirm = "حذف", danger = true, onDismiss = { confirmDelete = false }) {
            confirmDelete = false
            run.run("delete", onDone = {
                app.changed()
                nav.navigate(LinksR) { popUpTo<LinksR> { inclusive = true } }
            }) { app.repo.linkDelete(id) }
        }
    }
}

private fun linkRouterText(r: PickRouter) = r.name + if (r.status == "offline") " (غير متصل)" else ""

@Composable
private fun FoundChip(main: String, sub: String?, picked: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (picked) c.primary.copy(alpha = 0.12f) else c.surfaceHigh)
            .pressable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(main, style = Theme.t.bodyStrong.copy(fontWeight = FontWeight.SemiBold), color = if (picked) c.primary else c.text)
        sub?.takeIf { it.isNotBlank() }?.let { Text(Fmt.ltr(it), style = Theme.t.caption, color = c.textDim) }
    }
}
