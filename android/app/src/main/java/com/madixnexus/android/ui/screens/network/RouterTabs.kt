package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.DhcpLease
import com.madixnexus.android.data.HsActive
import com.madixnexus.android.data.HsHost
import com.madixnexus.android.data.IpBinding
import com.madixnexus.android.data.LocalUser
import com.madixnexus.android.data.PppActive
import com.madixnexus.android.data.PppProfile
import com.madixnexus.android.data.PppSecret
import com.madixnexus.android.data.TabActive
import com.madixnexus.android.data.TabBindings
import com.madixnexus.android.data.TabHosts
import com.madixnexus.android.data.TabPpp
import com.madixnexus.android.data.TabUsers
import com.madixnexus.android.data.TabWalled
import com.madixnexus.android.data.WalledHost
import com.madixnexus.android.data.WalledIp
import com.madixnexus.android.ui.Every
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.UnitField
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------
// أقسام جهاز MikroTik: بيانات حيّة من الجهاز مباشرة مع إجراءاتها
// ---------------------------------------------------------------------

/** أقسام الجهاز بترتيب الموقع وتسمياته */
val RouterSections: Map<String, Pair<String, ImageVector>> = linkedMapOf(
    "hotspot" to ("Hot Spot" to Lucide.Wifi),
    "active" to ("المتصلون" to Lucide.Activity),
    "hosts" to ("الأجهزة" to Lucide.Smartphone),
    "users" to ("المستخدمون المحليون" to Lucide.Users),
    "ppp" to ("PPP" to Lucide.Cable),
    "bindings" to ("ربط الأجهزة" to Lucide.Link),
    "walled" to ("Walled Garden" to Lucide.Shield),
    "interfaces" to ("المنافذ" to Lucide.EthernetPort),
    "queues" to ("السرعات" to Lucide.Gauge),
    "neighbors" to ("الأجهزة المجاورة" to Lucide.RadioTower),
    "logs" to ("السجل" to Lucide.List),
    "tools" to ("الأدوات" to Lucide.Wrench),
    "files" to ("الملفات والنسخ" to Lucide.Archive),
    "import" to ("الاستيراد" to Lucide.Download),
    "setup" to ("التجهيز" to Lucide.SquareTerminal),
    "tasks" to ("المهام المعلّقة" to Lucide.ListChecks),
)

@Composable
fun RouterTabScreen(id: Long, tab: String, name: String? = null) {
    when (tab) {
        "active" -> ActiveTab(id, name)
        "hosts" -> HostsTab(id, name)
        "users" -> UsersTab(id, name)
        "ppp" -> PppTab(id, name)
        "bindings" -> BindingsTab(id, name)
        "walled" -> WalledTab(id, name)
        "interfaces" -> InterfacesTab(id, name)
        "queues" -> QueuesTab(id, name)
        "neighbors" -> NeighborsTab(id, name)
        "logs" -> LogsTab(id, name)
        "tools" -> ToolsTab(id, name)
        "files" -> FilesTab(id, name)
        "import" -> ImportTab(id, name)
        "setup" -> SetupTab(id, name)
        "tasks" -> TasksTab(id, name)
        else -> HotspotTab(id, name)
    }
}

internal fun sectionTitle(tab: String): String = RouterSections[tab]?.first ?: "جهاز MikroTik"

/** تطابق نص البحث مع أيٍّ من الحقول (دون حساسية لحالة الأحرف) */
internal fun matches(q: String, vararg fields: String?): Boolean {
    val t = q.trim()
    return t.isEmpty() || fields.any { it?.contains(t, ignoreCase = true) == true }
}

/** صف بيانات مدمج: أيقونة ملوّنة، عنوان، سطر فرعي، وسوم، وإجراءات جانبية */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LiveRow(
    title: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    mono: Boolean = true,
    dim: Boolean = false,
    onClick: (() -> Unit)? = null,
    tags: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val c = Theme.c
    Glass(modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(20.dp), padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha = if (dim) 0.07f else 0.14f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = if (dim) c.textFaint else tint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = if (mono) Theme.t.bodyStrong.copy(fontFamily = Theme.t.mono.fontFamily, textDirection = TextDirection.Ltr) else Theme.t.bodyStrong,
                    color = if (dim) c.textDim else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) Text(subtitle, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (actions != null) {
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), content = actions)
            }
        }
        if (tags != null) {
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { tags() }
        }
    }
}

/** زر إجراء صغير مربّع بجانب الصف */
@Composable
internal fun MiniAction(icon: ImageVector, label: String, tint: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = if (enabled) 0.11f else 0.05f))
            .pressable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = if (enabled) tint else Theme.c.textFaint, modifier = Modifier.size(17.dp)) }
}

