package com.madixnexus.desktop.ui.screens.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.map.MAP_MAX_ZOOM
import com.madixnexus.desktop.core.map.MAP_MIN_ZOOM
import com.madixnexus.desktop.core.map.MapBase
import com.madixnexus.desktop.core.map.TileStore
import com.madixnexus.desktop.core.map.darkTiles
import com.madixnexus.desktop.core.map.fitZoom
import com.madixnexus.desktop.core.map.mercX
import com.madixnexus.desktop.core.map.mercY
import com.madixnexus.desktop.core.map.tileRange
import com.madixnexus.desktop.core.map.worldPx
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.data.MapData
import com.madixnexus.desktop.data.MapNode
import com.madixnexus.desktop.data.MapRouter
import com.madixnexus.desktop.data.MapSite
import com.madixnexus.desktop.data.MapSub
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.ErrorState
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.isRootPage
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.SiteR
import com.madixnexus.desktop.ui.nav.SubscriberR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.log2
import kotlin.math.roundToInt

/** مخزن البلاطات؛ تستبدله الاختبارات ببلاطات مولّدة */
internal val LocalTiles = staticCompositionLocalOf<TileStore?> { null }

private sealed interface Node {
    val x: Double
    val y: Double

    /** صيغة الموقع: sub:12 أو site:3 أو router:7 أو node:2 */
    val key: String
        get() = when (this) {
            is Site -> "site:${s.id}"
            is Router -> "router:${r.id}"
            is Point -> "node:${n.id}"
            is Sub -> "sub:${s.id}"
        }

    /** [state] حالة الموقع من أجهزته كما في الموقع: 1 تعمل، -1 فيها جهاز منقطع، 0 بلا حالة */
    data class Site(override val x: Double, override val y: Double, val s: MapSite, val state: Int) : Node

    /** [atSite] الجهاز بلا إحداثيات خاصة، فيُرسم فوق موقعه تماماً */
    data class Router(override val x: Double, override val y: Double, val r: MapRouter, val atSite: Boolean) : Node
    data class Point(override val x: Double, override val y: Double, val n: MapNode) : Node
    data class Sub(override val x: Double, override val y: Double, val s: MapSub) : Node
}

private class Line(val ax: Double, val ay: Double, val bx: Double, val by: Double, val type: String)

private class Placed(val nodes: List<Node>, val lines: List<Line>) {
    val minX = nodes.minOf { it.x }
    val maxX = nodes.maxOf { it.x }
    val minY = nodes.minOf { it.y }
    val maxY = nodes.maxOf { it.y }
    val sites = nodes.filterIsInstance<Node.Site>().associateBy { it.s.id }

    /** أجهزة كل موقع، لبطاقته: المتراكبة في مكانه لا يصل إليها الضغط إلا منها */
    val routersAt = nodes.filterIsInstance<Node.Router>().filter { it.r.siteId != null }.groupBy { it.r.siteId }
}

/** النقاط على مربع العالم بإسقاط ميركاتور، كبلاطات الخريطة، مرتبة للرسم من الأسفل للأعلى كطبقات خريطة الموقع */
private fun place(d: MapData): Placed? {
    fun ok(lat: Double, lng: Double) = lat != 0.0 || lng != 0.0
    val nodes = buildList<Node> {
        d.subscribers.filter { ok(it.lat, it.lng) }.forEach { add(Node.Sub(mercX(it.lng), mercY(it.lat), it)) }
        d.sites.filter { ok(it.lat, it.lng) }.forEach { s ->
            val mine = d.routers.filter { it.siteId == s.id }
            val state = when {
                mine.any { it.status == "offline" } -> -1
                mine.any { it.status == "online" } -> 1
                else -> 0
            }
            add(Node.Site(mercX(s.lng), mercY(s.lat), s, state))
        }
        d.nodes.filter { ok(it.lat, it.lng) }.forEach { add(Node.Point(mercX(it.lng), mercY(it.lat), it)) }
        val siteAt = d.sites.associateBy { it.id }
        d.routers.filter { ok(it.lat, it.lng) }.forEach { r ->
            val home = siteAt[r.siteId]
            add(Node.Router(mercX(r.lng), mercY(r.lat), r, atSite = home != null && home.lat == r.lat && home.lng == r.lng))
        }
    }
    if (nodes.isEmpty()) return null
    val lines = d.links.filter { ok(it.a.lat, it.a.lng) && ok(it.b.lat, it.b.lng) }
        .map { Line(mercX(it.a.lng), mercY(it.a.lat), mercX(it.b.lng), mercY(it.b.lat), it.type) }
    return Placed(nodes, lines)
}

/** موضع الخريطة: مركزها من مربع العالم وتكبيرها. يبقى عند العودة للصفحة */
@Stable
private class Camera(x: Double = 0.5, y: Double = 0.5, zoom: Float = MAP_MIN_ZOOM, placed: Boolean = false) {
    var x by mutableDoubleStateOf(x)
    var y by mutableDoubleStateOf(y)
    var zoom by mutableFloatStateOf(zoom)

