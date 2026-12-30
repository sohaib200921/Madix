package com.madixnexus.desktop.ui.screens.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.data.DashDetails
import com.madixnexus.desktop.data.DashStock
import com.madixnexus.desktop.data.Dashboard
import com.madixnexus.desktop.data.RouterRow
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Act
import com.madixnexus.desktop.ui.components.ActionGrid
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.DayWave
import com.madixnexus.desktop.ui.components.FitText
import com.madixnexus.desktop.ui.components.FloodEnd
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Grid
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.LocalOnGlass
import com.madixnexus.desktop.ui.components.Meter
import com.madixnexus.desktop.ui.components.PageSide
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.PulseBars
import com.madixnexus.desktop.ui.components.PulseChart
import com.madixnexus.desktop.ui.components.RichCard
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.SheetTop
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.edgeToEdge
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.iconPlate
import com.madixnexus.desktop.ui.components.pageWiderThan
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rim
import com.madixnexus.desktop.ui.components.tap
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.CardsR
import com.madixnexus.desktop.ui.nav.ControlR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.nav.RoutersR
import com.madixnexus.desktop.ui.nav.SalesR
import com.madixnexus.desktop.ui.nav.SessionsR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.ofCards
import com.madixnexus.desktop.ui.screens.more.Module
import com.madixnexus.desktop.ui.theme.Block
import com.madixnexus.desktop.ui.theme.Board
import com.madixnexus.desktop.ui.theme.Lead
import com.madixnexus.desktop.ui.theme.LocalPalette
import com.madixnexus.desktop.ui.theme.Rich
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.Trace
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------------------
// رئيسية التصاميم ذات اللوحة: بطاقة المتصلين الملوّنة، ومربعات الأرقام، والأجهزة
// ---------------------------------------------------------------------

private val TileCorner = RoundedCornerShape(26.dp)
private val Gap = 11.dp

/** ارتفاع مربعات الأرقام معاً: مربعان بينهما فاصل */
internal val BentoHeight = 198.dp

/** ارتفاع الأرقام في شريط واحد */
internal val StripHeight = 86.dp

private val ActShape = RoundedCornerShape(20.dp)
private val HeroShape = RoundedCornerShape(32.dp)

internal fun LazyListScope.boardHome(
    board: Board, d: Dashboard, x: DashDetails?, currency: String, down: Boolean, chart: Dp, quick: List<Module>, week: WeekView?,
    open: (DashPop, Any) -> Unit, go: (Any) -> Unit, between: LazyListScope.() -> Unit = {},
) {
    val k = d.kpi
    val facts = Facts(d, x, currency, open, go)
    val shares = if (board.trace == Trace.Shares || board.trace == Trace.Ring) shares(d.routers) else emptyList()
    val heat = week?.takeIf { it.shown }
    val apart = shares.isNotEmpty() || heat != null || board.trace == Trace.Split || board.trace == Trace.Rings
    // أول ما على الورقة تحت مقبضها
    val first = board.blocks.firstOrNull { quick.isNotEmpty() || it != Block.Actions && it != Block.Duo }
    // ما تعرضه البطاقة هو ما تفتحه: المتصلون، أو السرعة حين تُختار
    val show: (Boolean) -> Unit = { speed -> if (speed) open(DashPop.Traffic, ControlR) else open(DashPop.Online, SessionsR()) }
    item(key = FloodEnd) { Hero(board, d, x, shares, heat, chart, show) }
    board.blocks.forEachIndexed { i, block ->
        when (block) {
            Block.Bento -> item(key = "numbers") { Bento(facts) }
            Block.Stock -> item(key = "numbers") { Stock(facts) }
            Block.Tiles -> item(key = "numbers") { Tiles(facts.all()) }
            Block.Twin -> item(key = "numbers") { Twin(facts) }
            Block.Money -> item(key = "numbers") { Twin(facts, money = true) }
            Block.Strip -> item(key = "numbers") { Strip(facts, bare = board.sheet && block == first, lines = board.open) }
            Block.Actions -> if (quick.isNotEmpty()) {
                item(key = "quick") {
                    val tint = Theme.c.primary
                    Box(Modifier.padding(top = if (board.sheet && block == first) SheetTop + 6.dp else 2.dp, bottom = 2.dp)) { ActionGrid(quick.map { m -> Act(m.label, m.icon, tint) { go(m.route) } }, plate = if (board.round) null else ActShape) }
                }
            }
            Block.Duo -> if (quick.isNotEmpty()) item(key = "quick") { Duo(quick, go) }
            Block.Stopped -> if (down) {
                item(key = "down") { Stopped(d.routers.filter { !it.online }, k.routersTotal - k.routersOnline, onOne = { go(RouterR(it)) }) { open(DashPop.Routers, RoutersR()) } }
            }
            Block.Devices -> if (d.routers.isNotEmpty()) {
                item(key = "routers") { Devices(d.routers, plain = board.open, onAll = { go(RoutersR()) }, onHead = { open(DashPop.Routers, RoutersR()) }) { go(RouterR(it)) } }
            }
            Block.Chart -> if (apart && (d.online24.size > 1 || x?.live.orEmpty().size > 1)) {
                item(key = "chart") { OnlineCard(d, x, chart, show) }
            }
            Block.Slides -> if (d.routers.isNotEmpty()) {
                item(key = "routers") { Slides(d.routers, if (board.vivid) board.packs(Theme.c.dark) else emptyList(), onAll = { go(RoutersR()) }, onHead = { open(DashPop.Routers, RoutersR()) }) { go(RouterR(it)) } }
            }
        }
        // الرأس الملوّن متصل بما تحته: ما يصل من إعلانات وتنبيهات بعد أول قسم
        if (i == 0) between()
    }
}

