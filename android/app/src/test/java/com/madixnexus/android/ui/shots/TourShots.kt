package com.madixnexus.android.ui.shots

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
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
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.field.FieldStore
import com.madixnexus.android.core.field.FieldWork
import com.madixnexus.android.core.field.SavedTasks
import com.madixnexus.android.core.field.Visit
import com.madixnexus.android.core.map.TileStore
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.AccountBlocked
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.LocalMenuButton
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalScene
import com.madixnexus.android.ui.nav.CardFilters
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
import com.madixnexus.android.ui.screens.more.MoreScreen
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
import com.madixnexus.android.ui.screens.network.LocalTiles
import com.madixnexus.android.ui.screens.network.MapScreen
import com.madixnexus.android.ui.screens.network.MetroScreen
import com.madixnexus.android.ui.screens.network.NetDevicesScreen
import com.madixnexus.android.ui.screens.network.NetworkScreen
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
import com.madixnexus.android.ui.shell.tabsFor
import com.madixnexus.android.ui.theme.Block
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.Looked
import com.madixnexus.android.ui.theme.MadixTheme
import com.madixnexus.android.ui.theme.Pile
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import org.robolectric.util.ReflectionHelpers
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.absoluteValue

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

/**
 * الجولة نفسها على ثلاثة أجزاء تعمل معاً، فتنتهي في نحو ثلث وقتها:
 * TOUR_PARTS=1 ./gradlew :app:recordRoborazziDebug --tests '*TourPart*' -Pforks=3
 */
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xxhdpi", application = android.app.Application::class)
abstract class TourPart(part: Int) : Tour("tour", part = part) {
    @Test fun light() = tour(ThemeMode.Light)

    @Test fun dark() = tour(ThemeMode.Dark)
}

class TourPart1 : TourPart(0)

class TourPart2 : TourPart(1)

class TourPart3 : TourPart(2)

/** الوضع الأسود، وهو بلا خلفية زجاجية: تعمل مع TOUR_ONLY فقط، والصور في app/build/shots/tour/black/ */
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xxhdpi", application = android.app.Application::class)
class BlackShots : Tour("tour") {
    @Test fun black() = tour(ThemeMode.Black, asked = true)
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

/** الشاشات بلا اتصال، والفني الميداني بمهام محفوظة وزيارات تنتظر. تعمل مع TOUR_ONLY فقط، والصور في app/build/shots/offline/ */
@Config(sdk = [35], qualifiers = "w360dp-h2600dp-hdpi", application = android.app.Application::class)
class OfflineShots : Tour("offline", offline = true) {
    @Test fun light() = tour(ThemeMode.Light, asked = true)

    @Test fun dark() = tour(ThemeMode.Dark, asked = true)
}

/**
 * النوافذ التي تفتح من الأزرار: التجديد والتصفية والتأكيد وغيرها، على أضيق هاتف، وثلاثة أجزاء تعمل معاً. كلها أو بأسمائها:
 * TOUR_PARTS=1 TOUR_ONLY=windows ./gradlew :app:recordRoborazziDebug --tests '*WindowPart*' -Pforks=3
 * الصور في app/build/shots/windows/، وما لم يُفتح منها في missing-*.txt.
 */
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xhdpi", application = android.app.Application::class)
abstract class WindowPart(part: Int) : Tour("windows", part = part, windows = true) {
    @Test fun light() = tour(ThemeMode.Light, asked = true)

    @Test fun dark() = tour(ThemeMode.Dark, asked = true)
}

class WindowPart1 : WindowPart(0)

class WindowPart2 : WindowPart(1)

class WindowPart3 : WindowPart(2)

/** النوافذ على هاتف بالعرض: تعمل مع TOUR_ONLY فقط، والصور في app/build/shots/windows-land/ */
@Config(sdk = [35], qualifiers = "w780dp-h360dp-xhdpi", application = android.app.Application::class)
class WindowLandShots : Tour("windows-land", windows = true) {
    @Test fun light() = tour(ThemeMode.Light, asked = true)

