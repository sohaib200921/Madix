package com.madixnexus.desktop.ui.screens.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.data.AlertRow
import com.madixnexus.desktop.data.DashDetails
import com.madixnexus.desktop.data.DashFocus
import com.madixnexus.desktop.data.Dashboard
import com.madixnexus.desktop.data.Kpi
import com.madixnexus.desktop.data.RouterRow
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.LocalStill
import com.madixnexus.desktop.ui.components.Act
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.ActionGrid
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.BarChart
import com.madixnexus.desktop.ui.components.CardShape
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.DayNight
import com.madixnexus.desktop.ui.components.DeepTop
import com.madixnexus.desktop.ui.components.ErrorState
import com.madixnexus.desktop.ui.components.FitText
import com.madixnexus.desktop.ui.components.FloodBar
import com.madixnexus.desktop.ui.components.FloodEnd
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Grid
import com.madixnexus.desktop.ui.components.HeroShape
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.Initial
import com.madixnexus.desktop.ui.components.LocalMenuButton
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalPageSurface
import com.madixnexus.desktop.ui.components.LocalPageWidth
import com.madixnexus.desktop.ui.components.LocalScene
import com.madixnexus.desktop.ui.components.MenuButton
import com.madixnexus.desktop.ui.components.OnHead
import com.madixnexus.desktop.ui.components.PageSide
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.PulseChart
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Scene
import com.madixnexus.desktop.ui.components.Scenic
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.SheetBar
import com.madixnexus.desktop.ui.components.SheetTop
import com.madixnexus.desktop.ui.components.Skeleton
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.flood
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.pageWiderThan
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberFlood
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.components.rememberSheet
import com.madixnexus.desktop.ui.components.sheet
import com.madixnexus.desktop.ui.components.veil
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
import com.madixnexus.desktop.ui.screens.more.Module
import com.madixnexus.desktop.ui.screens.platform.PlatformBanners
import com.madixnexus.desktop.ui.screens.platform.platformBannerCount
import com.madixnexus.desktop.ui.shell.quickActions
import com.madixnexus.desktop.ui.theme.Block
import com.madixnexus.desktop.ui.theme.Lead
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.Trace
import com.madixnexus.desktop.ui.theme.modeFor
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val SmallShape = RoundedCornerShape(24.dp)

/** ما ينزل من آخر صف ظاهر بجانب زر + بلا أن يلمس الزر رقماً */
private val OrbTuck = 30.dp

