package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.long
import com.madixnexus.android.core.str
import com.madixnexus.android.data.Diagnosis
import com.madixnexus.android.data.RouterRow
import com.madixnexus.android.data.SessionRow
import com.madixnexus.android.ui.Every
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Act
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.ActionGrid
import com.madixnexus.android.ui.components.AreaChart
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.InfoCard
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Sparkline
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberCopy
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.*
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.more.modulesFor
import com.madixnexus.android.ui.shell.dockClearance
import com.madixnexus.android.ui.theme.Theme

/** تبويب الشبكة: اختصارات الأقسام ثم أجهزة MikroTik */
@Composable
fun NetworkScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val links = remember(s.user, s.features, c) { modulesFor(s, c).firstOrNull { it.title == "الشبكة" }?.items.orEmpty().filter { it.route !is RoutersR } }
    val (state, loader) = rememberLoader("routers") { app.repo.routersAll() }
    val load by state
    var add by remember { mutableStateOf(false) }

    Every(30_000) { loader.refresh(silent = true) }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        "الشبكة", back = false, refreshing = load.refreshing, onRefresh = { loader.refresh() }, bottomPadding = dockClearance(),
        actions = { if (load.data?.canManage == true) RoundIcon(Lucide.Plus, { add = true }, tint = c.primary) },
    ) {
        if (links.isNotEmpty()) item(key = "links") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                links.forEach { m -> ActionChip(m.label, m.icon, { nav.navigate(m.route) }, tint = m.tint) }
            }
        }
        if (s.can("routers.view")) {
            loaded(load, { loader.refresh() }, skeletonHeight = 150.dp) { data ->
                item(key = "summary") { Summary(data.items) }
                if (data.items.isEmpty()) item(key = "empty") { EmptyState(Lucide.Router, "لا توجد أجهزة") }
                data.items.forEach { r -> item(key = "r${r.id}") { RouterCard(r) { nav.navigate(routerTarget(r)) } } }
            }
        }
    }
    if (add) AddRouterSheet { add = false }
}

/** أجهزة MikroTik، وأجهزة منطقة واحدة حين تُفتح من المناطق */
@Composable
fun RoutersScreen(area: Long? = null, title: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val (state, loader) = rememberLoader("routers") { app.repo.routersAll() }
    val load by state
    var add by remember { mutableStateOf(false) }
    Every(30_000) { loader.refresh(silent = true) }
    RefreshOnReturn { loader.refresh(silent = true) }
    val shown = load.data?.items?.filter { area == null || it.areaId == area }
    Screen(
        "أجهزة MikroTik",
        subtitle = if (area == null) null else title ?: shown?.firstNotNullOfOrNull { it.area },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.canManage == true) RoundIcon(Lucide.Plus, { add = true }, tint = c.primary) },
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 150.dp) { _ ->
            val list = shown.orEmpty()
            item(key = "summary") { Summary(list) }
            if (list.isEmpty()) item(key = "empty") { EmptyState(Lucide.Router, "لا توجد أجهزة") }
            list.forEach { r -> item(key = "r${r.id}") { RouterCard(r) { nav.navigate(routerTarget(r)) } } }
        }
    }
    if (add) AddRouterSheet { add = false }
}

/** الجهاز قيد الربط يفتح معالج الربط، وغيره يفتح تفاصيله */
private fun routerTarget(r: RouterRow): Any = if (r.connecting) RouterConnectR(r.id) else RouterR(r.id)

/** اختيار طريقة إضافة جهاز MikroTik */
@Composable
private fun AddRouterSheet(onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val c = Theme.c
    Sheet("إضافة جهاز MikroTik", onDismiss) {
        ChoiceTile(Lucide.Waypoints, "ربط جهاز جديد", "أمر واحد في Terminal ومتابعة حية حتى يجهز", c.primary) { onDismiss(); nav.navigate(RouterConnectR()) }
        Spacer(Modifier.height(10.dp))
        ChoiceTile(Lucide.SlidersHorizontal, "إضافة يدوية", "ببيانات API: العنوان والمنفذ والمستخدم", c.accent) { onDismiss(); nav.navigate(RouterFormR()) }
    }
}

