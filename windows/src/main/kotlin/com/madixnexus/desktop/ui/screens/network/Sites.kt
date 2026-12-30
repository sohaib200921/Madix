package com.madixnexus.desktop.ui.screens.network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.long
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.data.KeyLabel
import com.madixnexus.desktop.data.SiteLink
import com.madixnexus.desktop.data.SiteRow
import com.madixnexus.desktop.data.SitesList
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Figures
import com.madixnexus.desktop.ui.components.FilterChips
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Grid
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.InfoRow
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocationFields
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.StatTile
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.cells
import com.madixnexus.desktop.ui.components.coord
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.rememberCopy
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.components.sideScroll
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.InventoryUnitR
import com.madixnexus.desktop.ui.nav.MapR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.SiteFormR
import com.madixnexus.desktop.ui.nav.SiteR
import com.madixnexus.desktop.ui.nav.SubscriberR
import com.madixnexus.desktop.ui.nav.TaskFormR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

// ---------------------------------------------------------------------
// الأبراج والمواقع
// ---------------------------------------------------------------------

internal fun siteIcon(type: String): ImageVector = when (type) {
    "tower" -> Lucide.RadioTower
    "station" -> Lucide.SatelliteDish
    "office" -> Lucide.Building2
    "box" -> Lucide.Archive
    else -> Lucide.MapPin
}

@Composable
private fun siteTint(type: String): Color {
    val c = Theme.c
    return when (type) {
        "tower" -> c.primary
        "station" -> c.violet
        "office" -> c.info
        "box" -> c.warning
        else -> c.accent
    }
}

private fun label(list: List<KeyLabel>, key: String): String = list.firstOrNull { it.key == key }?.label ?: key

@Composable
fun SitesScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val (state, loader) = rememberLoader("sites") { app.repo.sites() }
    val load by state
    var q by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("all") }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        "الأبراج والمواقع", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            RoundIcon(Lucide.Map, { nav.navigate(MapR()) }, label = "الخريطة")
            if (load.data?.canManage == true) RoundIcon(Lucide.Plus, { nav.navigate(SiteFormR()) }, tint = c.primary, label = "إضافة")
        },
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 110.dp) { d ->
            item(key = "figures") {
                Figures(
                    Triple(Fmt.int(d.items.size), "موقع", c.primary),
                    Triple(Fmt.int(d.items.sumOf { it.routers }), "جهاز MikroTik", c.success),
                    Triple(Fmt.int(d.items.sumOf { it.subscribers }), "مشترك", c.accent),
                )
            }
            if (d.items.size > 4) item(key = "search") { SearchBox(q, { q = it }) }
            val present = d.types.filter { t -> d.items.any { it.type == t.key } }
            if (present.size > 1) item(key = "types") {
                FilterChips(
                    listOf("all" to "الكل") + present.map { it.key to it.label }, type, { type = it },
                    counts = mapOf("all" to d.items.size) + present.associate { t -> t.key to d.items.count { it.type == t.key } },
                )
            }
            val rows = d.items.distinctBy { it.id }.filter { (type == "all" || it.type == type) && matches(q, it.name, it.address, it.area) }
            if (rows.isEmpty()) item(key = "empty") { EmptyState(Lucide.RadioTower, if (d.items.isEmpty()) "لا توجد مواقع" else "لا توجد نتائج") }
            cells(rows, key = { "s${it.id}" }) { s -> SiteCard(s, label(d.types, s.type)) { nav.navigate(SiteR(s.id)) } }
        }
    }
}

