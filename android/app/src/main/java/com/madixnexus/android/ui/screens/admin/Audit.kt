package com.madixnexus.android.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.AuditPage
import com.madixnexus.android.data.AuditRow
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.Params
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.l
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme

private val AuditFilters = listOf("employee", "action", "from", "to")

/** سجل العمليات: خط زمني مجمّع حسب اليوم */
@Composable
fun AuditScreen() {
    val app = LocalApp.current
    val c = Theme.c
    val pager = rememberPager("audit") { page, f ->
        val r = app.repo.audit(page, f)
        PageResult(r.items, r.hasMore, r.total, r)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val meta = st.extra as? AuditPage
    var filters by rememberSaveable { mutableStateOf(false) }
    val heads = remember(st.items) {
        val firsts = mutableSetOf<Long>()
        var last: String? = null
        st.items.distinctBy { it.id }.forEach { row ->
            val day = row.createdAt?.take(10)
            if (day != last) {
                firsts += row.id
                last = day
            }
        }
        firsts
    }

    Screen(
        "سجل العمليات", subtitle = if (st.total > 0) "${Fmt.int(st.total)} عملية" else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = { RoundIcon(Lucide.SlidersHorizontal, { filters = true }, badge = AuditFilters.count { f.s(it).isNotBlank() }) },
        spacing = 0.dp,
    ) {
        item(key = "search") { SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }, Modifier.padding(bottom = 12.dp)) }
        paged(st, pager::more, pager::retry, Lucide.History, "لا توجد عمليات", key = { it.id }) { row ->
            Column {
                if (row.id in heads) DayHeader(row.createdAt)
                AuditItem(row, c)
            }
        }
    }

    if (filters) AuditFiltersSheet(f, meta, { filters = false }) { k, v -> pager.filter(k, v) }
}

@Composable
private fun DayHeader(at: String?) {
    val c = Theme.c
    val day = Fmt.parse(at)?.toLocalDate()
    val today = java.time.LocalDate.now()
    val label = when (day) {
        null -> "—"
        today -> "اليوم"
        today.minusDays(1) -> "أمس"
        else -> Fmt.date(at)
    }
    Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp))
}

/** لون الحدث حسب نوعه: إضافة، تعديل، حذف، دخول */
private fun tone(p: Palette, action: String): Color = when {
    action.endsWith(".delete") || action.endsWith(".destroy") || action.contains("cancel") -> p.danger
    action.endsWith(".create") || action.endsWith(".store") || action.contains("generate") -> p.success
    action.endsWith(".update") || action.contains("edit") -> p.primary
    action.startsWith("login") || action.startsWith("auth") || action.contains("logout") -> p.info
    action.contains("sale") || action.contains("payment") -> p.violet
    else -> p.textFaint
}

@Composable
private fun AuditItem(row: AuditRow, c: Palette) {
    val color = tone(c, row.action)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(22.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.width(2.dp).fillMaxHeight().background(c.stroke))
            Box(Modifier.padding(top = 16.dp).size(10.dp).clip(CircleShape).background(color))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(row.summary.ifBlank { row.actionLabel }, style = Theme.t.body, color = c.text)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (row.actionLabel.isNotBlank()) Tag(row.actionLabel, color)
                row.employee?.let { Tag(it, c.textDim, icon = Lucide.User) }
                Text(Fmt.time(row.createdAt), style = Theme.t.caption, color = c.textFaint)
                row.ip?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textFaint) }
            }
        }
    }
}

@Composable
private fun AuditFiltersSheet(f: Params, meta: AuditPage?, onDismiss: () -> Unit, onSet: (String, Any?) -> Unit) {
    val employees = meta?.employees.orEmpty()
    val actions = meta?.actions.orEmpty()
    Sheet("تصفية", onDismiss) {
        Picker("الموظف", employees, employees.firstOrNull { it.id == f.l("employee") }, IdName::name, { onSet("employee", it.id) }, icon = Lucide.User, allowNone = "الكل", onNone = { onSet("employee", null) })
        Spacer(Modifier.height(12.dp))
        Picker("نوع العملية", actions, actions.firstOrNull { it.key == f.s("action") }, KeyLabel::label, { onSet("action", it.key) }, icon = Lucide.ListFilter, allowNone = "الكل", onNone = { onSet("action", null) })
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField(f.s("from"), { onSet("from", it.ifBlank { null }) }, "من", Modifier.weight(1f), clearable = true)
            DateField(f.s("to"), { onSet("to", it.ifBlank { null }) }, "إلى", Modifier.weight(1f), clearable = true)
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("تم", onDismiss, Modifier.weight(1f), icon = Lucide.Check)
            Button("مسح", { AuditFilters.forEach { onSet(it, null) } }, Modifier.weight(1f), icon = Lucide.X, tone = Tone.Neutral)
        }
    }
}
