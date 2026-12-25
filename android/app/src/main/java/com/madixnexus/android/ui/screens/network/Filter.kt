package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.FilterInfo
import com.madixnexus.android.data.FilterPlan
import com.madixnexus.android.data.FilterProvider
import com.madixnexus.android.data.FilterRouter
import com.madixnexus.android.data.body
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileRows
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// الشبكة الآمنة (فلترة المحتوى): حالة الفلترة على كل جهاز MikroTik، والإعدادات.
// الفلترة مطفأة على كل جهاز حتى يشغّلها المدير بنفسه.
// ---------------------------------------------------------------------

/** الإعدادات قبل الحفظ، مأخوذة من آخر قراءة */
class FilterModel : ViewModel() {
    var ready = false
    var provider by mutableStateOf("cloudflare")
    var scope by mutableStateOf("network")
    val plans = mutableStateListOf<Long>()
    var gambling by mutableStateOf(true)
    var block by mutableStateOf("")
    var force by mutableStateOf(false)

    fun fill(d: FilterInfo) {
        ready = true
        val st = d.settings
        provider = st.provider
        scope = st.scope
        plans.clear()
        plans.addAll(st.plans)
        gambling = st.gambling
        block = st.block
        force = st.force
    }

    fun body(): Map<String, Any?> = mapOf(
        "provider" to provider,
        "scope" to scope,
        "plans" to plans.toList(),
        "gambling" to gambling,
        "block" to block,
        "force" to force,
    )
}

/** حالة الفلترة على الجهاز، بترتيب صفحة الموقع */
private data class FilterState(val label: String, val color: Color)

@Composable
private fun filterState(r: FilterRouter, needs7: Boolean): FilterState {
    val c = Theme.c
    return when {
        !r.has -> FilterState("مطفأة", c.textDim)
        !r.enabled -> FilterState("بانتظار الإزالة", c.warning)
        !r.error.isNullOrBlank() && r.status != "online" && !needs7 -> FilterState("بانتظار الاتصال", c.warning)
        !r.error.isNullOrBlank() -> FilterState("لم تُطبّق", c.danger)
        r.dirty -> FilterState("بانتظار التطبيق", c.warning)
        else -> FilterState("مطبّقة", c.success)
    }
}

@Composable
fun FilterScreen() {
    val app = LocalApp.current
    val run = rememberRunner()
    val vm: FilterModel = viewModel(key = "filter") { FilterModel() }
    val (state, loader) = rememberLoader("filter") { app.repo.filter() }
    val load by state
    RefreshOnReturn { loader.refresh(silent = true) }
    val twoColumns = pageWiderThan(980.dp)
    var ask by remember { mutableStateOf<Pair<FilterRouter, Boolean>?>(null) }
    var askRemoveAll by remember { mutableStateOf(false) }

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (!vm.ready) vm.fill(d)
    }

    /** بعد إجراء على الخادم: تُقرأ الحالة من جديد وتُملأ الإعدادات بما حُفظ */
    fun reload(silent: Boolean = true) {
        loader.refresh(silent) { vm.fill(it) }
    }


    Screen("الشبكة الآمنة", refreshing = load.refreshing, onRefresh = { reload(silent = false) }) {
        loaded(load, { reload(silent = false) }, skeleton = 2, skeletonHeight = 160.dp) { d ->
            item(key = "stats") { FilterStats(d, if (pageWiderThan(720.dp)) 4 else 2) }
            val main: @Composable ColumnScope.() -> Unit = {
                FilterRouters(
                    d,
                    busy = { run.isBusy("r$it") },
                    onToggle = { r, on -> ask = r to on },
                    onRetry = { r -> run.run("r${r.id}", onDone = { reload() }) { app.repo.filterToggle(r.id, false) } },
                    onCheck = { r -> run.run("r${r.id}", onDone = { reload() }) { app.repo.filterApply(r.id) } },
                )
            }
            val side: @Composable ColumnScope.() -> Unit = {
                FilterSettingsPanel(d, vm, err = { run.err(it) }, busy = run.isBusy("save")) {
                    run.run("save", onDone = { reload() }) { app.repo.filterSettings(vm.body()) }
                }
                if (d.global && d.counts.rows > 0) {
                    Button(
                        "إزالة من كل الأجهزة", { askRemoveAll = true }, Modifier.fillMaxWidth(),
                        icon = Lucide.Trash2, tone = Tone.Danger, loading = run.isBusy("all"), height = 48.dp,
                    )
                }
            }
            if (twoColumns) {
                item(key = "body") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1.55f), verticalArrangement = Arrangement.spacedBy(12.dp), content = main)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = side)
                    }
                }
            } else {
                item(key = "main") { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = main) }
                item(key = "side") { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = side) }
            }
        }
    }

    ask?.let { (r, on) ->
        Confirm(
            if (on) "تشغيل الفلترة على هذا الجهاز؟" else "إطفاء الفلترة وإزالتها من هذا الجهاز؟",
            message = r.name,
            confirm = if (on) "تشغيل" else "إطفاء",
            danger = !on,
            icon = if (on) Lucide.ShieldBan else Lucide.Power,
            onDismiss = { ask = null },
        ) {
            ask = null
            run.run("r${r.id}", onDone = { reload() }) { app.repo.filterToggle(r.id, on) }
        }
    }
    if (askRemoveAll) {
        Confirm("إطفاء الفلترة وإزالتها من كل أجهزة MikroTik؟", confirm = "إزالة", danger = true, onDismiss = { askRemoveAll = false }) {
            askRemoveAll = false
            run.run("all", onDone = { reload() }) { app.repo.filterRemoveAll() }
        }
    }
}

