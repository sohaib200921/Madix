package com.madixnexus.android.ui.screens.sales

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.DistributorLite
import com.madixnexus.android.data.SaleCategory
import com.madixnexus.android.data.SaleGroup
import com.madixnexus.android.data.SaleOptions
import com.madixnexus.android.data.SaleSelection
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.CardFilters
import com.madixnexus.android.ui.nav.NewSaleR
import com.madixnexus.android.ui.nav.SaleR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.screens.subs.digitsOnly
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.flow.filter

class NewSaleModel : ViewModel() {
    var ready = false
    var type by mutableStateOf("direct")
    var distributorId by mutableStateOf<Long?>(null)
    var customer by mutableStateOf("")
    var categoryId by mutableStateOf<Long?>(null)
    var quantity by mutableIntStateOf(10)
    /** null: سعر الباقة وخصم الموزع كما هما */
    var price by mutableStateOf<String?>(null)
    var discount by mutableStateOf<String?>(null)
    var paid by mutableStateOf("0")
    var notes by mutableStateOf("")
}

/** خيارات البيع، والكروت المحددة إن كان البيع منها */
private data class SaleSetup(val options: SaleOptions, val selection: SaleSelection?)

/**
 * عملية بيع: كمية من باقة، أو كروت محددة من قائمة الكروت (ids بأرقامها، أو filter لكل نتائج فلاترها) كما في الموقع:
 * التحديد يُرسل مع الطلب، والبيع منه يحتاج أن تكون الكروت المتاحة فيه من باقة واحدة.
 */