/** ارتفاع خيارات الرسم مع ما فوقها */
internal val TabsHeight = 54.dp

/** رسوم المتصلين المتاحة وما يُعرض منها */
private class Views(val all: List<PulseView>, val at: Int, val pick: (Int) -> Unit) {
    val now = all.getOrNull(at)
}

@Composable
private fun rememberViews(d: Dashboard, x: DashDetails?): Views {
    var view by rememberSaveable { mutableIntStateOf(0) }
    val day = d.online24.size > 1
    val live = x?.live.orEmpty().size > 1
    val all = remember(day, live) { pulseViews(day, live) }
    val at = view.coerceAtMost((all.size - 1).coerceAtLeast(0))
    return Views(all, at) { view = it }
}

/** زر صغير يبدّل الرسم بين يوم وساعة والسرعة. ولا يظهر حين لا يوجد غيره */
@Composable
private fun Turn(views: Views) {
    val c = Theme.c
    val now = views.now ?: return
    if (views.all.size < 2) return
    Row(
        Modifier.height(32.dp).glass(ChipShape, Pane.Round).clip(ChipShape).pressable(onClick = { views.pick((views.at + 1) % views.all.size) }).padding(start = 12.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(now.label, style = Theme.t.label, color = c.text, maxLines = 1)
        Spacer(Modifier.width(4.dp))
        Icon(Lucide.ChevronsUpDown, "تبديل الرسم", tint = c.textDim, modifier = Modifier.size(14.dp))
    }
}

/** قراءات اليوم. والعمود الأخير اسمه «الآن» ورقمه فوقه: عدد المتصلين نفسه لا متوسط ساعته */
internal fun dayOf(d: Dashboard, bars: Boolean): List<Double> = d.online24.map { it.value }.let { if (bars && it.isNotEmpty()) it.dropLast(1) + d.kpi.online.toDouble() else it }

@Composable
private fun OnlineChart(d: Dashboard, x: DashDetails?, now: PulseView, height: Dp, bars: Boolean = false, capsules: Boolean = false) {
    val live = x?.live.orEmpty()
    val clock = Fmt.now().toLocalTime()
    val hm = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.US) }
    val values = when (now) {
        PulseView.Day -> dayOf(d, bars)
        PulseView.Hour -> live.map { it.online.toDouble() }
        PulseView.Speed -> live.map { (it.rx + it.tx).toDouble() }
    }
    val labels = if (now == PulseView.Day) d.online24.map { if (':' in it.hour) it.hour else "${it.hour}:00" } else live.map { clock.minusMinutes(it.ago.toLong()).format(hm) }
    val say = { v: Double -> if (now == PulseView.Speed) Fmt.rate(v.toLong()).let { (n, u) -> Fmt.ltr("$n $u") } else Fmt.int(v) }
    if (bars) PulseBars(values, labels, height = height, key = now, capsules = capsules, format = say) else PulseChart(values, labels, height = height, key = now, flow = true, format = say)
}

/** المتصلون عبر اليوم في بطاقة وحدهم */
@Composable
private fun OnlineCard(d: Dashboard, x: DashDetails?, chart: Dp, onClick: (speed: Boolean) -> Unit) {
    val views = rememberViews(d, x)
    val now = views.now ?: return
    Glass(Modifier.fillMaxWidth(), onClick = { onClick(now == PulseView.Speed) }, padding = PaddingValues(0.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 19.dp, end = 15.dp, top = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (now == PulseView.Speed) "الإنترنت" else "المتصلون", style = Theme.t.heading, color = Theme.c.text, maxLines = 1, modifier = Modifier.weight(1f))
            Turn(views)
        }
        OnlineChart(d, x, now, chart)
        Spacer(Modifier.height(10.dp))
    }
}

/**
 * المتصلون الآن: العدد الكبير وتوزيعه، ورسمه داخل البطاقة نفسها، أو حصة كل جهاز منه ([shares])، أو خريطة أسبوعه ([week]).
 * ومع خيارات الرسم الظاهرة ([Board.tabs]) تصير البطاقة كلها للسرعة حين تُختار: رقمها الآن، والتنزيل والرفع
 */
