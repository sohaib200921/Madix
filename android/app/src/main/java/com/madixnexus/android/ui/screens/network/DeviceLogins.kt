package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.DeviceLogin
import com.madixnexus.android.data.DeviceLoginsPage
import com.madixnexus.android.data.KnownAddress
import com.madixnexus.android.data.LoginsSettings
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.Paged
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileRows
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.l
import com.madixnexus.android.ui.nav.OutageSettingsR
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

// ---------------------------------------------------------------------
// الدخول إلى أجهزة MikroTik: من دخل، ومن أين، والدخول غير المعتاد والمحاولات الفاشلة.
// ---------------------------------------------------------------------

private val LoginTabs = listOf("all" to "الكل", "strange" to "غير معتاد", "failed" to "محاولات فاشلة")

@Composable
fun DeviceLoginsScreen(initial: String?) {
    val app = LocalApp.current
    val run = rememberRunner()
    val c = Theme.c
    val pager = rememberPager("device-logins", mapOf("f" to (initial?.takeIf { it in LoginTabs.map { t -> t.first } } ?: "all"))) { page, f ->
        val r = app.repo.deviceLogins(page, f.s("f").ifBlank { "all" }, f.l("router"))
        PageResult(r.items, r.hasMore, r.total, r)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val d = st.extra as? DeviceLoginsPage
    RefreshOnReturn { pager.refresh(silent = true) }
    val twoColumns = pageWiderThan(1000.dp)
    var settings by remember { mutableStateOf(false) }
    var drop by remember { mutableStateOf<KnownAddress?>(null) }

    Screen(
        "الدخول إلى الأجهزة", refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = {
            d?.let {
                Tag(if (it.settings.enabled) "التنبيه مفعّل" else "التنبيه مطفأ", if (it.settings.enabled) c.success else c.textDim)
                RoundIcon(Lucide.SlidersHorizontal, { settings = true }, label = "الإعدادات")
            }
        },
    ) {
        when {
            st.initial || (d == null && st.loading) -> items(3) { Skeleton(height = 150.dp) }
            d == null -> item(key = "error") { ErrorState(st.error ?: "", pager::retry) }
            else -> {
                item(key = "stats") { LoginStats(d, if (pageWiderThan(720.dp)) 4 else 2) }
                val main: @Composable ColumnScope.() -> Unit = {
                    LoginsPanel(
                        st, d, f.s("f").ifBlank { "all" }, f.l("router"),
                        onTab = { pager.filter("f", it) }, onRouter = { pager.filter("router", it) },
                        onMore = pager::more, onRetry = pager::retry,
                        busy = { run.isBusy("k$it") },
                        onKnown = { row -> run.run("k${row.id}", onDone = { pager.refresh(silent = true) }) { app.repo.knownAdd(row.address.orEmpty(), "") } },
                    )
                }
                val side: @Composable ColumnScope.() -> Unit = {
                    KnownPanel(d.known, err = { run.err(it) }, busy = run.isBusy("add"), onDelete = { drop = it }) { address, note, done ->
                        run.run("add", onDone = { done(); pager.refresh(silent = true) }) { app.repo.knownAdd(address.trim(), note.trim()) }
                    }
                }
                if (twoColumns) {
                    item(key = "body") {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(2.2f), verticalArrangement = Arrangement.spacedBy(12.dp), content = main)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = side)
                        }
                    }
                } else {
                    item(key = "main") { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = main) }
                    item(key = "side") { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = side) }
                }
            }
        }
    }

    if (settings && d != null) LoginWatchSheet(d.settings, { settings = false }) { settings = false; pager.refresh(silent = true) }
    drop?.let { k ->
        Confirm("حذف العنوان من العناوين المعروفة؟", message = Fmt.ltr(k.address), confirm = "حذف", danger = true, onDismiss = { drop = null }) {
            drop = null
            run.run("del${k.id}", onDone = { pager.refresh(silent = true) }) { app.repo.knownDelete(k.id) }
        }
    }
}