/** شريط أرقام موجز أعلى القسم */
@Composable
internal fun Figures(vararg items: Triple<String, String, Color>) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (value, label, color) ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(color.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(value, style = Theme.t.number, color = color, maxLines = 1)
                Text(label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1)
            }
        }
    }
}

/** صاحب الحساب في النظام: كرت أو مشترك */
@Composable
internal fun OwnerTag(owner: String?, ownerId: Long?) {
    val c = Theme.c
    val nav = LocalNav.current
    when (owner) {
        "card" -> Tag("كرت", c.violet, Modifier.clip(RoundedCornerShape(8.dp)).pressable(enabled = ownerId != null) { ownerId?.let { nav.navigate(CardR(it)) } }, icon = Lucide.Ticket)
        "subscriber" -> Tag("مشترك", c.info, Modifier.clip(RoundedCornerShape(8.dp)).pressable(enabled = ownerId != null) { ownerId?.let { nav.navigate(SubscriberR(it)) } }, icon = Lucide.User)
    }
}

internal fun ownerRoute(owner: String?, ownerId: Long?): Any? = when {
    ownerId == null -> null
    owner == "card" -> CardR(ownerId)
    owner == "subscriber" -> SubscriberR(ownerId)
    else -> null
}

/** حظر جهاز بعنوان MAC مع سبب اختياري */
@Composable
internal fun BlockSheet(mac: String, label: String, onDismiss: () -> Unit, onDone: () -> Unit) {
    val app = LocalApp.current
    val run = rememberRunner()
    var reason by remember { mutableStateOf("") }
    Sheet("حظر الجهاز", onDismiss) {
        Glass(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
            Text(label, style = Theme.t.bodyStrong, color = Theme.c.text)
            Text(mac, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = Theme.c.textDim)
        }
        Spacer(Modifier.height(12.dp))
        Field(reason, { reason = it.take(190) }, "السبب", icon = Lucide.FileText, error = run.err("reason"))
        Spacer(Modifier.height(14.dp))
        Button("حظر", {
            run.run("block", onDone = { onDone() }) { app.repo.block(mac, reason.trim()) }
        }, Modifier.fillMaxWidth(), icon = Lucide.Ban, tone = Tone.Danger, loading = run.isBusy("block"))
    }
}

// ---------------------------------------------------------------------
// المتصلون الآن: Hot Spot وPPP مع القطع والحظر
// ---------------------------------------------------------------------

@Composable
private fun ActiveTab(id: Long, name: String?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("rtab:$id:active") { app.repo.routerTab(TabActive.serializer(), id, "active") }
    val load by state
    var seg by remember { mutableIntStateOf(0) }
    var q by remember { mutableStateOf("") }
    var cut by remember { mutableStateOf<Pair<String, Pair<String, String>>?>(null) }
    var block by remember { mutableStateOf<Pair<String, String>?>(null) }
    Every(15_000) { loader.refresh(silent = true) }

    Screen(sectionTitle("active"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 110.dp) { d ->
            item(key = "figures") {
                Figures(
                    Triple(Fmt.int(d.hotspot.size), "Hot Spot", c.accent),
                    Triple(Fmt.int(d.ppp.size), "PPP", c.violet),
                    Triple(Fmt.bytes(d.hotspot.sumOf { it.down }), "تنزيل الجلسات", c.success),
                )
            }
            item(key = "seg") { Segmented(listOf("Hot Spot", "PPP"), seg, { seg = it }) }
            item(key = "search") { SearchBox(q, { q = it }) }
            if (seg == 0) {
                val rows = d.hotspot.distinctBy { it.id }.filter { matches(q, it.user, it.mac, it.address, it.device) }
                if (rows.isEmpty()) item(key = "empty") { EmptyState(Lucide.WifiOff, if (q.isBlank()) "لا يوجد متصلون" else "لا توجد نتائج") }
                rows.forEach { a -> item(key = "h${a.id}") { HotspotRow(a, d.canDisconnect, d.canBlock, onOpen = ownerRoute(a.owner, a.ownerId)?.let { r -> { nav.navigate(r) } }, onCut = { cut = "hotspot" to (a.id to a.user) }, onBlock = { block = a.mac to a.user }) } }
            } else {
                val rows = d.ppp.distinctBy { it.id }.filter { matches(q, it.user, it.mac, it.address) }
                if (rows.isEmpty()) item(key = "empty") { EmptyState(Lucide.Cable, if (q.isBlank()) "لا يوجد متصلون" else "لا توجد نتائج") }
                rows.forEach { p -> item(key = "p${p.id}") { PppRow(p, d.canDisconnect, onOpen = ownerRoute(p.owner, p.ownerId)?.let { r -> { nav.navigate(r) } }, onCut = { cut = "ppp" to (p.id to p.user) }) } }
            }
        }
    }

    cut?.let { (type, ref) ->
        Confirm("قطع اتصال ${ref.second}؟", confirm = "قطع", danger = true, icon = Lucide.Unplug, onDismiss = { cut = null }) {
            cut = null
            run.run("cut", onDone = {
                loader.patch { d -> if (type == "ppp") d.copy(ppp = d.ppp.filterNot { it.id == ref.first }) else d.copy(hotspot = d.hotspot.filterNot { it.id == ref.first }) }
            }) { app.repo.routerDisconnect(id, type, ref.first, ref.second) }
        }
    }
    block?.let { (mac, user) ->
        BlockSheet(mac, user, onDismiss = { block = null }) {
            block = null
            loader.refresh(silent = true)
        }
    }
}

