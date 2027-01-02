package com.madixnexus.desktop.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.core.store.SessionStore
import com.madixnexus.desktop.core.store.ThemeMode
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.hypot
import kotlin.math.max

// ---------------------------------------------------------------------
// اختيار التصميم: لكل وضع تصميمه، وتجربة قبل الاعتماد، وانتقال من تصميم إلى آخر
// ---------------------------------------------------------------------

/** تصميم الوضع الفاتح: ما اختاره المستخدم، وإلا ما اختاره المسؤول */
val Session.dayDesign: Design get() = Designs.of(design.ifEmpty { designHouse })

/** تصميم الوضع الداكن: تصميم الفاتح نفسه ما لم يُختر له غيره */
val Session.nightDesign: Design get() = Designs.of(designNight ?: design.ifEmpty { designHouse })

/** التصميم الافتراضي من لوحة المسؤول، أو null لخادم لا يحدده */
val Session.houseDesign: Design? get() = designHouse.takeIf { it.isNotEmpty() }?.let(Designs::of)

/** اختار المستخدم بنفسه، فلا يتبع التصميم الافتراضي */
val Session.ownDesign: Boolean get() = design.isNotEmpty() || designNight != null

/** تصاميم لم يفتحها المستخدم في المكتبة بعد */
fun Session.newDesigns(): Set<String> =
    Designs.all.drop(1).map { it.key }.filterTo(mutableSetOf()) { it !in designSeen && it != dayDesign.key && it != nightDesign.key }

/** تصميم يُعرض على التطبيق كله قبل اعتماده. لا يُحفظ: ينتهي بإغلاق التطبيق */
@Immutable
class Trial(val design: Design, val dark: Boolean)

/** ما يُعرض به التطبيق الآن فوق ما حُفظ في [session] */
@Stable
class Looks(private val session: SessionStore) {
    var trial by mutableStateOf<Trial?>(null)
        private set

    /** الصفحات الظاهرة ذات الرأس الملوّن: اثنتان معاً وقت الانتقال من واحدة إلى الأخرى */
    private var heads by mutableIntStateOf(0)

    /** أعلى الصفحة الظاهرة رأس ملوّن غامق: ساعة الهاتف وأيقوناته فوقه بيضاء ولو في الوضع الفاتح */
    val deepTop get() = heads > 0

    fun head(shown: Boolean) {
        heads += if (shown) 1 else -1
    }

    internal class Change(val from: Offset?, val apply: suspend () -> Unit)

    internal val changes = Channel<Change>(Channel.UNLIMITED)

    /** النافذة ظاهرة: لتبديل الشكل ما يُرى من انتقاله */
    internal var staged = false

    /** ينفّذه [LookStage]: الشكل الجديد ينفتح من [from] (بإحداثيات الشاشة)، ودونه من وسطها */
    private fun change(from: Offset?, apply: suspend () -> Unit) {
        changes.trySend(Change(from, apply))
    }

    fun start(design: Design, dark: Boolean, from: Offset? = null) = change(from) { trial = Trial(design, dark) }

    fun stop(from: Offset? = null) = change(from) { trial = null }

    /** تبديل الوضع بالانتقال نفسه؛ ووقت التجربة يتبعه التصميم المجرَّب. [dark] ما سيُعرض به */
    fun mode(mode: ThemeMode, dark: Boolean, from: Offset? = null) = change(from) {
        session.setTheme(mode)
        trial = trial?.let { Trial(it.design, dark) }
    }

    /**
     * اعتماد [design] للوضعين أو لأحدهما. [mode] الوضع الذي عُرض به التصميم إن اختلف عن الحالي: يُعتمد ما رآه المستخدم.
     * يعيد ما يُرجع كل شيء كما كان.
     */
    fun adopt(design: Design, day: Boolean = true, night: Boolean = true, mode: ThemeMode? = null, from: Offset? = null): () -> Unit {
        val old = session.current
        change(from) {
            // من اختار للداكن وحده يبقى فاتحه على الافتراضي
            session.setDesigns(if (day) design.key else old.design, if (night) design.key else old.nightDesign.key)
            if (mode != null) session.setTheme(mode)
            trial = null
        }
        return {
            change(null) {
                session.setDesigns(old.design, old.designNight)
                session.setTheme(old.theme)
            }
        }
    }

