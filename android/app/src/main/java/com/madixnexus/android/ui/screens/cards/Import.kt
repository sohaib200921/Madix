package com.madixnexus.android.ui.screens.cards

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.net.Upload
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.ImportPreview
import com.madixnexus.android.data.ShortOptions
import com.madixnexus.android.data.body
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Pane
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.components.sideScroll
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.BatchR
import com.madixnexus.android.ui.nav.ImportR
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------
// استيراد كروت جاهزة: ملف Excel أو CSV أو نص، أو لصق مباشر
// ---------------------------------------------------------------------

private const val MaxFile = 10 * 1024 * 1024

/** أنواع الملفات المقبولة؛ بعض مديري الملفات يصنّفون CSV كملف Excel قديم */
private val ImportTypes = arrayOf(
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "text/csv", "text/comma-separated-values", "text/tab-separated-values", "text/plain",
    "application/vnd.ms-excel", "application/csv",
)

class ImportModel : ViewModel() {
    var source by mutableStateOf("file")
    var paste by mutableStateOf("")
    var fileName by mutableStateOf<String?>(null)
    var preview by mutableStateOf<ImportPreview?>(null)
    var category by mutableStateOf<Long?>(null)
    var userCol by mutableIntStateOf(0)
    var passCol by mutableIntStateOf(-1)
    var serialCol by mutableIntStateOf(-1)
    var skipHeader by mutableStateOf(false)
    var batchName by mutableStateOf("")
    var notes by mutableStateOf("")
    var withShort by mutableStateOf(false)
    var shortLength by mutableIntStateOf(6)
    var shortMode by mutableStateOf("random")
    var shortStart by mutableStateOf("")
    var shortPassword by mutableIntStateOf(0)

    fun take(p: ImportPreview) {
        preview = p
        userCol = p.guess.username.coerceIn(0, p.columns - 1)
        passCol = p.guess.password.takeIf { it in 0 until p.columns } ?: -1
        serialCol = p.guess.serial.takeIf { it in 0 until p.columns } ?: -1
        skipHeader = p.guess.header
        if (category == null || p.categories.none { it.id == category }) category = p.categories.firstOrNull()?.id
        shortLength = shortLength.coerceIn(p.short.min, p.short.max)
    }

    fun reset() {
        preview = null
        fileName = null
    }

    /** ما يُرسل للخادم عند الاستيراد */
    fun body(): Map<String, Any?> = buildMap {
        put("category_id", category)
        put("username_col", userCol)
        put("password_col", passCol)
        put("serial_col", serialCol)
        put("skip_header", skipHeader)
        put("batch_name", batchName.trim())
        put("notes", notes.trim())
        put("with_short", withShort)
        if (withShort) {
            put("short_length", shortLength)
            put("short_mode", shortMode)
            put("short_start", if (shortMode == "sequence") shortStart else "")
            put("short_password_length", shortPassword)
        }
    }
}

/** اسم العمود كما في جداول Excel: A، B، ... */
private fun colName(i: Int): String {
    var n = i
    val sb = StringBuilder()
    do {
        sb.insert(0, 'A' + n % 26)
        n = n / 26 - 1
    } while (n >= 0)
    return sb.toString()
}

/** قراءة الملف المختار مع اسمه ونوعه */
private suspend fun readPicked(context: Context, uri: Uri): Upload = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    var name = "import"
    var size = -1L
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { i -> c.getString(i)?.let { name = it } }
            c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 && !c.isNull(it) }?.let { i -> size = c.getLong(i) }
        }
    }
    if (size > MaxFile) error("حجم الملف أكبر من 10 ميغابايت.")
    val bytes = resolver.openInputStream(uri)?.use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            if (out.size() > MaxFile) error("حجم الملف أكبر من 10 ميغابايت.")
        }
        out.toByteArray()
    } ?: error("تعذّرت قراءة الملف.")
    if (bytes.isEmpty()) error("الملف فارغ.")
    Upload("file", name, resolver.getType(uri) ?: "application/octet-stream", bytes)
}

