package com.madixnexus.android.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.GenerateR
import com.madixnexus.android.ui.nav.LookupR
import com.madixnexus.android.ui.nav.NewSaleR
import com.madixnexus.android.ui.nav.SearchR
import com.madixnexus.android.ui.nav.SubscriberFormR
import com.madixnexus.android.ui.nav.TaskFormR
import com.madixnexus.android.ui.screens.cards.CardsScreen
import com.madixnexus.android.ui.screens.home.HomeScreen
import com.madixnexus.android.ui.screens.more.MoreScreen
import com.madixnexus.android.ui.screens.network.NetworkScreen
import com.madixnexus.android.ui.screens.sales.SalesScreen
import com.madixnexus.android.ui.screens.subs.SubscribersScreen
import com.madixnexus.android.ui.theme.Theme

/** التبويبات الظاهرة حسب صلاحيات الموظف: أول ثلاثة متاحة ثم "المزيد" */
fun tabsFor(s: Session): List<Tab> = buildList {
    if (s.can("dashboard.view")) add(Tab.Home)
    if (s.can("routers.view", "sessions.view")) add(Tab.Network)
    if (s.can("cards.view", "cards.monitor")) add(Tab.Cards)
    if (s.can("subscribers.view")) add(Tab.Subscribers)
    if (s.can("sales.view")) add(Tab.Sales)
}.take(3) + Tab.More

@Composable
fun MainShell() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val tabs = remember(s.user) { tabsFor(s) }
    var tabName by rememberSaveable { mutableStateOf(tabs.first().name) }
    val tab = tabs.firstOrNull { it.name == tabName } ?: tabs.first()
    var orb by remember { mutableStateOf(false) }
    val holder = rememberSaveableStateHolder()
    val dock = remember { DockControl() }
    val c = Theme.c

    BackHandler(enabled = tab != tabs.first() && !orb) { tabName = tabs.first().name }

    val actions = remember(s.user) {
        buildList {
            if (s.can("sales.create")) add(QuickAction("بيع", Lucide.ShoppingCart, c.success) { nav.navigate(NewSaleR()) })
            if (s.can("check.use", "cards.view")) add(QuickAction("فحص كرت", Lucide.ScanLine, c.accent) { nav.navigate(LookupR()) })
            if (s.can("cards.generate")) add(QuickAction("توليد", Lucide.WandSparkles, c.violet) { nav.navigate(GenerateR()) })
            if (s.can("subscribers.manage")) add(QuickAction("مشترك", Lucide.UserPlus, c.primary) { nav.navigate(SubscriberFormR()) })
            if (s.can("maintenance.manage")) add(QuickAction("مهمة", Lucide.Wrench, c.warning) { nav.navigate(TaskFormR()) })
            add(QuickAction("بحث", Lucide.Search, c.info) { nav.navigate(SearchR) })
        }
    }

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalDock provides dock) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(260, delayMillis = 60)) togetherWith fadeOut(tween(160)) },
                label = "tab",
            ) { t ->
                holder.SaveableStateProvider(t.name) {
                    when (t) {
                        Tab.Home -> HomeScreen()
                        Tab.Network -> NetworkScreen()
                        Tab.Cards -> CardsScreen(root = true)
                        Tab.Subscribers -> SubscribersScreen(root = true)
                        Tab.Sales -> SalesScreen(root = true)
                        Tab.More -> MoreScreen(tabs)
                    }
                }
            }
        }
        QuickActions(orb && !dock.hidden, actions) { orb = false }
        AnimatedVisibility(
            !dock.hidden, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 500f)) { it } + fadeIn(),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
        ) {
            Dock(
                tabs = tabs, selected = tab,
                onSelect = { tabName = it.name; orb = false },
                orbOpen = orb, onOrb = { orb = !orb },
            )
        }
    }
}
