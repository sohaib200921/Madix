package com.madixnexus.android.ui

import android.app.Activity
import androidx.activity.BackEventCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.madixnexus.android.core.push.pushOwner
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.data.AlertRow
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.NoticeHost
import com.madixnexus.android.ui.components.NoticeKind
import com.madixnexus.android.ui.components.NoticeState
import com.madixnexus.android.ui.nav.AboutR
import com.madixnexus.android.ui.nav.AccountFormR
import com.madixnexus.android.ui.nav.AccountR
import com.madixnexus.android.ui.nav.AccountsR
import com.madixnexus.android.ui.nav.AdFormR
import com.madixnexus.android.ui.nav.AlertsR
import com.madixnexus.android.ui.nav.AreasR
import com.madixnexus.android.ui.nav.AssistantR
import com.madixnexus.android.ui.nav.AuditR
import com.madixnexus.android.ui.nav.BackupsR
import com.madixnexus.android.ui.nav.BatchR
import com.madixnexus.android.ui.nav.BatchesR
import com.madixnexus.android.ui.nav.BillingR
import com.madixnexus.android.ui.nav.BillsR
import com.madixnexus.android.ui.nav.CableCheckR
import com.madixnexus.android.ui.nav.CableTestR
import com.madixnexus.android.ui.nav.CablesR
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.CardsR
import com.madixnexus.android.ui.nav.CategoriesR
import com.madixnexus.android.ui.nav.CategoryFormR
import com.madixnexus.android.ui.nav.ChatR
import com.madixnexus.android.ui.nav.CommissionsR
import com.madixnexus.android.ui.nav.ControlR
import com.madixnexus.android.ui.nav.DesignsR
import com.madixnexus.android.ui.nav.DeviceLoginsR
import com.madixnexus.android.ui.nav.DistributorFormR
import com.madixnexus.android.ui.nav.DistributorR
import com.madixnexus.android.ui.nav.DistributorsR
import com.madixnexus.android.ui.nav.EmployeeFormR
import com.madixnexus.android.ui.nav.EmployeesR
import com.madixnexus.android.ui.nav.ExpensesR
import com.madixnexus.android.ui.nav.FieldR
import com.madixnexus.android.ui.nav.FieldTaskR
import com.madixnexus.android.ui.nav.FilterR
import com.madixnexus.android.ui.nav.GenerateR
import com.madixnexus.android.ui.nav.HistoryR
import com.madixnexus.android.ui.nav.HotspotAdsR
import com.madixnexus.android.ui.nav.HotspotR
import com.madixnexus.android.ui.nav.ImportR
import com.madixnexus.android.ui.nav.InboxR
import com.madixnexus.android.ui.nav.InventoryItemR
import com.madixnexus.android.ui.nav.InventoryMovesR
import com.madixnexus.android.ui.nav.InventoryR
import com.madixnexus.android.ui.nav.InventoryUnitR
import com.madixnexus.android.ui.nav.InventoryUnitsR
import com.madixnexus.android.ui.nav.InvoiceR
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.nav.JobsR
import com.madixnexus.android.ui.nav.LineFormR
import com.madixnexus.android.ui.nav.LineR
import com.madixnexus.android.ui.nav.LinesR
import com.madixnexus.android.ui.nav.LinkFormR
import com.madixnexus.android.ui.nav.LinkR
import com.madixnexus.android.ui.nav.LinksR
import com.madixnexus.android.ui.nav.LoginLogR
import com.madixnexus.android.ui.nav.LoginPageR
import com.madixnexus.android.ui.nav.LookupR
import com.madixnexus.android.ui.nav.MainR
import com.madixnexus.android.ui.nav.MapR
import com.madixnexus.android.ui.nav.MetroR
import com.madixnexus.android.ui.nav.ModuleSettingsR
import com.madixnexus.android.ui.nav.MonitorR
import com.madixnexus.android.ui.nav.NetDevicesR
import com.madixnexus.android.ui.nav.NetworksR
import com.madixnexus.android.ui.nav.NewSaleR
import com.madixnexus.android.ui.nav.NotifyR
import com.madixnexus.android.ui.nav.OperationsR
import com.madixnexus.android.ui.nav.OutageFormR
import com.madixnexus.android.ui.nav.OutageR
import com.madixnexus.android.ui.nav.OutageSettingsR
import com.madixnexus.android.ui.nav.OutagesR
import com.madixnexus.android.ui.nav.PageFileR
import com.madixnexus.android.ui.nav.PagePickR
import com.madixnexus.android.ui.nav.PasskeysR
import com.madixnexus.android.ui.nav.PlanFormR
import com.madixnexus.android.ui.nav.PlansR
import com.madixnexus.android.ui.nav.PowerDetailR
import com.madixnexus.android.ui.nav.PowerR
import com.madixnexus.android.ui.nav.PrintR
import com.madixnexus.android.ui.nav.RadiusR
import com.madixnexus.android.ui.nav.ReportsR
import com.madixnexus.android.ui.nav.RouterConnectR
import com.madixnexus.android.ui.nav.RouterFormR
import com.madixnexus.android.ui.nav.RouterR
import com.madixnexus.android.ui.nav.RouterTabR
import com.madixnexus.android.ui.nav.RoutersR
import com.madixnexus.android.ui.nav.SaleR
import com.madixnexus.android.ui.nav.SalesR
import com.madixnexus.android.ui.nav.SearchR
import com.madixnexus.android.ui.nav.SecurityR
import com.madixnexus.android.ui.nav.ServerR
import com.madixnexus.android.ui.nav.SessionsR
import com.madixnexus.android.ui.nav.SettingsR
import com.madixnexus.android.ui.nav.ShortenerR
import com.madixnexus.android.ui.nav.SiteFormR
import com.madixnexus.android.ui.nav.SiteR
import com.madixnexus.android.ui.nav.SitesR
import com.madixnexus.android.ui.nav.SmartImportR
import com.madixnexus.android.ui.nav.SmsLogR
import com.madixnexus.android.ui.nav.SmsMessageR
import com.madixnexus.android.ui.nav.SmsR
import com.madixnexus.android.ui.nav.SmsSettingsR
import com.madixnexus.android.ui.nav.SubscriberFormR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.nav.SubscribersR
import com.madixnexus.android.ui.nav.SupportR
import com.madixnexus.android.ui.nav.SystemSettingsR
import com.madixnexus.android.ui.nav.TaskFormR
import com.madixnexus.android.ui.nav.TaskR
import com.madixnexus.android.ui.nav.TasksR
import com.madixnexus.android.ui.nav.TelegramLinksR
import com.madixnexus.android.ui.nav.TelegramR
import com.madixnexus.android.ui.nav.TemplateR
import com.madixnexus.android.ui.nav.TicketR
import com.madixnexus.android.ui.nav.TransferR
import com.madixnexus.android.ui.nav.TunnelsR
import com.madixnexus.android.ui.nav.UsageR
import com.madixnexus.android.ui.nav.WhatIfR
import com.madixnexus.android.ui.nav.WidgetsR
import com.madixnexus.android.ui.nav.YearReviewR
import com.madixnexus.android.ui.notify.Landing
import com.madixnexus.android.ui.notify.Notices
import com.madixnexus.android.ui.notify.NotifyScreen
import com.madixnexus.android.ui.notify.PushInvite
import com.madixnexus.android.ui.opening.IntroScreen
import com.madixnexus.android.ui.opening.OpeningStage
import com.madixnexus.android.ui.screens.admin.AuditScreen
import com.madixnexus.android.ui.screens.admin.EmployeeFormScreen
import com.madixnexus.android.ui.screens.admin.EmployeesScreen
import com.madixnexus.android.ui.screens.admin.JobScreen
import com.madixnexus.android.ui.screens.admin.JobsScreen
import com.madixnexus.android.ui.screens.admin.ServerScreen
import com.madixnexus.android.ui.screens.admin.TelegramLinksScreen
import com.madixnexus.android.ui.screens.admin.TelegramScreen
import com.madixnexus.android.ui.screens.assistant.AssistantScreen
import com.madixnexus.android.ui.screens.assistant.SearchScreen
import com.madixnexus.android.ui.screens.auth.LockScreen
import com.madixnexus.android.ui.screens.auth.LoginScreen
import com.madixnexus.android.ui.screens.cards.AccountFormScreen
import com.madixnexus.android.ui.screens.cards.AccountsScreen
import com.madixnexus.android.ui.screens.cards.BatchScreen
import com.madixnexus.android.ui.screens.cards.BatchesScreen
import com.madixnexus.android.ui.screens.cards.CardScreen
import com.madixnexus.android.ui.screens.cards.CardsScreen
import com.madixnexus.android.ui.screens.cards.CategoriesScreen
import com.madixnexus.android.ui.screens.cards.CategoryFormScreen
import com.madixnexus.android.ui.screens.cards.GenerateScreen
import com.madixnexus.android.ui.screens.cards.ImportScreen
import com.madixnexus.android.ui.screens.cards.LookupScreen
import com.madixnexus.android.ui.screens.cards.MonitorScreen
import com.madixnexus.android.ui.screens.cards.PrintScreen
import com.madixnexus.android.ui.screens.cards.ShortenerScreen
import com.madixnexus.android.ui.screens.cards.TemplateScreen
import com.madixnexus.android.ui.screens.designs.DesignsScreen
import com.madixnexus.android.ui.screens.designs.TrialPill
import com.madixnexus.android.ui.screens.hotspot.AdFormScreen
import com.madixnexus.android.ui.screens.hotspot.HotspotAdsScreen
import com.madixnexus.android.ui.screens.hotspot.HotspotScreen
import com.madixnexus.android.ui.screens.hotspot.LoginLogScreen
import com.madixnexus.android.ui.screens.hotspot.LoginPageScreen
import com.madixnexus.android.ui.screens.hotspot.PageFileScreen
import com.madixnexus.android.ui.screens.hotspot.PagePickScreen
import com.madixnexus.android.ui.screens.network.CableCheckScreen
import com.madixnexus.android.ui.screens.network.CableTestScreen
import com.madixnexus.android.ui.screens.network.CablesScreen
import com.madixnexus.android.ui.screens.network.ControlScreen
import com.madixnexus.android.ui.screens.network.DeviceLoginsScreen
import com.madixnexus.android.ui.screens.network.FilterScreen
import com.madixnexus.android.ui.screens.network.HistoryScreen
import com.madixnexus.android.ui.screens.network.LineFormScreen
import com.madixnexus.android.ui.screens.network.LineScreen
import com.madixnexus.android.ui.screens.network.LinesScreen
import com.madixnexus.android.ui.screens.network.LinkFormScreen
import com.madixnexus.android.ui.screens.network.LinkScreen
import com.madixnexus.android.ui.screens.network.LinksScreen
import com.madixnexus.android.ui.screens.network.MapScreen
import com.madixnexus.android.ui.screens.network.MetroScreen
import com.madixnexus.android.ui.screens.network.NetDevicesScreen
import com.madixnexus.android.ui.screens.network.OutageFormScreen
import com.madixnexus.android.ui.screens.network.OutageScreen
import com.madixnexus.android.ui.screens.network.OutagesScreen
import com.madixnexus.android.ui.screens.network.PowerDetailScreen
import com.madixnexus.android.ui.screens.network.PowerScreen
import com.madixnexus.android.ui.screens.network.RadiusScreen
import com.madixnexus.android.ui.screens.network.RouterConnectScreen
import com.madixnexus.android.ui.screens.network.RouterFormScreen
import com.madixnexus.android.ui.screens.network.RouterScreen
import com.madixnexus.android.ui.screens.network.RouterTabScreen
import com.madixnexus.android.ui.screens.network.RoutersScreen
import com.madixnexus.android.ui.screens.network.SessionsScreen
import com.madixnexus.android.ui.screens.network.SiteFormScreen
import com.madixnexus.android.ui.screens.network.SiteScreen
import com.madixnexus.android.ui.screens.network.SitesScreen
import com.madixnexus.android.ui.screens.network.TunnelsScreen
import com.madixnexus.android.ui.screens.network.UsageScreen
import com.madixnexus.android.ui.screens.ops.AlertsScreen
import com.madixnexus.android.ui.screens.ops.BillsScreen
import com.madixnexus.android.ui.screens.ops.ExpensesScreen
import com.madixnexus.android.ui.screens.ops.FieldScreen
import com.madixnexus.android.ui.screens.ops.FieldTaskScreen
import com.madixnexus.android.ui.screens.ops.InventoryItemScreen
import com.madixnexus.android.ui.screens.ops.InventoryMovesScreen
import com.madixnexus.android.ui.screens.ops.InventoryScreen
import com.madixnexus.android.ui.screens.ops.InventoryUnitScreen
import com.madixnexus.android.ui.screens.ops.InventoryUnitsScreen
import com.madixnexus.android.ui.screens.ops.OperationsScreen
import com.madixnexus.android.ui.screens.ops.ReportsScreen
import com.madixnexus.android.ui.screens.ops.SmsLogScreen
import com.madixnexus.android.ui.screens.ops.SmsMessageScreen
import com.madixnexus.android.ui.screens.ops.SmsScreen
import com.madixnexus.android.ui.screens.ops.SmsSettingsScreen
import com.madixnexus.android.ui.screens.ops.TaskFormScreen
import com.madixnexus.android.ui.screens.ops.TaskScreen
import com.madixnexus.android.ui.screens.ops.TasksScreen
import com.madixnexus.android.ui.screens.ops.WhatIfScreen
import com.madixnexus.android.ui.screens.ops.YearReviewScreen
import com.madixnexus.android.ui.screens.ops.alertTarget
import com.madixnexus.android.ui.screens.ops.visitCount
import com.madixnexus.android.ui.screens.platform.BillingScreen
import com.madixnexus.android.ui.screens.platform.BlockedScreen
import com.madixnexus.android.ui.screens.platform.ChatScreen
import com.madixnexus.android.ui.screens.platform.InboxScreen
import com.madixnexus.android.ui.screens.platform.InvoiceScreen
import com.madixnexus.android.ui.screens.platform.SupportScreen
import com.madixnexus.android.ui.screens.platform.TicketScreen
import com.madixnexus.android.ui.screens.platform.TransferScreen
import com.madixnexus.android.ui.screens.sales.CommissionsScreen
import com.madixnexus.android.ui.screens.sales.DistributorFormScreen
import com.madixnexus.android.ui.screens.sales.DistributorScreen
import com.madixnexus.android.ui.screens.sales.DistributorsScreen
import com.madixnexus.android.ui.screens.sales.NewSaleScreen
import com.madixnexus.android.ui.screens.sales.SaleScreen
import com.madixnexus.android.ui.screens.sales.SalesScreen
import com.madixnexus.android.ui.screens.settings.AboutScreen
import com.madixnexus.android.ui.screens.settings.AccountScreen
import com.madixnexus.android.ui.screens.settings.BackupsScreen
import com.madixnexus.android.ui.screens.settings.ModuleSettingsScreen
import com.madixnexus.android.ui.screens.settings.NetworksScreen
import com.madixnexus.android.ui.screens.settings.OutageSettingsScreen
import com.madixnexus.android.ui.screens.settings.PasskeysScreen
import com.madixnexus.android.ui.screens.settings.SecurityScreen
import com.madixnexus.android.ui.screens.settings.SettingsScreen
import com.madixnexus.android.ui.screens.settings.SystemSettingsScreen
import com.madixnexus.android.ui.screens.subs.AreasScreen
import com.madixnexus.android.ui.screens.subs.PlanFormScreen
import com.madixnexus.android.ui.screens.subs.PlansScreen
import com.madixnexus.android.ui.screens.subs.SmartImportScreen
import com.madixnexus.android.ui.screens.subs.SubscriberFormScreen
import com.madixnexus.android.ui.screens.subs.SubscriberScreen
import com.madixnexus.android.ui.screens.subs.SubscribersScreen
import com.madixnexus.android.ui.shell.MainShell
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.widget.WidgetsScreen
import kotlinx.coroutines.launch

