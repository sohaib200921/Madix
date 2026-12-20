package com.madixnexus.desktop.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.NoticeHost
import com.madixnexus.desktop.ui.components.NoticeKind
import com.madixnexus.desktop.ui.components.NoticeState
import com.madixnexus.desktop.ui.nav.*
import com.madixnexus.desktop.ui.screens.admin.AuditScreen
import com.madixnexus.desktop.ui.screens.admin.EmployeeFormScreen
import com.madixnexus.desktop.ui.screens.admin.EmployeesScreen
import com.madixnexus.desktop.ui.screens.admin.JobScreen
import com.madixnexus.desktop.ui.screens.admin.JobsScreen
import com.madixnexus.desktop.ui.screens.admin.ServerScreen
import com.madixnexus.desktop.ui.screens.admin.TelegramLinksScreen
import com.madixnexus.desktop.ui.screens.admin.TelegramScreen
import com.madixnexus.desktop.ui.screens.assistant.AssistantScreen
import com.madixnexus.desktop.ui.screens.assistant.SearchScreen
import com.madixnexus.desktop.ui.screens.auth.LockScreen
import com.madixnexus.desktop.ui.screens.auth.LoginScreen
import com.madixnexus.desktop.ui.screens.cards.AccountFormScreen
import com.madixnexus.desktop.ui.screens.cards.AccountsScreen
import com.madixnexus.desktop.ui.screens.cards.BatchScreen
import com.madixnexus.desktop.ui.screens.cards.BatchesScreen
import com.madixnexus.desktop.ui.screens.cards.CardScreen
import com.madixnexus.desktop.ui.screens.cards.CardsScreen
import com.madixnexus.desktop.ui.screens.cards.CategoriesScreen
import com.madixnexus.desktop.ui.screens.cards.CategoryFormScreen
import com.madixnexus.desktop.ui.screens.cards.GenerateScreen
import com.madixnexus.desktop.ui.screens.cards.ImportScreen
import com.madixnexus.desktop.ui.screens.cards.LookupScreen
import com.madixnexus.desktop.ui.screens.cards.MonitorScreen
import com.madixnexus.desktop.ui.screens.cards.PrintScreen
import com.madixnexus.desktop.ui.screens.cards.ShortenerScreen
import com.madixnexus.desktop.ui.screens.cards.TemplateScreen
import com.madixnexus.desktop.ui.screens.home.HomeScreen
import com.madixnexus.desktop.ui.screens.hotspot.AdFormScreen
import com.madixnexus.desktop.ui.screens.hotspot.HotspotAdsScreen
import com.madixnexus.desktop.ui.screens.hotspot.HotspotScreen
import com.madixnexus.desktop.ui.screens.hotspot.LoginLogScreen
import com.madixnexus.desktop.ui.screens.hotspot.LoginPageScreen
import com.madixnexus.desktop.ui.screens.network.CableCheckScreen
import com.madixnexus.desktop.ui.screens.network.CableTestScreen
import com.madixnexus.desktop.ui.screens.network.CablesScreen
import com.madixnexus.desktop.ui.screens.network.ControlScreen
import com.madixnexus.desktop.ui.screens.network.DeviceLoginsScreen
import com.madixnexus.desktop.ui.screens.network.FilterScreen
import com.madixnexus.desktop.ui.screens.network.HistoryScreen
import com.madixnexus.desktop.ui.screens.network.LineFormScreen
import com.madixnexus.desktop.ui.screens.network.LineScreen
import com.madixnexus.desktop.ui.screens.network.LinesScreen
import com.madixnexus.desktop.ui.screens.network.LinkFormScreen
import com.madixnexus.desktop.ui.screens.network.LinkScreen
import com.madixnexus.desktop.ui.screens.network.LinksScreen
import com.madixnexus.desktop.ui.screens.network.MapScreen
import com.madixnexus.desktop.ui.screens.network.MetroScreen
import com.madixnexus.desktop.ui.screens.network.NetDevicesScreen
import com.madixnexus.desktop.ui.screens.network.OutageFormScreen
import com.madixnexus.desktop.ui.screens.network.OutageScreen
import com.madixnexus.desktop.ui.screens.network.OutagesScreen
import com.madixnexus.desktop.ui.screens.network.PowerDetailScreen
import com.madixnexus.desktop.ui.screens.network.PowerScreen
import com.madixnexus.desktop.ui.screens.network.RadiusScreen
import com.madixnexus.desktop.ui.screens.network.RouterConnectScreen
import com.madixnexus.desktop.ui.screens.network.RouterFormScreen
import com.madixnexus.desktop.ui.screens.network.RouterScreen
import com.madixnexus.desktop.ui.screens.network.RouterTabScreen
import com.madixnexus.desktop.ui.screens.network.RoutersScreen
import com.madixnexus.desktop.ui.screens.network.SessionsScreen
import com.madixnexus.desktop.ui.screens.network.SiteFormScreen
import com.madixnexus.desktop.ui.screens.network.SiteScreen
import com.madixnexus.desktop.ui.screens.network.SitesScreen
import com.madixnexus.desktop.ui.screens.network.TunnelsScreen
import com.madixnexus.desktop.ui.screens.network.UsageScreen
import com.madixnexus.desktop.ui.screens.ops.AlertsScreen
import com.madixnexus.desktop.ui.screens.ops.BillsScreen
import com.madixnexus.desktop.ui.screens.ops.ExpensesScreen
import com.madixnexus.desktop.ui.screens.ops.InventoryItemScreen
import com.madixnexus.desktop.ui.screens.ops.InventoryMovesScreen
import com.madixnexus.desktop.ui.screens.ops.InventoryScreen
import com.madixnexus.desktop.ui.screens.ops.InventoryUnitScreen
import com.madixnexus.desktop.ui.screens.ops.InventoryUnitsScreen
import com.madixnexus.desktop.ui.screens.ops.OperationsScreen
import com.madixnexus.desktop.ui.screens.ops.ReportsScreen
import com.madixnexus.desktop.ui.screens.ops.SmsLogScreen
import com.madixnexus.desktop.ui.screens.ops.SmsMessageScreen
import com.madixnexus.desktop.ui.screens.ops.SmsScreen
import com.madixnexus.desktop.ui.screens.ops.SmsSettingsScreen
import com.madixnexus.desktop.ui.screens.ops.TaskFormScreen
import com.madixnexus.desktop.ui.screens.ops.TaskScreen
import com.madixnexus.desktop.ui.screens.ops.TasksScreen
import com.madixnexus.desktop.ui.screens.ops.WhatIfScreen
import com.madixnexus.desktop.ui.screens.ops.YearReviewScreen
import com.madixnexus.desktop.ui.screens.platform.BillingScreen
import com.madixnexus.desktop.ui.screens.platform.BlockedScreen
import com.madixnexus.desktop.ui.screens.platform.ChatScreen
import com.madixnexus.desktop.ui.screens.platform.InboxScreen
import com.madixnexus.desktop.ui.screens.platform.InvoiceScreen
import com.madixnexus.desktop.ui.screens.platform.SupportScreen
import com.madixnexus.desktop.ui.screens.platform.TicketScreen
import com.madixnexus.desktop.ui.screens.platform.TransferScreen
import com.madixnexus.desktop.ui.screens.sales.CommissionsScreen
import com.madixnexus.desktop.ui.screens.sales.DistributorFormScreen
import com.madixnexus.desktop.ui.screens.sales.DistributorScreen
import com.madixnexus.desktop.ui.screens.sales.DistributorsScreen
import com.madixnexus.desktop.ui.screens.sales.NewSaleScreen
import com.madixnexus.desktop.ui.screens.sales.SaleScreen
import com.madixnexus.desktop.ui.screens.sales.SalesScreen
import com.madixnexus.desktop.ui.screens.settings.AboutScreen
import com.madixnexus.desktop.ui.screens.settings.AccountScreen
import com.madixnexus.desktop.ui.screens.settings.BackupsScreen
import com.madixnexus.desktop.ui.screens.settings.ModuleSettingsScreen
import com.madixnexus.desktop.ui.screens.settings.NetworksScreen
import com.madixnexus.desktop.ui.screens.settings.OutageSettingsScreen
import com.madixnexus.desktop.ui.screens.settings.SecurityScreen
import com.madixnexus.desktop.ui.screens.settings.SettingsScreen
import com.madixnexus.desktop.ui.screens.settings.SystemSettingsScreen
import com.madixnexus.desktop.ui.screens.subs.AreasScreen
import com.madixnexus.desktop.ui.screens.subs.PlanFormScreen
import com.madixnexus.desktop.ui.screens.subs.PlansScreen
import com.madixnexus.desktop.ui.screens.subs.SubscriberFormScreen
import com.madixnexus.desktop.ui.screens.subs.SubscriberScreen
import com.madixnexus.desktop.ui.screens.subs.SubscribersScreen
import com.madixnexus.desktop.ui.shell.DesktopShell
import com.madixnexus.desktop.ui.shell.desktopNav
import com.madixnexus.desktop.ui.shell.startRoute