@Composable
private fun ChoiceTile(icon: ImageVector, title: String, text: String, tint: Color, onClick: () -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = Theme.t.bodyStrong, color = c.text)
                Text(text, style = Theme.t.caption, color = c.textDim)
            }
            Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Summary(all: List<RouterRow>) {
    val c = Theme.c
    val list = all.filter { it.active && !it.connecting }
    val online = list.count { it.online }
    val users = list.sumOf { it.hotspot + it.ppp }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Pill("$online/${list.size}", "متصل", if (online == list.size) c.success else c.warning, Modifier.weight(1f))
        Pill(Fmt.int(users), "مستخدم", c.primary, Modifier.weight(1f))
        Pill(Fmt.int(list.count { !it.online }), "متوقف", if (list.any { !it.online }) c.danger else c.textFaint, Modifier.weight(1f))
    }
}

@Composable
private fun Pill(value: String, label: String, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(color.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(value, style = Theme.t.number, color = color)
        Text(label, style = Theme.t.caption, color = Theme.c.textDim)
    }
}

@Composable
fun RouterCard(r: RouterRow, onClick: () -> Unit) {
    val c = Theme.c
    val st = Status.router(c, r.status)
    if (r.connecting || !r.active) {
        Glass(Modifier.fillMaxWidth().alpha(if (r.active) 1f else 0.62f), onClick = onClick, tint = if (r.connecting) c.warning else null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(if (r.connecting) c.warning else c.textFaint, pulse = r.connecting, size = 9.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOfNotNull(r.site ?: r.area, r.host).joinToString(" · "), style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (r.connecting) Tag("قيد الربط", c.warning, icon = Lucide.Waypoints) else Tag("معطّل", c.textDim, icon = Lucide.Power)
            }
        }
        return
    }
    Glass(Modifier.fillMaxWidth(), onClick = onClick, tint = if (r.online) null else c.danger) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusDot(st.color, pulse = r.online, size = 9.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(r.name, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(r.site ?: r.area, r.host).joinToString(" · ").ifBlank { st.label }, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Fmt.int(r.hotspot + r.ppp), style = Theme.t.number, color = if (r.online) c.text else c.textFaint)
                Text("متصل", style = Theme.t.caption, color = c.textFaint)
            }
        }
        if (r.online) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Gauge("المعالج", r.cpu, Modifier.weight(1f))
                Gauge("الذاكرة", r.memory, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                r.uptime?.let { Tag("يعمل منذ ${Fmt.duration(it)}", c.success, icon = Lucide.Clock) }
                r.version?.takeIf { it.isNotBlank() }?.let { Tag("v$it", c.textDim) }
                if (r.pendingTasks > 0) Tag("${Fmt.int(r.pendingTasks)} مهمة معلّقة", c.warning, icon = Lucide.ListChecks)
                else if (r.hotspot > 0 && r.ppp > 0) Tag("${Fmt.int(r.hotspot)} هوتسبوت · ${Fmt.int(r.ppp)} PPPoE", c.info)
            }
        } else {
            Spacer(Modifier.height(10.dp))
            Text(
                r.lastError?.takeIf { it.isNotBlank() } ?: (r.lastSeen?.let { "آخر ظهور ${Fmt.ago(it)}" } ?: st.label),
                style = Theme.t.caption, color = c.danger, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Gauge(label: String, value: Int?, modifier: Modifier) {
    val c = Theme.c
    val v = value ?: 0
    val color = when {
        value == null -> c.textFaint
        v >= 85 -> c.danger
        v >= 65 -> c.warning
        else -> c.accent
    }
    Column(modifier) {
        Row {
            Text(label, style = Theme.t.caption, color = c.textDim, modifier = Modifier.weight(1f))
            Text(value?.let { "$it%" } ?: "—", style = Theme.t.label, color = color)
        }
        Spacer(Modifier.height(5.dp))
        Meter(v / 100f, color = color, height = 5.dp)
    }
}

// ---------------------------------------------------------------------
// تفاصيل جهاز MikroTik
// ---------------------------------------------------------------------

private data class LiveSample(val cpu: Int?, val memory: Int?, val rx: Long, val tx: Long, val active: Int?, val uptime: String?)

@Composable
fun RouterScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val run = rememberRunner()
    val c = Theme.c
    val (state, loader) = rememberLoader("router:$id") { app.repo.router(id) }
    val load by state
    var chart by remember { mutableIntStateOf(0) }
    var reboot by remember { mutableStateOf(false) }
    var ping by remember { mutableStateOf(false) }
    var push by remember { mutableStateOf(false) }
    var doctor by remember { mutableStateOf(false) }
    var disconnect by remember { mutableStateOf<SessionRow?>(null) }
    val live = remember { mutableStateListOf<LiveSample>() }
    var liveError by remember { mutableStateOf<String?>(null) }
    val online = load.data?.router?.online == true
    val name = load.data?.router?.name

    RefreshOnReturn { loader.refresh(silent = true) }

    // قراءة حيّة كل 3 ثوانٍ ما دام الجهاز متصلاً والشاشة ظاهرة
    Every(3000, key = online, enabled = online) {
        runCatching { app.repo.routerLive(id) }
            .onSuccess { j ->
                liveError = null
                live.add(LiveSample(j.long("cpu")?.toInt(), j.long("memory")?.toInt(), j.long("rx") ?: 0, j.long("tx") ?: 0, j.long("active")?.toInt(), j.str("uptime")))
                if (live.size > 40) live.removeAt(0)
            }
            .onFailure { liveError = it.friendly() }
    }

    Screen(
        name ?: "جهاز MikroTik",
        subtitle = load.data?.router?.let { listOfNotNull(it.model, it.host).joinToString(" · ") },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.can?.manage == true) RoundIcon(Lucide.Pencil, { nav.navigate(RouterFormR(id)) }) },
    ) {
        loaded(load, { loader.refresh() }) { d ->
            val r = d.router
            val a = d.admin
            val st = Status.router(c, r.status)
            if (a.connecting && d.can.manage) item(key = "connecting") {
                Banner(Lucide.Waypoints, "لم يكتمل ربط الجهاز", c.warning) {
                    ActionChip("أكمل الربط", Lucide.ChevronLeft, { nav.navigate(RouterConnectR(id)) }, tint = c.warning)
                }
            }
            if (!a.active) item(key = "inactive") { Banner(Lucide.Power, "معطّل في النظام", c.textDim) }
            item(key = "status") {
                Glass(Modifier.fillMaxWidth(), tint = st.color) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(st.color, pulse = r.online, size = 10.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(st.label, style = Theme.t.heading, color = st.color, modifier = Modifier.weight(1f))
                        r.statusSince?.let { Text("منذ ${Fmt.ago(it).removePrefix("منذ ")}", style = Theme.t.caption, color = c.textDim) }
                    }
                    if (!r.online && !r.lastError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(r.lastError ?: "", style = Theme.t.body, color = c.textDim)
                    }
                    if (r.online) {
                        val last = live.lastOrNull()
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Gauge("المعالج", last?.cpu ?: r.cpu, Modifier.weight(1f))
                            Gauge("الذاكرة", last?.memory ?: r.memory, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        Row {
                            LiveFigure("تنزيل", Fmt.bps(last?.rx ?: r.rx), c.accent, live.map { it.rx.toDouble() }, Modifier.weight(1f))
                            Spacer(Modifier.width(12.dp))
                            LiveFigure("رفع", Fmt.bps(last?.tx ?: r.tx), c.violet, live.map { it.tx.toDouble() }, Modifier.weight(1f))
                        }
                        liveError?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, style = Theme.t.caption, color = c.warning)
                        }
                    }
                }
            }
            item(key = "actions") {
                val acts = buildList {
                    add(Act("مزامنة", Lucide.RefreshCw, c.primary, enabled = run.busy == null) { run.run("sync", onDone = { loader.refresh() }) { app.repo.routerSync(id) } })
                    if (s.can("sessions.view")) add(Act("المتصلون", Lucide.Users, c.success) { nav.navigate(SessionsR(id)) })
                    if (a.ai.offered) add(Act(if (a.ai.available) "فحص ذكي" else "الفحص الذكي", Lucide.Sparkles, c.violet, enabled = a.ai.available) { doctor = true })
                    if (s.can("routers.control") && r.online) add(Act("Ping", Lucide.Activity, c.accent) { ping = true })
                    if (d.can.reboot && r.online) add(Act("إعادة تشغيل", Lucide.Power, c.danger) { reboot = true })
                    if (s.can("power.view") && s.has("power")) add(Act("الطاقة", Lucide.BatteryCharging, c.warning) { nav.navigate(PowerDetailR(id)) })
                    if (s.can("maintenance.manage") && s.has("maintenance")) add(Act("مهمة صيانة", Lucide.Wrench, c.violet) { nav.navigate(TaskFormR(router = id)) })
                }
                ActionGrid(acts)
            }
            item(key = "stats") {
                val st2 = a.stats
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            Lucide.Ticket, "الكروت على الجهاز", Fmt.int(st2.cardsPresent), c.violet, Modifier.weight(1f),
                            foot = if (st2.cardsMissing > 0) "ناقصة ${Fmt.int(st2.cardsMissing)}" else "مكتملة",
                            onClick = if (d.can.push && st2.cardsMissing > 0 && a.active) ({ push = true }) else null,
                        )
                        StatTile(Lucide.Users, "المشتركون", Fmt.int(st2.subscribers), c.info, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            Lucide.History, "جلسات اليوم", Fmt.int(st2.sessionsToday), c.success, Modifier.weight(1f),
                            onClick = if (s.can("sessions.view")) ({ nav.navigate(SessionsR(id)) }) else null,
                        )
                        StatTile(
                            Lucide.ListChecks, "المهام المعلّقة", Fmt.int(st2.pendingTasks), if (st2.pendingTasks > 0) c.warning else c.textDim, Modifier.weight(1f),
                            onClick = if ("tasks" in a.tabs) ({ nav.navigate(RouterTabR(id, "tasks", r.name)) }) else null,
                        )
                    }
                }
            }
            val cables = s.can("routers.cables") && s.has("cables")
            val sections = a.tabs.mapNotNull { t -> RouterSections[t]?.let { t to it } } +
                (if (cables) listOf("cables" to ("فحص الكابلات" to Lucide.EthernetPort)) else emptyList())
            if (sections.isNotEmpty()) {
                item(key = "sections-title") { SectionTitle("أقسام الجهاز") }
                item(key = "sections") {
                    Grid(sections, columns = 2, spacing = 8) { (t, meta), m ->
                        SectionTile(meta.first, meta.second, sectionTint(t), m) {
                            nav.navigate(if (t == "cables") CablesR(id) else RouterTabR(id, t, r.name))
                        }
                    }
                }
            }
            if (d.metrics.size > 1) {
                item(key = "chart") {
                    Glass(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("آخر 24 ساعة", style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Segmented(listOf("المستخدمون", "المعالج"), chart, { chart = it })
                        Spacer(Modifier.height(12.dp))
                        if (chart == 0) {
                            AreaChart(d.metrics.map { it.users }, color = c.primary, labels = d.metrics.map { it.time }, format = { Fmt.int(it) })
                        } else {
                            AreaChart(d.metrics.map { it.cpu }, color = c.warning, labels = d.metrics.map { it.time }, format = { "${it.toInt()}%" }, baseline = 0.0, threshold = 85.0)
                        }
                    }
                }
            }
            item(key = "hw-title") { SectionTitle("معلومات الجهاز") }
            item(key = "hw") {
                InfoCard(
                    listOf(
                        "الهوية" to r.identity,
                        "الطراز" to r.model,
                        "الإصدار" to r.version,
                        "الرقم التسلسلي" to r.serial,
                        "المعمارية" to listOfNotNull(r.architecture, r.cpuCount?.let { "$it نواة" }).joinToString(" · "),
                        "الذاكرة" to r.memoryTotal?.let { Fmt.bytes(it) },
                        "التخزين" to if (r.hddTotal != null) "${Fmt.bytes(r.hddFree)} متاح من ${Fmt.bytes(r.hddTotal)}" else null,
                        "الحرارة" to r.temperature?.let { "${Fmt.one(it)}°" },
                        "الجهد" to r.voltage?.let { "${Fmt.one(it)} V" },
                        "واجهة الإنترنت" to r.wan,
                        "مدة التشغيل" to r.uptime?.let { Fmt.duration(it) },
                        "البرج / الموقع" to a.site,
                        "اتصال API" to a.api?.let { api -> Fmt.ltr("${api.host}:${api.port}") + (if (api.ssl) " · SSL" else "") },
                        "مستخدم API" to a.api?.user,
                        "آخر مزامنة" to a.polledAt?.let { Fmt.ago(it) },
                    ).filter { !it.second.isNullOrBlank() },
                )
            }
            item(key = "sessions-title") { SectionTitle("المتصلون (${d.sessions.size})") }
            if (d.sessions.isEmpty()) item(key = "sessions-empty") { EmptyState(Lucide.Users, "لا يوجد متصلون") }
            d.sessions.take(60).forEach { row ->
                item(key = "s${row.id}") {
                    SessionCard(row, onOpen = { sessionTarget(row)?.let { nav.navigate(it) } }, onDisconnect = if (d.can.disconnect) ({ disconnect = row }) else null)
                }
            }
        }
    }

    if (reboot) Confirm("إعادة تشغيل الجهاز؟", message = name, confirm = "إعادة تشغيل", danger = true, icon = Lucide.Power, onDismiss = { reboot = false }) {
        reboot = false
        run.run("reboot", onDone = { loader.refresh() }) { app.repo.routerReboot(id) }
    }
    disconnect?.let { row ->
        Confirm("قطع اتصال ${row.username}؟", confirm = "قطع", danger = true, icon = Lucide.Unplug, onDismiss = { disconnect = null }) {
            disconnect = null
            run.run("disc", onDone = { loader.patch { d -> d.copy(sessions = d.sessions.filterNot { it.id == row.id }) } }) { app.repo.disconnect(row.id) }
        }
    }
    if (push) {
        val missing = load.data?.admin?.stats?.cardsMissing ?: 0
        Confirm("رفع ${Fmt.int(missing)} كرت إلى ${name.orEmpty()}؟", confirm = "رفع", icon = Lucide.CloudUpload, onDismiss = { push = false }) {
            push = false
            run.run("push", onDone = { r -> r.jobId?.let { nav.navigate(JobR(it)) } ?: loader.refresh(silent = true) }) { app.repo.routerPushCards(id) }
        }
    }
    if (ping) PingSheet(id) { ping = false }
    if (doctor) DoctorSheet(id, name) { doctor = false }
}

