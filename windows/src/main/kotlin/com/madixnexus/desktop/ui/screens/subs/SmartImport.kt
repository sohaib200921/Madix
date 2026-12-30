package com.madixnexus.desktop.ui.screens.subs

import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.compat.Uri
import com.madixnexus.desktop.compat.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.AppJson
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Picked
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.latin
import com.madixnexus.desktop.core.net.ApiException
import com.madixnexus.desktop.core.net.Upload
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.data.ImportRow
import com.madixnexus.desktop.data.ImportRows
import com.madixnexus.desktop.data.SmartImportInfo
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.DateField
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.FilterChips
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.Overlay
import com.madixnexus.desktop.ui.components.PhotoTile
import com.madixnexus.desktop.ui.components.PhotoView
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberPhoto
import com.madixnexus.desktop.ui.components.rememberPhotoSource
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.serializer

// ---------------------------------------------------------------------
// الاستيراد الذكي للمشتركين: قائمة ملصوقة أو صور الدفتر ← جدول يُراجَع ← الحفظ
// ---------------------------------------------------------------------

private const val MAX_TEXT = 30_000
private const val PHOTO_EDGE = 1800
private const val PHOTO_BYTES = 5 * 1024 * 1024

/** عدد المشتركين بلفظه: مشترك واحد، مشتركان، 3 مشتركين، 11 مشتركاً، 100 مشترك. [of] لما يأتي بعد فعل أو مضاف: حفظ مشتركين */
internal fun subscriberCount(n: Int, of: Boolean = false): String = when {
    n == 1 -> "مشترك واحد"
    n == 2 -> if (of) "مشتركين" else "مشتركان"
    n % 100 in 3..10 -> "${Fmt.int(n)} مشتركين"
    n % 100 in 11..99 -> "${Fmt.int(n)} مشتركاً"
    else -> "${Fmt.int(n)} مشترك"
}

/** الباقة التي يقصدها النص كما يطابقها الخادم: الاسم نفسه، ثم أطول اسم يحوي أحدهما الآخر */
internal fun matchPlan(text: String, plans: List<IdName>): IdName? {
    val t = text.trim()
    if (t.isEmpty()) return null
    return plans.firstOrNull { it.name == t } ?: plans.filter { it.name.contains(t, true) || t.contains(it.name, true) }.maxByOrNull { it.name.length }
}

/** أخطاء الصفوف من رد الحفظ. يرسلها الخادم قائمة حين تتوالى من الصف الأول، وكائناً بأرقام الصفوف في غير ذلك */
internal fun rowErrors(body: JsonObject?): Map<Int, Map<String, String>> {
    fun fields(e: JsonElement): Map<String, String> = (e as? JsonObject)?.mapValues { (_, v) -> (v as? JsonPrimitive)?.contentOrNull.orEmpty() }.orEmpty()
    return when (val e = body?.get("errors")) {
        is JsonArray -> e.withIndex().associate { (i, v) -> i to fields(v) }
        is JsonObject -> e.entries.mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to fields(v) } }.toMap()
        else -> emptyMap()
    }.filterValues { it.isNotEmpty() }
}

/** صف في جدول المراجعة مع ما رفضه الخادم فيه */
data class ImportLine(val id: Int, val row: ImportRow, val errors: Map<String, String> = emptyMap())

/** ما أُدخل وروجع يبقى حتى لو أغلق النظام التطبيق في الخلفية (نسخ القائمة من واتساب مثلاً) */
class SmartImportModel(private val saved: SavedStateHandle) : ViewModel() {
    var text by mutableStateOf(saved.get<String>("text").orEmpty())
        private set
    val images = mutableStateListOf<Upload>()
    var lines by mutableStateOf(restore())
        private set
    var review by mutableStateOf(saved.get<Boolean>("review") == true && lines.isNotEmpty())
        private set
    var byAi by mutableStateOf(false)
        private set
    var plan by mutableStateOf(saved.get<Long>("plan"))
        private set
    var router by mutableStateOf(saved.get<Long>("router"))
        private set
    var reading by mutableStateOf(false)
        private set
    var sorting by mutableStateOf(false)
        private set

