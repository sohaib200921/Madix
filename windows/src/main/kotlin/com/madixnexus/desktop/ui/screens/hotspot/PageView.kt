package com.madixnexus.desktop.ui.screens.hotspot

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.AppJson
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.os.Dialogs
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.os.MadixRes
import com.madixnexus.desktop.core.os.Os
import com.madixnexus.desktop.data.CustomFile
import com.madixnexus.desktop.data.PageFileView
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.brand.SvgPainter
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.ErrorState
import com.madixnexus.desktop.ui.components.FilterChips
import com.madixnexus.desktop.ui.components.GlassBox
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.NoticeKind
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.notify.label
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.rememberParamLoader
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.Type
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import okhttp3.Cache
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.skia.Data
import org.jetbrains.skia.FontMgr

// ---------------------------------------------------------------------
// «صفحتي» كما يراها الزبون: معاينة ملفات المجلد، و«تحديد بالنقر» لحقل الكود وزر الدخول.
// صفحة HTML تُعرض في نافذة بعرض هاتف من نصّها الذي يرسله الخادم: يقدّمها التطبيق على الجهاز نفسه برابط عشوائي، ولا تنتقل إلى أي رابط
// ---------------------------------------------------------------------

/** ما اختاره «تحديد بالنقر»، يعود به إلى صفحة الدخول فتحفظه */
internal const val PAGE_PICK = "page-pick"

/** صفحات تظهر للزبون في جذر المجلد: تبويبات المعاينة */
private val ShownPages = setOf("login", "alogin", "status", "logout", "error", "page")

internal fun shownPages(files: List<CustomFile>): List<CustomFile> = files.filter { "/" !in it.path && it.role in ShownPages }

/** عنصر حدّده المستخدم: حقل الكود مع نموذجه، أو زر الدخول مع حقل كلمة المرور */
@Serializable
internal data class FieldPick(val step: String = "", val selector: String = "", val form: String = "", val password: String = "")

internal fun fieldPick(json: String): FieldPick? =
    runCatching { AppJson.decodeFromString<FieldPick>(json) }.getOrNull()?.takeIf { it.selector.isNotBlank() && it.step in setOf("code", "submit") }

// المستندات ---------------------------------------------------------------

private val DocType = Regex("""^\s*(?:<\?xml[^>]*>\s*)?(?:<!--.*?-->\s*)*<!doctype[^>]*>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val Refresh = Regex("""<meta\b[^>]*http-equiv\s*=\s*["']?\s*refresh[^>]*>""", RegexOption.IGNORE_CASE)

/** قاعدة صفحة التحديد: سكربتاتها موقوفة إلا سكربت التطبيق صاحب [nonce]، وأنماطها وصورها كما هي */
internal fun pickPolicy(nonce: String): String =
    "default-src 'none'; img-src data: https:; style-src 'unsafe-inline' data: https:; font-src data: https:; media-src data:; " +
        "script-src 'nonce-$nonce'; connect-src 'self'; form-action 'none'; base-uri 'none'"

/** قاعدة المعاينة: الصفحة معزولة، تعمل سكربتاتها ولا تُرسل نموذجاً ولا تفتح نافذة */
internal const val VIEW_POLICY = "sandbox allow-scripts; form-action 'none'; base-uri 'none'"

/** صفحة الزبون للتحديد ومعها سكربت التطبيق، بلا انتقال تلقائي */
internal fun pickDocument(html: String, script: String, nonce: String, back: String): String {
    val at = DocType.find(html)?.range?.last?.plus(1) ?: 0
    val own = "<script nonce=\"$nonce\">window.MadixPick={picked:function(j){fetch('$back',{method:'POST',body:j});}};" +
        "document.addEventListener('DOMContentLoaded',function(){$script\n});</script>"
    return Refresh.replace(html.substring(0, at), "") + own + Refresh.replace(html.substring(at), "")
}

/** يقدّم صفحة واحدة لنافذة المتصفح على هذا الجهاز وحده، ويستقبل ما نُقر فيها */
internal class PageServer(private val policy: String, private val onPick: (FieldPick) -> Unit = {}, page: (back: String) -> String) : AutoCloseable {
    private val token = ByteArray(18).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
    private val body = page("/$token/pick").toByteArray()
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 4)
    private val pool = Executors.newCachedThreadPool { r -> Thread(r, "madix-page").apply { isDaemon = true } }

    val url: String get() = "http://127.0.0.1:${server.address.port}/$token/"

    init {
        server.executor = pool
        server.createContext("/") { x ->
            x.use {
                val host = x.requestHeaders.getFirst("Host")
                when {
                    host != "127.0.0.1:${server.address.port}" -> x.sendResponseHeaders(403, -1)
                    x.requestMethod == "POST" && x.requestURI.path == "/$token/pick" -> {
                        val json = x.requestBody.readNBytes(MOST).toString(Charsets.UTF_8)
                        x.sendResponseHeaders(204, -1)
                        fieldPick(json)?.let(onPick)
                    }
                    x.requestURI.path == "/$token/" -> {
                        x.responseHeaders.apply {
                            set("Content-Type", "text/html; charset=utf-8")
                            set("Cache-Control", "no-store")
                            set("Referrer-Policy", "no-referrer")
                            set("X-Content-Type-Options", "nosniff")
                            set("Content-Security-Policy", policy)
                        }
                        x.sendResponseHeaders(200, body.size.toLong())
                        x.responseBody.write(body)
                    }
                    else -> x.sendResponseHeaders(404, -1)
                }
            }
        }
        server.start()
    }

    override fun close() {
        server.stop(0)
        pool.shutdownNow()
    }

    private companion object {
        const val MOST = 64 * 1024
    }
}