@Composable
private fun FilterStats(d: FilterInfo, columns: Int) {
    val c = Theme.c
    val n = d.counts
    val st = d.settings
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        { m -> StatTile(Lucide.ShieldBan, "مفعّلة على", Fmt.ltr("${n.on} / ${n.all}"), if (n.on > 0) c.success else c.textDim, m) },
        { m -> StatTile(Lucide.ShieldCheck, "مطبّقة", Fmt.int(n.applied), c.info, m) },
        { m -> StatTile(Lucide.TriangleAlert, "لم تُطبّق", Fmt.int(n.errors), if (n.errors > 0) c.danger else c.textDim, m) },
        { m ->
            when {
                st.scope == "plans" -> StatTile(Lucide.Users, "مشتركون مفلترون الآن", Fmt.int(n.listed), c.violet, m)
                st.force -> StatTile(Lucide.ArrowLeftRight, "طلبات DNS محوّلة", Fmt.int(n.redirected), c.violet, m)
                else -> StatTile(Lucide.Ban, "نطاقات محجوبة", Fmt.int(n.blocked), c.violet, m)
            }
        },
    )
    TileRows(tiles, columns)
}

private val FilterCols = listOf("الجهاز" to 1.35f, "الفلترة" to 1.5f, "آخر تحقق" to 0.8f)

@Composable
private fun FilterRouters(
    d: FilterInfo,
    busy: (Long) -> Boolean,
    onToggle: (FilterRouter, Boolean) -> Unit,
    onRetry: (FilterRouter) -> Unit,
    onCheck: (FilterRouter) -> Unit,
) {
    val c = Theme.c
    Panel(Lucide.Router, "أجهزة MikroTik") {
        if (d.items.isEmpty()) {
            EmptyState(Lucide.Router, "لا توجد أجهزة MikroTik")
            return@Panel
        }
        val wide = pageWiderThan(700.dp)
        if (wide) {
            Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilterCols.forEach { (label, w) -> Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(w), maxLines = 1) }
                Spacer(Modifier.width(ActionsWidth))
            }
        }
        // فلترة كل الشبكة لا تعمل على RouterOS 6: خطأ دائم لا ينتظر اتصال الجهاز
        val network = d.settings.scope == "network"
        d.items.forEachIndexed { i, r ->
            if (i > 0) Hairline()
            val needs7 = network && (r.rosMajor ?: 0) in 1..6
            if (wide) FilterRouterRow(r, needs7, busy(r.id), onToggle, onRetry, onCheck)
            else FilterRouterCard(r, needs7, busy(r.id), onToggle, onRetry, onCheck)
        }
    }
}