private enum class Stage { Intro, Login, Lock, Main }

/** جذر الواجهة: الدخول، أو القفل، أو التطبيق */
@Composable
fun MadixRoot() {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val notice = remember { NoticeState() }
    val stage = when {
        !s.signedIn -> if (s.intro) Stage.Intro else Stage.Login
        app.lock.locked -> Stage.Lock
        else -> Stage.Main
    }

    LaunchedEffect(Unit) {
        app.expired.collect { notice.show("انتهت الجلسة، سجّل الدخول من جديد.", NoticeKind.Info) }
    }
    LaunchedEffect(Unit) {
        app.field.sent.collect { n -> notice.show("وصلت الخادم ${visitCount(n)}.") }
    }

    // لون أيقونات شريطي الحالة والتنقل يتبع الثيم، ومعه شاشتا الدخول والقفل
    val view = LocalView.current
    val dark = Theme.c.dark
    val deep = app.looks.deepTop && !app.looks.covered && !app.opening.playing
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark && !deep
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(LocalNotice provides notice) {
        // خلفية واحدة للتطبيق كله: الصفحات شفافة فوقها وتتبدل وهي ثابتة. وما يصل من تنبيهات وقت الإقلاع يظهر بعده
        Backdrop(above = { if (!app.opening.playing) NoticeHost(notice) }) {
            OpeningStage(app.opening) { Stages(stage, s) }
        }
    }
}

