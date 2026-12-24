package com.madixnexus.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Picked
import com.madixnexus.android.core.dots
import com.madixnexus.android.core.net.Upload
import com.madixnexus.android.data.CronInfo
import com.madixnexus.android.data.SettingsSection
import com.madixnexus.android.data.SystemSettings
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.ImagePick
import com.madixnexus.android.ui.components.InfoRow
import com.madixnexus.android.ui.components.ListRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.BackupsR
import com.madixnexus.android.ui.nav.SystemSettingsR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.screens.network.Banner
import com.madixnexus.android.ui.screens.network.CopyCode
import com.madixnexus.android.ui.screens.network.DotLabel
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter

// ---------------------------------------------------------------------
// إعدادات النظام: هوية الشبكة، أقسام الإعدادات، والمهام المجدولة
// ---------------------------------------------------------------------

@Composable
fun SystemSettingsScreen(section: String?) {
    if (section == null) SystemHub() else SystemSection(section)
}

@Composable
private fun SystemHub() {
    val app = LocalApp.current
    val c = Theme.c
    val nav = LocalNav.current
    val (state, loader) = rememberLoader("system-settings") { app.repo.systemSettings() }
    val load by state
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen("إعدادات النظام", refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 120.dp) { d ->
            val values = d.sections.flatMap { it.fields }.associate { it.name to it.value }
            item(key = "identity") { Identity(d, values) { nav.navigate(SystemSettingsR("general")) } }
            item(key = "sections") {
                Grid(d.sections) { s, m -> SectionTile(s, sectionTint(c, s.key), summary(s), m) { nav.navigate(SystemSettingsR(s.key)) } }
            }
            if (d.can.backup) item(key = "backups") {
                ListRow(
                    "النسخ الاحتياطية", subtitle = if (values["backup__auto"] == "1") "نسخة يومية تلقائية" else "النسخ التلقائية مطفأة",
                    icon = Lucide.Archive, tint = c.success, onClick = { nav.navigate(BackupsR) },
                    trailing = { Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(18.dp)) },
                )
            }
            d.cron?.let { cron -> item(key = "cron") { CronPanel(cron) } }
        }
    }
}

