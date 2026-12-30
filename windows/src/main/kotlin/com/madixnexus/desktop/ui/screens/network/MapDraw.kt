package com.madixnexus.desktop.ui.screens.network

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.DecayAnimationSpec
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
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.map.HeatSpot
import com.madixnexus.desktop.core.map.MAP_MAX_ZOOM
import com.madixnexus.desktop.core.map.MAP_MIN_ZOOM
import com.madixnexus.desktop.core.map.MapBase
import com.madixnexus.desktop.core.map.TileStore
import com.madixnexus.desktop.core.map.darkTiles
import com.madixnexus.desktop.core.map.fitZoom
import com.madixnexus.desktop.core.map.heatPixels
import com.madixnexus.desktop.core.map.heatRadius
import com.madixnexus.desktop.core.map.heatStrengths
import com.madixnexus.desktop.core.map.latOf
import com.madixnexus.desktop.core.map.lngOf
import com.madixnexus.desktop.core.map.mercX
import com.madixnexus.desktop.core.map.mercY
import com.madixnexus.desktop.core.map.metersBetween
import com.madixnexus.desktop.core.map.metersPerPx
import com.madixnexus.desktop.core.map.tileRange
import com.madixnexus.desktop.core.map.worldPx
import com.madixnexus.desktop.data.MapData
import com.madixnexus.desktop.data.MapEnd
import com.madixnexus.desktop.data.MapHeat
import com.madixnexus.desktop.data.MapLink
import com.madixnexus.desktop.data.MapNode
import com.madixnexus.desktop.data.MapReplay
import com.madixnexus.desktop.data.MapRouter
import com.madixnexus.desktop.data.MapSite
import com.madixnexus.desktop.data.MapSub
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.motionAllowed
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.notify.Links
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Theme
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** طبقات الخريطة كما في الموقع؛ [key] ما يُحفظ على الهاتف للمخفي منها */
internal enum class MapLayer(val key: String, val label: String) {
    Sites("sites", "المواقع"),
    Routers("routers", "أجهزة MikroTik"),
    Nodes("nodes", "راوترات"),
    Subs("subscribers", "المشتركون"),
    Links("links", "الروابط"),
}

/** عنصر على الخريطة: مكانه من مربع العالم بإسقاط ميركاتور كبلاطاتها */
internal sealed interface Mark {
    val lat: Double
    val lng: Double
    val name: String
    val layer: MapLayer

    /** صيغة الموقع: sub:12 أو site:3 أو router:7 أو node:2، والرابط link:m3 */
    val key: String
    val x: Double
    val y: Double

    /** [state] حالة الموقع من أجهزته كما في الموقع: 1 تعمل، -1 فيها جهاز منقطع، 0 بلا حالة. [here] أجهزة مكانها مكانه، و[down] المنقطع منها */
    data class Site(val s: MapSite, val state: Int, val here: Int = 0, val down: Int = 0) : Mark {
        override val lat get() = s.lat
        override val lng get() = s.lng
        override val x = mercX(s.lng)
        override val y = mercY(s.lat)
        override val name get() = s.name
        override val layer get() = MapLayer.Sites
        override val key get() = "site:${s.id}"

        /** الرقم على زاوية العلامة: المنقطع من أجهزتها إن وُجد، وإلا عددها */
        val badge: Int? get() = if (down > 0) down else here.takeIf { it > 0 }
    }

    /** [atSite] الجهاز في مكان موقعه تماماً: يُعدّ على علامة الموقع ويُفتح من بطاقته، فلا يغطيها */
    data class Router(val r: MapRouter, val atSite: Boolean) : Mark {
        override val lat get() = r.lat
        override val lng get() = r.lng
        override val x = mercX(r.lng)
        override val y = mercY(r.lat)
        override val name get() = r.name
        override val layer get() = MapLayer.Routers
        override val key get() = "router:${r.id}"
    }

    data class Point(val n: MapNode) : Mark {
        override val lat get() = n.lat
        override val lng get() = n.lng
        override val x = mercX(n.lng)
        override val y = mercY(n.lat)
        override val name get() = n.name
        override val layer get() = MapLayer.Nodes
        override val key get() = "node:${n.id}"
    }

    data class Sub(val s: MapSub) : Mark {
        override val lat get() = s.lat
        override val lng get() = s.lng
        override val x = mercX(s.lng)
        override val y = mercY(s.lat)
        override val name get() = s.name
        override val layer get() = MapLayer.Subs
        override val key get() = "sub:${s.id}"
    }

    /** رابط بين نقطتين، ومكانه منتصفه. [bps] المرور فيه */
    data class Link(val l: MapLink, val bps: Long) : Mark {
        val ax = mercX(l.a.lng)
        val ay = mercY(l.a.lat)
        val bx = mercX(l.b.lng)
        val by = mercY(l.b.lat)
        override val x = (ax + bx) / 2
        override val y = (ay + by) / 2
        override val lat get() = latOf(y)
        override val lng get() = lngOf(x)
        override val name get() = l.label.orEmpty()
        override val layer get() = MapLayer.Links
        override val key get() = "link:${l.id}"
        val meters: Double get() = metersBetween(l.a.lat, l.a.lng, l.b.lat, l.b.lng)
    }
}

private fun known(lat: Double, lng: Double) = lat != 0.0 || lng != 0.0

