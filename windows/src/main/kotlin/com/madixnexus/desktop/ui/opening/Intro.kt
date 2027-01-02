package com.madixnexus.desktop.ui.opening

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.compat.BackHandler
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.ui.brand.brandMark
import com.madixnexus.desktop.ui.components.AppIcon
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.BarChart
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.CardShape
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.HeroShape
import com.madixnexus.desktop.ui.components.LocalOnGlass
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.PulseChart
import com.madixnexus.desktop.ui.components.RichCard
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.frost
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.sinks
import com.madixnexus.desktop.ui.components.tap
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.IceCards
import com.madixnexus.desktop.ui.theme.IceNightCards
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.absoluteValue

private class Topic(val title: String, val line: String)

private val Topics = listOf(
    Topic("شبكتك كلها أمامك", "المتصلون والسرعة وحالة أجهزة MikroTik لحظة بلحظة"),
    Topic("الكروت والمشتركون", "توليد وبيع وتجديد في ثوانٍ"),
    Topic("تنبيهات وتقارير", "الانقطاعات والمبيعات والفواتير أولاً بأول"),
)

/** مقاس المشهد كما رُسم؛ ويكبر ويصغر كله حسب ما يبقى له من الشاشة */
private val SceneWidth = 364.dp
private val SceneHeight = 486.dp

/** حركة صفحة: بُعدها عن وسط الشاشة وقت السحب، وساعة دخول قطعها من لحظة وصولها بالثواني */
@Stable
private class Pace(private val pager: PagerState, private val page: Int, private val way: Float) {
    private val clock = Animatable(0f)

    fun away() = (pager.currentPage - page) + pager.currentPageOffsetFraction

    suspend fun enter() {
        snapshotFlow { away().absoluteValue < 0.7f }.first { it }
        clock.animateTo(2f, tween(2000, easing = LinearEasing))
    }

    /** قطعة أقرب من الصفحة بقدر [depth]: تسبقها وقت السحب، وتدخل بترتيبها [order] صاعدة [from] */
    fun Modifier.piece(order: Int, depth: Dp = 0.dp, from: Dp = 44.dp) = graphicsLayer {
        val at = 0.08f + order * 0.09f
        val k = part(clock.value, at, 0.85f)
        alpha = part(clock.value, at, 0.36f, LinearEasing)
        translationX = way * away() * depth.toPx()
        translationY = (1 - k) * from.toPx()
        scaleX = mix(0.95f, 1f, k)
        scaleY = scaleX
    }

    /** ما يبقى ظاهراً وهو يُسحب، ويبهت كلما ابتعد */
    fun Modifier.drift(depth: Dp, fade: Float) = graphicsLayer {
        val far = away()
        alpha = (1 - far.absoluteValue * fade).coerceIn(0f, 1f)
        translationX = way * far * depth.toPx()
    }
}

@Composable
private fun rememberPace(pager: PagerState, page: Int, shown: Boolean): Pace {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pace = remember(pager, page, rtl) { Pace(pager, page, if (rtl) 1f else -1f) }
    LaunchedEffect(pace, shown) { if (shown) pace.enter() }
    return pace
}

/**
 * الصفحات التعريفية: تظهر مرة واحدة، أول فتح بعد التثبيت وقبل تسجيل الدخول.
 * [shown] انفتحت عدسة الإقلاع عليها، و[onDone] تخطٍّ أو انتهاء.
 */
