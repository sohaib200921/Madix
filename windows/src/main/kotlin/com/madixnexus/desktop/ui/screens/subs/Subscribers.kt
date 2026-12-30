package com.madixnexus.desktop.ui.screens.subs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.data.PlanLite
import com.madixnexus.desktop.data.SubscriberCounts
import com.madixnexus.desktop.data.SubscriberRow
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.PageResult
import com.madixnexus.desktop.ui.Params
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.Act
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.ActionGrid
import com.madixnexus.desktop.ui.components.Bead
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.ErrorState
import com.madixnexus.desktop.ui.components.ExportSheet
import com.madixnexus.desktop.ui.components.FitText
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.LocalMenuButton
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Skeleton
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.chip
import com.madixnexus.desktop.ui.components.chipSpot
import com.madixnexus.desktop.ui.components.pageWiderThan
import com.madixnexus.desktop.ui.components.paged
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberChipTrack
import com.madixnexus.desktop.ui.components.rememberExporter
import com.madixnexus.desktop.ui.components.sideScroll
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.l
import com.madixnexus.desktop.ui.nav.SmartImportR
import com.madixnexus.desktop.ui.nav.SubscriberFormR
import com.madixnexus.desktop.ui.nav.SubscriberR
import com.madixnexus.desktop.ui.nav.SubscribersR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.rememberPager
import com.madixnexus.desktop.ui.s
import com.madixnexus.desktop.ui.screens.more.modulesFor
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first

private val States = listOf(
    "" to "الكل", "active" to "فعّالون", "expiring" to "ينتهون قريباً", "expired" to "منتهون",
    "suspended" to "موقوفون", "new" to "بانتظار التفعيل", "online" to "متصلون", "debt" to "عليهم مستحقات",
)
private val ExtraFilters = listOf("plan", "area", "router", "service")

private fun SubscriberCounts.of(state: String): Int = when (state) {
    "active" -> active
    "expiring" -> expiring
    "expired" -> expired
    "suspended" -> suspended
    "new" -> new
    "online" -> online
    "debt" -> debt
    else -> all
}

internal fun daysWord(n: Int): String = when {
    n == 1 -> "يوم"
    n == 2 -> "يومان"
    n % 100 in 3..10 -> "أيام"
    else -> "يوماً"
}

/** المدة كاملة بلفظها: يوم، يومان، 7 أيام، 30 يوماً */
internal fun dayCount(n: Int): String = if (n in 1..2) daysWord(n) else "${Fmt.int(n)} ${daysWord(n)}"

