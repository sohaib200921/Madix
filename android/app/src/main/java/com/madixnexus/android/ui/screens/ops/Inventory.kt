package com.madixnexus.android.ui.screens.ops

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.InvUnit
import com.madixnexus.android.data.InventoryDetail
import com.madixnexus.android.data.InventoryRow
import com.madixnexus.android.data.InventorySummary
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.Movement
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Act
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.ActionGrid
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ExportSheet
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Figure
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.InfoCard
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberExporter
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.InventoryItemR
import com.madixnexus.android.ui.nav.InventoryMovesR
import com.madixnexus.android.ui.nav.InventoryUnitR
import com.madixnexus.android.ui.nav.InventoryUnitsR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------
// أيقونات وألوان المخزون
// ---------------------------------------------------------------------

/** أيقونة تصنيف الصنف كما في الموقع */
internal fun stockIcon(category: String): ImageVector = when (category) {
    "router" -> Lucide.Router
    "antenna" -> Lucide.RadioTower
    "ap" -> Lucide.Wifi
    "switch" -> Lucide.Network
    "cable" -> Lucide.Cable
    "connector" -> Lucide.Plug
    "power" -> Lucide.Zap
    "tool" -> Lucide.Wrench
    else -> Lucide.Package
}

internal fun stockColor(p: Palette, category: String): Color = when (category) {
    "router" -> p.primary
    "antenna" -> p.violet
    "ap", "switch" -> p.info
    "cable", "connector" -> p.accent
    "power" -> p.warning
    else -> p.textDim
}

internal fun moveIcon(type: String): ImageVector = when (type) {
    "in" -> Lucide.PackagePlus
    "out" -> Lucide.PackageMinus
    "return" -> Lucide.Undo2
    "damage" -> Lucide.TriangleAlert
    else -> Lucide.SlidersHorizontal
}

internal fun moveColor(p: Palette, type: String): Color = when (type) {
    "in" -> p.success
    "out" -> p.info
    "damage" -> p.danger
    "adjust" -> p.warning
    else -> p.textDim
}

/** عنوان نافذة الحركة */
private fun moveTitle(type: String): String = when (type) {
    "in" -> "إدخال إلى المخزون"
    "out" -> "صرف من المخزون"
    "return" -> "إرجاع إلى المخزون"
    "damage" -> "تالف أو مفقود"
    else -> "تسوية جرد"
}

/** تسمية قصيرة لأزرار الحركات */
internal fun moveShort(type: String): String = when (type) {
    "in" -> "إدخال"
    "out" -> "صرف"
    "return" -> "إرجاع"
    "damage" -> "تالف"
    else -> "جرد"
}

internal fun unitColor(p: Palette, status: String): Color = when (status) {
    "installed" -> p.success
    "faulty" -> p.danger
    "lost" -> p.warning
    else -> p.info
}

internal fun unitIcon(status: String): ImageVector = when (status) {
    "installed" -> Lucide.MapPin
    "faulty" -> Lucide.TriangleAlert
    "lost" -> Lucide.CircleAlert
    else -> Lucide.Warehouse
}

/** مكان الجهاز: البرج أو المشترك أو جهاز MikroTik */
internal fun unitPlace(u: InvUnit): String? = listOfNotNull(u.site, u.subscriber, u.router).joinToString(" · ").ifEmpty { null }

private val StockStates = listOf("" to "النشطة", "low" to "منخفضة", "inactive" to "موقوفة")

// ---------------------------------------------------------------------
// قائمة الأصناف
// ---------------------------------------------------------------------