private enum class Stage { Login, Lock, Main }

/** جذر الواجهة: الدخول، أو القفل، أو التطبيق */
@Composable
fun MadixRoot() {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val notice = remember { NoticeState() }
    val stage = when {
        !s.signedIn -> Stage.Login
        app.lock.locked -> Stage.Lock
        else -> Stage.Main
    }

    LaunchedEffect(Unit) {
        app.expired.collect { notice.show("انتهت الجلسة، سجّل الدخول من جديد.", NoticeKind.Info) }
    }

    CompositionLocalProvider(LocalNotice provides notice) {
        Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = { (fadeIn(tween(420)) + scaleIn(tween(420), initialScale = 0.97f)) togetherWith fadeOut(tween(220)) },
                label = "stage",
            ) { st ->
                when (st) {
                    Stage.Login -> LoginScreen()
                    Stage.Lock -> LockScreen()
                    // إعادة بناء التنقل عند تبديل الشبكة أو المستخدم كي لا تبقى بيانات قديمة
                    Stage.Main -> key(s.tenant, s.user?.id) { MainNav() }
                }
            }
            // توقف الحساب كله على المنصة يغطي التطبيق، وتبقى التنبيهات فوقه
            val blocked by app.platform.blocked.collectAsState()
            AnimatedContent(
                targetState = blocked,
                transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(220)) },
                contentKey = { it != null },
                label = "blocked",
            ) { b -> if (b != null) BlockedScreen(b) }
            NoticeHost(notice)
        }
    }
}