@Composable
private fun HotspotRow(a: HsActive, canCut: Boolean, canBlock: Boolean, onOpen: (() -> Unit)?, onCut: () -> Unit, onBlock: () -> Unit) {
    val c = Theme.c
    LiveRow(
        a.user, Lucide.Wifi, c.accent,
        subtitle = listOfNotNull(a.device, a.address.ifBlank { null }, a.mac.ifBlank { null }).joinToString(" · "),
        onClick = onOpen,
        actions = if (canCut || (canBlock && a.mac.isNotBlank())) ({
            if (canBlock && a.mac.isNotBlank()) MiniAction(Lucide.Ban, "حظر", c.warning, onClick = onBlock)
            if (canCut) MiniAction(Lucide.Unplug, "قطع", c.danger, onClick = onCut)
        }) else null,
        tags = {
            OwnerTag(a.owner, a.ownerId)
            Tag(Fmt.duration(a.uptime), c.success, icon = Lucide.Clock)
            a.left?.let { Tag("متبقٍ ${Fmt.duration(it)}", c.warning, icon = Lucide.Hourglass) }
            Tag(Fmt.bytes(a.down), c.accent, icon = Lucide.ArrowDown)
            Tag(Fmt.bytes(a.up), c.violet, icon = Lucide.ArrowUp)
            if (a.loginBy.isNotBlank()) Tag(a.loginBy, c.textDim)
        },
    )
}

@Composable
private fun PppRow(p: PppActive, canCut: Boolean, onOpen: (() -> Unit)?, onCut: () -> Unit) {
    val c = Theme.c
    LiveRow(
        p.user, Lucide.Cable, c.violet,
        subtitle = listOfNotNull(p.address.ifBlank { null }, p.mac.ifBlank { null }).joinToString(" · "),
        onClick = onOpen,
        actions = if (canCut) ({ MiniAction(Lucide.Unplug, "قطع", c.danger, onClick = onCut) }) else null,
        tags = {
            OwnerTag(p.owner, p.ownerId)
            Tag(Fmt.duration(p.uptime), c.success, icon = Lucide.Clock)
            if (p.service.isNotBlank()) Tag(p.service, c.info)
        },
    )
}

// ---------------------------------------------------------------------
// الأجهزة: مضيفو Hot Spot وعناوين DHCP
// ---------------------------------------------------------------------

@Composable
private fun HostsTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val (state, loader) = rememberLoader("rtab:$id:hosts") { app.repo.routerTab(TabHosts.serializer(), id, "hosts") }
    val load by state
    var seg by remember { mutableIntStateOf(0) }
    var q by remember { mutableStateOf("") }
    var block by remember { mutableStateOf<Pair<String, String>?>(null) }
    Every(20_000) { loader.refresh(silent = true) }

    Screen(sectionTitle("hosts"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 100.dp) { d ->
            item(key = "figures") {
                Figures(
                    Triple(Fmt.int(d.hosts.count { it.state == "authorized" }), "مسجّل الدخول", c.success),
                    Triple(Fmt.int(d.hosts.count { it.state == "guest" }), "زائر", c.textDim),
                    Triple(Fmt.int(d.leases.size), "DHCP", c.info),
                )
            }
            item(key = "seg") { Segmented(listOf("Hot Spot (${d.hosts.size})", "DHCP (${d.leases.size})"), seg, { seg = it }) }
            item(key = "search") { SearchBox(q, { q = it }) }
            if (seg == 0) {
                val rows = d.hosts.distinctBy { it.id }.filter { matches(q, it.name, it.mac, it.address) }
                if (rows.isEmpty()) item(key = "empty") { EmptyState(Lucide.Smartphone, if (q.isBlank()) "لا توجد أجهزة" else "لا توجد نتائج") }
                rows.forEach { h -> item(key = "h${h.id}") { HostRow(h, d.canBlock) { block = h.mac to (h.name ?: h.mac) } } }
            } else {
                val rows = d.leases.distinctBy { it.id }.filter { matches(q, it.name, it.mac, it.address) }
                if (rows.isEmpty()) item(key = "empty") { EmptyState(Lucide.Network, if (q.isBlank()) "لا توجد عناوين" else "لا توجد نتائج") }
                rows.forEach { l -> item(key = "l${l.id}") { LeaseRow(l, d.canBlock) { block = l.mac to (l.name ?: l.mac) } } }
            }
        }
    }
    block?.let { (mac, label) ->
        BlockSheet(mac, label, onDismiss = { block = null }) {
            block = null
            loader.refresh(silent = true)
        }
    }
}