/** مرور الرابط كما في الموقع: الأقل بين طرفيه. طرف الموقع مجموع أجهزته، والراوتر بلا قراءة فيؤخذ الطرف الآخر */
internal fun linkBps(l: MapLink, routers: List<MapRouter>): Long {
    fun end(e: MapEnd): Long? = when (e.of) {
        "router" -> routers.firstOrNull { it.id == e.id }?.bps
        "node" -> null
        else -> routers.filter { it.siteId == e.id }.takeIf { it.isNotEmpty() }?.sumOf { it.bps }
    }
    val a = end(l.a)
    val b = end(l.b)
    return if (a == null) b ?: 0L else if (b == null) a else minOf(a, b)
}

/** نقاط المرور على الرابط: عددها، ومدة عبورها بالميلي ثانية */
internal class LinkFlow(val dots: Int, val ms: Long)

/** كلما زاد المرور أسرعت النقاط، بمقاييس الموقع. [length] طول الرابط على الشاشة بوحدات العرض */
internal fun linkFlow(bps: Long, length: Float): LinkFlow? {
    if (bps <= 0 || length < 24f) return null
    val per300 = (7000 / (1 + log10(1 + bps / 1e6))).coerceIn(1200.0, 7000.0)
    return LinkFlow((length / 120f).roundToInt().coerceIn(2, 6), (per300 * maxOf(0.5, length / 300.0)).roundToLong())
}

/** عناصر الخريطة مرتبة للرسم من الأسفل للأعلى كطبقات خريطة الموقع */
internal class Scene(d: MapData) {
    val marks: List<Mark> = buildList {
        d.subscribers.filter { known(it.lat, it.lng) }.forEach { add(Mark.Sub(it)) }
        d.sites.filter { known(it.lat, it.lng) }.forEach { s ->
            val mine = d.routers.filter { it.siteId == s.id }
            val here = mine.filter { it.lat == s.lat && it.lng == s.lng }
            add(Mark.Site(s, if (mine.any { it.status == "offline" }) -1 else if (mine.any { it.status == "online" }) 1 else 0, here.size, here.count { it.status == "offline" }))
        }
        d.nodes.filter { known(it.lat, it.lng) }.forEach { add(Mark.Point(it)) }
        val homes = d.sites.associateBy { it.id }
        d.routers.filter { known(it.lat, it.lng) }.forEach { r ->
            val home = homes[r.siteId]
            add(Mark.Router(r, atSite = home != null && home.lat == r.lat && home.lng == r.lng))
        }
    }
    val links: List<Mark.Link> = d.links.filter { known(it.a.lat, it.a.lng) && known(it.b.lat, it.b.lng) }.map { Mark.Link(it, linkBps(it, d.routers)) }

    /** المتصلون الآن على أجهزة كل موقع */
    val clientsAt: Map<Long, Int> = d.routers.filter { it.siteId != null }.groupingBy { it.siteId ?: 0 }.fold(0) { sum, r -> sum + r.clients }

    /** أجهزة كل موقع، لبطاقته: المتراكبة في مكانه لا يصل إليها الضغط إلا منها */
    val routersAt: Map<Long?, List<Mark.Router>> = marks.filterIsInstance<Mark.Router>().filter { it.r.siteId != null }.groupBy { it.r.siteId }
    private val byKey = (marks + links).associateBy { it.key }

    fun find(key: String?): Mark? = byKey[key]
}

/** موضع الخريطة: مركزها من مربع العالم وتكبيرها. يبقى عند العودة للصفحة */
@Stable
internal class MapCamera(x: Double = 0.5, y: Double = 0.5, zoom: Float = MAP_MIN_ZOOM, placed: Boolean = false, lean: Offset = Offset.Zero) {
    var x by mutableDoubleStateOf(x)
    var y by mutableDoubleStateOf(y)
    var zoom by mutableFloatStateOf(zoom)

    /** وُضعت على النقاط أول مرة، فلا يُعاد ذلك بعد التحديث */
    var placed by mutableStateOf(placed)

    /** بُعد وسط ما يظهر من الخريطة عن وسط الشاشة، كما وقفت الكاميرا عليه آخر مرة ([MapStage.cover]) */
    var lean by mutableStateOf(lean)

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

    /** كل النقاط داخل [frame] من شاشة w × h */
    fun fit(marks: List<Mark>, frame: Rect, w: Float, h: Float, tile: Float) {
        if (marks.isEmpty()) return
        val left = marks.minOf { it.x }
        val right = marks.maxOf { it.x }
        val up = marks.minOf { it.y }
        val down = marks.maxOf { it.y }
        zoom = fitZoom(right - left, down - up, frame.width, frame.height, tile)
        val world = worldPx(zoom, tile)
        x = ((left + right) / 2 - (frame.center.x - w / 2) / world).coerceIn(0.0, 1.0)
        y = ((up + down) / 2 - (frame.center.y - h / 2) / world).coerceIn(0.0, 1.0)
    }

    companion object {
        val Saver = listSaver<MapCamera, Double>(
            save = { listOf(it.x, it.y, it.zoom.toDouble(), if (it.placed) 1.0 else 0.0, it.lean.x.toDouble(), it.lean.y.toDouble()) },
            restore = { MapCamera(it[0], it[1], it[2].toFloat(), it[3] == 1.0, Offset(it[4].toFloat(), it[5].toFloat())) },
        )
    }
}

/**
 * مساحة عرض الخريطة وحركة الكاميرا فيها. [dp] بكسلات وحدة العرض.
 * [low] هاتف بالعرض: أزرار الخريطة صف أسفلها لا عمود عند يسارها، والبطاقة عند يمينها لا أسفلها.
 */