@Composable
private fun sectionTint(tab: String): Color {
    val c = Theme.c
    return when (tab) {
        "hotspot", "active" -> c.success
        "hosts", "neighbors" -> c.info
        "users", "import" -> c.violet
        "ppp", "queues" -> c.accent
        "bindings", "walled", "tasks" -> c.warning
        "files", "setup" -> c.primary
        "cables" -> c.accent
        else -> c.textDim
    }
}

/** بلاطة قسم من أقسام الجهاز */
@Composable
private fun SectionTile(label: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        modifier.clip(RoundedCornerShape(18.dp)).background(c.surface).border(1.dp, c.stroke, RoundedCornerShape(18.dp))
            .pressable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(label, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp), modifier = Modifier.weight(1f))
    }
}

/** الفحص الذكي: تشخيص حالة الجهاز بالعربية مع حل مقترح */
@Composable
private fun DoctorSheet(id: Long, name: String?, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val run = rememberRunner()
    val copy = rememberCopy()
    val c = Theme.c
    var result by remember { mutableStateOf<Diagnosis?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    fun go() {
        error = null
        run.fetch("doctor", onError = { error = it.friendly() }, block = { app.repo.routerDiagnose(id) }) { result = it }
    }
    LaunchedEffect(Unit) { go() }
    Sheet("فحص ذكي", onDismiss) {
        val res = result
        when {
            run.isBusy("doctor") -> Row(Modifier.fillMaxWidth().padding(vertical = 26.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(20.dp), color = c.violet, strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text("جارٍ فحص ${name ?: "الجهاز"}…", style = Theme.t.body, color = c.textDim)
            }
            error != null -> Banner(Lucide.CircleX, error.orEmpty(), c.danger)
            res != null -> {
                val color = when (res.level) {
                    "ok" -> c.success
                    "bad" -> c.danger
                    else -> c.warning
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when (res.level) { "ok" -> Lucide.CircleCheck; "bad" -> Lucide.CircleX; else -> Lucide.TriangleAlert },
                        null, tint = color, modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(res.levelLabel, style = Theme.t.heading, color = color, modifier = Modifier.weight(1f))
                    if (!res.reachable) Tag("الجهاز لا يستجيب", c.danger, icon = Lucide.WifiOff)
                }
                Spacer(Modifier.height(12.dp))
                DiagnosisText(res.text)
            }
        }
        if (!run.isBusy("doctor")) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button("إعادة الفحص", { go() }, Modifier.weight(1f), icon = Lucide.RotateCw, tone = Tone.Neutral, height = 46.dp)
                result?.let { r -> Button("نسخ", { copy(r.text) }, Modifier.weight(1f), icon = Lucide.Copy, tone = Tone.Neutral, height = 46.dp) }
            }
        }
    }
}

