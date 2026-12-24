package com.madixnexus.android.ui.screens.ops

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.net.ApiClient
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.OfflineException
import com.madixnexus.android.core.obj
import com.madixnexus.android.core.str
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.MetroModel
import com.madixnexus.android.data.OperationsData
import com.madixnexus.android.data.OpsCompare
import com.madixnexus.android.data.OpsFollow
import com.madixnexus.android.data.OpsOutage
import com.madixnexus.android.data.OpsReport
import com.madixnexus.android.data.RestoreCheck
import com.madixnexus.android.data.SubLookup
import com.madixnexus.android.ui.Every
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.DateTimeField
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.NoticeKind
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileRows
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.OutageR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.nav.TaskR
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.screens.cards.bytes
import com.madixnexus.android.ui.screens.network.matches
import com.madixnexus.android.ui.theme.Theme
import java.io.InterruptedIOException
import java.time.temporal.ChronoUnit

// ---------------------------------------------------------------------
// مركز المتابعة: الانقطاعات والبلاغات، متابعة التجديد، مقارنة الأبراج، واختبار الاستعادة، كما في الموقع.
// ---------------------------------------------------------------------

private val OpsIcons = mapOf(
    "incidents" to Lucide.Unplug,
    "renewals" to Lucide.CalendarClock,
    "compare" to Lucide.ChartColumn,
    "restore" to Lucide.Database,
)

/** أكثر عدد من الأبراج في المقارنة الواحدة (كما يقبله الخادم) */
private const val MaxSites = 8

/** حالة مهمة الصيانة واسمها كما في الموقع */
@Composable
private fun taskState(status: String?): Pair<String, Color>? {
    val c = Theme.c
    return when (status) {
        "new" -> "جديدة" to c.info
        "in_progress" -> "قيد التنفيذ" to c.warning
        "done" -> "منتهية" to c.success
        "cancelled" -> "ملغاة" to c.textDim
        else -> null
    }
}