/** ارتفاع الرسم: يتسع بعده أكبر عدد من [rows] كاملاً، وما لا يتسع يبدأ تحت الشريط السفلي */
private fun chartHeight(room: Dp, rows: List<Dp>): Dp {
    var left = room - rows.fold(0.dp) { a, b -> a + b }
    for (row in rows.asReversed()) {
        if (left >= 116.dp) break
        left += row
    }
    return left.coerceIn(116.dp, 196.dp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val (state, loader) = rememberLoader("dashboard") { app.repo.dashboard() }
    val load by state
    val c = Theme.c
    val board = Theme.design.board
    val currency = s.network?.currency ?: "₪"
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val clearance = 28.dp

    // نوافذ تفاصيل البطاقات: تُحمَّل مع اللوحة فتُفتح فوراً وتبقى أرقامها حية
    val details = s.has("dash_details")
    val (xState, xLoader) = rememberLoader("dashboard-details") { if (app.session.current.has("dash_details")) app.repo.dashDetails() else null }
    val x = xState.value.data
    var pop by remember { mutableStateOf<DashPop?>(null) }
    val open: (DashPop, Any) -> Unit = { key, route -> if (details) pop = key else nav.navigate(route) }
    // خريطة الأسبوع من تقرير الذروة، في التصميم الذي يعرضها وحده ولمن يرى التقارير
    val week = if (board?.trace == Trace.Heat && s.can("reports.view")) rememberWeek() else null
    // الترتيب حسب حالة الشبكة: زر في الرأس، وسطر تنبيه فوق البطاقات عند انقطاع أجهزة أو ضغط على السعة
    val run = rememberRunner()
    val focus = load.data?.focus
    val adapt: () -> Unit = {
        val on = focus?.enabled != true
        run.run("adaptive", onDone = { loader.refresh(silent = true) }) {
            app.repo.dashAdaptive(on).copy(message = if (on) "رُتّبت اللوحة حسب حالة الشبكة." else "عاد ترتيبك الثابت.")
        }
    }
    val quick = remember(s.user, s.features, s.quick, c) { quickActions(s, c).take(4) }
    // الرسم يأخذ ما يبقى من أول شاشة، فينتهي آخر صف ظاهر فوق الشريط السفلي ولا يغطي زر + رقماً
    val screen = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    val platform by app.platform.status.collectAsState()
    val dismissed by app.platform.dismissed.collectAsState()

    // تحديث صامت كل 30 ثانية ما دامت الشاشة ظاهرة، ومعه شريط الاشتراك وإعلانات المنصة
    val still = LocalStill.current
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect
        app.platform.refresh()
        while (true) {
            delay(30_000)
            loader.refresh(silent = true)
            if (app.session.current.has("dash_details")) xLoader.refresh(silent = true)
            app.platform.refresh()
        }
    }
    // ميزة عُرفت بعد فتح اللوحة (تحديث الخادم وهي مفتوحة)
    val known = remember { details }
    LaunchedEffect(details) { if (details && !known) xLoader.refresh(silent = true) }

    // الصفحة الملوّنة خلف الرأس، وفي الداكن قد تكون صفحة التصميم نفسها فلا تُرسم ثانية
    val head = board?.head(c)
    val own = head != null && (LocalPageSurface.current.black || c.skin.mist !== head)
    Backdrop { Scenic(head.takeIf { own }) {
        val ptr = rememberPullToRefreshState()
        val list = rememberLazyListState()
        val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 12 } }
        // شريط المنصة يصل بعد اللوحة ويُضاف فوقها: من لم يتحرك بعد يراه
        val banners = platformBannerCount(platform, dismissed)
        LaunchedEffect(banners > 0) { if (banners > 0 && list.firstVisibleItemIndex <= 1 && list.firstVisibleItemScrollOffset == 0) list.scrollToItem(0) }
        val under by animateFloatAsState(if (scrolled) 1f else 0f, label = "under")
        val headerHeight = 66.dp
        // في الهاتف البحث سطر تحت الرأس، فيبقى للاسم مكانه بجانب مفتاح الوضع؛ والشاشة العريضة تتسع لها في سطر واحد
        val wide = pageWiderThan(600.dp)
        val finder = if (wide) 0.dp else FinderHeight + 12.dp
        // الرأس الملوّن: ما فوقه بألوانه، وساعة الهاتف كذلك
        val rich = board?.hero?.takeIf { board.flood }
        val sheet = if (head != null) rememberSheet(list) else null
        val flood = rich?.takeIf { sheet == null }?.let { rememberFlood(list, it) }
        val below = 34.dp
        // ما على الورقة لا يرى الصفحة الملوّنة خلفها
        val onSheet = remember { Scene(null) }
        if (rich != null) DeepTop()
        val page = LocalPageWidth.current.takeIf { it != Dp.Unspecified } ?: 0.dp
        val columns = homeColumns(page)
        val margin = ((page - HomeMaxWidth) / 2 + PageSide).coerceAtLeast(PageSide)
        val onSearch = { nav.navigate(SearchR) }
        PullToRefreshBox(
            isRefreshing = load.refreshing,
            onRefresh = {
                loader.refresh()
                if (details) xLoader.refresh(silent = true)
                app.platform.refresh(force = true)
            },
            state = ptr,
            indicator = {
                PullToRefreshDefaults.Indicator(state = ptr, isRefreshing = load.refreshing, modifier = Modifier.align(Alignment.TopCenter).padding(top = top + headerHeight), containerColor = c.raised, color = c.primary)
            },
        ) {
            CompositionLocalProvider(LocalScene provides if (sheet != null) onSheet else LocalScene.current) { LazyColumn(
                Modifier.fillMaxSize().then(if (sheet != null) Modifier.sheet(sheet, top + headerHeight) else if (flood != null) Modifier.flood(flood, below) else Modifier),
                state = list,
                contentPadding = PaddingValues(start = margin, end = margin, top = top + headerHeight + 4.dp, bottom = clearance),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!wide) item(key = "finder") { OnHead(rich) { Finder(onSearch, focus?.enabled, adapt) } }
                val busy = focus != null && focus.enabled && focus.state in setOf("incident", "busy")
                val notices: LazyListScope.() -> Unit = {
                    if (busy) item(key = "focus") {
                        FocusNotice(
                            focus,
                            paths = s.can("map.view") && s.has("metro"),
                            tasks = s.can("maintenance.work", "maintenance.manage", "maintenance.view") && s.has("maintenance"),
                        ) { r -> nav.navigate(r) }
                    }
                    if (banners > 0) item(key = "platform") { PlatformBanners() }
                }
                val d = load.data
                // في الرأس الملوّن تأتي بعد أرقامه، في مكان واحد قبل وصول البيانات وبعده. وفي غيره أول الصفحة
                if (rich == null) notices()
                when {
                    d != null -> {
                        val down = !(busy && focus.state == "incident") && d.kpi.routersTotal > d.kpi.routersOnline && d.routers.any { !it.online }
                        val go: (Any) -> Unit = { r -> nav.navigate(r) }
                        if (board != null) {
                            val room = screen - top - clearance + OrbTuck - headerHeight - finder - (if (board.lead == Lead.Center) 196.dp else if (board.open) 168.dp else 144.dp) - (if (board.tabs) TabsHeight else 0.dp)
                            val numbers = if (Block.Bento in board.blocks || Block.Stock in board.blocks) BentoHeight else StripHeight
                            val acts = if (quick.isEmpty()) 0.dp else if (Block.Actions in board.blocks) 118.dp else if (Block.Duo in board.blocks) 72.dp else 0.dp
                            // الرسم في بطاقة وحده ارتفاعه ثابت، وداخل البطاقة الكبيرة يأخذ ما يبقى من الشاشة
                            val chart = if (columns > 1) 176.dp else if (Block.Chart in board.blocks) 152.dp else chartHeight(room, listOf(numbers + 12.dp, acts, if (down) 80.dp else 0.dp)).coerceAtMost(164.dp)
                            spread(columns, crown = rich != null) {
                                boardHome(
                                    board, d, x, currency, down = down, chart = chart,
                                    quick = quick, week = week, open = open, go = go, between = { if (rich != null) notices() },
                                )
                                rest(d, x, currency, s.can("reports.view"), open, go)
                            }
                            return@LazyColumn
                        }
                        val hero = 146.dp + (if ((x?.live?.size ?: 0) > 1) 46.dp else 0.dp)
                        val room = screen - top - clearance + OrbTuck - headerHeight - finder - hero
                        spread(columns, crown = false) {
                            dashboard(
                                d, x, currency, s.can("reports.view"), quick = quick, down = down,
                                chart = if (columns > 1) 196.dp else chartHeight(room, listOf(if (quick.isEmpty()) 0.dp else 118.dp, if (down) 80.dp else 0.dp, 92.dp, 92.dp)), open = open, go = go,
                            )
                        }
                    }
                    load.error != null -> {
                        item(key = if (rich != null) FloodEnd else "error") { OnHead(rich) { ErrorState(load.error ?: "", { loader.refresh() }) } }
                        if (rich != null) notices()
                    }
                    rich != null -> {
                        item(key = FloodEnd) { OnHead(rich) { Skeleton(Modifier.padding(top = 10.dp, bottom = 24.dp), height = 250.dp, shape = HeroShape) } }
                        item(key = "sk2") { Skeleton(Modifier.padding(top = if (sheet != null) SheetTop else 0.dp), height = StripHeight, shape = CardShape) }
                        notices()
                        item(key = "sk3") { Skeleton(height = 220.dp, shape = CardShape) }
                    }
                    board != null -> {
                        item(key = "sk1") { Skeleton(height = 288.dp, shape = HeroShape) }
                        item(key = "sk2") { Skeleton(height = BentoHeight, shape = CardShape) }
                        item(key = "sk3") { Skeleton(height = 220.dp, shape = CardShape) }
                    }
                    else -> {
                        item(key = "sk1") { Skeleton(height = 320.dp, shape = HeroShape) }
                        item(key = "sk2") { Skeleton(height = 88.dp, shape = SmallShape) }
                        item(key = "sk3") { Skeleton(height = 220.dp, shape = CardShape) }
                    }
                }
            } }
        }
        // الرأس ثابت، والصفحة تذوب تحته
        if (sheet != null) SheetBar(sheet, top + headerHeight, head!!.base.first()) { under }
        else if (flood != null) FloodBar(flood, top + headerHeight, below, screen) { under }
        else Box(Modifier.fillMaxWidth().height(top + headerHeight + 14.dp).veil(14.dp) { under })
        OnHead(rich) { Header(
            Modifier.statusBarsPadding().height(headerHeight).padding(horizontal = 18.dp),
            name = s.user?.name ?: "", network = s.network?.name ?: "",
            dark = c.dark, face = board?.open != true, alerts = load.data?.unread ?: 0, showAlerts = s.can("alerts.view", "dashboard.view"),
            onAlerts = { nav.navigate(AlertsR) }, onProfile = { nav.navigate(SettingsR) },
            onMode = { night, from -> app.looks.mode(s.modeFor(night), night, from) },
        ) {
            if (wide) {
                Adaptive(focus?.enabled, adapt)
                RoundIcon(Lucide.Search, onSearch, label = "بحث")
            }
        } }
    } }
    val shown = pop
    val data = load.data
    if (shown != null && data != null) {
        DashPopSheet(shown, data, x, xState.value.error, { xLoader.refresh() }, currency, { s.can(it) }, { r -> nav.navigate(r) }) { pop = null }
    }
}