    val wrong: Int get() = lines.count { it.errors.isNotEmpty() }

    private fun restore(): List<ImportLine> = saved.get<String>("rows")?.let { raw ->
        runCatching { AppJson.decodeFromString(ListSerializer(ImportRow.serializer()), raw) }.getOrNull()
    }.orEmpty().mapIndexed { i, r -> ImportLine(i, r) }

    private fun keep(next: List<ImportLine>) {
        lines = next
        saved["rows"] = AppJson.encodeToString(ListSerializer(ImportRow.serializer()), next.map { it.row })
    }

    fun text(v: String) {
        text = v.take(MAX_TEXT)
        saved["text"] = text
    }

    fun plan(id: Long?) {
        plan = id
        saved["plan"] = id
        // خطأ «اختر الباقة» يزول باختيار الافتراضية
        if (id != null) lines = lines.map { it.copy(errors = it.errors - "plan") }
    }

    fun router(id: Long?) {
        router = id
        saved["router"] = id
    }

    fun review(on: Boolean) {
        review = on && lines.isNotEmpty()
        saved["review"] = review
    }

    fun put(line: ImportLine) = keep(if (lines.any { it.id == line.id }) lines.map { if (it.id == line.id) line else it } else lines + line)

    fun drop(id: Int) {
        keep(lines.filterNot { it.id == id })
        if (lines.isEmpty()) review(false)
    }

    fun blank() = ImportLine((lines.maxOfOrNull { it.id } ?: -1) + 1, ImportRow())

    fun refused(errors: Map<Int, Map<String, String>>) {
        lines = lines.mapIndexed { i, l -> l.copy(errors = errors[i].orEmpty()) }
    }

    /** تجهيز الصور المختارة (تصغير وتدوير) حتى الحد */
    fun pick(context: Context, uris: List<Uri>, limit: Int, onError: (Throwable) -> Unit, done: () -> Unit) {
        viewModelScope.launch {
            reading = true
            try {
                for (uri in uris) {
                    if (images.size >= limit) break
                    images += Picked.image(context, uri, "images[]", PHOTO_EDGE, PHOTO_BYTES)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                onError(e)
            } finally {
                reading = false
                done()
            }
        }
    }

    /** ترتيب المُدخل في جدول؛ لا يُحفظ شيء على الخادم. قراءة الصور تطول، فلا تنقطع بدوران الشاشة */
    fun sort(plans: List<IdName>, parse: suspend (String, List<Upload>) -> ImportRows, onError: (Throwable) -> Unit) {
        if (sorting) return
        viewModelScope.launch {
            sorting = true
            try {
                val r = parse(text.trim(), images.toList())
                byAi = r.source == "ai"
                keep(r.rows.mapIndexed { i, row -> ImportLine(i, row.copy(plan = matchPlan(row.plan, plans)?.name ?: row.plan)) })
                review(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                onError(e)
            } finally {
                sorting = false
            }
        }
    }
}

@Composable
fun SmartImportScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val run = rememberRunner()
    val vm: SmartImportModel = viewModel(key = "smart-import") { SmartImportModel(createSavedStateHandle()) }
    val (state, loader) = rememberLoader("smart-import") { app.repo.importInfo() }
    val load by state
    val info = load.data
    var leaving by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ImportLine?>(null) }
    var onlyWrong by rememberSaveable { mutableStateOf(false) }
    if (onlyWrong && vm.wrong == 0) SideEffect { onlyWrong = false }

    fun back() {
        when {
            vm.review -> vm.review(false)
            vm.lines.isNotEmpty() -> leaving = true
            else -> nav.popBackStack()
        }
    }
    BackHandler(vm.review || vm.lines.isNotEmpty()) { back() }

    fun save() {
        run.run(
            key = "save",
            onError = { e ->
                val wrong = rowErrors((e as? ApiException)?.body)
                if (wrong.isNotEmpty()) {
                    vm.refused(wrong)
                    onlyWrong = true
                }
                notice.error(e.friendly())
            },
            onDone = { nav.popBackStack() },
        ) { app.repo.importSave(vm.lines.map { it.row }, vm.plan, vm.router) }
    }

