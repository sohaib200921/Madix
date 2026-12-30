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
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asSkiaColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.map.Ground
import com.madixnexus.desktop.core.map.MAP_BEARING
import com.madixnexus.desktop.core.map.MAP_MAX_ZOOM
import com.madixnexus.desktop.core.map.MAP_MIN_ZOOM
import com.madixnexus.desktop.core.map.MAP_PITCH
import com.madixnexus.desktop.core.map.MapBase
import com.madixnexus.desktop.core.map.Spot
import com.madixnexus.desktop.core.map.TileCell
import com.madixnexus.desktop.core.map.TileStore
import com.madixnexus.desktop.core.map.Tilt
import com.madixnexus.desktop.core.map.mercX
import com.madixnexus.desktop.core.map.mercY
import com.madixnexus.desktop.core.map.metersPerPx
import com.madixnexus.desktop.core.map.worldPx
import com.madixnexus.desktop.gfx.Paint
import com.madixnexus.desktop.gfx.RectF
import com.madixnexus.desktop.gfx.asBitmap
import com.madixnexus.desktop.gfx.flat
import com.madixnexus.desktop.gfx.nativeCanvas
import com.madixnexus.desktop.gfx.withSave
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.Status
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.gleam
import com.madixnexus.desktop.ui.components.motionAllowed
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** ميل الخريطة ثلاثية الأبعاد واتجاهها، ويبقيان عند العودة للصفحة. [open] ما اختاره المستخدم */
@Stable
internal class MapLean(open: Boolean = false, pitch: Float = 0f, bearing: Float = 0f) {
    var open by mutableStateOf(open)
    var pitch by mutableFloatStateOf(pitch)
    var bearing by mutableFloatStateOf(bearing)

    /** ارتفاع الأعمدة من 0 إلى 1 وهي تنهض عند الفتح */
    var rise by mutableFloatStateOf(if (open) 1f else 0f)

    companion object {
        val Saver = listSaver<MapLean, Float>(
            save = { listOf(if (it.open) 1f else 0f, it.pitch, it.bearing, it.rise) },
            // حُفظت وهي ما زالت تنهض: تُفتح مكتملة
            restore = { (open, pitch, bearing, rise) -> if (open == 0f) MapLean() else if (rise < 1f) MapLean(true, MAP_PITCH, MAP_BEARING) else MapLean(true, pitch, bearing) },
        )
    }
}

/** زاوية بين −180 و180 */
internal fun turned(degrees: Float): Float = degrees - 360f * floor((degrees + 180f) / 360f)

/** ارتفاع عمود الموقع كما في خريطة الموقع: 30 وحدة، ويزيد بجذر عدد المتصلين حتى 220 */
internal fun towerHeight(clients: Int): Float = 30f + minOf(190f, sqrt(clients.coerceAtLeast(0).toFloat()) * 12f)

/**
 * الخريطة ثلاثية الأبعاد فوق مركز [stage] وتكبيره نفسيهما، فتُفتح وتُغلق على المكان نفسه.
 * السحب يبقي ما تحت الإصبع تحته، والإصبعان يكبّران ويديران، وسحبهما معاً لأعلى أو لأسفل يغيّر الميل.
 */
@Stable
internal class MapSpace(private val stage: MapStage, private val lean: MapLean, private val scope: CoroutineScope, private val decay: DecayAnimationSpec<Offset>) {
    private val cam get() = stage.cam
    private val middle get() = Offset(stage.w / 2, stage.h / 2)
    private val world get() = worldPx(cam.zoom, stage.tile)
    private var leaning: Job? = null

    val open: Boolean get() = lean.open

    /** تُرسم مائلة: مفتوحة، أو ما زالت تستوي بعد إغلاقها */
    val on: Boolean get() = lean.open || lean.pitch > 0f || lean.rise > 0f
    val bearing: Float get() = lean.bearing
    val pitch: Float get() = lean.pitch
    val rise: Float get() = lean.rise

    fun view() = Tilt(stage.w, stage.h, lean.pitch, lean.bearing)

