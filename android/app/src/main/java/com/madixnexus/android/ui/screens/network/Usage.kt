package com.madixnexus.android.ui.screens.network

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
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.str
import com.madixnexus.android.data.Duration
import com.madixnexus.android.data.SpeedCap
import com.madixnexus.android.data.Usage
import com.madixnexus.android.data.UsageRow
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.ListRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.theme.Theme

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

    fun open(kind: String, refId: Long?) {
        refId ?: return
        nav.navigate(if (kind == "card") CardR(refId) else SubscriberR(refId))
    }

    Screen("الاستهلاك", refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        item(key = "days") {
            val days = listOf(1, 7, 30)
            Segmented(listOf("اليوم", "7 أيام", "30 يوماً"), days.indexOf((p["days"] as? Int) ?: 1).coerceAtLeast(0), { loader.set("days", days[it]) })
        }
        loaded(load, { loader.refresh() }) { u ->
            if (u.heavy > 0) item(key = "heavy") {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.warning.copy(alpha = 0.12f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Flame, null, tint = c.warning, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("${u.heavy} مستخدم باستهلاك مرتفع", style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
                    if (u.threshold > 0) Text("> ${Fmt.bytes(u.threshold)}", style = Theme.t.caption, color = c.textDim)
                }
            }
            item(key = "tabs") { Segmented(listOf("الآن (${u.live.size})", "الأعلى", "المقيّدون (${u.caps.size})"), tab, { tab = it }) }
            when (tab) {
                0 -> {
                    if (u.live.isEmpty()) item(key = "live-empty") { EmptyState(Lucide.Gauge, "لا يوجد استهلاك حالياً") }
                    u.live.forEachIndexed { i, r -> item(key = "l$i${r.username}") { UsageCard(r, u, live = true, onOpen = { open(r.kind, r.refId) }, onCap = capAction(u, r) { cap = it }) } }
                }
                1 -> {
                    if (u.top.isEmpty()) item(key = "top-empty") { EmptyState(Lucide.ChartColumn, "لا توجد بيانات") }
                    val max = u.top.maxOfOrNull { it.down + it.up }?.coerceAtLeast(1) ?: 1
                    u.top.forEachIndexed { i, r -> item(key = "t$i${r.username}") { UsageCard(r, u, live = false, rank = i + 1, max = max, onOpen = { open(r.kind, r.refId) }, onCap = capAction(u, r) { cap = it }) } }
                }
                else -> {
                    if (u.caps.isEmpty()) item(key = "caps-empty") { EmptyState(Lucide.Gauge, "لا يوجد مقيّدون") }
                    u.caps.forEach { cp ->
                        item(key = "c${cp.id}") {
                            ListRow(
                                cp.name ?: cp.username, subtitle = cp.username.takeIf { cp.name != null },
                                icon = Lucide.Gauge, tint = c.warning,
                                meta = {
                                    Tag("${cp.rateDown} / ${cp.rateUp}", c.warning)
                                    Tag(cp.endsAt?.let { Fmt.until(it) } ?: "دائم", c.textDim, icon = Lucide.Timer)
                                    if (cp.auto) Tag("تلقائي", c.info)
                                },
                                trailing = if (u.can.limit) ({
                                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.success.copy(alpha = 0.12f)).pressable { uncap = cp }, contentAlignment = Alignment.Center) {
                                        Icon(Lucide.LockOpen, "رفع التقييد", tint = c.success, modifier = Modifier.size(18.dp))
                                    }
                                }) else null,
                                onClick = { open(cp.kind, cp.refId) },
                            )
                        }
                    }
                }
            }
        }
    }

    cap?.let { t -> CapSheet(t, load.data, onDismiss = { cap = null }) { body -> run.run(onDone = { cap = null; loader.refresh() }) { app.repo.cap(body) } } }
    uncap?.let { cp ->
        Confirm("رفع تقييد السرعة عن ${cp.name ?: cp.username}؟", confirm = "رفع", icon = Lucide.LockOpen, onDismiss = { uncap = null }) {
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
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(if (rank <= 3) c.primary.copy(alpha = 0.16f) else c.surfaceHigh), contentAlignment = Alignment.Center) {
                    Text("$rank", style = Theme.t.label, color = if (rank <= 3) c.primary else c.textDim)
                }
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(r.name ?: r.username, style = Theme.t.bodyStrong, color = c.text, maxLines = 1)
                Text(listOfNotNull(r.username.takeIf { r.name != null }, r.router, r.ip).joinToString(" · "), style = Theme.t.caption, color = c.textDim, maxLines = 1)
            }
            if (onCap != null) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.warning.copy(alpha = 0.12f)).pressable(onClick = onCap), contentAlignment = Alignment.Center) {
                    Icon(Lucide.Gauge, "تحديد السرعة", tint = c.warning, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (!live) {
            com.madixnexus.android.ui.components.Meter(((r.down + r.up).toFloat() / max).coerceIn(0f, 1f), color = if (r.heavy) c.warning else c.accent, height = 5.dp)
            Spacer(Modifier.height(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (live && r.rxBps != null) Tag(Fmt.bps(r.rxBps), c.accent, icon = Lucide.ArrowDown)
            if (live && r.txBps != null) Tag(Fmt.bps(r.txBps), c.violet, icon = Lucide.ArrowUp)
            Tag(Fmt.bytes(r.down + r.up), c.textDim, icon = Lucide.Database)
            if (r.heavy) Tag("مرتفع", c.warning, icon = Lucide.Flame)
            if (r.cap != null) Tag("مقيّد ${r.cap.str("rate_down") ?: ""}", c.warning, icon = Lucide.Gauge)
        }
    }
}

@Composable
private fun CapSheet(t: CapTarget, u: Usage?, onDismiss: () -> Unit, onSubmit: (Map<String, Any?>) -> Unit) {
    val def = u?.defaultCap
    fun split(v: String?): Pair<String, String> {
        val s = v?.trim().orEmpty()
        val unit = if (s.endsWith("k", true)) "k" else "M"
        return s.trimEnd('M', 'm', 'K', 'k') to unit
    }
    val (d0, du0) = split(def?.down)
    val (u0, uu0) = split(def?.up)
    var down by remember { mutableStateOf(d0.ifBlank { "2" }) }
    var downUnit by remember { mutableStateOf(du0) }
    var up by remember { mutableStateOf(u0.ifBlank { "1" }) }
    var upUnit by remember { mutableStateOf(uu0) }
    val durations = u?.durations?.ifEmpty { null } ?: listOf(Duration(60, "ساعة"))
    var minutes by remember { mutableIntStateOf(def?.minutes?.takeIf { m -> durations.any { it.minutes == m } } ?: durations.first().minutes) }
    var reason by remember { mutableStateOf("") }
    Sheet("تحديد السرعة · ${t.name}", onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            Field(down, { down = it.filter { ch -> ch.isDigit() || ch == '.' } }, "التنزيل", Modifier.weight(1f), icon = Lucide.ArrowDown, keyboard = KeyboardType.Decimal, ltr = true)
            ChoiceRow(null, listOf("M", "k"), downUnit, { if (it == "M") "Mbps" else "Kbps" }, { downUnit = it }, Modifier.width(150.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            Field(up, { up = it.filter { ch -> ch.isDigit() || ch == '.' } }, "الرفع", Modifier.weight(1f), icon = Lucide.ArrowUp, keyboard = KeyboardType.Decimal, ltr = true)
            ChoiceRow(null, listOf("M", "k"), upUnit, { if (it == "M") "Mbps" else "Kbps" }, { upUnit = it }, Modifier.width(150.dp))
        }
        Spacer(Modifier.height(14.dp))
        ChoiceRow("المدة", durations.map { it.minutes }, minutes, { m -> durations.firstOrNull { it.minutes == m }?.label ?: "$m" }, { minutes = it })
        Spacer(Modifier.height(14.dp))
        Field(reason, { reason = it }, "السبب", icon = Lucide.FileText)
        Spacer(Modifier.height(18.dp))
        Button("تطبيق", {
            onSubmit(mapOf("kind" to t.kind, "ref_id" to t.refId, "minutes" to minutes, "down" to down, "down_unit" to downUnit, "up" to up, "up_unit" to upUnit, "reason" to reason))
        }, Modifier.fillMaxWidth(), icon = Lucide.Gauge, enabled = down.isNotBlank() && up.isNotBlank())
    }
}