@Stable
internal class MapStage(val cam: MapCamera, private val scope: CoroutineScope, private val decay: DecayAnimationSpec<Offset>, val dp: Float, val low: Boolean) {
    var area by mutableStateOf(IntSize.Zero)

    /** ارتفاع الشريط العلوي فوق الخريطة */
    var top by mutableIntStateOf(0)

    /** الإصبع يحرّك الخريطة الآن */
    var touched by mutableStateOf(false)

    /** بطاقة الاستهلاك أو إعادة اليوم مفتوحة، وتبقى فوق الخريطة وهي تتحرك تحتها */
    var covered by mutableStateOf(false)
        private set
    val tile = 256 * dp

    /** على شاشة عالية الدقة تُرسم صورة القمر الصناعي من بلاطات أقرب بمستوى، فتبقى حادة */
    var extra by mutableIntStateOf(0)
        private set

    fun sharpen(base: MapBase) {
        extra = if (base == MapBase.Satellite && dp >= 1.4f) 1 else 0
    }

    val pad = 40 * dp
    private var motion: Job? = null

    val w: Float get() = area.width.toFloat()
    val h: Float get() = area.height.toFloat()

    /** عرض البطاقة عند يمين الخريطة */
    val side: Float get() = (w * 0.46f).coerceIn(300 * dp, 400 * dp)

    /** ما يبقى ظاهراً من الخريطة والبطاقة مفتوحة، ومكان العنصر المختار فيه */
    val clear: Rect get() = if (low) Rect(pad, top + pad, w - side - pad, h - pad) else Rect(pad, top + pad, w - pad, h * 0.55f)
    val stand: Offset get() = if (low) Offset((w - side) / 2, (top + h) / 2) else Offset(w / 2, h * 0.42f)

    /** ما لا يغطيه الشريط العلوي ولا الأزرار ولا البطاقة الباقية: فيه تُعرض الشبكة كلها */
    val frame: Rect
        get() {
            val left = if (low) pad else 76 * dp
            val up = top + pad
            val right = if (low && covered) w - side - pad else w - pad
            val down = if (low) h - 96 * dp else if (covered) h * 0.55f else h - pad
            return Rect(left, up, maxOf(left + 1, right), maxOf(up + 1, down))
        }

    /** وسط ما يظهر من الخريطة */
    val middle: Offset get() = if (!covered) Offset(w / 2, h / 2) else if (low) frame.center else Offset(w / 2, frame.center.y)

    /**
     * بطاقة تبقى فُتحت أو أُغلقت، أو دار الهاتف وهي مفتوحة: ما كان وسط الظاهر من الخريطة يبقى وسطه.
     * [still] الكاميرا ذاهبة إلى مكان آخر أصلاً.
     */
    fun cover(on: Boolean, still: Boolean = false) {
        covered = on
        val next = middle - Offset(w / 2, h / 2)
        val by = cam.lean - next
        cam.lean = next
        if (still || by == Offset.Zero) return
        val world = worldPx(cam.zoom, tile)
        move { glide(cam.x + by.x / world, cam.y + by.y / world, cam.zoom) }
    }

    fun at(m: Mark): Offset = at(m.x, m.y)

    fun at(x: Double, y: Double): Offset {
        val world = worldPx(cam.zoom, tile)
        return Offset(((x - cam.x) * world + w / 2).toFloat(), ((y - cam.y) * world + h / 2).toFloat())
    }

    fun stop() {
        motion?.cancel()
    }

    /** حركة تحل محل أي حركة جارية */
    fun move(block: suspend MapStage.() -> Unit) {
        motion?.cancel()
        motion = scope.launch { block() }
    }

    suspend fun zoomTo(target: Float, at: Offset) {
        animate(cam.zoom, target.coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM.toFloat()), animationSpec = tween(280, easing = FastOutSlowInEasing)) { z, _ ->
            cam.zoomAt(z, at.x, at.y, w, h, tile)
        }
    }

    /** مستوى تكبير كامل للأمام أو للخلف حول وسط ما يظهر من الخريطة */
    fun step(by: Int) = move { zoomTo(cam.zoom.roundToInt() + by.toFloat(), middle) }

    suspend fun fling(v: Velocity) {
        var prev = Offset.Zero
        AnimationState(Offset.VectorConverter, Offset.Zero, AnimationVector2D(v.x, v.y)).animateDecay(decay) {
            val d = value - prev
            prev = value
            cam.pan(d.x, d.y, tile)
        }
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

    fun fit(marks: List<Mark>) {
        if (marks.isEmpty()) return
        val all = MapCamera().apply { fit(marks, frame, w, h, tile) }
        move { glide(all.x, all.y, all.zoom) }
    }

    /** المركز الذي يقف معه مكان من العالم في [at] من الشاشة */
    fun around(x: Double, y: Double, zoom: Float, at: Offset = stand): Pair<Double, Double> = worldPx(zoom, tile).let { world ->
        x + (w / 2 - at.x) / world to (y + (h / 2 - at.y) / world).coerceIn(0.0, 1.0)
    }

    /** يُظهر العنصر بعيداً عن بطاقته: لا تتحرك الخريطة إن كان ظاهراً بتكبير لا يقل عن [zoom] */
    fun reveal(m: Mark, zoom: Float = 0f) {
        val z = maxOf(cam.zoom, zoom)
        if (z == cam.zoom && at(m) in clear) return
        val (x, y) = around(m.x, m.y, z)
        move { glide(x, y, z) }
    }
}

