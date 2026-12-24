package com.madixnexus.android.ui.screens.ops

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Share
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.YearReview
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Constellation
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.l
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** ملخص السنة: لوحة بأرقام العام تُشارَك صورة، وتفاصيل أقوى الشهور والباقات والأبراج */
@Composable
fun YearReviewScreen(year: Int?) {
    val app = LocalApp.current
    val c = Theme.c
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loader = rememberParamLoader("year", mapOf("year" to year)) { p -> app.repo.yearReview(p.l("year")?.toInt()) }
    val load by loader.state.collectAsState()
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val layer = rememberGraphicsLayer()

    Screen(
        "ملخص السنة",
        subtitle = load.data?.network,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (load.data != null) RoundIcon(Lucide.ImagePlus, {
                scope.launch {
                    val _ = runCatching { Share.png(context, "year-${load.data?.year}", layer.toImageBitmap().asAndroidBitmap()) }
                }
            }, tint = c.accent)
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 160.dp) { d ->
            if (d.years.size > 1) {
                item(key = "years") {
                    Rail(d.years, { it == d.year }, { it.toString() }, { loader.set("year", it) }, small = true)
                }
            }
            item(key = "poster:${d.year}") {
                Box(
                    Modifier.drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    },
                ) { Poster(d, currency) }
            }
            val y = d.summary
            val best = y.bestMonth?.let { m -> d.months.getOrNull(m - 1)?.let { it to y.months.getOrNull(m - 1) } }
            item(key = "facts:${d.year}") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (best != null) {
                        val (name, pair) = best
                        val qty = pair?.getOrNull(0) ?: 0.0
                        val amount = pair?.getOrNull(1)
                        Fact(Lucide.Crown, c.warning, "أقوى شهر", name, listOfNotNull("${Fmt.int(qty.toLong())} كرت", amount?.let { Fmt.money(it, currency) }).dots())
                    }
                    y.topCategory?.let { Fact(Lucide.Ticket, c.violet, "الباقة الأكثر مبيعاً", it.name, "${Fmt.int(it.qty)} كرت") }
                    y.tower?.let { Fact(Lucide.RadioTower, c.accent, "أحسن برج", it.name, "${Fmt.int(it.logins)} دخول · ${Fmt.bytes(it.bytes)}") }
                    Fact(Lucide.Activity, c.info, "الاستهلاك", Fmt.bytes(y.bytes), "${Fmt.int(y.cardsUsed)} كرت مستخدم")
                    Fact(Lucide.RefreshCw, c.success, "تجديد الاشتراكات", "${Fmt.int(y.renewals)} تجديد", y.renewalsAmount?.let { Fmt.money(it, currency) } ?: "")
                }
            }
        }
    }
}

@Composable
private fun Poster(d: YearReview, currency: String) {
    val y = d.summary
    val shape = RoundedCornerShape(30.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF0B1433), Brand.Royal, Brand.Electric, Color(0xFF0E7490))))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape),
    ) {
        Constellation(Modifier.matchParentSize(), count = 34, seed = d.year, intensity = 0.8f)
        Column(Modifier.padding(22.dp)) {
            Text(d.network, style = Theme.t.label, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(d.year.toString(), style = Theme.t.hero.copy(fontSize = 64.sp, lineHeight = 70.sp), color = Color.White)
            Text("العام بالأرقام", style = Theme.t.heading, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterFigure(Fmt.int(y.cardsSold), "كرت مباع", Modifier.weight(1f))
                if (y.revenue != null) PosterFigure(Fmt.money(y.revenue, currency), "إيراد الكروت", Modifier.weight(1f))
                PosterFigure(Fmt.int(y.newSubscribers), "مشترك جديد", Modifier.weight(1f))
            }
            Spacer(Modifier.height(22.dp))
            MonthBars(d, Modifier.fillMaxWidth().height(120.dp))
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(18.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Brand.Cyan))
                Spacer(Modifier.width(8.dp))
                Text("Madix Nexus", style = Theme.t.label.copy(letterSpacing = 1.sp, textDirection = TextDirection.Ltr), color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun PosterFigure(value: String, label: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Text(value, style = Theme.t.number, color = Color.White, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 19.sp))
        Text(label, style = Theme.t.caption, color = Color.White.copy(alpha = 0.7f), maxLines = 1)
    }
}

/** أعمدة الشهور الاثني عشر؛ أقوى شهر بلون مميز */
@Composable
private fun MonthBars(d: YearReview, modifier: Modifier) {
    val t = Theme.t
    val measurer = rememberTextMeasurer()
    val anim = remember { Animatable(0f) }
    LaunchedEffect(d.year) { anim.snapTo(0f); anim.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
    val values = d.summary.months.map { m -> (if (d.money) m.getOrNull(1) else m.getOrNull(0)) ?: 0.0 }
    val best = d.summary.bestMonth
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val labelH = 16.dp.toPx()
        val chartH = size.height - labelH - 4.dp.toPx()
        val hi = values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
        val slot = size.width / values.size
        val bw = slot * 0.56f
        values.forEachIndexed { i, v ->
            val x = slot * i + (slot - bw) / 2
            drawRoundRect(Color.White.copy(alpha = 0.10f), Offset(x, 0f), Size(bw, chartH), CornerRadius(bw / 2))
            val h = (v / hi * chartH * anim.value).toFloat()
            if (h > 0f) {
                val on = best == i + 1
                drawRoundRect(
                    if (on) Brush.verticalGradient(listOf(Brand.Amber, Brand.Coral)) else Brush.verticalGradient(listOf(Color.White, Brand.Ice.copy(alpha = 0.7f))),
                    Offset(x, chartH - h), Size(bw, h), CornerRadius(bw / 2),
                )
            }
            val layout = measurer.measure("${i + 1}", t.caption.copy(color = Color.White.copy(alpha = if (best == i + 1) 1f else 0.6f)))
            drawText(layout, topLeft = Offset(x + bw / 2 - layout.size.width / 2f, size.height - layout.size.height))
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, tint: Color, label: String, value: String, foot: String) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, tint, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = Theme.t.caption, color = c.textDim)
                Text(value, style = Theme.t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (foot.isNotBlank()) Text(foot, style = Theme.t.label, color = tint, maxLines = 1)
            }
        }
    }
}
