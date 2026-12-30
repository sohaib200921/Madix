package com.madixnexus.desktop.ui.screens.ops

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.push.canPush
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.data.AlertRow
import com.madixnexus.desktop.data.AlertType
import com.madixnexus.desktop.data.AlertsPage
import com.madixnexus.desktop.data.body
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.PageResult
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.DayHeader
import com.madixnexus.desktop.ui.components.FilterChips
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.dayHeads
import com.madixnexus.desktop.ui.components.paged
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.CardR
import com.madixnexus.desktop.ui.nav.DistributorR
import com.madixnexus.desktop.ui.nav.GenerateR
import com.madixnexus.desktop.ui.nav.InventoryItemR
import com.madixnexus.desktop.ui.nav.InventoryR
import com.madixnexus.desktop.ui.nav.JobR
import com.madixnexus.desktop.ui.nav.LineR
import com.madixnexus.desktop.ui.nav.LinkR
import com.madixnexus.desktop.ui.nav.NotifyR
import com.madixnexus.desktop.ui.nav.OutagesR
import com.madixnexus.desktop.ui.nav.PowerDetailR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.SalesR
import com.madixnexus.desktop.ui.nav.SubscribersR
import com.madixnexus.desktop.ui.nav.UsageR
import com.madixnexus.desktop.ui.notify.label
import com.madixnexus.desktop.ui.rememberPager
import com.madixnexus.desktop.ui.s
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** التنبيهات: مجمّعة حسب اليوم، تُصفّى بالحالة والنوع، وكل تنبيه يفتح مصدره داخل التطبيق */
@Composable
fun AlertsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val s by app.session.state.collectAsState()
    val pager = rememberPager("alerts", mapOf("unread" to false, "type" to "")) { page, f ->
        val r = app.repo.alerts(page, f["unread"] == true, f.s("type"))
        // العدادات والأنواع تأتي مع الصفحة الأولى فقط
        PageResult(r.items, r.hasMore, r.total, if (page == 1) r else null)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val meta = st.extra as? AlertsPage
    val unreadOnly = f["unread"] == true
    // ما قُرئ من الموقع أو من هاتف آخر يختفي إشعاره
    LaunchedEffect(st.items) { app.push.notices.read(st.items.filter { it.read }.map { it.id }.toSet()) }
    val heads = remember(st.items) { dayHeads(st.items, { it.id }) { it.createdAt } }
    var clearing by remember { mutableStateOf(false) }
    RefreshOnReturn { pager.refresh(silent = true) }

    fun markRead(a: AlertRow) {
        if (a.read) return
        pager.patch { list -> list.map { if (it.id == a.id) it.copy(read = true) else it } }
        pager.patchExtra { m ->
            (m as? AlertsPage)?.let {
                it.copy(
                    unread = (it.unread - 1).coerceAtLeast(0),
                    read = it.read + 1,
                    types = it.types.map { t -> if (t.key == a.type) t.copy(unread = (t.unread - 1).coerceAtLeast(0)) else t },
                )
            } ?: m
        }
        app.scope.launch { app.push.notices.read(setOf(a.id)) }
        app.scope.launch { val _ = runCatching { app.repo.alertRead(a.id) } }
    }

    val unread = meta?.unread ?: 0
    val read = meta?.read ?: 0
    Screen(
        "التنبيهات",
        subtitle = if (unread > 0) "${Fmt.int(unread)} غير مقروء" else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = {
            if (unread > 0) RoundIcon(Lucide.ListChecks, {
                run.run("all", onDone = { pager.refresh(); app.scope.launch { app.push.notices.clearAlerts() }; app.changed() }) { app.repo.alertsReadAll() }
            }, tint = c.primary, label = "قراءة الكل")
            if (read > 0) RoundIcon(Lucide.Trash2, { clearing = true }, tint = c.danger, label = "حذف")
            if (s.canPush) RoundIcon(Lucide.BellRing, { nav.navigate(NotifyR) }, label = "الإشعارات")
        },
        spacing = 0.dp,
    ) {
        item(key = "state") {
            FilterChips(
                listOf("all" to "الكل", "unread" to "غير المقروءة"),
                if (unreadOnly) "unread" else "all",
                { pager.filter("unread", it == "unread") },
                Modifier.padding(bottom = 10.dp),
                counts = if (meta != null) mapOf("all" to unread + read, "unread" to unread) else emptyMap(),
            )
        }
        val types = meta?.types.orEmpty()
        if (types.size > 1) {
            item(key = "types") {
                Rail(
                    listOf<AlertType?>(null) + types,
                    { (it?.key ?: "") == f.s("type") },
                    { t -> t?.let { "${it.label} ${Fmt.int(if (unreadOnly) it.unread else it.count)}" } ?: "كل الأنواع" },
                    { pager.filter("type", it?.key ?: "") },
                    Modifier.padding(bottom = 4.dp),
                    icon = { t -> t?.let { typeIcon(it.key) } ?: Lucide.Bell },
                    small = true,
                )
            }
        }
        paged(
            st, pager::more, pager::retry, Lucide.Bell,
            if (unreadOnly) "لا توجد تنبيهات غير مقروءة" else "لا توجد تنبيهات",
            key = { it.id },
        ) { a ->
            val target = alertTarget(a, s)
            Column {
                if (a.id in heads) DayHeader(a.createdAt, top = 14.dp)
                AlertItem(
                    a, linked = target != null,
                    onOpen = {
                        markRead(a)
                        target?.let { nav.navigate(it) }
                    },
                    onRead = { markRead(a) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (clearing) {
        Confirm(
            "حذف التنبيهات المقروءة",
            "${Fmt.int(read)} تنبيه",
            confirm = "حذف",
            danger = true,
            onDismiss = { clearing = false },
        ) {
            clearing = false
            run.run("clear", onDone = { pager.refresh(); app.changed() }) { app.repo.alertsClear() }
        }
    }
}

@Composable
private fun AlertItem(a: AlertRow, linked: Boolean, onOpen: () -> Unit, onRead: () -> Unit) {
    val c = Theme.c
    val tint = Status.level(c, a.level)
    Glass(
        Modifier.fillMaxWidth().alpha(if (a.read) Theme.c.skin.past else 1f),
        onClick = onOpen,
        shape = RoundedCornerShape(20.dp),
        padding = PaddingValues(14.dp),
        tint = if (a.read) null else tint,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            IconOrb(typeIcon(a.type), tint)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        a.title, style = if (a.read) Theme.t.body else Theme.t.bodyStrong, color = c.text,
                        maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(Fmt.ago(a.createdAt), style = Theme.t.caption, color = c.textFaint, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
                }
                a.message?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    Spacer(Modifier.height(3.dp))
                    Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Chips {
                            Tag(a.typeLabel ?: a.type, tint)
                            a.router?.takeIf { it.isNotBlank() }?.let { Tag(it, c.textDim, icon = Lucide.Router) }
                        }
                    }
                    when {
                        !a.read -> RoundIcon(Lucide.Check, onRead, tint = c.primary, size = 32.dp, label = "تمت القراءة")
                        linked -> Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

/** أيقونة نوع التنبيه */
internal fun typeIcon(type: String): ImageVector = when (type) {
    "router_down", "radius_down" -> Lucide.WifiOff
    "router_up", "radius_up" -> Lucide.Wifi
    "lines" -> Lucide.Globe
    "link_quality" -> Lucide.RadioTower
    "bills" -> Lucide.ReceiptText
    "router_cpu" -> Lucide.Cpu
    "router_mem" -> Lucide.MemoryStick
    "power" -> Lucide.BatteryCharging
    "outage" -> Lucide.Unplug
    "low_stock" -> Lucide.Ticket
    "inventory_low" -> Lucide.PackageMinus
    "expiring" -> Lucide.Hourglass
    "task_failed" -> Lucide.CircleX
    "job" -> Lucide.ListTodo
    "backup" -> Lucide.Database
    "security" -> Lucide.Shield
    "tamper" -> Lucide.ShieldAlert
    "cable" -> Lucide.Cable
    "heavy_usage" -> Lucide.Gauge
    "lines" -> Lucide.Globe
    "link_quality" -> Lucide.Signal
    "system" -> Lucide.Settings
    "messages" -> Lucide.MessageCircle
    else -> Lucide.Bell
}

/** وجهة التنبيه داخل التطبيق من مرجعه ثم من نوعه وجهازه، بشرط صلاحية الموظف على تلك الشاشة */
internal fun alertTarget(a: AlertRow, s: Session): Any? {
    val ref = a.ref.orEmpty()
    fun id(prefix: String): Long? = if (ref.startsWith(prefix)) ref.removePrefix(prefix).substringBefore(':').toLongOrNull() else null
    val router = a.routerId
    return when {
        ref.startsWith("job:") -> id("job:")?.takeIf { s.can("jobs.view") }?.let { JobR(it) }
        ref.startsWith("inv-low-") -> id("inv-low-")?.takeIf { s.can("inventory.view") }?.let { InventoryItemR(it) }
        ref.startsWith("stock:") -> id("stock:")?.takeIf { s.can("cards.generate") }?.let { GenerateR(category = it) }
        ref.startsWith("tamper:card:") -> id("tamper:card:")?.takeIf { s.can("cards.view") }?.let { CardR(it) }
        ref.startsWith("tamper:debt:") -> id("tamper:debt:")?.takeIf { s.can("distributors.view") }?.let { DistributorR(it) }
        ref.startsWith("tamper:cancel:") -> if (s.can("sales.view")) SalesR() else null
        // line:down:5 و line:up:5 و line:degraded:5 و line:quota:5
        ref.startsWith("line:") -> ref.substringAfterLast(':').toLongOrNull()?.takeIf { s.can("lines.view") }?.let { LineR(it) }
        ref.startsWith("link:") -> id("link:")?.takeIf { s.can("links.view") }?.let { LinkR(it) }
        a.type == "expiring" -> if (s.can("subscribers.view")) SubscribersR(state = "expiring", title = "ينتهون قريباً") else null
        a.type == "power" && router != null -> if (s.can("power.view")) PowerDetailR(router) else null
        a.type == "low_stock" -> if (s.can("cards.generate")) GenerateR() else null
        a.type == "inventory_low" -> if (s.can("inventory.view")) InventoryR else null
        a.type == "outage" -> if (s.can("outages.view")) OutagesR else null
        a.type == "heavy_usage" -> if (s.can("usage.view")) UsageR else null
        router != null -> if (s.can("routers.view")) RouterR(router) else null
        else -> null
    }
}
