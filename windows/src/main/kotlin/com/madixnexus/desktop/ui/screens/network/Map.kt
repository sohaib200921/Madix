package com.madixnexus.desktop.ui.screens.network

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.compat.BackHandler
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.long
import com.madixnexus.desktop.core.map.MAP_MAX_ZOOM
import com.madixnexus.desktop.core.map.MAP_MIN_ZOOM
import com.madixnexus.desktop.core.map.MapBase
import com.madixnexus.desktop.core.map.TileStore
import com.madixnexus.desktop.core.map.latOf
import com.madixnexus.desktop.core.map.lngOf
import com.madixnexus.desktop.core.map.mercX
import com.madixnexus.desktop.core.map.mercY
import com.madixnexus.desktop.core.map.tileRange
import com.madixnexus.desktop.core.map.worldPx
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.data.MapData
import com.madixnexus.desktop.data.MapHeat
import com.madixnexus.desktop.data.MapLive
import com.madixnexus.desktop.data.MapNode
import com.madixnexus.desktop.data.MapOptions
import com.madixnexus.desktop.data.MapReplay
import com.madixnexus.desktop.data.with
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.Load
import com.madixnexus.desktop.ui.Loader
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.AppIcon
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.ErrorState
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.NoticeKind
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Runner
import com.madixnexus.desktop.ui.components.coord
import com.madixnexus.desktop.ui.components.rememberLocator
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.components.sideScroll
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.RouterFormR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.SiteFormR
import com.madixnexus.desktop.ui.nav.SiteR
import com.madixnexus.desktop.ui.nav.SubscriberR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.rememberParamLoader
import com.madixnexus.desktop.ui.screens.subs.tint
import com.madixnexus.desktop.ui.theme.Theme
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** مخزن البلاطات؛ تستبدله الاختبارات ببلاطات مولّدة */
internal val LocalTiles = staticCompositionLocalOf<TileStore?> { null }

/** ما تختاره الخريطة عند العودة إليها من نموذج الموقع الجديد */
internal const val MAP_PICK = "map-pick"

/** [options] أدوات الخريطة وصلاحياتها؛ null على خادم أقدم أو حين يتعذر جلبها، وتبقى الخريطة تعمل */
private data class MapLoad(val map: MapData, val options: MapOptions?)

/** لوحة أسفل الخريطة */
private sealed interface MapPanel {
    data object None : MapPanel
    data class Item(val mark: Mark) : MapPanel
    data class Aim(val title: String, val action: String) : MapPanel
    data object Heat : MapPanel
    data object Replay : MapPanel
}

/** نافذة مفتوحة فوق الخريطة */
private sealed interface MapDialog {
    data object Layers : MapDialog
    data object Find : MapDialog
    data object Add : MapDialog
    data class Link(val from: Mark?) : MapDialog
    data class Router(val lat: Double, val lng: Double) : MapDialog
    data class Node(val node: MapNode?, val lat: Double, val lng: Double) : MapDialog
    data class Remove(val mark: Mark) : MapDialog
}

private suspend fun <T> orNull(block: suspend () -> T): T? = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (_: Throwable) {
    null
}

/**
 * خريطة الشبكة. [embedded]: داخل صفحة أخرى (غرفة التحكم): بلا شريط علوي ولا أدوات، وبلا المشتركين.
 * الأدوات (الاستهلاك، إعادة اليوم، الإضافة والتحريك والربط) من خادم 2.9.0، وعلى الأقدم تبقى الخريطة للعرض.
 */