@Composable
private fun SiteCard(s: SiteRow, typeLabel: String, onClick: () -> Unit) {
    val c = Theme.c
    val tint = siteTint(s.type)
    LiveRow(
        s.name, siteIcon(s.type), tint, mono = false,
        subtitle = listOfNotNull(s.area, s.address).dots().ifBlank { null },
        onClick = onClick,
        tags = {
            Tag(typeLabel, tint)
            if (s.routers > 0) Tag("${Fmt.int(s.routers)} جهاز", c.success, icon = Lucide.Router)
            if (s.subscribers > 0) Tag("${Fmt.int(s.subscribers)} مشترك", c.accent, icon = Lucide.Users)
            if (s.units > 0) Tag("${Fmt.int(s.units)} قطعة", c.info, icon = Lucide.Box)
            if (s.links > 0) Tag("${Fmt.int(s.links)} رابط", c.violet, icon = Lucide.Waypoints)
            s.height?.let { Tag("$it م", c.textDim, icon = Lucide.Ruler) }
            if (s.lat == null || s.lng == null) Tag("بلا إحداثيات", c.warning, icon = Lucide.MapPin)
        },
    )
}

// ---------------------------------------------------------------------
// تفاصيل موقع: الأجهزة، الروابط، المشتركون، والقطع المركّبة
// ---------------------------------------------------------------------