@Composable
fun OperationsScreen(initial: String?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val run = rememberRunner()
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val loader = rememberParamLoader(
        "operations",
        mapOf("tab" to initial.orEmpty(), "from" to "", "to" to "", "sites" to emptyList<Long>()),
    ) { p ->
        app.repo.operations(p.s("tab"), p.s("from"), p.s("to"), (p["sites"] as? List<*>).orEmpty().filterIsInstance<Long>())
    }
    val load by loader.state.collectAsState()
    val params by loader.params.collectAsState()
    RefreshOnReturn { loader.refresh(silent = true) }
    val data = load.data
    // التبويب المطلوب يظهر مختاراً فوراً، ومحتواه بعد وصوله
    val want = params.s("tab").ifBlank { data?.tab.orEmpty() }

    var reporting by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf<Long?>(null) }
    // الفترة والأبراج كما في النموذج قبل «عرض»
    var from by remember { mutableStateOf("") }
    var to by remember { mutableStateOf("") }
    val picked = remember { mutableStateListOf<Long>() }
    LaunchedEffect(data) {
        val d = data ?: return@LaunchedEffect
        from = d.from
        to = d.to
        picked.clear()
        picked.addAll(d.selected)
    }

    fun apply() {
        val values = mapOf("from" to from, "to" to to, "sites" to picked.toList())
        if (params + values == params) loader.refresh() else loader.setAll(values)
    }

    // فحص استعادة بدأ للتو (من هنا أو من الموقع): تُحدَّث النتيجة حتى ينتهي
    val running = data?.tab == "restore" && data.checks.any { k ->
        k.finishedAt == null && (Fmt.parse(k.startedAt)?.let { ChronoUnit.MINUTES.between(it, Fmt.now()) < 45 } ?: false)
    }
    Every(10_000, enabled = running) { loader.refresh(silent = true) }

    fun verify() {
        run.run(
            "verify",
            onDone = { loader.refresh(silent = true) },
            onError = { e ->
                // انتهت مهلة الطلب والفحص ما زال يعمل على الخادم: تظهر نتيجته في السجل
                if (e is OfflineException && e.cause is InterruptedIOException) {
                    notice.show("يستمر الفحص على الخادم، وتظهر نتيجته في السجل.", NoticeKind.Info)
                } else {
                    notice.error((e as? ApiException)?.message ?: "تعذّر الاتصال بالخادم")
                }
                loader.refresh(silent = true)
            },
        ) { app.repo.operationsSave(mapOf("tab" to "restore", "action" to "verify")) }
    }

    val range: @Composable () -> Unit = {
        RangeBar(from, to, { from = it }, { to = it }, onApply = ::apply)
    }

    Screen(
        "مركز المتابعة", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (data?.tab == "incidents" && want == "incidents") RoundIcon(Lucide.Plus, { reporting = true }, tint = c.primary, label = "تسجيل بلاغ")
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 150.dp) { d ->
            if (d.tabs.size > 1) item(key = "tabs") { OpsTabs(d.tabs, want) { loader.set("tab", it) } }
            if (d.tab != want) {
                if (load.error == null) items(3, key = { "wait$it" }) { Skeleton(height = 150.dp) }
                return@loaded
            }
            when (d.tab) {
                "incidents" -> {
                    item(key = "inc-stats") { IncidentStats(d, currency) }
                    item(key = "inc-list") {
                        IncidentsPanel(
                            d, currency, range,
                            onOutage = { nav.navigate(OutageR(it)) },
                            onTask = { nav.navigate(TaskR(it)) },
                            onDetails = { shown = it.id },
                        )
                    }
                }
                "renewals" -> item(key = "renewals") { RenewalsPanel(d.follow) { nav.navigate(SubscriberR(it)) } }
                "compare" -> item(key = "compare") {
                    ComparePanel(d, currency) {
                        RangeBar(from, to, { from = it }, { to = it }, onApply = ::apply) {
                            SiteChips(d, picked) { id -> if (id in picked) picked.remove(id) else if (picked.size < MaxSites) picked.add(id) }
                        }
                    }
                }
                "restore" -> item(key = "restore") { RestorePanel(d, run.isBusy("verify"), ::verify) }
            }
        }
    }

    val d = data
    if (reporting && d != null) {
        ReportSheet(d.outages, onDismiss = { reporting = false }) { outage ->
            reporting = false
            loader.refresh(silent = true)
            shown = outage
        }
    }
    val open = shown?.let { id -> d?.outages?.firstOrNull { it.id == id } }
    if (open != null && d != null && (open.reports.isNotEmpty() || d.money)) {
        OutageSheet(open, d.money, currency, onDismiss = { shown = null }) { loader.refresh(silent = true) }
    }
}

// التبويبات والفترة ------------------------------------------------------

@Composable
private fun OpsTabs(tabs: List<KeyLabel>, selected: String, onSelect: (String) -> Unit) =
    IconTabs(tabs.map { Triple(it.key, it.label, OpsIcons[it.key] ?: Lucide.Activity) }, selected, onSelect)

/** تبويبات بأيقونات في شريط واحد (مركز المتابعة، حاسبة «لو») */
@Composable
internal fun IconTabs(tabs: List<Triple<String, String, ImageVector>>, selected: String, onSelect: (String) -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surfaceHigh)
            .border(1.dp, c.stroke, shape)
            .horizontalScroll(rememberScrollState())
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { (key, label, icon) ->
            val on = key == selected
            val spot = remember { BringIntoViewRequester() }
            LaunchedEffect(on) { if (on) spot.bringIntoView() }
            Row(
                Modifier
                    .bringIntoViewRequester(spot)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) c.surface else Color.Transparent)
                    .then(if (on) Modifier.border(1.dp, c.stroke, RoundedCornerShape(14.dp)) else Modifier)
                    .pressable(haptic = false) { if (!on) onSelect(key) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = if (on) c.primary else c.textFaint, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(label, style = Theme.t.label, color = if (on) c.text else c.textDim, maxLines = 1)
            }
        }
    }
}

