package com.madixnexus.desktop.ui.shots

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.LocalServer
import com.madixnexus.desktop.TestContext
import com.madixnexus.desktop.compat.BackDispatcher
import com.madixnexus.desktop.compat.LocalBack
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.field.Visit
import com.madixnexus.desktop.core.map.TileStore
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.KeyResult
import com.madixnexus.desktop.core.Passkeys
import com.madixnexus.desktop.core.net.Upload
import com.madixnexus.desktop.core.push.PushPrefs
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.data.with
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.MainNav
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.nav.AboutR
import com.madixnexus.desktop.ui.nav.AccountFormR
import com.madixnexus.desktop.ui.nav.AccountR
import com.madixnexus.desktop.ui.nav.AccountsR
import com.madixnexus.desktop.ui.nav.AdFormR
import com.madixnexus.desktop.ui.nav.AlertsR
import com.madixnexus.desktop.ui.nav.AreasR
import com.madixnexus.desktop.ui.nav.AssistantR
import com.madixnexus.desktop.ui.nav.AuditR
import com.madixnexus.desktop.ui.nav.BackupsR
import com.madixnexus.desktop.ui.nav.BatchR
import com.madixnexus.desktop.ui.nav.BatchesR
import com.madixnexus.desktop.ui.nav.BillingR
import com.madixnexus.desktop.ui.nav.BillsR
import com.madixnexus.desktop.ui.nav.CableCheckR
import com.madixnexus.desktop.ui.nav.CableTestR
import com.madixnexus.desktop.ui.nav.CablesR
import com.madixnexus.desktop.ui.nav.CardFilters
import com.madixnexus.desktop.ui.nav.CardR
import com.madixnexus.desktop.ui.nav.CardsR
import com.madixnexus.desktop.ui.nav.CategoriesR
import com.madixnexus.desktop.ui.nav.CategoryFormR
import com.madixnexus.desktop.ui.nav.ChatR
import com.madixnexus.desktop.ui.nav.CommissionsR
import com.madixnexus.desktop.ui.nav.ControlR
import com.madixnexus.desktop.ui.nav.DesignsR
import com.madixnexus.desktop.ui.nav.DeviceLoginsR
import com.madixnexus.desktop.ui.nav.DistributorFormR
import com.madixnexus.desktop.ui.nav.DistributorR
import com.madixnexus.desktop.ui.nav.DistributorsR
import com.madixnexus.desktop.ui.nav.EmployeeFormR
import com.madixnexus.desktop.ui.nav.EmployeesR
import com.madixnexus.desktop.ui.nav.ExpensesR
import com.madixnexus.desktop.ui.nav.FieldR
import com.madixnexus.desktop.ui.nav.FieldTaskR
import com.madixnexus.desktop.ui.nav.FilterR
import com.madixnexus.desktop.ui.nav.GenerateR
import com.madixnexus.desktop.ui.nav.HistoryR
import com.madixnexus.desktop.ui.nav.HotspotAdsR
import com.madixnexus.desktop.ui.nav.HotspotR
import com.madixnexus.desktop.ui.nav.ImportR
import com.madixnexus.desktop.ui.nav.InboxR
import com.madixnexus.desktop.ui.nav.InventoryItemR
import com.madixnexus.desktop.ui.nav.InventoryMovesR
import com.madixnexus.desktop.ui.nav.InventoryR
import com.madixnexus.desktop.ui.nav.InventoryUnitR
import com.madixnexus.desktop.ui.nav.InventoryUnitsR
import com.madixnexus.desktop.ui.nav.InvoiceR
import com.madixnexus.desktop.ui.nav.JobR
import com.madixnexus.desktop.ui.nav.JobsR
import com.madixnexus.desktop.ui.nav.LineFormR
import com.madixnexus.desktop.ui.nav.LineR
import com.madixnexus.desktop.ui.nav.LinesR
import com.madixnexus.desktop.ui.nav.LinkFormR
import com.madixnexus.desktop.ui.nav.LinkR
import com.madixnexus.desktop.ui.nav.LinksR
import com.madixnexus.desktop.ui.nav.LoginLogR
import com.madixnexus.desktop.ui.nav.LoginPageR
import com.madixnexus.desktop.ui.nav.LookupR
import com.madixnexus.desktop.ui.nav.MainR
import com.madixnexus.desktop.ui.nav.MapR
import com.madixnexus.desktop.ui.nav.MetroR
import com.madixnexus.desktop.ui.nav.ModuleSettingsR
import com.madixnexus.desktop.ui.nav.MonitorR
import com.madixnexus.desktop.ui.nav.NetDevicesR
import com.madixnexus.desktop.ui.nav.NetworksR
import com.madixnexus.desktop.ui.nav.NewSaleR
import com.madixnexus.desktop.ui.nav.NotifyR
import com.madixnexus.desktop.ui.nav.OperationsR
import com.madixnexus.desktop.ui.nav.OutageFormR
import com.madixnexus.desktop.ui.nav.OutageR
import com.madixnexus.desktop.ui.nav.OutageSettingsR
import com.madixnexus.desktop.ui.nav.OutagesR
import com.madixnexus.desktop.ui.nav.PageFileR
import com.madixnexus.desktop.ui.nav.PagePickR
import com.madixnexus.desktop.ui.nav.PasskeysR
import com.madixnexus.desktop.ui.nav.PlanFormR
import com.madixnexus.desktop.ui.nav.PlansR
import com.madixnexus.desktop.ui.nav.PowerDetailR
import com.madixnexus.desktop.ui.nav.PowerR
import com.madixnexus.desktop.ui.nav.PrintR
import com.madixnexus.desktop.ui.nav.RadiusR
import com.madixnexus.desktop.ui.nav.ReportsR
import com.madixnexus.desktop.ui.nav.RouterConnectR
import com.madixnexus.desktop.ui.nav.RouterFormR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.RouterTabR
import com.madixnexus.desktop.ui.nav.RoutersR
import com.madixnexus.desktop.ui.nav.SaleR
import com.madixnexus.desktop.ui.nav.SalesR
import com.madixnexus.desktop.ui.nav.SearchR
import com.madixnexus.desktop.ui.nav.SecurityR
import com.madixnexus.desktop.ui.nav.ServerR
import com.madixnexus.desktop.ui.nav.SessionsR
import com.madixnexus.desktop.ui.nav.SettingsR
import com.madixnexus.desktop.ui.nav.ShortenerR
import com.madixnexus.desktop.ui.nav.SiteFormR
import com.madixnexus.desktop.ui.nav.SiteR
import com.madixnexus.desktop.ui.nav.SitesR
import com.madixnexus.desktop.ui.nav.SmartImportR
import com.madixnexus.desktop.ui.nav.SmsLogR
import com.madixnexus.desktop.ui.nav.SmsMessageR
import com.madixnexus.desktop.ui.nav.SmsR
import com.madixnexus.desktop.ui.nav.SmsSettingsR
import com.madixnexus.desktop.ui.nav.SubscriberFormR
import com.madixnexus.desktop.ui.nav.SubscriberR
import com.madixnexus.desktop.ui.nav.SubscribersR
import com.madixnexus.desktop.ui.nav.SupportR
import com.madixnexus.desktop.ui.nav.SystemSettingsR
import com.madixnexus.desktop.ui.nav.TaskFormR
import com.madixnexus.desktop.ui.nav.TaskR
import com.madixnexus.desktop.ui.nav.TasksR
import com.madixnexus.desktop.ui.nav.TelegramLinksR
import com.madixnexus.desktop.ui.nav.TelegramR
import com.madixnexus.desktop.ui.nav.TemplateR
import com.madixnexus.desktop.ui.nav.TicketR
import com.madixnexus.desktop.ui.nav.TransferR
import com.madixnexus.desktop.ui.nav.TunnelsR
import com.madixnexus.desktop.ui.nav.UsageR
import com.madixnexus.desktop.ui.nav.WhatIfR
import com.madixnexus.desktop.ui.nav.WidgetsR
import com.madixnexus.desktop.ui.nav.YearReviewR
import com.madixnexus.desktop.ui.screens.cards.bytes
import com.madixnexus.desktop.ui.screens.network.LocalTiles
import com.madixnexus.desktop.ui.theme.Designs
import com.madixnexus.desktop.ui.theme.Looked
import com.madixnexus.desktop.ui.theme.Type
import com.madixnexus.desktop.ui.widget.WidgetKind
import java.awt.BasicStroke
import java.awt.Color
import java.awt.GradientPaint
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.add
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * جولة على صفحات التطبيق كلها في نافذته ببيانات الخادم المحلي (dev/local-server.sh)، بالفاتح والداكن.
 * تعمل مع TOUR_ONLY فقط: all، أو أسماء صفحات بعينها، أو windows للنوافذ التي تفتح من الأزرار. والصور في build/shots/.
 * TOUR_SIZE=1536x864@1.25 مقاس النافذة وتكبير ويندوز، وTOUR_MODE=dark,black الأوضاع، وTOUR_DESIGN=teal التصميم.
 * الجولة أجزاء تعمل معاً: TOUR_ONLY=all ./gradlew test --tests '*TourPart*' -Pforks=3
 */