    /** وُضعت على النقاط أول مرة، فلا يُعاد ذلك بعد التحديث */
    var placed by mutableStateOf(placed)

    fun pan(dx: Float, dy: Float, tile: Float) {
        val world = worldPx(zoom, tile)
        x = (x - dx / world).coerceIn(0.0, 1.0)
        y = (y - dy / world).coerceIn(0.0, 1.0)
    }

    /** تكبير تبقى معه نقطة الشاشة (ax, ay) مكانها */
    fun zoomAt(z: Float, ax: Float, ay: Float, w: Float, h: Float, tile: Float) {
        val next = z.coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM.toFloat())
        val before = worldPx(zoom, tile)
        val after = worldPx(next, tile)
        val px = x + (ax - w / 2) / before
        val py = y + (ay - h / 2) / before
        zoom = next
        x = (px - (ax - w / 2) / after).coerceIn(0.0, 1.0)
        y = (py - (ay - h / 2) / after).coerceIn(0.0, 1.0)
    }

    /** كل النقاط في المساحة الظاهرة بين الشريط العلوي [top] وأسفل الشاشة، بحواف [pad] */
    fun fit(p: Placed, w: Float, h: Float, top: Float, pad: Float, tile: Float) {
        val aw = (w - 2 * pad).coerceAtLeast(1f)
        val ah = (h - top - 2 * pad).coerceAtLeast(1f)
        zoom = fitZoom(p.maxX - p.minX, p.maxY - p.minY, aw, ah, tile)
        val world = worldPx(zoom, tile)
        x = (p.minX + p.maxX) / 2
        y = ((p.minY + p.maxY) / 2 - (top + pad + ah / 2 - h / 2) / world).coerceIn(0.0, 1.0)
    }

    companion object {
        val Saver = listSaver<Camera, Double>(
            save = { listOf(it.x, it.y, it.zoom.toDouble(), if (it.placed) 1.0 else 0.0) },
            restore = { Camera(it[0], it[1], it[2].toFloat(), it[3] == 1.0) },
        )
    }
}

private val SiteTop = Color(0xFF2453D6)
private val SiteBottom = Color(0xFF1E3A8A)
private val NodeColor = Color(0xFF0D9488)
private val Picked = Color(0xFFF59E0B)

/**
 * خريطة الشبكة. [embedded]: داخل صفحة أخرى (غرفة التحكم): بلا شريط علوي، وبلا المشتركين في البداية، وتتحدّث وحدها.
 */
