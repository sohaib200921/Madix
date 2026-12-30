package com.madixnexus.desktop.ui.screens.hotspot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.data.HotspotHub
import com.madixnexus.desktop.data.HsReason
import com.madixnexus.desktop.data.HsRouter
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Donut
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Grid
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.InfoRow
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Meter
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Runner
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.Slice
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberCopy
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.components.well
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.HotspotAdsR
import com.madixnexus.desktop.ui.nav.JobR
import com.madixnexus.desktop.ui.nav.LoginLogR
import com.madixnexus.desktop.ui.nav.LoginPageR
import com.madixnexus.desktop.ui.nav.ModuleSettingsR
import com.madixnexus.desktop.ui.nav.RouterTabR
import com.madixnexus.desktop.ui.nav.SystemSettingsR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.screens.network.CopyCode
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

// ---------------------------------------------------------------------
// ربط Hot Spot: نبض الدخول خلال 24 ساعة، نشر ملفات الربط، وكود الصفحات
// ---------------------------------------------------------------------

/** دوال مكتبة الربط كما تُستدعى من صفحات MikroTik */
private val SdkCalls = listOf(
    "SNHotspot.login(options)",
    "SNHotspot.status(options)",
    "SNHotspot.info(callback)",
    "SNHotspot.renderAds('#sn-ads')",
    "SNHotspot.ads(callback)",
    "SNHotspot.submitLogin(user, pass)",
    "SNHotspot.normalize(code)",
    "SNHotspot.formatBytes(bytes)",
    "SNHotspot.formatDuration(seconds)",
)

@Composable
fun HotspotScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val context = LocalContext.current
    val run = rememberRunner()
    val (state, loader) = rememberLoader("hotspot") { app.repo.hotspotHub() }
    val load by state
    var deploy by rememberSaveable { mutableStateOf(false) }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        "ربط Hot Spot",
        subtitle = load.data?.panel?.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it.substringAfter("://").trimEnd('/')) },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.can?.log == true) RoundIcon(Lucide.List, { nav.navigate(LoginLogR()) }, label = "سجل الدخول") },
        bottomBar = load.data?.takeIf { it.routers.isNotEmpty() }?.let { d ->
            {
                ActionBar {
                    Button("نشر ملفات الربط", { deploy = true }, Modifier.weight(1f), icon = Lucide.CloudUpload, enabled = d.panelOk && d.routers.any { it.active })
                }
            }
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 128.dp) { d ->
            if (!d.panelOk) item(key = "panel") {
                Banner(
                    Lucide.TriangleAlert, "الرابط العام للنظام غير مضبوط، فلا تصل صفحات MikroTik إلى النظام.", c.warning,
                    action = if (d.can.settings) ({ ActionChip("الإعدادات", Lucide.Settings, { nav.navigate(SystemSettingsR("general")) }, tint = c.warning) }) else null,
                )
            }
            item(key = "pulse") { Pulse(d) { result -> if (d.can.log) nav.navigate(LoginLogR(result = result)) } }
            if (d.reasons.isNotEmpty()) item(key = "reasons") {
                Reasons(d.reasons, d.can.log) { nav.navigate(LoginLogR(result = "reject", reason = it.key)) }
            }
            item(key = "links") { Shortcuts(d) { nav.navigate(it) } }
            item(key = "routers") {
                RoutersPanel(
                    d, run,
                    onOpen = { r -> if (d.can.routers) nav.navigate(RouterTabR(r.id, "setup", r.name)) },
                    onDownload = { r ->
                        run.fetch(key = "zip:${r.id}", block = { app.repo.hotspotFiles(r.id) }) { f -> Share.file(context, f.name, f.bytes, f.mime) }
                    },
                )
            }
            item(key = "code") { CodePanel(d) }
            item(key = "setup") { SetupPanel(d) }
            item(key = "calls") { CallsPanel() }
        }
    }

    val data = load.data
    if (deploy && data != null) {
        RoutersSheet(
            "نشر ملفات الربط", data.routers.map { RouterOption(it.id, it.name, it.status, it.active, it.dir.ifBlank { null }) },
            "نشر", Lucide.CloudUpload, onDismiss = { deploy = false },
            busy = run.isBusy("deploy"), error = run.err("routers") ?: run.err("panel"),
        ) { ids ->
            run.run(key = "deploy", onDone = { r ->
                deploy = false
                r.jobId?.let { nav.navigate(JobR(it)) } ?: loader.refresh(silent = true)
            }) { app.repo.hotspotDeploySdk(ids) }
        }
    }
}

