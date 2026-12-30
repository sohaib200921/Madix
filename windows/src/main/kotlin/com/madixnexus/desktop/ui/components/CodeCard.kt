package com.madixnexus.desktop.ui.components

import com.madixnexus.desktop.core.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.latin
import com.madixnexus.desktop.core.net.ApiException
import com.madixnexus.desktop.data.CodeRoute
import com.madixnexus.desktop.data.CodeStep
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * رمز التحقق المرسل إلى هاتف أو بريد: ستة مربعات تصطفّ أثناء الكتابة، وتدور في حلقة أثناء التحقق،
 * ثم تصل بينها خطوط خضراء وتجتمع في علامة صح. الخطأ يهزّها ويعيدها إلى صفها.
 */

/** وجهة الرمز: هاتف أو بريد، وقيمتها مخفي وسطها كما يردّها الخادم */
@Immutable
data class CodeTarget(val email: Boolean, val to: String)

/** نصوص البطاقة: شاشة الدخول وحدها بلغتين */
@Immutable
class CodeText(
    val sentTo: String, val label: String, val verify: String, val checking: String, val verified: String, val missing: String,
    val again: String, val againIn: String, val sendTo: String,
) {
    companion object {
        val Arabic = CodeText(
            sentTo = "أدخل الرمز المكوّن من 6 أرقام المرسل إلى", label = "رمز التحقق", verify = "تحقق من الرمز", checking = "جارٍ التحقق", verified = "تم التحقق",
            missing = "لم يصلك الرمز؟", again = "إعادة الإرسال", againIn = "إعادة الإرسال بعد", sendTo = "إرسال الرمز إلى",
        )
        val English = CodeText(
            sentTo = "Enter the 6-digit code we sent to", label = "Verification code", verify = "Verify code", checking = "Verifying…", verified = "Verified",
            missing = "Didn’t get a code?", again = "Resend", againIn = "Resend in", sendTo = "Send the code to",
        )
    }
}

/** رد التحقق من الرمز. [Wrong] خطأ فيُكتب من جديد، و[Unsent] لم يصل إلى الخادم فتبقى أرقامه، و[Over] انتهت الخطوة كلها */
sealed interface CodeAnswer {
    data object Right : CodeAnswer
    class Wrong(val message: String) : CodeAnswer
    class Unsent(val message: String) : CodeAnswer
    data object Over : CodeAnswer
}

/** وجهة الخطوة كما تعرضها البطاقة */
val CodeStep.target get() = CodeTarget(channel == "email", to)
val CodeRoute.target get() = CodeTarget(channel == "email", to)

/** لحظة إتاحة إعادة الإرسال، بساعة الجهاز منذ إقلاعه. ما تعذّر إرساله يُعاد فوراً */
fun CodeStep.until() = if (sent) SystemClock.elapsedRealtime() + wait * 1000L else 0L

/** رد الخادم على الرمز بما تفهمه البطاقة. [say] الرسالة بلغة الشاشة، و[onOver] انتهت المهلة فتبدأ الخطوات من جديد */
suspend fun codeAnswer(say: (String) -> String = { it }, onOver: (String) -> Unit, block: suspend () -> Unit): CodeAnswer = try {
    block()
    CodeAnswer.Right
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    val message = say(e.friendly())
    when {
        e is ApiException && e.restart -> { onOver(message); CodeAnswer.Over }
        e is ApiException && "code" in e.errors -> CodeAnswer.Wrong(message)
        else -> CodeAnswer.Unsent(message)
    }
}

private enum class Phase { Typing, Checking, Wrong, Passed }

private const val Digits = 6
/** مكان الحلقة كلها، وما حول المربعات من فراغ وهي في صفها: البطاقة تتسع حين تدور وتضيق حين تعود، فتبقى قصيرة فوق لوحة المفاتيح */
private val StageHeight = 186.dp
private val RowRoom = 40.dp

/** أخضر النجاح لما يُكتب فوقه بالأبيض: واحد في كل التصاميم */
private val PassInk = listOf(Color(0xFF2BB673), Color(0xFF13844A))
private val PassGlow = Color(0xFF1FA463)