@Composable
fun MapScreen(focus: String? = null, embedded: Boolean = false) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val c = Theme.c
    val tiles = LocalTiles.current ?: app.tiles
    val scope = rememberCoroutineScope()
    val (state, loader) = rememberLoader("map") { app.repo.map() }
    val session by app.session.state.collectAsState()
    val canSites = session.has("sites")
    val base = if (session.mapSatellite) MapBase.Satellite else MapBase.Street
    val load by state
    val data = load.data
    val placed = remember(data) { data?.let(::place) }
    val cam = rememberSaveable(saver = Camera.Saver) { Camera() }
    var selected by remember { mutableStateOf<Node?>(null) }
    var showSubs by rememberSaveable { mutableStateOf(!embedded) }
    var canvas by remember { mutableStateOf(IntSize.Zero) }
    var topBar by remember { mutableIntStateOf(0) }
    var focused by rememberSaveable(focus) { mutableStateOf(focus == null) }
    var motion by remember { mutableStateOf<Job?>(null) }
    // مواضع الأسماء المرسومة، للضغط عليها
    val labelHits = remember { ArrayList<Pair<Rect, Node>>() }
    val last = remember { LastNode() }
    val tilePx = with(density) { 256.dp.toPx() }
    val pad = with(density) { 40.dp.toPx() }
    val decay = rememberSplineBasedDecay<Offset>()
    val measurer = rememberTextMeasurer()
    val pulse = rememberInfiniteTransition(label = "map")
    val p by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "p")

    // الوضع الداكن يقلب ألوان الخريطة كما في الموقع، والقمر الصناعي يبقى كما هو
    val filter = remember(c.dark, c.bg, base) { if (c.dark && base == MapBase.Street) darkTiles(black = c.bg == Color.Black) else null }
    val mapBg = when {
        c.bg == Color.Black -> Color.Black
        c.dark -> Color(0xFF0B1020)
        else -> Color(0xFFE9EEF6)
    }
    val icons = SiteIcons(
        rememberVectorPainter(Lucide.RadioTower), rememberVectorPainter(Lucide.SatelliteDish), rememberVectorPainter(Lucide.Building2),
        rememberVectorPainter(Lucide.Archive), rememberVectorPainter(Lucide.MapPin), rememberVectorPainter(Lucide.Router),
    )
    val caption = Theme.t.caption
    val labels: Map<Node, TextLayoutResult> = remember(placed, session.mapLabels, c, density, caption) {
        if (placed == null || !session.mapLabels) emptyMap()
        else {
            val style = caption.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, lineHeight = 15.sp)
            val max = Constraints(maxWidth = with(density) { 170.dp.roundToPx() })
            // الجهاز المرسوم فوق موقعه يكفيه اسم الموقع، واسمه في بطاقة الموقع
            placed.nodes.filter { it !is Node.Sub && !(it is Node.Router && it.atSite) }.associateWith { n ->
                val name = when (n) {
                    is Node.Site -> n.s.name
                    is Node.Router -> n.r.name
                    is Node.Point -> n.n.name
                    is Node.Sub -> n.s.name
                }
                val ink = when {
                    n is Node.Site -> Color.White
                    c.dark -> Color(0xFFF1F5F9)
                    else -> Color(0xFF0F172A)
                }
                measurer.measure(name, style.copy(color = ink), overflow = TextOverflow.Ellipsis, maxLines = 1, constraints = max)
            }
        }
    }

    fun size() = Size(canvas.width.toFloat(), canvas.height.toFloat())

    suspend fun zoomTo(target: Float, at: Offset) {
        val (w, h) = size()
        animate(cam.zoom, target.coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM.toFloat()), animationSpec = tween(280, easing = FastOutSlowInEasing)) { z, _ ->
            cam.zoomAt(z, at.x, at.y, w, h, tilePx)
        }
    }

    suspend fun fling(v: Velocity) {
        var prev = Offset.Zero
        AnimationState(Offset.VectorConverter, Offset.Zero, AnimationVector2D(v.x, v.y)).animateDecay(decay) {
            val d = value - prev
            prev = value
            cam.pan(d.x, d.y, tilePx)
        }
    }

    fun move(block: suspend () -> Unit) {
        motion?.cancel()
        motion = scope.launch { block() }
    }

    /** انتقال ناعم إلى مركز وتكبير */
    suspend fun glide(tx: Double, ty: Double, tz: Float) {
        val x0 = cam.x
        val y0 = cam.y
        val z0 = cam.zoom
        animate(0f, 1f, animationSpec = tween(450, easing = FastOutSlowInEasing)) { t, _ ->
            cam.zoom = z0 + (tz - z0) * t
            cam.x = x0 + (tx - x0) * t
            cam.y = (y0 + (ty - y0) * t).coerceIn(0.0, 1.0)
        }
    }

    /** يختار العنصر، وإن كان خارج الشاشة أو تحت مكان البطاقة تنتقل الخريطة إليه */
    fun show(n: Node) {
        selected = n
        val (w, h) = size()
        val world = worldPx(cam.zoom, tilePx)
        val sx = ((n.x - cam.x) * world + w / 2).toFloat()
        val sy = ((n.y - cam.y) * world + h / 2).toFloat()
        if (sx < pad || sx > w - pad || sy < topBar + pad || sy > h * 0.55f) move { glide(n.x, n.y + h * 0.08 / world, cam.zoom) }
    }

    fun hit(pl: Placed, pos: Offset): Node? {
        val (w, h) = size()
        val world = worldPx(cam.zoom, tilePx)
        fun dist(n: Node) = hypot(((n.x - cam.x) * world + w / 2).toFloat() - pos.x, ((n.y - cam.y) * world + h / 2).toFloat() - pos.y)
        fun r(n: Node) = with(density) { radius(n).toPx() }
        val shown = pl.nodes.filter { showSubs || it !is Node.Sub }
        val near = with(density) { 4.dp.toPx() }
        // العلامة المرسومة فوق غيرها أولاً كما في الموقع، ومربع الموقع بزواياه
        shown.asReversed().firstOrNull { n ->
            if (n is Node.Site) {
                abs(((n.x - cam.x) * world + w / 2).toFloat() - pos.x) <= r(n) + near && abs(((n.y - cam.y) * world + h / 2).toFloat() - pos.y) <= r(n) + near
            } else dist(n) <= r(n) + near
        }?.let { return it }
        // اسم العلامة يفتحها أيضاً، فيصل للموقع ولو غطّاه جهاز في مكانه
        labelHits.firstOrNull { it.first.contains(pos) }?.let { return it.second }
        val slack = with(density) { 14.dp.toPx() }
        return shown.filter { dist(it) <= r(it) + slack }.minByOrNull { dist(it) - if (it is Node.Sub) 0f else slack }
    }

    // أول فتح: على العنصر المطلوب إن وُجد، وإلا كل النقاط كما في الموقع
    LaunchedEffect(placed, canvas, topBar) {
        val pl = placed ?: return@LaunchedEffect
        if (canvas == IntSize.Zero || topBar == 0) return@LaunchedEffect
        val (w, h) = size()
        if (!focused) {
            focused = true
            focusNode(pl, focus)?.let { n ->
                cam.zoom = maxOf(cam.zoom, 17f)
                cam.x = n.x
                cam.y = (n.y + h * 0.08f / worldPx(cam.zoom, tilePx)).coerceIn(0.0, 1.0)
                cam.placed = true
                selected = n
            }
        }
        if (!cam.placed) {
            cam.fit(pl, w, h, topBar.toFloat(), pad, tilePx)
            cam.placed = true
        }
    }

    // بعد التحديث تبقى البطاقة على العنصر نفسه ببياناته الجديدة
    LaunchedEffect(placed) {
        val s = selected ?: return@LaunchedEffect
        selected = placed?.nodes?.firstOrNull { it.key == s.key }
    }

    // البلاطات الظاهرة، الأقرب للوسط أولاً
    LaunchedEffect(tiles, base, canvas, placed != null) {
        if (canvas == IntSize.Zero || placed == null) return@LaunchedEffect
        snapshotFlow { Triple(cam.x, cam.y, cam.zoom) }.collect { (x, y, z) ->
            val (w, h) = size()
            val r = tileRange(x, y, z, w, h, tilePx)
            val n = 1 shl r.z
            val cells = ArrayList<IntOffset>()
            for (ty in r.y0..r.y1) for (tx in r.x0..r.x1) cells += IntOffset(tx, ty)
            cells.sortBy { t -> (t.x + 0.5 - x * n).let { it * it } + (t.y + 0.5 - y * n).let { it * it } }
            tiles.want(cells.flatMap { base.layers(r.z, it.x, it.y) })
        }
    }
    DisposableEffect(tiles) { onDispose { tiles.release() } }
    Every(30_000, enabled = embedded) { loader.refresh(silent = true) }

    Backdrop {
        when {
            placed != null -> Canvas(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvas = it }
                    .pointerInput(tiles) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            motion?.cancel()
                            val tracker = VelocityTracker()
                            var moving = false
                            var pinched = false
                            var pan = Offset.Zero
                            var zoom = 1f
                            var anchor = Offset.Unspecified
                            do {
                                val e = awaitPointerEvent()
                                if (e.changes.any { it.isConsumed }) break
                                val zoomChange = e.calculateZoom()
                                val panChange = e.calculatePan()
                                if (!moving) {
                                    zoom *= zoomChange
                                    pan += panChange
                                    if (abs(1 - zoom) * e.calculateCentroidSize(useCurrent = false) > slop || pan.getDistance() > slop) moving = true
                                }
                                if (moving) {
                                    val centroid = e.calculateCentroid(useCurrent = false)
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    if (zoomChange != 1f && centroid.isSpecified) {
                                        anchor = centroid
                                        cam.zoomAt(cam.zoom + log2(zoomChange), centroid.x, centroid.y, w, h, tilePx)
                                    }
                                    if (panChange != Offset.Zero) cam.pan(panChange.x, panChange.y, tilePx)
                                    e.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                                val down = e.changes.filter { it.pressed }
                                if (down.size > 1) pinched = true
                                if (down.size == 1) tracker.addPosition(down[0].uptimeMillis, down[0].position) else tracker.resetTracking()
                            } while (e.changes.any { it.pressed })
                            when {
                                // بعد القرص تستقر على أقرب مستوى بلاطات فتظهر حادة، كالموقع
                                pinched && anchor.isSpecified -> move { zoomTo(cam.zoom.roundToInt().toFloat(), anchor) }
                                moving && !pinched -> tracker.calculateVelocity().takeIf { hypot(it.x, it.y) > 300f }?.let { v -> move { fling(v) } }
                            }
                        }
                    }
                    .pointerInput(placed, showSubs) {
                        detectTapGestures(
                            onDoubleTap = { pos -> move { zoomTo(cam.zoom.roundToInt() + 1f, pos) } },
                            onTap = { pos -> hit(placed, pos)?.let(::show) ?: run { selected = null } },
                        )
                    },
            ) {
                val w = size.width
                val h = size.height
                val world = worldPx(cam.zoom, tilePx)
                fun sx(x: Double) = ((x - cam.x) * world + w / 2).toFloat()
                fun sy(y: Double) = ((y - cam.y) * world + h / 2).toFloat()
                fun at(n: Node) = Offset(sx(n.x), sy(n.y))
                val margin = 60.dp.toPx()
                fun visible(o: Offset) = o.x > -margin && o.y > -margin && o.x < w + margin && o.y < h + margin

                drawRect(mapBg)
                // قراءة الإصدار تعيد الرسم حين تصل بلاطة
                if (tiles.version >= 0) drawTiles(tiles, base, cam.x, cam.y, cam.zoom, tilePx, filter)

                placed.lines.forEach { l ->
                    val a = Offset(sx(l.ax), sy(l.ay))
                    val b = Offset(sx(l.bx), sy(l.by))
                    if (maxOf(a.x, b.x) < 0 || minOf(a.x, b.x) > w || maxOf(a.y, b.y) < 0 || minOf(a.y, b.y) > h) return@forEach
                    drawLink(l.type, a, b, p)
                }
                placed.nodes.forEach { n ->
                    val o = at(n)
                    if (!visible(o)) return@forEach
                    when (n) {
                        is Node.Sub -> if (showSubs) drawSub(n.s, o, Status.subscriber(c, n.s.state).color)
                        is Node.Point -> drawRouterMark(o, 12.dp.toPx(), NodeColor, icons.router, pulse = null)
                        is Node.Site -> drawSite(n, o, icons, p)
                        is Node.Router -> drawRouterMark(o, 13.dp.toPx(), Status.router(c, n.r.status).color, icons.router, pulse = p.takeIf { n.r.status == "offline" })
                    }
                }
                selected?.let { n ->
                    val o = at(n)
                    when {
                        n is Node.Site -> {
                            val half = radius(n).toPx() + 6.dp.toPx()
                            drawRoundRect(Picked, o - Offset(half, half), Size(half * 2, half * 2), CornerRadius(15.dp.toPx()), style = Stroke(3.dp.toPx()))
                        }
                        n !is Node.Sub || showSubs -> drawCircle(Picked, radius(n).toPx() + 4.dp.toPx(), o, style = Stroke(3.dp.toPx()))
                    }
                }

                // الأسماء تحت العلامات، وما يتراكب منها يُنقل فوق علامته، وإلا يُخفى
                labelHits.clear()
                if (labels.isNotEmpty()) {
                    val taken = ArrayList<Rect>()
                    val sel = selected
                    val order = buildList<Node> {
                        if (sel != null && sel in labels) add(sel)
                        placed.nodes.filterTo(this) { it is Node.Site && it != sel }
                        placed.nodes.filterTo(this) { it is Node.Router && it != sel }
                        placed.nodes.filterTo(this) { it is Node.Point && it != sel }
                    }
                    for (n in order) {
                        val t = labels[n] ?: continue
                        val o = at(n)
                        if (!visible(o)) continue
                        val r = radius(n).toPx()
                        val rect = listOf(false, true).map { labelRect(t, o, r, n is Node.Router, above = it) }
                            .firstOrNull { spot -> taken.none { it.overlaps(spot) } } ?: continue
                        taken += rect
                        labelHits += rect to n
                        drawLabel(t, rect, n, c.dark, if (n is Node.Router) Status.router(c, n.r.status).color else null)
                    }
                }
            }
            load.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ErrorState(load.error ?: "", { loader.refresh() }) }
            data != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyState(Lucide.Map, "لا توجد مواقع على الخريطة") }
        }

        // الشريط العلوي، بتدرّج يفصله عن الخريطة
        if (!embedded) Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { topBar = it.height }
                .background(Brush.verticalGradient(listOf(c.bg.copy(alpha = 0.94f), c.bg.copy(alpha = 0.72f), Color.Transparent)))
                .statusBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isRootPage()) {
                    RoundIcon(Lucide.ChevronRight, { nav.popBackStack() }, label = "رجوع")
                    Spacer(Modifier.width(10.dp))
                }
                Text("الخريطة", style = Theme.t.title, color = c.text, modifier = Modifier.weight(1f))
                if (placed != null) {
                    RoundIcon(
                        Lucide.Layers, { scope.launch { app.session.setMapSatellite(!session.mapSatellite) } },
                        tint = if (session.mapSatellite) c.primary else c.text, label = "قمر صناعي",
                    )
                    Spacer(Modifier.width(8.dp))
                    RoundIcon(Lucide.Maximize2, {
                        // تُغلق البطاقة فلا تغطي أطراف الشبكة
                        selected = null
                        val (w, h) = size()
                        val all = Camera().apply { fit(placed, w, h, topBar.toFloat(), pad, tilePx) }
                        move { glide(all.x, all.y, all.zoom) }
                    }, label = "كل الشبكة")
                    Spacer(Modifier.width(8.dp))
                }
                RoundIcon(Lucide.RefreshCw, { loader.refresh() }, label = "تحديث")
            }
            if (data != null) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tag("${data.sites.size} موقع", c.primary, icon = Lucide.RadioTower)
                    Tag("${data.routers.count { it.status == "online" }}/${data.routers.size} جهاز", c.success, icon = Lucide.Router)
                    if (data.nodes.isNotEmpty()) Tag("${data.nodes.size} راوتر", NodeColor, icon = Lucide.Router)
                    Tag("${data.links.size} رابط", c.violet, icon = Lucide.Waypoints)
                    ActionChip(if (showSubs) "${data.subscribers.size} مشترك" else "إظهار المشتركين", Lucide.Users, {
                        showSubs = !showSubs
                        if (!showSubs && selected is Node.Sub) selected = null
                    }, tint = if (showSubs) c.accent else c.textDim)
                    ActionChip("الأسماء", Lucide.Tag, { scope.launch { app.session.setMapLabels(!session.mapLabels) } }, tint = if (session.mapLabels) c.primary else c.textDim)
                }
            }
        }

        if (placed != null) {
            // التكبير والتصغير
            Column(Modifier.align(Alignment.CenterEnd).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundIcon(Lucide.Plus, { val (w, h) = size(); move { zoomTo(cam.zoom.roundToInt() + 1f, Offset(w / 2, h / 2)) } }, label = "تكبير")
                RoundIcon(Lucide.Minus, { val (w, h) = size(); move { zoomTo(cam.zoom.roundToInt() - 1f, Offset(w / 2, h / 2)) } }, label = "تصغير")
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding(), horizontalAlignment = Alignment.End) {
            if (placed != null) {
                // نسبة الخريطة لمصدرها، كما يطلب
                Text(
                    base.attribution, style = Theme.t.caption.copy(fontSize = 10.sp, textDirection = TextDirection.Ltr), color = c.textDim,
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(c.surface.copy(alpha = 0.86f))
                        .then(if (base == MapBase.Street) Modifier.clickable { Launch.web(context, "https://www.openstreetmap.org/copyright") } else Modifier)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
            // بطاقة العنصر المحدد، ويبقى فيها آخر عنصر أثناء خروجها
            selected?.let { last.node = it }
            AnimatedVisibility(selected != null, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                val n = selected ?: last.node
                Glass(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    when (n) {
                        is Node.Router -> {
                            val st = Status.router(c, n.r.status)
                            Text(n.r.name, style = Theme.t.title, color = c.text)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Tag(st.label, st.color)
                                Tag("${Fmt.int(n.r.clients)} متصل", c.primary, icon = Lucide.Users)
                                n.r.cpu?.let { Tag("المعالج $it%", c.warning, icon = Lucide.Cpu) }
                                if (n.r.bps > 0) Tag(Fmt.bps(n.r.bps), c.accent, icon = Lucide.Activity)
                            }
                            n.r.site?.let { name ->
                                Spacer(Modifier.height(8.dp))
                                // موقع الجهاز، وإن كان على الخريطة يُفتح منه
                                val home = placed?.sites?.get(n.r.siteId)
                                if (home != null) ActionChip(name, Lucide.RadioTower, { show(home) }, tint = c.primary)
                                else Text(name, style = Theme.t.caption, color = c.textDim)
                            }
                            Spacer(Modifier.height(12.dp))
                            Button("تفاصيل الجهاز", { nav.navigate(RouterR(n.r.id)) }, Modifier.fillMaxWidth(), icon = Lucide.Router, height = 46.dp)
                        }
                        is Node.Sub -> {
                            val st = Status.subscriber(c, n.s.state)
                            Text(n.s.name, style = Theme.t.title, color = c.text)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Tag(st.label, st.color)
                                if (n.s.online) Tag("متصل", c.accent)
                                n.s.plan?.let { Tag(it, c.violet) }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button("ملف المشترك", { nav.navigate(SubscriberR(n.s.id)) }, Modifier.fillMaxWidth(), icon = Lucide.User, height = 46.dp)
                        }
                        is Node.Site -> {
                            Text(n.s.name, style = Theme.t.title, color = c.text)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Tag(siteType(n.s.type), c.primary, icon = Lucide.RadioTower)
                                Tag("${n.s.routers} جهاز", c.success)
                                Tag("${n.s.subscribers} مشترك", c.accent)
                            }
                            n.s.area?.let { Spacer(Modifier.height(4.dp)); Text(it, style = Theme.t.caption, color = c.textDim) }
                            // أجهزة الموقع: المرسومة فوقه متراكبة، فتُختار من هنا
                            placed?.routersAt?.get(n.s.id)?.let { mine ->
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    mine.forEach { rn -> ActionChip(rn.r.name, Lucide.Router, { show(rn) }, tint = Status.router(c, rn.r.status).color) }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            if (canSites) Button("تفاصيل الموقع", { nav.navigate(SiteR(n.s.id)) }, Modifier.fillMaxWidth(), icon = Lucide.RadioTower, height = 46.dp)
                            else Button("إغلاق", { selected = null }, Modifier.fillMaxWidth(), tone = Tone.Neutral, height = 44.dp)
                        }
                        is Node.Point -> {
                            Text(n.n.name, style = Theme.t.title, color = c.text)
                            Spacer(Modifier.height(6.dp))
                            Tag("راوتر", NodeColor, icon = Lucide.Router)
                            Spacer(Modifier.height(12.dp))
                            Button("إغلاق", { selected = null }, Modifier.fillMaxWidth(), tone = Tone.Neutral, height = 44.dp)
                        }
                        null -> Unit
                    }
                }
            }
        }
    }
}