@Composable
fun NewSaleScreen(distributor: Long?, category: Long? = null, ids: String? = null, filter: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val currency = s.network?.currency ?: "₪"
    val selection: Map<String, Any?>? = remember(ids, filter) {
        when {
            ids != null -> mapOf("ids" to ids.split(',').mapNotNull { it.trim().toLongOrNull() }.filter { it > 0 }.distinct())
            filter != null -> CardFilters.decode(filter) + ("all_matching" to true)
            else -> null
        }
    }
    val selling = selection != null
    val key = "$distributor:$category:${ids?.hashCode()}:${filter?.hashCode()}"
    val vm: NewSaleModel = viewModel(key = "new-sale:$key")
    val (state, loader) = rememberLoader("sale-options:$key") { SaleSetup(app.repo.saleOptions(), selection?.let { app.repo.saleSelection(it) }) }
    val load by state

    LaunchedEffect(load.data) {
        val o = load.data?.options ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        // الباقة المطلوبة (بيع من باقة الدفعة)، وإلا أول باقة فيها كروت متاحة
        vm.categoryId = (o.categories.firstOrNull { it.id == category } ?: o.categories.firstOrNull { it.available > 0 } ?: o.categories.firstOrNull())?.id
        if (distributor != null && o.distributors.any { it.id == distributor }) {
            vm.type = "distributor"
            vm.distributorId = distributor
        }
    }

    val o = load.data?.options
    val group = load.data?.selection?.groups?.singleOrNull()
    val cat = o?.categories?.firstOrNull { it.id == vm.categoryId }
    val dist = o?.distributors?.firstOrNull { it.id == vm.distributorId }
    val toDistributor = vm.type == "distributor"
    val autoDiscount = if (toDistributor) dist?.discount ?: 0.0 else 0.0
    val priceText = vm.price ?: Fmt.plain((if (selling) group?.price else cat?.price) ?: 0.0)
    val discountText = vm.discount ?: Fmt.plain(autoDiscount)
    val unit = Fmt.toDouble(priceText) ?: 0.0
    val discount = (Fmt.toDouble(discountText) ?: 0.0).coerceIn(0.0, 100.0)
    // الكروت المحددة كلها، أو الكمية المختارة
    val quantity = if (selling) group?.n ?: 0 else vm.quantity
    // نفس تقريب الخادم: صافي الوحدة لأقرب قرش ثم الإجمالي
    val netUnit = Math.round(net(unit, discount) * 100) / 100.0
    val total = Math.round(netUnit * quantity * 100) / 100.0
    val paid = if (toDistributor) (Fmt.toDouble(vm.paid) ?: 0.0).coerceIn(0.0, total) else total
    val available = cat?.available ?: 0
    val valid = (if (selling) group != null && quantity > 0 else cat != null && vm.quantity in 1..available) && (!toDistributor || dist != null)
    val ready = if (selling) group != null else o?.categories?.isNotEmpty() == true

    fun submit() {
        val body = buildMap<String, Any?> {
            put("type", vm.type)
            if (toDistributor) put("distributor_id", vm.distributorId) else put("customer_name", vm.customer.trim())
            if (selling) {
                put("source", "selection")
                put("category_id", group?.categoryId)
                putAll(selection.orEmpty())
            } else {
                put("category_id", vm.categoryId)
                put("quantity", vm.quantity)
            }
            // السعر يُرسل دائماً كي يطابق الحساب على الخادم ما يظهر هنا تماماً
            put("unit_price", priceText.ifBlank { "0" })
            put("discount", discountText.ifBlank { "0" })
            if (toDistributor) put("paid", vm.paid.ifBlank { "0" })
            put("notes", vm.notes.trim())
        }
        run.run(key = "sell", onDone = { r ->
            val id = r.newId
            if (id != null) nav.navigate(SaleR(id)) { popUpTo<NewSaleR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.saleCreate(body) }
    }

    Screen(
        "عملية بيع",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (ready) ({
            ActionBar {
                Button(
                    "تأكيد البيع  ·  ${Fmt.money(total, currency)}", { submit() }, Modifier.weight(1f), icon = Lucide.Check,
                    loading = run.isBusy("sell"), enabled = valid,
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 130.dp) { setup ->
            val opts = setup.options
            val groups = setup.selection?.groups.orEmpty()
            if (selling && groups.size != 1) {
                item(key = "empty") {
                    EmptyState(
                        Lucide.CircleAlert,
                        if (groups.isEmpty()) "لا توجد كروت متاحة للبيع ضمن التحديد" else "الكروت المحددة من أكثر من باقة",
                        detail = groups.takeIf { it.isNotEmpty() }?.joinToString("  ·  ") { "${Fmt.iso(it.name)}: ${Fmt.int(it.n)}" },
                    )
                }
                return@loaded
            }
            if (!selling && opts.categories.isEmpty()) {
                item(key = "empty") { EmptyState(Lucide.Layers, "لا توجد باقات فعّالة") }
                return@loaded
            }
            item(key = "type") {
                Segmented(listOf("بيع مباشر", "لموزع"), if (toDistributor) 1 else 0, { vm.type = if (it == 1) "distributor" else "direct"; vm.discount = null })
            }
            item(key = "party") {
                Glass(Modifier.fillMaxWidth()) {
                    if (toDistributor) {
                        Picker(
                            "الموزع", opts.distributors, dist, DistributorLite::name, { vm.distributorId = it.id; vm.discount = null },
                            icon = Lucide.Store, error = run.err("distributor_id"),
                        )
                        dist?.let { d ->
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("الرصيد الحالي", style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
                                Text(balanceText(d.balance, currency), style = Theme.t.bodyStrong, color = balanceColor(d.balance))
                            }
                        }
                    } else {
                        Field(vm.customer, { vm.customer = it.take(120) }, "اسم الزبون", icon = Lucide.User, error = run.err("customer_name"))
                    }
                }
            }
            if (group != null) {
                item(key = "selection") { SelectionNotice(group, currency) }
            } else item(key = "category") {
                Panel(Lucide.Layers, "الباقة") {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        opts.categories.forEach { k -> CategoryTile(k, currency, k.id == vm.categoryId) { vm.categoryId = k.id; vm.price = null } }
                    }
                    run.err("category_id")?.let { ErrLine(it) }
                }
            }
            if (!selling) item(key = "qty") {
                Panel(Lucide.Ticket, "الكمية") {
                    Stepper(vm.quantity, { vm.quantity = it }, "عدد الكروت", min = 1, max = available.coerceAtLeast(1))
                    val quick = listOf(1, 5, 10, 20, 50, 100).filter { it <= available }
                    if (quick.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        ChoiceRow(null, quick, vm.quantity, { Fmt.int(it) }, { vm.quantity = it })
                    }
                    if (vm.quantity > available) ErrLine("المتاح ${Fmt.int(available)}")
                    run.err("quantity")?.let { ErrLine(it) }
                }
            }
            item(key = "price") {
                Panel(Lucide.Coins, "السعر") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field(priceText, { vm.price = digitsOnly(it) }, "سعر الوحدة", Modifier.weight(1f), icon = Lucide.Tag, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("unit_price"))
                        Field(discountText, { vm.discount = digitsOnly(it, 6) }, "الخصم %", Modifier.weight(1f), icon = Lucide.Percent, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("discount"))
                    }
                    if (toDistributor) {
                        Spacer(Modifier.height(12.dp))
                        Field(vm.paid, { vm.paid = digitsOnly(it) }, "المدفوع الآن", icon = Lucide.Banknote, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("paid"))
                        Spacer(Modifier.height(10.dp))
                        ChoiceRow(null, listOf("none", "full"), if (paid >= total && total > 0) "full" else if (paid <= 0) "none" else null, { if (it == "full") "كامل المبلغ" else "بلا دفعة" }, { vm.paid = if (it == "full") Fmt.plain(total) else "0" })
                    }
                    Spacer(Modifier.height(12.dp))
                    Field(vm.notes, { vm.notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, error = run.err("notes"))
                }
            }
            item(key = "bill") { Bill(quantity, unit, discount, total, paid, if (toDistributor) dist else null, currency) }
        }
    }
}

internal fun balanceText(balance: Double, currency: String): String = when {
    balance > 0.004 -> "عليه ${Fmt.money(balance, currency)}"
    balance < -0.004 -> "له ${Fmt.money(-balance, currency)}"
    else -> "مسدّد"
}

@Composable
internal fun balanceColor(balance: Double): Color = when {
    balance > 0.004 -> Theme.c.violet
    balance < -0.004 -> Theme.c.success
    else -> Theme.c.textDim
}

/** الفاتورة الحية: تتحدث مع كل تغيير في الكمية أو السعر أو الخصم */
@Composable
private fun Bill(qty: Int, unit: Double, discount: Double, total: Double, paid: Double, dist: DistributorLite?, currency: String) {
    val c = Theme.c
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(c.primary.copy(alpha = 0.07f)).border(1.dp, c.primary.copy(alpha = 0.25f), shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BillLine("${Fmt.int(qty)} × ${Fmt.money(unit, currency)}", Fmt.money(unit * qty, currency))
        if (discount > 0) BillLine("خصم ${Fmt.num(discount)}%", Fmt.signedMoney(total - unit * qty, currency), c.warning)
        Hairline()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الإجمالي", style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
            FitText(Fmt.money(total, currency), Theme.t.number, c.primary)
        }
        if (dist != null) {
            BillLine("المدفوع", Fmt.money(paid, currency), c.success)
            val after = dist.balance + total - paid
            BillLine("رصيد ${dist.name} بعد البيع", balanceText(after, currency), balanceColor(after))
        }
    }
}

@Composable
private fun BillLine(label: String, value: String, color: Color = Theme.c.text) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Theme.t.body, color = Theme.c.textDim, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = Theme.t.bodyStrong, color = color)
    }
}

