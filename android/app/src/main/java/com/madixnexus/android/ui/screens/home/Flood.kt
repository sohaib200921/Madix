package com.madixnexus.android.ui.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.components.RichPainter
import com.madixnexus.android.ui.theme.Rich

// ---------------------------------------------------------------------
// الرأس الملوّن: يمتد من أعلى الشاشة إلى ما بعد بطاقة المتصلين، ويمرّ مع القائمة ثم يبقى منه شريط الرأس
// ---------------------------------------------------------------------

/** البطاقة التي ينتهي الرأس بعدها، في مكانها أو هيكلها قبل أن تصل البيانات */
internal const val FloodEnd = "pulse"

private val Corner = 42.dp
private val BarCorner = 26.dp

/** ما يذوب من الصفحة تحت شريط الرأس */
private val BarFade = 14.dp

/** المسافة التي يتحول فيها أسفل شريط الرأس من ذوبان إلى حافة مدوّرة */
private val BarTurn = 64.dp

@Stable
internal class Flood(private val list: LazyListState, rich: Rich) {
    private val painter = RichPainter(rich)
    private val shape = Path()

    /** ارتفاعه كله، كما كان وأول القائمة ظاهر */
    private var full = 0f

    /** آخره من أعلى الشاشة، بعد البطاقة بقدر [below]. ولا شيء إن سُحبت البطاقة كلها إلى أعلى */
    private fun end(below: Float, screen: Float): Float? {
        val info = list.layoutInfo
        val rows = info.visibleItemsInfo
        val first = rows.firstOrNull() ?: return null
        val last = rows.firstOrNull { it.key == FloodEnd }
        val end = when {
            last != null -> (last.offset + last.size - info.viewportStartOffset) + below
            // البطاقة تحت الشاشة بعد (هاتف بالعرض وفوقها غيرها)
            first.index == 0 -> screen + below
            else -> return null
        }
        if (first.index == 0) full = end - (first.offset - info.viewportStartOffset) + info.beforeContentPadding
        return end
    }

    private fun DrawScope.fill(height: Float, corner: Float, size: Size) {
        val round = CornerRadius(corner)
        shape.rewind()
        shape.addRoundRect(RoundRect(0f, -1f, size.width, height, bottomLeftCornerRadius = round, bottomRightCornerRadius = round))
        painter.draw(this, size, shape)
    }

    fun DrawScope.body(below: Dp) {
        val end = end(below.toPx(), size.height) ?: return
        val tall = maxOf(full, end)
        translate(top = end - tall) { fill(tall, Corner.toPx(), Size(size.width, tall)) }
    }

    /** ما يبقى منه خلف الرأس بارتفاع [bar] حين تُسحب الصفحة تحته */
    fun DrawScope.bar(bar: Float, below: Dp, screen: Float) {
        val end = end(below.toPx(), screen) ?: 0f
        val on = ((end - bar) / BarTurn.toPx()).coerceIn(0f, 1f)
        val fade = BarFade.toPx() * on
        fill(bar + fade, BarCorner.toPx() * (1 - on), Size(size.width, maxOf(full, bar)))
        if (fade > 0f) drawRect(Brush.verticalGradient(0f to Color.Black, 1f to Color.Black.copy(alpha = 1 - on), startY = bar, endY = bar + fade), blendMode = BlendMode.DstIn)
    }
}

@Composable
internal fun rememberFlood(list: LazyListState, rich: Rich): Flood = remember(list, rich) { Flood(list, rich) }

/** الرأس خلف صفوف القائمة، وآخره بعد البطاقة بقدر [below] */
internal fun Modifier.flood(flood: Flood, below: Dp): Modifier = drawBehind { with(flood) { body(below) } }

/** شريط الرأس فوق الصفحة، بقدر ما سُحبت ([strength]) */
@Composable
internal fun FloodBar(flood: Flood, height: Dp, below: Dp, screen: Dp, strength: () -> Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height + BarFade)
            .graphicsLayer {
                alpha = strength()
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawBehind { with(flood) { bar(height.toPx(), below, screen.toPx()) } },
    )
}
