package com.madixnexus.desktop.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.os.Os
import com.madixnexus.desktop.data.ServerStatus
import com.madixnexus.desktop.data.TgChat
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Grid
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.InfoRow
import com.madixnexus.desktop.ui.components.RingGauge
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Runner
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.screens.network.DotLabel
import com.madixnexus.desktop.ui.theme.Theme
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// ---------------------------------------------------------------------
// الخادم: حالة يكتبها محرك MADIX كل دقيقة، النسخ الاحتياطي، وإشعارات تيليجرام
// (لمالك تثبيت شبكة واحدة على خادم يديره المحرك)
// ---------------------------------------------------------------------

private val Services = listOf(
    Triple("web", "خادم الويب", Lucide.Globe),
    Triple("db", "قاعدة البيانات", Lucide.Database),
    Triple("cron", "المهام المجدولة", Lucide.CalendarClock),
    Triple("firewall", "الجدار الناري", Lucide.ShieldCheck),
    Triple("guard", "الحماية من التخمين", Lucide.ShieldBan),
    Triple("tunnel", "نفق أجهزة MikroTik", Lucide.Waypoints),
    Triple("push", "إشعارات الهواتف", Lucide.BellRing),
)

@Composable
fun ServerScreen() {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("server") { app.repo.server() }
    val load by state
    var confirmBackup by remember { mutableStateOf(false) }
    Every(10_000) { loader.tick() }

    Screen(
        "الخادم", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            val pending = load.data?.backupPending == true || run.isBusy("backup")
            if (load.data != null) RoundIcon(if (pending) Lucide.Hourglass else Lucide.Database, { if (!pending) confirmBackup = true }, label = "نسخة احتياطية الآن")
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 140.dp) { d ->
            item(key = "hero") { Hero(d) }
            item(key = "gauges") { Gauges(d) }
            item(key = "services") { ServicesPanel(d) }
            item(key = "backup") { BackupPanel(d) }
            item(key = "system") { SystemPanel(d) }
            item(key = "alerts") { AlertsPanel(d) }
            item(key = "telegram") { NotifyPanel(d, run) { loader.refresh(silent = true) } }
        }
    }

    if (confirmBackup) Confirm("نسخة احتياطية كاملة للخادم الآن؟", confirm = "إنشاء", icon = Lucide.Database, onDismiss = { confirmBackup = false }) {
        confirmBackup = false
        run.run(key = "backup", onDone = { loader.refresh(silent = true) }) { app.repo.serverBackup() }
    }
}

/** الحالة العامة كما في الموقع: بيانات حديثة، خدمات أساسية تعمل، لا تنبيهات خطيرة حديثة */
@Composable
private fun Hero(d: ServerStatus) {
    val c = Theme.c
    val down = listOf("web", "db", "cron").any { d.services[it] == false }
    val danger = d.alerts.any { it.level == "danger" && it.time > d.now - 3600 }
    val (title, tint) = when {
        !d.fresh -> "لا تصل بيانات حديثة من الخادم" to c.warning
        down || danger -> "يوجد ما يحتاج انتباهك" to c.danger
        d.updates.reboot -> "الخادم يحتاج إعادة تشغيل لإكمال التحديثات" to c.warning
        else -> "كل شيء يعمل" to c.success
    }
    // عمر البيانات يُحسب من ساعة الخادم ويزيد كل ثانية
    val fetched = remember(d) { Os.uptimeMs() }
    var tick by remember { mutableLongStateOf(Os.uptimeMs()) }
    Every(1_000) { tick = Os.uptimeMs() }
    val age = if (d.time > 0) (d.now - d.time) + (tick - fetched).coerceAtLeast(0) / 1000 else null
    Glass(Modifier.fillMaxWidth(), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Server, tint, size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = Theme.t.heading, color = c.text)
                val host = listOf(d.host.domain.ifBlank { d.host.ip }, if (d.host.domain.isNotBlank()) d.host.ip else "").filter { it.isNotBlank() }.dots()
                if (host.isNotBlank()) Text(host, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.End), color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            DotLabel(age?.let { agoShort(it) } ?: "—", if (d.fresh) c.success else c.danger, pulse = d.fresh)
        }
    }
}