@Composable
private fun LoginStats(d: DeviceLoginsPage, columns: Int) {
    val c = Theme.c
    val day = d.day
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        { m -> StatTile(Lucide.LogIn, "دخول خلال 24 ساعة", Fmt.int(day.logins), c.info, m) },
        { m -> StatTile(Lucide.ShieldAlert, "دخول غير معتاد", Fmt.int(day.strange), if (day.strange > 0) c.danger else c.success, m, foot = "خلال 24 ساعة") },
        { m -> StatTile(Lucide.Ban, "محاولات فاشلة", Fmt.int(day.failed), if (day.failed > 0) c.warning else c.success, m, foot = "خلال 24 ساعة") },
        { m -> StatTile(Lucide.ShieldCheck, "عناوين معروفة", Fmt.int(d.known.size), c.violet, m) },
    )
    TileRows(tiles, columns)
}

private val LoginCols = listOf("الوقت" to 0.8f, "الجهاز" to 1.1f, "المستخدم" to 0.95f, "العنوان" to 1.3f, "عبر" to 0.9f, "النتيجة" to 1f)

/** عمود زر «معروف» بعرض ثابت يتسع لنصه */
private val KnownWidth = 86.dp

@Composable
private fun LoginsPanel(
    st: Paged<DeviceLogin>,
    d: DeviceLoginsPage,
    tab: String,
    router: Long?,
    onTab: (String) -> Unit,
    onRouter: (Long?) -> Unit,
    onMore: () -> Unit,
    onRetry: () -> Unit,
    busy: (Long) -> Boolean,
    onKnown: (DeviceLogin) -> Unit,
) {
    val c = Theme.c
    Panel(Lucide.LogIn, "سجل الدخول") {
        val wide = pageWiderThan(700.dp)
        if (wide) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChips(LoginTabs, tab, onTab, Modifier.weight(1f))
                if (d.routers.size > 1) {
                    Spacer(Modifier.width(10.dp))
                    RouterMenu(d, router, onRouter)
                }
            }
        } else {
            Segmented(LoginTabs.map { it.second }, LoginTabs.indexOfFirst { it.first == tab }.coerceAtLeast(0), { onTab(LoginTabs[it].first) })
            if (d.routers.size > 1) {
                Spacer(Modifier.height(10.dp))
                RouterMenu(d, router, onRouter)
            }
        }
        Spacer(Modifier.height(12.dp))
        val rows = st.items.distinctBy { it.id }
        if (rows.isEmpty()) {
            if (st.loading) {
                Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = c.primary, strokeWidth = 2.4.dp)
                }
            } else if (st.error != null) {
                ErrorState(st.error, onRetry)
            } else {
                EmptyState(
                    Lucide.LogIn,
                    when (tab) {
                        "strange" -> "لا يوجد دخول غير معتاد"
                        "failed" -> "لا توجد محاولات فاشلة"
                        else -> "لا يوجد دخول مسجّل"
                    },
                    detail = if (!d.settings.enabled) "التنبيه مطفأ" else null,
                )
            }
            return@Panel
        }
        if (wide) {
            Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LoginCols.forEach { (label, w) -> Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(w), maxLines = 1) }
                Spacer(Modifier.width(KnownWidth))
            }
        }
        rows.forEachIndexed { i, r ->
            if (i > 0) Hairline()
            if (wide) LoginRow(r, busy(r.id)) { onKnown(r) } else LoginCard(r, busy(r.id)) { onKnown(r) }
        }
        Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
            when {
                st.error != null -> Button("إعادة المحاولة", onRetry, icon = Lucide.RefreshCw, tone = Tone.Neutral, height = 42.dp)
                st.loading && !st.refreshing -> CircularProgressIndicator(Modifier.size(24.dp), color = c.primary, strokeWidth = 2.4.dp)
                st.hasMore -> Button("عرض المزيد", onMore, icon = Lucide.ChevronDown, tone = Tone.Neutral, height = 42.dp)
            }
        }
    }
}