/** المخزون: قيمة الرصيد والأصناف حسب التصنيف */
@Composable
fun InventoryScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val loader = rememberParamLoader("inventory", mapOf("q" to "", "state" to "")) { p -> app.repo.inventory(p.s("q"), "", p.s("state")) }
    val load by loader.state.collectAsState()
    val p by loader.params.collectAsState()
    var q by rememberSaveable { mutableStateOf(p.s("q")) }
    var category by rememberSaveable { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    val exporter = rememberExporter()
    val state = p.s("state")
    LaunchedEffect(q) {
        val v = q.trim()
        if (v == loader.params.value.s("q")) return@LaunchedEffect
        delay(350)
        loader.set("q", v)
    }
    RefreshOnReturn { loader.refresh(silent = true) }
    val data = load.data

    Screen(
        "المخزون",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            RoundIcon(Lucide.Download, { exporting = true }, tint = if (exporter.busy) c.textFaint else c.text)
            if (data?.can?.manage == true) RoundIcon(Lucide.Plus, { creating = true }, tint = c.primary)
        },
        spacing = 0.dp,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 5) { d ->
            val serials = d.items.any { it.serial } || d.summary.installed > 0 || d.summary.faulty > 0
            item(key = "hero") {
                StockHero(
                    d.summary, currency, serials, state == "low", Modifier.padding(bottom = 12.dp),
                    onLow = { loader.set("state", if (state == "low") "" else "low") },
                    onUnits = { nav.navigate(InventoryUnitsR(status = it)) },
                )
            }
            item(key = "links") {
                Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (serials) LinkTile(Lucide.ScanBarcode, "الأجهزة المرقّمة", c.info, Modifier.weight(1f)) { nav.navigate(InventoryUnitsR()) }
                    LinkTile(Lucide.ArrowLeftRight, "سجل الحركات", c.violet, Modifier.weight(1f)) { nav.navigate(InventoryMovesR()) }
                }
            }
            item(key = "search") { SearchBox(q, { q = it }, Modifier.padding(bottom = 10.dp), label = "اسم الصنف أو الرمز") }
            item(key = "states") {
                FilterChips(
                    StockStates.filter { it.first != "inactive" || d.inactive > 0 || state == "inactive" }, state, { loader.set("state", it) },
                    Modifier.padding(bottom = 10.dp), counts = mapOf("low" to d.summary.low, "inactive" to d.inactive),
                )
            }
            val counts = d.items.groupingBy { it.category }.eachCount()
            val cats = d.categories.filter { (counts[it.key] ?: 0) > 0 }
            val active = category.takeIf { k -> cats.any { it.key == k } } ?: ""
            if (cats.size > 1) {
                item(key = "cats") {
                    Rail(
                        listOf(KeyLabel("", "الكل")) + cats, { it.key == active },
                        { if (it.key.isEmpty()) "الكل · ${d.items.size}" else "${it.label} · ${counts[it.key] ?: 0}" },
                        { category = it.key }, Modifier.padding(bottom = 12.dp),
                        icon = { if (it.key.isEmpty()) Lucide.Boxes else stockIcon(it.key) }, small = true,
                    )
                }
            }
            val shown = if (active.isEmpty()) d.items else d.items.filter { it.category == active }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        Lucide.Package,
                        when {
                            p.s("q").isNotBlank() -> "لا توجد نتائج"
                            state == "low" -> "لا أصناف منخفضة"
                            state == "inactive" -> "لا أصناف موقوفة"
                            else -> "لا أصناف في المخزون"
                        },
                    )
                }
            }
            items(shown, key = { it.id }) { row ->
                StockRow(row, currency, Modifier.padding(bottom = 8.dp)) { nav.navigate(InventoryItemR(row.id)) }
            }
        }
    }

    if (creating && data != null) {
        ItemSheet(
            InventoryRow(category = category.ifBlank { data.categories.firstOrNull()?.key ?: "other" }), data.categories, data.units, currency,
            run.isBusy("save"), false, run::err, onDismiss = { creating = false }, onDelete = null,
        ) { body ->
            run.run("save", onDone = { r ->
                creating = false
                loader.refresh(silent = true)
                r.newId?.let { nav.navigate(InventoryItemR(it)) }
            }) { app.repo.inventorySave(null, body) }
        }
    }
    if (exporting) {
        ExportSheet("تصدير المخزون", { exporting = false }) { csv ->
            exporting = false
            exporter.export("inventory/export", mapOf("what" to "stock"), csv)
        }
    }
}

/** قيمة المخزون، والأصناف المنخفضة، والأجهزة المركّبة والتالفة */
@Composable
private fun StockHero(
    sum: InventorySummary,
    currency: String,
    serials: Boolean,
    lowOn: Boolean,
    modifier: Modifier,
    onLow: () -> Unit,
    onUnits: (String) -> Unit,
) {
    val c = Theme.c
    Glass(modifier.fillMaxWidth(), tint = c.primary) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Warehouse, c.primary, size = 40.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("قيمة المخزون", style = Theme.t.label, color = c.textDim)
                Text("${Fmt.int(sum.items)} صنف", style = Theme.t.caption, color = c.textFaint)
            }
            if (sum.low > 0 || lowOn) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(c.warning.copy(alpha = if (lowOn) 0.28f else 0.14f))
                        .border(1.dp, c.warning.copy(alpha = if (lowOn) 0.85f else 0.3f), CircleShape)
                        .pressable(onClick = onLow)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.TriangleAlert, null, tint = c.warning, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${Fmt.int(sum.low)} منخفض", style = Theme.t.label, color = c.warning)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(Fmt.money(sum.value, currency), style = Theme.t.hero.copy(fontSize = Theme.t.hero.fontSize * 0.78f), color = c.text, maxLines = 1)
        if (serials) {
            Spacer(Modifier.height(14.dp))
            Hairline()
            Spacer(Modifier.height(10.dp))
            Row {
                Figure(
                    Fmt.int(sum.installed), "أجهزة مركّبة",
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).pressable(haptic = false) { onUnits("installed") }, color = c.success,
                )
                Figure(
                    Fmt.int(sum.faulty), "أجهزة تالفة",
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).pressable(haptic = false) { onUnits("faulty") },
                    color = if (sum.faulty > 0) c.danger else c.textDim,
                )
            }
        }
    }
}

