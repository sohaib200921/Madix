package com.madixnexus.desktop.ui.opening

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.ui.components.LocalPageSurface
import com.madixnexus.desktop.ui.components.PageTexture
import com.madixnexus.desktop.ui.components.Scenery
import com.madixnexus.desktop.ui.theme.Effects
import com.madixnexus.desktop.ui.theme.Theme
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

// ---------------------------------------------------------------------
// شاشة الإقلاع: نقطة في وسط الشاشة تكبر فتصير الشعار، والجليد يرتفع من تحته، ثم تنفتح من قلبه عدسة على الصفحة.
// كل ما فيها دالة في زمن واحد بالثواني: يُقرأ وقت الرسم فقط، فلا يُعاد بناء شيء أثناء الحركة.
// ---------------------------------------------------------------------

/** لحظة انفتاح العدسة، ونهاية الحركة كلها */
internal const val EXIT = 2.5f
internal const val END = EXIT + 1.2f

/** حول هذه اللحظة تعمل الصفحة تحت الإصبع، وما بقي من العدسة خارج الشاشة */
private const val FREE = EXIT + 1f

/** أطول انتظار لرسم المشهد، ثم لتسليم شاشة النظام، بالملّي ثانية */
private const val PATIENCE = 2_500L
private const val HANDOVER = 400L

/** اللمس قبل العدسة يسرّع ما بقي بهذا القدر */
private const val HURRY = 5f

/**
 * فتح التطبيق من الصفر. يبدؤه النشاط مرة لكل تشغيل، وعودته من الخلفية لا تعيده.
 * الصفحة تُبنى وتُحمَّل بياناتها من أوله، فلا يؤخّرها.
 */
@Stable
class Opening {
    var playing by mutableStateOf(false)
        private set

    /** رُسم المشهد: شاشة النظام تُرفع الآن وتحتها النقطة نفسها في مكانها */
    var ready by mutableStateOf(false)
        private set

    internal var ground by mutableStateOf(Color.Unspecified)
        private set

    private var handed by mutableStateOf(false)
    private var hurried by mutableStateOf(false)
    private val clock = Animatable(0f)
    internal val time: Float get() = clock.value

    /** ظهرت الصفحة داخل العدسة، أو لا إقلاع أصلاً: هنا يبدأ ما يتحرك فيها */
    val revealed: Boolean get() = !playing || time > EXIT + 0.3f

    fun begin() {
        playing = true
    }

    /** لون شاشة النظام قبله، يُعرف بعد تحميل الجلسة */
    fun from(ground: Color) {
        this.ground = ground
    }

    /** رفع النظام شاشته */
    fun handOver() {
        handed = true
    }

    internal fun hurry() {
        hurried = true
    }

    fun end() {
        playing = false
    }

    /** حتى تظهر الصفحة: ما يفتح نافذة وحده (كطلب البصمة) ينتظره */
    suspend fun await() {
        snapshotFlow { playing }.first { !it }
    }

    /** يقف عند لحظة، للاختبارات والصور */
    internal suspend fun hold(at: Float) {
        clock.snapTo(at)
    }

    internal suspend fun play(drawn: suspend () -> Unit) {
        withTimeoutOrNull(PATIENCE) { drawn() }
        ready = true
        repeat(2) { withFrameNanos { } }
        coroutineScope {
            val pace = launch { watch() }
            val logo = launch { run(EXIT) }
            val touch = launch {
                snapshotFlow { hurried }.first { it }
                logo.cancelAndJoin()
                run(EXIT, HURRY)
            }
            logo.join()
            if (hurried) touch.join() else touch.cancelAndJoin()
            pace.cancelAndJoin()
        }
        run(END)
        end()
    }

    /** يقيس سرعة الجهاز على حركة تعمل أصلاً: لا صورة تُرسم لأجله */
    private suspend fun watch() {
        val gaps = ArrayList<Float>()
        try {
            var last = withFrameNanos { it }
            while (true) withFrameNanos {
                gaps += (it - last) / 1e6f
                last = it
            }
        } finally {
            Effects.measured(gaps)
        }
    }

    private suspend fun run(to: Float, speed: Float = 1f) {
        val _ = clock.animateTo(to, tween(((to - clock.value) * 1000 / speed).roundToInt().coerceAtLeast(0), easing = LinearEasing))
    }
}

