package com.madixnexus.desktop.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import com.madixnexus.desktop.compat.BackHandler
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.os.LocalWindowState
import com.madixnexus.desktop.data.ControlAlert
import com.madixnexus.desktop.data.ControlLine
import com.madixnexus.desktop.data.ControlRoom
import com.madixnexus.desktop.data.ControlRouter
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.ErrorState
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Skeleton
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.isRootPage
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.AlertsR
import com.madixnexus.desktop.ui.nav.LineR
import com.madixnexus.desktop.ui.nav.LinesR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.shell.LocalFocusMode
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// ---------------------------------------------------------------------
// غرفة التحكم: شاشة حائط حية للشبكة كلها كما في الموقع، وتملأ الشاشة بزر
// ---------------------------------------------------------------------

private val Clock = DateTimeFormatter.ofPattern("HH:mm")
private val Seconds = DateTimeFormatter.ofPattern("HH:mm:ss")
private val Day = DateTimeFormatter.ofPattern("yyyy-MM-dd")

@Composable
fun ControlScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val window = LocalWindowState.current
    val focus = LocalFocusMode.current
    val (state, loader) = rememberLoader("control") { app.repo.control() }
    val load by state
    var updated by remember { mutableStateOf<LocalDateTime?>(null) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    // ملء الشاشة: النافذة كلها بلا القائمة الجانبية، ويعود كل شيء كما كان عند الخروج
    var full by remember { mutableStateOf(false) }
    var before by remember { mutableStateOf(WindowPlacement.Floating) }
    fun setFull(on: Boolean) {
        if (on == full) return
        full = on
        focus.on = on
        window?.let { w ->
            if (on) {
                before = w.placement
                w.placement = WindowPlacement.Fullscreen
            } else w.placement = before
        }
    }
    DisposableEffect(Unit) { onDispose { if (full) { focus.on = false; window?.placement = before } } }
    BackHandler(enabled = full) { setFull(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }
    LaunchedEffect(load.data) { if (load.data != null && load.error == null) updated = LocalDateTime.now() }
    Every(15_000) { loader.refresh(silent = true) }

    Backdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
            // الرأس: اسم الشبكة، الوقت، حالة البث، الأزرار
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isRootPage() && !full) {
                    RoundIcon(Lucide.ChevronRight, { nav.popBackStack() }, label = "رجوع")
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(s.network?.name ?: "غرفة التحكم", style = Theme.t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("غرفة التحكم", style = Theme.t.caption, color = c.textDim)
                }
                LivePill(updated, stale = load.error != null && load.data != null)
                Spacer(Modifier.width(14.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(now.format(Clock), style = Theme.t.number, color = c.text)
                    Text(now.format(Day), style = Theme.t.caption, color = c.textDim)
                }
                Spacer(Modifier.width(14.dp))
                RoundIcon(Lucide.RefreshCw, { loader.refresh() }, label = "تحديث")
                if (window != null) {
                    Spacer(Modifier.width(8.dp))
                    RoundIcon(if (full) Lucide.Minimize2 else Lucide.Maximize2, { setFull(!full) }, label = if (full) "خروج من ملء الشاشة" else "ملء الشاشة")
                }
            }
            Spacer(Modifier.height(14.dp))
            val d = load.data
            when {
                d != null -> Wall(d, s.can("map.view") && s.has("map"))
                load.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ErrorState(load.error.orEmpty(), { loader.refresh() }) }
                else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(5) { Skeleton(Modifier.weight(1f), height = 128.dp) }
                }
            }
        }
    }
}

@Composable
private fun LivePill(updated: LocalDateTime?, stale: Boolean) {
    val c = Theme.c
    val color = if (stale) c.danger else c.success
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(color, pulse = !stale)
        Spacer(Modifier.width(8.dp))
        Text(if (stale) "انقطع التحديث" else "مباشر الآن", style = Theme.t.label, color = color)
        updated?.let {
            Spacer(Modifier.width(8.dp))
            Text(Fmt.ltr(it.format(Seconds)), style = Theme.t.mono, color = c.text)
        }
    }
}