/** هوية الشبكة: الشعار والاسم والمنطقة الزمنية والعملة */
@Composable
private fun Identity(d: SystemSettings, values: Map<String, String>, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(20.dp)
    Glass(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp).clip(shape).background(c.surfaceHigh).border(1.dp, c.stroke, shape), contentAlignment = Alignment.Center) {
                if (d.logo != null) AsyncImage(d.logo, null, Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
                else Icon(Lucide.Network, null, tint = c.primary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(values["general__network_name"].orEmpty().ifBlank { "—" }, style = Theme.t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Chips {
                    values["general__timezone"]?.takeIf { it.isNotBlank() }?.let { Tag(it, c.info, icon = Lucide.Globe) }
                    values["general__currency"]?.takeIf { it.isNotBlank() }?.let { cur ->
                        Tag(listOf(cur, values["general__currency_name"].orEmpty()).filter { it.isNotBlank() }.joinToString(" "), c.success, icon = Lucide.Wallet)
                    }
                }
            }
            Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SectionTile(s: SettingsSection, tint: Color, summary: String, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Glass(modifier.height(128.dp), onClick = onClick, tint = tint) {
        IconOrb(sectionIcon(s.icon), tint)
        Spacer(Modifier.weight(1f))
        Text(s.title, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(summary, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private fun sectionTint(c: Palette, key: String): Color = when (key) {
    "general" -> c.primary
    "security" -> c.danger
    "sync" -> c.info
    "notify" -> c.warning
    "retention" -> c.violet
    "backup" -> c.success
    else -> c.accent
}

/** ملخص القسم من قيمه الحالية */
private fun summary(s: SettingsSection): String {
    val v = s.fields.associate { it.name to it.value }
    val toggles = s.fields.filter { it.type == "bool" }
    val on = toggles.count { it.value == "1" }
    fun has(vararg keys: String) = keys.all { !v[it].isNullOrBlank() }
    return when {
        s.key == "general" && has("general__timezone") -> listOf(v["general__timezone"].orEmpty(), v["general__currency"].orEmpty()).filter { it.isNotBlank() }.dots()
        s.key == "security" && has("security__idle_minutes", "security__login_max_attempts") ->
            "الخمول ${v["security__idle_minutes"]} دقيقة · محاولات الدخول ${v["security__login_max_attempts"]}"
        s.key == "sync" && has("sync__interval") -> "مزامنة كل ${v["sync__interval"]} دقيقة"
        s.key == "retention" && has("retention__sessions_days") -> "سجل الجلسات ${v["retention__sessions_days"]} يوماً"
        s.key == "backup" && has("backup__auto") -> if (v["backup__auto"] == "1") "يومية · الاحتفاظ بـ ${v["backup__keep"].orEmpty()}" else "التلقائية مطفأة"
        toggles.isNotEmpty() -> "$on من ${toggles.size} مفعّلة"
        else -> "${s.fields.size} إعدادات"
    }
}

/** حالة المهام المجدولة وأمرا تشغيلها (حين لا يديرها الخادم) */
@Composable
private fun CronPanel(cron: CronInfo) {
    val c = Theme.c
    Panel(Lucide.Clock, "المهام المجدولة", trailing = { DotLabel(if (cron.healthy) "تعمل" else "متوقفة", if (cron.healthy) c.success else c.danger, pulse = cron.healthy) }) {
        if (!cron.healthy) {
            Banner(Lucide.TriangleAlert, "المهام المجدولة لا تعمل: المزامنة والتنبيهات والنسخ التلقائية متوقفة.", c.warning)
            Spacer(Modifier.height(12.dp))
        }
        InfoRow("آخر تشغيل", cron.lastRun?.let { Fmt.ago(it) } ?: "لم تعمل بعد")
        cron.duration?.let { InfoRow("مدة التشغيل", "$it ث") }
        cron.source?.let { InfoRow("المصدر", it) }
        Spacer(Modifier.height(12.dp))
        CopyCode("أمر cron", cron.command)
        Spacer(Modifier.height(10.dp))
        CopyCode("أو برابط", cron.commandAlt)
    }
}

// ---------------------------------------------------------------------
// قسم واحد: حقوله، والشعار في القسم العام
// ---------------------------------------------------------------------

@Composable
private fun SystemSection(key: String) {
    val app = LocalApp.current
    val context = LocalContext.current
    val run = rememberRunner()
    val vm: SettingsFormModel = viewModel(key = "system:$key")
    val (state, loader) = rememberLoader("system-settings:$key") { app.repo.systemSettings() }
    val load by state
    val section = load.data?.sections?.firstOrNull { it.key == key }
    var logo by remember { mutableStateOf<Upload?>(null) }
    var removeLogo by remember { mutableStateOf(false) }

    LaunchedEffect(section) {
        val s = section ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        s.fields.forEach { vm.values[it.name] = it.value }
    }

    fun save() {
        val s = section ?: return
        val body = settingsBody(s.fields, vm.values) + (if (key == "general" && removeLogo && logo == null) mapOf("remove_logo" to "1") else emptyMap())
        run.run(key = "save", onDone = {
            vm.ready = false
            logo = null
            removeLogo = false
            loader.refresh(silent = true)
        }) { app.repo.systemSave(key, body, listOfNotNull(logo)) }
    }

    Screen(
        section?.title ?: "إعدادات النظام",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (section != null) ({
            ActionBar { Button("حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save")) }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 160.dp) { d ->
            val s = d.sections.firstOrNull { it.key == key }
            if (s == null) {
                item(key = "missing") { EmptyState(Lucide.SlidersHorizontal, "القسم غير متاح") }
                return@loaded
            }
            if (key == "general") item(key = "logo") {
                Panel(Lucide.Image, "الشعار") {
                    ImagePick(
                        "شعار الشبكة", d.logo, logo, removeLogo,
                        onPick = { uri ->
                            run.fetch(key = "pick", block = { Picked.image(context, uri, "logo", edge = 512, max = 1_048_576, alpha = true) }) { logo = it; removeLogo = false }
                        },
                        onRemove = { if (logo != null) logo = null else removeLogo = true },
                        height = 116.dp, busy = run.isBusy("pick"), note = "PNG · JPG · WEBP", error = run.err("logo"),
                    )
                }
            }
            item(key = "fields") {
                Panel(sectionIcon(s.icon), s.title) { SettingFields(s.fields, vm.values, { k, v -> vm.values[k] = v }, run::err) }
            }
        }
    }
}
