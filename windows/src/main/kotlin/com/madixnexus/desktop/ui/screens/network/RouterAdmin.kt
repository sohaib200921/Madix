package com.madixnexus.desktop.ui.screens.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.data.ConnectStatus
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.data.RouterOptions
import com.madixnexus.desktop.data.RouterTest
import com.madixnexus.desktop.data.RouterValues
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocationFields
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.coord
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberCopy
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.GenerateR
import com.madixnexus.desktop.ui.nav.RouterConnectR
import com.madixnexus.desktop.ui.nav.RouterFormR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------
// إضافة جهاز MikroTik وتعديله
// ---------------------------------------------------------------------

class RouterFormModel : ViewModel() {
    var ready by mutableStateOf(false)
    var name by mutableStateOf("")
    var areaId by mutableStateOf<Long?>(null)
    var siteId by mutableStateOf<Long?>(null)
    var lat by mutableStateOf("")
    var lng by mutableStateOf("")
    var host by mutableStateOf("")
    var port by mutableStateOf("8728")
    var user by mutableStateOf("sn-api")
    var password by mutableStateOf("")
    var ssl by mutableStateOf(false)
    var wan by mutableStateOf("")
    var active by mutableStateOf(true)
    var notes by mutableStateOf("")
    var test by mutableStateOf<RouterTest?>(null)
    var testError by mutableStateOf<String?>(null)

    fun fill(r: RouterValues) {
        name = r.name
        areaId = r.areaId
        siteId = r.siteId
        lat = coord(r.lat)
        lng = coord(r.lng)
        host = r.host
        port = r.apiPort.toString()
        user = r.apiUsername
        ssl = r.apiSsl
        wan = r.wanInterface
        active = r.isActive
        notes = r.notes
    }

    /** مفتاح التشفير يبدّل المنفذ الافتراضي (8728 ↔ 8729) كما في الموقع */
    fun toggleSsl(on: Boolean) {
        ssl = on
        if (on && port == "8728") port = "8729"
        if (!on && port == "8729") port = "8728"
    }

    fun connection(id: Long?): Map<String, Any?> = mapOf(
        "host" to host.trim(), "api_port" to (port.toIntOrNull() ?: 0), "api_username" to user.trim(),
        "api_password" to password, "api_ssl" to ssl, "router_id" to id,
    )

    fun body(): Map<String, Any?> = mapOf(
        "name" to name.trim(), "area_id" to areaId, "site_id" to siteId, "lat" to lat.trim(), "lng" to lng.trim(),
        "host" to host.trim(), "api_port" to (port.toIntOrNull() ?: 0), "api_username" to user.trim(), "api_password" to password,
        "api_ssl" to ssl, "wan_interface" to wan.trim(), "is_active" to active, "notes" to notes.trim(),
    )
}