/** نافذة بعرض هاتف وبلا شريط عنوان متصفح (Edge أو Chrome)، وإلا فالمتصفح كما هو */
private object PageWindow {
    private val browser: File? by lazy {
        if (!Os.windows) null
        else listOf("ProgramFiles(x86)", "ProgramFiles", "LocalAppData").mapNotNull { System.getenv(it) }
            .flatMap { listOf(File(it, "Microsoft/Edge/Application/msedge.exe"), File(it, "Google/Chrome/Application/chrome.exe")) }.firstOrNull { it.isFile }
    }

    fun open(url: String): Boolean {
        val exe = browser ?: return Dialogs.browse(url)
        return runCatching { ProcessBuilder(exe.path, "--app=$url", "--window-size=430,860").start() }.isSuccess || Dialogs.browse(url)
    }
}

/** شاشة ثابتة الارتفاع: رأس، والملف في الوسط، وأزرار أسفله */
@Composable
private fun PageFrame(
    title: String,
    subtitle: String? = null,
    path: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    header: (@Composable () -> Unit)? = null,
    bottom: @Composable RowScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val nav = LocalNav.current
    val c = Theme.c
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = 1000.dp).fillMaxWidth().height(76.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(Lucide.ChevronRight, { nav.popBackStack() }, label = "رجوع")
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (path) Fmt.ltr(title) else title, style = if (path) Theme.t.mono else Theme.t.title, color = c.text,
                    maxLines = 1, overflow = TextOverflow.MiddleEllipsis,
                )
                if (subtitle != null) Text(subtitle, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            actions()
        }
        header?.invoke()
        GlassBox(Modifier.weight(1f).widthIn(max = 1000.dp).fillMaxWidth(), content = content)
        Row(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, content = bottom,
        )
    }
}

@Composable
private fun Unshown() = EmptyState(Lucide.ImageOff, "تعذّر عرض الملف")

// المعاينة ----------------------------------------------------------------