/** من تاريخ وإلى تاريخ وزر «عرض»، وما يُضاف فوقها (مثل اختيار الأبراج) */
@Composable
private fun RangeBar(
    from: String,
    to: String,
    onFrom: (String) -> Unit,
    onTo: (String) -> Unit,
    onApply: () -> Unit,
    extra: (@Composable () -> Unit)? = null,
) {
    Column {
        if (extra != null) {
            extra()
            Spacer(Modifier.height(12.dp))
        }
        val ready = from.isNotBlank() && to.isNotBlank()
        val wide = pageWiderThan(600.dp)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField(from, onFrom, "من تاريخ", Modifier.weight(1f))
            DateField(to, onTo, "إلى تاريخ", Modifier.weight(1f))
            if (wide) Button("عرض", onApply, icon = Lucide.Search, enabled = ready)
        }
        if (!wide) {
            Spacer(Modifier.height(10.dp))
            Button("عرض", onApply, Modifier.fillMaxWidth(), icon = Lucide.Search, enabled = ready, height = 46.dp)
        }
    }
}

@Composable
private fun HeadRow(cols: List<Pair<String, Float>>, end: Dp = 0.dp) {
    val c = Theme.c
    Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
        cols.forEach { (label, w) -> Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(w), maxLines = 2) }
        if (end > 0.dp) Spacer(Modifier.width(end))
    }
}

/** قيمة صغيرة بعنوانها (للعرض الضيق) */
@Composable
private fun Mini(label: String, value: String, color: Color = Theme.c.text) {
    Column {
        Text(label, style = Theme.t.caption, color = Theme.c.textFaint, maxLines = 1)
        Text(value, style = Theme.t.bodyStrong, color = color, maxLines = 1)
    }
}

