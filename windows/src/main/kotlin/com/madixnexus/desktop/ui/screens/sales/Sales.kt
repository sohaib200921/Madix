package com.madixnexus.desktop.ui.screens.sales

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.data.CardRow
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.data.SaleRow
import com.madixnexus.desktop.data.SalesPage
import com.madixnexus.desktop.data.SalesSummary
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.PageResult
import com.madixnexus.desktop.ui.Params
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.DateField
import com.madixnexus.desktop.ui.components.DayHeader
import com.madixnexus.desktop.ui.components.ExportSheet
import com.madixnexus.desktop.ui.components.Faded
import com.madixnexus.desktop.ui.components.FilterChips
import com.madixnexus.desktop.ui.components.FitText
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.HeroShape
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.TileShape
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.dayHeads
import com.madixnexus.desktop.ui.components.gleam
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.paged
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberCopy
import com.madixnexus.desktop.ui.components.rememberExporter
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.components.sideScroll
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.l
import com.madixnexus.desktop.ui.nav.CardR
import com.madixnexus.desktop.ui.nav.DistributorR
import com.madixnexus.desktop.ui.nav.NewSaleR
import com.madixnexus.desktop.ui.nav.PrintR
import com.madixnexus.desktop.ui.nav.SaleR
import com.madixnexus.desktop.ui.nav.SalesR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.rememberPager
import com.madixnexus.desktop.ui.s
import com.madixnexus.desktop.ui.screens.cards.CardItem
import com.madixnexus.desktop.ui.screens.more.modulesFor
import com.madixnexus.desktop.ui.theme.Brand
import com.madixnexus.desktop.ui.shell.dockClearance
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.hex
import kotlinx.coroutines.flow.filter

private val Types = listOf("" to "الكل", "direct" to "مباشر", "distributor" to "لموزعين")
private val SheetFilters = listOf("from", "to", "status", "category", "employee", "distributor")

internal fun saleType(type: String) = if (type == "distributor") "لموزع" else "بيع مباشر"

/** صافي سعر الوحدة بعد الخصم */
internal fun net(price: Double, discount: Double) = price * (1 - discount.coerceIn(0.0, 100.0) / 100)

// ---------------------------------------------------------------------
// قائمة المبيعات
// ---------------------------------------------------------------------

@Composable
fun SalesScreen(distributor: Long? = null, root: Boolean = false) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val currency = s.network?.currency ?: "₪"
    val pager = rememberPager("sales:$distributor", mapOf("distributor" to distributor)) { page, f ->
        val r = app.repo.sales(page, f)
        PageResult(r.items, r.hasMore, r.total, r)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val meta = st.extra as? SalesPage
    // قوائم التصفية تأتي مع الصفحة الأولى فقط؛ نحتفظ بآخرها
    var lists by remember { mutableStateOf<SalesPage?>(null) }
    LaunchedEffect(meta) { if (meta?.categories != null) lists = meta }
    var filters by rememberSaveable { mutableStateOf(false) }
    val links = remember(s.user, s.features, c, root) {
        if (!root) emptyList() else modulesFor(s, c).firstOrNull { it.title == "المالية" }?.items.orEmpty().filter { it.route !is SalesR }
    }
    val heads = remember(st.items) { dayHeads(st.items, { it.id }) { it.createdAt } }
    val distName = distributor?.let { id -> lists?.distributors?.firstOrNull { it.id == id }?.name }
    val canSell = s.can("sales.create")
    RefreshOnReturn { pager.refresh(silent = true) }

    Screen(
        distName ?: "المبيعات",
        subtitle = if (st.total > 0) "${Fmt.int(st.total)} عملية" else null,
        back = !root,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        bottomPadding = if (root) 40.dp else 120.dp,
        actions = {
            RoundIcon(Lucide.SlidersHorizontal, { filters = true }, badge = SheetFilters.count { k -> f.s(k).isNotBlank() && !(k == "distributor" && distributor != null) }, label = "تصفية")
            if (canSell) RoundIcon(Lucide.Plus, { nav.navigate(NewSaleR(distributor)) }, tint = c.primary, label = "إضافة")
        },
    ) {
        if (links.isNotEmpty()) item(key = "links") {
            Row(Modifier.fillMaxWidth().sideScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                links.forEach { m -> ActionChip(m.label, m.icon, { nav.navigate(m.route) }, tint = m.tint) }
            }
        }
        if (distributor == null && meta != null) item(key = "today") {
            Today(meta.todayTotal, meta.todayQty, currency, if (canSell) ({ nav.navigate(NewSaleR()) }) else null)
        }
        meta?.let { m -> item(key = "summary") { Summary(m.summary, currency) } }
        item(key = "types") { FilterChips(Types, f.s("type"), { pager.filter("type", it.ifEmpty { null }) }) }
        paged(st, pager::more, pager::retry, Lucide.ShoppingCart, "لا توجد مبيعات", key = { it.id }, skeletonHeight = 76.dp) { row ->
            Column {
                if (row.id in heads) DayHeader(row.createdAt)
                SaleItem(row, currency) { nav.navigate(SaleR(row.id)) }
            }
        }
    }

    if (filters) SalesFilters(f, lists, distributor == null, { filters = false }) { k, v -> pager.filter(k, v) }
}

