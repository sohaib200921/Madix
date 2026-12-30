package com.madixnexus.desktop.ui.screens.subs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.data.Area
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.cells
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.RoutersR
import com.madixnexus.desktop.ui.nav.SubscribersR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.theme.Theme

/** المناطق: أجهزة MikroTik والمشتركون والموزعون في كل منطقة، مع الإضافة والتعديل والحذف */
@Composable
fun AreasScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("areas") { app.repo.areas() }
    val load by state
    val manage = load.data?.can?.manage == true
    var query by rememberSaveable { mutableStateOf("") }
    // null: لا لوحة، 0: منطقة جديدة، غير ذلك: تعديل
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var removing by rememberSaveable { mutableStateOf<Long?>(null) }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        "المناطق",
        subtitle = load.data?.items?.size?.takeIf { it > 0 }?.let { "${Fmt.int(it)} منطقة" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (manage) RoundIcon(Lucide.Plus, { editing = 0L }, tint = c.primary, label = "إضافة") },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 5, skeletonHeight = 84.dp) { d ->
            if (d.items.size > 8) item(key = "search") { SearchBox(query, { query = it }) }
            val list = d.items.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
            if (list.isEmpty()) item(key = "empty") { EmptyState(Lucide.MapPin, "لا توجد مناطق") }
            cells(list, key = { it.id }) { a ->
                val edit = if (manage) ({ editing = a.id }) else null
                AreaCard(
                    a,
                    onOpen = if (s.can("subscribers.view")) ({ nav.navigate(SubscribersR(area = a.id, title = a.name)) }) else edit,
                    onRouters = if (s.can("routers.view") && a.routers > 0) ({ nav.navigate(RoutersR(area = a.id, title = a.name)) }) else null,
                    onEdit = edit,
                )
            }
        }
    }

    val items = load.data?.items.orEmpty()
    editing?.let { key ->
        val area = items.firstOrNull { it.id == key }
        AreaSheet(
            area, run.busy != null, run::err,
            onDismiss = { editing = null },
            onDelete = area?.let { a -> { editing = null; removing = a.id } },
        ) { name, notes ->
            run.run(key = "save", onDone = { editing = null; loader.refresh(silent = true) }) { app.repo.areaSave(area?.id, name, notes) }
        }
    }
    removing?.let { key ->
        val area = items.firstOrNull { it.id == key } ?: return@let
        Confirm("حذف ${Fmt.iso(area.name)}؟", confirm = "حذف", danger = true, onDismiss = { removing = null }) {
            removing = null
            run.run(key = "delete", onDone = { loader.refresh(silent = true) }) { app.repo.areaDelete(area.id) }
        }
    }
}

@Composable
private fun AreaCard(a: Area, onOpen: (() -> Unit)?, onRouters: (() -> Unit)?, onEdit: (() -> Unit)?) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), onClick = onOpen, shape = RoundedCornerShape(22.dp), padding = PaddingValues(start = 14.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.MapPin, c.accent, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                a.notes?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (a.routers > 0) {
                        val tap = onRouters?.let { Modifier.clip(ChipShape).pressable(onClick = it) } ?: Modifier
                        Tag("${Fmt.int(a.routers)} جهاز", c.primary, tap, icon = Lucide.Router)
                    }
                    Tag("${Fmt.int(a.subscribers)} مشترك", c.info, icon = Lucide.Users)
                    if (a.distributors > 0) Tag("${Fmt.int(a.distributors)} موزع", c.violet, icon = Lucide.Store)
                }
            }
            if (onEdit != null) RoundIcon(Lucide.Pencil, onEdit, tint = c.textDim, size = 38.dp, label = "تعديل")
        }
    }
}

@Composable
private fun AreaSheet(
    area: Area?,
    busy: Boolean,
    err: (String) -> String?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (String, String?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(area?.name.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(area?.notes.orEmpty()) }
    Sheet(if (area == null) "منطقة جديدة" else "تعديل المنطقة", onDismiss) {
        Field(name, { name = it.take(100) }, "اسم المنطقة", icon = Lucide.MapPin, error = err("name"))
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, error = err("notes"), onDone = { if (name.isNotBlank()) onSave(name.trim(), notes.trim().ifBlank { null }) })
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("حفظ", { onSave(name.trim(), notes.trim().ifBlank { null }) }, Modifier.weight(1f), icon = Lucide.Save, loading = busy, enabled = name.isNotBlank())
            if (onDelete != null) Button("حذف", onDelete, Modifier.weight(1f), icon = Lucide.Trash2, tone = Tone.Danger)
        }
    }
}
