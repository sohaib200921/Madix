package com.madixnexus.desktop.ui.screens.hotspot

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.compat.ActivityResultContracts
import com.madixnexus.desktop.compat.Uri
import com.madixnexus.desktop.compat.rememberLauncherForActivityResult
import com.madixnexus.desktop.core.AppJson
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Picked
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.net.Download
import com.madixnexus.desktop.core.net.Upload
import com.madixnexus.desktop.data.ActionResult
import com.madixnexus.desktop.data.CustomFile
import com.madixnexus.desktop.data.CustomPage
import com.madixnexus.desktop.data.LoginPageData
import com.madixnexus.desktop.data.PageRouter
import com.madixnexus.desktop.data.PageSizes
import com.madixnexus.desktop.data.PageTheme
import com.madixnexus.desktop.data.ReadyCard
import com.madixnexus.desktop.data.ReadyPage
import com.madixnexus.desktop.data.SkippedFile
import com.madixnexus.desktop.gfx.BitmapFactory
import com.madixnexus.desktop.data.body
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.FieldPair
import com.madixnexus.desktop.ui.components.FilterChips
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.ImagePick
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Meter
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Runner
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.Switch
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.JobR
import com.madixnexus.desktop.ui.nav.PageFileR
import com.madixnexus.desktop.ui.nav.PagePickR
import com.madixnexus.desktop.ui.nav.SystemSettingsR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.screens.subs.ErrLine
import com.madixnexus.desktop.ui.theme.Mono
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.hex
import com.madixnexus.desktop.ui.theme.over
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// ---------------------------------------------------------------------
// صفحة دخول Hot Spot: «صفحة جاهزة» بتصميم ومعاينة حيّة، و«صفحتي» بملفاتها وحقولها،
// ثم نشرها على أجهزة MikroTik أو استرجاع السابقة
// ---------------------------------------------------------------------

private const val LogoMax = 512 * 1024
private const val BgMax = 3 * 1_048_576
private const val PayIconMax = 256 * 1024

/** حدود «صفحتي» كما في الخادم: الملف 2MB والمضغوط 24MB، والدفعة حتى 18 ملفاً و6MB */
internal const val PageFileMax = 2L * 1_048_576
internal const val PageZipMax = 24L * 1_048_576
internal const val BatchFiles = 18
internal const val BatchBytes = 6L * 1_048_576

/** الصفحة نفسها فاتحة دائماً كما يراها المشترك (في مصغّرات التصاميم) */
private val Paper = Color(0xFFF3F5F9)
private val PaperLine = Color(0xFFDDE3EC)

private val PageRoles = setOf("login", "alogin", "status", "logout", "error", "redirect", "rlogin", "radvert", "flogout", "page")

private val RoleLabels = mapOf(
    "login" to "صفحة الدخول", "alogin" to "بعد الدخول", "status" to "الحالة", "logout" to "الخروج", "error" to "الخطأ",
    "redirect" to "صفحة MikroTik", "rlogin" to "صفحة MikroTik", "radvert" to "صفحة MikroTik", "flogout" to "صفحة MikroTik",
    "page" to "صفحة", "style" to "أنماط", "script" to "سكربت", "image" to "صورة", "font" to "خط", "text" to "نص", "media" to "وسائط",
)

private fun roleIcon(role: String): ImageVector = when (role) {
    in PageRoles -> Lucide.FileCode2
    "style" -> Lucide.Brush
    "script" -> Lucide.CodeXml
    "image" -> Lucide.Image
    "font" -> Lucide.Type
    "media" -> Lucide.CirclePlay
    else -> Lucide.FileText
}

internal fun roleLabel(role: String): String = RoleLabels[role] ?: "ملف"

internal fun kb(bytes: Long): String = "${Fmt.one(bytes / 1024.0)}KB"

// النماذج ----------------------------------------------------------------

/** الصفحة الجاهزة قيد التعديل: تُملأ من الخادم، وتُرسل بحقول نموذج الموقع نفسها */
class ReadyPageModel : ViewModel() {
    var ready by mutableStateOf(false)
    var template by mutableStateOf("madix")
    var name by mutableStateOf("")
    var tagline by mutableStateOf("")

    /** فارغ: لون التصميم */
    var color by mutableStateOf("")

    /** فارغ: خط التصميم */
    var font by mutableStateOf("")
    var phone by mutableStateOf("")
    var whatsapp by mutableStateOf("")
    var ticker by mutableStateOf("")
    var footer by mutableStateOf("")
    var showPrices by mutableStateOf(true)
    var showAds by mutableStateOf(true)
    var logoPlain by mutableStateOf(false)
    var payOn by mutableStateOf(false)
    var payLabel by mutableStateOf("")
    var payLink by mutableStateOf("")
    var cards by mutableStateOf(emptyList<ReadyCard>())
    var logo by mutableStateOf<Upload?>(null)
    var removeLogo by mutableStateOf(false)
    var bg by mutableStateOf<Upload?>(null)
    var removeBg by mutableStateOf(false)
    var payIcon by mutableStateOf<Upload?>(null)
    var removePayIcon by mutableStateOf(false)

    fun fill(p: ReadyPage) {
        template = p.template
        name = p.name
        tagline = p.tagline
        color = p.color
        font = p.font
        phone = p.phone
        whatsapp = p.whatsapp
        ticker = p.ticker
        footer = p.footer
        showPrices = p.showPrices
        showAds = p.showAds
        logoPlain = p.logoPlain
        payOn = p.payOn
        payLabel = p.payLabel
        payLink = p.payLink
        cards = p.cards
        logo = null
        removeLogo = false
        bg = null
        removeBg = false
        payIcon = null
        removePayIcon = false
    }

    fun card(id: Long, change: (ReadyCard) -> ReadyCard) {
        cards = cards.map { if (it.id == id) change(it) else it }
    }