    fun cells(): List<TileCell> = view().cover(cam.x, cam.y, cam.zoom, stage.tile)

    /** مكان على الأرض من مركز الكاميرا */
    fun ground(x: Double, y: Double): Ground = world.let { Ground((x - cam.x) * it, (y - cam.y) * it) }

    fun enter() {
        lean.open = true
        turn(MAP_PITCH, MAP_BEARING, 1f)
    }

    /** تستوي على المركز نفسه، ومعها تكبير صحيح فبلاطات المسطّحة حادة */
    fun leave() {
        lean.open = false
        turn(0f, 0f, 0f)
        stage.move { zoomTo(cam.zoom.roundToInt().toFloat(), middle) }
    }

    /** إلى المسطّحة فوراً: لأدوات لا تعمل إلا عليها */
    fun drop() {
        leaning?.cancel()
        lean.open = false
        lean.pitch = 0f
        lean.bearing = 0f
        lean.rise = 0f
    }

    /** الشمال أعلى الشاشة، ومن هناك إلى الاتجاه المعتاد */
    fun north() = if (abs(lean.bearing) > 0.5f) turn(lean.pitch, 0f, 1f) else turn(MAP_PITCH, MAP_BEARING, 1f)

    /** حركة الميل وحدها: الإصبع يحرّك المركز أثناءها بلا أن يوقفها */
    private fun turn(pitch: Float, bearing: Float, rise: Float) {
        val p = lean.pitch
        val b = lean.bearing
        val r = lean.rise
        val by = turned(bearing - b)
        leaning?.cancel()
        leaning = scope.launch {
            animate(0f, 1f, animationSpec = tween(450, easing = FastOutSlowInEasing)) { t, _ ->
                lean.pitch = p + (pitch - p) * t
                lean.bearing = turned(b + by * t)
                lean.rise = r + (rise - r) * t
            }
        }
    }

    /** الأصابع تديرها: تتوقف حركة البوصلة، ولا يتوقف نهوض الأعمدة ولا الإغلاق */
    private fun grab() {
        if (lean.open && lean.rise == 1f) leaning?.cancel()
    }

    /** ما على الأرض تحت [from] يصير تحت [to] بعد [change] */
    private inline fun hold(from: Offset, to: Offset, change: () -> Unit) {
        val was = view().ground(from.x, from.y)
        val x = cam.x + was.x / world
        val y = cam.y + was.y / world
        change()
        val now = view().ground(to.x, to.y)
        cam.x = (x - now.x / world).coerceIn(0.0, 1.0)
        cam.y = (y - now.y / world).coerceIn(0.0, 1.0)
    }

    fun drag(from: Offset, to: Offset) = hold(from, to) {}