@Composable
private fun ColumnScope.Wall(d: ControlRoom, showMap: Boolean) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val offline = d.routers.total - d.routers.online

    // الأرقام الكبرى بترتيب الموقع
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Kpi(Lucide.Activity, "المتصلون الآن", Fmt.int(d.online.total), null, c.primary, Modifier.weight(1f)) {
            Foot("Hot Spot", Fmt.int(d.online.hotspot))
            Foot("PPP", Fmt.int(d.online.ppp))
        }
        d.money?.let { m ->
            Kpi(Lucide.Banknote, "مبيعات الكروت اليوم", Fmt.money(m.sales, currency), null, c.success, Modifier.weight(1f)) {
                Foot("الكروت", Fmt.int(m.cards))
                Foot("المحصّل", Fmt.money(m.collected, currency))
            }
        }
        Kpi(
            Lucide.Router, "أجهزة MikroTik المتصلة", Fmt.int(d.routers.online), Fmt.int(d.routers.total),
            if (offline > 0) c.danger else c.success, Modifier.weight(1f), alarm = offline > 0,
        ) {
            Foot("غير متصل", Fmt.int(offline))
            Foot("الحركة الآن", Fmt.bps(d.routers.rx + d.routers.tx))
        }
        d.lines?.let { l ->
            val bad = l.counts.down + l.counts.degraded
            Kpi(
                Lucide.Globe, "خطوط الإنترنت العاملة", Fmt.int(l.counts.up), Fmt.int(l.total),
                if (l.counts.down > 0) c.danger else if (bad > 0) c.warning else c.violet, Modifier.weight(1f), alarm = l.counts.down > 0,
            ) {
                Foot("منقطع", Fmt.int(l.counts.down))
                Foot("ضعيف", Fmt.int(l.counts.degraded))
            }
        }
        d.alerts?.let { a ->
            Kpi(Lucide.Bell, "تنبيهات غير مقروءة", Fmt.int(a.unread), null, c.warning, Modifier.weight(1f), alarm = a.unread > 0) {
                d.outages?.let { Foot("انقطاعات جارية", Fmt.int(it)) }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    // القوائم والخريطة
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.width(400.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Panel("أجهزة MikroTik", Lucide.Router, Modifier.weight(1.2f)) {
                if (d.routers.list.isEmpty()) item(key = "none") { Quiet("لا توجد أجهزة MikroTik") }
                d.routers.list.distinctBy { it.id }.forEach { r -> item(key = "r${r.id}") { RouterLine(r) { nav.navigate(RouterR(r.id)) } } }
            }
            d.lines?.let { l ->
                Panel("خطوط الإنترنت", Lucide.Globe, Modifier.weight(1f), onTitle = { nav.navigate(LinesR) }) {
                    if (l.list.isEmpty()) item(key = "none") { Quiet("لا توجد خطوط إنترنت") }
                    l.list.distinctBy { it.id }.forEach { x -> item(key = "l${x.id}") { LineLine(x) { nav.navigate(LineR(x.id)) } } }
                }
            }
            d.alerts?.let { a ->
                Panel("آخر التنبيهات", Lucide.Bell, Modifier.weight(1f), onTitle = { nav.navigate(AlertsR) }) {
                    if (a.list.isEmpty()) item(key = "none") { Quiet("لا توجد تنبيهات") }
                    a.list.distinctBy { it.id }.forEach { x -> item(key = "a${x.id}") { AlertLine(x) { nav.navigate(AlertsR) } } }
                }
            }
        }
        if (showMap) {
            Glass(Modifier.weight(1f).fillMaxHeight(), padding = PaddingValues(0.dp)) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))) { MapScreen(embedded = true) }
            }
        } else {
            Glass(Modifier.weight(1f).fillMaxHeight()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyState(Lucide.Monitor, "الخريطة غير متاحة") }
            }
        }
    }
}

