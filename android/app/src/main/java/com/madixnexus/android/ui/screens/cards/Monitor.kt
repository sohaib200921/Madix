package com.madixnexus.android.ui.screens.cards

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.Batch
import com.madixnexus.android.data.Category
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.MonitorCard
import com.madixnexus.android.data.MonitorPage
import com.madixnexus.android.data.WrongLogin
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.Params
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RingGauge
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.l
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.CardsR
import com.madixnexus.android.ui.nav.GenerateR
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.shell.HideDock
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonObject

// ---------------------------------------------------------------------
// مراقبة الكروت: النشطة الآن، المنتهية، ومحاولات الدخول الخاطئة
// ---------------------------------------------------------------------

private sealed interface MonItem {
    val key: String
    data class Live(val card: MonitorCard) : MonItem { override val key get() = "c${card.id}" }
    data class Wrong(val log: WrongLogin) : MonItem { override val key get() = "w${log.id}" }
}

private fun decode(tab: String, o: JsonObject): MonItem = runCatching {
    if (tab == "wrong") MonItem.Wrong(AppJson.decodeFromJsonElement(WrongLogin.serializer(), o))
    else MonItem.Live(AppJson.decodeFromJsonElement(MonitorCard.serializer(), o))
}.getOrElse { MonItem.Live(MonitorCard()) }

private val Tabs = listOf("active" to "النشطة", "ended" to "المنتهية", "wrong" to "الدخول الخاطئ")
private val TabFilters = mapOf(
    "active" to listOf("category", "online", "sort"),
    "ended" to listOf("category", "status", "from", "to"),
    "wrong" to listOf("reason", "router", "from", "to"),
)
private val WrongReasons = mapOf("not_found" to "رقم غير صحيح", "wrong_password" to "كلمة مرور خاطئة")
private val IdsSaver = listSaver<Set<Long>, Long>(save = { it.toList() }, restore = { it.toSet() })

