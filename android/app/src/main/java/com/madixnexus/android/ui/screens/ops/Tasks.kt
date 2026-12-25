package com.madixnexus.android.ui.screens.ops

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Launch
import com.madixnexus.android.core.amountInput
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.StockItem
import com.madixnexus.android.data.Task
import com.madixnexus.android.data.TaskDetail
import com.madixnexus.android.data.TaskPart
import com.madixnexus.android.data.TaskStats
import com.madixnexus.android.data.TasksPage
import com.madixnexus.android.data.VisitReport
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.Params
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.InfoCard
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RemotePhoto
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.StatPill
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.l
import com.madixnexus.android.ui.nav.FieldR
import com.madixnexus.android.ui.nav.FieldTaskR
import com.madixnexus.android.ui.nav.RouterR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.nav.TaskFormR
import com.madixnexus.android.ui.nav.TaskR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val TaskStates = listOf("open" to "المفتوحة", "done" to "المنتهية", "cancelled" to "الملغاة", "all" to "الكل")
private val TaskFilters = listOf("type", "assignee")

/** أيقونة نوع المهمة */
internal fun taskIcon(type: String): ImageVector = when (type) {
    "install" -> Lucide.HardHat
    "repair" -> Lucide.Wrench
    "maintenance" -> Lucide.Hammer
    else -> Lucide.ListTodo
}

internal fun isOpen(t: Task) = t.status == "new" || t.status == "in_progress"

/** موعد المهمة بصيغة قريبة: اليوم، غداً، أمس، أو التاريخ */
internal fun dueText(due: String?): String {
    val d = runCatching { LocalDate.parse(due?.take(10)) }.getOrNull() ?: return Fmt.date(due)
    val today = Fmt.today()
    return when (d) {
        today -> "اليوم"
        today.plusDays(1) -> "غداً"
        today.minusDays(1) -> "أمس"
        else -> Fmt.date(due)
    }
}

/** أين تُنفَّذ المهمة: البرج، الجهاز، المشترك، وصف المكان */
private fun whereText(t: Task): String = listOfNotNull(
    t.site, t.router?.let { "جهاز $it" }, t.subscriber?.let { "المشترك $it" }, t.location,
).filter { it.isNotBlank() }.dots()

// ---------------------------------------------------------------------
// قائمة المهام
// ---------------------------------------------------------------------

/** مهام الصيانة: أرقام سريعة تصفّي القائمة، والحالات والبحث، وتصفية بالنوع والفنّي */
@Composable
fun TasksScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val pager = rememberPager("tasks", mapOf("state" to "open")) { page, f ->
        val r = app.repo.tasks(page, f)
        PageResult(r.items, r.hasMore, r.total, if (page == 1) r else null)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val meta = st.extra as? TasksPage
    val state = f.s("state").ifBlank { "open" }
    val session by app.session.state.collectAsState()
    val field by app.field.state.collectAsState()
    var filters by rememberSaveable { mutableStateOf(false) }
    RefreshOnReturn { pager.refresh(silent = true) }

    Screen(
        if (meta?.all == false) "مهامي" else "مهام الصيانة",
        subtitle = if (st.total > 0) "${Fmt.int(st.total)} مهمة" else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = {
            if (canField(session)) RoundIcon(Lucide.MapPinCheck, { nav.navigate(FieldR) }, badge = field.visits.size, label = "الفني الميداني")
            RoundIcon(Lucide.SlidersHorizontal, { filters = true }, badge = TaskFilters.count { f.s(it).isNotBlank() })
            if (meta?.can?.manage == true) RoundIcon(Lucide.Plus, { nav.navigate(TaskFormR()) }, tint = c.primary)
        },
        spacing = 0.dp,
    ) {
        meta?.let { m ->
            item(key = "stats") {
                TaskStatsRow(m.stats, state, Modifier.padding(bottom = 12.dp)) { k -> pager.filter("state", if (state == k) "open" else k) }
            }
        }
        item(key = "states") { FilterChips(TaskStates, state, { pager.filter("state", it) }, Modifier.padding(bottom = 10.dp)) }
        item(key = "search") { SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }, Modifier.padding(bottom = 12.dp)) }
        paged(st, pager::more, pager::retry, Lucide.Wrench, if (state == "open") "لا توجد مهام مفتوحة" else "لا توجد مهام", key = { it.id }) { t ->
            TaskItem(t, Modifier.padding(bottom = 10.dp)) { nav.navigate(TaskR(t.id)) }
        }
    }

    if (filters) TaskFiltersSheet(f, meta, { filters = false }) { k, v -> pager.filter(k, v) }
}