@Composable
private fun Kpi(
    icon: ImageVector,
    title: String,
    value: String,
    of: String?,
    tint: Color,
    modifier: Modifier,
    alarm: Boolean = false,
    foot: @Composable RowScope.() -> Unit,
) {
    val c = Theme.c
    Glass(modifier.height(128.dp), tint = if (alarm) tint else null, padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, tint, size = 32.dp, iconSize = 17.dp)
            Spacer(Modifier.width(10.dp))
            Text(title, style = Theme.t.label, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = Theme.t.display, color = c.text, maxLines = 1)
            of?.let {
                Spacer(Modifier.width(6.dp))
                Text("/ $it", style = Theme.t.heading, color = c.textDim, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically, content = foot)
    }
}

@Composable
private fun Foot(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1)
        Spacer(Modifier.width(6.dp))
        Text(value, style = Theme.t.label, color = Theme.c.text, maxLines = 1)
    }
}

@Composable
private fun Panel(title: String, icon: ImageVector, modifier: Modifier, onTitle: (() -> Unit)? = null, content: LazyListScope.() -> Unit) {
    val c = Theme.c
    Glass(modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Row(
            Modifier.fillMaxWidth().then(if (onTitle != null) Modifier.pressable(onClick = onTitle) else Modifier).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(16.dp), tint = c.textDim)
            Spacer(Modifier.width(8.dp))
            Text(title, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
            if (onTitle != null) Icon(Lucide.ChevronLeft, null, Modifier.size(16.dp), tint = c.textFaint)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.stroke))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp), content = content)
    }
}

@Composable
private fun Quiet(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
        Text(text, style = Theme.t.caption, color = Theme.c.textDim)
    }
}

@Composable
private fun RouterLine(r: ControlRouter, onClick: () -> Unit) {
    val c = Theme.c
    val st = Status.router(c, r.status)
    Row(Modifier.fillMaxWidth().pressable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        StatusDot(st.color, pulse = r.status != "online")
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(r.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            r.site?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Spacer(Modifier.width(8.dp))
        if (r.status == "online") {
            Column(horizontalAlignment = Alignment.End) {
                Text("${Fmt.int(r.clients)} متصل", style = Theme.t.label, color = c.text)
                Text(listOfNotNull(r.cpu?.let { "المعالج $it%" }, Fmt.bps(r.bps)).joinToString(" · "), style = Theme.t.caption, color = c.textDim)
            }
        } else {
            Column(horizontalAlignment = Alignment.End) {
                Text(st.label, style = Theme.t.label, color = st.color)
                r.since?.let { Text(Fmt.ago(it), style = Theme.t.caption, color = c.textDim) }
            }
        }
    }
}

@Composable
private fun LineLine(l: ControlLine, onClick: () -> Unit) {
    val c = Theme.c
    val st = Status.line(c, l.state)
    Row(Modifier.fillMaxWidth().pressable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        StatusDot(st.color, pulse = l.state == "down")
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(l.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            l.router?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(st.label, style = Theme.t.label, color = st.color)
            // خط لم يُفحص بعد لا سرعة له ولا ping
            val known = l.state in setOf("up", "degraded", "down")
            if (known) Text(listOfNotNull(Fmt.bps(l.bps), l.rtt?.let { Fmt.ltr("${Fmt.one(it)} ms") }).joinToString(" · "), style = Theme.t.caption, color = c.textDim)
        }
    }
}

@Composable
private fun AlertLine(a: ControlAlert, onClick: () -> Unit) {
    val c = Theme.c
    val tint = Status.level(c, a.level)
    Row(Modifier.fillMaxWidth().pressable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(levelIcon(a.level), null, Modifier.size(15.dp), tint = tint)
        }
        Spacer(Modifier.width(10.dp))
        Text(a.title, style = Theme.t.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(Fmt.time(a.at), style = Theme.t.caption, color = c.textDim)
    }
}

internal fun levelIcon(level: String): ImageVector = when (level) {
    "success" -> Lucide.CircleCheck
    "warning", "warn" -> Lucide.TriangleAlert
    "danger", "bad", "crit", "critical" -> Lucide.CircleX
    else -> Lucide.Info
}