    Screen(
        if (vm.review) "المراجعة" else "استيراد ذكي", onBack = { back() },
        subtitle = if (vm.review) subscriberCount(vm.lines.size) else null,
        refreshing = load.refreshing, onRefresh = if (vm.review) null else ({ loader.refresh() }),
        actions = { if (vm.review) RoundIcon(Lucide.Plus, { editing = vm.blank() }, tint = Theme.c.primary, label = "إضافة صف") },
        bottomBar = when {
            info == null -> null
            vm.review -> ({
                ActionBar {
                    Button(
                        "حفظ ${subscriberCount(vm.lines.size, of = true)}", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"),
                        enabled = vm.lines.isNotEmpty() && (vm.router != null || !info.routerRequired),
                    )
                }
            })
            else -> ({
                ActionBar {
                    Button(
                        "ترتيب في جدول", { vm.sort(info.plans, app.repo::importParse) { notice.error(it.friendly()) } }, Modifier.weight(1f), icon = Lucide.Table,
                        loading = vm.sorting, enabled = (vm.text.isNotBlank() || vm.images.isNotEmpty()) && !vm.reading,
                    )
                }
            })
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 170.dp) { d ->
            if (!vm.review) {
                if (vm.lines.isNotEmpty()) item(key = "kept") {
                    Banner(Lucide.ListChecks, "جدول لم يُحفظ بعد: ${subscriberCount(vm.lines.size)}", Theme.c.info) {
                        ActionChip("متابعة", Lucide.ChevronLeft, { vm.review(true) }, tint = Theme.c.info)
                    }
                }
                item(key = "list") { PasteBox(vm, d) }
                item(key = "photos") { PhotoBox(vm, d) }
                item(key = "defaults") { Defaults(vm, d) }
                return@loaded
            }
            if (vm.wrong > 0) item(key = "wrong") {
                FilterChips(
                    listOf("" to "الكل", "wrong" to "للتصحيح"), if (onlyWrong) "wrong" else "", { onlyWrong = it == "wrong" },
                    counts = mapOf("" to vm.lines.size, "wrong" to vm.wrong),
                )
            }
            // الجهاز والباقة الافتراضية يُصحَّحان هنا أيضاً دون الرجوع
            if (vm.lines.any { "plan" in it.errors } || (d.routerRequired && vm.router == null)) item(key = "fix") { Defaults(vm, d) }
            val shown = vm.lines.withIndex().filter { !onlyWrong || it.value.errors.isNotEmpty() }
            items(shown, key = { "line:${it.value.id}" }) { (i, line) ->
                LineCard(i + 1, line, d.plans, onOpen = { editing = line }, onDelete = { vm.drop(line.id) })
            }
        }
    }

    editing?.let { line ->
        LineSheet(line, info?.plans.orEmpty(), onDismiss = { editing = null }) { row ->
            vm.put(ImportLine(line.id, row))
            editing = null
        }
    }
    if (leaving) Confirm("ترك الاستيراد؟", "لم يُحفظ الجدول بعد.", confirm = "خروج", danger = true, onDismiss = { leaving = false }) {
        leaving = false
        nav.popBackStack()
    }
}

/** القائمة الملصوقة من واتساب أو إكسل */
@Composable
private fun PasteBox(vm: SmartImportModel, d: SmartImportInfo) {
    val c = Theme.c
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val lines = remember(vm.text) { vm.text.lineSequence().count { it.isNotBlank() } }
    Panel(Lucide.ListChecks, "القائمة", trailing = {
        if (vm.text.isEmpty()) ActionChip("لصق", Lucide.ClipboardPaste, {
            scope.launch {
                val pasted = clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                if (pasted.isNotBlank()) vm.text(pasted)
            }
        }) else MiniAction(Lucide.X, "مسح القائمة", c.textDim) { vm.text("") }
    }) {
        Field(
            vm.text, vm::text, "قائمة من واتساب أو إكسل", singleLine = false, minLines = 7, imeAction = ImeAction.Default,
            placeholder = "أحمد محمد 0599123456",
        )
        if (lines > 0 || d.ai.ok) {
            Spacer(Modifier.height(10.dp))
            Chips {
                if (d.ai.ok) Tag("ترتيب بالذكاء الاصطناعي", c.primary, icon = Lucide.Sparkles)
                if (lines > 0) Tag("${Fmt.int(lines)} سطر", c.textDim, icon = Lucide.ListChecks)
            }
        }
    }
}