@Composable
fun IntroScreen(shown: Boolean = true, onDone: () -> Unit) {
    val pager = rememberPagerState { Topics.size }
    val scope = rememberCoroutineScope()
    val last by remember { derivedStateOf { pager.targetPage == Topics.lastIndex } }
    fun go(page: Int) {
        scope.launch { pager.animateScrollToPage(page, animationSpec = tween(640, easing = Glide)) }
    }
    val next = { if (pager.targetPage < Topics.lastIndex) go(pager.targetPage + 1) else onDone() }
    BackHandler(pager.targetPage > 0) { go(pager.targetPage - 1) }

    Backdrop {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
            val low = maxHeight < 700.dp
            val big = maxWidth >= 1000.dp && !low
            // النافذة العريضة: المشهد ثم الكلام وأزراره بجانبه، متوسطة مهما كبرت الشاشة، وفوقهما الشعار والتخطي
            if (maxWidth >= 600.dp && maxWidth > maxHeight) Column(
                Modifier.align(Alignment.Center).widthIn(max = 1240.dp).heightIn(max = 900.dp).fillMaxSize().padding(horizontal = 40.dp).padding(top = if (low) 18.dp else 28.dp, bottom = if (low) 14.dp else 28.dp),
            ) {
                Head(!last, onDone)
                Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    HorizontalPager(pager, Modifier.weight(0.5f).fillMaxHeight()) { page ->
                        Scene(page, rememberPace(pager, page, shown), shown, Modifier.fillMaxSize().padding(vertical = 14.dp))
                    }
                    Spacer(Modifier.width(if (big) 48.dp else 28.dp))
                    Column(Modifier.weight(0.5f)) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Topics.indices.forEach { page ->
                                val near by remember { derivedStateOf { ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue < 0.5f } }
                                if (near) Caption(page, rememberPace(pager, page, false), low, TextAlign.Start, Modifier.fillMaxWidth(), big)
                            }
                        }
                        Spacer(Modifier.height(if (big) 26.dp else 18.dp))
                        Dots(pager)
                        Spacer(Modifier.height(if (big) 34.dp else 22.dp))
                        Button(if (last) "ابدأ الآن" else "التالي", next, Modifier.width(240.dp))
                    }
                }
            } else Column(Modifier.fillMaxSize().padding(top = if (low) 6.dp else 12.dp, bottom = if (low) 14.dp else 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Head(!last, onDone, Modifier.padding(horizontal = 20.dp))
                HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
                    val pace = rememberPace(pager, page, shown)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Scene(page, pace, shown, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = if (low) 10.dp else 6.dp))
                        Caption(page, pace, low, TextAlign.Center, Modifier.padding(horizontal = 24.dp).widthIn(max = 560.dp).fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(if (low) 14.dp else 22.dp))
                Dots(pager)
                Spacer(Modifier.height(if (low) 14.dp else 22.dp))
                Button(if (last) "ابدأ الآن" else "التالي", next, Modifier.padding(horizontal = 24.dp).widthIn(max = 460.dp).fillMaxWidth(), height = if (low) 54.dp else 58.dp)
            }
        }
    }
}

