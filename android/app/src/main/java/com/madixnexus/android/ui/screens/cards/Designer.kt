package com.madixnexus.android.ui.screens.cards

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.withScale
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.CardPainter
import com.madixnexus.android.core.CardSheet
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Picked
import com.madixnexus.android.core.str
import com.madixnexus.android.data.CardDesign
import com.madixnexus.android.data.CardElement
import com.madixnexus.android.data.CardStyle
import com.madixnexus.android.data.PrintInfo
import com.madixnexus.android.data.PrintPaper
import com.madixnexus.android.data.PrintTemplate
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.network.matches
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.serializer
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ---------------------------------------------------------------------
// مصمّم قوالب الطباعة: الكرت يُرسم على الشاشة بالرسم نفسه الذي يخرج في PDF، وعناصره تُسحب بالإصبع
// وتُعدّل خصائصها، مع إعدادات الورق والشبكة وصورة الخلفية، والتراجع والإعادة
// ---------------------------------------------------------------------

/** تصميم القالب الجديد كما في الموقع */
internal val DefaultDesign = CardDesign(
    CardStyle(bg = "#ffffff", image = null, border = true, borderColor = "#94a3b8", radius = 2.0, cutMarks = false),
    listOf(
        CardElement(id = "e1", type = "rect", x = 0.0, y = 0.0, w = 100.0, h = 26.0, bg = "#2453d6", radius = 0.0),
        CardElement(id = "e2", type = "text", text = "{network}", x = 40.0, y = 3.0, w = 56.0, size = 7.0, weight = 700, color = "#ffffff", align = "right"),
        CardElement(id = "e3", type = "text", text = "{price}", x = 4.0, y = 3.0, w = 34.0, size = 7.0, weight = 700, color = "#ffffff", align = "left"),
        CardElement(id = "e4", type = "text", text = "{username}", x = 4.0, y = 36.0, w = 92.0, size = 13.0, weight = 700, color = "#0f172a", font = "mono", ls = 1.0),
        CardElement(id = "e5", type = "text", text = "{category} · {validity}", x = 4.0, y = 72.0, w = 92.0, size = 6.0, weight = 500, color = "#475569"),
    ),
)

internal val NewTemplate = PrintTemplate(id = 0, name = "قالب جديد", design = DefaultDesign)

private class Preset(val label: String, val icon: ImageVector, val el: CardElement)

/** عناصر جاهزة للإضافة (كقائمة المصمّم في الموقع)؛ الموضع الرأسي السالب يعني «أول مكان فارغ» */
private val Presets = listOf(
    Preset("رقم الكرت", Lucide.Hash, CardElement(type = "text", text = "{username}", size = 12.0, weight = 700, font = "mono", ls = 1.0, w = 90.0, x = 5.0, y = -1.0)),
    Preset("كلمة المرور", Lucide.KeyRound, CardElement(type = "text", text = "{password}", size = 10.0, weight = 600, font = "mono", w = 90.0, x = 5.0, y = -1.0)),
    Preset("الرقم وكلمة المرور", Lucide.Link, CardElement(type = "text", text = "{username} / {password}", size = 10.0, weight = 700, font = "mono", w = 90.0, x = 5.0, y = -1.0)),
    Preset("الرقم المختصر", Lucide.Link2, CardElement(type = "text", text = "{short}", size = 15.0, weight = 700, font = "mono", ls = 2.0, w = 60.0, x = 20.0, y = -1.0)),
    Preset("كلمة المرور المختصرة", Lucide.Lock, CardElement(type = "text", text = "{short_password}", size = 12.0, weight = 700, font = "mono", ls = 2.0, w = 50.0, x = 25.0, y = -1.0)),
    Preset("السعر", Lucide.Banknote, CardElement(type = "text", text = "{price}", size = 8.0, weight = 700, w = 40.0, x = 55.0, y = -1.0)),
    Preset("الباقة", Lucide.Tag, CardElement(type = "text", text = "{category}", size = 7.0, weight = 600, w = 60.0, x = 20.0, y = -1.0)),
    Preset("الصلاحية", Lucide.CalendarClock, CardElement(type = "text", text = "{validity}", size = 7.0, weight = 500, w = 60.0, x = 20.0, y = -1.0)),
    Preset("الرقم التسلسلي", Lucide.Binary, CardElement(type = "text", text = "#{serial}", size = 6.0, weight = 400, font = "mono", color = "#64748b", w = 30.0, x = 66.0, y = -1.0)),
    Preset("اسم الشبكة", Lucide.Wifi, CardElement(type = "text", text = "{network}", size = 8.0, weight = 700, w = 60.0, x = 20.0, y = -1.0)),
    Preset("نص حر", Lucide.Type, CardElement(type = "text", text = "نص", size = 8.0, weight = 500, w = 50.0, x = 25.0, y = -1.0)),
    Preset("رمز QR", Lucide.QrCode, CardElement(type = "qr", data = "{username}", color = "#000000", w = 22.0, x = 74.0, y = 30.0)),
    Preset("الشعار", Lucide.Image, CardElement(type = "logo", w = 20.0, x = 4.0, y = 4.0)),
    Preset("صورة", Lucide.ImagePlus, CardElement(type = "image", src = null, w = 30.0, x = 35.0, y = 30.0)),
    Preset("مستطيل", Lucide.Square, CardElement(type = "rect", w = 100.0, h = 20.0, x = 0.0, y = 80.0, bg = "#e2e8f0", radius = 0.0)),
)