/** صور دفتر المشتركين: تقرأها خدمة الذكاء الاصطناعي إن كانت متاحة للحساب */
@Composable
private fun PhotoBox(vm: SmartImportModel, d: SmartImportInfo) {
    val c = Theme.c
    val context = LocalContext.current
    val notice = LocalNotice.current
    var open by remember { mutableStateOf<Upload?>(null) }
    val source = rememberPhotoSource("import", d.maxImages) { uris, done ->
        if (vm.images.size + uris.size > d.maxImages) notice.error("ثلاث صور على الأكثر.")
        vm.pick(context, uris, d.maxImages, { notice.error(it.friendly()) }, done)
    }
    Panel(Lucide.Images, "صور الدفتر", trailing = {
        if (!d.ai.ok) Tag(d.ai.state, c.textDim, icon = Lucide.Sparkles)
        else if (vm.images.isNotEmpty()) Tag("${vm.images.size} / ${d.maxImages}", c.textDim)
    }) {
        val shape = RoundedCornerShape(18.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            vm.images.forEach { up ->
                key(up) {
                    val image = rememberPhoto(up.bytes, 360)
                    Box(Modifier.weight(1f).height(104.dp).clip(shape).background(c.surfaceHigh).border(1.dp, c.stroke, shape).pressable { open = up }) {
                        if (image != null) Image(image, "صورة الدفتر", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) { Overlay(Lucide.X, "إزالة الصورة") { vm.images.remove(up) } }
                    }
                }
            }
            val room = d.maxImages - vm.images.size
            if (room > 0) {
                PhotoTile(Lucide.Camera, "الكاميرا", Modifier.weight(1f), busy = vm.reading, enabled = d.ai.ok, onClick = source.camera)
                if (room > 1) PhotoTile(Lucide.Images, "المعرض", Modifier.weight(1f), busy = vm.reading, enabled = d.ai.ok, onClick = source.gallery)
            }
        }
    }
    open?.let { PhotoView(it.bytes, it.name) { open = null } }
}

@Composable
private fun Defaults(vm: SmartImportModel, d: SmartImportInfo) {
    Panel(Lucide.SlidersHorizontal, "لكل القائمة") {
        Picker(
            "الباقة لمن لم تُذكر باقته", d.plans, d.plans.firstOrNull { it.id == vm.plan }, IdName::name, { vm.plan(it.id) },
            icon = Lucide.Package, allowNone = "—", onNone = { vm.plan(null) },
        )
        Spacer(Modifier.height(12.dp))
        Picker(
            "جهاز MikroTik", d.routers, d.routers.firstOrNull { it.id == vm.router }, IdName::name, { vm.router(it.id) },
            icon = Lucide.Router, allowNone = if (d.routerRequired) "اختر" else "—", onNone = { vm.router(null) },
        )
    }
}