@Composable
private fun Head(skip: Boolean, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val c = Theme.c
    Row(modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(brandMark(), null, Modifier.size(34.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            buildAnnotatedString {
                append("Madix ")
                withStyle(SpanStyle(color = c.primary)) { append("Nexus") }
            },
            // اسم لاتيني بجانب الشعار: محاذاته إليه لا إلى زر التخطي
            style = Theme.t.title.copy(fontSize = 20.sp, textDirection = TextDirection.Ltr, textAlign = TextAlign.Right), color = c.text, maxLines = 1, modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(skip, enter = fadeIn(tween(220)), exit = fadeOut(tween(180)), label = "skip") {
            val press = remember { MutableInteractionSource() }
            Box(
                Modifier.sinks(press).height(40.dp).glass(ChipShape, Pane.Round).clip(ChipShape).tap(press, onClick = onSkip).padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) { Text("تخطي", style = Theme.t.label, color = c.text) }
        }
    }
}

@Composable
private fun Dots(pager: PagerState) {
    val c = Theme.c
    Row(
        Modifier.semantics { contentDescription = "الصفحة ${pager.targetPage + 1} من ${Topics.size}" },
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Topics.indices.forEach {
            val on = it == pager.targetPage
            val width by animateDpAsState(if (on) 26.dp else 8.dp, tween(320, easing = Settle), label = "dot")
            Box(Modifier.size(width, 8.dp).background(if (on) c.primary else c.primary.copy(alpha = 0.24f), CircleShape))
        }
    }
}

/** عنوان الصفحة وسطرها. ما احتاج سطرين في صفحة يأخذهما في كلها، فلا يقفز العنوان بينها */
@Composable
private fun Caption(page: Int, pace: Pace, low: Boolean, align: TextAlign, modifier: Modifier, big: Boolean = false) {
    val c = Theme.c
    val title = Theme.t.display.copy(fontSize = if (big) 46.sp else if (low) 28.sp else 34.sp, lineHeight = if (big) 66.sp else if (low) 42.sp else 50.sp, textAlign = align)
    val line = Theme.t.body.copy(fontSize = if (big) 19.sp else if (low) 15.sp else 16.sp, lineHeight = if (big) 32.sp else if (low) 24.sp else 26.sp, textAlign = align)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val room = Constraints(maxWidth = constraints.maxWidth)
        val titles = remember(room, title) { Topics.maxOf { measurer.measure(it.title, title, constraints = room).lineCount } }
        val lines = remember(room, line) { Topics.maxOf { measurer.measure(it.line, line, constraints = room).lineCount } }
        Column(Modifier.fillMaxWidth().then(with(pace) { Modifier.drift(54.dp, 1.7f) })) {
            Text(Topics[page].title, style = title, color = c.text, minLines = titles, modifier = Modifier.fillMaxWidth().semantics { heading() })
            Spacer(Modifier.height(if (low) 2.dp else 4.dp))
            Text(Topics[page].line, style = line, color = c.textDim, minLines = lines, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** مشهد من النظام نفسه بأرقام توضيحية: صورة تُسحب مع الصفحة ولا يُلمس ما فيها */
@Composable
private fun Scene(page: Int, pace: Pace, shown: Boolean, modifier: Modifier) {
    BoxWithConstraints(modifier.clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        val fit = minOf(maxWidth / SceneWidth, maxHeight / SceneHeight, 1.3f).coerceAtLeast(0.1f)
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density * fit, 1f)) {
            Box(Modifier.size(SceneWidth, SceneHeight)) {
                when (page) {
                    0 -> NetworkScene(pace, shown)
                    1 -> CardsScene(pace)
                    else -> AlertsScene(pace)
                }
            }
        }
        Box(Modifier.matchParentSize().pointerInput(Unit) { })
    }
}

@Composable
private fun Floating(modifier: Modifier, shape: Shape = CardShape, content: @Composable () -> Unit) {
    Box(modifier.glass(shape, Pane.Lit).frost(shape).clip(shape)) { CompositionLocalProvider(LocalOnGlass provides true) { content() } }
}

@Composable
private fun Entry(icon: ImageVector, tint: Color, title: String, note: String, trail: @Composable () -> Unit) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIcon(icon, tint, 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Theme.t.bodyStrong.copy(fontSize = 15.sp), color = c.text, maxLines = 1)
            Text(note, style = Theme.t.caption.copy(fontSize = 12.5.sp), color = c.textDim, maxLines = 1)
        }
        trail()
    }
}

private val Day = listOf(214, 190, 162, 131, 108, 96, 92, 104, 139, 188, 236, 271, 298, 312, 305, 318, 334, 352, 361, 378, 396, 415, 421, 408).map { it.toDouble() }
private val Hours = List(24) { "%02d:00".format(Locale.ENGLISH, (it + 22) % 24) }

@Composable
private fun BoxScope.NetworkScene(pace: Pace, shown: Boolean) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), shape = HeroShape, padding = PaddingValues(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("المتصلون الآن", style = Theme.t.body.copy(fontSize = 15.sp), color = c.textDim)
            Spacer(Modifier.width(8.dp))
            StatusDot(c.success)
        }
        Text("408", style = Theme.t.hero.copy(fontSize = 76.sp, lineHeight = 84.sp), color = c.text)
        Spacer(Modifier.height(8.dp))
        // الخط يُرسم حين تظهر الصفحة، لا خلف شاشة الإقلاع
        PulseChart(Day, Hours, Modifier.fillMaxWidth(), 214.dp, key = shown) { it.toInt().toString() }
        Spacer(Modifier.height(38.dp))
    }
    Floating(Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = 34.dp).then(with(pace) { Modifier.piece(1, 26.dp) }), RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Text("السرعة", style = Theme.t.caption, color = c.textDim)
            Row(verticalAlignment = Alignment.Bottom) {
                Text("429", style = Theme.t.number, color = c.text)
                Spacer(Modifier.width(5.dp))
                Text(Fmt.unitName("Mbps"), style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
    Floating(Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp).fillMaxWidth().then(with(pace) { Modifier.piece(3, 40.dp) })) {
        Entry(Lucide.Router, c.success, "برج الشمال", "يعمل منذ 12 يوماً") {
            Column(horizontalAlignment = Alignment.End) {
                Text("105", style = Theme.t.number.copy(fontSize = 23.sp), color = c.text)
                Text("متصل", style = Theme.t.caption, color = c.textDim)
            }
        }
    }
}

