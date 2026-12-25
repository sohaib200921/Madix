package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.core.latin
import com.madixnexus.android.data.RadiusInfo
import com.madixnexus.android.data.RadiusRouter
import com.madixnexus.android.data.body
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.SavedSecret
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Switch
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileRows
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// RADIUS (User Manager): حالة السيرفر، والأجهزة المربوطة، والإعدادات، كما في الموقع.
// لا يربط التطبيق جهازاً من تلقاء نفسه: الربط مطفأ حتى يفعّله المدير ويحفظ.
// ---------------------------------------------------------------------

/** ما يُعدَّل في الصفحة قبل الحفظ، مأخوذ من آخر قراءة */
class RadiusModel : ViewModel() {
    var ready = false
    var enabled by mutableStateOf(false)
    var serverId by mutableStateOf<Long?>(null)
    var address by mutableStateOf("")
    var secret by mutableStateOf("")
    var interim by mutableIntStateOf(5)
    var fallback by mutableStateOf("local")
    var fallbackAfter by mutableStateOf("3")
    val linked = mutableStateMapOf<Long, Boolean>()
    val addr = mutableStateMapOf<Long, String>()

    fun fill(d: RadiusInfo) {
        ready = true
        enabled = d.enabled
        serverId = d.serverId
        address = d.address
        secret = ""
        interim = d.interim
        fallback = d.fallback
        fallbackAfter = d.fallbackAfter.toString()
        linked.clear()
        addr.clear()
        d.routers.forEach { r ->
            linked[r.id] = r.linked
            addr[r.id] = r.address.orEmpty()
        }
    }

    fun body(d: RadiusInfo): Map<String, Any?> = mapOf(
        "enabled" to enabled,
        "server_id" to serverId,
        "address" to address.trim(),
        "secret" to secret.trim(),
        "interim" to interim,
        "fallback" to fallback,
        "fallback_after" to fallbackAfter.trim(),
        "nas" to d.routers.filter { linked[it.id] == true }.map { it.id },
        // السيرفر نفسه يُرى من 127.0.0.1 فلا عنوان له
        "addr" to d.routers.filter { it.id != serverId }.associate { it.id.toString() to addr[it.id].orEmpty().trim() },
    )
}

private val Fallbacks = listOf(
    "local" to "تشغيل محلي مؤقت على الأجهزة حتى يعود",
    "none" to "رفض الدخول الجديد حتى يعود (الجلسات القائمة تستمر)",
)

@Composable
fun RadiusScreen() {
    val app = LocalApp.current
    val run = rememberRunner()
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val manage = s.can("radius.manage")
    val vm: RadiusModel = viewModel(key = "radius") { RadiusModel() }
    val (state, loader) = rememberLoader("radius") { app.repo.radius() }
    val load by state
    RefreshOnReturn { loader.refresh(silent = true) }
    val twoColumns = pageWiderThan(980.dp)

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (!vm.ready) vm.fill(d)
    }

    /** بعد إجراء على الخادم: تُقرأ الحالة من جديد وتُملأ الحقول بما حُفظ */
    fun reload(silent: Boolean = true) {
        loader.refresh(silent) { vm.fill(it) }
    }


    Screen(
        "RADIUS", subtitle = "User Manager", refreshing = load.refreshing, onRefresh = { reload(silent = false) },
        actions = {
            if (manage && load.data?.enabled == true) {
                RoundIcon(Lucide.Activity, { run.run("test", onDone = { reload() }) { app.repo.radiusTest() } }, tint = if (run.isBusy("test")) c.textFaint else c.text, label = "فحص الاتصال")
                RoundIcon(Lucide.RefreshCw, { run.run("sync", onDone = { reload() }) { app.repo.radiusSync() } }, tint = if (run.isBusy("sync")) c.textFaint else c.text, label = "مزامنة الآن")
                RoundIcon(Lucide.RotateCw, { run.run("apply", onDone = { reload() }) { app.repo.radiusApply() } }, tint = if (run.isBusy("apply")) c.textFaint else c.text, label = "إعادة التطبيق")
            }
        },
    ) {
        loaded(load, { reload(silent = false) }, skeleton = 2, skeletonHeight = 160.dp) { d ->
            item(key = "stats") { RadiusStats(d, if (pageWiderThan(720.dp)) 4 else 2) }
            val main: @Composable ColumnScope.() -> Unit = { RadiusRouters(d, vm, manage, run.err("nas")) { id -> run.err("addr.$id") } }
            val side: @Composable ColumnScope.() -> Unit = {
                RadiusSettings(d, vm, manage, err = { run.err(it) }, busy = run.isBusy("save")) {
                    run.run("save", onDone = { reload() }) { app.repo.radiusSave(vm.body(d)) }
                }
            }
            if (twoColumns) {
                item(key = "body") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1.55f), verticalArrangement = Arrangement.spacedBy(12.dp), content = main)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = side)
                    }
                }
            } else {
                item(key = "main") { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = main) }
                item(key = "side") { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = side) }
            }
        }
    }
}