private data class RouterFormLoad(val options: RouterOptions, val router: RouterValues?)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RouterFormScreen(id: Long?, host: String? = null, name: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val vm: RouterFormModel = viewModel(key = "router-form:$id") { RouterFormModel() }
    val (state, loader) = rememberLoader("router-form:$id") {
        coroutineScope {
            val o = async { app.repo.routerOptions() }
            val r = async { id?.let { app.repo.routerForm(it).router } }
            RouterFormLoad(o.await(), r.await())
        }
    }
    val load by state
    var delete by remember { mutableStateOf(false) }

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        d.router?.let { vm.fill(it) } ?: run {
            host?.let { vm.host = it }
            name?.let { vm.name = it }
        }
    }

    fun test() {
        vm.testError = null
        run.fetch("test", onError = { vm.test = null; vm.testError = it.friendly() }, block = { app.repo.routerTest(vm.connection(id)) }) { vm.test = it }
    }

    fun save() {
        run.run(key = "save", onDone = { r ->
            app.changed()
            val newId = r.newId
            if (id == null && newId != null) nav.navigate(RouterR(newId)) { popUpTo<RouterFormR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.routerSave(id, vm.body()) }
    }

    val full = id == null && load.data?.options?.full == true
    Screen(
        if (id == null) "إضافة جهاز MikroTik" else "تعديل جهاز MikroTik",
        subtitle = if (id != null) load.data?.router?.name else null,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (load.data != null) ({
            ActionBar {
                Button(
                    if (id == null) "إضافة الجهاز" else "حفظ", { save() }, Modifier.weight(1f), icon = if (id == null) Lucide.Plus else Lucide.Save,
                    loading = run.isBusy("save"),
                    enabled = !full && vm.name.isNotBlank() && vm.host.isNotBlank() && vm.user.isNotBlank() && (id != null || vm.password.isNotEmpty()) && run.busy == null,
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 160.dp) { d ->
            if (full) item(key = "full") {
                Banner(Lucide.TriangleAlert, "بلغ الحساب الحد الأقصى لأجهزة MikroTik.", c.warning)
            }
            item(key = "info") {
                Panel(Lucide.Router, "بيانات جهاز MikroTik") {
                    Field(vm.name, { vm.name = it.take(100) }, "اسم جهاز MikroTik", icon = Lucide.Router, error = run.err("name"))
                    Spacer(Modifier.height(12.dp))
                    Picker(
                        "المنطقة", d.options.areas, d.options.areas.firstOrNull { it.id == vm.areaId }, IdName::name, { vm.areaId = it.id },
                        icon = Lucide.MapPin, error = run.err("area_id"), allowNone = "بلا منطقة", onNone = { vm.areaId = null },
                    )
                }
            }
            item(key = "place") {
                Panel(Lucide.MapPin, "الموقع") {
                    LocationFields(
                        vm.lat, vm.lng, { vm.lat = it }, { vm.lng = it },
                        sites = d.options.sites, siteId = vm.siteId, onSite = { vm.siteId = it }, error = run.err("lat"),
                    )
                }
            }
            item(key = "api") {
                Panel(Lucide.Plug, "الاتصال عبر API") {
                    Field(
                        vm.host, { v -> vm.host = v.filterNot { it.isWhitespace() }.take(255) }, "العنوان (IP عام أو نطاق)",
                        icon = Lucide.Globe, keyboard = KeyboardType.Uri, ltr = true, error = run.err("host"),
                    )
                    if (d.options.tunnels.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            d.options.tunnels.forEach { t ->
                                ActionChip("${t.name} · ${t.address}", Lucide.Waypoints, { vm.host = t.address }, tint = if (vm.host == t.address) c.success else c.accent)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field(vm.port, { v -> vm.port = v.filter { it.isDigit() }.take(5) }, "المنفذ", Modifier.weight(0.42f), keyboard = KeyboardType.Number, ltr = true, error = run.err("api_port"))
                        Field(vm.user, { v -> vm.user = v.filterNot { it.isWhitespace() }.take(64) }, "مستخدم API", Modifier.weight(0.58f), icon = Lucide.User, ltr = true, error = run.err("api_username"))
                    }
                    Spacer(Modifier.height(12.dp))
                    Field(
                        vm.password, { vm.password = it.take(128) }, if (id == null) "كلمة مرور API" else "كلمة مرور جديدة",
                        icon = Lucide.KeyRound, password = true, ltr = true, error = run.err("api_password"),
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleRow("اتصال مشفّر (API-SSL)", vm.ssl, { vm.toggleSsl(it) }, icon = Lucide.Lock)
                    Spacer(Modifier.height(14.dp))
                    Button(
                        "اختبار الاتصال", { test() }, Modifier.fillMaxWidth(), icon = Lucide.Activity, tone = Tone.Neutral,
                        loading = run.isBusy("test"), enabled = vm.host.isNotBlank() && vm.user.isNotBlank() && run.busy == null,
                    )
                    AnimatedVisibility(vm.test != null || vm.testError != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            TestResult(vm.test, vm.testError, vm.wan) { vm.wan = it }
                        }
                    }
                }
            }
            item(key = "settings") {
                Panel(Lucide.SlidersHorizontal, "الإعدادات") {
                    Field(
                        vm.wan, { v -> vm.wan = v.filterNot { it.isWhitespace() }.take(64) }, "واجهة الإنترنت (WAN)",
                        icon = Lucide.EthernetPort, ltr = true, error = run.err("wan_interface"),
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleRow("مفعّل في النظام", vm.active, { vm.active = it }, icon = Lucide.Power)
                    Spacer(Modifier.height(12.dp))
                    Field(vm.notes, { vm.notes = it.take(500) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 3, error = run.err("notes"))
                }
            }
            if (id != null) item(key = "danger") {
                Glass(Modifier.fillMaxWidth(), tint = c.danger) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("حذف جهاز MikroTik", style = Theme.t.heading, color = c.text)
                            Text(d.router?.name.orEmpty(), style = Theme.t.caption, color = c.textDim)
                        }
                        Button("حذف", { delete = true }, icon = Lucide.Trash2, tone = Tone.Danger, height = 44.dp, enabled = run.busy == null)
                    }
                }
            }
        }
    }

    if (delete && id != null) {
        Confirm("حذف جهاز MikroTik ${load.data?.router?.name.orEmpty()} من النظام؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { delete = false }) {
            delete = false
            run.run(key = "delete", onDone = {
                app.changed()
                if (!nav.popBackStack(RouterR(id), inclusive = true)) nav.popBackStack()
            }) { app.repo.routerDelete(id) }
        }
    }
}

/** نتيجة اختبار الاتصال: هوية الجهاز وإصداره، والمنافذ (اختيار واجهة الإنترنت منها) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestResult(test: RouterTest?, error: String?, wan: String, onWan: (String) -> Unit) {
    val c = Theme.c
    if (error != null) {
        Banner(Lucide.CircleX, error, c.danger)
        return
    }
    val t = test ?: return
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.success.copy(alpha = 0.08f))
            .border(1.dp, c.success.copy(alpha = 0.25f), RoundedCornerShape(18.dp)).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.CircleCheck, null, tint = c.success, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(t.identity ?: t.message.orEmpty(), style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
            Tag(Fmt.ltr("${t.latency} ms"), c.success)
        }
        Spacer(Modifier.height(8.dp))
        Text(listOfNotNull(t.board, t.version?.let { "RouterOS $it" }).joinToString(" · "), style = Theme.t.body, color = c.textDim)
        t.uptime?.let { Text("مدة التشغيل: $it", style = Theme.t.caption, color = c.textDim) }
        if (t.interfaces.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("واجهة الإنترنت (WAN)", style = Theme.t.label, color = c.textDim)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                t.interfaces.forEach { i ->
                    val on = i.name == wan
                    Row(
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(if (on) c.primary.copy(alpha = 0.16f) else c.surfaceHigh)
                            .border(1.dp, if (on) c.primary.copy(alpha = 0.5f) else c.stroke, RoundedCornerShape(12.dp))
                            .pressable { onWan(i.name) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusDot(if (i.running) c.success else c.textFaint, size = 7.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(i.name, style = Theme.t.mono, color = if (on) c.primary else c.text)
                    }
                }
            }
        }
    }
}

@Composable
internal fun Banner(icon: ImageVector, text: String, color: Color, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val c = Theme.c
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
        if (action != null) {
            Spacer(Modifier.width(8.dp))
            action()
        }
    }
}

// ---------------------------------------------------------------------
// معالج الربط: الاسم وطريقة الاتصال، ثم أمر واحد، ثم متابعة حية
// ---------------------------------------------------------------------

@Composable
fun RouterConnectScreen(id: Long?) {
    if (id == null) ConnectStart() else ConnectProgress(id)
}

/** شريط الخطوات الثلاث */
@Composable
private fun WizardSteps(current: Int, done: Boolean = false) {
    val c = Theme.c
    val labels = listOf("الاسم والطريقة", "أمر الربط", "المتابعة")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { i, label ->
            val step = i + 1
            val finished = done || step < current
            val on = step == current && !done
            val color = when {
                finished -> c.success
                on -> c.primary
                else -> c.textFaint
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(color.copy(alpha = if (on || finished) 0.16f else 0.08f))
                        .border(1.5.dp, color.copy(alpha = if (on || finished) 0.7f else 0.25f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (finished) Icon(Lucide.Check, null, tint = color, modifier = Modifier.size(17.dp))
                    else Text(Fmt.int(step), style = Theme.t.bodyStrong, color = color)
                }
                Spacer(Modifier.height(6.dp))
                Text(label, style = Theme.t.caption, color = if (on) c.text else c.textDim, textAlign = TextAlign.Center, maxLines = 1)
            }
            if (i < labels.size - 1) {
                Box(Modifier.weight(0.5f).padding(bottom = 22.dp).height(2.dp).clip(CircleShape).background(if (finished) c.success.copy(alpha = 0.6f) else c.stroke))
            }
        }
    }
}

@Composable
private fun ConnectStart() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("connect-options") { app.repo.routerOptions() }
    val load by state
    var name by remember { mutableStateOf("") }
    var areaId by remember { mutableStateOf<Long?>(null) }
    var method by remember { mutableStateOf<String?>(null) }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("8728") }
    val tunnel = load.data?.tunnel == true
    val m = method ?: if (tunnel) "tunnel" else "public"

    fun start() {
        val body = buildMap<String, Any?> {
            put("name", name.trim())
            put("area_id", areaId)
            put("method", m)
            if (m == "public") {
                put("host", host.trim())
                put("api_port", port.toIntOrNull() ?: 0)
            }
        }
        run.run(key = "start", onDone = { r ->
            app.changed()
            r.newId?.let { nav.navigate(RouterConnectR(it)) { popUpTo<RouterConnectR> { inclusive = true } } }
        }) { app.repo.connectStart(body) }
    }

    val o = load.data
    Screen(
        "ربط جهاز MikroTik",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (o != null) ({
            ActionBar {
                Button(
                    "متابعة", { start() }, Modifier.weight(1f), icon = Lucide.ChevronLeft, loading = run.isBusy("start"),
                    enabled = o.panelOk && !o.full && name.isNotBlank() && (m == "tunnel" || host.isNotBlank()) && run.busy == null,
                )
            }
        }) else null,
    ) {
        item(key = "steps") { WizardSteps(1) }
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 140.dp) { d ->
            if (d.count == 0) item(key = "hero") {
                Glass(Modifier.fillMaxWidth(), tint = c.primary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(Theme.c.brandBrush), contentAlignment = Alignment.Center) {
                            Icon(Lucide.Router, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("أهلاً بك! لنربط أول جهاز MikroTik", style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (!d.panelOk) item(key = "panel") { Banner(Lucide.TriangleAlert, "الرابط العام للنظام غير مضبوط.", c.warning) }
            if (d.full) item(key = "full") { Banner(Lucide.TriangleAlert, "بلغ الحساب الحد الأقصى لأجهزة MikroTik.", c.warning) }
            item(key = "name") {
                Panel(Lucide.Router, "الجهاز") {
                    Field(name, { name = it.take(100) }, "اسم الجهاز", icon = Lucide.Router, error = run.err("name"))
                    if (d.areas.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Picker("المنطقة", d.areas, d.areas.firstOrNull { it.id == areaId }, IdName::name, { areaId = it.id }, icon = Lucide.MapPin, allowNone = "بدون", onNone = { areaId = null })
                    }
                }
            }
            item(key = "method") {
                Panel(Lucide.Network, "كيف يتصل النظام بالجهاز؟") {
                    MethodCard(
                        Lucide.Waypoints, "نفق آمن",
                        if (tunnel) "يعمل حتى بدون عنوان IP عام، ودون فتح أي منفذ. يحتاج RouterOS 7." else "غير متاح على هذا الخادم.",
                        selected = m == "tunnel", enabled = tunnel, badge = if (tunnel) "موصى به" else null,
                    ) { method = "tunnel" }
                    Spacer(Modifier.height(10.dp))
                    MethodCard(Lucide.Globe, "عنوان IP عام", "للجهاز عنوان عام ثابت أو اسم DDNS يصل إليه الخادم.", selected = m == "public") { method = "public" }
                    AnimatedVisibility(m == "public", enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        Column {
                            Spacer(Modifier.height(14.dp))
                            Field(host, { v -> host = v.filterNot { it.isWhitespace() }.take(255) }, "العنوان العام للجهاز", icon = Lucide.Globe, keyboard = KeyboardType.Uri, ltr = true, error = run.err("host"))
                            Spacer(Modifier.height(12.dp))
                            Field(port, { v -> port = v.filter { it.isDigit() }.take(5) }, "منفذ API", icon = Lucide.Hash, keyboard = KeyboardType.Number, ltr = true, error = run.err("api_port"))
                        }
                    }
                }
            }
            item(key = "manual") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    ActionChip("إضافة يدوية ببيانات API", Lucide.SlidersHorizontal, { nav.navigate(RouterFormR()) { popUpTo<RouterConnectR> { inclusive = true } } }, tint = c.textDim)
                }
            }
        }
    }
}

@Composable
private fun MethodCard(icon: ImageVector, title: String, text: String, selected: Boolean, enabled: Boolean = true, badge: String? = null, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f).clip(shape)
            .background(if (selected) c.primary.copy(alpha = 0.10f) else c.surfaceHigh.copy(alpha = 0.6f))
            .border(1.5.dp, if (selected) c.primary.copy(alpha = 0.6f) else c.stroke, shape)
            .pressable(enabled = enabled, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background((if (selected) c.primary else c.textDim).copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (selected) c.primary else c.textDim, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = Theme.t.bodyStrong, color = c.text)
                if (badge != null) {
                    Spacer(Modifier.width(6.dp))
                    Tag(badge, c.success)
                }
            }
            Text(text, style = Theme.t.caption, color = c.textDim)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(22.dp).clip(CircleShape).background(if (selected) c.primary else Color.Transparent)
                .border(1.5.dp, if (selected) c.primary else c.textFaint, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(13.dp)) }
    }
}

