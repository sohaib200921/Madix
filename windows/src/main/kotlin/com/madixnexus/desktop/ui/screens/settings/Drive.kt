package com.madixnexus.desktop.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.str
import com.madixnexus.desktop.data.DriveClient
import com.madixnexus.desktop.data.DriveData
import com.madixnexus.desktop.data.DriveFile
import com.madixnexus.desktop.data.DriveSchedule
import com.madixnexus.desktop.data.KeyLabel
import com.madixnexus.desktop.data.SettingNotice
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Figure
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.ListRow
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Runner
import com.madixnexus.desktop.ui.components.SavedSecret
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Stepper
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.TimeField
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.cells
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.rememberCopy
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.notify.label
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.screens.subs.ErrLine
import com.madixnexus.desktop.ui.theme.Theme

// ---------------------------------------------------------------------
// النسخ الاحتياطي على Google Drive: ربط الحساب، موعد الرفع، والنسخ المحفوظة هناك
// ---------------------------------------------------------------------

/** موعد الرفع كما يُحرَّر؛ يُملأ من الخادم عند تغيّر المحفوظ فقط فلا يضيع ما كُتب عند التحديث الصامت */
class DriveModel : ViewModel() {
    private var base by mutableStateOf<DriveSchedule?>(null)
    var enabled by mutableStateOf(false)
    var frequency by mutableStateOf("daily")
    var weekday by mutableStateOf("5")
    var time by mutableStateOf("")
    var keep by mutableIntStateOf(10)

    val dirty: Boolean get() = base.let { it != null && it != current() }

    fun fill(s: DriveSchedule) {
        if (s == base) return
        base = s
        enabled = s.enabled
        frequency = s.frequency
        weekday = s.weekday
        time = s.time
        keep = s.keep
    }

    fun current() = DriveSchedule(enabled, frequency, weekday, time, keep)

    fun body(): Map<String, Any?> = mapOf("enabled" to enabled, "frequency" to frequency, "weekday" to weekday, "time" to time, "keep" to keep)
}

@Composable
internal fun DriveBackups(tabs: LazyListScope.() -> Unit) {
    val app = LocalApp.current
    val c = Theme.c
    val context = LocalContext.current
    val run = rememberRunner()
    val vm: DriveModel = viewModel(key = "gdrive") { DriveModel() }
    val (state, loader) = rememberLoader("gdrive") { app.repo.drive() }
    val load by state
    // نتيجة الربط يعطيها الخادم مرة واحدة: تبقى ظاهرة حتى الربط التالي
    var notice by remember { mutableStateOf<SettingNotice?>(null) }
    var delete by remember { mutableStateOf<DriveFile?>(null) }
    var restore by remember { mutableStateOf<DriveFile?>(null) }
    var disconnect by remember { mutableStateOf(false) }

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        vm.fill(d.schedule)
        d.notice?.let { notice = it }
    }
    // الموافقة تتم في متصفح الهاتف: الحالة الجديدة تظهر فور العودة إلى التطبيق
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        "النسخ الاحتياطية",
        subtitle = load.data?.let { d ->
            when {
                !d.connected -> "غير مربوط"
                !d.schedule.enabled -> "الرفع التلقائي مطفأ"
                else -> "رفع تلقائي ${d.frequencies.firstOrNull { it.key == d.schedule.frequency }?.label.orEmpty()} · الاحتفاظ بـ ${Fmt.int(d.schedule.keep)}"
            }
        },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (load.data?.connected == true) ({
            ActionBar {
                Button("رفع نسخة الآن", {
                    run.run(key = "now", onDone = { loader.refresh(silent = true) }) { app.repo.driveNow() }
                }, Modifier.weight(1f), icon = Lucide.CloudUpload, loading = run.isBusy("now"))
            }
        }) else null,
    ) {
        tabs()
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 120.dp) { d ->
            notice?.let { n ->
                item(key = "notice") {
                    val good = n.level == "success"
                    Banner(if (good) Lucide.CircleCheck else Lucide.TriangleAlert, n.text, if (good) c.success else c.danger)
                }
            }
            if (d.connected) {
                item(key = "status") { DriveStatus(d, run) { disconnect = true } }
                item(key = "schedule") {
                    DriveScheduleCard(d, vm, run) {
                        run.run(key = "save", onDone = { loader.refresh(silent = true) }) { app.repo.driveSave(vm.body()) }
                    }
                }
                item(key = "files-title") { SectionTitle("النسخ في Google Drive") { if (d.files.isNotEmpty()) Tag(Fmt.int(d.files.size), c.primary) } }
                d.filesError?.let { item(key = "files-error") { Banner(Lucide.TriangleAlert, it, c.danger) } }
                if (d.files.isEmpty() && d.filesError == null) item(key = "empty") { EmptyState(Lucide.Cloud, "لا توجد نسخ في Google Drive بعد.") }
                cells(d.files, key = { it.id }) { f ->
                    ListRow(
                        Fmt.date(f.time), subtitle = dots(Fmt.time(f.time), Fmt.bytes(f.size)), icon = Lucide.Cloud, tint = c.info,
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (d.canRestore) MiniAction(Lucide.RotateCcw, "استعادة", c.warning, enabled = run.busy == null) { restore = f }
                                MiniAction(Lucide.Trash2, "حذف", c.danger, enabled = run.busy == null) { delete = f }
                            }
                        },
                    )
                }
            } else if (d.ready) {
                item(key = "connect") {
                    DriveConnect(run.isBusy("connect")) {
                        notice = null
                        run.fetch(key = "connect", block = { app.repo.driveConnect() }) { r -> r.str("url")?.let { Launch.web(context, it) } }
                    }
                }
            } else if (d.client == null) {
                item(key = "off") { EmptyState(Lucide.CloudOff, "النسخ على Google Drive غير مفعّل على المنصة بعد.") }
            }
            d.client?.let { client ->
                item(key = "client") {
                    DriveClientCard(client, open = !d.ready, run) { id, secret ->
                        run.run(key = "client", onDone = { loader.refresh(silent = true) }) { app.repo.driveClient(id, secret) }
                    }
                }
            }
        }
    }

    delete?.let { f ->
        Confirm("حذف هذه النسخة من Google Drive؟", Fmt.dateTime(f.time), "حذف", danger = true, onDismiss = { delete = null }) {
            delete = null
            run.run(key = "del:${f.id}", onDone = { loader.patch { d -> d.copy(files = d.files.filterNot { it.id == f.id }) } }) { app.repo.driveDelete(f.id) }
        }
    }
    if (disconnect) {
        Confirm("فصل حساب Google Drive؟", "النسخ الموجودة فيه تبقى.", "فصل الحساب", danger = true, icon = Lucide.Unplug, onDismiss = { disconnect = false }) {
            disconnect = false
            run.run(key = "disconnect", onDone = { notice = null; loader.refresh(silent = true) }) { app.repo.driveDisconnect() }
        }
    }
    restore?.let { f ->
        DriveRestore(f, load.data?.confirmWord ?: "استعادة", run, onDismiss = { restore = null; run.errors = emptyMap() }) { word ->
            run.run(key = "restore", onDone = { restore = null; loader.refresh(silent = true); app.changed() }) { app.repo.driveRestore(f.id, word) }
        }
    }
}