    fun body(): Map<String, Any?> = buildMap {
        put("template", template)
        put("name", name.trim())
        put("tagline", tagline.trim())
        put("color", color.ifBlank { "auto" })
        put("font", font)
        put("phone", phone.trim())
        put("whatsapp", whatsapp.trim())
        put("ticker", ticker.trim())
        put("footer", footer.trim())
        put("show_prices", showPrices)
        put("show_ads", showAds)
        put("logo_plain", logoPlain)
        put("pay_on", payOn)
        put("pay_label", payLabel.trim())
        put("pay_link", payLink.trim())
        put("cards", cards.associate { it.id.toString() to mapOf("on" to it.on, "badge" to it.badge.trim(), "desc" to it.desc.trim()) })
        put("remove_logo", removeLogo && logo == null)
        put("remove_bg", removeBg && bg == null)
        put("remove_pay_icon", removePayIcon && payIcon == null)
    }

    fun files(): List<Upload> = listOfNotNull(logo, bg, payIcon)

    /** المعاينة بالقيم الحالية: لون التصميم وخطه ما لم يُختر غيرهما، والصور المختارة قبل رفعها */
    internal fun spec(p: ReadyPage, theme: PageTheme?, logoPic: ImageBitmap?, bgPic: ImageBitmap?, iconPic: ImageBitmap?) = PreviewSpec(
        name = name.trim().ifBlank { p.name },
        tagline = tagline.trim(),
        ticker = ticker.trim(),
        footer = footer.trim(),
        phone = phone.trim(),
        whatsapp = whatsapp.trim(),
        color = color.ifBlank { theme?.color.orEmpty() },
        layout = theme?.layout ?: "hero",
        font = font.ifBlank { theme?.font.orEmpty() },
        logo = Pic(logoPic, p.logo.takeIf { logo == null && !removeLogo }),
        logoPlain = logoPlain,
        bg = Pic(bgPic, p.bg.takeIf { bg == null && !removeBg }),
        payOn = payOn,
        payLabel = payLabel.trim(),
        payIcon = Pic(iconPic, p.payIcon.takeIf { payIcon == null && !removePayIcon }),
        showAds = showAds,
        showPrices = showPrices,
        cards = cards,
    )
}

/** «صفحتي»: الحقول المحددة يدوياً وظهور الإعلانات، وتقدّم الرفع على دفعات */
class CustomPageModel : ViewModel() {
    /** الصفحة التي مُلئت منها الحقول: صفحة جديدة تبدأ بحقولها */
    var filled by mutableStateOf<String?>(null)
    var code by mutableStateOf("")
    var password by mutableStateOf("")
    var submit by mutableStateOf("")
    var form by mutableStateOf("")
    var adsAfter by mutableStateOf("")
    var showAds by mutableStateOf(true)
    var sent by mutableIntStateOf(0)
    var total by mutableIntStateOf(0)

    /** ملفات لم تُرسل لأنها أكبر من المسموح */
    var dropped by mutableStateOf(emptyList<SkippedFile>())

    fun fill(p: CustomPage) {
        filled = identity(p)
        code = p.selectors.code
        password = p.selectors.password
        submit = p.selectors.submit
        form = p.selectors.form
        adsAfter = p.selectors.adsAfter
        showAds = p.showAds
    }

    /** ما حدّده المستخدم بالنقر: الحقل مع نموذجه، والزر مع حقل كلمة المرور؛ وما لم يحدده يبقى كما هو */
    internal fun take(picks: List<FieldPick>) = picks.forEach { p ->
        if (p.step == "code") {
            code = p.selector
            form = p.form
        } else {
            submit = p.selector
            password = p.password
        }
    }

    fun body(): Map<String, Any?> = mapOf(
        "code" to code.trim(), "password" to password.trim(), "submit" to submit.trim(), "form" to form.trim(),
        "adsAfter" to adsAfter.trim(), "show_ads" to showAds,
    )

    companion object {
        fun identity(p: CustomPage): String = "${p.name}|${p.at}|${p.size}"
    }
}

/** ملف مختار للرفع إلى «صفحتي»: مساره داخل المجلد المختار (فارغ لملف مفرد) */
internal data class PageFile(val uri: Uri, val name: String, val path: String, val size: Long) {
    val max: Long get() = if (name.endsWith(".zip", ignoreCase = true)) PageZipMax else PageFileMax
}

/**
 * دفعات الرفع كما يرسلها الموقع: كل ملف مضغوط وحده أولاً، ثم الصفحات قبل بقية الملفات،
 * والدفعة حتى [BatchFiles] ملفاً و[BatchBytes] بايت.
 */
internal fun <T> pageBatches(list: List<T>, name: (T) -> String, size: (T) -> Long): List<List<T>> {
    val (zips, others) = list.partition { name(it).endsWith(".zip", ignoreCase = true) }
    val (pages, rest) = others.partition { name(it).endsWith(".html", ignoreCase = true) || name(it).endsWith(".htm", ignoreCase = true) }
    val out = zips.map { listOf(it) }.toMutableList()
    var cur = ArrayList<T>()
    var bytes = 0L
    for (f in pages + rest) {
        val s = size(f).coerceAtLeast(0)
        if (cur.isNotEmpty() && (cur.size >= BatchFiles || bytes + s > BatchBytes)) {
            out += cur
            cur = ArrayList()
            bytes = 0
        }
        cur += f
        bytes += s
    }
    if (cur.isNotEmpty()) out += cur
    return out
}

/** جذر الصفحة في المجلد المختار: مجلد أقرب login.html، فيُرفع ما تحته بمسارات تبدأ منه */
internal fun pageRoot(paths: List<String>): String {
    val login = paths.filter { p -> p.substringAfterLast('/').lowercase().let { it == "login.html" || it == "login.htm" } }
        .minByOrNull { p -> p.count { it == '/' } } ?: return ""
    return login.substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }
}

/** «abc» أو «aabbcc» إلى «#aabbcc»، وإلا null */
internal fun fullHex(code: String): String? {
    val v = code.trim().removePrefix("#").lowercase()
    return when {
        Regex("[0-9a-f]{6}").matches(v) -> "#$v"
        Regex("[0-9a-f]{3}").matches(v) -> "#" + v.map { "$it$it" }.joinToString("")
        else -> null
    }
}

// الشاشة ----------------------------------------------------------------

