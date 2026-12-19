package com.madixnexus.desktop.ui.screens.cards

import com.madixnexus.desktop.compat.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.data.CardCounts
import com.madixnexus.desktop.data.Category
import com.madixnexus.desktop.data.DistributorRow
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.PageResult
import com.madixnexus.desktop.ui.Params
import com.madixnexus.desktop.ui.components.Act
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.ActionGrid
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.DateField
import com.madixnexus.desktop.ui.components.ExportSheet
import com.madixnexus.desktop.ui.components.FilterChips
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.paged
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberExporter
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.l
import com.madixnexus.desktop.ui.nav.CardFilters
import com.madixnexus.desktop.ui.nav.CardR
import com.madixnexus.desktop.ui.nav.CardsR
import com.madixnexus.desktop.ui.nav.GenerateR
import com.madixnexus.desktop.ui.nav.JobR
import com.madixnexus.desktop.ui.nav.LookupR
import com.madixnexus.desktop.ui.nav.NewSaleR
import com.madixnexus.desktop.ui.nav.PrintR
import com.madixnexus.desktop.ui.rememberPager
import com.madixnexus.desktop.ui.s
import com.madixnexus.desktop.ui.screens.more.modulesFor
import com.madixnexus.desktop.ui.shell.HideDock
import com.madixnexus.desktop.ui.shell.dockClearance
import com.madixnexus.desktop.ui.theme.Theme

/** قائمة الكروت: حالات، بحث، فلاتر، وتحديد متعدد لإجراءات جماعية */
@Composable
fun CardsScreen(batch: Long? = null, status: String? = null, category: Long? = null, title: String? = null, root: Boolean = false) {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    if (s.can("cards.view")) CardsList(batch, status, category, title, root) else MonitorScreen(root = root)
}

private val StatusFilters = listOf("" to "الكل", "available" to "متاحة", "sold" to "مباعة", "active" to "نشطة", "ended" to "منتهية", "disabled" to "معطّلة")
private val ExtraFilters = listOf("category", "distributor", "printed", "short", "from", "to")
private val IdsSaver = listSaver<Set<Long>, Long>(save = { it.toList() }, restore = { it.toSet() })

