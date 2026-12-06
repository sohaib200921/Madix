package com.madixnexus.android.ui.screens.hotspot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.LoginAttempt
import com.madixnexus.android.data.LoginLogExtra
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.Params
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.DayHeader
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.dayHeads
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.l
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// سجل الدخول: كل محاولة من صفحة Hot Spot أو من جهاز MikroTik
// ---------------------------------------------------------------------

private val SheetFilters = listOf("router", "reason", "from", "to")

private val Results = listOf("" to "الكل", "accept" to "مقبول", "reject" to "مرفوض", "info" to "معلومة")

private val Events = mapOf("check" to "تحقق", "login" to "دخول", "logout" to "خروج")

private val Sources = mapOf("portal" to "صفحة الدخول", "router" to "جهاز MikroTik")

@Composable
fun LoginLogScreen(result: String? = null, reason: String? = null, router: Long? = null, q: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val session by app.session.state.collectAsState()
    val initial = remember { listOfNotNull(result?.let { "result" to it }, reason?.let { "reason" to it }, router?.let { "router" to it }, q?.let { "q" to it }).toMap() }
    val pager = rememberPager("hotspot-log", initial) { page, f ->
        val r = app.repo.loginLog(page, f)
        PageResult(r.items, r.hasMore, r.total, LoginLogExtra(r.routers, r.reasons))
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val extra = st.extra as? LoginLogExtra
    var filters by rememberSaveable { mutableStateOf(false) }
    val heads = remember(st.items) { dayHeads(st.items, { it.id }) { it.at } }

    Screen(
        "سجل الدخول", subtitle = if (st.total > 0) "${Fmt.int(st.total)} محاولة" else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = { RoundIcon(Lucide.SlidersHorizontal, { filters = true }, badge = SheetFilters.count { f.s(it).isNotBlank() }) },
        spacing = 0.dp,
    ) {
        item(key = "search") {
            Column(Modifier.padding(bottom = 12.dp)) {
                SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }, label = "رقم الكرت، MAC، IP")
                Spacer(Modifier.height(10.dp))
                FilterChips(Results, f.s("result"), { pager.filter("result", it.ifBlank { null }) })
            }
        }
        paged(st, pager::more, pager::retry, Lucide.LogIn, "لا توجد سجلات", key = { it.id }) { row ->
            Column {
                if (row.id in heads) DayHeader(row.at, top = 10.dp)
                val target = when {
                    row.cardId != null && session.can("cards.view") -> CardR(row.cardId)
                    row.subscriberId != null && session.can("subscribers.view") -> SubscriberR(row.subscriberId)
                    else -> null
                }
                AttemptRow(row, Modifier.padding(bottom = 8.dp), target?.let { { nav.navigate(it) } })
            }
        }
    }

    if (filters) LogFiltersSheet(f, extra, { filters = false }) { k, v -> pager.filter(k, v) }
}

@Composable
private fun AttemptRow(a: LoginAttempt, modifier: Modifier, onClick: (() -> Unit)?) {
    val c = Theme.c
    val (icon, tint, label) = when (a.result) {
        "accept" -> Triple(Lucide.CircleCheck, c.success, "مقبول")
        "reject" -> Triple(Lucide.CircleX, c.danger, "مرفوض")
        else -> Triple(Lucide.Info, c.info, "معلومة")
    }
    Glass(modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            IconOrb(icon, tint, size = 38.dp, iconSize = 18.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        a.login.ifBlank { "—" }, style = Theme.t.bodyStrong.copy(textDirection = TextDirection.Ltr), color = c.text,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(Fmt.time(a.at), style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textFaint)
                }
                val owner = a.subscriberName ?: a.cardUsername?.takeIf { it != a.login }
                owner?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                a.reasonLabel?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(it.trimEnd('.'), style = Theme.t.label, color = if (a.result == "reject") c.danger else c.textDim)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tag(label, tint)
                    Tag(Events[a.event] ?: a.event, c.textDim)
                    a.router?.let { Tag(it, c.primary, icon = Lucide.Router) }
                }
                val device = listOfNotNull(a.hostname?.takeIf { it.isNotBlank() }, a.mac?.takeIf { it.isNotBlank() }, a.ip?.takeIf { it.isNotBlank() })
                if (device.isNotEmpty() || a.source.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (device.isNotEmpty()) {
                            Text(
                                device.joinToString(" · "), style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textDim,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(Sources[a.source] ?: a.source, style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun LogFiltersSheet(f: Params, extra: LoginLogExtra?, onDismiss: () -> Unit, onSet: (String, Any?) -> Unit) {
    val routers = extra?.routers.orEmpty()
    val reasons = extra?.reasons.orEmpty()
    Sheet("تصفية", onDismiss) {
        Picker("جهاز MikroTik", routers, routers.firstOrNull { it.id == f.l("router") }, IdName::name, { onSet("router", it.id) }, icon = Lucide.Router, allowNone = "الكل", onNone = { onSet("router", null) })
        Spacer(Modifier.height(12.dp))
        Picker("السبب", reasons, reasons.firstOrNull { it.key == f.s("reason") }, KeyLabel::label, { onSet("reason", it.key) }, icon = Lucide.ListFilter, allowNone = "الكل", onNone = { onSet("reason", null) })
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField(f.s("from"), { onSet("from", it.ifBlank { null }) }, "من", Modifier.weight(1f), clearable = true)
            DateField(f.s("to"), { onSet("to", it.ifBlank { null }) }, "إلى", Modifier.weight(1f), clearable = true)
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("تم", onDismiss, Modifier.weight(1f), icon = Lucide.Check)
            Button("مسح", { SheetFilters.forEach { onSet(it, null) } }, Modifier.weight(1f), icon = Lucide.X, tone = Tone.Neutral)
        }
    }
}