/** الشاشة الحالية: التعريف أول مرة، ثم الدخول أو القفل أو التطبيق */
@Composable
private fun Stages(stage: Stage, s: Session) {
    val app = LocalApp.current
    AnimatedContent(
        targetState = stage,
        transitionSpec = { (fadeIn(tween(360, delayMillis = OUT)) + scaleIn(tween(420, delayMillis = OUT, easing = Smooth), initialScale = 0.97f)) togetherWith fadeOut(tween(OUT)) },
        label = "stage",
    ) { st ->
        when (st) {
            Stage.Intro -> {
                val shown by remember { derivedStateOf { app.opening.revealed } }
                LaunchedEffect(shown) { if (shown) app.session.introShown() }
                IntroScreen(shown) { app.scope.launch { app.session.introDone() } }
            }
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
}

/** تختفي الصفحة القديمة في [OUT] ثم تظهر الجديدة: الصفحات شفافة فوق خلفية واحدة، فلا يُقرأ نصّان فوق بعضهما */
private const val OUT = 90
private const val DUR = 380

/** منحنى الحركة المؤكَّد في Material 3: انطلاق سريع وتمهّل طويل ناعم قبل التوقف */
private val Smooth = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun appear() = fadeIn(tween(DUR - OUT - 60, delayMillis = OUT, easing = LinearEasing))
private fun vanish() = fadeOut(tween(OUT, easing = LinearEasing))

/** فتح صفحة: تدخل الجديدة من جهة القراءة بانزلاق قصير، والسابقة تنزاح قليلاً وتختفي قبلها. الرجوع عكسها */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter() =
    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(DUR, easing = Smooth), initialOffset = { it / 8 }) + appear()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exit() =
    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(DUR, easing = Smooth), targetOffset = { it / 12 }) + vanish()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter() =
    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(DUR, easing = Smooth), initialOffset = { it / 12 }) + appear()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit() =
    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(DUR, easing = Smooth), targetOffset = { it / 8 }) + vanish()