/** [tab]: التبويب الأول (ready أو custom)؛ بدونه تبويب الصفحة المنشورة */
@Composable
fun LoginPageScreen(tab: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val context = LocalContext.current
    val run = rememberRunner()
    val vm: ReadyPageModel = viewModel(key = "login-page:ready") { ReadyPageModel() }
    val mine: CustomPageModel = viewModel(key = "login-page:custom") { CustomPageModel() }
    val (state, loader) = rememberLoader("login-page") { app.repo.loginPage() }
    val load by state
    val session by app.session.state.collectAsState()
    val views = session.has("page_preview")
    var current by rememberSaveable { mutableStateOf(tab?.takeIf { it == "ready" || it == "custom" }) }
    var page by rememberSaveable { mutableStateOf("login") }
    var preview by rememberSaveable { mutableStateOf(false) }
    var otherColor by rememberSaveable { mutableStateOf(false) }
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    var readFrom by rememberSaveable { mutableStateOf<Long?>(null) }
    var askRead by remember { mutableStateOf(false) }
    var askWipe by remember { mutableStateOf(false) }
    var dropFile by remember { mutableStateOf<CustomFile?>(null) }
    RefreshOnReturn { loader.refresh(silent = true) }

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (current == null) current = d.tab
        if (!vm.ready) {
            vm.ready = true
            vm.fill(d.ready)
        }
        if (mine.filled != CustomPageModel.identity(d.custom)) mine.fill(d.custom)
        if (readFrom == null) readFrom = (d.routers.firstOrNull { it.active } ?: d.routers.firstOrNull())?.id
    }

    /** البيانات كما حفظها الخادم بعد إجراء ناجح؛ تعذّر التحديث لا يُفسد نجاح الإجراء */
    suspend fun reload(): LoginPageData? = try {
        app.repo.loginPage().also { fresh -> loader.patch { fresh } }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        null
    }

    fun save() = run.run(key = "save") {
        val r = app.repo.readySave(vm.body(), vm.files())
        reload()?.let { vm.fill(it.ready) }
        r
    }

    fun custom(key: String, block: suspend () -> ActionResult) = run.run(key = key) {
        block().also { reload()?.let { fresh -> mine.fill(fresh.custom) } }
    }

    // عائد من «تحديد بالنقر»: ما حدّده يُحفظ مباشرة
    LaunchedEffect(Unit) {
        val picked = nav.currentBackStackEntry?.savedStateHandle?.remove<String>(PAGE_PICK) ?: return@LaunchedEffect
        mine.take(AppJson.decodeFromString<List<FieldPick>>(picked))
        custom("fields") { app.repo.customSelectors(mine.body()) }
    }

    fun share(key: String, block: suspend () -> Download) = run.fetch(key = key, block = block) { f -> Share.file(context, f.name, f.bytes, f.mime) }

    fun upload(resolve: suspend () -> List<PageFile>) = run.run(key = "upload") {
        try {
            val all = resolve()
            val (fits, big) = all.partition { it.size <= it.max }
            mine.dropped = big.map { SkippedFile(it.path.ifBlank { it.name }, "أكبر من ${Picked.limit(it.max)}") }
            check(fits.isNotEmpty()) { if (big.isEmpty()) "لا توجد ملفات." else "الملفات أكبر من المسموح." }
            val groups = pageBatches(fits, { it.name }, { it.size })
            mine.total = groups.size
            var last: ActionResult? = null
            for ((i, g) in groups.withIndex()) {
                val files = g.mapIndexed { k, f -> Picked.file(context, f.uri, "files[$k]", f.max, f.name) }
                val paths = g.withIndex().filter { it.value.path.isNotBlank() }.associate { it.index to it.value.path }
                last = app.repo.customUpload(files, i + 1, groups.size, paths)
                mine.sent = i + 1
            }
            reload()?.let { mine.fill(it.custom) }
            checkNotNull(last)
        } finally {
            mine.total = 0
            mine.sent = 0
        }
    }

    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) upload {
            withContext(Dispatchers.IO) { uris.map { u -> Picked.info(context, u).let { (n, s) -> PageFile(u, n ?: "file", "", s) } } }
        }
    }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) upload {
            val all = Picked.tree(context, tree)
            val root = pageRoot(all.map { it.path })
            all.filter { it.path.length > root.length && it.path.startsWith(root) }
                .map { PageFile(it.uri, it.path.substringAfterLast('/'), it.path.removePrefix(root), it.size) }
        }
    }

    val data = load.data
    val shownTab = current ?: data?.tab ?: "ready"
    val theme = data?.themes?.let { t -> t.firstOrNull { it.key == vm.template } ?: t.firstOrNull() }
    val logoPic = rememberBitmap(vm.logo)
    val bgPic = rememberBitmap(vm.bg)
    val iconPic = rememberBitmap(vm.payIcon)
    val spec = data?.let { vm.spec(it.ready, theme, logoPic, bgPic, iconPic) }
    val cardsOn = vm.showPrices && vm.cards.any { it.on }
    val shown = if (page == "cards" && !cardsOn) "login" else page

    Screen(
        "صفحة الدخول",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (shownTab == "custom" && views && data?.custom?.has == true) ({
            ActionBar {
                Button("معاينة", { nav.navigate(PageFileR("login.html")) }, Modifier.weight(1f), icon = Lucide.Eye, tone = Tone.Neutral)
            }
        }) else if (shownTab == "ready" && data != null) ({
            ActionBar {
                Button("معاينة", { preview = true }, Modifier.weight(1f), icon = Lucide.Eye, tone = Tone.Neutral)
                Button(
                    "حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"),
                    enabled = vm.name.isNotBlank() && run.busy == null,
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 150.dp) { d ->
            if (!d.panelOk) item(key = "panel") {
                Banner(
                    Lucide.TriangleAlert, "الرابط العام للنظام غير مضبوط.", c.warning,
                    action = if (session.can("settings.manage")) ({
                        ActionChip("الإعدادات", Lucide.Settings, { nav.navigate(SystemSettingsR("general")) }, tint = c.warning)
                    }) else null,
                )
            }
            item(key = "tabs") {
                Segmented(listOf("صفحة جاهزة", "صفحتي"), if (shownTab == "custom") 1 else 0, { current = if (it == 1) "custom" else "ready" })
            }
            if (shownTab == "ready") {
                if (spec != null) item(key = "stage") { Stage(spec, shown, cardsOn, d.sizes) { page = it } }
                item(key = "design") {
                    Panel(Lucide.LayoutTemplate, "التصميم") {
                        ThemeGrid(d.themes, vm.template) { vm.template = it }
                        Spacer(Modifier.height(18.dp))
                        Label("اللون")
                        ColorRow(d.colors, vm.color, theme?.color.orEmpty(), { vm.color = it }, { otherColor = true })
                        Spacer(Modifier.height(18.dp))
                        Label("الخط")
                        FilterChips(listOf("" to "خط التصميم") + d.fonts.map { it.key to it.label }, vm.font, { vm.font = it })
                    }
                }
                item(key = "identity") {
                    Panel(Lucide.Wifi, "الشبكة") {
                        Field(vm.name, { vm.name = it.take(60) }, "اسم الشبكة", icon = Lucide.Wifi, error = run.err("name"))
                        Spacer(Modifier.height(10.dp))
                        Field(vm.tagline, { vm.tagline = it.take(80) }, "الوصف", icon = Lucide.Type, error = run.err("tagline"))
                        Spacer(Modifier.height(10.dp))
                        FieldPair(
                            { Field(vm.phone, { vm.phone = it.take(25) }, "الهاتف", it, icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = run.err("phone")) },
                            { Field(vm.whatsapp, { vm.whatsapp = it.take(25) }, "واتساب", it, icon = Lucide.MessageCircle, keyboard = KeyboardType.Phone, ltr = true, error = run.err("whatsapp")) },
                        )
                        Spacer(Modifier.height(10.dp))
                        Field(vm.ticker, { vm.ticker = it.take(160) }, "نص الشريط", icon = Lucide.Megaphone, error = run.err("ticker"))
                        Spacer(Modifier.height(10.dp))
                        Field(vm.footer, { vm.footer = it.take(300) }, "نص التذييل", singleLine = false, minLines = 3, error = run.err("footer"))
                    }
                }
                item(key = "images") {
                    Panel(Lucide.Image, "الصور") {
                        ImagePick(
                            "الشعار", d.ready.logo, vm.logo, vm.removeLogo,
                            onPick = { uri ->
                                run.fetch(key = "pick:logo", block = { Picked.image(context, uri, "logo", edge = 192, max = LogoMax, alpha = true) }) {
                                    vm.logo = it
                                    vm.removeLogo = false
                                }
                            },
                            onRemove = { if (vm.logo != null) vm.logo = null else vm.removeLogo = true },
                            height = 110.dp, busy = run.isBusy("pick:logo"), note = "PNG · JPG · WEBP", error = run.err("logo"),
                        )
                        Spacer(Modifier.height(10.dp))
                        ToggleRow("خلفية شفافة للشعار", vm.logoPlain, { vm.logoPlain = it }, icon = Lucide.Blend)
                        Spacer(Modifier.height(14.dp))
                        ImagePick(
                            "خلفية الرأس", d.ready.bg, vm.bg, vm.removeBg,
                            onPick = { uri ->
                                run.fetch(key = "pick:bg", block = { Picked.image(context, uri, "bg", edge = 1280, max = BgMax) }) {
                                    vm.bg = it
                                    vm.removeBg = false
                                }
                            },
                            onRemove = { if (vm.bg != null) vm.bg = null else vm.removeBg = true },
                            height = 140.dp, fill = true, busy = run.isBusy("pick:bg"), note = "PNG · JPG · WEBP", error = run.err("bg"),
                        )
                    }
                }
                item(key = "pay") {
                    SwitchPanel(Lucide.Wallet, "زر الدفع", vm.payOn, { vm.payOn = it }) {
                        Field(vm.payLabel, { vm.payLabel = it.take(40) }, "نص الزر", icon = Lucide.Type, error = run.err("pay_label"))
                        Spacer(Modifier.height(10.dp))
                        Field(
                            vm.payLink, { vm.payLink = it.take(300) }, "الرابط", icon = Lucide.Link,
                            keyboard = KeyboardType.Uri, ltr = true, error = run.err("pay_link"),
                        )
                        Spacer(Modifier.height(12.dp))
                        ImagePick(
                            "أيقونة الزر", d.ready.payIcon, vm.payIcon, vm.removePayIcon,
                            onPick = { uri ->
                                run.fetch(key = "pick:pay", block = { Picked.image(context, uri, "pay_icon", edge = 96, max = PayIconMax, alpha = true) }) {
                                    vm.payIcon = it
                                    vm.removePayIcon = false
                                }
                            },
                            onRemove = { if (vm.payIcon != null) vm.payIcon = null else vm.removePayIcon = true },
                            height = 96.dp, busy = run.isBusy("pick:pay"), note = "PNG · JPG · WEBP", error = run.err("pay_icon"),
                        )
                    }
                }
                item(key = "cards") {
                    SwitchPanel(Lucide.CreditCard, "البطاقات", vm.showPrices, { vm.showPrices = it }) {
                        if (vm.cards.isEmpty()) Text("لا توجد بطاقات تظهر في Hot Spot.", style = Theme.t.body, color = c.textDim)
                        vm.cards.forEach { card -> key(card.id) { ReadyCardRow(card) { change -> vm.card(card.id, change) } } }
                        run.err("cards")?.let { ErrLine(it) }
                    }
                }
                item(key = "ads") { ToggleRow("الإعلانات", vm.showAds, { vm.showAds = it }, icon = Lucide.Megaphone) }
            } else {
                val cp = d.custom
                item(key = "mine") { MineCard(cp) }
                item(key = "upload") {
                    Panel(Lucide.Upload, "رفع") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                "ملفات", { pickFiles.launch(arrayOf("*/*")) }, Modifier.weight(1f),
                                icon = Lucide.FileUp, tone = Tone.Neutral, enabled = run.busy == null,
                            )
                            Button(
                                "مجلد", { pickFolder.launch(null) }, Modifier.weight(1f),
                                icon = Lucide.Folder, tone = Tone.Neutral, enabled = run.busy == null,
                            )
                        }
                        AnimatedVisibility(run.isBusy("upload")) { UploadProgress(mine.sent, mine.total) }
                        (run.err("files") ?: run.err("page"))?.let { ErrLine(it) }
                        if (cp.files.isEmpty() && mine.dropped.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            SkippedNote(mine.dropped)
                        }
                    }
                }
                item(key = "read") {
                    Panel(Lucide.Router, "من جهاز MikroTik") {
                        Picker(
                            "جهاز MikroTik", d.routers, d.routers.firstOrNull { it.id == readFrom }, { it.name }, { readFrom = it.id },
                            icon = Lucide.Router, error = run.err("router"),
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            "قراءة الصفحة", { askRead = true }, Modifier.fillMaxWidth(), icon = Lucide.CloudDownload, tone = Tone.Neutral,
                            loading = run.isBusy("read"), enabled = readFrom != null && run.busy == null,
                        )
                    }
                }
                if (cp.files.isNotEmpty()) item(key = "files") {
                    FilesPanel(
                        cp, mine.dropped, run,
                        onOpen = if (views) ({ f -> nav.navigate(PageFileR(f.path)) }) else null,
                        onFile = { f -> share("file:${f.id}") { if (f.id == 0L) app.repo.customLogin("orig") else app.repo.customFile(f.id) } },
                        onZip = { which -> share("zip:$which") { app.repo.customZip(which) } },
                        onDelete = { dropFile = it },
                        onWipe = { askWipe = true },
                    )
                }
                if (cp.has) item(key = "fields") {
                    FieldsPanel(mine, run, onPick = if (views) ({ nav.navigate(PagePickR) }) else null) { custom("fields") { app.repo.customSelectors(mine.body()) } }
                }
            }
            item(key = "routers") { PageRoutersPanel(d, shownTab, run.busy != null, onDeploy = { sheet = "deploy" }, onRestore = { sheet = "restore" }) }
        }
    }

    if (preview && spec != null) {
        Sheet("معاينة", { preview = false }) { Stage(spec, shown, cardsOn, null) { page = it } }
    }
    if (otherColor) {
        ColorSheet(vm.color.ifBlank { theme?.color ?: "#2453d6" }, { otherColor = false }) {
            vm.color = it
            otherColor = false
        }
    }
    if (askRead) {
        Confirm(
            "قراءة الصفحة", "قراءة مجلد صفحة Hot Spot من جهاز MikroTik بدل ملفات صفحتي الحالية؟", confirm = "قراءة", icon = Lucide.CloudDownload,
            onDismiss = { askRead = false },
        ) {
            askRead = false
            readFrom?.let { id -> custom("read") { app.repo.customRead(id) } }
        }
    }
    if (askWipe) {
        Confirm(
            "حذف الكل", "حذف صفحتي وكل ملفاتها من النظام؟ الأجهزة المنشورة عليها تبقى كما هي.", confirm = "حذف", danger = true,
            onDismiss = { askWipe = false },
        ) {
            askWipe = false
            custom("wipe") { app.repo.customDelete() }
        }
    }
    dropFile?.let { f ->
        Confirm("حذف الملف", "حذف ${Fmt.ltr(f.path)} من صفحتي؟", confirm = "حذف", danger = true, onDismiss = { dropFile = null }) {
            dropFile = null
            custom("drop") { app.repo.customFileDelete(f.id) }
        }
    }
    if (data != null && sheet != null) {
        val deploy = sheet == "deploy"
        RoutersSheet(
            when {
                !deploy -> "استرجاع الصفحة السابقة"
                shownTab == "custom" -> "نشر صفحتي"
                else -> "نشر الصفحة الجاهزة"
            },
            data.routers.map { RouterOption(it.id, it.name, it.status, it.active, it.dir.ifBlank { null }) },
            if (deploy) "نشر" else "استرجاع", if (deploy) Lucide.CloudUpload else Lucide.Undo2,
            onDismiss = { sheet = null },
            tone = if (deploy) Tone.Brand else Tone.Neutral,
            busy = run.isBusy("deploy"),
            error = run.err("routers") ?: run.err("panel") ?: run.err("page"),
            header = {
                Banner(
                    Lucide.TriangleAlert,
                    if (deploy) "تُستبدل صفحة Hot Spot على أجهزة MikroTik المحددة." else "تعود صفحة Hot Spot السابقة على أجهزة MikroTik المحددة.",
                    c.warning,
                )
            },
        ) { ids ->
            run.run(key = "deploy", onDone = { r ->
                sheet = null
                r.jobId?.let { nav.navigate(JobR(it)) } ?: loader.refresh(silent = true)
            }) { if (deploy) app.repo.pageDeploy(shownTab, ids) else app.repo.pageRestore(ids) }
        }
    }
}

