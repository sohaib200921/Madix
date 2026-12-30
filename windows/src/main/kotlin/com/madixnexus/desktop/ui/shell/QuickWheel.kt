package com.madixnexus.desktop.ui.shell

import com.madixnexus.desktop.compat.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.ui.components.AppIcon
import com.madixnexus.desktop.ui.components.LiveBlur
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.screens.more.Module
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** بين عنصر والذي يليه على العجلة، بالدرجات */
private const val Gap = 40f

/** بُعد العنصر عن أعلى العجلة، بالدرجات: يخرج من وراء الشريط عند الأول، ويكتمل عند الثاني */
private const val Horizon = 92f
private const val Full = 50f

/** أقل عدد يدور بلا نهاية؛ وما دونه يقف عند أوله وآخره */
private const val Endless = 5

/** ما يُسحب من عجلة لها أول وآخر بعد آخرها */
private const val Give = 0.35f

/** أسرع ما تدور، بالعناصر في الثانية: تُحسّ هزة كل عنصر وحدها */
private const val Fastest = 16f

/** تدور قليلاً وهي تنفتح، فيُعرف أنها عجلة */
private const val RollIn = 2f

/** ما بين العناصر وحافة العجلة، وفيه علاماتها */
private val Rim = 15.dp
private val Notch = 5.dp

private fun rad(degrees: Float) = degrees * (Math.PI.toFloat() / 180f)