@Composable
private fun RadiusStats(d: RadiusInfo, columns: Int) {
    val c = Theme.c
    val (label, color) = when (d.state) {
        "up" -> "يعمل" to c.success
        "fallback" -> "تشغيل محلي مؤقت" to c.warning
        "down" -> "لا يستجيب" to c.danger
        else -> "مطفأ" to c.textFaint
    }
    val server = d.routers.firstOrNull { it.id == d.serverId }?.name
    val st = d.stats
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        { m ->
            StatTile(
                Lucide.Server, if (server != null) "السيرفر · $server" else "السيرفر", label, color, m,
                foot = if (d.enabled && d.downSince != null) Fmt.ago(d.downSince) else null,
            )
        },
        { m -> StatTile(Lucide.Ticket, "كروت في User Manager", Fmt.int(st.cards), c.primary, m) },
        { m -> StatTile(Lucide.Users, "مشتركون في User Manager", Fmt.int(st.subscribers), c.info, m) },
        { m -> StatTile(Lucide.Clock, "بانتظار الرفع", Fmt.int(st.pending), if (st.pending > 0) c.warning else c.textDim, m) },
    )
    TileRows(tiles, columns)
}

@Composable
private fun RadiusRouters(d: RadiusInfo, vm: RadiusModel, manage: Boolean, nasError: String?, addrError: (Long) -> String?) {
    val c = Theme.c
    Panel(Lucide.Router, "أجهزة MikroTik") {
        nasError?.let {
            Text(it, style = Theme.t.caption, color = c.danger)
            Spacer(Modifier.height(8.dp))
        }
        val wide = pageWiderThan(700.dp)
        if (wide) {
            Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RouterCols.forEach { (label, w) -> Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(w), maxLines = 1) }
            }
        }
        d.routers.forEachIndexed { i, r ->
            if (i > 0) Hairline()
            if (wide) RadiusRouterRow(r, isServer = r.id == vm.serverId, vm, manage, addrError(r.id))
            else RadiusRouterCard(r, isServer = r.id == vm.serverId, vm, manage, addrError(r.id))
        }
    }
}

private val RouterCols = listOf("الجهاز" to 1.5f, "عبر RADIUS" to 0.75f, "عنوانه كما يراه السيرفر" to 1.35f, "الحالة" to 1.1f)

@Composable
private fun RadiusRouterRow(r: RadiusRouter, isServer: Boolean, vm: RadiusModel, manage: Boolean, error: String?) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadiusRouterName(r, isServer, Modifier.weight(RouterCols[0].second))
        Box(Modifier.weight(RouterCols[1].second)) {
            Switch(vm.linked[r.id] == true, { vm.linked[r.id] = it }, enabled = manage)
        }
        Column(Modifier.weight(RouterCols[2].second)) {
            if (isServer) {
                Text(
                    "127.0.0.1", style = Theme.t.body.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left), color = c.textFaint,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp),
                )
            } else {
                AddrInput(vm.addr[r.id].orEmpty(), { vm.addr[r.id] = it }, r.hostIp.orEmpty(), manage, error != null)
                error?.let { Text(it, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(top = 4.dp)) }
            }
        }
        Column(Modifier.weight(RouterCols[3].second), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (r.linked) RadiusRouterState(r) else Text("—", style = Theme.t.body, color = c.textFaint)
        }
    }
}

/** الجهاز على الهاتف: الاسم والمفتاح، ثم حالته، وعنوانه كما يراه السيرفر حين يُربط */
@Composable
private fun RadiusRouterCard(r: RadiusRouter, isServer: Boolean, vm: RadiusModel, manage: Boolean, error: String?) {
    val c = Theme.c
    val on = vm.linked[r.id] == true
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadiusRouterName(r, isServer, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Switch(on, { vm.linked[r.id] = it }, enabled = manage)
        }
        if (r.linked) RadiusRouterState(r)
        if (!isServer && (on || error != null)) {
            Text("عنوانه كما يراه السيرفر", style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(top = 6.dp))
            AddrInput(vm.addr[r.id].orEmpty(), { vm.addr[r.id] = it }, r.hostIp.orEmpty(), manage, error != null)
            error?.let { Text(it, style = Theme.t.caption, color = c.danger) }
        }
    }
}

