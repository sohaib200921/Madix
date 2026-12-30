package com.madixnexus.desktop.ui.screens.network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import com.madixnexus.desktop.compat.BackHandler
import com.madixnexus.desktop.core.Chime
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.map.Spot
import com.madixnexus.desktop.core.os.KeepAwake
import com.madixnexus.desktop.core.os.LocalWindowState
import com.madixnexus.desktop.data.ControlAlert
import com.madixnexus.desktop.data.ControlAlerts
import com.madixnexus.desktop.data.ControlLine
import com.madixnexus.desktop.data.ControlLines
import com.madixnexus.desktop.data.ControlRoom
import com.madixnexus.desktop.data.ControlRouter
import com.madixnexus.desktop.data.body
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.ErrorState
import com.madixnexus.desktop.ui.components.Figure
import com.madixnexus.desktop.ui.components.FitText
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Skeleton
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pageWiderThan
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.AlertsR
import com.madixnexus.desktop.ui.nav.LineR
import com.madixnexus.desktop.ui.nav.LinesR
import com.madixnexus.desktop.ui.nav.MapR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.RoutersR
import com.madixnexus.desktop.ui.nav.SessionsR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.shell.LocalFocusMode
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.on
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.serialization.json.add

// ---------------------------------------------------------------------
// غرفة التحكم: الشبكة كلها حية في شاشة واحدة كما في الموقع.
// على الهاتف صفحة تُمرَّر، وعلى الجهاز اللوحي بالعرض شاشة حائط مع الخريطة.
// ---------------------------------------------------------------------

private val Clock = DateTimeFormatter.ofPattern("HH:mm")
private val Seconds = DateTimeFormatter.ofPattern("HH:mm:ss")
private val Day = DateTimeFormatter.ofPattern("yyyy/MM/dd")

/** أقصى عدد من الأجهزة أو الخطوط في الصفحة على الهاتف؛ البقية في صفحتها */
private const val PhoneRows = 12