/** أرقام المهام؛ كل رقم يصفّي القائمة بحالته، ولمسة ثانية تعيد المفتوحة */
@Composable
private fun TaskStatsRow(st: TaskStats, state: String, modifier: Modifier, onPick: (String) -> Unit) {
    val c = Theme.c
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatPill(Lucide.ListTodo, Fmt.int(st.new), "جديدة", c.info, state == "new", Modifier.weight(1f)) { onPick("new") }
        StatPill(Lucide.CirclePlay, Fmt.int(st.progress), "قيد التنفيذ", c.warning, state == "progress", Modifier.weight(1f)) { onPick("progress") }
        StatPill(Lucide.CalendarClock, Fmt.int(st.late), "متأخرة", if (st.late > 0) c.danger else c.textDim, state == "late", Modifier.weight(1f)) { onPick("late") }
        StatPill(Lucide.CircleCheck, Fmt.int(st.done), "هذا الشهر", c.success, state == "done", Modifier.weight(1f)) { onPick("done") }
    }
}

/** [pending] زيارات لها على هذا الجهاز لم تصل الخادم */
@Composable
internal fun TaskItem(t: Task, modifier: Modifier, pending: Int = 0, onClick: () -> Unit) {
    val c = Theme.c
    val status = Status.task(c, t.status)
    val open = isOpen(t)
    val accent = when {
        !open -> Color.Transparent
        t.priority == "urgent" -> c.danger
        t.priority == "high" -> c.warning
        else -> Color.Transparent
    }
    val where = whereText(t)
    Glass(
        modifier.fillMaxWidth().alpha(if (t.status == "cancelled") 0.6f else 1f),
        onClick = onClick, shape = RoundedCornerShape(20.dp), padding = PaddingValues(0.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(accent))
            Row(Modifier.weight(1f).padding(start = 10.dp, end = 14.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = Alignment.Top) {
                IconOrb(taskIcon(t.type), status.color)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(t.title, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text("#${t.id}", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.padding(top = 3.dp))
                    }
                    if (where.isNotEmpty()) {
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Lucide.MapPin, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(where, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    Chips {
                        Tag(status.label, status.color)
                        if (open && t.priority != "normal") Status.priority(c, t.priority).let { Tag(it.label, it.color) }
                        if (t.dueOn != null && t.status != "cancelled") Tag(dueText(t.dueOn), if (t.late) c.danger else c.textDim, icon = Lucide.CalendarClock)
                        Tag(t.assignee ?: "غير مسندة", if (t.assignee != null) c.textDim else c.textFaint, icon = Lucide.UserRoundCheck)
                        if (t.parts > 0) Tag("${Fmt.int(t.parts)} قطعة", c.textDim, icon = Lucide.Package)
                        if (pending > 0) Tag("${visitCount(pending)} بانتظار المزامنة", c.warning, icon = Lucide.CloudUpload)
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskFiltersSheet(f: Params, meta: TasksPage?, onDismiss: () -> Unit, onSet: (String, Any?) -> Unit) {
    val types = meta?.types.orEmpty()
    Sheet("تصفية", onDismiss) {
        Picker("النوع", types, types.firstOrNull { it.key == f.s("type") }, KeyLabel::label, { onSet("type", it.key) }, icon = Lucide.ListFilter, allowNone = "الكل", onNone = { onSet("type", null) })
        if (meta?.all == true) {
            Spacer(Modifier.height(12.dp))
            val people = listOf(IdName(-1, "غير مسندة")) + meta.employees
            Picker("الفنّي", people, people.firstOrNull { it.id == f.l("assignee") }, IdName::name, { onSet("assignee", it.id) }, icon = Lucide.UserRoundCheck, allowNone = "الكل", onNone = { onSet("assignee", null) })
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("تم", onDismiss, Modifier.weight(1f), icon = Lucide.Check)
            Button("مسح", { TaskFilters.forEach { onSet(it, null) } }, Modifier.weight(1f), icon = Lucide.X, tone = Tone.Neutral)
        }
    }
}

// ---------------------------------------------------------------------
// تفاصيل المهمة
// ---------------------------------------------------------------------

/** تفاصيل المهمة: الحالة وإجراءاتها، الأشخاص والمكان، القطع المصروفة من المخزون، والسجل */
@Composable
fun TaskScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val (state, loader) = rememberLoader("task:$id") { app.repo.task(id) }
    val load by state
    val currency = s.network?.currency ?: "₪"
    var sheet by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<String?>(null) }
    var giveBack by remember { mutableStateOf<TaskPart?>(null) }
    RefreshOnReturn { loader.refresh(silent = true) }

    fun status(to: String, result: String = "", after: () -> Unit = {}) {
        run.run(to, onDone = { after(); loader.refresh(silent = true) }) { app.repo.taskStatus(id, to, result) }
    }

    Screen(
        load.data?.task?.title ?: "المهمة",
        subtitle = load.data?.let { d -> "#${d.task.id} · " + (d.types.firstOrNull { it.key == d.task.type }?.label ?: d.task.type) },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.can?.manage == true) RoundIcon(Lucide.Pencil, { nav.navigate(TaskFormR(id)) }) },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 120.dp) { d ->
            val t = d.task
            val open = isOpen(t)
            item(key = "head") { TaskHead(t) }
            if (d.can.work) {
                item(key = "flow") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (open) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (t.status == "new") Button("بدء التنفيذ", { status("in_progress") }, Modifier.weight(1f), icon = Lucide.CirclePlay, loading = run.isBusy("in_progress"))
                                Button("إنهاء المهمة", { sheet = "done" }, Modifier.weight(1f), icon = Lucide.CircleCheck, tone = Tone.Success)
                            }
                            if (s.has("field")) Button("تسجيل زيارة", { nav.navigate(FieldTaskR(id)) }, Modifier.fillMaxWidth(), icon = Lucide.MapPinCheck, tone = Tone.Neutral, height = 48.dp)
                            if (d.can.manage) Button("إلغاء المهمة", { confirm = "cancel" }, Modifier.fillMaxWidth(), icon = Lucide.CircleStop, tone = Tone.Danger, loading = run.isBusy("cancelled"), height = 48.dp)
                        } else {
                            Button("إعادة فتح", { status("new") }, Modifier.fillMaxWidth(), icon = Lucide.RotateCcw, tone = Tone.Neutral, loading = run.isBusy("new"))
                        }
                    }
                }
            }
            item(key = "people") { TaskPeople(t, s.can("subscribers.view"), s.can("routers.view"), onSubscriber = { nav.navigate(SubscriberR(it)) }, onRouter = { nav.navigate(RouterR(it)) }) }
            item(key = "times") {
                InfoCard(
                    listOf(
                        "الموعد" to t.dueOn?.let { Fmt.date(it) + if (t.late) " · متأخرة" else "" },
                        "بدأت" to t.startedAt?.let { Fmt.dateTime(it) },
                        "انتهت" to t.doneAt?.let { Fmt.dateTime(it) },
                        "أنشأها" to listOfNotNull(t.creator, Fmt.dateTime(t.createdAt)).dots(),
                    ).filter { !it.second.isNullOrBlank() },
                )
            }
            t.description?.trim()?.takeIf { it.isNotEmpty() }?.let { text ->
                item(key = "desc") {
                    Glass(Modifier.fillMaxWidth()) {
                        Text("التفاصيل", style = Theme.t.label, color = c.textDim)
                        Spacer(Modifier.height(6.dp))
                        Text(text, style = Theme.t.body, color = c.text)
                    }
                }
            }
            t.result?.trim()?.takeIf { it.isNotEmpty() }?.let { text ->
                item(key = "result") {
                    Glass(Modifier.fillMaxWidth(), tint = c.success) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Lucide.CircleCheck, null, tint = c.success, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("النتيجة", style = Theme.t.label, color = c.success)
                                Spacer(Modifier.height(4.dp))
                                Text(text, style = Theme.t.body, color = c.text)
                            }
                        }
                    }
                }
            }
            if (d.reports.isNotEmpty()) {
                item(key = "visits-title") { SectionTitle("الزيارات الميدانية") { Tag(Fmt.int(d.reports.size), c.primary) } }
                item(key = "visits") { VisitReports(id, d.reports) }
            }
            item(key = "parts-title") {
                val cost = d.parts.sumOf { it.qty * (it.unitCost ?: 0.0) }
                SectionTitle("القطع المصروفة") { if (cost > 0) Tag(Fmt.money(cost, currency), c.info) }
            }
            item(key = "parts") { PartsCard(d, open, onGive = { sheet = "part" }, onReturn = { giveBack = it }) }
            if (d.history.isNotEmpty()) {
                item(key = "history-title") { SectionTitle("السجل") }
                item(key = "history") { HistoryCard(d) }
            }
            if (d.can.manage) {
                item(key = "delete") {
                    Button("حذف المهمة", { confirm = "delete" }, Modifier.fillMaxWidth(), icon = Lucide.Trash2, tone = Tone.Danger, loading = run.isBusy("delete"), height = 48.dp)
                }
            }
        }
    }

    val d = load.data
    if (sheet == "done" && d != null) DoneSheet(run.isBusy("done"), { sheet = null }) { result -> status("done", result) { sheet = null } }
    if (sheet == "part" && d != null) {
        PartSheet(d.items, run.isBusy("part"), run.err("qty"), { sheet = null }) { item, qty ->
            run.run("part", onDone = { sheet = null; loader.refresh(silent = true) }) { app.repo.taskAddPart(id, item.id, qty) }
        }
    }
    giveBack?.let { p ->
        Confirm("إرجاع ${p.name} إلى المخزون؟", "${Fmt.num(p.qty)} ${unitLabel(p.unit)}", confirm = "إرجاع", icon = Lucide.Undo2, onDismiss = { giveBack = null }) {
            giveBack = null
            run.run("return", onDone = { loader.refresh(silent = true) }) { app.repo.taskRemovePart(id, p.id) }
        }
    }
    when (confirm) {
        "cancel" -> Confirm("إلغاء المهمة ${Fmt.id(id)}؟", confirm = "إلغاء المهمة", danger = true, onDismiss = { confirm = null }) {
            confirm = null
            status("cancelled")
        }
        "delete" -> Confirm("حذف المهمة ${Fmt.id(id)} نهائياً؟", "القطع المصروفة لها تعود إلى المخزون.", confirm = "حذف", danger = true, onDismiss = { confirm = null }) {
            confirm = null
            run.run("delete", onDone = { nav.popBackStack() }) { app.repo.taskDelete(id) }
        }
    }
}

