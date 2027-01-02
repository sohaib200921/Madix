package com.madixnexus.desktop.ui.screens.network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.arr
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.map.Spot
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.str
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.data.ProfileCount
import com.madixnexus.desktop.data.RouterFile
import com.madixnexus.desktop.data.RouterIface
import com.madixnexus.desktop.data.RouterLog
import com.madixnexus.desktop.data.RouterQueue
import com.madixnexus.desktop.data.RouterTask
import com.madixnexus.desktop.data.TabFiles
import com.madixnexus.desktop.data.TabHotspot
import com.madixnexus.desktop.data.TabImport
import com.madixnexus.desktop.data.TabInterfaces
import com.madixnexus.desktop.data.TabLogs
import com.madixnexus.desktop.data.TabNeighbors
import com.madixnexus.desktop.data.TabQueues
import com.madixnexus.desktop.data.TabSetup
import com.madixnexus.desktop.data.TabTasks
import com.madixnexus.desktop.data.TabTools
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.DateField
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.FieldPair
import com.madixnexus.desktop.ui.components.Figures
import com.madixnexus.desktop.ui.components.FilterChips
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.InfoRow
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.StatTile
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.cells
import com.madixnexus.desktop.ui.components.chip
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberCopy
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.components.well
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.JobR
import com.madixnexus.desktop.ui.nav.RouterTabR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.serialization.json.JsonObject

// ---------------------------------------------------------------------
// المنافذ
// ---------------------------------------------------------------------

@Composable
internal fun InterfacesTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("rtab:$id:interfaces") { app.repo.routerTab(TabInterfaces.serializer(), id, "interfaces") }
    val load by state
    var toggle by remember { mutableStateOf<RouterIface?>(null) }
    var locked by remember { mutableStateOf<RouterIface?>(null) }
    Every(20_000) { loader.tick() }

    Screen(sectionTitle("interfaces"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 100.dp) { d ->
            val list = d.interfaces.distinctBy { it.id }
            item(key = "figures") {
                Figures(
                    Triple("${Fmt.int(list.count { it.running })}/${Fmt.int(list.size)}", "يعمل", c.success),
                    Triple(Fmt.int(list.count { it.disabled }), "معطّل", if (list.any { it.disabled }) c.danger else c.textFaint),
                    Triple(list.firstOrNull { it.wan }?.name ?: "—", "الإنترنت", c.accent),
                )
            }
            if (list.isEmpty()) item(key = "empty") { EmptyState(Lucide.EthernetPort, "لا توجد منافذ") }
            list.forEach { i ->
                item(key = "i${i.id}") {
                    IfaceRow(i, d.canToggle, onToggle = { toggle = i }, onLocked = { locked = i })
                }
            }
        }
    }
    toggle?.let { i ->
        val disable = !i.disabled
        Confirm(if (disable) "تعطيل المنفذ ${Fmt.ltr(i.name)}؟" else "تشغيل المنفذ ${Fmt.ltr(i.name)}؟", confirm = if (disable) "تعطيل" else "تشغيل", danger = disable, icon = Lucide.Power, onDismiss = { toggle = null }) {
            toggle = null
            run.run("toggle", onDone = {
                loader.patch { d -> d.copy(interfaces = d.interfaces.map { if (it.id == i.id) it.copy(disabled = disable, running = if (disable) false else it.running) else it }) }
                loader.refresh(silent = true)
            }) { app.repo.routerAction(id, "iface_toggle", mapOf("ref" to i.id, "disable" to disable, "tab" to "interfaces")) }
        }
    }
    locked?.let { i ->
        Sheet(Fmt.ltr(i.name), { locked = null }) {
            Banner(Lucide.Lock, i.locked ?: "", c.warning)
        }
    }
}