/**
 * سحب الرجوع (Predictive back): الصفحة تتبع الإصبع إلى جهة السحب وتبهت، ثم تظهر السابقة مكانها.
 * [edge] حافة الشاشة التي بدأ منها السحب.
 */
private fun backExit(edge: Int) =
    slideOutHorizontally(tween(DUR, easing = LinearEasing)) { w -> if (edge == BackEventCompat.EDGE_LEFT) w / 3 else -w / 3 } +
        fadeOut(tween(DUR / 2, easing = LinearEasing))

private fun backEnter(edge: Int) =
    slideInHorizontally(tween(DUR, easing = LinearEasing)) { w -> if (edge == BackEventCompat.EDGE_LEFT) -w / 12 else w / 12 } +
        fadeIn(tween(DUR / 2, delayMillis = DUR / 2, easing = LinearEasing))

@Composable
private fun MainNav() {
    val nav = rememberNavController()
    CompositionLocalProvider(LocalNav provides nav) {
        Box(Modifier.fillMaxSize()) {
            Pages(nav)
            Arrivals(nav)
            PushInvite()
            // المكتبة نفسها فيها إنهاء التجربة والاعتماد
            val here by nav.currentBackStackEntryAsState()
            TrialPill(here?.destination?.hasRoute<DesignsR>() == false)
        }
    }
}