@Composable
private fun rememberBitmap(u: Upload?): ImageBitmap? = remember(u) {
    u?.let { runCatching { BitmapFactory.decodeByteArray(it.bytes, 0, it.bytes.size)?.asImageBitmap() }.getOrNull() }
}

@Composable
private fun Label(text: String) {
    Text(text, style = Theme.t.label, color = Theme.c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
}

// الصفحة الجاهزة ----------------------------------------------------------

/** المعاينة على هاتف بهالة من لون الصفحة، مع صفحاتها وحجمها */
@Composable
private fun Stage(spec: PreviewSpec, page: String, cardsOn: Boolean, sizes: PageSizes?, onPage: (String) -> Unit) {
    val pages = buildList {
        add(PreviewPages.first())
        if (cardsOn) add("cards" to "البطاقات")
        addAll(PreviewPages.drop(1))
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        FilterChips(pages, page, onPage)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().background(Brush.radialGradient(listOf(hex(spec.color).copy(alpha = 0.22f), Color.Transparent))))
            PagePreview(spec, page, onPage)
        }
        if (sizes != null) {
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SizeMeter("login.html", sizes.login, sizes.loginMax, Modifier.weight(1f))
                SizeMeter("المجلد", sizes.folder, sizes.folderMax, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SizeMeter(label: String, used: Long, max: Long, modifier: Modifier) {
    val c = Theme.c
    val f = if (max > 0) used.toFloat() / max else 0f
    val tint = when {
        f > 1f -> c.danger
        f > 0.85f -> c.warning
        else -> c.success
    }
    Glass(modifier, padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Text(label, style = Theme.t.label, color = c.textDim)
        Text("${kb(used)} / ${max / 1024}KB", style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = if (f > 1f) c.danger else c.text)
        Spacer(Modifier.height(8.dp))
        Meter(f, color = tint)
    }
}

/** التصاميم مصغّرة: رأس ملوّن كبير أو شريط، بلون كل تصميم */
@Composable
private fun ThemeGrid(themes: List<PageTheme>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        themes.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { t -> ThemeTile(t, t.key == selected, Modifier.weight(1f)) { onSelect(t.key) } }
                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ThemeTile(t: PageTheme, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val color = hex(t.color)
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(RoundedCornerShape(14.dp)).pressable(onClick = onClick).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val ring = if (c.dark) c.text else color
        Box(Modifier.fillMaxWidth().aspectRatio(0.72f).clip(shape).background(Paper).border(if (on) 2.dp else 1.dp, if (on) ring else c.stroke, shape)) {
            Box(Modifier.fillMaxWidth().fillMaxHeight(if (t.layout == "band") 0.2f else 0.46f).background(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.8f)))))
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(PaperLine))
                Box(Modifier.fillMaxWidth(0.7f).height(4.dp).clip(CircleShape).background(PaperLine))
                Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(color))
            }
            if (on) {
                Box(Modifier.align(Alignment.TopStart).padding(4.dp).size(16.dp).clip(CircleShape).background(Paper), contentAlignment = Alignment.Center) {
                    Icon(Lucide.Check, null, tint = color, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(t.label, style = Theme.t.caption, color = if (on) c.text else c.textDim, maxLines = 1)
    }
}

/** لون التصميم، والألوان الجاهزة، ولون آخر */
@Composable
private fun ColorRow(colors: List<String>, selected: String, design: String, onSelect: (String) -> Unit, onOther: () -> Unit) {
    val c = Theme.c
    val other = selected.isNotBlank() && colors.none { it.equals(selected, ignoreCase = true) }
    Chips {
        Swatch("لون التصميم", hex(design), selected.isBlank(), Lucide.Sparkles) { onSelect("") }
        colors.forEachIndexed { i, col -> Swatch("لون ${i + 1}", hex(col), col.equals(selected, ignoreCase = true)) { onSelect(col) } }
        Swatch("لون آخر", if (other) hex(selected) else c.surfaceHigh, other, Lucide.Palette, iconTint = c.textDim, onClick = onOther)
    }
}

@Composable
private fun Swatch(label: String, color: Color, on: Boolean, icon: ImageVector? = null, iconTint: Color = over(color), onClick: () -> Unit) {
    val c = Theme.c
    Box(
        Modifier.size(40.dp).clip(CircleShape).border(2.dp, if (on) c.text else Color.Transparent, CircleShape).pressable(onClick = onClick)
            .semantics { contentDescription = label; selected = on }.padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxWidth().fillMaxHeight().clip(CircleShape).background(color).border(1.dp, c.stroke, CircleShape), contentAlignment = Alignment.Center) {
            when {
                on -> Icon(Lucide.Check, null, tint = over(color), modifier = Modifier.size(16.dp))
                icon != null -> Icon(icon, null, tint = iconTint, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** لوحة بعنوان ومفتاح: محتواها يظهر حين تُفعّل */
@Composable
private fun SwitchPanel(icon: ImageVector, title: String, checked: Boolean, onChange: (Boolean) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().pressable(haptic = false) { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, c.primary, size = 32.dp)
            Spacer(Modifier.width(10.dp))
            Text(title, style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Switch(checked, onChange)
        }
        AnimatedVisibility(checked) {
            Column(Modifier.padding(top = 14.dp)) { content() }
        }
    }
}

/** فئة على الصفحة: تظهر أو لا، بشارة ووصف */
@Composable
private fun ReadyCardRow(card: ReadyCard, onChange: ((ReadyCard) -> ReadyCard) -> Unit) {
    val c = Theme.c
    val tint = hex(card.color, c.primary)
    val shape = RoundedCornerShape(18.dp)
    val meta = listOf(card.time, card.validity, card.data, card.speed).filter { it.isNotBlank() && it != "غير محدود" }.distinct()
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(shape).background(c.surfaceHigh)
            .border(1.dp, if (card.on) tint.copy(alpha = 0.35f) else c.stroke, shape).padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (card.on) tint else c.strokeStrong))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(card.name, style = Theme.t.bodyStrong, color = if (card.on) c.text else c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (meta.isNotEmpty()) Text(meta.dots(), style = Theme.t.caption, color = c.textDim)
            }
            Spacer(Modifier.width(8.dp))
            Text(card.priceText, style = Theme.t.bodyStrong, color = if (card.on) c.ink(tint) else c.textFaint)
            Spacer(Modifier.width(10.dp))
            Switch(card.on, { on -> onChange { it.copy(on = on) } })
        }
        AnimatedVisibility(card.on) {
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(card.badge, { v -> onChange { it.copy(badge = v.take(24)) } }, "الشارة", Modifier.weight(0.42f))
                Field(card.desc, { v -> onChange { it.copy(desc = v.take(160)) } }, "الوصف", Modifier.weight(0.58f))
            }
        }
    }
}