/** نبض الدخول: حلقة القبول والرفض مع نسبة القبول في المنتصف */
@Composable
private fun Pulse(d: HotspotHub, onResult: (String?) -> Unit) {
    val c = Theme.c
    val s = d.stats
    val other = (s.total - s.accepted - s.rejected).coerceAtLeast(0)
    val decided = s.accepted + s.rejected
    val rate = if (decided > 0) s.accepted * 100.0 / decided else null
    val tint = when {
        rate == null -> c.primary
        rate >= 80 -> c.success
        rate >= 50 -> c.warning
        else -> c.danger
    }
    Glass(Modifier.fillMaxWidth(), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Donut(
                listOf(Slice(s.accepted.toDouble(), c.success), Slice(s.rejected.toDouble(), c.danger), Slice(other.toDouble(), c.info)),
                size = 118.dp, thickness = 12.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(rate?.let { "${it.roundToInt()}%" } ?: "—", style = Theme.t.number.copy(textDirection = TextDirection.Ltr), color = c.text)
                    Text("قبول", style = Theme.t.caption, color = c.textDim)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("آخر 24 ساعة", style = Theme.t.label, color = c.textDim)
                Text("${Fmt.int(s.total)} محاولة دخول", style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Legend("مقبولة", s.accepted, c.success) { onResult("accept") }
                Legend("مرفوضة", s.rejected, c.danger) { onResult("reject") }
                if (other > 0) Legend("معلومة", other, c.info) { onResult("info") }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.Smartphone, null, tint = c.textDim, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${Fmt.int(s.devices)} جهاز", style = Theme.t.label, color = c.textDim)
                }
            }
        }
    }
}

@Composable
private fun Legend(label: String, value: Int, color: Color, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).pressable(onClick = onClick).padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(9.dp).clip(RoundedCornerShape(3.dp)).background(c.mark(color)))
        Spacer(Modifier.width(8.dp))
        Text(label, style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
        Text(Fmt.int(value), style = Theme.t.bodyStrong, color = c.text)
    }
}

/** أكثر أسباب الرفض: شريط لكل سبب بنسبة إلى أعلاها */
@Composable
private fun Reasons(reasons: List<HsReason>, clickable: Boolean, onOpen: (HsReason) -> Unit) {
    val c = Theme.c
    val top = reasons.maxOf { it.n }.coerceAtLeast(1)
    Panel(Lucide.CircleX, "أسباب الرفض") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            reasons.forEach { r ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable(enabled = clickable) { onOpen(r) }.padding(vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(r.label.trimEnd('.'), style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(8.dp))
                        Text(Fmt.int(r.n), style = Theme.t.bodyStrong, color = c.danger)
                    }
                    Spacer(Modifier.height(6.dp))
                    Meter(r.n.toFloat() / top, color = c.danger, height = 5.dp)
                }
            }
        }
    }
}

private class Shortcut(val title: String, val icon: ImageVector, val tint: Color, val route: Any, val sub: String? = null)