/** ما فُتح من إشعار أو بطاقة على الشاشة الرئيسية، إن كان لهذا الحساب */
@Composable
private fun Arrivals(nav: NavHostController) {
    val app = LocalApp.current
    LaunchedEffect(nav) {
        app.landing.collect { to ->
            if (to == null) return@collect
            app.landing.value = null
            val s = app.session.current
            if (to.owner != s.pushOwner()) return@collect
            val item = to.item
            if (item?.kind == "alert") app.scope.launch { app.push.read(item.id, to.owner) }
            nav.navigate(landingRoute(to, s) ?: return@collect) { launchSingleTop = true }
        }
    }
}

/** صفحة الإشعار: مصدره نفسه، وإلا فصفحة التنبيهات */
internal fun landingRoute(to: Landing, s: Session): Any? = when (to.page) {
    Notices.PAGE_PUSH -> NotifyR
    Notices.PAGE_ALERTS -> AlertsR
    Notices.PAGE_SESSIONS -> SessionsR()
    Notices.PAGE_SALES -> SalesR()
    Notices.PAGE_ROUTERS -> RoutersR()
    else -> to.item?.let { i ->
        when (i.kind) {
            "sale" -> SaleR(i.id)
            "test" -> NotifyR
            else -> alertTarget(AlertRow(id = i.id, type = i.type, level = i.level, routerId = i.routerId, ref = i.ref), s) ?: AlertsR
        }
    }
}