private val Hues = (0..12).map { Color.hsv((it * 30f) % 360f, 0.78f, 0.86f) }
private val Shades = listOf(0.45f to 0.95f, 0.62f to 0.86f, 0.75f to 0.74f, 0.82f to 0.62f, 0.86f to 0.5f, 0.88f to 0.38f)

private fun hueOf(color: Color): Float = java.awt.Color.RGBtoHSB((color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt(), null)[0] * 360f
private fun toHex(color: Color): String = "#%06x".format(Locale.US, color.toArgb() and 0xFFFFFF)

/** لون آخر: شريط الألوان ودرجاته، أو رمزه مباشرة */
@Composable
private fun ColorSheet(initial: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val c = Theme.c
    var code by remember { mutableStateOf(initial.removePrefix("#").lowercase()) }
    var hue by remember { mutableFloatStateOf(hueOf(hex(initial))) }
    val full = fullHex(code)
    Sheet("لون آخر", onDismiss) {
        HueStrip(hue) { h ->
            hue = h
            code = toHex(Color.hsv(h, 0.78f, 0.72f)).removePrefix("#")
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Shades.forEach { (s, v) ->
                val tone = Color.hsv(hue, s, v)
                val code6 = toHex(tone)
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier.weight(1f).height(40.dp).clip(shape).background(tone)
                        .border(2.dp, if (code6 == full) c.text else Color.Transparent, shape)
                        .pressable { code = code6.removePrefix("#") },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(full?.let { hex(it) } ?: c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(16.dp)))
            Spacer(Modifier.width(12.dp))
            Field(
                code, { v -> code = v.lowercase().filter { ch -> ch.isDigit() || ch in 'a'..'f' }.take(6) }, "HEX", Modifier.weight(1f),
                icon = Lucide.Hash, ltr = true, imeAction = ImeAction.Done, onDone = { full?.let(onPick) },
            )
        }
        Spacer(Modifier.height(16.dp))
        Button("تم", { full?.let(onPick) }, Modifier.fillMaxWidth(), icon = Lucide.Check, enabled = full != null)
    }
}

@Composable
private fun HueStrip(hue: Float, onHue: (Float) -> Unit) {
    val ring = Theme.c.surface
    val pick by rememberUpdatedState(onHue)
    Canvas(
        Modifier.fillMaxWidth().height(36.dp)
            .pointerInput(Unit) { detectTapGestures { pick((it.x / size.width).coerceIn(0f, 1f) * 359f) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> pick((change.position.x / size.width).coerceIn(0f, 1f) * 359f) } },
    ) {
        val r = size.height / 2
        drawRoundRect(Brush.horizontalGradient(Hues), cornerRadius = CornerRadius(r))
        val x = (hue / 360f * size.width).coerceIn(r, size.width - r)
        drawCircle(Color.hsv(hue, 0.78f, 0.86f), radius = r - 4.dp.toPx(), center = Offset(x, r))
        drawCircle(ring, radius = r - 4.dp.toPx(), center = Offset(x, r), style = Stroke(3.dp.toPx()))
    }
}

// صفحتي ------------------------------------------------------------------

/** الصفحة الحالية: الملف ومصدره، وما تعرّف عليه النظام فيها */
@Composable
private fun MineCard(p: CustomPage) {
    val c = Theme.c
    if (!p.has) {
        if (p.files.isEmpty()) EmptyState(Lucide.FileCode2, "لا توجد صفحة")
        return
    }
    val d = p.detect
    Glass(Modifier.fillMaxWidth(), tint = if (d?.linked == true) c.warning else c.primary) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.FileCode2, c.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.text)
                Text(listOfNotNull(p.from.ifBlank { null }, p.at?.let { Fmt.ago(it) }, kb(p.size)).dots(), style = Theme.t.caption, color = c.textDim)
            }
        }
        if (d != null) {
            Spacer(Modifier.height(12.dp))
            Chips {
                Found(d.form, "نموذج الدخول")
                Found(d.code, "حقل الكود")
                Found(d.password, "كلمة المرور")
                Found(d.submit, "زر الدخول")
                if (d.linked) Tag("مربوطة يدوياً بـ SNHotspot.login", c.warning, icon = Lucide.TriangleAlert)
            }
        }
    }
}