@Composable
fun MapScreen(focus: String? = null, embedded: Boolean = false) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val c = Theme.c
    val tiles = LocalTiles.current ?: app.tiles
    val scope = rememberCoroutineScope()
    val run = rememberRunner()
    val session by app.session.state.collectAsState()
    val extra = session.has("map_tools")
    val (state, loader) = rememberLoader("map") {
        coroutineScope {
            val map = async { app.repo.map() }
            val options = async { if (extra && !embedded) orNull { app.repo.mapOptions() } else null }
            MapLoad(map.await(), options.await())
        }
    }
    val load by state
    val options = load.data?.options
    val can = options?.can
    // حالة الأجهزة ومرورها كل نصف دقيقة وحدها، والبيانات كاملة عند العودة للصفحة أو بعد تعديل
    var live by remember(load.data?.map) { mutableStateOf<Map<Long, MapLive>>(emptyMap()) }
    val data = remember(load.data?.map, live) { load.data?.map?.with(live) }
    val scene = remember(data) { data?.let(::Scene) }
    val stage = rememberMapStage(embedded)
    val space = rememberMapSpace(stage)
    val cam = stage.cam
    val base = if (session.mapSatellite) MapBase.Satellite else MapBase.Street
    val hidden = remember(session.mapHidden, embedded) { if (embedded) setOf(MapLayer.Subs) else MapLayer.entries.filter { it.key in session.mapHidden }.toSet() }

    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = remember(scene, selectedKey, hidden) { scene?.find(selectedKey)?.takeIf { it.layer !in hidden } }
    var focused by rememberSaveable(focus) { mutableStateOf(focus == null) }
    var dialog by remember { mutableStateOf<MapDialog?>(null) }
    // وضع نقطة: إضافة عنصر من طبقة، أو نقل عنصر موجود
    var adding by rememberSaveable { mutableStateOf<MapLayer?>(null) }
    var moving by rememberSaveable { mutableStateOf<String?>(null) }
    val moved = remember(scene, moving) { scene?.find(moving) }
    val aiming = adding != null || moved != null
    var heatOn by rememberSaveable { mutableStateOf(false) }
    var replayOn by rememberSaveable { mutableStateOf(false) }
    val heat = if (heatOn) rememberHeat() else null
    val replay = if (replayOn) rememberReplay() else null
    // وضع النقطة والاستهلاك وإعادة اليوم على المسطّحة وحدها
    val flat = aiming || heatOn || replayOn
    val solid = space.on && !flat
    LaunchedEffect(flat) { if (flat) space.drop() }
    var here by remember { mutableStateOf<MapHere?>(null) }
    val locator = rememberLocator { lat, lng ->
        here = MapHere(lat, lng, 0f)
        val z = maxOf(cam.zoom, 16f)
        val (x, y) = stage.around(mercX(lng), mercY(lat), z, stage.middle)
        stage.move { glide(x, y, z) }
    }

    fun layer(l: MapLayer, on: Boolean) {
        scope.launch { app.session.setMapHidden(if (on) session.mapHidden - l.key else session.mapHidden + l.key) }
    }

    fun pick(m: Mark, zoom: Float = 0f) {
        if (m.layer in hidden) layer(m.layer, true)
        selectedKey = m.key
        if (solid) space.reveal(m, zoom) else stage.reveal(m, zoom)
    }

    /** البيانات كما صارت على الخادم بعد تعديل، قبل أن تُغلق نافذته */
    suspend fun reload() {
        val map = orNull { app.repo.map() } ?: return
        val fresh = if (extra) orNull { app.repo.mapOptions() } else null
        loader.patch { MapLoad(map, fresh ?: it.options) }
    }

    fun act(m: Mark, what: MarkAct) {
        when (what) {
            MarkAct.Open -> when (m) {
                is Mark.Site -> nav.navigate(SiteR(m.s.id))
                is Mark.Router -> nav.navigate(RouterR(m.r.id))
                is Mark.Sub -> nav.navigate(SubscriberR(m.s.id))
                else -> Unit
            }
            MarkAct.Link -> dialog = MapDialog.Link(m)
            MarkAct.Move -> {
                moving = m.key
                selectedKey = null
                stage.move { glide(m.x, m.y, maxOf(cam.zoom, 16f)) }
            }
            MarkAct.Edit -> when (m) {
                is Mark.Site -> nav.navigate(SiteFormR(m.s.id))
                is Mark.Router -> nav.navigate(RouterFormR(m.r.id))
                is Mark.Point -> dialog = MapDialog.Node(m.n, m.lat, m.lng)
                else -> Unit
            }
            MarkAct.Remove -> dialog = MapDialog.Remove(m)
        }
    }

    /** ينقل العنصر إلى ما تحت الدبوس، ويبقى التراجع ممكناً */
    fun place(m: Mark) {
        val (type, id) = when (m) {
            is Mark.Site -> "site" to m.s.id
            is Mark.Router -> "router" to m.r.id
            is Mark.Point -> "node" to m.n.id
            is Mark.Sub -> "subscriber" to m.s.id
            is Mark.Link -> return
        }
        val lat = latOf(cam.y)
        val lng = lngOf(cam.x)
        run.run("move", onDone = {
            moving = null
            selectedKey = m.key
            notice.show("تم حفظ الموقع.", action = "تراجع") {
                app.scope.launch {
                    try {
                        // جهاز كان في مكان موقعه يعود إليه، لا إلى إحداثيات خاصة به
                        if (m is Mark.Router && !m.r.own) app.repo.mapRouterRemove(id) else app.repo.mapMove(type, id, m.lat, m.lng)
                        app.changed()
                        notice.show("تم التراجع", NoticeKind.Info)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        notice.error(e.friendly())
                    }
                }
            }
        }) {
            app.repo.mapMove(type, id, lat, lng).also { reload() }
        }
    }

    /** الدبوس على المكان المطلوب: الموقع يُكمل في نموذجه، والباقي في نافذة هنا */
    fun aimed() {
        val m = moved
        if (m != null) return place(m)
        val lat = latOf(cam.y)
        val lng = lngOf(cam.x)
        when (adding) {
            MapLayer.Sites -> {
                adding = null
                nav.navigate(SiteFormR(lat = coord(lat), lng = coord(lng)))
            }
            MapLayer.Routers -> dialog = MapDialog.Router(lat, lng)
            MapLayer.Nodes -> dialog = MapDialog.Node(null, lat, lng)
            else -> adding = null
        }
    }

    fun back() {
        when {
            aiming -> { adding = null; moving = null }
            selected != null -> selectedKey = null
            replayOn -> replayOn = false
            heatOn -> heatOn = false
            space.open -> space.leave()
            else -> nav.popBackStack()
        }
    }

    // أول فتح: على العنصر المطلوب إن وُجد، ثم العرض المحفوظ، وإلا كل النقاط كما في الموقع
    LaunchedEffect(scene, stage.area, stage.top) {
        val s = scene ?: return@LaunchedEffect
        if (stage.area == IntSize.Zero || (!embedded && stage.top == 0)) return@LaunchedEffect
        if (!focused) {
            focused = true
            s.find(focus)?.let { m ->
                cam.zoom = maxOf(cam.zoom, 17f)
                stage.around(m.x, m.y, cam.zoom).let { (x, y) ->
                    cam.x = x
                    cam.y = y
                }
                cam.placed = true
                if (m.layer in hidden) layer(m.layer, true)
                selectedKey = m.key
            }
        }
        if (!cam.placed) {
            val view = options?.view
            if (view != null && (view.saved || s.marks.isEmpty())) {
                cam.x = mercX(view.lng)
                cam.y = mercY(view.lat)
                cam.zoom = view.zoom.toFloat().coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM.toFloat())
            } else cam.fit(s.marks, stage.frame, stage.w, stage.h, stage.tile)
            cam.placed = true
        }
    }
    // موقع أُضيف من الخريطة يُختار عند العودة إليها
    LaunchedEffect(Unit) { nav.currentBackStackEntry?.savedStateHandle?.remove<String>(MAP_PICK)?.let { selectedKey = it } }

    // البلاطات الظاهرة، الأقرب للوسط أولاً
    val drawn = scene != null && (scene.marks.isNotEmpty() || can?.manage == true)
    LaunchedEffect(tiles, base, stage.area, drawn, solid) {
        if (stage.area == IntSize.Zero || !drawn) return@LaunchedEffect
        if (solid) snapshotFlow { space.cells() }.collect { cells -> tiles.want(cells.flatMap { base.layers(it.z, it.x, it.y) }) }
        snapshotFlow { Triple(cam.x, cam.y, cam.zoom) }.collect { (x, y, z) ->
            val r = tileRange(x, y, z, stage.w, stage.h, stage.tile)
            val n = 1 shl r.z
            val cells = ArrayList<IntOffset>()
            for (ty in r.y0..r.y1) for (tx in r.x0..r.x1) cells += IntOffset(tx, ty)
            cells.sortBy { t -> (t.x + 0.5 - x * n).let { it * it } + (t.y + 0.5 - y * n).let { it * it } }
            tiles.want(cells.flatMap { base.layers(r.z, it.x, it.y) })
        }
    }
    DisposableEffect(tiles) { onDispose { tiles.release() } }
    RefreshOnReturn { loader.refresh(silent = true) }
    Every(30_000, enabled = extra && data != null) { orNull { app.repo.mapLive() }?.let { list -> live = list.associateBy { it.id } } }
    Every(if (extra) 600_000 else 30_000, enabled = embedded) { loader.tick() }
    BackHandler(enabled = aiming || selected != null || replayOn || heatOn || space.open) { back() }

    val panel = when {
        moved != null -> MapPanel.Aim(moved.name, "حفظ المكان")
        adding != null -> MapPanel.Aim(
            when (adding) {
                MapLayer.Sites -> "موقع جديد"
                MapLayer.Routers -> "جهاز MikroTik"
                else -> "راوتر جديد"
            },
            "هنا",
        )
        replayOn -> MapPanel.Replay
        selected != null -> MapPanel.Item(selected)
        heatOn -> MapPanel.Heat
        else -> MapPanel.None
    }
    // بطاقة تبقى فوق الخريطة: تخرج الشبكة من تحتها. وبطاقة عنصر فوقها لا تحرّك شيئاً
    LaunchedEffect(stage, stage.area, stage.top, panel::class) {
        if (stage.area == IntSize.Zero || stage.top == 0) return@LaunchedEffect
        when (panel) {
            MapPanel.Heat, MapPanel.Replay -> stage.cover(true)
            is MapPanel.Item -> Unit
            is MapPanel.Aim -> stage.cover(false, still = moved != null)
            MapPanel.None -> stage.cover(false)
        }
    }

    Backdrop {
        when {
            scene != null && solid && drawn -> MapSpaceCanvas(space, stage, scene, MapPaint(hidden = hidden, labels = session.mapLabels, selected = selected, here = here), base, tiles) { m ->
                if (m != null) pick(m) else selectedKey = null
            }
            scene != null && drawn -> MapCanvas(
                stage, scene,
                MapPaint(
                    hidden = hidden, labels = session.mapLabels, selected = selected, ghost = moved?.key, heat = heat?.load?.data?.takeIf { !replayOn },
                    replay = replay?.let { r -> r.load.data?.let { ReplayFrame(it, r.clock.slot.coerceAtLeast(0)) } }, here = here,
                ),
                base, tiles,
            ) { m, pos ->
                when {
                    // في وضع نقطة: المكان المضغوط يصير تحت الدبوس
                    aiming -> stage.move {
                        val world = worldPx(cam.zoom, tile)
                        glide(cam.x + (pos.x - w / 2) / world, cam.y + (pos.y - h / 2) / world, cam.zoom)
                    }
                    replayOn -> Unit
                    m != null -> pick(m)
                    else -> selectedKey = null
                }
            }
            load.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ErrorState(load.error ?: "", { loader.refresh() }) }
            scene != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyState(Lucide.Map, "لا توجد مواقع على الخريطة") }
        }
        if (aiming && drawn) {
            val (icon, tint) = moved?.let { markLook(it) } ?: when (adding) {
                MapLayer.Sites -> Lucide.RadioTower to c.primary
                MapLayer.Routers -> Lucide.Router to c.success
                else -> Lucide.Wifi to NodeColor
            }
            AimPin(icon, tint, stage.touched)
        }

        val low = stage.low
        // الشريط العلوي، بتدرّج يفصله عن الخريطة. وعلى هاتف بالعرض تقف الطبقات في سطر العنوان
        val chips = data?.takeIf { !aiming && !replayOn }
        if (!embedded) Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { stage.top = it.height }
                .background(Brush.verticalGradient(listOf(c.bg.copy(alpha = 0.94f), c.bg.copy(alpha = 0.72f), Color.Transparent)))
                .statusBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundIcon(Lucide.ChevronRight, { if (aiming || replayOn) back() else nav.popBackStack() }, label = "رجوع")
                Text("الخريطة", style = Theme.t.title, color = c.text, modifier = (if (low && chips != null) Modifier else Modifier.weight(1f)).padding(start = 2.dp))
                if (low && chips != null) Box(Modifier.weight(1f).padding(horizontal = 6.dp)) { LayerChips(chips, hidden, session.can("subscribers.view"), ::layer) }
                if (drawn && !aiming && !replayOn && scene.marks.isNotEmpty()) RoundIcon(Lucide.Search, { dialog = MapDialog.Find }, label = "بحث في الخريطة")
                if (drawn) RoundIcon(Lucide.Layers, { dialog = MapDialog.Layers }, tint = if (session.mapSatellite || hidden.isNotEmpty()) c.primary else c.text, label = "الطبقات")
                if (!aiming) RoundIcon(Lucide.RefreshCw, { loader.refresh() }, label = "تحديث")
            }
            if (!low && chips != null) {
                Spacer(Modifier.height(10.dp))
                LayerChips(chips, hidden, session.can("subscribers.view"), ::layer)
            }
        }

        val buttons = @Composable {
            if (solid) Compass(space)
            if (!embedded && !flat && scene?.marks.orEmpty().isNotEmpty()) SpaceSwitch(space.open) { if (space.open) space.leave() else space.enter() }
            if (scene != null && scene.marks.isNotEmpty() && !aiming) MapButton(Lucide.Maximize2, "كل الشبكة") {
                // تُغلق البطاقة فلا تغطي أطراف الشبكة
                selectedKey = null
                if (solid) space.fit(scene) else stage.fit(scene.marks)
            }
            if (!embedded) Box(contentAlignment = Alignment.Center) {
                MapButton(Lucide.LocateFixed, "موقعي الحالي", if (locator.busy) c.textFaint else if (here != null) c.primary else c.text, locator.find)
                if (locator.busy) CircularProgressIndicator(Modifier.size(36.dp), color = c.primary, strokeWidth = 2.dp)
            }
            MapButton(Lucide.Plus, "تكبير") { stage.step(1) }
            MapButton(Lucide.Minus, "تصغير") { stage.step(-1) }
        }
        val tools = @Composable {
            if (drawn) Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.Bottom) {
                    if (can?.manage == true && panel == MapPanel.None) AppIcon(Lucide.Plus, c.primary, 56.dp, CircleShape, label = "إضافة إلى الخريطة") { dialog = MapDialog.Add }
                    Spacer(Modifier.weight(1f))
                    if (low) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
                    else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
                }
                Attribution(base, Modifier.align(Alignment.End))
            }
        }
        val card = @Composable { modifier: Modifier ->
            AnimatedContent(
                panel, contentKey = { it::class }, contentAlignment = Alignment.BottomCenter, label = "panel",
                transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut()) using SizeTransform(clip = false) },
            ) { p ->
                if (p == MapPanel.None || scene == null) Spacer(if (low) Modifier else Modifier.fillMaxWidth())
                else Glass(modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    when (p) {
                        is MapPanel.Item -> MarkCard(p.mark, scene, can, session.has("sites"), { pick(it) }, { act(p.mark, it) }, { selectedKey = null })
                        is MapPanel.Aim -> AimCard(p.title, latOf(cam.y), lngOf(cam.x), p.action, run.isBusy("move"), ::back, ::aimed)
                        MapPanel.Heat -> HeatCard(heat?.load ?: Load(), { heat?.loader?.refresh() }, { heatOn = false })
                        MapPanel.Replay -> if (replay != null) ReplayCard(replay.load, replay.clock, replay::day, { replay.loader.refresh() }, { replayOn = false })
                        MapPanel.None -> Unit
                    }
                }
            }
        }
        val bottom = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
        if (low) Row(bottom, verticalAlignment = Alignment.Bottom) {
            // الدبوس وسط الشاشة، فبطاقته أضيق حتى لا تغطيه
            val side = if (panel is MapPanel.Aim) minOf(stage.side, stage.w / 2 - 30 * stage.dp) else stage.side
            card(Modifier.width((side / stage.dp).dp).verticalScroll(rememberScrollState()))
            Box(Modifier.weight(1f)) { tools() }
        } else Column(bottom, horizontalAlignment = Alignment.CenterHorizontally) {
            tools()
            card(Modifier.widthIn(max = 620.dp).fillMaxWidth())
        }
    }

    val open = dialog
    if (open != null && scene != null && data != null) MapDialogs(
        open, scene, data, options, hidden, run, onDismiss = { dialog = null },
        layers = LayerTools(
            onHeat = if (extra && !replayOn && !aiming) ({ dialog = null; selectedKey = null; heatOn = true }) else null,
            onReplay = if (extra && !replayOn && !aiming) ({ dialog = null; selectedKey = null; heatOn = false; replayOn = true }) else null,
            onSaveView = if (can?.manage == true) ({
                dialog = null
                run.run("view") { app.repo.mapSaveView(latOf(cam.y), lngOf(cam.x), cam.zoom.roundToInt()) }
            }) else null,
        ),
        onLayer = ::layer,
        onFind = { dialog = null; pick(it, 16f) },
        onAdd = { l -> dialog = null; selectedKey = null; heatOn = false; adding = l },
        onRouter = { id, name, lat, lng ->
            run.run("place", onDone = { dialog = null; adding = null; selectedKey = "router:$id" }) { app.repo.mapRouterPlace(id, name, lat, lng).also { reload() } }
        },
        onNewRouter = { lat, lng -> dialog = null; adding = null; nav.navigate(RouterFormR(lat = coord(lat), lng = coord(lng))) },
        onNode = { node, name, lat, lng ->
            run.run("place", onDone = { r -> dialog = null; adding = null; (node?.id ?: r.raw.long("id"))?.let { selectedKey = "node:$it" } }) {
                (if (node == null) app.repo.mapNodeSave(null, name, lat, lng) else app.repo.mapNodeSave(node.id, name)).also { reload() }
            }
        },
        onLink = { a, b, type, capacity, label ->
            run.run("link", onDone = { r ->
                dialog = null
                // رابط بين موقعين برقمه، وغيره بصيغة m3
                r.raw.long("id")?.let { selectedKey = if (a is Mark.Site && b is Mark.Site) "link:$it" else "link:m$it" }
            }) { app.repo.mapLinkAdd(a.key, b.key, type, capacity, label).also { reload() } }
        },
        onRemove = { m ->
            dialog = null
            run.run("remove", onDone = { if (m !is Mark.Router) selectedKey = null }) {
                when (m) {
                    is Mark.Router -> app.repo.mapRouterRemove(m.r.id)
                    is Mark.Point -> app.repo.mapNodeDelete(m.n.id)
                    is Mark.Link -> app.repo.mapLinkDelete(m.l.id)
                    else -> error("لا يُحذف من هنا")
                }.also { reload() }
            }
        },
    )
}