/** [dark]: وضع الصفحة نفسها، فالرأس الملوّن داكن في الوضعين. و[face] كرة أول حرف من الاسم */
@Composable
private fun Header(
    modifier: Modifier,
    name: String, network: String, dark: Boolean, face: Boolean, alerts: Int, showAlerts: Boolean, onAlerts: () -> Unit, onProfile: () -> Unit,
    onMode: (night: Boolean, from: Offset) -> Unit,
    more: @Composable () -> Unit,
) {
    val c = Theme.c
    // زر القائمة يأخذ مكان الكرة في الهاتف، فيبقى للاسم متسعه. والاسم نفسه يفتح الإعدادات مثلها
    val ball = face && (LocalMenuButton.current == null || pageWiderThan(440.dp))
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MenuButton()
        if (ball) {
            Initial(name.ifBlank { "M" }, 46.dp, Modifier.clip(CircleShape).pressable(onClick = onProfile))
            Spacer(Modifier.width(11.dp))
        }
        Column(if (ball) Modifier.weight(1f) else Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).pressable(onClick = onProfile).padding(horizontal = 3.dp)) {
            Text(Fmt.greeting(), style = Theme.t.label, color = c.textDim, maxLines = 1)
            // يصغر الاسم في الهاتف الضيق بدل أن يُقطع
            Text(
                name.ifBlank { network }, style = Theme.t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = Theme.t.title.fontSize),
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            more()
            if (showAlerts) RoundIcon(Lucide.Bell, onAlerts, badge = alerts, label = "التنبيهات")
            DayNight(dark, onChange = onMode)
        }
    }
}