@Composable
private fun Found(ok: Boolean, label: String) {
    val c = Theme.c
    Tag(label, if (ok) c.success else c.textFaint, icon = if (ok) Lucide.CircleCheck else Lucide.CircleX)
}

@Composable
private fun UploadProgress(sent: Int, total: Int) {
    val c = Theme.c
    Column(Modifier.padding(top = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("رفع", style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
            if (total > 0) Text("$sent / $total", style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.text)
        }
        Spacer(Modifier.height(8.dp))
        Meter(if (total > 0) sent.toFloat() / total else 0f)
    }
}

@Composable
private fun FilesPanel(
    p: CustomPage,
    dropped: List<SkippedFile>,
    run: Runner,
    onOpen: ((CustomFile) -> Unit)?,
    onFile: (CustomFile) -> Unit,
    onZip: (String) -> Unit,
    onDelete: (CustomFile) -> Unit,
    onWipe: () -> Unit,
) {
    val c = Theme.c
    Panel(Lucide.Folder, "المجلد", trailing = {
        Text("${p.files.size} / ${p.maxFiles} · ${kb(p.bytes)}", style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textDim)
    }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionChip("الأصلية", Lucide.Download, { onZip("orig") }, enabled = run.busy == null)
            if (p.has) ActionChip("المربوطة", Lucide.Download, { onZip("linked") }, enabled = run.busy == null)
            Spacer(Modifier.weight(1f))
            ActionChip("حذف الكل", Lucide.Trash2, onWipe, tint = c.danger, enabled = run.busy == null)
        }
        Spacer(Modifier.height(10.dp))
        p.files.forEach { f ->
            key(f.id, f.path) {
                FileRow(
                    f, run.isBusy("file:${f.id}"), run.busy == null, onOpen?.let { open -> { open(f) } }, { onFile(f) },
                    if (f.id > 0) ({ onDelete(f) }) else null,
                )
            }
        }
        Notes(p, dropped)
    }
}

