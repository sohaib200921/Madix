package com.madixnexus.desktop.ui.screens.ops

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.data.YearReview
import com.madixnexus.desktop.data.body
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.gfx.asBitmap
import com.madixnexus.desktop.gfx.createBitmap
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.brand.brandMark
import com.madixnexus.desktop.ui.components.Fact
import com.madixnexus.desktop.ui.components.Facts
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.HeroShape
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.l
import com.madixnexus.desktop.ui.rememberParamLoader
import com.madixnexus.desktop.ui.screens.cards.bytes
import com.madixnexus.desktop.ui.theme.Theme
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
                    val _ = runCatching { Share.png(context, "year-${load.data?.year}", framed(layer.toImageBitmap().asBitmap(), c.bg.toArgb()).asImageBitmap()) }
                }
            }, tint = c.accent, label = "مشاركة الصورة")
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
                        Highlight(Lucide.Crown, c.warning, "أقوى شهر", name, listOfNotNull("${Fmt.int(qty.toLong())} كرت", amount?.let { Fmt.money(it, currency) }).dots())
                    }
                    y.topCategory?.let { Highlight(Lucide.Ticket, c.violet, "الباقة الأكثر مبيعاً", it.name, "${Fmt.int(it.qty)} كرت") }
                    y.tower?.let { Highlight(Lucide.RadioTower, c.accent, "أحسن برج", it.name, "${Fmt.int(it.logins)} دخول · ${Fmt.bytes(it.bytes)}") }
                    Highlight(Lucide.Activity, c.info, "الاستهلاك", Fmt.bytes(y.bytes), "${Fmt.int(y.cardsUsed)} كرت مستخدم")
                    Highlight(Lucide.RefreshCw, c.success, "تجديد الاشتراكات", "${Fmt.int(y.renewals)} تجديد", y.renewalsAmount?.let { Fmt.money(it, currency) } ?: "")
                }
            }
        }
    }
}

/** الصورة المشاركة: اللوح بهامش حوله على لون الصفحة، فلا تظهر زواياه الشفافة سوداء */
private fun framed(shot: Bitmap, ground: Int): Bitmap {
    val soft = if (shot.config == Bitmap.Config.HARDWARE) shot.copy(Bitmap.Config.ARGB_8888, false) else shot
    val gap = soft.width / 18
    val out = createBitmap(soft.width + gap * 2, soft.height + gap * 2)
    val canvas = com.madixnexus.desktop.gfx.Canvas(out)
    canvas.drawColor(ground)
    canvas.drawBitmap(soft, gap.toFloat(), gap.toFloat(), null)
    return out
}

/** لوح العام: السنة كبيرة، وأرقامها، وأعمدة شهورها */
@Composable
private fun Poster(d: YearReview, currency: String) {
    val c = Theme.c
    val y = d.summary
    Glass(Modifier.fillMaxWidth(), shape = HeroShape, padding = PaddingValues(20.dp), tint = c.primary) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(d.network, style = Theme.t.body, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(d.year.toString(), style = Theme.t.hero.copy(fontSize = 62.sp, lineHeight = 70.sp), color = c.text)
            }
            Image(brandMark(), null, Modifier.align(Alignment.Top).size(40.dp))
        }
        Spacer(Modifier.height(14.dp))
        Facts(
            listOfNotNull(
                Fact("كرت مباع", Fmt.int(y.cardsSold)),
                y.revenue?.let { Fact("إيراد الكروت", Fmt.shortMoney(it, currency), weight = 1.25f) },
                Fact("مشترك جديد", Fmt.int(y.newSubscribers)),
            ),
        )
        Spacer(Modifier.height(20.dp))
        MonthBars(d, Modifier.fillMaxWidth().height(132.dp))
        Spacer(Modifier.height(14.dp))
        Text("Madix Nexus", style = Theme.t.label.copy(textDirection = TextDirection.Ltr), color = c.textDim)
    }
}

/** أعمدة الشهور الاثني عشر؛ أقوى شهر بلون مميز */
@Composable
private fun MonthBars(d: YearReview, modifier: Modifier) {
    val t = Theme.t
    val c = Theme.c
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
            drawRoundRect(c.track, Offset(x, 0f), Size(bw, chartH), CornerRadius(bw / 2))
            val h = (v / hi * chartH * anim.value).toFloat()
            if (h > 0f) {
                drawRoundRect(c.mark(if (best == i + 1) c.warning else c.primary), Offset(x, chartH - h), Size(bw, h), CornerRadius(bw / 2))
            }
            val layout = measurer.measure("${i + 1}", t.caption.copy(color = if (best == i + 1) c.warning else c.textDim))
            drawText(layout, topLeft = Offset(x + bw / 2 - layout.size.width / 2f, size.height - layout.size.height))
        }
    }
}

@Composable
private fun Highlight(icon: ImageVector, tint: Color, label: String, value: String, foot: String) {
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
