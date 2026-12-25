package com.madixnexus.android.ui.screens.sales

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Launch
import com.madixnexus.android.core.amountInput
import com.madixnexus.android.core.dots
import com.madixnexus.android.core.latin
import com.madixnexus.android.data.DistStats
import com.madixnexus.android.data.Distributor
import com.madixnexus.android.data.DistributorDetail
import com.madixnexus.android.data.DistributorRow
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.QtyRow
import com.madixnexus.android.data.StatementRow
import com.madixnexus.android.data.body
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Act
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.ActionGrid
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.Constellation
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ExportSheet
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.rememberExporter
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.DistributorFormR
import com.madixnexus.android.ui.nav.DistributorR
import com.madixnexus.android.ui.nav.NewSaleR
import com.madixnexus.android.ui.nav.SaleR
import com.madixnexus.android.ui.nav.SalesR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.admin.Avatar
import com.madixnexus.android.ui.screens.cards.NotesCard
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlin.math.abs

// ---------------------------------------------------------------------
// قائمة الموزعين
// ---------------------------------------------------------------------

@Composable
fun DistributorsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val currency = s.network?.currency ?: "₪"
    val (state, loader) = rememberLoader("distributors") { app.repo.distributors() }
    val load by state
    var query by rememberSaveable { mutableStateOf("") }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        "الموزعون",
        subtitle = load.data?.items?.size?.takeIf { it > 0 }?.let { "${Fmt.int(it)} موزع" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.can?.manage == true) RoundIcon(Lucide.Plus, { nav.navigate(DistributorFormR()) }, tint = c.primary) },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 5, skeletonHeight = 80.dp) { d ->
            if (d.items.isNotEmpty()) item(key = "owed") { Owed(d.items, currency) }
            if (d.items.size > 6) item(key = "search") { SearchBox(query, { query = it }) }
            val q = query.trim()
            val list = d.items.filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) || it.phone.orEmpty().contains(q) || it.area.orEmpty().contains(q, ignoreCase = true) }
            if (list.isEmpty()) item(key = "empty") { EmptyState(Lucide.Store, "لا يوجد موزعون") }
            items(list, key = { it.id }) { row -> DistributorCard(row, currency) { nav.navigate(DistributorR(row.id)) } }
        }
    }
}

/** ما على الموزعين مجتمعين، وما لهم، وعدد الكروت التي باعوها */
@Composable
private fun Owed(items: List<DistributorRow>, currency: String) {
    val c = Theme.c
    val owed = items.sumOf { it.balance.coerceAtLeast(0.0) }
    val credit = items.sumOf { (-it.balance).coerceAtLeast(0.0) }
    val debtors = items.count { it.balance > 0.004 }
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("مستحق على الموزعين", style = Theme.t.label, color = c.textDim)
                Spacer(Modifier.height(4.dp))
                FitText(Fmt.money(owed, currency), Theme.t.display, if (owed > 0) c.violet else c.text)
            }
            IconOrb(Lucide.HandCoins, c.violet, size = 52.dp)
        }
        Spacer(Modifier.height(12.dp))
        Chips {
            Tag("${Fmt.int(debtors)} عليهم مستحقات", c.violet, icon = Lucide.Users)
            if (credit > 0.004) Tag("لهم ${Fmt.money(credit, currency)}", c.success, icon = Lucide.Wallet)
            Tag("${Fmt.int(items.sumOf { it.sold })} كرت", c.info, icon = Lucide.Ticket)
        }
    }
}

@Composable
private fun DistributorCard(row: DistributorRow, currency: String, onClick: () -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth().alpha(if (row.active) 1f else 0.6f), onClick = onClick, shape = RoundedCornerShape(22.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(row.name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(row.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (!row.active) {
                        Spacer(Modifier.width(6.dp))
                        Tag("موقوف", c.textFaint)
                    }
                }
                Text(
                    listOfNotNull(row.area, row.phone).dots().ifBlank { "${Fmt.int(row.sold)} كرت" },
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(balanceText(row.balance, currency), style = Theme.t.bodyStrong, color = balanceColor(row.balance), maxLines = 1)
                Text("${Fmt.int(row.sold)} كرت", style = Theme.t.caption, color = c.textFaint)
            }
        }
    }
}

