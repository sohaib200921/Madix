package com.madixnexus.android.ui.screens.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.Heatmap
import com.madixnexus.android.data.Kpi
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// ما يحلّ محلّ خط الرسم في بطاقة المتصلين: حلقة الأجهزة، وحلقة هوتسبوت وPPPoE، وخريطة الأسبوع
// ---------------------------------------------------------------------

internal class Slice(val value: Int, val ink: Brush)

/** حلقة مقسومة بقدر القيم، من أعلاها مع عقارب الساعة. وما قيمته صغيرة يبقى ظاهراً، ويُؤخذ مكانه من الباقين */
@Composable
internal fun Ring(slices: List<Slice>, width: Dp, modifier: Modifier) {
    val track = Theme.c.track
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Canvas(modifier) {
        val w = width.toPx()
        val r = (size.minDimension - w) / 2
        val at = Offset(center.x - r, center.y - r)
        val box = Size(2 * r, 2 * r)
        val shown = slices.filter { it.value > 0 }
        if (shown.size < 2) {
            drawArc(track, 0f, 360f, false, at, box, style = Stroke(w))
            shown.firstOrNull()?.let { drawArc(it.ink, -90f, 360f * rise.value, false, at, box, style = Stroke(w, cap = if (rise.value < 1f) StrokeCap.Round else StrokeCap.Butt)) }
            return@Canvas
        }
        // الطرفان مدوّران خارج القوس، فيُحسب عرضهما معه
        val end = Math.toDegrees((w / 2 / r).toDouble()).toFloat()
        val gap = Math.toDegrees((4.dp.toPx() / r).toDouble()).toFloat()
        val room = 360f - shown.size * (2 * end + gap)
        val sum = shown.sumOf { it.value }.toFloat()
        var from = -90f + gap / 2
        shown.forEach {
            val sweep = (room * it.value / sum * rise.value).coerceAtLeast(0.6f)
            drawArc(it.ink, from + end, sweep, false, at, box, style = Stroke(w, cap = StrokeCap.Round))
            from += 2 * end + gap + sweep
        }
    }
}

private val RingSize = 216.dp

/** العدد وتوزيعه داخل حلقة الأجهزة، وتحتها كل جهاز بلونه. وفي الشاشة العريضة بجانبها */
@Composable
internal fun RingHero(k: Kpi, online: Int, shares: List<Portion>) {
    val c = Theme.c
    val inks = c.skin.shares
    val size = RingSize * LocalDensity.current.fontScale.coerceIn(1f, 1.2f)
    val ring: @Composable () -> Unit = {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Ring(remember(shares, inks) { shares.mapIndexed { i, p -> Slice(p.value, SolidColor(inks[i % inks.size])) } }, 18.dp, Modifier.fillMaxSize())
            Column(Modifier.padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("المتصلون الآن", style = Theme.t.body, color = c.textDim, maxLines = 1)
                FitText(Fmt.int(online), Theme.t.hero.copy(fontSize = 62.sp, lineHeight = 70.sp), c.text)
                Named("هوتسبوت", k.onlineHotspot)
                Named("PPPoE", k.onlinePpp)
            }
        }
    }
    if (pageWiderThan(600.dp)) Row(Modifier.fillMaxWidth().padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
        ring()
        Spacer(Modifier.width(30.dp))
        Legend(shares, Modifier.weight(1f))
    } else Column(Modifier.fillMaxWidth().padding(start = 19.dp, end = 19.dp, top = 19.dp, bottom = 15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ring()
        Spacer(Modifier.height(15.dp))
        Legend(shares)
    }
}

/** اسم العدد ثم العدد */
@Composable
private fun Named(label: String, value: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Theme.t.label, color = Theme.c.textDim, maxLines = 1)
        Spacer(Modifier.width(6.dp))
        Text(Fmt.int(value), style = Theme.t.label.copy(fontWeight = FontWeight.Bold), color = Theme.c.text, maxLines = 1)
    }
}