@Composable
private fun Hero(board: Board, d: Dashboard, x: DashDetails?, shares: List<Portion>, week: WeekView?, chart: Dp, onClick: (speed: Boolean) -> Unit) {
    val k = d.kpi
    val online by animateIntAsState(k.online, tween(1100), label = "online")
    if (board.trace == Trace.Split) return HeroGround(board, { onClick(false) }) { SplitHero(k, online) }
    if (board.trace == Trace.Rings) return HeroGround(board, { onClick(false) }) { RingsHero(k, online) }
    if (board.trace == Trace.Ring && shares.isNotEmpty()) return HeroGround(board, { onClick(false) }) { RingHero(k, online, shares) }
    val views = rememberViews(d, x)
    val now = views.now
    val turn = shares.isEmpty() && !board.tabs && week == null
    val speed = x?.takeIf { board.tabs && week == null && now == PulseView.Speed }
    val title = if (speed != null) "السرعة الآن" else "المتصلون الآن"
    HeroGround(board, { onClick(speed != null) }) {
        val c = Theme.c
        // العددان في مكان واحد بارتفاع الخط الكامل، ولو صغر أحدهما ليتسع: تبديلهما لا يحرّك ما تحتهما
        val number: @Composable (TextStyle, Modifier) -> Unit = { big, place ->
            if (!board.tabs) FitText(Fmt.int(online), big, c.text, place)
            else Box(place, contentAlignment = Alignment.CenterStart) {
                Text("0", style = big, color = Color.Transparent, modifier = Modifier.clearAndSetSemantics {})
                if (speed != null) Rate(speed.rx + speed.tx, big) else FitText(Fmt.int(online), big, c.text)
            }
        }
        val tabs: @Composable (Dp, Dp) -> Unit = { above, below ->
            if (board.tabs && week == null && now != null && views.all.size > 1) Segmented(views.all.map { it.label }, views.at, views.pick, Modifier.padding(start = 17.dp, end = 17.dp, top = above, bottom = below), height = 40.dp, pick = board.pick)
        }
        if (board.tabsFirst) tabs(15.dp, 0.dp)
        if (board.lead == Lead.Center) Column(Modifier.fillMaxWidth().padding(start = 21.dp, end = 21.dp, top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().heightIn(min = 34.dp)) {
                Text(title, style = Theme.t.body.copy(fontSize = 16.sp), color = c.textDim, maxLines = 1, modifier = Modifier.align(Alignment.Center))
                if (turn) Box(Modifier.align(Alignment.CenterEnd)) { Turn(views) }
            }
            number(Theme.t.hero.copy(fontSize = 104.sp, lineHeight = 112.sp), Modifier)
            if (speed != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Count(rateOf(speed.rx), "↓")
                Box(Modifier.padding(horizontal = 16.dp).width(1.dp).height(16.dp).background(c.strokeStrong))
                Count(rateOf(speed.tx), "↑")
            } else if (board.pills) Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Pill("هوتسبوت", k.onlineHotspot)
                Pill("PPPoE", k.onlinePpp)
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                Count(k.onlineHotspot, "هوتسبوت")
                Box(Modifier.padding(horizontal = 16.dp).width(1.dp).height(16.dp).background(c.strokeStrong))
                Count(k.onlinePpp, "PPPoE")
            }
        } else Column(Modifier.padding(start = 21.dp, end = 21.dp, top = if (board.open) 4.dp else 12.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = Theme.t.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = if (board.hero == null) c.textDim else c.text, maxLines = 1, modifier = Modifier.weight(1f))
                if (turn) Turn(views)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val size = if (board.open) 112 else 80
                number(Theme.t.hero.copy(fontSize = size.sp, lineHeight = (size + 8).sp), Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp), horizontalAlignment = Alignment.End) {
                    if (speed != null) {
                        Side("تنزيل", rateOf(speed.rx))
                        Side("رفع", rateOf(speed.tx))
                    } else {
                        Side("هوتسبوت", k.onlineHotspot)
                        Side("PPPoE", k.onlinePpp)
                    }
                }
            }
        }
        if (shares.isNotEmpty()) Shares(shares, Modifier.padding(start = 19.dp, end = 19.dp, top = 16.dp, bottom = 19.dp))
        else if (week != null) HeatGrid(week, chart, Modifier.padding(start = 19.dp, end = 19.dp, top = 12.dp, bottom = 15.dp))
        else if (now == null) Spacer(Modifier.height(20.dp)) else {
            if (!board.tabsFirst) tabs(TabsHeight - 40.dp, 0.dp)
            OnlineChart(d, x, now, chart, bars = board.trace == Trace.Bars || board.trace == Trace.Capsules, capsules = board.trace == Trace.Capsules)
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** ما على جهاز من المتصلين */
internal class Portion(val name: String, val value: Int)

private const val MaxShares = 6

/** حصص الأجهزة من الأكثر متصلين. وما زاد على ستة تجمعه الحصة الأخيرة */
private fun shares(routers: List<RouterRow>): List<Portion> {
    val all = routers.map { Portion(it.name, it.hotspot + it.ppp) }.filter { it.value > 0 }.sortedByDescending { it.value }
    if (all.size <= MaxShares) return all
    return all.take(MaxShares - 1) + Portion("أجهزة أخرى", all.drop(MaxShares - 1).sumOf { it.value })
}

/** شريط واحد مقسوم بين الأجهزة بقدر المتصلين عليها، وتحته اسم كل جهاز وعدده بلونه */
@Composable
private fun Shares(list: List<Portion>, modifier: Modifier) {
    val c = Theme.c
    val inks = c.skin.shares
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(20.dp)) {
            val gap = 3.dp.toPx()
            val least = 9.dp.toPx()
            val sum = list.sumOf { it.value }.toFloat()
            // جهاز بمتصل أو اثنين يبقى ظاهراً، ويُؤخذ عرضه من الباقين
            val room = size.width - gap * (list.size - 1) - least * list.size
            val end = CornerRadius(size.height / 2)
            val mid = CornerRadius(3.dp.toPx())
            var from = 0f
            list.forEachIndexed { i, p ->
                val w = (least + room * p.value / sum) * rise.value
                val first = if (i == 0) end else mid
                val last = if (i == list.lastIndex) end else mid
                // من اليمين: الأكثر أولاً
                val right = size.width - from
                drawPath(Path().apply { addRoundRect(RoundRect(Rect(right - w, 0f, right, size.height), topLeft = last, topRight = first, bottomRight = first, bottomLeft = last)) }, inks[i % inks.size])
                from += w + gap
            }
        }
        Spacer(Modifier.height(12.dp))
        Legend(list)
    }
}

