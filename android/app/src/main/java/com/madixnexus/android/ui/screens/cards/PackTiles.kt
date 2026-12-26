package com.madixnexus.android.ui.screens.cards

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.madixnexus.android.R
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.CardCounts
import com.madixnexus.android.data.Category
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.PageSide
import com.madixnexus.android.ui.components.RichCard
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.edgeToEdge
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Pile
import com.madixnexus.android.ui.theme.Rich
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

private val TileHeight = 140.dp
private val Corner = 28.dp

/** ما يظهر من الباقات قبل «كل الباقات» */
private const val Shown = 4

/** الباقات بطاقات ملوّنة من الأغلى إلى الأرخص بترتيب [pile]؛ والضغط على واحدة يعرض كروتها وحدها */
@Composable
internal fun PackTiles(all: List<Category>, tones: List<Rich>, pile: Pile, selected: Long?, currency: String, counts: CardCounts? = null, onPick: (Long?) -> Unit) {
    val list = remember(all) { all.sortedByDescending { it.price } }
    var open by rememberSaveable { mutableStateOf(false) }
    val shown = if (open || list.indexOfFirst { it.id == selected } >= Shown) list else list.take(Shown)
    Column(Modifier.padding(top = 2.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (pile == Pile.Wallet) PackWallet(shown, tones, selected, currency, onPick)
        else if (pile.turns) PackDeck(list, tones, pile, selected, currency, onPick)
        else if (pile == Pile.First) PackFirst(shown, tones, selected, currency, onPick)
        else if (pile == Pile.Levels) PackLevels(shown, tones, selected, currency, onPick)
        else if (pile == Pile.Bars) PackBars(shown, counts, selected, currency, onPick)
        else if (pile == Pile.Rings) PackRings(shown, list.sumOf { it.available }, selected, currency, onPick)
        else if (pile == Pile.Strips) shown.forEachIndexed { i, p -> PackStrip(p, tones[i % tones.size], p.id == selected, currency) { onPick(if (p.id == selected) null else p.id) } }
        else shown.withIndex().chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (i, p) ->
                    val on = p.id == selected
                    PackTile(p, tones[i % tones.size], on, currency, Modifier.weight(1f)) { onPick(if (on) null else p.id) }
                }
                if (pair.size == 1 && shown.size > 1) Spacer(Modifier.weight(1f))
            }
        }
        if (shown.size < list.size && !pile.turns) Button("كل الباقات (${Fmt.int(list.size)})", { open = true }, Modifier.fillMaxWidth(), icon = Lucide.ChevronDown, tone = Tone.Neutral, height = 46.dp)
    }
}

@Composable
private fun PackTile(p: Category, tone: Rich, on: Boolean, currency: String, modifier: Modifier, onClick: () -> Unit) {
    val ring = Theme.c.primaryDeep
    RichCard(
        tone, if (on) modifier.border(2.5.dp, ring, RoundedCornerShape(Corner + 4.dp)).padding(4.dp) else modifier,
        onClick = onClick, corner = Corner, padding = PaddingValues(start = 17.dp, end = 17.dp, top = 13.dp, bottom = 12.dp),
    ) {
        val c = Theme.c
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                p.name, style = Theme.t.title.copy(fontSize = 25.sp, lineHeight = 36.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = 25.sp), modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(Fmt.amount(p.price), style = Theme.t.title, color = c.text, maxLines = 1, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(4.dp))
            Text(currency, style = Theme.t.body.copy(fontWeight = FontWeight.SemiBold), color = c.textDim, maxLines = 1, modifier = Modifier.alignByBaseline())
        }
        Spacer(Modifier.heightIn(min = TileHeight - 36.dp - 50.dp - 25.dp - (if (on) 8.dp else 0.dp)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f)) {
                FitText(Fmt.int(p.available), Theme.t.hero.copy(fontSize = 40.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold), c.text, Modifier.weight(1f, fill = false).alignByBaseline())
                Spacer(Modifier.width(8.dp))
                Text(available(p.available), style = Theme.t.body, color = c.textDim, maxLines = 1, modifier = Modifier.alignByBaseline())
            }
            if (on) Chosen(tone)
        }
    }
}

private val StripTall = 84.dp