private fun ramp(from: Float, to: Float, at: Float): Float = ((at - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** مقاسات العجلة: مركزها الزر، ولا يبين منها إلا ما فوق الشريط. [above] ما فوق الزر من الشاشة */
internal class WheelSize(width: Dp, above: Dp, fontScale: Float) {
    val circle: Dp = if (width < 380.dp) 48.dp else 54.dp
    private val edge = Rim + circle / 2
    private val most = above - edge - 10.dp

    /** ارتفاع يتسع لاسم العنصر الأعلى في سطرين فوق زر التخصيص */
    private val enough = 150.dp + 44.dp * (fontScale - 1f).coerceAtLeast(0f)
    val rx: Dp = minOf(width / 2 - 7.dp - edge, 176.dp, most).coerceAtLeast(90.dp)
    val ry: Dp = rx.coerceAtLeast(minOf(enough, most))

    /** أوسع ما يأخذه اسم العنصر كي لا يبلغ اسم جاره */
    val room: Dp = (rx * 0.56f).coerceAtMost(72.dp)

    /** في شاشة قصيرة جداً لا مكان لزر التخصيص تحت الاسم */
    val arranges = ry >= enough
}

/** دوران العجلة: [turn] رقم العنصر الذي في أعلاها، وكسره ما بينه وبين التالي */
@Stable
internal class Wheel(val count: Int, private val scope: CoroutineScope) {
    private val endless = count >= Endless
    private val home = if (endless) 0f else ((count - 1) / 2).toFloat()
    private var job: Job? = null

    /** سرعة دورانها الآن، بالعناصر في الثانية */
    private var pace = 0f

    var turn by mutableFloatStateOf(home)
        private set

    val focus: Int get() = turn.roundToInt().mod(count)

    /** بُعد العنصر [i] عن أعلى العجلة، بعدد العناصر: السالب ما مضى والموجب ما يأتي */
    fun offset(i: Int): Float {
        if (!endless) return i - turn
        val half = count / 2f
        return (i - turn + half).mod(count.toFloat()) - half
    }

    /** اللمس يوقفها؛ ويعيد إن كانت تدور دوراناً يُرى */
    fun grab(): Boolean {
        val moving = job?.isActive == true && abs(pace) > 0.8f
        job?.cancel()
        pace = 0f
        return moving
    }

    fun drag(items: Float) {
        turn = (turn + items).let { if (endless) it else it.coerceIn(-Give, count - 1 + Give) }
    }

    /** تُترك بسرعة [speed] عنصراً في الثانية: تكمل دورانها وتقف على عنصر */
    fun release(speed: Float = 0f) {
        val fast = speed.coerceIn(-Fastest, Fastest)
        to((turn + fast * 0.24f).roundToInt(), fast)
    }

    fun show(i: Int) = to((turn + offset(i)).roundToInt())

    fun rollIn() {
        grab()
        turn = home - RollIn
        run(home, 0f, 95f)
    }

    private fun to(slot: Int, speed: Float = 0f) {
        grab()
        val end = (if (endless) slot else slot.coerceIn(0, count - 1)).toFloat()
        run(end, speed, if (abs(end - turn) > 1f) 130f else 340f)
    }

    private fun run(end: Float, speed: Float, stiffness: Float) {
        job = scope.launch {
            animate(turn, end, speed, spring(dampingRatio = 0.82f, stiffness = stiffness)) { v, now ->
                turn = v
                pace = now
            }
        }
    }
}

/**
 * الاختصارات على عجلة حول الزر تُلفّ بالإصبع: مع كل لفة يخرج عنصر من وراء الشريط ويصل آخر إلى أعلاها، ومعه هزة كهزة ضغط الزر.
 * العنصر الأعلى أكبرها، ولمس أي عنصر ظاهر يفتحه. [dockHeight] ارتفاع الشريط بتذييله من أسفل الشاشة.
 */
@Composable
fun QuickActions(open: Boolean, actions: List<Module>, dockHeight: Dp, onOpen: (Module) -> Unit, onArrange: () -> Unit, onDismiss: () -> Unit) {
    if (actions.isEmpty()) return
    val scope = rememberCoroutineScope()
    val wheel = remember(actions.size) { Wheel(actions.size, scope) }
    val out = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(open) {
        if (open) out.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 230f)) else if (out.value > 0f) out.animateTo(0f, tween(210))
    }
    LaunchedEffect(open, wheel) {
        if (!open) return@LaunchedEffect
        wheel.rollIn()
        var felt = wheel.turn.roundToInt()
        // أبعد من النصف بقليل: إصبع يقف بين عنصرين لا يهز مرتين
        snapshotFlow { wheel.turn }.collect {
            if (abs(it - felt) > 0.56f) {
                felt = it.roundToInt()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
    val shown by remember { derivedStateOf { out.value > 0.001f } }
    if (!open && !shown) return
    BackHandler(open, onDismiss)
    // قبل قياس الشريط (لا يحدث عملياً): تقدير بلا تكبير الخط
    val dock = if (dockHeight > 0.dp) dockHeight else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 120.dp
    val c = Theme.c
    // ما يأتي من جهة نهاية السطر
    val side = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val above = maxHeight - dock + OrbSize / 2
        val size = remember(maxWidth, above, density.fontScale) { WheelSize(maxWidth, above, density.fontScale) }
        val rx = with(density) { size.rx.toPx() }
        val ry = with(density) { size.ry.toPx() }
        val center = with(density) { Offset(maxWidth.toPx() / 2, above.toPx()) }

        // مكان العنصر [i] من الزر، وما ظهر منه
        fun angle(i: Int) = wheel.offset(i) * Gap
        fun seen(i: Int) = ramp(Horizon, Full, abs(angle(i)))
        fun big(i: Int) = 0.4f + 0.6f * seen(i) + 0.2f * ramp(Gap, 0f, abs(angle(i)))
        fun spot(i: Int): Offset {
            val a = rad(angle(i))
            val far = 0.3f + 0.7f * out.value
            return Offset(side * rx * far * sin(a), -ry * far * cos(a))
        }
        Box(
            Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = "الاختصارات"
                    stateDescription = actions[wheel.focus].label
                    if (actions.size > 1) {
                        progressBarRangeInfo = ProgressBarRangeInfo(wheel.focus.toFloat(), 0f..(actions.size - 1).toFloat(), actions.size - 2)
                        setProgress {
                            wheel.show(it.roundToInt().coerceIn(actions.indices))
                            true
                        }
                    }
                }
                .pointerInput(wheel, center, rx, ry, side) { turns(wheel, center, rx, ry, side) }
                .drawBehind { dome(wheel.turn, out.value, center, rx, ry, (size.circle / 2 + Rim).toPx(), side, c.dark, c.primary, c.raised.takeIf { !LiveBlur }) },
        ) {
            // الصفحة خلفها مموّهة (في MainShell)، ولمسها يغلقها
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
            actions.forEachIndexed { i, a ->
                key(a.label) {
                    val here by remember(wheel, i) { derivedStateOf { abs(angle(i)) < Horizon } }
                    if (here) {
                        val go = {
                            // ما لم يكتمل خروجه يأتي إلى الأعلى أولاً
                            if (abs(wheel.offset(i)) > 1.5f) wheel.show(i)
                            else {
                                onDismiss()
                                onOpen(a)
                            }
                        }
                        Box(
                            Modifier.align(AbsoluteAlignment.TopLeft).centered(center) {
                                val at = spot(i)
                                translationX = at.x
                                translationY = at.y
                                alpha = (seen(i) * 1.7f).coerceAtMost(1f) * out.value.coerceIn(0f, 1f)
                                scaleX = big(i) * (0.4f + 0.6f * out.value)
                                scaleY = scaleX
                            },
                        ) { AppIcon(a.icon, a.tint, size.circle, CircleShape, a.label, go) }
                        // الاسم تحت دائرته، ويظهر حين تعلو عن الشريط
                        QuickName(
                            a.label, size.room,
                            Modifier.align(AbsoluteAlignment.TopLeft).centered(center) {
                                val at = spot(i)
                                translationX = at.x
                                translationY = at.y + size.circle.toPx() / 2 * big(i) + 5.dp.toPx() + this.size.height / 2
                                alpha = ramp(64f, 46f, abs(angle(i))) * ramp(0.55f, 1f, out.value)
                            }.clickable(remember { MutableInteractionSource() }, indication = null, onClick = go),
                        )
                    }
                }
            }
            if (size.arranges) Box(
                Modifier.align(AbsoluteAlignment.TopLeft).centered(center) {
                    translationY = -(OrbSize / 2 + 7.dp + Arrange / 2).toPx()
                    alpha = ramp(0.4f, 1f, out.value)
                    scaleX = 0.6f + 0.4f * out.value
                    scaleY = scaleX
                },
            ) { AppIcon(Lucide.SlidersHorizontal, c.primary, Arrange, CircleShape, "تخصيص", onArrange) }
        }
    }
}

private val Arrange = 36.dp

/** وسط العنصر على [at] في إطار بحجم الشاشة، وما بعده في [layer] بلا إعادة ترتيب */
private fun Modifier.centered(at: Offset, layer: GraphicsLayerScope.() -> Unit) = layout { measurable, _ ->
    val p = measurable.measure(Constraints())
    layout(p.width, p.height) { p.placeWithLayer((at.x - p.width / 2f).roundToInt(), (at.y - p.height / 2f).roundToInt(), layerBlock = layer) }
}

/** الإصبع يلفّ العجلة من أي مكان فوق الشريط: ما يُحسب من حركته ما دار منها حول الزر */
private suspend fun PointerInputScope.turns(wheel: Wheel, center: Offset, rx: Float, ry: Float, side: Float) {
    val track = VelocityTracker()
    fun items(at: Offset, move: Offset): Float {
        val p = at - center
        val away = hypot(p.x, p.y).coerceAtLeast(1f)
        val along = (p.x * move.y - p.y * move.x) / away
        return -side * along / away.coerceIn(minOf(rx, ry) * 0.7f, maxOf(rx, ry) * 1.25f) / rad(Gap)
    }
    // قبل ما تحت الإصبع: ما بدأ على عنصر أو على الفراغ لفّة، لا لمسة تفتح أو تغلق
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // اللمسة التي توقفها لا تفتح شيئاً ولا تغلقها
        if (wheel.grab()) down.consume()
        track.resetTracking()
        track.addPointerInputChange(down)
        var last = down.position
        var moved = Offset.Zero
        var turning = false
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                if (turning) change.consume()
                break
            }
            val move = change.positionChange()
            track.addPointerInputChange(change)
            last = change.position
            moved += move
            if (!turning && moved.getDistance() > viewConfiguration.touchSlop) turning = true
            if (turning) {
                wheel.drag(items(change.position, move))
                change.consume()
            }
        }
        val speed = if (turning) track.calculateVelocity() else Velocity.Zero
        wheel.release(items(last, Offset(speed.x, speed.y)))
    }
}