/** العدد وتحته هوتسبوت وPPPoE بلونيهما، وبجانبه حلقة بنسبتهما */
@Composable
internal fun SplitHero(k: Kpi, online: Int) {
    val c = Theme.c
    val inks = c.skin.shares
    Row(Modifier.fillMaxWidth().padding(start = 21.dp, end = 19.dp, top = 13.dp, bottom = 17.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("المتصلون الآن", style = Theme.t.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = c.textDim, maxLines = 1)
            FitText(Fmt.int(online), Theme.t.hero.copy(fontSize = 80.sp, lineHeight = 90.sp), c.text)
            Part(inks[0], "هوتسبوت", k.onlineHotspot)
            Spacer(Modifier.height(5.dp))
            Part(inks[2], "PPPoE", k.onlinePpp)
        }
        Spacer(Modifier.width(14.dp))
        Ring(
            remember(k, inks) { listOf(Slice(k.onlineHotspot, Brush.linearGradient(listOf(inks[0], inks[1]))), Slice(k.onlinePpp, SolidColor(inks[2]))) },
            21.dp, Modifier.size(142.dp),
        )
    }
}

/** جزء من كلٍّ: ستة أجهزة تعمل من سبعة */
private class Part(val label: String, val now: Int, val all: Int)

private val RingWide = 14.dp

/** العدد وتوزيعه، وبجانبه ثلاث حلقات متداخلة: ما يعمل من الأجهزة، والفعّال من المشتركين، والمتاح من الكروت، وتحتها أعدادها */
@Composable
internal fun RingsHero(k: Kpi, online: Int) {
    val c = Theme.c
    val inks = c.skin.shares
    val parts = remember(k) {
        listOf(Part("أجهزة تعمل", k.routersOnline, k.routersTotal), Part("مشتركون", k.subsActive, k.subsTotal), Part("كروت", k.cardsAvailable, k.cardsAvailable + k.cardsActive + k.cardsSold)).filter { it.all > 0 }
    }
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Column(Modifier.fillMaxWidth().padding(start = 21.dp, end = 19.dp, top = 13.dp, bottom = 15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("المتصلون الآن", style = Theme.t.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = c.textDim, maxLines = 1)
                FitText(Fmt.int(online), Theme.t.hero.copy(fontSize = 76.sp, lineHeight = 86.sp), c.text)
                Named("هوتسبوت", k.onlineHotspot)
                Spacer(Modifier.height(4.dp))
                Named("PPPoE", k.onlinePpp)
            }
            Spacer(Modifier.width(14.dp))
            Canvas(Modifier.size(150.dp)) {
                val w = RingWide.toPx()
                parts.forEachIndexed { i, p ->
                    val r = size.minDimension / 2 - w / 2 - i * (w + 5.dp.toPx())
                    val at = Offset(center.x - r, center.y - r)
                    val box = Size(2 * r, 2 * r)
                    val ink = inks[i % inks.size]
                    drawArc(ink.copy(alpha = 0.2f), 0f, 360f, false, at, box, style = Stroke(w))
                    val part = (p.now.toFloat() / p.all).coerceIn(0f, 1f) * rise.value
                    if (part > 0f) drawArc(ink, -90f, 360f * part, false, at, box, style = Stroke(w, cap = if (part < 1f) StrokeCap.Round else StrokeCap.Butt))
                }
            }
        }
        if (parts.isEmpty()) return@Column
        Spacer(Modifier.height(13.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.stroke))
        Spacer(Modifier.height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            parts.forEachIndexed { i, p ->
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(RoundedCornerShape(3.dp)).background(inks[i % inks.size]))
                        Spacer(Modifier.width(6.dp))
                        Text(p.label, style = Theme.t.label, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row {
                        Text(Fmt.int(p.now), style = Theme.t.number.copy(fontSize = 20.sp, lineHeight = 28.sp), color = c.text, maxLines = 1, modifier = Modifier.alignByBaseline())
                        Spacer(Modifier.width(5.dp))
                        Text("من ${Fmt.int(p.all)}", style = Theme.t.label, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alignByBaseline())
                    }
                }
            }
        }
    }
}

@Composable
private fun Part(ink: Color, label: String, value: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(11.dp).clip(RoundedCornerShape(4.dp)).background(ink))
        Spacer(Modifier.width(9.dp))
        Text(label, style = Theme.t.body, color = Theme.c.textDim, maxLines = 1)
        Spacer(Modifier.width(9.dp))
        Text(Fmt.int(value), style = Theme.t.bodyStrong.copy(fontWeight = FontWeight.Bold), color = Theme.c.text, maxLines = 1)
    }
}

// ---------------------------------------------------------------------
// خريطة الأسبوع: كل يوم صف وكل ساعتين مربع، يغمق مع زيادة المتصلين
// ---------------------------------------------------------------------

private val Weekdays = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")

/** مربعات اليوم الواحد: كل ساعتين معاً */
private const val Slots = 12