private val FinderHeight = 46.dp

/** البحث بعرض الشاشة، وبجانبه ترتيب اللوحة */
@Composable
private fun Finder(onSearch: () -> Unit, adaptive: Boolean?, onAdaptive: () -> Unit) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().height(FinderHeight), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).fillMaxHeight().glass(ChipShape, Pane.Round).clip(ChipShape).pressable(scaleTo = 0.98f, onClick = onSearch).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Search, null, tint = c.textDim, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(10.dp))
            Text("بحث", style = Theme.t.body, color = c.textDim, maxLines = 1)
        }
        Adaptive(adaptive, onAdaptive, FinderHeight)
    }
}

/** ترتيب اللوحة حسب حالة الشبكة. لا شيء في خادم أقدم لا يعرفه */
@Composable
private fun Adaptive(on: Boolean?, onClick: () -> Unit, size: Dp = 44.dp) {
    if (on == null) return
    RoundIcon(
        Lucide.LayoutDashboard, onClick, tint = if (on) Theme.c.primary else Theme.c.text, size = size,
        label = if (on) "استعادة ترتيبي الثابت" else "ترتيب حسب حالة الشبكة",
    )
}

private fun LazyListScope.dashboard(
    d: Dashboard, x: DashDetails?, currency: String, reports: Boolean, quick: List<Module>, down: Boolean, chart: Dp,
    open: (DashPop, Any) -> Unit, go: (Any) -> Unit,
) {
    val k = d.kpi
    val speed = x?.let { it.rx + it.tx }
    item(key = "pulse") { Pulse(d, x, chart) { open(DashPop.Online, SessionsR()) } }
    if (quick.isNotEmpty()) {
        item(key = "quick") {
            val tint = Theme.c.primary
            Box(Modifier.padding(top = 4.dp, bottom = 2.dp)) { ActionGrid(quick.map { m -> Act(m.label, m.icon, tint) { go(m.route) } }) }
        }
    }
    if (down) {
        item(key = "down") { Down(d.routers.filter { !it.online }, k.routersTotal - k.routersOnline, onOne = { go(RouterR(it)) }) { open(DashPop.Routers, RoutersR()) } }
    }
    item(key = "numbers") {
        val tiles = buildList {
            if (speed != null) Fmt.rate(speed).let { (v, u) -> add(Number("السرعة", v, u) { open(DashPop.Traffic, ControlR) }) }
            if (k.financial) add(Number("مبيعات اليوم", Fmt.amount(k.salesToday), currency) { open(DashPop.Money, SalesR()) })
            add(Number("كروت متاحة", Fmt.int(k.cardsAvailable), onClick = cardsClick(CardsR(status = "new", title = "الكروت المتاحة"), x != null, open, go)))
            if (k.routersTotal > 0) {
                add(Number("أجهزة تعمل", Fmt.int(k.routersOnline), "من ${Fmt.int(k.routersTotal)}", if (k.routersOnline < k.routersTotal) Theme.c.danger else null) { open(DashPop.Routers, RoutersR()) })
            }
        }
        Grid(tiles, columns = if (pageWiderThan(600.dp)) 4 else 2, fill = true) { n, m -> NumberTile(n, m) }
    }
    if (d.routers.isNotEmpty()) {
        item(key = "routers") { Routers(d.routers, onAll = { go(RoutersR()) }, onHead = { open(DashPop.Routers, RoutersR()) }) { go(RouterR(it)) } }
    }
    rest(d, x, currency, reports, open, go)
}