@Composable
private fun FileRow(f: CustomFile, busy: Boolean, enabled: Boolean, onOpen: (() -> Unit)?, onDownload: () -> Unit, onDelete: (() -> Unit)?) {
    val c = Theme.c
    val page = f.role in PageRoles
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(14.dp))
            .background(if (page) c.soft(0.06f) else Color.Transparent)
            .then(if (onOpen != null) Modifier.pressable(haptic = false, onClick = onOpen) else Modifier)
            .padding(start = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(roleIcon(f.role), null, tint = if (page) c.primary else c.textDim, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(f.path, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.text)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(listOfNotNull(RoleLabels[f.role], kb(f.size)).dots(), style = Theme.t.caption, color = c.textDim)
                when (f.linked) {
                    true -> Tag("مربوطة", c.success, Modifier.padding(start = 6.dp), icon = Lucide.Link)
                    false -> Tag("مربوطة يدوياً", c.warning, Modifier.padding(start = 6.dp), icon = Lucide.Link)
                    null -> Unit
                }
            }
        }
        RoundIcon(Lucide.Download, { if (enabled) onDownload() }, tint = if (busy) c.textFaint else c.primary, size = 36.dp, label = "تنزيل")
        onDelete?.let { RoundIcon(Lucide.Trash2, { if (enabled) it() }, tint = c.danger, size = 36.dp, label = "حذف") }
    }
}

