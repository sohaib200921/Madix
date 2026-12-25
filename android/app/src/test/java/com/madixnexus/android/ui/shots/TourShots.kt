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
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.core.graphics.createBitmap
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.SavedStateViewModelFactory
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.enableSavedStateHandles
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.compose.rememberNavController
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.field.FieldStore
import com.madixnexus.android.core.field.FieldWork
import com.madixnexus.android.core.field.SavedTasks
import com.madixnexus.android.core.field.Visit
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
import com.madixnexus.android.ui.screens.hotspot.PageFileScreen
import com.madixnexus.android.ui.screens.hotspot.PagePickScreen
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
import com.madixnexus.android.ui.screens.ops.FieldScreen
import com.madixnexus.android.ui.screens.ops.FieldTaskScreen
import com.madixnexus.android.ui.screens.ops.InventoryScreen
import com.madixnexus.android.ui.screens.ops.OperationsScreen
import com.madixnexus.android.ui.screens.ops.ReportsScreen
import com.madixnexus.android.ui.screens.ops.SmsScreen
import com.madixnexus.android.ui.screens.ops.SmsSettingsScreen
import com.madixnexus.android.ui.screens.ops.TaskScreen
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
import com.madixnexus.android.ui.screens.sales.DistributorFormScreen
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
import com.madixnexus.android.ui.screens.subs.SmartImportScreen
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
import org.robolectric.shadows.ShadowLooper
import java.io.ByteArrayOutputStream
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

/** هاتف بالعرض: ارتفاع قليل. تعمل مع TOUR_ONLY فقط، والصور في app/build/shots/land/ */
@Config(sdk = [35], qualifiers = "w860dp-h400dp-xhdpi", application = android.app.Application::class)
class LandShots : Tour("land") {
    @Test fun light() = tour(ThemeMode.Light, asked = true)

    @Test fun dark() = tour(ThemeMode.Dark, asked = true)
}

/** الفني الميداني بلا اتصال: مهام محفوظة وزيارات تنتظر. تعمل مع TOUR_ONLY فقط، والصور في app/build/shots/offline/ */
@Config(sdk = [35], qualifiers = "w360dp-h2600dp-hdpi", application = android.app.Application::class)
class OfflineShots : Tour("offline", offline = true) {
    @Test fun light() = tour(ThemeMode.Light, asked = true)

    @Test fun dark() = tour(ThemeMode.Dark, asked = true)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class Tour(private val place: String, private val offline: Boolean = false) {

    @get:Rule val compose = createComposeRule()

    private lateinit var app: AppContainer

    // بلاطات الخريطة مولّدة محلياً
    private val tiles by lazy { TileStore(OkHttpClient.Builder().addInterceptor(FakeTiles).build()) }

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
        if (offline) leaveCoverage()
    }