private class LastNode {
    var node: Node? = null
}

private class SiteIcons(
    val tower: VectorPainter, val dish: VectorPainter, val office: VectorPainter,
    val box: VectorPainter, val pin: VectorPainter, val router: VectorPainter,
) {
    fun site(type: String) = when (type) {
        "tower" -> tower
        "station" -> dish
        "office" -> office
        "box" -> box
        else -> pin
    }
}

/** نصف قطر العلامة كما في الموقع: الموقع 32، جهاز MikroTik 26، الراوتر 24، والمشترك نقطة */
private fun radius(n: Node) = when (n) {
    is Node.Site -> 16.dp
    is Node.Router -> 13.dp
    is Node.Point -> 12.dp
    is Node.Sub -> if (n.s.online) 7.dp else 6.dp
}

/** البلاطات الظاهرة، وحيث لم تصل بعد تُرسم بلاطة أبعد مكبّرة أو أربع أقرب مصغّرة */
private fun DrawScope.drawTiles(tiles: TileStore, base: MapBase, cx: Double, cy: Double, zoom: Float, tilePx: Float, filter: ColorFilter?) {
    val w = size.width
    val h = size.height
    val world = worldPx(zoom, tilePx)
    val r = tileRange(cx, cy, zoom, w, h, tilePx)
    val n = 1 shl r.z
    fun px(v: Double, c: Double, half: Float) = ((v - c) * world + half).roundToInt()
    for (ty in r.y0..r.y1) {
        for (tx in r.x0..r.x1) {
            val left = px(tx.toDouble() / n, cx, w / 2)
            val top = px(ty.toDouble() / n, cy, h / 2)
            val dst = IntOffset(left, top)
            val dstSize = IntSize(px((tx + 1).toDouble() / n, cx, w / 2) - left, px((ty + 1).toDouble() / n, cy, h / 2) - top)
            base.layers(r.z, tx, ty).forEachIndexed { i, url ->
                val img = tiles[url]
                when {
                    img != null -> drawImage(img, dstOffset = dst, dstSize = dstSize, colorFilter = filter.takeIf { i == 0 })
                    i == 0 -> drawFallback(tiles, base, r.z, tx, ty, dst, dstSize, filter)
                }
            }
        }
    }
}