@Composable
private fun DateTimeCell(value: String?, modifier: Modifier) {
    val c = Theme.c
    Column(modifier) {
        Text(Fmt.date(value), style = Theme.t.body, color = if (value == null) c.textFaint else c.text, maxLines = 1)
        if (value != null) Text(Fmt.time(value), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
    }
}

// الانقطاعات والبلاغات ---------------------------------------------------

@Composable
private fun IncidentStats(d: OperationsData, currency: String) {
    val c = Theme.c
    val t = d.total
    val tiles = buildList<@Composable (Modifier) -> Unit> {
        add { m -> StatTile(Lucide.Users, "اشتراكات متأثرة", Fmt.int(t.people), c.info, m) }
        add { m -> StatTile(Lucide.Timer, "مدة الانقطاع", Fmt.duration(t.seconds), c.warning, m) }
        add { m -> StatTile(Lucide.Ticket, "أيام تعويض فعلية", Fmt.int(t.days), c.violet, m) }
        if (d.money) {
            add { m -> StatTile(Lucide.Wrench, "تكلفة الصيانة", Fmt.money(t.cost, currency), c.primary, m) }
            add { m -> StatTile(Lucide.TrendingDown, "إيراد معرّض للخسارة", Fmt.money(t.exposure, currency), c.danger, m) }
        }
    }
    val columns = when {
        pageWiderThan(900.dp) -> tiles.size
        pageWiderThan(600.dp) -> 3
        else -> 2
    }
    TileRows(tiles, columns)
}

/** البلاغات: المفتوحة / الكل */
@Composable
private fun ReportsCount(o: OpsOutage) {
    val c = Theme.c
    if (o.reports.isEmpty()) {
        Text("—", style = Theme.t.body, color = c.textFaint)
        return
    }
    val pending = o.reports.count { it.closedAt == null }
    Tag(Fmt.ltr("${Fmt.int(pending)} / ${Fmt.int(o.reports.size)}"), if (pending > 0) c.warning else c.success)
}

@Composable
private fun TaskCell(o: OpsOutage, onTask: (Long) -> Unit, modifier: Modifier = Modifier) {
    val c = Theme.c
    val id = o.taskId
    if (id == null) {
        Text("—", style = Theme.t.body, color = c.textFaint, modifier = modifier)
        return
    }
    val (label, tone) = taskState(o.taskStatus) ?: ("" to c.textDim)
    Column(modifier.clip(RoundedCornerShape(4.dp)).pressable(haptic = false) { onTask(id) }) {
        Text(label, style = Theme.t.bodyStrong, color = tone, maxLines = 1)
        Text(o.tech?.takeIf { it.isNotBlank() } ?: "غير مسندة", style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun OutageState(o: OpsOutage) {
    val c = Theme.c
    if (o.endedAt != null) Tag("عاد الاتصال", c.success) else Tag("مفتوح", c.danger)
}

@Composable
private fun IncidentsPanel(
    d: OperationsData,
    currency: String,
    range: @Composable () -> Unit,
    onOutage: (Long) -> Unit,
    onTask: (Long) -> Unit,
    onDetails: (OpsOutage) -> Unit,
) {
    val c = Theme.c
    Panel(Lucide.Unplug, "الانقطاعات", trailing = { Tag(Fmt.int(d.outages.size), c.textDim) }) {
        range()
        Spacer(Modifier.height(14.dp))
        if (d.outages.isEmpty()) {
            EmptyState(Lucide.CircleCheck, "لا انقطاعات في الفترة")
            return@Panel
        }
        val details = { o: OpsOutage -> o.reports.isNotEmpty() || d.money }
        if (pageWiderThan(940.dp)) {
            val cols = buildList {
                add("الانقطاع" to 1.7f); add("البداية" to 0.95f); add("المدة" to 0.7f); add("الاشتراكات" to 0.7f); add("أيام التعويض" to 0.7f)
                if (d.money) { add("التكلفة" to 0.9f); add("الإيراد المعرّض" to 0.9f) }
                add("البلاغات\n(المفتوحة / الكل)" to 0.9f); add("مهمة الصيانة" to 1f)
            }
            HeadRow(cols, end = 36.dp)
            d.outages.forEachIndexed { i, o ->
                if (i > 0) Hairline()
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    var k = 0
                    val cell = { Modifier.weight(cols[k++].second) }
                    Column(cell()) {
                        Text(
                            o.title, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).pressable(haptic = false) { onOutage(o.id) },
                        )
                        Spacer(Modifier.height(5.dp))
                        OutageState(o)
                    }
                    DateTimeCell(o.startedAt, cell())
                    Text(Fmt.duration(o.seconds), style = Theme.t.body, color = c.text, modifier = cell(), maxLines = 1)
                    Text(Fmt.int(o.people), style = Theme.t.body, color = c.text, modifier = cell(), maxLines = 1)
                    Text(Fmt.int(o.credited), style = Theme.t.body, color = c.text, modifier = cell(), maxLines = 1)
                    if (d.money) {
                        Text(Fmt.money(o.cost, currency), style = Theme.t.body, color = c.text, modifier = cell(), maxLines = 1)
                        Text(Fmt.money(o.exposure, currency), style = Theme.t.body, color = c.text, modifier = cell(), maxLines = 1)
                    }
                    Box(cell()) { ReportsCount(o) }
                    TaskCell(o, onTask, cell())
                    Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
                        if (details(o)) RoundIcon(Lucide.MessageCircle, { onDetails(o) }, tint = c.primary, size = 36.dp, label = "التفاصيل")
                    }
                }
            }
        } else {
            d.outages.forEachIndexed { i, o ->
                if (i > 0) Hairline()
                OutageCard(o, d.money, currency, details(o), onOutage, onTask, onDetails)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutageCard(
    o: OpsOutage,
    money: Boolean,
    currency: String,
    details: Boolean,
    onOutage: (Long) -> Unit,
    onTask: (Long) -> Unit,
    onDetails: (OpsOutage) -> Unit,
) {
    val c = Theme.c
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                o.title, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).pressable(haptic = false) { onOutage(o.id) },
            )
            Spacer(Modifier.width(8.dp))
            OutageState(o)
        }
        Text("${Fmt.dateTime(o.startedAt)} · ${Fmt.duration(o.seconds)}", style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Mini("الاشتراكات", Fmt.int(o.people))
            Mini("أيام التعويض", Fmt.int(o.credited))
            if (money) {
                Mini("التكلفة", Fmt.money(o.cost, currency))
                Mini("الإيراد المعرّض", Fmt.money(o.exposure, currency))
            }
            Column {
                Text("البلاغات", style = Theme.t.caption, color = c.textFaint)
                ReportsCount(o)
            }
            Column {
                Text("مهمة الصيانة", style = Theme.t.caption, color = c.textFaint)
                TaskCell(o, onTask)
            }
        }
        if (details) {
            Spacer(Modifier.height(10.dp))
            Button("التفاصيل", { onDetails(o) }, icon = Lucide.MessageCircle, tone = Tone.Neutral, height = 40.dp)
        }
    }
}

/** بلاغات الانقطاع وإغلاقها، وتكلفة العمل الفعلية */
@Composable
private fun OutageSheet(o: OpsOutage, money: Boolean, currency: String, onDismiss: () -> Unit, onChanged: () -> Unit) {
    val app = LocalApp.current
    val run = rememberRunner()
    val c = Theme.c
    var amount by remember(o.id) { mutableStateOf(Fmt.plain(o.labour).ifBlank { "0" }) }
    var bad by remember { mutableStateOf(false) }
    Sheet(o.title, onDismiss) {
        if (o.reports.isEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.MessageCircle, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("لا توجد بلاغات", style = Theme.t.body, color = c.textDim)
            }
        } else {
            o.reports.forEachIndexed { i, r ->
                if (i > 0) Hairline()
                ReportRow(r, run.isBusy("close${r.id}")) {
                    run.run("close${r.id}", onDone = { onChanged() }) {
                        app.repo.operationsSave(mapOf("tab" to "incidents", "action" to "close", "outage" to o.id, "report" to r.id))
                    }
                }
            }
        }
        if (money) {
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surfaceHigh)
                    .border(1.dp, c.stroke, RoundedCornerShape(18.dp))
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.Wrench, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("القطع", style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
                    Text(Fmt.money(o.parts, currency), style = Theme.t.bodyStrong, color = c.text)
                }
                Spacer(Modifier.height(12.dp))
                Field(
                    amount, { amount = it.take(14); bad = false }, "أجرة العمل الفعلية",
                    ltr = true, error = if (bad) "مبلغ غير صالح." else run.err("action"),
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    "حفظ التكلفة", {
                        val v = MetroModel.latin(amount.trim())
                        if (!Regex("^\\d{1,10}(\\.\\d{1,2})?$").matches(v)) {
                            bad = true
                        } else {
                            run.run("cost", onDone = { onChanged() }) {
                                app.repo.operationsSave(mapOf("tab" to "incidents", "action" to "cost", "outage" to o.id, "amount" to v))
                            }
                        }
                    },
                    Modifier.fillMaxWidth(), icon = Lucide.Check, loading = run.isBusy("cost"), height = 48.dp,
                )
            }
        }
    }
}