private class Pack(val name: String, val price: String)

/** من الأمام إلى الخلف */
private val Packs = listOf(Pack("شهر", "50"), Pack("أسبوع", "15"), Pack("يوم كامل", "3"))

@Composable
private fun BoxScope.CardsScene(pace: Pace) {
    val dark = Theme.c.dark
    val rich = Theme.design.board?.cards(dark) ?: if (dark) IceNightCards else IceCards
    Packs.indices.reversed().forEach { i ->
        val front = i == 0
        // الخلفيتان تخرجان من خلف الأمامية إلى مكانيهما
        val place = with(pace) { if (front) Modifier.drift(0.dp, 0f) else Modifier.piece(i, (-10 * i).dp, from = (62 * i).dp) }
        RichCard(
            rich[i],
            Modifier.align(Alignment.TopCenter).padding(horizontal = (i * 17).dp).offset(y = ((2 - i) * 62).dp).fillMaxWidth().height(if (front) 316.dp else 206.dp).then(place),
            corner = 30.dp, padding = PaddingValues(horizontal = 22.dp, vertical = 13.dp),
        ) {
            val p = Theme.c
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(Packs[i].name, style = Theme.t.title.copy(fontSize = if (front) 27.sp else 21.sp, lineHeight = 38.sp), color = p.text, modifier = Modifier.weight(1f))
                Text(Packs[i].price, style = Theme.t.number.copy(fontSize = if (front) 28.sp else 22.sp), color = p.text)
                Spacer(Modifier.width(5.dp))
                Text("₪", style = Theme.t.label.copy(fontSize = 15.sp), color = p.textDim)
            }
            if (front) {
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text("120", style = Theme.t.hero.copy(fontSize = 72.sp, lineHeight = 78.sp), color = p.text)
                        Text("كرتاً متاحاً", style = Theme.t.body, color = p.textDim)
                    }
                    Image(brandMark(), null, Modifier.size(46.dp).padding(bottom = 4.dp))
                }
                Spacer(Modifier.height(58.dp))
            }
        }
    }
    val c = Theme.c
    Floating(Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp).fillMaxWidth().then(with(pace) { Modifier.piece(3, 40.dp) })) {
        Entry(Lucide.UserCheck, c.primary, "تجديد اشتراك", "منزلي 20 ميجا · 30 يوماً") { Tag("مدفوع", c.success) }
    }
}

private class Event(val icon: ImageVector, val tint: Color, val title: String, val note: String, val time: String)

@Composable
private fun AlertsScene(pace: Pace) {
    val c = Theme.c
    Column(Modifier.fillMaxWidth().padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        listOf(
            Event(Lucide.WifiOff, c.danger, "انقطع برج الجنوب", "كان عليه 45 متصلاً", "الآن"),
            Event(Lucide.Wifi, c.success, "عاد برج الشمال", "بعد انقطاع 4 دقائق", "منذ 9 د"),
            Event(Lucide.CalendarClock, c.warning, "فاتورة تستحق غداً", "اشتراك الخط الرئيسي", "منذ ساعة"),
        ).forEachIndexed { i, e ->
            Glass(Modifier.fillMaxWidth().then(with(pace) { Modifier.piece(i, (34 - i * 10).dp, from = (-26).dp) }), shape = RoundedCornerShape(25.dp), padding = PaddingValues(0.dp), tint = c.wash(e.tint)) {
                Entry(e.icon, e.tint, e.title, e.note) { Text(e.time, style = Theme.t.caption, color = c.textDim) }
            }
        }
        Glass(Modifier.fillMaxWidth(), shape = CardShape, padding = PaddingValues(horizontal = 20.dp, vertical = 15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("مبيعات الأسبوع", style = Theme.t.body.copy(fontSize = 15.sp), color = c.textDim, modifier = Modifier.weight(1f))
                Text("2,140", style = Theme.t.number, color = c.text)
                Spacer(Modifier.width(5.dp))
                Text("₪", style = Theme.t.label.copy(fontSize = 15.sp), color = c.textDim)
            }
            Spacer(Modifier.height(6.dp))
            BarChart(listOf(210.0, 260.0, 235.0, 310.0, 345.0, 370.0, 410.0), listOf("سبت", "أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة"), Modifier.fillMaxWidth(), height = 166.dp)
        }
    }
}
