package com.madixnexus.android.ui.screens.subs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.amountInput
import com.madixnexus.android.data.Plan
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DataUnits
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.OrderSheet
import com.madixnexus.android.ui.components.RateUnits
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SettingRow
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.UnitField
import com.madixnexus.android.ui.components.joinRate
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.components.splitRate
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.nav.PlanFormR
import com.madixnexus.android.ui.nav.SubscribersR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme

private const val GiB = 1_073_741_824L
private const val MiB = 1_048_576L

/** السرعة بصيغة مقروءة: 10M ← 10 ميغابت */
private fun rateText(rate: String?): String? {
    val (v, u) = splitRate(rate)
    if (v.isBlank()) return null
    return "$v ${when (u) { "k" -> "Kb"; "G" -> "Gb"; else -> "Mb" }}"
}

// ---------------------------------------------------------------------
// قائمة الباقات
// ---------------------------------------------------------------------

@Composable
fun PlansScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val currency = s.network?.currency ?: "₪"
    val (state, loader) = rememberLoader("plans") { app.repo.plans() }
    val load by state
    val manage = load.data?.can?.manage == true
    val run = rememberRunner()
    var ordering by rememberSaveable { mutableStateOf(false) }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        "الباقات",
        subtitle = load.data?.items?.size?.takeIf { it > 0 }?.let { "${Fmt.int(it)} باقة" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (load.data?.can?.order == true && (load.data?.items?.size ?: 0) > 1) RoundIcon(Lucide.ArrowUpDown, { ordering = true }, label = "ترتيب الباقات")
            if (manage) RoundIcon(Lucide.Plus, { nav.navigate(PlanFormR()) }, tint = c.primary, label = "باقة جديدة")
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 150.dp) { d ->
            if (d.items.isEmpty()) item(key = "empty") { EmptyState(Lucide.Package, "لا توجد باقات") }
            items(d.items, key = { it.id }) { p ->
                PlanCard(
                    p, currency,
                    onSubscribers = { nav.navigate(SubscribersR(plan = p.id, title = p.name)) },
                    onEdit = if (manage) ({ nav.navigate(PlanFormR(p.id)) }) else null,
                )
            }
        }
    }

    val data = load.data
    if (ordering && data != null) {
        OrderSheet("ترتيب الباقات", data.items, Plan::id, Plan::name, run.isBusy("order"), { ordering = false }) { ids ->
            run.run(key = "order", onDone = { ordering = false; loader.refresh(silent = true) }) { app.repo.plansOrder(ids) }
        }
    }
}

@Composable
private fun PlanCard(p: Plan, currency: String, onSubscribers: () -> Unit, onEdit: (() -> Unit)?) {
    val c = Theme.c
    val ppp = p.service == "ppp" || p.service == "pppoe"
    val tint = if (ppp) c.violet else c.primary
    Glass(Modifier.fillMaxWidth(), onClick = onSubscribers, padding = PaddingValues(0.dp)) {
        Box(Modifier.fillMaxWidth().height(4.dp).background(Brush.horizontalGradient(if (p.active) listOf(tint, Brand.Cyan) else listOf(c.stroke, c.stroke))))
        Column(Modifier.padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconOrb(if (ppp) Lucide.Cable else Lucide.Wifi, tint, dim = !p.active)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = Theme.t.heading, color = if (p.active) c.text else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(Status.service(p.service) + if (!p.active) "  ·  موقوفة" else "", style = Theme.t.caption, color = c.textFaint)
                }
                if (onEdit != null) RoundIcon(Lucide.Pencil, onEdit, tint = c.textDim, size = 38.dp)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                FitText(Fmt.money(p.price, currency), Theme.t.number, c.text)
                Spacer(Modifier.width(6.dp))
                Text("/ ${Fmt.int(p.days)} ${daysWord(p.days)}", style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(bottom = 2.dp))
                Spacer(Modifier.weight(1f))
                Tag("${Fmt.int(p.subscribers)} مشترك", c.info, icon = Lucide.Users)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rateText(p.rateDown)?.let { Spec(Lucide.ArrowDown, it, c.accent) }
                rateText(p.rateUp)?.let { Spec(Lucide.ArrowUp, it, c.violet) }
                Spec(Lucide.Database, p.dataLimit?.let { Fmt.bytes(it) } ?: "∞", c.warning)
                p.sharedUsers?.let { Spec(Lucide.MonitorSmartphone, if (it == 0) "∞" else Fmt.int(it), c.success) }
            }
        }
    }
}

