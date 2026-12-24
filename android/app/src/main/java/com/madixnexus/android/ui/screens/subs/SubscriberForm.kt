package com.madixnexus.android.ui.screens.subs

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.PlanLite
import com.madixnexus.android.data.SubscriberOptions
import com.madixnexus.android.data.SubscriberRow
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocationFields
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.coord
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.SubscriberFormR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlin.random.Random

/** حقول النموذج تبقى عند تدوير الشاشة أو فتح منتقٍ */
class SubscriberFormModel : ViewModel() {
    var ready = false
    var name by mutableStateOf("")
    var phone by mutableStateOf("")
    var phone2 by mutableStateOf("")
    var nationalId by mutableStateOf("")
    var address by mutableStateOf("")
    var planId by mutableStateOf<Long?>(null)
    var areaId by mutableStateOf<Long?>(null)
    var routerId by mutableStateOf<Long?>(null)
    var siteId by mutableStateOf<Long?>(null)
    var lat by mutableStateOf("")
    var lng by mutableStateOf("")
    var username by mutableStateOf("")
    var password by mutableStateOf("")
    var staticIp by mutableStateOf("")
    var lockMac by mutableStateOf(false)
    var boundMac by mutableStateOf("")
    var notes by mutableStateOf("")
    var activate by mutableStateOf(true)
    var periods by mutableIntStateOf(1)
    var amount by mutableStateOf<String?>(null)
    var paid by mutableStateOf("0")
    var method by mutableStateOf("cash")
}

private data class FormData(val options: SubscriberOptions, val subscriber: SubscriberRow?)