/** نص التشخيص: عناوين، نقاط، وفقرات (مع إزالة رموز التنسيق) */
@Composable
private fun DiagnosisText(text: String) {
    val c = Theme.c
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        text.lines().map { it.trim().replace("**", "").replace("__", "") }.filter { it.isNotEmpty() }.forEach { line ->
            val bullet = line.startsWith("- ") || line.startsWith("• ") || line.startsWith("* ") || Regex("^\\d+[.)]\\s").containsMatchIn(line)
            when {
                line.startsWith("#") -> Text(line.trimStart('#', ' '), style = Theme.t.bodyStrong, color = c.text)
                line.endsWith(":") || line.endsWith("：") -> Text(line, style = Theme.t.bodyStrong, color = c.text)
                bullet -> Row {
                    Text("•", style = Theme.t.body, color = c.violet)
                    Spacer(Modifier.width(8.dp))
                    Text(line.removePrefix("- ").removePrefix("• ").removePrefix("* "), style = Theme.t.body, color = c.text)
                }
                else -> Text(line, style = Theme.t.body, color = c.text)
            }
        }
    }
}

@Composable
private fun LiveFigure(label: String, value: String, color: Color, series: List<Double>, modifier: Modifier) {
    val c = Theme.c
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.08f)).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (label == "تنزيل") Lucide.ArrowDown else Lucide.ArrowUp, null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = Theme.t.caption, color = c.textDim)
        }
        Text(value, style = Theme.t.heading, color = c.text, maxLines = 1)
        if (series.size > 1) {
            Spacer(Modifier.height(6.dp))
            Sparkline(series, Modifier.fillMaxWidth().height(28.dp), color = color)
        }
    }
}