/**
 * الانتقال بين الصفحات على الكمبيوتر: تلاشٍ سريع مع انزياح خفيف، أنعم للعين من انزلاق الصفحة كاملة
 * في نافذة عريضة، والقائمة الجانبية ثابتة لا تتحرك.
 */
private const val DUR = 220
private val Smooth = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter() =
    fadeIn(tween(DUR, delayMillis = 40, easing = Smooth)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(DUR, easing = Smooth), initialOffset = { it / 40 })

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exit() = fadeOut(tween(DUR / 2))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter() =
    fadeIn(tween(DUR, delayMillis = 40, easing = Smooth)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(DUR, easing = Smooth), initialOffset = { it / 40 })

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit() = fadeOut(tween(DUR / 2))

@Composable
private fun MainNav() {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val nav = rememberNavController()
    val groups = remember(s.user, s.features) { desktopNav(s) }
    // أول صفحة تُحدَّد مرة عند الدخول؛ تغيّر الصلاحيات بعدها يحدّث القائمة ولا يعيد بناء التنقل
    val start = remember { startRoute(groups) }
    CompositionLocalProvider(LocalNav provides nav) {
        DesktopShell(nav, groups) {
            NavHost(
                navController = nav,
                startDestination = start,
                enterTransition = { enter() },
                exitTransition = { exit() },
                popEnterTransition = { popEnter() },
                popExitTransition = { popExit() },
            ) {
                composable<MainR> { HomeScreen() }

                composable<RoutersR> { val r = it.toRoute<RoutersR>(); RoutersScreen(r.area, r.title) }
                composable<RouterR> { RouterScreen(it.toRoute<RouterR>().id) }
                composable<RouterFormR> { it.toRoute<RouterFormR>().let { r -> RouterFormScreen(r.id, r.host, r.name) } }
                composable<RouterConnectR> { RouterConnectScreen(it.toRoute<RouterConnectR>().id) }
                composable<RouterTabR> { it.toRoute<RouterTabR>().let { r -> RouterTabScreen(r.id, r.tab, r.name) } }
                composable<SessionsR> { SessionsScreen(it.toRoute<SessionsR>().router) }
                composable<HistoryR> { HistoryScreen(it.toRoute<HistoryR>().q) }
                composable<MapR> { MapScreen(it.toRoute<MapR>().focus) }
                composable<SitesR> { SitesScreen() }
                composable<SiteR> { SiteScreen(it.toRoute<SiteR>().id) }
                composable<SiteFormR> { SiteFormScreen(it.toRoute<SiteFormR>().id) }
                composable<TunnelsR> { TunnelsScreen() }
                composable<CablesR> { CablesScreen(it.toRoute<CablesR>().router) }
                composable<CableTestR> { it.toRoute<CableTestR>().let { r -> CableTestScreen(r.router, r.port, r.name) } }
                composable<CableCheckR> { CableCheckScreen(it.toRoute<CableCheckR>().id) }
                composable<PowerR> { PowerScreen() }
                composable<ControlR> { ControlScreen() }
                composable<LinesR> { LinesScreen() }
                composable<LineR> { LineScreen(it.toRoute<LineR>().id) }
                composable<LineFormR> { LineFormScreen(it.toRoute<LineFormR>().id) }
                composable<LinksR> { LinksScreen() }
                composable<LinkR> { LinkScreen(it.toRoute<LinkR>().id) }
                composable<LinkFormR> { LinkFormScreen(it.toRoute<LinkFormR>().id) }
                composable<RadiusR> { RadiusScreen() }
                composable<FilterR> { FilterScreen() }
                composable<MetroR> { MetroScreen(it.toRoute<MetroR>().lab) }
                composable<OperationsR> { OperationsScreen(it.toRoute<OperationsR>().tab) }
                composable<BillsR> { BillsScreen() }
                composable<DeviceLoginsR> { DeviceLoginsScreen(it.toRoute<DeviceLoginsR>().f) }
                composable<PowerDetailR> { PowerDetailScreen(it.toRoute<PowerDetailR>().id) }
                composable<OutagesR> { OutagesScreen() }
                composable<OutageR> { OutageScreen(it.toRoute<OutageR>().id) }
                composable<OutageFormR> { OutageFormScreen(it.toRoute<OutageFormR>().id) }
                composable<UsageR> { UsageScreen() }
                composable<NetDevicesR> { NetDevicesScreen() }

                composable<CardsR> { val r = it.toRoute<CardsR>(); CardsScreen(batch = r.batch, status = r.status, category = r.category, title = r.title) }
                composable<CardR> { CardScreen(it.toRoute<CardR>().id) }
                composable<LookupR> { LookupScreen(it.toRoute<LookupR>().q) }
                composable<GenerateR> { GenerateScreen(it.toRoute<GenerateR>().category) }
                composable<MonitorR> { MonitorScreen() }
                composable<BatchesR> { BatchesScreen() }
                composable<BatchR> { BatchScreen(it.toRoute<BatchR>().id) }
                composable<CategoriesR> { CategoriesScreen() }
                composable<CategoryFormR> { CategoryFormScreen(it.toRoute<CategoryFormR>().id) }
                composable<AccountsR> { AccountsScreen() }
                composable<AccountFormR> { AccountFormScreen(it.toRoute<AccountFormR>().id) }
                composable<PrintR> { val r = it.toRoute<PrintR>(); PrintScreen(batch = r.batch, category = r.category, sale = r.sale, ids = r.ids, filter = r.filter, title = r.title) }
                composable<TemplateR> { TemplateScreen(it.toRoute<TemplateR>().id) }
                composable<ImportR> { ImportScreen() }
                composable<ShortenerR> { ShortenerScreen(it.toRoute<ShortenerR>().batch) }
                composable<ModuleSettingsR> { ModuleSettingsScreen(it.toRoute<ModuleSettingsR>().module) }

                composable<HotspotR> { HotspotScreen() }
                composable<LoginLogR> { val r = it.toRoute<LoginLogR>(); LoginLogScreen(r.result, r.reason, r.router, r.q) }
                composable<HotspotAdsR> { HotspotAdsScreen() }
                composable<AdFormR> { AdFormScreen(it.toRoute<AdFormR>().id) }
                composable<LoginPageR> { LoginPageScreen() }

                composable<SubscribersR> { val r = it.toRoute<SubscribersR>(); SubscribersScreen(r.state, r.plan, r.area, r.title) }
                composable<SubscriberR> { SubscriberScreen(it.toRoute<SubscriberR>().id) }
                composable<SubscriberFormR> { SubscriberFormScreen(it.toRoute<SubscriberFormR>().id) }
                composable<PlansR> { PlansScreen() }
                composable<PlanFormR> { PlanFormScreen(it.toRoute<PlanFormR>().id) }
                composable<AreasR> { AreasScreen() }

                composable<SalesR> { SalesScreen(distributor = it.toRoute<SalesR>().distributor) }
                composable<SaleR> { SaleScreen(it.toRoute<SaleR>().id) }
                composable<NewSaleR> { val r = it.toRoute<NewSaleR>(); NewSaleScreen(r.distributor, r.category, r.ids, r.filter) }
                composable<DistributorsR> { DistributorsScreen() }
                composable<CommissionsR> { CommissionsScreen(it.toRoute<CommissionsR>().month) }
                composable<WhatIfR> { WhatIfScreen() }
                composable<DistributorR> { DistributorScreen(it.toRoute<DistributorR>().id) }
                composable<DistributorFormR> { DistributorFormScreen(it.toRoute<DistributorFormR>().id) }

                composable<ReportsR> { ReportsScreen() }
                composable<YearReviewR> { YearReviewScreen(it.toRoute<YearReviewR>().year) }
                composable<AlertsR> { AlertsScreen() }
                composable<TasksR> { TasksScreen() }
                composable<TaskR> { TaskScreen(it.toRoute<TaskR>().id) }
                composable<TaskFormR> { val r = it.toRoute<TaskFormR>(); TaskFormScreen(r.id, r.router, r.site, r.subscriber) }
                composable<ExpensesR> { ExpensesScreen() }
                composable<InventoryR> { InventoryScreen() }
                composable<InventoryItemR> { InventoryItemScreen(it.toRoute<InventoryItemR>().id) }
                composable<InventoryUnitsR> { val r = it.toRoute<InventoryUnitsR>(); InventoryUnitsScreen(r.item, r.status) }
                composable<InventoryUnitR> { InventoryUnitScreen(it.toRoute<InventoryUnitR>().id) }
                composable<InventoryMovesR> { InventoryMovesScreen(it.toRoute<InventoryMovesR>().item) }
                composable<SmsR> { SmsScreen(it.toRoute<SmsR>().text) }
                composable<SmsLogR> { SmsLogScreen() }
                composable<SmsMessageR> { SmsMessageScreen(it.toRoute<SmsMessageR>().id) }
                composable<SmsSettingsR> { SmsSettingsScreen() }
                composable<EmployeesR> { EmployeesScreen() }
                composable<EmployeeFormR> { EmployeeFormScreen(it.toRoute<EmployeeFormR>().id) }
                composable<AuditR> { AuditScreen() }
                composable<JobsR> { JobsScreen() }
                composable<JobR> { JobScreen(it.toRoute<JobR>().id) }
                composable<TelegramR> { TelegramScreen() }
                composable<TelegramLinksR> { TelegramLinksScreen() }
                composable<OutageSettingsR> { OutageSettingsScreen() }
                composable<SystemSettingsR> { SystemSettingsScreen(it.toRoute<SystemSettingsR>().section) }
                composable<BackupsR> { BackupsScreen() }
                composable<ServerR> { ServerScreen() }
                composable<AssistantR> { AssistantScreen() }
                composable<SearchR> { SearchScreen() }

                composable<InboxR> { InboxScreen(it.toRoute<InboxR>().f) }
                composable<ChatR> { ChatScreen(it.toRoute<ChatR>().id) }
                composable<SupportR> { SupportScreen() }
                composable<TicketR> { TicketScreen(it.toRoute<TicketR>().id) }
                composable<BillingR> { BillingScreen() }
                composable<TransferR> { TransferScreen(it.toRoute<TransferR>().plan) }
                composable<InvoiceR> { InvoiceScreen(it.toRoute<InvoiceR>().id) }

                composable<SettingsR> { SettingsScreen() }
                composable<AccountR> { AccountScreen() }
                composable<SecurityR> { SecurityScreen() }
                composable<NetworksR> { NetworksScreen() }
                composable<AboutR> { AboutScreen() }
            }
        }
    }
}