@Composable
private fun TaskHead(t: Task) {
    val c = Theme.c
    val status = Status.task(c, t.status)
    Glass(Modifier.fillMaxWidth(), tint = status.color) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(taskIcon(t.type), status.color, size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(status.label, style = Theme.t.title, color = status.color)
                val time = when (t.status) {
                    "done" -> t.doneAt?.let { "انتهت ${Fmt.ago(it)}" }
                    "in_progress" -> t.startedAt?.let { "بدأت ${Fmt.ago(it)}" }
                    else -> t.createdAt?.let { "أُنشئت ${Fmt.ago(it)}" }
                }
                if (time != null) Text(time, style = Theme.t.caption, color = c.textDim)
            }
        }
        val prio = Status.priority(c, t.priority)
        val chips = t.priority != "normal" || t.dueOn != null || t.parts > 0
        if (chips) {
            Spacer(Modifier.height(12.dp))
            Chips {
                if (t.priority != "normal") Tag(prio.label, prio.color, icon = Lucide.Flame)
                if (t.dueOn != null && t.status != "cancelled") Tag(dueText(t.dueOn) + if (t.late) " · متأخرة" else "", if (t.late) c.danger else c.textDim, icon = Lucide.CalendarClock)
                if (t.parts > 0) Tag("${Fmt.int(t.parts)} قطعة", c.info, icon = Lucide.Package)
            }
        }
    }
}