@Composable
private fun RadiusRouterName(r: RadiusRouter, isServer: Boolean, modifier: Modifier) {
    val c = Theme.c
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (isServer) {
                Spacer(Modifier.width(6.dp))
                Tag("السيرفر", c.violet)
            }
        }
        Text(
            listOfNotNull(r.host?.let { Fmt.ltr(it) }, r.version?.let { Fmt.ltr("RouterOS " + it.substringBefore(" (")) }).dots(),
            style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RadiusRouterState(r: RadiusRouter) {
    val c = Theme.c
    val (label, color) = when (r.state) {
        "applied" -> "مربوط" to c.success
        "migrating" -> "ينقل الحسابات المحلية" to c.info
        "error" -> "خطأ" to c.danger
        else -> "لم يُطبَّق" to c.textDim
    }
    Tag(label, color)
    if (r.local > 0) Text("حسابات محلية: ${Fmt.int(r.local)}", style = Theme.t.caption, color = c.textDim)
    if (!r.error.isNullOrBlank()) {
        Text(r.error, style = Theme.t.caption, color = c.danger, maxLines = 3, overflow = TextOverflow.Ellipsis)
    } else if (r.appliedAt != null) {
        Text(Fmt.dateTime(r.appliedAt), style = Theme.t.caption, color = c.textDim, maxLines = 1)
    }
}

/** حقل عنوان صغير داخل صف الجدول، كحقل الموقع الصغير */
@Composable
private fun AddrInput(value: String, onChange: (String) -> Unit, placeholder: String, enabled: Boolean, bad: Boolean) {
    val c = Theme.c
    var focused by remember { mutableStateOf(false) }
    val style = Theme.t.body.copy(color = c.text, textDirection = TextDirection.Ltr, textAlign = TextAlign.Left)
    @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
    BasicTextField(
        value = value,
        onValueChange = { v -> onChange(v.latin().filter { it.isDigit() || it == '.' || it == ':' || it in 'a'..'f' || it in 'A'..'F' }.take(45)) },
        enabled = enabled,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(c.primary),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surfaceHigh)
                    .border(if (focused) 1.5.dp else 1.dp, if (bad) c.danger else if (focused) c.primary else c.stroke, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                // propagateMinConstraints: يملأ النص عرض الحقل فيبقى على اليسار كالعنوان الخافت
                Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, style = style.copy(color = c.textFaint), maxLines = 1)
                    inner()
                }
            }
        },
        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
    )
}

@Composable
private fun RadiusSettings(d: RadiusInfo, vm: RadiusModel, manage: Boolean, err: (String) -> String?, busy: Boolean, onSave: () -> Unit) {
    val c = Theme.c
    Panel(Lucide.ShieldCheck, "الإعدادات") {
        ToggleRow("تشغيل RADIUS", vm.enabled, { if (manage) vm.enabled = it }, icon = Lucide.Power)
        Spacer(Modifier.height(12.dp))
        Picker(
            "سيرفر User Manager", d.routers, d.routers.firstOrNull { it.id == vm.serverId }, RadiusRouter::name, { vm.serverId = it.id },
            icon = Lucide.Server, error = err("server_id"), allowNone = "—", onNone = { vm.serverId = null },
        )
        Spacer(Modifier.height(12.dp))
        Field(vm.address, { vm.address = it.take(45) }, "عنوان السيرفر كما تراه الأجهزة", icon = Lucide.Network, ltr = true, enabled = manage, error = err("address"))
        Spacer(Modifier.height(12.dp))
        Field(
            vm.secret, { vm.secret = it.take(64) }, "كلمة السر المشتركة", icon = Lucide.KeyRound, password = true, ltr = true, enabled = manage,
            error = err("secret"), placeholder = if (d.hasSecret) SavedSecret else null,
        )
        Spacer(Modifier.height(12.dp))
        val interims = d.interims.ifEmpty { listOf(1, 2, 5, 10, 15, 30) }
        Picker("تحديث الحساب كل (دقيقة)", interims, vm.interim, { Fmt.ltr(it.toString()) }, { vm.interim = it }, icon = Lucide.Timer, error = err("interim"))
        Spacer(Modifier.height(12.dp))
        Picker("عند انقطاع السيرفر", Fallbacks, Fallbacks.firstOrNull { it.first == vm.fallback }, { it.second }, { vm.fallback = it.first }, icon = Lucide.ShieldAlert, error = err("fallback"))
        Spacer(Modifier.height(12.dp))
        Field(vm.fallbackAfter, { vm.fallbackAfter = it.take(2) }, "بعد انقطاع (دقيقة)", icon = Lucide.Hourglass, ltr = true, enabled = manage, error = err("fallback_after"))
        if (manage) {
            Spacer(Modifier.height(16.dp))
            Button("حفظ وتطبيق", onSave, Modifier.fillMaxWidth(), icon = Lucide.Save, loading = busy)
        }
    }
}