@Composable
private fun Spec(icon: ImageVector, text: String, color: Color) {
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.10f)).padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = Theme.t.label.copy(textDirection = TextDirection.Ltr), color = color, maxLines = 1)
    }
}

// ---------------------------------------------------------------------
// نموذج الباقة
// ---------------------------------------------------------------------

/** نتيجة البحث عن الباقة: فارغة عند الإضافة */
private data class Found(val plan: Plan?)

class PlanFormModel : ViewModel() {
    var ready = false
    var name by mutableStateOf("")
    var service by mutableStateOf("hotspot")
    var price by mutableStateOf("")
    var days by mutableIntStateOf(30)
    var down by mutableStateOf("")
    var downUnit by mutableStateOf("M")
    var up by mutableStateOf("")
    var upUnit by mutableStateOf("M")
    var shared by mutableIntStateOf(1)
    var data by mutableStateOf("")
    var dataUnit by mutableStateOf("GB")
    var fupDown by mutableStateOf("")
    var fupDownUnit by mutableStateOf("M")
    var fupUp by mutableStateOf("")
    var fupUpUnit by mutableStateOf("M")
    var burst by mutableStateOf(false)
    var burstDown by mutableStateOf("")
    var burstDownUnit by mutableStateOf("M")
    var burstUp by mutableStateOf("")
    var burstUpUnit by mutableStateOf("M")
    var thresholdDown by mutableStateOf("")
    var thresholdDownUnit by mutableStateOf("M")
    var thresholdUp by mutableStateOf("")
    var thresholdUpUnit by mutableStateOf("M")
    var burstTime by mutableStateOf("")
    var localAddress by mutableStateOf("")
    var pool by mutableStateOf("")
    var dns by mutableStateOf("")
    var active by mutableStateOf(true)
    var sort by mutableStateOf("0")
    var notes by mutableStateOf("")

    fun fill(p: Plan) {
        name = p.name
        service = if (p.service == "ppp" || p.service == "pppoe") "ppp" else "hotspot"
        price = Fmt.plain(p.price)
        days = p.days.coerceAtLeast(1)
        splitRate(p.rateDown).let { (v, u) -> down = v; downUnit = u }
        splitRate(p.rateUp).let { (v, u) -> up = v; upUnit = u }
        shared = p.sharedUsers ?: 1
        p.dataLimit?.takeIf { it > 0 }?.let { b ->
            if (b % GiB == 0L) { data = (b / GiB).toString(); dataUnit = "GB" } else { data = Fmt.plain(b.toDouble() / MiB); dataUnit = "MB" }
        }
        splitRate(p.fupRateDown).let { (v, u) -> fupDown = v; fupDownUnit = u }
        splitRate(p.fupRateUp).let { (v, u) -> fupUp = v; fupUpUnit = u }
        splitRate(p.burstRateDown).let { (v, u) -> burstDown = v; burstDownUnit = u }
        splitRate(p.burstRateUp).let { (v, u) -> burstUp = v; burstUpUnit = u }
        splitRate(p.burstThresholdDown).let { (v, u) -> thresholdDown = v; thresholdDownUnit = u }
        splitRate(p.burstThresholdUp).let { (v, u) -> thresholdUp = v; thresholdUpUnit = u }
        burstTime = p.burstTime?.toString().orEmpty()
        burst = listOf(burstDown, burstUp, thresholdDown, thresholdUp, burstTime).any { it.isNotBlank() }
        localAddress = p.localAddress.orEmpty()
        pool = p.addressPool.orEmpty()
        dns = p.dnsServer.orEmpty()
        active = p.active
        sort = p.sort.toString()
        notes = p.notes.orEmpty()
    }
}