/** الفنّي (إلا إن كان صاحب الهاتف نفسه) والمشترك والجهاز والمكان، مع الاتصال والخريطة */
@Composable
internal fun TaskPeople(t: Task, canSub: Boolean, canRouter: Boolean, tech: Boolean = true, onSubscriber: (Long) -> Unit, onRouter: (Long) -> Unit) {
    val c = Theme.c
    val ctx = LocalContext.current
    val techPhone = t.assigneePhone?.takeIf { it.isNotBlank() }
    val subPhone = t.subscriberPhone?.takeIf { it.isNotBlank() }
    val rows = buildList<@Composable () -> Unit> {
        if (tech) add {
            Party(
                Lucide.UserRoundCheck, c.primary, "الفنّي", t.assignee ?: "غير مسندة", techPhone,
                dim = t.assignee == null,
                trailing = if (techPhone != null) ({ RoundIcon(Lucide.Phone, { Launch.dial(ctx, techPhone) }, tint = c.success, size = 38.dp) }) else null,
            )
        }
        if (t.subscriber != null) add {
            Party(
                Lucide.User, c.violet, "المشترك", t.subscriber, listOfNotNull(t.subscriberUsername, subPhone).dots().ifBlank { null },
                onClick = t.subscriberId?.takeIf { canSub }?.let { sid -> { onSubscriber(sid) } },
                trailing = if (subPhone != null) ({ RoundIcon(Lucide.Phone, { Launch.dial(ctx, subPhone) }, tint = c.success, size = 38.dp) }) else null,
            )
        }
        if (t.router != null) add {
            Party(Lucide.Router, c.info, "جهاز MikroTik", t.router, null, onClick = t.routerId?.takeIf { canRouter }?.let { rid -> { onRouter(rid) } })
        }
        val lat = t.lat
        val lng = t.lng
        val url = t.mapUrl?.takeIf { it.isNotBlank() }
        val map: (() -> Unit)? = when {
            lat != null && lng != null -> ({ Launch.map(ctx, lat, lng, t.site ?: t.title) })
            url != null -> ({ Launch.web(ctx, url) })
            else -> null
        }
        if (t.site != null || !t.location.isNullOrBlank() || map != null) add {
            Party(
                Lucide.MapPin, c.accent, if (t.site != null) "البرج أو الموقع" else "المكان",
                t.site ?: t.location?.ifBlank { null } ?: "على الخريطة", if (t.site != null) t.location else null,
                trailing = if (map != null) ({ RoundIcon(Lucide.Map, map, tint = c.accent, size = 38.dp, label = "الخريطة") }) else null,
            )
        }
    }
    if (rows.isEmpty()) return
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
        rows.forEachIndexed { i, row ->
            row()
            if (i < rows.lastIndex) Hairline()
        }
    }
}

