package com.madixnexus.android.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * سطر شرائح يتمرّر أفقياً وتبقى شريحته المختارة ظاهرة، كصفحة تُفتح وفلترها محدّد من الرئيسية.
 * يحرّك السطر وحده؛ أما bringIntoView فيحرّك القائمة العمودية أيضاً ويقطع تمرير المستخدم.
 */
@Stable
class ChipTrack internal constructor(val scroll: ScrollState, private val rtl: Boolean) {

    /** مكان كل شريحة من بداية السطر (اليمين في الواجهة العربية) */
    private val spots = HashMap<Any, IntRange>()
    private var shown = false

    /** [left] و[row] بالبكسل: حافة الشريحة اليسرى وعرض السطر كله */
    internal fun place(key: Any, left: Int, width: Int, row: Int) {
        val start = if (rtl) row - left - width else left
        spots[key] = start..start + width
    }

    /** [edge] ما يظهر من الشريحة المجاورة دلالةً على أن للسطر بقية */
    internal suspend fun show(key: Any, edge: Int) {
        val view = snapshotFlow { scroll.viewportSize }.first { it > 0 }
        val spot = spots[key] ?: return
        val target = when {
            spot.first - edge < scroll.value -> spot.first - edge
            spot.last + edge > scroll.value + view -> spot.last + edge - view
            else -> scroll.value
        }.coerceIn(0, scroll.maxValue)
        val still = !shown
        shown = true
        if (target != scroll.value) if (still) scroll.scrollTo(target) else scroll.animateScrollTo(target)
    }
}

/** [size] عدد الشرائح: قد تصل المختارة مع بيانات الخادم بعد ظهور السطر */
@Composable
fun rememberChipTrack(selected: Any, size: Int = 0): ChipTrack {
    val scroll = rememberScrollState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val track = remember(scroll, rtl) { ChipTrack(scroll, rtl) }
    val edge = with(LocalDensity.current) { 32.dp.roundToPx() }
    LaunchedEffect(track, selected, size) { track.show(selected, edge) }
    return track
}

/** سطر يُسحب جانبياً، وطرفه الذي له بقية يذوب بدل أن يُقطع بحد ظاهر */
fun Modifier.sideScroll(state: ScrollState): Modifier =
    melt({ state.value }, { if (state.maxValue == Int.MAX_VALUE) 0 else state.maxValue - state.value }).horizontalScroll(state)

/** مثله لسطر كسول (`LazyRow`) */
fun Modifier.sideMelt(state: LazyListState): Modifier = melt(
    { if (state.firstVisibleItemIndex > 0) Int.MAX_VALUE else state.firstVisibleItemScrollOffset },
    {
        val info = state.layoutInfo
        val last = info.visibleItemsInfo.lastOrNull()
        when {
            last == null -> 0
            last.index < info.totalItemsCount - 1 -> Int.MAX_VALUE
            else -> last.offset + last.size - info.viewportEndOffset
        }
    },
)

/** [before] و[after] ما بقي مخفياً قبل السطر وبعده بالبكسل. تزيد الطبقة عن السطر قليلاً: توهج الشريحة المختارة يخرج عن ارتفاعه */
private fun Modifier.melt(before: () -> Int, after: () -> Int): Modifier = drawWithContent {
    val edge = 28.dp.toPx()
    val start = (before() / edge).coerceIn(0f, 1f)
    val end = (after() / edge).coerceIn(0f, 1f)
    if (start == 0f && end == 0f) return@drawWithContent drawContent()
    val spill = 14.dp.toPx()
    val strip = Size(edge, size.height + 2 * spill)
    val (left, right) = if (layoutDirection == LayoutDirection.Rtl) end to start else start to end
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(0f, -spill, size.width, size.height + spill), Paint())
        drawContent()
        if (left > 0f) drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = left), Color.Transparent), 0f, edge), Offset(0f, -spill), strip, blendMode = BlendMode.DstOut)
        if (right > 0f) {
            val x = size.width - edge
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = right)), x, size.width), Offset(x, -spill), strip, blendMode = BlendMode.DstOut)
        }
        canvas.restore()
    }
}

/** يوضع أول المُعدِّلات على كل شريحة في سطر `sideScroll(track.scroll)` */
fun Modifier.chipSpot(track: ChipTrack, key: Any): Modifier = onPlaced { at ->
    at.parentLayoutCoordinates?.let { row -> track.place(key, at.positionInParent().x.roundToInt(), at.size.width, row.size.width) }
}