/** يعرض [content] من خلف شاشة الإقلاع ما دامت تعمل؛ و[running] خطأ يبقيها واقفة على لحظتها */
@Composable
internal fun OpeningStage(opening: Opening, running: Boolean = true, content: @Composable () -> Unit) {
    // جهاز لا يلحق بالحركة يُفتح على الصفحة مباشرة: إقلاع متقطع يبدو تعليقاً
    val playing = opening.playing && !Effects.light
    if (opening.playing && !playing) LaunchedEffect(opening) { opening.end() }
    val scenery = if (playing) rememberScenery() else null
    val plan = if (playing) rememberPlan() else null
    if (playing && running) {
        val drawn = rememberUpdatedState(scenery)
        LaunchedEffect(opening) { opening.play { snapshotFlow { drawn.value }.first { it != null } } }
    }
    // الصفحة في مكان واحد من الشجرة قبل النهاية وبعدها: لا يُعاد بناؤها ولا تفقد شيئاً
    Box(Modifier.fillMaxSize()) {
        if (plan != null) {
            View(opening, scenery)
            Emblem(opening, plan, scenery)
        }
        Box(if (plan != null) Modifier.fillMaxSize().lens(opening, plan, scenery, Theme.c.dark, Theme.c.bg).clearAndSetSemantics { } else Modifier.fillMaxSize()) {
            if (plan != null && textured()) PageTexture(Modifier.matchParentSize())
            Box(if (plan != null) Modifier.fillMaxSize().rises(opening) else Modifier.fillMaxSize()) { content() }
        }
        if (plan != null) Shield(opening)
    }
}

/** الصفحة لا تُلمس قبل أن تظهر، واللمس يستعجل ظهورها */
@Composable
private fun Shield(opening: Opening) {
    val up by remember(opening) { derivedStateOf { opening.time < FREE } }
    if (up) Box(
        Modifier.fillMaxSize().pointerInput(opening) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach {
                        if (it.changedToDown()) opening.hurry()
                        it.consume()
                    }
                }
            }
        },
    )
}

/** ملمس اختاره المسؤول فوق خلفية التطبيق: لا يُرسم في المشهد، فيظهر بتدرّج */
@Composable
internal fun textured() = LocalPageSurface.current.let { !it.black && it.texture != "mesh" }

@Composable
private fun rememberScenery(): Scenery? {
    val c = Theme.c
    val size = LocalWindowInfo.current.containerSize
    val page = LocalPageSurface.current
    val hue = if (c.skin.own) c.glow else Color.Unspecified
    val key = remember(size, c.dark, page, hue) { Scenery.key(size, c.dark, page, hue) }
    val made by produceState<Scenery?>(null, key) { if (key != null) value = withContext(Dispatchers.Default) { Scenery.draw(key) } }
    return made
}

/** أماكن الشعار والاسم وما تحتهما على شاشة [width]×[height]. [low] ما يأخذه شريط أزرار الهاتف من أسفلها */
internal class Plan(val width: Dp, val height: Dp, low: Dp) {
    /** مقاس الشعار والاسم: أصغر على الشاشات القصيرة والضيقة، وأكبر على اللوحي */
    val k = if (width >= 600.dp && height >= 800.dp) 1.25f else minOf(1f, width / 380.dp, (height + 80.dp) / 620.dp).coerceAtLeast(SMALLEST)
    val middle = height / 2

    /** وسط الشعار والاسم والسطر حين تستقر */
    val mark = middle - 81.dp * k
    val name = middle + 39.dp * k
    val line = middle + 82.dp * k
    val by = height - maxOf(low + 26.dp, 50.dp * k)
    val bar = by - 36.dp * k

    /** قلب الشعار: منه تنفتح العدسة */
    val hub = mark + 98.dp * k * 4f / 64f

    private companion object {
        /** نافذة لم تأخذ مقاسها بعد عرضها صفر، والخط بمقاس صفر لا يُرسم */
        const val SMALLEST = 0.3f
    }
}

@Composable
private fun rememberPlan(): Plan {
    val density = LocalDensity.current
    val size = LocalWindowInfo.current.containerSize
    val low = WindowInsets.navigationBars.getBottom(density)
    return remember(size, low, density) { with(density) { Plan(size.width.toDp(), size.height.toDp(), low.toDp()) } }
}

// ---------------------------------------------------------------------
// حساب الحركة
// ---------------------------------------------------------------------

internal val Settle = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
internal val Glide = CubicBezierEasing(0.3f, 0f, 0.05f, 1f)

/** ما مضى من حركة تبدأ عند [from] وتدوم [long]: من صفر إلى واحد */
internal fun part(t: Float, from: Float, long: Float, ease: Easing = Settle) = ease.transform(((t - from) / long).coerceIn(0f, 1f))

internal fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k

/** الصفحة تصعد قليلاً وهي تظهر داخل العدسة */
private fun Modifier.rises(opening: Opening) = graphicsLayer {
    val t = opening.time
    val k = part(t, EXIT + 0.34f, 0.85f)
    alpha = part(t, EXIT + 0.34f, 0.36f, LinearEasing)
    translationY = (1 - k) * 40.dp.toPx()
    scaleX = mix(0.95f, 1f, k)
    scaleY = scaleX
}