@Composable
fun ControlScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    val (state, loader) = rememberLoader("control") { app.repo.control() }
    val load by state
    var updated by remember { mutableStateOf<LocalDateTime?>(null) }
    // ساعة الشبكة لا ساعة الهاتف: أوقات التنبيهات والانقطاعات بتوقيتها
    val zone by rememberUpdatedState(load.data?.tz?.let { ZoneOffset.ofTotalSeconds(it) })
    val clock = { zone?.let { LocalDateTime.now(it) } ?: Fmt.now() }
    var now by remember { mutableStateOf(clock()) }
    var full by rememberFullScreen()
    val stale = load.error != null

    LaunchedEffect(Unit) {
        while (true) {
            now = clock()
            delay(1000)
        }
    }
    LaunchedEffect(load.data) { if (load.data != null && load.error == null) updated = clock() }
    Every(15_000) { loader.tick() }

    // صوت لكل تنبيه جديد يستحقه ما دامت الصفحة مفتوحة؛ أول تحميل يحدد البداية فلا يرنّ لتنبيهات قديمة
    var lastAlert by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(load.data?.alerts) {
        val list = load.data?.alerts?.list ?: return@LaunchedEffect
        val top = list.maxOfOrNull { it.id } ?: 0
        val known = lastAlert
        lastAlert = maxOf(known ?: 0, top)
        if (known == null || !app.session.current.controlSound) return@LaunchedEffect
        val fresh = list.filter { it.id > known && it.sound }
        if (fresh.isNotEmpty()) Chime.alert(strong = fresh.any { it.level == "danger" })
    }

    val sound = s.controlSound
    val soundButton: @Composable () -> Unit = {
        RoundIcon(if (sound) Lucide.Volume2 else Lucide.VolumeX, {
            scope.launch {
                app.session.setControlSound(!sound)
                if (!sound) Chime.tick()
            }
        }, tint = if (sound) c.primary else c.textDim, label = if (sound) "إيقاف صوت التنبيهات" else "صوت التنبيهات")
    }
    val fullButton: @Composable () -> Unit = {
        RoundIcon(if (full) Lucide.Minimize2 else Lucide.Maximize2, { full = !full }, label = if (full) "خروج من ملء الشاشة" else "ملء الشاشة")
    }
    val network = s.network?.name
    val currency = s.network?.currency ?: "₪"
    val showMap = s.can("map.view") && s.has("map")
    val data = load.data

    if (pageWiderThan(900.dp)) {
        Backdrop {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Lucide.ChevronRight, { nav.popBackStack() }, label = "رجوع")
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(network ?: "غرفة التحكم", style = Theme.t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("غرفة التحكم", style = Theme.t.caption, color = c.textDim)
                    }
                    LivePill(updated, stale)
                    Spacer(Modifier.width(14.dp))
                    WallClock(now)
                    Spacer(Modifier.width(14.dp))
                    soundButton()
                    Spacer(Modifier.width(8.dp))
                    fullButton()
                }
                Spacer(Modifier.height(12.dp))
                when {
                    data != null -> Wall(data, currency, showMap)
                    load.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ErrorState(load.error.orEmpty(), { loader.refresh() }) }
                    else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { repeat(5) { Skeleton(Modifier.weight(1f), height = 128.dp) } }
                }
            }
        }
        return
    }

    Screen(
        "غرفة التحكم",
        subtitle = network,
        refreshing = load.refreshing,
        onRefresh = { loader.refresh() },
        actions = {
            if (showMap) RoundIcon(Lucide.Map, { nav.navigate(MapR()) }, label = "الخريطة")
            soundButton()
            fullButton()
        },
        bottomPadding = 40.dp,
    ) {
        item(key = "live") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LivePill(updated, stale)
                Spacer(Modifier.weight(1f))
                WallClock(now)
            }
        }
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 130.dp) { d ->
            item(key = "online") { OnlineCard(d) { nav.navigate(SessionsR()) } }
            item(key = "kpis") {
                val tiles = kpis(d, currency, Theme.c).drop(1)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tiles.chunked(2).forEach { row ->
                        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { KpiTile(it, Modifier.weight(1f).fillMaxHeight()) }
                        }
                    }
                }
            }
            item(key = "routers") {
                Panel("أجهزة MikroTik", Lucide.Router, onTitle = { nav.navigate(RoutersR()) }) { RouterLines(d, PhoneRows) }
            }
            if (d.lines != null) item(key = "lines") {
                Panel("خطوط الإنترنت", Lucide.Globe, onTitle = { nav.navigate(LinesR) }) { InternetLines(d.lines, PhoneRows) }
            }
            if (d.alerts != null) item(key = "alerts") {
                Panel("آخر التنبيهات", Lucide.Bell, onTitle = { nav.navigate(AlertsR) }) { AlertLines(d.alerts) }
            }
        }
    }
}

/** ملء الشاشة: النافذة كلها بلا القائمة الجانبية، ولا ينام الجهاز ما دامت الصفحة مفتوحة؛ يعود كل شيء كما كان عند الخروج */
@Composable
private fun rememberFullScreen(): MutableState<Boolean> {
    val window = LocalWindowState.current
    val focus = LocalFocusMode.current
    val full = remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        KeepAwake.set(true)
        onDispose { KeepAwake.set(false) }
    }
    DisposableEffect(window, full.value) {
        val before = window?.placement
        if (full.value) {
            focus.on = true
            window?.placement = WindowPlacement.Fullscreen
        }
        onDispose {
            if (full.value) {
                focus.on = false
                if (before != null) window.placement = before
            }
        }
    }
    BackHandler(enabled = full.value) { full.value = false }
    return full
}

@Composable
private fun WallClock(now: LocalDateTime) {
    Column(horizontalAlignment = Alignment.End) {
        Text(Fmt.ltr(now.format(Clock)), style = Theme.t.number, color = Theme.c.text)
        Text(Fmt.ltr(now.format(Day)), style = Theme.t.caption, color = Theme.c.textDim)
    }
}

