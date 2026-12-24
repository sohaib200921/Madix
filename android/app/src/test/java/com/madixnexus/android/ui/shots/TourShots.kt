package com.madixnexus.android.ui.shots

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.map.TileStore
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.AccountBlocked
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.nav.CardFilters
import com.madixnexus.android.ui.screens.admin.AuditScreen
import com.madixnexus.android.ui.screens.admin.EmployeesScreen
import com.madixnexus.android.ui.screens.admin.JobsScreen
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
import com.madixnexus.android.ui.screens.cards.MonitorScreen
import com.madixnexus.android.ui.screens.cards.PrintScreen
import com.madixnexus.android.ui.screens.cards.ShortenerScreen
import com.madixnexus.android.ui.screens.cards.TemplateScreen
import com.madixnexus.android.ui.screens.hotspot.AdFormScreen
import com.madixnexus.android.ui.screens.hotspot.HotspotAdsScreen
import com.madixnexus.android.ui.screens.hotspot.HotspotScreen
import com.madixnexus.android.ui.screens.hotspot.LoginLogScreen
import com.madixnexus.android.ui.screens.hotspot.LoginPageScreen
import com.madixnexus.android.ui.screens.more.MoreScreen
import com.madixnexus.android.ui.screens.network.CablesScreen
import com.madixnexus.android.ui.screens.network.ControlScreen
import com.madixnexus.android.ui.screens.network.DeviceLoginsScreen
import com.madixnexus.android.ui.screens.network.FilterScreen
import com.madixnexus.android.ui.screens.network.LineFormScreen
import com.madixnexus.android.ui.screens.network.LineScreen
import com.madixnexus.android.ui.screens.network.LinesScreen
import com.madixnexus.android.ui.screens.network.LinkFormScreen
import com.madixnexus.android.ui.screens.network.LinkScreen
import com.madixnexus.android.ui.screens.network.LinksScreen
import com.madixnexus.android.ui.screens.network.LocalTiles
import com.madixnexus.android.ui.screens.network.MapScreen
import com.madixnexus.android.ui.screens.network.MetroScreen
import com.madixnexus.android.ui.screens.network.NetDevicesScreen
import com.madixnexus.android.ui.screens.network.NetworkScreen
import com.madixnexus.android.ui.screens.network.OutagesScreen
import com.madixnexus.android.ui.screens.network.PowerDetailScreen
import com.madixnexus.android.ui.screens.network.PowerScreen
import com.madixnexus.android.ui.screens.network.RadiusScreen
import com.madixnexus.android.ui.screens.network.RouterScreen
import com.madixnexus.android.ui.screens.network.RoutersScreen
import com.madixnexus.android.ui.screens.network.SessionsScreen
import com.madixnexus.android.ui.screens.network.SitesScreen
import com.madixnexus.android.ui.screens.network.TunnelsScreen
import com.madixnexus.android.ui.screens.network.UsageScreen
import com.madixnexus.android.ui.screens.ops.AlertsScreen
import com.madixnexus.android.ui.screens.ops.BillsScreen
import com.madixnexus.android.ui.screens.ops.ExpensesScreen
import com.madixnexus.android.ui.screens.ops.InventoryScreen
import com.madixnexus.android.ui.screens.ops.OperationsScreen
import com.madixnexus.android.ui.screens.ops.ReportsScreen
import com.madixnexus.android.ui.screens.ops.SmsScreen
import com.madixnexus.android.ui.screens.ops.SmsSettingsScreen
import com.madixnexus.android.ui.screens.ops.TasksScreen
import com.madixnexus.android.ui.screens.ops.WhatIfScreen
import com.madixnexus.android.ui.screens.ops.YearReviewScreen
import com.madixnexus.android.ui.screens.platform.BillingScreen
import com.madixnexus.android.ui.screens.platform.BlockedScreen
import com.madixnexus.android.ui.screens.platform.ChatScreen
import com.madixnexus.android.ui.screens.platform.InboxScreen
import com.madixnexus.android.ui.screens.platform.InvoiceScreen
import com.madixnexus.android.ui.screens.platform.SupportScreen
import com.madixnexus.android.ui.screens.platform.TicketScreen
import com.madixnexus.android.ui.screens.platform.TransferScreen
import com.madixnexus.android.ui.screens.sales.CommissionsScreen
import com.madixnexus.android.ui.screens.sales.DistributorScreen
import com.madixnexus.android.ui.screens.sales.DistributorsScreen
import com.madixnexus.android.ui.screens.sales.NewSaleScreen
import com.madixnexus.android.ui.screens.sales.SaleScreen
import com.madixnexus.android.ui.screens.sales.SalesScreen
import com.madixnexus.android.ui.screens.settings.AccountScreen
import com.madixnexus.android.ui.screens.settings.BackupsScreen
import com.madixnexus.android.ui.screens.settings.ModuleSettingsScreen
import com.madixnexus.android.ui.screens.settings.OutageSettingsScreen
import com.madixnexus.android.ui.screens.settings.SecurityScreen
import com.madixnexus.android.ui.screens.settings.SettingsScreen
import com.madixnexus.android.ui.screens.settings.SystemSettingsScreen
import com.madixnexus.android.ui.screens.subs.AreasScreen
import com.madixnexus.android.ui.screens.subs.PlansScreen
import com.madixnexus.android.ui.screens.subs.SubscriberScreen
import com.madixnexus.android.ui.screens.subs.SubscribersScreen
import com.madixnexus.android.ui.shell.MainShell
import com.madixnexus.android.ui.shell.tabsFor
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * جولة على الشاشات الرئيسية ببيانات الخادم المحلي (dev/local-server.sh)، بالفاتح والداكن.
 * تُتخطّى إن لم يكن الخادم يعمل. الصور في app/build/shots/tour/.
 * لتصوير شاشات بعينها: TOUR_ONLY=home,cards
 */
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xxhdpi", application = android.app.Application::class)
class TourShots : Tour("tour") {
    @Test fun light() = tour(ThemeMode.Light)

