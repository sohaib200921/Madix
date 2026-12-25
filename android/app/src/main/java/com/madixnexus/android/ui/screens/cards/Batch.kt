package com.madixnexus.android.ui.screens.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.BatchCard
import com.madixnexus.android.data.BatchDetail
import com.madixnexus.android.data.BatchInfo
import com.madixnexus.android.data.BatchStats
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Act
import com.madixnexus.android.ui.components.ActionGrid
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.ExportSheet
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Runner
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberExporter
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.AccountFormR
import com.madixnexus.android.ui.nav.BatchR
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.CardsR
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.nav.NewSaleR
import com.madixnexus.android.ui.nav.PrintR
import com.madixnexus.android.ui.nav.ShortenerR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.theme.Theme

/**
 * صفحة الدفعة كما في الموقع: إحصاءات كروتها وأول عشرة منها، اسمها وملاحظاتها، أجهزة MikroTik التي تعمل عليها،
 * والإجراءات السريعة (اختصار الأرقام، البيع من باقتها، الرفع إلى الأجهزة، الحذف)، مع التصدير والطباعة.
 */
@Composable
fun BatchScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val exporter = rememberExporter()
    val (state, loader) = rememberLoader("batch:$id") { app.repo.batch(id) }
    val load by state
    RefreshOnReturn { loader.refresh(silent = true) }
    val d = load.data
    val b = d?.batch
    val currency = s.network?.currency ?: "₪"
    var exporting by rememberSaveable { mutableStateOf(false) }
    var pushing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    // دفعة حساب خاص: تُدار من شاشة الحساب، كما يحوّل إليها الموقع
    LaunchedEffect(d?.account) {
        d?.account?.let { nav.navigate(AccountFormR(it)) { popUpTo<BatchR> { inclusive = true } } }
    }

    /** بعد أي تغيير: عملية جارية على الأجهزة تُفتح، وإلا تُحدَّث الصفحة */
    fun after(job: Long?) {
        app.changed()
        if (job != null) nav.navigate(JobR(job)) else loader.refresh(silent = true)
    }

    Screen(
        b?.name ?: "الدفعة",
        subtitle = b?.let { listOfNotNull(it.category, Fmt.money(it.price, currency), it.createdAt?.let { t -> Fmt.date(t) }, it.employee).dots() },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (d?.can?.export == true) RoundIcon(Lucide.FileSpreadsheet, { exporting = true }, tint = if (exporter.busy) c.textFaint else c.text, label = "تصدير")
            if (d?.can?.print == true && b != null) RoundIcon(Lucide.Printer, { nav.navigate(PrintR(batch = id, title = b.name)) }, tint = c.primary, label = "طباعة")
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 120.dp) { data ->
            val batch = data.batch ?: return@loaded
            item(key = "stats") { StatsGrid(data.stats) }
            item(key = "list") {
                Button("عرض الكروت", { nav.navigate(CardsR(batch = id, title = batch.name)) }, Modifier.fillMaxWidth(), icon = Lucide.List, tone = Tone.Neutral)
            }
            if (data.sample.isNotEmpty()) item(key = "sample") { SamplePanel(data.sample) { nav.navigate(CardR(it)) } }
            if (data.can.manage) item(key = "info") {
                InfoPanel(batch, run) { name, notes -> run.run("save", onDone = { app.changed(); loader.refresh(silent = true) }) { app.repo.batchSave(id, name, notes) } }
            }
            item(key = "routers") {
                RoutersPanel(data, run) { routers, push -> run.run("routers", onDone = { after(it.jobId) }) { app.repo.batchRouters(id, routers, push) } }
            }
            val acts = buildList {
                if (data.can.short) add(Act("اختصار الأرقام", Lucide.Link2, c.violet) { nav.navigate(ShortenerR(batch = id)) })
                if (data.can.sell) add(Act("بيع من الباقة", Lucide.ShoppingCart, c.success) { nav.navigate(NewSaleR(category = batch.categoryId)) })
                if (data.can.manage && data.routers.isNotEmpty()) add(Act("رفع للأجهزة", Lucide.CloudUpload, c.info) { pushing = true })
                if (data.can.delete) add(Act("حذف الدفعة", Lucide.Trash2, c.danger) { deleting = true })
            }
            if (acts.isNotEmpty()) item(key = "quick") { Panel(Lucide.Zap, "إجراءات سريعة") { ActionGrid(acts, columns = 4) } }
        }
    }

    if (exporting) ExportSheet("تصدير كروت الدفعة", { exporting = false }) { csv ->
        exporting = false
        exporter.export("cards/export", mapOf("batch" to id), csv)
    }
    val data = d ?: return
    if (pushing) PushBatchSheet(data, run.isBusy("push"), { pushing = false }) { routers ->
        // كالموقع: كل كروت الدفعة إلى الأجهزة المختارة
        run.run("push", onDone = { pushing = false; after(it.jobId) }) {
            app.repo.cardsBulk(mapOf("action" to "push", "all_matching" to true, "batch" to id, "routers" to routers))
        }
    }
    if (deleting) DeleteBatchSheet(data, run.isBusy("delete"), { deleting = false }) { force ->
        run.run("delete", onDone = { r ->
            deleting = false
            app.changed()
            val job = r.jobId
            if (job != null) nav.navigate(JobR(job)) { popUpTo<BatchR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.batchDelete(id, force) }
    }
}

/** الكروت، المتاحة، المستخدمة، والمطبوعة كما في رأس صفحة الدفعة بالموقع */
@Composable
private fun StatsGrid(st: BatchStats) {
    val c = Theme.c
    val tiles = listOf(
        Triple(Lucide.Ticket, "الكروت", Fmt.int(st.total)) to (c.primary to if (st.total > 0) "#${st.firstId} — #${st.lastId}" else null),
        Triple(Lucide.Boxes, "المتاحة", Fmt.int(st.available)) to (c.violet to "مباعة ${Fmt.int(st.sold)}"),
        Triple(Lucide.Activity, "المستخدمة", Fmt.int(st.active + st.ended)) to (c.success to "نشطة ${Fmt.int(st.active)} · منتهية ${Fmt.int(st.ended)}"),
        Triple(Lucide.Printer, "المطبوعة", Fmt.int(st.printed)) to (c.info to "أرقام مختصرة ${Fmt.int(st.shortCodes)}"),
    )
    Grid(tiles, even = true) { (t, tone), m -> StatTile(t.first, t.second, t.third, tone.first, m, foot = tone.second) }
}

@Composable
private fun SamplePanel(cards: List<BatchCard>, onOpen: (Long) -> Unit) {
    val c = Theme.c
    Panel(Lucide.List, "أول الكروت في الدفعة") {
        cards.forEachIndexed { i, k ->
            if (i > 0) Hairline()
            val st = Status.card(c, k.status, k.disabled)
            Row(Modifier.fillMaxWidth().pressable { onOpen(k.id) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(Fmt.ltr(k.username), style = Theme.t.mono, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(secretLine(k), style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(10.dp))
                Tag(st.label, st.color)
            }
        }
    }
}

/** كلمة المرور («نفس الاسم» كما في الموقع، أو مخفية لمن لا يملك صلاحية رؤيتها) والرقم المختصر */
private fun secretLine(k: BatchCard): String {
    val pass = when {
        k.same -> "نفس الاسم"
        k.password != null -> k.password
        else -> "••••"
    }
    val short = k.shortCode?.let { code -> if (k.hasShortPassword) "$code / ${k.shortPassword ?: "••••"}" else code }
    return listOfNotNull("كلمة المرور: $pass", short?.let { "المختصر: $it" }).joinToString("  ·  ")
}

@Composable
private fun InfoPanel(b: BatchInfo, run: Runner, onSave: (String, String) -> Unit) {
    var name by rememberSaveable(b.id, b.name) { mutableStateOf(b.name) }
    var notes by rememberSaveable(b.id, b.notes) { mutableStateOf(b.notes.orEmpty()) }
    Panel(Lucide.Pencil, "بيانات الدفعة") {
        Field(name, { name = it.take(120) }, "الاسم", icon = Lucide.Tag, error = run.err("name"))
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, error = run.err("notes"))
        Spacer(Modifier.height(14.dp))
        Button(
            "حفظ", { onSave(name.trim(), notes.trim()) }, Modifier.fillMaxWidth(), icon = Lucide.Save,
            loading = run.isBusy("save"), enabled = name.isNotBlank() && (name.trim() != b.name || notes.trim() != b.notes.orEmpty()),
        )
    }
}

/** أجهزة MikroTik التي تعمل عليها كروت الدفعة: كلها، أو أجهزة محددة (من أجهزة الباقة إن كانت مقيّدة) */
@Composable
private fun RoutersPanel(d: BatchDetail, run: Runner, onSave: (List<Long>, Boolean) -> Unit) {
    val c = Theme.c
    val names = d.routers.associate { it.id to it.name }
    var mode by rememberSaveable(d.linked) { mutableStateOf(if (d.linked.isEmpty()) "all" else "selected") }
    var picked by rememberSaveable(d.linked) { mutableStateOf(d.linked.toList()) }
    var pushNow by rememberSaveable { mutableStateOf(true) }
    val choices = d.routers.filter { d.categoryRouters.isEmpty() || it.id in d.categoryRouters }
    Panel(
        Lucide.Router, "أجهزة MikroTik للدفعة",
        trailing = { Tag(if (d.linked.isEmpty()) "كل الأجهزة" else "${Fmt.int(d.linked.size)} محددة", if (d.linked.isEmpty()) c.textDim else c.primary) },
    ) {
        if (d.linked.isNotEmpty()) {
            Chips { d.linked.forEach { r -> Tag(names[r] ?: "#$r", c.info, icon = Lucide.Router) } }
        }
        if (d.can.manage && choices.isNotEmpty()) {
            if (d.linked.isNotEmpty()) Spacer(Modifier.height(14.dp))
            ChoiceRow(null, listOf("all", "selected"), mode, { if (it == "all") "كل الأجهزة" else "أجهزة محددة" }, { mode = it })
            if (mode == "selected") {
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { r ->
                        OptionRow(r.name, null, c.primary, r.id in picked, multi = true) {
                            picked = if (r.id in picked) picked - r.id else picked + r.id
                        }
                    }
                }
                run.err("routers")?.let { Text(it, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 6.dp)) }
                Spacer(Modifier.height(12.dp))
                ToggleRow("رفع الكروت إلى الأجهزة المضافة الآن", pushNow, { pushNow = it }, icon = Lucide.CloudUpload)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                "حفظ أجهزة الدفعة", { onSave(if (mode == "all") emptyList() else picked, pushNow) }, Modifier.fillMaxWidth(), icon = Lucide.Save,
                tone = Tone.Neutral, loading = run.isBusy("routers"), enabled = mode == "all" || picked.isNotEmpty(),
            )
        } else if (d.linked.isEmpty()) {
            Chips { Tag("كل الأجهزة", c.textDim, icon = Lucide.Router) }
        }
    }
}