@Composable
private fun IfaceRow(i: RouterIface, canToggle: Boolean, onToggle: () -> Unit, onLocked: () -> Unit) {
    val c = Theme.c
    val tint = when {
        i.disabled -> c.textFaint
        i.running -> c.success
        else -> c.warning
    }
    LiveRow(
        i.name, Lucide.EthernetPort, tint, dim = i.disabled,
        subtitle = listOfNotNull(i.type.ifBlank { null }?.let(Fmt::ifaceType), i.mac, i.comment.ifBlank { null }).dots(),
        actions = if (canToggle && !i.dynamic) ({
            when {
                i.disabled -> MiniAction(Lucide.Play, "تشغيل", c.success, onClick = onToggle)
                i.locked != null -> MiniAction(Lucide.Lock, "محمي", c.warning, onClick = onLocked)
                else -> MiniAction(Lucide.Power, "تعطيل", c.danger, onClick = onToggle)
            }
        }) else null,
        tags = {
            if (i.wan) Tag("الإنترنت", c.accent, icon = Lucide.Globe)
            when {
                i.disabled -> Tag("معطّل", c.danger)
                i.running -> Tag("يعمل", c.success)
                else -> Tag("لا يوجد اتصال", c.warning)
            }
            if (i.dynamic) Tag("تلقائية", c.textDim)
            if (i.locked != null && !i.disabled) Tag("محمي", c.warning, icon = Lucide.Lock)
            Tag(Fmt.bytes(i.rx), c.accent, icon = Lucide.ArrowDown)
            Tag(Fmt.bytes(i.tx), c.violet, icon = Lucide.ArrowUp)
            if (i.linkDowns > 0) Tag("انقطاع ${Fmt.int(i.linkDowns)}", c.warning, icon = Lucide.Unplug)
            i.linkUp?.takeIf { it.isNotBlank() }?.let { Tag(Fmt.device(it), c.textDim, icon = Lucide.Clock) }
        },
    )
}

// ---------------------------------------------------------------------
// السرعات (Queues)
// ---------------------------------------------------------------------

@Composable
internal fun QueuesTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val (state, loader) = rememberLoader("rtab:$id:queues") { app.repo.routerTab(TabQueues.serializer(), id, "queues") }
    val load by state
    var q by remember { mutableStateOf("") }
    Every(10_000) { loader.tick() }

    Screen(sectionTitle("queues"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 100.dp) { d ->
            val list = d.queues.distinctBy { it.name }
            item(key = "figures") {
                Figures(
                    Triple(Fmt.int(list.size), "قائمة", c.primary),
                    Triple(Fmt.bps(list.sumOf { it.rateDown }), "تنزيل الآن", c.accent),
                    Triple(Fmt.bps(list.sumOf { it.rateUp }), "رفع الآن", c.violet),
                )
            }
            item(key = "search") { SearchBox(q, { q = it }) }
            val rows = list.filter { matches(q, it.name, it.target) }
            if (rows.isEmpty()) item(key = "empty") { EmptyState(Lucide.Gauge, if (q.isBlank()) "لا توجد قوائم سرعة" else "لا توجد نتائج") }
            cells(rows, key = { "q${it.name}" }) { r -> QueueRow(r) }
        }
    }
}

@Composable
private fun QueueRow(r: RouterQueue) {
    val c = Theme.c
    val busy = r.rateDown + r.rateUp > 0
    LiveRow(
        r.name, Lucide.Gauge, if (busy) c.accent else c.textDim, dim = r.disabled,
        subtitle = r.target.ifBlank { null },
        tags = {
            r.maxLimit?.takeIf { it.isNotBlank() }?.let { Tag(Fmt.limits(it), c.info, icon = Lucide.Gauge) }
            Tag(Fmt.bps(r.rateDown), c.accent, icon = Lucide.ArrowDown)
            Tag(Fmt.bps(r.rateUp), c.violet, icon = Lucide.ArrowUp)
            Tag("${Fmt.bytes(r.bytesDown)} · ${Fmt.bytes(r.bytesUp)}", c.textDim, icon = Lucide.ArrowUpDown)
            if (r.dynamic) Tag("تلقائية", c.textDim)
            if (r.disabled) Tag("معطّل", c.danger)
        },
    )
}

// ---------------------------------------------------------------------
// الأجهزة المجاورة
// ---------------------------------------------------------------------