private fun DrawScope.drawFallback(tiles: TileStore, base: MapBase, z: Int, tx: Int, ty: Int, dst: IntOffset, dstSize: IntSize, filter: ColorFilter?) {
    for (d in 1..4) {
        if (z - d < 0) break
        val img = tiles[base.layers(z - d, tx shr d, ty shr d)[0]] ?: continue
        val part = img.width shr d
        if (part < 1) break
        val src = IntOffset((tx - ((tx shr d) shl d)) * part, (ty - ((ty shr d) shl d)) * part)
        drawImage(img, srcOffset = src, srcSize = IntSize(part, part), dstOffset = dst, dstSize = dstSize, colorFilter = filter)
        return
    }
    if (z + 1 > MAP_MAX_ZOOM) return
    val halfW = dstSize.width / 2
    val halfH = dstSize.height / 2
    for (j in 0..1) {
        for (i in 0..1) {
            val img = tiles[base.layers(z + 1, tx * 2 + i, ty * 2 + j)[0]] ?: continue
            val o = IntOffset(dst.x + i * halfW, dst.y + j * halfH)
            drawImage(img, dstOffset = o, dstSize = IntSize(if (i == 0) halfW else dstSize.width - halfW, if (j == 0) halfH else dstSize.height - halfH), colorFilter = filter)
        }
    }
}