@Composable
private fun LoginRow(r: DeviceLogin, busy: Boolean, onKnown: () -> Unit) {
    val c = Theme.c
    val tint = when {
        r.strange -> c.danger.copy(alpha = 0.07f)
        !r.ok -> c.warning.copy(alpha = 0.07f)
        else -> Color.Transparent
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(tint).padding(vertical = 9.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val cell = { k: Int -> Modifier.weight(LoginCols[k].second) }
        Column(cell(0)) {
            Text(Fmt.time(r.at), style = Theme.t.body, color = c.text, maxLines = 1)
            Text(Fmt.date(r.at), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
        }
        Text(r.router.orEmpty(), style = Theme.t.body, color = c.text, modifier = cell(1), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(r.user, style = Theme.t.bodyStrong.copy(fontWeight = FontWeight.SemiBold), color = c.text, modifier = cell(2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(r.address?.let { Fmt.ltr(it) } ?: "—", style = Theme.t.body, color = if (r.address == null) c.textFaint else c.text, modifier = cell(3), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(cell(4)) { if (r.via != null) Tag(r.via, c.textDim) else Text("—", style = Theme.t.body, color = c.textFaint) }
        Box(cell(5)) { LoginResultTag(r) }
        Box(Modifier.width(KnownWidth), contentAlignment = Alignment.CenterEnd) { if (r.canTrust) KnownButton("معروف", busy, onKnown) }
    }
}

/** عنوان دخل فعلاً ولم يُحفظ بعد مع العناوين المعروفة */
private val DeviceLogin.canTrust: Boolean get() = address != null && ok && !known

@Composable
private fun LoginResultTag(r: DeviceLogin) {
    val c = Theme.c
    when {
        !r.ok -> Tag("فشل · ${Fmt.int(r.attempts)}", c.warning)
        r.strange && !r.known -> Tag("غير معتاد", c.danger)
        r.strange -> Tag("أصبح معروفاً", c.textDim)
        else -> Tag("معروف", c.success)
    }
}

@Composable
private fun KnownButton(text: String, busy: Boolean, onClick: () -> Unit) {
    val color = if (busy) Theme.c.textFaint else Theme.c.primary
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(color.copy(alpha = 0.12f))
            .pressable(enabled = !busy, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.ShieldCheck, null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, style = Theme.t.label, color = color, maxLines = 1)
    }
}

/** الدخول على الهاتف: المستخدم والنتيجة، ثم الجهاز، ثم العنوان والوقت */
@Composable
private fun LoginCard(r: DeviceLogin, busy: Boolean, onKnown: () -> Unit) {
    val c = Theme.c
    val (icon, tint) = when {
        !r.ok -> Lucide.Ban to c.warning
        r.strange && !r.known -> Lucide.ShieldAlert to c.danger
        else -> Lucide.LogIn to c.success
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        IconOrb(icon, tint, size = 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.user, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp))
                LoginResultTag(r)
            }
            Text(listOfNotNull(r.router, r.via?.let { Fmt.ltr(it) }).dots(), style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.address?.let { Fmt.ltr(it) } ?: "—", style = Theme.t.body, color = if (r.address == null) c.textFaint else c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp))
                Text(Fmt.stamp(r.at), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
            }
            if (r.canTrust) {
                Spacer(Modifier.height(5.dp))
                KnownButton("إضافة إلى المعروفة", busy, onKnown)
            }
        }
    }
}

/** اختيار جهاز MikroTik لعرض دخوله فقط */
@Composable
private fun RouterMenu(d: DeviceLoginsPage, router: Long?, onRouter: (Long?) -> Unit) {
    val c = Theme.c
    var open by remember { mutableStateOf(false) }
    val name = d.routers.firstOrNull { it.id == router }?.name ?: "كل الأجهزة"
    Box {
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (router != null) c.primary.copy(alpha = 0.12f) else c.surfaceHigh)
                .pressable { open = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Router, null, tint = if (router != null) c.primary else c.textFaint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(name, style = Theme.t.label, color = if (router != null) c.primary else c.textDim, maxLines = 1)
            Spacer(Modifier.width(4.dp))
            Icon(Lucide.ChevronDown, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
        }
        DropdownMenu(open, { open = false }, shape = RoundedCornerShape(16.dp), containerColor = c.surfaceHigh, border = BorderStroke(1.dp, c.stroke)) {
            (listOf<Pair<Long?, String>>(null to "كل الأجهزة") + d.routers.map { it.id to it.name }).forEach { (id, label) ->
                DropdownMenuItem(
                    text = { Text(label, style = Theme.t.body, color = if (id == router) c.primary else c.text) },
                    onClick = { open = false; onRouter(id) },
                    trailingIcon = if (id == router) ({ Icon(Lucide.Check, null, tint = c.primary, modifier = Modifier.size(16.dp)) }) else null,
                )
            }
        }
    }
}

@Composable
private fun KnownPanel(
    known: List<KnownAddress>,
    err: (String) -> String?,
    busy: Boolean,
    onDelete: (KnownAddress) -> Unit,
    onAdd: (String, String, () -> Unit) -> Unit,
) {
    val c = Theme.c
    var address by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    Panel(Lucide.ShieldCheck, "العناوين المعروفة") {
        Field(address, { address = it.take(64) }, "العنوان", ltr = true, error = err("address"), placeholder = "192.168.88.0/24")
        Spacer(Modifier.height(10.dp))
        Field(note, { note = it.take(120) }, "ملاحظة")
        Spacer(Modifier.height(12.dp))
        Button(
            "إضافة", { onAdd(address, note) { address = ""; note = "" } }, Modifier.fillMaxWidth(),
            icon = Lucide.Plus, loading = busy, enabled = address.isNotBlank(), height = 48.dp,
        )
        Spacer(Modifier.height(14.dp))
        if (known.isEmpty()) {
            Text("لا توجد عناوين معروفة", style = Theme.t.body, color = c.textFaint)
        } else {
            known.forEachIndexed { i, k ->
                if (i > 0) Hairline()
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Fmt.ltr(k.address), style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        k.note?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    }
                    RoundIcon(Lucide.Trash2, { onDelete(k) }, tint = c.textDim, size = 34.dp, label = "حذف")
                }
            }
        }
    }
}