@Composable
private fun PushBatchSheet(d: BatchDetail, busy: Boolean, onDismiss: () -> Unit, onSubmit: (List<Long>) -> Unit) {
    val c = Theme.c
    var picked by rememberSaveable { mutableStateOf(listOf<Long>()) }
    Sheet("رفع الدفعة إلى أجهزة MikroTik", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            d.routers.forEach { r ->
                OptionRow(r.name, null, c.info, r.id in picked, multi = true) { picked = if (r.id in picked) picked - r.id else picked + r.id }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button("رفع ${Fmt.int(d.stats.total)} كرت", { onSubmit(picked) }, Modifier.fillMaxWidth(), icon = Lucide.CloudUpload, loading = busy, enabled = picked.isNotEmpty())
    }
}

/** حذف الدفعة وكل كروتها؛ وفيها كروت مستخدمة أو مباعة يلزم تأكيد الحذف القسري كما في الموقع */
@Composable
private fun DeleteBatchSheet(d: BatchDetail, busy: Boolean, onDismiss: () -> Unit, onSubmit: (Boolean) -> Unit) {
    val c = Theme.c
    var force by rememberSaveable { mutableStateOf(false) }
    Sheet("حذف الدفعة", onDismiss) {
        Text("حذف الدفعة وكل كروتها (${Fmt.int(d.stats.total)}) نهائياً؟", style = Theme.t.body, color = c.text)
        if (d.locked > 0) {
            Spacer(Modifier.height(12.dp))
            Text("فيها ${Fmt.int(d.locked)} كرت مستخدم أو مباع.", style = Theme.t.bodyStrong, color = c.warning)
            Spacer(Modifier.height(10.dp))
            ToggleRow("حذف رغم وجود كروت مستخدمة أو مباعة", force, { force = it }, icon = Lucide.TriangleAlert)
        }
        Spacer(Modifier.height(16.dp))
        Button("حذف", { onSubmit(force) }, Modifier.fillMaxWidth(), icon = Lucide.Trash2, tone = Tone.Danger, loading = busy, enabled = d.locked == 0 || force)
    }
}
