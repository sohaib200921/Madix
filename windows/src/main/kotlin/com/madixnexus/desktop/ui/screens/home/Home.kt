package com.madixnexus.desktop.ui.screens.home

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.data.AlertRow
import com.madixnexus.desktop.data.DashFocus
import com.madixnexus.desktop.data.Dashboard
import com.madixnexus.desktop.data.RouterRow
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.AreaChart
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.BarChart
import com.madixnexus.desktop.ui.components.CardShape
import com.madixnexus.desktop.ui.components.Constellation
import com.madixnexus.desktop.ui.components.ErrorState
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Grid
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.LocalMenu
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalPageWidth
import com.madixnexus.desktop.ui.components.MenuButton
import com.madixnexus.desktop.ui.components.Meter
import com.madixnexus.desktop.ui.components.RingGauge
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Skeleton
import com.madixnexus.desktop.ui.components.StatTile
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.pageGutter
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.AlertsR
import com.madixnexus.desktop.ui.nav.CardsR
import com.madixnexus.desktop.ui.nav.ControlR
import com.madixnexus.desktop.ui.nav.MetroR
import com.madixnexus.desktop.ui.nav.ReportsR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.RoutersR
import com.madixnexus.desktop.ui.nav.SalesR
import com.madixnexus.desktop.ui.nav.SearchR
import com.madixnexus.desktop.ui.nav.SessionsR
import com.madixnexus.desktop.ui.nav.SettingsR
import com.madixnexus.desktop.ui.nav.SubscribersR
import com.madixnexus.desktop.ui.nav.TasksR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.platform.PlatformBanners
import com.madixnexus.desktop.ui.screens.platform.platformBannerCount
import com.madixnexus.desktop.ui.shell.rate
import com.madixnexus.desktop.ui.theme.Brand
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val (state, loader) = rememberLoader("dashboard") { app.repo.dashboard() }
    val load by state
    val c = Theme.c
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val clearance = 40.dp
    val menu = LocalMenu.current
    // في النافذة العريضة تتوزع البطاقات على أعمدة كلوحة تحكم الموقع
    val wide = LocalPageWidth.current.let { it != androidx.compose.ui.unit.Dp.Unspecified && it >= 980.dp }

    // نوافذ تفاصيل البطاقات (2.7.0): تُحمَّل مع اللوحة فتُفتح فوراً وتبقى أرقامها حية
    val details = s.has("dash_details")
    val (xState, xLoader) = rememberLoader("dashboard-details") { if (app.session.state.value.has("dash_details")) app.repo.dashDetails() else null }
    val x = xState.value.data
    var pop by remember { mutableStateOf<DashPop?>(null) }
    val run = rememberRunner()
    // الترتيب حسب حالة الشبكة: زر في الرأس، وسطر تنبيه فوق البطاقات عند انقطاع أجهزة أو ضغط على السعة
    val focus = load.data?.focus
    val adapt: () -> Unit = {
        val on = focus?.enabled != true
        run.run("adaptive", onDone = { loader.refresh(silent = true) }) {
            app.repo.dashAdaptive(on).copy(message = if (on) "رُتّبت اللوحة حسب حالة الشبكة." else "عاد ترتيبك الثابت.")
        }
    }
    val open: (DashPop, Any) -> Unit = { key, route -> if (details) pop = key else nav.navigate(route) }

    val platform by app.platform.status.collectAsState()
    val dismissed by app.platform.dismissed.collectAsState()

    // تحديث صامت كل 30 ثانية ما دامت الشاشة ظاهرة، ومعه شريط الاشتراك وإعلانات المنصة
    LaunchedEffect(Unit) {
        app.platform.refresh()
        while (true) {
            delay(30_000)
            loader.refresh(silent = true)
            if (details) xLoader.refresh(silent = true)
            app.platform.refresh()
        }
    }

    Backdrop {
        val ptr = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = load.refreshing,
            onRefresh = { loader.refresh(); app.platform.refresh(force = true) },
            state = ptr,
            indicator = {
                PullToRefreshDefaults.Indicator(state = ptr, isRefreshing = load.refreshing, modifier = Modifier.align(Alignment.TopCenter).padding(top = top + 8.dp), containerColor = c.surfaceHigh, color = c.primary)
            },
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = pageGutter(HomeMaxWidth), end = pageGutter(HomeMaxWidth), top = top + 10.dp, bottom = clearance),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "header") {
                    Header(
                        name = s.user?.name ?: "", network = s.network?.name ?: "",
                        alerts = load.data?.unread ?: 0, showAlerts = s.can("alerts.view", "dashboard.view"),
                        onSearch = { nav.navigate(SearchR) }, onAlerts = { nav.navigate(AlertsR) }, onProfile = { nav.navigate(SettingsR) },
                        menuSpace = menu != null,
                        adaptive = focus?.enabled, onAdaptive = adapt,
                    )
                }
                if (focus != null && focus.enabled && focus.state in setOf("incident", "busy")) {
                    item(key = "focus") {
                        FocusNotice(
                            focus,
                            tasks = s.can("maintenance.work", "maintenance.manage", "maintenance.view"),
                        ) { r -> nav.navigate(r) }
                    }
                }
                if (platformBannerCount(platform, dismissed) > 0) item(key = "platform") { PlatformBanners() }
                val d = load.data
                when {
                    d != null && wide -> dashboardWide(d, x?.rx, s.network?.currency ?: "₪", s.can("reports.view"), open) { r -> nav.navigate(r) }
                    d != null -> dashboard(d, x?.rx, s.network?.currency ?: "₪", s.can("reports.view"), open) { r -> nav.navigate(r) }
                    load.error != null -> item(key = "error") { ErrorState(load.error ?: "", { loader.refresh() }) }
                    else -> {
                        item(key = "sk1") { Skeleton(height = 250.dp, shape = RoundedCornerShape(28.dp)) }
                        item(key = "sk2") { Skeleton(height = 130.dp) }
                        item(key = "sk3") { Skeleton(height = 200.dp) }
                    }
                }
            }
        }
        // زر القائمة الجانبية عائم في أعلى الشاشة، بمحاذاة رأس الصفحة، ويبقى ظاهراً عند التمرير
        if (menu != null) MenuButton(menu, Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = top + 16.dp))
    }
    val d = load.data
    val shown = pop
    if (shown != null && d != null) {
        DashPopSheet(shown, d, x, s.network?.currency ?: "₪", { p -> s.can(p) }, { r -> nav.navigate(r) }) { pop = null }
    }
}