/** ملاحظات المجلد كما يعرضها الموقع: صفحة الدخول، والمراجع الناقصة، والتحويل، وما لم يُحفظ */
@Composable
private fun Notes(p: CustomPage, dropped: List<SkippedFile>) {
    val c = Theme.c
    val skipped = dropped + p.skipped
    if (p.has && p.loginFrom.isBlank() && p.missing.isEmpty() && p.converted.isEmpty() && skipped.isEmpty()) return
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!p.has) Note(Lucide.TriangleAlert, c.warning, "غير موجود:", listOf("login.html"))
        if (p.has && p.loginFrom.isNotBlank()) Note(Lucide.CircleCheck, c.success, "صفحة الدخول:", listOf(p.loginFrom))
        if (p.missing.isNotEmpty()) Note(Lucide.TriangleAlert, c.warning, "غير موجودة في المجلد:", p.missing)
        if (p.converted.isNotEmpty()) Note(Lucide.CircleCheck, c.info, "حُوّلت إلى UTF-8:", p.converted)
        if (skipped.isNotEmpty()) SkippedNote(skipped)
    }
}

@Composable
private fun Note(icon: ImageVector, tint: Color, label: String, refs: List<String>) {
    val c = Theme.c
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp), tint = tint, shade = false).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = Theme.t.label, color = c.text)
        }
        Spacer(Modifier.height(6.dp))
        Chips { refs.forEach { Ref(it) } }
    }
}

@Composable
private fun Ref(text: String) {
    val c = Theme.c
    val shape = RoundedCornerShape(8.dp)
    Text(
        text, style = Theme.t.caption.copy(fontFamily = Mono, textDirection = TextDirection.Ltr), color = c.text,
        modifier = Modifier.clip(shape).background(c.surfaceHigh).border(1.dp, c.stroke, shape).padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

@Composable
private fun SkippedNote(list: List<SkippedFile>) {
    val c = Theme.c
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceHigh).pressable(haptic = false) { open = !open }.padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Info, null, tint = c.textDim, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("لم تُحفظ ${Fmt.int(list.size)}", style = Theme.t.label, color = c.text, modifier = Modifier.weight(1f))
            Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { s ->
                    Column {
                        Ref(s.path)
                        Text(s.why, style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(start = 2.dp, top = 2.dp))
                    }
                }
            }
        }
    }
}

/** محدِّدات CSS لحقول الصفحة (فارغ: تلقائي) وظهور الإعلانات */
@Composable
private fun FieldsPanel(m: CustomPageModel, run: Runner, onPick: (() -> Unit)?, onSave: () -> Unit) {
    Panel(Lucide.MousePointer2, "الحقول") {
        if (onPick != null) {
            Button("تحديد بالنقر", onPick, Modifier.fillMaxWidth(), icon = Lucide.MousePointer2, tone = Tone.Neutral, enabled = run.busy == null)
            Spacer(Modifier.height(14.dp))
        }
        Selector(m.code, { m.code = it }, "حقل الكود", run.err("code"))
        Selector(m.password, { m.password = it }, "كلمة المرور", run.err("password"))
        Selector(m.submit, { m.submit = it }, "زر الدخول", run.err("submit"))
        Selector(m.form, { m.form = it }, "نموذج الدخول", run.err("form"))
        Selector(m.adsAfter, { m.adsAfter = it }, "مكان الإعلانات", run.err("adsAfter"))
        ToggleRow("الإعلانات", m.showAds, { m.showAds = it }, icon = Lucide.Megaphone)
        Spacer(Modifier.height(12.dp))
        Button("حفظ", onSave, Modifier.fillMaxWidth(), icon = Lucide.Save, loading = run.isBusy("fields"), enabled = run.busy == null)
    }
}

@Composable
private fun Selector(value: String, onChange: (String) -> Unit, label: String, error: String?) {
    Field(
        value, { onChange(it.take(200)) }, label, ltr = true, error = error,
        trailing = if (value.isBlank()) ({ Text("تلقائي", style = Theme.t.caption, color = Theme.c.textFaint) }) else null,
    )
    Spacer(Modifier.height(10.dp))
}

// أجهزة MikroTik -------------------------------------------------------

@Composable
private fun PageRoutersPanel(d: LoginPageData, mode: String, busy: Boolean, onDeploy: () -> Unit, onRestore: () -> Unit) {
    val c = Theme.c
    val active = d.routers.any { it.active }
    val ready = mode == "ready" || (d.custom.has && d.custom.detect?.linked != true)
    Panel(Lucide.Router, "أجهزة MikroTik") {
        if (d.routers.isEmpty()) {
            Text("لا توجد أجهزة MikroTik", style = Theme.t.body, color = c.textDim)
        } else {
            d.routers.forEach { r -> key(r.id) { PageRouterRow(r) } }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button("نشر", onDeploy, Modifier.weight(1f), icon = Lucide.CloudUpload, enabled = d.panelOk && active && ready && !busy)
                Button("استرجاع", onRestore, Modifier.weight(1f), icon = Lucide.Undo2, tone = Tone.Neutral, enabled = active && !busy)
            }
        }
    }
}

@Composable
private fun PageRouterRow(r: PageRouter) {
    val c = Theme.c
    val tone = when (r.state) {
        "deployed" -> c.success
        "failed", "restore_failed" -> c.danger
        "restored" -> c.info
        else -> c.textFaint
    }
    val bits = listOfNotNull(
        "متوقف".takeIf { !r.active },
        r.mode?.let { if (it == "custom") "صفحتي" else "صفحة جاهزة" },
        r.dir.ifBlank { null },
        r.at?.let { Fmt.ago(it) },
    )
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 7.dp)) { StatusDot(statusColor(c, r.status)) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    r.name, style = Theme.t.bodyStrong, color = if (r.active) c.text else c.textFaint,
                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                r.stateLabel?.takeIf { it.isNotBlank() }?.let { Tag(it, tone) }
            }
            if (bits.isNotEmpty()) Text(bits.dots(), style = Theme.t.caption, color = c.textDim)
            r.why?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.caption, color = c.danger) }
        }
    }
}