@Composable
private fun HostRow(h: HsHost, canBlock: Boolean, onBlock: () -> Unit) {
    val c = Theme.c
    val (label, color) = when (h.state) {
        "bypassed" -> "متجاوز" to c.info
        "authorized" -> "مسجّل الدخول" to c.success
        else -> "زائر" to c.textDim
    }
    LiveRow(
        h.name ?: h.mac, Lucide.Smartphone, color, mono = h.name == null,
        subtitle = listOfNotNull(h.address.ifBlank { null }, h.mac.takeIf { h.name != null }).joinToString(" · "),
        actions = if (canBlock && h.mac.isNotBlank()) ({ MiniAction(Lucide.Ban, "حظر", c.warning, onClick = onBlock) }) else null,
        tags = {
            Tag(label, color)
            Tag(Fmt.duration(h.uptime), c.success, icon = Lucide.Clock)
            if (h.idle > 0) Tag("خامل ${Fmt.duration(h.idle)}", c.textDim, icon = Lucide.Hourglass)
            Tag(Fmt.bytes(h.down), c.accent, icon = Lucide.ArrowDown)
            Tag(Fmt.bytes(h.up), c.violet, icon = Lucide.ArrowUp)
        },
    )
}

@Composable
private fun LeaseRow(l: DhcpLease, canBlock: Boolean, onBlock: () -> Unit) {
    val c = Theme.c
    val bound = l.status == "bound"
    LiveRow(
        l.name ?: l.mac, Lucide.Network, if (bound) c.info else c.textDim, mono = l.name == null, dim = !bound,
        subtitle = listOfNotNull(l.address.ifBlank { null }, l.mac.takeIf { l.name != null }).joinToString(" · "),
        actions = if (canBlock && l.mac.isNotBlank()) ({ MiniAction(Lucide.Ban, "حظر", c.warning, onClick = onBlock) }) else null,
        tags = {
            Tag(if (bound) "مرتبط" else l.status.ifBlank { "—" }, if (bound) c.success else c.warning)
            if (l.server.isNotBlank()) Tag(l.server, c.textDim, icon = Lucide.Server)
            if (!l.dynamic) Tag("ثابت", c.violet, icon = Lucide.Lock)
            if (l.lastSeen > 0) Tag("آخر ظهور ${Fmt.duration(l.lastSeen)}", c.textDim, icon = Lucide.Clock)
        },
    )
}

// ---------------------------------------------------------------------
// المستخدمون المحليون على جهاز MikroTik
// ---------------------------------------------------------------------