@Composable
fun SiteScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val copy = rememberCopy()
    val context = LocalContext.current
    val (state, loader) = rememberLoader("site:$id") { app.repo.site(id) }
    val load by state
    var delete by remember { mutableStateOf(false) }
    var addLink by remember { mutableStateOf(false) }
    var removeLink by remember { mutableStateOf<SiteLink?>(null) }
    RefreshOnReturn { loader.refresh(silent = true) }

    val d0 = load.data
    Screen(
        d0?.site?.name ?: "الموقع",
        subtitle = d0?.let { d -> listOfNotNull(label(d.types, d.site.type), d.site.area).dots() },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (d0?.canManage == true) RoundIcon(Lucide.Pencil, { nav.navigate(SiteFormR(id)) }, label = "تعديل") },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 130.dp) { d ->
            val site = d.site
            item(key = "hero") {
                val tint = siteTint(site.type)
                Glass(Modifier.fillMaxWidth(), tint = tint) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconOrb(siteIcon(site.type), tint, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(site.name, style = Theme.t.title, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(label(d.types, site.type), site.area).dots(), style = Theme.t.caption, color = c.textDim)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    site.height?.let { InfoRow("الارتفاع", "$it م") }
                    site.address?.let { InfoRow("العنوان", it) }
                    val lat = site.lat
                    val lng = site.lng
                    if (lat != null && lng != null) {
                        InfoRow("الإحداثيات", Fmt.ltr("${coord(lat)}, ${coord(lng)}"), mono = true, onClick = { copy("${coord(lat)},${coord(lng)}") })
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.sideScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (s.has("map")) ActionChip("الخريطة", Lucide.Map, { nav.navigate(MapR("site:$id")) }, tint = c.accent)
                            ActionChip("الاتجاهات", Lucide.ExternalLink, { Launch.map(context, lat, lng, site.name) }, tint = c.info)
                            if (s.can("maintenance.manage") && s.has("maintenance")) ActionChip("مهمة صيانة", Lucide.Wrench, { nav.navigate(TaskFormR(site = id)) }, tint = c.violet)
                        }
                    } else if (s.can("maintenance.manage") && s.has("maintenance")) {
                        Spacer(Modifier.height(4.dp))
                        ActionChip("مهمة صيانة", Lucide.Wrench, { nav.navigate(TaskFormR(site = id)) }, tint = c.violet)
                    }
                    site.notes?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(it, style = Theme.t.body, color = c.textDim)
                    }
                }
            }
            item(key = "stats") {
                Grid(
                    listOf(
                        Triple(Lucide.Router, "أجهزة MikroTik", site.routers to c.success),
                        Triple(Lucide.Users, "المشتركون", site.subscribers to c.accent),
                        Triple(Lucide.Box, "القطع المركّبة", site.units to c.info),
                        Triple(Lucide.Waypoints, "الروابط", site.links to c.violet),
                    ),
                    even = true,
                ) { (icon, text, v), m -> StatTile(icon, text, Fmt.int(v.first), v.second, m) }
            }
            if (d.routers.isNotEmpty()) {
                item(key = "routers-title") { SectionTitle("أجهزة MikroTik") }
                d.routers.distinctBy { it.id }.forEach { r ->
                    item(key = "r${r.id}") {
                        val st = Status.router(c, r.status)
                        LiveRow(
                            r.name, Lucide.Router, if (r.active) st.color else c.textFaint, mono = false, dim = !r.active,
                            subtitle = r.host.ifBlank { null },
                            onClick = { nav.navigate(RouterR(r.id)) },
                            tags = {
                                if (r.active) Tag(st.label, st.color) else Tag("معطّل", c.textDim, icon = Lucide.Power)
                                if (r.users > 0) Tag("${Fmt.int(r.users)} متصل", c.primary, icon = Lucide.Users)
                            },
                        )
                    }
                }
            }
            item(key = "links-title") {
                SectionTitle("الروابط") {
                    if (d.canManage && d.sites.size > 1) ActionChip("إضافة رابط", Lucide.Plus, { addLink = true })
                }
            }
            if (d.links.isEmpty()) item(key = "links-empty") { EmptyState(Lucide.Waypoints, "لا توجد روابط") }
            d.links.distinctBy { it.id }.forEach { l ->
                item(key = "l${l.id}") {
                    LiveRow(
                        l.other, Lucide.Waypoints, linkTint(l.type), mono = false,
                        subtitle = l.label,
                        onClick = { nav.navigate(SiteR(l.otherId)) },
                        actions = if (d.canManage) ({ MiniAction(Lucide.Trash2, "حذف", c.danger) { removeLink = l } }) else null,
                        tags = {
                            Tag(label(d.linkTypes, l.type), linkTint(l.type), icon = linkIcon(l.type))
                            l.capacity?.takeIf { it.isNotBlank() }?.let { Tag(Fmt.iso(it), c.accent, icon = Lucide.Gauge) }
                        },
                    )
                }
            }
            if (d.subscribers.isNotEmpty()) {
                item(key = "subs-title") { SectionTitle("المشتركون (${Fmt.int(d.subscribers.size)})") }
                d.subscribers.distinctBy { it.id }.forEach { x ->
                    item(key = "x${x.id}") {
                        val st = Status.subscriber(c, x.status)
                        LiveRow(
                            x.name, Lucide.User, st.color, mono = false,
                            subtitle = listOfNotNull(x.phone, x.plan.ifBlank { null }).dots(),
                            onClick = { nav.navigate(SubscriberR(x.id)) },
                            tags = {
                                Tag(st.label, st.color)
                                x.expiresAt?.let { Tag(Fmt.date(it), c.textDim, icon = Lucide.CalendarClock) }
                            },
                        )
                    }
                }
            }
            if (d.units.isNotEmpty()) {
                item(key = "units-title") { SectionTitle("القطع المركّبة") }
                d.units.distinctBy { it.id }.forEach { u ->
                    item(key = "u${u.id}") {
                        LiveRow(
                            u.item, Lucide.Box, c.info, mono = false,
                            subtitle = listOfNotNull(u.serial, u.mac).dots(),
                            onClick = { nav.navigate(InventoryUnitR(u.id)) },
                        )
                    }
                }
            }
            if (d.canManage) item(key = "danger") {
                Glass(Modifier.fillMaxWidth(), tint = c.danger) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("حذف الموقع", style = Theme.t.heading, color = c.text)
                            Text(site.name, style = Theme.t.caption, color = c.textDim)
                        }
                        Button("حذف", { delete = true }, icon = Lucide.Trash2, tone = Tone.Danger, height = 44.dp, enabled = run.busy == null)
                    }
                }
            }
        }
    }

    if (delete) {
        Confirm("حذف الموقع ${Fmt.iso(d0?.site?.name.orEmpty())}؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { delete = false }) {
            delete = false
            run.run("delete", onDone = { app.changed(); nav.popBackStack() }) { app.repo.siteDelete(id) }
        }
    }
    removeLink?.let { l ->
        Confirm("حذف الرابط مع ${Fmt.iso(l.other)}؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { removeLink = null }) {
            removeLink = null
            run.run("unlink", onDone = { app.changed(); loader.refresh(silent = true) }) { app.repo.siteLinkDelete(l.id) }
        }
    }
    if (addLink && d0 != null) AddLinkSheet(id, d0.sites.filter { it.id != id && d0.links.none { l -> l.otherId == it.id } }, d0.linkTypes, { addLink = false }) {
        addLink = false
        app.changed()
        loader.refresh(silent = true)
    }
}