    /** قرص الإصبعين: ما بينهما يتبعهما، ومعه التكبير [zoom] والتدوير [turn] بالدرجات */
    fun pinch(from: Offset, to: Offset, zoom: Float, turn: Float) = hold(from, to) {
        if (zoom > 0f) cam.zoom = (cam.zoom + log2(zoom)).coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM.toFloat())
        if (turn != 0f) {
            grab()
            lean.bearing = turned(lean.bearing - turn)
        }
    }

    fun tip(degrees: Float) {
        grab()
        lean.pitch = (lean.pitch + degrees).coerceIn(0f, MAP_PITCH)
    }

    suspend fun zoomTo(target: Float, at: Offset) {
        animate(cam.zoom, target.coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM.toFloat()), animationSpec = tween(280, easing = FastOutSlowInEasing)) { z, _ ->
            hold(at, at) { cam.zoom = z }
        }
    }

    suspend fun fling(v: Velocity) {
        var prev = Offset.Zero
        AnimationState(Offset.VectorConverter, Offset.Zero, AnimationVector2D(v.x, v.y)).animateDecay(decay) {
            drag(middle, middle + (value - prev))
            prev = value
        }
    }

    /** يقف العنصر بعموده بعيداً عن بطاقته؛ ولا تتحرك الخريطة إن كان ظاهراً هناك بتكبير لا يقل عن [zoom] */
    fun reveal(m: Mark, zoom: Float = 0f) {
        val z = maxOf(cam.zoom, zoom)
        val s = ground(m.x, m.y).let { view().at(it.x, it.y) }
        if (z == cam.zoom && s.scale > 0f && Offset(s.x, s.y) in stage.clear) return
        // أسفل مكانه من المسطّحة، فيتسع ما فوقه لعموده
        val aim = view().ground(stage.stand.x, stage.h * if (stage.low) 0.8f else 0.46f)
        val w = worldPx(z, stage.tile)
        stage.move { glide(m.x - aim.x / w, m.y - aim.y / w, z) }
    }

    /** ارتفاع العنصر عن الأرض بالبكسل وهي مكتملة النهوض: عمود الموقع (أقصر على شاشة قصيرة)، وصفر لغيره */
    fun height(m: Mark, scene: Scene): Double {
        if (m !is Mark.Site) return 0.0
        val part = (stage.h / (700 * stage.dp)).coerceIn(0.5f, 1f)
        return (towerHeight(scene.clientsAt[m.s.id] ?: 0) * stage.dp * part).toDouble()
    }

    /** كل العناصر بأعمدتها بين الشريط العلوي وأسفل الشاشة */
    fun fit(scene: Scene) {
        val marks = scene.marks
        if (marks.isEmpty()) return
        val up = { m: Mark -> height(m, scene) }
        val v = view()
        val target = MapCamera().apply { fit(marks, stage.frame, stage.w, stage.h, stage.tile) }
        target.zoom += 1f
        // الميل يقرّب ما أسفل الشاشة ويبعد ما أعلاها: يُبتعد قليلاً في كل مرة حتى تظهر كلها
        val least = (target.zoom - 4f).coerceAtLeast(MAP_MIN_ZOOM)
        while (!center(target, v, marks, up, stage.frame) && target.zoom > least) target.zoom -= 0.25f
        stage.move { glide(target.x, target.y, target.zoom) }
    }

    /** يضع وسط العناصر وسط [area]، ويرجع إن كانت كلها داخلها */
    private fun center(at: MapCamera, v: Tilt, marks: List<Mark>, up: (Mark) -> Double, area: Rect): Boolean {
        val world = worldPx(at.zoom, stage.tile)
        at.x = (marks.minOf { it.x } + marks.maxOf { it.x }) / 2
        at.y = (marks.minOf { it.y } + marks.maxOf { it.y }) / 2
        var fits = false
        repeat(4) {
            var box: Rect? = null
            for (m in marks) {
                for (h in doubleArrayOf(0.0, up(m))) {
                    val s = v.at((m.x - at.x) * world, (m.y - at.y) * world, h)
                    if (s.scale <= 0f) return false
                    val b = box
                    box = if (b == null) Rect(s.x, s.y, s.x, s.y) else Rect(minOf(b.left, s.x), minOf(b.top, s.y), maxOf(b.right, s.x), maxOf(b.bottom, s.y))
                }
            }
            val b = box ?: return true
            fits = b.width <= area.width && b.height <= area.height
            val from = v.ground(b.center.x, b.center.y)
            val to = v.ground(area.center.x, area.center.y)
            at.x = (at.x + (from.x - to.x) / world).coerceIn(0.0, 1.0)
            at.y = (at.y + (from.y - to.y) / world).coerceIn(0.0, 1.0)
        }
        return fits
    }
}

@Composable
internal fun rememberMapSpace(stage: MapStage): MapSpace {
    val lean = rememberSaveable(saver = MapLean.Saver) { MapLean() }
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Offset>()
    return remember(stage, lean, scope) { MapSpace(stage, lean, scope, decay) }
}

/** ما تفعله الأصابع على الخريطة المائلة، ويُعرف بعد أول حركة لها */
private enum class Grip { None, Pan, Pinch, Tip }

/** عنصر ومكانه على الأرض وعلى الشاشة */
private class Stand(val mark: Mark, val ground: Ground, val spot: Spot) {
    val o get() = Offset(spot.x, spot.y)