/** [embedded] خريطة داخل صفحة أخرى: مساحتها قصيرة دائماً وأزرارها قليلة */
@Composable
internal fun rememberMapStage(embedded: Boolean): MapStage {
    val cam = rememberSaveable(saver = MapCamera.Saver) { MapCamera() }
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Offset>()
    val density = LocalDensity.current
    val low = !embedded && LocalWindowInfo.current.containerSize.height < 560 * density.density
    return remember(cam, scope, density, low) { MapStage(cam, scope, decay, density.density, low) }
}

/** لحظة من إعادة تشغيل اليوم: المواقع وحدها بحالتها وعدد متصليها وقتها */
internal data class ReplayFrame(val day: MapReplay, val slot: Int) {
    fun cell(m: Mark.Site): MapReplay.Cell? = day.cell(m.s.id, slot)
}

/** ما يُرسم فوق البلاطات. [ghost] عنصر يُنقل الآن فلا يُرسم في مكانه */
internal class MapPaint(
    val hidden: Set<MapLayer>,
    val labels: Boolean,
    val selected: Mark? = null,
    val ghost: String? = null,
    val heat: MapHeat? = null,
    val replay: ReplayFrame? = null,
    val here: MapHere? = null,
) {
    fun shows(m: Mark): Boolean = m.layer !in hidden && (replay == null || m is Mark.Site || m is Mark.Link) && (ghost == null || m.key != ghost) && !under(m)

    /** جهاز في مكان موقعه: يحمله الموقع، ولا يُرسم فوقه إلا وهو مختار */
    fun under(m: Mark): Boolean = m is Mark.Router && m.atSite && MapLayer.Sites !in hidden && m.key != selected?.key
}

/** مكان الهاتف ودقته بالأمتار */
internal class MapHere(val lat: Double, val lng: Double, val accuracy: Float)

private val SiteTop = Color(0xFF2453D6)
private val SiteBottom = Color(0xFF1E3A8A)
internal val Picked = Color(0xFFF59E0B)
private val Up = Color(0xFF16A34A)
private val Down = Color(0xFFDC2626)
private val Idle = Color(0xFF64748B)
internal val HereBlue = Color(0xFF1A73E8)
internal val NodeColor = Color(0xFF0D9488)

/** ألوان الروابط كما في الموقع */
internal fun linkColor(type: String): Color = when (type) {
    "fiber" -> Color(0xFFF97316)
    "wireless" -> Color(0xFF2563EB)
    "cable" -> Color(0xFF64748B)
    else -> Color(0xFFA855F7)
}

internal class MarkIcons(
    val tower: VectorPainter, val dish: VectorPainter, val office: VectorPainter,
    val box: VectorPainter, val pin: VectorPainter, val router: VectorPainter, val wifi: VectorPainter,
) {
    fun site(type: String) = when (type) {
        "tower" -> tower
        "station" -> dish
        "office" -> office
        "box" -> box
        else -> pin
    }
}

@Composable
internal fun rememberMarkIcons() = MarkIcons(
    rememberVectorPainter(Lucide.RadioTower), rememberVectorPainter(Lucide.SatelliteDish), rememberVectorPainter(Lucide.Building2),
    rememberVectorPainter(Lucide.Archive), rememberVectorPainter(Lucide.MapPin), rememberVectorPainter(Lucide.Router), rememberVectorPainter(Lucide.Wifi),
)

/** الوضع الداكن يقلب ألوان الخريطة كما في الموقع، والقمر الصناعي يبقى كما هو */
internal fun mapFilter(c: Palette, base: MapBase): ColorFilter? = if (c.dark && base == MapBase.Street) darkTiles(black = c.bg == Color.Black) else null

/** ما خلف البلاطات قبل أن تصل */
internal fun mapBack(c: Palette): Color = if (c.bg == Color.Black) Color.Black else if (c.dark) Color(0xFF0B1020) else Color(0xFFE9EEF6)

/** لون اسم العلامة في كبسولته */
internal fun labelInk(m: Mark, dark: Boolean): Color = if (m is Mark.Site) Color.White else if (dark) Color(0xFFF1F5F9) else Color(0xFF0F172A)

/** نصف قطر العلامة كما في الموقع: الموقع 32، جهاز MikroTik 26، الراوتر 24، والمشترك نقطة */
internal fun radius(m: Mark) = when (m) {
    is Mark.Site -> 16.dp
    is Mark.Router -> 13.dp
    is Mark.Point -> 12.dp
    is Mark.Sub -> if (m.s.online) 7.dp else 6.dp
    is Mark.Link -> 0.dp
}

/** ترتيب الأهمية عند التزاحم */
private fun rank(m: Mark) = when (m) {
    is Mark.Site -> 0
    is Mark.Router -> 1
    else -> 2
}

/** بُعد [p] عن القطعة بين [a] و[b] */
internal fun toSegment(p: Offset, a: Offset, b: Offset): Float {
    val d = b - a
    val len = d.x * d.x + d.y * d.y
    val t = if (len == 0f) 0f else (((p.x - a.x) * d.x + (p.y - a.y) * d.y) / len).coerceIn(0f, 1f)
    return (p - (a + d * t)).getDistance()
}