@Composable
private fun linkTint(type: String): Color {
    val c = Theme.c
    return when (type) {
        "wireless" -> c.accent
        "fiber" -> c.success
        "cable" -> c.warning
        else -> c.textDim
    }
}

private fun linkIcon(type: String): ImageVector = when (type) {
    "wireless" -> Lucide.Radio
    "fiber" -> Lucide.Zap
    "cable" -> Lucide.Cable
    else -> Lucide.Link2
}

@Composable
private fun AddLinkSheet(siteId: Long, sites: List<IdName>, types: List<KeyLabel>, onDismiss: () -> Unit, onDone: () -> Unit) {
    val app = LocalApp.current
    val run = rememberRunner()
    var other by remember { mutableStateOf<IdName?>(null) }
    var type by remember { mutableStateOf(types.firstOrNull()) }
    var capacity by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    Sheet("إضافة رابط", onDismiss) {
        Picker("الموقع الآخر", sites, other, IdName::name, { other = it }, icon = Lucide.RadioTower, error = run.err("site_b"))
        Spacer(Modifier.height(12.dp))
        if (types.isNotEmpty()) {
            ChoiceRow("نوع الرابط", types, type, KeyLabel::label, { type = it })
            Spacer(Modifier.height(12.dp))
        }
        Field(capacity, { capacity = it.take(40) }, "السعة", icon = Lucide.Gauge, error = run.err("capacity"))
        Spacer(Modifier.height(12.dp))
        Field(text, { text = it.take(120) }, "الوصف", icon = Lucide.FileText, error = run.err("label"))
        Spacer(Modifier.height(16.dp))
        Button("إضافة", {
            val body = mapOf("site_a" to siteId, "site_b" to other?.id, "type" to type?.key, "capacity" to capacity.trim(), "label" to text.trim())
            run.run("add", onDone = { onDone() }) { app.repo.siteLinkAdd(body) }
        }, Modifier.fillMaxWidth(), icon = Lucide.Plus, loading = run.isBusy("add"), enabled = other != null && type != null)
    }
}

// ---------------------------------------------------------------------
// إضافة موقع وتعديله
// ---------------------------------------------------------------------

class SiteFormModel : ViewModel() {
    var ready by mutableStateOf(false)
    var name by mutableStateOf("")
    var type by mutableStateOf("tower")
    var areaId by mutableStateOf<Long?>(null)
    var height by mutableStateOf("")
    var address by mutableStateOf("")
    var lat by mutableStateOf("")
    var lng by mutableStateOf("")
    var notes by mutableStateOf("")

    fun fill(s: SiteRow) {
        name = s.name
        type = s.type
        areaId = s.areaId
        height = s.height?.toString().orEmpty()
        address = s.address.orEmpty()
        lat = coord(s.lat)
        lng = coord(s.lng)
        notes = s.notes.orEmpty()
    }

    fun body(): Map<String, Any?> = mapOf(
        "name" to name.trim(), "type" to type, "area_id" to areaId, "height_m" to height.toIntOrNull(),
        "address" to address.trim(), "lat" to lat.trim(), "lng" to lng.trim(), "notes" to notes.trim(),
    )
}

private data class SiteFormLoad(val list: SitesList, val site: SiteRow?)