@Composable
fun MonitorScreen(root: Boolean = false) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val pager = rememberPager("monitor", mapOf("tab" to "active", "sort" to "recent")) { page, f ->
        val tab = f.s("tab").ifBlank { "active" }
        val r = app.repo.monitor(tab, page, f - "tab")
        PageResult(r.items.map { decode(tab, it) }, r.hasMore, r.total, r)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val meta = st.extra as? MonitorPage
    val tab = f.s("tab").ifBlank { "active" }
    var filters by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable(stateSaver = IdsSaver) { mutableStateOf(emptySet<Long>()) }
    var allMatching by rememberSaveable { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var block by rememberSaveable { mutableStateOf<String?>(null) }
    val canDelete = meta?.can?.delete == true
    val selecting = selected.isNotEmpty() || allMatching
    val count = if (allMatching) st.total else selected.size
    fun clear() { selected = emptySet(); allMatching = false }
    val activeFilters = TabFilters[tab].orEmpty().count { it != "sort" && f.s(it).isNotBlank() }

    HideDock(selecting)
    BackHandler(selecting) { clear() }

    // القائمة النشطة تتجدد وحدها بهدوء
    LaunchedEffect(tab) { while (tab == "active") { delay(20_000); pager.refresh(silent = true) } }

    Screen(
        if (selecting) "${Fmt.int(count)} محدد" else "مراقبة الكروت",
        subtitle = if (!selecting && st.total > 0) "${Fmt.int(st.total)} نتيجة" else null,
        back = !root || selecting,
        onBack = if (selecting) ({ clear() }) else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        bottomPadding = if (root && !selecting) 130.dp else 120.dp,
        actions = {
            if (selecting) RoundIcon(Lucide.ListChecks, { selected = selected + st.items.mapNotNull { (it as? MonItem.Live)?.card?.id } })
            else RoundIcon(Lucide.SlidersHorizontal, { filters = true }, badge = activeFilters)
        },
        bottomBar = if (selecting) ({
            ActionBar { Button("حذف ${Fmt.int(count)} كرت منتهٍ", { confirm = true }, Modifier.weight(1f), icon = Lucide.Trash2, tone = Tone.Danger, loading = run.busy != null) }
        }) else null,
    ) {
        item(key = "pulse") { Pulse(meta) }
        item(key = "tabs") {
            Column {
                FilterChips(
                    Tabs, tab, { t -> clear(); pager.filter("tab", t) },
                    counts = meta?.counts?.let { mapOf("active" to it.active, "ended" to it.ended, "wrong" to it.wrong) } ?: emptyMap(),
                )
                Spacer(Modifier.height(10.dp))
                SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) })
                if (tab == "active") {
                    Spacer(Modifier.height(10.dp))
                    val sorts = meta?.sorts?.takeIf { it.isNotEmpty() }?.map { it.key to it.label }
                        ?: listOf("recent" to "آخر دخول", "expiring" to "الأقرب انتهاءً", "first" to "أول دخول")
                    FilterChips(sorts, f.s("sort").ifBlank { "recent" }, { pager.filter("sort", it) })
                }
                if (tab == "ended" && canDelete && st.total > 0 && !selecting) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "تحديد للحذف", style = Theme.t.label, color = c.danger,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).pressable { selected = st.items.mapNotNull { (it as? MonItem.Live)?.card?.id }.toSet() }.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }
        }
        val loadedIds = st.items.mapNotNull { (it as? MonItem.Live)?.card?.id }
        if (selecting && !allMatching && st.total > selected.size && loadedIds.isNotEmpty() && selected.containsAll(loadedIds)) {
            item(key = "all") {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.danger.copy(alpha = 0.08f))
                        .border(1.dp, c.danger.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .pressable { allMatching = true }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.ListChecks, null, tint = c.danger, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("تحديد كل النتائج (${Fmt.int(st.total)})", style = Theme.t.bodyStrong, color = c.danger)
                }
            }
        }
        paged(st, pager::more, pager::retry, if (tab == "wrong") Lucide.ShieldCheck else Lucide.Activity, "لا توجد نتائج", key = { it.key }) { item ->
            when (item) {
                is MonItem.Live -> LiveCard(
                    item.card, ended = tab == "ended",
                    selecting = selecting, selected = allMatching || item.card.id in selected,
                    onClick = {
                        when {
                            allMatching -> { allMatching = false; selected = loadedIds.toSet() - item.card.id }
                            selecting -> selected = if (item.card.id in selected) selected - item.card.id else selected + item.card.id
                            else -> nav.navigate(CardR(item.card.id))
                        }
                    },
                    onLongClick = if (tab == "ended" && canDelete && !allMatching) ({ selected = selected + item.card.id }) else null,
                )
                is MonItem.Wrong -> WrongCard(
                    item.log, canBlock = meta?.can?.block == true,
                    onOpen = item.log.cardId?.let { id -> { nav.navigate(CardR(id)) } },
                    onBlock = { block = item.log.mac },
                )
            }
        }
    }

    if (filters) MonitorFilters(tab, f, meta, onDismiss = { filters = false }) { k, v -> pager.filter(k, v) }

    if (confirm) {
        Confirm("حذف ${Fmt.int(count)} كرت منتهٍ؟", confirm = "حذف", danger = true, onDismiss = { confirm = false }) {
            confirm = false
            val ids = selected.toList()
            val matching = allMatching
            val scope = TabFilters.getValue("ended").plus("q").associateWith { f[it] }.filterValues { it != null && it.toString().isNotBlank() }
            run.run(onDone = { r -> clear(); r.jobId?.let { nav.navigate(JobR(it)) } ?: pager.refresh() }) {
                if (matching) app.repo.monitorDeleteMatching(scope) else app.repo.monitorDelete(ids)
            }
        }
    }

    block?.let { mac ->
        var reason by rememberSaveable(mac) { mutableStateOf("") }
        Sheet("حظر $mac", onDismiss = { block = null }) {
            Field(reason, { reason = it }, "السبب", icon = Lucide.FileText)
            Spacer(Modifier.height(16.dp))
            Button("حظر", {
                run.run(onDone = { block = null; pager.refresh() }) { app.repo.block(mac, reason.trim()) }
            }, Modifier.fillMaxWidth(), icon = Lucide.Ban, tone = Tone.Danger, loading = run.busy != null)
        }
    }
}