/** الروابط بألوان الموقع: ألياف، لاسلكي متقطع يجري، كابل، وأخرى منقّطة */
private fun DrawScope.drawLink(type: String, a: Offset, b: Offset, p: Float) {
    val dash = 8.dp.toPx()
    val gap = 7.dp.toPx()
    when (type) {
        "fiber" -> drawLine(Color(0xFFF97316).copy(alpha = 0.9f), a, b, 4.dp.toPx(), StrokeCap.Round)
        "wireless" -> drawLine(
            Color(0xFF2563EB).copy(alpha = 0.9f), a, b, 3.dp.toPx(), StrokeCap.Butt,
            PathEffect.dashPathEffect(floatArrayOf(dash, gap), phase = -p * (dash + gap) * 2),
        )
        "cable" -> drawLine(Color(0xFF64748B).copy(alpha = 0.9f), a, b, 3.dp.toPx(), StrokeCap.Round)
        else -> drawLine(Color(0xFFA855F7).copy(alpha = 0.9f), a, b, 2.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), gap)))
    }
}

private fun DrawScope.shade(o: Offset, r: Float) {
    val c = o + Offset(0f, 2.dp.toPx())
    drawCircle(Brush.radialGradient(listOf(Color(0x660F172A), Color.Transparent), center = c, radius = r * 1.45f), r * 1.45f, c)
}