private val ActionsWidth = 132.dp

@Composable
private fun FilterRouterRow(
    r: FilterRouter,
    needs7: Boolean,
    busy: Boolean,
    onToggle: (FilterRouter, Boolean) -> Unit,
    onRetry: (FilterRouter) -> Unit,
    onCheck: (FilterRouter) -> Unit,
) {
    val c = Theme.c
    val st = filterState(r, needs7)
    Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(FilterCols[0].second)) {
            Text(r.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            FilterRouterSub(r)
        }
        Column(Modifier.weight(FilterCols[1].second), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Tag(st.label, st.color)
            FilterRouterNotes(r, needs7)
        }
        Text(
            r.checkedAt?.let { Fmt.ago(it) } ?: "—", style = Theme.t.caption, color = if (r.checkedAt == null) c.textFaint else c.textDim,
            modifier = Modifier.weight(FilterCols[2].second), maxLines = 1,
        )
        Row(Modifier.width(ActionsWidth), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            FilterRouterActions(r, busy, onToggle, onRetry, onCheck)
        }
    }
}

/** الجهاز على الهاتف: الاسم والحالة، ثم الإصدار وآخر تحقق، والأزرار تحتها */
@Composable
private fun FilterRouterCard(
    r: FilterRouter,
    needs7: Boolean,
    busy: Boolean,
    onToggle: (FilterRouter, Boolean) -> Unit,
    onRetry: (FilterRouter) -> Unit,
    onCheck: (FilterRouter) -> Unit,
) {
    val c = Theme.c
    val st = filterState(r, needs7)
    Column(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.name, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            Tag(st.label, st.color)
        }
        FilterRouterSub(r)
        FilterRouterNotes(r, needs7)
        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(r.checkedAt?.let { "آخر تحقق ${Fmt.ago(it)}" }.orEmpty(), style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(1f), maxLines = 1)
            FilterRouterActions(r, busy, onToggle, onRetry, onCheck)
        }
    }
}