    /** مقياس العلامة: أصغر في البعيد، بلا أن تختفي أو تكبر كثيراً */
    val k get() = spot.scale.coerceIn(0.62f, 1.2f)
}

/** نصف ضلع عمود الموقع */
private val TowerHalf = 6.dp

private val TowerUp = Color(0xFF22C55E)
private val TowerDown = Color(0xFFEF4444)
private val TowerIdle = Color(0xFF94A3B8)

private fun towerColor(state: Int) = if (state > 0) TowerUp else if (state < 0) TowerDown else TowerIdle

/** الخريطة المائلة: البلاطات نفسها، والمواقع أعمدة يرتفع كل منها بعدد المتصلين فيه */
@Composable
internal fun MapSpaceCanvas(space: MapSpace, stage: MapStage, scene: Scene, paint: MapPaint, base: MapBase, tiles: TileStore, modifier: Modifier = Modifier, onTap: (Mark?) -> Unit) {
    val c = Theme.c
    val density = LocalDensity.current
    val cam = stage.cam
    val pulse by rememberInfiniteTransition(label = "space").animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "pulse")
    val filter = remember(c.dark, c.bg, base) { mapFilter(c, base) }
    val back = mapBack(c)
    val icons = rememberMarkIcons()
    val measurer = rememberTextMeasurer()
    val caption = Theme.t.caption
    val names: Map<String, TextLayoutResult> = remember(scene, paint.labels, paint.hidden, c, density, caption) {
        if (!paint.labels) emptyMap()
        else {
            val style = caption.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, lineHeight = 15.sp)
            val max = Constraints(maxWidth = with(density) { 170.dp.roundToPx() })
            scene.marks.filter { it !is Mark.Sub && paint.shows(it) }.associate { m ->
                val text = if (m is Mark.Site) dots(m.name, Fmt.int(scene.clientsAt[m.s.id] ?: 0)) else m.name
                m.key to measurer.measure(text, style.copy(color = labelInk(m, c.dark)), overflow = TextOverflow.Ellipsis, maxLines = 1, constraints = max)
            }
        }
    }
    val labelHits = remember { ArrayList<Pair<Rect, Mark>>() }
    val tap by rememberUpdatedState(onTap)
    val shown by rememberUpdatedState(paint)

    val motion = motionAllowed()
    val flowing = motion && MapLayer.Links !in paint.hidden && scene.links.any { it.bps > 0 }
    var clock by remember { mutableLongStateOf(0L) }
    LaunchedEffect(flowing) { while (flowing) withInfiniteAnimationFrameMillis { clock = it } }

    fun up(m: Mark): Double = space.height(m, scene) * space.rise

    /** العناصر الظاهرة من الأبعد إلى الأقرب */
    fun Density.stands(v: Tilt): List<Stand> {
        val m = 40.dp.toPx()
        val tall = 230.dp.toPx()
        return scene.marks.filter { shown.shows(it) }.mapNotNull { mark ->
            val g = space.ground(mark.x, mark.y)
            val s = v.at(g.x, g.y)
            // عمود قاعدته تحت الشاشة قد يظهر أعلاه
            val below = if (mark is Mark.Site) tall * maxOf(1f, s.scale) else m
            if (s.scale > 0f && s.x > -m && s.x < stage.w + m && s.y > -m && s.y < stage.h + below) Stand(mark, g, s) else null
        }.sortedBy { it.spot.scale }
    }

    fun Density.hit(pos: Offset): Mark? {
        val v = space.view()
        val near = stands(v).asReversed().map { s ->
            s to if (s.mark is Mark.Site) {
                val t = v.at(s.ground.x, s.ground.y, up(s.mark))
                toSegment(pos, s.o, Offset(t.x, t.y)) - TowerHalf.toPx() * s.spot.scale
            } else (s.o - pos).getDistance() - radius(s.mark).toPx() * s.k
        }
        // الأقرب للناظر أولاً، ثم الاسم، ثم أقرب ما حول الإصبع
        near.firstOrNull { it.second <= 4.dp.toPx() }?.let { return it.first.mark }
        labelHits.firstOrNull { it.first.contains(pos) }?.let { return it.second }
        val slack = 14.dp.toPx()
        near.filter { it.second <= slack }.minByOrNull { it.second }?.let { return it.first.mark }
        return scene.links.filter { shown.shows(it) }
            .mapNotNull { l -> v.line(space.ground(l.ax, l.ay), space.ground(l.bx, l.by))?.let { (a, b) -> l to toSegment(pos, v.on(a), v.on(b)) } }
            .filter { it.second <= slack }.minByOrNull { it.second }?.first
    }

    Canvas(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { stage.area = it }
            .wheelZoom(stage) { to, at -> space.zoomTo(to, at) }
            .pointerInput(space) { grips(space, stage) }
            .pointerInput(space, scene) {
                detectTapGestures(
                    onDoubleTap = { pos -> stage.move { space.zoomTo(cam.zoom.roundToInt() + 1f, pos) } },
                    onTap = { pos -> tap(hit(pos)) },
                )
            },
    ) {
        val v = space.view()
        drawRect(back)
        // قراءة الإصدار تعيد الرسم حين تصل بلاطة
        if (tiles.version >= 0) drawGround(tiles, base, v, space.cells(), filter)
        val plane = flat(v.matrix())

        // ما يستلقي على الأرض: دقة الموقع الحالي، والروابط، وحلقات المواقع
        withTransform({ transform(plane) }) {
            paint.here?.let { h ->
                val o = space.ground(mercX(h.lng), mercY(h.lat)).offset
                val halo = (h.accuracy / metersPerPx(h.lat, cam.zoom, stage.tile)).toFloat()
                if (halo > 10.dp.toPx()) drawCircle(HereBlue.copy(alpha = 0.16f), halo, o)
            }
            if (MapLayer.Links !in paint.hidden) scene.links.forEach { m ->
                val (a, b) = v.line(space.ground(m.ax, m.ay), space.ground(m.bx, m.by)) ?: return@forEach
                if (m.key == paint.selected?.key) drawLine(Picked.copy(alpha = 0.55f), a.offset, b.offset, 12.dp.toPx(), StrokeCap.Round)
                drawLink(m.l.type, a.offset, b.offset, pulse, 1.35f)
            }
        }
        if (flowing) scene.links.forEach { m ->
            val (a, b) = v.line(space.ground(m.ax, m.ay), space.ground(m.bx, m.by)) ?: return@forEach
            drawFlow(m, hypot(b.x - a.x, b.y - a.y).toFloat(), clock) { t -> v.on(Ground(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)) }
        }
        paint.here?.let { h -> drawHereDot(v.on(space.ground(mercX(h.lng), mercY(h.lat)))) }

        val stands = stands(v)
        val half = TowerHalf.toPx()
        withTransform({ transform(plane) }) {
            stands.forEach { s ->
                val m = s.mark as? Mark.Site ?: return@forEach
                val o = s.ground.offset
                drawCircle(Color(0x380F172A), half * 2.1f, o)
                if (m.state != 0) drawCircle(towerColor(m.state).copy(alpha = 0.55f * (1f - pulse)), half * (2f + 2.6f * pulse), o, style = Stroke(2.dp.toPx()))
            }
        }
        val path = Path()
        stands.forEach { s ->
            val picked = s.mark.key == paint.selected?.key
            when (val m = s.mark) {
                is Mark.Site -> drawTower(v, s.ground, half.toDouble(), up(m), towerColor(m.state), picked, path)
                is Mark.Sub -> drawSub(m.s, s.o, c.mark(Status.subscriber(c, m.s.state).color), s.k)
                is Mark.Point -> drawRouterMark(s.o, radius(m).toPx() * s.k, NodeColor, icons.wifi, pulse = null)
                is Mark.Router -> drawRouterMark(s.o, radius(m).toPx() * s.k, c.pin(Status.router(c, m.r.status).color), icons.router, pulse = pulse.takeIf { m.r.status == "offline" })
                is Mark.Link -> Unit
            }
            if (picked && s.mark !is Mark.Site) drawCircle(Picked, radius(s.mark).toPx() * s.k + 4.dp.toPx(), s.o, style = Stroke(3.dp.toPx()))
        }

        // الأسماء: فوق العمود وتحت العلامة، والمختار ثم الأقرب أولاً، وما يتراكب منها يُخفى حتى يتسع له المكان
        labelHits.clear()
        val taken = ArrayList<Rect>()
        stands.asReversed().sortedByDescending { it.mark.key == paint.selected?.key }.forEach { s ->
            val t = names[s.mark.key] ?: return@forEach
            val m = s.mark
            val o = if (m is Mark.Site) v.at(s.ground.x, s.ground.y, up(m)).let { Offset(it.x, it.y) } else s.o
            val rect = labelRect(t, o, if (m is Mark.Site) half * s.spot.scale else radius(m).toPx() * s.k, m is Mark.Router, above = m is Mark.Site)
            if (taken.any { it.overlaps(rect) }) return@forEach
            taken += rect
            labelHits += rect to m
            drawLabel(t, rect, m, c.dark, if (m is Mark.Router) c.mark(Status.router(c, m.r.status).color) else null)
        }
    }
}