@Composable
private fun LinkTile(icon: ImageVector, label: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Glass(modifier, onClick = onClick, shape = RoundedCornerShape(18.dp), padding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, tint, size = 34.dp, iconSize = 17.dp)
            Spacer(Modifier.width(10.dp))
            Text(label, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
        }
    }
}

/** بطاقة صنف: الرصيد بوحدته، ومقياس يقارنه بالحد الأدنى */
@Composable
private fun StockRow(row: InventoryRow, currency: String, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val tint = stockColor(c, row.category)
    val min = row.minQty
    Glass(modifier.fillMaxWidth().alpha(if (row.active) 1f else 0.6f), onClick = onClick, shape = RoundedCornerShape(20.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(stockIcon(row.category), tint, size = 42.dp, iconSize = 20.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(row.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val sub = listOfNotNull(row.categoryLabel, row.sku?.takeIf { it.isNotBlank() }, row.cost?.let { Fmt.money(it * row.qty, currency) })
                Text(sub.joinToString(" · "), style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(Fmt.num(row.qty), style = Theme.t.number, color = if (row.low) c.warning else c.text, maxLines = 1)
                Text(row.unit, style = Theme.t.caption, color = c.textDim)
            }
        }
        if (row.low || row.serial || !row.active || row.installed > 0 || row.faulty > 0) {
            Spacer(Modifier.height(10.dp))
            Chips {
                if (row.low) Tag("منخفض", c.warning, icon = Lucide.TriangleAlert)
                if (!row.active) Tag("موقوف", c.textDim, icon = Lucide.Ban)
                if (row.serial) Tag("مرقّم", c.info, icon = Lucide.Barcode)
                if (row.installed > 0) Tag("${Fmt.int(row.installed)} مركّب", c.success)
                if (row.faulty > 0) Tag("${Fmt.int(row.faulty)} تالف", c.danger)
            }
        }
        if (min != null && min > 0) {
            Spacer(Modifier.height(12.dp))
            Meter((row.qty / (min * 3)).toFloat().coerceIn(0f, 1f), Modifier.fillMaxWidth(), color = if (row.low) c.warning else tint, height = 4.dp)
        }
    }
}

// ---------------------------------------------------------------------
// تفاصيل الصنف
// ---------------------------------------------------------------------

/** صنف واحد: الرصيد والحركات والأجهزة المرقّمة */
@Composable
fun InventoryItemScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val (state, loader) = rememberLoader("inventory:$id") { app.repo.inventoryItem(id) }
    val load by state
    var move by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var unitFilter by rememberSaveable { mutableStateOf("") }
    var action by remember { mutableStateOf<Pair<InvUnit, String>?>(null) }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        load.data?.item?.name ?: "الصنف",
        subtitle = load.data?.item?.let { i -> listOfNotNull(i.categoryLabel, i.sku?.takeIf { it.isNotBlank() }).joinToString(" · ") },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.can?.manage == true) RoundIcon(Lucide.Pencil, { editing = true }) },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 120.dp) { d ->
            val i = d.item
            item(key = "head") { StockHead(d, currency) }
            if (d.can.manage) {
                item(key = "acts") {
                    if (i.serial) {
                        Button("إدخال أجهزة", { move = "in" }, Modifier.fillMaxWidth(), icon = Lucide.PackagePlus)
                    } else {
                        ActionGrid(d.types.map { t -> Act(moveShort(t.key), moveIcon(t.key), moveColor(c, t.key)) { move = t.key } }, columns = 5)
                    }
                }
            }
            if (i.serial) {
                val total = d.unitCounts.values.sum()
                item(key = "units-title") {
                    SectionTitle("الأجهزة") {
                        if (total > 0) ActionChip("الكل", Lucide.ScanBarcode, { nav.navigate(InventoryUnitsR(item = id)) })
                    }
                }
                if (total > 0) {
                    item(key = "units-filter") {
                        val opts = listOf(KeyLabel("", "الكل")) + d.statuses.filter { (d.unitCounts[it.key] ?: 0) > 0 }
                        Rail(
                            opts, { it.key == unitFilter },
                            { if (it.key.isEmpty()) "الكل · ${Fmt.int(total)}" else "${it.label} · ${Fmt.int(d.unitCounts[it.key] ?: 0)}" },
                            { unitFilter = it.key }, small = true,
                        )
                    }
                }
                val units = if (unitFilter.isEmpty()) d.units else d.units.filter { it.status == unitFilter }
                item(key = "units") {
                    if (units.isEmpty()) {
                        Glass(Modifier.fillMaxWidth()) { Text("لا أجهزة", style = Theme.t.body, color = c.textDim) }
                    } else {
                        UnitsCard(
                            units.take(30), onOpen = { nav.navigate(InventoryUnitR(it.id)) },
                            onAction = if (d.can.manage) ({ u, a -> action = u to a }) else null,
                        )
                    }
                }
                if (units.size > 30) {
                    item(key = "units-more") {
                        Button(
                            "عرض ${Fmt.int(units.size)} جهاز", { nav.navigate(InventoryUnitsR(item = id, status = unitFilter.ifEmpty { null })) },
                            Modifier.fillMaxWidth(), icon = Lucide.ScanBarcode, tone = Tone.Neutral, height = 48.dp,
                        )
                    }
                }
            }
            item(key = "moves-title") {
                SectionTitle("الحركات") {
                    if (d.movements.isNotEmpty()) ActionChip("السجل الكامل", Lucide.History, { nav.navigate(InventoryMovesR(item = id)) })
                }
            }
            item(key = "moves") {
                if (d.movements.isEmpty()) {
                    Glass(Modifier.fillMaxWidth()) { Text("لا حركات", style = Theme.t.body, color = c.textDim) }
                } else {
                    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                        val shown = d.movements.take(12)
                        shown.forEachIndexed { n, m ->
                            MoveRow(m, showItem = false)
                            if (n < shown.lastIndex) Hairline()
                        }
                    }
                }
            }
            i.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { text ->
                item(key = "notes") {
                    Glass(Modifier.fillMaxWidth()) {
                        Text("ملاحظات", style = Theme.t.label, color = c.textDim)
                        Spacer(Modifier.height(6.dp))
                        Text(text, style = Theme.t.body, color = c.text)
                    }
                }
            }
            item(key = "info") {
                InfoCard(
                    listOf(
                        "الرمز" to i.sku?.takeIf { it.isNotBlank() },
                        "تكلفة الوحدة" to i.cost?.let { Fmt.money(it, currency) },
                        "الحد الأدنى" to i.minQty?.let { "${Fmt.num(it)} ${i.unit}" },
                        "أُضيف" to i.createdAt?.let { Fmt.date(it) },
                    ).filter { it.second != null },
                )
            }
            if (d.can.manage) {
                item(key = "delete") {
                    Button("حذف الصنف", { confirmDelete = true }, Modifier.fillMaxWidth(), icon = Lucide.Trash2, tone = Tone.Danger, loading = run.isBusy("delete"), height = 48.dp)
                }
            }
        }
    }

    val d = load.data ?: return
    val i = d.item
    move?.let { type ->
        if (i.serial) {
            SerialsSheet(i, currency, run.isBusy("move"), run::err, { move = null }) { body ->
                run.run("move", onDone = { move = null; loader.refresh(silent = true) }) { app.repo.inventoryMove(id, body) }
            }
        } else {
            MoveSheet(type, i, d.sites, currency, run.isBusy("move"), run::err, { move = null }) { body, subText, subId ->
                run.run("move", onDone = { move = null; loader.refresh(silent = true) }) {
                    app.repo.inventoryMove(id, body + ("subscriber_id" to app.repo.subscriberId(subText, subId)))
                }
            }
        }
    }
    action?.let { (u, a) ->
        UnitActionSheet(u, a, d.sites, d.routers, run.isBusy("unit"), run::err, { action = null }) { body, subText, subId ->
            run.run("unit", onDone = { action = null; loader.refresh(silent = true) }) {
                app.repo.unitAction(u.id, body + ("subscriber_id" to app.repo.subscriberId(subText, subId)))
            }
        }
    }
    if (editing) {
        ItemSheet(
            i, d.categories, d.unitsList, currency, run.isBusy("save"), run.isBusy("delete"), run::err,
            onDismiss = { editing = false }, onDelete = { editing = false; confirmDelete = true },
        ) { body ->
            run.run("save", onDone = { editing = false; loader.refresh(silent = true) }) { app.repo.inventorySave(id, body) }
        }
    }
    if (confirmDelete) {
        Confirm(
            "حذف ${i.name}؟", if (i.serial) "يُحذف مع أجهزته وسجل حركاته." else "يُحذف مع سجل حركاته.", confirm = "حذف", danger = true,
            onDismiss = { confirmDelete = false },
        ) {
            confirmDelete = false
            run.run("delete", onDone = { nav.popBackStack() }) { app.repo.inventoryDelete(id) }
        }
    }
}

