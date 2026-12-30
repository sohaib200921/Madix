package com.madixnexus.desktop.ui.screens.ops

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.data.InvUnit
import com.madixnexus.desktop.data.KeyLabel
import com.madixnexus.desktop.data.MovesPage
import com.madixnexus.desktop.data.UnitsPage
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.PageResult
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.DateField
import com.madixnexus.desktop.ui.components.DayHeader
import com.madixnexus.desktop.ui.components.ExportSheet
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.FilterChips
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.InfoCard
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.dayHeads
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.paged
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberExporter
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.l
import com.madixnexus.desktop.ui.nav.InventoryItemR
import com.madixnexus.desktop.ui.nav.InventoryUnitR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.SubscriberR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.rememberPager
import com.madixnexus.desktop.ui.s
import com.madixnexus.desktop.ui.theme.Theme
import java.time.LocalDate

// ---------------------------------------------------------------------
// الأجهزة المرقّمة
// ---------------------------------------------------------------------

/** كل الأجهزة المرقّمة: البحث بالرقم التسلسلي أو MAC أو المشترك، والتصفية بالحالة والصنف والموقع */
@Composable
fun InventoryUnitsScreen(item: Long? = null, status: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val pager = rememberPager(
        "inv-units:${item ?: 0}:${status.orEmpty()}",
        mapOf("q" to "", "status" to status.orEmpty(), "item" to (item ?: 0L), "site" to 0L),
    ) { page, f ->
        val r = app.repo.units(page, f)
        PageResult(r.items, r.hasMore, r.total, if (page == 1) r else null)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val meta = st.extra as? UnitsPage
    var filtering by remember { mutableStateOf(false) }
    RefreshOnReturn { pager.refresh(silent = true) }
    val itemId = f.l("item") ?: 0L
    val siteId = f.l("site") ?: 0L
    val itemName = meta?.itemList?.firstOrNull { it.id == itemId }?.name
    val siteName = meta?.sites?.firstOrNull { it.id == siteId }?.name
    val active = (if (itemId > 0) 1 else 0) + (if (siteId > 0) 1 else 0)

    Screen(
        "الأجهزة المرقّمة",
        subtitle = itemName,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = { RoundIcon(Lucide.ListFilter, { filtering = true }, badge = active, label = "تصفية") },
        spacing = 0.dp,
    ) {
        item(key = "status") {
            val counts = meta?.counts.orEmpty()
            val statuses = meta?.statuses.orEmpty()
            FilterChips(
                listOf("" to "الكل") + statuses.map { it.key to it.label }, f.s("status"), { pager.filter("status", it) },
                Modifier.padding(bottom = 10.dp), counts = if (meta == null) emptyMap() else counts + ("" to counts.values.sum()),
            )
        }
        item(key = "search") {
            SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }, Modifier.padding(bottom = 10.dp), label = "الرقم التسلسلي أو MAC أو المشترك")
        }
        if (itemName != null || siteName != null) {
            item(key = "active") {
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (itemName != null) ClearChip(itemName, Theme.c.primary, icon = Lucide.Package) { pager.filter("item", 0L) }
                    if (siteName != null) ClearChip(siteName, Theme.c.violet, icon = Lucide.RadioTower) { pager.filter("site", 0L) }
                }
            }
        }
        paged(
            st, pager::more, pager::retry, Lucide.ScanBarcode,
            if (f.s("q").isNotBlank() || active > 0 || f.s("status").isNotBlank()) "لا توجد نتائج" else "لا أجهزة مرقّمة", key = { it.id },
        ) { u ->
            UnitCard(u, Modifier.padding(bottom = 8.dp)) { nav.navigate(InventoryUnitR(u.id)) }
        }
    }

    if (filtering) {
        val items = meta?.itemList.orEmpty()
        val sites = meta?.sites.orEmpty()
        Sheet("تصفية الأجهزة", { filtering = false }) {
            Picker(
                "الصنف", items, items.firstOrNull { it.id == itemId }, IdName::name, { pager.filter("item", it.id) },
                icon = Lucide.Package, allowNone = "كل الأصناف", onNone = { pager.filter("item", 0L) },
            )
            if (sites.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Picker(
                    "الموقع", sites, sites.firstOrNull { it.id == siteId }, IdName::name, { pager.filter("site", it.id) },
                    icon = Lucide.RadioTower, allowNone = "كل المواقع", onNone = { pager.filter("site", 0L) },
                )
            }
            Spacer(Modifier.height(16.dp))
            Button("تم", { filtering = false }, Modifier.fillMaxWidth(), icon = Lucide.Check)
        }
    }
}

