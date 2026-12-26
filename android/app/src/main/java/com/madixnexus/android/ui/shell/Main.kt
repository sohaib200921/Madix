package com.madixnexus.android.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.store.MenuStyle
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.data.with
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.LocalStill
import com.madixnexus.android.ui.components.LocalMenuButton
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.hazy
import com.madixnexus.android.ui.components.rememberBehind
import com.madixnexus.android.ui.components.seenThrough
import com.madixnexus.android.ui.nav.SettingsR
import com.madixnexus.android.ui.screens.cards.CardsScreen
import com.madixnexus.android.ui.screens.home.HomeScreen
import com.madixnexus.android.ui.screens.more.MoreScreen
import com.madixnexus.android.ui.screens.network.NetworkScreen
import com.madixnexus.android.ui.screens.sales.SalesScreen
import com.madixnexus.android.ui.screens.subs.SubscribersScreen
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.launch

/** التبويبات الظاهرة حسب صلاحيات الموظف: أول ثلاثة متاحة ثم "المزيد" */
fun tabsFor(s: Session): List<Tab> = buildList {
    if (s.can("dashboard.view")) add(Tab.Home)
    if (s.can("routers.view", "sessions.view")) add(Tab.Network)
    if (s.can("cards.view", "cards.monitor")) add(Tab.Cards)
    if (s.can("subscribers.view")) add(Tab.Subscribers)
    if (s.can("sales.view")) add(Tab.Sales)
}.take(3) + Tab.More

@Composable
private fun TabPage(tab: Tab, tabs: List<Tab>) = when (tab) {
    Tab.Home -> HomeScreen()
    Tab.Network -> NetworkScreen()
    Tab.Cards -> CardsScreen(root = true)
    Tab.Subscribers -> SubscribersScreen(root = true)
    Tab.Sales -> SalesScreen(root = true)
    Tab.More -> MoreScreen(tabs)
}

/**
 * الواجهة نفسها ساكنة لمعاينة تصميم: صفحة [tab] وشريطها. ومع القائمة الجانبية يُعرض آخر تبويب قائمةً مفتوحة فوق أول صفحة.
 * لا تُلمس: من يعرضها يغطيها.
 */
@Composable
fun ShellStill(tab: Tab, tabs: List<Tab>, menu: Boolean) {
    val open = menu && tab == Tab.More && tabs.size > 1
    val page = if (open) tabs.first() else tab
    val dock = remember { DockControl() }
    val behind = rememberBehind()
    val density = LocalDensity.current
    val s by LocalApp.current.session.state.collectAsState()
    CompositionLocalProvider(LocalStill provides true, LocalMenuButton provides {}.takeIf { menu && s.menuButton }) {
        Box(Modifier.fillMaxSize().hazy(bare = true) { if (open) 1f else 0f }) {
            CompositionLocalProvider(LocalDock provides dock) {
                Box(Modifier.fillMaxSize().seenThrough(behind)) { key(page) { TabPage(page, tabs) } }
            }
            DockVeil(dock.height)
            Dock(
                tabs, page, {}, orbOpen = false, onOrb = {}, menu = menu, behind = behind,
                modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { dock.height = with(density) { it.height.toDp() } },
            )
        }
        if (open) SideMenu(remember { DrawerState(DrawerValue.Open) }, tabs, page, onOpen = {}, onClose = {}, onSettings = {})
    }
}