@Composable
private fun PingSheet(routerId: Long, onDismiss: () -> Unit) {
    Sheet("Ping", onDismiss) { PingContent(routerId) }
}

/** الشاشة المناسبة لصاحب الجلسة: كرت أو مشترك */
fun sessionTarget(row: SessionRow): Any? = row.cardId?.let { CardR(it) } ?: row.subId?.let { SubscriberR(it) }

/** بطاقة جلسة: المستخدم، الجهاز، المدة، والاستهلاك */
@Composable
fun SessionCard(row: SessionRow, onOpen: (() -> Unit)?, onDisconnect: (() -> Unit)?, history: Boolean = false) {
    val c = Theme.c
    val ppp = row.service == "ppp" || row.service == "pppoe"
    Glass(Modifier.fillMaxWidth(), onClick = onOpen, shape = RoundedCornerShape(20.dp), padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background((if (ppp) c.violet else c.accent).copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(if (ppp) Lucide.Cable else Lucide.Wifi, null, tint = if (ppp) c.violet else c.accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(row.username, style = Theme.t.bodyStrong.copy(fontFamily = Theme.t.mono.fontFamily), color = c.text, maxLines = 1)
                    row.category?.let { Spacer(Modifier.width(6.dp)); Tag(it, c.info) }
                }
                Text(
                    listOfNotNull(row.owner ?: row.device, row.ip, row.router.takeIf { history }).joinToString(" · ").ifBlank { row.mac ?: "" },
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (onDisconnect != null) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.danger.copy(alpha = 0.10f)).pressable(onClick = onDisconnect),
                    contentAlignment = Alignment.Center,
                ) { Icon(Lucide.Unplug, "قطع الاتصال", tint = c.danger, modifier = Modifier.size(17.dp)) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tag(Fmt.duration(row.uptime), c.success, icon = Lucide.Clock)
            Tag(Fmt.bytes(row.bytesIn), c.accent, icon = Lucide.ArrowDown)
            Tag(Fmt.bytes(row.bytesOut), c.violet, icon = Lucide.ArrowUp)
            if (history) row.startedAt?.let { Tag(Fmt.dateTime(it), c.textDim) }
        }
    }
}