/** الحساب المربوط، وآخر نسخة رُفعت إليه وخطأ آخر محاولة إن فشلت */
@Composable
private fun DriveStatus(d: DriveData, run: Runner, onDisconnect: () -> Unit) {
    val c = Theme.c
    val failed = d.last.error.isNotBlank()
    val tint = if (failed) c.warning else c.success
    Glass(Modifier.fillMaxWidth(), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.CloudCheck, tint, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Google Drive", style = Theme.t.heading, color = c.text)
                Text(d.account.ifBlank { "مربوط" }.let { if ('@' in it) Fmt.ltr(it) else it }, style = Theme.t.label, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            MiniAction(Lucide.Unplug, "فصل الحساب", c.danger, enabled = run.busy == null, onClick = onDisconnect)
        }
        Spacer(Modifier.height(14.dp))
        Hairline()
        Spacer(Modifier.height(12.dp))
        val last = d.last.takeIf { it.at != null && it.name.isNotBlank() }
        Row {
            Figure(last?.let { Fmt.ago(it.at) } ?: "—", "آخر رفع", Modifier.weight(1f))
            Figure(last?.let { Fmt.bytes(it.size) } ?: "—", "حجم آخر نسخة", Modifier.weight(1f))
        }
        if (failed) {
            Spacer(Modifier.height(12.dp))
            Text("آخر خطأ", style = Theme.t.caption, color = c.textDim)
            Text(d.last.error, style = Theme.t.body, color = c.danger)
        }
    }
}