    /** العودة إلى التصميم الافتراضي واتباعه كلما غيّره المسؤول. يعيد ما يُرجع الاختيار السابق */
    fun follow(from: Offset? = null): () -> Unit {
        val old = session.current
        change(from) {
            session.setDesigns("", null)
            trial = null
        }
        return { change(null) { session.setDesigns(old.design, old.designNight) } }
    }

    /** التصميم الافتراضي كما وصل من الخادم: يتبدل به الشكل لمن يتبعه، ولا يتغير شيء لمن اختار بنفسه */
    suspend fun house(key: String) {
        val now = session.current
        if (key == now.designHouse) return
        val next = now.copy(designHouse = key)
        val seen = staged && trial == null && (next.dayDesign != now.dayDesign || next.nightDesign != now.nightDesign)
        if (seen) change(null) { session.setDesignHouse(key) } else session.setDesignHouse(key)
    }
}

/** الوضع المعروض وقت التجربة: فاتح أو داكن كما اختير لها، والأسود يبقى أسود */
fun Session.shownMode(trial: Trial?): ThemeMode = if (trial == null) theme else modeFor(trial.dark)

/** الوضع الذي يُعتمد مع تصميم عُرض [dark]؛ والتلقائي يبقى تلقائياً، ولا شيء إن كان هو الحالي */
fun Session.modeWith(dark: Boolean, darkNow: Boolean): ThemeMode? = modeFor(dark).takeIf { theme != ThemeMode.System && dark != darkNow }

/** داكن المستخدم: الأسود إن كان آخر ما اختاره */
fun Session.modeFor(dark: Boolean): ThemeMode = if (!dark) ThemeMode.Light else if (theme == ThemeMode.Black || black) ThemeMode.Black else ThemeMode.Dark

/** ثيم التطبيق كما اختاره المستخدم أو كما يجرّبه الآن، والانتقال بينهما */
@Composable
fun Looked(session: Session, looks: Looks, content: @Composable () -> Unit) {
    val trial = looks.trial
    LookStage(looks) {
        MadixTheme(session.shownMode(trial), session.network, trial?.design ?: session.dayDesign, trial?.design ?: session.nightDesign, content)
    }
}

private const val RevealMs = 680

private val Open = CubicBezierEasing(0.45f, 0f, 0.15f, 1f)

/** صورة الشاشة قبل التغيير، تنفتح فيها دائرة من [from] على الشكل الجديد تحتها */
private class Cover(val shot: ImageBitmap, val from: Offset) {
    val open = Animatable(0f)
}

@Composable
private fun LookStage(looks: Looks, content: @Composable () -> Unit) {
    val layer = rememberGraphicsLayer()
    var cover by remember { mutableStateOf<Cover?>(null) }
    DisposableEffect(looks) {
        looks.staged = true
        onDispose { looks.staged = false }
    }
    LaunchedEffect(looks, layer) {
        for (change in looks.changes) {
            val shot = shoot(layer)
            if (shot == null) {
                withContext(NonCancellable) { change.apply() }
                continue
            }
            val next = Cover(shot, change.from ?: Offset(shot.width / 2f, shot.height / 2f))
            cover = next
            // الصورة تُرسم فوق الصفحة أولاً، ثم تُرسم الصفحة تحتها بشكلها الجديد، ثم تنفتح
            repeat(2) { withFrameNanos { } }
            try {
                withContext(NonCancellable) { change.apply() }
                repeat(3) { withFrameNanos { } }
                next.open.animateTo(1f, tween(RevealMs, easing = Open))
            } finally {
                cover = null
            }
        }
    }
    // المحتوى يُسجَّل في طبقته مع كل رسم، فتُؤخذ صورته منها بدقته الكاملة حين يتبدل الشكل
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            },
        ) { content() }
        cover?.let { Reveal(it) }
    }
}

@Composable
private fun Reveal(cover: Cover) {
    val hole = remember(cover) { Path() }
    Canvas(Modifier.fillMaxSize()) {
        val at = cover.from
        val reach = hypot(max(at.x, size.width - at.x), max(at.y, size.height - at.y))
        hole.rewind()
        hole.addOval(Rect(at, reach * cover.open.value))
        clipPath(hole, ClipOp.Difference) { drawImage(cover.shot) }
    }
}

/** النافذة كما هي الآن؛ لا شيء إن تعذّر تصويرها، فيتبدل الشكل بلا انتقال */
private suspend fun shoot(layer: GraphicsLayer): ImageBitmap? = try {
    if (layer.size.width <= 0 || layer.size.height <= 0) null else layer.toImageBitmap()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}