private fun DrawScope.icon(p: VectorPainter, o: Offset, s: Float) {
    translate(o.x - s / 2, o.y - s / 2) { with(p) { draw(Size(s, s), colorFilter = ColorFilter.tint(Color.White)) } }
}

/** الموقع: مربع متدرّج بإطار أبيض، وحوله حلقة وموجات خضراء إن عملت أجهزته أو حمراء إن انقطع أحدها */
private fun DrawScope.drawSite(n: Node.Site, o: Offset, icons: SiteIcons, p: Float) {
    val half = radius(n).toPx()
    val corner = 9.dp.toPx()
    shade(o, half)
    if (n.state != 0) {
        val ring = if (n.state > 0) Color(0xFF16A34A) else Color(0xFFDC2626)
        val g = 1f + 1.1f * p
        drawRoundRect(ring.copy(alpha = 0.85f * (1f - p)), Offset(o.x - half * g, o.y - half * g), Size(half * 2 * g, half * 2 * g), CornerRadius(corner * g), style = Stroke(2.dp.toPx()))
        val out = half + 2.5.dp.toPx()
        drawRoundRect(ring, Offset(o.x - out, o.y - out), Size(out * 2, out * 2), CornerRadius(corner + 2.dp.toPx()), style = Stroke(2.5.dp.toPx()))
    }
    val tl = Offset(o.x - half, o.y - half)
    drawRoundRect(Brush.linearGradient(listOf(SiteTop, SiteBottom), start = tl, end = Offset(o.x + half, o.y + half)), tl, Size(half * 2, half * 2), CornerRadius(corner))
    drawRoundRect(Color.White, tl, Size(half * 2, half * 2), CornerRadius(corner), style = Stroke(2.5.dp.toPx()))
    icon(icons.site(n.s.type), o, half * 1.1f)
}