/** اسم كل جهاز وعدد المتصلين عليه بجانب لونه، اثنان في كل صف */
@Composable
internal fun Legend(list: List<Portion>, modifier: Modifier = Modifier) {
    val c = Theme.c
    val inks = c.skin.shares
    Column(modifier) {
        list.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                pair.forEachIndexed { i, p ->
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(11.dp).clip(RoundedCornerShape(4.dp)).background(inks[(row * 2 + i) % inks.size]))
                        Spacer(Modifier.width(9.dp))
                        Text(p.name, style = Theme.t.body, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        Text(Fmt.int(p.value), style = Theme.t.bodyStrong.copy(fontWeight = FontWeight.Bold), color = c.text, maxLines = 1)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun rateOf(bps: Long) = Fmt.rate(bps).let { (v, u) -> Fmt.ltr("$v $u") }

/** السرعة عدداً كبيراً ووحدتها بجانبه */
@Composable
private fun Rate(bps: Long, style: TextStyle) {
    val (value, unit) = Fmt.rate(bps)
    Row {
        FitText(value, style, Theme.c.text, Modifier.weight(1f, fill = false).alignByBaseline())
        Spacer(Modifier.width(7.dp))
        Text(unit, style = Theme.t.body.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium), color = Theme.c.text, maxLines = 1, modifier = Modifier.alignByBaseline())
    }
}

/** العدد ثم اسمه */
@Composable
private fun Count(value: Int, label: String) = Count(Fmt.int(value), label)

@Composable
private fun Count(value: String, label: String) {
    Text(value, style = Theme.t.bodyStrong.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = Theme.c.text, maxLines = 1)
    Spacer(Modifier.width(6.dp))
    Text(label, style = Theme.t.body.copy(fontSize = 15.sp), color = Theme.c.textDim, maxLines = 1)
}

/** اسم العدد ثم العدد في كبسولة من لون الكتابة */
@Composable
private fun Pill(label: String, value: Int) {
    val c = Theme.c
    Row(
        Modifier.height(34.dp).clip(ChipShape).background(c.skin.solid?.lit ?: c.surfaceHigh).border(1.dp, c.strokeStrong, ChipShape).padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = Theme.t.body.copy(fontSize = 15.sp), color = c.textDim, maxLines = 1)
        Spacer(Modifier.width(8.dp))
        Text(Fmt.int(value), style = Theme.t.bodyStrong.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = c.text, maxLines = 1)
    }
}

/** ما تُكتب عليه بطاقة المتصلين: بطاقة بلونها، أو كبقية البطاقات، أو الرأس الملوّن نفسه من حافة الشاشة إلى حافتها، أو الصفحة */
@Composable
private fun HeroGround(board: Board, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val rich = board.hero
    if (board.glass) return Glass(Modifier.fillMaxWidth(), onClick = onClick, shape = HeroShape, padding = PaddingValues(0.dp)) {
        if (board.rim.isEmpty()) content() else Column(Modifier.fillMaxWidth().rim(board.rim, 32.dp), content = content)
    }
    if (rich != null && !board.flood) return RichCard(rich, Modifier.fillMaxWidth(), onClick = onClick, corner = 32.dp, padding = PaddingValues(0.dp), content = content)
    CompositionLocalProvider(LocalPalette provides (rich?.palette ?: LocalPalette.current), LocalOnGlass provides (rich != null)) {
        Column(Modifier.edgeToEdge().tap(remember { MutableInteractionSource() }, onClick = onClick), content = content)
    }
}

/** الإجراءان الأولان زران: الأول بلون التصميم والثاني بحدّه. التوليد والفحص أولاً إن كانا مما اختاره المستخدم */
@Composable
private fun Duo(quick: List<Module>, go: (Any) -> Unit) {
    val two = quick.sortedBy { m -> DuoFirst.indexOf(m.label).takeIf { it >= 0 } ?: DuoFirst.size }.take(2)
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(Gap)) {
        two.forEachIndexed { i, m ->
            Button(
                if (m.label == "توليد") "توليد كروت" else m.label, { go(m.route) }, Modifier.weight(if (i == 0) 1.25f else 1f),
                icon = m.icon, tone = if (i == 0) Tone.Brand else Tone.Line, height = 56.dp,
            )
        }
    }
}