/** مبيعات اليوم رقماً كبيراً، وزر البيع بجانبه */
@Composable
private fun Today(total: Double, qty: Int, currency: String, onSell: (() -> Unit)?) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), shape = HeroShape, padding = PaddingValues(start = 21.dp, end = 21.dp, top = 17.dp, bottom = 19.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("مبيعات اليوم", style = Theme.t.body, color = c.textDim)
                FitText(Fmt.money(total, currency), Theme.t.hero, c.text)
                Spacer(Modifier.height(6.dp))
                Tag("${Fmt.int(qty)} كرت", c.info, icon = Lucide.Ticket)
            }
            if (onSell != null) {
                Spacer(Modifier.width(14.dp))
                Box(Modifier.size(62.dp).gleam(CircleShape).pressable(scaleTo = 0.92f, onClick = onSell), contentAlignment = Alignment.Center) {
                    Icon(Lucide.ShoppingCart, "بيع", tint = c.skin.ink, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
private fun Summary(m: SalesSummary, currency: String) {
    val c = Theme.c
    val unpaid = (m.total - m.paid).coerceAtLeast(0.0)
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 6.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Cell(Fmt.int(m.ops), "عملية", Modifier.weight(1f))
            Divider()
            Cell(Fmt.int(m.cards), "كرت", Modifier.weight(1f))
            Divider()
            Cell(Fmt.shortMoney(m.total, currency), "الإجمالي", Modifier.weight(1.4f), c.success)
            if (unpaid > 0.004) {
                Divider()
                Cell(Fmt.shortMoney(unpaid, currency), "غير مدفوع", Modifier.weight(1.4f), c.violet)
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 4.dp).background(Theme.c.stroke))
}

@Composable
private fun Cell(value: String, label: String, modifier: Modifier, color: Color = Theme.c.text) {
    Column(modifier.padding(horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        FitText(value, Theme.t.number.copy(fontSize = 19.sp), color)
        Spacer(Modifier.height(4.dp))
        Text(label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1)
    }
}

@Composable
private fun SaleItem(row: SaleRow, currency: String, onClick: () -> Unit) {
    val c = Theme.c
    val cancelled = row.status == "cancelled"
    val unpaid = (row.total - row.paid).coerceAtLeast(0.0)
    Glass(
        Modifier.fillMaxWidth().alpha(if (cancelled) Faded else 1f), onClick = onClick, shape = TileShape,
        padding = PaddingValues(start = 12.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Ticket, hex(row.color), size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(row.category, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(6.dp))
                    Text(Fmt.ltr("× ${Fmt.int(row.quantity)}"), style = Theme.t.label, color = c.textDim)
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (row.type == "distributor") Lucide.Store else Lucide.User, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        listOfNotNull(row.distributor ?: row.customer ?: saleType(row.type), Fmt.time(row.createdAt)).dots(),
                        style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Fmt.money(row.total, currency), style = Theme.t.bodyStrong.copy(textDecoration = if (cancelled) TextDecoration.LineThrough else null),
                    color = c.text, maxLines = 1,
                )
                when {
                    cancelled -> Tag("ملغاة", c.danger)
                    unpaid > 0.004 -> Text("متبقي ${Fmt.money(unpaid, currency)}", style = Theme.t.caption, color = c.violet, maxLines = 1)
                    row.discount > 0 -> Text("خصم ${Fmt.percent(row.discount)}", style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SalesFilters(f: Params, lists: SalesPage?, showDistributor: Boolean, onDismiss: () -> Unit, onSet: (String, Any?) -> Unit) {
    val categories = lists?.categories.orEmpty()
    val employees = lists?.employees.orEmpty()
    val distributors = lists?.distributors.orEmpty()
    Sheet("تصفية", onDismiss) {
        ChoiceRow("الحالة", listOf("", "completed", "cancelled"), f.s("status"), { when (it) { "completed" -> "مكتملة"; "cancelled" -> "ملغاة"; else -> "الكل" } }, { onSet("status", it.ifEmpty { null }) })
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField(f.s("from"), { onSet("from", it.ifBlank { null }) }, "من", Modifier.weight(1f), clearable = true)
            DateField(f.s("to"), { onSet("to", it.ifBlank { null }) }, "إلى", Modifier.weight(1f), clearable = true)
        }
        Spacer(Modifier.height(12.dp))
        Picker("الباقة", categories, categories.firstOrNull { it.id == f.l("category") }, IdName::name, { onSet("category", it.id) }, icon = Lucide.Layers, allowNone = "الكل", onNone = { onSet("category", null) })
        if (showDistributor) {
            Spacer(Modifier.height(12.dp))
            Picker("الموزع", distributors, distributors.firstOrNull { it.id == f.l("distributor") }, IdName::name, { onSet("distributor", it.id) }, icon = Lucide.Store, allowNone = "الكل", onNone = { onSet("distributor", null) })
        }
        Spacer(Modifier.height(12.dp))
        Picker("الموظف", employees, employees.firstOrNull { it.id == f.l("employee") }, IdName::name, { onSet("employee", it.id) }, icon = Lucide.User, allowNone = "الكل", onNone = { onSet("employee", null) })
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("تم", onDismiss, Modifier.weight(1f), icon = Lucide.Check)
            Button("مسح", { SheetFilters.filter { it != "distributor" || showDistributor }.forEach { onSet(it, null) } }, Modifier.weight(1f), icon = Lucide.X, tone = Tone.Neutral)
        }
    }
}

// ---------------------------------------------------------------------
// تفاصيل عملية البيع: ملخصها، ثم الكروت المباعة
// ---------------------------------------------------------------------

@Composable
fun SaleScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val copy = rememberCopy()
    val ctx = LocalContext.current
    val (state, loader) = rememberLoader("sale:$id") { app.repo.sale(id) }
    val load by state
    var cancel by rememberSaveable { mutableStateOf(false) }
    var exporting by rememberSaveable { mutableStateOf(false) }
    val exporter = rememberExporter()
    val currency = s.network?.currency ?: "₪"

    fun text(sale: SaleRow, cards: List<CardRow>): String = buildString {
        appendLine("${sale.category} × ${cards.size}")
        cards.forEach { card ->
            val pw = card.password.takeIf { it.isNotBlank() && it != card.username }
            appendLine(if (pw != null) "${card.username}  ${pw}" else card.username)
        }
    }.trimEnd()

    Screen(
        "عملية ${Fmt.id(id)}",
        subtitle = load.data?.sale?.let { Fmt.dateTime(it.createdAt) },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 2, skeletonHeight = 260.dp) { d ->
            val sale = d.sale
            item(key = "receipt") { Receipt(sale, currency) }
            item(key = "acts") {
                Row(Modifier.fillMaxWidth().sideScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val dist = sale.distributorId
                    if (dist != null && s.can("distributors.view")) ActionChip(sale.distributor ?: "الموزع", Lucide.Store, { nav.navigate(DistributorR(dist)) }, tint = c.violet)
                    if (d.cards.isNotEmpty()) {
                        // كصفحة البيع في الموقع: طباعة كروت العملية وتصديرها
                        if (s.can("cards.print")) ActionChip("طباعة", Lucide.Printer, { nav.navigate(PrintR(sale = id, title = "كروت العملية ${Fmt.id(id)}")) }, tint = c.primary)
                        if (s.can("cards.export")) ActionChip("تصدير", Lucide.Download, { exporting = true }, tint = c.success, enabled = !exporter.busy)
                        ActionChip("نسخ الكروت", Lucide.ClipboardCopy, { copy(text(sale, d.cards)) }, tint = c.primary)
                        ActionChip("حفظ كملف نصي", Lucide.FileText, {
                            Share.file(ctx, "كروت-العملية-$id.txt", text(sale, d.cards).toByteArray(Charsets.UTF_8), "text/plain")
                        }, tint = c.accent)
                    }
                    if (d.can.cancel) ActionChip("إلغاء العملية", Lucide.CircleX, { cancel = true }, tint = c.danger)
                }
            }
            if (d.cards.isNotEmpty()) {
                item(key = "cards-title") { SectionTitle("الكروت") { Text(Fmt.int(d.cards.size), style = Theme.t.label, color = c.textDim) } }
                items(d.cards, key = { "c${it.id}" }) { card -> CardItem(card, onClick = { nav.navigate(CardR(card.id)) }) }
            }
        }
    }

    if (exporting) ExportSheet("تصدير كروت العملية", { exporting = false }) { csv ->
        exporting = false
        exporter.export("sales/$id/export", emptyMap(), csv)
    }

    if (cancel) {
        Confirm("إلغاء العملية وإعادة الكروت إلى المخزون؟", confirm = "إلغاء العملية", danger = true, onDismiss = { cancel = false }) {
            cancel = false
            run.run(key = "cancel", onDone = { loader.refresh(silent = true) }) { app.repo.saleCancel(id) }
        }
    }
}

/** ملخص العملية: الباقة والمبلغ والحالة، وتحت الخط تفاصيلها */
@Composable
private fun Receipt(sale: SaleRow, currency: String) {
    val c = Theme.c
    val color = hex(sale.color, c.primary)
    val cancelled = sale.status == "cancelled"
    val unpaid = (sale.total - sale.paid).coerceAtLeast(0.0)
    Glass(Modifier.fillMaxWidth(), shape = HeroShape, padding = PaddingValues(start = 21.dp, end = 21.dp, top = 18.dp, bottom = 20.dp), tint = color) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(color, size = 9.dp)
                Spacer(Modifier.width(8.dp))
                Text(sale.category, style = Theme.t.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(4.dp))
            FitText(Fmt.money(sale.total, currency), Theme.t.hero.copy(textDecoration = if (cancelled) TextDecoration.LineThrough else null), if (cancelled) c.textDim else c.text)
            Spacer(Modifier.height(8.dp))
            Tag(if (cancelled) "ملغاة" else "مكتملة", if (cancelled) c.danger else c.success, icon = if (cancelled) Lucide.CircleX else Lucide.CircleCheck)
        }
        Spacer(Modifier.height(16.dp))
        Hairline()
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Line("النوع", saleType(sale.type))
            sale.distributor?.let { Line("الموزع", it) }
            sale.customer?.takeIf { it.isNotBlank() }?.let { Line("الزبون", it) }
            Line("الكمية", Fmt.int(sale.quantity))
            Line("سعر الوحدة", Fmt.money(sale.unitPrice, currency))
            if (sale.discount > 0) {
                Line("الخصم", Fmt.percent(sale.discount))
                Line("بعد الخصم", Fmt.money(net(sale.unitPrice, sale.discount), currency))
            }
            Line("المدفوع", Fmt.money(sale.paid, currency), c.success)
            if (unpaid > 0.004) Line("المتبقي", Fmt.money(unpaid, currency), c.violet)
            sale.employee?.let { Line("الموظف", it) }
            sale.notes?.takeIf { it.isNotBlank() }?.let { Line("ملاحظات", it) }
        }
    }
}

@Composable
private fun Line(label: String, value: String, color: Color = Theme.c.text) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Theme.t.body, color = Theme.c.textDim, modifier = Modifier.weight(1f))
        Text(value, style = Theme.t.bodyStrong, color = color, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
