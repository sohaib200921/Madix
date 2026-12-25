package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.amountInput
import com.madixnexus.android.core.dots
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.data.CapacityRow
import com.madixnexus.android.data.MetroCapacity
import com.madixnexus.android.data.MetroEvent
import com.madixnexus.android.data.MetroModel
import com.madixnexus.android.data.MetroNode
import com.madixnexus.android.data.MetroScene
import com.madixnexus.android.data.MetroWindow
import com.madixnexus.android.data.Repo
import com.madixnexus.android.data.Simulation
import com.madixnexus.android.ui.Every
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.DateTimeField
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.PickerChip
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileRows
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.AlertsR
import com.madixnexus.android.ui.nav.MapR
import com.madixnexus.android.ui.nav.OutageR
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

// ---------------------------------------------------------------------
// مسارات الشبكة: اتجاه التغذية بين الأبراج وحالتها لحظة بلحظة، مع إعادة الزمن
// لآخر ساعة أو لأي وقت سابق، وتسلسل الأحداث، ومختبر السعة لتجربة التوسعة.
// المنطق نفسه في الموقع (MetroModel)، والأوقات بتوقيت الخادم.
// ---------------------------------------------------------------------

/** ضبط التغذية والسعة لموقع قبل الحفظ */
internal data class ProfileForm(
    val site: Long = 0,
    val revision: Long = 0,
    val gateway: Long? = null,
    val source: Boolean = false,
    val primary: Long = 0,
    val backup: Long = 0,
    val capacity: String = "",
)

class MetroVm(private val repo: Repo) : ViewModel() {
    var data by mutableStateOf<MetroWindow?>(null)
        private set
    var events by mutableStateOf<List<MetroEvent>>(emptyList())
        private set
    /** الجلسات المتصلة كل 30 ثانية على امتداد الساعة */
    var timeline by mutableStateOf<List<Long?>>(emptyList())
        private set
    var instant by mutableLongStateOf(0L)
        private set
    var follow by mutableStateOf(false)
        private set
    var selected by mutableStateOf<Long?>(null)
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var retry: (() -> Unit)? = null
        private set
    var lab by mutableStateOf(false)
        private set
    var capacity by mutableStateOf<MetroCapacity?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    /** وقت العرض التاريخي بصيغة yyyy-MM-dd HH:mm */
    var date by mutableStateOf("")
    /** أبراج ثلاثية الأبعاد بدل المخطط الخفيف */
    var depth by mutableStateOf(false)

    // الضبط
    var editing by mutableStateOf(false)
    internal var form by mutableStateOf(ProfileForm())
    var saving by mutableStateOf(false)
        private set
    var saveError by mutableStateOf<String?>(null)

    // مختبر السعة
    var target by mutableStateOf("")
    var cap by mutableStateOf("")
    var peak by mutableStateOf("")
    var limit by mutableStateOf("85")
    var demand by mutableStateOf("3")
    var added by mutableStateOf("20")

    private var token = 0
    private var player: Job? = null
    private var started = false

    val live: Boolean get() = data?.live == true && follow

    fun start(lab: Boolean) {
        if (started) return
        started = true
        if (lab) openLab() else load()
    }

    private fun fail(message: String, again: () -> Unit) {
        error = message
        retry = again
    }

    fun load(at: String = "", silent: Boolean = false, keep: Long? = null) {
        val rev = ++token
        if (!silent) {
            stop()
            lab = false
            loading = true
            error = null
        }
        viewModelScope.launch {
            try {
                val next = repo.metroWindow(at.ifBlank { null })
                if (rev != token || (silent && (editing || saving))) return@launch
                data = next
                events = MetroModel.events(next)
                timeline = (0..120).map { MetroModel.clients(next, next.start + it * 30L) }
                if (!silent) {
                    if (!editing) date = (at.ifBlank { next.stamp }).replace('T', ' ')
                    selected = keep
                }
                error = null
                follow = at.isBlank()
                instant = if (at.isBlank()) next.end else next.target
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (rev != token) return@launch
                if (silent) follow = false
                fail(
                    if (e is ApiException && e.status == 422) "وقت غير صالح أو في المستقبل"
                    else "تعذّر تحديث القراءات. الوقت المعروض لآخر قراءة محمّلة.",
                ) { load(at) }
            } finally {
                if (rev == token) loading = false
            }
        }
    }

    fun seek(t: Long, site: Long? = null) {
        val d = data ?: return
        token++
        lab = false
        loading = false
        follow = false
        instant = MetroModel.clamp(t, d)
        if (site != null) selected = site
    }

    fun stop() {
        player?.cancel()
        player = null
        playing = false
    }

    fun togglePlay() {
        val d = data ?: return
        if (playing) return stop()
        if (instant >= d.end) seek(d.start)
        playing = true
        player = viewModelScope.launch {
            while (true) {
                delay(500)
                seek(instant + 15)
                if (instant >= d.end) break
            }
            playing = false
            player = null
        }
    }

    fun showMap() {
        if (!lab && data != null) return
        if (data == null) return load()
        lab = false
        token++
        error = null
        loading = false
        if (follow && !editing) load(silent = true)
    }

    fun openLab(key: String? = null) {
        stop()
        val rev = ++token
        lab = true
        error = null
        loading = true
        viewModelScope.launch {
            try {
                val next = repo.metroCapacity()
                if (rev != token) return@launch
                capacity = next
                choose(key?.takeIf { it in next.byKey } ?: next.rows.firstOrNull()?.key.orEmpty())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                if (rev != token) return@launch
                lab = false
                fail("تعذّر تحميل سجل الذروة") { openLab(key) }
            } finally {
                if (rev == token) loading = false
            }
        }
    }

    /** اختيار برج أو خط في المختبر يملأ سعته وذروته المقاسة */
    fun choose(key: String) {
        target = key
        val row = capacity?.byKey?.get(key)
        cap = MetroModel.plain(row?.capacity)
        peak = MetroModel.plain(row?.peak)
    }