/** رأس الصنف: الرصيد بوحدته، ومقارنته بالحد الأدنى، والقيمة وإجمالي الحركات */
@Composable
private fun StockHead(d: InventoryDetail, currency: String) {
    val c = Theme.c
    val i = d.item
    val tint = if (i.low) c.warning else stockColor(c, i.category)
    val min = i.minQty
    Glass(Modifier.fillMaxWidth(), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(stockIcon(i.category), tint, size = 52.dp, iconSize = 24.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("الرصيد", style = Theme.t.label, color = c.textDim)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(Fmt.num(i.qty), style = Theme.t.hero.copy(fontSize = Theme.t.hero.fontSize * 0.7f), color = if (i.low) c.warning else c.text, maxLines = 1)
                    Spacer(Modifier.width(6.dp))
                    Text(i.unit, style = Theme.t.body, color = c.textDim, modifier = Modifier.padding(bottom = 6.dp))
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!i.active) Tag("موقوف", c.textDim, icon = Lucide.Ban)
                if (i.low) Tag("منخفض", c.warning, icon = Lucide.TriangleAlert)
                if (i.serial) Tag("مرقّم", c.info, icon = Lucide.Barcode)
            }
        }
        if (min != null && min > 0) {
            Spacer(Modifier.height(14.dp))
            Meter((i.qty / (min * 3)).toFloat().coerceIn(0f, 1f), Modifier.fillMaxWidth(), color = tint, height = 6.dp)
            Spacer(Modifier.height(6.dp))
            Text("الحد الأدنى ${Fmt.num(min)} ${i.unit}", style = Theme.t.caption, color = c.textDim)
        }
        Spacer(Modifier.height(14.dp))
        Hairline()
        Spacer(Modifier.height(12.dp))
        Row {
            Figure(Fmt.num(d.stats.received), "أُدخل", Modifier.weight(1f), color = c.success)
            Figure(Fmt.num(d.stats.issued), "صُرف", Modifier.weight(1f), color = c.info)
            Figure(Fmt.num(d.stats.damaged), "تالف", Modifier.weight(1f), color = if (d.stats.damaged > 0) c.danger else c.textDim)
        }
        i.cost?.let { cost ->
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Banknote, null, tint = c.textDim, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("قيمة الرصيد", style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
                Text(Fmt.money(cost * i.qty, currency), style = Theme.t.bodyStrong, color = c.text)
            }
        }
    }
}