@Composable
private fun FilterRouterSub(r: FilterRouter) {
    val sub = listOfNotNull(
        r.version?.let { Fmt.ltr("RouterOS " + it.replace(Regex("\\s*\\(.*$"), "")) },
        if (r.status != "online") "غير متصل" else null,
    ).dots()
    if (sub.isNotEmpty()) Text(sub, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** خطأ التطبيق أو التحذير، وأرقام الفلترة حين تعمل */
@Composable
private fun FilterRouterNotes(r: FilterRouter, needs7: Boolean) {
    val c = Theme.c
    val error = r.error?.takeIf { it.isNotBlank() }
    when {
        error != null -> Text(error, style = Theme.t.caption, color = if (r.status == "online" || needs7) c.danger else c.textDim, maxLines = 3, overflow = TextOverflow.Ellipsis)
        r.enabled && !r.warning.isNullOrBlank() -> Text(r.warning, style = Theme.t.caption, color = c.warning, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
    if (r.enabled && error == null) {
        r.redirected?.let { Text("طلبات DNS محوّلة: ${Fmt.int(it)}", style = Theme.t.caption, color = c.textDim) }
        r.listed?.let { Text("مشتركون مفلترون الآن: ${Fmt.int(it)}", style = Theme.t.caption, color = c.textDim) }
    }
}

@Composable
private fun FilterRouterActions(
    r: FilterRouter,
    busy: Boolean,
    onToggle: (FilterRouter, Boolean) -> Unit,
    onRetry: (FilterRouter) -> Unit,
    onCheck: (FilterRouter) -> Unit,
) {
    val c = Theme.c
    if (r.enabled) {
        SmallAction(null, Lucide.RefreshCw, c.textDim, busy, label = "تحقق الآن") { onCheck(r) }
        SmallAction("إطفاء", Lucide.Power, c.textDim, busy) { onToggle(r, false) }
    } else {
        if (r.has) SmallAction(null, Lucide.RefreshCw, c.textDim, busy, label = "إعادة المحاولة") { onRetry(r) }
        SmallAction("تشغيل", Lucide.ShieldBan, c.primary, busy) { onToggle(r, true) }
    }
}

/** زر صغير داخل صف الجدول؛ بلا نص يصير زر أيقونة بالارتفاع نفسه */
@Composable
private fun SmallAction(text: String?, icon: ImageVector, tint: Color, busy: Boolean, label: String? = null, onClick: () -> Unit) {
    val c = Theme.c
    val color = if (busy) c.textFaint else tint
    val box = Modifier
        .height(34.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(color.copy(alpha = 0.12f))
        .pressable(enabled = !busy, onClick = onClick)
    if (text == null) {
        Box(box.width(34.dp), contentAlignment = Alignment.Center) { Icon(icon, label, tint = color, modifier = Modifier.size(16.dp)) }
    } else {
        Row(box.padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(text, style = Theme.t.label, color = color, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSettingsPanel(d: FilterInfo, vm: FilterModel, err: (String) -> String?, busy: Boolean, onSave: () -> Unit) {
    val c = Theme.c
    val edit = d.global
    Panel(Lucide.SlidersHorizontal, "الإعدادات") {
        Picker(
            "مزوّد DNS الآمن", d.providers, d.providers.firstOrNull { it.key == vm.provider }, FilterProvider::name,
            { if (edit) vm.provider = it.key }, icon = Lucide.Globe, error = err("provider"),
        )
        Spacer(Modifier.height(14.dp))
        Text("نطاق الفلترة", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        val scopes = listOf("network", "plans")
        Segmented(listOf("كل الشبكة", "باقات PPPoE"), scopes.indexOf(vm.scope).coerceAtLeast(0), { if (edit) vm.scope = scopes[it] })
        err("scope")?.let { Text(it, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 5.dp)) }
        Spacer(Modifier.height(14.dp))
        if (vm.scope == "plans") {
            Text("الباقات المفلترة", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
            if (d.plans.isEmpty()) {
                Text("لا توجد باقات PPPoE", style = Theme.t.body, color = c.textFaint)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.plans.forEach { p ->
                        PlanChip(p, p.id in vm.plans) {
                            if (!edit) return@PlanChip
                            if (p.id in vm.plans) vm.plans.remove(p.id) else vm.plans.add(p.id)
                        }
                    }
                }
            }
            err("plans")?.let { Text(it, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 6.dp)) }
        } else {
            ToggleRow("حجب مواقع القمار المعروفة", vm.gambling, { if (edit) vm.gambling = it }, icon = Lucide.Ban)
            Spacer(Modifier.height(12.dp))
            Field(
                vm.block, { vm.block = it.take(20000) }, "نطاقات محجوبة أخرى", ltr = true, singleLine = false, minLines = 4,
                enabled = edit, error = err("block"), placeholder = "example.com",
            )
            Spacer(Modifier.height(12.dp))
            ToggleRow("تحويل طلبات DNS الموجّهة لخوادم أخرى إلى جهاز MikroTik", vm.force, { if (edit) vm.force = it }, icon = Lucide.ArrowLeftRight)
        }
        if (edit) {
            Spacer(Modifier.height(16.dp))
            Button("حفظ", onSave, Modifier.fillMaxWidth(), icon = Lucide.Check, loading = busy)
        }
    }
}

@Composable
private fun PlanChip(p: FilterPlan, picked: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (picked) c.primary.copy(alpha = 0.12f) else c.surfaceHigh)
            .pressable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (picked) Lucide.SquareCheck else Lucide.Square, null, tint = if (picked) c.primary else c.textFaint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(p.name, style = Theme.t.bodyStrong.copy(fontWeight = FontWeight.SemiBold), color = if (picked) c.primary else c.text, maxLines = 1)
        if (!p.active) {
            Spacer(Modifier.width(6.dp))
            Tag("موقوفة", c.textDim)
        }
    }
}