@Composable
private fun UsersTab(id: Long, name: String?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val loader = rememberParamLoader("rtab:$id:users", mapOf("q" to "", "show" to "all")) { p -> app.repo.routerTab(TabUsers.serializer(), id, "users", p) }
    val load by loader.state.collectAsState()
    val params by loader.params.collectAsState()
    var q by remember { mutableStateOf(params["q"] as? String ?: "") }
    var add by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<LocalUser?>(null) }
    var remove by remember { mutableStateOf<LocalUser?>(null) }

    LaunchedEffect(q) {
        if (q == params["q"]) return@LaunchedEffect
        delay(450)
        loader.set("q", q.trim())
    }

    fun op(key: String, body: Map<String, Any?>, done: () -> Unit = { loader.refresh(silent = true) }) {
        run.run(key, onDone = { done() }) { app.repo.routerAction(id, key, body + ("tab" to "users")) }
    }

    Screen(
        sectionTitle("users"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { RoundIcon(Lucide.Plus, { add = true }, tint = c.primary) },
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 100.dp) { d ->
            item(key = "figures") {
                Figures(
                    Triple(Fmt.int(d.total), "الكل", c.primary),
                    Triple(Fmt.int(d.managed), "من النظام", c.violet),
                    Triple(Fmt.int(d.total - d.managed), "محلية", c.accent),
                )
            }
            item(key = "search") { SearchBox(q, { q = it }) }
            item(key = "filter") {
                FilterChips(
                    listOf("all" to "الكل", "managed" to "من النظام", "local" to "محلية"),
                    params["show"] as? String ?: "all", { loader.set("show", it) },
                )
            }
            if (d.matched > d.users.size) item(key = "more") {
                Text("${Fmt.int(d.users.size)} من ${Fmt.int(d.matched)}", style = Theme.t.caption, color = c.textDim)
            }
            if (d.users.isEmpty()) item(key = "empty") { EmptyState(Lucide.Users, "لا يوجد مستخدمون") }
            d.users.distinctBy { it.id }.forEach { u ->
                item(key = "u${u.id}") {
                    UserRow(u, onClick = { if (u.managed) ownerRoute(u.owner, u.ownerId)?.let { nav.navigate(it) } else menu = u })
                }
            }
        }
    }

    menu?.let { u ->
        Sheet(u.name, { menu = null }) {
            Button(
                if (u.disabled) "تفعيل" else "إيقاف", { menu = null; op("user_toggle", mapOf("ref" to u.id, "disable" to !u.disabled)) },
                Modifier.fillMaxWidth(), icon = if (u.disabled) Lucide.Play else Lucide.Pause, tone = Tone.Neutral,
            )
            Spacer(Modifier.height(10.dp))
            Button("تصفير العدّادات", { menu = null; op("user_reset", mapOf("ref" to u.id)) }, Modifier.fillMaxWidth(), icon = Lucide.RotateCcw, tone = Tone.Neutral)
            Spacer(Modifier.height(10.dp))
            Button("حذف", { menu = null; remove = u }, Modifier.fillMaxWidth(), icon = Lucide.Trash2, tone = Tone.Danger)
        }
    }
    remove?.let { u ->
        Confirm("حذف المستخدم ${u.name} من جهاز MikroTik؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { remove = null }) {
            remove = null
            op("user_remove", mapOf("ref" to u.id)) { loader.patch { d -> d.copy(users = d.users.filterNot { it.id == u.id }, total = d.total - 1, matched = d.matched - 1) } }
        }
    }
    if (add) AddUserSheet(id, load.data?.profiles.orEmpty(), { add = false }) {
        add = false
        loader.refresh(silent = true)
    }
}

@Composable
private fun UserRow(u: LocalUser, onClick: () -> Unit) {
    val c = Theme.c
    LiveRow(
        u.name, if (u.managed) Lucide.Ticket else Lucide.User, if (u.managed) c.violet else c.accent, dim = u.disabled,
        subtitle = listOfNotNull(u.comment.ifBlank { null }, u.mac).joinToString(" · "),
        onClick = onClick,
        tags = {
            OwnerTag(u.owner, u.ownerId)
            if (u.disabled) Tag("موقوف", c.danger, icon = Lucide.Pause)
            if (u.profile.isNotBlank()) Tag(u.profile, c.info, icon = Lucide.Gauge)
            Tag(if (u.limitUptime > 0) "${Fmt.duration(u.uptime)} / ${Fmt.duration(u.limitUptime)}" else Fmt.duration(u.uptime), c.success, icon = Lucide.Clock)
            Tag(if (u.limitBytes > 0) "${Fmt.bytes(u.bytes)} / ${Fmt.bytes(u.limitBytes)}" else Fmt.bytes(u.bytes), c.accent, icon = Lucide.ArrowUpDown)
        },
    )
}

@Composable
private fun AddUserSheet(id: Long, profiles: List<String>, onDismiss: () -> Unit, onDone: () -> Unit) {
    val app = LocalApp.current
    val run = rememberRunner()
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var profile by remember { mutableStateOf(profiles.firstOrNull { it == "default" } ?: profiles.firstOrNull()) }
    var time by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("h") }
    var gb by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    Sheet("إضافة مستخدم محلي", onDismiss) {
        Field(user, { v -> user = v.filter { it.isLetterOrDigit() || it in "._@-" }.take(64) }, "اسم المستخدم", icon = Lucide.User, ltr = true, error = run.err("name"))
        Spacer(Modifier.height(12.dp))
        Field(pass, { pass = it.take(64) }, "كلمة المرور", icon = Lucide.KeyRound, ltr = true)
        if (profiles.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Picker("ملف السرعة", profiles, profile, { it }, { profile = it }, icon = Lucide.Gauge)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UnitField(
                time, { v -> time = v.filter { it.isDigit() }.take(5) }, "مدة الاستخدام",
                listOf("m" to "دقيقة", "h" to "ساعة", "d" to "يوم", "w" to "أسبوع"), unit, { unit = it }, Modifier.weight(1f), icon = Lucide.Clock,
            )
            Field(gb, { v -> gb = v.filter { it.isDigit() || it == '.' }.take(7) }, "الحجم (GB)", Modifier.weight(0.8f), keyboard = KeyboardType.Decimal, ltr = true)
        }
        Spacer(Modifier.height(12.dp))
        Field(mac, { v -> mac = v.uppercase().filter { it.isLetterOrDigit() || it == ':' || it == '-' }.take(17) }, "عنوان MAC", icon = Lucide.Binary, ltr = true)
        Spacer(Modifier.height(12.dp))
        Field(comment, { comment = it.take(120) }, "تعليق", icon = Lucide.FileText)
        Spacer(Modifier.height(16.dp))
        Button("إضافة", {
            val body = mapOf(
                "tab" to "users", "name" to user.trim(), "password" to pass, "profile" to profile.orEmpty(),
                "limit_uptime" to (time.toIntOrNull()?.takeIf { it > 0 }?.let { "$it$unit" } ?: ""),
                "limit_gb" to (gb.toDoubleOrNull() ?: 0.0), "mac" to mac.trim(), "comment" to comment.trim(),
            )
            run.run("add", onDone = { onDone() }) { app.repo.routerAction(id, "user_add", body) }
        }, Modifier.fillMaxWidth(), icon = Lucide.Plus, loading = run.isBusy("add"), enabled = user.isNotBlank())
    }
}