/**
 * الخريطة نفسها: البلاطات والروابط والعلامات وأسماؤها، والسحب والقرص والضغط عليها.
 * [onTap] ما ضُغط عليه (أو null لمكان فارغ) وموضع الضغطة على الشاشة.
 */
@Composable
internal fun MapCanvas(stage: MapStage, scene: Scene, paint: MapPaint, base: MapBase, tiles: TileStore, modifier: Modifier = Modifier, onTap: (Mark?, Offset) -> Unit) {
    val c = Theme.c
    val density = LocalDensity.current
    val cam = stage.cam
    val pulse = rememberInfiniteTransition(label = "map")
    val p by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "p")
    // مواضع الأسماء المرسومة، للضغط عليها
    val labelHits = remember { ArrayList<Pair<Rect, Mark>>() }
    val measurer = rememberTextMeasurer()
    val tap by rememberUpdatedState(onTap)
    val shown by rememberUpdatedState(paint)

    val filter = remember(c.dark, c.bg, base) { mapFilter(c, base) }
    val mapBg = mapBack(c)
    val icons = rememberMarkIcons()
    val caption = Theme.t.caption
    // بترتيب أولويتها عند التزاحم: المواقع ثم أجهزة MikroTik ثم الراوترات
    val labels: List<Pair<Mark, TextLayoutResult>> = remember(scene, paint.labels, paint.hidden, paint.replay, paint.ghost, c, density, caption) {
        if (!paint.labels) emptyList()
        else {
            val style = caption.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, lineHeight = 15.sp)
            val max = Constraints(maxWidth = with(density) { 170.dp.roundToPx() })
            // الجهاز المرسوم فوق موقعه يكفيه اسم الموقع، واسمه في بطاقة الموقع
            val named = scene.marks.filter { m -> paint.shows(m) && m !is Mark.Sub && !(m is Mark.Router && m.atSite && MapLayer.Sites !in paint.hidden) }
            named.sortedBy(::rank).map { m ->
                // في إعادة اليوم يحمل الاسم عدد المتصلين وقتها، كالموقع
                val users = if (m is Mark.Site) paint.replay?.cell(m)?.clients else null
                m to measurer.measure(if (users != null) dots(m.name, Fmt.int(users)) else m.name, style.copy(color = labelInk(m, c.dark)), overflow = TextOverflow.Ellipsis, maxLines = 1, constraints = max)
            }
        }
    }

    // عدد أجهزة كل موقع على زاويته، والمنقطع منها إن وُجد
    val counts: Map<Int, TextLayoutResult> = remember(scene, density, caption) {
        val style = caption.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp, lineHeight = 11.sp, color = Color.White)
        scene.marks.mapNotNull { (it as? Mark.Site)?.badge }.distinct().associateWith { measurer.measure(Fmt.int(it), style) }
    }

    // نقاط المرور: تتحرك ما دام على الروابط مرور وتركها المستخدم تتحرك من إعدادات هاتفه
    val motion = motionAllowed()
    val flowing = motion && paint.replay == null && MapLayer.Links !in paint.hidden && scene.links.any { it.bps > 0 }
    var clock by remember { mutableLongStateOf(0L) }
    LaunchedEffect(flowing) { while (flowing) withInfiniteAnimationFrameMillis { clock = it } }

    fun hit(pos: Offset): Mark? {
        fun dist(m: Mark) = (stage.at(m) - pos).getDistance()
        fun r(m: Mark) = with(density) { radius(m).toPx() }
        val marks = scene.marks.filter { shown.shows(it) }
        val near = with(density) { 4.dp.toPx() }
        // العلامة المرسومة فوق غيرها أولاً كما في الموقع، ومربع الموقع بزواياه
        marks.asReversed().firstOrNull { m ->
            val o = stage.at(m)
            if (m is Mark.Site) abs(o.x - pos.x) <= r(m) + near && abs(o.y - pos.y) <= r(m) + near else dist(m) <= r(m) + near
        }?.let { return it }
        // اسم العلامة يفتحها أيضاً، فيصل للموقع ولو غطّاه جهاز في مكانه
        labelHits.firstOrNull { it.first.contains(pos) }?.let { return it.second }
        val slack = with(density) { 14.dp.toPx() }
        marks.filter { dist(it) <= r(it) + slack }.minByOrNull { dist(it) - if (it is Mark.Sub) 0f else slack }?.let { return it }
        // ثم أقرب خط يمر تحت الإصبع
        return scene.links.filter { shown.shows(it) }
            .map { it to toSegment(pos, stage.at(it.ax, it.ay), stage.at(it.bx, it.by)) }
            .filter { it.second <= slack }.minByOrNull { it.second }?.first
    }

    Canvas(
        modifier
            .fillMaxSize()
            // البلاطات أكبر من الصفحة: بلا قص تُرسم فوق القائمة الجانبية
            .clipToBounds()
            .onSizeChanged { stage.area = it }
            .wheelZoom(stage) { to, at -> stage.zoomTo(to, at) }
            .pointerInput(stage) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val _ = awaitFirstDown(requireUnconsumed = false)
                    stage.stop()
                    val tracker = VelocityTracker()
                    var moving = false
                    var pinched = false
                    var pan = Offset.Zero
                    var zoom = 1f
                    var anchor = Offset.Unspecified
                    try {
                        do {
                            val e = awaitPointerEvent()
                            if (e.changes.any { it.isConsumed }) break
                            val zoomChange = e.calculateZoom()
                            val panChange = e.calculatePan()
                            if (!moving) {
                                zoom *= zoomChange
                                pan += panChange
                                if (abs(1 - zoom) * e.calculateCentroidSize(useCurrent = false) > slop || pan.getDistance() > slop) {
                                    moving = true
                                    stage.touched = true
                                }
                            }
                            if (moving) {
                                val centroid = e.calculateCentroid(useCurrent = false)
                                if (zoomChange != 1f && centroid.isSpecified) {
                                    anchor = centroid
                                    cam.zoomAt(cam.zoom + log2(zoomChange), centroid.x, centroid.y, size.width.toFloat(), size.height.toFloat(), stage.tile)
                                }
                                if (panChange != Offset.Zero) cam.pan(panChange.x, panChange.y, stage.tile)
                                e.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                            val down = e.changes.filter { it.pressed }
                            if (down.size > 1) pinched = true
                            if (down.size == 1) tracker.addPosition(down[0].uptimeMillis, down[0].position) else tracker.resetTracking()
                        } while (e.changes.any { it.pressed })
                    } finally {
                        stage.touched = false
                    }
                    when {
                        // بعد القرص تستقر على أقرب مستوى بلاطات فتظهر حادة، كالموقع
                        pinched && anchor.isSpecified -> stage.move { zoomTo(cam.zoom.roundToInt().toFloat(), anchor) }
                        moving && !pinched -> tracker.calculateVelocity().takeIf { hypot(it.x, it.y) > 300f }?.let { v -> stage.move { fling(v) } }
                    }
                }
            }
            .pointerInput(scene) {
                detectTapGestures(
                    onDoubleTap = { pos -> stage.move { zoomTo(cam.zoom.roundToInt() + 1f, pos) } },
                    onTap = { pos -> tap(hit(pos), pos) },
                )
            },
    ) {
        val w = size.width
        val h = size.height
        val margin = 60.dp.toPx()
        fun visible(o: Offset) = o.x > -margin && o.y > -margin && o.x < w + margin && o.y < h + margin

        drawRect(mapBg)
        // قراءة الإصدار تعيد الرسم حين تصل بلاطة
        if (tiles.version >= 0) drawTiles(tiles, base, cam.x, cam.y, cam.zoom + stage.extra, stage.tile / (1 shl stage.extra), filter)
        paint.heat?.let { drawHeat(it, stage) }
        paint.here?.let { drawHere(it, stage) }

        if (MapLayer.Links !in paint.hidden) scene.links.forEach { m ->
            val a = stage.at(m.ax, m.ay)
            val b = stage.at(m.bx, m.by)
            if (maxOf(a.x, b.x) < 0 || minOf(a.x, b.x) > w || maxOf(a.y, b.y) < 0 || minOf(a.y, b.y) > h) return@forEach
            if (m.key == paint.selected?.key) drawLine(Picked.copy(alpha = 0.55f), a, b, 10.dp.toPx(), StrokeCap.Round)
            drawLink(m.l.type, a, b, p)
            if (flowing) drawFlow(m, (b - a).getDistance(), clock) { a + (b - a) * it }
        }
        fun badge(m: Mark.Site, o: Offset) {
            if (paint.replay != null || MapLayer.Routers in paint.hidden) return
            val count = counts[m.badge ?: return] ?: return
            drawBadge(count, o, radius(m).toPx(), if (m.down > 0) Down else if (m.state != 0) Up else Idle)
        }
        // أماكن العلامات المرسومة، فلا يغطي اسمٌ علامةً أهم منه
        val spots = ArrayList<Pair<Rect, Int>>()
        scene.marks.forEach { m ->
            if (!paint.shows(m)) return@forEach
            val o = stage.at(m)
            if (!visible(o)) return@forEach
            if (m !is Mark.Sub) spots += Rect(o, radius(m).toPx()) to rank(m)
            when (m) {
                is Mark.Sub -> drawSub(m.s, o, c.mark(Status.subscriber(c, m.s.state).color))
                is Mark.Point -> drawRouterMark(o, radius(m).toPx(), NodeColor, icons.wifi, pulse = null)
                is Mark.Site -> {
                    drawSite(m, if (paint.replay != null) paint.replay.cell(m)?.state ?: 0 else m.state, o, icons, p)
                    badge(m, o)
                }
                is Mark.Router -> drawRouterMark(o, radius(m).toPx(), c.pin(Status.router(c, m.r.status).color), icons.router, pulse = p.takeIf { m.r.status == "offline" })
                is Mark.Link -> Unit
            }
        }
        paint.selected?.takeIf { it !is Mark.Link && paint.shows(it) }?.let { m ->
            val o = stage.at(m)
            if (m is Mark.Site) {
                val half = radius(m).toPx() + 6.dp.toPx()
                drawRoundRect(Picked, o - Offset(half, half), Size(half * 2, half * 2), CornerRadius(15.dp.toPx()), style = Stroke(3.dp.toPx()))
                badge(m, o)
            } else drawCircle(Picked, radius(m).toPx() + 4.dp.toPx(), o, style = Stroke(3.dp.toPx()))
        }

        // الأسماء تحت العلامات، وما يتراكب منها أو يغطي علامة يُنقل فوق علامته، وإلا يُخفى حتى يتسع المكان بالتكبير
        labelHits.clear()
        val taken = ArrayList<Rect>()
        fun name(m: Mark, t: TextLayoutResult) {
            val o = stage.at(m)
            if (!visible(o)) return
            val r = radius(m).toPx()
            val own = Rect(o, r)
            fun free(spot: Rect) = taken.none { it.overlaps(spot) } && (m == paint.selected || spots.none { (at, rank) -> rank <= rank(m) && at != own && at.overlaps(spot) })
            val rect = labelRect(t, o, r, m is Mark.Router, above = false).takeIf(::free) ?: labelRect(t, o, r, m is Mark.Router, above = true).takeIf(::free) ?: return
            taken += rect
            labelHits += rect to m
            drawLabel(t, rect, m, c.dark, if (m is Mark.Router) c.mark(Status.router(c, m.r.status).color) else null)
        }
        // اسم المختار أولاً فلا يخفيه جاره
        val first = labels.firstOrNull { it.first == paint.selected }
        first?.let { name(it.first, it.second) }
        labels.forEach { if (it !== first) name(it.first, it.second) }
    }
}