@Composable
fun ImportScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val context = LocalContext.current
    val c = Theme.c
    val run = rememberRunner()
    val vm: ImportModel = viewModel(key = "cards-import")
    val p = vm.preview

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            run.fetch(key = "stage", block = {
                val file = readPicked(context, uri)
                vm.fileName = file.name
                app.repo.importStage(null, file)
            }) { vm.take(it) }
        }
    }

    fun commit(token: String) {
        run.run(key = "commit", onDone = { r ->
            val batch = r.newId
            if (batch != null && r.redirect?.startsWith("/batches/") == true) {
                vm.reset()
                // كالموقع: صفحة الدفعة المستوردة
                nav.navigate(BatchR(batch)) { popUpTo<ImportR> { inclusive = true } }
            }
        }) { app.repo.importCommit(token, vm.body()) }
    }

    val rows = p?.let { if (vm.skipHeader) (it.rows - 1).coerceAtLeast(0) else it.rows } ?: 0

    Screen(
        "استيراد كروت",
        subtitle = p?.let { "${Fmt.int(rows)} صف · ${vm.fileName ?: "نص ملصق"}" },
        bottomBar = {
            ActionBar {
                if (p == null) {
                    Button(
                        if (vm.source == "file") "اختيار ملف" else "قراءة البيانات",
                        {
                            if (vm.source == "file") pick.launch(ImportTypes)
                            else run.fetch(key = "stage", block = { vm.fileName = null; app.repo.importStage(vm.paste, null) }) { vm.take(it) }
                        },
                        Modifier.weight(1f), icon = if (vm.source == "file") Lucide.FileUp else Lucide.ScanLine,
                        loading = run.isBusy("stage"), enabled = vm.source == "file" || vm.paste.isNotBlank(),
                    )
                } else {
                    Button("مصدر آخر", { vm.reset() }, icon = Lucide.RotateCcw, tone = Tone.Neutral)
                    Button(
                        "استيراد ${Fmt.int(rows)} كرت", { commit(p.token) }, Modifier.weight(1f), icon = Lucide.FileDown,
                        loading = run.isBusy("commit"), enabled = vm.category != null && rows > 0,
                    )
                }
            }
        },
    ) {
        if (p == null) {
            item(key = "source") { SourcePicker(vm.source) { vm.source = it } }
            item(key = "paste") {
                AnimatedVisibility(vm.source == "paste") {
                    Field(
                        vm.paste, { vm.paste = it.take(500_000) }, "البيانات", icon = Lucide.ClipboardList,
                        singleLine = false, minLines = 8, ltr = true, error = run.err("file"),
                    )
                }
            }
            return@Screen
        }
        item(key = "table") { PreviewTable(p, vm.userCol, vm.passCol, vm.serialCol, vm.skipHeader) }
        item(key = "columns") {
            Panel(Lucide.Table, "الأعمدة") {
                val cols = (0 until p.columns).toList()
                ChoiceRow("اسم المستخدم", cols, vm.userCol, { colName(it) }, { vm.userCol = it })
                run.err("username_col")?.let { ErrLine(it) }
                Spacer(Modifier.height(12.dp))
                ChoiceRow("كلمة المرور", listOf(-1) + cols, vm.passCol, { if (it < 0) "مطابقة لاسم المستخدم" else colName(it) }, { vm.passCol = it })
                Spacer(Modifier.height(12.dp))
                ChoiceRow("الرقم التسلسلي", listOf(-1) + cols, vm.serialCol, { if (it < 0) "بدون" else colName(it) }, { vm.serialCol = it })
                Spacer(Modifier.height(12.dp))
                ToggleRow("الصف الأول عناوين", vm.skipHeader, { vm.skipHeader = it }, icon = Lucide.Type)
            }
        }
        item(key = "target") {
            Panel(Lucide.Layers, "الدفعة") {
                Picker(
                    "الفئة", p.categories, p.categories.firstOrNull { it.id == vm.category }, IdName::name, { vm.category = it.id },
                    icon = Lucide.Layers, error = run.err("category_id"),
                )
                Spacer(Modifier.height(12.dp))
                Field(vm.batchName, { vm.batchName = it.take(120) }, "اسم الدفعة", icon = Lucide.Boxes, error = run.err("batch_name"))
                Spacer(Modifier.height(12.dp))
                Field(vm.notes, { vm.notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 2, error = run.err("notes"))
            }
        }
        item(key = "short") {
            Panel(Lucide.Hash, "الأرقام المختصرة") {
                ToggleRow("تخصيص رقم مختصر لكل كرت", vm.withShort, { vm.withShort = it }, icon = Lucide.Scissors)
                AnimatedVisibility(vm.withShort) {
                    ShortFields(
                        p.short, vm.shortLength, { vm.shortLength = it }, vm.shortMode, { vm.shortMode = it },
                        vm.shortStart, { vm.shortStart = it }, vm.shortPassword, { vm.shortPassword = it },
                        error = run.err("short_length") ?: run.err("short_password_length") ?: run.err("short_start"),
                    )
                }
            }
        }
    }
}

