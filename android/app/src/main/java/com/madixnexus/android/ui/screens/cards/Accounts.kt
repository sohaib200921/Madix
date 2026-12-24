package com.madixnexus.android.ui.screens.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.AccountCounts
import com.madixnexus.android.data.AccountFacts
import com.madixnexus.android.data.AccountValues
import com.madixnexus.android.data.SpecialAccount
import com.madixnexus.android.data.body
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DataUnits
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.InfoRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.SettingRow
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.Switch
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TimeUnits
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.UnitField
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberCopy
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.AccountFormR
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

// ---------------------------------------------------------------------
// الحسابات الخاصة: كروت بأسماء يختارها المدير، لكل منها حدوده
// ---------------------------------------------------------------------

private val AccountStates = listOf("" to "الكل", "usable" to "صالحة", "disabled" to "موقوفة", "ended" to "منتهية")

/** لون ثابت لكل حساب من اسمه */
private fun tintOf(username: String): Color = AccountTints[Math.floorMod(username.hashCode(), AccountTints.size)]

/** ألوان الحسابات: ألوان الفئات عدا الرمادي */
private val AccountTints = Swatches.dropLast(1).map { hex(it) }

@Composable
fun AccountsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val pager = rememberPager("accounts") { page, f ->
        val r = app.repo.accounts(page, f)
        PageResult(r.items, r.hasMore, r.total, r.counts)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val counts = st.extra as? AccountCounts
    var pause by rememberSaveable { mutableStateOf<Long?>(null) }
    RefreshOnReturn { pager.refresh(silent = true) }

    fun setState(a: SpecialAccount, enable: Boolean) {
        run.run(key = "state:${a.id}", onDone = { r ->
            val job = r.jobId
            if (job != null) nav.navigate(JobR(job))
            pager.patch { list -> list.map { if (it.id == a.id) it.copy(disabled = !enable) else it } }
            pager.refresh(silent = true)
        }) { app.repo.accountState(a.id, enable) }
    }

    Screen(
        "الحسابات الخاصة",
        subtitle = if (st.total > 0) "${Fmt.int(st.total)} حساب" else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = { RoundIcon(Lucide.UserPlus, { nav.navigate(AccountFormR()) }, tint = c.primary) },
    ) {
        item(key = "overview") {
            if (counts != null) AccountsOverview(counts, f.s("state")) { pager.filter("state", if (f.s("state") == it) "" else it) }
            else Skeleton(height = 118.dp)
        }
        item(key = "search") { SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }, label = "بحث باسم المستخدم أو صاحب الحساب أو MAC") }
        item(key = "states") {
            FilterChips(
                AccountStates, f.s("state"), { pager.filter("state", it) },
                counts = counts?.let { k -> mapOf("" to k.total, "usable" to k.usable, "disabled" to k.disabled, "ended" to k.ended) }.orEmpty(),
            )
        }
        paged(st, pager::more, pager::retry, Lucide.KeyRound, "لا توجد حسابات خاصة", key = { it.id }, skeletonHeight = 128.dp) { a ->
            AccountItem(
                a, busy = run.isBusy("state:${a.id}"),
                onClick = { nav.navigate(AccountFormR(a.id)) },
                onToggle = { on -> if (on) setState(a, true) else pause = a.id },
            )
        }
    }

    val target = st.items.firstOrNull { it.id == pause }
    if (target != null) {
        Confirm(
            "إيقاف ${target.username}؟", "يتوقف دخوله على كل أجهزة MikroTik ويُقطع اتصاله الحالي.",
            confirm = "إيقاف", danger = true, icon = Lucide.Pause, onDismiss = { pause = null },
        ) {
            pause = null
            setState(target, false)
        }
    }
}

/** الحسابات بأرقامها: طيف الصالح والموقوف والمنتهي، ولمس الرقم يصفّي القائمة */
@Composable
private fun AccountsOverview(k: AccountCounts, selected: String, onState: (String) -> Unit) {
    val c = Theme.c
    val parts = listOf(Triple("usable", k.usable, c.success), Triple("disabled", k.disabled, c.textFaint), Triple("ended", k.ended, c.danger))
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                FitText(Fmt.int(k.total), Theme.t.display, c.text)
                Text("حساب خاص", style = Theme.t.label, color = c.textDim)
            }
            parts.forEach { (key, n, color) ->
                Column(
                    Modifier
                        .padding(start = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected == key) color.copy(alpha = 0.16f) else Color.Transparent)
                        .pressable(haptic = false) { onState(key) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(Fmt.int(n), style = Theme.t.title, color = if (n > 0) color else c.textFaint)
                    Text(AccountStates.first { it.first == key }.second, style = Theme.t.caption, color = c.textDim)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().height(10.dp).clip(ChipShape).background(c.stroke), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            parts.filter { it.second > 0 }.forEach { (key, n, color) ->
                val dim = selected.isNotEmpty() && selected != key
                Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(if (dim) color.copy(alpha = 0.3f) else color))
            }
        }
    }
}

