package com.madixnexus.android.ui.screens.hotspot

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Picked
import com.madixnexus.android.core.dots
import com.madixnexus.android.core.net.Upload
import com.madixnexus.android.data.AdsData
import com.madixnexus.android.data.HsAd
import com.madixnexus.android.data.PageAds
import com.madixnexus.android.data.body
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.ImagePick
import com.madixnexus.android.ui.components.InfoRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.MiniAction
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Runner
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.AdFormR
import com.madixnexus.android.ui.nav.LoginPageR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.screens.network.CopyCode
import com.madixnexus.android.ui.screens.network.Figures
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

// ---------------------------------------------------------------------
// إعلانات صفحة Hot Spot: عروض الشبكة ومحلات المنطقة على صفحة الدخول
// ---------------------------------------------------------------------

/** حد صورة الإعلان على الخادم */
private const val AdImageMax = 2 * 1024 * 1024

internal fun adStateColor(c: Palette, state: String): Color = when (state) {
    "active" -> c.success
    "scheduled" -> c.info
    "off" -> c.warning
    else -> c.textFaint
}

@Composable
fun HotspotAdsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val (state, loader) = rememberLoader("hotspot-ads") { app.repo.ads() }
    val load by state
    var delete by remember { mutableStateOf<HsAd?>(null) }
    var order by rememberSaveable { mutableStateOf(false) }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        "إعلانات الصفحة",
        subtitle = load.data?.let { d -> if (d.items.isEmpty()) null else "${Fmt.int(d.items.count { it.state == "active" })} يُعرض الآن من ${Fmt.int(d.items.size)}" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if ((load.data?.items?.size ?: 0) > 1) RoundIcon(Lucide.ArrowUpDown, { order = true }) },
        bottomBar = if (load.data != null) ({
            ActionBar { Button("إعلان جديد", { nav.navigate(AdFormR()) }, Modifier.weight(1f), icon = Lucide.Plus) }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 120.dp) { d ->
            item(key = "figures") { AdFigures(d.items) }
            if (d.items.isEmpty()) item(key = "empty") { EmptyState(Lucide.Megaphone, "لا توجد إعلانات بعد") }
            items(d.items, key = { it.id }) { a ->
                AdCard(
                    a, run,
                    onOpen = { nav.navigate(AdFormR(a.id)) },
                    onToggle = { run.run(key = "toggle:${a.id}", onDone = { loader.refresh(silent = true) }) { app.repo.adToggle(a.id) } },
                    onDelete = { delete = a },
                )
            }
            item(key = "page") { PageAdsPanel(d.pageAds, d.can.page) { nav.navigate(LoginPageR) } }
            item(key = "interval") {
                IntervalPanel(d.interval, run) { seconds ->
                    run.run(key = "interval", onDone = { loader.patch { it.copy(interval = seconds) } }) { app.repo.adsInterval(seconds) }
                }
            }
        }
    }

    delete?.let { a ->
        Confirm("حذف الإعلان؟", a.title, "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { delete = null }) {
            delete = null
            run.run(key = "del:${a.id}", onDone = { loader.patch { d -> d.copy(items = d.items.filterNot { it.id == a.id }) } }) { app.repo.adDelete(a.id) }
        }
    }
    val data = load.data
    if (order && data != null) {
        OrderSheet(data, run, onDismiss = { order = false }) { ids ->
            run.run(key = "order", onDone = { order = false; loader.refresh(silent = true) }) { app.repo.adsOrder(ids) }
        }
    }
}