@Composable
private fun Pages(nav: NavHostController) {
    NavHost(
        navController = nav,
        startDestination = MainR,
        enterTransition = { enter() },
        exitTransition = { exit() },
        popEnterTransition = { popEnter() },
        popExitTransition = { popExit() },
        predictivePopEnterTransition = { edge -> backEnter(edge) },
        predictivePopExitTransition = { edge -> backExit(edge) },
    ) {
        composable<MainR> { MainShell() }

        composable<RoutersR> { val r = it.toRoute<RoutersR>(); RoutersScreen(r.area, r.title) }
        composable<RouterR> { RouterScreen(it.toRoute<RouterR>().id) }
        composable<RouterFormR> { it.toRoute<RouterFormR>().let { r -> RouterFormScreen(r.id, r.host, r.name, r.lat, r.lng) } }
        composable<RouterConnectR> { RouterConnectScreen(it.toRoute<RouterConnectR>().id) }
        composable<RouterTabR> { it.toRoute<RouterTabR>().let { r -> RouterTabScreen(r.id, r.tab, r.name) } }
        composable<SessionsR> { SessionsScreen(it.toRoute<SessionsR>().router) }
        composable<HistoryR> { HistoryScreen(it.toRoute<HistoryR>().q) }
        composable<MapR> { MapScreen(it.toRoute<MapR>().focus) }
        composable<SitesR> { SitesScreen() }
        composable<SiteR> { SiteScreen(it.toRoute<SiteR>().id) }
        composable<SiteFormR> { it.toRoute<SiteFormR>().let { r -> SiteFormScreen(r.id, r.lat, r.lng) } }
        composable<TunnelsR> { TunnelsScreen() }
        composable<CablesR> { CablesScreen(it.toRoute<CablesR>().router) }
        composable<CableTestR> { it.toRoute<CableTestR>().let { r -> CableTestScreen(r.router, r.port, r.name) } }
        composable<CableCheckR> { CableCheckScreen(it.toRoute<CableCheckR>().id) }
        composable<PowerR> { PowerScreen() }
        composable<PowerDetailR> { PowerDetailScreen(it.toRoute<PowerDetailR>().id) }
        composable<OutagesR> { OutagesScreen() }
        composable<OutageR> { OutageScreen(it.toRoute<OutageR>().id) }
        composable<OutageFormR> { OutageFormScreen(it.toRoute<OutageFormR>().id) }
        composable<UsageR> { UsageScreen() }
        composable<NetDevicesR> { NetDevicesScreen() }
        composable<ControlR> { ControlScreen() }
        composable<LinesR> { LinesScreen() }
        composable<LineR> { LineScreen(it.toRoute<LineR>().id) }
        composable<LineFormR> { LineFormScreen(it.toRoute<LineFormR>().id) }
        composable<LinksR> { LinksScreen() }
        composable<LinkR> { LinkScreen(it.toRoute<LinkR>().id) }
        composable<LinkFormR> { LinkFormScreen(it.toRoute<LinkFormR>().id) }
        composable<RadiusR> { RadiusScreen() }
        composable<FilterR> { FilterScreen() }
        composable<DeviceLoginsR> { DeviceLoginsScreen(it.toRoute<DeviceLoginsR>().f) }
        composable<MetroR> { MetroScreen(it.toRoute<MetroR>().lab) }
        composable<OperationsR> { OperationsScreen(it.toRoute<OperationsR>().tab) }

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
        composable<PageFileR> { PageFileScreen(it.toRoute<PageFileR>().path) }
        composable<PagePickR> { PagePickScreen() }

        composable<SubscribersR> { val r = it.toRoute<SubscribersR>(); SubscribersScreen(r.state, r.plan, r.area, r.title) }
        composable<SubscriberR> { SubscriberScreen(it.toRoute<SubscriberR>().id) }
        composable<SubscriberFormR> { SubscriberFormScreen(it.toRoute<SubscriberFormR>().id) }
        composable<SmartImportR> { SmartImportScreen() }
        composable<PlansR> { PlansScreen() }
        composable<PlanFormR> { PlanFormScreen(it.toRoute<PlanFormR>().id) }
        composable<AreasR> { AreasScreen() }

        composable<SalesR> { SalesScreen(distributor = it.toRoute<SalesR>().distributor) }
        composable<SaleR> { SaleScreen(it.toRoute<SaleR>().id) }
        composable<NewSaleR> { val r = it.toRoute<NewSaleR>(); NewSaleScreen(r.distributor, r.category, r.ids, r.filter) }
        composable<DistributorsR> { DistributorsScreen() }
        composable<DistributorR> { DistributorScreen(it.toRoute<DistributorR>().id) }
        composable<DistributorFormR> { DistributorFormScreen(it.toRoute<DistributorFormR>().id) }
        composable<CommissionsR> { CommissionsScreen(it.toRoute<CommissionsR>().month) }

        composable<ReportsR> { ReportsScreen() }
        composable<YearReviewR> { YearReviewScreen(it.toRoute<YearReviewR>().year) }
        composable<AlertsR> { AlertsScreen() }
        composable<TasksR> { TasksScreen() }
        composable<FieldR> { FieldScreen() }
        composable<FieldTaskR> { FieldTaskScreen(it.toRoute<FieldTaskR>().id) }
        composable<TaskR> { TaskScreen(it.toRoute<TaskR>().id) }
        composable<TaskFormR> { val r = it.toRoute<TaskFormR>(); TaskFormScreen(r.id, r.router, r.site, r.subscriber) }
        composable<ExpensesR> { ExpensesScreen() }
        composable<BillsR> { BillsScreen() }
        composable<WhatIfR> { WhatIfScreen() }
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
        composable<DesignsR> { DesignsScreen() }
        composable<AccountR> { AccountScreen() }
        composable<SecurityR> { SecurityScreen() }
        composable<NotifyR> { NotifyScreen() }
        composable<WidgetsR> { WidgetsScreen() }
        composable<PasskeysR> { PasskeysScreen() }
        composable<NetworksR> { NetworksScreen() }
        composable<AboutR> { AboutScreen() }
    }
}
