package com.madixnexus.desktop.ui.screens.network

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.str
import com.madixnexus.desktop.data.Duration
import com.madixnexus.desktop.data.SpeedCap
import com.madixnexus.desktop.data.Usage
import com.madixnexus.desktop.data.UsageRow
import com.madixnexus.desktop.data.UsageSettings
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.ListRow
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Meter
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.RateUnits
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Stepper
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.UnitField
import com.madixnexus.desktop.ui.components.cells
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.components.splitRate
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.CardR
import com.madixnexus.desktop.ui.nav.SubscriberR
import com.madixnexus.desktop.ui.rememberParamLoader
import com.madixnexus.desktop.ui.screens.settings.decimal
import com.madixnexus.desktop.ui.theme.Theme

private data class CapTarget(val kind: String, val refId: Long, val name: String)

@Composable
fun UsageScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    val loader = rememberParamLoader("usage", mapOf("days" to 1)) { p -> app.repo.usage((p["days"] as? Int) ?: 1) }
    val load by loader.state.collectAsState()
    val p by loader.params.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var cap by remember { mutableStateOf<CapTarget?>(null) }
    var uncap by remember { mutableStateOf<SpeedCap?>(null) }
    var settings by rememberSaveable { mutableStateOf(false) }

    fun open(kind: String, refId: Long?) {
        refId ?: return
        nav.navigate(if (kind == "card") CardR(refId) else SubscriberR(refId))
    }

    Screen(
        "الاستهلاك", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.settings != null) RoundIcon(Lucide.SlidersHorizontal, { settings = true }, label = "الكشف والتنبيه") },
    ) {
        item(key = "days") {
            val days = listOf(1, 7, 30)
            Segmented(listOf("اليوم", "7 أيام", "30 يوماً"), days.indexOf((p["days"] as? Int) ?: 1).coerceAtLeast(0), { loader.set("days", days[it]) })
        }
        loaded(load, { loader.refresh() }) { u ->
            if (u.heavy > 0) item(key = "heavy") {
                Row(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(18.dp), tint = c.warning, shade = false).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Flame, null, tint = c.warning, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("${u.heavy} مستخدم باستهلاك مرتفع", style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
                    if (u.threshold > 0) Text("الحد ${Fmt.bps(u.threshold)}", style = Theme.t.caption, color = c.textDim)
                }
            }
            item(key = "tabs") { Segmented(listOf("الآن (${u.live.size})", "الأعلى", "المقيّدون (${u.caps.size})"), tab, { tab = it }) }
            when (tab) {
                0 -> {
                    if (u.live.isEmpty()) item(key = "live-empty") { EmptyState(Lucide.Gauge, "لا يوجد استهلاك حالياً") }
                    cells(u.live.withIndex().toList(), key = { (i, r) -> "l$i${r.username}" }) { (i, r) -> UsageCard(r, u, live = true, onOpen = { open(r.kind, r.refId) }, onCap = capAction(u, r) { cap = it }) }
                }
                1 -> {
                    if (u.top.isEmpty()) item(key = "top-empty") { EmptyState(Lucide.ChartColumn, "لا توجد بيانات") }
                    val max = u.top.maxOfOrNull { it.down + it.up }?.coerceAtLeast(1) ?: 1
                    cells(u.top.withIndex().toList(), key = { (i, r) -> "t$i${r.username}" }) { (i, r) -> UsageCard(r, u, live = false, rank = i + 1, max = max, onOpen = { open(r.kind, r.refId) }, onCap = capAction(u, r) { cap = it }) }
                }
                else -> {
                    if (u.caps.isEmpty()) item(key = "caps-empty") { EmptyState(Lucide.Gauge, "لا يوجد مقيّدون") }
                    u.caps.forEach { cp ->
                        item(key = "c${cp.id}") {
                            ListRow(
                                Fmt.iso(cp.name ?: cp.username), subtitle = Fmt.ltr(cp.username).takeIf { cp.name != null },
                                icon = Lucide.Gauge, tint = c.warning,
                                meta = {
                                    Tag("${cp.rateDown} / ${cp.rateUp}", c.warning)
                                    Tag(cp.endsAt?.let { Fmt.until(it) } ?: "دائم", c.textDim, icon = Lucide.Timer)
                                    if (cp.auto) Tag("تلقائي", c.info)
                                },
                                trailing = if (u.can.limit) ({
                                    MiniAction(Lucide.LockOpen, "رفع التقييد", c.success) { uncap = cp }
                                }) else null,
                                onClick = { open(cp.kind, cp.refId) },
                            )
                        }
                    }
                }
            }
        }
    }

    load.data?.takeIf { settings }?.let { u ->
        u.settings?.let { st ->
            UsageSettingsSheet(st, u.durations, run.isBusy("settings"), run::err, { settings = false }) { body ->
                run.run(key = "settings", onDone = { settings = false; loader.refresh() }) { app.repo.usageSettings(body) }
            }
        }
    }
    cap?.let { t -> CapSheet(t, load.data, onDismiss = { cap = null }) { body -> run.run(onDone = { cap = null; loader.refresh() }) { app.repo.cap(body) } } }
    uncap?.let { cp ->
        Confirm("رفع تقييد السرعة عن ${Fmt.iso(cp.name ?: cp.username)}؟", confirm = "رفع", icon = Lucide.LockOpen, onDismiss = { uncap = null }) {
            uncap = null
            run.run(onDone = { loader.refresh() }) { app.repo.uncap(cp.kind, cp.refId) }
        }
    }
}