/** نبض المراقبة: أرقام اللحظة في شريط واحد */
@Composable
private fun Pulse(meta: MonitorPage?) {
    val c = Theme.c
    val k = meta?.counts
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PulseCell(k?.online, "متصلة الآن", c.success, Modifier.weight(1f), live = true)
        PulseCell(k?.active, "نشطة", c.primary, Modifier.weight(1f))
        PulseCell(k?.ended, "منتهية", c.warning, Modifier.weight(1f))
        PulseCell(k?.wrong, "خاطئة", c.danger, Modifier.weight(1f))
    }
}

@Composable
private fun PulseCell(value: Int?, label: String, color: Color, modifier: Modifier, live: Boolean = false) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(color.copy(alpha = 0.10f)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value?.let { Fmt.int(it) } ?: "—", style = Theme.t.number, color = color)
            if (live && (value ?: 0) > 0) {
                Spacer(Modifier.width(6.dp))
                StatusDot(color, pulse = true, size = 6.dp)
            }
        }
        Text(label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LiveCard(card: MonitorCard, ended: Boolean, selecting: Boolean, selected: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)?) {
    val c = Theme.c
    val haptic = LocalHapticFeedback.current
    val color = hex(card.color)
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) c.danger.copy(alpha = 0.10f) else c.surface)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) c.danger else c.stroke, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick?.let { l -> { haptic.performHapticFeedback(HapticFeedbackType.LongPress); l() } })
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selecting) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape).background(if (selected) c.danger else Color.Transparent).border(1.5.dp, if (selected) c.danger else c.strokeStrong, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (selected) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                Spacer(Modifier.width(10.dp))
            }
            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(card.username, style = Theme.t.mono.copy(fontSize = 16.sp, textDirection = TextDirection.Ltr), color = c.text, maxLines = 1)
                Text(
                    listOfNotNull(card.category.takeIf { it.isNotBlank() }, card.device ?: card.lastMac, card.router).joinToString(" · "),
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                when {
                    ended -> {
                        Tag(if (card.status == "depleted") "مستنفد" else "منتهي", if (card.status == "depleted") c.warning else c.danger)
                        Spacer(Modifier.height(4.dp))
                        Text(Fmt.ago(card.endedAt ?: card.lastLogin), style = Theme.t.caption, color = c.textFaint)
                    }
                    card.online -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(c.success, pulse = true, size = 6.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("متصل", style = Theme.t.label, color = c.success)
                        }
                        card.untilExpiry?.let { Text(Fmt.duration(it), style = Theme.t.caption, color = c.textFaint) }
                    }
                    else -> {
                        Text(card.untilExpiry?.let { Fmt.duration(it) } ?: Fmt.ago(card.lastLogin), style = Theme.t.label, color = c.text)
                        Text(if (card.untilExpiry != null) "متبقٍ" else "آخر دخول", style = Theme.t.caption, color = c.textFaint)
                    }
                }
            }
        }
        val time = card.timeLimit
        val data = card.dataLimit
        if (!ended && (time != null || data != null)) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (time != null) Usage("الوقت", card.usedSeconds.toFloat() / time, Fmt.duration(card.timeLeft ?: (time - card.usedSeconds).coerceAtLeast(0)), c.primary, Modifier.weight(1f))
                if (data != null) Usage("البيانات", card.usedBytes.toFloat() / data, Fmt.bytes(card.dataLeft ?: (data - card.usedBytes).coerceAtLeast(0)), c.accent, Modifier.weight(1f))
            }
        } else if (ended) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tag(Fmt.duration(card.usedSeconds), c.textDim, icon = Lucide.Clock)
                Tag(Fmt.bytes(card.usedBytes), c.textDim, icon = Lucide.Database)
                card.distributor?.let { Tag(it, c.textDim, icon = Lucide.Store) }
            }
        }
    }
}

@Composable
private fun Usage(label: String, fraction: Float, left: String, color: Color, modifier: Modifier) {
    val c = Theme.c
    val f = fraction.coerceIn(0f, 1f)
    val tint = when {
        f >= 0.9f -> c.danger
        f >= 0.7f -> c.warning
        else -> color
    }
    Column(modifier) {
        Row {
            Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(1f))
            Text(left, style = Theme.t.caption, color = c.textDim)
        }
        Spacer(Modifier.height(4.dp))
        Meter(f, color = tint, height = 5.dp)
    }
}