@Composable
private fun Gauges(d: ServerStatus) {
    val c = Theme.c
    val mem = if (d.mem.total > 0) (d.mem.used / d.mem.total).toFloat() else 0f
    val disk = if (d.disk.total > 0) (d.disk.used / d.disk.total).toFloat() else 0f
    val cells = listOf(
        GaugeCell("المعالج", Lucide.Cpu, (d.cpu.usage / 100.0).toFloat(), "${Fmt.int(d.cpu.cores)} أنوية", "الحمل ${d.cpu.load.firstOrNull()?.let { Fmt.one(it) } ?: "—"}"),
        GaugeCell("الذاكرة", Lucide.MemoryStick, mem, pair(d.mem.used, d.mem.total), if (d.mem.swapTotal > 0) "Swap ${pair(d.mem.swapUsed, d.mem.swapTotal)}" else null),
        GaugeCell("القرص", Lucide.HardDrive, disk, pair(d.disk.used, d.disk.total), "المتاح ${Fmt.ltr(size(maxOf(0.0, d.disk.total - d.disk.used)))}"),
        GaugeCell("مدة التشغيل", Lucide.Power, null, if (d.host.uptime > 0) Fmt.duration(d.host.uptime) else "—", d.cpu.load.takeIf { it.isNotEmpty() }?.joinToString(" · ") { Fmt.one(it) }),
    )
    Grid(cells, even = true) { g, m ->
        Glass(m) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(g.icon, null, tint = c.textDim, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(g.label, style = Theme.t.label, color = c.textDim)
            }
            Spacer(Modifier.height(12.dp))
            // الحلقة وحدها في سطرها، فتأخذ القيمة عرض البطاقة كله ولا تُقطع
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                val f = g.fraction
                if (f != null) {
                    val tint = when {
                        f >= 0.9f -> c.danger
                        f >= 0.75f -> c.warning
                        else -> c.primary
                    }
                    RingGauge(f.coerceIn(0f, 1f), size = 76.dp, thickness = 7.dp, color = tint) {
                        Text(Fmt.percent((f * 100).roundToInt().coerceIn(0, 100)), style = Theme.t.heading, color = c.text)
                    }
                } else {
                    Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) { IconOrb(Lucide.Clock, c.info, size = 52.dp) }
                }
                Spacer(Modifier.height(8.dp))
                Text(g.value, style = Theme.t.bodyStrong, color = c.text, textAlign = TextAlign.Center)
                g.sub?.let { Text(it, style = Theme.t.caption, color = c.textDim, textAlign = TextAlign.Center) }
            }
        }
    }
}

private class GaugeCell(val label: String, val icon: ImageVector, val fraction: Float?, val value: String, val sub: String?)

@Composable
private fun ServicesPanel(d: ServerStatus) {
    val c = Theme.c
    Panel(Lucide.Activity, "الخدمات") {
        val shown = Services.filter { d.services[it.first] != null }
        if (shown.isEmpty()) {
            Text("—", style = Theme.t.body, color = c.textDim)
        } else {
            shown.forEachIndexed { i, (key, label, icon) ->
                val on = d.services[key] == true
                val tint = if (on) c.success else c.danger
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(label, style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    DotLabel(if (on) "تعمل" else "متوقفة", tint, pulse = !on)
                }
                if (i < shown.lastIndex) Hairline()
            }
        }
    }
}

