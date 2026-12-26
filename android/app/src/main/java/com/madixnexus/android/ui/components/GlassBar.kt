package com.madixnexus.android.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.madixnexus.android.ui.theme.LocalPalette
import com.madixnexus.android.ui.theme.Palette
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** قاع الشريط: نصف قطره، والانحناءة التي تنزل إليه، ومركزه فوق حافة الشريط العليا */
val BasinRadius = 40.dp
private val BasinFillet = 26.dp
val BasinRise = 4.dp

/** كبسولة حُفر في وسط أعلاها قاع دائري على قدّ الزر الذي يطفو فوقه */
object BasinShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val w = size.width
        val h = size.height
        val cap = h / 2
        val c = w / 2
        val r = BasinRadius.toPx()
        val f = BasinFillet.toPx()
        val cy = -BasinRise.toPx()
        // الانحناءة تلامس حافة الشريط من فوقها ودائرة القاع من طرفها
        val dx = sqrt((r + f) * (r + f) - (f - cy) * (f - cy))
        val lean = Math.toDegrees(atan2(cy - f, dx).toDouble()).toFloat()
        fun ring(x: Float, y: Float, radius: Float) = Rect(Offset(x, y), radius)
        Outline.Generic(
            Path().apply {
                moveTo(cap, 0f)
                lineTo(c - dx, 0f)
                arcTo(ring(c - dx, f, f), -90f, lean + 90f, false)
                arcTo(ring(c, cy, r), 180f + lean, -(180f + 2 * lean), false)
                arcTo(ring(c + dx, f, f), 180f - lean, lean + 90f, false)
                lineTo(w - cap, 0f)
                arcTo(ring(w - cap, cap, cap), -90f, 180f, false)
                lineTo(cap, h)
                arcTo(ring(cap, cap, cap), 90f, 180f, false)
                close()
            },
        )
    }
}

/**
 * الصفحة التي يطفو الشريط فوقها، مسجّلةً كما رُسمت ليراها من ورائه مموّهة وهي تتمرّر.
 * من أندرويد 12: التمويه الحي غير متاح قبله، والشريط هناك زجاج على الخلفية وحدها.
 */
@Stable
class Behind internal constructor(internal val layer: GraphicsLayer) {
    internal var place: LayoutCoordinates? = null

    /** أندرويد 12 لا يعيد تمويه ما تحرّك تحت الزجاج من تلقاء نفسه: يُعاد رسمه مع كل تمرير */
    internal var moved by mutableIntStateOf(0)

    internal val scroll = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (consumed != Offset.Zero) moved++
            return Offset.Zero
        }
    }
}

@Composable
fun rememberBehind(): Behind? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { Behind(layer) }
}

/** ما في هذا المكان يُرى من خلف [barGlass] */
fun Modifier.seenThrough(behind: Behind?): Modifier = if (behind == null) this else
    (if (Build.VERSION.SDK_INT == Build.VERSION_CODES.S) nestedScroll(behind.scroll) else this)
        .onPlaced { behind.place = it }
        .drawWithContent {
            behind.layer.record { this@drawWithContent.drawContent() }
            drawLayer(behind.layer)
        }

/** الشريط السفلي بشكل [BasinShape]: زجاج، أو مصمت في التصميم المصمت؛ [show] وضوح الصفحة من خلف زجاجه، صفر حين تُفتح الاختصارات */
fun Modifier.barGlass(behind: Behind?, show: () -> Float): Modifier = this then BarElement(behind, show)

private data class BarElement(val behind: Behind?, val show: () -> Float) : ModifierNodeElement<BarNode>() {
    override fun create() = BarNode(behind, show)
    override fun update(node: BarNode) {
        node.behind = behind
        node.show = show
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "barGlass"
    }
}