/** ما بعد الأجهزة، مشترك بين التصاميم: الكروت والمشتركون والمالية والتنبيهات */
private fun LazyListScope.rest(d: Dashboard, x: DashDetails?, currency: String, reports: Boolean, open: (DashPop, Any) -> Unit, go: (Any) -> Unit) {
    val k = d.kpi
    item(key = "cards") {
        Cards(k, onAll = { go(CardsR()) }) { route -> cardsClick(route, x != null, open, go) }
    }
    if (k.subsTotal > 0) {
        item(key = "subs") { Subscribers(d, onAll = { open(DashPop.Subs, SubscribersR()) }) { go(SubscribersR(it)) } }
    }
    if (k.financial) {
        item(key = "money") { Money(d, currency, onReports = if (reports) ({ go(ReportsR) }) else null) { open(DashPop.Money, SalesR()) } }
    }
    if (d.alerts.isNotEmpty()) {
        item(key = "alerts") { Alerts(d.alerts.take(4)) { go(AlertsR) } }
    }
}

/** بطاقة كروت: تفتح نافذة الكروت حين تتوفر التفاصيل، وإلا قائمتها المصفّاة */
private fun cardsClick(route: Any?, details: Boolean, open: (DashPop, Any) -> Unit, go: (Any) -> Unit): (() -> Unit)? = when {
    details -> { { open(DashPop.Cards, route ?: CardsR()) } }
    route != null -> { { go(route) } }
    else -> null
}

/** سطر حالة الشبكة فوق البطاقات: أجهزة منقطعة أو ضغط على السعة، مع روابط المتابعة */
@Composable
private fun FocusNotice(f: DashFocus, paths: Boolean, tasks: Boolean, go: (Any) -> Unit) {
    val c = Theme.c
    val incident = f.state == "incident"
    val tone = if (incident) c.danger else c.warning
    Glass(Modifier.fillMaxWidth(), shape = SmallShape, tint = tone) {
        Row(verticalAlignment = Alignment.Top) {
            IconOrb(if (incident) Lucide.TriangleAlert else Lucide.Gauge, tone)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${if (incident) "أجهزة منقطعة" else "ضغط على السعة"} · ${Fmt.int(f.count)}", style = Theme.t.bodyStrong, color = c.text)
                if (f.names.isNotEmpty()) {
                    Text(f.names.dots(), style = Theme.t.label, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                val affected = f.affected
                if (incident && affected != null) {
                    Text("اشتراكات مرتبطة بالأجهزة المنقطعة · ${Fmt.int(affected)}", style = Theme.t.caption, color = c.textDim)
                }
                if (paths || (incident && tasks)) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (paths) ActionChip("مسارات الشبكة", Lucide.Waypoints, { go(MetroR(lab = !incident)) })
                        if (incident && tasks) ActionChip("مهام الصيانة", Lucide.Wrench, { go(TasksR) })
                    }
                }
            }
        }
    }
}