@Composable
private fun Shortcuts(d: HotspotHub, onOpen: (Any) -> Unit) {
    val c = Theme.c
    val items = buildList {
        add(Shortcut("صفحة الدخول", Lucide.LayoutTemplate, c.primary, LoginPageR))
        if (d.can.ads) add(Shortcut("إعلانات الصفحة", Lucide.Megaphone, c.violet, HotspotAdsR))
        if (d.can.log) add(Shortcut("سجل الدخول", Lucide.LogIn, c.info, LoginLogR(), "${Fmt.int(d.stats.total)} اليوم"))
        if (d.can.settings) add(Shortcut("إعدادات Hot Spot", Lucide.SlidersHorizontal, c.accent, ModuleSettingsR("hotspot"), "مهلة ${Fmt.int(d.config.timeout)} ثانية"))
    }
    Grid(items, even = true) { s, m ->
        Glass(m, onClick = { onOpen(s.route) }, tint = s.tint) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconOrb(s.icon, s.tint, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    BasicText(
                        s.title, style = Theme.t.bodyStrong.copy(color = c.text), maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = Theme.t.bodyStrong.fontSize),
                    )
                    s.sub?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun RoutersPanel(d: HotspotHub, run: Runner, onOpen: (HsRouter) -> Unit, onDownload: (HsRouter) -> Unit) {
    val c = Theme.c
    val copy = rememberCopy()
    val pending = d.routers.count { it.active && it.deployedAt == null }
    Panel(Lucide.Router, "أجهزة MikroTik", trailing = { if (pending > 0) Tag("$pending لم تُنشر", c.warning) }) {
        if (d.routers.isEmpty()) {
            Text("لا توجد أجهزة MikroTik", style = Theme.t.body, color = c.textDim)
        }
        d.routers.forEachIndexed { i, r ->
            if (i > 0) Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(c.stroke))
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).pressable(enabled = d.can.routers) { onOpen(r) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(statusColor(c, r.status), pulse = r.status == "online")
                        Spacer(Modifier.width(8.dp))
                        Text(r.name, style = Theme.t.bodyStrong, color = if (r.active) c.text else c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (!r.active) { Spacer(Modifier.width(6.dp)); Tag("متوقف", c.textFaint) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (r.deployedAt != null) Tag("نُشرت ${Fmt.ago(r.deployedAt)}", c.success, icon = Lucide.CloudUpload)
                        else Tag("لم تُنشر", c.warning)
                        Text(r.dir.ifBlank { "—" }, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (r.key.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Lucide.KeyRound, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("${r.key.take(8)}…", style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textDim)
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (r.key.isNotBlank()) MiniAction(Lucide.Copy, "نسخ مفتاح الربط", c.info) { copy(r.key) }
                    MiniAction(if (run.isBusy("zip:${r.id}")) Lucide.Hourglass else Lucide.Download, "تنزيل الملفات", c.primary, enabled = run.busy == null) { onDownload(r) }
                }
            }
        }
    }
}

/** كود الربط لصفحات MikroTik: الدخول، الحالة، والأسعار */
@Composable
private fun CodePanel(d: HotspotHub) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("login.html" to d.snippets.login, "status.html" to d.snippets.status, "الأسعار" to d.snippets.info)
    Panel(Lucide.CodeXml, "كود الربط") {
        Segmented(tabs.map { it.first }, tab, { tab = it })
        Spacer(Modifier.height(12.dp))
        val (name, code) = tabs[tab]
        CopyCode(name, code, maxHeight = 260)
    }
}

@Composable
private fun SetupPanel(d: HotspotHub) {
    val c = Theme.c
    val copy = rememberCopy()
    Panel(Lucide.Info, "الإعداد") {
        InfoRow("رابط النظام", d.panel.ifBlank { "—" }, mono = true, onClick = d.panel.takeIf { it.isNotBlank() }?.let { { copy(it) } })
        InfoRow("ملف المكتبة", d.sdk.name.ifBlank { "—" }, mono = true, onClick = d.sdk.url.takeIf { it.isNotBlank() }?.let { { copy(it) } })
        InfoRow("تحديث المكتبة", d.sdk.updated?.let { Fmt.dateTime(it) } ?: "—")
        InfoRow("مهلة الاتصال", "${Fmt.int(d.config.timeout)} ثانية")
        InfoRow("عند تعذّر الوصول", if (d.config.fallback) "دخول مباشر عبر جهاز MikroTik" else "رفض الدخول", valueColor = if (d.config.fallback) c.warning else null)
        InfoRow("مستخدمو MikroTik المحليون", if (d.config.localUsers) "يدخلون مباشرة عبر الجهاز" else "مرفوضون")
    }
}

@Composable
private fun CallsPanel() {
    val c = Theme.c
    Panel(Lucide.FileCode2, "دوال المكتبة") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SdkCalls.forEach {
                Text(
                    it, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.text,
                    modifier = Modifier.fillMaxWidth().well(RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}