private val DuoFirst = listOf("توليد", "فحص كرت")

/**
 * أرقام في بطاقة واحدة بينها خطوط: السرعة والمبيعات والكروت، ومكان ما لا يُعرض منها عدد الأجهزة.
 * [bare] بلا بطاقة، أول ما على الورقة. و[lines] على الصفحة نفسها بين خطين
 */
@Composable
private fun Strip(all: Facts, bare: Boolean, lines: Boolean) {
    val c = Theme.c
    val facts = listOfNotNull(all.speed, all.sales?.named("المبيعات"), all.cards.named("الكروت"), all.devices?.named("الأجهزة")).take(3)
    Column(
        if (bare) Modifier.fillMaxWidth().padding(top = SheetTop)
        else if (lines) Modifier.fillMaxWidth().hairlines(c.strokeStrong).padding(vertical = 6.dp)
        else Modifier.fillMaxWidth().glass(TileCorner).clip(TileCorner).padding(horizontal = 6.dp, vertical = 7.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            facts.forEachIndexed { i, f ->
                if (i > 0) Box(Modifier.padding(vertical = 9.dp).width(1.dp).fillMaxHeight().background(c.stroke))
                Column(
                    // السرعة بوحدتها أطول من جارتيها
                    Modifier.weight(if (f.unit.length > 3) 1.25f else 1f).clip(RoundedCornerShape(20.dp)).pressable(onClick = f.onClick).padding(horizontal = 11.dp, vertical = 6.dp),
                ) { FactText(f, 27) }
            }
        }
    }
}

/** خط رفيع فوق المحتوى وآخر تحته */
private fun Modifier.hairlines(color: Color) = drawBehind {
    val w = 1.dp.toPx()
    drawRect(color, Offset.Zero, Size(size.width, w))
    drawRect(color, Offset(0f, size.height - w), Size(size.width, w))
}

private class Fact(val label: String, val value: String, val unit: String = "", val alarm: Boolean = false, val onClick: () -> Unit) {
    fun named(label: String) = Fact(label, value, unit, alarm, onClick)
}

/** أرقام الرئيسية وما تفتحه. ما لا يُعرض منها لهذا المستخدم أو على خادم أقدم: لا شيء */
private class Facts(d: Dashboard, val x: DashDetails?, currency: String, open: (DashPop, Any) -> Unit, go: (Any) -> Unit) {
    private val k = d.kpi

    val speed = x?.let { Fmt.rate(it.rx + it.tx) }?.let { (v, u) -> Fact("السرعة", v, u) { open(DashPop.Traffic, ControlR) } }
    val sales = if (k.financial) Fact("مبيعات اليوم", Fmt.amount(k.salesToday), currency) { open(DashPop.Money, SalesR()) } else null
    val cards = Fact("كروت متاحة", Fmt.int(k.cardsAvailable)) {
        val route = CardsR(status = "new", title = "الكروت المتاحة")
        if (x != null) open(DashPop.Cards, route) else go(route)
    }
    val devices = if (k.routersTotal > 0) Fact("أجهزة تعمل", Fmt.int(k.routersOnline), "من ${Fmt.int(k.routersTotal)}", alarm = k.routersOnline < k.routersTotal) { open(DashPop.Routers, RoutersR()) } else null

    /** المتاح من الكروت [left]، ومعه النشط والمباع [stock] */
    val left = k.cardsAvailable
    val stock = k.cardsAvailable + k.cardsActive + k.cardsSold