/**
 * وجه الرمز. [until] متى تتاح إعادة الإرسال (بساعة الجهاز منذ إقلاعه)، و[note] رسالة الخادم عن الإرسال نفسه،
 * و[other] الوجهة المسجّلة الأخرى. [check] يتحقق على الخادم، و[onPassed] بعد أن تكتمل حركة النجاح.
 */
@Composable
fun ColumnScope.CodeFace(
    title: String, target: CodeTarget, text: CodeText, until: Long, note: String?, other: CodeTarget?, sending: Boolean,
    onAgain: () -> Unit, onOther: () -> Unit, check: suspend (String) -> CodeAnswer, onPassed: () -> Unit,
) {
    val c = Theme.c
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val keyboard = LocalFocusManager.current
    val moving = motionAllowed()
    val m = remember { CodeMotion() }
    val input = remember { FocusRequester() }
    var value by rememberSaveable(until) { mutableStateOf("") }
    var phase by remember { mutableStateOf(Phase.Typing) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit(code: String) {
        if (phase != Phase.Typing || code.length < Digits) return
        phase = Phase.Checking
        error = null
        keyboard.clearFocus()
        scope.launch {
            val answer = coroutineScope {
                val reply = async { check(code) }
                m.gather(moving)
                reply.await()
            }
            when (answer) {
                CodeAnswer.Right -> {
                    phase = Phase.Passed
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    m.celebrate(moving)
                    onPassed()
                }
                is CodeAnswer.Wrong -> {
                    m.scatter(moving)
                    phase = Phase.Wrong
                    error = answer.message
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    m.shake(moving)
                    value = ""
                    phase = Phase.Typing
                }
                is CodeAnswer.Unsent -> {
                    m.scatter(moving)
                    error = answer.message
                    phase = Phase.Typing
                }
                CodeAnswer.Over -> phase = Phase.Typing
            }
        }
    }

    // الكتابة تبدأ وحدها، وتعود بعد كل محاولة
    LaunchedEffect(phase, until) { if (phase == Phase.Typing) { val _ = runCatching { input.requestFocus() } } }
    val seen = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    // مع صعود لوحة المفاتيح، ومع اتساع الحلقة على الشاشات القصيرة
    LaunchedEffect(error, phase) {
        if (error != null) seen.bringIntoView()
        snapshotFlow { ime.getBottom(density) to m.ring.value }.collectLatest { (keys, ring) -> if (keys > 0 || ring > 0f) seen.bringIntoView() }
    }

    MessageOrb(if (target.email) Lucide.Mail else Lucide.MessageCircle, spinning = phase == Phase.Checking && moving, fresh = phase != Phase.Checking)
    Spacer(Modifier.height(14.dp))
    Text(title, style = Theme.t.title, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(5.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(5.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Text(text.sentTo, style = Theme.t.body, color = c.textDim, textAlign = TextAlign.Center)
        Masked(target.to)
    }
    Spacer(Modifier.height(12.dp))
    // المربعات ورسالة الخطأ تحتها تبقى معاً فوق لوحة المفاتيح
    Column(Modifier.bringIntoViewRequester(seen), horizontalAlignment = Alignment.CenterHorizontally) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
            BasicTextField(
                value = value,
                onValueChange = { v ->
                    // المُلصق كاملاً يحلّ محل ما كُتب قبله
                    val digits = v.latin().filter(Char::isDigit).takeLast(Digits)
                    if (digits != value) {
                        value = digits
                        error = null
                        submit(digits)
                    }
                },
                enabled = phase == Phase.Typing,
                modifier = Modifier.fillMaxWidth().focusRequester(input).semantics {
                    contentDescription = text.label
                    contentType = ContentType.SmsOtpCode
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit(value) }),
                singleLine = true,
                cursorBrush = SolidColor(Color.Transparent),
                textStyle = TextStyle(color = Color.Transparent),
                decorationBox = { inner ->
                    // النص نفسه لا يُرى: مربعاته هي ما يُقرأ
                    Box(Modifier.size(1.dp).graphicsLayer { alpha = 0f }) { inner() }
                    Stage(value, phase, m)
                },
            )
        }
        // سطر الخطأ محجوز مكانه: البطاقة لا تقفز معه
        val message = error ?: note
        Box(Modifier.fillMaxWidth().heightIn(min = 26.dp).padding(bottom = 6.dp), contentAlignment = Alignment.Center) {
            if (message != null) {
                Text(Fmt.prose(message), style = Theme.t.label, color = if (error != null) c.danger else c.textDim, textAlign = TextAlign.Center, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
    VerifyButton(phase, text, ready = value.length == Digits) { submit(value) }
    Spacer(Modifier.height(10.dp))
    val quiet = Modifier.graphicsLayer { alpha = if (phase == Phase.Typing) 1f else 0.45f }
    Again(text, until, sending, live = phase == Phase.Typing, modifier = quiet, onAgain = onAgain)
    if (other != null) {
        FlowRow(
            quiet.clip(RoundedCornerShape(12.dp)).pressable(enabled = phase == Phase.Typing && !sending, onClick = onOther).padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (other.email) Lucide.Mail else Lucide.MessageCircle, null, tint = c.primary, modifier = Modifier.size(16.dp))
            Text(text.sendTo, style = Theme.t.label, color = c.primary)
            Text(Fmt.ltr(other.to), style = Theme.t.label, color = c.primary, maxLines = 1)
        }
    }
}

/** ما أُرسل إليه الرمز: كبسولة صغيرة وسط الجملة */
@Composable
private fun Masked(to: String) {
    val c = Theme.c
    val shape = RoundedCornerShape(10.dp)
    Text(
        Fmt.ltr(to), style = Theme.t.bodyStrong.copy(textDirection = TextDirection.Ltr), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clip(shape).background(c.text.copy(alpha = 0.075f)).padding(horizontal = 9.dp, vertical = 1.dp),
    )
}

/** أيقونة على زجاج دائري حوله حلقة رفيعة، يدور فيها قوس أثناء التحقق ([spinning]). و[fresh] نقطة رسالة وصلت */
@Composable
fun MessageOrb(icon: ImageVector, spinning: Boolean = false, fresh: Boolean = false) {
    val c = Theme.c
    Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(1.dp)) { drawCircle(c.primary.copy(alpha = 0.16f), style = Stroke(1.5.dp.toPx())) }
        if (spinning) {
            val turn by rememberInfiniteTransition(label = "orbit").animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "turn")
            Canvas(Modifier.fillMaxSize().padding(1.dp).graphicsLayer { rotationZ = turn }) {
                drawArc(c.primary, -90f, 105f, useCenter = false, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Box(Modifier.size(58.dp).glass(CircleShape, Pane.Lit), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(26.dp))
            if (fresh) Box(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 13.dp).size(9.dp).clip(CircleShape).background(c.mark(c.danger)))
        }
    }
}

// ---------------------------------------------------------------------
// المربعات وحركتها
// ---------------------------------------------------------------------

/** ما يتحرك في البطاقة: من صف إلى حلقة، ثم الخطوط، ثم الاجتماع، ثم علامة الصح، والهزّة */
private class CodeMotion {
    val ring = Animatable(0f)
    val beam = Animatable(0f)
    val merge = Animatable(0f)
    val seal = Animatable(0f)
    val shake = Animatable(0f)

    suspend fun gather(moving: Boolean) {
        if (!moving) return
        ring.animateTo(1f, tween(880, easing = LinearEasing))
        delay(140)
    }

    suspend fun scatter(moving: Boolean) = ring.go(moving, 0f, tween(440, easing = LinearEasing))

    suspend fun shake(moving: Boolean) {
        if (!moving) return delay(500)
        shake.animateTo(0f, keyframes {
            durationMillis = 460
            listOf(-1f, 1f, -0.9f, 0.9f, -0.5f, 0.4f).forEachIndexed { i, x -> x at 46 + i * 60 }
        })
        delay(160)
    }

    suspend fun celebrate(moving: Boolean) {
        if (!moving) {
            merge.snapTo(1f)
            seal.snapTo(1f)
            return
        }
        beam.animateTo(1f, tween(820, easing = LinearEasing))
        delay(180)
        merge.animateTo(1f, tween(430, easing = LinearEasing))
        seal.animateTo(1f, tween(1_050, easing = LinearEasing))
        delay(120)
    }

    private suspend fun Animatable<Float, AnimationVector1D>.go(moving: Boolean, to: Float, spec: AnimationSpec<Float>) {
        if (moving) animateTo(to, spec) else snapTo(to)
    }
}

/** مواضع المربعات: صف في وسط المكان، أو حلقة تبدأ من أعلى اليسار مع عقارب الساعة */
private class Spots(val w: Float, val h: Float, density: Density) {
    private val gap = with(density) { 8.dp.toPx() }
    val tw = min(with(density) { 50.dp.toPx() }, (w - gap * (Digits - 1)) / Digits)
    val th = tw * 1.16f
    private val radius = (h - th) / 2 / sin(PI.toFloat() / 3) * 0.98f

    fun row(i: Int) = Offset((w - tw * Digits - gap * (Digits - 1)) / 2 + i * (tw + gap), (h - th) / 2)

    fun ring(i: Int, turn: Float = 0f): Offset {
        val a = (-120f + i * 60f + turn) * PI.toFloat() / 180f
        return Offset(w / 2 + radius * cos(a) - tw / 2, h / 2 + radius * sin(a) - th / 2)
    }

    /** موضع المربع مع حركته كلها: كل واحد يلحق بالذي قبله بفارق قصير، ويصل وهو يدور */
    fun at(i: Int, ring: Float, merge: Float): Offset {
        if (merge > 0f) {
            val e = merge.pow(2.1f)
            val from = ring(i, e * 130f)
            return Offset(from.x + (w / 2 - tw / 2 - from.x) * e, from.y + (h / 2 - th / 2 - from.y) * e)
        }
        val e = step(i, ring)
        if (e <= 0f) return row(i)
        val from = row(i)
        val to = ring(i, (1f - e) * -105f)
        return Offset(from.x + (to.x - from.x) * e, from.y + (to.y - from.y) * e)
    }

    fun step(i: Int, ring: Float) = EaseInOutCubic.transform(((ring * 1.17f) - i * 0.034f).coerceIn(0f, 1f))
}

@Composable
private fun Stage(value: String, phase: Phase, m: CodeMotion) {
    val c = Theme.c
    val halo = if (phase == Phase.Passed) c.success else c.primary
    Layout(
        content = {
            Canvas(Modifier) {
                // هالة خفيفة وراء المربعات، ثم خطوط النجاح من كل مربع إلى الوسط
                scale(1.6f, 1f) { drawCircle(Brush.radialGradient(0f to halo.copy(alpha = 0.17f), 0.5f to halo.copy(alpha = 0.07f), 1f to halo.copy(alpha = 0f)), size.height * 0.5f) }
                beams(m.beam.value, 1f - (m.merge.value * 4f).coerceAtMost(1f), if (c.dark) c.success else PassGlow)
            }
            repeat(Digits) { i -> Tile(value.getOrNull(i)?.toString().orEmpty(), active = phase == Phase.Typing && i == value.length, i, phase, m) }
            Seal(78.dp, RoundedCornerShape(25.dp)) { m.seal.value }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val full = StageHeight.roundToPx()
        val s = Spots(constraints.maxWidth.toFloat(), full.toFloat(), this)
        val height = lerp(s.th + RowRoom.toPx(), full.toFloat(), EaseInOutCubic.transform((m.ring.value * 1.5f).coerceAtMost(1f))).roundToInt()
        // الحلقة حول وسط المكان مهما كان ارتفاعه الآن
        val down = (height - full) / 2
        val back = measurables[0].measure(Constraints.fixed(constraints.maxWidth, full))
        val tiles = measurables.subList(1, 1 + Digits).map { it.measure(Constraints.fixed(s.tw.roundToInt(), s.th.roundToInt())) }
        val seal = measurables.last().measure(Constraints())
        layout(constraints.maxWidth, height) {
            back.place(0, down)
            tiles.forEachIndexed { i, p ->
                p.placeWithLayer(0, down) {
                    val merge = m.merge.value
                    val at = s.at(i, m.ring.value, merge)
                    translationX = at.x + m.shake.value * 8.dp.toPx()
                    translationY = at.y
                    val swell = 1f + 0.07f * sin(PI.toFloat() * s.step(i, m.ring.value)) + 0.09f * hit(m.beam.value, i)
                    (swell * (1f - 0.62f * merge.pow(2.1f))).let { scaleX = it; scaleY = it }
                    alpha = if (merge >= 1f) 0f else 1f
                }
            }
            seal.place((constraints.maxWidth - seal.width) / 2, (height - seal.height) / 2)
        }
    }
}

/** متى يصل الضوء إلى المربع [i] من عمر الخطوط كلها، ونبضته حين يصل */
private fun lit(i: Int) = i * 0.125f
private fun hit(beam: Float, i: Int): Float = ((beam - lit(i)) / 0.3f).let { if (it in 0f..1f) sin(PI.toFloat() * it) else 0f }

private fun DrawScope.beams(progress: Float, strength: Float, color: Color) {
    if (progress <= 0f || strength <= 0f) return
    val s = Spots(size.width, size.height, this)
    repeat(Digits) { i ->
        val t = EaseOutCubic.transform(((progress - lit(i)) / 0.34f).coerceIn(0f, 1f))
        if (t <= 0f) return@repeat
        val tile = s.ring(i).let { Offset(it.x + s.tw / 2, it.y + s.th / 2) }
        val away = tile - center
        val length = hypot(away.x, away.y)
        // يبدأ من حافة المربع لا من تحت رقمه
        val start = center + away * (1f - min(s.tw, s.th) * 0.56f / length)
        val end = start + (center - start) * t
        drawLine(color.copy(alpha = 0.22f * strength), start, end, 9.dp.toPx(), StrokeCap.Round)
        drawLine(color.copy(alpha = strength), start, end, 2.6.dp.toPx(), StrokeCap.Round)
    }
    val core = ((progress - 0.34f) / 0.3f).coerceIn(0f, 1f)
    drawCircle(color.copy(alpha = 0.3f * core * strength), 11.dp.toPx() * core)
    drawCircle(Color.White.copy(alpha = core * strength), 5.dp.toPx() * core)
}

@Composable
private fun Tile(digit: String, active: Boolean, index: Int, phase: Phase, m: CodeMotion) {
    val c = Theme.c
    val passed by remember(index) { derivedStateOf { m.beam.value > lit(index) + 0.04f } }
    val wrong = phase == Phase.Wrong
    val shape = RoundedCornerShape(17.dp)
    val edge by animateColorAsState(
        when {
            passed -> c.success
            wrong -> c.danger
            active -> c.primary
            digit.isNotEmpty() -> c.primary.copy(alpha = 0.5f)
            else -> c.stroke
        },
        tween(200), label = "edge",
    )
    val fill by animateColorAsState((if (passed) c.success else if (wrong) c.danger else Color.Transparent).let { if (it == Color.Transparent) c.success.copy(alpha = 0f) else it.copy(alpha = 0.17f) }, tween(200), label = "fill")
    val ink by animateColorAsState(if (passed) c.success else if (wrong) c.danger else c.text, tween(200), label = "ink")
    Box(
        Modifier.fillMaxSize().well(shape, edge, if (active || passed || wrong) 1.7.dp else 1.1.dp).background(fill, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (active) Caret()
        // الرقم بمقاس مربعه لا بمقاس خط الهاتف
        val size = with(LocalDensity.current) { 25.dp.toSp() }
        AnimatedContent(digit, transitionSpec = { (fadeIn(tween(130)) + slideInVertically(tween(170)) { it / 3 }) togetherWith fadeOut(tween(90)) using SizeTransform(clip = false) }, contentAlignment = Alignment.Center, label = "digit") { d ->
            Text(d, style = Theme.t.title.copy(fontSize = size, lineHeight = size), color = ink, textAlign = TextAlign.Center, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

/** مؤشر الكتابة في المربع الحالي */
@Composable
private fun Caret() {
    val c = Theme.c
    var on by remember { mutableStateOf(true) }
    Every(530) { on = !on }
    Box(Modifier.width(2.dp).height(23.dp).graphicsLayer { alpha = if (on) 1f else 0f }.background(c.primary, CircleShape))
}

/** مربع أو دائرة خضراء تكبر وهي تدور، ثم تُرسم فيها علامة الصح وتخرج منها موجتان */
@Composable
private fun Seal(size: Dp, shape: RoundedCornerShape, progress: () -> Float) {
    Box(Modifier.size(size).graphicsLayer { alpha = if (progress() > 0f) 1f else 0f }, contentAlignment = Alignment.Center) {
        repeat(2) { i ->
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val t = ((progress() - 0.34f - i * 0.16f) / 0.5f).coerceIn(0f, 1f)
                    val s = 1f + 0.75f * EaseOutCubic.transform(t)
                    scaleX = s; scaleY = s
                    alpha = if (t <= 0f || t >= 1f) 0f else 0.55f * (1f - t)
                }.border(1.8.dp, PassGlow, shape),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = EaseOutBack.transform((progress() / 0.52f).coerceIn(0f, 1f))
                    val s = 0.16f + 0.84f * t
                    scaleX = s; scaleY = s
                    rotationZ = -80f * (1f - t)
                }
                .dropShadow(shape) { radius = 26.dp.toPx(); spread = -(8.dp.toPx()); offset = Offset(0f, 13.dp.toPx()); color = PassInk[1]; alpha = 0.7f }
                .background(Brush.linearGradient(PassInk), shape)
                .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.24f), 0.45f to Color.White.copy(alpha = 0f)), shape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(size * 0.46f)) {
                val t = EaseOutCubic.transform(((progress() - 0.34f) / 0.3f).coerceIn(0f, 1f))
                if (t <= 0f) return@Canvas
                val w = this.size.width
                val tick = Path().apply { moveTo(w * 0.1f, w * 0.53f); lineTo(w * 0.38f, w * 0.8f); lineTo(w * 0.92f, w * 0.22f) }
                val measure = PathMeasure().apply { setPath(tick, false) }
                val drawn = Path().also { measure.getSegment(0f, measure.length * t, it, true) }
                drawPath(drawn, Color.White, style = Stroke(w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

// ---------------------------------------------------------------------
// الزر وإعادة الإرسال
// ---------------------------------------------------------------------

/** زر التحقق: بلون التصميم، ثم زجاج ودائرة تدور، ثم أخضر بعلامة صح */
@Composable
private fun VerifyButton(phase: Phase, text: CodeText, ready: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    AnimatedContent(
        when (phase) { Phase.Checking, Phase.Passed -> phase; else -> Phase.Typing },
        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(220)) using SizeTransform(clip = false) }, label = "verify",
    ) { p ->
        if (p == Phase.Typing) {
            Button(text.verify, onClick, Modifier.fillMaxWidth(), enabled = ready)
            return@AnimatedContent
        }
        val done = p == Phase.Passed
        Row(
            Modifier.fillMaxWidth().height(54.dp).then(if (done) Modifier.gleam(ButtonShape, body = Brush.verticalGradient(PassInk)) else Modifier.glass(ButtonShape, Pane.Lit).clip(ButtonShape))
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (done) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
            else CircularProgressIndicator(Modifier.size(18.dp), color = c.primary, trackColor = c.primary.copy(alpha = 0.18f), strokeWidth = 2.2.dp)
            Text(if (done) text.verified else text.checking, style = Theme.t.bodyStrong.copy(fontSize = 15.sp), color = if (done) Color.White else c.text, maxLines = 1)
        }
    }
}

/** إعادة الإرسال: حلقة تمتلئ مع ما بقي من الوقت، ثم زر */
@Composable
private fun Again(text: CodeText, until: Long, sending: Boolean, live: Boolean, modifier: Modifier, onAgain: () -> Unit) {
    val c = Theme.c
    fun left() = ((until - SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0)
    var seconds by remember(until) { mutableLongStateOf(left()) }
    val whole = remember(until) { seconds.coerceAtLeast(1) }
    Every(1_000, until, enabled = seconds > 0) { seconds = left() }
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), itemVerticalAlignment = Alignment.CenterVertically) {
        Text(text.missing, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(horizontal = 4.dp))
        if (seconds > 0) {
            Row(Modifier.heightIn(min = 40.dp).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(15.dp)) {
                    val line = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(c.text.copy(alpha = 0.2f), size.minDimension / 2 - 1.dp.toPx(), style = line)
                    val inset = 1.dp.toPx()
                    drawArc(c.text, -90f, 360f * (1f - seconds.toFloat() / whole), false, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), style = line)
                }
                Text("${text.againIn} ${Fmt.ltr("%d:%02d".format(Locale.US, seconds / 60, seconds % 60))}", style = Theme.t.label, color = c.text, maxLines = 1)
            }
        } else {
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).pressable(enabled = live && !sending, onClick = onAgain).heightIn(min = 40.dp).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                if (sending) CircularProgressIndicator(Modifier.size(14.dp), color = c.primary, strokeWidth = 2.dp) else Icon(Lucide.RotateCcw, null, tint = c.primary, modifier = Modifier.size(15.dp))
                Text(text.again, style = Theme.t.label, color = c.primary, maxLines = 1)
            }
        }
    }
}

// ---------------------------------------------------------------------
// بعد النجاح، والتبديل بين وجوه البطاقة
// ---------------------------------------------------------------------

/** صف في وجه النجاح: ما تأكّد وقيمته */
@Immutable
class PassedRow(val icon: ImageVector, val label: String, val value: String)

/** وجه النجاح: دائرة خضراء بعلامة صح، وما تأكّد، ثم المتابعة */
@Composable
fun ColumnScope.PassedFace(title: String, rows: List<PassedRow>, action: String, onNext: () -> Unit) {
    val c = Theme.c
    val moving = motionAllowed()
    val p = remember { Animatable(if (moving) 0f else 1f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(1_250, easing = LinearEasing)) }
    Box(Modifier.padding(vertical = 16.dp)) { Seal(78.dp, CircleShape) { p.value } }
    Text(title, style = Theme.t.title, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite })
    Spacer(Modifier.height(18.dp))
    rows.forEachIndexed { i, row ->
        val shape = RoundedCornerShape(20.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .arrives({ p.value }, 0.18f + i * 0.09f)
                .glass(shape, Pane.Lit, shade = false)
                .heightIn(min = 64.dp)
                .padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconOrb(row.icon, c.primary, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(row.label, style = Theme.t.bodyStrong, color = c.text)
                Text(Fmt.prose(Fmt.ltr(row.value)), style = Theme.t.label, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(25.dp)
                    .graphicsLayer {
                        val t = EaseOutBack.transform(((p.value - 0.46f - i * 0.1f) / 0.3f).coerceIn(0f, 1f))
                        scaleX = t; scaleY = t
                    }
                    .background(Brush.linearGradient(PassInk), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(15.dp)) }
        }
    }
    Spacer(Modifier.height(8.dp))
    Button(action, onNext, Modifier.fillMaxWidth().arrives({ p.value }, 0.42f))
}

/** يصعد قليلاً ويظهر؛ [after] متى يبدأ من عمر الحركة كلها */
private fun Modifier.arrives(progress: () -> Float, after: Float): Modifier = graphicsLayer {
    val t = EaseOutCubic.transform(((progress() - after) / 0.36f).coerceIn(0f, 1f))
    alpha = t
    translationY = (1f - t) * 14.dp.toPx()
}

private val Calm = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/** وجوه البطاقة يذوب الواحد منها في الآخر: يتموّه ويخفت، ويصفو الذي بعده، والبطاقة تأخذ طوله */
@Composable
fun <T> Faces(face: T, modifier: Modifier = Modifier, content: @Composable ColumnScope.(T) -> Unit) {
    AnimatedContent(
        face, modifier.fillMaxWidth(),
        transitionSpec = { fadeIn(tween(420, 90, Calm)) togetherWith fadeOut(tween(260)) using SizeTransform(clip = false) { _, _ -> tween(460, easing = Calm) } },
        contentAlignment = Alignment.TopCenter, label = "face",
    ) { f ->
        val haze by transition.animateFloat({ tween(if (targetState == EnterExitState.Visible) 460 else 260, if (targetState == EnterExitState.Visible) 80 else 0) }, label = "haze") { if (it == EnterExitState.Visible) 0f else 1f }
        Column(
            Modifier.fillMaxWidth().graphicsLayer {
                val r = 12.dp.toPx() * haze
                renderEffect = if (LiveBlur && r > 0.5f) BlurEffect(r, r, TileMode.Decal) else null
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { content(f) }
    }
}