    @Test fun dark() = tour(ThemeMode.Dark, asked = true)
}

private const val Parts = 3

/** شاشات يجيب عنها رد جاهز لا الخادم المحلي */
private val Canned = setOf("server", "tunnels")

private const val TunnelScript = """{"ok":true,"id":1,"name":"برج الرمال","address":"10.66.0.2","script":"/interface wireguard add name=madix-tunnel listen-port=13231 private-key=\"EXAMPLE-KEY\"\n/ip address add address=10.66.0.2/24 interface=madix-tunnel\n/interface wireguard peers add interface=madix-tunnel public-key=\"EXAMPLE-KEY\" endpoint-address=panel.example.net endpoint-port=51820 allowed-address=10.66.0.0/24 persistent-keepalive=25s"}"""

/** جهاز المختبر: وحده يرد على الأوامر المباشرة (محاكي RouterOS في الخادم المحلي) */
private const val Lab = 7L

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class Tour(private val place: String, private val offline: Boolean = false, private val part: Int? = null, private val windows: Boolean = false) {

    @get:Rule val compose = createComposeRule()

    private lateinit var app: AppContainer

    // بلاطات الخريطة مولّدة محلياً
    private val tiles by lazy { TileStore(OkHttpClient.Builder().addInterceptor(FakeTiles).build()) }

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        // TOUR_SDK=30: كما يرسمه التطبيق على هاتف أقدم لا تمويه فيه
        System.getenv("TOUR_SDK")?.toIntOrNull()?.let { ReflectionHelpers.setStaticField(Build.VERSION::class.java, "SDK_INT", it) }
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
        // فتح الحساب الأول يمسح مهام غيره: يُنتظر قبل كتابة مهام الثاني
        val user = checkNotNull(s.user)
        awaitField(FieldWork.owner(s.server, s.tenant, user.id))
        val nowhere = "http://127.0.0.1:9"
        val owner = FieldWork.owner(nowhere, s.tenant, user.id)
        FieldStore(File(app.files, owner)).run {
            saveTasks(SavedTasks(System.currentTimeMillis() - 42 * 60_000, tasks))
            visits().forEach { remove(it.receipt) }
        }
        runBlocking { app.session.signIn(nowhere, s.tenant, s.token!!, user, s.network!!, "owner1") }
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

    /**
     * شاشتان لا يملك الخادم المحلي بياناتهما: حالة الخادم لا تعرضها إلا شبكة وحدها على خادم يديره المحرك، والأنفاق تحتاج WireGuard.
     * يجيب عنهما هنا رد بصيغة الخادم نفسها.
     */
    private val managed = lazy {
        MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.url.encodedPath
                    val body = when {
                        path.endsWith("/script") -> TunnelScript
                        path.endsWith("/tunnels") -> tunnels()
                        else -> serverStatus(System.currentTimeMillis() / 1000)
                    }
                    return MockResponse.Builder().addHeader("Content-Type", "application/json").body(body).build()
                }
            }
            start()
        }
    }

    private fun tunnels(): String {
        fun ago(minutes: Long) = LocalDateTime.now().minusMinutes(minutes).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US))
        return """{"ok":true,"available":true,"items":[
            {"id":1,"name":"برج الرمال","address":"10.66.0.2","connected":true,"handshake":"${ago(1)}","rx":18400000000,"tx":2900000000,"router_id":1,"router":"الرمال الرئيسي"},
            {"id":2,"name":"برج النصيرات","address":"10.66.0.3","connected":false,"handshake":"${ago(560)}","rx":7300000000,"tx":910000000,"router_id":4,"router":"النصيرات"},
            {"id":3,"name":"جهاز المستودع","address":"10.66.0.4","connected":false,"handshake":null,"rx":0,"tx":0,"router_id":null,"router":null}]}"""
    }

    private fun serverStatus(now: Long): String {
        val day = 86_400L
        val copies = (0..3).joinToString(",") { """{"time":${now - 40_000 - it * day},"dbs":3,"size":${48_300_000 - it * 610_000}}""" }
        return """{"ok":true,"now":$now,"fresh":true,"time":${now - 24},"version":"2.9.0",
            "host":{"domain":"panel.example.net","ip":"203.0.113.24","os":"Debian GNU/Linux 12 (bookworm)","uptime":${41 * day + 7 * 3600}},
            "cpu":{"usage":23.4,"cores":4,"load":[0.62,0.71,0.58]},"mem":{"used":5120,"total":7936,"swap_used":212,"swap_total":2048},
            "disk":{"used":62300,"total":81920},
            "services":{"web":true,"db":true,"cron":true,"firewall":true,"guard":true,"tunnel":false},
            "ssl":{"expires":${now + 61 * day}},"updates":{"pending":12,"security":3,"reboot":false},
            "backup":{"last":${now - 40_000},"count":14,"size":671000000,"list":[$copies]},"backup_pending":false,
            "cron":{"last":${now - 38}},"software":{"php":"8.3.14","db":"10.11.6-MariaDB-0+deb12u1"},
            "tunnel":{"available":true,"total":8,"connected":7},
            "alerts":[{"id":3,"time":${now - 5_400},"level":"danger","text":"توقفت خدمة نفق أجهزة MikroTik ولم تعد للعمل تلقائياً."},
              {"id":2,"time":${now - 2 * day},"level":"warning","text":"مساحة القرص المستعملة 76%."},{"id":1,"time":${now - 5 * day},"level":"info","text":"أُنشئت نسخة احتياطية كاملة."}],
            "offsite":{"enabled":true,"last":"2026-12-25 03:21","status":"ok"},"database":214000000,
            "config":{"token_set":true,"chat":"123456789","alerts":true,"offsite":true,"pass_set":true}}"""
    }

    @After
    fun stopManaged() {
        if (managed.isInitialized()) managed.value.close()
    }

    /** تنتقل الجلسة إلى خادم آخر كما يفعل الدخول إليه */
    private fun moveTo(server: String) = runBlocking {
        val s = app.session.current
        app.session.signIn(server, s.tenant, s.token!!, s.user!!, s.network!!, "owner1")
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

    @Composable
    private fun Topped(page: @Composable () -> Unit) = CompositionLocalProvider(LocalMenuButton provides {}, content = page)

    private fun screens(): List<Pair<String, @Composable () -> Unit>> = listOf(
        "home" to { MainShell() },
        "home-half" to { MainShell() },
        "home-down" to { MainShell() },
        "home-speed" to { MainShell() },
        // زر القائمة أعلى الشاشة، حين يُظهره المستخدم
        "home-top" to { MainShell() },
        "network-top" to { Topped { NetworkScreen() } },
        "cards-top" to { Topped { CardsScreen(root = true) } },
        "subscribers-top" to { Topped { SubscribersScreen(root = true) } },
        "sales-top" to { Topped { SalesScreen(root = true) } },
        "dash-online" to { MainShell() },
        "dash-traffic" to { MainShell() },
        "dash-routers" to { MainShell() },
        "dash-subs" to { MainShell() },
        "dash-cards" to { MainShell() },
        "dash-money" to { MainShell() },
        "menu" to { MainShell() },
        "menu-open" to { MainShell() },
        "menu-tap" to { MainShell() },
        "menu-search" to { MainShell() },
        "quick-long" to { MainShell() },
        "quick" to { MainShell() },
        "quick-turn" to { MainShell() },
        "quick-arrange" to { MainShell() },
        "network" to { NetworkScreen() },
        "cards" to { CardsScreen(root = true) },
        "cards-pick" to { CardsScreen(root = true) },
        "subscribers" to { SubscribersScreen(root = true) },
        "sales" to { SalesScreen(root = true) },
        "more" to { MoreScreen(tabsFor(app.session.current)) },
        "login" to { LoginScreen() },
        "lock" to { LockScreen() },
        "routers" to { RoutersScreen() },
        "routers-area" to { RoutersScreen(area = 1) },
        "router-form" to { RouterFormScreen(1) },
        "router-new" to { RouterFormScreen(null) },
        "router-connect" to { RouterConnectScreen(null) },
        "router" to { RouterScreen(1) },
        "router-hotspot" to { RouterTabScreen(Lab, "hotspot", "مختبر MADIX") },
        "router-active" to { RouterTabScreen(Lab, "active", "مختبر MADIX") },
        "router-hosts" to { RouterTabScreen(Lab, "hosts", "مختبر MADIX") },
        "router-users" to { RouterTabScreen(Lab, "users", "مختبر MADIX") },
        "router-ppp" to { RouterTabScreen(Lab, "ppp", "مختبر MADIX") },
        "router-bindings" to { RouterTabScreen(Lab, "bindings", "مختبر MADIX") },
        "router-walled" to { RouterTabScreen(Lab, "walled", "مختبر MADIX") },
        "router-interfaces" to { RouterTabScreen(Lab, "interfaces", "مختبر MADIX") },
        "router-queues" to { RouterTabScreen(Lab, "queues", "مختبر MADIX") },
        "router-neighbors" to { RouterTabScreen(Lab, "neighbors", "مختبر MADIX") },
        "router-logs" to { RouterTabScreen(Lab, "logs", "مختبر MADIX") },
        "router-tools" to { RouterTabScreen(Lab, "tools", "مختبر MADIX") },
        "router-files" to { RouterTabScreen(Lab, "files", "مختبر MADIX") },
        "router-import" to { RouterTabScreen(Lab, "import", "مختبر MADIX") },
        "router-setup" to { RouterTabScreen(Lab, "setup", "مختبر MADIX") },
        "router-tasks" to { RouterTabScreen(Lab, "tasks", "مختبر MADIX") },
        "sessions" to { SessionsScreen(null) },
        "history" to { HistoryScreen(null) },
        "sites" to { SitesScreen() },
        "site" to { SiteScreen(1) },
        "site-form" to { SiteFormScreen(1) },
        "site-new" to { SiteFormScreen(null) },
        "tunnels" to { TunnelsScreen() },
        "cables" to { CablesScreen() },
        "cable-test" to { CableTestScreen(Lab, "ether2", "مختبر MADIX") },
        "cable-check" to { CableCheckScreen(1) },
        "power" to { PowerScreen() },
        "power-detail" to { PowerDetailScreen(1) },
        "power-limits" to { PowerDetailScreen(1) },
        "outages" to { OutagesScreen() },
        "outage" to { OutageScreen(1) },
        "outage-done" to { OutageScreen(2) },
        "outage-form" to { OutageFormScreen(1) },
        "outage-new" to { OutageFormScreen(null) },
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
        "lookup" to { LookupScreen(null) },
        "lookup-card" to { LookupScreen("40701113") },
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
        "system-security" to { SystemSettingsScreen("security") },
        "system-sync" to { SystemSettingsScreen("sync") },
        "system-notify" to { SystemSettingsScreen("notify") },
        "system-retention" to { SystemSettingsScreen("retention") },
        "system-backup" to { SystemSettingsScreen("backup") },
        "backups" to { BackupsScreen() },
        "drive" to { BackupsScreen() },
        "sub-settings" to { ModuleSettingsScreen("subscribers") },
        "subscriber" to { SubscriberScreen(20) },
        "subscriber-form" to { SubscriberFormScreen(20) },
        "subscriber-new" to { SubscriberFormScreen(null) },
        "plans" to { PlansScreen() },
        "plans-order" to { PlansScreen() },
        "plan-form" to { PlanFormScreen(1) },
        "plan-new" to { PlanFormScreen(null) },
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
        "task-form" to { TaskFormScreen(1) },
        "task-new" to { TaskFormScreen(null) },
        "field" to { FieldScreen() },
        "field-task" to { FieldTaskScreen(1) },
        "field-draft" to { FieldTaskScreen(3) },
        "expenses" to { ExpensesScreen() },
        "bills" to { BillsScreen() },
        "bill-new" to { BillsScreen() },
        "commissions" to { CommissionsScreen(null) },
        "whatif" to { WhatIfScreen() },
        "inventory" to { InventoryScreen() },
        "inventory-item" to { InventoryItemScreen(1) },
        "inventory-moves" to { InventoryMovesScreen() },
        "inventory-units" to { InventoryUnitsScreen() },
        "inventory-unit" to { InventoryUnitScreen(1) },
        "sms" to { SmsScreen() },
        "sms-log" to { SmsLogScreen() },
        "sms-message" to { SmsMessageScreen(1) },
        "sms-settings" to { SmsSettingsScreen() },
        "sms-country" to { SmsSettingsScreen() },
        "sms-provider" to { SmsSettingsScreen() },
        "employees" to { EmployeesScreen() },
        "employee-form" to { EmployeeFormScreen(2) },
        "employee-new" to { EmployeeFormScreen(null) },
        "audit" to { AuditScreen() },
        "jobs" to { JobsScreen() },
        "job" to { JobScreen(1) },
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
        "designs" to { DesignsScreen() },
        "designs-next" to { DesignsScreen() },
        "designs-cards" to { DesignsScreen() },
        "designs-network" to { DesignsScreen() },
        "designs-menu" to { DesignsScreen() },
        "designs-look" to { DesignsScreen() },
        "design-trial" to { Trying() },
        "networks" to { NetworksScreen() },
        "about" to { AboutScreen() },
        "server" to { ServerScreen() },
        "account" to { AccountScreen() },
        "account-code" to { AccountScreen() },
        "security" to { SecurityScreen() },
    )

    /** النافذة: الشاشة التي تفتح منها، ثم ما يُضغط فيها بالترتيب */
    private val openers = mapOf(
        "design-night" to "designs>الوضع الداكن",
        "area-new" to "areas>إضافة", "area-edit" to "areas>تعديل", "area-delete" to "areas>تعديل>حذف",
        "subs-filter" to "subscribers>تصفية", "subs-more" to "subscribers-top>المزيد", "sub-renew" to "subscriber>تجديد", "sub-money" to "subscriber>قيد مالي", "sub-suspend" to "subscriber>إيقاف",
        "sub-password" to "subscriber>كلمة المرور", "sub-bind" to "subscriber>ربط بالجهاز", "sub-delete" to "subscriber>حذف", "plan-delete" to "plan-form>حذف الباقة",
        "sales-filter" to "sales>تصفية", "sale-cancel" to "sale>إلغاء العملية", "sale-export" to "sale>تصدير",
        "commission-settings" to "commissions>العمولة والهدف",
        "distributor-pay" to "distributor>دفعة", "distributor-export" to "distributor>تصدير", "distributor-delete" to "distributor>حذف",
        "audit-filter" to "audit>تصفية", "employee-out" to "employee-form>إنهاء كل الجلسات", "employee-delete" to "employee-form>حذف الموظف",
        "telegram-unlink" to "telegram-links>إلغاء الربط", "server-backup" to "server>نسخة احتياطية الآن",
        "tasks-filter" to "tasks>تصفية", "task-finish" to "task>إنهاء المهمة", "task-part" to "task>صرف من المخزون", "task-cancel" to "task>إلغاء المهمة", "task-delete" to "task>حذف المهمة",
        "incident" to "ops-incidents>التفاصيل", "ops-report" to "ops-incidents>تسجيل بلاغ", "sms-template" to "sms-settings>قالب",
        "item-new" to "inventory>إضافة", "item-edit" to "inventory-item>تعديل", "item-in" to "inventory-item>إدخال", "item-out" to "inventory-item>صرف", "item-delete" to "inventory-item>حذف الصنف",
        "item-export" to "inventory>تصدير", "units-filter" to "inventory-units>تصفية", "unit-edit" to "inventory-unit>تعديل", "unit-delete" to "inventory-unit>حذف الجهاز", "moves-filter" to "inventory-moves>تصفية",
        "report-print" to "reports>طباعة", "report-period" to "reports>فترة مخصصة", "report-export" to "reports>المبيعات والتحصيل>تصدير",
        "bill-edit" to "bills>تعديل", "bill-pay" to "bills>تسجيل الدفع", "bill-delete" to "bills>حذف",
        "expense-new" to "expenses>إضافة", "day" to "expenses>إضافة>~20", "moment" to "outage-form>~20", "hour" to "outage-form>~20>التالي", "expense-edit" to "expenses>سولار للمولد", "partner" to "expenses>محمود سالم", "expense-month" to "expenses>${Fmt.month(Fmt.today().toString())}",
        "chat-info" to "chat>معلومات المحادثة", "ticket-new" to "support>تذكرة جديدة", "ticket-close" to "ticket>إغلاق التذكرة",
        "login-server" to "login>!Madix Nexus", "logout" to "settings>تسجيل الخروج", "menu-style" to "settings>تخصيص الاختصارات",
        "usage-cap" to "usage>تحديد السرعة", "usage-uncap" to "usage>~المقيّدون>رفع التقييد", "device-block" to "devices>حظر", "session-cut" to "sessions>قطع الاتصال",
        "map-node-new" to "map>إضافة إلى الخريطة>راوتر>هنا", "map-node-edit" to "map-node>تعديل", "map-node-delete" to "map-node>حذف",
        "cable-plan" to "cables>الفحص الدوري", "site-link" to "site>إضافة رابط", "site-delete" to "site>حذف", "outage-close" to "outage>إنهاء", "outage-days" to "outage-done>تعويض المشتركين", "outage-delete" to "outage>حذف",
        "tunnel-new" to "tunnels>إضافة", "tunnel" to "tunnels>أوامر جهاز MikroTik", "tunnel-delete" to "tunnels>حذف", "tunnel-keys" to "tunnels>أوامر جهاز MikroTik>مفاتيح جديدة", "line-delete" to "line-form>حذف", "link-delete" to "link-form>حذف",
        "router-add" to "routers>إضافة", "router-ping" to "router>Ping", "router-reboot" to "router>إعادة تشغيل", "router-ai" to "router>فحص ذكي", "router-delete" to "router-form>حذف",
        "router-cut" to "router-active>قطع", "router-block" to "router-hosts>حظر", "router-user-new" to "router-users>إضافة", "router-ppp-off" to "router-ppp>تعطيل",
        "router-binding-new" to "router-bindings>إضافة", "router-binding-delete" to "router-bindings>حذف", "router-walled-new" to "router-walled>إضافة", "router-walled-delete" to "router-walled>حذف",
        "router-port-off" to "router-interfaces>تعطيل", "router-port-locked" to "router-interfaces>محمي", "router-file-delete" to "router-files>حذف",
        "router-key" to "router-setup>تجديد المفتاح", "router-tasks-clear" to "router-tasks>حذف المعلّقة", "router-page" to "router-hotspot>نشر الصفحة الجاهزة", "filter-off" to "filter>إزالة من كل الأجهزة",
        "batch-push" to "batch>رفع للأجهزة", "batch-delete" to "batch>حذف الدفعة",
        "monitor-filter" to "monitor>تصفية", "monitor-block" to "monitor>~الدخول الخاطئ>حظر", "short-clear" to "shortener>إزالة>إزالة الأرقام",
        "card-password" to "card>2:كلمة المرور", "card-extend" to "card>تمديد", "card-reset" to "card>إعادة ضبط", "card-push" to "card>رفع", "card-notes" to "card>ملاحظات", "card-delete" to "card>حذف",
        "cards-filter" to "cards>تصفية", "cards-actions" to "cards>!~407>الإجراءات", "cards-move" to "cards>!~407>الإجراءات>نقل", "cards-export" to "cards>!~407>الإجراءات>تصدير",
        "account-delete" to "account-form>حذف الحساب",
        "backup-restore" to "backups>استعادة", "backup-delete" to "backups>حذف", "login-log-filter" to "login-log>تصفية", "hotspot-deploy" to "hotspot>نشر ملفات الربط",
        "page-preview" to "login-page>معاينة", "page-color" to "login-page>لون آخر", "page-deploy" to "login-page>نشر", "page-restore" to "login-page>استرجاع", "page-wipe" to "login-page-custom>حذف الكل",
        "ad-delete" to "ads>حذف", "alert-delete" to "alerts>حذف",
    )

    /** النوافذ من شاشاتها؛ ومع TOUR_ONLY=windows كلها */
    private fun openings(only: List<String>): List<Pair<String, @Composable () -> Unit>> {
        val from = screens().toMap()
        return openers.filterKeys { "windows" in only || it in only }.map { (name, way) -> name to from.getValue(way.substringBefore('>')) }
    }

    private fun design() = Designs.of(System.getenv("TOUR_DESIGN"))

    protected fun tour(mode: ThemeMode, asked: Boolean = false) {
        val only = System.getenv("TOUR_ONLY")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        if (asked) assumeTrue("بلا TOUR_ONLY", only.isNotEmpty())
        if (part != null) assumeTrue("بلا TOUR_PARTS", System.getenv("TOUR_PARTS") != null)
        val all = if (windows) openings(only) else screens().filter { only.isEmpty() || it.first in only }
        // شاشات متجاورة في كل جزء، فالمتشابهة منها تُحمَّل مرة واحدة
        val list = if (part == null) all else all.chunked((all.size + Parts - 1) / Parts).getOrNull(part).orEmpty()
        if (list.isEmpty()) return
        // TOUR_DESIGN=teal: الجولة نفسها بتصميم آخر من مكتبة التصاميم
        val design = design()
        // ما تعرضه الإعدادات والمكتبة على أنه المختار: الوضع والتصميم المصوَّران
        runBlocking {
            app.session.setTheme(mode)
            app.session.setDesigns(design.key, null)
        }
        var current by mutableStateOf(list.first())
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController(), LocalTiles provides tiles) {
                // كما في جذر التطبيق: خلفية واحدة والصفحات فوقها
                MadixTheme(mode, design = design) { Backdrop { key(current.first) { Alone(current.second) } } }
            }
        }
        // التصميم الأول بلا لاحقة، وغيره في مجلد باسمه: light-teal
        val folder = mode.name.lowercase() + if (design == Designs.Ice) "" else "-${design.key}"
        val cut = StringBuilder()
        val mixed = StringBuilder()
        val piled = StringBuilder()
        val missing = StringBuilder()
        list.forEach { screen ->
            val source = if (windows) openers.getValue(screen.first).substringBefore('>') else screen.first
            if (screen.first == "field-draft") runBlocking {
                val part = app.repo.fieldTasks().items.first()
                app.field.saveDraft(3, Visit(task = 3, note = "البطاريات سليمة، واستُبدلت واحدة.", item = part.id, itemName = part.name, unit = part.unit, qty = "1"))
                app.field.saveDraftPhoto(3, sitePhoto())
            }
            // المفضلة في شاشة واحدة من المكتبة
            if (source.startsWith("design")) runBlocking {
                app.session.setDesignFav(Designs.Teal.key, source == "designs-next")
            }
            if (source in Canned && !offline) moveTo(managed.value.url("/").toString().trimEnd('/'))
            current = screen
            settle()
            // نافذة لم تُفتح لا توقف الجولة: تُسجَّل وتُصوَّر الشاشة كما بقيت
            if (windows) runCatching { interact(screen.first) }.onFailure { missing.appendLine("${screen.first}: ${it.message.orEmpty().lineSequence().first().take(160)}") }
            // بلا اتصال: ما يُضغط عليه قد لا يصل، فتُصوَّر الشاشة كما بقيت
            else if (offline) { val _ = runCatching { interact(screen.first) } }
            else interact(screen.first)
            if (windows && compose.onAllNodes(isRoot()).fetchSemanticsNodes().size < 2) missing.appendLine("${screen.first}: بلا نافذة")
            // معاينة الفاتورة والطباعة والمصمم تُرسم خارج خيط الواجهة
            if (screen.first in setOf("invoice", "print", "print-filter", "designer")) {
                Thread.sleep(2500)
                settle()
            }
            compose.onRoot().captureRoboImage("build/shots/$place/$folder/${screen.first}.png")
            if (screen.first == "quick-turn") compose.onNodeWithContentDescription("الاختصارات").performTouchInput { cancel() }
            if (System.getenv("TOUR_TEXTS") != null) File("build/shots/$place/$folder/${screen.first}.tsv").writeText(places())
            val texts = texts()
            // سطر واحد لكل ملاحظة: كتل الأوامر طويلة
            fun StringBuilder.note(s: String) = appendLine("${screen.first}: ${s.replace('\n', ' ').take(180)}")
            texts.filter(::cutOff).map { it.layoutInput.text.text }.distinct().forEach { cut.note(it) }
            texts.mapNotNull(::brokenWord).distinct().forEach { cut.note("[كلمة مكسورة] $it") }
            hiddenValues().distinct().forEach { cut.note("[حقل] $it") }
            texts.mapNotNull(::outOfOrder).distinct().forEach { mixed.note(it) }
            // هاتف المعاينة المصغّر مرسوم فيه القائمة فوق الصفحة، بلا طبقة تفصلهما
            if (screen.first != "designs-menu") overlaps().distinct().forEach { piled.note(it) }
            if (source in Canned && !offline) moveTo(LocalServer.URL)
        }
        // النصوص المقطوعة بنقاط (…) للمراجعة: بعضها مقصود في القوائم الطويلة
        // بلا تسجيل الصور (تشغيل الاختبارات العادي) لا يُنشأ المجلد
        File("build/shots/$place/$folder").mkdirs()
        val tail = part?.let { "-${it + 1}" }.orEmpty()
        File("build/shots/$place/$folder/truncated$tail.txt").writeText(cut.toString())
        // كلمات لاتينية وأرقام انقلب ترتيبها داخل السطر العربي
        File("build/shots/$place/$folder/order$tail.txt").writeText(mixed.toString())
        // نص مرسوم فوق نص في الصفحة نفسها: يجب أن يبقى فارغاً
        File("build/shots/$place/$folder/overlap$tail.txt").writeText(piled.toString())
        if (windows) File("build/shots/$place/$folder/missing$tail.txt").writeText(missing.toString())
    }

    /** التطبيق كله وقت تجربة التصميم الآخر، وفوقه شريط التجربة */
    @Composable
    private fun Trying() {
        val s by app.session.state.collectAsState()
        CompositionLocalProvider(LocalScene provides null) {
            Looked(s, app.looks) {
                Backdrop {
                    MainShell()
                    TrialPill(true)
                }
            }
        }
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

    /** مكان كل نص في الصورة وحجمه ووزنه (TOUR_TEXTS=1): ليُقاس تباينه من البكسلات المرسومة نفسها */
    private fun places(): String {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
        // ما تحت ورقة أو نافذة مفتوحة مظلّل وليس للقراءة الآن
        val top = nodes.lastOrNull()?.root
        return nodes.filter { it.root === top }
            .mapNotNull { node ->
                val out = mutableListOf<TextLayoutResult>()
                val _ = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
                val r = out.firstOrNull() ?: return@mapNotNull null
                val box = node.boundsInRoot
                val style = r.layoutInput.style
                val size = with(r.layoutInput.density) { style.fontSize.toDp().value }
                listOf(box.left, box.top, box.right, box.bottom, size, style.fontWeight?.weight ?: 400, r.layoutInput.text.text.replace(Regex("\\s+"), " ")).joinToString("\t")
            }
            .joinToString("\n")
    }

    /**
     * نصّان مرسومان فوق بعضهما. ما يمر تحت شريط ثابت أو قائمة مفتوحة فوقه ليس تداخلاً: يُقارن ما في منطقة التمرير نفسها وحده،
     * وما هو خارجها كلها (الرأس والشريط السفلي) مع بعضه. والحقل نفسه عقدة تشمل عنوانه، فلا يُحسب.
     */
    private fun overlaps(): List<String> {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
        val top = nodes.lastOrNull()?.root
        fun area(n: SemanticsNode): Int = generateSequence(n.parent) { it.parent }.firstOrNull {
            SemanticsProperties.VerticalScrollAxisRange in it.config || SemanticsProperties.HorizontalScrollAxisRange in it.config || SemanticsProperties.PaneTitle in it.config
        }?.id ?: -1
        // القائمة الجانبية المغلقة خارج الشاشة، ونصوصها تتجمع عند حافتها
        val wide = 0f..<(top?.let { r -> compose.onAllNodes(isRoot()).fetchSemanticsNodes().firstOrNull { it.root === r } }?.size?.width?.toFloat() ?: 0f)
        // ما تغطيه بطاقة أمامه كله، كبطاقات الرزمة الخلفية
        fun covered(n: SemanticsNode) = generateSequence(n) { it.parent }.any { SemanticsProperties.HideFromAccessibility in it.config }
        val seen = nodes.filter { it.root === top && !covered(it) && SemanticsProperties.EditableText !in it.config && it.positionInRoot.x in wide && it.boundsInRoot.width > 2f && it.boundsInRoot.height > 2f }.map { n ->
            val out = mutableListOf<TextLayoutResult>()
            val _ = n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
            Triple(n, area(n), out.firstOrNull()?.layoutInput?.text?.text.orEmpty())
        }.filter { it.third.isNotBlank() }
        return seen.flatMapIndexed { i, (a, where, text) ->
            seen.drop(i + 1).filter { (b, other, _) ->
                val over = a.boundsInRoot.intersect(b.boundsInRoot)
                where == other && over.width > 3f && over.height > 0.3f * minOf(a.boundsInRoot.height, b.boundsInRoot.height)
            }.map { "$text فوق ${it.third}" }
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

    /** كلمة انقسمت بين سطرين لأن مكانها أضيق منها */
    private fun brokenWord(r: TextLayoutResult): String? {
        val text = r.layoutInput.text.text
        val at = (0 until r.lineCount - 1).map { r.getLineEnd(it) }.firstOrNull { it in 1 until text.length && text[it - 1].isLetter() && text[it].isLetter() } ?: return null
        return "${text.take(at)}|${text.drop(at)}"
    }

    /** قيم حقول من سطر واحد أعرض من مكانها الظاهر، كرقم اختفى خلف وحدته */
    private fun hiddenValues(): List<String> =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val out = mutableListOf<TextLayoutResult>()
                val _ = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
                val r = out.firstOrNull() ?: return@mapNotNull null
                r.layoutInput.text.text.takeIf { it.isNotEmpty() && r.lineCount == 1 && r.size.width > node.size.width + 1 }
            }

    /** النص إن رُسمت فيه كلمة لاتينية أو رقم بغير ترتيبه، ومعه موضع الخلل؛ من أماكن الحروف المرسومة فعلاً */
    private fun outOfOrder(shown: TextLayoutResult): String? {
        // نسخة الفحص لا تعرف اتجاه الواجهة، فتقرأ «68:D7:9A» من اليسار وهي مرسومة من اليمين. يُقاس النص من جديد كما يُرسم.
        // والنص في صف يُسحب أفقياً عرضه بلا حد، فتفقد أماكنه دقتها: يُقاس بعرضه هو
        val r = with(shown.layoutInput) {
            TextMeasurer(fontFamilyResolver, LocaleList("ar"), density, layoutDirection)
                .measure(text, style, overflow, softWrap, maxLines, constraints = if (constraints.hasBoundedWidth) constraints else Constraints())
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
        if (r.getParagraphDirection(0) != ResolvedTextDirection.Rtl) {
            // كلام عربي بأرقام فُرض اتجاهه من اليسار: يقفز عدده إلى آخره. كتل الأوامر مستثناة
            val forced = words.size > 1 && text.any { it in '\u0621'..'\u064A' } && text.any { it.isDigit() } && text.count { it == '\n' } < 3
            return if (forced) "$text   ← من اليسار" else null
        }
        for ((a, b) in words.zipWithNext()) {
            // كلمتان متجاورتان: اللاتينيتان والرقم ووحدته من اليسار، وما فيه عربية من اليمين
            val between = text.substring(a.last + 1, b.first)
            if (!sameLine(a.last, b.first) || between.any { it != ' ' && it != '\u00A0' && it !in Marks }) continue
            // بينهما حد عزل: قيمتان لكل منهما ترتيبها، وتتواليان من اليمين كأي سطر عربي
            if ('\u2066' in between || '\u2069' in between) continue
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
        "designs-next" to "الفيروزي", "designs-cards" to "الفيروزي>الكروت", "designs-network" to "الفيروزي>الشبكة", "designs-menu" to "الفيروزي>القائمة",
        "menu" to "القائمة", "menu-search" to "القائمة", "menu-open" to "القائمة", "menu-tap" to "القائمة>الإدارة", "quick" to "إجراءات سريعة", "quick-turn" to "إجراءات سريعة", "quick-long" to "إجراءات سريعة",
        "quick-arrange" to "إجراءات سريعة>تخصيص",
        "dash-online" to "المتصلون الآن", "dash-traffic" to "Mbps", "dash-routers" to "أجهزة MikroTik", "dash-subs" to "إجمالي المشتركين",
        "dash-cards" to "نشطة", "dash-money" to "مبيعات اليوم|المبيعات",
        "lines-alerts" to "التنبيهات", "links-limits" to "الحدود والتنبيه", "logins-alert" to "الإعدادات", "bill-new" to "فاتورة جديدة", "ops-complaint" to "تسجيل بلاغ",
        "power-limits" to "الحدود", "drive" to "Google Drive", "sms-country" to "~فلسطين", "sms-provider" to "2:TweetSMS", "account-code" to "ربط حسابي",
        "usage-settings" to "الكشف والتنبيه", "plans-order" to "ترتيب الباقات",
        "map-layers" to "الطبقات", "map-search" to "بحث في الخريطة", "map-heat" to "الطبقات>الاستهلاك>تكبير", "map-replay" to "الطبقات>إعادة تشغيل اليوم>اليوم السابق",
        "map-add" to "إضافة إلى الخريطة", "map-aim" to "تحريك", "map-place" to "إضافة إلى الخريطة>جهاز MikroTik>هنا", "map-link" to "رابط",
        "map-3d" to "الخريطة ثلاثية الأبعاد>كل الشبكة", "map-3d-site" to "الخريطة ثلاثية الأبعاد",
    )

    private fun node(): Long = if (offline) 1 else runBlocking { app.repo.map() }.nodes.first().id

    /** بيانات التجربة بلا حسابات خاصة: يُنشأ واحد في أول جولة */
    private fun account(): Long = if (offline) 1 else runBlocking {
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
        if (windows) return openers.getValue(name).split('>').drop(1).forEach(::tap)
        if (app.session.current.menuButton != (name == "home-top")) {
            runBlocking { app.session.setMenuButton(name == "home-top") }
            settle()
        }
        // أسماء من كلمتين طويلتين تختبر اتساع العجلة
        if (name.startsWith("quick")) {
            val long = listOf("العمولات والأهداف", "الدخول إلى الأجهزة", "النسخ الاحتياطي", "الانقطاعات", "الفواتير والعقود", "الأبراج والمواقع")
            runBlocking { app.session.setQuick(if (name == "quick-long") long else emptyList()) }
            compose.waitForIdle()
        }
        // الأقسام مطوية أول مرة؛ ومفتوح منها ما تُرك مفتوحاً
        if (name.startsWith("menu")) {
            runBlocking { app.session.setMenuOpen(if (name == "menu-open") setOf("الكروت") else emptySet()) }
            compose.waitForIdle()
        }
        if (name == "design-trial") {
            app.looks.start(Designs.all.first { it != design() }, dark = app.session.current.theme != ThemeMode.Light)
            settle()
            return
        }
        // الرئيسية وهي تُسحب: الرأس فوق ما يمرّ تحته، أول السحب ثم بعيداً عن أولها
        if (name == "home-half" || name == "home-down") {
            val far = with(compose.density) { (if (name == "home-half") 190.dp else 620.dp).toPx() }
            compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and hasScrollToNodeAction())[0]
                .performSemanticsAction(SemanticsActions.ScrollBy) { by -> val _ = by(0f, far) }
            return settle()
        }
        // باقة من وسط الباقات الملوّنة
        if (name == "cards-pick") {
            if (design().board?.pile in listOf(Pile.Deck, Pile.Fan, Pile.Slide)) {
                // الرزمة: تُقلَّب إلى التالية ثم تُختار. وسط الشاشة للتي في الأمام
                fun front() = compose.onAllNodes(hasText("باقة") and hasClickAction()).let { all ->
                    val middle = compose.onRoot().fetchSemanticsNode().size.width / 2f
                    all[all.fetchSemanticsNodes().withIndex().minBy { (_, n) -> (n.boundsInRoot.center.x - middle).absoluteValue }.index]
                }
                front().performTouchInput { swipeRight() }
                settle()
                front().performTouchInput { click() }
                return settle()
            }
            // أعلى البطاقة: ما تحته قد تغطيه بطاقة أخرى
            if (design().board != null) compose.onAllNodes(hasText("أسبوع") and hasClickAction())[0].performTouchInput { click(Offset(centerX, 24.dp.toPx())) }
            return settle()
        }
        if (name.startsWith("subs-import-")) return sorted(name.removePrefix("subs-import-"))
        // خيار السرعة فوق الرسم، في تصميم خياراته ظاهرة. ومنه تُفتح نافذتها حيث لا مربع لها
        val tabs = design().board?.takeIf { it.tabs }
        if (name == "home-speed") return if (tabs != null) tap("السرعة") else Unit
        val steps = if (name == "dash-traffic" && tabs != null && Block.Money in tabs.blocks) "السرعة>السرعة الآن" else taps[name]
        // خطوات متتابعة بينها >
        steps?.split('>')?.forEach(::tap) ?: return
        // لفّتان ونصف: عنصر يخرج وآخر يغيب والإصبع ما زال عليها
        if (name == "quick-turn") {
            compose.onNodeWithContentDescription("الاختصارات").performTouchInput {
                down(Offset(width * 0.2f, height * 0.72f))
                repeat(20) { moveBy(Offset(width * 0.018f, -height * 0.012f), 16) }
                repeat(20) { moveBy(Offset(width * 0.012f, height * 0.010f), 16) }
            }
            settle()
        }
        if (name == "menu-search") {
            compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("كروت")
            settle()
        }
    }

    /** ~ في أوله: جزء من النص يكفي، و"2:" في أوله: الثاني في الشاشة، و! في أوله: ضغطة طويلة، و| بين اسمين: الموجود منهما */
    private fun tap(step: String) {
        if ('|' in step) {
            val names = step.split('|')
            names.firstOrNull { compose.onAllNodes(hasText(it)).fetchSemanticsNodes().isNotEmpty() }?.let { return tap(it) }
            // لم يُبنَ أيّ منها بعد: يُبحث عنها بالتمرير واحداً واحداً
            return check(names.any { runCatching { tap(it) }.isSuccess }) { "لا يوجد «$step»" }
        }
        val long = step.startsWith("!")
        val tap = step.removePrefix("!")
        val nth = tap.substringBefore(':', "").toIntOrNull() ?: 1
        val part = tap.startsWith("~")
        val label = tap.removePrefix("~").removePrefix("$nth:")
        // القائمة الجانبية المغلقة مرسومة خارج الشاشة، وفيها أسماء تشبه ما في الصفحة. وما تغطيه نافذة لا يُضغط
        val roots = compose.onAllNodes(isRoot()).fetchSemanticsNodes()
        val width = roots.first().size.width
        val top = roots.last().root
        val named = (hasContentDescription(label) or hasText(label, substring = part)) and SemanticsMatcher("في النافذة العليا") { it.root === top }
        val target = named and SemanticsMatcher("ضمن عرض الشاشة") { it.positionInRoot.x in 0f..<width.toFloat() }
        if (compose.onAllNodes(target).fetchSemanticsNodes().isEmpty()) {
            // خيار في آخر صف أفقي، أو ما لم يُبنَ بعد في أسفل الصفحة
            val beside = compose.onAllNodes(named and hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange)))
            if (beside.fetchSemanticsNodes().isNotEmpty()) beside[0].performScrollTo() else {
                // سطور الشرائح قبل الصفحة: تمريرها إلى آخرها يُخرج السطور من الشاشة
                val lists = compose.onAllNodes(hasScrollToNodeAction() and SemanticsMatcher("في النافذة العليا") { it.root === top })
                val rows = lists.fetchSemanticsNodes().indices.sortedBy { SemanticsProperties.HorizontalScrollAxisRange !in lists[it].fetchSemanticsNode().config }
                check(rows.any { runCatching { lists[it].performScrollToNode(target) }.isSuccess }) { "لا يوجد «$label»" }
            }
        }
        // بطاقة المتصلين قد يكون وسطها خيارات الرسم: يُضغط اسمها
        val title = if (label in Heroes) compose.onAllNodes(hasText(label), useUnmergedTree = true) else null
        if (title != null && title.fetchSemanticsNodes().isNotEmpty()) {
            title[0].performScrollTo().performTouchInput { click() }
            return settle()
        }
        val node = compose.onAllNodes(target)[nth - 1]
        // على شاشة قصيرة قد يكون أسفل ما يظهر من نافذته؛ وما لا يُمرَّر أصلاً يُضغط مكانه
        if (compose.onAllNodes(target and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().size >= nth) {
            node.performScrollTo()
            // ما بقي خلف الشريط السفلي يُرفع فوقه، وإلا وقعت الضغطة على الشريط نفسه. والنافذة المفتوحة فوقه لا شريط فيها
            val windows = compose.onAllNodes(isRoot())
            val under = node.getBoundsInRoot().bottom - (windows[0].getBoundsInRoot().bottom - 150.dp)
            val lists = compose.onAllNodes(hasScrollToNodeAction())
            if (windows.fetchSemanticsNodes().size == 1 && under > 0.dp && lists.fetchSemanticsNodes().isNotEmpty()) {
                lists[0].performSemanticsAction(SemanticsActions.ScrollBy) { by -> val _ = by(0f, with(compose.density) { under.toPx() }) }
                compose.waitForIdle()
            }
        }
        if (long) node.performSemanticsAction(SemanticsActions.OnLongClick) else node.performClick()
        settle()
    }

    private val Heroes = listOf("المتصلون الآن", "السرعة الآن")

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