@Composable
private fun WrongCard(log: WrongLogin, canBlock: Boolean, onOpen: (() -> Unit)?, onBlock: () -> Unit) {
    val c = Theme.c
    val tint = if (log.reason == "wrong_password") c.warning else c.danger
    Glass(Modifier.fillMaxWidth(), onClick = onOpen, shape = RoundedCornerShape(20.dp), padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(if (log.reason == "wrong_password") Lucide.KeyRound else Lucide.CircleX, null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(log.login, style = Theme.t.mono.copy(fontSize = 16.sp, textDirection = TextDirection.Ltr), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(WrongReasons[log.reason] ?: log.reason, log.router).joinToString(" · "),
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (canBlock && !log.mac.isNullOrBlank() && !log.macBlocked) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.danger.copy(alpha = 0.10f)).pressable(onClick = onBlock), contentAlignment = Alignment.Center) {
                    Icon(Lucide.Ban, "حظر", tint = c.danger, modifier = Modifier.size(17.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tag(Fmt.ago(log.createdAt), c.textDim, icon = Lucide.Clock)
            (log.device ?: log.mac)?.let { Tag(it, c.info, icon = Lucide.Smartphone) }
            if (log.macAttempts > 1) Tag("${Fmt.int(log.macAttempts)} محاولة", c.warning)
            if (log.macBlocked) Tag("محظور", c.danger, icon = Lucide.ShieldBan)
            log.cardUsername?.takeIf { it != log.login }?.let { Tag(it, c.primary, icon = Lucide.Ticket) }
        }
    }
}

@Composable
private fun MonitorFilters(tab: String, f: Params, meta: MonitorPage?, onDismiss: () -> Unit, onSet: (String, Any?) -> Unit) {
    val categories = meta?.categories.orEmpty()
    val routers = meta?.routers.orEmpty()
    Sheet("تصفية", onDismiss) {
        if (tab != "wrong") {
            Picker("الفئة", categories, categories.firstOrNull { it.id == f.l("category") }, IdName::name, { onSet("category", it.id) }, icon = Lucide.Layers, allowNone = "الكل", onNone = { onSet("category", null) })
            Spacer(Modifier.height(14.dp))
        }
        when (tab) {
            "active" -> ChoiceRow("الاتصال", listOf("", "yes", "no"), f.s("online"), { when (it) { "yes" -> "متصلة"; "no" -> "غير متصلة"; else -> "الكل" } }, { onSet("online", it.ifBlank { null }) })
            "ended" -> ChoiceRow("الحالة", listOf("", "expired", "depleted"), f.s("status"), { when (it) { "expired" -> "منتهية الصلاحية"; "depleted" -> "مستنفدة"; else -> "الكل" } }, { onSet("status", it.ifBlank { null }) })
            "wrong" -> {
                ChoiceRow("السبب", listOf("", "not_found", "wrong_password"), f.s("reason"), { WrongReasons[it] ?: "الكل" }, { onSet("reason", it.ifBlank { null }) })
                if (routers.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Picker("الجهاز", routers, routers.firstOrNull { it.id == f.l("router") }, IdName::name, { onSet("router", it.id) }, icon = Lucide.Router, allowNone = "الكل", onNone = { onSet("router", null) })
                }
            }
        }
        if (tab != "active") {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField(f.s("from"), { onSet("from", it.ifBlank { null }) }, "من", Modifier.weight(1f), clearable = true)
                DateField(f.s("to"), { onSet("to", it.ifBlank { null }) }, "إلى", Modifier.weight(1f), clearable = true)
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("تم", onDismiss, Modifier.weight(1f), icon = Lucide.Check)
            Button("مسح", { TabFilters[tab].orEmpty().filter { it != "sort" }.forEach { onSet(it, null) } }, Modifier.weight(1f), icon = Lucide.X, tone = Tone.Neutral)
        }
    }
}

// ---------------------------------------------------------------------
// الدفعات
// ---------------------------------------------------------------------

@Composable
fun BatchesScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val pager = rememberPager("batches") { page, _ ->
        val r = app.repo.batches(page)
        PageResult(r.items, r.hasMore, r.total)
    }
    val st by pager.state.collectAsState()
    Screen(
        "الدفعات", subtitle = if (st.total > 0) "${Fmt.int(st.total)} دفعة" else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = { if (s.can("cards.generate")) RoundIcon(Lucide.WandSparkles, { nav.navigate(GenerateR()) }, tint = Theme.c.primary) },
    ) {
        paged(st, pager::more, pager::retry, Lucide.Boxes, "لا توجد دفعات", key = { it.id }) { b ->
            BatchCard(b) { nav.navigate(CardsR(batch = b.id, title = b.name)) }
        }
    }
}

@Composable
private fun BatchCard(b: Batch, onClick: () -> Unit) {
    val c = Theme.c
    val color = hex(b.color)
    val fraction = if (b.cards > 0) b.available.toFloat() / b.cards else 0f
    Glass(Modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(22.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RingGauge(fraction, size = 54.dp, thickness = 5.dp, color = color) {
                Icon(Lucide.Boxes, null, tint = color, modifier = Modifier.size(20.dp).align(Alignment.Center))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(b.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tag(b.category, color)
                    if (b.source.isNotBlank() && b.source != "generated") Tag("مستوردة", c.info)
                    Text(listOfNotNull(b.employee, b.createdAt?.let { Fmt.date(it) }).joinToString(" · "), style = Theme.t.caption, color = c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(Fmt.int(b.available), style = Theme.t.number, color = c.text)
                Text("من ${Fmt.int(b.cards)}", style = Theme.t.caption, color = c.textFaint)
            }
        }
    }
}

// ---------------------------------------------------------------------
// الفئات
// ---------------------------------------------------------------------

@Composable
fun CategoriesScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val (state, loader) = rememberLoader("categories") { app.repo.categories().items }
    val load by state
    val canGenerate = s.can("cards.generate")
    val canCards = s.can("cards.view")
    Screen("الفئات", subtitle = load.data?.let { "${Fmt.int(it.size)} فئة" }, refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 170.dp) { list ->
            if (list.isEmpty()) item(key = "empty") { EmptyState(Lucide.Layers, "لا توجد فئات") }
            else item(key = "grid") {
                Grid(list, columns = 2) { cat, m ->
                    CategoryCard(
                        cat, m,
                        onOpen = if (canCards) ({ nav.navigate(CardsR(category = cat.id, title = cat.name)) }) else null,
                        onGenerate = if (canGenerate && cat.active) ({ nav.navigate(GenerateR(cat.id)) }) else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(cat: Category, modifier: Modifier, onOpen: (() -> Unit)?, onGenerate: (() -> Unit)?) {
    val color = hex(cat.color)
    val shape = RoundedCornerShape(22.dp)
    val alpha = if (cat.active) 1f else 0.55f
    Box(
        modifier
            .height(178.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(color.copy(alpha = alpha), lerp(color, Color.Black, 0.55f).copy(alpha = alpha))))
            .then(if (onOpen != null) Modifier.pressable(onClick = onOpen) else Modifier)
            .padding(14.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.Top) {
                Text(cat.name, style = Theme.t.heading, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (onGenerate != null) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).pressable(onClick = onGenerate), contentAlignment = Alignment.Center) {
                        Icon(Lucide.WandSparkles, "توليد", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(Fmt.num(cat.price), style = Theme.t.number, color = Color.White)
            Spacer(Modifier.weight(1f))
            val limits = listOfNotNull(
                cat.timeLimit?.let { Fmt.span(it) },
                cat.dataLimit?.let { Fmt.bytes(it) },
                cat.validity?.let { "صلاحية ${Fmt.span(it)}" },
                cat.rate?.takeIf { it.isNotBlank() },
            )
            if (limits.isNotEmpty()) Text(limits.joinToString(" · "), style = Theme.t.caption, color = Color.White.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("متاح ${Fmt.int(cat.available)}", style = Theme.t.label, color = Color.White)
                if (!cat.active) {
                    Spacer(Modifier.width(6.dp))
                    Text("· متوقفة", style = Theme.t.label, color = Color.White.copy(alpha = 0.8f))
                }
            }
        }
    }
}