@Composable
private fun ReportRow(r: OpsReport, busy: Boolean, onClose: () -> Unit) {
    val c = Theme.c
    val closed = r.closedAt != null
    val tint = if (closed) c.success else c.warning
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
        IconOrb(if (closed) Lucide.CircleCheck else Lucide.MessageCircle, tint, size = 32.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(r.name.ifBlank { "—" }, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            r.body?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.body, color = c.textDim, modifier = Modifier.padding(top = 2.dp)) }
            Text(Fmt.dateTime(r.reportedAt), style = Theme.t.caption, color = c.textFaint, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.width(10.dp))
        if (closed) Tag("مغلق", c.success) else Button("إغلاق البلاغ", onClose, icon = Lucide.Check, tone = Tone.Neutral, loading = busy, height = 38.dp)
    }
}

/** تسجيل بلاغ مشترك ومطابقته مع الانقطاع */
@Composable
private fun ReportSheet(outages: List<OpsOutage>, onDismiss: () -> Unit, onSaved: (Long?) -> Unit) {
    val app = LocalApp.current
    val run = rememberRunner()
    val c = Theme.c
    // رمز ثابت للبلاغ: إعادة الإرسال لا تسجّله مرتين
    val receipt = remember { ApiClient.idempotencyKey() }
    var who by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<SubLookup?>(null) }
    var at by remember { mutableStateOf("") }
    var outage by remember { mutableStateOf<OpsOutage?>(null) }
    var body by remember { mutableStateOf("") }
    Sheet("تسجيل بلاغ", onDismiss) {
        run.err("action")?.let { msg ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.danger.copy(alpha = 0.09f))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.TriangleAlert, null, tint = c.danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(msg, style = Theme.t.body, color = c.text)
            }
            Spacer(Modifier.height(12.dp))
        }
        SubscriberField(who, { who = it }, { picked = it }, error = run.err("subscriber"))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateTimeField(at, { at = it }, "وقت البلاغ", Modifier.weight(1f), clearable = true)
            Picker(
                "الانقطاع", outages, outage, { it.title }, { outage = it }, Modifier.weight(1f),
                allowNone = "مطابقة تلقائية", onNone = { outage = null },
            )
        }
        Spacer(Modifier.height(12.dp))
        Field(body, { body = it.take(800) }, "نص البلاغ", singleLine = false, minLines = 3)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("إلغاء", onDismiss, Modifier.weight(1f), tone = Tone.Neutral, height = 48.dp)
            Button(
                "تسجيل البلاغ", {
                    // الخادم يعيد الانقطاع الذي طابقه البلاغ (show)، فتُفتح تفاصيله كما في الموقع
                    run.run("save", onDone = { r -> onSaved(r.raw.obj("query")?.str("show")?.toLongOrNull()) }) {
                        val id = app.repo.subscriberId(who, picked?.id)
                            ?: throw ApiException(422, "المشترك غير موجود.", mapOf("subscriber" to "المشترك غير موجود."))
                        app.repo.operationsSave(
                            mapOf(
                                "tab" to "incidents", "action" to "report", "subscriber" to id, "at" to at.trim(),
                                "body" to body.trim(), "receipt" to receipt, "outage" to (outage?.id ?: 0L),
                            ),
                        )
                    }
                },
                Modifier.weight(1f), icon = Lucide.Check, loading = run.busy != null,
                enabled = who.isNotBlank() && body.isNotBlank(), height = 48.dp,
            )
        }
    }
}