/** معاينة ملف من «صفحتي» كما يظهر للزبون، والتنقل بين ملفات المجلد */
@Composable
fun PageFileScreen(path: String) {
    val app = LocalApp.current
    val c = Theme.c
    val context = LocalContext.current
    val run = rememberRunner()
    val folder by rememberLoader("page-files") { app.repo.loginPage() }.first
    val loader = rememberParamLoader("page-file", mapOf("path" to path)) { p -> app.repo.customView(p["path"].toString()) }
    val load by loader.state.collectAsState()
    val params by loader.params.collectAsState()
    val at = params["path"].toString()
    val files = folder.data?.custom?.files.orEmpty()
    val here = files.indexOfFirst { it.path == at }
    val file = files.getOrNull(here)
    val pages = shownPages(files)
    fun go(i: Int) = files.getOrNull(i)?.let { loader.set("path", it.path) }

    PageFrame(
        at, file?.let { listOf(roleLabel(it.role), kb(it.size)).dots() }, path = true,
        actions = {
            if (file != null) RoundIcon(Lucide.Download, {
                run.fetch("save", block = { if (file.id == 0L) app.repo.customLogin("orig") else app.repo.customFile(file.id) }) { f ->
                    Share.file(context, f.name, f.bytes, f.mime)
                }
            }, tint = if (run.isBusy("save")) c.textFaint else c.primary, label = "حفظ")
        },
        header = if (pages.size > 1 && pages.any { it.path == at }) ({
            FilterChips(
                pages.map { it.path to if (it.role == "page") it.path.substringBeforeLast('.') else roleLabel(it.role) }, at,
                { loader.set("path", it) }, Modifier.widthIn(max = 1000.dp).fillMaxWidth().padding(bottom = 12.dp),
            )
        }) else null,
        bottom = {
            Button("السابق", { go(here - 1) }, Modifier.weight(1f), icon = Lucide.ChevronRight, tone = Tone.Neutral, enabled = here > 0, height = 46.dp)
            Text(
                if (here < 0) "—" else Fmt.ltr("${here + 1} / ${files.size}"), style = Theme.t.label, color = c.textDim,
                textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 56.dp),
            )
            Button("التالي", { go(here + 1) }, Modifier.weight(1f), icon = Lucide.ChevronLeft, tone = Tone.Neutral, enabled = here in 0 until files.lastIndex, height = 46.dp)
        },
    ) {
        val d = load.data?.takeIf { it.path == at }
        when {
            d != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { FileView(d) }
            load.error != null && !load.loading -> ErrorState(load.error.orEmpty(), { loader.refresh() }, Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()))
            else -> CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = c.primary, strokeWidth = 2.6.dp)
        }
    }
}

/** محتوى الملف من رابط data: الذي يرسله الخادم */
internal fun dataBytes(data: String): ByteArray? {
    val at = data.indexOf(";base64,").takeIf { data.startsWith("data:") && it > 0 } ?: return null
    return runCatching { Base64.getDecoder().decode(data.substring(at + 8)) }.getOrNull()?.takeIf { it.isNotEmpty() }
}

@Composable
private fun FileView(d: PageFileView) {
    val c = Theme.c
    when (d.kind) {
        "page" -> WebPage(d.html)
        "image" -> {
            val image = remember(d) { dataBytes(d.data)?.let { bytes -> runCatching { if (d.mime.contains("svg")) SvgPainter(bytes) else BitmapPainter(bytes.decodeToImageBitmap(), filterQuality = FilterQuality.High) }.getOrNull() } }
            if (image == null) Unshown()
            else Box(Modifier.fillMaxSize().checker(c.surfaceHigh).padding(24.dp), contentAlignment = Alignment.Center) { Image(image, null, contentScale = ContentScale.Inside) }
        }
        "font" -> {
            // خط الزبون بترميز woff لا تقرؤه Skia على ويندوز دائماً: عندها يُعرض أنه تعذّر
            val font = remember(d) { dataBytes(d.data)?.let { bytes -> runCatching { FontFamily(Font("page-${d.path}", bytes)).takeIf { FontMgr.default.makeFromData(Data.makeFromBytes(bytes)) != null } }.getOrNull() } }
            if (font == null) Unshown()
            else Column(Modifier.verticalScroll(rememberScrollState()).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                listOf("أبجد هوز حطي كلمن سعفص قرشت", "0123456789 ٠١٢٣٤٥٦٧٨٩", "ABCDEFGHIJKLM abcdefghijklm").forEach {
                    Text(it, style = Theme.t.title.copy(fontFamily = font, fontSize = 30.sp, lineHeight = 50.sp), color = c.text, textAlign = TextAlign.Center)
                }
            }
        }
        "text" -> SelectionContainer(Modifier.fillMaxSize()) {
            Text(
                d.text + if (d.cut) "\n…" else "", style = Theme.t.mono.copy(fontSize = 13.sp, lineHeight = 21.sp, textDirection = TextDirection.Ltr, textAlign = TextAlign.Left), color = c.text,
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            )
        }
        "media" -> {
            val context = LocalContext.current
            val bytes = remember(d) { dataBytes(d.data) }
            if (bytes == null) Unshown()
            else Opener(if (d.mime.startsWith("video/")) Lucide.Film else Lucide.Volume2, "تشغيل") { Share.view(context, d.path.substringAfterLast('/'), bytes, d.mime) }
        }
        else -> Unshown()
    }
}

/** مربعات خفيفة خلف الصورة تُظهر الشفاف منها */
private fun Modifier.checker(tone: Color) = drawBehind {
    val side = 11.dp.toPx()
    var y = 0
    while (y * side < size.height) {
        var x = y % 2
        while (x * side < size.width) {
            drawRect(tone, Offset(x * side, y * side), Size(side, side))
            x += 2
        }
        y++
    }
}