private fun capAction(u: Usage, r: UsageRow, set: (CapTarget) -> Unit): (() -> Unit)? {
    if (!u.can.limit || r.refId == null || r.cap != null) return null
    return { set(CapTarget(r.kind, r.refId, r.name ?: r.username)) }
}

@Composable
private fun UsageCard(r: UsageRow, u: Usage, live: Boolean, onOpen: () -> Unit, onCap: (() -> Unit)?, rank: Int? = null, max: Long = 1) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), onClick = onOpen, tint = if (r.heavy) c.warning else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (rank != null) {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(if (rank <= 3) c.wash(c.primary, chip = true) else c.surfaceHigh), contentAlignment = Alignment.Center) {
                    Text("$rank", style = Theme.t.label, color = if (rank <= 3) c.primary else c.textDim)
                }
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(Fmt.iso(r.name ?: r.username), style = Theme.t.bodyStrong, color = c.text, maxLines = 1)
                Text(listOfNotNull(r.username.takeIf { r.name != null }, r.router, r.ip).dots(), style = Theme.t.caption, color = c.textDim, maxLines = 1)
            }
            if (onCap != null) MiniAction(Lucide.Gauge, "تحديد السرعة", c.warning, onClick = onCap)
        }
        Spacer(Modifier.height(10.dp))
        if (!live) {
            Meter(((r.down + r.up).toFloat() / max).coerceIn(0f, 1f), color = if (r.heavy) c.warning else c.accent, height = 5.dp)
            Spacer(Modifier.height(8.dp))
        } else if (r.share != null) {
            val load = if (r.share >= 50) c.danger else if (r.share >= 25) c.warning else c.success
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("من حمل الجهاز", style = Theme.t.caption, color = c.textDim)
                Spacer(Modifier.width(10.dp))
                Meter(r.share / 100f, Modifier.weight(1f), color = load, height = 5.dp)
                Spacer(Modifier.width(10.dp))
                Text(Fmt.percent(r.share), style = Theme.t.label, color = load)
            }
            Spacer(Modifier.height(10.dp))
        }
        Chips {
            if (live && r.rxBps != null) Tag(Fmt.bps(r.rxBps), c.accent, icon = Lucide.ArrowDown)
            if (live && r.txBps != null) Tag(Fmt.bps(r.txBps), c.violet, icon = Lucide.ArrowUp)
            Tag(Fmt.bytes(r.down + r.up), c.textDim, icon = Lucide.Database)
            if (r.heavy) Tag(listOfNotNull("مرتفع", r.heavySince?.let { Fmt.ago(it) }).dots(), c.warning, icon = Lucide.Flame)
            if (r.cap != null) Tag("مقيّد ${r.cap.str("rate_down") ?: ""}", c.warning, icon = Lucide.Gauge)
        }
    }
}

/** وحدات سرعة التحديد كما يقبلها الخادم */
private val CapUnits = RateUnits.filter { it.first != "G" }.reversed()