/** جسم العجلة: زجاج يكبر من الزر ويذوب طرفاه عند الشريط، وعلاماتها تدور معها، وفي أعلاها مؤشر ثابت */
private fun DrawScope.dome(turn: Float, out: Float, center: Offset, rx: Float, ry: Float, edge: Float, side: Float, dark: Boolean, accent: Color, ground: Color?) {
    val grown = 0.4f + 0.6f * out
    val seen = out.coerceIn(0f, 1f)
    val wide = (rx + edge) * grown
    val tall = (ry + edge) * grown
    val box = Offset(center.x - wide, center.y - tall)
    val oval = Size(wide * 2, tall * 2)
    fun fade(top: Color) = Brush.verticalGradient(0f to top, 0.45f to top.copy(alpha = top.alpha * 0.55f), 1f to top.copy(alpha = 0f), startY = center.y - tall, endY = center.y)
    // قبل أندرويد 12 الصفحة خلفها غير مموّهة: جسم مصمت كي لا يختلط كلامها بأسماء العناصر
    if (ground != null) drawArc(ground, 180f, 180f, true, box, oval, alpha = seen * 0.94f)
    drawArc(fade(Color.White.copy(alpha = if (dark) 0.07f else 0.34f)), 180f, 180f, true, box, oval, alpha = seen)
    drawArc(fade(Color.White.copy(alpha = if (dark) 0.30f else 0.95f)), 180f, 180f, false, box, oval, alpha = seen, style = Stroke(1.3.dp.toPx()))
    val notch = Notch.toPx()
    val step = Gap / Notches
    val first = floor(turn) - turn
    for (n in -3 * Notches..3 * Notches) {
        val a = first * Gap + n * step
        if (abs(a) > 84f) continue
        val main = n % Notches == 0
        val x = side * sin(rad(a))
        val y = -cos(rad(a))
        val from = 3.dp.toPx()
        val to = from + if (main) notch else notch * 0.55f
        drawLine(
            accent, Offset(center.x + x * (wide - from), center.y + y * (tall - from)), Offset(center.x + x * (wide - to), center.y + y * (tall - to)),
            strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round, alpha = seen * ramp(84f, 30f, abs(a)) * if (main) 0.6f else 0.3f,
        )
    }
    drawArc(accent, 270f - 6f, 12f, false, box, oval, alpha = seen, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round))
}

/** علامات الحافة بين عنصر والذي يليه */
private const val Notches = 5

/** اسم الاختصار في سطرين على الأكثر ضمن [room]؛ والكلمة الطويلة يصغر خطها بدل أن تنكسر */
@Composable
private fun QuickName(label: String, room: Dp, modifier: Modifier) {
    val style = Theme.t.caption.copy(fontWeight = FontWeight.Medium)
    val measurer = rememberTextMeasurer()
    val inside = with(LocalDensity.current) { (room - 2.dp).toPx() }
    val fit = remember(label, style, inside) { (inside / label.split(' ').maxOf { measurer.measure(it, style).size.width }).coerceIn(0.75f, 1f) }
    Text(
        label, style = if (fit < 1f) style.copy(fontSize = style.fontSize * fit, lineHeight = style.lineHeight * fit) else style,
        color = Theme.c.text, maxLines = 2, textAlign = TextAlign.Center,
        // دائرته تحمل الاسم نفسه لقارئ الشاشة
        modifier = modifier.widthIn(max = room).semantics { hideFromAccessibility() },
    )
}