private class BarNode(var behind: Behind?, var show: () -> Float) :
    Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode, CompositionLocalConsumerModifierNode {
    private var onIce = Offset.Zero
    private var onPage = Offset.Zero
    private var context: GraphicsContext? = null
    private var pane: GraphicsLayer? = null
    private var effectFor: Any? = null
    private var path: Path? = null
    private var chrome: Bitmap? = null
    private var chromeFor: Any? = null

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        fun over(ground: LayoutCoordinates?) = ground?.takeIf { it.isAttached }?.localPositionOf(coordinates, Offset.Zero) ?: Offset.Zero
        val ice = over(currentValueOf(LocalScene)?.place)
        val page = over(behind?.place)
        if (ice != onIce || page != onPage) {
            onIce = ice
            onPage = page
            invalidateDraw()
        }
    }

    override fun onDetach() {
        pane?.let { context?.releaseGraphicsLayer(it) }
        pane = null
        context = null
        effectFor = null
    }

    override fun ContentDrawScope.draw() {
        val palette = currentValueOf(LocalPalette)
        val ice = currentValueOf(LocalScene)?.ice
        val key = listOf(size, density, palette.black, palette.skin)
        if (key != chromeFor) {
            path = (BasinShape.createOutline(size, layoutDirection, this) as Outline.Generic).path
            chrome = drawChrome(path!!.asAndroidPath(), size, density, palette)
            chromeFor = key
        }
        val shape = path!!
        val m = Margin.toPx()
        // الشريط المصمت لا يُرى ما خلفه: طلاؤه وحده
        if (palette.skin.solid != null) {
            drawIntoCanvas { canvas -> chrome?.let { canvas.nativeCanvas.drawBitmap(it, -m, -m, null) } }
            return drawContent()
        }
        val page = behind
        clipPath(shape) {
            // بلا صفحة مسجّلة: الخلفية المموّهة وحدها، وما تحت الشريط لا يبين
            drawIntoCanvas {
                it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint { if (ice != null) shader = ice.hazeAt(onIce) else color = palette.raised.toArgb() })
            }
            if (page != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) this@draw.through(page, ice, palette)
        }
        drawIntoCanvas { canvas -> chrome?.let { canvas.nativeCanvas.drawBitmap(it, -m, -m, null) } }
        drawContent()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun ContentDrawScope.through(page: Behind, ice: Ice?, palette: Palette) {
        val clear = show().coerceIn(0f, 1f) * 0.72f
        if (clear <= 0f) return
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.S) page.moved
        val layer = pane ?: requireGraphicsContext().let { g ->
            context = g
            g.createGraphicsLayer().also { pane = it }
        }
        val key = size to density
        if (key != effectFor || Build.VERSION.SDK_INT == Build.VERSION_CODES.S) {
            val r = blurRadius(6 * density)
            val blur = RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) BarLens.after(blur, size, density) else blur
            layer.renderEffect = effect.asComposeRenderEffect()
            effectFor = key
        }
        layer.record(size = IntSize(ceil(size.width).toInt(), ceil(size.height).toInt())) {
            drawIntoCanvas {
                it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint { if (ice != null) shader = ice.clearAt(onIce) else color = palette.bg.toArgb() })
            }
            translate(-onPage.x, -onPage.y) { drawLayer(page.layer) }
        }
        layer.alpha = clear
        drawLayer(layer)
    }

    private companion object {
        /** ما يمتد إليه الظل خارج الشريط */
        val Margin = 56.dp

        /** طلاء الشريط كله صورة واحدة تُرسم مرة لكل مقاس ووضع: الظل واللمعة والحد وضوء القاع */
        fun drawChrome(shape: android.graphics.Path, size: Size, dp: Float, palette: Palette): Bitmap {
            val m = 56 * dp
            val w = size.width
            val h = size.height
            val dark = palette.dark
            val solid = palette.skin.solid
            val bitmap = createBitmap((w + 2 * m).roundToInt(), (h + 2 * m).roundToInt())
            val canvas = Canvas(bitmap)
            canvas.translate(m, m)
            fun brush() = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
            fun white(a: Float) = Color.White.copy(alpha = a).toArgb()
            // الظل تحته، ولا يُرى داخله
            canvas.save()
            canvas.translate(0f, 15 * dp)
            canvas.drawPath(shape, brush().apply { color = (if (solid != null) solid.shade.copy(alpha = solid.shadeAlpha * 0.9f) else if (dark) Color.Black.copy(alpha = 0.6f) else (palette.skin.glass?.shade ?: Color(0xFF062869)).copy(alpha = 0.40f)).toArgb(); maskFilter = BlurMaskFilter(blurRadius(11 * dp), BlurMaskFilter.Blur.NORMAL) })
            canvas.restore()
            canvas.drawPath(shape, brush().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
            canvas.save()
            canvas.clipPath(shape)
            if (solid != null) canvas.drawPath(shape, brush().apply { color = solid.bar.toArgb() })
            else {
                val fill = if (dark) intArrayOf(white(0.15f), white(0.07f), white(0.11f)) else intArrayOf(white(0.58f), white(0.36f), white(0.46f))
                canvas.drawPath(shape, brush().apply { shader = LinearGradient(0f, 0f, 0f, h, fill, floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP) })
                // وهج أبيض من داخل الحافة
                canvas.drawPath(shape, brush().apply { style = Paint.Style.STROKE; strokeWidth = 10 * dp; color = white(if (dark) 0.10f else 0.55f); maskFilter = BlurMaskFilter(blurRadius(4 * dp), BlurMaskFilter.Blur.NORMAL) })
            }
            // ضوء الزر على القاع
            canvas.save()
            canvas.translate(w / 2, 40 * dp)
            canvas.scale(46 * dp, 22 * dp)
            canvas.drawCircle(
                0f, 0f, 1f,
                brush().apply {
                    shader = RadialGradient(
                        0f, 0f, 1f,
                        palette.skin.orb.run { intArrayOf(pool.copy(alpha = if (solid != null) 0.34f else 0.62f).toArgb(), spill.copy(alpha = 0.22f).toArgb(), spill.copy(alpha = 0f).toArgb()) },
                        floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
                    )
                },
            )
            canvas.restore()
            if (solid != null) {
                if (solid.line.alpha > 0f) canvas.drawPath(shape, brush().apply { style = Paint.Style.STROKE; strokeWidth = 2.2f * dp; color = solid.line.toArgb() })
                canvas.restore()
                return bitmap
            }
            val rim = if (dark) intArrayOf(white(0.50f), white(0.24f), white(0.14f), white(0.38f)) else intArrayOf(white(1f), white(0.72f), white(0.45f), white(1f))
            canvas.drawPath(shape, brush().apply { style = Paint.Style.STROKE; strokeWidth = 2.6f * dp; shader = LinearGradient(0f, 0f, w, h, rim, floatArrayOf(0f, 0.34f, 0.62f, 1f), Shader.TileMode.CLAMP) })
            canvas.restore()
            return bitmap
        }
    }
}