    fun fill(n: MetroNode, d: MetroWindow) {
        val p = n.profile
        val links = d.links[n.id].orEmpty()
        form = ProfileForm(
            site = n.id,
            revision = p?.revision ?: 0,
            gateway = n.gateway?.takeIf { it in n.site.devices } ?: n.site.devices.firstOrNull(),
            source = p?.source == true,
            primary = links.entries.firstOrNull { it.value == n.parent }?.key ?: 0,
            backup = links.entries.firstOrNull { it.value == n.backup }?.key ?: 0,
            capacity = MetroModel.plain(p?.capacity),
        )
        saveError = null
    }

    fun save() {
        if (saving) return
        val f = form
        val capacity = f.capacity.trim()
        if (capacity.isNotEmpty() && (!Regex("^\\d{1,8}(\\.\\d{1,2})?$").matches(capacity) || (capacity.toDoubleOrNull() ?: 0.0) <= 0)) {
            saveError = "سعة غير صالحة."
            return
        }
        saving = true
        saveError = null
        viewModelScope.launch {
            try {
                repo.metroProfile(
                    mapOf(
                        "site" to f.site.toString(),
                        "gateway" to (f.gateway ?: 0).toString(),
                        "primary" to (if (f.source) 0 else f.primary).toString(),
                        "backup" to (if (f.source || f.primary == 0L) 0 else f.backup).toString(),
                        "revision" to f.revision.toString(),
                        "source" to f.source,
                        "capacity" to capacity,
                    ),
                )
                editing = false
                this@MetroVm.capacity = null
                load(keep = f.site)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                saveError = if (e is ApiException && e.status in 400..499) "تعذّر الحفظ. راجع المسارات المكررة والدائرية أو تعارض التعديلات."
                else "تعذّر الاتصال. بقيت التعديلات في النموذج."
            } finally {
                saving = false
            }
        }
    }

    override fun onCleared() {
        player?.cancel()
    }
}

/** لون الحالة كما في صفحة الموقع */
@Composable
private fun tone(role: String): Color {
    val c = Theme.c
    return when (role) {
        "up", "safe" -> c.success
        "down", "suspect", "excess" -> c.danger
        "branch", "record", "margin" -> c.warning
        "reserve" -> c.violet
        else -> c.textDim
    }
}

internal val StatusLabels = mapOf(
    "up" to "متصل", "down" to "منقطع", "record" to "انقطاع مسجّل",
    "unknown" to "بلا قراءة", "suspect" to "نقطة مرجّحة", "branch" to "متأثر",
)
private val symbols = mapOf("up" to "✓", "down" to "!", "record" to "!", "unknown" to "?", "suspect" to "!", "branch" to "↓")

private const val Missing = "لا توجد بيانات"

private fun fmt(v: Number?): String = if (v == null) Missing else Fmt.ltr(MetroModel.number(v.toDouble()))

private fun unit(v: Double?, suffix: String): String = if (v == null) Missing else Fmt.ltr("${MetroModel.number(v)} $suffix")

/** أوقات بتوقيت الخادم */
private class ServerClock(zone: String) {
    private val z: ZoneId = runCatching { ZoneId.of(zone) }.getOrDefault(ZoneId.systemDefault())
    private val clock = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(z)
    private val short = DateTimeFormatter.ofPattern("HH:mm").withZone(z)
    private val stamp = DateTimeFormatter.ofPattern("yyyy/MM/dd  HH:mm:ss").withZone(z)
    fun time(t: Long): String = clock.format(Instant.ofEpochSecond(t))
    fun short(t: Long): String = short.format(Instant.ofEpochSecond(t))
    fun stamp(t: Long): String = stamp.format(Instant.ofEpochSecond(t))
}

@Composable
fun MetroScreen(lab: Boolean = false) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val vm: MetroVm = viewModel(key = "metro") { MetroVm(app.repo) }
    LaunchedEffect(Unit) { vm.start(lab) }
    val d = vm.data
    val twoColumns = pageWiderThan(980.dp)
    val scene = remember(d, vm.instant) { d?.let { MetroModel.scene(it, vm.instant) } }
    val sel = scene?.let { sc -> vm.selected?.takeIf { it in sc.nodes } ?: sc.groups.firstOrNull()?.id ?: sc.nodes.keys.firstOrNull() }
    SideEffect { if (scene != null && sel != vm.selected) vm.selected = sel }
    val node = sel?.let { scene.nodes[it] }
    val canEdit = d != null && vm.live && d.manage && node != null && node.site.devices.isNotEmpty()
    LaunchedEffect(sel, d, vm.editing, canEdit) {
        if (!vm.editing && node != null && d != null) vm.fill(node, d)
        if (!canEdit && !vm.saving) vm.editing = false
    }
    Every(30_000, enabled = vm.live && !vm.lab) { if (!vm.editing && !vm.playing) vm.load(silent = true) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // بعد اختيار حدث: العودة إلى خريطة المسارات كما في الموقع (العنوان، الرأس، التنبيه إن وُجد، الملخص)
    val jump: () -> Unit = { scope.launch { list.animateScrollToItem(3 + (if (vm.error != null) 1 else 0)) } }

    Screen(
        title = "مسارات الشبكة",
        state = list,
        refreshing = vm.loading && (d != null || vm.capacity != null),
        onRefresh = { if (vm.lab) vm.openLab(vm.target) else vm.load(if (vm.follow) "" else vm.date.replace(' ', 'T')) },
        actions = {
            RoundIcon(Lucide.Map, { nav.navigate(MapR()) }, label = "الخريطة الجغرافية")
            if (s.can("alerts.view")) RoundIcon(Lucide.Bell, { nav.navigate(AlertsR) }, label = "التنبيهات")
        },
    ) {
        item(key = "head") { MetroHead(vm, d) }
        vm.error?.let { msg ->
            item(key = "error") { Notice(msg, vm.retry) }
        }
        if (vm.lab) {
            val cap = vm.capacity
            if (cap == null) {
                if (vm.loading) item(key = "lab-wait") { Skeleton(height = 360.dp) }
            } else item(key = "lab") { CapacityLab(vm, cap, twoColumns) }
            return@Screen
        }
        if (d == null || scene == null) {
            if (vm.loading || vm.error == null) item(key = "wait") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Skeleton(height = 96.dp)
                    Skeleton(height = 420.dp)
                }
            }
            return@Screen
        }
        val clock = ServerClock(d.zone)
        item(key = "summary") { Summary(scene, twoColumns) { vm.selected = it } }
        if (twoColumns) {
            item(key = "columns") {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1.75f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        RoutesPanel(vm, d, scene, sel, clock)
                        EventsPanel(vm, d, clock, jump)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Detail(vm, d, scene, node, clock, onOutage = { nav.navigate(OutageR(it)) })
                        if (canEdit) ProfilePanel(vm, d, node)
                    }
                }
            }
        } else {
            item(key = "routes") { RoutesPanel(vm, d, scene, sel, clock) }
            item(key = "detail") { Detail(vm, d, scene, node, clock, onOutage = { nav.navigate(OutageR(it)) }) }
            if (canEdit) item(key = "profile") { ProfilePanel(vm, d, node) }
            item(key = "events") { EventsPanel(vm, d, clock, jump) }
        }
    }
}