/** البطاقة الكبيرة: المتصلون الآن، ورسم آخر 24 ساعة أو آخر ساعة أو السرعة */
@Composable
private fun Pulse(d: Dashboard, x: DashDetails?, chart: Dp, onClick: () -> Unit) {
    val c = Theme.c
    val k = d.kpi
    val online by animateIntAsState(k.online, tween(1100), label = "online")
    var view by rememberSaveable { mutableIntStateOf(0) }
    val live = x?.live.orEmpty()
    val views = remember(d.online24.size > 1, live.size > 1) { pulseViews(d.online24.size > 1, live.size > 1) }
    val now = views.getOrNull(view) ?: views.firstOrNull()
    Glass(Modifier.fillMaxWidth(), onClick = onClick, shape = HeroShape, padding = PaddingValues(0.dp)) {
        Column(Modifier.padding(start = 21.dp, end = 21.dp, top = 15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("المتصلون الآن", style = Theme.t.body, color = c.textDim)
                Spacer(Modifier.width(6.dp))
                StatusDot(c.live, pulse = true, size = 7.dp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                FitText(Fmt.int(online), Theme.t.hero.copy(fontSize = 80.sp, lineHeight = 92.sp), c.text, Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp), horizontalAlignment = Alignment.End) {
                    Side("هوتسبوت", k.onlineHotspot)
                    Side("PPPoE", k.onlinePpp)
                }
            }
        }
        if (now == null) {
            Spacer(Modifier.height(18.dp))
            return@Glass
        }
        if (views.size > 1) {
            Spacer(Modifier.height(8.dp))
            Segmented(views.map { it.label }, views.indexOf(now), { view = it }, Modifier.padding(horizontal = 18.dp), height = 38.dp)
        }
        Spacer(Modifier.height(6.dp))
        val clock = Fmt.now().toLocalTime()
        val hm = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.US) }
        PulseChart(
            values = when (now) {
                PulseView.Day -> d.online24.map { it.value }
                PulseView.Hour -> live.map { it.online.toDouble() }
                PulseView.Speed -> live.map { (it.rx + it.tx).toDouble() }
            },
            labels = if (now == PulseView.Day) d.online24.map { if (':' in it.hour) it.hour else "${it.hour}:00" } else live.map { clock.minusMinutes(it.ago.toLong()).format(hm) },
            height = chart, key = now,
        ) { v -> if (now == PulseView.Speed) Fmt.rate(v.toLong()).let { (n, u) -> Fmt.ltr("$n $u") } else Fmt.int(v) }
        Spacer(Modifier.height(10.dp))
    }
}

internal enum class PulseView(val label: String) { Day("24 ساعة"), Hour("آخر ساعة"), Speed("السرعة") }

internal fun pulseViews(day: Boolean, live: Boolean) = buildList {
    if (day) add(PulseView.Day)
    if (live) {
        add(PulseView.Hour)
        add(PulseView.Speed)
    }
}

@Composable
internal fun Side(label: String, value: Int) = Side(label, Fmt.int(value))

@Composable
internal fun Side(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Theme.t.body, color = Theme.c.textDim, maxLines = 1)
        Spacer(Modifier.width(6.dp))
        Text(value, style = Theme.t.bodyStrong.copy(fontWeight = FontWeight.Bold), color = Theme.c.text, maxLines = 1)
    }
}

/** أجهزة توقفت: اسمها ومتى، وزر يفتح صفحتها */
@Composable
private fun Down(list: List<RouterRow>, count: Int, onOne: (Long) -> Unit, onAll: () -> Unit) {
    val c = Theme.c
    val one = list.first().takeIf { count == 1 }
    Glass(Modifier.fillMaxWidth(), shape = SmallShape, padding = PaddingValues(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.CircleAlert, null, tint = c.danger, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stoppedTitle(one, count),
                    style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stoppedNote(one, list),
                    style = Theme.t.label, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            val shape = RoundedCornerShape(16.dp)
            Box(
                Modifier.heightIn(min = 44.dp).glass(shape, Pane.Lit, tint = if (c.dark) c.danger else Color.Unspecified).clip(shape).pressable { if (one != null) onOne(one.id) else onAll() }.padding(horizontal = 15.dp),
                contentAlignment = Alignment.Center,
            ) { Text(if (one != null) "فحص الجهاز" else "عرض الأجهزة", style = Theme.t.bodyStrong, color = c.danger, maxLines = 1) }
        }
    }
}