/** انثناء ما خلف الشريط عند حافته، وعند حافة القاع كذلك */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object BarLens {
    fun after(blur: RenderEffect, size: Size, dp: Float): RenderEffect {
        val lens = RuntimeShader(
            """
            uniform shader page;
            uniform float2 size;
            uniform float3 basin;
            uniform float bezel;
            uniform float bend;

            half4 main(float2 p) {
                float r = size.y * 0.5;
                float2 c = p - size * 0.5;
                float2 a = float2(sign(c.x) * max(abs(c.x) - (size.x * 0.5 - r), 0.0), c.y);
                float l = max(length(a), 0.001);
                float d = r - l;
                float2 n = a / l;
                float2 v = basin.xy - p;
                float m = max(length(v), 0.001);
                if (m - basin.z < d) {
                    d = m - basin.z;
                    n = v / m;
                }
                float t = clamp(1.0 - d / bezel, 0.0, 1.0);
                float k = 1.0 - sqrt(max(0.0, 1.0 - t * t));
                return page.eval(p - n * k * bend);
            }
            """,
        )
        lens.setFloatUniform("size", size.width, size.height)
        lens.setFloatUniform("basin", size.width / 2, -BasinRise.value * dp, BasinRadius.value * dp)
        lens.setFloatUniform("bezel", 24 * dp)
        lens.setFloatUniform("bend", 35 * dp)
        return RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(lens, "page"), blur)
    }
}