private val Weights = listOf(400 to "عادي", 500 to "متوسط", 600 to "شبه عريض", 700 to "عريض")
private val Aligns = listOf("right" to "يمين", "center" to "وسط", "left" to "يسار")
private val Fonts = listOf("sans" to "عادي", "mono" to "أرقام متساوية العرض")
private val InkSwatches = listOf("#0f172a", "#ffffff", "#000000", "#475569", "#94a3b8", "#e2e8f0", "#2453d6", "#0ea5e9", "#16a34a", "#f59e0b", "#dc2626", "#7c3aed")

private val TemplateSaver = Saver<PrintTemplate, String>(
    save = { AppJson.encodeToString(PrintTemplate.serializer(), it) },
    restore = { runCatching { AppJson.decodeFromString(PrintTemplate.serializer(), it) }.getOrNull() },
)

/** أرقام عربية مكتوبة من لوحة المفاتيح تُقرأ كأرقام */
private fun latin(s: String): String = buildString {
    s.forEach { ch ->
        append(
            when (ch) {
                in '٠'..'٩' -> '0' + (ch - '٠')
                in '۰'..'۹' -> '0' + (ch - '۰')
                '٫', ',' -> '.'
                else -> ch
            },
        )
    }
}

private fun plain(v: Double): String = BigDecimal(v).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

private fun round1(v: Double) = (v * 10).roundToInt() / 10.0

/** حدود العنصر بالنسبة المئوية من الكرت كما يُرسم (للتحديد والسحب وخطوط المحاذاة) */
private fun boundsOf(el: CardElement, t: PrintTemplate, painter: CardPainter, sample: Map<String, String>): Rect {
    val cw = t.cardWidth
    val ch = t.cardHeight
    val h = when (el.type) {
        "text" -> painter.textHeight(el, sample, (el.w / 100 * cw).toFloat() * CardSheet.UNIT) / CardSheet.UNIT / ch * 100
        "qr" -> el.w * cw / ch
        "image", "logo" -> el.w * cw / ch * painter.aspect(el)
        else -> el.h
    }
    return Rect(el.x.toFloat(), el.y.toFloat(), (el.x + el.w).toFloat(), (el.y + h).toFloat())
}

/** مسافة الجذب إلى خطوط المحاذاة (نسبة مئوية من الكرت) كما في الموقع */
private const val SNAP = 1.2

/** أقرب خط محاذاة لإحدى الحواف ضمن مسافة الجذب: الإزاحة إليه والخط نفسه */
private fun snapAxis(edges: List<Double>, lines: List<Double>): Pair<Double, Double>? {
    var best: Pair<Double, Double>? = null
    for (e in edges) {
        for (l in lines) {
            val d = l - e
            if (abs(d) <= SNAP && (best == null || abs(d) < abs(best.first))) best = d to l
        }
    }
    return best
}

/** تقريب لأقرب نصف بالمئة عند السحب دون خط قريب */
private fun half(v: Double) = (v * 2).roundToInt() / 2.0

@Composable
fun TemplateScreen(id: Long? = null) {
    val app = LocalApp.current
    val (state, loader) = rememberLoader("print-design") { app.repo.print() }
    val load by state
    val info = load.data
    val title = if (id == null) "قالب جديد" else "تصميم القالب"
    if (info == null) {
        Screen(title, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
            loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 180.dp) {}
        }
        return
    }
    val original = if (id == null) NewTemplate else info.templates.firstOrNull { it.id == id }
    if (original == null || !info.can.templates) {
        Screen(title) { item(key = "missing") { EmptyState(Lucide.LayoutTemplate, "القالب غير موجود") } }
        return
    }
    Designer(info, original, title)
}