// ---------------------------------------------------------------------
// صفحة الموزع
// ---------------------------------------------------------------------

@Composable
fun DistributorScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val ctx = LocalContext.current
    val currency = s.network?.currency ?: "₪"
    val (state, loader) = rememberLoader("dist:$id") { app.repo.distributor(id) }
    val load by state
    var op by rememberSaveable { mutableStateOf<String?>(null) }
    var allRows by rememberSaveable { mutableStateOf(false) }
    val exporter = rememberExporter()
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        load.data?.distributor?.name ?: "الموزع",
        subtitle = load.data?.distributor?.area,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.can?.manage == true) RoundIcon(Lucide.Pencil, { nav.navigate(DistributorFormR(id)) }) },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 180.dp) { d ->
            val dist = d.distributor
            item(key = "hero") { Hero(dist, currency) }
            dist.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                item(key = "contact") {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionChip("اتصال", Lucide.Phone, { Launch.dial(ctx, phone) }, tint = c.success)
                        ActionChip("رسالة", Lucide.MessageSquare, { Launch.sms(ctx, phone) }, tint = c.info)
                    }
                }
            }
            item(key = "acts") {
                val acts = buildList {
                    if (d.can.payments) add(Act("دفعة", Lucide.Banknote, c.success) { op = "payment" })
                    if (s.can("sales.create") && dist.isActive) add(Act("بيع", Lucide.ShoppingCart, c.primary) { nav.navigate(NewSaleR(id)) })
                    if (s.can("sales.view")) add(Act("المبيعات", Lucide.ReceiptText, c.accent) { nav.navigate(SalesR(id)) })
                    if (d.can.manage) add(Act("حذف", Lucide.Trash2, c.danger) { op = "delete" })
                }
                if (acts.isNotEmpty()) ActionGrid(acts, columns = 4)
            }
            item(key = "stats") { Stats(d.stats, currency) }
            if (d.byCategory.isNotEmpty()) {
                item(key = "cats-title") { SectionTitle("حسب الباقة") }
                item(key = "cats") { Shares(d.byCategory, currency) }
            }
            if (d.stock.isNotEmpty()) {
                item(key = "stock-title") { SectionTitle("في يد الموزع") }
                item(key = "stock") { Stock(d.stock) }
            }
            dist.notes?.takeIf { it.isNotBlank() }?.let { notes -> item(key = "notes") { NotesCard(notes) } }
            if (d.statement.isNotEmpty()) {
                item(key = "st-title") {
                    SectionTitle("كشف الحساب") {
                        if (d.can.export) ActionChip("تصدير", Lucide.Download, { op = "export" }, tint = c.success, enabled = !exporter.busy)
                    }
                }
                val shown = if (allRows) d.statement else d.statement.take(8)
                itemsIndexed(shown, key = { i, _ -> "st$i" }) { _, row ->
                    StatementItem(row, currency, onOpen = if ((row.type == "sale" || row.type == "sale_paid") && s.can("sales.view")) ({ nav.navigate(SaleR(row.ref)) }) else null)
                }
                if (d.statement.size > 8) item(key = "st-more") {
                    Button(
                        if (allRows) "عرض أقل" else "عرض الكل (${Fmt.int(d.statement.size)})", { allRows = !allRows }, Modifier.fillMaxWidth(),
                        icon = if (allRows) Lucide.ChevronUp else Lucide.ChevronDown, tone = Tone.Neutral, height = 44.dp,
                    )
                }
            }
        }
    }

    val d = load.data ?: return
    when (op) {
        "payment" -> PaymentSheet(d, currency, run.busy != null, run::err, { op = null }) { amount, method, notes ->
            run.run(key = "payment", onDone = { op = null; loader.refresh(silent = true) }) { app.repo.distributorPayment(id, amount, method, notes) }
        }
        "export" -> ExportSheet("كشف حساب ${Fmt.iso(d.distributor.name)}", { op = null }) { csv ->
            op = null
            exporter.export("distributors/$id/statement", emptyMap(), csv)
        }
        "delete" -> Confirm("حذف ${d.distributor.name}؟", confirm = "حذف", danger = true, onDismiss = { op = null }) {
            op = null
            run.run(key = "delete", onDone = { nav.popBackStack() }) { app.repo.distributorDelete(id) }
        }
    }
}