/** بطاقة الحساب: الأحرف الأولى بلون ثابت، الحالة، وعدادا الوقت والبيانات */
@Composable
private fun AccountItem(a: SpecialAccount, busy: Boolean, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val c = Theme.c
    val tint = tintOf(a.username)
    val ended = a.status == "expired" || a.status == "depleted"
    Glass(Modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(22.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                        .background(Brush.linearGradient(listOf(tint, lerp(tint, Color.Black, 0.45f)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(a.username.take(2).uppercase(), style = Theme.t.heading, color = Color.White, maxLines = 1)
                }
                if (a.online > 0) Box(Modifier.align(Alignment.TopEnd)) { StatusDot(c.success, pulse = true, size = 7.dp) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    a.username, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    a.holder.ifBlank { a.notes }.ifBlank { if (a.usernameOnly) "باسم المستخدم فقط" else "باسم المستخدم وكلمة المرور" },
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (!ended) Switch(!a.disabled, { if (!busy) onToggle(it) })
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                ended -> Tag(if (a.status == "depleted") "مستنفد" else "منتهٍ", c.danger)
                a.disabled -> Tag("موقوف", c.textFaint, icon = Lucide.Pause)
                a.online > 0 -> Tag(if (a.online > 1) "متصل · ${Fmt.int(a.online)} أجهزة" else "متصل", c.success, icon = Lucide.Wifi)
                else -> Tag("صالح", c.info)
            }
            if (a.unlimited) Tag("بلا حدود", c.violet, icon = Lucide.Sparkles)
            else if (a.rate.isNotBlank()) Tag(a.rate, c.accent, icon = Lucide.Gauge)
            if (a.lockMac) Tag(if (a.boundMac != null) "مرتبط بجهاز" else "يرتبط بأول جهاز", c.warning, icon = Lucide.Fingerprint)
        }
        val time = a.timeLimit
        val data = a.dataLimit
        if (!a.unlimited && (time != null || data != null)) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (time != null) Usage(Lucide.Clock, if (a.usedSeconds > 0) "${Fmt.duration(a.usedSeconds)} من ${Fmt.span(time)}" else Fmt.span(time), a.usedSeconds.toFloat() / time.coerceAtLeast(1), tint, Modifier.weight(1f))
                if (data != null) Usage(Lucide.Database, if (a.usedBytes > 0) "${Fmt.bytes(a.usedBytes)} من ${Fmt.bytes(data)}" else Fmt.bytes(data), a.usedBytes.toFloat() / data.coerceAtLeast(1), tint, Modifier.weight(1f))
            }
        }
        val expires = a.expiresAt
        if (expires != null || a.lastLoginAt != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                listOfNotNull(
                    expires?.let { e -> Fmt.until(e).let { u -> if (ended || u == "انتهى") "انتهى ${Fmt.date(e)}" else "ينتهي $u" } },
                    a.lastLoginAt?.let { "آخر دخول ${Fmt.ago(it)}" },
                ).dots(),
                style = Theme.t.caption, color = c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Usage(icon: ImageVector, text: String, fraction: Float, color: Color, modifier: Modifier) {
    val c = Theme.c
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(text, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(5.dp))
        Meter(fraction, color = if (fraction >= 0.9f) c.danger else color, height = 5.dp)
    }
}

// ---------------------------------------------------------------------
// نموذج الحساب الخاص
// ---------------------------------------------------------------------

class AccountFormModel : ViewModel() {
    var ready = false
    var username by mutableStateOf("")
    var password by mutableStateOf("")
    var holder by mutableStateOf("")
    var notes by mutableStateOf("")
    var unlimited by mutableStateOf(false)
    var down by mutableStateOf("")
    var downUnit by mutableStateOf("M")
    var up by mutableStateOf("")
    var upUnit by mutableStateOf("M")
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
    var time by mutableStateOf("")
    var timeUnit by mutableStateOf("hour")
    var validity by mutableStateOf("")
    var validityUnit by mutableStateOf("day")
    var data by mutableStateOf("")
    var dataUnit by mutableStateOf("GB")
    var shared by mutableIntStateOf(1)
    var idle by mutableStateOf("")
    var lockMac by mutableStateOf(false)
    var enabled by mutableStateOf(true)
    var scope by mutableStateOf("all")
    var routers by mutableStateOf(setOf<Long>())
    var push by mutableStateOf(false)

    fun fill(v: AccountValues) {
        username = v.username
        password = v.password
        holder = v.holder
        notes = v.notes
        unlimited = v.unlimited
        down = v.rateDown; downUnit = v.rateDownUnit
        up = v.rateUp; upUnit = v.rateUpUnit
        burstDown = v.burstRateDown; burstDownUnit = v.burstRateDownUnit
        burstUp = v.burstRateUp; burstUpUnit = v.burstRateUpUnit
        thresholdDown = v.burstThresholdDown; thresholdDownUnit = v.burstThresholdDownUnit
        thresholdUp = v.burstThresholdUp; thresholdUpUnit = v.burstThresholdUpUnit
        burstTime = v.burstTime
        burst = listOf(burstDown, burstUp).any { it.isNotBlank() && it != "0" }
        time = v.timeValue; timeUnit = v.timeUnit
        validity = v.validityValue; validityUnit = v.validityUnit
        data = v.dataValue; dataUnit = v.dataUnit
        shared = v.sharedUsers.toIntOrNull() ?: 1
        idle = v.idleValue
        lockMac = v.lockMac
        enabled = v.enabled
        scope = v.routerScope
        routers = v.routers.toSet()
    }

    /** ما يُرسل للخادم عند الحفظ؛ اسم المستخدم لا يتغير بعد الإنشاء */
    fun body(creating: Boolean): Map<String, Any?> = buildMap {
        if (creating) put("username", username.trim())
        put("password", password.trim())
        put("holder", holder.trim())
        put("notes", notes.trim())
        put("unlimited", unlimited)
        put("rate_down", down); put("rate_down_unit", downUnit)
        put("rate_up", up); put("rate_up_unit", upUnit)
        put("burst_rate_down", if (burst) burstDown else ""); put("burst_rate_down_unit", burstDownUnit)
        put("burst_rate_up", if (burst) burstUp else ""); put("burst_rate_up_unit", burstUpUnit)
        put("burst_threshold_down", if (burst) thresholdDown else ""); put("burst_threshold_down_unit", thresholdDownUnit)
        put("burst_threshold_up", if (burst) thresholdUp else ""); put("burst_threshold_up_unit", thresholdUpUnit)
        put("burst_time", if (burst) burstTime else "")
        put("time_value", time); put("time_unit", timeUnit)
        put("validity_value", validity); put("validity_unit", validityUnit)
        put("data_value", data); put("data_unit", dataUnit)
        put("shared_users", shared)
        put("idle_value", idle)
        put("lock_mac", lockMac)
        put("enabled", enabled)
        put("router_scope", scope)
        put("routers", if (scope == "selected") routers.toList() else emptyList<Long>())
        put("push_now", push)
    }
}

/** اسم المستخدم كما يحفظه الخادم: بلا مسافات، وبحالة الأحرف المعتمدة في صفحة الدخول */
private fun loginText(v: String, case: String): String {
    val clean = v.filter { !it.isWhitespace() }.take(64)
    return when (case) {
        "upper" -> clean.uppercase()
        "lower" -> clean.lowercase()
        else -> clean
    }
}

@Composable
fun AccountFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val copy = rememberCopy()
    val vm: AccountFormModel = viewModel(key = "account-form:$id")
    val (state, loader) = rememberLoader("account-form:$id") { app.repo.accountForm(id) }
    val load by state
    var delete by rememberSaveable { mutableStateOf(false) }
    val form = load.data

    LaunchedEffect(form) {
        val f = form ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        vm.fill(f.account)
    }

    fun save() {
        run.run(key = "save", onDone = { r ->
            val job = r.jobId
            if (job != null) nav.navigate(JobR(job)) { popUpTo<AccountFormR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.accountSave(id, vm.body(creating = id == null)) }
    }

    val rateUnits = form?.rateUnits?.map { it.key to it.label }?.ifEmpty { null } ?: listOf("M" to "ميغابت", "k" to "كيلوبت")

    Screen(
        if (id == null) "حساب خاص جديد" else form?.account?.username ?: "الحساب",
        subtitle = form?.account?.holder?.takeIf { id != null && it.isNotBlank() },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (form != null) ({
            ActionBar {
                Button(
                    if (id == null) "إنشاء الحساب" else "حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Save,
                    loading = run.isBusy("save"), enabled = id != null || vm.username.isNotBlank(),
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 150.dp) { f ->
            item(key = "pass") { AccountPass(vm, id == null, f.account.status, f.facts) }
            item(key = "login") {
                Panel(Lucide.KeyRound, "الدخول") {
                    if (id == null) {
                        Field(vm.username, { vm.username = loginText(it, f.codeCase) }, "اسم المستخدم", icon = Lucide.User, ltr = true, error = run.err("username"))
                        Spacer(Modifier.height(12.dp))
                    }
                    Field(
                        vm.password, { v -> vm.password = v.filter { !it.isWhitespace() }.take(64) }, "كلمة المرور", icon = Lucide.Lock, ltr = true, error = run.err("password"),
                        trailing = if (vm.password.isNotBlank()) ({ RoundIcon(Lucide.Copy, { copy(vm.password) }, size = 34.dp, tint = c.textDim) }) else null,
                    )
                    Spacer(Modifier.height(12.dp))
                    Field(vm.holder, { vm.holder = it.take(120) }, "صاحب الحساب", icon = Lucide.CircleUser, error = run.err("holder"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.notes, { vm.notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 2, error = run.err("notes"))
                }
            }
            item(key = "limits") {
                Panel(Lucide.Gauge, "الحدود") {
                    ToggleRow("حساب بلا حدود", vm.unlimited, { vm.unlimited = it }, icon = Lucide.Sparkles)
                    AnimatedVisibility(!vm.unlimited) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UnitField(vm.down, { vm.down = it }, "التنزيل", rateUnits, vm.downUnit, { vm.downUnit = it }, Modifier.weight(1f), icon = Lucide.ArrowDown, error = run.err("rate_down"))
                                UnitField(vm.up, { vm.up = it }, "الرفع", rateUnits, vm.upUnit, { vm.upUnit = it }, Modifier.weight(1f), icon = Lucide.ArrowUp, error = run.err("rate_up"))
                            }
                            Spacer(Modifier.height(12.dp))
                            UnitField(vm.time, { vm.time = it }, "مدة الاستخدام", TimeUnits, vm.timeUnit, { vm.timeUnit = it }, icon = Lucide.Clock, error = run.err("time_value"))
                            Spacer(Modifier.height(12.dp))
                            UnitField(vm.validity, { vm.validity = it }, "الصلاحية من أول دخول", TimeUnits, vm.validityUnit, { vm.validityUnit = it }, icon = Lucide.CalendarClock, error = run.err("validity_value"))
                            Spacer(Modifier.height(12.dp))
                            UnitField(vm.data, { vm.data = it }, "حجم البيانات", DataUnits, vm.dataUnit, { vm.dataUnit = it }, icon = Lucide.Database, error = run.err("data_value"))
                            Spacer(Modifier.height(12.dp))
                            Stepper(vm.shared, { vm.shared = it }, "عدد الأجهزة", min = 0, max = 100)
                            run.err("shared_users")?.let { ErrLine(it) }
                            Spacer(Modifier.height(12.dp))
                            Field(vm.idle, { v -> vm.idle = v.filter { it.isDigit() }.take(4) }, "مهلة الخمول (دقيقة)", icon = Lucide.Timer, keyboard = KeyboardType.Number, ltr = true, error = run.err("idle_value"))
                            Spacer(Modifier.height(12.dp))
                            ToggleRow("ربط الحساب بأول جهاز", vm.lockMac, { vm.lockMac = it }, icon = Lucide.Fingerprint)
                            Spacer(Modifier.height(10.dp))
                            ToggleRow("سرعة دفعة مؤقتة", vm.burst, { vm.burst = it }, icon = Lucide.Rocket)
                            AnimatedVisibility(vm.burst) {
                                Column {
                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        UnitField(vm.burstDown, { vm.burstDown = it }, "دفعة التنزيل", rateUnits, vm.burstDownUnit, { vm.burstDownUnit = it }, Modifier.weight(1f), error = run.err("burst_rate_down"))
                                        UnitField(vm.burstUp, { vm.burstUp = it }, "دفعة الرفع", rateUnits, vm.burstUpUnit, { vm.burstUpUnit = it }, Modifier.weight(1f), error = run.err("burst_rate_up"))
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        UnitField(vm.thresholdDown, { vm.thresholdDown = it }, "عتبة التنزيل", rateUnits, vm.thresholdDownUnit, { vm.thresholdDownUnit = it }, Modifier.weight(1f), error = run.err("burst_threshold_down"))
                                        UnitField(vm.thresholdUp, { vm.thresholdUp = it }, "عتبة الرفع", rateUnits, vm.thresholdUpUnit, { vm.thresholdUpUnit = it }, Modifier.weight(1f), error = run.err("burst_threshold_up"))
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Field(vm.burstTime, { v -> vm.burstTime = v.filter { it.isDigit() }.take(4) }, "زمن الدفعة (ثانية)", icon = Lucide.Timer, keyboard = KeyboardType.Number, ltr = true, error = run.err("burst_time"))
                                }
                            }
                        }
                    }
                }
            }
            f.facts?.let { k -> item(key = "facts") { AccountUsage(k) } }
            item(key = "routers") {
                Panel(Lucide.Router, "أجهزة MikroTik") {
                    RouterScope(
                        vm.scope, { vm.scope = it }, f.routers, vm.routers,
                        { r -> vm.routers = if (r in vm.routers) vm.routers - r else vm.routers + r }, run.err("routers"),
                    )
                }
            }
            item(key = "state") {
                Panel(Lucide.Power, "الحالة") {
                    ToggleRow("الحساب مفعّل", vm.enabled, { vm.enabled = it }, icon = Lucide.CircleCheck)
                    Spacer(Modifier.height(10.dp))
                    ToggleRow("رفع الحساب إلى أجهزة MikroTik الآن", vm.push, { vm.push = it }, icon = Lucide.CloudUpload)
                }
            }
            if (id != null) item(key = "danger") {
                Glass(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    if (s.can("cards.view")) SettingRow(Lucide.History, "الجلسات والتفاصيل", tint = c.info, onClick = { nav.navigate(CardR(id)) })
                    SettingRow(Lucide.Trash2, "حذف الحساب", tint = c.danger, onClick = { delete = true })
                }
            }
        }
    }

    if (delete && id != null) {
        Confirm(
            "حذف الحساب ${vm.username}؟", "يُحذف نهائياً من النظام ومن أجهزة MikroTik.",
            confirm = "حذف", danger = true, onDismiss = { delete = false },
        ) {
            delete = false
            run.run(key = "delete", onDone = { r ->
                val job = r.jobId
                if (job != null) nav.navigate(JobR(job)) { popUpTo<AccountFormR> { inclusive = true } } else nav.popBackStack()
            }) { app.repo.accountDelete(id) }
        }
    }
}

/** بطاقة الحساب أعلى النموذج: اسم الدخول وكلمة المرور كما سيكتبهما صاحبه */
@Composable
private fun AccountPass(vm: AccountFormModel, creating: Boolean, status: String?, facts: AccountFacts?) {
    val tint = tintOf(vm.username.ifBlank { "madix" })
    val ended = status == "expired" || status == "depleted"
    Box(
        Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(tint, lerp(tint, Color(0xFF0B1230), 0.62f)))),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.KeyRound, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("حساب خاص", style = Theme.t.label, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                when {
                    creating -> Tag("جديد", Color.White, onHero = true)
                    ended -> Tag("منتهٍ", Color(0xFFFFB4B4), onHero = true)
                    !vm.enabled -> Tag("موقوف", Color.White, onHero = true, icon = Lucide.Pause)
                    else -> Tag("صالح", Color(0xFFB6F5D2), onHero = true)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                vm.username.ifBlank { "—" }, style = Theme.t.title.copy(textDirection = TextDirection.Ltr), color = Color.White,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (vm.password.isBlank()) "يدخل باسم المستخدم فقط" else "كلمة المرور  ${Fmt.ltr(vm.password)}",
                style = Theme.t.body, color = Color.White.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            facts?.boundMac?.let {
                Text("مرتبط بالجهاز ${Fmt.ltr(it)}", style = Theme.t.caption, color = Color.White.copy(alpha = 0.7f), maxLines = 1)
            }
        }
    }
}

/** ما جرى على الحساب: الدخول والانتهاء والاستهلاك */
@Composable
private fun AccountUsage(k: AccountFacts) {
    Panel(Lucide.Activity, "الاستخدام") {
        InfoRow("أول دخول", k.firstLoginAt?.let { Fmt.dateTime(it) } ?: "لم يدخل بعد")
        InfoRow("آخر دخول", k.lastLoginAt?.let { Fmt.ago(it) })
        InfoRow("الانتهاء", k.expiresAt?.let { Fmt.dateTime(it) } ?: if (k.fromFirst) "يبدأ العد من أول دخول" else "بلا انتهاء")
        InfoRow("الوقت المستخدم", Fmt.duration(k.usedSeconds))
        k.timeLeft?.let { InfoRow("الوقت المتبقي", Fmt.duration(it)) }
        InfoRow("البيانات المستخدمة", Fmt.bytes(k.usedBytes))
        k.dataLeft?.let { InfoRow("البيانات المتبقية", Fmt.bytes(it)) }
        k.boundMac?.let { InfoRow("الجهاز المرتبط", it, mono = true) }
    }
}