@Composable
private fun CardsList(batch: Long?, status: String?, category: Long?, title: String?, root: Boolean) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val pager = rememberPager("cards:$batch:$status:$category", mapOf("batch" to batch, "status" to (status ?: ""), "category" to category)) { page, f ->
        val r = app.repo.cards(page, f)
        PageResult(r.items, r.hasMore, r.total, r.counts)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val links = remember(s.user, s.features, c, root) {
        if (!root) emptyList() else modulesFor(s, c).firstOrNull { it.title == "الكروت" }?.items.orEmpty().filter { it.route !is CardsR }
    }

    // أعداد الحالات تأتي مقيّدة بالفلتر الحالي؛ نحتفظ بآخر لقطة بلا فلتر حالة لنفس بقية الفلاتر
    val baseKey = f.filterKeys { it != "status" }.toString()
    var base by remember { mutableStateOf<Pair<String, CardCounts>?>(null) }
    val fresh = st.extra as? CardCounts
    LaunchedEffect(fresh, st.loading) {
        if (!st.loading && fresh != null && f.s("status").isEmpty()) base = baseKey to fresh
    }
    val counts = base?.takeIf { it.first == baseKey }?.second

    var selected by rememberSaveable(stateSaver = IdsSaver) { mutableStateOf(emptySet<Long>()) }
    var allMatching by rememberSaveable { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var op by rememberSaveable { mutableStateOf<String?>(null) }
    // تصدير «all» لكل نتائج القائمة أو «selected» للمحدد منها
    var exporting by rememberSaveable { mutableStateOf<String?>(null) }
    val exporter = rememberExporter()
    val selecting = selected.isNotEmpty() || allMatching
    val count = if (allMatching) st.total else selected.size
    val n = Fmt.int(count)
    val activeFilters = ExtraFilters.count { f.s(it).isNotBlank() }
    val busy = run.busy != null

    HideDock(selecting)
    fun clear() { selected = emptySet(); allMatching = false }
    BackHandler(selecting) { clear() }

    /** التحديد كما يرسله الموقع في الإجراءات الجماعية: أرقام الكروت، أو كل نتائج الفلاتر الحالية */
    fun selection(): Map<String, Any?> = buildMap {
        if (allMatching) {
            put("all_matching", true)
            f.forEach { (k, v) -> if (v != null && v.toString().isNotBlank()) put(k, v) }
        } else put("ids", selected.toList())
    }

    fun submit(action: String, extra: Map<String, Any?> = emptyMap()) {
        val body = buildMap {
            put("action", action)
            putAll(selection())
            putAll(extra)
        }
        run.run(key = action, onDone = { r ->
            op = null
            clear()
            r.jobId?.let { nav.navigate(JobR(it)) } ?: pager.refresh()
        }) { app.repo.cardsBulk(body) }
    }

    val acts = buildList {
        fun act(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: androidx.compose.ui.graphics.Color, key: String) =
            add(Act(label, icon, tint) { menu = false; op = key })
        // كالموقع: الطباعة والبيع والتصدير أولاً، ثم إجراءات الإدارة
        fun go(route: Any) {
            menu = false
            nav.navigate(route)
            clear()
        }
        val ids = selected.sorted().joinToString(",")
        val filter = if (allMatching) CardFilters.encode(f) else null
        if (s.can("cards.print")) add(Act("طباعة", Lucide.Printer, c.primary) { go(PrintR(ids = ids.takeIf { filter == null }, filter = filter)) })
        if (s.can("sales.create")) add(Act("بيع", Lucide.ShoppingCart, c.success) { go(NewSaleR(ids = ids.takeIf { filter == null }, filter = filter)) })
        if (s.can("cards.export")) add(Act("تصدير", Lucide.Download, c.info) { menu = false; exporting = "selected" })
        if (s.can("cards.manage")) {
            act("تعطيل", Lucide.Ban, c.warning, "disable")
            act("تفعيل", Lucide.CircleCheck, c.success, "enable")
            act("تمديد", Lucide.Hourglass, c.primary, "extend")
            act("فك الربط", Lucide.Link2Off, c.info, "unbind")
            act("نقل", Lucide.ArrowRightLeft, c.violet, "move")
            act("مطبوعة", Lucide.Printer, c.accent, "mark_printed")
            act("غير مطبوعة", Lucide.Undo2, c.textDim, "unmark_printed")
            if (s.can("routers.view")) act("رفع للأجهزة", Lucide.CloudUpload, c.info, "push")
        }
        if (s.can("cards.short")) {
            act("أرقام مختصرة", Lucide.Hash, c.violet, "short")
            act("إزالة المختصر", Lucide.Scissors, c.textDim, "clear_short")
        }
    }

    Screen(
        if (selecting) "$n محدد" else title ?: "الكروت",
        subtitle = if (!selecting && st.total > 0) "${Fmt.int(st.total)} كرت" else null,
        back = !root || selecting,
        onBack = if (selecting) ({ clear() }) else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        bottomPadding = if (root && !selecting) dockClearance() else 120.dp,
        actions = {
            if (selecting) {
                RoundIcon(Lucide.ListChecks, { selected = selected + st.items.map { it.id } })
            } else {
                if (s.can("check.use", "cards.view")) RoundIcon(Lucide.ScanLine, { nav.navigate(LookupR()) })
                if (s.can("cards.export") && st.total > 0) RoundIcon(Lucide.Download, { exporting = "all" }, tint = if (exporter.busy) c.textFaint else c.text)
                RoundIcon(Lucide.SlidersHorizontal, { showFilters = true }, badge = activeFilters)
                if (s.can("cards.generate")) RoundIcon(Lucide.WandSparkles, { nav.navigate(GenerateR(f.l("category"))) }, tint = c.primary)
            }
        },
        bottomBar = if (selecting) ({
            ActionBar {
                Button("الإجراءات", { menu = true }, Modifier.weight(1f), icon = Lucide.Zap, enabled = acts.isNotEmpty())
                if (s.can("cards.delete")) RoundIcon(Lucide.Trash2, { op = "delete" }, tint = c.danger, size = 54.dp)
            }
        }) else null,
    ) {
        if (links.isNotEmpty() && !selecting) item(key = "links") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                links.forEach { m -> ActionChip(m.label, m.icon, { nav.navigate(m.route) }, tint = m.tint) }
            }
        }
        item(key = "filters") {
            Column {
                SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) })
                Spacer(Modifier.height(10.dp))
                FilterChips(
                    StatusFilters, f.s("status"), { pager.filter("status", it) },
                    counts = counts?.let {
                        buildMap {
                            put("available", it.available ?: it.new)
                            put("sold", it.sold)
                            put("active", it.active)
                            put("ended", it.expired + it.depleted)
                            it.disabled?.let { d -> put("disabled", d) }
                        }
                    } ?: emptyMap(),
                )
            }
        }
        if (selecting && !allMatching && st.total > selected.size && st.items.isNotEmpty() && selected.containsAll(st.items.map { it.id })) {
            item(key = "all") {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.primary.copy(alpha = 0.10f))
                        .border(1.dp, c.primary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .pressable { allMatching = true }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.ListChecks, null, tint = c.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("تحديد كل النتائج (${Fmt.int(st.total)})", style = Theme.t.bodyStrong, color = c.primary)
                }
            }
        }
        paged(st, pager::more, pager::retry, Lucide.Ticket, "لا توجد كروت", key = { it.id }) { card ->
            CardItem(
                card,
                selected = allMatching || card.id in selected,
                selecting = selecting,
                onClick = {
                    when {
                        allMatching -> { allMatching = false; selected = st.items.map { it.id }.toSet() - card.id }
                        selecting -> selected = if (card.id in selected) selected - card.id else selected + card.id
                        else -> nav.navigate(CardR(card.id))
                    }
                },
                onLongClick = { if (!allMatching) selected = selected + card.id },
            )
        }
    }

    if (showFilters) FiltersSheet(f, onDismiss = { showFilters = false }) { k, v -> pager.filter(k, v) }

    if (menu) Sheet("$n كرت", { menu = false }) { ActionGrid(acts, columns = 4) }

    when (exporting) {
        "all" -> ExportSheet("تصدير ${Fmt.int(st.total)} كرت", { exporting = null }) { csv ->
            exporting = null
            exporter.export("cards/export", f.filterValues { it != null && it.toString().isNotBlank() }, csv)
        }
        "selected" -> ExportSheet("تصدير $n كرت", { exporting = null }) { csv ->
            exporting = null
            // التحديد في جسم الطلب كما يرسله الموقع (أرقام كثيرة لا يتسع لها الرابط)
            exporter.exportPost("cards/bulk", selection() + ("action" to "export"), csv)
        }
    }

    when (val o = op) {
        null -> Unit
        "disable" -> ReasonSheet("تعطيل $n كرت", "تعطيل", busy, { op = null }) { submit("disable", mapOf("reason" to it)) }
        "extend" -> ExtendSheet("تمديد $n كرت", busy, { op = null }) { submit("extend", it) }
        "move" -> MoveSheet("نقل $n كرت", busy, { op = null }) { submit("move", mapOf("category_id" to it)) }
        "push" -> PushSheet("رفع $n كرت", busy, { op = null }) { submit("push", mapOf("routers" to it)) }
        "short" -> ShortSheet("أرقام مختصرة لـ $n كرت", busy, { op = null }) { submit("short", it) }
        else -> {
            val (question, verb) = when (o) {
                "enable" -> "تفعيل $n كرت؟" to "تفعيل"
                "unbind" -> "فك ربط $n كرت بأجهزتها؟" to "فك الربط"
                "mark_printed" -> "تعليم $n كرت كمطبوعة؟" to "تعليم"
                "unmark_printed" -> "إلغاء تعليم الطباعة عن $n كرت؟" to "إلغاء التعليم"
                "clear_short" -> "إزالة الأرقام المختصرة من $n كرت؟" to "إزالة"
                "delete" -> "حذف $n كرت نهائياً؟" to "حذف"
                else -> "$o؟" to "تنفيذ"
            }
            Confirm(question, confirm = verb, danger = o == "delete", onDismiss = { op = null }) {
                op = null
                submit(o)
            }
        }
    }
}