@Composable
private fun Party(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    foot: String?,
    dim: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = Theme.c
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconOrb(icon, tint, size = 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = Theme.t.caption, color = c.textDim)
            Text(value, style = Theme.t.bodyStrong, color = if (dim) c.textFaint else c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!foot.isNullOrBlank()) Text(foot, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (onClick != null) {
            Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
        }
    }
}

/** ما سجّله الفنيون من الموقع: الملاحظة والقطعة والصورة، الأحدث أولاً */
@Composable
private fun VisitReports(task: Long, reports: List<VisitReport>) {
    val app = LocalApp.current
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
        reports.forEachIndexed { i, r ->
            if (i > 0) Hairline()
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconOrb(Lucide.MapPinCheck, c.accent, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.by ?: "موظف محذوف", style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Fmt.ago(r.createdAt), style = Theme.t.caption, color = c.textDim)
                    }
                }
                if (r.note.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(r.note, style = Theme.t.body, color = c.text)
                }
                r.item?.let {
                    Spacer(Modifier.height(10.dp))
                    PartLine(it, "${Fmt.num(r.qty)} ${unitLabel(r.unit)}")
                }
                if (r.photo) {
                    Spacer(Modifier.height(10.dp))
                    RemotePhoto("$task/${r.id}", "visit-$task-${r.id}.jpg", Modifier.fillMaxWidth().height(180.dp)) { app.repo.fieldPhoto(task, r.id).bytes }
                }
            }
        }
    }
}