@Composable
private fun Designer(info: PrintInfo, original: PrintTemplate, title: String) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val context = LocalContext.current
    val c = Theme.c
    val run = rememberRunner()
    var t by rememberSaveable(stateSaver = TemplateSaver) { mutableStateOf(original) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val undo = remember { mutableStateListOf<CardDesign>() }
    val redo = remember { mutableStateListOf<CardDesign>() }
    var images by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var leaving by remember { mutableStateOf(false) }
    var pickFor by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(info.images) { images = images + runCatching { printImages(app, info) }.getOrDefault(emptyMap()) }
    val painter = remember(images) { CardPainter(context, images, info.logo, editable = true) }
    var grid by rememberSaveable { mutableStateOf(false) }
    var snap by rememberSaveable { mutableStateOf(true) }
    val dirty = t != original

    fun leave() {
        if (dirty) leaving = true else nav.popBackStack()
    }
    BackHandler(dirty) { leaving = true }

    fun design(d: CardDesign, record: Boolean = true) {
        if (record) {
            undo.add(t.design)
            if (undo.size > 60) undo.removeAt(0)
            redo.clear()
        }
        t = t.copy(design = d)
    }
    fun update(el: CardElement, record: Boolean = true) = design(t.design.copy(elements = t.design.elements.map { if (it.id == el.id) el else it }), record)
    fun cardStyle(s: CardStyle) = design(t.design.copy(card = s))

    fun nextId(): String = "e" + ((t.design.elements.mapNotNull { Regex("^e(\\d+)$").find(it.id)?.groupValues?.get(1)?.toIntOrNull() }.maxOrNull() ?: 0) + 1)

    fun add(p: Preset) {
        var el = p.el.copy(id = nextId())
        if (el.type == "text" && p.el.color == CardElement().color) el = el.copy(color = "#0f172a")
        if (el.y < 0) {
            var y = 40.0
            var tries = 0
            while (tries++ < 12 && t.design.elements.any { o -> o.type != "rect" && abs(o.y - y) < 8 }) y = (y + 12) % 84
            el = el.copy(y = y)
        }
        val list = if (el.type == "rect") listOf(el) + t.design.elements else t.design.elements + el
        design(t.design.copy(elements = list))
        selected = el.id
    }

    fun remove(id: String) {
        design(t.design.copy(elements = t.design.elements.filterNot { it.id == id }))
        if (selected == id) selected = null
    }

    fun duplicate(id: String) {
        val i = t.design.elements.indexOfFirst { it.id == id }
        if (i < 0) return
        val copy = t.design.elements[i].let { it.copy(id = nextId(), x = round1(it.x + 3), y = round1(it.y + 6)) }
        design(t.design.copy(elements = t.design.elements.toMutableList().apply { add(i + 1, copy) }))
        selected = copy.id
    }

    /** للأمام (فوق غيره) أو للخلف */
    fun shift(id: String, forward: Boolean) {
        val list = t.design.elements.toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = if (forward) i + 1 else i - 1
        if (i < 0 || j !in list.indices) return
        list[i] = list[j].also { list[j] = list[i] }
        design(t.design.copy(elements = list))
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val target = pickFor
        pickFor = null
        if (uri == null || target == null) return@rememberLauncherForActivityResult
        run.fetch(key = "upload", block = {
            val file = Picked.image(context, uri, "image", edge = 2000, max = 3_000_000, alpha = true)
            val path = app.repo.templateImage(file).raw.str("path") ?: error("تعذّر رفع الصورة.")
            path to withContext(Dispatchers.Default) { CardSheet.decode(file.bytes) }
        }) { (path, bmp) ->
            bmp?.let { images = images + (path to it) }
            if (target == "card") cardStyle(t.design.card.copy(image = path))
            else t.design.elements.firstOrNull { it.id == target }?.let { update(it.copy(src = path)) }
        }
    }
    fun pick(target: String) {
        pickFor = target
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun save() {
        run.run("save", onDone = { app.changed(); nav.popBackStack() }) { app.repo.templateSave(t) }
    }

    val sel = t.design.elements.firstOrNull { it.id == selected }
    Screen(
        title, subtitle = t.name.takeIf { it.isNotBlank() }, onBack = { leave() }, spacing = 14.dp,
        actions = {
            RoundIcon(Lucide.Undo2, {
                undo.removeLastOrNull()?.let { d -> redo.add(t.design); t = t.copy(design = d) }
            }, tint = if (undo.isEmpty()) c.textFaint else c.text)
            RoundIcon(Lucide.Redo2, {
                redo.removeLastOrNull()?.let { d -> undo.add(t.design); t = t.copy(design = d) }
            }, tint = if (redo.isEmpty()) c.textFaint else c.text)
        },
        bottomBar = {
            ActionBar {
                Button("حفظ القالب", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"), enabled = run.busy == null)
            }
        },
    ) {
        item(key = "stage") {
            Stage(t, painter, info.sample, selected, snap, grid, { selected = it }, { undo.add(t.design); redo.clear() }) { update(it, record = false) }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                StageToggle("خطوط الشبكة", Lucide.Grid3x3, grid) { grid = !grid }
                StageToggle("المحاذاة التلقائية", Lucide.Ruler, snap) { snap = !snap }
            }
        }
        item(key = "palette") {
            Panel(Lucide.Plus, "إضافة عنصر") {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Presets.forEach { p -> ActionChip(p.label, p.icon, { add(p) }) }
                }
            }
        }
        if (sel != null) {
            item(key = "props") {
                ElementPanel(sel, t, info, run.isBusy("upload"), { update(it) }, { pick(sel.id) }, { duplicate(sel.id) }, { remove(sel.id) })
            }
        }
        item(key = "layers") {
            LayersPanel(t.design, info, selected, { selected = it }, { id, fwd -> shift(id, fwd) })
        }
        item(key = "card") {
            CardPanel(t.design.card, images, run.isBusy("upload"), { cardStyle(it) }, { pick("card") })
        }
        item(key = "paper") {
            PaperPanel(t, info) { t = it }
        }
        item(key = "page") {
            PagePreview(t, info, images)
        }
    }

    if (leaving) {
        Confirm("تجاهل التعديلات", "لم يُحفظ القالب بعد.", confirm = "خروج", danger = true, onDismiss = { leaving = false }) {
            leaving = false
            nav.popBackStack()
        }
    }
}