/** الكروت المحددة للبيع: عددها وباقتها وسعرها */
@Composable
private fun SelectionNotice(g: SaleGroup, currency: String) {
    val c = Theme.c
    val color = g.color?.let { hex(it) } ?: c.primary
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(color.copy(alpha = 0.10f)).border(1.dp, color.copy(alpha = 0.35f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.ListChecks, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${Fmt.int(g.n)} كرت محدد", style = Theme.t.bodyStrong, color = c.text)
            Text("من باقة «${g.name}» · ${Fmt.money(g.price, currency)}", style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CategoryTile(k: SaleCategory, currency: String, on: Boolean, onClick: () -> Unit) {
    val color = hex(k.color)
    val empty = k.available <= 0
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .width(148.dp)
            .height(104.dp)
            .alpha(if (empty) 0.45f else 1f)
            .clip(shape)
            .background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.5f))))
            .border(if (on) 2.5.dp else 0.dp, if (on) Color.White else Color.Transparent, shape)
            .pressable(enabled = !empty, onClick = onClick)
            .padding(14.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Text(k.name, style = Theme.t.bodyStrong, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            FitText(Fmt.money(k.price, currency), Theme.t.number, Color.White)
            Text("المتاح ${Fmt.int(k.available)}", style = Theme.t.caption, color = Color.White.copy(alpha = 0.8f))
        }
        if (on) {
            Box(Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(Lucide.Check, null, tint = color, modifier = Modifier.size(14.dp))
            }
        }
    }
}
