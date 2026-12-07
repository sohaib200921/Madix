package com.madixnexus.android.ui.screens.cards

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.CardPainter
import com.madixnexus.android.core.CardSheet
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Pdf
import com.madixnexus.android.core.Share
import com.madixnexus.android.core.long
import com.madixnexus.android.data.PrintCards
import com.madixnexus.android.data.PrintInfo
import com.madixnexus.android.data.PrintSource
import com.madixnexus.android.data.PrintTemplate
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.CardFilters
import com.madixnexus.android.ui.nav.TemplateR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.hotspot.CheckRow
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------------
// طباعة الكروت: قوالب الموقع تُرسم PDF أصلياً بمقاس ورقها (لا صوراً)، مع معاينة الصفحات
// وتعليم الكروت كمطبوعة بعد الطباعة أو المشاركة
// ---------------------------------------------------------------------

private const val PAGE_PREVIEW = 1240
private const val THUMB = 420

private val Modes = listOf("batch" to "دفعة", "category" to "باقة", "range" to "نطاق تسلسلي")

/** صور التصاميم بعد تنزيلها: مفتاحها مسارها كما في التصميم */
internal suspend fun printImages(app: AppContainer, info: PrintInfo): Map<String, Bitmap> = withContext(Dispatchers.IO) {
    info.images.mapNotNull { (path, url) -> app.repo.image(url)?.let { CardSheet.decode(it) }?.let { path to it } }.toMap()
}

/** وصف القالب المختصر: الورق والشبكة وعدد الكروت في الصفحة */
internal fun templateLine(t: PrintTemplate): String {
    val paper = if (t.paper == "custom") "${Fmt.num(t.paperWidth)}×${Fmt.num(t.paperHeight)} ملم" else t.paper
    return "$paper · ${t.cols}×${t.rows} · ${Fmt.int(t.perPage)} كرت/صفحة"
}