    fun all() = listOfNotNull(sales, speed, cards, devices)

    /** مبيعات الأيام الأخيرة */
    val days = if (k.financial) (x?.money?.days?.map { it.value } ?: d.sales7.map { it.value }).takeLast(12) else emptyList()
}

/** مربعات الأرقام: المبيعات طويلة بأعمدة أيامها، وبجانبها رقمان */
@Composable
private fun Bento(f: Facts) {
    if (f.sales == null || f.days.size < 2) return Tiles(f.all())
    Tall(f.sales, listOfNotNull(f.speed, f.cards, f.devices).take(2)) { DayBars(f.days, Modifier.weight(1f).fillMaxWidth().heightIn(min = 78.dp)) }
}

/** كل رقمين في صف، والأخير وحده بعرض الصفحة */
@Composable
private fun Tiles(all: List<Fact>) {
    Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
        all.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                pair.forEach { FactTile(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

/** الكروت المتاحة طويلة بعمود لكل باقة، وبجانبها رقمان. وبلا مخزون الباقات مربعات الأرقام */
@Composable
private fun Stock(f: Facts) {
    val stock = f.x?.stock.orEmpty()
    if (stock.size < 2) return Bento(f)
    Tall(f.cards, listOfNotNull(f.speed, f.sales, f.devices).take(2)) { Levels(stock.take(4), Modifier.weight(1f).fillMaxWidth()) }
}

/** مربع طويل برقم ورسمه تحته، وبجانبه رقمان فوق بعضهما */
@Composable
private fun Tall(main: Fact, side: List<Fact>, chart: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Gap)) {
        Glass(Modifier.weight(1f).fillMaxHeight(), onClick = main.onClick, shape = TileCorner, padding = PaddingValues(start = 17.dp, end = 17.dp, top = 13.dp, bottom = 17.dp)) {
            FactText(main)
            Spacer(Modifier.height(12.dp))
            chart()
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Gap)) {
            side.forEach { FactTile(it, Modifier.weight(1f).fillMaxWidth().heightIn(min = (BentoHeight - Gap) / 2)) }
        }
    }
}