// ---------------------------------------------------------------------
// PPP: الحسابات والملفات
// ---------------------------------------------------------------------

@Composable
private fun PppTab(id: Long, name: String?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("rtab:$id:ppp") { app.repo.routerTab(TabPpp.serializer(), id, "ppp") }
    val load by state
    var seg by remember { mutableIntStateOf(0) }
    var q by remember { mutableStateOf("") }
    var toggle by remember { mutableStateOf<PppSecret?>(null) }

    Screen(sectionTitle("ppp"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeletonHeight = 100.dp) { d ->
            item(key = "figures") {
                Figures(
                    Triple(Fmt.int(d.secrets.size), "الحسابات", c.violet),
                    Triple(Fmt.int(d.secrets.count { it.managed }), "من النظام", c.info),
                    Triple(Fmt.int(d.secrets.count { it.disabled }), "معطّلة", if (d.secrets.any { it.disabled }) c.danger else c.textFaint),
                )
            }
            item(key = "seg") { Segmented(listOf("الحسابات (${d.secrets.size})", "الملفات (${d.profiles.size})"), seg, { seg = it }) }
            if (seg == 0) {
                item(key = "search") { SearchBox(q, { q = it }) }
                val rows = d.secrets.distinctBy { it.id }.filter { matches(q, it.name, it.profile, it.remoteAddress, it.callerId) }
                if (rows.isEmpty()) item(key = "empty") { EmptyState(Lucide.Cable, if (q.isBlank()) "لا توجد حسابات" else "لا توجد نتائج") }
                rows.forEach { sct ->
                    item(key = "s${sct.id}") {
                        SecretRow(sct, onOpen = ownerRoute(sct.owner, sct.ownerId)?.let { r -> { nav.navigate(r) } }, onToggle = { toggle = sct })
                    }
                }
            } else {
                if (d.profiles.isEmpty()) item(key = "empty") { EmptyState(Lucide.Gauge, "لا توجد ملفات") }
                d.profiles.distinctBy { it.name }.forEach { p -> item(key = "p${p.name}") { ProfileRow(p) } }
            }
        }
    }
    toggle?.let { sct ->
        Confirm(if (sct.disabled) "تفعيل الحساب ${sct.name}؟" else "تعطيل الحساب ${sct.name}؟", confirm = if (sct.disabled) "تفعيل" else "تعطيل", danger = !sct.disabled, icon = Lucide.Power, onDismiss = { toggle = null }) {
            toggle = null
            run.run("toggle", onDone = {
                loader.patch { d -> d.copy(secrets = d.secrets.map { if (it.id == sct.id) it.copy(disabled = !sct.disabled) else it }) }
            }) { app.repo.routerAction(id, "ppp_toggle", mapOf("ref" to sct.id, "disable" to !sct.disabled, "tab" to "ppp")) }
        }
    }
}

@Composable
private fun SecretRow(s: PppSecret, onOpen: (() -> Unit)?, onToggle: () -> Unit) {
    val c = Theme.c
    LiveRow(
        s.name, Lucide.Cable, c.violet, dim = s.disabled,
        subtitle = listOfNotNull(s.remoteAddress, s.callerId).joinToString(" · "),
        onClick = onOpen,
        actions = { MiniAction(Lucide.Power, if (s.disabled) "تفعيل" else "تعطيل", if (s.disabled) c.success else c.danger, onClick = onToggle) },
        tags = {
            OwnerTag(s.owner, s.ownerId)
            if (s.disabled) Tag("معطّل", c.danger)
            if (s.profile.isNotBlank()) Tag(s.profile, c.info, icon = Lucide.Gauge)
            if (s.service.isNotBlank()) Tag(s.service, c.textDim)
            s.lastLogout?.takeIf { it.isNotBlank() }?.let { Tag("آخر خروج $it", c.textDim, icon = Lucide.LogOut) }
        },
    )
}