@Composable
private fun BackupPanel(d: ServerStatus) {
    val c = Theme.c
    val b = d.backup
    Panel(Lucide.Archive, "النسخ الاحتياطي", trailing = { Tag(Fmt.int(b.count), c.primary) }) {
        InfoRow("آخر نسخة", if (b.last > 0) "${Fmt.dateTime(stamp(b.last))} · ${Fmt.ago(stamp(b.last))}" else "—")
        InfoRow("الحجم الكلي", Fmt.bytes(b.size))
        InfoRow("التكرار", "كل ليلة 03:17")
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("النسخ الخارجي", style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
            val off = d.offsite
            when {
                !off.enabled -> Tag("غير مفعّل", c.textFaint)
                off.status == "ok" -> Tag("أُرسلت ${off.last?.let { Fmt.dateTime(it) }.orEmpty()}", c.success, icon = Lucide.CircleCheck)
                !off.status.isNullOrBlank() -> Tag("فشل الإرسال", c.danger, icon = Lucide.CircleX)
                else -> Tag("مفعّل", c.info)
            }
        }
        if (b.list.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            b.list.forEach { item ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.Archive, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(Fmt.dateTime(stamp(item.time)), style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
                    Text("${Fmt.int(item.dbs)} قاعدة", style = Theme.t.caption, color = c.textDim)
                    Spacer(Modifier.width(10.dp))
                    Text(Fmt.bytes(item.size), style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textDim, textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable
private fun SystemPanel(d: ServerStatus) {
    val c = Theme.c
    Panel(Lucide.ServerCog, "النظام") {
        InfoRow("الإصدار", d.version.ifBlank { "—" }, mono = true)
        InfoRow("نظام التشغيل", d.host.os.ifBlank { "—" })
        InfoRow("PHP", d.software.php.ifBlank { "—" }, mono = true)
        InfoRow("قاعدة البيانات", dbVersion(d.software.db), mono = true)
        if (d.database > 0) InfoRow("حجم البيانات", Fmt.bytes(d.database))
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("شهادة SSL", style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
            val ssl = d.ssl
            if (ssl == null || ssl.expires <= 0) {
                Tag("لا توجد", c.textFaint)
            } else {
                val days = ((ssl.expires - d.now) / 86400).toInt()
                Tag("${Fmt.int(days)} يوم", when {
                    days < 7 -> c.danger
                    days < 15 -> c.warning
                    else -> c.success
                })
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("تحديثات النظام", style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
            val up = d.updates
            if (up.pending > 0) {
                Text(Fmt.int(up.pending) + if (up.security > 0) " · ${Fmt.int(up.security)} أمنية" else "", style = Theme.t.bodyStrong, color = if (up.security > 0) c.warning else c.text)
            } else {
                Tag("محدّث", c.success)
            }
        }
        InfoRow("آخر مهمة مجدولة", if (d.cron.last > 0) Fmt.ago(stamp(d.cron.last)) else "—")
        if (d.tunnel.available) InfoRow("أنفاق أجهزة MikroTik", "${Fmt.int(d.tunnel.connected)} / ${Fmt.int(d.tunnel.total)} متصل")
    }
}

@Composable
private fun AlertsPanel(d: ServerStatus) {
    val c = Theme.c
    Panel(Lucide.Bell, "التنبيهات") {
        if (d.alerts.isEmpty()) {
            Text("لا توجد تنبيهات.", style = Theme.t.body, color = c.textDim)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                d.alerts.take(12).forEach { a ->
                    val (icon, tint) = when (a.level) {
                        "danger" -> Lucide.CircleX to c.danger
                        "warning" -> Lucide.TriangleAlert to c.warning
                        else -> Lucide.Info to c.info
                    }
                    Row {
                        IconOrb(icon, tint, size = 32.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.text, style = Theme.t.body, color = c.text)
                            Text(Fmt.dateTime(stamp(a.time)), style = Theme.t.caption, color = c.textFaint)
                        }
                    }
                }
            }
        }
    }
}

/** إشعارات الخادم عبر تيليجرام والنسخ الخارجي المشفّر */
@Composable
private fun NotifyPanel(d: ServerStatus, run: Runner, onSaved: () -> Unit) {
    val app = LocalApp.current
    val c = Theme.c
    val cfg = d.config
    var ready by rememberSaveable { mutableStateOf(false) }
    var token by rememberSaveable { mutableStateOf("") }
    var chat by rememberSaveable { mutableStateOf("") }
    var alerts by rememberSaveable { mutableStateOf(true) }
    var offsite by rememberSaveable { mutableStateOf(false) }
    var pass by rememberSaveable { mutableStateOf("") }
    var chats by remember { mutableStateOf<List<TgChat>>(emptyList()) }
    var clear by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (ready) return@LaunchedEffect
        ready = true
        chat = cfg.chat.orEmpty()
        alerts = cfg.alerts
        offsite = cfg.offsite
    }

    Panel(Lucide.Bot, "تيليجرام", trailing = { if (cfg.tokenSet) Tag("الرمز محفوظ", c.success, icon = Lucide.KeyRound) }) {
        Field(token, { token = it.trim() }, "رمز البوت", icon = Lucide.KeyRound, password = true, ltr = true, error = run.err("tg_token"))
        if (cfg.tokenSet) {
            Spacer(Modifier.height(8.dp))
            ActionChip("حذف الرمز المحفوظ", Lucide.Trash2, { clear = true }, tint = c.danger, enabled = run.busy == null)
        }
        Spacer(Modifier.height(12.dp))
        Field(chat, { chat = it.trim() }, "معرّف المحادثة", icon = Lucide.MessageCircle, ltr = true, error = run.err("tg_chat"))
        Spacer(Modifier.height(8.dp))
        ActionChip("اكتشاف", Lucide.Search, {
            run.fetch(key = "detect", block = { app.repo.serverDetect(token) }) { r -> chats = r.chats; if (r.chats.size == 1) chat = r.chats.first().id }
        }, enabled = run.busy == null)
        AnimatedVisibility(chats.isNotEmpty()) {
            Column(Modifier.padding(top = 10.dp)) {
                Chips {
                    chats.forEach { ch ->
                        ActionChip(ch.name.ifBlank { ch.id }, if (ch.type == "private") Lucide.User else Lucide.Users, { chat = ch.id }, tint = if (ch.id == chat) c.success else c.primary)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ToggleRow("تنبيهات الخادم", alerts, { alerts = it })
        Spacer(Modifier.height(10.dp))
        ToggleRow("نسخة احتياطية مشفّرة كل ليلة", offsite, { offsite = it })
        AnimatedVisibility(offsite || cfg.passSet) {
            Column(Modifier.padding(top = 12.dp)) {
                Field(pass, { pass = it }, if (cfg.passSet) "كلمة مرور النسخ (محفوظة)" else "كلمة مرور النسخ", icon = Lucide.KeyRound, password = true, ltr = true, error = run.err("offsite_pass"))
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("حفظ", {
                val body = buildMap<String, Any?> {
                    put("tg_chat", chat)
                    put("alerts", alerts)
                    put("offsite", offsite)
                    if (token.isNotBlank()) put("tg_token", token)
                    if (pass.isNotEmpty()) put("offsite_pass", pass)
                }
                run.run(key = "save", onDone = { token = ""; pass = ""; onSaved() }) { app.repo.serverSettings(body) }
            }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"))
            Button("رسالة تجريبية", {
                run.run(key = "test") { app.repo.serverTest(token, chat) }
            }, Modifier.weight(1f), icon = Lucide.Send, tone = Tone.Neutral, loading = run.isBusy("test"))
        }
    }

    if (clear) Confirm("حذف رمز البوت المحفوظ؟", "تتوقف تنبيهات الخادم والنسخ الخارجي حتى تحفظ رمزاً جديداً.", "حذف", danger = true, onDismiss = { clear = false }) {
        clear = false
        run.run(key = "save", onDone = { onSaved() }) { app.repo.serverSettings(mapOf("tg_clear" to true, "tg_chat" to chat, "alerts" to false, "offsite" to false)) }
    }
}

// أدوات -------------------------------------------------------------------

private val stampFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)

/** وقت يونكس من الخادم إلى صيغة التاريخ المعتادة في التطبيق */
private fun stamp(t: Long): String? = if (t <= 0) null else LocalDateTime.ofInstant(Instant.ofEpochSecond(t), ZoneId.systemDefault()).format(stampFmt)

private fun agoShort(sec: Long): String = when {
    sec < 60 -> "منذ ${sec.coerceAtLeast(0)} ث"
    sec < 3600 -> "منذ ${sec / 60} د"
    sec < 86400 -> "منذ ${sec / 3600} س"
    else -> "منذ ${sec / 86400} ي"
}

/** حجم بالميغابايت كما يرسله المحرك */
private fun size(mb: Double): String = if (mb >= 1024) Fmt.measure(Fmt.one(mb / 1024), "GB") else Fmt.measure(mb.roundToInt().toString(), "MB")

private fun pair(used: Double, total: Double): String =
    if (total >= 1024) Fmt.measure("${Fmt.one(used / 1024)} / ${Fmt.one(total / 1024)}", "GB") else Fmt.measure("${used.roundToInt()} / ${total.roundToInt()}", "MB")

/** «10.11.6-MariaDB-0+deb12u1» تصير «MariaDB 10.11.6» */
private fun dbVersion(raw: String): String =
    Regex("^(\\d+\\.\\d+\\.\\d+)-MariaDB.*$").find(raw)?.let { "MariaDB ${it.groupValues[1]}" } ?: raw.ifBlank { "—" }