internal fun stoppedTitle(one: RouterRow?, count: Int) = if (one != null) "${if (one.name.startsWith("جهاز")) "" else "جهاز "}${one.name} متوقف" else stopped(count)

internal fun stoppedNote(one: RouterRow?, list: List<RouterRow>) = if (one != null) one.lastSeen?.let { Fmt.ago(it) } ?: "غير متصل" else list.map { it.name }.dots()

private fun stopped(n: Int) = when {
    n == 2 -> "جهازان متوقفان"
    n in 3..10 -> "$n أجهزة متوقفة"
    else -> "$n جهازاً متوقفاً"
}

private class Number(val label: String, val value: String, val unit: String = "", val color: Color? = null, val onClick: (() -> Unit)?)

@Composable
private fun NumberTile(n: Number, modifier: Modifier) {
    val c = Theme.c
    Glass(modifier, onClick = n.onClick, shape = SmallShape, padding = PaddingValues(horizontal = 17.dp, vertical = 12.dp)) {
        Text(n.label, style = Theme.t.body, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(1.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            FitText(n.value, Theme.t.number, c.text, Modifier.weight(1f, fill = false).alignByBaseline())
            if (n.unit.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Text(n.unit, style = Theme.t.body.copy(fontWeight = FontWeight.Medium), color = n.color ?: c.textDim, maxLines = 1, modifier = Modifier.alignByBaseline())
            }
        }
    }
}

/** عنوان داخل بطاقته، ورابط في طرفه */
@Composable
internal fun Head(title: String, modifier: Modifier = Modifier, link: String? = null, onLink: () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = Theme.t.heading, color = Theme.c.text, modifier = Modifier.weight(1f))
        if (link != null) {
            Text(
                link, style = Theme.t.bodyStrong, color = Theme.c.primary,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).pressable(onClick = onLink).padding(horizontal = 9.dp, vertical = 5.dp),
            )
        }
    }
}

/** أجهزة MikroTik: المتوقفة أولاً، ثم عدد المتصلين على كل جهاز */
@Composable
private fun Routers(list: List<RouterRow>, onAll: () -> Unit, onHead: () -> Unit, onClick: (Long) -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 6.dp)) {
        Row(Modifier.clip(RoundedCornerShape(18.dp)).pressable(onClick = onHead)) {
            Head("أجهزة MikroTik", Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp), "الكل", onAll)
        }
        list.forEachIndexed { i, r ->
            if (i > 0) Box(Modifier.padding(start = 66.dp, end = 10.dp).fillMaxWidth().height(1.dp).background(c.stroke))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).pressable { onClick(r.id) }.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconOrb(Lucide.Router, if (r.online) c.primary else c.danger, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (r.online) (r.cpu?.let { "المعالج ${Fmt.percent(it)}" } ?: "يعمل") else (r.lastSeen?.let { "متوقف ${Fmt.ago(it)}" } ?: "متوقف"),
                        style = Theme.t.label, color = if (!r.online || (r.cpu ?: 0) > 80) c.danger else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (r.online) {
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(Fmt.int(r.hotspot + r.ppp), style = Theme.t.title, color = c.text, maxLines = 1)
                        Text("متصل", style = Theme.t.caption, color = c.textDim, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** الكروت: أربعة أرقام بينها خطوط، وكل رقم يفتح كروته */
@Composable
private fun Cards(k: Kpi, onAll: () -> Unit, onClick: (Any?) -> (() -> Unit)?) {
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 10.dp)) {
        Head("الكروت", Modifier.padding(start = 10.dp, end = 4.dp), "الكل", onAll)
        Spacer(Modifier.height(6.dp))
        Numbers(
            listOf(
                Number("متاحة", Fmt.int(k.cardsAvailable), onClick = onClick(CardsR(status = "new", title = "الكروت المتاحة"))),
                Number("نشطة", Fmt.int(k.cardsActive), onClick = onClick(CardsR(status = "active", title = "الكروت النشطة"))),
                Number("مباعة", Fmt.int(k.cardsSold), onClick = onClick(CardsR(status = "sold", title = "الكروت المباعة"))),
                Number("فُعّلت اليوم", Fmt.int(k.activatedToday), onClick = onClick(null)),
            ),
        )
    }
}

/** أرقام متجاورة بينها خطوط رفيعة */
@Composable
private fun Numbers(list: List<Number>) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        list.forEachIndexed { i, n ->
            if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 8.dp).background(c.stroke))
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).then(n.onClick?.let { Modifier.pressable(onClick = it) } ?: Modifier)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (n.color != null) {
                        StatusDot(n.color, size = 7.dp)
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        n.label, style = Theme.t.label, color = c.textDim, maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = Theme.t.label.fontSize, stepSize = 0.5.sp),
                    )
                }
                FitText(n.value, Theme.t.number, c.text)
            }
        }
    }
}