private val Ground.offset get() = Offset(x.toFloat(), y.toFloat())

private fun Tilt.on(g: Ground): Offset = at(g.x, g.y).let { Offset(it.x, it.y) }

/** إصبع يسحب، وإصبعان يكبّران ويديران أو يغيّران الميل */
private suspend fun PointerInputScope.grips(space: MapSpace, stage: MapStage) {
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val _ = awaitFirstDown(requireUnconsumed = false)
        stage.stop()
        // الزر الأيمن للماوس أو Ctrl مع السحب: تدوير يميناً ويساراً، وميل لأعلى ولأسفل
        val keys = currentEvent
        if (keys.buttons.isSecondaryPressed || keys.keyboardModifiers.isCtrlPressed) {
            val hub = Offset(size.width / 2f, size.height / 2f)
            do {
                val e = awaitPointerEvent()
                val by = e.calculatePan()
                if (by != Offset.Zero) {
                    space.pinch(hub, hub, 1f, by.x / density * 0.35f)
                    space.tip(-by.y / density * 0.35f)
                    e.changes.forEach { it.consume() }
                }
            } while (e.changes.any { it.pressed })
            return@awaitEachGesture
        }
        val tracker = VelocityTracker()
        var grip = Grip.None
        var fingers = 1
        var both = false
        var pan = Offset.Zero
        var zoom = 1f
        var turn = 0f
        try {
            do {
                val e = awaitPointerEvent()
                if (e.changes.any { it.isConsumed }) break
                val down = e.changes.filter { it.pressed }
                if (down.size != fingers) {
                    // إصبع نزل أو رُفع: تُعرف الحركة من جديد، ومن كان يحرّك يكمل بإصبعه الباقي
                    fingers = down.size
                    grip = if (fingers == 1 && grip != Grip.None) Grip.Pan else Grip.None
                    pan = Offset.Zero
                    zoom = 1f
                    turn = 0f
                }
                if (fingers > 1) both = true
                val move = e.calculatePan()
                val scale = e.calculateZoom()
                val rotation = e.calculateRotation()
                val size = e.calculateCentroidSize(useCurrent = false)
                pan += move
                zoom *= scale
                turn += rotation
                if (grip == Grip.None) {
                    val apart = maxOf(abs(1 - zoom), abs(turn) * PI.toFloat() / 180f) * size
                    grip = when {
                        fingers < 2 -> if (pan.getDistance() > slop) Grip.Pan else Grip.None
                        abs(pan.y) > slop && abs(pan.y) > 2 * abs(pan.x) && apart < abs(pan.y) / 2 -> Grip.Tip
                        apart > slop || pan.getDistance() > slop -> Grip.Pinch
                        else -> Grip.None
                    }
                }
                if (grip != Grip.None) {
                    stage.touched = true
                    val from = e.calculateCentroid(useCurrent = false)
                    val to = e.calculateCentroid(useCurrent = true)
                    if (grip == Grip.Tip) space.tip(-move.y / density * 0.5f)
                    else if (from.isSpecified && to.isSpecified) {
                        if (grip == Grip.Pan) space.drag(from, to)
                        // التدوير بعد بضع درجات، فلا يلتف القرص العادي
                        else space.pinch(from, to, scale, if (abs(turn) > 8f) rotation else 0f)
                    }
                    e.changes.forEach { if (it.positionChanged()) it.consume() }
                }
                if (down.size == 1) tracker.addPosition(down[0].uptimeMillis, down[0].position) else tracker.resetTracking()
            } while (e.changes.any { it.pressed })
        } finally {
            stage.touched = false
        }
        if (grip == Grip.Pan && !both) tracker.calculateVelocity().takeIf { hypot(it.x, it.y) > 300f }?.let { v -> stage.move { space.fling(v) } }
    }
}