@Composable
private fun PartsCard(d: TaskDetail, open: Boolean, onGive: () -> Unit, onReturn: (TaskPart) -> Unit) {
    val c = Theme.c
    val work = d.can.work
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (d.parts.isNotEmpty()) {
            Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                d.parts.forEachIndexed { i, p ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconOrb(Lucide.PackageMinus, c.info, size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull("${Fmt.num(p.qty)} ${unitLabel(p.unit)}", p.by, Fmt.ago(p.createdAt)).dots(),
                                style = Theme.t.caption, color = c.textDim, maxLines = 1,
                            )
                        }
                        if (work) RoundIcon(Lucide.Undo2, { onReturn(p) }, tint = c.textDim, size = 34.dp)
                    }
                    if (i < d.parts.lastIndex) Hairline()
                }
            }
        } else if (!(work && open)) {
            Glass(Modifier.fillMaxWidth()) { Text("لم تُصرف قطع", style = Theme.t.body, color = c.textDim) }
        }
        if (work && open) {
            Button(
                if (d.items.isEmpty()) "لا أصناف متوفرة في المخزون" else "صرف من المخزون", onGive, Modifier.fillMaxWidth(),
                icon = Lucide.PackageMinus, tone = Tone.Neutral, enabled = d.items.isNotEmpty(), height = 48.dp,
            )
        }
    }
}

@Composable
private fun HistoryCard(d: TaskDetail) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
        d.history.forEachIndexed { i, h ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Box(Modifier.width(18.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    if (i < d.history.lastIndex) Box(Modifier.padding(top = 18.dp).width(2.dp).fillMaxHeight().background(c.stroke))
                    Box(Modifier.padding(top = 13.dp).size(8.dp).clip(CircleShape).background(if (i == 0) c.primary else c.strokeStrong))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(h.summary, style = Theme.t.body, color = c.text)
                    Text(listOfNotNull(h.name, Fmt.ago(h.createdAt)).dots(), style = Theme.t.caption, color = c.textDim)
                }
            }
        }
    }
}

@Composable
private fun DoneSheet(busy: Boolean, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var result by rememberSaveable { mutableStateOf("") }
    Sheet("إنهاء المهمة", onDismiss) {
        Field(result, { result = it.take(500) }, "النتيجة", icon = Lucide.FileText, singleLine = false, minLines = 4)
        Spacer(Modifier.height(16.dp))
        Button("إنهاء", { onDone(result.trim()) }, Modifier.fillMaxWidth(), icon = Lucide.Check, tone = Tone.Success, loading = busy)
    }
}