@Composable
private fun UnitCard(u: InvUnit, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val tint = unitColor(c, u.status)
    Glass(modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(20.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(unitIcon(u.status), tint)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(Fmt.ltr(u.serial), style = Theme.t.mono, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(u.item, u.mac).dots(), style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                unitPlace(u)?.let { place ->
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.MapPin, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(place, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Tag(u.statusLabel.ifBlank { u.status }, tint)
                val at = if (u.status == "installed") u.installedAt else u.updatedAt ?: u.createdAt
                if (at != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(Fmt.ago(at), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// جهاز واحد
// ---------------------------------------------------------------------

/** إجراءات الجهاز حسب حالته كما في الموقع: الأول هو الرئيسي */
private fun unitActions(status: String): List<String> = buildList {
    add(if (status == "stock") "install" else "return")
    if (status != "faulty" && status != "lost") add("faulty")
    if (status != "lost") add("lost")
}

/** جهاز مرقّم: حالته ومكانه وسجله، مع التركيب والإرجاع والتلف والفقد */
@Composable
fun InventoryUnitScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val (state, loader) = rememberLoader("inv-unit:$id") { app.repo.unit(id) }
    val load by state
    var action by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        load.data?.unit?.serial ?: "الجهاز",
        subtitle = load.data?.unit?.item,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.can?.manage == true) RoundIcon(Lucide.Pencil, { editing = true }, label = "تعديل") },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 120.dp) { d ->
            val u = d.unit
            item(key = "head") { UnitHead(u) { nav.navigate(InventoryItemR(u.itemId)) } }
            if (d.can.manage) {
                item(key = "acts") {
                    val acts = unitActions(u.status)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val main = acts.first()
                        Button(
                            if (main == "install") "تركيب" else "إرجاع إلى المخزن", { action = main }, Modifier.fillMaxWidth(),
                            icon = if (main == "install") Lucide.PackageMinus else Lucide.Undo2,
                        )
                        val rest = acts.drop(1)
                        if (rest.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rest.forEach { a ->
                                    Button(
                                        if (a == "faulty") "تالف" else "مفقود", { action = a }, Modifier.weight(1f),
                                        icon = if (a == "faulty") Lucide.TriangleAlert else Lucide.CircleAlert, tone = Tone.Neutral, height = 48.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (u.site != null || u.subscriber != null || u.router != null) {
                item(key = "place") {
                    val sid = u.subscriberId
                    val rid = u.routerId
                    val rows = listOfNotNull(
                        u.site?.let { Place(Lucide.RadioTower, "الموقع", it, c.violet, null) },
                        u.subscriber?.let { name ->
                            Place(
                                Lucide.User, "المشترك", listOfNotNull(name, u.subscriberUsername).dots(), c.primary,
                                if (sid != null && s.can("subscribers.view")) ({ nav.navigate(SubscriberR(sid)) }) else null,
                            )
                        },
                        u.router?.let { name ->
                            Place(Lucide.Router, "جهاز MikroTik", name, c.info, if (rid != null && s.can("routers.view")) ({ nav.navigate(RouterR(rid)) }) else null)
                        },
                    )
                    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                        rows.forEachIndexed { n, p ->
                            PlaceLine(p)
                            if (n < rows.lastIndex) Hairline()
                        }
                    }
                }
            }
            item(key = "info") {
                InfoCard(
                    listOf(
                        "MAC" to u.mac,
                        "تكلفة الوحدة" to u.unitCost?.let { Fmt.money(it, currency) },
                        "رُكّب" to u.installedAt?.let { Fmt.dateTime(it) },
                        "أُضيف" to u.createdAt?.let { Fmt.dateTime(it) },
                    ).filter { it.second != null },
                )
            }
            u.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { text ->
                item(key = "notes") {
                    Glass(Modifier.fillMaxWidth()) {
                        Text("ملاحظات", style = Theme.t.label, color = c.textDim)
                        Spacer(Modifier.height(6.dp))
                        Text(text, style = Theme.t.body, color = c.text)
                    }
                }
            }
            if (d.history.isNotEmpty()) {
                item(key = "history-title") { SectionTitle("السجل") { Tag(Fmt.int(d.history.size), c.textDim) } }
                item(key = "history") {
                    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                        d.history.forEachIndexed { n, m ->
                            MoveRow(m, showItem = false)
                            if (n < d.history.lastIndex) Hairline()
                        }
                    }
                }
            }
            if (d.can.manage) {
                item(key = "delete") {
                    Button("حذف الجهاز", { deleting = true }, Modifier.fillMaxWidth(), icon = Lucide.Trash2, tone = Tone.Danger, loading = run.isBusy("delete"), height = 48.dp)
                }
            }
        }
    }

    val d = load.data ?: return
    val u = d.unit
    action?.let { a ->
        UnitActionSheet(u, a, d.sites, d.routers, run.isBusy("unit"), run::err, { action = null }) { body, subText, subId ->
            run.run("unit", onDone = { action = null; loader.refresh(silent = true) }) {
                app.repo.unitAction(id, body + ("subscriber_id" to app.repo.subscriberId(subText, subId)))
            }
        }
    }
    if (editing) {
        UnitEditSheet(u, run.isBusy("save"), run::err, { editing = false }) { body ->
            run.run("save", onDone = { editing = false; loader.refresh(silent = true) }) { app.repo.unitSave(id, body) }
        }
    }
    if (deleting) {
        Confirm("حذف الجهاز ${Fmt.ltr(u.serial)}؟", u.item, confirm = "حذف", danger = true, onDismiss = { deleting = false }) {
            deleting = false
            run.run("delete", onDone = { nav.popBackStack() }) { app.repo.unitDelete(id) }
        }
    }
}

@Composable
private fun UnitHead(u: InvUnit, onItem: () -> Unit) {
    val c = Theme.c
    val tint = unitColor(c, u.status)
    Glass(Modifier.fillMaxWidth(), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(unitIcon(u.status), tint, size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(u.statusLabel.ifBlank { u.status }, style = Theme.t.title, color = tint)
                val since = when (u.status) {
                    "installed" -> u.installedAt?.let { "رُكّب ${Fmt.ago(it)}" }
                    else -> (u.updatedAt ?: u.createdAt)?.let { Fmt.ago(it) }
                }
                if (since != null) Text(since, style = Theme.t.caption, color = c.textDim)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().pressable(haptic = false, onClick = onItem).padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Package, null, tint = c.textDim, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(u.item ?: "—", style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
        }
        u.mac?.let { mac ->
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.EthernetPort, null, tint = c.textDim, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(Fmt.ltr(mac), style = Theme.t.mono, color = c.textDim)
            }
        }
    }
}

private class Place(val icon: ImageVector, val label: String, val value: String, val tint: Color, val onClick: (() -> Unit)?)

@Composable
private fun PlaceLine(p: Place) {
    val c = Theme.c
    val click = p.onClick
    Row(
        Modifier.fillMaxWidth().then(if (click != null) Modifier.pressable(haptic = false, onClick = click) else Modifier).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconOrb(p.icon, p.tint, size = 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.label, style = Theme.t.caption, color = c.textDim)
            Text(p.value, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (click != null) Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun UnitEditSheet(u: InvUnit, busy: Boolean, err: (String) -> String?, onDismiss: () -> Unit, onSave: (Map<String, Any?>) -> Unit) {
    var serial by rememberSaveable { mutableStateOf(u.serial) }
    var mac by rememberSaveable { mutableStateOf(u.mac.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(u.notes.orEmpty()) }
    Sheet("تعديل الجهاز", onDismiss) {
        Field(serial, { serial = it.take(80) }, "الرقم التسلسلي", icon = Lucide.Barcode, ltr = true, error = err("serial"))
        Spacer(Modifier.height(12.dp))
        Field(mac, { mac = it.take(17) }, "MAC", icon = Lucide.EthernetPort, ltr = true, error = err("mac"))
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, error = err("notes"))
        Spacer(Modifier.height(18.dp))
        Button(
            "حفظ", { onSave(mapOf("serial" to serial.trim(), "mac" to mac.trim(), "notes" to notes.trim())) },
            Modifier.fillMaxWidth(), icon = Lucide.Save, loading = busy, enabled = serial.isNotBlank(),
        )
    }
}

// ---------------------------------------------------------------------
// سجل الحركات
// ---------------------------------------------------------------------

private data class Period(val key: String, val label: String, val from: LocalDate, val to: LocalDate)

private fun periods(today: LocalDate): List<Period> = listOf(
    Period("month", "هذا الشهر", today.withDayOfMonth(1), today),
    Period("last", "الشهر الماضي", today.minusMonths(1).withDayOfMonth(1), today.withDayOfMonth(1).minusDays(1)),
    Period("90", "آخر 90 يوماً", today.minusDays(89), today),
    Period("year", "هذه السنة", today.withDayOfYear(1), today),
)

/** سجل حركات المخزون: الفترة والنوع والصنف والموظف والموقع، مع التصدير */
@Composable
fun InventoryMovesScreen(item: Long? = null) {
    val app = LocalApp.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val today = remember { Fmt.today() }
    val start = if (item != null) today.withDayOfYear(1) else today.withDayOfMonth(1)
    val pager = rememberPager(
        "inv-moves:${item ?: 0}",
        mapOf("from" to start.toString(), "to" to today.toString(), "type" to "", "item" to (item ?: 0L), "employee" to 0L, "site" to 0L),
    ) { page, f ->
        val r = app.repo.movements(page, f)
        PageResult(r.items, r.hasMore, r.total, if (page == 1) r else null)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val meta = st.extra as? MovesPage
    val heads = remember(st.items) { dayHeads(st.items, { it.id }) { it.createdAt } }
    var filtering by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    val exporter = rememberExporter()
    RefreshOnReturn { pager.refresh(silent = true) }
    val itemId = f.l("item") ?: 0L
    val employeeId = f.l("employee") ?: 0L
    val siteId = f.l("site") ?: 0L
    val itemName = meta?.itemList?.firstOrNull { it.id == itemId }?.name
    val employeeName = meta?.employees?.firstOrNull { it.id == employeeId }?.name
    val siteName = meta?.sites?.firstOrNull { it.id == siteId }?.name
    val active = listOf(itemId, employeeId, siteId).count { it > 0 }
    val type = f.s("type")

    Screen(
        "سجل الحركات",
        subtitle = itemName,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = {
            RoundIcon(Lucide.Download, { exporting = true }, tint = if (exporter.busy) c.textFaint else c.text, label = "تصدير")
            RoundIcon(Lucide.ListFilter, { filtering = true }, badge = active, label = "تصفية")
        },
        spacing = 0.dp,
    ) {
        item(key = "period") {
            val list = periods(today)
            val from = f.s("from")
            val to = f.s("to")
            val match = list.firstOrNull { it.from.toString() == from && it.to.toString() == to }
            val options = list.map { KeyLabel(it.key, it.label) } + KeyLabel("custom", if (match == null) "${Fmt.date(from)} ← ${Fmt.date(to)}" else "فترة أخرى")
            Rail(
                options, { if (match == null) it.key == "custom" else it.key == match.key }, { it.label },
                { o ->
                    val p = list.firstOrNull { it.key == o.key }
                    if (p == null) filtering = true else pager.filterAll(mapOf("from" to p.from.toString(), "to" to p.to.toString()))
                },
                Modifier.padding(bottom = 12.dp), icon = { if (it.key == "custom") Lucide.CalendarDays else Lucide.Calendar }, small = true,
            )
        }
        meta?.let { m ->
            item(key = "summary") {
                MovesSummary(m, currency, type, Modifier.padding(bottom = 12.dp)) { k -> pager.filter("type", if (type == k) "" else k) }
            }
        }
        if (itemName != null || employeeName != null || siteName != null) {
            item(key = "active") {
                Chips {
                    if (itemName != null) ClearChip(itemName, c.primary, icon = Lucide.Package) { pager.filter("item", 0L) }
                    if (employeeName != null) ClearChip(employeeName, c.info, icon = Lucide.User) { pager.filter("employee", 0L) }
                    if (siteName != null) ClearChip(siteName, c.violet, icon = Lucide.RadioTower) { pager.filter("site", 0L) }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        paged(st, pager::more, pager::retry, Lucide.ArrowLeftRight, "لا حركات في هذه الفترة", key = { it.id }, starts = { it.id in heads }, head = { DayHeader(it.createdAt, top = 4.dp) }) { m ->
            Column {
                Glass(Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = RoundedCornerShape(20.dp), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                    MoveRow(m, showItem = itemId == 0L, timeOnly = true)
                }
            }
        }
    }

    if (filtering) {
        val items = meta?.itemList.orEmpty()
        val employees = meta?.employees.orEmpty()
        val sites = meta?.sites.orEmpty()
        Sheet("تصفية الحركات", { filtering = false }) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField(f.s("from"), { pager.filter("from", it) }, "من", Modifier.weight(1f))
                DateField(f.s("to"), { pager.filter("to", it) }, "إلى", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Picker(
                "الصنف", items, items.firstOrNull { it.id == itemId }, IdName::name, { pager.filter("item", it.id) },
                icon = Lucide.Package, allowNone = "كل الأصناف", onNone = { pager.filter("item", 0L) },
            )
            if (employees.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Picker(
                    "الموظف", employees, employees.firstOrNull { it.id == employeeId }, IdName::name, { pager.filter("employee", it.id) },
                    icon = Lucide.User, allowNone = "كل الموظفين", onNone = { pager.filter("employee", 0L) },
                )
            }
            if (sites.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Picker(
                    "الموقع", sites, sites.firstOrNull { it.id == siteId }, IdName::name, { pager.filter("site", it.id) },
                    icon = Lucide.RadioTower, allowNone = "كل المواقع", onNone = { pager.filter("site", 0L) },
                )
            }
            Spacer(Modifier.height(16.dp))
            Button("تم", { filtering = false }, Modifier.fillMaxWidth(), icon = Lucide.Check)
        }
    }
    if (exporting) {
        ExportSheet("تصدير الحركات", { exporting = false }) { csv ->
            exporting = false
            exporter.export(
                "inventory/export",
                mapOf(
                    "from" to f.s("from"), "to" to f.s("to"), "type" to type,
                    "item" to itemId.takeIf { it > 0 }, "employee" to employeeId.takeIf { it > 0 }, "site" to siteId.takeIf { it > 0 },
                ),
                csv,
            )
        }
    }
}

/** ملخص الفترة: عدد كل نوع (اللمس يصفّي به) وقيمة المصروف */
@Composable
private fun MovesSummary(m: MovesPage, currency: String, type: String, modifier: Modifier, onType: (String) -> Unit) {
    val c = Theme.c
    val all = m.totals.values.sum()
    Glass(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${Fmt.int(all)} حركة", style = Theme.t.heading, color = c.text)
                Text("${Fmt.date(m.from)} ← ${Fmt.date(m.to)}", style = Theme.t.caption, color = c.textFaint)
            }
            if (m.issuedValue > 0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("قيمة المصروف", style = Theme.t.caption, color = c.textDim)
                    Text(Fmt.money(m.issuedValue, currency), style = Theme.t.bodyStrong, color = c.info, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            m.types.forEach { t ->
                val n = m.totals[t.key] ?: 0
                val tint = moveColor(c, t.key)
                val on = type == t.key
                Column(
                    Modifier
                        .weight(1f)
                        .glass(RoundedCornerShape(16.dp), Pane.Round, tint = if (on) tint else Color.Unspecified, shade = false)
                        .clip(RoundedCornerShape(16.dp))
                        .then(if (on) Modifier.border(1.5.dp, c.mark(tint), RoundedCornerShape(16.dp)) else Modifier)
                        .pressable { onType(t.key) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(moveIcon(t.key), null, tint = if (n > 0 || on) tint else c.textFaint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.height(5.dp))
                    Text(Fmt.int(n), style = Theme.t.bodyStrong, color = if (n > 0) c.text else c.textFaint, maxLines = 1)
                    Text(moveShort(t.key), style = Theme.t.caption, color = if (on) tint else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