@Composable
private fun Header(
    name: String, network: String, alerts: Int, showAlerts: Boolean, onSearch: () -> Unit, onAlerts: () -> Unit, onProfile: () -> Unit,
    menuSpace: Boolean = false,
    adaptive: Boolean? = null,
    onAdaptive: () -> Unit = {},
) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        // مكان زر القائمة العائم فوق الرأس
        if (menuSpace) Spacer(Modifier.width(52.dp))
        Box(
            Modifier.size(46.dp).clip(CircleShape).background(Brush.linearGradient(Brand.Gradient)).pressable(onClick = onProfile),
            contentAlignment = Alignment.Center,
        ) { Text(name.take(1).ifBlank { "M" }.uppercase(), style = Theme.t.title, color = Color.White) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(Fmt.greeting(), style = Theme.t.caption, color = c.textDim)
            Text(name.ifBlank { network }, style = Theme.t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (adaptive != null) {
            RoundIcon(
                Lucide.LayoutDashboard, onAdaptive, tint = if (adaptive) c.primary else c.textDim,
                label = if (adaptive) "استعادة ترتيبي الثابت" else "ترتيب حسب حالة الشبكة",
            )
            Spacer(Modifier.width(8.dp))
        }
        RoundIcon(Lucide.Search, onSearch)
        if (showAlerts) {
            Spacer(Modifier.width(8.dp))
            RoundIcon(Lucide.Bell, onAlerts, badge = alerts)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.dashboard(d: Dashboard, rx: Long?, currency: String, reports: Boolean, open: (DashPop, Any) -> Unit, go: (Any) -> Unit) {
    val k = d.kpi
    item(key = "pulse") { Pulse(d, rx = rx, onTraffic = { open(DashPop.Traffic, ControlR) }) { open(DashPop.Online, SessionsR()) } }
    item(key = "health") { Health(d, onRouters = { open(DashPop.Routers, RoutersR()) }) }
    item(key = "cards-title") { SectionTitle("الكروت") }
    item(key = "cards") {
        val c = Theme.c
        Grid(
            listOf(
                Triple(Lucide.Ticket, "متاحة للبيع" to Fmt.int(k.cardsAvailable), c.info) to CardsR(status = "new", title = "الكروت المتاحة"),
                Triple(Lucide.Activity, "نشطة" to Fmt.int(k.cardsActive), c.success) to CardsR(status = "active", title = "الكروت النشطة"),
                Triple(Lucide.ShoppingCart, "مباعة" to Fmt.int(k.cardsSold), c.violet) to CardsR(status = "sold", title = "الكروت المباعة"),
                Triple(Lucide.Zap, "فُعّلت اليوم" to Fmt.int(k.activatedToday), c.warning) to null,
            ),
        ) { (t, route), m ->
            StatTile(t.first, t.second.first, t.second.second, t.third, m, onClick = cardsClick(route, rx != null, open, go))
        }
    }
    if (k.subsTotal > 0) {
        item(key = "subs-title") { SectionTitle("المشتركون") }
        item(key = "subs") { Subscribers(d, onAll = { open(DashPop.Subs, SubscribersR()) }) { go(SubscribersR(it)) } }
    }
    if (k.financial) {
        item(key = "money-title") {
            SectionTitle("المالية") {
                if (reports) Text("التقارير", style = Theme.t.label, color = Theme.c.primary, modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressable { go(ReportsR) }.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        item(key = "money") { Money(d, currency) { open(DashPop.Money, SalesR()) } }
    }
    if (d.routers.isNotEmpty()) {
        item(key = "routers-title") {
            SectionTitle("أجهزة MikroTik") {
                Text("الكل", style = Theme.t.label, color = Theme.c.primary, modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressable { go(RoutersR()) }.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        item(key = "routers") { Routers(d.routers.take(6)) { go(RouterR(it)) } }
    }
    if (d.alerts.isNotEmpty()) {
        item(key = "alerts-title") {
            SectionTitle("آخر التنبيهات") {
                Text("الكل", style = Theme.t.label, color = Theme.c.primary, modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressable { go(AlertsR) }.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        item(key = "alerts") { Alerts(d.alerts.take(4)) { go(AlertsR) } }
    }
}

/** سطر حالة الشبكة فوق البطاقات: أجهزة منقطعة أو ضغط على السعة، مع روابط المتابعة */
@Composable
private fun FocusNotice(f: DashFocus, tasks: Boolean, go: (Any) -> Unit) {
    val c = Theme.c
    val incident = f.state == "incident"
    val tone = if (incident) c.danger else c.warning
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(tone.copy(alpha = 0.09f)).border(1.dp, tone.copy(alpha = 0.28f), shape).padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IconOrb(if (incident) Lucide.TriangleAlert else Lucide.Gauge, tone, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${if (incident) "أجهزة منقطعة" else "ضغط على السعة"} · ${Fmt.int(f.count)}", style = Theme.t.bodyStrong, color = c.text)
            if (f.names.isNotEmpty()) {
                Text(f.names.joinToString(" · "), style = Theme.t.body, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            val affected = f.affected
            if (incident && affected != null) {
                Text("اشتراكات مرتبطة بالأجهزة المنقطعة · ${Fmt.int(affected)}", style = Theme.t.caption, color = c.textDim)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "مسارات الشبكة", style = Theme.t.label, color = c.primary,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).pressable { go(MetroR(lab = !incident)) }.padding(vertical = 2.dp, horizontal = 2.dp),
                )
                if (incident && tasks) {
                    Text(
                        "مهام الصيانة", style = Theme.t.label, color = c.primary,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).pressable { go(TasksR) }.padding(vertical = 2.dp, horizontal = 2.dp),
                    )
                }
            }
        }
    }
}

/** بطاقة كروت: تفتح نافذة الكروت حين تتوفر التفاصيل، وإلا قائمتها المصفّاة كما كانت */
private fun cardsClick(route: Any?, details: Boolean, open: (DashPop, Any) -> Unit, go: (Any) -> Unit): (() -> Unit)? = when {
    details -> { { open(DashPop.Cards, route ?: CardsR()) } }
    route != null -> { { go(route) } }
    else -> null
}

/** أقصى عرض للوحة التحكم في النافذة العريضة */
private val HomeMaxWidth = 1320.dp

/** لوحة التحكم على الشاشة العريضة: صفوف من بطاقتين أو أكثر بدل عمود واحد طويل */
private fun androidx.compose.foundation.lazy.LazyListScope.dashboardWide(d: Dashboard, rx: Long?, currency: String, reports: Boolean, open: (DashPop, Any) -> Unit, go: (Any) -> Unit) {
    val k = d.kpi
    val gap = 14.dp
    item(key = "w-top") {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Pulse(d, Modifier.weight(1.45f).fillMaxHeight(), chartHeight = 120.dp, rx = rx, onTraffic = { open(DashPop.Traffic, ControlR) }) { open(DashPop.Online, SessionsR()) }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                Health(d, Modifier.fillMaxWidth()) { open(DashPop.Routers, RoutersR()) }
                val c = Theme.c
                Grid(
                    listOf(
                        Triple(Lucide.Ticket, "متاحة للبيع" to Fmt.int(k.cardsAvailable), c.info) to CardsR(status = "new", title = "الكروت المتاحة"),
                        Triple(Lucide.Activity, "نشطة" to Fmt.int(k.cardsActive), c.success) to CardsR(status = "active", title = "الكروت النشطة"),
                        Triple(Lucide.ShoppingCart, "مباعة" to Fmt.int(k.cardsSold), c.violet) to CardsR(status = "sold", title = "الكروت المباعة"),
                        Triple(Lucide.Zap, "فُعّلت اليوم" to Fmt.int(k.activatedToday), c.warning) to null,
                    ),
                ) { (t, route), m ->
                    StatTile(t.first, t.second.first, t.second.second, t.third, m, onClick = cardsClick(route, rx != null, open, go))
                }
            }
        }
    }
    val second = buildList<@Composable (Modifier) -> Unit> {
        if (k.subsTotal > 0) add { m -> Column(m) { SectionTitle("المشتركون"); Spacer(Modifier.height(10.dp)); Subscribers(d, Modifier.fillMaxWidth().weight(1f), onAll = { open(DashPop.Subs, SubscribersR()) }) { go(SubscribersR(it)) } } }
        if (k.financial) add { m ->
            Column(m) {
                SectionTitle("المالية") {
                    if (reports) Text("التقارير", style = Theme.t.label, color = Theme.c.primary, modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressable { go(ReportsR) }.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Spacer(Modifier.height(10.dp))
                Money(d, currency, Modifier.fillMaxWidth().weight(1f)) { open(DashPop.Money, SalesR()) }
            }
        }
    }
    if (second.isNotEmpty()) item(key = "w-second") { WideRow(second, gap) }
    val third = buildList<@Composable (Modifier) -> Unit> {
        if (d.routers.isNotEmpty()) add { m ->
            Column(m) {
                SectionTitle("أجهزة MikroTik") {
                    Text("الكل", style = Theme.t.label, color = Theme.c.primary, modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressable { go(RoutersR()) }.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Spacer(Modifier.height(10.dp))
                Routers(d.routers.take(6), Modifier.fillMaxWidth().weight(1f)) { go(RouterR(it)) }
            }
        }
        if (d.alerts.isNotEmpty()) add { m ->
            Column(m) {
                SectionTitle("آخر التنبيهات") {
                    Text("الكل", style = Theme.t.label, color = Theme.c.primary, modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressable { go(AlertsR) }.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Spacer(Modifier.height(10.dp))
                Alerts(d.alerts.take(5)) { go(AlertsR) }
            }
        }
    }
    if (third.isNotEmpty()) item(key = "w-third") { WideRow(third, gap) }
}

/** صف بطاقات بارتفاع واحد؛ بطاقة وحيدة تأخذ العرض كله */
@Composable
private fun WideRow(cells: List<@Composable (Modifier) -> Unit>, gap: androidx.compose.ui.unit.Dp) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
        cells.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
    }
}

/** بطاقة النبض: المتصلون الآن مع مخطط آخر 24 ساعة فوق كوكبة خافتة */
@Composable
private fun Pulse(
    d: Dashboard,
    modifier: Modifier = Modifier.fillMaxWidth(),
    chartHeight: androidx.compose.ui.unit.Dp = 86.dp,
    rx: Long? = null,
    onTraffic: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val c = Theme.c
    val k = d.kpi
    val online by animateIntAsState(k.online, tween(1100), label = "online")
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF1B3FB8), Color(0xFF2563EB), Color(0xFF0B8FB0))))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .pressable(onClick = onClick),
    ) {
        Constellation(Modifier.matchParentSize(), color = Color.White, accent = Brand.Ice, count = 18, seed = 3, intensity = 0.55f)
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(Color(0xFF7CFFCB), pulse = true, size = 7.dp)
                Spacer(Modifier.width(4.dp))
                Text("المتصلون الآن", style = Theme.t.label, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.weight(1f))
                Icon(Lucide.ChevronLeft, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(Fmt.int(online), style = Theme.t.hero, color = Color.White)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Mini("هوتسبوت", Fmt.int(k.onlineHotspot), Lucide.Wifi)
                Mini("PPPoE", Fmt.int(k.onlinePpp), Lucide.Cable)
                // حركة الإنترنت الآن، وتفتح نافذتها
                if (rx != null && onTraffic != null) {
                    val (v, u) = rate(rx)
                    Mini(u, v, Lucide.ArrowDown, onClick = onTraffic)
                }
            }
            if (d.online24.size > 1) {
                Spacer(Modifier.height(12.dp))
                AreaChart(
                    d.online24.map { it.value }, color = Color.White, height = chartHeight,
                    labels = d.online24.map { it.hour }, format = { Fmt.int(it) },
                )
            }
        }
    }
}

@Composable
private fun Mini(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.14f))
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(value, style = Theme.t.bodyStrong, color = Color.White)
        Spacer(Modifier.width(4.dp))
        Text(label, style = Theme.t.caption, color = Color.White.copy(alpha = 0.75f))
    }
}

/** صحة الشبكة: حلقة الأجهزة المتصلة وأرقام المشتركين */
@Composable
private fun Health(d: Dashboard, modifier: Modifier = Modifier.fillMaxWidth(), onRouters: () -> Unit) {
    val c = Theme.c
    val k = d.kpi
    val frac = if (k.routersTotal > 0) k.routersOnline.toFloat() / k.routersTotal else 0f
    val color = when {
        k.routersTotal == 0 -> c.textFaint
        frac >= 0.999f -> c.success
        frac >= 0.6f -> c.warning
        else -> c.danger
    }
    Glass(modifier, onClick = onRouters, padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RingGauge(frac, size = 92.dp, thickness = 9.dp, color = color) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${k.routersOnline}/${k.routersTotal}", style = Theme.t.heading, color = c.text)
                    Text("متصل", style = Theme.t.caption, color = c.textDim)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("أجهزة MikroTik", style = Theme.t.heading, color = c.text)
                Spacer(Modifier.height(4.dp))
                val offline = k.routersTotal - k.routersOnline
                Text(
                    if (k.routersTotal == 0) "لا توجد أجهزة" else if (offline == 0) "جميع الأجهزة تعمل" else "$offline غير متصل",
                    style = Theme.t.body, color = if (offline > 0) c.danger else c.textDim,
                )
                Spacer(Modifier.height(10.dp))
                Meter(frac, color = color)
            }
        }
    }
}

@Composable
private fun Subscribers(d: Dashboard, modifier: Modifier = Modifier.fillMaxWidth(), onAll: () -> Unit, onState: (String?) -> Unit) {
    val c = Theme.c
    val k = d.kpi
    Glass(modifier, padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).pressable { onAll() }) {
                Text(Fmt.int(k.subsTotal), style = Theme.t.display, color = c.text)
                Text("إجمالي المشتركين", style = Theme.t.caption, color = c.textDim)
            }
            IconOrb(Lucide.Users, c.primary, size = 44.dp)
        }
        Spacer(Modifier.height(14.dp))
        // شريط تناسبي للحالات
        val parts = listOf(k.subsActive to c.success, k.subsExpiring to c.warning, k.subsExpired to c.danger)
        val sum = parts.sumOf { it.first }.coerceAtLeast(1)
        Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.surfaceHigh)) {
            parts.forEach { (v, col) -> if (v > 0) Box(Modifier.weight(v.toFloat() / sum).fillMaxSize().background(col)) }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubStat("فعّال", k.subsActive, c.success, Modifier.weight(1f)) { onState("active") }
            SubStat("ينتهي قريباً", k.subsExpiring, c.warning, Modifier.weight(1f)) { onState("expiring") }
            SubStat("منتهي", k.subsExpired, c.danger, Modifier.weight(1f)) { onState("expired") }
        }
    }
}

