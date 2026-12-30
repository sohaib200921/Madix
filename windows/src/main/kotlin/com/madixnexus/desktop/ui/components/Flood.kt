package com.madixnexus.desktop.ui.components

import com.madixnexus.desktop.gfx.ComposeShader
import com.madixnexus.desktop.gfx.LinearGradient
import com.madixnexus.desktop.gfx.PorterDuff
import com.madixnexus.desktop.gfx.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import com.madixnexus.desktop.gfx.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import com.madixnexus.desktop.gfx.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.LocalStill
import com.madixnexus.desktop.ui.theme.LocalPalette
import com.madixnexus.desktop.ui.theme.Mist
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Rich
import com.madixnexus.desktop.ui.theme.Theme
import kotlin.math.roundToInt

/** رأس صفحة كرأس الرئيسية: ما عليه بألوان [rich] فوق الصفحة الملوّنة [page]، وما بعد العنصر [end] على ورقة تصعد فوقها */
@Immutable
internal class Crown(val rich: Rich, val page: Mist, val end: Any)

/** بألوان الرأس الملوّن إن كان للصفحة رأس كهذا */
@Composable
internal fun OnHead(rich: Rich?, content: @Composable () -> Unit) {
    if (rich == null) content() else CompositionLocalProvider(LocalPalette provides rich.palette, LocalOnGlass provides true) { content() }
}

/** ساعة الهاتف وأيقوناته بيضاء ما دامت هذه الصفحة معروضة */
@Composable
internal fun DeepTop() {
    if (LocalStill.current) return
    val looks = LocalApp.current.looks
    DisposableEffect(looks) {
        looks.head(true)
        onDispose { looks.head(false) }
    }
}

/** ما يبقى لمقبض الورقة فوق أول ما فيها */
internal val SheetTop = 10.dp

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

// ---------------------------------------------------------------------
// الورقة: تصعد فوق صفحة ملوّنة ثابتة، وتقف حافتها المدوّرة تحت الرأس ومحتواها يمرّ داخلها
// ---------------------------------------------------------------------

private val SheetCorner = 38.dp

/** ما قبل وقوفها تحت الرأس، يتحول فيه أسفله من ذوبان إلى حافتها */
private val SheetTurn = 30.dp

@Stable
internal class RisingSheet(private val list: LazyListState, private val after: Any) {
    private val edge = Path()

    /** أولها من أعلى الشاشة: بعد العنصر [after]. وتحت الشاشة ما دام لم يظهر بعد */
    private fun top(screen: Float): Float {
        val info = list.layoutInfo
        val rows = info.visibleItemsInfo
        val first = rows.firstOrNull() ?: return screen
        val last = rows.firstOrNull { it.key == after }
        return when {
            last != null -> (last.offset + last.size - info.viewportStartOffset).toFloat()
            first.index == 0 -> screen
            else -> -screen
        }
    }

    /** حافتها العليا كما تُرسم وهي عند [y] */
    private fun DrawScope.edge(y: Float) {
        val r = SheetCorner.toPx()
        edge.rewind()
        edge.moveTo(0f, y + r)
        edge.arcTo(Rect(0f, y, 2 * r, y + 2 * r), 180f, 90f, false)
        edge.lineTo(size.width - r, y)
        edge.arcTo(Rect(size.width - 2 * r, y, size.width, y + 2 * r), 270f, 90f, false)
    }

    /** جسمها خلف صفوف القائمة: لونها من أعلاها إلى لون الصفحة في أسفل الشاشة، ومقبضها. [bar] أسفل الرأس */
    fun DrawScope.body(bar: Float, c: Palette) {
        val at = top(size.height)
        val y = at.coerceAtLeast(bar)
        if (y >= size.height) return
        edge(y)
        val line = c.skin.solid?.line ?: Color.Transparent
        val fill = Path().apply {
            addPath(edge)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(c.raised, c.bg), y, size.height * 0.94f))
        if (line.alpha > 0f) drawPath(edge, line, style = Stroke(1.2.dp.toPx()))
        val grip = Size(42.dp.toPx(), 4.dp.toPx())
        drawRoundRect(c.text.copy(alpha = 0.22f), Offset((size.width - grip.width) / 2, at + 10.dp.toPx()), grip, CornerRadius(grip.height / 2))
    }

    /** ما فوق حافتها: الصفحة الملوّنة [ice] تغطي ما مرّ تحت الرأس، بذوبان ما دامت بعيدة ثم على قدّ حافتها */
    fun DrawScope.bar(bar: Float, ice: Ice?, plain: Color, c: Palette, strength: Float) {
        if (strength <= 0f) return
        val y = top(size.height).coerceAtLeast(bar)
        val near = ((bar + SheetTurn.toPx() - y) / SheetTurn.toPx()).coerceIn(0f, 1f)
        val whole = bar + SheetCorner.toPx() * near
        val end = whole + BarFade.toPx()
        edge(y)
        val above = Path().apply {
            addPath(edge)
            lineTo(size.width, 0f)
            lineTo(0f, 0f)
            close()
        }
        clipRect(bottom = end) {
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawPath(
                    above.asAndroidPath(),
                    paint {
                        val ink = (if (ice == null) plain else Color.Black).toArgb()
                        val mask = LinearGradient(0f, whole, 0f, end, ink, ink and 0xFFFFFF, Shader.TileMode.CLAMP)
                        shader = if (ice == null) mask else ComposeShader(mask, ice.clearAt(Offset.Zero), PorterDuff.Mode.SRC_IN)
                        alpha = (strength * 255).roundToInt()
                    },
                )
            }
        }
        val line = c.skin.solid?.line ?: Color.Transparent
        if (near > 0f && line.alpha > 0f) drawPath(edge, line.copy(alpha = line.alpha * near * strength), style = Stroke(1.2.dp.toPx()))
    }
}

@Composable
internal fun rememberSheet(list: LazyListState, after: Any = FloodEnd): RisingSheet = remember(list, after) { RisingSheet(list, after) }

/** الورقة خلف صفوف القائمة، و[bar] أسفل الرأس */
@Composable
internal fun Modifier.sheet(sheet: RisingSheet, bar: Dp): Modifier {
    val c = Theme.c
    return drawBehind { with(sheet) { body(bar.toPx(), c) } }
}

/** الصفحة الملوّنة فوق ما يمرّ تحت الرأس حتى حافة الورقة */
@Composable
internal fun SheetBar(sheet: RisingSheet, bar: Dp, plain: Color, strength: () -> Float) {
    val scene = LocalScene.current
    val c = Theme.c
    Box(Modifier.fillMaxSize().drawBehind { with(sheet) { bar(bar.toPx(), scene?.ice, plain, c, strength()) } })
}
