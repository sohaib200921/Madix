package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.CompRow
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.Outage
import com.madixnexus.android.data.OutagesPage
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.components.Act
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.ActionGrid
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DateTimeField
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.InfoCard
import com.madixnexus.android.ui.components.ListRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.OutageFormR
import com.madixnexus.android.ui.nav.OutageR
import com.madixnexus.android.ui.nav.OutageSettingsR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun causeColor(c: com.madixnexus.android.ui.theme.Palette, cause: String): Color = when (cause) {
    "power" -> c.warning
    "fault" -> c.danger
    "damage" -> c.violet
    "maintenance" -> c.info
    else -> c.textDim
}

private fun causeIcon(cause: String) = when (cause) {
    "power" -> Lucide.Zap
    "fault" -> Lucide.TriangleAlert
    "damage" -> Lucide.Hammer
    "maintenance" -> Lucide.Wrench
    else -> Lucide.CircleHelp
}

@Composable
fun OutagesScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val pager = rememberPager("outages") { page, f ->
        val r = app.repo.outages(page, f.s("state"), f.s("cause"))
        PageResult(r.items, r.hasMore, r.total, r)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val extra = st.extra as? OutagesPage
    val s by app.session.state.collectAsState()

    Screen(
        "الانقطاعات", refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = {
            if (s.can("settings.manage") && s.has("system_settings")) RoundIcon(Lucide.SlidersHorizontal, { nav.navigate(OutageSettingsR) })
            if (extra?.can?.manage == true) RoundIcon(Lucide.Plus, { nav.navigate(OutageFormR()) }, tint = c.primary)
        },
    ) {
        extra?.let { e ->
            item(key = "stats") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stat(Fmt.int(e.stats.open), "جارية", if (e.stats.open > 0) c.danger else c.success, Modifier.weight(1f))
                    Stat(Fmt.int(e.stats.month), "هذا الشهر", c.primary, Modifier.weight(1f))
                    Stat(Fmt.duration(e.stats.seconds), "مدة الانقطاع", c.warning, Modifier.weight(1f))
                }
            }
        }
        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChips(listOf("" to "الكل", "open" to "جارية", "closed" to "منتهية"), f.s("state"), { pager.filter("state", it) })
                val causes = extra?.causes.orEmpty()
                if (causes.isNotEmpty()) {
                    FilterChips(listOf("" to "كل الأسباب") + causes.map { it.key to it.label }, f.s("cause"), { pager.filter("cause", it) })
                }
            }
        }
        paged(st, pager::more, pager::retry, Lucide.Unplug, "لا توجد انقطاعات", key = { it.id }) { o ->
            OutageCard(o) { nav.navigate(OutageR(o.id)) }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(color.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(value, style = Theme.t.heading, color = color, maxLines = 1)
        Text(label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1)
    }
}

@Composable
private fun OutageCard(o: Outage, onClick: () -> Unit) {
    val c = Theme.c
    val open = o.endedAt == null
    val tint = causeColor(c, o.cause)
    ListRow(
        o.title.ifBlank { o.causeLabel },
        subtitle = listOfNotNull(o.router, o.area).dots().ifBlank { null },
        icon = causeIcon(o.cause), tint = tint,
        accent = if (open) c.danger else null,
        meta = {
            if (open) Tag("جارٍ · ${Fmt.duration(o.duration)}", c.danger, icon = Lucide.Timer) else Tag(Fmt.duration(o.duration), c.textDim, icon = Lucide.Timer)
            if (o.affected > 0) Tag("${Fmt.int(o.affected)} متأثر", c.info, icon = Lucide.Users)
            if (o.compensated) Tag("عُوّض", c.success, icon = Lucide.CircleCheck)
        },
        trailing = { Text(Fmt.ago(o.startedAt), style = Theme.t.caption, color = c.textFaint) },
        onClick = onClick,
    )
}

