package com.madixnexus.android.ui.screens.cards

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.R
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.CardCounts
import com.madixnexus.android.data.Category
import com.madixnexus.android.data.DistributorRow
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.Params
import com.madixnexus.android.ui.components.Act
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.ActionGrid
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.CardShape
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.Crown
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.ExportSheet
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalOnGlass
import com.madixnexus.android.ui.components.OnHead
import com.madixnexus.android.ui.components.PageSide
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.SheetTop
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.TextTabs
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.edgeToEdge
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.glassGroup
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberExporter
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.l
import com.madixnexus.android.ui.nav.CardFilters
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.CardsR
import com.madixnexus.android.ui.nav.GenerateR
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.nav.LookupR
import com.madixnexus.android.ui.nav.NewSaleR
import com.madixnexus.android.ui.nav.PrintR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.more.modulesFor
import com.madixnexus.android.ui.shell.HideDock
import com.madixnexus.android.ui.shell.dockClearance
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.launch
import kotlin.math.abs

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
    val currency = s.network?.currency ?: "₪"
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

    // لوحة التصميم: الباقات مربعات ملوّنة، والبحث من زر الرأس، وبقية الأقسام خلف زر «المزيد»
    val board = Theme.design.board.takeIf { root && !selecting }
    var searching by rememberSaveable { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // الباقات على الصفحة الملوّنة، وما بعدها على الورقة. وقائمة دفعة أو فئة وحدها بلا باقات فوقها
    val rich = board?.hero?.takeIf { root && board.crown }
    val crown = rich?.let { r -> remember(board, c) { board.head(c)?.let { Crown(r, it, "packs") } } }

    val packs by rememberLoader("cards-packs") { if (root) app.repo.categories().items.filter { it.active } else emptyList() }.first
    val list = rememberLazyListState()

    Screen(
        if (selecting) "$n محدد" else title ?: "الكروت",
        // في اللوحة ملخصها يكفي، ويظهر العدد لما صُفّي
        subtitle = if (!selecting && st.total > 0 && (board == null || f.any { (_, v) -> v != null && v.toString().isNotBlank() })) "${Fmt.int(st.total)} كرت" else null,
        back = !root || selecting,
        onBack = if (selecting) ({ clear() }) else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        state = list, spacing = 0.dp, largeTitle = false, crown = crown,
        // القائمة كلها على لوح زجاج واحد
        behindRows = Modifier.glassGroup(list, "head", "__end", PageSide) { it is Long || (it is String && it.startsWith("__")) },
        bottomPadding = if (root && !selecting) dockClearance() else 120.dp,
        actions = {
            if (selecting) {
                RoundIcon(Lucide.ListChecks, { selected = selected + st.items.map { it.id } }, label = "تحديد الكل")
            } else if (board != null) {
                RoundIcon(Lucide.Search, {
                    searching = !searching
                    if (searching) scope.launch { list.scrollToItem(0) } else if (f.s("q").isNotEmpty()) pager.filter("q", "")
                }, tint = if (searching) Theme.c.primary else Theme.c.text, label = "بحث") // ألوان الرأس، لا ألوان الصفحة
                RoundIcon(Lucide.SlidersHorizontal, { showFilters = true }, badge = activeFilters, label = "تصفية")
                RoundIcon(Lucide.Ellipsis, { more = true }, label = "المزيد")
            } else {
                if (s.can("check.use", "cards.view")) RoundIcon(Lucide.ScanLine, { nav.navigate(LookupR()) }, label = "فحص كرت")
                if (s.can("cards.export") && st.total > 0) RoundIcon(Lucide.Download, { exporting = "all" }, tint = if (exporter.busy) c.textFaint else c.text, label = "تصدير")
                RoundIcon(Lucide.SlidersHorizontal, { showFilters = true }, badge = activeFilters, label = "تصفية")
                if (s.can("cards.generate")) RoundIcon(Lucide.WandSparkles, { nav.navigate(GenerateR(f.l("category"))) }, tint = c.primary, label = "توليد كروت")
            }
        },
        bottomBar = if (selecting) ({
            ActionBar {
                Button("الإجراءات", { menu = true }, Modifier.weight(1f), icon = Lucide.Zap, enabled = acts.isNotEmpty())
                if (s.can("cards.delete")) RoundIcon(Lucide.Trash2, { op = "delete" }, tint = c.danger, size = 54.dp, label = "حذف")
            }
        }) else null,
    ) {
        // مكان الباقات والأرقام محجوز من البداية: ما يُضاف فوق القائمة بعد ظهورها يدفعها خارج النظر
        if (board != null) {
            if (searching) item(key = "search") {
                OnHead(rich) { SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }, Modifier.padding(top = 2.dp, bottom = 12.dp), focus = f.s("q").isEmpty()) }
            }
            item(key = "packs") {
                val all = packs.data
                // عددها من كل الكروت، لا مما ضاقت به التصفية
                val whole = counts.takeIf { f.none { (k, v) -> k != "category" && k != "status" && v != null && v.toString().isNotBlank() } }
                OnHead(rich) {
                    when {
                        all == null -> if (packs.error == null) PackTilesWait(board.pile)
                        all.isNotEmpty() -> PackTiles(all, board.packs(c.dark), board.pile, f.l("category"), currency, whole) { pager.filter("category", it) }
                    }
                }
            }
        }
        if (root && !selecting) {
            if (board == null) item(key = "packs") {
                val list = packs.data
                when {
                    list == null -> if (packs.error == null) PacksWait()
                    list.isNotEmpty() -> Packs(list, f.l("category"), currency) { pager.filter("category", it) }
                }
            }
            item(key = "sum") {
                // عند تبديل الباقة تبقى الأرقام السابقة حتى تصل الجديدة
                var last by remember { mutableStateOf(counts) }
                if (counts != null) last = counts
                val n = last
                // تحت مقبض الورقة
                if (crown != null) Spacer(Modifier.height(SheetTop + 14.dp))
                // إن فشل التحميل فلا مكان محجوز لأرقام لن تصل، والخطأ في القائمة تحتها
                if (n != null || st.error == null) {
                    if (n == null) Skeleton(height = 82.dp, shape = CardShape) else Summary(n, bare = board?.open == true) { pager.filter("status", if (f.s("status") == it) "" else it) }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        if (links.isNotEmpty() && !selecting && board == null) item(key = "links") {
            Row(
                Modifier.edgeToEdge().horizontalScroll(rememberScrollState()).padding(horizontal = PageSide),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                links.forEach { m -> ActionChip(m.label, m.icon, { nav.navigate(m.route) }) }
            }
            Spacer(Modifier.height(12.dp))
        }
        item(key = "head") {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, top = if (board != null) 8.dp else 12.dp, bottom = 4.dp)) {
                if (board == null) {
                    CompositionLocalProvider(LocalOnGlass provides true) { SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }) }
                    Spacer(Modifier.height(4.dp))
                }
                TextTabs(
                    StatusFilters, f.s("status"), { pager.filter("status", it) },
                    counts = counts?.takeIf { board == null }?.let {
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
            item(key = "__all") {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().glass(RoundedCornerShape(18.dp), tint = c.primary, shade = false).clip(RoundedCornerShape(18.dp))
                        .pressable { allMatching = true }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.ListChecks, null, tint = c.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("تحديد كل النتائج (${Fmt.int(st.total)})", style = Theme.t.bodyStrong, color = c.primary)
                }
            }
        }
        val first = st.items.firstOrNull()?.id
        paged(st, pager::more, pager::retry, Lucide.Ticket, "لا توجد كروت", key = { it.id }, flat = true) { card ->
            CardLine(
                card, line = card.id != first && board == null,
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
        item(key = "__end") { Spacer(Modifier.height(6.dp)) }
    }

    if (more) Sheet("الكروت", { more = false }) {
        val acts = links.map { m ->
            Act(m.label, m.icon, c.primary) {
                more = false
                nav.navigate(if (m.route is GenerateR) GenerateR(f.l("category")) else m.route)
            }
        }
        val export = if (s.can("cards.export") && st.total > 0) listOf(Act("تصدير", Lucide.Download, c.primary, enabled = !exporter.busy) { more = false; exporting = "all" }) else emptyList()
        ActionGrid(acts + export)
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

/** مكان الباقات حتى تصل */
@Composable
private fun PacksWait() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Skeleton(Modifier.padding(top = 4.dp, bottom = 26.dp, start = 34.dp, end = 34.dp).widthIn(max = 312.dp), height = PackHeight, shape = CardShape)
        Spacer(Modifier.height(21.dp))
    }
}

private val PackHeight = 196.dp

/** الباقات بطاقات كبيرة تُسحب يميناً وشمالاً؛ والضغط على واحدة يعرض كروتها وحدها */
@Composable
private fun Packs(list: List<Category>, selected: Long?, currency: String, onPick: (Long?) -> Unit) {
    val c = Theme.c
    // تبدأ من الثانية: يظهر طرفا الجارتين فيُعرف أنها تُسحب في الاتجاهين
    val pager = rememberPagerState(list.indexOfFirst { it.id == selected }.takeIf { it >= 0 } ?: if (list.size > 2) 1 else 0) { list.size }
    BoxWithConstraints(Modifier.edgeToEdge()) {
        val w = minOf(maxWidth - 84.dp, 312.dp)
        val around = (maxWidth - w) / 2
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(
                pager, Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = around), pageSpacing = 14.dp,
                beyondViewportPageCount = 1, key = { list[it].id },
            ) { i ->
                val p = list[i]
                val on = p.id == selected
                Box(
                    Modifier
                        .padding(top = 4.dp, bottom = 26.dp)
                        .fillMaxWidth()
                        .height(PackHeight)
                        .graphicsLayer {
                            val away = abs(pager.currentPage - i + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                            scaleY = 1f - 0.12f * away
                            scaleX = 1f - 0.04f * away
                        },
                ) {
                    Glass(
                        Modifier.fillMaxSize(), onClick = { onPick(if (on) null else p.id) }, tint = if (on) c.primary else null,
                        padding = PaddingValues(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(hex(p.color, c.primary), size = 9.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("باقة", style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
                            Image(painterResource(R.drawable.brand_mark), null, Modifier.size(32.dp))
                        }
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Text(
                                p.name, style = Theme.t.hero.copy(fontSize = 36.sp, lineHeight = 48.sp), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 36.sp),
                            )
                        }
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(stock(p.available), style = Theme.t.body, color = c.text, maxLines = 1, modifier = Modifier.weight(1f).alignByBaseline())
                            Text(Fmt.amount(p.price), style = Theme.t.display, color = c.text, maxLines = 1, modifier = Modifier.alignByBaseline())
                            Spacer(Modifier.width(6.dp))
                            Text(currency, style = Theme.t.title, color = c.textDim, maxLines = 1, modifier = Modifier.alignByBaseline())
                        }
                    }
                }
            }
            if (list.size > 1) Row(Modifier.padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(list.size) { i ->
                    val at = pager.currentPage == i
                    val dot by animateDpAsState(if (at) 22.dp else 7.dp, label = "dot")
                    Box(Modifier.width(dot).height(7.dp).clip(ChipShape).background(c.primaryDeep.copy(alpha = if (at) 1f else 0.28f)))
                }
            }
        }
    }
}