    /** فتح بيانات الحساب يكتمل على خيط الواجهة، فلا يُنتظر داخل runBlocking الذي يحجزه */
    private fun awaitField(owner: String) {
        val end = System.currentTimeMillis() + 10_000
        while (app.field.state.value.owner != owner && System.currentTimeMillis() < end) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(15)
        }
        check(app.field.state.value.owner == owner) { "لم تُفتح بيانات العمل الميداني" }
    }

    /** المهام محفوظة من الخادم، ثم لا خادم على العنوان: كما لو خرج الفني من التغطية وسجّل زيارتين */
    private fun leaveCoverage() {
        val tasks = runBlocking { app.repo.fieldTasks() }
        val s = app.session.current
        val nowhere = "http://127.0.0.1:9"
        val owner = FieldWork.owner(nowhere, s.tenant, s.user!!.id)
        FieldStore(File(app.files, owner)).run {
            saveTasks(SavedTasks(System.currentTimeMillis() - 42 * 60_000, tasks))
            visits().forEach { remove(it.receipt) }
        }
        runBlocking { app.session.signIn(nowhere, s.tenant, s.token!!, s.user, s.network!!, "owner1") }
        awaitField(owner)
        val t = tasks.tasks.first { it.mine }
        val part = tasks.items.first()
        val now = System.currentTimeMillis()
        val done = Visit("1".repeat(32), t.id, t.title, tasks.actor, "تم تركيب الراوتر وضبط الشبكة، والمشترك جرّب السرعة.", part.id, part.name, part.unit, "2", true, now - 9 * 60_000)
        val refused = Visit("2".repeat(32), t.id, t.title, tasks.actor, "", part.id, part.name, part.unit, "40", false, now - 5 * 60_000, "الكمية المتوفرة من الصنف لا تكفي.")
        runBlocking {
            app.field.add(done, sitePhoto())
            app.field.add(refused, null)
        }
    }

    /** صورة مرسومة تقوم مقام صورة الكاميرا */
    private fun sitePhoto(): ByteArray {
        val b = createBitmap(1200, 900)
        val canvas = android.graphics.Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.shader = android.graphics.LinearGradient(0f, 0f, 0f, 900f, 0xFF6FB1F2.toInt(), 0xFFF6E3C4.toInt(), android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, 1200f, 900f, p)
        p.shader = null
        p.color = 0xFF8A7B6A.toInt()
        listOf(0f to 640f, 260f to 560f, 760f to 610f, 980f to 520f).forEach { (x, y) -> canvas.drawRect(x, y, x + 240f, 900f, p) }
        p.color = 0xFF3B4252.toInt()
        p.strokeWidth = 12f
        canvas.drawLine(560f, 900f, 610f, 180f, p)
        canvas.drawLine(680f, 900f, 630f, 180f, p)
        for (i in 0..6) canvas.drawLine(568f + i * 6, 820f - i * 92, 672f - i * 6, 760f - i * 92, p)
        p.color = 0xFFF1F5F9.toInt()
        canvas.drawCircle(560f, 300f, 54f, p)
        canvas.drawCircle(690f, 390f, 44f, p)
        return ByteArrayOutputStream().also { b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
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
        "quick-long" to { MainShell() },
        "quick" to { MainShell() },
        "quick-arrange" to { MainShell() },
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
        "usage-settings" to { UsageScreen() },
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
        "ops-incidents" to { OperationsScreen("incidents") },
        "ops-complaint" to { OperationsScreen("incidents") },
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
        "account-form" to { AccountFormScreen(account()) },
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
        "page-file" to { PageFileScreen("login.html") },
        "page-file-css" to { PageFileScreen("css/style.css") },
        "page-pick" to { PagePickScreen() },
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
        "plans-order" to { PlansScreen() },
        "subs-import" to { SmartImportScreen() },
        "subs-import-review" to { SmartImportScreen() },
        "subs-import-edit" to { SmartImportScreen() },
        "subs-import-wrong" to { SmartImportScreen() },
        "areas" to { AreasScreen() },
        "map" to { MapScreen() },
        "map-site" to { MapScreen("site:1") },
        "map-router" to { MapScreen("router:7") },
        "map-link-card" to { MapScreen("link:1") },
        "map-sub" to { MapScreen("sub:1") },
        "map-node" to { MapScreen("node:" + node()) },
        "map-layers" to { MapScreen() },
        "map-search" to { MapScreen() },
        "map-heat" to { MapScreen() },
        "map-replay" to { MapScreen() },
        "map-add" to { MapScreen() },
        "map-aim" to { MapScreen("site:1") },
        "map-place" to { MapScreen() },
        "map-link" to { MapScreen("site:1") },
        "map-3d" to { MapScreen() },
        "map-3d-site" to { MapScreen("site:1") },
        "distributors" to { DistributorsScreen() },
        "distributor" to { DistributorScreen(1) },
        "distributor-form" to { DistributorFormScreen(1) },
        "new-sale" to { NewSaleScreen(null) },
        "sale" to { SaleScreen(123) },
        "reports" to { ReportsScreen() },
        "year" to { YearReviewScreen(null) },
        "alerts" to { AlertsScreen() },
        "tasks" to { TasksScreen() },
        "task" to { TaskScreen(1) },
        "field" to { FieldScreen() },
        "field-task" to { FieldTaskScreen(1) },
        "field-draft" to { FieldTaskScreen(3) },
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
        val mixed = StringBuilder()
        list.forEach { screen ->
            if (screen.first == "field-draft") runBlocking {
                val part = app.repo.fieldTasks().items.first()
                app.field.saveDraft(3, Visit(task = 3, note = "البطاريات سليمة، واستُبدلت واحدة.", item = part.id, itemName = part.name, unit = part.unit, qty = "1"))
                app.field.saveDraftPhoto(3, sitePhoto())
            }
            current = screen
            settle()
            interact(screen.first)
            // معاينة الفاتورة والطباعة والمصمم تُرسم خارج خيط الواجهة
            if (screen.first in setOf("invoice", "print", "print-filter", "designer")) {
                Thread.sleep(2500)
                settle()
            }
            compose.onRoot().captureRoboImage("build/shots/$place/$folder/${screen.first}.png")
            val texts = texts()
            texts.filter(::cutOff).map { it.layoutInput.text.text }.distinct().forEach { cut.appendLine("${screen.first}: $it") }
            texts.mapNotNull(::outOfOrder).distinct().forEach { mixed.appendLine("${screen.first}: $it") }
        }
        // النصوص المقطوعة بنقاط (…) للمراجعة: بعضها مقصود في القوائم الطويلة
        // بلا تسجيل الصور (تشغيل الاختبارات العادي) لا يُنشأ المجلد
        File("build/shots/$place/$folder").mkdirs()
        File("build/shots/$place/$folder/truncated.txt").writeText(cut.toString())
        // كلمات لاتينية وأرقام انقلب ترتيبها داخل السطر العربي
        File("build/shots/$place/$folder/order.txt").writeText(mixed.toString())
    }

    /** لكل شاشة مخزن نماذجها، وإلا بقيت حالة الشاشة السابقة (نفس المفتاح) في التالية */
    @Composable
    private fun Alone(content: @Composable () -> Unit) {
        val owner = remember { Page() }
        DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
    }

    /** مالك نماذج الصفحة بحالة محفوظة، كصفحة التنقل في التطبيق */
    private class Page : ViewModelStoreOwner, SavedStateRegistryOwner, HasDefaultViewModelProviderFactory {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val viewModelStore = ViewModelStore()
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
        override val defaultViewModelProviderFactory: ViewModelProvider.Factory get() = SavedStateViewModelFactory(null, this)
        override val defaultViewModelCreationExtras: CreationExtras
            get() = MutableCreationExtras().also {
                it[SAVED_STATE_REGISTRY_OWNER_KEY] = this
                it[VIEW_MODEL_STORE_OWNER_KEY] = this
            }

        init {
            saved.performAttach()
            enableSavedStateHandles()
            saved.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
        }
    }

    private fun texts(): List<TextLayoutResult> =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val out = mutableListOf<TextLayoutResult>()
                val _ = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
                out.firstOrNull()
            }

    /** المنقوط، والمقطوع بلا نقاط لأن سطوره أكثر من المسموح */
    private fun cutOff(r: TextLayoutResult) = r.didOverflowHeight || (0 until r.lineCount).any { r.isLineEllipsized(it) }

    /** النص إن رُسمت فيه كلمة لاتينية أو رقم بغير ترتيبه، ومعه موضع الخلل؛ من أماكن الحروف المرسومة فعلاً */
    private fun outOfOrder(shown: TextLayoutResult): String? {
        // نص في صف يُسحب أفقياً عرضه بلا حد: أماكنه في نسخة الفحص بعيدة فتفقد دقتها، فيُقاس من جديد بعرضه
        val r = if (shown.layoutInput.constraints.hasBoundedWidth) shown else with(shown.layoutInput) {
            TextMeasurer(fontFamilyResolver, LocaleList("ar"), density, layoutDirection).measure(text, style, overflow, softWrap, maxLines)
        }
        val text = r.layoutInput.text.text
        fun drawn(i: Int) = i < r.getLineEnd(r.getLineForOffset(i), visibleEnd = true)
        val words = Word.findAll(text).map { it.range }.filter { drawn(it.last) }.toList()
        fun x(i: Int) = r.getBoundingBox(i).center.x
        fun arabic(w: IntRange) = text.substring(w).any { it in '\u0600'..'\u06FF' }
        fun letters(w: IntRange) = text.substring(w).any { it.isLetter() } && !arabic(w)
        fun sameLine(a: Int, b: Int) = r.getLineForOffset(a) == r.getLineForOffset(b)
        fun found(a: Int, b: Int) = "$text   ← ${text.substring(a, b + 1)}"
        words.filter { !arabic(it) }.forEach { w ->
            for (i in w.first until w.last) if (sameLine(i, i + 1) && x(i + 1) <= x(i)) return found(w.first, w.last)
        }
        if (r.getParagraphDirection(0) != ResolvedTextDirection.Rtl) return null
        for ((a, b) in words.zipWithNext()) {
            // كلمتان متجاورتان: اللاتينيتان والرقم ووحدته من اليسار، وما فيه عربية من اليمين
            if (!sameLine(a.last, b.first) || text.substring(a.last + 1, b.first).any { it != ' ' && it != '\u00A0' && it !in Marks }) continue
            // «9 PPPoE» عدد ومعدوده مثل «66 هوتسبوت» بجانبه، لا رقم ووحدته
            val leftward = arabic(a) || arabic(b) || text.substring(b) == "PPPoE"
            if (!leftward && !letters(a) && !letters(b)) continue
            if (leftward != x(b.first) < x(a.last)) return found(a.first, b.last)
        }
        return null
    }

    private val Marks = "\u200E\u200F\u2066\u2067\u2068\u2069"

    /** كلمة أو رقم بما يلتصق به من رموز لها معنى (@ + - % ° /)، دون علامات الترقيم حولها */
    private val Word = Regex("[@#+\\-−/…]?[\\p{L}\\p{M}\\p{N}](?:[^\\s·،؛؟«»()\\[\\]$Marks]*[\\p{L}\\p{M}\\p{N}%°+…])?")

    /** ما يُضغط في الشاشة قبل تصويرها: القائمة والإجراءات السريعة، ونوافذ التفاصيل والإعدادات */
    private val taps = mapOf(
        "menu" to "القائمة", "menu-search" to "القائمة", "quick" to "إجراءات سريعة", "quick-long" to "إجراءات سريعة",
        "quick-arrange" to "إجراءات سريعة>تخصيص",
        "dash-online" to "المتصلون الآن", "dash-traffic" to "Mbps", "dash-routers" to "أجهزة MikroTik", "dash-subs" to "إجمالي المشتركين",
        "dash-cards" to "نشطة", "dash-money" to "مبيعات اليوم",
        "lines-alerts" to "التنبيهات", "links-limits" to "الحدود والتنبيه", "logins-alert" to "الإعدادات", "bill-new" to "فاتورة جديدة", "ops-complaint" to "تسجيل بلاغ",
        "power-limits" to "الحدود", "drive" to "Google Drive", "sms-country" to "~فلسطين", "sms-provider" to "2:TweetSMS", "account-code" to "ربط حسابي",
        "usage-settings" to "الكشف والتنبيه", "plans-order" to "ترتيب الباقات",
        "map-layers" to "الطبقات", "map-search" to "بحث في الخريطة", "map-heat" to "الطبقات>الاستهلاك>تكبير", "map-replay" to "الطبقات>إعادة تشغيل اليوم>اليوم السابق",
        "map-add" to "إضافة إلى الخريطة", "map-aim" to "تحريك", "map-place" to "إضافة إلى الخريطة>جهاز MikroTik>هنا", "map-link" to "رابط",
        "map-3d" to "الخريطة ثلاثية الأبعاد>كل الشبكة", "map-3d-site" to "الخريطة ثلاثية الأبعاد",
    )

    private fun node(): Long = runBlocking { app.repo.map() }.nodes.first().id

    /** بيانات التجربة بلا حسابات خاصة: يُنشأ واحد في أول جولة */
    private fun account(): Long = runBlocking {
        suspend fun last() = app.repo.accounts(1, emptyMap()).items.lastOrNull()?.id
        last() ?: run {
            app.repo.accountSave(
                null,
                mapOf("username" to "admin-office", "password" to "72Kd91", "holder" to "مكتب الإدارة", "unlimited" to true, "shared_users" to 3, "enabled" to true, "router_scope" to "all"),
            )
            last()!!
        }
    }

    /** قائمة ملصوقة تُرتّب في جدول، ثم يُحفظ فيه خطأ أو يُفتح صف منه */
    private fun sorted(step: String) {
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("مشترك تجريبي 1 0590000001\nمشترك تجريبي 2 0590000002")
        compose.onNodeWithText("ترتيب في جدول").performClick()
        settle()
        if (step == "edit") compose.onNodeWithText("مشترك تجريبي 2").performClick()
        if (step == "wrong") compose.onNodeWithText("حفظ", substring = true).performClick()
        settle()
    }

    private fun interact(name: String) {
        // أسماء من كلمتين طويلتين تختبر اتساع القوس
        if (name.startsWith("quick")) {
            val long = listOf("العمولات والأهداف", "الدخول إلى الأجهزة", "النسخ الاحتياطي", "الانقطاعات", "الفواتير والعقود", "الأبراج والمواقع")
            runBlocking { app.session.setQuick(if (name == "quick-long") long else emptyList()) }
            compose.waitForIdle()
        }
        if (name.startsWith("subs-import-")) return sorted(name.removePrefix("subs-import-"))
        // خطوات متتابعة بينها >
        taps[name]?.split('>')?.forEach(::tap) ?: return
        if (name == "menu-search") {
            compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("كروت")
            settle()
        }
    }

    /** ~ في أوله: جزء من النص يكفي، و"2:" في أوله: الثاني في الشاشة */
    private fun tap(tap: String) {
        val nth = tap.substringBefore(':', "").toIntOrNull() ?: 1
        val part = tap.startsWith("~")
        val label = tap.removePrefix("~").removePrefix("$nth:")
        val target = hasContentDescription(label) or hasText(label, substring = part)
        if (compose.onAllNodes(target).fetchSemanticsNodes().isEmpty()) compose.onNode(hasScrollToNodeAction()).performScrollToNode(target)
        val node = compose.onAllNodes(target)[nth - 1]
        // على شاشة قصيرة قد يكون أسفل ما يظهر من نافذته؛ وما لا يُمرَّر أصلاً يُضغط مكانه
        if (compose.onAllNodes(target and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().size >= nth) node.performScrollTo()
        node.performClick()
        settle()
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