@Composable
fun PlanFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val currency = s.network?.currency ?: "₪"
    val vm: PlanFormModel = viewModel(key = "plan-form:$id")
    val (state, loader) = rememberLoader("plan-form:$id") { Found(if (id == null) null else app.repo.plans().items.firstOrNull { it.id == id }) }
    val load by state
    var delete by rememberSaveable { mutableStateOf(false) }
    val plan = load.data?.plan

    LaunchedEffect(load.data) {
        val found = load.data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        found.plan?.let(vm::fill)
    }

    fun save() {
        val body = buildMap<String, Any?> {
            put("name", vm.name.trim())
            put("service", vm.service)
            put("price", vm.price.ifBlank { "0" })
            put("duration_days", vm.days)
            put("rate_down", joinRate(vm.down, vm.downUnit))
            put("rate_up", joinRate(vm.up, vm.upUnit))
            put("shared_users", vm.shared)
            put("data_value", vm.data)
            put("data_unit", vm.dataUnit)
            put("fup_rate_down", if (vm.data.isBlank()) "" else joinRate(vm.fupDown, vm.fupDownUnit))
            put("fup_rate_up", if (vm.data.isBlank()) "" else joinRate(vm.fupUp, vm.fupUpUnit))
            if (vm.burst) {
                put("burst_rate_down", joinRate(vm.burstDown, vm.burstDownUnit))
                put("burst_rate_up", joinRate(vm.burstUp, vm.burstUpUnit))
                put("burst_threshold_down", joinRate(vm.thresholdDown, vm.thresholdDownUnit))
                put("burst_threshold_up", joinRate(vm.thresholdUp, vm.thresholdUpUnit))
                put("burst_time", vm.burstTime)
            }
            if (vm.service == "ppp") {
                put("local_address", vm.localAddress.trim())
                put("address_pool", vm.pool.trim())
                put("dns_server", vm.dns.trim())
            }
            put("is_active", vm.active)
            put("sort", vm.sort.ifBlank { "0" })
            put("notes", vm.notes.trim())
        }
        run.run(key = "save", onDone = { r ->
            val job = r.jobId
            if (job != null) nav.navigate(JobR(job)) { popUpTo<PlanFormR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.planSave(id, body) }
    }

    Screen(
        if (id == null) "باقة جديدة" else plan?.name ?: "الباقة",
        subtitle = plan?.let { "${Fmt.int(it.subscribers)} مشترك" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (load.data != null && (id == null || plan != null)) ({
            ActionBar {
                Button(
                    if (id == null) "إضافة الباقة" else "حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Save,
                    loading = run.isBusy("save"), enabled = vm.name.isNotBlank() && vm.price.isNotBlank(),
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 140.dp) { found ->
            val p = found.plan
            if (id != null && p == null) {
                item(key = "missing") { ErrorState("الباقة غير موجودة", { loader.refresh() }) }
                return@loaded
            }
            item(key = "basic") {
                Panel(Lucide.Package, "الأساس") {
                    Field(vm.name, { vm.name = it.take(100) }, "اسم الباقة", icon = Lucide.Tag, error = run.err("name"))
                    Spacer(Modifier.height(12.dp))
                    ChoiceRow("نوع الخدمة", listOf("hotspot", "ppp"), vm.service, { Status.service(it) }, { vm.service = it }, color = { if (it == "ppp") c.violet else c.primary })
                    run.err("service")?.let { ErrLine(it) }
                    Spacer(Modifier.height(12.dp))
                    Field(vm.price, { vm.price = amountInput(it) }, "السعر ($currency)", icon = Lucide.Coins, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("price"))
                    Spacer(Modifier.height(12.dp))
                    Stepper(vm.days, { vm.days = it }, "مدة الاشتراك بالأيام", min = 1, max = 3650)
                    Spacer(Modifier.height(10.dp))
                    ChoiceRow(null, listOf(7, 30, 90, 180, 365), vm.days, { "${Fmt.int(it)} ${daysWord(it)}" }, { vm.days = it })
                    run.err("duration_days")?.let { ErrLine(it) }
                }
            }
            item(key = "speed") {
                Panel(Lucide.Gauge, "السرعة") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UnitField(vm.down, { vm.down = it }, "التنزيل", RateUnits, vm.downUnit, { vm.downUnit = it }, Modifier.weight(1f), icon = Lucide.ArrowDown, error = run.err("rate_down"))
                        UnitField(vm.up, { vm.up = it }, "الرفع", RateUnits, vm.upUnit, { vm.upUnit = it }, Modifier.weight(1f), icon = Lucide.ArrowUp, error = run.err("rate_up"))
                    }
                    Spacer(Modifier.height(12.dp))
                    Stepper(vm.shared, { vm.shared = it }, "عدد الأجهزة", min = 0, max = 100)
                    run.err("shared_users")?.let { ErrLine(it) }
                }
            }
            item(key = "data") {
                Panel(Lucide.Database, "البيانات") {
                    UnitField(vm.data, { vm.data = it }, "حجم البيانات", DataUnits, vm.dataUnit, { vm.dataUnit = it }, icon = Lucide.Database, error = run.err("data_value"))
                    AnimatedVisibility(vm.data.isNotBlank()) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UnitField(vm.fupDown, { vm.fupDown = it }, "التنزيل بعد النفاد", RateUnits, vm.fupDownUnit, { vm.fupDownUnit = it }, Modifier.weight(1f), icon = Lucide.ArrowDown, error = run.err("fup_rate_down"))
                                UnitField(vm.fupUp, { vm.fupUp = it }, "الرفع بعد النفاد", RateUnits, vm.fupUpUnit, { vm.fupUpUnit = it }, Modifier.weight(1f), icon = Lucide.ArrowUp, error = run.err("fup_rate_up"))
                            }
                        }
                    }
                }
            }
            item(key = "burst") {
                Panel(Lucide.Zap, "الدفعة") {
                    ToggleRow("سرعة دفعة مؤقتة", vm.burst, { vm.burst = it }, icon = Lucide.Rocket)
                    AnimatedVisibility(vm.burst) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UnitField(vm.burstDown, { vm.burstDown = it }, "دفعة التنزيل", RateUnits, vm.burstDownUnit, { vm.burstDownUnit = it }, Modifier.weight(1f), error = run.err("burst_rate_down"))
                                UnitField(vm.burstUp, { vm.burstUp = it }, "دفعة الرفع", RateUnits, vm.burstUpUnit, { vm.burstUpUnit = it }, Modifier.weight(1f), error = run.err("burst_rate_up"))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UnitField(vm.thresholdDown, { vm.thresholdDown = it }, "عتبة التنزيل", RateUnits, vm.thresholdDownUnit, { vm.thresholdDownUnit = it }, Modifier.weight(1f), error = run.err("burst_threshold_down"))
                                UnitField(vm.thresholdUp, { vm.thresholdUp = it }, "عتبة الرفع", RateUnits, vm.thresholdUpUnit, { vm.thresholdUpUnit = it }, Modifier.weight(1f), error = run.err("burst_threshold_up"))
                            }
                            Spacer(Modifier.height(12.dp))
                            Field(vm.burstTime, { v -> vm.burstTime = v.filter { it.isDigit() }.take(4) }, "زمن الدفعة (ثانية)", icon = Lucide.Timer, keyboard = KeyboardType.Number, ltr = true, error = run.err("burst_time"))
                        }
                    }
                }
            }
            if (vm.service == "ppp") item(key = "ppp") {
                Panel(Lucide.Network, "PPPoE") {
                    Field(vm.localAddress, { v -> vm.localAddress = v.filter { it.isDigit() || it == '.' }.take(15) }, "العنوان المحلي", icon = Lucide.Server, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("local_address"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.pool, { v -> vm.pool = v.filter { it.isLetterOrDigit() && it.code < 128 || it in "._-" }.take(64) }, "مجمع العناوين", icon = Lucide.Waypoints, ltr = true, error = run.err("address_pool"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.dns, { v -> vm.dns = v.filter { it.isDigit() || it == '.' || it == ',' }.take(100) }, "خوادم DNS", icon = Lucide.Globe, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("dns_server"))
                }
            }
            item(key = "more") {
                Panel(Lucide.SlidersHorizontal, "العرض") {
                    ToggleRow("الباقة متاحة", vm.active, { vm.active = it }, icon = Lucide.CircleCheck)
                    Spacer(Modifier.height(12.dp))
                    Field(vm.sort, { v -> vm.sort = v.filter { it.isDigit() || it == '-' }.take(6) }, "الترتيب", icon = Lucide.ArrowUpDown, keyboard = KeyboardType.Number, ltr = true, error = run.err("sort"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.notes, { vm.notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 2, error = run.err("notes"))
                }
            }
            if (p != null) item(key = "danger") {
                Glass(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    SettingRow(Lucide.Trash2, "حذف الباقة", tint = c.danger, onClick = { delete = true })
                }
            }
        }
    }

    if (delete && plan != null) {
        Confirm("حذف ${plan.name}؟", confirm = "حذف", danger = true, onDismiss = { delete = false }) {
            delete = false
            run.run(key = "delete", onDone = { nav.popBackStack() }) { app.repo.planDelete(plan.id) }
        }
    }
}