@Composable
fun PrintScreen(batch: Long? = null, category: Long? = null, sale: Long? = null, ids: String? = null, filter: String? = null, title: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val context = LocalContext.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val run = rememberRunner()
    val (state, loader) = rememberLoader("print") { app.repo.print() }
    val load by state
    RefreshOnReturn { loader.refresh(silent = true) }
    val info = load.data
    val canPrint = info?.can?.print == true
    val canDesign = info?.can?.templates == true

    val picked = remember(ids) { ids?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.filter { it > 0 }?.distinct().orEmpty() }
    val filtered = remember(filter) { filter?.let { CardFilters.decode(it) } }
    var mode by rememberSaveable { mutableStateOf(if (category != null) "category" else "batch") }
    var batchId by rememberSaveable { mutableStateOf(batch) }
    var categoryId by rememberSaveable { mutableStateOf(category) }
    var count by rememberSaveable { mutableIntStateOf(40) }
    var unprinted by rememberSaveable { mutableStateOf(true) }
    var from by rememberSaveable { mutableStateOf("") }
    var to by rememberSaveable { mutableStateOf("") }
    var mark by rememberSaveable { mutableStateOf(true) }
    var templateId by rememberSaveable { mutableStateOf<Long?>(null) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var deleting by remember { mutableStateOf<PrintTemplate?>(null) }

    val max = info?.max ?: 5000
    // كما في قوائم الموقع: أول دفعة وأول باقة مختارتان ما لم يُختر غيرهما
    val batchPick = batchId ?: info?.batches?.firstOrNull()?.id
    val categoryPick = categoryId ?: info?.categories?.firstOrNull()?.id
    val source: PrintSource? = when {
        sale != null -> PrintSource.Sale(sale)
        filtered != null -> PrintSource.Filter(filtered)
        picked.isNotEmpty() -> PrintSource.Ids(picked.take(max))
        mode == "batch" -> batchPick?.let { PrintSource.Batch(it, unprinted) }
        mode == "category" -> categoryPick?.let { PrintSource.Category(it, count.coerceIn(1, max), unprinted) }
        else -> {
            val a = from.toLongOrNull()
            val b = to.toLongOrNull()
            if (a != null && b != null && a > 0 && b >= a) PrintSource.Range(a, b) else null
        }
    }
    // القالب: ما اختاره المستخدم، وإلا قالب الباقة المختارة، وإلا الافتراضي
    val template = info?.let { i ->
        i.templates.firstOrNull { it.id == templateId }
            ?: i.templates.firstOrNull { sale == null && filtered == null && picked.isEmpty() && mode == "category" && categoryPick != null && it.categoryId == categoryPick }
            ?: i.templates.firstOrNull { it.isDefault } ?: i.templates.firstOrNull()
    }

    var job by remember { mutableStateOf<PrintCards?>(null) }
    var jobError by remember { mutableStateOf<String?>(null) }
    var fetching by remember { mutableStateOf(false) }
    LaunchedEffect(source, canPrint) {
        job = null
        jobError = null
        page = 0
        if (source == null || !canPrint) return@LaunchedEffect
        delay(350)
        fetching = true
        try {
            job = app.repo.printCards(source)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            jobError = e.friendly()
        } finally {
            fetching = false
        }
    }

    val images by produceState<Map<String, Bitmap>?>(null, info?.images) {
        val i = info ?: return@produceState
        value = runCatching { printImages(app, i) }.getOrDefault(emptyMap())
    }
    val thumbs by produceState<Map<Long, Bitmap>>(emptyMap(), info?.templates, images) {
        val i = info ?: return@produceState
        val imgs = images ?: return@produceState
        value = withContext(Dispatchers.Default) {
            val p = CardPainter(context, imgs, i.logo)
            i.templates.associate { t -> t.id to CardSheet.cardBitmap(p, t, i.sample, THUMB) }
        }
    }
    val pages = template?.let { t -> job?.let { t.pages(it.cards.size) } } ?: 1
    val preview by produceState<Bitmap?>(null, template, job, page, images) {
        val i = info ?: return@produceState
        val t = template ?: return@produceState
        val imgs = images ?: return@produceState
        val cards = job?.cards?.drop(page * t.perPage)?.take(t.perPage) ?: List(t.perPage) { i.sample }
        value = withContext(Dispatchers.Default) { CardSheet.pageBitmap(CardPainter(context, imgs, i.logo), t, cards, PAGE_PREVIEW) }
    }

    fun output(kind: String) {
        val i = info ?: return
        val t = template ?: return
        val j = job ?: return
        val imgs = images ?: return
        if (busy != null) return
        busy = kind
        progress = 0
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.Default) {
                    ByteArrayOutputStream().use { out ->
                        CardSheet.pdf(CardPainter(context, imgs, i.logo), t, j.cards, out) { progress = it }
                        out.toByteArray()
                    }
                }
                val name = "cards-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date()) + ".pdf"
                val shown = when (kind) {
                    "print" -> Pdf.print(context, name, bytes, t.paperWidth, t.paperHeight).also { if (!it) notice.error("تعذّرت الطباعة على هذا الجهاز.") }
                    "open" -> { Share.view(context, name, bytes, "application/pdf"); true }
                    else -> { Share.file(context, name, bytes, "application/pdf"); true }
                }
                if (shown && mark && j.ids.isNotEmpty()) {
                    val r = app.repo.printMark(j.ids)
                    val n = r.raw.long("count") ?: j.ids.size.toLong()
                    notice.show("تم تعليم ${Fmt.int(n)} كرت كمطبوع")
                    app.changed()
                    loader.refresh(silent = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                notice.error(e.friendly())
            } finally {
                busy = null
                progress = 0
            }
        }
    }

    val ready = canPrint && job != null && template != null && images != null
    Screen(
        title ?: "طباعة الكروت",
        subtitle = job?.let { "${Fmt.int(it.cards.size)} كرت · ${Fmt.int(pages)} صفحة" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() }, spacing = 14.dp,
        bottomBar = if (canPrint) ({
            ActionBar {
                val label = if (busy == "print" && progress > 0) "${Fmt.int(progress)}/${Fmt.int(pages)}" else "طباعة"
                Button(label, { output("print") }, Modifier.weight(1f), icon = Lucide.Printer, loading = busy == "print", enabled = ready && busy == null)
                Button("PDF", { output("share") }, Modifier.weight(1f), icon = Lucide.Share2, tone = Tone.Neutral, loading = busy == "share", enabled = ready && busy == null)
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 160.dp) { i ->
            item(key = "templates") {
                TemplatesPanel(
                    i, template, thumbs, canDesign, run.busy != null,
                    onPick = { templateId = it.id },
                    onNew = { nav.navigate(TemplateR()) },
                    onEdit = { nav.navigate(TemplateR(it.id)) },
                    onCopy = { t -> run.run("copy", success = "تم نسخ القالب.", onDone = { r -> r.newId?.let { templateId = it }; loader.refresh(silent = true) }) { app.repo.templateDuplicate(t.id) } },
                    onDelete = { deleting = it },
                )
            }
            if (i.can.print) {
                item(key = "source") {
                    Panel(Lucide.Layers, "الكروت") {
                        when {
                            sale != null -> FixedSource(Lucide.ShoppingCart, "كروت عملية البيع", "#${Fmt.int(sale)}")
                            filtered != null -> FixedSource(Lucide.ListChecks, "كل نتائج البحث", job?.let { "${Fmt.int(it.cards.size)} كرت" } ?: "…")
                            picked.isNotEmpty() -> FixedSource(Lucide.ListChecks, "الكروت المحددة", "${Fmt.int(picked.size)} كرت")
                            else -> SourceForm(
                                i, mode, { mode = it }, batchPick, { batchId = it }, categoryPick, { categoryId = it },
                                count, { count = it }, unprinted, { unprinted = it }, from, { from = it }, to, { to = it },
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        ToggleRow("تعليمها كمطبوعة", mark, { mark = it }, icon = Lucide.CircleCheck)
                    }
                }
                item(key = "preview") {
                    PreviewPanel(template, job, jobError, fetching, preview, page, pages, { page = it }) { output("open") }
                }
            }
        }
    }

    deleting?.let { t ->
        Confirm("حذف القالب", "سيُحذف القالب «${t.name}».", confirm = "حذف", danger = true, onDismiss = { deleting = null }) {
            deleting = null
            run.run(
                "delete",
                onUndo = { loader.refresh(silent = true) },
                onDone = { if (templateId == t.id) templateId = null; loader.refresh(silent = true) },
            ) { app.repo.templateDelete(t.id) }
        }
    }
}

// القوالب ---------------------------------------------------------------

@Composable
private fun TemplatesPanel(
    info: PrintInfo,
    selected: PrintTemplate?,
    thumbs: Map<Long, Bitmap>,
    canDesign: Boolean,
    busy: Boolean,
    onPick: (PrintTemplate) -> Unit,
    onNew: () -> Unit,
    onEdit: (PrintTemplate) -> Unit,
    onCopy: (PrintTemplate) -> Unit,
    onDelete: (PrintTemplate) -> Unit,
) {
    val c = Theme.c
    Panel(Lucide.LayoutTemplate, "القالب", trailing = if (canDesign) ({
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(c.primary.copy(alpha = 0.12f)).pressable(onClick = onNew),
            contentAlignment = Alignment.Center,
        ) { Icon(Lucide.Plus, "قالب جديد", tint = c.primary, modifier = Modifier.size(18.dp)) }
    }) else null) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            info.templates.forEach { t -> key(t.id) { TemplateTile(t, thumbs[t.id], t.id == selected?.id) { onPick(t) } } }
        }
        if (canDesign && selected != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionChip("تعديل", Lucide.Pencil, { onEdit(selected) }, enabled = !busy)
                ActionChip("نسخ", Lucide.CopyPlus, { onCopy(selected) }, tint = c.info, enabled = !busy)
                if (info.templates.size > 1) ActionChip("حذف", Lucide.Trash2, { onDelete(selected) }, tint = c.danger, enabled = !busy)
            }
        }
    }
}