@Composable
private fun ProfileRow(p: PppProfile) {
    val c = Theme.c
    LiveRow(
        p.name, Lucide.Gauge, c.info,
        subtitle = listOfNotNull(p.local?.let { "المحلي $it" }, p.remote?.let { "البعيد $it" }).joinToString(" · "),
        tags = {
            p.rate?.takeIf { it.isNotBlank() }?.let { Tag(it, c.accent, icon = Lucide.Gauge) }
            p.dns?.takeIf { it.isNotBlank() }?.let { Tag("DNS $it", c.textDim) }
            if (p.onlyOne == "yes") Tag("جلسة واحدة", c.violet)
        },
    )
}

// ---------------------------------------------------------------------
// ربط الأجهزة (IP Binding)
// ---------------------------------------------------------------------

private val BindingTypes = listOf("blocked" to "حظر الجهاز", "bypassed" to "تجاوز صفحة الدخول", "regular" to "عادي")

@Composable
private fun BindingsTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("rtab:$id:bindings") { app.repo.routerTab(TabBindings.serializer(), id, "bindings") }
    val load by state
    var add by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf<IpBinding?>(null) }
    var q by remember { mutableStateOf("") }

    Screen(
        sectionTitle("bindings"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { RoundIcon(Lucide.Plus, { add = true }, tint = c.primary) },
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 90.dp) { d ->
            item(key = "figures") {
                Figures(
                    Triple(Fmt.int(d.bindings.count { it.type == "blocked" }), "محظور", c.danger),
                    Triple(Fmt.int(d.bindings.count { it.type == "bypassed" }), "متجاوز", c.info),
                    Triple(Fmt.int(d.bindings.count { it.type == "regular" }), "عادي", c.textDim),
                )
            }
            if (d.bindings.size > 6) item(key = "search") { SearchBox(q, { q = it }) }
            val rows = d.bindings.distinctBy { it.id }.filter { matches(q, it.mac, it.address, it.comment) }
            if (rows.isEmpty()) item(key = "empty") { EmptyState(Lucide.Link, if (q.isBlank()) "لا يوجد ربط" else "لا توجد نتائج") }
            rows.forEach { b -> item(key = "b${b.id}") { BindingRow(b) { remove = b } } }
        }
    }
    remove?.let { b ->
        Confirm("حذف ربط ${b.mac ?: b.address.orEmpty()}؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { remove = null }) {
            remove = null
            run.run("remove", onDone = { loader.patch { d -> d.copy(bindings = d.bindings.filterNot { it.id == b.id }) } }) {
                app.repo.routerAction(id, "binding_remove", mapOf("ref" to b.id, "tab" to "bindings"))
            }
        }
    }
    if (add) AddBindingSheet(id, { add = false }) {
        add = false
        loader.refresh(silent = true)
    }
}

@Composable
private fun BindingRow(b: IpBinding, onRemove: () -> Unit) {
    val c = Theme.c
    val (label, color) = when (b.type) {
        "blocked" -> "محظور" to c.danger
        "bypassed" -> "متجاوز" to c.info
        else -> "عادي" to c.textDim
    }
    LiveRow(
        b.mac ?: b.address ?: "—", if (b.type == "blocked") Lucide.Ban else Lucide.Link, color, dim = b.disabled,
        subtitle = listOfNotNull(b.address.takeIf { b.mac != null }, b.comment.ifBlank { null }).joinToString(" · "),
        actions = { MiniAction(Lucide.Trash2, "حذف", c.danger, onClick = onRemove) },
        tags = {
            Tag(label, color)
            if (b.server.isNotBlank() && b.server != "all") Tag(b.server, c.textDim, icon = Lucide.Server)
            if (b.disabled) Tag("معطّل", c.textFaint)
        },
    )
}

@Composable
private fun AddBindingSheet(id: Long, onDismiss: () -> Unit, onDone: () -> Unit) {
    val app = LocalApp.current
    val run = rememberRunner()
    var mac by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(BindingTypes.first()) }
    var comment by remember { mutableStateOf("") }
    Sheet("ربط جهاز", onDismiss) {
        Field(mac, { v -> mac = v.uppercase().filter { it.isLetterOrDigit() || it == ':' || it == '-' }.take(17) }, "عنوان MAC", icon = Lucide.Binary, ltr = true)
        Spacer(Modifier.height(12.dp))
        ChoiceRow("نوع الربط", BindingTypes, type, { it.second }, { type = it })
        Spacer(Modifier.height(12.dp))
        Field(comment, { comment = it.take(120) }, "تعليق", icon = Lucide.FileText)
        Spacer(Modifier.height(16.dp))
        Button("حفظ", {
            run.run("add", onDone = { onDone() }) {
                app.repo.routerAction(id, "binding_add", mapOf("mac" to mac.trim(), "type" to type.first, "comment" to comment.trim(), "tab" to "bindings"))
            }
        }, Modifier.fillMaxWidth(), icon = Lucide.Save, loading = run.isBusy("add"), enabled = mac.length >= 12)
    }
}