abstract class TourPart(private val part: Int) {
    @Test fun light() = Tour(part).go(ThemeMode.Light)

    @Test fun dark() = Tour(part).go(ThemeMode.Dark)

    @Test fun black() = Tour(part).go(ThemeMode.Black)
}

class TourPart1 : TourPart(0)

class TourPart2 : TourPart(1)

class TourPart3 : TourPart(2)

private const val Parts = 3

/** شاشات يجيب عنها رد جاهز لا الخادم المحلي */
private val Canned = setOf("server", "tunnels")

private const val TunnelScript = """{"ok":true,"id":1,"name":"برج الرمال","address":"10.66.0.2","script":"/interface wireguard add name=madix-tunnel listen-port=13231 private-key=\"EXAMPLE-KEY\"\n/ip address add address=10.66.0.2/24 interface=madix-tunnel\n/interface wireguard peers add interface=madix-tunnel public-key=\"EXAMPLE-KEY\" endpoint-address=panel.example.net endpoint-port=51820 allowed-address=10.66.0.0/24 persistent-keepalive=25s"}"""

/** جهاز المختبر: وحده يرد على الأوامر المباشرة (محاكي RouterOS في الخادم المحلي) */
private const val Lab = 7L

internal class Tour(private val part: Int) {
    private lateinit var app: AppContainer
    private lateinit var ui: SkikoComposeUiTest
    private lateinit var nav: NavHostController
    private val back = BackDispatcher()

    // بلاطات الخريطة مولّدة محلياً
    private val tiles by lazy { TileStore(OkHttpClient.Builder().addInterceptor(FakeTiles).build()) }