private fun stock(n: Int) = when {
    n == 0 -> "لا كروت متاحة"
    n == 1 -> "كرت واحد متاح"
    n == 2 -> "كرتان متاحان"
    n % 100 in 3..10 -> "${Fmt.int(n)} كروت متاحة"
    n % 100 in 11..99 -> "${Fmt.int(n)} كرتاً متاحاً"
    else -> "${Fmt.int(n)} كرت متاح"
}

/** المتاحة والنشطة والمباعة: كل رقم يعرض كروته. [bare] على الصفحة بلا بطاقة */
@Composable
private fun Summary(n: CardCounts, bare: Boolean, onPick: (String) -> Unit) {
    val c = Theme.c
    Column(if (bare) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().glass(CardShape).clip(CardShape).padding(6.dp)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            listOf(Triple("available", "متاحة", n.available ?: n.new), Triple("active", "نشطة", n.active), Triple("sold", "مباعة", n.sold)).forEachIndexed { i, (key, label, value) ->
                if (i > 0) Box(Modifier.padding(vertical = 10.dp).width(1.dp).fillMaxHeight().background(c.stroke))
                Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).pressable { onPick(key) }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(label, style = Theme.t.body, color = c.textDim, maxLines = 1)
                    FitText(Fmt.int(value), Theme.t.number, c.text)
                }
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