@Composable
private fun MetroHead(vm: MetroVm, d: MetroWindow?) {
    val c = Theme.c
    val tabs: @Composable (Modifier) -> Unit = { m ->
        Segmented(
            listOf("خريطة المسارات", "مختبر السعة"),
            if (vm.lab) 1 else 0,
            { if (it == 0) vm.showMap() else if (!vm.lab) vm.openLab() },
            m,
        )
    }
    val clock: @Composable RowScope.(Modifier) -> Unit = { space ->
        if (!vm.lab && d != null) {
            val live = vm.live
            Tag(if (live) "مباشر" else "عرض تاريخي", if (live) c.success else c.warning, icon = if (live) Lucide.Radio else Lucide.History)
            Spacer(space)
            Text(ServerClock(d.zone).stamp(vm.instant), style = Theme.t.bodyStrong, color = c.text, maxLines = 1)
        }
    }
    if (pageWiderThan(700.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            tabs(Modifier.widthIn(max = 360.dp).weight(1f, fill = false))
            Spacer(Modifier.weight(1f))
            clock(Modifier.width(10.dp))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tabs(Modifier)
            if (!vm.lab && d != null) Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { clock(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Notice(message: String, retry: (() -> Unit)?) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), tint = c.warning, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.TriangleAlert, null, tint = c.warning, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(message, style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
            if (retry != null) Button("إعادة المحاولة", retry, tone = Tone.Neutral, height = 38.dp)
        }
    }
}

@Composable
private fun Summary(scene: MetroScene, wide: Boolean, onChoose: (Long) -> Unit) {
    val c = Theme.c
    val nodes = scene.nodes.values
    val first = scene.groups.firstOrNull()?.let { scene.nodes[it.id] }
    val tiles: List<@Composable (Modifier) -> Unit> = listOf(
        { m -> StatTile(Lucide.Wifi, "المواقع المتصلة", Fmt.ltr("${nodes.count { it.state == "up" }} / ${nodes.size}"), c.success, m) },
        { m -> StatTile(Lucide.WifiOff, "حوادث الانقطاع", Fmt.int(scene.groups.size), if (scene.groups.isEmpty()) c.textDim else c.danger, m) },
        { m -> StatTile(Lucide.CircleHelp, "بلا قراءة", Fmt.int(nodes.count { it.reading.sample == null }), c.textDim, m) },
        { m ->
            if (first != null) StatTile(Lucide.Crosshair, "أولوية الفحص", first.name, c.danger, m, name = true, onClick = { onChoose(first.id) })
            else StatTile(Lucide.Waypoints, "المسارات البديلة", Fmt.int(nodes.count { it.backup != null }), c.violet, m)
        },
    )
    TileRows(tiles, if (wide) 4 else 2)
}

// ---------------------------------------------------------------------
// اتجاه التغذية
// ---------------------------------------------------------------------

private val StationW = 150.dp
private val StationH = 58.dp
private val GapX = 18.dp
private val GapY = 36.dp

/** مواضع المحطات (أعلى اليسار، بالـ dp) وحجم الرسم كله */
private class TreeLayout(val order: List<Long>, val pos: Map<Long, Pair<Float, Float>>, val width: Float, val height: Float)

private fun layoutTree(scene: MetroScene): TreeLayout {
    val nodes = scene.nodes
    val w = StationW.value
    val h = StationH.value
    val gx = GapX.value
    val gy = GapY.value
    val seen = mutableSetOf<Long>()
    val pos = LinkedHashMap<Long, Pair<Float, Float>>()

    // شجرة فرعية: البرج فوق فروعه، وعرضها أوسع الاثنين
    class Branch(val id: Long, val kids: List<Branch>) {
        val kidsW: Float = if (kids.isEmpty()) 0f else kids.sumOf { it.width.toDouble() }.toFloat() + gx * (kids.size - 1)
        val width: Float get() = max(w, kidsW)
        val height: Float = h + if (kids.isEmpty()) 0f else gy + kids.maxOf { it.height }
    }
    fun branch(n: MetroNode): Branch {
        seen.add(n.id)
        val kids = mutableListOf<Branch>()
        for (id in n.children) if (id !in seen) nodes[id]?.let { kids.add(branch(it)) }
        return Branch(n.id, kids)
    }
    fun place(b: Branch, left: Float, top: Float) {
        pos[b.id] = (left + (b.width - w) / 2) to top
        var x = left + (b.width - b.kidsW) / 2
        for (k in b.kids) {
            place(k, x, top + h + gy)
            x += k.width + gx
        }
    }
    val roots = nodes.values.filter { it.parent == null && (it.children.isNotEmpty() || it.profile?.source == true) }.map { branch(it) }
    val free = nodes.values.filter { it.id !in seen }.map { it.id }
    val treeW = if (roots.isEmpty()) 0f else roots.sumOf { it.width.toDouble() }.toFloat() + gx * (roots.size - 1)
    val treeH = roots.maxOfOrNull { it.height } ?: 0f
    val cols = max(1, min(free.size, ((660f + gx) / (w + gx)).toInt()))
    val freeW = if (free.isEmpty()) 0f else cols * w + (cols - 1) * gx
    val rows = (free.size + cols - 1) / cols
    val freeH = if (free.isEmpty()) 0f else rows * h + (rows - 1) * 18f
    val width = max(treeW, freeW)
    var x = (width - treeW) / 2
    for (r in roots) {
        place(r, x, 0f)
        x += r.width + gx
    }
    val freeTop = if (roots.isEmpty()) 0f else treeH + 30f
    free.chunked(cols).forEachIndexed { i, line ->
        val lineW = line.size * w + (line.size - 1) * gx
        var fx = (width - lineW) / 2
        for (id in line) {
            pos[id] = fx to freeTop + i * (h + 18f)
            fx += w + gx
        }
    }
    val height = if (free.isEmpty()) treeH else freeTop + freeH
    return TreeLayout(pos.keys.toList(), pos, width, height)
}

@Composable
private fun RoutesPanel(vm: MetroVm, d: MetroWindow, scene: MetroScene, sel: Long?, clock: ServerClock) {
    val c = Theme.c
    val tools: @Composable () -> Unit = {
        DepthToggle(vm.depth) { vm.depth = !vm.depth }
        Spacer(Modifier.width(8.dp))
        val options = scene.nodes.values.toList()
        if (options.isNotEmpty()) PickerChip(
            label = "اختيار موقع",
            options = options,
            selected = sel?.let { scene.nodes[it] },
            text = { it.name },
            onSelect = { vm.selected = it.id },
            modifier = Modifier.widthIn(max = 220.dp),
            icon = Lucide.MapPin,
        )
    }
    val wide = pageWiderThan(700.dp)
    Panel(Lucide.Waypoints, "اتجاه التغذية", trailing = if (wide) ({ tools() }) else null) {
        if (!wide) Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) { tools() }
        if (vm.depth) TowerStage(scene, sel) { vm.selected = it } else StationMap(scene, sel) { vm.selected = it }
        Spacer(Modifier.height(10.dp))
        Legend()
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.stroke))
        Spacer(Modifier.height(14.dp))
        Player(vm, d, clock)
    }
}