@Composable
private fun Hero(d: Distributor, currency: String) {
    val shape = RoundedCornerShape(26.dp)
    val owes = d.balance > 0.004
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF312E81), Color(0xFF6D28D9), Color(0xFF0E7490))))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape),
    ) {
        Constellation(Modifier.matchParentSize(), color = Color.White, accent = Brand.Ice, count = 14, seed = d.id.toInt(), intensity = 0.45f)
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconOrb(Lucide.Store, Color.White, size = 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(d.name, style = Theme.t.title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(listOfNotNull(d.area, d.address).dots().ifBlank { Fmt.date(d.createdAt) }, style = Theme.t.caption, color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                when {
                    owes -> "عليه"
                    d.balance < -0.004 -> "له"
                    else -> "الرصيد"
                },
                style = Theme.t.label, color = Color.White.copy(alpha = 0.8f),
            )
            FitText(if (owes || d.balance < -0.004) Fmt.money(abs(d.balance), currency) else "مسدّد", Theme.t.display.copy(fontSize = 32.sp, lineHeight = 38.sp), Color.White)
            Spacer(Modifier.height(12.dp))
            Chips {
                if (d.discountPercent > 0) HeroPill("خصم ${Fmt.percent(d.discountPercent)}", Lucide.Percent)
                when {
                    d.commissionOff -> HeroPill("بلا عمولة", Lucide.BadgePercent)
                    (d.targetCards ?: 0) > 0 -> HeroPill("الهدف ${Fmt.int(d.targetCards)} كرت", Lucide.Target)
                }
                HeroPill(if (d.isActive) "نشط" else "موقوف", if (d.isActive) Lucide.CircleCheck else Lucide.Pause)
            }
        }
    }
}

@Composable
private fun HeroPill(text: String, icon: ImageVector) {
    Row(
        Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, style = Theme.t.label, color = Color.White)
    }
}

@Composable
private fun Stats(st: DistStats, currency: String) {
    val c = Theme.c
    val tiles = listOf(
        Triple(Lucide.Ticket, "الكروت المباعة", Fmt.int(st.cards)) to c.info,
        Triple(Lucide.ChartColumn, "قيمة المبيعات", Fmt.money(st.total, currency)) to c.primary,
        Triple(Lucide.Receipt, "العمليات", Fmt.int(st.ops)) to c.accent,
        Triple(Lucide.Banknote, "المدفوع", Fmt.money(st.paid, currency)) to c.success,
    )
    Grid(tiles, columns = 2) { (t, tint), m -> StatTile(t.first, t.second, t.third, tint, m) }
}

/** حصة كل باقة من مبيعات الموزع بأشرطة ملونة */
@Composable
private fun Shares(rows: List<QtyRow>, currency: String) {
    val c = Theme.c
    val max = rows.maxOf { it.qty }.coerceAtLeast(1)
    Glass(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { r ->
                val color = hex(r.color)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(8.dp))
                        Text(r.name, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${Fmt.int(r.qty)} كرت · ${Fmt.money(r.total, currency)}", style = Theme.t.caption, color = c.textDim)
                    }
                    Spacer(Modifier.height(6.dp))
                    Meter(r.qty.toFloat() / max, color = color, height = 7.dp)
                }
            }
        }
    }
}