    @Test fun dark() = tour(ThemeMode.Dark)
}

/** الصفحة كلها حتى آخرها على أضيق هاتف (360): تعمل مع TOUR_ONLY فقط، والصور في app/build/shots/tall/ */
@Config(sdk = [35], qualifiers = "w360dp-h2600dp-hdpi", application = android.app.Application::class)
class TallShots : Tour("tall") {
    @Test fun light() = tour(ThemeMode.Light, asked = true)

    @Test fun dark() = tour(ThemeMode.Dark, asked = true)
}

/** لوح بالعرض: تعمل مع TOUR_ONLY فقط، والصور في app/build/shots/wide/ */
@Config(sdk = [35], qualifiers = "w1180dp-h820dp-hdpi", application = android.app.Application::class)
class WideShots : Tour("wide") {
    @Test fun light() = tour(ThemeMode.Light, asked = true)

    @Test fun dark() = tour(ThemeMode.Dark, asked = true)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class Tour(private val place: String) {

    @get:Rule val compose = createComposeRule()

    private lateinit var app: AppContainer

    // بلاطات الخريطة مولّدة محلياً
    private val tiles by lazy { TileStore(OkHttpClient.Builder().addInterceptor(FakeTiles).build()) }

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
    }

    private fun screens(): List<Pair<String, @Composable () -> Unit>> = listOf(
        "home" to { MainShell() },
        "dash-online" to { MainShell() },
        "dash-traffic" to { MainShell() },
        "dash-routers" to { MainShell() },
        "dash-subs" to { MainShell() },
        "dash-cards" to { MainShell() },
        "dash-money" to { MainShell() },
        "menu" to { MainShell() },
        "menu-search" to { MainShell() },
        "quick" to { MainShell() },
        "network" to { NetworkScreen() },
        "cards" to { CardsScreen(root = true) },
        "subscribers" to { SubscribersScreen(root = true) },
        "sales" to { SalesScreen(root = true) },
        "more" to { MoreScreen(tabsFor(app.session.current)) },
        "login" to { LoginScreen() },
        "lock" to { LockScreen() },
        "routers" to { RoutersScreen() },
        "routers-area" to { RoutersScreen(area = 1) },
        "router" to { RouterScreen(1) },
        "sessions" to { SessionsScreen(null) },
        "sites" to { SitesScreen() },
        "tunnels" to { TunnelsScreen() },
        "cables" to { CablesScreen() },
        "power" to { PowerScreen() },
        "power-detail" to { PowerDetailScreen(1) },
        "power-limits" to { PowerDetailScreen(1) },
        "outages" to { OutagesScreen() },
        "usage" to { UsageScreen() },
        "devices" to { NetDevicesScreen() },
        "control" to { ControlScreen() },
        "lines" to { LinesScreen() },
        "lines-alerts" to { LinesScreen() },
        "line" to { LineScreen(1) },
        "line-weak" to { LineScreen(2) },
        "line-quota" to { LineScreen(3) },
        "line-down" to { LineScreen(4) },
        "line-form" to { LineFormScreen(1) },
        "line-new" to { LineFormScreen(null) },
        "links" to { LinksScreen() },
        "links-limits" to { LinksScreen() },
        "link" to { LinkScreen(1) },
        "link-weak" to { LinkScreen(2) },
        "link-form" to { LinkFormScreen(1) },
        "link-new" to { LinkFormScreen(null) },
        "radius" to { RadiusScreen() },
        "filter" to { FilterScreen() },
        "logins" to { DeviceLoginsScreen(null) },
        "logins-alert" to { DeviceLoginsScreen(null) },
        "metro" to { MetroScreen() },
        "metro-lab" to { MetroScreen(lab = true) },
        "ops" to { OperationsScreen(null) },
        "ops-renewals" to { OperationsScreen("renewals") },
        "ops-compare" to { OperationsScreen("compare") },
        "ops-restore" to { OperationsScreen("restore") },
        "card" to { CardScreen(240) },
        "monitor" to { MonitorScreen() },
        "generate" to { GenerateScreen(null) },
        "batches" to { BatchesScreen() },
        "batch" to { BatchScreen(1) },
        "print" to { PrintScreen(batch = 1, title = "دفعة 1 — 2026/11/16") },
        "print-filter" to { PrintScreen(filter = CardFilters.encode(mapOf("status" to "new", "category" to 1))) },
        "designer" to { TemplateScreen(1) },
        "categories" to { CategoriesScreen() },
        "category-form" to { CategoryFormScreen(2) },
        "accounts" to { AccountsScreen() },
        "account-form" to { AccountFormScreen(241) },
        "account-new" to { AccountFormScreen(null) },
        "import" to { ImportScreen() },
        "shortener" to { ShortenerScreen(6) },
        "card-settings" to { ModuleSettingsScreen("cards") },
        "hotspot" to { HotspotScreen() },
        "login-log" to { LoginLogScreen() },
        "ads" to { HotspotAdsScreen() },
        "ad-new" to { AdFormScreen(null) },
        "login-page" to { LoginPageScreen() },
        "login-page-custom" to { LoginPageScreen(tab = "custom") },
        "hotspot-settings" to { ModuleSettingsScreen("hotspot") },
        "telegram" to { TelegramScreen() },
        "telegram-links" to { TelegramLinksScreen() },
        "outage-settings" to { OutageSettingsScreen() },
        "system" to { SystemSettingsScreen(null) },
        "system-general" to { SystemSettingsScreen("general") },
        "backups" to { BackupsScreen() },
        "drive" to { BackupsScreen() },
        "sub-settings" to { ModuleSettingsScreen("subscribers") },
        "subscriber" to { SubscriberScreen(20) },
        "plans" to { PlansScreen() },
        "areas" to { AreasScreen() },
        "map" to { MapScreen() },
        "map-site" to { MapScreen("site:1") },
        "map-router" to { MapScreen("router:7") },
        "distributors" to { DistributorsScreen() },
        "distributor" to { DistributorScreen(1) },
        "new-sale" to { NewSaleScreen(null) },
        "sale" to { SaleScreen(123) },
        "reports" to { ReportsScreen() },
        "year" to { YearReviewScreen(null) },
        "alerts" to { AlertsScreen() },
        "tasks" to { TasksScreen() },
        "expenses" to { ExpensesScreen() },
        "bills" to { BillsScreen() },
        "bill-new" to { BillsScreen() },
        "commissions" to { CommissionsScreen(null) },
        "whatif" to { WhatIfScreen() },
        "inventory" to { InventoryScreen() },
        "sms" to { SmsScreen() },
        "sms-settings" to { SmsSettingsScreen() },
        "sms-country" to { SmsSettingsScreen() },
        "sms-provider" to { SmsSettingsScreen() },
        "employees" to { EmployeesScreen() },
        "audit" to { AuditScreen() },
        "jobs" to { JobsScreen() },
        "assistant" to { AssistantScreen() },
        "search" to { SearchScreen() },
        "inbox" to { InboxScreen() },
        "chat" to { ChatScreen(1) },
        "support" to { SupportScreen() },
        "ticket" to { TicketScreen(1) },
        "billing" to { BillingScreen() },
        "transfer" to { TransferScreen(null) },
        "invoice" to { InvoiceScreen(2) },
        "blocked" to { BlockedScreen(AccountBlocked("الحساب موقوف", "لتفعيل حسابك ومتابعة استخدام النظام تواصل معنا.", true, "https://wa.me/970000000000")) },
        "expired" to { BlockedScreen(AccountBlocked("انتهت مدة الاشتراك", "لتفعيل حسابك ومتابعة استخدام النظام تواصل معنا.", false, null)) },
        "settings" to { SettingsScreen() },
        "account" to { AccountScreen() },
        "account-code" to { AccountScreen() },
        "security" to { SecurityScreen() },
    )