/** البلاطات الظاهرة، وحيث لم تصل بعد تُرسم بلاطة أبعد مكبّرة أو أربع أقرب مصغّرة */
/** عجلة الماوس: كل نقرة مستوى تكبير كامل حول المؤشر، وعجلة لوح اللمس تتجمع حتى تبلغ مستوى */
internal fun Modifier.wheelZoom(stage: MapStage, zoomTo: suspend (Float, Offset) -> Unit) = pointerInput(stage) {
    awaitPointerEventScope {
        var target = 0f
        var last = 0L
        var sum = 0f
        while (true) {
            val e = awaitPointerEvent()
            if (e.type != PointerEventType.Scroll) continue
            val change = e.changes.firstOrNull { !it.isConsumed } ?: continue
            val by = change.scrollDelta.y
            if (by == 0f) continue
            change.consume()
            // نقرات متتابعة تكمل من حيث ستصل الحركة، لا من حيث هي الآن
            if (change.uptimeMillis - last > 350) {
                target = stage.cam.zoom.roundToInt().toFloat()
                sum = 0f
            }
            last = change.uptimeMillis
            sum += by
            val steps = sum.toInt()
            if (steps == 0) continue
            sum -= steps
            target = (target - steps.coerceIn(-2, 2)).coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM.toFloat())
            val at = change.position
            stage.move { zoomTo(target, at) }
        }
    }
}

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