@Composable
private fun LivePill(updated: LocalDateTime?, stale: Boolean) {
    val c = Theme.c
    val color = if (stale) c.danger else c.success
    Row(
        Modifier.glass(ChipShape, Pane.Round, tint = color, shade = false).padding(horizontal = 12.dp, vertical = 6.dp),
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

/** رقم كبير بتفصيلين تحته؛ [alarm] يلوّن البطاقة حين يحتاج متابعة */
private class Kpi(
    val icon: ImageVector,
    val title: String,
    val value: String,
    val of: String? = null,
    val tint: Color,
    val alarm: Boolean = false,
    val feet: List<Pair<String, String>> = emptyList(),
)

/** الأرقام الكبرى بترتيب الموقع، وأولها المتصلون */
private fun kpis(d: ControlRoom, currency: String, c: Palette): List<Kpi> = buildList {
    val offline = d.routers.total - d.routers.online
    add(Kpi(Lucide.Activity, "المتصلون الآن", Fmt.int(d.online.total), tint = c.primary, feet = listOf("Hot Spot" to Fmt.int(d.online.hotspot), "PPP" to Fmt.int(d.online.ppp))))
    d.money?.let { m ->
        add(Kpi(Lucide.Banknote, "مبيعات الكروت اليوم", Fmt.money(m.sales, currency), tint = c.success, feet = listOf("الكروت" to Fmt.int(m.cards), "المحصّل" to Fmt.money(m.collected, currency))))
    }
    add(
        Kpi(
            Lucide.Router, "أجهزة MikroTik المتصلة", Fmt.int(d.routers.online), Fmt.int(d.routers.total), if (offline > 0) c.danger else c.success, offline > 0,
            listOf("غير متصل" to Fmt.int(offline), "الحركة الآن" to Fmt.bps(d.routers.rx + d.routers.tx)),
        ),
    )
    d.lines?.let { l ->
        val tint = if (l.counts.down > 0) c.danger else if (l.counts.degraded > 0) c.warning else c.violet
        add(
            Kpi(
                Lucide.Globe, "خطوط الإنترنت العاملة", Fmt.int(l.counts.up), Fmt.int(l.total), tint, l.counts.down > 0,
                listOf("منقطع" to Fmt.int(l.counts.down), "ضعيف" to Fmt.int(l.counts.degraded)),
            ),
        )
    }
    d.alerts?.let { a ->
        add(
            Kpi(
                Lucide.Bell, "تنبيهات غير مقروءة", Fmt.int(a.unread), tint = c.warning, alarm = a.unread > 0,
                feet = listOfNotNull(d.outages?.let { "انقطاعات جارية" to Fmt.int(it) }),
            ),
        )
    }
}

@Composable
private fun OnlineCard(d: ControlRoom, onClick: () -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), onClick = onClick, tint = c.primary, padding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Activity, c.primary, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Text("المتصلون الآن", style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
            Icon(Lucide.ChevronLeft, null, Modifier.size(18.dp), tint = c.textFaint)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            FitText(Fmt.int(d.online.total), Theme.t.hero, c.text, Modifier.weight(1f))
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Figure(Fmt.int(d.online.hotspot), "Hot Spot")
                Figure(Fmt.int(d.online.ppp), "PPP")
            }
        }
    }
}