    protected fun tour(mode: ThemeMode, asked: Boolean = false) {
        val only = System.getenv("TOUR_ONLY")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        if (asked) assumeTrue("بلا TOUR_ONLY", only.isNotEmpty())
        val list = screens().filter { only.isEmpty() || it.first in only }
        var current by mutableStateOf(list.first())
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController(), LocalTiles provides tiles) {
                MadixTheme(mode) { key(current.first) { Alone(current.second) } }
            }
        }
        val folder = mode.name.lowercase()
        val cut = StringBuilder()
        list.forEach { screen ->
            current = screen
            settle()
            interact(screen.first)
            // معاينة الفاتورة والطباعة والمصمم تُرسم خارج خيط الواجهة
            if (screen.first in setOf("invoice", "print", "print-filter", "designer")) {
                Thread.sleep(2500)
                settle()
            }
            compose.onRoot().captureRoboImage("build/shots/$place/$folder/${screen.first}.png")
            truncated().forEach { cut.appendLine("${screen.first}: $it") }
        }
        // النصوص المقطوعة بنقاط (…) للمراجعة: بعضها مقصود في القوائم الطويلة
        // بلا تسجيل الصور (تشغيل الاختبارات العادي) لا يُنشأ المجلد
        File("build/shots/$place/$folder/truncated.txt").apply { parentFile?.mkdirs() }.writeText(cut.toString())
    }

    /** لكل شاشة مخزن نماذجها، وإلا بقيت حالة الشاشة السابقة (نفس المفتاح) في التالية */
    @Composable
    private fun Alone(content: @Composable () -> Unit) {
        val owner = remember { object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() } }
        DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
    }

    private fun truncated(): List<String> =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val out = mutableListOf<TextLayoutResult>()
                val _ = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
                out.firstOrNull()?.takeIf { r -> (0 until r.lineCount).any { r.isLineEllipsized(it) } }?.layoutInput?.text?.text
            }
            .distinct()

    /** ما يُضغط في الشاشة قبل تصويرها: القائمة والإجراءات السريعة، ونوافذ التفاصيل والإعدادات */
    private val taps = mapOf(
        "menu" to "القائمة", "menu-search" to "القائمة", "quick" to "إجراءات سريعة",
        "dash-online" to "المتصلون الآن", "dash-traffic" to "Mbps", "dash-routers" to "أجهزة MikroTik", "dash-subs" to "إجمالي المشتركين",
        "dash-cards" to "نشطة", "dash-money" to "مبيعات اليوم",
        "lines-alerts" to "التنبيهات", "links-limits" to "الحدود والتنبيه", "logins-alert" to "الإعدادات", "bill-new" to "فاتورة جديدة",
        "power-limits" to "الحدود", "drive" to "Google Drive", "sms-country" to "~فلسطين", "sms-provider" to "TweetSMS", "account-code" to "ربط حسابي",
    )

    private fun interact(name: String) {
        // ~ في أوله: جزء من النص يكفي
        val part = taps[name]?.startsWith("~") == true
        val label = taps[name]?.removePrefix("~") ?: return
        val target = hasContentDescription(label) or hasText(label, substring = part)
        if (compose.onAllNodes(target).fetchSemanticsNodes().isEmpty()) compose.onNode(hasScrollToNodeAction()).performScrollToNode(target)
        compose.onAllNodes(target).onFirst().performClick()
        settle()
        if (name == "menu-search") {
            compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("كروت")
            settle()
        }
    }

    /** ينتظر انتهاء طلبات الشبكة وبلاطات الخريطة ثم الحركات الأولى */
    private fun settle() {
        val calls = app.api.http.dispatcher
        val end = System.currentTimeMillis() + 25_000
        var quiet = 0
        while (quiet < 4 && System.currentTimeMillis() < end) {
            compose.waitForIdle()
            Thread.sleep(80)
            quiet = if (calls.runningCallsCount() == 0 && calls.queuedCallsCount() == 0 && tiles.pending == 0) quiet + 1 else 0
        }
        compose.mainClock.advanceTimeBy(900)
        compose.waitForIdle()
    }
}