/** البلاطات على الأرض المائلة، البعيدة أولاً. وحيث لم تصل بعد تُرسم من بلاطة أبعد أو أقرب محفوظة */
private fun DrawScope.drawGround(tiles: TileStore, base: MapBase, view: Tilt, cells: List<TileCell>, filter: ColorFilter?) = drawIntoCanvas { target ->
    val canvas = target.nativeCanvas
    // بلا تنعيم للحواف: تلتقي البلاطات المتجاورة على الخط نفسه فلا يظهر بينها خيط
    val brush = Paint(Paint.FILTER_BITMAP_FLAG)
    val tint = filter?.asSkiaColorFilter()
    fun put(img: ImageBitmap, src: com.madixnexus.desktop.gfx.Rect?, left: Double, top: Double, size: Double) {
        canvas.drawBitmap(img.asBitmap(), src, RectF((left - 0.5).toFloat(), (top - 0.5).toFloat(), (left + size + 0.5).toFloat(), (top + size + 0.5).toFloat()), brush)
    }
    canvas.withSave {
        concat(com.madixnexus.desktop.gfx.Matrix().apply { setValues(view.matrix()) })
        cells.asReversed().forEach { t ->
            base.layers(t.z, t.x, t.y).forEachIndexed { i, url ->
                brush.colorFilter = tint.takeIf { i == 0 }
                val img = tiles[url]
                if (img != null) put(img, null, t.left, t.top, t.size)
                else if (i == 0) {
                    val up = (1..5).firstNotNullOfOrNull { d ->
                        val far = if (t.z >= d) tiles[base.layers(t.z - d, t.x shr d, t.y shr d)[0]] else null
                        far?.takeIf { it.width shr d > 0 }?.let { d to it }
                    }
                    if (up != null) {
                        val (d, far) = up
                        val part = far.width shr d
                        val x = (t.x - ((t.x shr d) shl d)) * part
                        val y = (t.y - ((t.y shr d) shl d)) * part
                        put(far, com.madixnexus.desktop.gfx.Rect(x, y, x + part, y + part), t.left, t.top, t.size)
                    } else if (t.z < MAP_MAX_ZOOM) for (j in 0..1) for (k in 0..1) {
                        val close = tiles[base.layers(t.z + 1, t.x * 2 + k, t.y * 2 + j)[0]] ?: continue
                        put(close, null, t.left + k * t.size / 2, t.top + j * t.size / 2, t.size / 2)
                    }
                }
            }
        }
    }
}