@Composable
private fun MapDialogs(
    open: MapDialog, scene: Scene, data: MapData, options: MapOptions?, hidden: Set<MapLayer>, run: Runner, layers: LayerTools, onDismiss: () -> Unit,
    onLayer: (MapLayer, Boolean) -> Unit, onFind: (Mark) -> Unit, onAdd: (MapLayer) -> Unit,
    onRouter: (id: Long, name: String, lat: Double, lng: Double) -> Unit, onNewRouter: (lat: Double, lng: Double) -> Unit,
    onNode: (node: MapNode?, name: String, lat: Double, lng: Double) -> Unit,
    onLink: (a: Mark, b: Mark, type: String, capacity: String, label: String) -> Unit, onRemove: (Mark) -> Unit,
) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val session by app.session.state.collectAsState()
    var linking by remember { mutableStateOf(false) }
    when {
        linking || open is MapDialog.Link -> LinkSheet(scene, (open as? MapDialog.Link)?.from, options?.linkTypes.orEmpty(), run, onDismiss, onLink)
        open == MapDialog.Layers -> LayersSheet(
            data, hidden, session.mapLabels, session.mapSatellite, session.can("subscribers.view"), layers,
            { scope.launch { app.session.setMapSatellite(it) } }, onLayer, { scope.launch { app.session.setMapLabels(it) } }, onDismiss,
        )
        open == MapDialog.Find -> FindSheet(scene, onDismiss, onFind)
        open == MapDialog.Add -> AddSheet(onAdd, if (scene.marks.count { it !is Mark.Sub } > 1) ({ linking = true }) else null, onDismiss)
        open is MapDialog.Router && options != null -> PlaceRouterSheet(
            options, open.lat, open.lng, run, if (options.can.rename) ({ onNewRouter(open.lat, open.lng) }) else null, onDismiss,
        ) { id, name -> onRouter(id, name, open.lat, open.lng) }
        open is MapDialog.Node -> NodeSheet(open.node, open.lat, open.lng, run, onDismiss) { name -> onNode(open.node, name, open.lat, open.lng) }
        open is MapDialog.Remove -> when (val m = open.mark) {
            is Mark.Router -> Confirm(
                "إزالة الجهاز من الخريطة؟", "يبقى الجهاز في النظام، ويعود إلى موقع برجه إن كان له برج.", "إزالة", danger = true, icon = Lucide.MapPinOff, onDismiss = onDismiss,
            ) { onRemove(m) }
            is Mark.Link -> Confirm("حذف هذا الرابط؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = onDismiss) { onRemove(m) }
            else -> Confirm("حذف ${Fmt.iso(m.name)}؟", "تُحذف معه روابطه على الخريطة.", "حذف", danger = true, icon = Lucide.Trash2, onDismiss = onDismiss) { onRemove(m) }
        }
    }
}

