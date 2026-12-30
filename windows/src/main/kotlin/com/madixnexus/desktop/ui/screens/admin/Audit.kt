package com.madixnexus.desktop.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.data.AuditPage
import com.madixnexus.desktop.data.AuditRow
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.data.KeyLabel
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.PageResult
import com.madixnexus.desktop.ui.Params
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.DateField
import com.madixnexus.desktop.ui.components.DayHeader
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.TileShape
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.dayHeads
import com.madixnexus.desktop.ui.components.paged
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.l
import com.madixnexus.desktop.ui.rememberPager
import com.madixnexus.desktop.ui.s
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Theme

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
    val heads = remember(st.items) { dayHeads(st.items, { it.id }) { it.createdAt } }

    Screen(
        "سجل العمليات", subtitle = if (st.total > 0) "${Fmt.int(st.total)} عملية" else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = { RoundIcon(Lucide.SlidersHorizontal, { filters = true }, badge = AuditFilters.count { f.s(it).isNotBlank() }, label = "تصفية") },
        spacing = 0.dp,
    ) {
        item(key = "search") { SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }, Modifier.padding(bottom = 12.dp)) }
        paged(st, pager::more, pager::retry, Lucide.History, "لا توجد عمليات", key = { it.id }, starts = { it.id in heads }, head = { DayHeader(it.createdAt, top = 14.dp) }) { row ->
            Column(Modifier.padding(bottom = 10.dp)) {
                AuditItem(row, c)
            }
        }
    }

    if (filters) AuditFiltersSheet(f, meta, { filters = false }) { k, v -> pager.filter(k, v) }
}

/** لون الحدث وأيقونته حسب نوعه: إضافة، تعديل، حذف، دخول، بيع */
private fun tone(p: Palette, action: String): Pair<Color, ImageVector> = when {
    action.endsWith(".delete") || action.endsWith(".destroy") || action.contains("cancel") -> p.danger to Lucide.Trash2
    action.endsWith(".create") || action.endsWith(".store") || action.contains("generate") -> p.success to Lucide.Plus
    action.endsWith(".update") || action.contains("edit") -> p.primary to Lucide.Pencil
    action.startsWith("login") || action.startsWith("auth") || action.contains("logout") -> p.info to Lucide.LogIn
    action.contains("sale") || action.contains("payment") -> p.violet to Lucide.Banknote
    else -> p.textDim to Lucide.History
}

@Composable
private fun AuditItem(row: AuditRow, c: Palette) {
    val (color, icon) = tone(c, row.action)
    Glass(Modifier.fillMaxWidth(), shape = TileShape, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            IconOrb(icon, color, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(row.summary.ifBlank { row.actionLabel }, style = Theme.t.body, color = c.text)
                Spacer(Modifier.height(7.dp))
                Chips {
                    if (row.actionLabel.isNotBlank()) Tag(row.actionLabel, color)
                    row.employee?.let { Tag(it, c.textDim, icon = Lucide.User) }
                    // الوقت والعنوان قطعة واحدة: تنزل معاً إلى سطر جديد إن ضاق السطر
                    Text(
                        listOfNotNull(Fmt.time(row.createdAt), row.ip?.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) }).joinToString("  "),
                        style = Theme.t.caption, color = c.textFaint, maxLines = 1, softWrap = false, modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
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