/** قائمة المشتركين: نظرة عامة على الحالات، بحث، وتصفية حسب الباقة والمنطقة والجهاز */
@Composable
fun SubscribersScreen(state: String? = null, plan: Long? = null, area: Long? = null, title: String? = null, root: Boolean = false) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val currency = s.network?.currency ?: "₪"
    val pager = rememberPager("subs:$state:$plan:$area", mapOf("state" to (state ?: ""), "plan" to plan, "area" to area)) { page, f ->
        val r = app.repo.subscribers(page, f)
        PageResult(r.items, r.hasMore, r.total, r.counts)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val counts = st.extra as? SubscriberCounts
    var filters by rememberSaveable { mutableStateOf(false) }
    var exporting by rememberSaveable { mutableStateOf(false) }
    val exporter = rememberExporter()
    val links = remember(s.user, s.features, c, root) {
        if (!root) emptyList() else modulesFor(s, c).firstOrNull { it.title == "المشتركون" }?.items.orEmpty().filter { it.route !is SubscribersR }
    }
    val exports = st.total > 0
    val imports = s.can("subscribers.manage") && s.has("smart_import")
    // مع زر القائمة أعلى الشاشة يضيق الرأس على العنوان وأربعة أزرار: يُجمع اثنان منها في نافذة
    val fold = root && LocalMenuButton.current != null && exports && imports && !pageWiderThan(440.dp)
    var more by rememberSaveable { mutableStateOf(false) }
    RefreshOnReturn { pager.refresh(silent = true) }

    Screen(
        title ?: "المشتركون",
        subtitle = if (st.total > 0) "${Fmt.int(st.total)} مشترك" else null,
        back = !root,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        bottomPadding = if (root) 40.dp else 120.dp,
        actions = {
            // تصدير المشتركين بالفلاتر الحالية، كقائمة «تصدير» في الموقع
            if (exports && !fold) RoundIcon(Lucide.Download, { exporting = true }, tint = if (exporter.busy) c.textFaint else c.text, label = "تصدير")
            RoundIcon(Lucide.SlidersHorizontal, { filters = true }, badge = ExtraFilters.count { f.s(it).isNotBlank() }, label = "تصفية")
            if (s.can("subscribers.manage")) {
                if (imports && !fold) RoundIcon(Lucide.ClipboardPaste, { nav.navigate(SmartImportR) }, label = "استيراد ذكي")
                RoundIcon(Lucide.UserPlus, { nav.navigate(SubscriberFormR()) }, tint = c.primary, label = "مشترك جديد")
            }
            if (fold) RoundIcon(Lucide.Ellipsis, { more = true }, label = "المزيد")
        },
    ) {
        if (links.isNotEmpty()) item(key = "links") {
            Row(Modifier.fillMaxWidth().sideScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                links.forEach { m -> ActionChip(m.label, m.icon, { nav.navigate(m.route) }, tint = m.tint) }
            }
        }
        if (counts != null || st.error == null) item(key = "overview") {
            if (counts != null) Overview(counts, f.s("state")) { pager.filter("state", if (f.s("state") == it) "" else it) }
            else Skeleton(height = 132.dp)
        }
        item(key = "search") { SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }) }
        item(key = "states") { StateRail(f.s("state"), counts) { pager.filter("state", it) } }
        paged(st, pager::more, pager::retry, Lucide.Users, "لا يوجد مشتركون", key = { it.id }, skeletonHeight = 84.dp) { row ->
            SubscriberItem(row, currency) { nav.navigate(SubscriberR(row.id)) }
        }
    }

    if (more) Sheet("المشتركون", { more = false }) {
        ActionGrid(
            listOf(
                Act("تصدير", Lucide.Download, c.primary, enabled = !exporter.busy) { more = false; exporting = true },
                Act("استيراد ذكي", Lucide.ClipboardPaste, c.primary) { more = false; nav.navigate(SmartImportR) },
            ),
        )
    }

    if (exporting) ExportSheet("تصدير ${Fmt.int(st.total)} مشترك", { exporting = false }) { csv ->
        exporting = false
        exporter.export("subscribers/export", f.filterValues { it != null && it.toString().isNotBlank() }, csv)
    }

    if (filters) SubFiltersSheet(f, { filters = false }) { k, v -> pager.filter(k, v) }
}