@Composable
fun OutageScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    val (state, loader) = rememberLoader("outage:$id") { app.repo.outage(id) }
    val load by state
    var confirm by remember { mutableStateOf<String?>(null) }

    Screen(load.data?.outage?.let { it.title.ifBlank { it.causeLabel } } ?: "الانقطاع", refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }) { d ->
            val o = d.outage
            val open = o.endedAt == null
            item(key = "head") {
                Glass(Modifier.fillMaxWidth(), tint = if (open) c.danger else causeColor(c, o.cause)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (open) "انقطاع جارٍ" else "انقطاع منتهٍ", style = Theme.t.label, color = if (open) c.danger else c.textDim)
                            FitText(Fmt.duration(o.duration), Theme.t.hero, c.text)
                        }
                        Tag(o.causeLabel, causeColor(c, o.cause), icon = causeIcon(o.cause))
                    }
                }
            }
            val acts = buildList {
                if (d.can.manage && open) add(Act("إنهاء", Lucide.CircleStop, c.success) { confirm = "close" })
                if (d.can.manage) add(Act("تعديل", Lucide.Pencil, c.primary) { nav.navigate(OutageFormR(id)) })
                if (d.can.manage) add(Act("حذف", Lucide.Trash2, c.danger) { confirm = "delete" })
            }
            if (acts.isNotEmpty()) item(key = "acts") { ActionGrid(acts, columns = acts.size.coerceAtLeast(3)) }
            item(key = "info") {
                InfoCard(
                    listOf(
                        "البداية" to Fmt.dateTime(o.startedAt),
                        "النهاية" to (o.endedAt?.let { Fmt.dateTime(it) } ?: "جارٍ"),
                        "جهاز MikroTik" to o.router,
                        "المنطقة" to o.area,
                        "المتأثرون" to Fmt.int(o.affected),
                        "المصدر" to if (o.source == "auto") "تلقائي" else "يدوي",
                        "سجّله" to o.creator,
                        "ملاحظات" to o.notes,
                    ).filter { !it.second.isNullOrBlank() },
                )
            }
            if (d.compEnabled) {
                item(key = "comp-title") { SectionTitle("التعويض") }
                item(key = "comp") {
                    val p = d.preview
                    Glass(Modifier.fillMaxWidth()) {
                        when {
                            o.compensated -> {
                                Text("تم التعويض ${o.compensatedDays ?: 0} يوم لـ ${o.compensatedCount ?: 0} مشترك", style = Theme.t.bodyStrong, color = c.success)
                                Text(listOfNotNull(Fmt.dateTime(o.compensatedAt), o.compensator, if (o.compensatedAuto) "تلقائي" else null).dots(), style = Theme.t.caption, color = c.textDim)
                            }
                            p == null -> Text("القاعدة: ${Fmt.num(d.rule.minHours)} ساعات فأكثر، يوم لكل ${Fmt.num(d.rule.hoursPerDay)} ساعة، حتى ${d.rule.maxDays} أيام", style = Theme.t.body, color = c.textDim)
                            !p.eligible -> Text(p.reason ?: "غير مستحق", style = Theme.t.body, color = c.textDim)
                            else -> {
                                Text("${p.days} يوم لـ ${p.rows.size} مشترك", style = Theme.t.title, color = c.text)
                                Spacer(Modifier.height(12.dp))
                                if (d.can.compensate) Button("تعويض المشتركين", { confirm = "comp" }, Modifier.fillMaxWidth(), icon = Lucide.CalendarPlus, tone = Tone.Success, loading = run.isBusy("comp"))
                            }
                        }
                    }
                }
                val rows = if (o.compensated) d.applied else d.preview?.rows.orEmpty()
                if (rows.isNotEmpty()) item(key = "comp-rows") { CompList(rows) }
            }
        }
    }

    when (confirm) {
        "close" -> Confirm("إنهاء الانقطاع الآن؟", confirm = "إنهاء", icon = Lucide.CircleStop, onDismiss = { confirm = null }) {
            confirm = null
            run.run("close", onDone = { loader.refresh() }) { app.repo.outageClose(id) }
        }
        "delete" -> Confirm("حذف الانقطاع؟", confirm = "حذف", danger = true, onDismiss = { confirm = null }) {
            confirm = null
            run.run("delete", onDone = { nav.popBackStack() }) { app.repo.outageDelete(id) }
        }
        "comp" -> Confirm("تعويض المشتركين المتأثرين؟", message = load.data?.preview?.let { "${it.days} يوم · ${it.rows.size} مشترك" }, confirm = "تعويض", icon = Lucide.CalendarPlus, onDismiss = { confirm = null }) {
            confirm = null
            run.run("comp", onDone = { loader.refresh() }) { app.repo.outageCompensate(id) }
        }
    }
}

@Composable
private fun CompList(rows: List<CompRow>) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
        rows.take(100).forEachIndexed { i, r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(r.username, style = Theme.t.caption, color = c.textFaint)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${Fmt.signed(r.days)} يوم", style = Theme.t.label, color = c.success)
                    Text("${Fmt.date(r.expiresAt)} ← ${Fmt.date(r.newExpiresAt)}", style = Theme.t.caption, color = c.textDim)
                }
            }
            if (i < rows.size - 1 && i < 99) Hairline()
        }
    }
}