@Composable
fun SubscriberFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val currency = s.network?.currency ?: "₪"
    val vm: SubscriberFormModel = viewModel(key = "sub-form:$id")
    val (state, loader) = rememberLoader("sub-form:$id") {
        coroutineScope {
            val o = async { app.repo.subscriberOptions() }
            val sub = async { id?.let { app.repo.subscriber(it).subscriber } }
            FormData(o.await(), sub.await())
        }
    }
    val load by state
    val canActivate = id == null && s.can("subscribers.renew")

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        vm.method = d.options.methods.firstOrNull()?.key ?: "cash"
        val sub = d.subscriber
        if (sub == null) {
            vm.planId = d.options.plans.firstOrNull()?.id
            return@LaunchedEffect
        }
        vm.name = sub.name
        vm.phone = sub.phone.orEmpty()
        vm.phone2 = sub.phone2.orEmpty()
        vm.nationalId = sub.nationalId.orEmpty()
        vm.address = sub.address.orEmpty()
        vm.planId = sub.planId
        vm.areaId = sub.areaId
        vm.routerId = sub.routerId
        vm.siteId = sub.siteId
        vm.lat = coord(sub.lat)
        vm.lng = coord(sub.lng)
        vm.username = sub.username
        vm.password = sub.password.orEmpty()
        vm.staticIp = sub.staticIp.orEmpty()
        vm.lockMac = sub.lockMac
        vm.boundMac = sub.boundMac.orEmpty()
        vm.notes = sub.notes.orEmpty()
    }

    val plans = load.data?.options?.plans.orEmpty()
    val plan = plans.firstOrNull { it.id == vm.planId }
    val due = (plan?.price ?: 0.0) * vm.periods
    val amountText = vm.amount ?: Fmt.plain(due)

    fun save() {
        val body = buildMap<String, Any?> {
            put("full_name", vm.name.trim())
            put("phone", vm.phone.trim())
            put("phone2", vm.phone2.trim())
            put("national_id", vm.nationalId.trim())
            put("address", vm.address.trim())
            put("plan_id", vm.planId)
            put("area_id", vm.areaId)
            put("router_id", vm.routerId)
            put("site_id", vm.siteId)
            put("lat", vm.lat.trim())
            put("lng", vm.lng.trim())
            put("username", vm.username.trim())
            put("password", vm.password)
            put("static_ip", vm.staticIp.trim())
            put("lock_mac", vm.lockMac)
            if (vm.lockMac) put("bound_mac", vm.boundMac.trim())
            put("notes", vm.notes.trim())
            if (canActivate && vm.activate) {
                put("activate", true)
                put("periods", vm.periods)
                if (vm.amount != null) put("amount", amountText)
                put("paid", vm.paid.ifBlank { "0" })
                put("method", vm.method)
            }
        }
        run.run(key = "save", onDone = { r ->
            val newId = r.newId
            if (id == null && newId != null) nav.navigate(SubscriberR(newId)) { popUpTo<SubscriberFormR> { inclusive = true } }
            else nav.popBackStack()
        }) { app.repo.subscriberSave(id, body) }
    }

    Screen(
        if (id == null) "مشترك جديد" else load.data?.subscriber?.name ?: "تعديل المشترك",
        subtitle = load.data?.subscriber?.username,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (load.data != null) ({
            ActionBar {
                Button(
                    if (id == null) "إضافة المشترك" else "حفظ", { save() }, Modifier.weight(1f), icon = if (id == null) Lucide.UserPlus else Lucide.Save,
                    loading = run.isBusy("save"), enabled = vm.name.isNotBlank() && vm.planId != null,
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 150.dp) { d ->
            item(key = "who") {
                Panel(Lucide.User, "البيانات") {
                    Field(vm.name, { vm.name = it.take(120) }, "الاسم الكامل", icon = Lucide.User, error = run.err("full_name"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.phone, { vm.phone = it.take(30) }, "الهاتف", icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = run.err("phone"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.phone2, { vm.phone2 = it.take(30) }, "هاتف إضافي", icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = run.err("phone2"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.nationalId, { vm.nationalId = it.take(30) }, "رقم الهوية", icon = Lucide.Fingerprint, keyboard = KeyboardType.Number, ltr = true, error = run.err("national_id"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.address, { vm.address = it.take(255) }, "العنوان", icon = Lucide.House, error = run.err("address"))
                }
            }
            item(key = "plan") {
                Panel(Lucide.Package, "الباقة") {
                    if (d.options.plans.isEmpty()) EmptyState(Lucide.Package, "لا توجد باقات")
                    else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        d.options.plans.forEach { p -> PlanTile(p, currency, p.id == vm.planId) { vm.planId = p.id } }
                    }
                    run.err("plan_id")?.let { ErrLine(it) }
                }
            }
            item(key = "place") {
                Panel(Lucide.MapPin, "الموقع") {
                    Picker("المنطقة", d.options.areas, d.options.areas.firstOrNull { it.id == vm.areaId }, IdName::name, { vm.areaId = it.id }, icon = Lucide.MapPin, error = run.err("area_id"), allowNone = "بلا منطقة", onNone = { vm.areaId = null })
                    Spacer(Modifier.height(12.dp))
                    Picker("جهاز MikroTik", d.options.routers, d.options.routers.firstOrNull { it.id == vm.routerId }, IdName::name, { vm.routerId = it.id }, icon = Lucide.Router, error = run.err("router_id"), allowNone = "بلا جهاز", onNone = { vm.routerId = null })
                    Spacer(Modifier.height(12.dp))
                    LocationFields(
                        vm.lat, vm.lng, { vm.lat = it }, { vm.lng = it },
                        sites = d.options.sites.takeIf { it.isNotEmpty() || vm.siteId != null }, siteId = vm.siteId, onSite = { vm.siteId = it },
                        error = run.err("lat"),
                    )
                }
            }
            item(key = "access") {
                Panel(Lucide.KeyRound, "الدخول") {
                    Field(vm.username, { v -> vm.username = v.filterNot { it.isWhitespace() }.take(64) }, "اسم المستخدم", icon = Lucide.User, ltr = true, error = run.err("username"))
                    Spacer(Modifier.height(12.dp))
                    Field(
                        vm.password, { v -> vm.password = v.filter { it.code in 0x21..0x7E }.take(64) }, "كلمة المرور",
                        icon = Lucide.KeyRound, ltr = true, error = run.err("password"),
                        trailing = {
                            Box(Modifier.size(38.dp).clip(CircleShape).pressable { vm.password = (1..8).joinToString("") { Random.nextInt(10).toString() } }, contentAlignment = Alignment.Center) {
                                Icon(Lucide.Shuffle, null, tint = c.primary, modifier = Modifier.size(18.dp))
                            }
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    Field(vm.staticIp, { v -> vm.staticIp = v.filter { it.isDigit() || it == '.' }.take(15) }, "IP ثابت", icon = Lucide.Globe, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("static_ip"))
                    Spacer(Modifier.height(12.dp))
                    ToggleRow("ربط بجهاز واحد", vm.lockMac, { vm.lockMac = it }, icon = Lucide.Link2)
                    if (vm.lockMac) {
                        Spacer(Modifier.height(12.dp))
                        Field(vm.boundMac, { v -> vm.boundMac = v.uppercase().filter { it.isLetterOrDigit() || it == ':' || it == '-' }.take(17) }, "عنوان MAC", icon = Lucide.Smartphone, ltr = true, error = run.err("bound_mac"))
                    }
                }
            }
            if (canActivate) item(key = "activate") {
                Panel(Lucide.Zap, "التفعيل") {
                    ToggleRow("تفعيل الاشتراك الآن", vm.activate, { vm.activate = it }, icon = Lucide.CirclePlay)
                    if (vm.activate) {
                        Spacer(Modifier.height(12.dp))
                        Stepper(vm.periods, { vm.periods = it }, "عدد الفترات", min = 1, max = 36)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Field(amountText, { vm.amount = digitsOnly(it) }, "المبلغ المستحق", Modifier.weight(1f), icon = Lucide.ReceiptText, keyboard = KeyboardType.Decimal, ltr = true)
                            Field(vm.paid, { vm.paid = digitsOnly(it) }, "المدفوع الآن", Modifier.weight(1f), icon = Lucide.Banknote, keyboard = KeyboardType.Decimal, ltr = true)
                        }
                        Spacer(Modifier.height(10.dp))
                        ChoiceRow(null, listOf("none", "full"), if ((Fmt.toDouble(vm.paid) ?: 0.0) > 0) "full" else "none", { if (it == "full") "دفع كامل المبلغ" else "بلا دفعة" }, { vm.paid = if (it == "full") amountText else "0" })
                        if ((Fmt.toDouble(vm.paid) ?: 0.0) > 0 && d.options.methods.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            ChoiceRow("طريقة الدفع", d.options.methods.map { it.key }, vm.method, { k -> d.options.methods.firstOrNull { it.key == k }?.label ?: k }, { vm.method = it })
                        }
                        Spacer(Modifier.height(14.dp))
                        val now = Fmt.now()
                        Span(Fmt.date(now), Fmt.date(now.plusDays((plan?.days ?: 30).toLong() * vm.periods)))
                    }
                }
            }
            item(key = "notes") {
                Panel(Lucide.FileText, "ملاحظات") {
                    Field(vm.notes, { vm.notes = it.take(500) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 3, error = run.err("notes"))
                }
            }
        }
    }
}

/** باقة كبطاقة ملونة: الاسم والسعر والمدة ونوع الخدمة */
@Composable
private fun PlanTile(p: PlanLite, currency: String, on: Boolean, onClick: () -> Unit) {
    val ppp = p.service == "ppp" || p.service == "pppoe"
    val color = if (ppp) Brand.Violet else Brand.Electric
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .width(156.dp)
            .height(112.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.5f))))
            .border(if (on) 2.5.dp else 0.dp, if (on) Color.White else Color.Transparent, shape)
            .pressable(onClick = onClick)
            .padding(14.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (ppp) Lucide.Cable else Lucide.Wifi, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(p.name, style = Theme.t.bodyStrong, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.weight(1f))
            FitText(Fmt.money(p.price, currency), Theme.t.number, Color.White)
            Text("${Fmt.int(p.days)} ${daysWord(p.days)}", style = Theme.t.caption, color = Color.White.copy(alpha = 0.8f))
        }
        if (on) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.Check, null, tint = color, modifier = Modifier.size(14.dp)) }
        }
    }
}
