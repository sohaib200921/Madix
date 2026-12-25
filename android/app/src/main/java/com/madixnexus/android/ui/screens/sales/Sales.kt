package com.madixnexus.android.ui.screens.sales

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.CardRow
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.SaleRow
import com.madixnexus.android.data.SalesPage
import com.madixnexus.android.data.SalesSummary
import com.madixnexus.android.data.with
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.Params
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.Constellation
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.DayHeader
import com.madixnexus.android.ui.components.ExportSheet
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.dayHeads
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberCopy
import com.madixnexus.android.ui.components.rememberExporter
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.l
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.DistributorR
import com.madixnexus.android.ui.nav.NewSaleR
import com.madixnexus.android.ui.nav.PrintR
import com.madixnexus.android.ui.nav.SaleR
import com.madixnexus.android.ui.nav.SalesR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.cards.CardItem
import com.madixnexus.android.ui.screens.more.modulesFor
import com.madixnexus.android.ui.shell.dockClearance
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.flow.filter
import kotlin.math.max
import kotlin.math.roundToInt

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
        bottomPadding = if (root) dockClearance() else 120.dp,
        actions = {
            RoundIcon(Lucide.SlidersHorizontal, { filters = true }, badge = SheetFilters.count { k -> f.s(k).isNotBlank() && !(k == "distributor" && distributor != null) })
            if (canSell) RoundIcon(Lucide.Plus, { nav.navigate(NewSaleR(distributor)) }, tint = c.primary)
        },
    ) {
        if (links.isNotEmpty()) item(key = "links") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

@Composable
private fun Today(total: Double, qty: Int, currency: String, onSell: (() -> Unit)?) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF0E7490))))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape),
    ) {
        Constellation(Modifier.matchParentSize(), color = Color.White, accent = Brand.Ice, count = 12, seed = 7, intensity = 0.4f)
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("مبيعات اليوم", style = Theme.t.label, color = Color.White.copy(alpha = 0.82f))
                Spacer(Modifier.height(4.dp))
                FitText(Fmt.money(total, currency), Theme.t.display, Color.White)
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Ticket, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${Fmt.int(qty)} كرت", style = Theme.t.label, color = Color.White)
                }
            }
            if (onSell != null) {
                Box(
                    Modifier.size(58.dp).clip(CircleShape).background(Color.White).pressable(onClick = onSell),
                    contentAlignment = Alignment.Center,
                ) { Icon(Lucide.ShoppingCart, null, tint = Color(0xFF047857), modifier = Modifier.size(24.dp)) }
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
            Cell(amount(m.total, currency), "الإجمالي", Modifier.weight(1.25f), c.success)
            if (unpaid > 0.004) {
                Divider()
                Cell(amount(unpaid, currency), "غير مدفوع", Modifier.weight(1.25f), c.violet)
            }
        }
    }
}

/** مبلغ مختصر بعملته: 12.4K ₪ */
private fun amount(v: Double, currency: String) = if (currency.isBlank()) Fmt.compact(v) else Fmt.iso("${Fmt.compact(v)}\u00A0$currency")

@Composable
private fun Divider() {
    Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 4.dp).background(Theme.c.stroke))
}

@Composable
private fun Cell(value: String, label: String, modifier: Modifier, color: Color = Theme.c.text) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        FitText(value, Theme.t.number.copy(fontSize = 19.sp), color)
        Spacer(Modifier.height(4.dp))
        Text(label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1)
    }
}

@Composable
private fun SaleItem(row: SaleRow, currency: String, onClick: () -> Unit) {
    val c = Theme.c
    val color = hex(row.color)
    val cancelled = row.status == "cancelled"
    val unpaid = (row.total - row.paid).coerceAtLeast(0.0)
    Glass(
        Modifier.fillMaxWidth().alpha(if (cancelled) 0.6f else 1f), onClick = onClick, shape = RoundedCornerShape(20.dp),
        padding = PaddingValues(start = 0.dp, end = 14.dp, top = 0.dp, bottom = 0.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(color))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(row.category, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(6.dp))
                    Text("× ${Fmt.int(row.quantity)}", style = Theme.t.bodyStrong, color = color)
                }
                Spacer(Modifier.height(3.dp))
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
// تفاصيل عملية البيع: إيصال بحافة مسننة، ثم الكروت المباعة
// ---------------------------------------------------------------------

/** شكل الإيصال: زوايا علوية مستديرة وحافة سفلية مسننة */
private class ReceiptShape(private val tooth: Dp = 9.dp, private val radius: Dp = 26.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val t = with(density) { tooth.toPx() }
        val r = with(density) { radius.toPx() }
        val n = max(1, (size.width / (t * 2.2f)).roundToInt())
        val step = size.width / n
        val path = Path().apply {
            moveTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            lineTo(size.width - r, 0f)
            quadraticTo(size.width, 0f, size.width, r)
            lineTo(size.width, size.height - t)
            var x = size.width
            repeat(n) {
                lineTo(x - step / 2, size.height)
                lineTo(x - step, size.height - t)
                x -= step
            }
            close()
        }
        return Outline.Generic(path)
    }

    override fun equals(other: Any?) = other is ReceiptShape && other.tooth == tooth && other.radius == radius
    override fun hashCode() = tooth.hashCode() * 31 + radius.hashCode()
}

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
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val dist = sale.distributorId
                    if (dist != null && s.can("distributors.view")) ActionChip(sale.distributor ?: "الموزع", Lucide.Store, { nav.navigate(DistributorR(dist)) }, tint = c.violet)
                    if (d.cards.isNotEmpty()) {
                        // كصفحة البيع في الموقع: طباعة كروت العملية وتصديرها
                        if (s.can("cards.print")) ActionChip("طباعة", Lucide.Printer, { nav.navigate(PrintR(sale = id, title = "كروت العملية ${Fmt.id(id)}")) }, tint = c.primary)
                        if (s.can("cards.export")) ActionChip("تصدير", Lucide.Download, { exporting = true }, tint = c.success, enabled = !exporter.busy)
                        ActionChip("نسخ الكروت", Lucide.ClipboardCopy, { copy(text(sale, d.cards)) }, tint = c.primary)
                        ActionChip("مشاركة", Lucide.Send, {
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text(sale, d.cards))
                            val _ = runCatching { ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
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

@Composable
private fun Receipt(sale: SaleRow, currency: String) {
    val c = Theme.c
    val color = hex(sale.color)
    val shape = remember { ReceiptShape() }
    val cancelled = sale.status == "cancelled"
    val unpaid = (sale.total - sale.paid).coerceAtLeast(0.0)
    val perforation = c.strokeStrong
    Column(Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.stroke, shape)) {
        Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(color.copy(alpha = 0.30f), Color.Transparent)))) {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(8.dp))
                    Text(sale.category, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(10.dp))
                FitText(Fmt.money(sale.total, currency), Theme.t.display.copy(fontSize = 34.sp, lineHeight = 40.sp, textDecoration = if (cancelled) TextDecoration.LineThrough else null), if (cancelled) c.textDim else c.text)
                Spacer(Modifier.height(8.dp))
                Tag(if (cancelled) "ملغاة" else "مكتملة", if (cancelled) c.danger else c.success, icon = if (cancelled) Lucide.CircleX else Lucide.CircleCheck)
            }
        }
        Box(
            Modifier.fillMaxWidth().height(1.dp).drawBehind {
                val inset = 20.dp.toPx()
                drawLine(perforation, Offset(inset, 0f), Offset(size.width - inset, 0f), strokeWidth = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
            },
        )
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