@Composable
private fun SubStat(label: String, value: Int, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.10f)).pressable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(Fmt.int(value), style = Theme.t.heading, color = color)
        Text(label, style = Theme.t.caption, color = c.textDim, maxLines = 1)
    }
}

@Composable
private fun Money(d: Dashboard, currency: String, modifier: Modifier = Modifier.fillMaxWidth(), onSales: () -> Unit) {
    val c = Theme.c
    val k = d.kpi
    Glass(modifier, onClick = onSales, padding = PaddingValues(16.dp)) {
        Row {
            Column(Modifier.weight(1f)) {
                Text("مبيعات اليوم", style = Theme.t.caption, color = c.textDim)
                Text(Fmt.money(k.salesToday, currency), style = Theme.t.number, color = c.text)
            }
            Column(Modifier.weight(1f)) {
                Text("المقبوض اليوم", style = Theme.t.caption, color = c.textDim)
                Text(Fmt.money(k.collectedToday, currency), style = Theme.t.number, color = c.success)
            }
        }
        if (k.debts > 0) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.violet.copy(alpha = 0.10f)).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.HandCoins, null, tint = c.violet, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("ديون مستحقة", style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
                Text(Fmt.money(k.debts, currency), style = Theme.t.bodyStrong, color = c.violet)
            }
        }
        if (d.sales7.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text("آخر 7 أيام", style = Theme.t.label, color = c.textDim)
            Spacer(Modifier.height(6.dp))
            BarChart(
                d.sales7.map { it.value },
                d.sales7.map { Fmt.parse(it.date)?.dayOfMonth?.toString() ?: it.date.takeLast(2) },
                color = c.accent, height = 120.dp, format = { Fmt.compact(it) },
            )
        }
    }
}

