package com.madixnexus.android.ui.screens.hotspot
import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.madixnexus.android.R
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Share
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.CustomFile
import com.madixnexus.android.data.PageFileView
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Pane
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.theme.Theme
import kotlinx.serialization.Serializable
import java.util.Locale

// ---------------------------------------------------------------------
// «صفحتي» كما يراها الزبون: معاينة ملفات المجلد، و«تحديد بالنقر» لحقل الكود وزر الدخول.
// الصفحة تُعرض من نصّها الذي يرسله الخادم في إطار معزول: بلا ملفات الهاتف، وبلا انتقال إلى أي رابط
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

private fun policy(rules: String) = "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; $rules; form-action 'none'; base-uri 'none'\">"

/** صفحة الزبون للتحديد: سكربتاتها موقوفة، وأنماطها وصورها كما هي. القاعدة أول الصفحة بعد نوعها فتشمل كل ما فيها */
internal fun pickDocument(html: String): String {
    val rules = policy("img-src data: https:; style-src 'unsafe-inline' data: https:; font-src data: https:; media-src data:")
    val at = DocType.find(html)?.range?.last?.plus(1) ?: 0
    return Refresh.replace(html.substring(0, at) + rules + html.substring(at), "")
}

private fun escaped(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

/** ملف غير الصفحات في مستند بسيط بألوان التطبيق: صورة أو خط أو وسائط أو نص. null لمحتوى لا يُعرض */
internal fun fileDocument(f: PageFileView, ink: String, paper: String, soft: String): String? {
    // المحتوى رابط data: يكتبه الخادم بترميز base64: أي حرف آخر يعني أنه ليس كذلك
    if (f.kind != "text" && (!f.data.startsWith("data:") || f.data.any { it == '"' || it == '\'' || it == '<' || it == ')' })) return null
    val (style, body) = when (f.kind) {
        "image" -> "body{display:flex;align-items:center;justify-content:center;padding:16px;" +
            "background:$paper repeating-conic-gradient($soft 0 25%,transparent 0 50%) 0 0/22px 22px}" +
            "img{max-width:100%;max-height:calc(100vh - 32px)}" to "<img alt=\"\" src=\"${f.data}\">"
        "font" -> "@font-face{font-family:own;src:url(${f.data})}" +
            "body{padding:28px 20px;font:26px/1.9 own,sans-serif;text-align:center}div+div{margin-top:18px}" to
            "<div dir=\"rtl\">أبجد هوز حطي كلمن سعفص قرشت</div><div>0123456789 ٠١٢٣٤٥٦٧٨٩</div><div>ABCDEFGHIJKLM abcdefghijklm</div>"
        "media" -> {
            val tag = if (f.mime.startsWith("video/")) "video" else "audio"
            "body{display:flex;align-items:center;justify-content:center;padding:16px}$tag{width:100%;max-height:calc(100vh - 32px)}" to
                "<$tag controls preload=\"metadata\" src=\"${f.data}\"></$tag>"
        }
        else -> "pre{margin:0;padding:16px;font:13px/1.65 monospace;white-space:pre-wrap;overflow-wrap:anywhere;direction:ltr;text-align:left}" to
            "<pre>${escaped(f.text)}${if (f.cut) "\n…" else ""}</pre>"
    }
    return "<!DOCTYPE html><html><head><meta charset=\"utf-8\">" + policy("img-src data:; media-src data:; font-src data:; style-src 'unsafe-inline'") +
        "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">" +
        "<style>*{box-sizing:border-box}html{background:$paper;color:$ink}body{margin:0;min-height:100vh}$style</style></head><body>$body</body></html>"
}

private fun css(color: Color): String = "#%06x".format(Locale.ROOT, color.toArgb() and 0xFFFFFF)

// الإطار المعزول ----------------------------------------------------------

/**
 * صفحة HTML من نصّها: لا تنتقل إلى أي رابط ولا تصل ملفات الهاتف، و[online] لصفحة الزبون التي تجلب خطاً أو صورة من موقع آخر.
 * [inject]: سكربت التطبيق يُشغَّل بعد ظهور الصفحة، ورسائله تصل [onPick].
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun PageWeb(
    html: String,
    modifier: Modifier = Modifier,
    scripts: Boolean = false,
    online: Boolean = false,
    paper: Color = Color.White,
    inject: String? = null,
    onPick: (FieldPick) -> Unit = {},
) {
    val context = LocalContext.current
    val pick by rememberUpdatedState(onPick)
    // محرك الصفحات قد يكون معطّلاً أو قيد التحديث، وقد تتعطّل صفحة ثقيلة: رسالة بدل توقف التطبيق
    var broken by remember { mutableStateOf(false) }
    val web = remember { runCatching { WebView(context) }.getOrNull() }
    if (web == null || broken) {
        Unshown(modifier)
        return
    }
    AndroidView(
        factory = {
            web.apply {
                setBackgroundColor(paper.toArgb())
                settings.apply {
                    allowFileAccess = false
                    allowContentAccess = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    setGeolocationEnabled(false)
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true

                    override fun onPageFinished(view: WebView, url: String?) {
                        if (inject != null) view.evaluateJavascript(inject, null)
                    }

                    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                        broken = true
                        return true
                    }
                }
                if (inject != null) addJavascriptInterface(PickBridge { p -> post { pick(p) } }, "MadixPick")
            }
        },
        update = { view ->
            if (view.tag != html) {
                view.tag = html
                view.settings.javaScriptEnabled = scripts || inject != null
                view.settings.blockNetworkLoads = !online
                view.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
            }
        },
        onRelease = { it.destroy() },
        modifier = modifier.clipToBounds(),
    )
}

/** ما يستدعيه سكربت التحديد؛ يصل من خيط آخر */
internal class PickBridge(private val onPick: (FieldPick) -> Unit) {
    @JavascriptInterface
    fun picked(json: String) {
        fieldPick(json)?.let(onPick)
    }
}

@Composable
private fun Unshown(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) { EmptyState(Lucide.ImageOff, "تعذّر عرض الملف") }
}

