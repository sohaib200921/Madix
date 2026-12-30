package com.madixnexus.desktop.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.compat.ActivityResultContracts
import com.madixnexus.desktop.compat.Uri
import com.madixnexus.desktop.compat.rememberLauncherForActivityResult
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Picked
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.net.Upload
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.data.BackupFile
import com.madixnexus.desktop.data.BackupsData
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Figures
import com.madixnexus.desktop.ui.components.ListRow
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Runner
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.cells
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.bytes
import com.madixnexus.desktop.ui.screens.subs.ErrLine
import com.madixnexus.desktop.ui.theme.Theme

// ---------------------------------------------------------------------
// النسخ الاحتياطية: إنشاء، تنزيل، حذف، واستعادة لمالك النظام
// ---------------------------------------------------------------------

/** حد ملف النسخة المرفوع كما في إعداد PHP على الخادم */
private const val BackupMax = 32L * 1024 * 1024

/** النسخ المحفوظة على الخادم، وبجانبها Google Drive حين يدعمه الخادم */
@Composable
fun BackupsScreen() {
    val session by LocalApp.current.session.state.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val drive = session.has("gdrive")
    val tabs: LazyListScope.() -> Unit = {
        if (drive) item(key = "tabs") { Segmented(listOf("على الخادم", "Google Drive"), tab, { tab = it }) }
    }
    if (drive && tab == 1) DriveBackups(tabs) else ServerBackups(tabs)
}

@Composable
private fun ServerBackups(tabs: LazyListScope.() -> Unit) {
    val app = LocalApp.current
    val c = Theme.c
    val context = LocalContext.current
    val run = rememberRunner()
    val (state, loader) = rememberLoader("backups") { app.repo.backups() }
    val load by state
    var delete by remember { mutableStateOf<BackupFile?>(null) }
    // الاستعادة: من نسخة محفوظة، أو من ملف يُرفع (stored = null)
    var restore by remember { mutableStateOf<Pair<Boolean, BackupFile?>?>(null) }

    Screen(
        "النسخ الاحتياطية",
        subtitle = load.data?.let { if (it.auto) "نسخة يومية تلقائية · الاحتفاظ بـ ${Fmt.int(it.keep)}" else "النسخ التلقائية مطفأة" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.canRestore == true) RoundIcon(Lucide.Upload, { restore = true to null }, label = "استعادة من ملف") },
        bottomBar = if (load.data != null) ({
            ActionBar {
                Button("نسخة الآن", {
                    run.run(key = "create", onDone = { loader.refresh(silent = true) }) { app.repo.backupCreate() }
                }, Modifier.weight(1f), icon = Lucide.Database, loading = run.isBusy("create"))
            }
        }) else null,
    ) {
        tabs()
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 76.dp) { d ->
            item(key = "figures") {
                Figures(
                    Triple(Fmt.int(d.items.size), "نسخة محفوظة", c.primary),
                    Triple(Fmt.bytes(d.items.sumOf { it.size }), "الحجم", c.info),
                    Triple(d.items.firstOrNull()?.let { Fmt.ago(it.time) } ?: "—", "آخر نسخة", c.success),
                )
            }
            if (d.items.isEmpty()) item(key = "empty") { EmptyState(Lucide.Archive, "لا توجد نسخ احتياطية") }
            cells(d.items, key = { it.name }) { b ->
                BackupRow(b, d, run,
                    onShare = {
                        run.fetch(key = "dl:${b.name}", block = { app.repo.backupDownload(b.name) }) { f -> Share.file(context, f.name, f.bytes, f.mime) }
                    },
                    onRestore = { restore = true to b },
                    onDelete = { delete = b },
                )
            }
        }
    }

    delete?.let { b ->
        Confirm("حذف النسخة؟", Fmt.dateTime(b.time), "حذف", danger = true, onDismiss = { delete = null }) {
            delete = null
            run.run(key = "del:${b.name}", onDone = { loader.patch { d -> d.copy(items = d.items - b) } }) { app.repo.backupDelete(b.name) }
        }
    }
    restore?.let { (_, stored) ->
        RestoreSheet(stored, load.data?.confirmWord ?: "استعادة", run, onDismiss = { restore = null }) { body, files ->
            run.run(key = "restore", onDone = { restore = null; loader.refresh(silent = true); app.changed() }) { app.repo.backupRestore(body, files) }
        }
    }
}