@Composable
private fun Routers(list: List<RouterRow>, modifier: Modifier = Modifier.fillMaxWidth(), onClick: (Long) -> Unit) {
    val c = Theme.c
    Glass(modifier, padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp), shape = CardShape) {
        list.forEachIndexed { i, r ->
            val st = Status.router(c, r.status)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).pressable { onClick(r.id) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusDot(st.color, pulse = r.online)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (r.online) "${Fmt.int(r.hotspot + r.ppp)} متصل" + (r.cpu?.let { " · المعالج $it%" } ?: "") else (r.lastSeen?.let { "آخر ظهور ${Fmt.ago(it)}" } ?: st.label),
                        style = Theme.t.caption, color = c.textDim, maxLines = 1,
                    )
                }
                if (r.online && r.cpu != null) {
                    Box(Modifier.width(54.dp)) { Meter(r.cpu / 100f, color = if (r.cpu > 80) c.danger else c.accent, height = 5.dp) }
                }
            }
            if (i < list.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(c.stroke))
        }
    }
}

@Composable
private fun Alerts(list: List<AlertRow>, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { a ->
            val tint = Status.level(c, a.level)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface).border(1.dp, c.stroke, RoundedCornerShape(18.dp))
                    .pressable(onClick = onClick).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconOrb(
                    when (a.level) {
                        "danger" -> Lucide.TriangleAlert
                        "warning" -> Lucide.CircleAlert
                        "success" -> Lucide.CircleCheck
                        else -> Lucide.Info
                    }, tint, size = 36.dp, iconSize = 18.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.title, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    a.message?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                Spacer(Modifier.width(8.dp))
                Text(Fmt.ago(a.createdAt), style = Theme.t.caption, color = c.textFaint)
                if (!a.read) {
                    Spacer(Modifier.width(6.dp))
                    StatusDot(c.primary, size = 6.dp)
                }
            }
        }
    }
}