/** عمود الموقع: وجهاه نحو الناظر بظلّين متدرّجين، وسطحه أفتح */
private fun DrawScope.drawTower(v: Tilt, g: Ground, half: Double, up: Double, color: Color, picked: Boolean, path: Path) {
    // زوايا القاعدة من الشمال الغربي مع عقارب الساعة، والوجه i بين الزاوية i وما بعدها
    fun corner(i: Int, h: Double) = v.at(g.x + if (i == 0 || i == 3) -half else half, g.y + if (i < 2) -half else half, h).let { Offset(it.x, it.y) }
    val low = List(4) { corner(it, 0.0) }
    val high = List(4) { corner(it, up) }
    fun quad(a: Offset, b: Offset, c: Offset, d: Offset) = path.apply {
        rewind()
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        lineTo(d.x, d.y)
        close()
    }
    val faces = (0..3).filter { i ->
        val (nx, ny) = Faces[i]
        val n = v.turn(nx, ny)
        val eye = v.toCamera(g.x + nx * half, g.y + ny * half)
        n.x * eye.x + n.y * eye.y > 0
    }
    // المختار: إطاره خلف وجوهه فلا يظهر منه إلا حدّه الخارجي
    if (picked) {
        val edge = Stroke(7.dp.toPx(), join = StrokeJoin.Round)
        faces.forEach { i -> drawPath(quad(low[i], low[(i + 1) % 4], high[(i + 1) % 4], high[i]), Picked, style = edge) }
        drawPath(quad(high[0], high[1], high[2], high[3]), Picked, style = edge)
    }
    faces.forEach { i ->
        val side = v.turn(Faces[i].first, Faces[i].second).x.toFloat()
        val ink = lerp(color, Color.Black, 0.11f * (side + 1f))
        val j = (i + 1) % 4
        drawPath(
            quad(low[i], low[j], high[j], high[i]),
            Brush.verticalGradient(listOf(ink, lerp(ink, Color.Black, 0.24f)), startY = minOf(high[i].y, high[j].y), endY = maxOf(low[i].y, low[j].y)),
            alpha = 0.94f,
        )
    }
    drawPath(quad(high[0], high[1], high[2], high[3]), lerp(color, Color.White, 0.5f))
}