/** الكروت التي استلمها الموزع: ما استُخدم منها وما بقي في يده */
@Composable
private fun Stock(rows: List<QtyRow>) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { r ->
                val color = hex(r.color)
                val left = (r.sold - r.used).coerceAtLeast(0)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(8.dp))
                        Text(r.name, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("بقي ${Fmt.int(left)}", style = Theme.t.label, color = if (left > 0) c.warning else c.textFaint)
                        Text("  ·  استُخدم ${Fmt.int(r.used)} من ${Fmt.int(r.sold)}", style = Theme.t.caption, color = c.textDim)
                    }
                    Spacer(Modifier.height(6.dp))
                    Meter(if (r.sold > 0) r.used.toFloat() / r.sold else 0f, color = color, height = 7.dp)
                }
            }
        }
    }
}

@Composable
private fun StatementItem(row: StatementRow, currency: String, onOpen: (() -> Unit)?) {
    val c = Theme.c
    val debit = row.debit > 0
    val (icon, tint) = when (row.type) {
        "sale" -> Lucide.ShoppingCart to c.primary
        "payment", "sale_paid" -> Lucide.Banknote to c.success
        "commission" -> Lucide.BadgePercent to c.warning
        "cancel", "sale_cancel" -> Lucide.Undo2 to c.danger
        else -> Lucide.Receipt to c.textDim
    }
    Glass(Modifier.fillMaxWidth(), onClick = onOpen, shape = RoundedCornerShape(18.dp), padding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, tint, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(row.description, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(Fmt.dateTime(row.date), style = Theme.t.caption, color = c.textFaint)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Fmt.signedMoney(if (debit) row.debit else -row.credit, currency),
                    style = Theme.t.bodyStrong, color = if (debit) c.text else c.success, maxLines = 1,
                )
                Text(balanceText(row.balance, currency), style = Theme.t.caption, color = balanceColor(row.balance), maxLines = 1)
            }
        }
    }
}

@Composable
private fun PaymentSheet(d: DistributorDetail, currency: String, busy: Boolean, err: (String) -> String?, onDismiss: () -> Unit, onSubmit: (String, String, String) -> Unit) {
    val c = Theme.c
    val balance = d.distributor.balance
    var amount by rememberSaveable { mutableStateOf(if (balance > 0) Fmt.plain(balance) else "") }
    var method by rememberSaveable { mutableStateOf(d.methods.firstOrNull()?.key ?: "cash") }
    var notes by rememberSaveable { mutableStateOf("") }
    val value = Fmt.toDouble(amount) ?: 0.0
    Sheet("دفعة من ${d.distributor.name}", onDismiss) {
        Field(amount, { amount = amountInput(it) }, "المبلغ", icon = Lucide.Coins, keyboard = KeyboardType.Decimal, ltr = true, error = err("amount"))
        if (d.methods.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            ChoiceRow("طريقة الدفع", d.methods.map { it.key }, method, { k -> d.methods.firstOrNull { it.key == k }?.label ?: k }, { method = it })
        }
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("الرصيد بعد الدفعة", style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
            Text(balanceText(balance - value, currency), style = Theme.t.bodyStrong, color = balanceColor(balance - value))
        }
        Spacer(Modifier.height(16.dp))
        Button("تسجيل الدفعة", { onSubmit(amount, method, notes.trim()) }, Modifier.fillMaxWidth(), icon = Lucide.Check, loading = busy, enabled = value > 0)
    }
}

// ---------------------------------------------------------------------
// نموذج الموزع
// ---------------------------------------------------------------------

class DistributorFormModel : ViewModel() {
    var ready = false
    var name by mutableStateOf("")
    var phone by mutableStateOf("")
    var address by mutableStateOf("")
    var areaId by mutableStateOf<Long?>(null)
    var discount by mutableStateOf("0")
    var target by mutableStateOf("")
    var commissionOff by mutableStateOf(false)
    var active by mutableStateOf(true)
    var notes by mutableStateOf("")

    fun fill(x: Distributor) {
        name = x.name
        phone = x.phone.orEmpty()
        address = x.address.orEmpty()
        areaId = x.areaId
        discount = Fmt.plain(x.discountPercent)
        target = x.targetCards?.toString().orEmpty()
        commissionOff = x.commissionOff
        active = x.isActive
        notes = x.notes.orEmpty()
    }