/** شاشة ثابتة الارتفاع: رأس، والصفحة في الوسط بعرض هاتف، وأزرار أسفلها */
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
    val shape = RoundedCornerShape(24.dp)
    Backdrop {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Lucide.ChevronRight, { nav.popBackStack() }, label = "رجوع")
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (path) Fmt.ltr(title) else title, style = if (path) Theme.t.mono else Theme.t.heading, color = c.text,
                        maxLines = 1, overflow = TextOverflow.MiddleEllipsis,
                    )
                    if (subtitle != null) Text(subtitle, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                actions()
            }
            header?.invoke()
            Box(
                Modifier.weight(1f).widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 14.dp)
                    .clip(shape).background(c.surface).border(1.dp, c.stroke, shape),
                content = content,
            )
            Row(
                Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = bottom,
            )
        }
    }
}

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
            if (file != null) RoundIcon(Lucide.Share2, {
                run.fetch("share", block = { if (file.id == 0L) app.repo.customLogin("orig") else app.repo.customFile(file.id) }) { f ->
                    Share.file(context, f.name, f.bytes, f.mime)
                }
            }, tint = if (run.isBusy("share")) c.textFaint else c.primary, label = "مشاركة")
        },
        header = if (pages.size > 1 && pages.any { it.path == at }) ({
            FilterChips(
                pages.map { it.path to if (it.role == "page") it.path.substringBeforeLast('.') else roleLabel(it.role) }, at,
                { loader.set("path", it) }, Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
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
            d != null && d.kind == "page" -> PageWeb(d.html, Modifier.fillMaxSize(), scripts = true, online = true)
            d != null -> {
                val doc = remember(d, c.dark) { fileDocument(d, css(c.text), css(c.surface), css(c.surfaceHigh)) }
                if (doc != null) PageWeb(doc, Modifier.fillMaxSize(), paper = c.surface) else Unshown(Modifier.fillMaxSize())
            }
            load.error != null && !load.loading -> ErrorState(load.error.orEmpty(), { loader.refresh() }, Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()))
            else -> CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = c.primary, strokeWidth = 2.6.dp)
        }
    }
}

// التحديد بالنقر -------------------------------------------------------------

/** ينقر المستخدم حقل الكود ثم زر الدخول داخل صفحته، وما اختاره يعود إلى صفحة الدخول فتحفظه */
@Composable
fun PagePickScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val resources = LocalResources.current
    val (state, loader) = rememberLoader("page-pick") { app.repo.customSource() }
    val load by state
    val script = remember { resources.openRawResource(R.raw.page_pick).bufferedReader().use { it.readText() } }
    var attempt by remember { mutableIntStateOf(0) }
    var picks by remember { mutableStateOf(emptyList<FieldPick>()) }
    val haptic = LocalHapticFeedback.current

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
        val d = load.data
        when {
            d != null -> key(attempt) {
                val doc = remember(d) { pickDocument(d.html) }
                PageWeb(doc, Modifier.fillMaxSize(), online = true, inject = script, onPick = { p ->
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    picks = picks.filterNot { it.step == p.step } + p
                })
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
    Row(
        Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        steps.forEachIndexed { i, (key, label, mark) ->
            val done = picks.any { it.step == key }
            val tint = if (done) mark else if (key == now) c.primary else c.textFaint
            Row(
                Modifier.weight(1f).glass(ChipShape, Pane.Round, tint = tint, shade = false)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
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