// متابعة التجديد --------------------------------------------------------

private val FollowCols = listOf(
    "المشترك" to 1.5f, "ينتهي" to 1.15f, "الانقطاعات" to 0.7f, "البلاغات المفتوحة" to 0.8f,
    "التجديدات" to 0.7f, "آخر تجديد" to 1f, "الإجراء المقترح" to 1.35f,
)

@Composable
private fun FollowAction(s: OpsFollow) {
    val c = Theme.c
    if (s.unresolved > 0) Tag("متابعة البلاغ", c.warning) else Tag("التحقق من استقرار الخدمة", c.info)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RenewalsPanel(follow: List<OpsFollow>, onOpen: (Long) -> Unit) {
    val c = Theme.c
    Panel(Lucide.CalendarClock, "اشتراكات تحتاج متابعة قبل التجديد", trailing = { Tag(Fmt.int(follow.size), c.textDim) }) {
        if (follow.isEmpty()) {
            EmptyState(Lucide.CircleCheck, "لا توجد اشتراكات تحتاج متابعة")
            return@Panel
        }
        val wide = pageWiderThan(900.dp)
        if (wide) HeadRow(FollowCols)
        follow.forEachIndexed { i, s ->
            if (i > 0) Hairline()
            if (wide) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).pressable(haptic = false) { onOpen(s.id) }.padding(vertical = 10.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val cell = { k: Int -> Modifier.weight(FollowCols[k].second) }
                    Text(s.name, style = Theme.t.bodyStrong, color = c.text, modifier = cell(0), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Column(cell(1)) {
                        Text(Fmt.dateTime(s.expiresAt), style = Theme.t.body, color = c.text, maxLines = 1)
                        Text(Fmt.until(s.expiresAt), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                    }
                    Text(Fmt.int(s.events), style = Theme.t.body, color = c.text, modifier = cell(2))
                    Box(cell(3)) {
                        if (s.unresolved > 0) Tag(Fmt.int(s.unresolved), c.warning) else Text("0", style = Theme.t.body, color = c.text)
                    }
                    Text(Fmt.int(s.renewals), style = Theme.t.body, color = c.text, modifier = cell(4))
                    DateTimeCell(s.recent, cell(5))
                    Box(cell(6)) { FollowAction(s) }
                }
            } else {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).pressable(haptic = false) { onOpen(s.id) }.padding(vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.name, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(8.dp))
                        FollowAction(s)
                    }
                    Text("${Fmt.dateTime(s.expiresAt)} · ${Fmt.until(s.expiresAt)}", style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(top = 4.dp))
                    FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Mini("الانقطاعات", Fmt.int(s.events))
                        Mini("البلاغات المفتوحة", Fmt.int(s.unresolved), if (s.unresolved > 0) c.warning else c.text)
                        Mini("التجديدات", Fmt.int(s.renewals))
                        Mini("آخر تجديد", Fmt.dateTime(s.recent))
                    }
                }
            }
        }
    }
}