@Composable
private fun TemplateTile(t: PrintTemplate, thumb: Bitmap?, on: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.width(168.dp).clip(shape)
            .background(if (on) c.primary.copy(alpha = 0.10f) else c.surfaceHigh)
            .border(if (on) 2.dp else 1.dp, if (on) c.primary else c.stroke, shape)
            .pressable(onClick = onClick).padding(10.dp),
    ) {
        val ratio = (t.cardWidth / t.cardHeight).toFloat().coerceIn(0.4f, 4f)
        Box(Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(8.dp)).background(Color.White), contentAlignment = Alignment.Center) {
            if (thumb != null) {
                Image(thumb.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(ratio), contentScale = ContentScale.Fit)
            } else {
                CircularProgressIndicator(Modifier.size(18.dp), color = c.primary, strokeWidth = 2.dp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (t.isDefault) {
                Spacer(Modifier.width(6.dp))
                Icon(Lucide.BadgeCheck, "افتراضي", tint = c.primary, modifier = Modifier.size(15.dp))
            }
        }
        Text(templateLine(t), style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        t.categoryName?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.caption, color = c.primary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

// مصدر الكروت ------------------------------------------------------------

@Composable
private fun FixedSource(icon: ImageVector, title: String, value: String) {
    val c = Theme.c
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.primary, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Text(title, style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
        Text(value, style = Theme.t.bodyStrong, color = c.text)
    }
}

@Composable
private fun SourceForm(
    info: PrintInfo,
    mode: String,
    onMode: (String) -> Unit,
    batchId: Long?,
    onBatch: (Long) -> Unit,
    categoryId: Long?,
    onCategory: (Long) -> Unit,
    count: Int,
    onCount: (Int) -> Unit,
    unprinted: Boolean,
    onUnprinted: (Boolean) -> Unit,
    from: String,
    onFrom: (String) -> Unit,
    to: String,
    onTo: (String) -> Unit,
) {
    Segmented(Modes.map { it.second }, Modes.indexOfFirst { it.first == mode }.coerceAtLeast(0), { onMode(Modes[it].first) })
    Spacer(Modifier.height(12.dp))
    when (mode) {
        "batch" -> {
            val b = info.batches.firstOrNull { it.id == batchId }
            Choice(
                "الدفعة", b?.let { "#${it.id} · ${it.name}" }, b?.let { "${Fmt.int(it.cards)} كرت · ${Fmt.int(it.unprinted)} غير مطبوع" },
                info.batches.map { Triple(it.id, "#${it.id} · ${it.name}", "${Fmt.int(it.cards)} كرت · ${Fmt.int(it.unprinted)} غير مطبوع") },
                batchId, onBatch, Lucide.Package,
            )
            Spacer(Modifier.height(10.dp))
            ToggleRow("الكروت غير المطبوعة فقط", unprinted, onUnprinted, icon = Lucide.Printer)
        }
        "category" -> {
            val k = info.categories.firstOrNull { it.id == categoryId }
            Choice(
                "الباقة", k?.name, k?.let { "${Fmt.int(it.unprinted)} غير مطبوع" },
                info.categories.map { Triple(it.id, it.name, "${Fmt.int(it.unprinted)} غير مطبوع") },
                categoryId, onCategory, Lucide.Layers,
            )
            Spacer(Modifier.height(10.dp))
            Stepper(count, onCount, "عدد الكروت", min = 1, max = info.max, step = 10)
            Spacer(Modifier.height(10.dp))
            ToggleRow("الكروت غير المطبوعة فقط", unprinted, onUnprinted, icon = Lucide.Printer)
        }
        else -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(from, { v -> onFrom(v.filter { it.isDigit() }.take(9)) }, "من الرقم التسلسلي", Modifier.weight(1f), keyboard = KeyboardType.Number, ltr = true)
            Field(to, { v -> onTo(v.filter { it.isDigit() }.take(9)) }, "إلى الرقم التسلسلي", Modifier.weight(1f), keyboard = KeyboardType.Number, ltr = true)
        }
    }
}

/** حقل اختيار يفتح قائمة بالخيارات وتفاصيلها */
@Composable
internal fun Choice(
    label: String,
    value: String?,
    detail: String?,
    options: List<Triple<Long, String, String>>,
    selected: Long?,
    onSelect: (Long) -> Unit,
    icon: ImageVector,
) {
    val c = Theme.c
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(16.dp))
            .pressable { open = true }.padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (value != null) c.primary else c.textFaint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = Theme.t.caption, color = c.textDim)
            Text(value ?: "اختر", style = Theme.t.bodyStrong, color = if (value != null) c.text else c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            detail?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 1) }
        }
        Icon(Lucide.ChevronDown, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
    }
    if (open) {
        Sheet(label, onDismiss = { open = false }) {
            if (options.isEmpty()) Text("لا توجد خيارات", style = Theme.t.body, color = c.textDim, modifier = Modifier.padding(vertical = 18.dp))
            options.forEach { (id, title, sub) ->
                CheckRow(title, id == selected, { onSelect(id); open = false }, subtitle = sub)
            }
        }
    }
}