/** طبقة الاستهلاك: تُحسب بصورة صغيرة (بكسل لكل أربع وحدات عرض) وتُكبَّر بنعومة، فتبقى خفيفة أثناء السحب */
private fun DrawScope.drawHeat(heat: MapHeat, stage: MapStage) {
    val cell = 4.dp.toPx()
    val w = ceil(size.width / cell).toInt().coerceAtLeast(1)
    val h = ceil(size.height / cell).toInt().coerceAtLeast(1)
    val r = heatRadius(latOf(stage.cam.y), stage.cam.zoom, stage.tile, 1.dp.toPx())
    val power = heatStrengths(heat.sites.map { it.bytes })
    val spots = heat.sites.mapIndexedNotNull { i, s ->
        val o = stage.at(mercX(s.lng), mercY(s.lat))
        if (o.x < -r || o.y < -r || o.x > size.width + r || o.y > size.height + r) null else HeatSpot(o.x / cell, o.y / cell, power[i])
    }
    if (spots.isEmpty()) return
    val image = Bitmap.createBitmap(heatPixels(spots, w, h, r / cell), w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    drawImage(image, dstSize = IntSize((w * cell).roundToInt(), (h * cell).roundToInt()), alpha = 0.78f, filterQuality = FilterQuality.Medium)
}

/** مكان الهاتف: نقطة زرقاء، وحولها دائرة بمقدار دقته */
private fun DrawScope.drawHere(here: MapHere, stage: MapStage) {
    val o = stage.at(mercX(here.lng), mercY(here.lat))
    val halo = (here.accuracy / metersPerPx(here.lat, stage.cam.zoom, stage.tile)).toFloat()
    if (halo > 10.dp.toPx()) {
        drawCircle(HereBlue.copy(alpha = 0.13f), halo, o)
        drawCircle(HereBlue.copy(alpha = 0.35f), halo, o, style = Stroke(1.dp.toPx()))
    }
    drawHereDot(o)
}

internal fun DrawScope.drawHereDot(o: Offset) {
    shade(o, 9.dp.toPx())
    drawCircle(Color.White, 9.dp.toPx(), o)
    drawCircle(HereBlue, 6.5.dp.toPx(), o)
}

/** الروابط بألوان الموقع: ألياف، لاسلكي متقطع يجري، كابل، وأخرى منقّطة. [wide] أعرض على الأرض المائلة */
internal fun DrawScope.drawLink(type: String, a: Offset, b: Offset, p: Float, wide: Float = 1f) {
    val dash = 8.dp.toPx()
    val gap = 7.dp.toPx()
    val color = linkColor(type).copy(alpha = 0.9f)
    when (type) {
        "fiber" -> drawLine(color, a, b, 4.dp.toPx() * wide, StrokeCap.Round)
        "wireless" -> drawLine(color, a, b, 3.dp.toPx() * wide, StrokeCap.Butt, PathEffect.dashPathEffect(floatArrayOf(dash, gap), phase = -p * (dash + gap) * 2))
        "cable" -> drawLine(color, a, b, 3.dp.toPx() * wide, StrokeCap.Round)
        else -> drawLine(color, a, b, 2.dp.toPx() * wide, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), gap)))
    }
}