/** [lat] و[lng] مكان اختاره المستخدم على الخريطة، فيعود إليها بعد الحفظ والموقع الجديد مختار */
@Composable
fun SiteFormScreen(id: Long?, lat: String? = null, lng: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val vm: SiteFormModel = viewModel(key = "site-form:$id") { SiteFormModel() }
    val (state, loader) = rememberLoader("site-form:$id") {
        coroutineScope {
            val l = async { app.repo.sites() }
            val s = async { id?.let { app.repo.site(it).site } }
            SiteFormLoad(l.await(), s.await())
        }
    }
    val load by state

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        d.site?.let { vm.fill(it) } ?: run {
            lat?.let { vm.lat = it }
            lng?.let { vm.lng = it }
        }
    }

    fun save() {
        run.run("save", onDone = { r ->
            app.changed()
            val newId = r.newId ?: r.raw.long("id")
            if (lat != null && newId != null) {
                nav.previousBackStackEntry?.savedStateHandle?.set(MAP_PICK, "site:$newId")
                nav.popBackStack()
            } else if (id == null && newId != null) nav.navigate(SiteR(newId)) { popUpTo<SiteFormR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.siteSave(id, vm.body()) }
    }

    Screen(
        if (id == null) "إضافة موقع" else "تعديل الموقع",
        subtitle = load.data?.site?.name,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (load.data != null) ({
            ActionBar {
                Button(
                    if (id == null) "إضافة الموقع" else "حفظ", { save() }, Modifier.weight(1f), icon = if (id == null) Lucide.Plus else Lucide.Save,
                    loading = run.isBusy("save"), enabled = vm.name.isNotBlank() && run.busy == null,
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 150.dp) { d ->
            val types = d.list.types.ifEmpty {
                listOf(KeyLabel("tower", "برج"), KeyLabel("station", "محطة"), KeyLabel("office", "مكتب"), KeyLabel("box", "نقطة توزيع"), KeyLabel("other", "أخرى"))
            }
            item(key = "info") {
                Panel(Lucide.RadioTower, "بيانات الموقع") {
                    Field(vm.name, { vm.name = it.take(120) }, "اسم الموقع", icon = siteIcon(vm.type), error = run.err("name"))
                    Spacer(Modifier.height(12.dp))
                    ChoiceRow("النوع", types, types.firstOrNull { it.key == vm.type }, KeyLabel::label, { vm.type = it.key })
                    run.err("type")?.let { Text(it, style = Theme.t.caption, color = Theme.c.danger) }
                    Spacer(Modifier.height(12.dp))
                    Picker(
                        "المنطقة", d.list.areas, d.list.areas.firstOrNull { it.id == vm.areaId }, IdName::name, { vm.areaId = it.id },
                        icon = Lucide.MapPin, allowNone = "بلا منطقة", onNone = { vm.areaId = null }, error = run.err("area_id"),
                    )
                    Spacer(Modifier.height(12.dp))
                    Field(
                        vm.height, { v -> vm.height = v.filter { it.isDigit() }.take(4) }, "الارتفاع (م)", icon = Lucide.Ruler,
                        keyboard = KeyboardType.Number, ltr = true, error = run.err("height_m"),
                    )
                }
            }
            item(key = "place") {
                Panel(Lucide.MapPin, "الموقع") {
                    Field(vm.address, { vm.address = it.take(255) }, "العنوان", icon = Lucide.House, error = run.err("address"))
                    Spacer(Modifier.height(12.dp))
                    LocationFields(vm.lat, vm.lng, { vm.lat = it }, { vm.lng = it }, error = run.err("lat"))
                }
            }
            item(key = "notes") {
                Panel(Lucide.FileText, "ملاحظات") {
                    Field(vm.notes, { vm.notes = it.take(500) }, "ملاحظات", singleLine = false, minLines = 3, error = run.err("notes"))
                }
            }
        }
    }
}