@Composable
private fun FiltersSheet(f: Params, onDismiss: () -> Unit, onSet: (String, Any?) -> Unit) {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var distributors by remember { mutableStateOf<List<DistributorRow>>(emptyList()) }
    LaunchedEffect(Unit) {
        runCatching { app.repo.categories() }.onSuccess { categories = it.items }
        if (s.can("distributors.view", "sales.create")) runCatching { app.repo.distributors() }.onSuccess { distributors = it.items }
    }
    val yesNo = listOf("", "yes", "no")
    Sheet("تصفية", onDismiss) {
        Picker(
            "الفئة", categories, categories.firstOrNull { it.id == f.l("category") }, Category::name, { onSet("category", it.id) },
            icon = Lucide.Layers, allowNone = "الكل", onNone = { onSet("category", null) },
        )
        if (distributors.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Picker(
                "الموزع", distributors, distributors.firstOrNull { it.id == f.l("distributor") }, DistributorRow::name, { onSet("distributor", it.id) },
                icon = Lucide.Store, allowNone = "الكل", onNone = { onSet("distributor", null) },
            )
        }
        Spacer(Modifier.height(14.dp))
        ChoiceRow("الطباعة", yesNo, f.s("printed"), { when (it) { "yes" -> "مطبوعة"; "no" -> "غير مطبوعة"; else -> "الكل" } }, { onSet("printed", it.ifBlank { null }) })
        Spacer(Modifier.height(14.dp))
        ChoiceRow("الرقم المختصر", yesNo, f.s("short"), { when (it) { "yes" -> "له رقم"; "no" -> "بلا رقم"; else -> "الكل" } }, { onSet("short", it.ifBlank { null }) })
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField(f.s("from"), { onSet("from", it.ifBlank { null }) }, "من", Modifier.weight(1f), clearable = true)
            DateField(f.s("to"), { onSet("to", it.ifBlank { null }) }, "إلى", Modifier.weight(1f), clearable = true)
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("تم", onDismiss, Modifier.weight(1f), icon = Lucide.Check)
            Button("مسح", { ExtraFilters.forEach { onSet(it, null) } }, Modifier.weight(1f), icon = Lucide.X, tone = Tone.Neutral)
        }
    }
}
