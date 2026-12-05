package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.NetDevicesPage
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.ListRow
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Theme

/** أجهزة العملاء على الشبكة: آخر ظهور، الحظر وفكّه */
@Composable
fun NetDevicesScreen() {
    val app = LocalApp.current
    val run = rememberRunner()
    val c = Theme.c
    val pager = rememberPager("net-devices", mapOf("show" to "")) { page, f ->
        val r = app.repo.netDevices(page, f.s("q"), f.s("show") == "blocked")
        PageResult(r.items, r.hasMore, r.total, r)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val extra = st.extra as? NetDevicesPage
    val canBlock = extra?.can?.block == true
    val blockedMode = f.s("show") == "blocked"
    var block by remember { mutableStateOf<String?>(null) }
    var unblock by remember { mutableStateOf<String?>(null) }

    Screen("الأجهزة", subtitle = if (st.total > 0) "${Fmt.int(st.total)} جهاز" else null, refreshing = st.refreshing, onRefresh = { pager.refresh() }) {
        item(key = "filters") {
            Column {
                SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) })
                Spacer(Modifier.height(10.dp))
                FilterChips(listOf("" to "الكل", "blocked" to "المحظورة"), f.s("show"), { pager.filter("show", it) }, counts = extra?.let { mapOf("blocked" to it.blocked.size) } ?: emptyMap())
            }
        }
        if (blockedMode && extra != null && extra.blocked.isNotEmpty()) {
            extra.blocked.forEach { b ->
                item(key = "b${b.mac}") {
                    ListRow(
                        b.hostname ?: b.mac, subtitle = listOfNotNull(b.mac.takeIf { b.hostname != null }, b.reason).joinToString(" · ").ifBlank { null },
                        icon = Lucide.ShieldBan, tint = c.danger,
                        meta = { Tag(Fmt.ago(b.createdAt), c.textDim, icon = Lucide.Clock); b.by?.let { Tag(it, c.textDim, icon = Lucide.User) } },
                        trailing = if (canBlock) ({ RoundAction(Lucide.LockOpen, c.success) { unblock = b.mac } }) else null,
                    )
                }
            }
        } else {
            paged(st, pager::more, pager::retry, Lucide.MonitorSmartphone, "لا توجد أجهزة", key = { it.mac }) { d ->
                ListRow(
                    d.hostname?.takeIf { it.isNotBlank() } ?: d.mac,
                    subtitle = listOfNotNull(d.mac.takeIf { !d.hostname.isNullOrBlank() }, d.ip, d.router).joinToString(" · "),
                    leading = {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background((if (d.blocked) c.danger else c.info).copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                            Icon(if (d.blocked) Lucide.ShieldBan else Lucide.Smartphone, null, tint = if (d.blocked) c.danger else c.info, modifier = Modifier.size(20.dp))
                        }
                    },
                    meta = {
                        if (d.online) { StatusDot(c.success, size = 6.dp); Tag("متصل", c.success) } else Tag(Fmt.ago(d.lastSeen), c.textDim, icon = Lucide.Clock)
                        d.lastCard?.let { Tag(it, c.primary, icon = Lucide.Ticket) }
                        if (d.blocked) Tag("محظور", c.danger)
                    },
                    trailing = if (canBlock) ({
                        if (d.blocked) RoundAction(Lucide.LockOpen, c.success) { unblock = d.mac } else RoundAction(Lucide.Ban, c.danger) { block = d.mac }
                    }) else null,
                )
            }
        }
        if (blockedMode && extra != null && extra.blocked.isEmpty() && st.items.isEmpty() && !st.loading) item(key = "none") { EmptyState(Lucide.ShieldCheck, "لا توجد أجهزة محظورة") }
    }

    block?.let { mac ->
        var reason by remember(mac) { mutableStateOf("") }
        Sheet("حظر $mac", onDismiss = { block = null }) {
            Field(reason, { reason = it }, "السبب", icon = Lucide.FileText)
            Spacer(Modifier.height(16.dp))
            Button("حظر", {
                run.run(onDone = { block = null; pager.refresh() }) { app.repo.block(mac, reason) }
            }, Modifier.fillMaxWidth(), icon = Lucide.Ban, tone = Tone.Danger, loading = run.busy != null)
        }
    }
    unblock?.let { mac ->
        Confirm("فك حظر $mac؟", confirm = "فك الحظر", icon = Lucide.LockOpen, onDismiss = { unblock = null }) {
            unblock = null
            run.run(onDone = { pager.refresh() }) { app.repo.unblock(mac) }
        }
    }
}

@Composable
private fun RoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.12f)).pressable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
    }
}