/** باقة بعرض الصفحة: اسمها وعدد كروتها، وسعرها في الطرف */
@Composable
private fun PackStrip(p: Category, tone: Rich, on: Boolean, currency: String, onClick: () -> Unit) {
    RichCard(tone, Modifier.fillMaxWidth(), onClick = onClick, corner = Corner, padding = PaddingValues(horizontal = 21.dp, vertical = 11.dp)) {
        val c = Theme.c
        Row(Modifier.heightIn(min = StripTall - 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    p.name, style = Theme.t.title.copy(fontSize = 26.sp, lineHeight = 36.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 26.sp),
                )
                Text("${Fmt.int(p.available)} ${availableCards(p.available)}", style = Theme.t.label, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            if (on) {
                Chosen(tone)
                Spacer(Modifier.width(14.dp))
            }
            Row {
                Text(Fmt.amount(p.price), style = Theme.t.hero.copy(fontSize = 32.sp, lineHeight = 42.sp), color = c.text, maxLines = 1, modifier = Modifier.alignByBaseline())
                Spacer(Modifier.width(6.dp))
                Text(currency, style = Theme.t.title.copy(fontSize = 19.sp), color = c.textDim, maxLines = 1, modifier = Modifier.alignByBaseline())
            }
        }
    }
}

private val CellShape = RoundedCornerShape(22.dp)

/** الباقات حلقات في بطاقة واحدة، أربع في كل صف: عدد كروت الباقة، وحلقتها حصتها من الكروت المتاحة كلها [total] */
@Composable
private fun PackRings(list: List<Category>, total: Int, selected: Long?, currency: String, onPick: (Long?) -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), shape = RoundedCornerShape(Corner + 4.dp), padding = PaddingValues(horizontal = 9.dp, vertical = 10.dp)) {
        val each = Shown.coerceAtMost(list.size)
        list.chunked(each).forEachIndexed { i, row ->
            if (i > 0) Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { p ->
                    val on = p.id == selected
                    Column(
                        Modifier.weight(1f).clip(CellShape).then(if (on) Modifier.background(c.soft(if (c.dark) 0.24f else 0.13f)).border(1.5.dp, c.primary, CellShape) else Modifier)
                            .pressable { onPick(if (on) null else p.id) }.padding(horizontal = 3.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PackRing(p.available, p.available.toFloat() / total.coerceAtLeast(1))
                        Spacer(Modifier.height(9.dp))
                        Text(
                            p.name, style = Theme.t.title.copy(fontSize = 19.sp, lineHeight = 28.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 19.sp),
                        )
                        Text("${Fmt.amount(p.price)} $currency", style = Theme.t.label, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                repeat(each - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private val RingSize = 70.dp

/** حلقة كاملة تبدأ من أعلاها مع عقارب الساعة */
@Composable
private fun PackRing(count: Int, share: Float) {
    val c = Theme.c
    val part by animateFloatAsState(share.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing), label = "share")
    val line = if (c.skin.trace == Color.Unspecified) c.primary else c.skin.trace
    Box(
        Modifier.size(RingSize * LocalDensity.current.fontScale.coerceIn(1f, 1.15f)).clearAndSetSemantics { contentDescription = "${Fmt.int(count)} ${availableCards(count)}" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 7.dp.toPx()
            val at = Offset(w / 2, w / 2)
            val box = Size(size.width - w, size.height - w)
            drawArc(c.track, 0f, 360f, false, at, box, style = Stroke(w))
            if (part > 0f) drawArc(line, -90f, 360f * part, false, at, box, style = Stroke(w, cap = StrokeCap.Round))
        }
        FitText(Fmt.int(count), Theme.t.number.copy(fontSize = 22.sp, lineHeight = 30.sp), c.text, Modifier.padding(horizontal = 11.dp))
    }
}

/** «متاح» كما يتبع عدده */
private fun available(n: Int) = when {
    n == 1 -> "متاح"
    n == 2 -> "متاحان"
    n % 100 in 11..99 -> "متاحاً"
    n % 100 in 3..10 || n == 0 -> "متاحة"
    else -> "متاح"
}

/** ما يظهر من بطاقة تحت التي فوقها */
private val Peek = 52.dp

/**
 * الباقات بعضها فوق بعض كبطاقات المحفظة: من كل واحدة اسمها وسعرها، والمفتوحة أمامها كلها بعدد كروتها.
 * المختارة تأتي إلى الأمام، وبلا اختيار أرخصها.
 */
@Composable
private fun PackWallet(list: List<Category>, tones: List<Rich>, selected: Long?, currency: String, onPick: (Long?) -> Unit) {
    val grow = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val peek = Peek * grow
    val tall = 128.dp + 48.dp * grow
    val front = list.indexOfFirst { it.id == selected }.takeIf { it >= 0 } ?: list.lastIndex
    Box(Modifier.fillMaxWidth().height(peek * (list.size - 1) + tall)) {
        list.forEachIndexed { i, p ->
            key(p.id) {
                val place = if (i == front) list.lastIndex else if (i > front) i - 1 else i
                val y by animateDpAsState(peek * place, spring(dampingRatio = 0.82f, stiffness = 320f), label = "place")
                val on = p.id == selected
                RichCard(
                    tones[i % tones.size], Modifier.zIndex(place.toFloat()).offset { IntOffset(0, y.roundToPx()) }.fillMaxWidth().height(tall),
                    onClick = { onPick(if (on) null else p.id) }, corner = Corner, padding = PaddingValues(horizontal = 20.dp),
                ) {
                    val c = Theme.c
                    Row(Modifier.height(peek), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f)) {
                            Text(
                                p.name, style = Theme.t.title.copy(fontSize = 24.sp, lineHeight = 34.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                autoSize = TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = 24.sp), modifier = Modifier.weight(1f).alignByBaseline(),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(Fmt.amount(p.price), style = Theme.t.title.copy(fontSize = 24.sp, lineHeight = 34.sp), color = c.text, maxLines = 1, modifier = Modifier.alignByBaseline())
                            Spacer(Modifier.width(5.dp))
                            Text(currency, style = Theme.t.body.copy(fontWeight = FontWeight.SemiBold), color = c.textDim, maxLines = 1, modifier = Modifier.alignByBaseline())
                        }
                        if (on) {
                            Spacer(Modifier.width(12.dp))
                            Chosen(tones[i % tones.size])
                        }
                    }
                    if (i == front) {
                        Spacer(Modifier.weight(1f))
                        Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.Bottom) {
                            Column(Modifier.weight(1f)) {
                                FitText(Fmt.int(p.available), Theme.t.hero.copy(fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold), c.text)
                                Text(availableCards(p.available), style = Theme.t.body, color = c.textDim, maxLines = 1)
                            }
                            Image(painterResource(R.drawable.brand_mark), null, Modifier.padding(bottom = 4.dp).size(38.dp))
                        }
                    }
                }
            }
        }
    }
}

/** ارتفاع الباقة الأمامية من الرزمة، وما يظهر من التي خلفها وما تضيق عنها من كل جانب */
private val DeckHeight = 200.dp
private val DeckStep = 14.dp
private val DeckInset = 18.dp

/** ما بين الأمامية والتي سُحبت قبلها: يُخرجها كلها من الشاشة */
private val DeckGap = 32.dp

/** ما يظهر خلف الأمامية */
private const val Behind = 2

/** باقات تُسحب واحدة بعد أخرى */
private val Pile.turns get() = this == Pile.Deck || this == Pile.Fan || this == Pile.Slide

/** المروحة: عرض الأمامية (والصف مثلها)، وما فوقها وتحتها لزوايا ما خلفها، وميل الأولى خلفها ثم الثانية */
private val FanWidth = 318.dp
private val FanTop = 38.dp
private val FanBottom = 14.dp
private const val FanNear = -6f
private const val FanFar = 8f

@Composable
private fun deckHeight() = 152.dp + (DeckHeight - 152.dp) * LocalDensity.current.fontScale.coerceAtLeast(1f)

/**
 * الباقات رزمة: الأمامية كلها، وخلفها حافتا ما بعدها. تُسحب الأمامية جانباً فتأتي التالية، وتدور بلا نهاية.
 * الضغط على الأمامية يعرض كروتها وحدها، وبعده تتبع القائمة ما يُسحب إلى الأمام.
 * المروحة أضيق من الصفحة، وما خلفها مائل يميناً ويساراً فتظهر أطرافه حولها.
 * و[Pile.Slide] صف: الأمامية في الوسط وطرفا جارتيها أصغر على جانبيها، وتحتها نقطة لكل باقة.
 */
@Composable
private fun PackDeck(list: List<Category>, tones: List<Rich>, pile: Pile, selected: Long?, currency: String, onPick: (Long?) -> Unit) {
    val fan = pile == Pile.Fan
    val row = pile == Pile.Slide
    // على الصفحة الملوّنة جارتاها أخفّ منها
    val faint = row && Theme.design.board?.crown == true
    // الصف يُظهر جارتيها معاً: باقتان وحدهما لا تتكرران على الجانبين
    val turns = if (list.size > (if (row) 2 else 1)) DeckTurns else 1
    val first = list.indexOfFirst { it.id == selected }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = list.size * (turns / 2) + first) { list.size * turns }
    val scope = rememberCoroutineScope()
    val pick by rememberUpdatedState(onPick)
    val chosen by rememberUpdatedState(selected)
    // ما اختير من التصفية يأتي إلى الأمام، وما سُحب إلى الأمام يصير المختار إن كانت القائمة مصفّاة
    LaunchedEffect(selected, list) {
        val at = list.indexOfFirst { it.id == selected }
        if (at >= 0 && pager.settledPage % list.size != at) pager.animateScrollToPage(pager.settledPage - pager.settledPage % list.size + at)
    }
    LaunchedEffect(pager, list) {
        snapshotFlow { pager.settledPage }.drop(1).collect { page -> if (chosen != null) list[page % list.size].id.let { if (it != chosen) pick(it) } }
    }
    val side = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    val tall = deckHeight()
    val lift = if (fan) FanTop else if (row) 0.dp else DeckStep * minOf(Behind, list.size - 1)
    val foot = if (fan) FanBottom else 0.dp
    BoxWithConstraints(Modifier.edgeToEdge()) {
        val edge = if (fan || row) ((maxWidth - FanWidth) / 2).coerceAtLeast(PageSide + 12.dp) else PageSide
        // ما سُحب يخرج كله من الشاشة، وزاوية المائل معه
        val gap = if (fan) edge + 24.dp else if (row) 14.dp else DeckGap
        HorizontalPager(
            pager, Modifier.fillMaxWidth().height(lift + tall + foot), contentPadding = PaddingValues(horizontal = edge), pageSpacing = gap, beyondViewportPageCount = Behind,
        ) { page ->
            val at = page % list.size
            val p = list[at]
            val on = p.id == selected
            // صفر الأمامية، وسالب ما يُسحب بعيداً، وموجب ما خلفها
            val away = { (page - pager.currentPage) - pager.currentPageOffsetFraction }
            Box(
                Modifier.zIndex(-(page - pager.currentPage).toFloat()).padding(top = lift, bottom = foot).fillMaxWidth().height(tall).graphicsLayer {
                    val a = away()
                    if (row) {
                        val k = 1f - 0.12f * abs(a).coerceAtMost(1f)
                        scaleX = k
                        scaleY = k
                        if (faint) alpha = 1f - 0.68f * abs(a).coerceAtMost(1f)
                        // تصغر نحو الأمامية فيبقى الفاصل بينهما كما هو
                        transformOrigin = TransformOrigin(if (a * side > 0f) 1f else 0f, 0.5f)
                    } else if (a > 0f && fan) {
                        // تميل الأولى إلى جهة والثانية إلى الأخرى، وما بينهما ينتقل بالسحب
                        val near = a.coerceAtMost(Behind.toFloat())
                        val far = (near - 1f).coerceAtLeast(0f)
                        val first = near.coerceAtMost(1f)
                        translationX = side * a * (size.width + gap.toPx()) + 28.dp.toPx() * far - 12.dp.toPx() * first
                        translationY = -12.dp.toPx() * first - 4.dp.toPx() * far
                        rotationZ = FanNear * first + (FanFar - FanNear) * far
                        alpha = (Behind + 1 - a).coerceIn(0f, 1f)
                    } else if (a > 0f) {
                        // تبقى مكانها خلف الأمامية: تضيق وترتفع بقدر بعدها
                        translationX = side * a * (size.width + DeckGap.toPx())
                        val near = a.coerceAtMost(Behind.toFloat())
                        val k = 1f - near * 2 * DeckInset.toPx() / size.width
                        scaleX = k
                        scaleY = k
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        translationY = -near * DeckStep.toPx()
                        alpha = (Behind + 1 - a).coerceIn(0f, 1f)
                    } else rotationZ = -a * 3f * side
                },
            ) {
                val front = page == pager.currentPage
                RichCard(
                    tones[at % tones.size], Modifier.fillMaxSize().then(if (front) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() }),
                    onClick = { if (front) onPick(if (on) null else p.id) else scope.launch { pager.animateScrollToPage(page) } },
                    corner = 30.dp, padding = PaddingValues(start = 23.dp, end = 23.dp, top = 18.dp, bottom = 16.dp),
                ) {
                    // ما ليس في الأمام لونه فقط، ويظهر ما عليه وهو يأتي إليه
                    PackFace(p, tones[at % tones.size], on, currency, Modifier.fillMaxSize().then(if (fan) Modifier.graphicsLayer { alpha = 1f - away().coerceIn(0f, 1f) } else if (row) Modifier.graphicsLayer { alpha = 1f - abs(away()).coerceAtMost(1f) } else Modifier))
                }
            }
        }
    }
    if (row && list.size in 2..MaxDots) Dots(list.size, pager.currentPage % list.size, Modifier.padding(top = 2.dp))
}

/** نقطة لكل باقة، والأمامية أطول وبلون التصميم */
@Composable
private fun Dots(count: Int, at: Int, modifier: Modifier) {
    val c = Theme.c
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
        repeat(count) { i ->
            val wide by animateDpAsState(if (i == at) 22.dp else 7.dp, label = "dot")
            Box(Modifier.size(wide, 7.dp).background(if (i == at) c.primary else c.textDim.copy(alpha = 0.38f), CircleShape))
        }
    }
}

/** ما فوقها من الباقات لا تتسع نقاطه لسطر واحد */
private const val MaxDots = 12

/** ما على الباقة الكبيرة: الشعار فوق، واسمها في الوسط، وتحته ما بقي من كروتها وسعرها */
@Composable
private fun PackFace(p: Category, tone: Rich, on: Boolean, currency: String, modifier: Modifier) {
    val c = Theme.c
    Column(modifier) {
        Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("باقة", style = Theme.t.body.copy(fontSize = 15.sp), color = c.text, maxLines = 1)
            if (on) {
                Spacer(Modifier.width(10.dp))
                Chosen(tone)
            }
            Spacer(Modifier.weight(1f))
            Image(painterResource(R.drawable.brand_mark), null, Modifier.size(34.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(
            p.name, style = Theme.t.title.copy(fontSize = 36.sp, lineHeight = 48.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 15.sp, maxFontSize = 36.sp),
        )
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text("${Fmt.int(p.available)} ${availableCards(p.available)}", style = Theme.t.body.copy(fontSize = 15.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).alignByBaseline())
            Spacer(Modifier.width(12.dp))
            Text(Fmt.amount(p.price), style = Theme.t.hero.copy(fontSize = 34.sp, lineHeight = 42.sp), color = c.primary, maxLines = 1, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(6.dp))
            Text(currency, style = Theme.t.title.copy(fontSize = 19.sp), color = if (c.primary == c.text) c.textDim else c.primary, maxLines = 1, modifier = Modifier.alignByBaseline())
        }
    }
}

private val SmallTall = 112.dp

/** الأغلى كبيرة، وتحتها الباقي ثلاثاً في كل صف: اسم الباقة وسعرها وما بقي من كروتها */
@Composable
private fun PackFirst(list: List<Category>, tones: List<Rich>, selected: Long?, currency: String, onPick: (Long?) -> Unit) {
    val ring = Theme.c.primaryDeep
    val first = list.firstOrNull() ?: return
    fun Modifier.mark(on: Boolean, corner: Dp) = if (on) border(2.5.dp, ring, RoundedCornerShape(corner + 4.dp)).padding(4.dp) else this
    val pick = { p: Category -> onPick(if (p.id == selected) null else p.id) }
    RichCard(
        tones[0], Modifier.fillMaxWidth().height(deckHeight()), onClick = { pick(first) },
        corner = 30.dp, padding = PaddingValues(start = 23.dp, end = 23.dp, top = 18.dp, bottom = 16.dp),
    ) { PackFace(first, tones[0], first.id == selected, currency, Modifier.fillMaxSize()) }
    list.drop(1).withIndex().chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { (i, p) ->
                val on = p.id == selected
                RichCard(
                    tones[(1 + i % (tones.size - 1).coerceAtLeast(1)).coerceAtMost(tones.lastIndex)], Modifier.weight(1f).fillMaxHeight().mark(on, 24.dp),
                    onClick = { pick(p) }, corner = 24.dp, padding = PaddingValues(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 11.dp),
                ) {
                    val c = Theme.c
                    Text(
                        p.name, style = Theme.t.title.copy(fontSize = 21.sp, lineHeight = 30.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 21.sp),
                    )
                    FitText("${Fmt.amount(p.price)} $currency", Theme.t.title.copy(fontSize = 18.sp, lineHeight = 26.sp), c.text)
                    Spacer(Modifier.heightIn(min = SmallTall - 20.dp - 56.dp - 22.dp).weight(1f))
                    FitText("${Fmt.int(p.available)} ${available(p.available)}", Theme.t.body.copy(fontSize = 14.sp), c.textDim)
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** دورات الرزمة: تبدأ من وسطها فتُسحب إلى الجهتين */
private const val DeckTurns = 400

/** علامة الباقة المختارة */
@Composable
private fun Chosen(tone: Rich) {
    Box(Modifier.size(26.dp).clip(CircleShape).background(Theme.c.text), contentAlignment = Alignment.Center) {
        Icon(Lucide.Check, null, tint = tone.palette.skin.ground, modifier = Modifier.size(16.dp))
    }
}

/** «كرت متاح» كما يتبع عدده */
private fun availableCards(n: Int) = when {
    n == 1 -> "كرت متاح"
    n == 2 -> "كرتان متاحان"
    n % 100 in 11..99 -> "كرتاً متاحاً"
    n % 100 in 3..10 || n == 0 -> "كروت متاحة"
    else -> "كرت متاح"
}

/** مكان المربعات حتى تصل */
@Composable
internal fun PackTilesWait(pile: Pile) {
    if (pile == Pile.Wallet) {
        val grow = LocalDensity.current.fontScale.coerceAtLeast(1f)
        Skeleton(Modifier.padding(top = 2.dp, bottom = 12.dp), height = Peek * grow * (Shown - 1) + 128.dp + 48.dp * grow, shape = RoundedCornerShape(Corner))
        return
    }
    if (pile == Pile.Fan) return Box(Modifier.fillMaxWidth().padding(top = 2.dp + FanTop, bottom = 12.dp + FanBottom), contentAlignment = Alignment.Center) {
        Skeleton(Modifier.widthIn(max = FanWidth), height = deckHeight(), shape = RoundedCornerShape(30.dp))
    }
    if (pile == Pile.Slide) return Box(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp + 21.dp), contentAlignment = Alignment.Center) {
        Skeleton(Modifier.widthIn(max = FanWidth), height = deckHeight(), shape = RoundedCornerShape(30.dp))
    }
    if (pile == Pile.Deck) return Skeleton(Modifier.padding(top = 2.dp + DeckStep * Behind, bottom = 12.dp), height = deckHeight(), shape = RoundedCornerShape(30.dp))
    if (pile == Pile.First) return Column(Modifier.padding(top = 2.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Skeleton(height = deckHeight(), shape = RoundedCornerShape(30.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(3) { Skeleton(Modifier.weight(1f), height = SmallTall, shape = RoundedCornerShape(24.dp)) } }
    }
    if (pile == Pile.Levels) return Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        // الاسم والسعر تحت كل عمود
        repeat(Shown) { Skeleton(Modifier.weight(1f).padding(bottom = 60.dp), height = TubeTall, shape = TubeShape) }
    }
    if (pile == Pile.Bars) return Skeleton(Modifier.padding(top = 2.dp, bottom = 12.dp), height = 305.dp, shape = RoundedCornerShape(32.dp))
    if (pile == Pile.Rings) return Skeleton(Modifier.padding(top = 2.dp, bottom = 12.dp), height = 182.dp, shape = RoundedCornerShape(Corner + 4.dp))
    if (pile == Pile.Strips) return Column(Modifier.padding(top = 2.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(Shown) { Skeleton(height = StripTall, shape = RoundedCornerShape(Corner)) }
    }
    Column(Modifier.padding(top = 2.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { repeat(2) { Skeleton(Modifier.weight(1f), height = TileHeight, shape = RoundedCornerShape(Corner)) } } }
    }
}