@Composable
private fun PartSheet(items: List<StockItem>, busy: Boolean, error: String?, onDismiss: () -> Unit, onGive: (StockItem, String) -> Unit) {
    var picked by remember { mutableStateOf(items.firstOrNull()) }
    var qty by rememberSaveable { mutableStateOf("1") }
    val item = picked
    Sheet("صرف من المخزون", onDismiss) {
        Picker("الصنف", items, item, { dots(it.name, "${Fmt.num(it.quantity)} ${unitLabel(it.unit)}") }, { picked = it }, icon = Lucide.Package)
        Spacer(Modifier.height(12.dp))
        Field(
            qty, { qty = amountInput(it) }, "الكمية", icon = Lucide.Hash, keyboard = KeyboardType.Decimal, ltr = true, error = error,
            trailing = if (item != null) ({ Text(unitLabel(item.unit), style = Theme.t.label, color = Theme.c.textDim) }) else null,
        )
        Spacer(Modifier.height(16.dp))
        Button("صرف", { item?.let { onGive(it, qty.trim()) } }, Modifier.fillMaxWidth(), icon = Lucide.PackageMinus, loading = busy, enabled = item != null && qty.isNotBlank())
    }
}

// ---------------------------------------------------------------------
// إنشاء وتعديل
// ---------------------------------------------------------------------