// مساحة الرسم ------------------------------------------------------------

@Composable
private fun Stage(
    t: PrintTemplate,
    painter: CardPainter,
    sample: Map<String, String>,
    selected: String?,
    snap: Boolean,
    grid: Boolean,
    onSelect: (String?) -> Unit,
    onMoveStart: () -> Unit,
    onMove: (CardElement) -> Unit,
) {
    val c = Theme.c
    val ratio = (t.cardWidth / t.cardHeight).toFloat().coerceIn(0.3f, 4f)
    val latest by rememberUpdatedState(t)
    val chosen by rememberUpdatedState(selected)
    val brush by rememberUpdatedState(painter)
    val data by rememberUpdatedState(sample)
    val snapping by rememberUpdatedState(snap)
    val select by rememberUpdatedState(onSelect)
    val start by rememberUpdatedState(onMoveStart)
    val move by rememberUpdatedState(onMove)
    // خطا المحاذاة الظاهران أثناء السحب (رأسي وأفقي) بالنسبة المئوية
    var guides by remember { mutableStateOf<Pair<Double?, Double?>>(null to null) }
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(24.dp))
            .padding(vertical = 26.dp, horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        val w = min(maxWidth.value, 300f * ratio).dp
        Canvas(
            Modifier.width(w).aspectRatio(ratio).shadow(10.dp, RoundedCornerShape(3.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tt = latest
                        val p = brush
                        val sw = size.width.toFloat()
                        val sh = size.height.toFloat()
                        val boxes = tt.design.elements.associate { it.id to boundsOf(it, tt, p, data) }
                        val current = tt.design.elements.firstOrNull { it.id == chosen }
                        // مقبض العرض (منتصف اليمين) ومقبض الارتفاع للمستطيل (منتصف الأسفل) للعنصر المحدد
                        val reach = 22.dp.toPx()
                        val mode = current?.let { el ->
                            val r = boxes.getValue(el.id)
                            val east = Offset(r.right / 100f * sw, (r.top + r.bottom) / 200f * sh)
                            val south = Offset((r.left + r.right) / 200f * sw, r.bottom / 100f * sh)
                            when {
                                (down.position - east).getDistance() <= reach -> "e"
                                el.type == "rect" && (down.position - south).getDistance() <= reach -> "s"
                                else -> null
                            }
                        }
                        val px = down.position.x / sw * 100f
                        val py = down.position.y / sh * 100f
                        val tolX = 8.dp.toPx() / sw * 100f
                        val tolY = 8.dp.toPx() / sh * 100f
                        fun hits(el: CardElement): Boolean {
                            val r = boxes.getValue(el.id)
                            return px >= r.left - tolX && px <= r.right + tolX && py >= r.top - tolY && py <= r.bottom + tolY
                        }
                        val hit = if (mode != null) current else current?.takeIf { hits(it) } ?: tt.design.elements.lastOrNull { hits(it) }
                        if (hit == null) {
                            if (waitForUpOrCancellation() != null) select(null)
                            return@awaitEachGesture
                        }
                        select(hit.id)
                        val box = boxes.getValue(hit.id)
                        val hp = (box.bottom - box.top).toDouble()
                        // خطوط المحاذاة: حواف الكرت ومنتصفه، وحواف العناصر الأخرى ومنتصفاتها
                        val vLines = mutableListOf(0.0, 50.0, 100.0)
                        val hLines = mutableListOf(0.0, 50.0, 100.0)
                        tt.design.elements.forEach { o ->
                            if (o.id != hit.id) {
                                val r = boxes.getValue(o.id)
                                val oh = if (o.type == "rect") o.h else (r.bottom - r.top).toDouble()
                                vLines += listOf(o.x, o.x + o.w / 2, o.x + o.w)
                                hLines += listOf(o.y, o.y + oh / 2, o.y + oh)
                            }
                        }
                        fun place(delta: Offset): CardElement {
                            val dx = delta.x / sw * 100.0
                            val dy = delta.y / sh * 100.0
                            var gv: Double? = null
                            var gh: Double? = null
                            val el = when (mode) {
                                "e" -> {
                                    var nw = hit.w + dx
                                    if (snapping) {
                                        val s = snapAxis(listOf(hit.x + nw), vLines)
                                        if (s != null) { nw += s.first; gv = s.second } else nw = half(nw)
                                    }
                                    hit.copy(w = round1(nw).coerceIn(2.0, max(2.0, round1(100 - hit.x))))
                                }
                                "s" -> {
                                    var nh = hit.h + dy
                                    if (snapping) {
                                        val s = snapAxis(listOf(hit.y + nh), hLines)
                                        if (s != null) { nh += s.first; gh = s.second } else nh = half(nh)
                                    }
                                    hit.copy(h = round1(nh).coerceIn(0.5, max(0.5, round1(100 - hit.y))))
                                }
                                else -> {
                                    var nx = hit.x + dx
                                    var ny = hit.y + dy
                                    if (snapping) {
                                        val sx = snapAxis(listOf(nx, nx + hit.w / 2, nx + hit.w), vLines)
                                        if (sx != null) { nx += sx.first; gv = sx.second } else nx = half(nx)
                                        val sy = snapAxis(listOf(ny, ny + hp / 2, ny + hp), hLines)
                                        if (sy != null) { ny += sy.first; gh = sy.second } else ny = half(ny)
                                    }
                                    hit.copy(
                                        x = round1(nx).coerceIn(0.0, max(0.0, round1(100 - hit.w))),
                                        y = round1(ny).coerceIn(0.0, max(0.0, round1(100 - hp))),
                                    )
                                }
                            }
                            guides = gv to gh
                            return el
                        }
                        val slop = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                            change.consume()
                            start()
                            move(place(change.position - down.position))
                        }
                        if (slop != null) {
                            drag(slop.id) { change ->
                                change.consume()
                                move(place(change.position - down.position))
                            }
                        }
                        guides = null to null
                    }
                },
        ) {
            val u = CardSheet.UNIT
            val cw = t.cardWidth.toFloat() * u
            val ch = t.cardHeight.toFloat() * u
            val s = size.width / cw
            drawIntoCanvas { canvas ->
                val n = canvas.nativeCanvas
                n.withScale(s, s) { painter.card(n, t.design, sample, cw, ch) }
            }
            val hair = 1.dp.toPx()
            if (grid) {
                val line = Color(0x2E2453D6)
                for (k in 1..9) {
                    drawLine(line, Offset(size.width * k / 10f, 0f), Offset(size.width * k / 10f, size.height), hair)
                    drawLine(line, Offset(0f, size.height * k / 10f), Offset(size.width, size.height * k / 10f), hair)
                }
            }
            t.design.elements.firstOrNull { it.id == selected }?.let { el ->
                val r = boundsOf(el, t, painter, sample)
                val topLeft = Offset(r.left / 100f * size.width, r.top / 100f * size.height)
                val box = Size(r.width / 100f * size.width, r.height / 100f * size.height)
                drawRect(c.primary, topLeft, box, style = Stroke(1.5.dp.toPx()))
                val knob = 10.dp.toPx()
                val handles = buildList {
                    add(Offset(topLeft.x + box.width, topLeft.y + box.height / 2))
                    if (el.type == "rect") add(Offset(topLeft.x + box.width / 2, topLeft.y + box.height))
                }
                handles.forEach { h ->
                    val at = Offset(h.x - knob / 2, h.y - knob / 2)
                    drawRoundRect(Color.White, at, Size(knob, knob), CornerRadius(2.dp.toPx()))
                    drawRoundRect(c.primary, at, Size(knob, knob), CornerRadius(2.dp.toPx()), style = Stroke(1.5.dp.toPx()))
                }
            }
            val guide = Color(0xBFE11D48)
            guides.first?.let { gx -> drawLine(guide, Offset((gx / 100 * size.width).toFloat(), 0f), Offset((gx / 100 * size.width).toFloat(), size.height), hair) }
            guides.second?.let { gy -> drawLine(guide, Offset(0f, (gy / 100 * size.height).toFloat()), Offset(size.width, (gy / 100 * size.height).toFloat()), hair) }
        }
    }
}