@Composable
private fun LoginWatchSheet(st: LoginsSettings, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    var on by remember { mutableStateOf(st.enabled) }
    var fails by remember { mutableStateOf(st.failLimit.toString()) }
    var sms by remember { mutableStateOf(st.sms) }
    Sheet("تنبيه الدخول الغريب", onDismiss = onDismiss) {
        ToggleRow("قراءة سجل أجهزة MikroTik والتنبيه", on, { on = it }, icon = Lucide.ShieldAlert)
        Spacer(Modifier.height(12.dp))
        Field(
            fails, { v -> fails = v.filter { it.isDigit() }.take(3) }, "التنبيه عند محاولات فاشلة من عنوان واحد (محاولات)",
            ltr = true, error = run.err("fail_limit"),
        )
        Spacer(Modifier.height(12.dp))
        ToggleRow("رسالة نصية لأرقام التنبيه الفوري", sms, { sms = it }, icon = Lucide.MessageSquare)
        if (!st.smsReady) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.clip(RoundedCornerShape(10.dp)).pressable { onDismiss(); nav.navigate(OutageSettingsR) }) {
                Tag("لا أرقام للتنبيه الفوري", c.warning, icon = Lucide.TriangleAlert)
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            "حفظ", {
                run.run(onDone = { onSaved() }) {
                    app.repo.deviceLoginsSettings(mapOf("enabled" to on, "fail_limit" to fails.trim(), "sms" to sms))
                }
            },
            Modifier.fillMaxWidth(), icon = Lucide.Check, loading = run.busy != null,
        )
    }
}