@Composable
private fun BackupRow(b: BackupFile, d: BackupsData, run: Runner, onShare: () -> Unit, onRestore: () -> Unit, onDelete: () -> Unit) {
    val c = Theme.c
    ListRow(
        Fmt.date(b.time), subtitle = dots(Fmt.time(b.time), Fmt.bytes(b.size)), icon = Lucide.Archive, tint = c.success,
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniAction(Lucide.Download, "تنزيل", c.primary, enabled = run.busy == null, onClick = onShare)
                if (d.canRestore) MiniAction(Lucide.RotateCcw, "استعادة", c.warning, enabled = run.busy == null, onClick = onRestore)
                MiniAction(Lucide.Trash2, "حذف", c.danger, enabled = run.busy == null, onClick = onDelete)
            }
        },
    )
}

/**
 * الاستعادة تستبدل كل بيانات الشبكة: تأكيد بكتابة الكلمة، وملف إعداد النظام السابق اختياري
 * (لتبقى كلمات مرور أجهزة MikroTik المشفّرة صالحة).
 */
@Composable
private fun RestoreSheet(stored: BackupFile?, word: String, run: Runner, onDismiss: () -> Unit, onSubmit: (Map<String, Any?>, List<Upload>) -> Unit) {
    val c = Theme.c
    val context = LocalContext.current
    var confirm by remember { mutableStateOf("") }
    var backup by remember { mutableStateOf<Upload?>(null) }
    var config by remember { mutableStateOf<Upload?>(null) }
    var pickError by remember { mutableStateOf<String?>(null) }

    fun pick(uri: Uri, field: String, max: Long, onDone: (Upload) -> Unit) {
        pickError = null
        run.fetch(key = "pick", onError = { pickError = it.message }, block = { Picked.file(context, uri, field, max, fallbackName = field) }, onDone = onDone)
    }

    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) pick(uri, "backup", BackupMax) { backup = it } }
    val pickConfig = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) pick(uri, "old_config", 200_000) { config = it } }

    Sheet(if (stored != null) "استعادة نسخة" else "استعادة من ملف", onDismiss) {
        Banner(Lucide.TriangleAlert, "الاستعادة تستبدل كل بيانات الشبكة الحالية بمحتوى النسخة. تُحفظ نسخة أمان قبلها تلقائياً.", c.danger)
        Spacer(Modifier.height(14.dp))
        if (stored != null) {
            ListRow(Fmt.dateTime(stored.time), subtitle = Fmt.bytes(stored.size), icon = Lucide.Archive, tint = c.success)
        } else {
            ActionChip(backup?.name ?: "اختيار ملف النسخة (.sql.gz)", Lucide.Upload, { pickBackup.launch(arrayOf("*/*")) }, enabled = !run.isBusy("pick"))
            run.err("backup")?.let { ErrLine(it) }
        }
        Spacer(Modifier.height(12.dp))
        ActionChip(config?.name ?: "ملف إعداد النظام السابق (اختياري)", Lucide.FileCode2, { pickConfig.launch(arrayOf("*/*")) }, tint = c.info, enabled = !run.isBusy("pick"))
        run.err("old_config")?.let { ErrLine(it) }
        pickError?.let { ErrLine(it) }
        Spacer(Modifier.height(14.dp))
        Field(confirm, { confirm = it }, "اكتب «$word» للتأكيد", error = run.err("confirm"))
        Spacer(Modifier.height(18.dp))
        Button(
            "استعادة", {
                val body = buildMap<String, Any?> {
                    put("confirm", confirm.trim())
                    if (stored != null) put("file", stored.name)
                }
                onSubmit(body, listOfNotNull(backup.takeIf { stored == null }, config))
            },
            Modifier.fillMaxWidth(), icon = Lucide.RotateCcw, tone = Tone.Danger, loading = run.isBusy("restore"),
            enabled = confirm.trim() == word && (stored != null || backup != null),
        )
    }
}
