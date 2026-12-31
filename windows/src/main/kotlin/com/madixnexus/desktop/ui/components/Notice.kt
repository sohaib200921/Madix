package com.madixnexus.desktop.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

// ---------------------------------------------------------------------
// إشعار عائم أعلى الشاشة مع إمكانية التراجع: ينزل بنعومة، ويُسحب بالإصبع إلى أي جهة فيختفي نحوها
// ---------------------------------------------------------------------

enum class NoticeKind { Success, Error, Info, Warning }

data class Notice(
    val text: String, val kind: NoticeKind = NoticeKind.Success, val action: String? = null, val onAction: (() -> Unit)? = null,
    val id: Long = System.nanoTime(), internal val window: Any? = null,
)

@Stable
class NoticeState {
    var current by mutableStateOf<Notice?>(null)
        private set

    /** الإصبع على التنبيه: لا يختفي من نفسه وهو ممسوك */
    internal var held by mutableStateOf(false)

    /** النوافذ المفتوحة بترتيب فتحها */
    private val windows = mutableStateListOf<Any>()

    fun show(text: String?, kind: NoticeKind = NoticeKind.Success, action: String? = null, onAction: (() -> Unit)? = null) {
        if (text.isNullOrBlank()) return
        current = Notice(Fmt.prose(text), kind, action, onAction, window = windows.lastOrNull())
    }

    fun error(text: String?) = show(text, NoticeKind.Error)
    fun dismiss() { current = null }

    /** ما يُعرض في [window]: ما ظهر وهي أعلى النوافذ. وفي الصفحة (null) الباقي، ومنه ما أُغلقت نافذته */
    internal fun shownIn(window: Any?): Notice? = current?.takeIf { n -> n.window.takeIf { it in windows } === window }

    internal fun opened(window: Any) = windows.add(window)
    internal fun closed(window: Any) = windows.remove(window)
}

val LocalNotice = staticCompositionLocalOf { NoticeState() }

private val NoticeShape = RoundedCornerShape(22.dp)
private val NoticeWidth = 520.dp

/** التنبيه أعلى الصفحة؛ وما كان لنافذة مفتوحة يظهر فيها، لأن الصفحة تحتها مموّهة */
@Composable
fun NoticeHost(state: NoticeState) {
    val n = state.current
    LaunchedEffect(n?.id, state.held) {
        if (n != null && !state.held) {
            delay(if (n.action != null) 6000 else 3200)
            if (state.current?.id == n.id) state.dismiss()
        }
    }
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp), contentAlignment = Alignment.TopCenter) {
        NoticeSlot(state, null)
    }
}

/** مكان تنبيهات [window]؛ يبقى نصها ظاهراً حتى تكتمل حركة اختفائها. و[top] ما فوقها من فراغ وهي ظاهرة فقط */
@Composable
internal fun NoticeSlot(state: NoticeState, window: Any?, modifier: Modifier = Modifier, top: Dp = 0.dp) {
    AnimatedContent(
        state.shownIn(window), modifier,
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None using SizeTransform(clip = false) { _, _ -> tween(320, easing = Calm) } },
        contentAlignment = Alignment.TopCenter, contentKey = { it?.id }, label = "notice",
    ) { n ->
        if (n != null) {
            // نزوله وصعوده، ثم أيقونته بعده بلحظة. وما حلّ تنبيه جديد مكانه يتراجع خلفه ولا يصعد عكس نزوله
            val shown by transition.animateFloat({ if (targetState == EnterExitState.Visible) spring(0.7f, 260f) else tween(230, easing = FastOutLinearInEasing) }, label = "shown") { if (it == EnterExitState.Visible) 1f else 0f }
            val mark by transition.animateFloat({ if (targetState == EnterExitState.Visible) tween(520, 190, Calm) else tween(230) }, label = "mark") { if (it == EnterExitState.Visible) 1f else 0f }
            val replaced = state.current != null && state.current?.id != n.id
            NoticeCard(n, { shown }, { mark }, replaced, { state.held = it }, Modifier.padding(top = top)) { if (state.current?.id == n.id) state.dismiss() }
        }
    }
}

private val Calm = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/** سحب التنبيه: يتبع الإصبع إلى أي جهة، فإن أُفلت بعيداً أو بدفعة طار نحوها، وإلا عاد مكانه */
@Stable
private class Fling(private val scope: CoroutineScope) {
    val at = Animatable(Offset.Zero, Offset.VectorConverter)
    val gone = Animatable(0f)

    fun drag(by: Offset) { scope.launch { at.snapTo(at.value + by) } }

    fun back(speed: Offset = Offset.Zero) { scope.launch { at.animateTo(Offset.Zero, spring(0.72f, Spring.StiffnessMediumLow), speed) } }

    fun away(speed: Offset, reach: Float, onEnd: () -> Unit) {
        val push = at.value + speed * 0.05f
        val way = push / push.getDistance().coerceAtLeast(1f)
        scope.launch { at.animateTo(at.value + way * reach, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessLow), speed) }
        scope.launch {
            gone.animateTo(1f, tween(240, easing = Calm))
            onEnd()
        }
    }
}