private val StepLabels = mapOf(
    "fetched" to ("استلام الجهاز لإعدادات الربط" to Lucide.CloudDownload),
    "tunnel" to ("النفق الآمن متصل" to Lucide.Waypoints),
    "api" to ("الجهاز متصل بالنظام" to Lucide.Router),
    "cards" to ("الكروت جاهزة (Hot Spot وملفات السرعة)" to Lucide.Ticket),
)

@Composable
private fun ConnectProgress(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val copy = rememberCopy()
    val context = LocalContext.current
    val (state, loader) = rememberLoader("connect:$id") { app.repo.connectInfo(id) }
    val load by state
    var status by remember { mutableStateOf<ConnectStatus?>(null) }
    var pollError by remember { mutableStateOf<String?>(null) }
    var script by remember { mutableStateOf(false) }
    val ready = status?.done == true || load.data?.ready == true

    // متابعة حية: طلب كل 3 ثوانٍ حتى يجهز الجهاز (الخادم يحدّد وتيرة الاتصال الفعلية بالجهاز)
    LaunchedEffect(id, load.data != null) {
        if (load.data == null) return@LaunchedEffect
        while (true) {
            runCatching { app.repo.connectStatus(id) }
                .onSuccess { status = it; pollError = null; if (it.done) { app.changed(); return@LaunchedEffect } }
                .onFailure { pollError = it.friendly() }
            delay(3000)
        }
    }

    Screen(
        load.data?.router?.name?.let { "ربط $it" } ?: "ربط جهاز MikroTik",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (ready) ({
            ActionBar { Button("فتح الجهاز", { nav.navigate(RouterR(id)) { popUpTo<RouterConnectR> { inclusive = true } } }, Modifier.weight(1f), icon = Lucide.Router) }
        }) else null,
    ) {
        item(key = "steps") { WizardSteps(2, done = ready) }
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 150.dp) { d ->
            if (ready) {
                item(key = "done") {
                    Glass(Modifier.fillMaxWidth(), tint = c.success) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(64.dp).clip(CircleShape).background(c.success.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Icon(Lucide.CircleCheck, null, tint = c.success, modifier = Modifier.size(34.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("تم ربط ${d.router.name} وأصبح جاهزاً للكروت", style = Theme.t.heading, color = c.text, textAlign = TextAlign.Center)
                            if (s.can("cards.generate")) {
                                Spacer(Modifier.height(14.dp))
                                ActionChip("توليد كروت", Lucide.WandSparkles, { nav.navigate(GenerateR()) })
                            }
                        }
                    }
                }
            } else {
                item(key = "command") {
                    Panel(Lucide.SquareTerminal, "أمر الربط · Terminal جهاز MikroTik") {
                        val cmd = d.command
                        if (cmd != null) {
                            CodeBox(cmd)
                            Spacer(Modifier.height(12.dp))
                            Button("نسخ الأمر", { copy(cmd) }, Modifier.fillMaxWidth(), icon = Lucide.Copy)
                            d.expires?.let {
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Lucide.Clock, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("صالح حتى ${Fmt.dateTime(it)}", style = Theme.t.caption, color = c.textDim)
                                }
                            }
                        } else {
                            Banner(Lucide.Clock, "انتهت صلاحية أمر الربط", c.warning)
                            Spacer(Modifier.height(12.dp))
                            Button(
                                "إنشاء أمر جديد", { run.run(key = "token", onDone = { loader.refresh() }) { app.repo.connectToken(id) } },
                                Modifier.fillMaxWidth(), icon = Lucide.RefreshCw, loading = run.isBusy("token"),
                            )
                        }
                        if (d.script != null || d.scriptError != null) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable { script = !script }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Lucide.FileCode2, null, tint = c.textDim, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("السكربت الكامل", style = Theme.t.bodyStrong, color = c.textDim, modifier = Modifier.weight(1f))
                                Icon(Lucide.ChevronDown, null, tint = c.textFaint, modifier = Modifier.size(16.dp).rotate(if (script) 180f else 0f))
                            }
                            AnimatedVisibility(script, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                                Column {
                                    Spacer(Modifier.height(8.dp))
                                    val text = d.script
                                    if (text != null) {
                                        CodeBox(text, maxHeight = 320)
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button("نسخ", { copy(text) }, Modifier.weight(1f), icon = Lucide.Copy, tone = Tone.Neutral, height = 46.dp)
                                            Button(
                                                "مشاركة الملف", { Share.file(context, d.file.ifBlank { "madix-nexus.rsc" }, text.toByteArray(), "text/plain") },
                                                Modifier.weight(1f), icon = Lucide.FileDown, tone = Tone.Neutral, height = 46.dp,
                                            )
                                        }
                                    } else d.scriptError?.let { Banner(Lucide.CircleX, it, c.danger) }
                                }
                            }
                        }
                    }
                }
            }
            item(key = "live") {
                Glass(Modifier.fillMaxWidth().animateContentSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("المتابعة الحية", style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
                        if (!ready) CircularProgressIndicator(Modifier.size(16.dp), color = c.primary, strokeWidth = 2.dp)
                    }
                    Spacer(Modifier.height(12.dp))
                    val keys = listOfNotNull("fetched", if (d.tunnel) "tunnel" else null, "api", "cards")
                    keys.forEachIndexed { i, k ->
                        val step = status?.steps?.get(k)
                        val st = if (ready) "done" else step?.state ?: "wait"
                        val (label, icon) = StepLabels.getValue(k)
                        StepRow(label, icon, st, step?.detail)
                        if (i < keys.size - 1) Spacer(Modifier.height(4.dp))
                    }
                    pollError?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = Theme.t.caption, color = c.warning)
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.stroke))
                    Spacer(Modifier.height(10.dp))
                    Meta("الطريقة", if (d.tunnel) "نفق آمن" else "عنوان عام")
                    Meta("العنوان", "${d.router.host}:${d.router.port}", mono = true)
                    Meta("مستخدم API", d.router.user, mono = true)
                }
            }
        }
    }
}