    private fun env(name: String) = System.getenv(name)?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    fun go(mode: ThemeMode) {
        val only = env("TOUR_ONLY")
        assumeTrue("بلا TOUR_ONLY", only.isNotEmpty())
        assumeTrue("وضع غير مطلوب", mode.name.lowercase() in env("TOUR_MODE").ifEmpty { listOf("light", "dark") })
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        val windows = only.first().let { it == "windows" || it in openers }
        app = AppContainer(TestContext.app, PlainVault(), Hello)
        runBlocking { LocalServer.signIn(app) }
        val from = screens()
        val all = if (windows) openers.filterKeys { "windows" in only || it in only }.toList() else from.filter { "all" in only || it.first in only }.map { it.first to it.first }
        // صفحات متجاورة في كل جزء، فالمتشابهة منها تُحمَّل مرة واحدة
        val list = all.chunked((all.size + Parts - 1) / Parts).getOrNull(part).orEmpty()
        if (list.isEmpty()) return
        val design = Designs.of(System.getenv("TOUR_DESIGN"))
        runBlocking {
            app.session.setTheme(mode)
            app.session.setDesigns(design.key, null)
            app.session.setPush { PushPrefs(on = true, asked = true, quiet = true) }
        }
        app.opening.end()
        val size = System.getenv("TOUR_SIZE") ?: "1440x900@1"
        val (w, h, scale) = checkNotNull(Regex("""(\d+)x(\d+)@([\d.]+)""").matchEntire(size)) { size }.destructured
        val dir = File("build/shots/${if (windows) "windows" else "tour"}-$size/${mode.name.lowercase()}${if (design == Designs.Ice) "" else "-${design.key}"}").apply { mkdirs() }
        val density = Density(scale.toFloat())
        SkikoComposeUiTest((w.toInt() * scale.toFloat()).roundToInt(), (h.toInt() * scale.toFloat()).roundToInt(), density = density).runTest {
            ui = this
            setContent {
                nav = rememberNavController()
                val s by app.session.state.collectAsState()
                CompositionLocalProvider(LocalApp provides app, LocalContext provides TestContext.app, LocalBack provides back, LocalTiles provides tiles, LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Looked(s, app.looks) { Backdrop { MainNav(nav) } }
                }
            }
            settle()
            val notes = List(5) { StringBuilder() }
            val (cut, mixed, piled, missing, timing) = notes
            val routes = from.toMap()
            for ((name, way) in list) {
                val source = way.substringBefore('>')
                val route = routes[source]
                if (route == null) {
                    missing.appendLine("$name: لا صفحة $source")
                    continue
                }
                val began = System.nanoTime()
                fun StringBuilder.note(s: String) = appendLine("$name: ${s.replace('\n', ' ').take(180)}")
                runCatching {
                    if (source in Canned) moveTo(managed.value.url("/").toString().trimEnd('/'))
                    prepare(name, source)
                    runOnUiThread { nav.navigate(route()) { popUpTo<MainR> { inclusive = true }; restoreState = false } }
                    settle()
                    if (windows) {
                        if (source == "login-page-custom") tap("صفحتي")
                        way.split('>').drop(1).forEach(::tap)
                    } else interact(name)
                }.onFailure { missing.note(it.toString().lineSequence().first()); File(dir, "$name.error").writeText(it.stackTraceToString()) }
                if (windows && onAllNodes(isRoot()).fetchSemanticsNodes().size < 2) missing.note("بلا نافذة")
                // معاينة الفاتورة والطباعة والمصمم تُرسم خارج خيط الواجهة
                if (source in setOf("invoice", "print", "print-filter", "designer")) {
                    Thread.sleep(2500)
                    settle()
                }
                File(dir, "$name.png").writeBytes(checkNotNull(Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)).bytes)
                if (System.getenv("TOUR_TEXTS") != null) File(dir, "$name.tsv").writeText(places())
                val texts = texts()
                texts.filter(::cutOff).map { it.layoutInput.text.text }.distinct().forEach { cut.note(it) }
                texts.mapNotNull(::brokenWord).distinct().forEach { cut.note("[كلمة مكسورة] $it") }
                hiddenValues().distinct().forEach { cut.note("[حقل] $it") }
                texts.mapNotNull(::outOfOrder).distinct().forEach { mixed.note(it) }
                overlaps().distinct().forEach { piled.note(it) }
                timing.note("${(System.nanoTime() - began) / 1_000_000}")
                if (source in Canned) moveTo(LocalServer.URL)
                if (name == "menu-search") onAllNodes(hasSetTextAction()).onFirst().performTextClearance()
                // نافذة بقيت مفتوحة لا تغطي الصفحة التالية
                closeWindows()
            }
            listOf("truncated", "order", "overlap", "missing", "time").zip(notes).forEach { (file, text) -> File(dir, "$file-${part + 1}.txt").writeText(text.toString()) }
        }
        if (managed.isInitialized()) managed.value.close()
    }

    private fun closeWindows() {
        repeat(4) {
            if (ui.onAllNodes(isRoot()).fetchSemanticsNodes().size < 2) return
            ui.onAllNodes(isRoot()).onLast().performKeyInput { pressKey(Key.Escape) }
            settle()
        }
        ui.runOnUiThread { nav.navigate(AboutR) { popUpTo(nav.graph.id) { inclusive = true } } }
        settle()
    }

    private fun prepare(name: String, source: String) = runBlocking {
        app.session.setMenuOpen(emptySet())
        if (source == "field-draft") {
            val item = app.repo.fieldTasks().items.first()
            app.field.saveDraft(3, Visit(task = 3, note = "البطاريات سليمة، واستُبدلت واحدة.", item = item.id, itemName = item.name, unit = item.unit, qty = "1"))
            app.field.saveDraftPhoto(3, sitePhoto())
        }
        if ((source.startsWith("page-") || source == "login-page-custom") && !app.repo.loginPage().custom.has) app.repo.customUpload(
            listOf(Upload("files[0]", "login.html", "text/html", OwnPage.toByteArray()), Upload("files[1]", "style.css", "text/css", OwnStyle.toByteArray())),
            paths = mapOf(0 to "login.html", 1 to "css/style.css"),
        )
        if (source.startsWith("design")) app.session.setDesignFav(Designs.Teal.key, source == "designs-next")
        // أسماء من كلمتين طويلتين تختبر اتساع العجلة
        val long = listOf("العمولات والأهداف", "الدخول إلى الأجهزة", "النسخ الاحتياطي", "الانقطاعات", "الفواتير والعقود", "الأبراج والمواقع")
        app.session.setQuick(if (name == "quick-long") long else emptyList())
        app.widgets.let { w -> WidgetKind.entries.forEach { if (source == "widgets" && it == WidgetKind.Network) w.add(it, true) else w.remove(it) } }
    }

    /** جهاز يدعم Windows Hello، فتظهر أزراره. لا يُنشأ عليه مفتاح */
    private object Hello : Passkeys {
        override val supported = true
        override suspend fun create(options: String) = KeyResult.None
        override suspend fun get(options: String, quiet: Boolean) = KeyResult.None
        override suspend fun forget(options: String, credentialId: String) = Unit
        override suspend fun keepOnly(accepted: String) = Unit
    }

    /** صفحة دخول من صنع الزبون: لصفحات عرض ملفاتها وتحديد حقولها */
    private val OwnPage = """
        <!DOCTYPE html>
        <html dir="rtl" lang="ar">
        <head><meta charset="utf-8"><title>شبكة المجرة</title><link rel="stylesheet" href="css/style.css"></head>
        <body>
          <main>
            <h1>شبكة المجرة</h1>
            <form name="login" action="${'$'}(link-login-only)" method="post">
              <input type="hidden" name="dst" value="${'$'}(link-orig)">
              <input name="username" type="text" placeholder="رقم الكرت">
              <input name="password" type="password" placeholder="كلمة المرور">
              <button type="submit">دخول</button>
            </form>
          </main>
        </body>
        </html>
    """.trimIndent()

    private val OwnStyle = "body {\n  margin: 0;\n  font-family: sans-serif;\n  background: #0b4fd0;\n}\n\nmain {\n  max-width: 360px;\n  margin: 12vh auto;\n  padding: 28px;\n  border-radius: 22px;\n  background: #fff;\n}\n"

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

    /** تنتقل الجلسة إلى خادم آخر كما يفعل الدخول إليه */
    private suspend fun signTo(server: String) {
        val s = app.session.current
        app.session.signIn(server, s.tenant, s.token!!, s.user!!, s.network!!, "owner1")
    }

    private fun moveTo(server: String) = runBlocking { signTo(server) }

    /** صورة مرسومة تقوم مقام صورة الموقع */
    private fun sitePhoto(): ByteArray {
        val image = BufferedImage(1200, 900, BufferedImage.TYPE_INT_RGB)
        image.createGraphics().run {
            paint = GradientPaint(0f, 0f, Color(0x6FB1F2), 0f, 900f, Color(0xF6E3C4))
            fillRect(0, 0, 1200, 900)
            color = Color(0x3B4252)
            stroke = BasicStroke(12f)
            drawLine(560, 900, 610, 180)
            drawLine(680, 900, 630, 180)
            for (i in 0..6) drawLine(568 + i * 6, 820 - i * 92, 672 - i * 6, 760 - i * 92)
        }
        return ByteArrayOutputStream().also { ImageIO.write(image, "jpg", it) }.toByteArray()
    }

    private fun screens(): List<Pair<String, () -> Any>> = listOf(
        "home" to { MainR },
        "home-half" to { MainR },
        "home-down" to { MainR },
        "dash-online" to { MainR },
        "dash-traffic" to { MainR },
        "dash-routers" to { MainR },
        "dash-subs" to { MainR },
        "dash-cards" to { MainR },
        "dash-money" to { MainR },
        "menu-open" to { MainR },
        "menu-search" to { MainR },
        "quick-long" to { MainR },
        "quick" to { MainR },
        "quick-turn" to { MainR },
        "quick-arrange" to { MainR },
        "network" to { RoutersR() },
        "cards" to { CardsR() },
        "cards-pick" to { CardsR() },
        "subscribers" to { SubscribersR() },
        "sales" to { SalesR() },
        "routers" to { RoutersR() },
        "routers-area" to { RoutersR(area = 1) },
        "router-form" to { RouterFormR(1) },
        "router-new" to { RouterFormR(null) },
        "router-connect" to { RouterConnectR(null) },
        "router" to { RouterR(1) },
        "router-hotspot" to { RouterTabR(Lab, "hotspot", "مختبر MADIX") },
        "router-active" to { RouterTabR(Lab, "active", "مختبر MADIX") },
        "router-hosts" to { RouterTabR(Lab, "hosts", "مختبر MADIX") },
        "router-users" to { RouterTabR(Lab, "users", "مختبر MADIX") },
        "router-ppp" to { RouterTabR(Lab, "ppp", "مختبر MADIX") },
        "router-bindings" to { RouterTabR(Lab, "bindings", "مختبر MADIX") },
        "router-walled" to { RouterTabR(Lab, "walled", "مختبر MADIX") },
        "router-interfaces" to { RouterTabR(Lab, "interfaces", "مختبر MADIX") },
        "router-queues" to { RouterTabR(Lab, "queues", "مختبر MADIX") },
        "router-neighbors" to { RouterTabR(Lab, "neighbors", "مختبر MADIX") },
        "router-logs" to { RouterTabR(Lab, "logs", "مختبر MADIX") },
        "router-tools" to { RouterTabR(Lab, "tools", "مختبر MADIX") },
        "router-files" to { RouterTabR(Lab, "files", "مختبر MADIX") },
        "router-import" to { RouterTabR(Lab, "import", "مختبر MADIX") },
        "router-setup" to { RouterTabR(Lab, "setup", "مختبر MADIX") },
        "router-tasks" to { RouterTabR(Lab, "tasks", "مختبر MADIX") },
        "sessions" to { SessionsR(null) },
        "history" to { HistoryR(null) },
        "sites" to { SitesR },
        "site" to { SiteR(1) },
        "site-form" to { SiteFormR(1) },
        "site-new" to { SiteFormR(null) },
        "tunnels" to { TunnelsR },
        "cables" to { CablesR() },
        "cable-test" to { CableTestR(Lab, "ether2", "مختبر MADIX") },
        "cable-check" to { CableCheckR(1) },
        "power" to { PowerR },
        "power-detail" to { PowerDetailR(1) },
        "power-limits" to { PowerDetailR(1) },
        "outages" to { OutagesR },
        "outage" to { OutageR(1) },
        "outage-done" to { OutageR(2) },
        "outage-form" to { OutageFormR(1) },
        "outage-new" to { OutageFormR(null) },
        "usage" to { UsageR },
        "usage-settings" to { UsageR },
        "devices" to { NetDevicesR },
        "control" to { ControlR },
        "lines" to { LinesR },
        "lines-alerts" to { LinesR },
        "line" to { LineR(1) },
        "line-weak" to { LineR(2) },
        "line-quota" to { LineR(3) },
        "line-down" to { LineR(4) },
        "line-form" to { LineFormR(1) },
        "line-new" to { LineFormR(null) },
        "links" to { LinksR },
        "links-limits" to { LinksR },
        "link" to { LinkR(1) },
        "link-weak" to { LinkR(2) },
        "link-form" to { LinkFormR(1) },
        "link-new" to { LinkFormR(null) },
        "radius" to { RadiusR },
        "filter" to { FilterR },
        "logins" to { DeviceLoginsR(null) },
        "logins-alert" to { DeviceLoginsR(null) },
        "metro" to { MetroR() },
        "metro-lab" to { MetroR(lab = true) },
        "ops" to { OperationsR(null) },
        "ops-renewals" to { OperationsR("renewals") },
        "ops-compare" to { OperationsR("compare") },
        "ops-restore" to { OperationsR("restore") },
        "ops-incidents" to { OperationsR("incidents") },
        "ops-complaint" to { OperationsR("incidents") },
        "card" to { CardR(240) },
        "lookup" to { LookupR(null) },
        "lookup-card" to { LookupR("40701113") },
        "monitor" to { MonitorR },
        "generate" to { GenerateR(null) },
        "batches" to { BatchesR },
        "batch" to { BatchR(1) },
        "print" to { PrintR(batch = 1, title = "دفعة 1 — 2026/11/16") },
        "print-filter" to { PrintR(filter = CardFilters.encode(mapOf("status" to "new", "category" to 1))) },
        "designer" to { TemplateR(1) },
        "categories" to { CategoriesR },
        "category-form" to { CategoryFormR(2) },
        "accounts" to { AccountsR },
        "account-form" to { AccountFormR(account()) },
        "account-new" to { AccountFormR(null) },
        "import" to { ImportR },
        "shortener" to { ShortenerR(6) },
        "card-settings" to { ModuleSettingsR("cards") },
        "hotspot" to { HotspotR },
        "login-log" to { LoginLogR() },
        "ads" to { HotspotAdsR },
        "ad-new" to { AdFormR(null) },
        "login-page" to { LoginPageR },
        "login-page-custom" to { LoginPageR },
        "page-file" to { PageFileR("login.html") },
        "page-file-css" to { PageFileR("css/style.css") },
        "page-pick" to { PagePickR },
        "hotspot-settings" to { ModuleSettingsR("hotspot") },
        "telegram" to { TelegramR },
        "telegram-links" to { TelegramLinksR },
        "outage-settings" to { OutageSettingsR },
        "system" to { SystemSettingsR(null) },
        "system-general" to { SystemSettingsR("general") },
        "system-security" to { SystemSettingsR("security") },
        "system-sync" to { SystemSettingsR("sync") },
        "system-notify" to { SystemSettingsR("notify") },
        "system-retention" to { SystemSettingsR("retention") },
        "system-backup" to { SystemSettingsR("backup") },
        "backups" to { BackupsR },
        "drive" to { BackupsR },
        "sub-settings" to { ModuleSettingsR("subscribers") },
        "subscriber" to { SubscriberR(20) },
        "subscriber-form" to { SubscriberFormR(20) },
        "subscriber-new" to { SubscriberFormR(null) },
        "plans" to { PlansR },
        "plans-order" to { PlansR },
        "plan-form" to { PlanFormR(1) },
        "plan-new" to { PlanFormR(null) },
        "subs-import" to { SmartImportR },
        "subs-import-review" to { SmartImportR },
        "subs-import-edit" to { SmartImportR },
        "subs-import-wrong" to { SmartImportR },
        "areas" to { AreasR },
        "map" to { MapR() },
        "map-site" to { MapR("site:1") },
        "map-router" to { MapR("router:7") },
        "map-link-card" to { MapR("link:1") },
        "map-sub" to { MapR("sub:1") },
        "map-node" to { MapR("node:" + node()) },
        "map-layers" to { MapR() },
        "map-search" to { MapR() },
        "map-heat" to { MapR() },
        "map-replay" to { MapR() },
        "map-add" to { MapR() },
        "map-aim" to { MapR("site:1") },
        "map-place" to { MapR() },
        "map-link" to { MapR("site:1") },
        "map-3d" to { MapR() },
        "map-3d-site" to { MapR("site:1") },
        "distributors" to { DistributorsR },
        "distributor" to { DistributorR(1) },
        "distributor-form" to { DistributorFormR(1) },
        "new-sale" to { NewSaleR(null) },
        "sale" to { SaleR(123) },
        "reports" to { ReportsR },
        "year" to { YearReviewR(null) },
        "alerts" to { AlertsR },
        "tasks" to { TasksR },
        "task" to { TaskR(1) },
        "task-form" to { TaskFormR(1) },
        "task-new" to { TaskFormR(null) },
        "field" to { FieldR },
        "field-task" to { FieldTaskR(1) },
        "field-draft" to { FieldTaskR(3) },
        "expenses" to { ExpensesR },
        "bills" to { BillsR },
        "bill-new" to { BillsR },
        "commissions" to { CommissionsR(null) },
        "whatif" to { WhatIfR },
        "inventory" to { InventoryR },
        "inventory-item" to { InventoryItemR(1) },
        "inventory-moves" to { InventoryMovesR() },
        "inventory-units" to { InventoryUnitsR() },
        "inventory-unit" to { InventoryUnitR(1) },
        "sms" to { SmsR() },
        "sms-log" to { SmsLogR },
        "sms-message" to { SmsMessageR(1) },
        "sms-settings" to { SmsSettingsR },
        "sms-country" to { SmsSettingsR },
        "sms-provider" to { SmsSettingsR },
        "employees" to { EmployeesR },
        "employee-form" to { EmployeeFormR(2) },
        "employee-new" to { EmployeeFormR(null) },
        "audit" to { AuditR },
        "jobs" to { JobsR },
        "job" to { JobR(1) },
        "assistant" to { AssistantR },
        "search" to { SearchR },
        "inbox" to { InboxR() },
        "chat" to { ChatR(1) },
        "support" to { SupportR },
        "ticket" to { TicketR(1) },
        "billing" to { BillingR },
        "transfer" to { TransferR(null) },
        "invoice" to { InvoiceR(2) },
        "settings" to { SettingsR },
        "designs" to { DesignsR },
        "designs-next" to { DesignsR },
        "designs-look" to { DesignsR },
        "networks" to { NetworksR },
        "about" to { AboutR },
        "server" to { ServerR },
        "account" to { AccountR },
        "account-code" to { AccountR },
        "security" to { SecurityR },
        "notify" to { NotifyR },
        "widgets" to { WidgetsR },
        "passkeys" to { PasskeysR },
    )

    private val openers = mapOf(
        "design-night" to "designs>الوضع الداكن",
        "notify-sale" to "notify>المبيعات الكبيرة", "passkey-new" to "passkeys>إضافة مفتاح آخر", "passkey-delete" to "passkeys>2:حذف",
        "area-new" to "areas>إضافة", "area-edit" to "areas>تعديل", "area-delete" to "areas>تعديل>حذف",
        "subs-filter" to "subscribers>تصفية", "sub-renew" to "subscriber>تجديد", "sub-money" to "subscriber>قيد مالي", "sub-suspend" to "subscriber>إيقاف",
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
        "logout" to "settings>تسجيل الخروج", "menu-style" to "settings>تخصيص الاختصارات",
        "usage-cap" to "usage>تحديد السرعة", "usage-uncap" to "usage>~المقيّدون>رفع التقييد", "device-block" to "devices>حظر", "session-cut" to "sessions>قطع الاتصال",
        "map-node-new" to "map>إضافة إلى الخريطة>راوتر>هنا", "map-node-edit" to "map-node>تعديل", "map-node-delete" to "map-node>حذف",
        "cable-plan" to "cables>الفحص الدوري", "site-link" to "site>إضافة رابط", "site-delete" to "site>حذف", "outage-close" to "outage>إنهاء", "outage-days" to "outage-done>تعويض المشتركين", "outage-delete" to "outage>حذف",
        "tunnel-new" to "tunnels>إضافة", "tunnel" to "tunnels>أوامر جهاز MikroTik", "tunnel-delete" to "tunnels>حذف", "tunnel-keys" to "tunnels>أوامر جهاز MikroTik>مفاتيح جديدة", "line-delete" to "line-form>حذف", "link-delete" to "link-form>حذف",
        "router-add" to "routers>إضافة", "router-ping" to "router>Ping", "router-reboot" to "router>إعادة تشغيل", "router-delete" to "router-form>حذف",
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

    /** مكان كل نص في الصورة وحجمه ووزنه (TOUR_TEXTS=1): ليُقاس تباينه من البكسلات المرسومة نفسها */
    private fun places(): String {
        val nodes = ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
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

    /** قيم حقول من سطر واحد أعرض من مكانها الظاهر، كرقم اختفى خلف وحدته */
    private fun hiddenValues(): List<String> =
        ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText), useUnmergedTree = true)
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

    private val taps = mapOf(
        "designs-next" to "الفيروزي", "designs-cards" to "الفيروزي>الكروت", "designs-network" to "الفيروزي>الشبكة", "designs-menu" to "الفيروزي>القائمة",
        "menu" to "القائمة", "menu-search" to "القائمة", "menu-open" to "القائمة", "menu-tap" to "القائمة>الإدارة", "quick" to "إجراءات سريعة", "quick-turn" to "إجراءات سريعة", "quick-long" to "إجراءات سريعة",
        "quick-arrange" to "إجراءات سريعة>تخصيص",
        "dash-online" to "المتصلون الآن", "dash-traffic" to "2:السرعة", "dash-routers" to "أجهزة تعمل", "dash-subs" to "إجمالي المشتركين",
        "dash-cards" to "نشطة", "dash-money" to "مبيعات اليوم|المبيعات",
        "lines-alerts" to "التنبيهات", "links-limits" to "الحدود والتنبيه", "logins-alert" to "الإعدادات", "bill-new" to "فاتورة جديدة", "ops-complaint" to "تسجيل بلاغ",
        "power-limits" to "الحدود", "drive" to "Google Drive", "sms-country" to "~فلسطين", "sms-provider" to "2:TweetSMS", "account-code" to "ربط حسابي",
        "usage-settings" to "الكشف والتنبيه", "plans-order" to "ترتيب الباقات",
        "map-layers" to "الطبقات", "map-search" to "بحث في الخريطة", "map-heat" to "الطبقات>الاستهلاك>تكبير", "map-replay" to "الطبقات>إعادة تشغيل اليوم>اليوم السابق",
        "map-add" to "إضافة إلى الخريطة", "map-aim" to "تحريك", "map-place" to "إضافة إلى الخريطة>جهاز MikroTik>هنا", "map-link" to "رابط",
        "map-3d" to "الخريطة ثلاثية الأبعاد>كل الشبكة", "map-3d-site" to "الخريطة ثلاثية الأبعاد",
    )

    private fun node(): Long = runBlocking { app.repo.map() }.nodes.first().id

    private fun account(): Long = runBlocking { app.repo.accounts(1, emptyMap()).items.last().id }

    /** قائمة ملصوقة تُرتّب في جدول، ثم يُحفظ فيه خطأ أو يُفتح صف منه */
    private fun sorted(step: String) {
        ui.onAllNodes(hasSetTextAction() and onPage()).onFirst().performTextInput("مشترك تجريبي 1 0590000001\nمشترك تجريبي 2 0590000002")
        ui.onNodeWithText("ترتيب في جدول").performClick()
        settle()
        if (step == "edit") ui.onNodeWithText("مشترك تجريبي 2").performClick()
        if (step == "wrong") ui.onNodeWithText("حفظ", substring = true).performClick()
        settle()
    }

    private fun interact(name: String) {
        if (name.startsWith("quick")) {
            // العجلة ليست نافذة: تبقى مفتوحة من الصورة التي قبلها
            if (ui.onAllNodes(hasContentDescription("الاختصارات")).fetchSemanticsNodes().isEmpty()) ui.onAllNodes(hasContentDescription("اختصارات سريعة"))[0].performClick()
            settle()
        }
        when {
            name == "home-half" || name == "home-down" -> {
                val far = with(ui.density) { (if (name == "home-half") 240.dp else 900.dp).toPx() }
                ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and hasScrollToNodeAction()).onLast()
                    .performSemanticsAction(SemanticsActions.ScrollBy) { by -> val _ = by(0f, far) }
                settle()
            }
            name == "quick-turn" -> {
                ui.onRoot().performMouseInput { moveTo(center); repeat(3) { scroll(1f) } }
                settle()
            }
            name == "quick-arrange" -> tap("تخصيص")
            name.startsWith("subs-import-") -> sorted(name.removePrefix("subs-import-"))
            name == "login-page-custom" -> tap("صفحتي")
            name == "menu-open" -> {
                runBlocking { app.session.setMenuOpen(setOf("الكروت", "المشتركون")) }
                settle()
            }
            name == "menu-search" -> {
                ui.onAllNodes(hasSetTextAction()).onFirst().performTextInput("كروت")
                settle()
            }
            else -> taps[name]?.takeIf { !name.startsWith("quick") && !name.startsWith("menu") }?.split('>')?.forEach(::tap)
        }
    }

    /** ~ في أوله: جزء من النص يكفي، و"2:" في أوله: الثاني في الشاشة، و! في أوله: ضغطة طويلة، و| بين اسمين: الموجود منهما */
    private fun tap(step: String) {
        if ('|' in step) {
            val names = step.split('|')
            names.firstOrNull { ui.onAllNodes(hasText(it)).fetchSemanticsNodes().isNotEmpty() }?.let { return tap(it) }
            // لم يُبنَ أيّ منها بعد: يُبحث عنها بالتمرير واحداً واحداً
            return check(names.any { runCatching { tap(it) }.isSuccess }) { "لا يوجد «$step»" }
        }
        val long = step.startsWith("!")
        val tap = step.removePrefix("!")
        val nth = tap.substringBefore(':', "").toIntOrNull() ?: 1
        val part = tap.startsWith("~")
        val label = tap.removePrefix("~").removePrefix("$nth:")
        // القائمة الجانبية المغلقة مرسومة خارج الشاشة، وفيها أسماء تشبه ما في الصفحة. وما تغطيه نافذة لا يُضغط
        val roots = ui.onAllNodes(isRoot()).fetchSemanticsNodes()
        val width = roots.first().size.width
        val top = roots.last().root
        val named = (hasContentDescription(label) or hasText(label, substring = part)) and SemanticsMatcher("في النافذة العليا") { it.root === top }
        val target = named and SemanticsMatcher("ضمن عرض الشاشة") { it.positionInRoot.x in 0f..<width.toFloat() } and if (roots.size == 1) onPage() else named
        if (ui.onAllNodes(target).fetchSemanticsNodes().isEmpty()) {
            // خيار في آخر صف أفقي، أو ما لم يُبنَ بعد في أسفل الصفحة
            val beside = ui.onAllNodes(named and hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange)))
            if (beside.fetchSemanticsNodes().isNotEmpty()) beside[0].performScrollTo() else {
                // سطور الشرائح قبل الصفحة: تمريرها إلى آخرها يُخرج السطور من الشاشة
                val lists = ui.onAllNodes(hasScrollToNodeAction() and SemanticsMatcher("في النافذة العليا") { it.root === top })
                val rows = lists.fetchSemanticsNodes().indices.sortedBy { SemanticsProperties.HorizontalScrollAxisRange !in lists[it].fetchSemanticsNode().config }
                check(rows.any { runCatching { lists[it].performScrollToNode(target) }.isSuccess }) { "لا يوجد «$label»" }
            }
        }
        // بطاقة المتصلين قد يكون وسطها خيارات الرسم: يُضغط اسمها
        val title = if (label in Heroes) ui.onAllNodes(hasText(label) and onPage(), useUnmergedTree = true) else null
        if (title != null && title.fetchSemanticsNodes().isNotEmpty()) {
            title[0].performScrollTo().performClick()
            return settle()
        }
        val node = ui.onAllNodes(target)[nth - 1]
        // على شاشة قصيرة قد يكون أسفل ما يظهر من نافذته؛ وما لا يُمرَّر أصلاً يُضغط مكانه
        if (ui.onAllNodes(target and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().size >= nth) {
            node.performScrollTo()
            // ما بقي خلف الشريط السفلي يُرفع فوقه، وإلا وقعت الضغطة على الشريط نفسه. والنافذة المفتوحة فوقه لا شريط فيها
            val windows = ui.onAllNodes(isRoot())
            // بالبكسل وبلا قص: السطر الطويل قد يكون كله تحت حافة القائمة
            val at = node.fetchSemanticsNode()
            val under = at.positionInRoot.y + at.size.height - (windows.fetchSemanticsNodes().first().size.height - 150 * at.layoutInfo.density.density)
            val lists = ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and hasAnyDescendant(target))
            if (windows.fetchSemanticsNodes().size == 1 && under > 0f && lists.fetchSemanticsNodes().isNotEmpty()) {
                lists[0].performSemanticsAction(SemanticsActions.ScrollBy) { by -> val _ = by(0f, under) }
                ui.waitForIdle()
            }
        }
        if (long) node.performSemanticsAction(SemanticsActions.OnLongClick) else node.performClick()
        settle()
    }

    /** ما في الصفحة نفسها لا في القائمة الجانبية: فيها أسماء الصفحات كلها وحقل بحث */
    private fun onPage(): SemanticsMatcher {
        val edge = with(ui.density) { ui.onAllNodes(isRoot()).fetchSemanticsNodes().first().size.width - 304.dp.toPx() }
        return SemanticsMatcher("خارج القائمة الجانبية") { it.positionInRoot.x < edge || it.size.width > edge }
    }

    private val Heroes = listOf("المتصلون الآن", "السرعة الآن")

    /** لوحة نافذة الاختبار: ما بين الحركات لا يراه أحد، فلا تُلوَّن بكسلاته */
    private val canvas by lazy {
        val surface = SkikoComposeUiTest::class.java.getDeclaredMethod("getSurface").apply { isAccessible = true }(ui) as Surface
        surface.canvas
    }

    private fun unseen(block: () -> Unit) {
        val at = ui.runOnUiThread { canvas.save().also { canvas.clipRect(Rect(0f, 0f, 0f, 0f)) } }
        try {
            block()
        } finally {
            ui.runOnUiThread { canvas.restoreToCount(at) }
        }
    }

    /** ينتظر انتهاء طلبات الشبكة وبلاطات الخريطة ثم الحركات الأولى، ثم يرسم الصفحة كاملة */
    private fun settle() {
        unseen {
            val calls = app.api.http.dispatcher
            val end = System.currentTimeMillis() + 25_000
            var quiet = 0
            while (quiet < 4 && System.currentTimeMillis() < end) {
                ui.waitForIdle()
                Thread.sleep(60)
                quiet = if (calls.runningCallsCount() == 0 && calls.queuedCallsCount() == 0 && tiles.pending == 0) quiet + 1 else 0
            }
            ui.mainClock.advanceTimeBy(900)
            ui.waitForIdle()
        }
        ui.mainClock.advanceTimeByFrame()
        ui.waitForIdle()
    }
}