/** إنشاء مهمة أو تعديلها؛ يمكن فتحها مسبقة التعبئة لجهاز أو برج أو مشترك */
@Composable
fun TaskFormScreen(id: Long?, router: Long? = null, site: Long? = null, subscriber: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    val (opts, optsLoader) = rememberLoader("task-options") { app.repo.taskOptions() }
    val o by opts
    val (detail, detailLoader) = rememberLoader("task-form:$id") { id?.let { app.repo.task(it) } }
    val d by detail

    var title by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("repair") }
    var priority by rememberSaveable { mutableStateOf("normal") }
    var assignee by rememberSaveable { mutableStateOf<Long?>(null) }
    var siteId by rememberSaveable { mutableStateOf(site) }
    var routerId by rememberSaveable { mutableStateOf(router) }
    var sub by rememberSaveable { mutableStateOf(subscriber.orEmpty()) }
    var location by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var due by rememberSaveable { mutableStateOf("") }
    var filled by rememberSaveable { mutableStateOf(id == null) }

    LaunchedEffect(d.data) {
        val t = d.data?.task ?: return@LaunchedEffect
        if (!filled) {
            title = t.title; type = t.type; priority = t.priority; assignee = t.assigneeId
            siteId = t.siteId; routerId = t.routerId; sub = t.subscriberUsername.orEmpty()
            location = t.location.orEmpty(); description = t.description.orEmpty(); due = t.dueOn.orEmpty()
            filled = true
        }
    }

    val m = o.data
    val types = m?.types.orEmpty()
    val priorities = m?.priorities.orEmpty()
    val employees = m?.employees.orEmpty()
    val sites = m?.sites.orEmpty()
    val routers = m?.routers.orEmpty()

    fun save() {
        val body = mapOf(
            "title" to title.trim(), "type" to type, "priority" to priority, "assignee_id" to assignee,
            "site_id" to siteId, "router_id" to routerId, "subscriber" to sub.trim(), "location" to location.trim(),
            "description" to description.trim(), "due_on" to due.ifBlank { null },
        )
        run.run("save", onDone = { r ->
            val newId = r.newId
            if (id == null && newId != null) nav.navigate(TaskR(newId)) { popUpTo<TaskFormR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.taskSave(id, body) }
    }

    Screen(
        if (id == null) "مهمة جديدة" else "تعديل المهمة ${Fmt.id(id)}",
        bottomBar = {
            ActionBar {
                Button(if (id == null) "إنشاء المهمة" else "حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"), enabled = filled && m != null)
            }
        },
    ) {
        when {
            m == null && o.error != null -> item(key = "err") { ErrorState(o.error ?: "", { optsLoader.refresh() }) }
            !filled && d.error != null -> item(key = "err") { ErrorState(d.error ?: "", { detailLoader.refresh() }) }
            m == null || !filled -> items(3) { Skeleton(height = 150.dp) }
            else -> {
                item(key = "main") {
                    Glass(Modifier.fillMaxWidth()) {
                        Field(title, { title = it.take(160) }, "عنوان المهمة", icon = Lucide.Type, error = run.err("title"))
                        Spacer(Modifier.height(14.dp))
                        TypeTiles(types, type) { type = it }
                        Spacer(Modifier.height(14.dp))
                        ChoiceRow("الأولوية", priorities.map { it.key }, priority, { k -> priorities.firstOrNull { it.key == k }?.label ?: k }, { priority = it }, color = { k -> Status.priority(c, k).color.takeIf { k != "normal" } })
                    }
                }
                item(key = "assign") {
                    Glass(Modifier.fillMaxWidth()) {
                        Picker("الفنّي", employees, employees.firstOrNull { it.id == assignee }, IdName::name, { assignee = it.id }, icon = Lucide.UserRoundCheck, error = run.err("assignee_id"), allowNone = "غير مسندة", onNone = { assignee = null })
                        Spacer(Modifier.height(12.dp))
                        DateField(due, { due = it }, "الموعد", icon = Lucide.CalendarClock, clearable = true, error = run.err("due_on"))
                    }
                }
                item(key = "place-title") { SectionTitle("المكان") }
                item(key = "place") {
                    Glass(Modifier.fillMaxWidth()) {
                        if (sites.isNotEmpty()) {
                            Picker("البرج أو الموقع", sites, sites.firstOrNull { it.id == siteId }, IdName::name, { siteId = it.id }, icon = Lucide.RadioTower, allowNone = "بدون", onNone = { siteId = null })
                            Spacer(Modifier.height(12.dp))
                        }
                        if (routers.isNotEmpty()) {
                            Picker("جهاز MikroTik", routers, routers.firstOrNull { it.id == routerId }, IdName::name, { routerId = it.id }, icon = Lucide.Router, allowNone = "بدون", onNone = { routerId = null })
                            Spacer(Modifier.height(12.dp))
                        }
                        SubscriberField(sub, { sub = it }, {}, error = run.err("subscriber"))
                        Spacer(Modifier.height(12.dp))
                        Field(location, { location = it.take(255) }, "وصف المكان", icon = Lucide.MapPin, error = run.err("location"))
                    }
                }
                item(key = "desc") {
                    Glass(Modifier.fillMaxWidth()) {
                        Field(description, { description = it.take(4000) }, "التفاصيل", icon = Lucide.FileText, singleLine = false, minLines = 4, error = run.err("description"))
                    }
                }
            }
        }
    }
}

/** اختيار نوع المهمة: أربع بلاطات بأيقوناتها */
@Composable
private fun TypeTiles(types: List<KeyLabel>, selected: String, onSelect: (String) -> Unit) {
    val c: Palette = Theme.c
    Column {
        Text("النوع", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            types.forEach { t ->
                val on = t.key == selected
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (on) c.primary.copy(alpha = 0.16f) else c.surfaceHigh)
                        .border(if (on) 1.5.dp else 1.dp, if (on) c.primary.copy(alpha = 0.7f) else c.stroke, shape)
                        .pressable { onSelect(t.key) }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(taskIcon(t.key), null, tint = if (on) c.primary else c.textDim, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(t.label, style = Theme.t.caption, color = if (on) c.primary else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