/** ستة أيام ثم اليوم: متوسط المتصلين في كل ساعتين، ولا شيء لما لم يأتِ بعد أو لم يُقرأ */
internal class Week(val names: List<String>, val cells: List<List<Double?>>) {
    private val all = cells.flatten().filterNotNull()
    private val low = all.minOrNull() ?: 0.0
    private val high = all.maxOrNull() ?: 0.0
    val empty get() = all.isEmpty()

    /** بين أهدأ مربع وأزحمه */
    fun heat(v: Double): Float = if (high > low) ((v - low) / (high - low)).toFloat() else 0.5f
}

/** أسماء الأيام من بعد [weekday] من الأسبوع الماضي (الأحد صفر) حتى اليوم */
private fun names(weekday: Int) = (1..6).map { Weekdays[(weekday + it) % 7] } + "اليوم"

/** تقرير الذروة لآخر سبعة أيام: صف لكل يوم من الأحد إلى السبت، فيُرتَّب لينتهي باليوم. و[hour] الساعة الآن */
internal fun weekOf(map: Heatmap?, weekday: Int, hour: Int): Week? {
    if (map == null || map.rows.size != 7) return null
    val cells = (1..7).map { day ->
        val hours = map.rows[(weekday + day) % 7].values
        (0 until Slots).map { i -> if (day == 7 && 2 * i > hour) null else listOfNotNull(hours.getOrNull(2 * i), hours.getOrNull(2 * i + 1)).takeIf { it.isNotEmpty() }?.average() }
    }
    return Week(names(weekday), cells).takeIf { !it.empty }
}

/** [week] بعد وصولها. و[shown] قبلها كذلك: مكانها محجوز، ولا يعود إلى خط الرسم إلا إن لم تصل */
internal class WeekView(val week: Week?, val shown: Boolean, val weekday: Int, val hour: Int)

@Composable
internal fun rememberWeek(): WeekView {
    val app = LocalApp.current
    val (state, loader) = rememberLoader("week") { app.repo.reportRun("peak", "7d", "", "").report.heatmap }
    val load by state
    val now = Fmt.now()
    val weekday = now.dayOfWeek.value % 7
    val hour = now.hour
    // تُقرأ من جديد مع كل ساعة، لا مع كل تحديث للرئيسية
    LaunchedEffect(weekday, hour) { if (state.value.data != null) loader.refresh(silent = true) }
    val week = remember(load.data, weekday, hour) { weekOf(load.data, weekday, hour) }
    return WeekView(week, week != null || load.loading && load.data == null, weekday, hour)
}

@Composable
internal fun HeatGrid(view: WeekView, height: Dp, modifier: Modifier) {
    val c = Theme.c
    val label = Theme.t.caption
    val measurer = rememberTextMeasurer()
    val least = with(LocalDensity.current) { label.fontSize.toDp() } * 1.4f
    val row = ((height - 20.dp) / 7).coerceIn(maxOf(18.dp, least), maxOf(22.dp, least))
    val axis = least + 6.dp
    val names = remember(view.weekday) { names(view.weekday) }
    Row(modifier.fillMaxWidth()) {
        Column {
            names.forEachIndexed { i, name ->
                Box(Modifier.height(row), contentAlignment = Alignment.CenterStart) {
                    val today = i == names.lastIndex
                    Text(name, style = if (today) label.copy(fontWeight = FontWeight.Bold) else label, color = if (today) c.text else c.textDim, maxLines = 1, overflow = TextOverflow.Visible)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        // الوقت من اليسار إلى اليمين كبقية الرسوم
        Canvas(Modifier.weight(1f).height(row * 7 + axis)) {
            val w = size.width / Slots
            val h = row.toPx()
            val gap = 4.dp.toPx()
            val cell = Size(w - gap, h - gap)
            val round = CornerRadius(5.dp.toPx())
            for (day in 0 until 7) for (i in 0 until Slots) {
                val v = view.week?.cells?.get(day)?.get(i)
                val at = Offset(i * w + gap / 2, day * h + gap / 2)
                drawRoundRect(if (v == null) c.track else c.heat(0.08f + 0.92f * view.week.heat(v)), at, cell, round, alpha = if (v == null) 0.5f else 1f)
                if (day == 6 && i == view.hour / 2) drawRoundRect(c.text, at, cell, round, style = Stroke(1.6.dp.toPx()))
            }
            for (i in 0 until Slots step 3) {
                val text = measurer.measure("%02d:00".format(java.util.Locale.US, 2 * i), label.copy(color = c.textDim))
                drawText(text, topLeft = Offset(i * w + gap / 2, size.height - text.size.height))
            }
        }
    }
}