@Composable
fun OutageFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val (meta, metaLoader) = rememberLoader("outage-meta") { app.repo.outages(1) }
    val m by meta
    val (detail, _) = rememberLoader("outage-form:$id") { id?.let { app.repo.outage(it) } }
    val d by detail
    val fmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US) }

    var title by rememberSaveable { mutableStateOf("") }
    var cause by rememberSaveable { mutableStateOf("power") }
    var router by rememberSaveable { mutableStateOf<Long?>(null) }
    var area by rememberSaveable { mutableStateOf<Long?>(null) }
    var started by rememberSaveable { mutableStateOf(Fmt.now().format(fmt)) }
    var ended by rememberSaveable { mutableStateOf("") }
    var affected by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var filled by rememberSaveable { mutableStateOf(id == null) }

    LaunchedEffect(d.data) {
        val o = d.data?.outage ?: return@LaunchedEffect
        if (!filled) {
            title = o.title; cause = o.cause; router = o.routerId; area = o.areaId
            started = o.startedAt?.take(16) ?: started; ended = o.endedAt?.take(16) ?: ""
            affected = o.affected.toString(); notes = o.notes ?: ""; filled = true
        }
    }

    val causes: List<KeyLabel> = m.data?.causes ?: d.data?.causes.orEmpty()
    val routers: List<IdName> = m.data?.routers.orEmpty()
    val areas: List<IdName> = m.data?.areas.orEmpty()
    val compensated = d.data?.outage?.compensated == true
    val palette = Theme.c

    Screen(
        if (id == null) "انقطاع جديد" else "تعديل الانقطاع",
        bottomBar = {
            ActionBar {
                Button("حفظ", {
                    run.run(onDone = { r -> if (id == null) { nav.popBackStack(); r.newId?.let { nav.navigate(OutageR(it)) } } else nav.popBackStack() }) {
                        app.repo.outageSave(
                            id,
                            mapOf(
                                "title" to title, "cause" to cause, "router_id" to router, "area_id" to area,
                                "started_at" to started, "ended_at" to ended.ifBlank { null }, "affected" to affected.ifBlank { null }, "notes" to notes,
                            ),
                        )
                    }
                }, Modifier.weight(1f), icon = Lucide.Save, loading = run.busy != null)
            }
        },
    ) {
        if (m.data == null && m.error != null) item(key = "err") { com.madixnexus.android.ui.components.ErrorState(m.error ?: "", { metaLoader.refresh() }) }
        item(key = "form") {
            Glass(Modifier.fillMaxWidth()) {
                Field(title, { title = it }, "العنوان", icon = Lucide.Type, error = run.err("title"))
                Spacer(Modifier.height(14.dp))
                if (causes.isNotEmpty()) ChoiceRow("السبب", causes.map { it.key }, cause, { k -> causes.firstOrNull { it.key == k }?.label ?: k }, { cause = it }, color = { causeColor(palette, it) })
                Spacer(Modifier.height(14.dp))
                if (id == null) {
                    if (routers.isNotEmpty()) {
                        Picker("جهاز MikroTik", routers, routers.firstOrNull { it.id == router }, IdName::name, { router = it.id }, icon = Lucide.Router, allowNone = "بدون", onNone = { router = null }, error = run.err("router_id"))
                        Spacer(Modifier.height(12.dp))
                    }
                    if (areas.isNotEmpty()) {
                        Picker("المنطقة", areas, areas.firstOrNull { it.id == area }, IdName::name, { area = it.id }, icon = Lucide.MapPin, allowNone = "بدون", onNone = { area = null })
                        Spacer(Modifier.height(12.dp))
                    }
                }
                if (!compensated) {
                    DateTimeField(started, { started = it }, "البداية", error = run.err("started_at"))
                    Spacer(Modifier.height(12.dp))
                    DateTimeField(ended, { ended = it }, "النهاية", clearable = true, error = run.err("ended_at"))
                    Spacer(Modifier.height(12.dp))
                }
                Field(affected, { affected = it.filter(Char::isDigit) }, "عدد المتأثرين", icon = Lucide.Users, keyboard = KeyboardType.Number, ltr = true, error = run.err("affected"))
                Spacer(Modifier.height(12.dp))
                Field(notes, { notes = it }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 3, error = run.err("notes"))
            }
        }
    }
}