/** عمود لكل باقة يمتلئ بقدر كروتها المتاحة، وعددها فوقه واسمها تحته. وما وصل حدّ التنبيه بالأحمر */
@Composable
private fun Levels(stock: List<DashStock>, modifier: Modifier) {
    val c = Theme.c
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val most = stock.maxOf { it.available }.coerceAtLeast(1) * 1.2f
    val lines = if (stock.any { it.name.length > 6 }) 2 else 1
    val full = Brush.verticalGradient(listOf(c.skin.orb.top, c.skin.orb.bottom))
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        stock.forEach { s ->
            val low = s.lowStock > 0 && s.available <= s.lowStock
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                FitText(Fmt.int(s.available), Theme.t.label.copy(fontWeight = FontWeight.Bold), if (low) c.danger else c.text)
                Spacer(Modifier.height(4.dp))
                Canvas(Modifier.weight(1f).width(21.dp).heightIn(min = 52.dp)) {
                    val round = CornerRadius(size.width / 2)
                    drawRoundRect(c.track, cornerRadius = round)
                    val h = (s.available / most * size.height).coerceAtLeast(size.width) * rise.value
                    if (s.available > 0 && h > 0f) {
                        val at = Offset(0f, size.height - h)
                        if (low) drawRoundRect(c.danger, at, Size(size.width, h), round) else drawRoundRect(full, at, Size(size.width, h), round)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(s.name, style = Theme.t.caption, color = c.textDim, textAlign = TextAlign.Center, minLines = lines, maxLines = lines, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * مربعان متجاوران: مبيعات اليوم بأعمدة أيامها، والسرعة بما فيها من رفع وحصة التنزيل منها.
 * ومكان ما لا يُعرض منهما الكروت المتاحة ثم الأجهزة، وتحت كل رقم نسبته.
 */
@Composable
private fun Twin(all: Facts, money: Boolean = false) {
    val x = all.x
    val tiles = buildList<Pair<Fact, @Composable ColumnScope.() -> Unit>> {
        if (all.sales != null) add(all.sales to { if (all.days.size > 1) DayBars(all.days, Modifier.fillMaxWidth().height(42.dp)) })
        if (!money && all.speed != null && x != null) add(
            all.speed to {
                val (up, unit) = Fmt.rate(x.tx)
                Share("رفع ${Fmt.ltr("$up $unit")}", x.rx.toFloat() / (x.rx + x.tx).coerceAtLeast(1))
            },
        )
        add(all.cards to { if (money && all.stock > 0) Share("من ${ofCards(all.stock)}", all.left.toFloat() / all.stock) })
        if (all.devices != null) add(all.devices to {})
    }.take(2)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Gap)) {
        tiles.forEach { (f, under) ->
            Glass(Modifier.weight(1f).fillMaxHeight(), onClick = f.onClick, shape = TileCorner, padding = PaddingValues(start = 17.dp, end = 17.dp, top = 13.dp, bottom = 16.dp)) {
                FactText(f, 31)
                Spacer(Modifier.weight(1f).heightIn(min = 10.dp))
                under()
            }
        }
    }
}

/** ملاحظة تحت رقم، وشريط بحصة [part] من الواحد */
@Composable
private fun Share(note: String, part: Float) {
    val c = Theme.c
    Text(note, style = Theme.t.label, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(7.dp))
    Meter(part, height = 7.dp)
}

@Composable
private fun FactTile(f: Fact, modifier: Modifier) {
    Glass(modifier, onClick = f.onClick, shape = TileCorner, padding = PaddingValues(horizontal = 17.dp, vertical = 13.dp)) { FactText(f) }
}

@Composable
private fun FactText(f: Fact, size: Int = 30) {
    val c = Theme.c
    Text(f.label, style = Theme.t.body, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(3.dp))
    Row(verticalAlignment = Alignment.Bottom) {
        FitText(f.value, Theme.t.number.copy(fontSize = size.sp, lineHeight = (size + 7).sp), c.text, Modifier.weight(1f, fill = false).alignByBaseline())
        if (f.unit.isNotBlank()) {
            Spacer(Modifier.width(6.dp))
            Text(f.unit, style = Theme.t.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = if (f.alarm) c.danger else c.text, maxLines = 1, modifier = Modifier.alignByBaseline())
        }
    }
}

/** أعمدة الأيام: اليوم بلونه وما قبله باهت، وأعلاها يملأ الارتفاع */
@Composable
private fun DayBars(days: List<Double>, modifier: Modifier) {
    val c = Theme.c
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val quiet = c.primary.copy(alpha = if (c.dark) 0.30f else 0.26f)
    Canvas(modifier) {
        val top = days.max().takeIf { it > 0 } ?: 1.0
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (days.size - 1)) / days.size
        val round = CornerRadius(minOf(4.dp.toPx(), w / 2))
        val least = 4.dp.toPx()
        days.forEachIndexed { i, v ->
            val h = ((v / top).toFloat() * size.height).coerceAtLeast(least) * rise.value
            val left = i * (w + gap)
            val bar = Path().apply { addRoundRect(RoundRect(Rect(left, size.height - h, left + w, size.height), topLeft = round, topRight = round)) }
            drawPath(bar, if (i == days.lastIndex) c.primary else quiet)
        }
    }
}

/** أجهزة متوقفة: دائرة حمراء واسم الجهاز ومتى، وزر هادئ يفتحه */
@Composable
private fun Stopped(list: List<RouterRow>, count: Int, onOne: (Long) -> Unit, onAll: () -> Unit) {
    val c = Theme.c
    val one = list.first().takeIf { count == 1 }
    val act = { if (one != null) onOne(one.id) else onAll() }
    Glass(Modifier.fillMaxWidth(), onClick = act, shape = TileCorner, padding = PaddingValues(start = 17.dp, end = 11.dp, top = 11.dp, bottom = 11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.CircleAlert, null, tint = c.danger, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(stoppedTitle(one, count), style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stoppedNote(one, list), style = Theme.t.label, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            val shape = RoundedCornerShape(18.dp)
            Box(Modifier.heightIn(min = 46.dp).iconPlate(c.danger, shape).pressable(onClick = act).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(if (one != null) "فحص الجهاز" else "عرض الأجهزة", style = Theme.t.bodyStrong, color = c.danger, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Devices(list: List<RouterRow>, plain: Boolean, onAll: () -> Unit, onHead: () -> Unit, onClick: (Long) -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(start = 8.dp, end = 8.dp, top = 13.dp, bottom = 9.dp)) {
        Box(Modifier.clip(RoundedCornerShape(18.dp)).pressable(onClick = onHead)) {
            Head("أجهزة MikroTik", Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp), "عرض الكل", onAll)
        }
        Spacer(Modifier.height(2.dp))
        list.forEachIndexed { i, r ->
            val hot = (r.cpu ?: 0) > 80
            if (plain && i > 0) Box(Modifier.padding(horizontal = 10.dp).fillMaxWidth().height(1.dp).background(c.stroke))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).pressable { onClick(r.id) }.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!plain) {
                    IconOrb(Lucide.RadioTower, if (r.online) c.primary else c.danger, size = 46.dp)
                    Spacer(Modifier.width(13.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        when {
                            !r.online -> r.lastSeen?.let { "متوقف ${Fmt.ago(it)}" } ?: "متوقف"
                            hot -> "المعالج ${Fmt.percent(r.cpu)}"
                            else -> r.uptime?.takeIf { it > 0 }?.let { "يعمل منذ ${about(it)}" } ?: r.cpu?.let { "المعالج ${Fmt.percent(it)}" } ?: "يعمل"
                        },
                        style = Theme.t.label, color = if (!r.online || hot) c.danger else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (r.online) {
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(Fmt.int(r.hotspot + r.ppp), style = Theme.t.title, color = c.text, maxLines = 1)
                        Text("متصل", style = Theme.t.label, color = c.textDim, maxLines = 1)
                    }
                }
            }
        }
    }
}

private val SlideCorner = 26.dp
private val SlideShape = RoundedCornerShape(SlideCorner)

/** الأجهزة بطاقات تُسحب: الأكثر متصلين أولاً، ورسم آخر 24 ساعة لكل جهاز أسفل بطاقته، والمتوقف في آخرها. ومع [tones] كل واحدة بلون */
@Composable
private fun Slides(all: List<RouterRow>, tones: List<Rich>, onAll: () -> Unit, onHead: () -> Unit, onClick: (Long) -> Unit) {
    val list = remember(all) { all.sortedWith(compareBy({ !it.online }, { -(it.hotspot + it.ppp) })) }
    val text = with(LocalDensity.current) { (20 + 42 + 24).sp.toDp() }
    Column {
        Box(Modifier.clip(RoundedCornerShape(18.dp)).pressable(onClick = onHead)) {
            Head("أجهزة MikroTik", Modifier.padding(start = 5.dp, top = 2.dp, bottom = 2.dp), "عرض الكل", onAll)
        }
        Spacer(Modifier.height(5.dp))
        // المتوقف بلا لون: الأحمر عليه أوضح
        val slide: @Composable (Int, RouterRow, Modifier) -> Unit = { i, r, m -> Slide(r, if (r.online && tones.isNotEmpty()) tones[i % tones.size] else null, m.height(text + 82.dp)) { onClick(r.id) } }
        // في النافذة العريضة كلها ظاهرة معاً بلا سحب
        if (pageWiderThan(460.dp)) Grid(list.withIndex().toList(), columns = if (pageWiderThan(700.dp)) 4 else 3, spacing = 11) { (i, r), m -> slide(i, r, m) }
        else LazyRow(Modifier.edgeToEdge(), contentPadding = PaddingValues(horizontal = PageSide), horizontalArrangement = Arrangement.spacedBy(Gap)) {
            itemsIndexed(list, key = { _, r -> r.id }) { i, r -> slide(i, r, Modifier.width(148.dp)) }
        }
    }
}

@Composable
private fun Slide(r: RouterRow, tone: Rich?, modifier: Modifier, onClick: () -> Unit) {
    val app = LocalApp.current
    val face: @Composable ColumnScope.() -> Unit = {
        val c = Theme.c
        Column(Modifier.padding(start = 15.dp, end = 15.dp, top = 13.dp)) {
            Text(if (r.online) "متصل" else "متوقف", style = Theme.t.label.copy(lineHeight = 20.sp), color = if (r.online) c.textDim else c.danger, maxLines = 1)
            if (r.online) FitText(Fmt.int(r.hotspot + r.ppp), Theme.t.number.copy(fontSize = 32.sp, lineHeight = 42.sp), c.text)
            else Box(Modifier.height(with(LocalDensity.current) { 42.sp.toDp() }), contentAlignment = Alignment.CenterStart) {
                Icon(Lucide.CircleAlert, null, tint = c.danger, modifier = Modifier.size(28.dp))
            }
            Text(r.name, style = Theme.t.bodyStrong.copy(lineHeight = 24.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!r.online) {
            Text(
                r.lastSeen?.let { Fmt.ago(it) } ?: "غير متصل", style = Theme.t.label, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 5.dp),
            )
        } else if (app.session.current.can("routers.view")) {
            val day by rememberLoader("day-${r.id}") { app.repo.router(r.id).metrics.map { it.users }.calm() }.first
            DayWave(day.data.orEmpty(), Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp))
        }
    }
    if (tone == null) Glass(modifier, onClick = onClick, shape = SlideShape, padding = PaddingValues(0.dp), content = face)
    else RichCard(tone, modifier, onClick = onClick, corner = SlideCorner, padding = PaddingValues(0.dp), content = face)
}

/** يوم الجهاز بنحو 16 نقطة، كل واحدة متوسط ما حولها: بطاقة صغيرة لا تتسع لكل قراءة */
private fun List<Double>.calm(): List<Double> = if (size <= 24) this else chunked((size + 15) / 16) { it.average() }

/** مدة بأكبر وحداتها وحدها وبالكلمات: 9 أيام، 5 ساعات، 12 دقيقة */
private fun about(seconds: Long): String = when {
    seconds >= 86400 -> Fmt.span(seconds / 86400 * 86400)
    seconds >= 3600 -> Fmt.span(seconds / 3600 * 3600)
    else -> "${(seconds / 60).coerceAtLeast(1)} دقيقة"
}