@Composable
private fun NoticeCard(n: Notice, shown: () -> Float, mark: () -> Float, replaced: Boolean, onHold: (Boolean) -> Unit, modifier: Modifier = Modifier, onDismiss: () -> Unit) {
    val c = Theme.c
    val tint = when (n.kind) {
        NoticeKind.Success -> c.success
        NoticeKind.Error -> c.danger
        NoticeKind.Info -> c.info
        NoticeKind.Warning -> c.warning
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val close by rememberUpdatedState(onDismiss)
    val hold by rememberUpdatedState(onHold)
    val behind by rememberUpdatedState(replaced)
    val fling = remember { Fling(scope) }
    DisposableEffect(Unit) { onDispose { hold(false) } }
    // الظل يخفت أولاً: ما كان شفافاً يُقصّ ظله عند حده
    fun fade() = (shown() * 1.7f).coerceIn(0f, 1f) * (1f - fling.gone.value)
    fun shade() = ((shown() - 0.6f) / 0.4f).coerceIn(0f, 1f) * (1f - fling.gone.value * 4f).coerceAtLeast(0f)
    Row(
        modifier
            // خارج الطبقة المتحركة: موضع الإصبع يُقاس على الشاشة لا على البطاقة التي تتبعه
            .pointerInput(fling) {
                val far = 64.dp.toPx()
                val quick = 420.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (fling.gone.value > 0f) return@awaitEachGesture
                    hold(true)
                    val track = VelocityTracker()
                    var moved = fling.at.value
                    fun follow(change: PointerInputChange, by: Offset) {
                        change.consume()
                        moved += by
                        track.addPosition(change.uptimeMillis, change.position)
                        fling.drag(by)
                    }
                    val start = awaitTouchSlopOrCancellation(down.id) { change, over -> follow(change, over) }
                    var beyond = false
                    // كل حركة للإصبع هنا حتى يرتفع، وإن لم يتحرك: ما يُترك منها تلتقطه اللوحة السفلية وتنزل
                    var ended = false
                    while (start != null) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == start.id } ?: break
                        if (change.isConsumed) break
                        ended = !change.pressed
                        follow(change, change.positionChange())
                        if (ended) break
                        if (!beyond && moved.getDistance() > far) {
                            beyond = true
                            haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        }
                    }
                    val speed = track.calculateVelocity().let { Offset(it.x, it.y) }
                    // دفعة عكس السحب تعني العودة
                    val along = (moved.x * speed.x + moved.y * speed.y) / moved.getDistance().coerceAtLeast(1f)
                    if (ended && along > -quick && (moved.getDistance() > far || along > quick)) {
                        fling.away(speed, if (abs(moved.x) > abs(moved.y)) size.width.toFloat() else 190.dp.toPx()) { close() }
                    } else {
                        if (start != null) fling.back(speed)
                        hold(false)
                    }
                }
            }
            .graphicsLayer {
                val s = shown()
                val away = fling.gone.value
                translationX = fling.at.value.x
                translationY = fling.at.value.y - if (behind) 0f else (1f - s) * (size.height + 28.dp.toPx())
                val scale = lerp(if (behind) 0.94f else 0.88f, 1f, s) * lerp(1f, 0.92f, away)
                scaleX = scale
                scaleY = scale
                alpha = fade()
                val r = 9.dp.toPx() * maxOf(1f - s, away)
                renderEffect = if (LiveBlur && r > 0.5f) BlurEffect(r, r, TileMode.Decal) else null
            }
            // على نافذة عريضة: لوح بقدر الكلام في وسط الأعلى، لا شريط يمتد فوق الصفحة كلها
            .widthIn(max = NoticeWidth)
            .fillMaxWidth()
            .semantics {
                liveRegion = LiveRegionMode.Polite
                dismiss { close(); true }
            }
            .dropShadow(NoticeShape) { radius = 28.dp.toPx(); offset = Offset(0f, 12.dp.toPx()); color = Color.Black; alpha = (if (c.dark) 0.55f else 0.22f) * shade() }
            .frost(NoticeShape)
            .clip(NoticeShape)
            .border(1.dp, tint.copy(alpha = 0.35f), NoticeShape)
            .clickable(onClick = onDismiss)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            when (n.kind) {
                NoticeKind.Success -> Lucide.CircleCheck
                NoticeKind.Error -> Lucide.CircleAlert
                NoticeKind.Info -> Lucide.Info
                NoticeKind.Warning -> Lucide.TriangleAlert
            },
            null, tint = tint,
            modifier = Modifier
                .size(20.dp)
                .drawBehind {
                    // موجة واحدة تخرج من الأيقونة وتذوب
                    val m = mark()
                    if (m > 0f && m < 1f) drawCircle(tint.copy(alpha = 0.5f * (1f - m)), size.minDimension * lerp(0.45f, 1.05f, m), style = Stroke(1.6.dp.toPx()))
                }
                .graphicsLayer {
                    val p = lerp(0.5f, 1f, mark())
                    scaleX = p
                    scaleY = p
                },
        )
        Spacer(Modifier.width(10.dp))
        Text(n.text, style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
        if (n.action != null) {
            Text(
                n.action, style = Theme.t.bodyStrong, color = c.primary,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { n.onAction?.invoke(); onDismiss() }.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

/** النافذة المفتوحة: ما يظهر من تنبيهات وهي أعلى النوافذ يُعرض في [NoticeSlot] الذي فيها */
@Composable
internal fun rememberNoticeWindow(state: NoticeState): Any {
    val window = remember { Any() }
    DisposableEffect(state, window) {
        state.opened(window)
        onDispose { state.closed(window) }
    }
    return window
}