@Composable
private fun Meta(label: String, value: String, mono: Boolean = false) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
        Text(value, style = if (mono) Theme.t.mono.copy(textDirection = TextDirection.Ltr) else Theme.t.bodyStrong, color = c.text)
    }
}

@Composable
private fun StepRow(label: String, icon: ImageVector, state: String, detail: String?) {
    val c = Theme.c
    val color = when (state) {
        "done" -> c.success
        "error" -> c.danger
        "work" -> c.primary
        else -> c.textFaint
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            when (state) {
                "done" -> Icon(Lucide.CircleCheck, null, tint = color, modifier = Modifier.size(18.dp))
                "error" -> Icon(Lucide.TriangleAlert, null, tint = color, modifier = Modifier.size(18.dp))
                "work" -> {
                    val t = rememberInfiniteTransition(label = "work")
                    val a by t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse), label = "a")
                    Icon(icon, null, tint = color, modifier = Modifier.size(18.dp).alpha(a))
                }
                else -> Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).heightIn(min = 34.dp), verticalArrangement = Arrangement.Center) {
            Text(label, style = Theme.t.bodyStrong, color = if (state == "wait") c.textDim else c.text)
            if (!detail.isNullOrBlank()) Text(detail, style = Theme.t.caption, color = if (state == "error") c.danger else c.textDim)
        }
    }
}

/** كتلة أوامر بعنوان وزر نسخ */
@Composable
internal fun CopyCode(label: String, text: String, maxHeight: Int = 140) {
    val c = Theme.c
    val copy = rememberCopy()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
        MiniAction(Lucide.Copy, "نسخ", c.primary) { copy(text) }
    }
    Spacer(Modifier.height(6.dp))
    CodeBox(text, maxHeight)
}

/** كتلة أوامر بخط ثابت قابلة للتحديد، من اليسار إلى اليمين */
@Composable
internal fun CodeBox(text: String, maxHeight: Int = 220) {
    val c = Theme.c
    Box(
        Modifier.fillMaxWidth().heightIn(max = maxHeight.dp).clip(RoundedCornerShape(14.dp)).background(c.bg.copy(alpha = 0.6f))
            .border(1.dp, c.stroke, RoundedCornerShape(14.dp)),
    ) {
        SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
            Text(
                text, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr, fontWeight = FontWeight.Normal), color = c.text,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}