// ---------------------------------------------------------------------
// Walled Garden: النطاقات والعناوين المسموحة قبل تسجيل الدخول
// ---------------------------------------------------------------------

@Composable
private fun WalledTab(id: Long, name: String?) {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("rtab:$id:walled") { app.repo.routerTab(TabWalled.serializer(), id, "walled") }
    val load by state
    var seg by remember { mutableIntStateOf(0) }
    var add by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    Screen(
        sectionTitle("walled"), subtitle = name, refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { RoundIcon(Lucide.Plus, { add = true }, tint = c.primary) },
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 80.dp) { d ->
            item(key = "seg") { Segmented(listOf("النطاقات (${d.hosts.size})", "عناوين IP (${d.ips.size})"), seg, { seg = it }) }
            if (seg == 0) {
                if (d.hosts.isEmpty()) item(key = "empty") { EmptyState(Lucide.Shield, "لا توجد نطاقات") }
                d.hosts.distinctBy { it.id }.forEach { h -> item(key = "h${h.id}") { WalledHostRow(h) { remove = Triple("host", h.id, h.host.orEmpty()) } } }
            } else {
                if (d.ips.isEmpty()) item(key = "empty") { EmptyState(Lucide.Shield, "لا توجد عناوين") }
                d.ips.distinctBy { it.id }.forEach { w -> item(key = "i${w.id}") { WalledIpRow(w) { remove = Triple("ip", w.id, w.address ?: w.host.orEmpty()) } } }
            }
        }
    }
    remove?.let { (kind, ref, label) ->
        Confirm("حذف $label؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { remove = null }) {
            remove = null
            run.run("remove", onDone = {
                loader.patch { d -> if (kind == "ip") d.copy(ips = d.ips.filterNot { it.id == ref }) else d.copy(hosts = d.hosts.filterNot { it.id == ref }) }
            }) { app.repo.routerAction(id, "walled_remove", mapOf("kind" to kind, "ref" to ref, "tab" to "walled")) }
        }
    }
    if (add) {
        var host by remember { mutableStateOf("") }
        var comment by remember { mutableStateOf("") }
        Sheet("إضافة نطاق", { add = false }) {
            Field(host, { v -> host = v.lowercase().filter { it.isLetterOrDigit() || it in "*.-" }.take(190) }, "النطاق المسموح قبل تسجيل الدخول", icon = Lucide.Globe, keyboard = KeyboardType.Uri, ltr = true)
            Spacer(Modifier.height(12.dp))
            Field(comment, { comment = it.take(120) }, "تعليق", icon = Lucide.FileText)
            Spacer(Modifier.height(16.dp))
            Button("إضافة", {
                run.run("add", onDone = { add = false; loader.refresh(silent = true) }) {
                    app.repo.routerAction(id, "walled_add", mapOf("host" to host.trim(), "comment" to comment.trim(), "tab" to "walled"))
                }
            }, Modifier.fillMaxWidth(), icon = Lucide.Plus, loading = run.isBusy("add"), enabled = host.isNotBlank())
        }
    }
}

@Composable
private fun WalledHostRow(h: WalledHost, onRemove: () -> Unit) {
    val c = Theme.c
    val allow = h.action == "allow"
    LiveRow(
        h.host ?: "—", Lucide.Globe, if (allow) c.success else c.danger,
        subtitle = h.comment.ifBlank { null },
        actions = { MiniAction(Lucide.Trash2, "حذف", c.danger, onClick = onRemove) },
        tags = {
            Tag(if (allow) "مسموح" else "محظور", if (allow) c.success else c.danger)
            Tag("${Fmt.int(h.hits)} طلب", c.textDim, icon = Lucide.Activity)
        },
    )
}

@Composable
private fun WalledIpRow(w: WalledIp, onRemove: () -> Unit) {
    val c = Theme.c
    val allow = w.action == "accept"
    LiveRow(
        w.address ?: w.host ?: "—", Lucide.Network, if (allow) c.success else c.danger,
        subtitle = listOfNotNull(w.host.takeIf { w.address != null }, w.comment.ifBlank { null }).joinToString(" · "),
        actions = { MiniAction(Lucide.Trash2, "حذف", c.danger, onClick = onRemove) },
        tags = { Tag(if (allow) "مسموح" else "محظور", if (allow) c.success else c.danger) },
    )
}

/** نقطة حالة مع نص صغير */
@Composable
internal fun DotLabel(text: String, color: Color, pulse: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StatusDot(color, pulse = pulse, size = 7.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, style = Theme.t.caption, color = Theme.c.textDim)
    }
}