/** الرفع التلقائي: تشغيله وتكراره وساعته وعدد النسخ التي تبقى في الحساب */
@Composable
private fun DriveScheduleCard(d: DriveData, vm: DriveModel, run: Runner, onSave: () -> Unit) {
    val c = Theme.c
    Panel(Lucide.CalendarClock, "الرفع التلقائي") {
        ToggleRow("رفع تلقائي إلى Google Drive", vm.enabled, { vm.enabled = it })
        run.err("enabled")?.let { ErrLine(it) }
        AnimatedVisibility(vm.enabled) {
            Column(Modifier.padding(top = 14.dp)) {
                ChoiceRow("التكرار", d.frequencies, d.frequencies.firstOrNull { it.key == vm.frequency }, KeyLabel::label, { vm.frequency = it.key })
                AnimatedVisibility(vm.frequency == "weekly") {
                    Picker("اليوم", d.days, d.days.firstOrNull { it.key == vm.weekday }, KeyLabel::label, { vm.weekday = it.key }, Modifier.padding(top = 12.dp), icon = Lucide.CalendarDays, error = run.err("weekday"))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("الساعة", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                        TimeField(vm.time, { vm.time = it }, Modifier.fillMaxWidth().height(54.dp), error = run.err("time") != null)
                    }
                    Stepper(vm.keep, { vm.keep = it }, "عدد النسخ المحفوظة", Modifier.weight(1.25f), min = 1, max = 100)
                }
                (run.err("time") ?: run.err("keep"))?.let { ErrLine(it) }
            }
        }
        AnimatedVisibility(vm.dirty) {
            Button("حفظ", onSave, Modifier.fillMaxWidth().padding(top = 14.dp), icon = Lucide.Save, loading = run.isBusy("save"), height = 48.dp)
        }
    }
}

@Composable
private fun DriveConnect(busy: Boolean, onConnect: () -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            IconOrb(Lucide.CloudUpload, c.info, size = 72.dp)
            Spacer(Modifier.height(14.dp))
            Text("Google Drive", style = Theme.t.title, color = c.text)
            Spacer(Modifier.height(4.dp))
            Tag("غير مربوط", c.textDim)
            Spacer(Modifier.height(20.dp))
            Button("ربط حساب Google", onConnect, Modifier.fillMaxWidth(), icon = Lucide.Link, loading = busy)
        }
    }
}

/** بيانات تطبيق Google في التثبيت المستقل: يضعها مالك النظام مرة واحدة */
@Composable
private fun DriveClientCard(client: DriveClient, open: Boolean, run: Runner, onSave: (String, String) -> Unit) {
    val c = Theme.c
    val copy = rememberCopy()
    var shown by rememberSaveable { mutableStateOf(open) }
    var id by rememberSaveable(client.id) { mutableStateOf(client.id) }
    var secret by rememberSaveable(client.id, client.hasSecret) { mutableStateOf("") }
    Panel(Lucide.KeyRound, "بيانات تطبيق Google", trailing = { RoundIcon(if (shown) Lucide.ChevronUp else Lucide.ChevronDown, { shown = !shown }, size = 36.dp, label = if (shown) "إخفاء" else "إظهار") }) {
        AnimatedVisibility(shown) {
            Column {
                Text("رابط العودة ${Fmt.ltr("Authorized redirect URI")}", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(16.dp)).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(Fmt.ltr(client.redirect), style = Theme.t.mono, color = c.text, modifier = Modifier.weight(1f))
                    RoundIcon(Lucide.Copy, { copy(client.redirect) }, tint = c.primary, label = "نسخ")
                }
                Spacer(Modifier.height(12.dp))
                Field(id, { id = it.trim().take(220) }, "معرّف العميل (Client ID)", ltr = true, error = run.err("client_id"))
                Spacer(Modifier.height(12.dp))
                Field(secret, { secret = it.trim().take(100) }, "الرمز السري (Client Secret)", password = true, ltr = true, error = run.err("client_secret"), placeholder = if (client.hasSecret) SavedSecret else null)
                Spacer(Modifier.height(14.dp))
                Button(
                    "حفظ", { onSave(id, secret) }, Modifier.fillMaxWidth(), icon = Lucide.Save, loading = run.isBusy("client"),
                    enabled = id != client.id || secret.isNotBlank(), height = 48.dp,
                )
            }
        }
    }
}

/** الاستعادة تستبدل كل بيانات الشبكة: لا تبدأ إلا بكتابة كلمة التأكيد */
@Composable
private fun DriveRestore(f: DriveFile, word: String, run: Runner, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    val c = Theme.c
    var confirm by remember { mutableStateOf("") }
    Sheet("استعادة نسخة", onDismiss) {
        Banner(Lucide.TriangleAlert, "سيتم استبدال جميع البيانات الحالية بالنسخة من Google Drive.", c.danger)
        Spacer(Modifier.height(14.dp))
        ListRow(Fmt.dateTime(f.time), subtitle = Fmt.bytes(f.size), icon = Lucide.Cloud, tint = c.info)
        run.err("gdrive_file")?.let { ErrLine(it) }
        Spacer(Modifier.height(14.dp))
        Field(confirm, { confirm = it }, "اكتب «$word» للتأكيد", error = run.err("gdrive_confirm"))
        Spacer(Modifier.height(18.dp))
        Button(
            "استعادة", { onSubmit(confirm.trim()) }, Modifier.fillMaxWidth(), icon = Lucide.RotateCcw, tone = Tone.Danger,
            loading = run.isBusy("restore"), enabled = confirm.trim() == word,
        )
    }
}