@Composable
private fun Opener(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconOrb(icon, Theme.c.primary, size = 84.dp)
        Spacer(Modifier.height(20.dp))
        Button(label, onClick, Modifier.widthIn(min = 200.dp), icon = Lucide.ExternalLink)
    }
}

@Composable
private fun WebPage(html: String) {
    val notice = LocalNotice.current
    var server by remember(html) { mutableStateOf<PageServer?>(null) }
    DisposableEffect(html) { onDispose { server?.close() } }
    Opener(Lucide.Smartphone, "عرض الصفحة") {
        val s = server ?: runCatching { PageServer(VIEW_POLICY) { html } }.getOrNull()
        server = s
        if (s == null || !PageWindow.open(s.url)) notice.show("تعذّر فتح المتصفح.", NoticeKind.Error)
    }
}

// التحديد بالنقر -------------------------------------------------------------

/** ينقر المستخدم حقل الكود ثم زر الدخول داخل صفحته، وما اختاره يعود إلى صفحة الدخول فتحفظه */
@Composable
fun PagePickScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val (state, loader) = rememberLoader("page-pick") { app.repo.customSource() }
    val load by state
    var attempt by remember { mutableIntStateOf(0) }
    var picks by remember { mutableStateOf(emptyList<FieldPick>()) }
    val html = load.data?.html
    val server = remember(html, attempt) {
        if (html == null) null
        else runCatching {
            val nonce = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
            val script = MadixRes.bytes("/js/page_pick.js").toString(Charsets.UTF_8)
            PageServer(pickPolicy(nonce), onPick = { p ->
                scope.launch {
                    picks = picks.filterNot { it.step == p.step } + p
                    // اكتمل الاثنان: تعود نافذة التطبيق للحفظ
                    if (picks.size == 2) Dialogs.frame?.toFront()
                }
            }) { back -> pickDocument(html, script, nonce, back) }
        }.getOrNull()
    }
    DisposableEffect(server) { onDispose { server?.close() } }
    fun open() {
        if (server == null || !PageWindow.open(server.url)) notice.show("تعذّر فتح المتصفح.", NoticeKind.Error)
    }

    PageFrame(
        "تحديد بالنقر",
        header = { PickSteps(picks) },
        bottom = {
            Button(
                "إعادة", {
                    picks = emptyList()
                    attempt++
                }, Modifier.weight(1f), icon = Lucide.RotateCcw, tone = Tone.Neutral, enabled = picks.isNotEmpty(),
            )
            Button(
                "حفظ", {
                    nav.previousBackStackEntry?.savedStateHandle?.set(PAGE_PICK, AppJson.encodeToString(picks))
                    nav.popBackStack()
                }, Modifier.weight(1f), icon = Lucide.Save, enabled = picks.isNotEmpty(),
            )
        },
    ) {
        when {
            html != null -> Column(
                Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Opener(Lucide.MousePointerClick, "فتح الصفحة") { open() }
                picks.forEach { p ->
                    Spacer(Modifier.height(12.dp))
                    Text(Fmt.ltr(p.selector), style = Theme.t.mono, color = c.textDim, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                }
            }
            load.error != null && !load.loading -> ErrorState(load.error.orEmpty(), { loader.refresh() }, Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()))
            else -> CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = c.primary, strokeWidth = 2.6.dp)
        }
    }
}

/** الخطوتان: الحالية بلون التطبيق، والمنتهية بعلامة ولون إطارها في الصفحة */
@Composable
private fun PickSteps(picks: List<FieldPick>) {
    val c = Theme.c
    val steps = listOf(Triple("code", "حقل الكود", c.success), Triple("submit", "زر الدخول", c.warning))
    val now = steps.firstOrNull { s -> picks.none { it.step == s.first } }?.first
    Row(Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { i, (key, label, mark) ->
            val done = picks.any { it.step == key }
            val tint = if (done) mark else if (key == now) c.primary else c.textFaint
            Row(
                Modifier.weight(1f).glass(ChipShape, Pane.Round, tint = tint, shade = false).padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                if (done) Icon(Lucide.Check, null, tint = tint, modifier = Modifier.size(16.dp))
                else Text(Fmt.int(i + 1), style = Theme.t.label, color = tint)
                Spacer(Modifier.width(8.dp))
                Text(label, style = Theme.t.label, color = if (done || key == now) c.text else c.textDim, maxLines = 1)
            }
        }
    }
}