/** زر فوق الخريطة: خلفيته معتمة فيبقى واضحاً فوق ما يمر تحته */
@Composable
private fun MapButton(icon: ImageVector, label: String, tint: Color = Theme.c.text, onClick: () -> Unit) =
    RoundIcon(icon, onClick, Modifier.shadow(4.dp, CircleShape).background(Theme.c.surface, CircleShape), tint, label = label)

/** ما على الخريطة بأعداده، والضغط على كل واحد يخفي طبقته أو يظهرها */
@Composable
private fun LayerChips(data: MapData, hidden: Set<MapLayer>, subscribers: Boolean, onLayer: (MapLayer, Boolean) -> Unit) {
    val c = Theme.c
    Row(Modifier.sideScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        @Composable
        fun chip(l: MapLayer, text: String, icon: ImageVector, tint: Color) {
            val on = l !in hidden
            // أرضية مصمتة: العلامات تمرّ تحت الشريط
            val base = Modifier.clip(CircleShape).background(c.surface).semantics { stateDescription = if (on) "ظاهر" else "مخفي" }
            ActionChip(text, icon, { onLayer(l, !on) }, base, if (on) tint else c.textFaint)
        }
        if (data.sites.isNotEmpty()) chip(MapLayer.Sites, "${Fmt.int(data.sites.size)} موقع", Lucide.RadioTower, c.primary)
        if (data.routers.isNotEmpty()) chip(MapLayer.Routers, "${data.routers.count { it.status == "online" }}/${data.routers.size} جهاز", Lucide.Router, c.success)
        if (subscribers && data.subscribers.isNotEmpty()) chip(MapLayer.Subs, "${Fmt.int(data.subscribers.size)} مشترك", Lucide.Users, c.accent)
        if (data.nodes.isNotEmpty()) chip(MapLayer.Nodes, "${Fmt.int(data.nodes.size)} راوتر", Lucide.Wifi, c.ink(NodeColor))
        if (data.links.isNotEmpty()) chip(MapLayer.Links, "${Fmt.int(data.links.size)} رابط", Lucide.Waypoints, c.violet)
    }
}