@Composable
private fun CapSheet(t: CapTarget, u: Usage?, onDismiss: () -> Unit, onSubmit: (Map<String, Any?>) -> Unit) {
    val def = u?.defaultCap
    val (d0, du0) = splitRate(def?.down)
    val (u0, uu0) = splitRate(def?.up)
    var down by remember { mutableStateOf(d0.ifBlank { "2" }) }
    var downUnit by remember { mutableStateOf(du0) }
    var up by remember { mutableStateOf(u0.ifBlank { "1" }) }
    var upUnit by remember { mutableStateOf(uu0) }
    val durations = u?.durations?.ifEmpty { null } ?: listOf(Duration(60, "ساعة"))
    var minutes by remember { mutableIntStateOf(def?.minutes?.takeIf { m -> durations.any { it.minutes == m } } ?: durations.first().minutes) }
    var reason by remember { mutableStateOf("") }
    Sheet(dots("تحديد السرعة", t.name), onDismiss) {
        UnitField(down, { down = it }, "التنزيل", CapUnits, downUnit, { downUnit = it }, icon = Lucide.ArrowDown)
        Spacer(Modifier.height(12.dp))
        UnitField(up, { up = it }, "الرفع", CapUnits, upUnit, { upUnit = it }, icon = Lucide.ArrowUp)
        Spacer(Modifier.height(14.dp))
        ChoiceRow("المدة", durations.map { it.minutes }, minutes, { m -> durations.firstOrNull { it.minutes == m }?.label ?: "$m" }, { minutes = it })
        Spacer(Modifier.height(14.dp))
        Field(reason, { reason = it.take(160) }, "السبب", icon = Lucide.FileText)
        Spacer(Modifier.height(18.dp))
        Button("تطبيق", {
            onSubmit(mapOf("kind" to t.kind, "ref_id" to t.refId, "minutes" to minutes, "down" to down, "down_unit" to downUnit, "up" to up, "up_unit" to upUnit, "reason" to reason))
        }, Modifier.fillMaxWidth(), icon = Lucide.Gauge, enabled = down.isNotBlank() && up.isNotBlank())
    }
}

/** كشف السحب الزائد: حدّه ومدته، والسرعة التي يُنزَل إليها، والتحديد التلقائي (مغلق حتى يفعّله المدير) */
@Composable
private fun UsageSettingsSheet(st: UsageSettings, durations: List<Duration>, busy: Boolean, err: (String) -> String?, onDismiss: () -> Unit, onSave: (Map<String, Any?>) -> Unit) {
    val c = Theme.c
    var heavy by rememberSaveable { mutableStateOf(st.heavyEnabled) }
    var mbps by rememberSaveable { mutableStateOf(st.heavyMbps) }
    var after by rememberSaveable { mutableIntStateOf(st.heavyMinutes) }
    var down by rememberSaveable { mutableStateOf(st.capDown) }
    var downUnit by rememberSaveable { mutableStateOf(st.capDownUnit) }
    var up by rememberSaveable { mutableStateOf(st.capUp) }
    var upUnit by rememberSaveable { mutableStateOf(st.capUpUnit) }
    var minutes by rememberSaveable { mutableIntStateOf(st.capMinutes) }
    var auto by rememberSaveable { mutableStateOf(st.autoCap) }
    Sheet("الكشف والتنبيه", onDismiss) {
        ToggleRow("تنبيه عند السحب الزائد", heavy, { heavy = it }, icon = Lucide.BellRing)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(
                mbps, { mbps = decimal(it, 5) }, "إذا تجاوز التنزيل", Modifier.weight(1.15f), keyboard = KeyboardType.Decimal, ltr = true, error = err("heavy_mbps"),
                trailing = { Text("ميغابت", style = Theme.t.label, color = c.textDim) },
            )
            Stepper(after, { after = it }, "لمدة (دقيقة)", Modifier.weight(1f), min = 1, max = 60)
        }
        SectionTitle("السرعة المحددة", Modifier.padding(top = 8.dp))
        UnitField(down, { down = it }, "التنزيل", CapUnits, downUnit, { downUnit = it }, icon = Lucide.ArrowDown, error = err("cap_down"))
        Spacer(Modifier.height(12.dp))
        UnitField(up, { up = it }, "الرفع", CapUnits, upUnit, { upUnit = it }, icon = Lucide.ArrowUp, error = err("cap_up"))
        Spacer(Modifier.height(14.dp))
        ChoiceRow("المدة", durations.map { it.minutes }, minutes, { m -> durations.firstOrNull { it.minutes == m }?.label ?: "$m" }, { minutes = it })
        Spacer(Modifier.height(14.dp))
        ToggleRow("تحديد سرعة من يتجاوز الحد تلقائياً", auto, { auto = it }, icon = Lucide.Gauge)
        Spacer(Modifier.height(18.dp))
        Button("حفظ", {
            onSave(
                mapOf(
                    "heavy_enabled" to heavy, "heavy_mbps" to mbps, "heavy_minutes" to after, "cap_down" to down, "cap_down_unit" to downUnit,
                    "cap_up" to up, "cap_up_unit" to upUnit, "cap_minutes" to minutes, "auto_cap" to auto,
                ),
            )
        }, Modifier.fillMaxWidth(), icon = Lucide.Save, loading = busy, enabled = mbps.isNotBlank() && down.isNotBlank() && up.isNotBlank())
    }
}