    /** الهدف والإعفاء من العمولة يُرسلان لخادم يعرضهما فقط: إرسالهما ناقصين يمسح المحفوظ */
    fun body(commission: Boolean): Map<String, Any?> = mapOf(
        "name" to name.trim(), "phone" to phone.trim(), "address" to address.trim(), "area_id" to areaId,
        "discount_percent" to discount.ifBlank { "0" }, "is_active" to active, "notes" to notes.trim(),
    ) + if (commission) mapOf("target_cards" to target, "commission_off" to commissionOff) else emptyMap()
}

/** [defaultTarget] فارغ من خادم لا يعرض هدف الموزع */
private data class DistForm(val distributor: Distributor?, val areas: List<IdName>, val defaultTarget: Int?)

@Composable
fun DistributorFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val vm: DistributorFormModel = viewModel(key = "dist-form:$id")
    val (state, loader) = rememberLoader("dist-form:$id") {
        if (id == null) app.repo.distributors().let { DistForm(null, it.areas, it.defaultTarget) }
        else app.repo.distributor(id).let { DistForm(it.distributor, it.areas, it.defaultTarget) }
    }
    val load by state

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        d.distributor?.let(vm::fill)
    }

    fun save() {
        val body = vm.body(commission = load.data?.defaultTarget != null)
        run.run(key = "save", onDone = { r ->
            val newId = r.newId
            if (id == null && newId != null) nav.navigate(DistributorR(newId)) { popUpTo<DistributorFormR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.distributorSave(id, body) }
    }

    Screen(
        if (id == null) "موزع جديد" else load.data?.distributor?.name ?: "تعديل الموزع",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (load.data != null) ({
            ActionBar {
                Button(if (id == null) "إضافة الموزع" else "حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"), enabled = vm.name.isNotBlank())
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 140.dp) { d ->
            item(key = "info") {
                Panel(Lucide.Store, "البيانات") {
                    Field(vm.name, { vm.name = it.take(120) }, "الاسم", icon = Lucide.Store, error = run.err("name"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.phone, { vm.phone = it.take(30) }, "الهاتف", icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = run.err("phone"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.address, { vm.address = it.take(255) }, "العنوان", icon = Lucide.House, error = run.err("address"))
                    Spacer(Modifier.height(12.dp))
                    Picker("المنطقة", d.areas, d.areas.firstOrNull { it.id == vm.areaId }, IdName::name, { vm.areaId = it.id }, icon = Lucide.MapPin, error = run.err("area_id"), allowNone = "بلا منطقة", onNone = { vm.areaId = null })
                }
            }
            item(key = "terms") {
                Panel(Lucide.Percent, "التعامل") {
                    Field(vm.discount, { vm.discount = amountInput(it, 6) }, "نسبة الخصم %", icon = Lucide.Percent, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("discount_percent"))
                    Spacer(Modifier.height(10.dp))
                    ChoiceRow(null, listOf("0", "5", "10", "15", "20"), vm.discount, { "$it%" }, { vm.discount = it })
                    Spacer(Modifier.height(12.dp))
                    if (d.defaultTarget != null) {
                        Field(
                            vm.target, { vm.target = it.latin().filter(Char::isDigit).take(7) }, "هدف الشهر (كروت)", icon = Lucide.Target, keyboard = KeyboardType.Number,
                            ltr = true, error = run.err("target_cards"), placeholder = d.defaultTarget.takeIf { it > 0 }?.toString(), enabled = !vm.commissionOff,
                        )
                        Spacer(Modifier.height(12.dp))
                        ToggleRow("بلا عمولة", vm.commissionOff, { vm.commissionOff = it }, icon = Lucide.BadgePercent)
                        Spacer(Modifier.height(10.dp))
                    }
                    ToggleRow("نشط", vm.active, { vm.active = it }, icon = Lucide.CircleCheck)
                }
            }
            item(key = "notes") {
                Panel(Lucide.FileText, "ملاحظات") {
                    Field(vm.notes, { vm.notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 2, error = run.err("notes"))
                }
            }
        }
    }
}