/** جهاز MikroTik أو راوتر: دائرة بلون الحالة وإطار أبيض، والمنقطع ينبض */
private fun DrawScope.drawRouterMark(o: Offset, r: Float, fill: Color, router: VectorPainter, pulse: Float?) {
    if (pulse != null) drawCircle(Color(0xFFDC2626).copy(alpha = 0.55f * (1f - pulse)), r * (1f + 0.75f * pulse), o)
    shade(o, r)
    drawCircle(fill, r, o)
    drawCircle(Color.White, r, o, style = Stroke(2.5.dp.toPx()))
    icon(router, o, r * 1.1f)
}

/** المشترك: نقطة بلون حالته بإطار أبيض، والمتصل الآن بحلقة خضراء */
private fun DrawScope.drawSub(s: MapSub, o: Offset, fill: Color) {
    val r = (if (s.online) 7.dp else 6.dp).toPx()
    drawCircle(fill, r, o)
    if (s.online) drawCircle(Color(0x7316A34A), r, o, style = Stroke(3.dp.toPx()))
    else drawCircle(Color.White, r, o, style = Stroke(2.dp.toPx()))
}

private fun DrawScope.labelRect(t: TextLayoutResult, o: Offset, r: Float, dot: Boolean, above: Boolean): Rect {
    val padH = 8.dp.toPx()
    val padV = 2.dp.toPx()
    val dotW = if (dot) 12.dp.toPx() else 0f
    val pw = t.size.width + padH * 2 + dotW
    val ph = t.size.height + padV * 2
    val top = if (above) o.y - r - 4.dp.toPx() - ph else o.y + r + 4.dp.toPx()
    return Rect(o.x - pw / 2, top, o.x + pw / 2, top + ph)
}

/** اسم العلامة في كبسولة تحتها: الموقع بالأزرق، والباقي بلون السطح، وجهاز MikroTik بنقطة حالته */
private fun DrawScope.drawLabel(t: TextLayoutResult, rect: Rect, n: Node, dark: Boolean, dot: Color?) {
    val corner = CornerRadius(rect.height / 2)
    val (fill, edge) = when {
        n is Node.Site -> SiteBottom to Color.White.copy(alpha = 0.35f)
        dark -> Color(0xF00F172A) to Color.White.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.96f) to Color(0x1F0F172A)
    }
    drawRoundRect(Color(0x380F172A), rect.topLeft + Offset(0f, 1.5.dp.toPx()), rect.size, corner)
    drawRoundRect(fill, rect.topLeft, rect.size, corner)
    drawRoundRect(edge, rect.topLeft, rect.size, corner, style = Stroke(1.dp.toPx()))
    val padH = 8.dp.toPx()
    // النقطة في بداية السطر العربي، أي يمينه
    if (dot != null) drawCircle(dot, 3.5.dp.toPx(), Offset(rect.right - padH - 3.5.dp.toPx(), rect.center.y))
    drawText(t, topLeft = Offset(rect.left + padH, rect.top + 2.dp.toPx()))
}

/** العنصر المطلوب بصيغة الموقع */
private fun focusNode(p: Placed, focus: String?): Node? = focus?.let { f -> p.nodes.firstOrNull { it.key == f } }

private fun siteType(t: String) = when (t) {
    "tower" -> "برج"
    "station" -> "محطة"
    "office" -> "مكتب"
    "box" -> "نقطة توزيع"
    "other" -> "أخرى"
    else -> "موقع"
}