/** نسبة الخريطة لمصدرها، كما يطلب */
@Composable
private fun Attribution(base: MapBase, modifier: Modifier = Modifier) {
    val c = Theme.c
    val context = LocalContext.current
    Text(
        base.attribution, style = Theme.t.caption.copy(fontSize = 10.sp, textDirection = TextDirection.Ltr), color = c.textDim,
        modifier = modifier
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(c.surface.copy(alpha = 0.86f))
            .then(if (base == MapBase.Street) Modifier.clickable { Launch.web(context, "https://www.openstreetmap.org/copyright") } else Modifier)
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

private class HeatLoad(val load: Load<MapHeat>, val loader: Loader<MapHeat>)

@Composable
private fun rememberHeat(): HeatLoad {
    val app = LocalApp.current
    val (state, loader) = rememberLoader("map-heat") { app.repo.mapHeat() }
    LaunchedEffect(loader) { loader.refresh(silent = true) }
    val load by state
    return HeatLoad(load, loader)
}

private class ReplayLoad(val load: Load<MapReplay>, val loader: Loader<MapReplay>, val clock: ReplayClock) {
    fun day(date: String) {
        clock.playing = false
        clock.slot = -1
        clock.date = date
        loader.set("date", date)
    }
}

@Composable
private fun rememberReplay(): ReplayLoad {
    val app = LocalApp.current
    val clock = rememberSaveable(saver = ReplayClock.Saver) { ReplayClock() }
    val loader = rememberParamLoader("map-replay", mapOf("date" to clock.date)) { app.repo.mapReplay(it["date"] as String?) }
    val load by loader.state.collectAsState()
    // فُتحت من جديد: تبدأ باليوم الحالي، لا بيوم بقي من المرة السابقة
    LaunchedEffect(loader) { if (loader.params.value["date"] != clock.date) loader.set("date", clock.date) else loader.refresh(silent = true) }
    LaunchedEffect(load.data, load.loading) {
        val now = loader.state.value
        val day = now.data ?: return@LaunchedEffect
        // اليوم الحالي يبدأ من الآن، وما مضى من بدايته
        if (!now.loading && clock.slot < 0) clock.slot = if (day.date == day.max) day.last(System.currentTimeMillis()) else 0
    }
    return ReplayLoad(load, loader, clock)
}