@Composable
private fun KpiTile(k: Kpi, modifier: Modifier) {
    val c = Theme.c
    Glass(modifier, tint = if (k.alarm) k.tint else null, padding = PaddingValues(14.dp)) {
        IconOrb(k.icon, k.tint, size = 32.dp)
        Spacer(Modifier.height(10.dp))
        BigValue(k, Theme.t.number, Theme.t.bodyStrong)
        Text(k.title, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (k.feet.isNotEmpty()) {
            Spacer(Modifier.weight(1f))
            Hairline(Modifier.padding(vertical = 8.dp))
            k.feet.forEach { (label, value) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                    Text(label, style = Theme.t.caption, color = c.textDim, maxLines = 1, modifier = Modifier.weight(1f))
                    Text(value, style = Theme.t.label, color = c.text, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun BigValue(k: Kpi, value: TextStyle, of: TextStyle) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(k.value, style = value, color = Theme.c.text, maxLines = 1)
        k.of?.let {
            Spacer(Modifier.width(5.dp))
            Text("/ $it", style = of, color = Theme.c.textDim, modifier = Modifier.padding(bottom = 3.dp))
        }
    }
}

/** شاشة الحائط: صف الأرقام فوق القوائم والخريطة، بارتفاع الشاشة كله */
@Composable
private fun ColumnScope.Wall(d: ControlRoom, currency: String, showMap: Boolean) {
    val nav = LocalNav.current
    val c = Theme.c
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        kpis(d, currency, c).forEach { k ->
            Glass(Modifier.weight(1f).height(128.dp), tint = if (k.alarm) k.tint else null, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconOrb(k.icon, k.tint, size = 28.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(k.title, style = Theme.t.label, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.weight(1f))
                BigValue(k, Theme.t.display, Theme.t.heading)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    k.feet.forEach { (label, value) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, style = Theme.t.caption, color = c.textDim, maxLines = 1)
                            Spacer(Modifier.width(5.dp))
                            Text(value, style = Theme.t.label, color = c.text, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.width(360.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Panel("أجهزة MikroTik", Lucide.Router, Modifier.weight(1.2f), scroll = true, onTitle = { nav.navigate(RoutersR()) }) { RouterLines(d) }
            d.lines?.let { l -> Panel("خطوط الإنترنت", Lucide.Globe, Modifier.weight(1f), scroll = true, onTitle = { nav.navigate(LinesR) }) { InternetLines(l) } }
            d.alerts?.let { a -> Panel("آخر التنبيهات", Lucide.Bell, Modifier.weight(1f), scroll = true, onTitle = { nav.navigate(AlertsR) }) { AlertLines(a) } }
        }
        Glass(Modifier.weight(1f).fillMaxHeight(), padding = PaddingValues(0.dp)) {
            if (showMap) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))) { MapScreen(embedded = true) }
            else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyState(Lucide.Monitor, "الخريطة غير متاحة") }
        }
    }
}

@Composable
private fun Panel(title: String, icon: ImageVector, modifier: Modifier = Modifier, scroll: Boolean = false, onTitle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Theme.c
    Glass(modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Row(
            Modifier.fillMaxWidth().pressable(onClick = onTitle).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(16.dp), tint = c.textDim)
            Spacer(Modifier.width(8.dp))
            Text(title, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
            Icon(Lucide.ChevronLeft, null, Modifier.size(16.dp), tint = c.textFaint)
        }
        Hairline()
        Column((if (scroll) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier).padding(vertical = 4.dp), content = content)
    }
}

@Composable
private fun RouterLines(d: ControlRoom, limit: Int = Int.MAX_VALUE) {
    val nav = LocalNav.current
    val list = d.routers.list
    if (list.isEmpty()) Quiet("لا توجد أجهزة MikroTik")
    list.take(limit).forEach { r -> key(r.id) { RouterLine(r) { nav.navigate(RouterR(r.id)) } } }
    if (list.size > limit) More("كل أجهزة MikroTik", list.size) { nav.navigate(RoutersR()) }
}

@Composable
private fun InternetLines(l: ControlLines, limit: Int = Int.MAX_VALUE) {
    val nav = LocalNav.current
    if (l.list.isEmpty()) Quiet("لا توجد خطوط إنترنت")
    l.list.take(limit).forEach { x -> key(x.id) { LineLine(x) { nav.navigate(LineR(x.id)) } } }
    if (l.list.size > limit) More("كل خطوط الإنترنت", l.list.size) { nav.navigate(LinesR) }
}

@Composable
private fun AlertLines(a: ControlAlerts) {
    val nav = LocalNav.current
    if (a.list.isEmpty()) Quiet("لا توجد تنبيهات")
    a.list.forEach { x -> key(x.id) { AlertLine(x) { nav.navigate(AlertsR) } } }
}

/** بقية القائمة في صفحتها */
@Composable
private fun More(label: String, count: Int, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().pressable(onClick = onClick).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(dots(label, Fmt.int(count)), style = Theme.t.label, color = Theme.c.primary)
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
                Text(listOfNotNull(r.cpu?.let { "المعالج ${Fmt.percent(it)}" }, Fmt.bps(r.bps)).dots(), style = Theme.t.caption, color = c.textDim)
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
            if (known) Text(listOfNotNull(Fmt.bps(l.bps), l.rtt?.let { Fmt.ltr("${Fmt.one(it)} ms") }).dots(), style = Theme.t.caption, color = c.textDim)
        }
    }
}

@Composable
private fun AlertLine(a: ControlAlert, onClick: () -> Unit) {
    val c = Theme.c
    val tint = Status.level(c, a.level)
    Row(Modifier.fillMaxWidth().pressable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        IconOrb(levelIcon(a.level), tint, size = 32.dp)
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