/** نقاط مضيئة تعبر الرابط ([length] طوله، و[at] المكان بعد جزء منه) من طرفه الأول، وتظهر وتختفي بنعومة عند طرفيه */
internal fun DrawScope.drawFlow(m: Mark.Link, length: Float, now: Long, at: (Float) -> Offset) {
    val flow = linkFlow(m.bps, length / 1.dp.toPx()) ?: return
    val glow = lerp(linkColor(m.l.type), Color.White, 0.25f)
    repeat(flow.dots) { i ->
        val t = (now % flow.ms / flow.ms.toFloat() + i / flow.dots.toFloat()) % 1f
        val alpha = (minOf(t, 1 - t) / 0.12f).coerceAtMost(1f)
        val o = at(t)
        drawCircle(glow.copy(alpha = 0.45f * alpha), 5.dp.toPx(), o)
        drawCircle(Color.White.copy(alpha = alpha), 2.2.dp.toPx(), o)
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
private fun DrawScope.drawSite(m: Mark.Site, state: Int, o: Offset, icons: MarkIcons, p: Float) {
    val half = radius(m).toPx()
    val corner = 9.dp.toPx()
    shade(o, half)
    if (state != 0) {
        val ring = if (state > 0) Up else Down
        val g = 1f + 1.1f * p
        drawRoundRect(ring.copy(alpha = 0.85f * (1f - p)), Offset(o.x - half * g, o.y - half * g), Size(half * 2 * g, half * 2 * g), CornerRadius(corner * g), style = Stroke(2.dp.toPx()))
        val out = half + 2.5.dp.toPx()
        drawRoundRect(ring, Offset(o.x - out, o.y - out), Size(out * 2, out * 2), CornerRadius(corner + 2.dp.toPx()), style = Stroke(2.5.dp.toPx()))
    }
    val tl = Offset(o.x - half, o.y - half)
    drawRoundRect(Brush.linearGradient(listOf(SiteTop, SiteBottom), start = tl, end = Offset(o.x + half, o.y + half)), tl, Size(half * 2, half * 2), CornerRadius(corner))
    drawRoundRect(Color.White, tl, Size(half * 2, half * 2), CornerRadius(corner), style = Stroke(2.5.dp.toPx()))
    icon(icons.site(m.s.type), o, half * 1.1f)
}

/** عدد أجهزة الموقع في دائرة على زاويته: خضراء، أو حمراء بعدد المنقطع منها */
private fun DrawScope.drawBadge(t: TextLayoutResult, o: Offset, half: Float, fill: Color) {
    val at = o + Offset(half, -half)
    val r = maxOf(8.dp.toPx(), t.size.width / 2f + 4.dp.toPx())
    drawCircle(Color.White, r + 1.5.dp.toPx(), at)
    drawCircle(fill, r, at)
    drawText(t, topLeft = at - Offset(t.size.width / 2f, t.size.height / 2f))
}

/** جهاز MikroTik أو راوتر: دائرة بلون الحالة وإطار أبيض، والمنقطع ينبض */
internal fun DrawScope.drawRouterMark(o: Offset, r: Float, fill: Color, router: VectorPainter, pulse: Float?) {
    if (pulse != null) drawCircle(Down.copy(alpha = 0.55f * (1f - pulse)), r * (1f + 0.75f * pulse), o)
    shade(o, r)
    drawCircle(fill, r, o)
    drawCircle(Color.White, r, o, style = Stroke(2.5.dp.toPx()))
    icon(router, o, r * 1.1f)
}

/** المشترك: نقطة بلون حالته بإطار أبيض، والمتصل الآن بحلقة خضراء */
internal fun DrawScope.drawSub(s: MapSub, o: Offset, fill: Color, scale: Float = 1f) {
    val r = (if (s.online) 7.dp else 6.dp).toPx() * scale
    drawCircle(fill, r, o)
    if (s.online) drawCircle(Color(0x7316A34A), r, o, style = Stroke(3.dp.toPx()))
    else drawCircle(Color.White, r, o, style = Stroke(2.dp.toPx()))
}

/** مكان اسم العلامة تحتها أو فوقها. وعند طرف الشاشة ينزاح إلى الداخل ما دام فوق علامته، فيُقرأ كاملاً */
internal fun DrawScope.labelRect(t: TextLayoutResult, o: Offset, r: Float, dot: Boolean, above: Boolean): Rect {
    val padH = 8.dp.toPx()
    val padV = 2.dp.toPx()
    val dotW = if (dot) 12.dp.toPx() else 0f
    val pw = t.size.width + padH * 2 + dotW
    val ph = t.size.height + padV * 2
    val top = if (above) o.y - r - 4.dp.toPx() - ph else o.y + r + 4.dp.toPx()
    val edge = 6.dp.toPx()
    val hold = minOf(r, pw / 2)
    val left = (o.x - pw / 2).coerceIn(edge, maxOf(edge, size.width - edge - pw)).coerceIn(o.x - pw + hold, o.x - hold)
    return Rect(left, top, left + pw, top + ph)
}

/** اسم العلامة في كبسولة تحتها: الموقع بالأزرق، والباقي بلون السطح، وجهاز MikroTik بنقطة حالته */
internal fun DrawScope.drawLabel(t: TextLayoutResult, rect: Rect, m: Mark, dark: Boolean, dot: Color?) {
    val corner = CornerRadius(rect.height / 2)
    val (fill, edge) = when {
        m is Mark.Site -> SiteBottom to Color.White.copy(alpha = 0.35f)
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