/** أجهزة الصنف في بطاقة واحدة، مع إجراء سريع لكل جهاز */
@Composable
private fun UnitsCard(units: List<InvUnit>, onOpen: (InvUnit) -> Unit, onAction: ((InvUnit, String) -> Unit)?) {
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
        units.forEachIndexed { n, u ->
            UnitLine(u, showItem = false, onClick = { onOpen(u) }, onAction = onAction?.let { f -> { a: String -> f(u, a) } })
            if (n < units.lastIndex) Hairline()
        }
    }
}

/** سطر جهاز مرقّم: الرقم التسلسلي وحالته ومكانه */
@Composable
internal fun UnitLine(u: InvUnit, showItem: Boolean, onClick: () -> Unit, onAction: ((String) -> Unit)?) {
    val c = Theme.c
    val tint = unitColor(c, u.status)
    Row(Modifier.fillMaxWidth().pressable(haptic = false, onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconOrb(unitIcon(u.status), tint, size = 36.dp, iconSize = 17.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(u.serial, style = Theme.t.mono, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = listOfNotNull(if (showItem) u.item else null, u.statusLabel.ifBlank { null }, unitPlace(u)).joinToString(" · ")
            Text(sub, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onAction != null) {
            if (u.status == "stock") {
                RoundIcon(Lucide.PackageMinus, { onAction("install") }, tint = c.primary, size = 34.dp)
            } else {
                RoundIcon(Lucide.Undo2, { onAction("return") }, tint = c.textDim, size = 34.dp)
            }
        }
    }
}

/** سطر حركة: نوعها وكميتها والرصيد بعدها، ومن أين وإلى من */
@Composable
internal fun MoveRow(m: Movement, showItem: Boolean, timeOnly: Boolean = false) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
        IconOrb(moveIcon(m.type), moveColor(c, m.type), size = 36.dp, iconSize = 17.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (showItem) m.item ?: m.label else m.label, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val where = listOfNotNull(
                if (showItem) m.label else null,
                m.serial?.let { Fmt.ltr(it) },
                m.site, m.subscriber,
                m.receiver?.takeIf { it.isNotBlank() }?.let { "المستلم $it" },
            ).joinToString(" · ")
            if (where.isNotEmpty()) Text(where, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            m.notes?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            Text(
                listOfNotNull(m.employee, if (timeOnly) Fmt.time(m.createdAt) else Fmt.dateTime(m.createdAt)).joinToString(" · "),
                style = Theme.t.caption, color = c.textFaint, maxLines = 1,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            val color = when {
                m.qty > 0 -> c.success
                m.qty < 0 -> c.danger
                else -> c.textDim
            }
            Text(Fmt.signed(m.qty), style = Theme.t.bodyStrong, color = color, maxLines = 1)
            m.unit?.let { Text(it, style = Theme.t.caption, color = c.textFaint, maxLines = 1) }
            m.balance?.let { Text("الرصيد ${Fmt.num(it)}", style = Theme.t.caption, color = c.textFaint, maxLines = 1) }
        }
    }
}

// ---------------------------------------------------------------------
// النوافذ
// ---------------------------------------------------------------------

/** إضافة صنف أو تعديله */
@Composable
private fun ItemSheet(
    item: InventoryRow,
    categories: List<KeyLabel>,
    units: List<KeyLabel>,
    currency: String,
    saving: Boolean,
    deleting: Boolean,
    err: (String) -> String?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (Map<String, Any?>) -> Unit,
) {
    val c = Theme.c
    val editing = item.id > 0
    var name by rememberSaveable { mutableStateOf(item.name) }
    var category by rememberSaveable { mutableStateOf(item.category) }
    var unit by rememberSaveable { mutableStateOf(item.unitKey) }
    var serial by rememberSaveable { mutableStateOf(item.serial) }
    var sku by rememberSaveable { mutableStateOf(item.sku.orEmpty()) }
    var min by rememberSaveable { mutableStateOf(Fmt.plain(item.minQty)) }
    var cost by rememberSaveable { mutableStateOf(Fmt.plain(item.cost)) }
    var opening by rememberSaveable { mutableStateOf("") }
    var serials by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf(item.notes.orEmpty()) }
    var active by rememberSaveable { mutableStateOf(item.active) }
    val unitName = units.firstOrNull { it.key == unit }?.label ?: unitLabel(unit)
    val tracks = if (editing) item.serial else serial && unit == "piece"

    Sheet(if (editing) "تعديل الصنف" else "صنف جديد", onDismiss) {
        Field(name, { name = it.take(120) }, "اسم الصنف", icon = Lucide.Package, error = err("name"))
        Spacer(Modifier.height(14.dp))
        Text("التصنيف", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Grid(categories, columns = 3, spacing = 8) { cat, m ->
            val on = cat.key == category
            val tint = stockColor(c, cat.key)
            Column(
                m
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (on) tint.copy(alpha = 0.16f) else c.surfaceHigh)
                    .border(if (on) 1.5.dp else 1.dp, if (on) tint.copy(alpha = 0.7f) else c.stroke, RoundedCornerShape(16.dp))
                    .pressable { category = cat.key }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(stockIcon(cat.key), null, tint = if (on) tint else c.textDim, modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(5.dp))
                Text(cat.label, style = Theme.t.caption, color = if (on) tint else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        err("category")?.let { Text(it, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(top = 4.dp)) }
        Spacer(Modifier.height(14.dp))
        if (tracks && editing) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Barcode, null, tint = c.info, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("صنف مرقّم · ${unitName}", style = Theme.t.label, color = c.textDim)
            }
        } else {
            ChoiceRow("الوحدة", units, units.firstOrNull { it.key == unit }, { it.label }, { unit = it.key })
            if (!editing && unit == "piece") {
                Spacer(Modifier.height(8.dp))
                ToggleRow("أجهزة مرقّمة", serial, { serial = it }, icon = Lucide.Barcode)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(min, { min = it }, "الحد الأدنى", Modifier.weight(1f), keyboard = KeyboardType.Decimal, ltr = true, error = err("min_qty"))
            Field(
                cost, { cost = it }, "تكلفة الوحدة", Modifier.weight(1f), keyboard = KeyboardType.Decimal, ltr = true, error = err("unit_cost"),
                trailing = { Text(currency, style = Theme.t.label, color = c.textDim) },
            )
        }
        Spacer(Modifier.height(12.dp))
        Field(sku, { sku = it.take(60) }, "الرمز", icon = Lucide.Hash, ltr = true, error = err("sku"))
        if (!editing) {
            Spacer(Modifier.height(12.dp))
            if (tracks) {
                Field(serials, { serials = it }, "الأرقام التسلسلية", icon = Lucide.Barcode, ltr = true, singleLine = false, minLines = 4)
                SerialCount(serials)
            } else {
                Field(
                    opening, { opening = it }, "الرصيد الافتتاحي", icon = Lucide.PackagePlus, keyboard = KeyboardType.Decimal, ltr = true,
                    trailing = { Text(unitName, style = Theme.t.label, color = c.textDim) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, error = err("notes"))
        if (editing) {
            Spacer(Modifier.height(8.dp))
            ToggleRow("الصنف نشط", active, { active = it }, icon = Lucide.Power)
        }
        Spacer(Modifier.height(18.dp))
        Button(
            "حفظ", {
                onSave(
                    mapOf(
                        "name" to name.trim(), "category" to category, "unit" to unit, "sku" to sku.trim(),
                        "min_qty" to min.trim(), "unit_cost" to cost.trim(), "notes" to notes.trim(),
                        "track_serial" to tracks.takeIf { !editing },
                        "opening_qty" to opening.trim().takeIf { !editing && !tracks && it.isNotEmpty() },
                        "serials" to serials.takeIf { !editing && tracks && it.isNotBlank() },
                        "is_active" to active.takeIf { editing },
                    ),
                )
            },
            Modifier.fillMaxWidth(), icon = Lucide.Save, loading = saving, enabled = name.isNotBlank(),
        )
        if (onDelete != null) {
            Spacer(Modifier.height(10.dp))
            Button("حذف الصنف", onDelete, Modifier.fillMaxWidth(), icon = Lucide.Trash2, tone = Tone.Danger, loading = deleting, height = 48.dp)
        }
    }
}

/** عدد الأرقام التسلسلية المكتوبة (سطر لكل جهاز) */
@Composable
private fun SerialCount(text: String) {
    val n = text.lines().count { it.isNotBlank() }
    if (n > 0) Text("${Fmt.int(n)} جهاز", style = Theme.t.caption, color = Theme.c.info, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
}

/** حركة على صنف عادي: إدخال، صرف، إرجاع، تالف، أو تسوية جرد */
@Composable
private fun MoveSheet(
    type: String,
    item: InventoryRow,
    sites: List<IdName>,
    currency: String,
    busy: Boolean,
    err: (String) -> String?,
    onDismiss: () -> Unit,
    onSave: (Map<String, Any?>, String, Long?) -> Unit,
) {
    val c = Theme.c
    val adjust = type == "adjust"
    var qty by rememberSaveable(type) { mutableStateOf("") }
    var cost by rememberSaveable(type) { mutableStateOf(Fmt.plain(item.cost)) }
    var site by rememberSaveable(type) { mutableStateOf<Long?>(null) }
    var subText by rememberSaveable(type) { mutableStateOf("") }
    var subId by rememberSaveable(type) { mutableStateOf<Long?>(null) }
    var receiver by rememberSaveable(type) { mutableStateOf("") }
    var notes by rememberSaveable(type) { mutableStateOf("") }
    val n = Fmt.toDouble(qty)

    Sheet(moveTitle(type), onDismiss) {
        Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconOrb(moveIcon(type), moveColor(c, type), size = 40.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("الرصيد ${Fmt.num(item.qty)} ${item.unit}", style = Theme.t.caption, color = c.textDim)
            }
        }
        Field(
            qty, { qty = it }, if (adjust) "الرصيد الفعلي" else "الكمية", icon = Lucide.Hash, keyboard = KeyboardType.Decimal, ltr = true,
            error = err("qty"), trailing = { Text(item.unit, style = Theme.t.label, color = c.textDim) },
        )
        if (adjust && n != null && n >= 0 && n != item.qty) {
            Text(
                "الفرق ${Fmt.signed(n - item.qty)} ${item.unit}", style = Theme.t.caption, color = if (n > item.qty) c.success else c.danger,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp),
            )
        }
        if (type == "in") {
            Spacer(Modifier.height(12.dp))
            Field(
                cost, { cost = it }, "تكلفة الوحدة", icon = Lucide.Banknote, keyboard = KeyboardType.Decimal, ltr = true, error = err("unit_cost"),
                trailing = { Text(currency, style = Theme.t.label, color = c.textDim) },
            )
        }
        if (type == "out" || type == "return") {
            if (sites.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Picker("الموقع", sites, sites.firstOrNull { it.id == site }, IdName::name, { site = it.id }, icon = Lucide.RadioTower, allowNone = "بدون", onNone = { site = null })
            }
            Spacer(Modifier.height(12.dp))
            SubscriberField(subText, { subText = it }, { subId = it?.id }, error = err("subscriber"))
        }
        if (type == "out") {
            Spacer(Modifier.height(12.dp))
            Field(receiver, { receiver = it.take(120) }, "المستلم", icon = Lucide.UserRoundCheck)
        }
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText)
        Spacer(Modifier.height(18.dp))
        Button(
            "تسجيل", {
                onSave(
                    mapOf(
                        "type" to type, "qty" to qty.trim(),
                        "unit_cost" to cost.trim().takeIf { type == "in" && it.isNotEmpty() },
                        "site_id" to site.takeIf { type == "out" || type == "return" },
                        "receiver" to receiver.trim().takeIf { type == "out" && it.isNotEmpty() },
                        "notes" to notes.trim().takeIf { it.isNotEmpty() },
                    ),
                    if (type == "out" || type == "return") subText else "", subId,
                )
            },
            Modifier.fillMaxWidth(), icon = Lucide.Check, loading = busy, enabled = qty.isNotBlank(),
        )
    }
}

/** إدخال أجهزة مرقّمة: سطر لكل جهاز (الرقم التسلسلي ثم MAC اختيارياً) */
@Composable
private fun SerialsSheet(item: InventoryRow, currency: String, busy: Boolean, err: (String) -> String?, onDismiss: () -> Unit, onSave: (Map<String, Any?>) -> Unit) {
    val c = Theme.c
    var serials by rememberSaveable { mutableStateOf("") }
    var cost by rememberSaveable { mutableStateOf(Fmt.plain(item.cost)) }
    var notes by rememberSaveable { mutableStateOf("") }
    Sheet("إدخال أجهزة", onDismiss) {
        Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.ScanBarcode, c.success, size = 40.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("في المخزن ${Fmt.num(item.qty)} ${item.unit}", style = Theme.t.caption, color = c.textDim)
            }
        }
        Field(serials, { serials = it }, "الأرقام التسلسلية", icon = Lucide.Barcode, ltr = true, singleLine = false, minLines = 5, error = err("qty") ?: err("serials"))
        SerialCount(serials)
        Spacer(Modifier.height(12.dp))
        Field(
            cost, { cost = it }, "تكلفة الوحدة", icon = Lucide.Banknote, keyboard = KeyboardType.Decimal, ltr = true,
            trailing = { Text(currency, style = Theme.t.label, color = c.textDim) },
        )
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText)
        Spacer(Modifier.height(18.dp))
        Button(
            "إدخال", {
                onSave(mapOf("type" to "in", "serials" to serials, "unit_cost" to cost.trim().ifEmpty { null }, "notes" to notes.trim().ifEmpty { null }))
            },
            Modifier.fillMaxWidth(), icon = Lucide.PackagePlus, loading = busy, enabled = serials.isNotBlank(),
        )
    }
}

/** تغيير حالة جهاز: تركيب، إرجاع إلى المخزن، تالف، مفقود */
@Composable
internal fun UnitActionSheet(
    u: InvUnit,
    action: String,
    sites: List<IdName>,
    routers: List<IdName>,
    busy: Boolean,
    err: (String) -> String?,
    onDismiss: () -> Unit,
    onSave: (Map<String, Any?>, String, Long?) -> Unit,
) {
    val c = Theme.c
    val install = action == "install"
    var site by rememberSaveable(action) { mutableStateOf<Long?>(null) }
    var router by rememberSaveable(action) { mutableStateOf<Long?>(null) }
    var subText by rememberSaveable(action) { mutableStateOf("") }
    var subId by rememberSaveable(action) { mutableStateOf<Long?>(null) }
    var receiver by rememberSaveable(action) { mutableStateOf("") }
    var notes by rememberSaveable(action) { mutableStateOf("") }
    val (title, icon, tint) = when (action) {
        "install" -> Triple("تركيب الجهاز", Lucide.PackageMinus, c.primary)
        "return" -> Triple("إرجاع إلى المخزن", Lucide.Undo2, c.info)
        "faulty" -> Triple("تسجيل تلف", Lucide.TriangleAlert, c.danger)
        else -> Triple("تسجيل فقد", Lucide.CircleAlert, c.warning)
    }
    val ready = !install || site != null || router != null || subText.isNotBlank() || receiver.isNotBlank()
    Sheet(title, onDismiss) {
        Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, tint, size = 40.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(u.serial, style = Theme.t.mono, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(u.item, u.statusLabel.ifBlank { null }).joinToString(" · "), style = Theme.t.caption, color = c.textDim, maxLines = 1)
            }
        }
        if (install) {
            if (sites.isNotEmpty()) {
                Picker("الموقع", sites, sites.firstOrNull { it.id == site }, IdName::name, { site = it.id }, icon = Lucide.RadioTower, allowNone = "بدون", onNone = { site = null })
                Spacer(Modifier.height(12.dp))
            }
            if (routers.isNotEmpty()) {
                Picker("جهاز MikroTik", routers, routers.firstOrNull { it.id == router }, IdName::name, { router = it.id }, icon = Lucide.Router, allowNone = "بدون", onNone = { router = null })
                Spacer(Modifier.height(12.dp))
            }
            SubscriberField(subText, { subText = it }, { subId = it?.id }, error = err("subscriber"))
            Spacer(Modifier.height(12.dp))
            Field(receiver, { receiver = it.take(120) }, "المستلم أو الفنّي", icon = Lucide.UserRoundCheck)
            Spacer(Modifier.height(12.dp))
        }
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText)
        err("action")?.let { Text(it, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(top = 6.dp, start = 4.dp)) }
        Spacer(Modifier.height(18.dp))
        Button(
            "تأكيد", {
                onSave(
                    mapOf(
                        "action" to action,
                        "site_id" to site.takeIf { install },
                        "router_id" to router.takeIf { install },
                        "receiver" to receiver.trim().takeIf { install && it.isNotEmpty() },
                        "notes" to notes.trim().takeIf { it.isNotEmpty() },
                    ),
                    if (install) subText else "", subId,
                )
            },
            Modifier.fillMaxWidth(), icon = Lucide.Check, tone = if (action == "faulty") Tone.Danger else Tone.Brand, loading = busy, enabled = ready,
        )
    }
}