@Composable
private fun AdFigures(items: List<HsAd>) {
    val c = Theme.c
    val views = items.sumOf { it.views }
    val clicks = items.sumOf { it.clicks }
    Column {
        Figures(
            Triple(Fmt.int(items.count { it.state == "active" }), "يُعرض الآن", c.success),
            Triple(Fmt.int(views), "مرات الظهور", c.info),
            Triple(Fmt.int(clicks), "الضغطات", c.violet),
        )
        val scheduled = items.count { it.state == "scheduled" }
        val expired = items.count { it.state == "expired" }
        val off = items.count { it.state == "off" }
        if (scheduled + expired + off > 0 || views > 0) {
            Spacer(Modifier.height(10.dp))
            Chips {
                if (views > 0) Tag("نسبة الضغط ${Fmt.one(clicks * 100.0 / views)}%", c.violet, icon = Lucide.MousePointer2)
                if (scheduled > 0) Tag("مجدول ${Fmt.int(scheduled)}", c.info)
                if (off > 0) Tag("موقوف ${Fmt.int(off)}", c.warning)
                if (expired > 0) Tag("انتهت مدته ${Fmt.int(expired)}", c.textFaint)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdCard(a: HsAd, run: Runner, onOpen: () -> Unit, onToggle: () -> Unit, onDelete: () -> Unit) {
    val c = Theme.c
    val tint = adStateColor(c, a.state)
    Glass(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.width(88.dp).height(62.dp).clip(RoundedCornerShape(14.dp)).background(c.violet.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                if (a.image != null) AsyncImage(a.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Lucide.Megaphone, null, tint = c.violet, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.title, style = Theme.t.bodyStrong, color = if (a.active) c.text else c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Tag(a.stateLabel.ifBlank { a.state }, tint)
                val sub = listOf(a.advertiser, a.body).filter { it.isNotBlank() }.dots()
                if (sub.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(sub, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Meta(
                Lucide.CalendarDays,
                when {
                    a.startsOn != null && a.endsOn != null -> "${Fmt.date(a.startsOn)} — ${Fmt.date(a.endsOn)}"
                    a.endsOn != null -> "حتى ${Fmt.date(a.endsOn)}"
                    a.startsOn != null -> "من ${Fmt.date(a.startsOn)}"
                    else -> "بلا مدة محددة"
                },
            )
            Meta(Lucide.Router, a.routerNames.joinToString("، ").ifBlank { "كل أجهزة MikroTik" })
            if (a.phone.isNotBlank()) Meta(Lucide.Phone, a.phone, ltr = true)
            Meta(Lucide.Eye, Fmt.int(a.views))
            Meta(Lucide.MousePointer2, Fmt.int(a.clicks))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
            MiniAction(if (a.active) Lucide.Pause else Lucide.Play, if (a.active) "إيقاف" else "تشغيل", if (a.active) c.warning else c.success, enabled = run.busy == null, onClick = onToggle)
            MiniAction(Lucide.Pencil, "تعديل", c.primary, onClick = onOpen)
            MiniAction(Lucide.Trash2, "حذف", c.danger, enabled = run.busy == null, onClick = onDelete)
        }
    }
}

@Composable
private fun Meta(icon: ImageVector, text: String, ltr: Boolean = false) {
    val c = Theme.c
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = Theme.t.caption.let { if (ltr) it.copy(textDirection = TextDirection.Ltr) else it }, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PageAdsPanel(p: PageAds, canPage: Boolean, onPage: () -> Unit) {
    val c = Theme.c
    Panel(Lucide.FileCode2, "على صفحة الدخول", trailing = if (canPage) ({ ActionChip("صفحة الدخول", Lucide.LayoutTemplate, onPage) }) else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الصفحة الجاهزة", style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
            Tag(if (p.ready) "تظهر" else "مخفية", if (p.ready) c.success else c.textFaint)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("صفحتي", style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
            when (p.custom) {
                null -> Text("—", style = Theme.t.body, color = c.textFaint)
                true -> Tag("تظهر", c.success)
                false -> Tag("مخفية", c.textFaint)
            }
        }
        Spacer(Modifier.height(14.dp))
        CopyCode("صفحة مكتوبة يدوياً", "<div id=\"sn-ads\"></div>", maxHeight = 60)
    }
}

@Composable
private fun IntervalPanel(interval: Int, run: Runner, onSave: (Int) -> Unit) {
    val c = Theme.c
    var value by rememberSaveable(interval) { mutableStateOf(interval.toString()) }
    val n = value.toIntOrNull()
    Panel(Lucide.Timer, "مدة عرض كل إعلان") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Field(
                value, { v -> value = v.filter { it.isDigit() }.take(2) }, "المدة", Modifier.weight(1f), keyboard = KeyboardType.Number, ltr = true,
                error = run.err("interval"), trailing = { Text("ثانية", style = Theme.t.label, color = c.textDim) },
            )
            Spacer(Modifier.width(10.dp))
            Button(
                "حفظ", { n?.let(onSave) }, icon = Lucide.Save, loading = run.isBusy("interval"),
                enabled = n != null && n in 3..60 && n != interval && run.busy == null,
            )
        }
    }
}

/** إعادة ترتيب الإعلانات بالأسهم: الأول يظهر أولاً */
@Composable
private fun OrderSheet(d: AdsData, run: Runner, onDismiss: () -> Unit, onSave: (List<Long>) -> Unit) {
    val c = Theme.c
    var list by remember { mutableStateOf(d.items) }
    Sheet("ترتيب الإعلانات", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            list.forEachIndexed { i, a ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(Fmt.int(i + 1), style = Theme.t.label, color = c.textFaint, modifier = Modifier.width(22.dp))
                    Text(a.title, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    MiniAction(Lucide.ArrowUp, "أعلى", c.primary, enabled = i > 0) {
                        list = list.toMutableList().also { it.add(i - 1, it.removeAt(i)) }
                    }
                    Spacer(Modifier.width(6.dp))
                    MiniAction(Lucide.ArrowDown, "أسفل", c.primary, enabled = i < list.lastIndex) {
                        list = list.toMutableList().also { it.add(i + 1, it.removeAt(i)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            "حفظ الترتيب", { onSave(list.map { it.id }) }, Modifier.fillMaxWidth(), icon = Lucide.Save,
            loading = run.isBusy("order"), enabled = list.map { it.id } != d.items.map { it.id },
        )
    }
}

// نموذج الإعلان ----------------------------------------------------------

class AdFormModel : ViewModel() {
    var ready by mutableStateOf(false)
    var title by mutableStateOf("")
    var advertiser by mutableStateOf("")
    var body by mutableStateOf("")
    var phone by mutableStateOf("")
    var link by mutableStateOf("")
    var startsOn by mutableStateOf("")
    var endsOn by mutableStateOf("")
    var sort by mutableStateOf("0")
    var active by mutableStateOf(true)
    var selected by mutableStateOf(false)
    var routers by mutableStateOf(emptySet<Long>())
    var image by mutableStateOf<Upload?>(null)
    var removeImage by mutableStateOf(false)

    fun fill(a: HsAd) {
        title = a.title
        advertiser = a.advertiser
        body = a.body
        phone = a.phone
        link = a.link
        startsOn = a.startsOn.orEmpty()
        endsOn = a.endsOn.orEmpty()
        sort = a.sort.toString()
        active = a.active
        selected = a.routers.isNotEmpty()
        routers = a.routers.toSet()
    }

    fun body(): Map<String, Any?> = buildMap {
        put("title", title.trim())
        put("advertiser", advertiser.trim())
        put("body", body.trim())
        put("phone", phone.trim())
        put("link", link.trim())
        put("starts_on", startsOn)
        put("ends_on", endsOn)
        put("sort", sort.trim().ifBlank { "0" })
        put("is_active", active)
        put("router_scope", if (selected) "selected" else "all")
        if (selected) put("routers", routers.toList())
        if (removeImage && image == null) put("remove_image", "1")
    }
}

@Composable
fun AdFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val context = LocalContext.current
    val run = rememberRunner()
    val vm: AdFormModel = viewModel(key = "ad-form:$id")
    val (state, loader) = rememberLoader("ad-form:$id") { app.repo.adForm(id) }
    val load by state

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        if (id != null) vm.fill(d.ad)
    }

    Screen(
        if (id == null) "إعلان جديد" else "تعديل إعلان",
        subtitle = load.data?.ad?.title?.takeIf { id != null && it.isNotBlank() },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (load.data != null) ({
            ActionBar {
                Button(
                    if (id == null) "إضافة الإعلان" else "حفظ", {
                        run.run(key = "save", onDone = { app.changed(); nav.popBackStack() }) { app.repo.adSave(id, vm.body(), vm.image) }
                    },
                    Modifier.weight(1f), icon = if (id == null) Lucide.Plus else Lucide.Save, loading = run.isBusy("save"),
                    enabled = vm.title.isNotBlank() && run.busy == null && (!vm.selected || vm.routers.isNotEmpty()),
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 160.dp) { d ->
            item(key = "preview") { AdPreview(vm, d.ad.image.takeIf { !vm.removeImage }) }
            item(key = "ad") {
                Panel(Lucide.Megaphone, "الإعلان") {
                    Field(vm.title, { vm.title = it.take(120) }, "العنوان", icon = Lucide.Type, error = run.err("title"))
                    Spacer(Modifier.height(10.dp))
                    Field(vm.advertiser, { vm.advertiser = it.take(120) }, "المعلن", icon = Lucide.Store, error = run.err("advertiser"))
                    Spacer(Modifier.height(10.dp))
                    Field(vm.body, { vm.body = it.take(500) }, "النص", singleLine = false, minLines = 3, error = run.err("body"))
                    Spacer(Modifier.height(10.dp))
                    Field(vm.phone, { vm.phone = it.take(30) }, "رقم التواصل", icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = run.err("phone"))
                    Spacer(Modifier.height(10.dp))
                    Field(vm.link, { vm.link = it.take(255) }, "الرابط", icon = Lucide.Link, keyboard = KeyboardType.Uri, ltr = true, error = run.err("link"))
                    Spacer(Modifier.height(12.dp))
                    ImagePick(
                        "الصورة", d.ad.image, vm.image, vm.removeImage,
                        onPick = { uri ->
                            run.fetch(key = "pick", block = { Picked.image(context, uri, "image", edge = 1200, max = AdImageMax) }) { vm.image = it; vm.removeImage = false }
                        },
                        onRemove = { if (vm.image != null) vm.image = null else vm.removeImage = true },
                        height = 150.dp, fill = true, busy = run.isBusy("pick"), note = "PNG · JPG · WEBP", error = run.err("image"),
                    )
                }
            }
            item(key = "period") {
                Panel(Lucide.CalendarDays, "مدة العرض") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DateField(vm.startsOn, { vm.startsOn = it }, "من تاريخ", Modifier.weight(1f), clearable = true, error = run.err("starts_on"))
                        DateField(vm.endsOn, { vm.endsOn = it }, "إلى تاريخ", Modifier.weight(1f), clearable = true, error = run.err("ends_on"))
                    }
                    Spacer(Modifier.height(10.dp))
                    Field(
                        vm.sort, { v -> vm.sort = v.filterIndexed { i, ch -> ch.isDigit() || (i == 0 && ch == '-') }.take(5) }, "الترتيب",
                        icon = Lucide.ArrowUpDown, keyboard = KeyboardType.Number, ltr = true, error = run.err("sort"),
                    )
                }
            }
            item(key = "scope") {
                Panel(Lucide.Settings, "الإعدادات") {
                    ToggleRow("الإعلان مفعّل", vm.active, { vm.active = it }, icon = Lucide.Megaphone)
                    Spacer(Modifier.height(12.dp))
                    ChoiceRow(null, listOf(false, true), vm.selected, { if (it) "أجهزة MikroTik محددة" else "كل أجهزة MikroTik" }, { vm.selected = it })
                    AnimatedVisibility(vm.selected) {
                        Column(Modifier.padding(top = 8.dp)) {
                            if (d.routers.isEmpty()) Text("لا توجد أجهزة MikroTik", style = Theme.t.body, color = c.textDim)
                            d.routers.forEach { r ->
                                CheckRow(r.name, r.id in vm.routers, { vm.routers = if (r.id in vm.routers) vm.routers - r.id else vm.routers + r.id })
                            }
                        }
                    }
                    run.err("routers")?.let { ErrLine(it) }
                }
            }
            if (id != null) item(key = "stats") {
                Panel(Lucide.Eye, "الأداء") {
                    InfoRow("مرات الظهور", Fmt.int(d.ad.views))
                    InfoRow("الضغطات", Fmt.int(d.ad.clicks))
                    if (d.ad.views > 0) InfoRow("نسبة الضغط", "${Fmt.one(d.ad.clicks * 100.0 / d.ad.views)}%")
                }
            }
        }
    }
}

/** معاينة حيّة للإعلان كما يظهر على صفحة الدخول */
@Composable
private fun AdPreview(vm: AdFormModel, remote: String?) {
    val c = Theme.c
    val local = remember(vm.image) { vm.image?.let { runCatching { BitmapFactory.decodeByteArray(it.bytes, 0, it.bytes.size)?.asImageBitmap() }.getOrNull() } }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(c.violet.copy(alpha = 0.16f), c.primary.copy(alpha = 0.10f))))
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface)) {
            when {
                local != null -> Image(local, null, Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentScale = ContentScale.Crop)
                remote != null -> AsyncImage(remote, null, Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentScale = ContentScale.Crop)
            }
            Column(Modifier.padding(16.dp)) {
                if (vm.advertiser.isNotBlank()) Text(vm.advertiser, style = Theme.t.label, color = c.violet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(vm.title.ifBlank { "عنوان الإعلان" }, style = Theme.t.heading, color = if (vm.title.isBlank()) c.textFaint else c.text)
                if (vm.body.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(vm.body, style = Theme.t.body, color = c.textDim)
                }
                if (vm.phone.isNotBlank() || vm.link.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (vm.phone.isNotBlank()) PreviewButton(Lucide.Phone, "اتصال", c.primary, solid = true)
                        if (vm.link.isNotBlank()) PreviewButton(Lucide.ExternalLink, "التفاصيل", c.primary, solid = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewButton(icon: ImageVector, text: String, color: Color, solid: Boolean) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (solid) color else color.copy(alpha = 0.12f)).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (solid) Color.White else color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = Theme.t.label, color = if (solid) Color.White else color)
    }
}