@Composable
fun MainShell() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    val tabs = remember(s.user) { tabsFor(s) }
    // القائمة الجانبية بدل صفحة "المزيد" إن اختارها المستخدم، ما دام له تبويب آخر يُعرض تحتها
    val menu = s.menu == MenuStyle.Drawer && tabs.size > 1
    var tabName by rememberSaveable { mutableStateOf(tabs.first().name) }
    val tab = tabs.firstOrNull { it.name == tabName && !(menu && it == Tab.More) } ?: tabs.first()
    var orb by remember { mutableStateOf(false) }
    // لا تُحفظ حالتها: تعود مغلقة كلما رجع المستخدم إلى الواجهة الرئيسية
    val drawer = remember { DrawerState(DrawerValue.Closed) }
    val menuShown = drawer.isOpen || drawer.targetValue == DrawerValue.Open
    val holder = rememberSaveableStateHolder()
    val dock = remember { DockControl() }
    val behind = rememberBehind()
    val density = LocalDensity.current
    val c = Theme.c
    // الصفحة خلف القائمة مموّهة بقدر ما خرج منها، وخلف الاختصارات ما دامت مفتوحة
    var menuWidth by remember { mutableIntStateOf(0) }
    val menuOut = { drawer.currentOffset.let { if (menuWidth == 0 || it.isNaN()) 0f else (1f + it / menuWidth).coerceIn(0f, 1f) } }
    val quickOut = animateFloatAsState(if (orb && !dock.hidden) 1f else 0f, tween(320), label = "quick")
    // من الشريط السفلي، ومن أعلى الشاشة إن أظهر المستخدم زرها هناك
    val openMenu: () -> Unit = remember {
        {
            orb = false
            scope.launch { drawer.open() }
        }
    }

    DisposableEffect(menuShown || orb) {
        app.looks.covered = menuShown || orb
        onDispose { app.looks.covered = false }
    }

    BackHandler(enabled = tab != tabs.first() && !orb) { tabName = tabs.first().name }
    BackHandler(enabled = menuShown) { scope.launch { drawer.close() } }

    val actions = remember(s.user, s.features, s.quick, c) { quickActions(s, c) }
    var arranging by rememberSaveable { mutableStateOf(false) }

    // فتح قسم من القائمة: الصفحة تدخل والقائمة تنغلق تحتها؛ وما له تبويب يفتح تبويبه
    fun open(route: Any) {
        if (route is Tab) tabName = route.name else nav.navigate(route)
        scope.launch { drawer.close() }
    }

    ModalNavigationDrawer(
        drawerContent = {
            if (menu) SideMenu(drawer, tabs, tab, Modifier.onSizeChanged { menuWidth = it.width }, onOpen = ::open, onClose = { scope.launch { drawer.close() } }, onSettings = { open(SettingsR) })
            else Box(Modifier.width(1.dp).fillMaxHeight())
        },
        drawerState = drawer,
        gesturesEnabled = menu && menuShown,
        scrimColor = Color.Transparent,
    ) {
        Box(Modifier.fillMaxSize().hazy(bare = true, depth = menuOut)) {
            CompositionLocalProvider(LocalDock provides dock, LocalMenuButton provides openMenu.takeIf { menu && s.menuButton }) {
                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.hazy(bare = true, cover = 0.62f) { quickOut.value }.seenThrough(behind),
                    // الصفحات شفافة فوق خلفية واحدة: القديمة تختفي قبل أن تظهر الجديدة
                    transitionSpec = { fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(90)) },
                    label = "tab",
                ) { t ->
                    holder.SaveableStateProvider(t.name) {
                        TabPage(t, tabs)
                    }
                }
            }
            if (!dock.hidden) DockVeil(dock.height)
            QuickActions(
                orb && !dock.hidden, actions, dock.height, onOpen = { nav.navigate(it.route) },
                onArrange = {
                    orb = false
                    arranging = true
                },
            ) { orb = false }
            AnimatedVisibility(
                !dock.hidden, Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 500f)) { it } + fadeIn(),
                exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
            ) {
                Dock(
                    modifier = Modifier.onSizeChanged { dock.height = with(density) { it.height.toDp() } },
                    tabs = tabs, selected = tab,
                    onSelect = { t ->
                        orb = false
                        if (menu && t == Tab.More) openMenu() else tabName = t.name
                    },
                    orbOpen = orb, onOrb = { orb = !orb }, menu = menu, behind = behind,
                )
            }
        }
    }
    if (arranging) QuickSheet { arranging = false }
}