/** مفتاح صغير تحت مساحة الرسم (خطوط الشبكة والمحاذاة التلقائية) */
@Composable
private fun StageToggle(text: String, icon: ImageVector, on: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    val tint = if (on) c.primary else c.textDim
    Row(
        Modifier.clip(ChipShape).background(if (on) c.primary.copy(alpha = 0.12f) else c.surfaceHigh)
            .border(1.dp, if (on) c.primary.copy(alpha = 0.3f) else c.stroke, ChipShape)
            .semantics { role = Role.Switch; toggleableState = ToggleableState(on) }
            .pressable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = Theme.t.label, color = tint, maxLines = 1)
    }
}

// خصائص العنصر -----------------------------------------------------------

@Composable
private fun ElementPanel(
    el: CardElement,
    t: PrintTemplate,
    info: PrintInfo,
    uploading: Boolean,
    onChange: (CardElement) -> Unit,
    onPick: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = Theme.c
    val (icon, name) = kindOf(el)
    Panel(icon, name, trailing = {
        RoundIcon(Lucide.CopyPlus, onDuplicate, tint = c.info, size = 36.dp)
        Spacer(Modifier.width(6.dp))
        RoundIcon(Lucide.Trash2, onDelete, tint = c.danger, size = 36.dp)
    }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("الموضع الأفقي %", el.x, { onChange(el.copy(x = it)) }, Modifier.weight(1f), -50.0, 150.0)
            NumField("الموضع الرأسي %", el.y, { onChange(el.copy(y = it)) }, Modifier.weight(1f), -50.0, 150.0)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            NumField("العرض %", el.w, { onChange(el.copy(w = it)) }, Modifier.weight(1f), 1.0, 200.0)
            if (el.type == "rect") NumField("الارتفاع %", el.h, { onChange(el.copy(h = it)) }, Modifier.weight(1f), 0.5, 200.0)
            else Button("توسيط", { onChange(el.copy(x = round1((100 - el.w) / 2))) }, Modifier.weight(1f), icon = Lucide.AlignCenter, tone = Tone.Neutral)
        }
        Spacer(Modifier.height(12.dp))
        when (el.type) {
            "text" -> TextProps(el, info, onChange)
            "qr" -> {
                Field(el.data, { onChange(el.copy(data = it.take(300))) }, "محتوى الرمز", ltr = true)
                Spacer(Modifier.height(8.dp))
                Variables(info) { k -> onChange(el.copy(data = el.data + "{$k}")) }
                Spacer(Modifier.height(12.dp))
                ColorPick("اللون", el.color, { onChange(el.copy(color = it)) })
            }
            "image" -> Button(if (el.src == null) "اختيار صورة" else "تغيير الصورة", onPick, Modifier.fillMaxWidth(), icon = Lucide.ImagePlus, tone = Tone.Neutral, loading = uploading)
            "logo" -> if (info.logo == null) Text("لا يوجد شعار للشبكة", style = Theme.t.caption, color = c.textDim)
            "rect" -> {
                ColorPick("اللون", el.bg.ifBlank { "#e2e8f0" }, { onChange(el.copy(bg = it)) })
                Spacer(Modifier.height(10.dp))
                NumField("الاستدارة (مم)", el.radius, { onChange(el.copy(radius = it)) }, Modifier.fillMaxWidth(), 0.0, 50.0)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("مقاس الكرت ${Fmt.num(t.cardWidth)} × ${Fmt.num(t.cardHeight)} مم", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun TextProps(el: CardElement, info: PrintInfo, onChange: (CardElement) -> Unit) {
    Field(el.text, { onChange(el.copy(text = it.take(300))) }, "النص")
    Spacer(Modifier.height(8.dp))
    Variables(info) { k -> onChange(el.copy(text = el.text + "{$k}")) }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumField("حجم الخط (pt)", el.size, { onChange(el.copy(size = it)) }, Modifier.weight(1f), 3.0, 72.0)
        NumField("تباعد الأحرف", el.ls, { onChange(el.copy(ls = it)) }, Modifier.weight(1f), -2.0, 10.0)
    }
    Spacer(Modifier.height(10.dp))
    ChoiceRow("السماكة", Weights.map { it.first }, el.weight, { w -> Weights.first { it.first == w }.second }, { onChange(el.copy(weight = it)) })
    Spacer(Modifier.height(10.dp))
    ChoiceRow("المحاذاة", Aligns.map { it.first }, el.align, { a -> Aligns.first { it.first == a }.second }, { onChange(el.copy(align = it)) })
    Spacer(Modifier.height(10.dp))
    ChoiceRow("نوع الخط", Fonts.map { it.first }, el.font, { f -> Fonts.first { it.first == f }.second }, { onChange(el.copy(font = it)) })
    Spacer(Modifier.height(10.dp))
    ColorPick("اللون", el.color, { onChange(el.copy(color = it)) })
    Spacer(Modifier.height(10.dp))
    ToggleRow("خلفية للنص", el.bg.isNotBlank(), { on -> onChange(el.copy(bg = if (on) "#e2e8f0" else "")) }, icon = Lucide.Square)
    if (el.bg.isNotBlank()) {
        Spacer(Modifier.height(10.dp))
        ColorPick("لون الخلفية", el.bg, { onChange(el.copy(bg = it)) })
        Spacer(Modifier.height(10.dp))
        NumField("استدارة الخلفية (مم)", el.radius, { onChange(el.copy(radius = it)) }, Modifier.fillMaxWidth(), 0.0, 20.0)
    }
    Spacer(Modifier.height(10.dp))
    ToggleRow("تصغير النص تلقائياً ليلائم العرض", el.fit, { onChange(el.copy(fit = it)) }, icon = Lucide.ZoomOut)
}

/** إدراج متغير من بيانات الكرت في النص */
@Composable
private fun Variables(info: PrintInfo, onInsert: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        info.fields.forEach { f -> ActionChip(f.label, Lucide.Plus, { onInsert(f.key) }, tint = Theme.c.info) }
    }
}

private fun kindOf(el: CardElement): Pair<ImageVector, String> = when (el.type) {
    "text" -> Lucide.Type to "نص"
    "qr" -> Lucide.QrCode to "رمز QR"
    "image" -> Lucide.ImagePlus to "صورة"
    "logo" -> Lucide.Image to "الشعار"
    else -> Lucide.Square to "مستطيل"
}

/** اسم العنصر في قائمة الطبقات: النص بأسماء متغيراته */
private fun layerName(el: CardElement, info: PrintInfo): String {
    val labels = info.fields.associate { it.key to it.label }
    val readable = { s: String -> Regex("\\{(\\w+)\\}").replace(s) { m -> labels[m.groupValues[1]] ?: m.value } }
    return when (el.type) {
        "text" -> readable(el.text).ifBlank { "نص" }
        "qr" -> "رمز QR · " + readable(el.data)
        else -> kindOf(el).second
    }
}

// الطبقات ------------------------------------------------------------------

@Composable
private fun LayersPanel(d: CardDesign, info: PrintInfo, selected: String?, onSelect: (String) -> Unit, onShift: (String, Boolean) -> Unit) {
    val c = Theme.c
    Panel(Lucide.Layers, "العناصر") {
        if (d.elements.isEmpty()) Text("لا توجد عناصر", style = Theme.t.body, color = c.textDim)
        // الأعلى أولاً كما يظهر فوق غيره
        d.elements.asReversed().forEachIndexed { i, el ->
            key(el.id) {
                val on = el.id == selected
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (on) c.primary.copy(alpha = 0.10f) else Color.Transparent)
                        .pressable(haptic = false) { onSelect(el.id) }.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(kindOf(el).first, null, tint = if (on) c.primary else c.textDim, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(layerName(el, info), style = Theme.t.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    LayerButton(Lucide.ArrowUp, i > 0) { onShift(el.id, true) }
                    LayerButton(Lucide.ArrowDown, i < d.elements.size - 1) { onShift(el.id, false) }
                }
            }
        }
    }
}

@Composable
private fun LayerButton(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(34.dp).clip(CircleShape).pressable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = if (enabled) Theme.c.textDim else Theme.c.textFaint.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
    }
}

// الكرت والورق -------------------------------------------------------------

@Composable
private fun CardPanel(s: CardStyle, images: Map<String, Bitmap>, uploading: Boolean, onChange: (CardStyle) -> Unit, onPick: () -> Unit) {
    val c = Theme.c
    Panel(Lucide.CreditCard, "الكرت") {
        ColorPick("لون الخلفية", s.bg, { onChange(s.copy(bg = it)) })
        Spacer(Modifier.height(12.dp))
        Text("صورة الخلفية", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            s.image?.let { images[it] }?.let { bmp ->
                Image(bmp.asImageBitmap(), null, Modifier.size(64.dp, 40.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
            }
            Button(if (s.image == null) "اختيار صورة" else "تغيير", onPick, Modifier.weight(1f), icon = Lucide.ImagePlus, tone = Tone.Neutral, loading = uploading)
            if (s.image != null) RoundIcon(Lucide.Trash2, { onChange(s.copy(image = null)) }, tint = c.danger, size = 54.dp)
        }
        Spacer(Modifier.height(12.dp))
        NumField("زوايا الكرت (مم)", s.radius, { onChange(s.copy(radius = it)) }, Modifier.fillMaxWidth(), 0.0, 20.0)
        Spacer(Modifier.height(10.dp))
        ToggleRow("إطار", s.border, { onChange(s.copy(border = it)) }, icon = Lucide.Square)
        if (s.border) {
            Spacer(Modifier.height(10.dp))
            ColorPick("لون الإطار", s.borderColor, { onChange(s.copy(borderColor = it)) })
        }
        Spacer(Modifier.height(10.dp))
        ToggleRow("خطوط القص بين الكروت", s.cutMarks, { onChange(s.copy(cutMarks = it)) }, icon = Lucide.Scissors)
    }
}

@Composable
private fun PaperPanel(t: PrintTemplate, info: PrintInfo, onChange: (PrintTemplate) -> Unit) {
    val c = Theme.c
    val papers = info.papers.ifEmpty { listOf(PrintPaper("A4", "A4", 210.0, 297.0)) }
    fun paper(key: String, landscape: Boolean) {
        val p = papers.firstOrNull { it.key == key } ?: return
        if (key == "custom") return onChange(t.copy(paper = key))
        val (w, h) = if (landscape) p.height to p.width else p.width to p.height
        onChange(t.copy(paper = key, paperWidth = w, paperHeight = h))
    }
    Panel(Lucide.LayoutTemplate, "القالب والورق") {
        Field(t.name, { onChange(t.copy(name = it.take(100))) }, "اسم القالب")
        Spacer(Modifier.height(12.dp))
        ChoiceRow("الورق", papers.map { it.key }, t.paper, { k -> papers.first { it.key == k }.label }, { paper(it, t.landscape) })
        Spacer(Modifier.height(10.dp))
        if (t.paper == "custom") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("العرض (مم)", t.paperWidth, { onChange(t.copy(paperWidth = it)) }, Modifier.weight(1f), 30.0, 1000.0)
                NumField("الارتفاع (مم)", t.paperHeight, { onChange(t.copy(paperHeight = it)) }, Modifier.weight(1f), 30.0, 1000.0)
            }
        } else {
            ChoiceRow("الاتجاه", listOf(false, true), t.landscape, { if (it) "أفقي" else "عمودي" }, { paper(t.paper, it) })
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stepper(t.cols, { onChange(t.copy(cols = it.coerceIn(1, 20))) }, "عدد الأعمدة", Modifier.weight(1f), min = 1, max = 20)
            Stepper(t.rows, { onChange(t.copy(rows = it.coerceIn(1, 40))) }, "عدد الصفوف", Modifier.weight(1f), min = 1, max = 40)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("الهامش العلوي", t.marginTop, { onChange(t.copy(marginTop = it)) }, Modifier.weight(1f), 0.0, 100.0)
            NumField("الهامش السفلي", t.marginBottom, { onChange(t.copy(marginBottom = it)) }, Modifier.weight(1f), 0.0, 100.0)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("الهامش الأيمن", t.marginRight, { onChange(t.copy(marginRight = it)) }, Modifier.weight(1f), 0.0, 100.0)
            NumField("الهامش الأيسر", t.marginLeft, { onChange(t.copy(marginLeft = it)) }, Modifier.weight(1f), 0.0, 100.0)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("المسافة الأفقية", t.gapX, { onChange(t.copy(gapX = it)) }, Modifier.weight(1f), 0.0, 50.0)
            NumField("المسافة الرأسية", t.gapY, { onChange(t.copy(gapY = it)) }, Modifier.weight(1f), 0.0, 50.0)
        }
        Spacer(Modifier.height(12.dp))
        val none = Triple(0L, "كل الباقات", "")
        Choice(
            "قالب افتراضي للباقة", t.categoryName?.takeIf { t.categoryId != null } ?: info.categories.firstOrNull { it.id == t.categoryId }?.name ?: none.second, null,
            listOf(none) + info.categories.map { Triple(it.id, it.name, "") }, t.categoryId ?: 0L,
            { id -> onChange(t.copy(categoryId = id.takeIf { it > 0 }, categoryName = info.categories.firstOrNull { it.id == id }?.name)) }, Lucide.Layers,
        )
        Spacer(Modifier.height(10.dp))
        ToggleRow("القالب الافتراضي", t.isDefault, { onChange(t.copy(isDefault = it)) }, icon = Lucide.BadgeCheck)
        Spacer(Modifier.height(12.dp))
        val small = t.cardWidth < 10 || t.cardHeight < 8
        Text(
            "مقاس الكرت ${Fmt.num(t.cardWidth)} × ${Fmt.num(t.cardHeight)} مم · ${Fmt.int(t.perPage)} كرت في الصفحة" + if (small) " · المقاس صغير جداً" else "",
            style = Theme.t.caption, color = if (small) c.danger else c.textDim,
        )
    }
}

/** صفحة كاملة بمثال لكل كرت، تُحدّث بعد توقف التعديل لحظة */
@Composable
private fun PagePreview(t: PrintTemplate, info: PrintInfo, images: Map<String, Bitmap>) {
    val c = Theme.c
    val context = LocalContext.current
    val page by produceState<Bitmap?>(null, t, images) {
        delay(250)
        value = withContext(Dispatchers.Default) { CardSheet.pageBitmap(CardPainter(context, images, info.logo), t, List(t.perPage) { info.sample }, 900) }
    }
    Panel(Lucide.Eye, "الصفحة") {
        val ratio = (t.paperWidth / t.paperHeight).toFloat().coerceIn(0.3f, 3f)
        Box(
            Modifier.fillMaxWidth(0.72f).align(Alignment.CenterHorizontally).aspectRatio(ratio).shadow(6.dp, RoundedCornerShape(4.dp))
                .clip(RoundedCornerShape(4.dp)).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            page?.let { Image(it.asImageBitmap(), "معاينة الصفحة", Modifier.fillMaxWidth().aspectRatio(ratio), contentScale = ContentScale.Fit) }
                ?: CircularProgressIndicator(Modifier.size(22.dp), color = c.primary, strokeWidth = 2.dp)
        }
    }
}

// حقول مساعدة --------------------------------------------------------------

/** رقم عشري بحدوده؛ يقبل الأرقام العربية ويبقى متزامناً مع السحب */
@Composable
private fun NumField(label: String, value: Double, onChange: (Double) -> Unit, modifier: Modifier = Modifier, min: Double = 0.0, max: Double = 1000.0) {
    var text by remember { mutableStateOf(plain(value)) }
    LaunchedEffect(value) { if (latin(text).toDoubleOrNull()?.let { abs(it - value) < 1e-6 } != true) text = plain(value) }
    Field(
        text,
        { v ->
            val clean = latin(v).filter { it.isDigit() || it == '.' || it == '-' }.take(8)
            text = clean
            clean.toDoubleOrNull()?.let { onChange(it.coerceIn(min, max)) }
        },
        label, modifier, keyboard = KeyboardType.Decimal, ltr = true,
    )
}

/** لون من ألوان جاهزة أو بقيمته #rrggbb */
@Composable
private fun ColorPick(label: String, value: String, onChange: (String) -> Unit) {
    val c = Theme.c
    var hex by remember(value) { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Row(
                Modifier.weight(1f).height(54.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                InkSwatches.forEach { s ->
                    val on = s.equals(value, ignoreCase = true)
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(Color(CardSheet.color(s, 0)))
                            .border(if (on) 2.5.dp else 1.dp, if (on) c.primary else c.stroke, CircleShape)
                            .pressable(haptic = false) { onChange(s) },
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Field(
                hex,
                { v ->
                    val clean = "#" + latin(v).filter { it.isLetterOrDigit() }.take(6)
                    hex = clean
                    if (Regex("^#[0-9a-fA-F]{6}$").matches(clean)) onChange(clean.lowercase())
                },
                "", Modifier.width(112.dp), ltr = true,
            )
        }
    }
}
