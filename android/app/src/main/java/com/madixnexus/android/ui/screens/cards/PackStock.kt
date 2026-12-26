package com.madixnexus.android.ui.screens.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.CardCounts
import com.madixnexus.android.data.Category
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.theme.Rich
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// الباقات بقدر ما بقي من كروتها: أعمدة تمتلئ، أو صفوف في بطاقة واحدة
// ---------------------------------------------------------------------

internal val TubeTall = 172.dp
internal val TubeShape = RoundedCornerShape(26.dp)
private val TubeCell = RoundedCornerShape(30.dp)

/** ما يملؤه أكثرها كروتاً: يبقى فوقه مكان العدد */
private const val Fullest = 0.62f

/** عمود زجاج لكل باقة، أربعة في كل صف: عدد كروتها في أعلاه، وامتلاؤه بقدرها، واسمها وسعرها تحته */
@Composable
internal fun PackLevels(list: List<Category>, tones: List<Rich>, selected: Long?, currency: String, onPick: (Long?) -> Unit) {
    val c = Theme.c
    val most = list.maxOf { it.available }.coerceAtLeast(1)
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val each = 4.coerceAtMost(list.size)
    list.withIndex().chunked(each).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            row.forEach { (i, p) ->
                val on = p.id == selected
                Column(Modifier.weight(1f).clip(TubeCell).pressable { onPick(if (on) null else p.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(TubeTall).glass(TubeShape).clip(TubeShape).then(if (on) Modifier.border(2.5.dp, c.primaryDeep, TubeShape) else Modifier), contentAlignment = Alignment.TopCenter) {
                        val ramp = tones[i % tones.size].ramp
                        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                            if (p.available <= 0) return@Canvas
                            val h = (size.height * Fullest * p.available / most).coerceAtLeast(16.dp.toPx()) * rise.value
                            val at = Offset(0f, size.height - h)
                            drawRoundRect(Brush.verticalGradient(ramp, at.y, size.height), at, Size(size.width, h), CornerRadius(minOf(22.dp.toPx(), h / 2)))
                        }
                        FitText(Fmt.int(p.available), Theme.t.number.copy(fontSize = 28.sp, lineHeight = 38.sp), c.text, Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        p.name, style = Theme.t.title.copy(fontSize = 19.sp, lineHeight = 28.sp), color = if (on) c.primary else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 19.sp), modifier = Modifier.padding(horizontal = 3.dp),
                    )
                    Text("${Fmt.amount(p.price)} $currency", style = Theme.t.label, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
            repeat(each - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

private val LineShape = RoundedCornerShape(18.dp)

/** عدد الكروت المتاحة كلها، وتحته صف لكل باقة: اسمها وشريط بقدر كروتها وعددها وسعرها. [counts] أعداد الكروت إن وصلت */
@Composable
internal fun PackBars(list: List<Category>, counts: CardCounts?, selected: Long?, currency: String, onPick: (Long?) -> Unit) {
    val c = Theme.c
    val most = list.maxOf { it.available }.coerceAtLeast(1)
    val one = list.firstOrNull { it.id == selected }
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Glass(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), padding = PaddingValues(start = 11.dp, end = 11.dp, top = 13.dp, bottom = 9.dp)) {
        Column(Modifier.padding(horizontal = 10.dp)) {
            Text("كروت متاحة", style = Theme.t.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = c.textDim, maxLines = 1)
            Row {
                FitText(Fmt.int(one?.available ?: counts?.let { it.available ?: it.new } ?: list.sumOf { it.available }), Theme.t.hero.copy(fontSize = 72.sp, lineHeight = 82.sp), c.text, Modifier.weight(1f).alignByBaseline())
                // المتاح والنشط والمباع كما في الرئيسية، بلا المنتهي. وعند اختيار باقة تصل أعدادها وحدها بعد لحظة
                val all = counts?.let { (it.available ?: it.new) + it.sold + it.active } ?: 0
                if (all > 0) {
                    Spacer(Modifier.width(12.dp))
                    Text("من ${ofCards(all)}", style = Theme.t.body, color = c.textDim, maxLines = 1, modifier = Modifier.alignByBaseline())
                }
            }
        }
        val full = c.skin.pulse
        list.forEach { p ->
            val on = p.id == selected
            Box(Modifier.padding(horizontal = 10.dp).fillMaxWidth().height(1.dp).background(c.stroke))
            Row(
                Modifier.padding(vertical = 2.dp).fillMaxWidth().clip(LineShape)
                    .then(if (on) Modifier.background(c.soft(if (c.dark) 0.24f else 0.16f)).border(1.5.dp, c.primary, LineShape) else Modifier)
                    .pressable { onPick(if (on) null else p.id) }.heightIn(min = 40.dp).padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    p.name, style = Theme.t.title.copy(fontSize = 19.sp, lineHeight = 28.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 19.sp), modifier = Modifier.weight(0.72f),
                )
                Spacer(Modifier.width(8.dp))
                Canvas(Modifier.weight(1f).height(9.dp)) {
                    val round = CornerRadius(size.height / 2)
                    drawRoundRect(c.track, cornerRadius = round)
                    val w = (size.width * p.available / most).coerceAtLeast(size.height) * rise.value
                    // من اليمين
                    if (p.available > 0) drawRoundRect(Brush.horizontalGradient(listOf(full.deep, full.from), size.width - w, size.width), Offset(size.width - w, 0f), Size(w, size.height), round)
                }
                Text(Fmt.int(p.available), style = Theme.t.bodyStrong, color = c.text, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 12.dp).widthIn(min = 30.dp))
                Text(
                    "${Fmt.amount(p.price)} $currency", style = Theme.t.title.copy(fontSize = 18.sp, lineHeight = 26.sp), color = c.text, maxLines = 1, softWrap = false,
                    modifier = Modifier.padding(start = 10.dp).widthIn(min = 54.dp),
                )
            }
        }
    }
}

/** «236 كرتاً» كما يتبع عدده */
internal fun ofCards(n: Int) = when {
    n == 1 -> "كرت واحد"
    n == 2 -> "كرتين"
    n % 100 in 3..10 -> "${Fmt.int(n)} كروت"
    n % 100 in 11..99 -> "${Fmt.int(n)} كرتاً"
    else -> "${Fmt.int(n)} كرت"
}