@Composable
private fun Subscribers(d: Dashboard, onAll: () -> Unit, onState: (String?) -> Unit) {
    val c = Theme.c
    val k = d.kpi
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 10.dp)) {
        Row(Modifier.clip(RoundedCornerShape(20.dp)).pressable(onClick = onAll).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("المشتركون", style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                FitText(Fmt.int(k.subsTotal), Theme.t.number, c.text)
                Text("إجمالي المشتركين", style = Theme.t.caption, color = c.textDim)
            }
        }
        Spacer(Modifier.height(6.dp))
        // شريط تناسبي للحالات
        val parts = listOf(k.subsActive to c.success, k.subsExpiring to c.warning, k.subsExpired to c.danger).filter { it.first > 0 }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(9.dp).clip(ChipShape).background(c.track), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            parts.forEach { (v, col) -> Box(Modifier.weight(v.toFloat()).fillMaxHeight().background(c.mark(col))) }
        }
        Spacer(Modifier.height(10.dp))
        Numbers(
            listOf(
                Number("فعّال", Fmt.int(k.subsActive), color = c.success) { onState("active") },
                Number("ينتهي قريباً", Fmt.int(k.subsExpiring), color = c.warning) { onState("expiring") },
                Number("منتهي", Fmt.int(k.subsExpired), color = c.danger) { onState("expired") },
            ),
        )
    }
}

@Composable
private fun Money(d: Dashboard, currency: String, onReports: (() -> Unit)?, onSales: () -> Unit) {
    val c = Theme.c
    val k = d.kpi
    Glass(Modifier.fillMaxWidth(), onClick = onSales, padding = PaddingValues(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 16.dp)) {
        Head("المالية", link = if (onReports != null) "التقارير" else null) { onReports?.invoke() }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.padding(end = 6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("المبيعات اليوم", style = Theme.t.label, color = c.textDim)
                    FitText(Fmt.money(k.salesToday, currency), Theme.t.number, c.text)
                }
                Column(Modifier.weight(1f)) {
                    Text("المقبوض اليوم", style = Theme.t.label, color = c.textDim)
                    FitText(Fmt.money(k.collectedToday, currency), Theme.t.number, c.success)
                }
            }
            if (k.debts > 0) {
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp), Pane.Round, tint = c.violet, shade = false).padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.HandCoins, null, tint = c.violet, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(9.dp))
                    Text("ديون مستحقة", style = Theme.t.label, color = c.text, modifier = Modifier.weight(1f))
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
                    color = c.primary, height = 124.dp, format = { Fmt.shortMoney(it, currency) },
                )
            }
        }
    }
}

@Composable
private fun Alerts(list: List<AlertRow>, onClick: () -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 6.dp)) {
        Head("آخر التنبيهات", Modifier.padding(start = 10.dp, end = 4.dp), "الكل", onClick)
        list.forEachIndexed { i, a ->
            val tint = Status.level(c, a.level)
            if (i > 0) Box(Modifier.padding(start = 62.dp, end = 10.dp).fillMaxWidth().height(1.dp).background(c.stroke))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).pressable(onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconOrb(
                    when (a.level) {
                        "danger" -> Lucide.TriangleAlert
                        "warning" -> Lucide.CircleAlert
                        "success" -> Lucide.CircleCheck
                        else -> Lucide.Info
                    }, tint, size = 40.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.title, style = Theme.t.bodyStrong, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    a.message?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
                Spacer(Modifier.width(8.dp))
                Text(Fmt.ago(a.createdAt), style = Theme.t.caption, color = c.textDim)
                if (!a.read) {
                    Spacer(Modifier.width(6.dp))
                    StatusDot(c.primary, size = 6.dp)
                }
            }
        }
    }
}