/** خيارا المصدر: ملف أو لصق */
@Composable
private fun SourcePicker(source: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SourceTile(Lucide.FileSpreadsheet, "ملف", "Excel · CSV · TXT", source == "file", Modifier.weight(1f).fillMaxHeight()) { onPick("file") }
        SourceTile(Lucide.ClipboardCopy, "لصق", "من الحافظة", source == "paste", Modifier.weight(1f).fillMaxHeight()) { onPick("paste") }
    }
}

@Composable
private fun SourceTile(icon: ImageVector, title: String, hint: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .glass(shape, if (on) Pane.Lit else Pane.Card, tint = if (on) c.primary else Color.Unspecified)
            .clip(shape)
            .then(if (on) Modifier.border(2.dp, c.primary, shape) else Modifier)
            .pressable(onClick = onClick)
            .padding(18.dp),
    ) {
        IconOrb(icon, if (on) c.primary else c.textDim, size = 44.dp)
        Spacer(Modifier.height(14.dp))
        Text(title, style = Theme.t.heading, color = c.text)
        Text(hint, style = Theme.t.caption.copy(textDirection = TextDirection.Content), color = c.textDim)
    }
}

/** أول الصفوف كما قرأها الخادم، والأعمدة المختارة مُعلَّمة */
@Composable
private fun PreviewTable(p: ImportPreview, user: Int, pass: Int, serial: Int, skipHeader: Boolean) {
    val c = Theme.c
    val roles = mapOf(user to ("المستخدم" to c.primary), pass to ("كلمة المرور" to c.violet), serial to ("التسلسل" to c.accent)).filterKeys { it >= 0 }
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("معاينة", style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
            Tag("${Fmt.int(p.rows)} صف", c.info)
            Spacer(Modifier.width(6.dp))
            Tag("${Fmt.int(p.columns)} عمود", c.textDim)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().sideScroll(rememberScrollState())) {
            for (col in 0 until p.columns) {
                val role = roles[col]
                Column(
                    Modifier
                        .padding(end = 6.dp)
                        .widthIn(min = 96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(role?.second?.let { c.wash(it) } ?: Color.Transparent)
                        .border(1.dp, role?.second?.let { c.mark(it).copy(alpha = 0.5f) } ?: c.stroke, RoundedCornerShape(12.dp))
                        .padding(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(colName(col), style = Theme.t.label, color = c.textFaint)
                        if (role != null) {
                            Spacer(Modifier.width(6.dp))
                            Tag(role.first, role.second)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    p.preview.forEachIndexed { i, r ->
                        val header = skipHeader && i == 0
                        Text(
                            r.getOrNull(col).orEmpty().ifEmpty { "—" },
                            style = Theme.t.mono.copy(textDirection = TextDirection.Ltr, textDecoration = if (header) TextDecoration.LineThrough else null),
                            color = if (header) c.textFaint else c.text, maxLines = 1, overflow = TextOverflow.Clip,
                            modifier = Modifier.padding(vertical = 2.dp).widthIn(max = 180.dp),
                        )
                    }
                }
            }
        }
        if (p.rows > p.preview.size) {
            Spacer(Modifier.height(8.dp))
            Text("و${Fmt.int(p.rows - p.preview.size)} صفاً آخر", style = Theme.t.caption, color = c.textFaint)
        }
    }
}

/** خيارات الأرقام المختصرة (الطول، الطريقة، البداية، كلمة المرور) */
@Composable
internal fun ShortFields(
    o: ShortOptions,
    length: Int, onLength: (Int) -> Unit,
    mode: String, onMode: (String) -> Unit,
    start: String, onStart: (String) -> Unit,
    password: Int, onPassword: (Int) -> Unit,
    error: String?,
) {
    Column {
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stepper(length, onLength, "طول الرقم", Modifier.weight(1f), min = o.min, max = o.max)
            Stepper(password, { onPassword(if (it in 1 until 3) (if (it > password) 3 else 0) else it) }, "طول كلمة المرور", Modifier.weight(1f), min = 0, max = o.maxPassword)
        }
        Spacer(Modifier.height(12.dp))
        ChoiceRow("الطريقة", o.modes.map { it.key }, mode, { k -> o.modes.firstOrNull { it.key == k }?.label ?: k }, onMode)
        AnimatedVisibility(mode == "sequence") {
            Column {
                Spacer(Modifier.height(12.dp))
                Field(start, { v -> onStart(v.filter { it.isDigit() }.take(o.max)) }, "يبدأ من", icon = Lucide.ListFilter, keyboard = KeyboardType.Number, ltr = true)
            }
        }
        error?.let { ErrLine(it) }
    }
}