// المعاينة ---------------------------------------------------------------

@Composable
private fun PreviewPanel(
    template: PrintTemplate?,
    job: PrintCards?,
    error: String?,
    fetching: Boolean,
    preview: Bitmap?,
    page: Int,
    pages: Int,
    onPage: (Int) -> Unit,
    onOpen: () -> Unit,
) {
    val c = Theme.c
    Panel(Lucide.Eye, "المعاينة", trailing = {
        when {
            fetching -> CircularProgressIndicator(Modifier.size(18.dp), color = c.primary, strokeWidth = 2.dp)
            job == null -> Tag("مثال", c.textDim)
            else -> Tag("${Fmt.int(job.cards.size)} كرت", c.success, icon = Lucide.CircleCheck)
        }
    }) {
        if (error != null) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.warning.copy(alpha = 0.12f)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.TriangleAlert, null, tint = c.warning, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(error, style = Theme.t.body, color = c.text)
            }
            Spacer(Modifier.height(12.dp))
        }
        template?.let { t ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag(templateLine(t), c.primary)
                Tag("${Fmt.num(t.cardWidth)}×${Fmt.num(t.cardHeight)} ملم", c.info, icon = Lucide.Ruler)
            }
            Spacer(Modifier.height(12.dp))
            val ratio = (t.paperWidth / t.paperHeight).toFloat().coerceIn(0.3f, 3f)
            Box(
                Modifier.fillMaxWidth().aspectRatio(ratio).shadow(6.dp, RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp))
                    .background(Color.White).pressable(enabled = job != null, onClick = onOpen),
                contentAlignment = Alignment.Center,
            ) {
                if (preview != null) {
                    Image(preview.asImageBitmap(), "معاينة الصفحة", Modifier.fillMaxWidth().aspectRatio(ratio), contentScale = ContentScale.Fit)
                } else {
                    CircularProgressIndicator(Modifier.size(24.dp), color = c.primary, strokeWidth = 2.dp)
                }
            }
            if (job != null && pages > 1) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    PageArrow(Lucide.ChevronRight, page > 0) { onPage(page - 1) }
                    Text(
                        "صفحة ${Fmt.int(page + 1)} من ${Fmt.int(pages)}", style = Theme.t.bodyStrong, color = c.text,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    )
                    PageArrow(Lucide.ChevronLeft, page < pages - 1) { onPage(page + 1) }
                }
            }
        }
    }
}

@Composable
private fun PageArrow(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    Box(
        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(14.dp))
            .pressable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (enabled) c.text else c.textFaint, modifier = Modifier.size(18.dp)) }
}
