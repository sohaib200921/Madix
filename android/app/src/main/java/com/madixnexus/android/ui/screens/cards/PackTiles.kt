package com.madixnexus.android.ui.screens.cards

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.madixnexus.android.R
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.Category
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.RichCard
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Pile
import com.madixnexus.android.ui.theme.Rich
import com.madixnexus.android.ui.theme.Theme

private val TileHeight = 140.dp
private val Corner = 28.dp

/** ما يظهر من الباقات قبل «كل الباقات» */
private const val Shown = 4

/** الباقات بطاقات ملوّنة من الأغلى إلى الأرخص بترتيب [pile]؛ والضغط على واحدة يعرض كروتها وحدها */
@Composable
internal fun PackTiles(all: List<Category>, tones: List<Rich>, pile: Pile, selected: Long?, currency: String, onPick: (Long?) -> Unit) {
    val list = remember(all) { all.sortedByDescending { it.price } }
    var open by rememberSaveable { mutableStateOf(false) }
    val shown = if (open || list.indexOfFirst { it.id == selected } >= Shown) list else list.take(Shown)
    Column(Modifier.padding(top = 2.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (pile == Pile.Wallet) PackWallet(shown, tones, selected, currency, onPick) else shown.withIndex().chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (i, p) ->
                    val on = p.id == selected
                    PackTile(p, tones[i % tones.size], on, currency, Modifier.weight(1f)) { onPick(if (on) null else p.id) }
                }
                if (pair.size == 1 && shown.size > 1) Spacer(Modifier.weight(1f))
            }
        }
        if (shown.size < list.size) Button("كل الباقات (${Fmt.int(list.size)})", { open = true }, Modifier.fillMaxWidth(), icon = Lucide.ChevronDown, tone = Tone.Neutral, height = 46.dp)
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
    Column(Modifier.padding(top = 2.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { repeat(2) { Skeleton(Modifier.weight(1f), height = TileHeight, shape = RoundedCornerShape(Corner)) } } }
    }
}