@Composable
private fun LineCard(number: Int, line: ImportLine, plans: List<IdName>, onOpen: () -> Unit, onDelete: () -> Unit) {
    val c = Theme.c
    val r = line.row
    val bad = line.errors.isNotEmpty()
    Glass(Modifier.fillMaxWidth(), onClick = onOpen, tint = if (bad) c.danger else null, shape = RoundedCornerShape(20.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(c.wash(if (bad) c.danger else c.primary, chip = true)), contentAlignment = Alignment.Center) {
                Text(Fmt.int(number), style = Theme.t.label, color = if (bad) c.danger else c.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(r.name.ifBlank { "بلا اسم" }, style = Theme.t.bodyStrong, color = if (r.name.isBlank()) c.textFaint else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = listOf(r.phone, r.address).filter { it.isNotBlank() }.dots()
                if (sub.isNotBlank()) Text(sub, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            MiniAction(Lucide.Trash2, "حذف الصف", c.danger, onClick = onDelete)
        }
        val known = r.plan.isBlank() || plans.any { it.name == r.plan }
        if (r.plan.isNotBlank() || r.expires.isNotBlank() || r.username.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Chips {
                if (r.plan.isNotBlank()) Tag(if (known) r.plan else "${Fmt.iso(r.plan)} (غير معروفة)", if (known) c.info else c.warning, icon = Lucide.Package)
                if (r.expires.isNotBlank()) Tag(Fmt.date(r.expires), c.textDim, icon = Lucide.CalendarClock)
                if (r.username.isNotBlank()) Tag(Fmt.ltr(r.username), c.violet, icon = Lucide.User)
            }
        }
        if (bad) {
            Spacer(Modifier.height(10.dp))
            line.errors.forEach { (field, message) ->
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.CircleAlert, null, tint = c.danger, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${FieldNames[field] ?: field}: $message", style = Theme.t.caption, color = c.danger)
                }
            }
        }
    }
}

private val FieldNames = mapOf(
    "name" to "الاسم", "phone" to "الهاتف", "username" to "اسم الدخول", "password" to "كلمة المرور", "plan" to "الباقة", "expires" to "ينتهي في",
)

@Composable
private fun LineSheet(line: ImportLine, plans: List<IdName>, onDismiss: () -> Unit, onSave: (ImportRow) -> Unit) {
    val r = line.row
    var name by rememberSaveable { mutableStateOf(r.name) }
    var phone by rememberSaveable { mutableStateOf(r.phone) }
    var username by rememberSaveable { mutableStateOf(r.username) }
    var password by rememberSaveable { mutableStateOf(r.password) }
    var plan by rememberSaveable { mutableStateOf(r.plan) }
    var expires by rememberSaveable { mutableStateOf(r.expires) }
    var address by rememberSaveable { mutableStateOf(r.address) }
    var notes by rememberSaveable { mutableStateOf(r.notes) }
    // الخطأ يبقى تحت حقله حتى يتغير
    fun err(field: String, before: String, now: String) = line.errors[field]?.takeIf { before == now }
    Sheet(r.name.ifBlank { "صف جديد" }, onDismiss) {
        Field(name, { name = it.take(120) }, "الاسم", icon = Lucide.User, error = err("name", r.name, name))
        Spacer(Modifier.height(12.dp))
        Field(phone, { phone = it.latin().take(20) }, "الهاتف", icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = err("phone", r.phone, phone))
        Spacer(Modifier.height(12.dp))
        val options = if (plan.isNotBlank() && plans.none { it.name == plan }) listOf(IdName(0, plan)) + plans else plans
        Picker(
            "الباقة", options, options.firstOrNull { it.name == plan }, { if (it.id == 0L) "${Fmt.iso(it.name)} (غير معروفة)" else it.name }, { plan = it.name },
            icon = Lucide.Package, allowNone = "الافتراضية", onNone = { plan = "" }, error = err("plan", r.plan, plan),
        )
        Spacer(Modifier.height(12.dp))
        DateField(expires, { expires = it }, "ينتهي في", clearable = true, error = err("expires", r.expires, expires))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(
                username, { username = it.latin().filterNot(Char::isWhitespace).take(64) }, "اسم الدخول", Modifier.weight(1f), keyboard = KeyboardType.Ascii,
                ltr = username.isNotEmpty(), placeholder = "تلقائي", error = err("username", r.username, username),
            )
            Field(
                password, { password = it.latin().filterNot(Char::isWhitespace).take(64) }, "كلمة المرور", Modifier.weight(1f), keyboard = KeyboardType.Ascii,
                ltr = password.isNotEmpty(), placeholder = "تلقائي", error = err("password", r.password, password),
            )
        }
        Spacer(Modifier.height(12.dp))
        Field(address, { address = it.take(255) }, "العنوان", icon = Lucide.House)
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(500) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 2)
        Spacer(Modifier.height(18.dp))
        Button(
            "تم", { onSave(ImportRow(name.trim(), phone.trim(), username, password, plan, expires, address.trim(), notes.trim())) },
            Modifier.fillMaxWidth(), icon = Lucide.Check, enabled = name.isNotBlank(),
        )
    }
}