/** التبديل بين المخطط الخفيف والأبراج ثلاثية الأبعاد */
@Composable
private fun DepthToggle(on: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (on) c.primary.copy(alpha = 0.13f) else c.surfaceHigh)
            .border(1.dp, if (on) c.primary.copy(alpha = 0.45f) else c.stroke, CircleShape)
            .pressable(onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (on) Lucide.Waypoints else Lucide.RadioTower, null, tint = if (on) c.primary else c.textDim, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (on) "المخطط الخفيف" else "أبراج ثلاثية الأبعاد", style = Theme.t.label, color = if (on) c.primary else c.textDim, maxLines = 1)
    }
}

/** أصغر مقياس يبقى معه اسم الموقع مقروءاً */
private const val MinFit = 0.72f

@Composable
private fun StationMap(scene: MetroScene, sel: Long?, onChoose: (Long) -> Unit) {
    val c = Theme.c
    val tree = remember(scene) { layoutTree(scene) }
    val base = LocalDensity.current
    val tones = mapOf(
        "up" to tone("up"), "down" to tone("down"), "suspect" to tone("suspect"), "branch" to tone("branch"),
        "record" to tone("record"), "unknown" to tone("unknown"), "reserve" to tone("reserve"),
    )
    val dot = c.strokeStrong
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceHigh.copy(alpha = 0.55f))
            .border(1.dp, c.stroke, RoundedCornerShape(16.dp))
            .drawBehind {
                val step = 17.dp.toPx()
                val r = 0.9.dp.toPx()
                var y = step / 2
                while (y < size.height) {
                    var x = step / 2
                    while (x < size.width) {
                        drawCircle(dot, r, Offset(x, y))
                        x += step
                    }
                    y += step
                }
            },
    ) {
        if (scene.nodes.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                Text("لا توجد مواقع ضمن نطاق العرض", style = Theme.t.body, color = c.textDim)
            }
            return@BoxWithConstraints
        }
        val padX = 14f
        val padY = 22f
        val fit = (maxWidth.value / (tree.width + padX * 2)).coerceIn(MinFit, 1f)
        val density = Density(base.density * fit, base.fontScale)
        val totalW = max(tree.width + padX * 2, maxWidth.value / fit)
        val totalH = max(tree.height + padY * 2, 260f / fit)
        val ox = (totalW - tree.width) / 2
        val oy = (totalH - tree.height) / 2
        val h = rememberScrollState()
        val v = rememberScrollState()
        LaunchedEffect(h.maxValue) { if (h.maxValue in 1..<Int.MAX_VALUE && h.value == 0) h.scrollTo(h.maxValue / 2) }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, LocalDensity provides density) {
            Box(Modifier.fillMaxWidth().heightIn(max = 470.dp / fit).verticalScroll(v).horizontalScroll(h)) {
                Layout(
                    content = {
                        tree.order.forEach { id -> scene.nodes[id]?.let { n -> Station(n, n.id == sel) { onChoose(n.id) } } }
                    },
                    modifier = Modifier.drawBehind {
                        val px = density.density
                        val center = { id: Long -> tree.pos[id]?.let { (x, y) -> Triple((ox + x + StationW.value / 2) * px, (oy + y + 3) * px, (oy + y + StationH.value - 3) * px) } }
                        for (n in scene.nodes.values) {
                            for ((from, reserve) in listOf(n.parent to false, n.backup to true)) {
                                val a = from?.let(center) ?: continue
                                val b = center(n.id) ?: continue
                                val (ax, _, ab) = a
                                val (bx, by, _) = b
                                val mid = (ab + by) / 2
                                val step = min(12 * px, min(abs(bx - ax) / 2, abs(mid - ab))) * sign(bx - ax)
                                val dy = abs(step) * sign(mid - ab)
                                val path = Path().apply {
                                    moveTo(ax, ab)
                                    lineTo(ax, mid - dy)
                                    quadraticTo(ax, mid, ax + step, mid)
                                    lineTo(bx - step, mid)
                                    quadraticTo(bx, mid, bx, mid + dy)
                                    lineTo(bx, by)
                                }
                                val role = if (reserve) "reserve" else n.status
                                val effect = when {
                                    reserve -> PathEffect.dashPathEffect(floatArrayOf(1 * px, 7 * px))
                                    role in setOf("unknown", "record", "branch") -> PathEffect.dashPathEffect(floatArrayOf(6 * px, 7 * px))
                                    else -> null
                                }
                                drawPath(
                                    path, tones[role] ?: tones.getValue("unknown"),
                                    style = Stroke(width = (if (reserve) 3 else 4) * px, cap = StrokeCap.Round, pathEffect = effect),
                                )
                            }
                        }
                    },
                ) { measurables, _ ->
                    val px = density.density
                    val placeables = measurables.map {
                        it.measure(Constraints.fixed((StationW.value * px).toInt(), (StationH.value * px).toInt()))
                    }
                    layout((totalW * px).toInt(), (totalH * px).toInt()) {
                        tree.order.forEachIndexed { i, id ->
                            val (x, y) = tree.pos.getValue(id)
                            placeables.getOrNull(i)?.place(((ox + x) * px).toInt(), ((oy + y) * px).toInt())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Station(n: MetroNode, selected: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    val role = n.status
    val t = tone(role)
    val shape = RoundedCornerShape(14.dp)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            Modifier
                .then(if (selected) Modifier.border(2.dp, t, RoundedCornerShape(17.dp)).padding(3.dp) else Modifier.padding(3.dp))
                .clip(shape)
                .background(c.surface)
                .border(1.dp, t.copy(alpha = 0.5f), shape)
                .pressable(onClick = onClick)
                .pointerHoverIcon(PointerIcon.Hand),
        ) {
            Row(Modifier.fillMaxHeight().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(t), contentAlignment = Alignment.Center) {
                    Text(symbols[role] ?: "?", color = c.surface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    Text(n.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(StatusLabels[role].orEmpty(), style = Theme.t.caption, color = t, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("up" to "✓ متصل", "down" to "! انقطاع", "branch" to "┄ متأثر", "unknown" to "؟ لا توجد قراءة", "reserve" to "··· احتياطي").forEach { (role, text) ->
            Text(text, style = Theme.t.label, color = tone(role), fontWeight = FontWeight.SemiBold)
        }
    }
}

// ---------------------------------------------------------------------
// إعادة الزمن
// ---------------------------------------------------------------------

@Composable
private fun Player(vm: MetroVm, d: MetroWindow, clock: ServerClock) {
    val c = Theme.c
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("إعادة الزمن", style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
        Text("جلسات متصلة", style = Theme.t.caption, color = c.textDim)
        Spacer(Modifier.width(8.dp))
        Text(fmt(MetroModel.clients(d, vm.instant)), style = Theme.t.bodyStrong, color = c.text)
    }
    Spacer(Modifier.height(10.dp))
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column {
            Sessions(vm.timeline, (vm.instant - d.start) / 3600f) { f ->
                vm.stop()
                vm.seek(d.start + (f * 3600).toLong())
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(clock.short(d.start), style = Theme.t.label, color = c.textDim)
                Text(clock.time(vm.instant), style = Theme.t.bodyStrong, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Text(clock.short(d.end), style = Theme.t.label, color = c.textDim)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Controls(vm)
    Spacer(Modifier.height(8.dp))
    Text(Fmt.ltr(d.zone), style = Theme.t.caption, color = c.textDim)
}

@Composable
private fun Controls(vm: MetroVm) {
    val play: @Composable (Modifier) -> Unit = { m ->
        Button(
            if (vm.playing) "إيقاف" else "تشغيل", { vm.togglePlay() }, m,
            icon = if (vm.playing) Lucide.Pause else Lucide.Play, tone = Tone.Neutral, height = 48.dp,
        )
    }
    val show: @Composable () -> Unit = {
        Button("عرض", { vm.load(vm.date.replace(' ', 'T')) }, tone = Tone.Neutral, height = 48.dp, enabled = vm.date.isNotBlank())
    }
    val live: @Composable (Modifier) -> Unit = { m -> Button("المباشر", { vm.load() }, m, icon = Lucide.Radio, height = 48.dp) }
    if (pageWiderThan(700.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            play(Modifier)
            DateTimeField(vm.date, { vm.date = it }, "وقت الشبكة", Modifier.weight(1f))
            show()
            live(Modifier)
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                play(Modifier.weight(1f))
                live(Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateTimeField(vm.date, { vm.date = it }, "وقت الشبكة", Modifier.weight(1f))
                show()
            }
        }
    }
}

/** منحنى الجلسات المتصلة على مدى الساعة، والمؤشر يُسحب أو يُنقر لإعادة الزمن */
@Composable
private fun Sessions(values: List<Long?>, at: Float, onSeek: (Float) -> Unit) {
    val c = Theme.c
    val line = c.primary
    val grid = c.stroke
    val knob = c.surface
    val max = max(1L, values.maxOfOrNull { it ?: 0L } ?: 1L).toFloat()
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(76.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(Unit) { detectTapGestures { onSeek((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeek((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
    ) {
        val chartH = size.height - 14.dp.toPx()
        var gy = chartH
        while (gy > 0) {
            drawLine(grid, Offset(0f, gy), Offset(size.width, gy), 1f)
            gy -= 24.dp.toPx()
        }
        if (values.size > 1) {
            val step = size.width / (values.size - 1)
            var path: Path? = null
            var prev = false
            val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            values.forEachIndexed { i, value ->
                if (value != null) {
                    val x = i * step
                    val y = chartH - value / max * (chartH - 6.dp.toPx())
                    if (!prev) {
                        path?.let { drawPath(it, line, style = stroke) }
                        path = Path().apply { moveTo(x, y) }
                    } else path?.lineTo(x, y)
                }
                prev = value != null
            }
            path?.let { drawPath(it, line, style = stroke) }
        }
        val x = at.coerceIn(0f, 1f) * size.width
        drawLine(line, Offset(x, 0f), Offset(x, chartH), 2.dp.toPx())
        drawCircle(line, 7.dp.toPx(), Offset(x, chartH + 4.dp.toPx()))
        drawCircle(knob, 3.dp.toPx(), Offset(x, chartH + 4.dp.toPx()))
    }
}

@Composable
private fun EventsPanel(vm: MetroVm, d: MetroWindow, clock: ServerClock, onJump: () -> Unit) {
    val c = Theme.c
    Panel(Lucide.ListOrdered, "تسلسل الأحداث", trailing = { Tag(Fmt.int(vm.events.size), c.primary) }) {
        if (vm.events.isEmpty()) {
            Text("لا أحداث مسجّلة في هذه الساعة", style = Theme.t.body, color = c.textDim, modifier = Modifier.padding(vertical = 8.dp))
            return@Panel
        }
        val wide = pageWiderThan(700.dp)
        Column(Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
            vm.events.forEachIndexed { i, e ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.stroke))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .pressable(scaleTo = 0.99f) {
                            vm.stop()
                            vm.seek(e.t, e.site)
                            onJump()
                        }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val place = listOfNotNull(d.sites[e.site]?.name, e.device).dots()
                    Text(Fmt.ltr(clock.time(e.t)), style = Theme.t.bodyStrong, color = c.primary, modifier = Modifier.width(80.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.title, style = Theme.t.body, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        if (!wide) Text(place, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (wide) {
                        Spacer(Modifier.width(10.dp))
                        Text(place, style = Theme.t.caption, color = c.textDim, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// تفاصيل البرج المختار
// ---------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Detail(vm: MetroVm, d: MetroWindow, scene: MetroScene, n: MetroNode?, clock: ServerClock, onOutage: (Long) -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth()) {
        if (n == null) {
            Text(Missing, style = Theme.t.body, color = c.textDim)
            return@Glass
        }
        val role = n.status
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(n.name, style = Theme.t.title, color = c.text, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            Tag(StatusLabels[role].orEmpty(), tone(role))
        }
        val device = n.gateway?.let { d.devices[it] }
        val note = when {
            device != null -> dots(device.name, n.reading.sample?.let { clock.time(it.t) } ?: Missing)
            n.site.devices.size > 1 -> "جهاز القياس غير محدد"
            else -> Missing
        }
        Text(note, style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            n.group?.let { g ->
                val origin = scene.nodes[g.id]
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.warning.copy(alpha = 0.12f)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        if (g.likely) "عطل مشترك مرجّح · ${origin?.name.orEmpty()}" else "السبب غير محسوم",
                        style = Theme.t.bodyStrong, color = c.warning,
                    )
                    g.since?.let { Text("منذ ${Fmt.ltr(clock.time(it))} · ${MetroModel.span(vm.instant - it)}", style = Theme.t.body, color = c.text) }
                    g.subs?.let { Text("اشتراكات محتمل تأثرها · ${fmt(it)}", style = Theme.t.body, color = c.text) }
                    Text(
                        if (g.likely) "انقطاعات خلال خمس دقائق على مسار واحد. افحص التغذية والطاقة أولًا."
                        else "تحقّق من الوصول إلى الجهاز ومن المسار البديل.",
                        style = Theme.t.caption, color = c.warning,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (id in g.members) {
                            val m = scene.nodes[id] ?: continue
                            Member(listOfNotNull(m.name, m.since?.let(clock::time), m.subs?.let { "اشتراكات: ${fmt(it)}" }).dots()) { vm.selected = id }
                        }
                    }
                }
            }
            if (n.profile?.uncertain == true || (n.parent == null && n.profile?.source != true)) {
                Text("اتجاه التغذية غير مؤكّد", style = Theme.t.caption, color = c.textDim)
            }
            n.parent?.let { p -> scene.nodes[p]?.let { Text("الرئيسي · ${it.name}", style = Theme.t.body, color = c.text) } }
            n.backup?.let { b ->
                scene.nodes[b]?.let { Text(dots("الاحتياطي", it.name, StatusLabels[it.state].orEmpty()), style = Theme.t.body, color = c.violet) }
            }
            val metrics = buildList {
                add("الجلسات" to fmt(n.reading.clients))
                add("التنزيل" to unit(n.reading.rx, "Mbps"))
                add("الرفع" to unit(n.reading.tx, "Mbps"))
                add("السعة" to unit(n.profile?.capacity, "Mbps"))
                if (device?.power?.isNotEmpty() == true) {
                    add("الجهد" to unit(n.reading.power?.volt, "V"))
                    add("الحرارة" to unit(n.reading.power?.temp, "°C"))
                }
                if (device?.quality?.isNotEmpty() == true) {
                    add("أعلى فقد" to unit(n.reading.link?.loss, "%"))
                    add("أضعف إشارة" to unit(n.reading.link?.dbm, "dBm"))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                metrics.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (label, value) -> Metric(label, value, Modifier.weight(1f)) }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (n.children.isNotEmpty()) {
                Text("الفروع", style = Theme.t.caption, color = c.textDim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    n.children.forEach { id -> scene.nodes[id]?.let { k -> Member(k.name) { vm.selected = id } } }
                }
            }
            if (n.reading.outages.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    n.reading.outages.forEach { o -> Member("سجل الانقطاع ${Fmt.id(o.id)}", link = true) { onOutage(o.id) } }
                }
            }
            if (device != null) {
                Button("اختبار سعة هذا البرج", { vm.openLab("r${device.id}") }, Modifier.fillMaxWidth(), icon = Lucide.Activity, tone = Tone.Neutral, height = 44.dp)
            }
        }
    }
}

@Composable
private fun Member(text: String, link: Boolean = false, onClick: () -> Unit) {
    val c = Theme.c
    Text(
        text,
        style = Theme.t.label,
        color = if (link) c.primary else c.text,
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(c.surface)
            .border(1.dp, c.stroke, RoundedCornerShape(9.dp))
            .pressable(onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    )
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier) {
    val c = Theme.c
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(c.surfaceHigh.copy(alpha = 0.7f)).padding(horizontal = 12.dp, vertical = 9.dp)) {
        Text(label, style = Theme.t.caption, color = c.textDim)
        Text(value, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------------
// ضبط التغذية والسعة
// ---------------------------------------------------------------------

@Composable
private fun ProfilePanel(vm: MetroVm, d: MetroWindow, n: MetroNode) {
    val c = Theme.c
    val f = vm.form
    val links = d.links[n.id].orEmpty()
    Glass(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).pressable(scaleTo = 0.99f) { vm.editing = !vm.editing },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Settings, null, tint = c.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("ضبط التغذية والسعة", style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
            Icon(if (vm.editing) Lucide.ChevronUp else Lucide.ChevronDown, null, tint = c.textDim, modifier = Modifier.size(18.dp))
        }
        if (!vm.editing) return@Glass
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(n.name, style = Theme.t.bodyStrong, color = c.text)
            Picker(
                label = "جهاز قياس البرج",
                options = n.site.devices,
                selected = f.gateway,
                text = { d.devices[it]?.name ?: "#$it" },
                onSelect = { vm.form = f.copy(gateway = it) },
            )
            ToggleRow("مصدر مستقل", f.source, { vm.form = f.copy(source = it) })
            if (!f.source) {
                val choices = listOf(0L) + links.keys
                val name = { k: Long -> if (k == 0L) "غير محدد" else links[k]?.let { d.sites[it]?.name } ?: "#$k" }
                Picker("التغذية الرئيسية", choices, f.primary, name, { vm.form = f.copy(primary = it, backup = if (it == 0L) 0 else f.backup) })
                if (f.primary != 0L) Picker("التغذية الاحتياطية", choices, f.backup, name, { vm.form = f.copy(backup = it) })
            }
            Field(
                f.capacity, { vm.form = f.copy(capacity = amountInput(it)) }, "سعة التنزيل الفعلية (Mbps)",
                keyboard = KeyboardType.Decimal, ltr = true,
            )
            vm.saveError?.let { Text(it, style = Theme.t.caption, color = c.danger) }
            Button("حفظ", { vm.save() }, Modifier.fillMaxWidth(), loading = vm.saving, enabled = f.gateway != null)
        }
    }
}

// ---------------------------------------------------------------------
// مختبر السعة
// ---------------------------------------------------------------------

@Composable
private fun CapacityLab(vm: MetroVm, cap: MetroCapacity, wide: Boolean) {
    val row = cap.byKey[vm.target]
    val limitV = MetroModel.input(vm.limit, 1.0, 100.0, integer = true)
    val addedV = MetroModel.input(vm.added, 0.0, 1_000_000.0, integer = true)
    val demandV = MetroModel.input(vm.demand, 0.01, 100_000.0)
    val capV = MetroModel.input(vm.cap, 0.01, 100_000_000.0)
    val peakV = MetroModel.input(vm.peak, 0.0, 100_000_000.0)
    val sim = MetroModel.simulate(peakV, capV, limitV, addedV, demandV)
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(1.6f)) { Expansion(vm, cap, sim) }
            Box(Modifier.weight(1f)) { Trend(cap, row, sim, capV, limitV, addedV, demandV) }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Expansion(vm, cap, sim)
            Trend(cap, row, sim, capV, limitV, addedV, demandV)
        }
    }
}

@Composable
private fun Expansion(vm: MetroVm, cap: MetroCapacity, sim: Simulation?) {
    val c = Theme.c
    Panel(Lucide.Activity, "تجربة توسعة", trailing = { Tag("محاكاة فقط", c.primary) }) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (cap.rows.isEmpty()) {
                Picker("البرج أو خط الإنترنت", listOf("سيناريو يدوي"), "سيناريو يدوي", { it }, {})
            } else {
                Picker(
                    "البرج أو خط الإنترنت", cap.rows, cap.byKey[vm.target],
                    { (if (it.isLine) "خط · " else "برج · ") + it.name }, { vm.choose(it.key) },
                )
            }
            BoxWithConstraints {
                val stack = maxWidth < 560.dp
                val gauge: @Composable (Modifier) -> Unit = { m ->
                    Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
                        Gauge(sim, MetroModel.input(vm.limit, 1.0, 100.0, integer = true))
                        Text(
                            when (sim?.state) {
                                "excess" -> "تجاوز السعة الفعلية"
                                "margin" -> "تجاوز حد التخطيط"
                                "safe" -> "ضمن حد التخطيط"
                                else -> "أكمل القيم الصالحة"
                            },
                            style = Theme.t.title, color = sim?.let { tone(it.state) } ?: c.textDim, textAlign = TextAlign.Center,
                        )
                    }
                }
                val form: @Composable (Modifier) -> Unit = { m ->
                    Column(m, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumberInput(vm.cap, { vm.cap = it }, "السعة (Mbps)", MetroModel.input(vm.cap, 0.01, 100_000_000.0) == null, Modifier.weight(1f))
                            NumberInput(vm.peak, { vm.peak = it }, "الذروة (Mbps)", MetroModel.input(vm.peak, 0.0, 100_000_000.0) == null, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumberInput(vm.limit, { vm.limit = it }, "حد التخطيط (%)", MetroModel.input(vm.limit, 1.0, 100.0, true) == null, Modifier.weight(1f))
                            NumberInput(vm.demand, { vm.demand = it }, "الطلب لكل اشتراك (Mbps)", MetroModel.input(vm.demand, 0.01, 100_000.0) == null, Modifier.weight(1f))
                        }
                    }
                }
                if (stack) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        gauge(Modifier.fillMaxWidth())
                        form(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        gauge(Modifier.weight(1f))
                        form(Modifier.weight(1.35f))
                    }
                }
            }
            Text("اشتراكات إضافية", style = Theme.t.label, color = c.textDim)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val count = MetroModel.input(vm.added, 0.0, 1_000_000.0, true)
                val top = max(100f, min(1_000_000f, (count ?: 0.0).toFloat()))
                @Suppress("DEPRECATION") // قيمته في MetroVm؛ البديل SliderState يحفظ نسخة ثانية منها
                Slider(
                    value = ((count ?: 0.0).toFloat()).coerceIn(0f, top),
                    onValueChange = { vm.added = it.toInt().toString() },
                    valueRange = 0f..top,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = c.primary, activeTrackColor = c.primary, inactiveTrackColor = c.stroke),
                )
                NumberInput(vm.added, { vm.added = it }, null, count == null, Modifier.width(110.dp))
            }
            if (sim != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Metric("الحمل المتوقع", unit(sim.load, "Mbps"), Modifier.weight(1f))
                        Metric("المتبقي الفعلي", unit(sim.spare, "Mbps"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Metric("هامش التخطيط", unit(sim.margin, "Mbps"), Modifier.weight(1f))
                        Metric("اشتراكات إضافية ممكنة", fmt(sim.slots), Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** حقل رقمي مدمج باتجاه اليسار: إطاره أحمر عند قيمة لا يقبلها الموقع */
@Composable
private fun NumberInput(value: String, onChange: (String) -> Unit, label: String?, invalid: Boolean, modifier: Modifier) {
    val c = Theme.c
    var focused by remember { mutableStateOf(false) }
    val style = Theme.t.bodyStrong.copy(color = c.text, textDirection = TextDirection.Ltr, textAlign = TextAlign.Left)
    Column(modifier) {
        if (label != null) Text(label, style = Theme.t.label, color = if (focused) c.primary else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
        BasicTextField(
            value = value,
            onValueChange = { v -> onChange(amountInput(v, 14)) },
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(c.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surfaceHigh)
                        .border(if (focused) 1.5.dp else 1.dp, if (invalid) c.danger else if (focused) c.primary else c.stroke, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { inner() }
                }
            },
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        )
    }
}

/** نصف دائرة: الحمل نسبة إلى السعة، والعلامة عند حد التخطيط */
@Composable
private fun Gauge(sim: Simulation?, limit: Double?) {
    val c = Theme.c
    val color = sim?.let { tone(it.state) } ?: c.textDim
    val track = c.surfaceHigh
    val tick = c.text
    val text = sim?.let { Fmt.ltr(MetroModel.number(it.ratio) + "%") } ?: "—"
    BoxWithConstraints(Modifier.fillMaxWidth().widthIn(max = 340.dp).aspectRatio(300f / 168f)) {
        Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
            val k = size.width / 300f
            val stroke = 18f * k
            val topLeft = Offset(20f * k, 20f * k)
            val arc = Size(260f * k, 260f * k)
            drawArc(track, 180f, 180f, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
            val ratio = (sim?.ratio ?: 0.0).coerceIn(0.0, 100.0).toFloat()
            if (ratio > 0f) drawArc(color, 180f, 180f * ratio / 100f, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
            rotate(((limit ?: 0.0) * 1.8 - 90).toFloat(), Offset(150f * k, 150f * k)) {
                drawLine(tick, Offset(150f * k, 4f * k), Offset(150f * k, 36f * k), 4f * k, cap = StrokeCap.Round)
            }
        }
        Text(
            text, style = Theme.t.display.copy(fontSize = (maxWidth.value * 0.1f).coerceIn(20f, 34f).sp), color = c.text,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = maxHeight * 0.2f),
        )
    }
}

@Composable
private fun Trend(
    cap: MetroCapacity, row: CapacityRow?, sim: Simulation?,
    capV: Double?, limitV: Double?, addedV: Double?, demandV: Double?,
) {
    val c = Theme.c
    Panel(Lucide.TrendingUp, "توقّع الاختناق") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ذروة آخر 28 يومًا · ${unit(row?.peak, "Mbps")}", style = Theme.t.body, color = c.text)
            Bars(cap, row)
            if (row == null) {
                Text(Missing, style = Theme.t.body, color = c.textDim)
                return@Column
            }
            val target = if (capV != null && limitV != null) capV * limitV / 100 else null
            val p = MetroModel.forecast(row.days, cap.today, target)
            Text(
                when (p.status) {
                    "noLimit" -> "حد التخطيط غير محدد"
                    "reached" -> "بلغت آخر ذروة مكتملة حد التخطيط"
                    "stable" -> "لا اتجاه تصاعدي واضح"
                    "irregular" -> "تذبذب مرتفع، لا موعد موثوق"
                    "far" -> "خارج فترة التوقع البالغة 90 يومًا"
                    "eta" -> "أيام تقريبية حتى حد التخطيط · ${fmt(p.eta)}"
                    else -> "بيانات غير كافية لتقدير الموعد"
                },
                style = Theme.t.heading, color = c.primary,
            )
            Text("أيام بقراءات كافية · ${Fmt.ltr(p.n.toString())}", style = Theme.t.body, color = c.text)
            Text("يلزم سبعة أيام حديثة على الأقل، بتغطية 18 ساعة في اليوم.", style = Theme.t.caption, color = c.textDim)
            p.slope?.let { Text("اتجاه الذروة يوميًا · ${unit(it, "Mbps")}", style = Theme.t.body, color = c.text) }
            if (sim != null && limitV != null && addedV != null && demandV != null) {
                val t = MetroModel.tightest(cap, row, sim, limitV, addedV, demandV)
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.warning.copy(alpha = 0.12f)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("أقل هامش على المسار المقاس", style = Theme.t.bodyStrong, color = c.warning)
                    Text(t.row.name, style = Theme.t.body, color = c.text)
                    Text(unit(t.sim.margin, "Mbps"), style = Theme.t.bodyStrong, color = c.text)
                    if (t.uncertain) Text("المسار غير مكتمل أو له بديل. التقدير للأجزاء المقاسة فقط.", style = Theme.t.caption, color = c.warning)
                }
            }
        }
    }
}

/** ذروة كل يوم من آخر 28 يوماً. اليوم بلا قراءات يبقى فارغاً */
@Composable
private fun Bars(cap: MetroCapacity, row: CapacityRow?) {
    val c = Theme.c
    val bar = c.primary
    val base = c.stroke
    val today = runCatching { java.time.LocalDate.parse(cap.today) }.getOrNull() ?: Fmt.today()
    val byDate = row?.days?.associate { it.first to it.second }.orEmpty()
    val peak = row?.peak?.takeIf { it > 0 } ?: 1.0
    val values = (27 downTo 0).map { byDate[today.minusDays(it.toLong()).toString()] }
    Canvas(Modifier.fillMaxWidth().height(96.dp)) {
        val gap = 4.dp.toPx()
        val w = (size.width - gap * 27) / 28
        values.forEachIndexed { i, v ->
            if (v == null) return@forEachIndexed
            val h = max(1.dp.toPx(), (size.height - 1) * (v / peak).toFloat())
            drawRoundRect(bar, Offset(i * (w + gap), size.height - 1 - h), Size(w, h), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
        }
        drawLine(base, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1f)
    }
}