/** الرقم الكلي مع طيف الحالات: كل شريحة بعرض نسبتها ويمكن لمسها للتصفية */
@Composable
private fun Overview(k: SubscriberCounts, selected: String, onState: (String) -> Unit) {
    val c = Theme.c
    val segments = listOf(
        "active" to (k.active - k.expiring).coerceAtLeast(0),
        "expiring" to k.expiring,
        "expired" to k.expired,
        "suspended" to k.suspended,
        "new" to k.new,
    ).filter { it.second > 0 }
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                FitText(Fmt.int(k.all), Theme.t.display, c.text)
                Text("مشترك", style = Theme.t.label, color = c.textDim)
            }
            Pulse(Fmt.int(k.online), "متصل الآن", c.success, live = true, on = selected == "online") { onState("online") }
            Spacer(Modifier.width(8.dp))
            Pulse(Fmt.int(k.debt), "عليهم مستحقات", c.violet, on = selected == "debt") { onState("debt") }
        }
        Spacer(Modifier.height(16.dp))
        if (segments.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(10.dp).clip(ChipShape).background(c.stroke))
        } else {
            val focus = selected.takeIf { sel -> segments.any { it.first == sel } || sel == "active" }
            Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                segments.forEach { (key, n) ->
                    val dim = focus != null && focus != key && !(focus == "active" && key == "expiring")
                    val alpha by animateFloatAsState(if (dim) 0.28f else 1f, label = "seg")
                    Box(
                        Modifier
                            .weight(n.toFloat())
                            .height(10.dp)
                            .graphicsLayer { this.alpha = alpha }
                            .clip(ChipShape)
                            .background(c.mark(Status.subscriber(c, key).color))
                            .pressable(scaleTo = 0.94f) { onState(key) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Pulse(value: String, label: String, color: Color, live: Boolean = false, on: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    val bg by animateColorAsState(if (on) c.wash(color, chip = true) else Color.Transparent, label = "pulse")
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).background(bg).pressable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (live) {
                StatusDot(c.live, pulse = true, size = 7.dp)
                Spacer(Modifier.width(6.dp))
            }
            Text(value, style = Theme.t.title, color = color, maxLines = 1)
        }
        Text(label, style = Theme.t.caption, color = c.textFaint, maxLines = 1)
    }
}

/** شرائح الحالات بنقاط ملونة تطابق الطيف أعلاه */
@Composable
private fun StateRail(selected: String, counts: SubscriberCounts?, onSelect: (String) -> Unit) {
    val c = Theme.c
    val track = rememberChipTrack(selected)
    Row(
        Modifier.fillMaxWidth().sideScroll(track.scroll).padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        States.forEach { (key, label) ->
            val on = key == selected
            val color = if (key.isEmpty()) c.primary else Status.subscriber(c, key).color
            Row(
                Modifier
                    .chipSpot(track, key)
                    .chip(on)
                    .pressable { onSelect(key) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (key.isNotEmpty()) Bead(c.mark(color), on)
                Text(label, style = Theme.t.label, color = if (on) c.skin.ink else c.textDim, maxLines = 1)
                counts?.let { Text(Fmt.int(it.of(key)), style = Theme.t.caption, color = if (on) c.skin.ink else c.textFaint) }
            }
        }
    }
}

@Composable
private fun SubscriberItem(row: SubscriberRow, currency: String, onClick: () -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(22.dp), padding = PaddingValues(start = 12.dp, end = 14.dp, top = 12.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SubAvatar(row)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(row.name, style = Theme.t.bodyStrong, color = if (row.status == "suspended") c.textDim else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        row.username, style = Theme.t.caption.copy(fontFamily = Theme.t.mono.fontFamily, textDirection = TextDirection.Ltr),
                        color = c.textDim, maxLines = 1,
                    )
                    row.plan?.let { Text("  ·  $it", style = Theme.t.caption, color = c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                if (row.area != null || row.balance > 0.004 || row.balance < -0.004) {
                    Spacer(Modifier.height(7.dp))
                    Chips {
                        row.area?.let { Tag(it, c.textDim, icon = Lucide.MapPin) }
                        BalanceTag(row.balance, currency)
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Days(row)
        }
    }
}

/** الأيام المتبقية بخط كبير، أو حالة المشترك حين لا يكون له وقت جارٍ */
@Composable
private fun Days(row: SubscriberRow) {
    val c = Theme.c
    val st = Status.subscriber(c, row.state)
    val left = row.daysLeft
    Column(Modifier.widthIn(min = 54.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if ((row.state == "active" || row.state == "expiring") && left != null) {
            Text(if (left <= 0) "اليوم" else Fmt.int(left), style = if (left <= 0) Theme.t.bodyStrong else Theme.t.title, color = st.color, maxLines = 1)
            Text(if (left <= 0) "ينتهي" else daysWord(left), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
        } else {
            Tag(if (row.state == "new") "جديد" else st.label, st.color)
            if (row.state == "expired" && row.expiresAt != null) {
                Spacer(Modifier.height(4.dp))
                Text(Fmt.ago(row.expiresAt), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SubFiltersSheet(f: Params, onDismiss: () -> Unit, onSet: (String, Any?) -> Unit) {
    val app = LocalApp.current
    val (state, loader) = rememberLoader("sub-options") { app.repo.subscriberOptions() }
    val load by state
    val o = load.data
    Sheet("تصفية", onDismiss) {
        ChoiceRow(
            "الخدمة", listOf("", "hotspot", "ppp"), f.s("service"),
            { if (it.isEmpty()) "الكل" else Status.service(it) }, { onSet("service", it.ifEmpty { null }) },
        )
        Spacer(Modifier.height(14.dp))
        when {
            o != null -> {
                Picker("الباقة", o.plans, o.plans.firstOrNull { it.id == f.l("plan") }, PlanLite::name, { onSet("plan", it.id) }, icon = Lucide.Package, allowNone = "الكل", onNone = { onSet("plan", null) })
                Spacer(Modifier.height(12.dp))
                Picker("المنطقة", o.areas, o.areas.firstOrNull { it.id == f.l("area") }, IdName::name, { onSet("area", it.id) }, icon = Lucide.MapPin, allowNone = "الكل", onNone = { onSet("area", null) })
                Spacer(Modifier.height(12.dp))
                Picker("جهاز MikroTik", o.routers, o.routers.firstOrNull { it.id == f.l("router") }, IdName::name, { onSet("router", it.id) }, icon = Lucide.Router, allowNone = "الكل", onNone = { onSet("router", null) })
            }
            load.error != null -> ErrorState(load.error.orEmpty(), { loader.refresh() })
            else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(3) { Skeleton(height = 78.dp) } }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("تم", onDismiss, Modifier.weight(1f), icon = Lucide.Check)
            Button("مسح", { ExtraFilters.forEach { onSet(it, null) } }, Modifier.weight(1f), icon = Lucide.X, tone = Tone.Neutral)
        }
    }
}