@Composable
internal fun NeighborsTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val (state, loader) = rememberLoader("rtab:$id:neighbors") { app.repo.routerTab(TabNeighbors.serializer(), id, "neighbors") }
    val load by state

    Screen(sectionTitle("neighbors"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 100.dp) { d ->
            if (d.neighbors.isEmpty()) item(key = "empty") { EmptyState(Lucide.RadioTower, "لا توجد أجهزة مجاورة") }
            d.neighbors.forEachIndexed { i, n ->
                item(key = "n$i") {
                    LiveRow(
                        n.identity ?: n.mac ?: n.address ?: "—", Lucide.RadioTower, c.info, mono = n.identity == null,
                        subtitle = listOfNotNull(n.address, n.mac.takeIf { n.identity != null }).dots(),
                        tags = {
                            if (n.`interface`.isNotBlank()) Tag(n.`interface`, c.accent, icon = Lucide.EthernetPort)
                            listOfNotNull(n.platform, n.board).dots().ifBlank { null }?.let { Tag(it, c.violet, icon = Lucide.Router) }
                            n.version?.let { Tag(Fmt.version(it), c.textDim) }
                            n.uptime?.let { Tag(it, c.success, icon = Lucide.Clock) }
                        },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// السجل
// ---------------------------------------------------------------------

@Composable
internal fun LogsTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val (state, loader) = rememberLoader("rtab:$id:logs") { app.repo.routerTab(TabLogs.serializer(), id, "logs") }
    val load by state
    var level by remember { mutableStateOf("all") }
    var q by remember { mutableStateOf("") }

    Screen(sectionTitle("logs"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 60.dp) { d ->
            item(key = "filter") {
                FilterChips(
                    listOf("all" to "الكل", "error" to "الأخطاء", "warning" to "التحذيرات"), level, { level = it },
                    counts = mapOf("all" to d.logs.size, "error" to d.logs.count { it.level == "error" }, "warning" to d.logs.count { it.level == "warning" }),
                )
            }
            item(key = "search") { SearchBox(q, { q = it }) }
            val rows = d.logs.filter { (level == "all" || it.level == level) && matches(q, it.message, it.topics) }
            if (rows.isEmpty()) item(key = "empty") { EmptyState(Lucide.List, "لا توجد سجلات") }
            rows.forEachIndexed { i, l -> item(key = "l$i") { LogRow(l) } }
        }
    }
}

@Composable
private fun LogRow(l: RouterLog) {
    val c = Theme.c
    val color = when (l.level) {
        "error" -> c.danger
        "warning" -> c.warning
        else -> c.info
    }
    Row(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(18.dp), shade = false).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        StatusDot(color, modifier = Modifier.padding(top = 7.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(l.time, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.textFaint)
                Spacer(Modifier.width(8.dp))
                if (l.topics.isNotBlank()) Text(l.topics, style = Theme.t.caption, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(2.dp))
            Text(l.message, style = Theme.t.body.copy(textDirection = TextDirection.Content), color = c.text)
        }
    }
}

// ---------------------------------------------------------------------
// الأدوات: Ping والخدمات
// ---------------------------------------------------------------------

@Composable
internal fun ToolsTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val (state, loader) = rememberLoader("rtab:$id:tools") { app.repo.routerTab(TabTools.serializer(), id, "tools") }
    val load by state

    Screen(sectionTitle("tools"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        item(key = "ping") {
            Panel(Lucide.Activity, "اختبار الاتصال من جهاز MikroTik") { PingContent(id) }
        }
        item(key = "services-title") { SectionTitle("خدمات جهاز MikroTik") }
        loaded(load, { loader.refresh() }, skeleton = 2, skeletonHeight = 70.dp) { d ->
            if (d.services.isEmpty()) item(key = "empty") { EmptyState(Lucide.ServerCog, "لا توجد خدمات") }
            d.services.forEachIndexed { i, s ->
                item(key = "s$i") {
                    LiveRow(
                        s.name, Lucide.ServerCog, if (s.disabled) c.textFaint else c.success, dim = s.disabled,
                        subtitle = s.address?.takeIf { it.isNotBlank() },
                        tags = {
                            Tag(if (s.disabled) "معطلة" else "مفعّلة", if (s.disabled) c.danger else c.success)
                            if (s.port.isNotBlank()) Tag(s.port, c.info, icon = Lucide.Hash)
                        },
                    )
                }
            }
        }
    }
}

/** Ping من جهاز MikroTik: العنوان وعدد المرات ثم النتائج سطراً سطراً */
@Composable
internal fun PingContent(routerId: Long) {
    val app = LocalApp.current
    val run = rememberRunner()
    val c = Theme.c
    var address by remember { mutableStateOf("8.8.8.8") }
    var count by remember { mutableIntStateOf(4) }
    var rows by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    fun send() {
        run.fetch("ping", block = { app.repo.routerPing(routerId, address.trim(), count) }) { j ->
            rows = j.arr("rows")?.filterIsInstance<JsonObject>().orEmpty()
        }
    }
    Field(address, { v -> address = v.filterNot { it.isWhitespace() }.take(120) }, "المضيف", icon = Lucide.Globe, keyboard = KeyboardType.Uri, ltr = true, imeAction = ImeAction.Done, onDone = { send() })
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(4, 6, 10).forEach { n ->
            val on = n == count
            Box(
                Modifier.chip(on).pressable { count = n }.padding(horizontal = 14.dp, vertical = 9.dp),
            ) { Text("${Fmt.int(n)} مرات", style = Theme.t.label, color = if (on) c.skin.ink else c.textDim) }
        }
    }
    Spacer(Modifier.height(12.dp))
    Button("تنفيذ", { send() }, Modifier.fillMaxWidth(), icon = Lucide.Send, loading = run.isBusy("ping"), enabled = address.isNotBlank() && run.busy == null)
    val seqs = rows.filter { it.str("seq") != null }
    if (seqs.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().well(RoundedCornerShape(16.dp)).padding(horizontal = 13.dp, vertical = 4.dp)) {
            seqs.forEachIndexed { i, r ->
                val timeout = r.str("time") == null
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(Fmt.id(r.str("seq") ?: (i + 1)), style = Theme.t.mono, color = c.textFaint, modifier = Modifier.width(40.dp))
                    Text(r.str("host") ?: address, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.textDim, modifier = Modifier.weight(1f))
                    Text(Fmt.iso(if (timeout) (r.str("status") ?: "timeout") else (r.str("time") ?: "—")), style = Theme.t.mono, color = if (timeout) c.danger else c.success)
                }
                if (i < seqs.size - 1) Hairline()
            }
        }
        val ok = seqs.count { it.str("time") != null }
        Spacer(Modifier.height(10.dp))
        Chips {
            Tag("نجح ${Fmt.int(ok)} من ${Fmt.int(seqs.size)}", if (ok == seqs.size) c.success else if (ok == 0) c.danger else c.warning)
            rows.lastOrNull()?.str("avg-rtt")?.let { Tag("متوسط $it", c.accent) }
        }
    }
}

// ---------------------------------------------------------------------
// الملفات والنسخ الاحتياطية
// ---------------------------------------------------------------------

@Composable
internal fun FilesTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("rtab:$id:files") { app.repo.routerTab(TabFiles.serializer(), id, "files") }
    val load by state
    var remove by remember { mutableStateOf<RouterFile?>(null) }

    Screen(sectionTitle("files"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        item(key = "backup") {
            FieldPair(
                { m ->
                    Button(
                        "نسخة كاملة (.backup)", { run.run("backup", onDone = { loader.refresh(silent = true) }) { app.repo.routerBackup(id, "backup") } },
                        m.fillMaxWidth(), icon = Lucide.Archive, loading = run.isBusy("backup"), enabled = run.busy == null,
                    )
                },
                { m ->
                    Button(
                        "تصدير (.rsc)", { run.run("export", onDone = { loader.refresh(silent = true) }) { app.repo.routerBackup(id, "export") } },
                        m.fillMaxWidth(), icon = Lucide.FileCode2, tone = Tone.Neutral, loading = run.isBusy("export"), enabled = run.busy == null,
                    )
                },
            )
        }
        loaded(load, { loader.refresh() }, skeletonHeight = 80.dp) { d ->
            val list = d.files.distinctBy { it.id }
            if (list.isEmpty()) item(key = "empty") { EmptyState(Lucide.Folder, "لا توجد ملفات") }
            list.forEach { f ->
                item(key = "f${f.id}") {
                    val backup = f.name.endsWith(".backup") || f.name.endsWith(".rsc")
                    LiveRow(
                        f.name, if (backup) Lucide.Archive else Lucide.FileText, if (backup) c.violet else c.info,
                        subtitle = f.created?.let { Fmt.device(it) },
                        actions = if (f.removable) ({ MiniAction(Lucide.Trash2, "حذف", c.danger) { remove = f } }) else null,
                        tags = {
                            if (f.type.isNotBlank()) Tag(Fmt.fileType(f.type), c.textDim)
                            (f.sizeText ?: f.size?.let { Fmt.bytes(it) })?.let { Tag(it, c.accent, icon = Lucide.HardDrive) }
                        },
                    )
                }
            }
        }
    }
    remove?.let { f ->
        Confirm("حذف الملف ${Fmt.ltr(f.name)} من جهاز MikroTik؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { remove = null }) {
            remove = null
            run.run("remove", onDone = { loader.patch { d -> d.copy(files = d.files.filterNot { it.id == f.id }) } }) {
                app.repo.routerAction(id, "file_remove", mapOf("ref" to f.id, "tab" to "files"))
            }
        }
    }
}

// ---------------------------------------------------------------------
// الاستيراد: مستخدمو الهوتسبوت إلى كروت، وحسابات PPPoE إلى مشتركين
// ---------------------------------------------------------------------

@Composable
internal fun ImportTab(id: Long, name: String?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("rtab:$id:import") { app.repo.routerTab(TabImport.serializer(), id, "import") }
    val load by state
    var seg by remember { mutableIntStateOf(0) }
    val cards = remember { mutableStateMapOf<String, Long>() }
    val plans = remember { mutableStateMapOf<String, Long>() }
    var retagCards by remember { mutableStateOf(true) }
    var retagPpp by remember { mutableStateOf(true) }
    var expires by remember { mutableStateOf("") }

    val d = load.data
    val kinds = buildList { if (d?.canCards == true) add("hotspot"); if (d?.canPpp == true) add("ppp") }
    val kind = kinds.getOrNull(seg) ?: kinds.firstOrNull() ?: "hotspot"
    val map = if (kind == "ppp") plans else cards

    fun start() {
        val body = buildMap<String, Any?> {
            put("kind", kind)
            put("map", map.filterValues { it > 0 })
            put("retag", if (kind == "ppp") retagPpp else retagCards)
            if (kind == "ppp") put("expires_at", expires)
        }
        run.run("import", onDone = { r -> r.jobId?.let { nav.navigate(JobR(it)) } ?: loader.refresh(silent = true) }) { app.repo.routerImport(id, body) }
    }

    Screen(
        sectionTitle("import"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (d != null && kinds.isNotEmpty() && (if (kind == "ppp") d.ppp else d.hotspot).isNotEmpty()) ({
            ActionBar {
                Button("بدء الاستيراد", { start() }, Modifier.weight(1f), icon = Lucide.Download, loading = run.isBusy("import"), enabled = map.values.any { it > 0 } && run.busy == null)
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 90.dp) { t ->
            if (kinds.size > 1) item(key = "seg") {
                Segmented(listOf("مستخدمو الهوتسبوت ← كروت", "حسابات PPPoE ← مشتركون"), seg, { seg = it })
            }
            if (kinds.isEmpty()) {
                item(key = "none") { EmptyState(Lucide.Download, "لا توجد عناصر للاستيراد") }
                return@loaded
            }
            val profiles = if (kind == "ppp") t.ppp else t.hotspot
            val targets = if (kind == "ppp") t.plans else t.categories
            run.err("map")?.let { e -> item(key = "err") { Banner(Lucide.CircleAlert, e, c.danger) } }
            when {
                profiles.isEmpty() -> item(key = "empty") {
                    EmptyState(Lucide.Users, if (kind == "ppp") "لا توجد حسابات PPPoE غير مُدارة." else "لا يوجد مستخدمو هوتسبوت محليون غير مُدارين.")
                }
                targets.isEmpty() -> item(key = "no-targets") {
                    EmptyState(Lucide.Layers, if (kind == "ppp") "لا توجد باقات اشتراك." else "لا توجد باقات.")
                }
                else -> {
                    profiles.distinctBy { it.profile }.forEach { p ->
                        item(key = "$kind:${p.profile}") { ImportProfileRow(p, kind, targets, map[p.profile]) { v -> if (v == null) map.remove(p.profile) else map[p.profile] = v } }
                    }
                    item(key = "options") {
                        Glass(Modifier.fillMaxWidth()) {
                            if (kind == "ppp") {
                                DateField(expires, { expires = it }, "تاريخ انتهاء الاشتراكات المستوردة", clearable = true, error = run.err("expires_at"))
                                Spacer(Modifier.height(12.dp))
                                ToggleRow("نقل الحسابات إلى إدارة النظام", retagPpp, { retagPpp = it }, icon = Lucide.ArrowRightLeft)
                            } else {
                                ToggleRow(
                                    "نقل المستخدمين إلى إدارة النظام", retagCards, { retagCards = it }, icon = Lucide.ArrowRightLeft,
                                    subtitle = "تعديل التعليق وملف السرعة على جهاز MikroTik",
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportProfileRow(p: ProfileCount, kind: String, targets: List<IdName>, selected: Long?, onSelect: (Long?) -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(if (kind == "ppp") Lucide.Cable else Lucide.Wifi, if (kind == "ppp") c.violet else c.accent, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(Fmt.iso(p.profile), style = Theme.t.bodyStrong.copy(fontFamily = Theme.t.mono.fontFamily), color = c.text)
                Text(if (kind == "ppp") "${Fmt.int(p.count)} حساب" else "${Fmt.int(p.count)} مستخدم", style = Theme.t.caption, color = c.textDim)
            }
        }
        Spacer(Modifier.height(10.dp))
        Picker(
            "الباقة في النظام", targets, targets.firstOrNull { it.id == selected }, IdName::name, { onSelect(it.id) },
            icon = Lucide.Layers, allowNone = "عدم الاستيراد", onNone = { onSelect(null) },
        )
    }
}

// ---------------------------------------------------------------------
// التجهيز: سكربت الجهاز، مفتاح الربط، وملفات ربط الهوتسبوت
// ---------------------------------------------------------------------

@Composable
internal fun SetupTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val copy = rememberCopy()
    val context = LocalContext.current
    val (state, loader) = rememberLoader("rtab:$id:setup") { app.repo.routerTab(TabSetup.serializer(), id, "setup") }
    val load by state
    var regenerate by remember { mutableStateOf(false) }

    Screen(sectionTitle("setup"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 140.dp) { d ->
            item(key = "script") {
                Panel(Lucide.SquareTerminal, "سكربت تجهيز جهاز MikroTik") {
                    CodeBox(d.script, maxHeight = 300)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button("نسخ", { copy(d.script) }, Modifier.weight(1f), icon = Lucide.Copy, height = 46.dp)
                        Button(
                            "مشاركة الملف", { Share.file(context, "madix-setup-$id.rsc", d.script.toByteArray(), "text/plain") },
                            Modifier.weight(1f), icon = Lucide.FileDown, tone = Tone.Neutral, height = 46.dp,
                        )
                    }
                }
            }
            item(key = "key") {
                Panel(Lucide.KeyRound, "مفتاح ربط جهاز MikroTik") {
                    Row(
                        Modifier.fillMaxWidth().well(RoundedCornerShape(16.dp)).padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(d.key, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.text, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(10.dp))
                        MiniAction(Lucide.Copy, "نسخ", c.primary) { copy(d.key) }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button("تجديد المفتاح", { regenerate = true }, Modifier.fillMaxWidth(), icon = Lucide.RefreshCw, tone = Tone.Neutral, loading = run.isBusy("key"), enabled = run.busy == null)
                }
            }
            item(key = "hotspot") {
                Panel(Lucide.Wifi, "ملفات ربط الهوتسبوت") {
                    InfoRow("رابط النظام", d.panel.ifBlank { "—" }, mono = true, onClick = if (d.panel.isNotBlank()) ({ copy(d.panel) }) else null)
                    InfoRow("مجلد الصفحات", d.dir.ifBlank { "—" }, mono = true)
                    Spacer(Modifier.height(12.dp))
                    if (d.canDeploy) {
                        Button(
                            "نشر الملفات على جهاز MikroTik",
                            { run.run("deploy", onDone = { loader.refresh(silent = true) }) { app.repo.routerAction(id, "deploy_sdk", mapOf("tab" to "setup")) } },
                            Modifier.fillMaxWidth(), icon = Lucide.CloudUpload, loading = run.isBusy("deploy"), enabled = run.busy == null,
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            "تنزيل الملفات",
                            {
                                run.fetch("download", block = { app.repo.hotspotFiles(id) }) { f -> Share.file(context, f.name, f.bytes, f.mime) }
                            },
                            Modifier.fillMaxWidth(), icon = Lucide.Download, tone = Tone.Neutral, loading = run.isBusy("download"), enabled = run.busy == null,
                        )
                    }
                }
            }
        }
    }
    if (regenerate) {
        Confirm("تجديد المفتاح", message = "تجديد المفتاح يوقف ربط صفحة الهوتسبوت الحالية حتى تُنشر الملفات مجدداً. متابعة؟", confirm = "تجديد", danger = true, icon = Lucide.KeyRound, onDismiss = { regenerate = false }) {
            regenerate = false
            run.run("key", onDone = { loader.refresh(silent = true) }) { app.repo.routerKey(id) }
        }
    }
}

// ---------------------------------------------------------------------
// المهام المعلّقة على الجهاز
// ---------------------------------------------------------------------

@Composable
internal fun TasksTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("rtab:$id:tasks") { app.repo.routerTab(TabTasks.serializer(), id, "tasks") }
    val load by state
    var clear by remember { mutableStateOf(false) }

    Screen(sectionTitle("tasks"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 90.dp) { d ->
            val open = d.tasks.count { it.status == "pending" || it.status == "failed" }
            if (open > 0) item(key = "actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        "إعادة المحاولة الآن", { run.run("retry", onDone = { loader.refresh(silent = true) }) { app.repo.routerTasks(id, "retry") } },
                        Modifier.weight(1f), icon = Lucide.RotateCw, loading = run.isBusy("retry"), enabled = run.busy == null, height = 48.dp,
                    )
                    Button("حذف المعلّقة", { clear = true }, Modifier.weight(1f), icon = Lucide.Trash2, tone = Tone.Danger, enabled = run.busy == null, height = 48.dp)
                }
            }
            if (d.tasks.isEmpty()) item(key = "empty") { EmptyState(Lucide.ListChecks, "لا توجد مهام.") }
            cells(d.tasks.distinctBy { it.id }, key = { "t${it.id}" }) { t -> TaskRow(t) }
        }
    }
    if (clear) {
        Confirm("حذف كل المهام المعلّقة والفاشلة لهذا الجهاز؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { clear = false }) {
            clear = false
            run.run("clear", onDone = { loader.refresh(silent = true) }) { app.repo.routerTasks(id, "clear") }
        }
    }
}

@Composable
private fun TaskRow(t: RouterTask) {
    val c = Theme.c
    val (label, color) = when (t.status) {
        "pending" -> "معلّقة" to c.warning
        "done" -> "منفّذة" to c.success
        "failed" -> "فشلت" to c.danger
        else -> t.status to c.textDim
    }
    LiveRow(
        t.action, Lucide.ListChecks, color, mono = false,
        subtitle = t.target,
        tags = {
            Tag(label, color)
            if (t.attempts > 0) Tag("المحاولات ${Fmt.int(t.attempts)}", c.textDim, icon = Lucide.RotateCw)
            if (t.createdAt.isNotBlank()) Tag(Fmt.ago(t.createdAt), c.textDim, icon = Lucide.Clock)
        },
    )
    t.error?.takeIf { it.isNotBlank() }?.let {
        Text(it, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp))
    }
}

// ---------------------------------------------------------------------
// Hot Spot: الخوادم، صفحة الدخول المنشورة، ومكتبة الربط وملفات المجلد
// ---------------------------------------------------------------------

private val PageModes = mapOf("ready" to "صفحة جاهزة", "custom" to "صفحتي")
private val FileRoles = mapOf(
    "login" to "صفحة الدخول", "alogin" to "بعد الدخول", "status" to "الحالة", "logout" to "الخروج", "error" to "الخطأ",
    "redirect" to "صفحة MikroTik", "rlogin" to "صفحة MikroTik", "radvert" to "صفحة MikroTik", "flogout" to "صفحة MikroTik",
    "page" to "صفحة", "style" to "أنماط", "script" to "سكربت", "image" to "صورة", "font" to "خط", "text" to "نص", "media" to "وسائط",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HotspotTab(id: Long, name: String?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("rtab:$id:hotspot") { app.repo.routerTab(TabHotspot.serializer(), id, "hotspot") }
    val load by state
    var ask by remember { mutableStateOf<String?>(null) }
    val label = name?.let { Fmt.iso(it) } ?: "الجهاز"

    Screen(sectionTitle("hotspot"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 120.dp) { d ->
            val bytes = d.files.sumOf { it.size }
            item(key = "stats") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            Lucide.Wifi, "خوادم الهوتسبوت", Fmt.int(d.servers.size), c.primary, Modifier.weight(1f),
                            foot = d.servers.mapNotNull { it.`interface` }.take(3).joinToString("، ").ifBlank { "—" },
                        )
                        StatTile(Lucide.Activity, "متصلو الهوتسبوت", Fmt.int(d.activeUsers), c.success, Modifier.weight(1f), foot = "المتصلون") {
                            nav.navigate(RouterTabR(id, "active", name))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(Lucide.Folder, "مجلد الصفحة", d.dir?.ifBlank { null } ?: "—", c.info, Modifier.weight(1f), foot = "الملفات: ${Fmt.int(d.files.size)} · ${Fmt.bytes(bytes)}")
                        StatTile(
                            Lucide.LayoutTemplate, "صفحة الدخول", d.page?.let { PageModes[it.mode] } ?: "صفحة الجهاز", c.violet, Modifier.weight(1f),
                            foot = d.page?.at?.let { Fmt.ago(it) } ?: "—",
                        )
                    }
                }
            }
            item(key = "page") {
                Panel(Lucide.LayoutTemplate, "صفحة الدخول") {
                    InfoRow("الصفحة", d.page?.let { PageModes[it.mode] } ?: "صفحة الجهاز")
                    InfoRow("المجلد", d.page?.dir ?: d.dir?.ifBlank { null } ?: "—", mono = true)
                    val last = d.last
                    if (last != null) {
                        val (txt, col) = when (last.status) {
                            "deployed" -> "منشورة" to c.success
                            "failed" -> "فشل النشر" to c.danger
                            "restored" -> "مسترجعة" to c.textDim
                            "restore_failed" -> "فشل الاسترجاع" to c.danger
                            else -> last.status to c.textDim
                        }
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("آخر عملية", style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
                            Tag(txt, col)
                            Spacer(Modifier.width(6.dp))
                            Text(Fmt.ago(last.at), style = Theme.t.caption, color = c.textDim)
                        }
                        if (last.status == "failed" || last.status == "restore_failed" || last.message.startsWith("تعذّر")) {
                            Text(last.message, style = Theme.t.caption, color = c.danger)
                        }
                    } else InfoRow("آخر عملية", "—")
                    Spacer(Modifier.height(8.dp))
                    Text("مكتبة الربط", style = Theme.t.label, color = c.textDim)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Tag(d.sdk.name.ifBlank { "SDK" }, if (d.sdk.present) c.success else c.danger, icon = if (d.sdk.present) Lucide.CircleCheck else Lucide.CircleX)
                        Tag("sn-config.js", if (d.sdk.config) c.success else c.danger, icon = if (d.sdk.config) Lucide.CircleCheck else Lucide.CircleX)
                    }
                    if (d.canManage) {
                        Spacer(Modifier.height(14.dp))
                        if (d.hasCustom) {
                            Button("نشر صفحتي", { ask = "custom" }, Modifier.fillMaxWidth(), icon = Lucide.CloudUpload, enabled = run.busy == null, loading = run.isBusy("custom"))
                            Spacer(Modifier.height(10.dp))
                        }
                        Button(
                            "نشر الصفحة الجاهزة", { ask = "ready" }, Modifier.fillMaxWidth(), icon = Lucide.LayoutTemplate,
                            tone = if (d.hasCustom) Tone.Neutral else Tone.Brand, enabled = run.busy == null, loading = run.isBusy("ready"),
                        )
                        if (d.page != null) {
                            Spacer(Modifier.height(10.dp))
                            Button("استرجاع", { ask = "restore" }, Modifier.fillMaxWidth(), icon = Lucide.Undo2, tone = Tone.Neutral, enabled = run.busy == null, loading = run.isBusy("restore"))
                        }
                        if (!d.sdk.present || !d.sdk.config) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                "نشر مكتبة الربط", { run.run("sdk", onDone = { loader.refresh(silent = true) }) { app.repo.routerAction(id, "deploy_sdk", mapOf("tab" to "hotspot")) } },
                                Modifier.fillMaxWidth(), icon = Lucide.Link2, tone = Tone.Neutral, enabled = run.busy == null, loading = run.isBusy("sdk"),
                            )
                        }
                    }
                }
            }
            if (d.files.isNotEmpty()) {
                item(key = "files-title") { SectionTitle("ملفات المجلد") }
                d.files.distinctBy { it.name }.forEach { f ->
                    item(key = "f${f.name}") {
                        LiveRow(
                            f.name, Lucide.FileCode2, c.info, subtitle = f.created?.let { Fmt.device(it) },
                            tags = {
                                FileRoles[f.role]?.let { Tag(it, c.violet) }
                                Tag(Fmt.bytes(f.size), c.textDim, icon = Lucide.HardDrive)
                            },
                        )
                    }
                }
            }
            item(key = "servers-title") { SectionTitle("خوادم الهوتسبوت") }
            if (d.servers.isEmpty()) item(key = "servers-empty") { EmptyState(Lucide.WifiOff, "لا يوجد خادم هوتسبوت") }
            d.servers.forEachIndexed { i, s ->
                item(key = "s$i") {
                    LiveRow(
                        s.name, Lucide.Server, if (s.disabled) c.textFaint else c.primary, dim = s.disabled,
                        subtitle = listOfNotNull(s.`interface`, s.pool).dots(),
                        tags = {
                            if (s.disabled) Tag("معطّل", c.danger)
                            if (s.profile.isNotBlank()) Tag(s.profile, c.info, icon = Lucide.SlidersHorizontal)
                            s.dir?.takeIf { it.isNotBlank() }?.let { Tag(it, c.violet, icon = Lucide.Folder) }
                            s.dns?.takeIf { it.isNotBlank() }?.let { Tag(it, c.textDim, icon = Lucide.Globe) }
                            s.loginBy?.takeIf { it.isNotBlank() }?.let { Tag(it, c.textDim, icon = Lucide.LogIn) }
                        },
                    )
                }
            }
        }
    }

    ask?.let { mode ->
        val title = when (mode) {
            "custom" -> "نشر صفحتي على $label؟"
            "ready" -> "نشر الصفحة الجاهزة على $label؟"
            else -> "إرجاع صفحة الهوتسبوت السابقة على $label؟"
        }
        Confirm(title, confirm = if (mode == "restore") "استرجاع" else "نشر", icon = if (mode == "restore") Lucide.Undo2 else Lucide.CloudUpload, onDismiss = { ask = null }) {
            ask = null
            run.run(mode, onDone = { r -> r.jobId?.let { nav.navigate(JobR(it)) } ?: loader.refresh(silent = true) }) {
                if (mode == "restore") app.repo.hotspotRestore(id) else app.repo.hotspotDeploy(id, mode)
            }
        }
    }
}