// مقارنة الأبراج ---------------------------------------------------------

private class Metric(val title: String, val per: Boolean, val value: (OpsCompare) -> Double?, val show: (Double) -> String)

private fun compareMetrics(currency: String): List<Metric> = listOf(
    Metric("الاشتراكات النشطة", false, { it.subs.toDouble() }) { Fmt.int(it) },
    Metric("الربح", true, { it.profit }) { Fmt.money(it, currency) },
    Metric("نسبة الاتصال", false, { it.stability }) { Fmt.ltr("${Fmt.one(it)}%") },
    Metric("الانقطاعات", true, { it.episodes.toDouble() }) { Fmt.num(it) },
    Metric("مدة الانقطاع", true, { it.seconds.toDouble() }) { Fmt.duration(Math.round(it)) },
    Metric("الاستهلاك", true, { it.bytes?.toDouble() }) { Fmt.bytes(it.toLong()) },
    Metric("مهام الصيانة", true, { it.jobs.toDouble() }) { Fmt.num(it) },
    Metric("تكلفة القطع", true, { it.parts }) { Fmt.money(it, currency) },
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SiteChips(d: OperationsData, picked: List<Long>, onToggle: (Long) -> Unit) {
    val c = Theme.c
    Column {
        Text("الأبراج", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            d.sites.forEach { site ->
                val on = site.id in picked
                val can = on || picked.size < MaxSites
                val shape = RoundedCornerShape(14.dp)
                Row(
                    Modifier
                        .clip(shape)
                        .background(if (on) c.primary.copy(alpha = 0.12f) else c.surfaceHigh)
                        .border(1.dp, if (on) c.primary.copy(alpha = 0.35f) else c.stroke, shape)
                        .pressable(enabled = can, haptic = false) { onToggle(site.id) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (on) {
                        Icon(Lucide.Check, null, tint = c.primary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(site.name, style = Theme.t.label, color = if (on) c.primary else if (can) c.text else c.textFaint, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ComparePanel(d: OperationsData, currency: String, range: @Composable () -> Unit) {
    Panel(Lucide.ChartColumn, "مقارنة الأبراج") {
        range()
        Spacer(Modifier.height(14.dp))
        if (d.rows.size < 2) {
            EmptyState(Lucide.ChartColumn, "اختر برجين على الأقل")
            return@Panel
        }
        CompareTable(d.rows, compareMetrics(currency))
    }
}

@Composable
private fun CompareTable(rows: List<OpsCompare>, metrics: List<Metric>) {
    val c = Theme.c
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 560.dp
        val label = if (narrow) 96.dp else 150.dp
        val col = maxOf(if (narrow) 88.dp else 120.dp, (maxWidth - label) / rows.size)
        val total = label + col * rows.size
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
                Text("المؤشر", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.width(label))
                rows.forEach { s ->
                    Text(s.name, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.width(col).padding(end = 8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            metrics.forEach { m ->
                Box(Modifier.width(total).height(1.dp).background(c.stroke))
                Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.width(label).padding(end = 8.dp)) {
                        Text(m.title, style = Theme.t.body, color = c.textDim)
                        if (m.per) Text("لكل اشتراك", style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                    }
                    rows.forEach { s ->
                        val v = m.value(s)
                        Column(Modifier.width(col).padding(end = 8.dp)) {
                            Text(v?.let(m.show) ?: "—", style = Theme.t.bodyStrong, color = if (v == null) c.textFaint else c.text, maxLines = 1)
                            if (m.per) {
                                val each = if (v != null && s.subs > 0) m.show(v / s.subs) else "—"
                                Text(each, style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

// اختبار الاستعادة ------------------------------------------------------

private val CheckCols = listOf("وقت الفحص" to 1.1f, "النسخة" to 1.9f, "الجداول" to 0.6f, "المدة" to 0.7f, "النتيجة" to 1.2f)

@Composable
private fun RestorePanel(d: OperationsData, busy: Boolean, onVerify: () -> Unit) {
    val c = Theme.c
    val wide = pageWiderThan(700.dp)
    Panel(Lucide.Database, "اختبار الاستعادة") {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.surfaceHigh)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.History, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("آخر استعادة ناجحة", style = Theme.t.caption, color = c.textFaint)
                Text(Fmt.dateTime(d.last), style = Theme.t.bodyStrong, color = if (d.last == null) c.textFaint else c.text)
            }
            if (wide) Button("اختبار نسخة جديدة", onVerify, icon = Lucide.Play, loading = busy, height = 44.dp)
        }
        if (!wide) {
            Spacer(Modifier.height(10.dp))
            Button("اختبار نسخة جديدة", onVerify, Modifier.fillMaxWidth(), icon = Lucide.Play, loading = busy, height = 46.dp)
        }
        Spacer(Modifier.height(14.dp))
        if (d.checks.isEmpty()) {
            EmptyState(Lucide.Database, "لا توجد فحوص بعد")
            return@Panel
        }
        if (wide) HeadRow(CheckCols)
        d.checks.forEachIndexed { i, k ->
            if (i > 0) Hairline()
            if (wide) CheckRow(k) else CheckCard(k)
        }
    }
}

private fun checkSpan(k: RestoreCheck): String = k.durationMs?.let { Fmt.duration(maxOf(1L, Math.round(it / 1000.0))) } ?: "—"

@Composable
private fun CheckTag(k: RestoreCheck) {
    val c = Theme.c
    when {
        k.finishedAt == null -> Tag("لم يكتمل", c.warning)
        k.stage == "ok" -> Tag("نجحت", c.success)
        else -> Tag("تعذّرت", c.danger)
    }
}

@Composable
private fun CheckCard(k: RestoreCheck) {
    val c = Theme.c
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Fmt.dateTime(k.startedAt), style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 1)
            CheckTag(k)
        }
        k.archive?.takeIf { it.isNotBlank() }?.let {
            Text(
                Fmt.ltr(it), style = Theme.t.mono.copy(fontSize = 12.sp, letterSpacing = 0.sp), color = c.textDim,
                modifier = Modifier.padding(top = 4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            Mini("الجداول", Fmt.int(k.tables))
            Mini("المدة", checkSpan(k))
        }
        if (k.stage != "ok" && k.stageLabel.isNotBlank()) {
            Text(k.stageLabel, style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(top = 6.dp), maxLines = 3)
        }
    }
}

@Composable
private fun CheckRow(k: RestoreCheck) {
    val c = Theme.c
    val ok = k.stage == "ok"
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val cell = { n: Int -> Modifier.weight(CheckCols[n].second) }
        DateTimeCell(k.startedAt, cell(0))
        Text(
            k.archive?.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) } ?: "—", style = Theme.t.mono.copy(fontSize = 12.sp, letterSpacing = 0.sp), color = c.textDim,
            modifier = cell(1), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(Fmt.int(k.tables), style = Theme.t.body, color = c.text, modifier = cell(2))
        Text(checkSpan(k), style = Theme.t.body, color = c.text, modifier = cell(3), maxLines = 1)
        Column(cell(4)) {
            CheckTag(k)
            if (!ok && k.stageLabel.isNotBlank()) {
                Text(k.stageLabel, style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(top = 4.dp), maxLines = 2)
            }
        }
    }
}