private val Faces = listOf(0.0 to -1.0, 1.0 to 0.0, 0.0 to 1.0, -1.0 to 0.0)

/** زر دائري فوق الخريطة، بخلفية أزرارها نفسها */
@Composable
private fun Disc(label: String, on: Boolean = false, onClick: () -> Unit, content: @Composable () -> Unit) {
    val c = Theme.c
    Box(
        Modifier
            .size(44.dp)
            .shadow(4.dp, CircleShape)
            .then(if (on) Modifier.gleam(CircleShape, glow = 0.dp) else Modifier.background(c.surface, CircleShape).glass(CircleShape, Pane.Round))
            .clip(CircleShape)
            .pressable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** بوصلة الخريطة المائلة: رأسها الأحمر للشمال، والضغط عليها يعيده إلى أعلى الشاشة */
@Composable
internal fun Compass(space: MapSpace) {
    val c = Theme.c
    Disc("الشمال إلى أعلى", onClick = space::north) {
        val path = remember { Path() }
        Canvas(Modifier.size(28.dp)) {
            val o = center
            val wide = size.width * 0.2f
            // نصف الإبرة الأيمن أغمق فتبدو مجسّمة
            fun half(tip: Float, edge: Float, color: Color) {
                path.rewind()
                path.moveTo(o.x, tip)
                path.lineTo(edge, o.y)
                path.lineTo(o.x, o.y)
                path.close()
                drawPath(path, color)
            }
            withTransform({
                scale(1f, cos(space.pitch * PI.toFloat() / 180f).coerceAtLeast(0.75f))
                rotate(-space.bearing)
            }) {
                listOf(0f to c.danger, size.height to c.textFaint).forEach { (tip, color) ->
                    half(tip, o.x - wide, color)
                    half(tip, o.x + wide, lerp(color, Color.Black, 0.28f))
                }
                drawCircle(c.surface, 2.dp.toPx())
            }
        }
    }
}

/** التبديل بين الخريطة المسطّحة وثلاثية الأبعاد */
@Composable
internal fun SpaceSwitch(on: Boolean, onClick: () -> Unit) = Disc(if (on) "الخريطة المسطّحة" else "الخريطة ثلاثية الأبعاد", on, onClick) {
    Text(if (on) "2D" else "3D", style = Theme.t.label.copy(fontWeight = FontWeight.Bold), color = if (on) Theme.c.skin.ink else Theme.c.text)
}
