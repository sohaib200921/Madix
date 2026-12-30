package com.madixnexus.desktop.gfx

import androidx.compose.ui.graphics.asComposeShader
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect as skiaComposeRenderEffect
import androidx.compose.ui.graphics.asSkiaPath
import org.jetbrains.skia.BlendMode
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Gradient
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.MaskFilter
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Shader as SkShader

/*
 * التدرّجات والضباب والعدسات فوق Skia بأسماء android.graphics نفسها: رسم الزجاج والخلفيات
 * واحد في تطبيق الهاتف وتطبيق ويندوز، سطراً بسطر.
 */

/** الانتشار الغاوسي لنصف قطر أندرويد */
private fun sigma(radius: Float) = if (radius > 0f) radius * 0.57735f + 0.5f else 0f

abstract class Shader {
    enum class TileMode(internal val sk: FilterTileMode) { CLAMP(FilterTileMode.CLAMP), REPEAT(FilterTileMode.REPEAT), MIRROR(FilterTileMode.MIRROR), DECAL(FilterTileMode.DECAL) }

    private var local: Matrix33? = null
    private var made: SkShader? = null

    protected abstract fun make(): SkShader

    fun setLocalMatrix(m: Matrix?) {
        if (local?.mat?.contentEquals(m?.m?.mat ?: floatArrayOf()) == true) return
        local = m?.m
        made = null
    }

    protected fun changed() { made = null }

    internal fun sk(): SkShader = made ?: (local?.let { make().makeWithLocalMatrix(it) } ?: make()).also { made = it }
}

/** لفرشاة Compose */
fun Shader.compose(): androidx.compose.ui.graphics.Shader = sk().asComposeShader()

private fun gradient(colors: IntArray, stops: FloatArray?, tile: Shader.TileMode) = Gradient(
    Gradient.Colors(Array(colors.size) { org.jetbrains.skia.Color4f(colors[it]) }, stops, tile.sk, null),
    // كما في أندرويد: الألوان تُمزج قبل ضربها بالشفافية
    Gradient.Interpolation(inPremul = Gradient.Interpolation.InPremul.NO),
)

class LinearGradient(private val x0: Float, private val y0: Float, private val x1: Float, private val y1: Float, private val colors: IntArray, private val stops: FloatArray?, private val tile: TileMode) : Shader() {
    constructor(x0: Float, y0: Float, x1: Float, y1: Float, from: Int, to: Int, tile: TileMode) : this(x0, y0, x1, y1, intArrayOf(from, to), null, tile)

    override fun make(): SkShader = SkShader.makeLinearGradient(x0, y0, x1, y1, gradient(colors, stops, tile))
}

class RadialGradient(private val x: Float, private val y: Float, private val r: Float, private val colors: IntArray, private val stops: FloatArray?, private val tile: TileMode) : Shader() {
    constructor(x: Float, y: Float, r: Float, from: Int, to: Int, tile: TileMode) : this(x, y, r, intArrayOf(from, to), null, tile)

    override fun make(): SkShader = SkShader.makeRadialGradient(x, y, r, gradient(colors, stops, tile))
}

class SweepGradient(private val x: Float, private val y: Float, private val colors: IntArray, private val stops: FloatArray?) : Shader() {
    override fun make(): SkShader = SkShader.makeSweepGradient(x, y, gradient(colors, stops, TileMode.CLAMP))
}

class BitmapShader(private val bitmap: Bitmap, private val tx: TileMode, private val ty: TileMode) : Shader() {
    override fun make(): SkShader = bitmap.image().makeShader(tx.sk, ty.sk, SamplingMode.LINEAR, null)
}

object PorterDuff {
    enum class Mode(internal val sk: BlendMode) { CLEAR(BlendMode.CLEAR), SRC_IN(BlendMode.SRC_IN), DST_IN(BlendMode.DST_IN), DST_OUT(BlendMode.DST_OUT), SRC_OVER(BlendMode.SRC_OVER) }
}

class PorterDuffXfermode(internal val mode: PorterDuff.Mode)

class ComposeShader(private val dst: Shader, private val src: Shader, private val mode: PorterDuff.Mode) : Shader() {
    override fun make(): SkShader = SkShader.makeBlend(mode.sk, dst.sk(), src.sk())
}

class BlurMaskFilter(radius: Float, @Suppress("UNUSED_PARAMETER") blur: Blur) {
    enum class Blur { NORMAL }

    internal val sk: MaskFilter = MaskFilter.makeBlur(FilterBlurMode.NORMAL, sigma(radius), true)
}

/** برنامج ظل بلغة SkSL (هي نفسها AGSL في أندرويد) */
class RuntimeShader(code: String) : Shader() {
    internal val builder = RuntimeShaderBuilder(RuntimeEffect.makeForShader(code))

    fun setInputShader(name: String, shader: Shader) { builder.child(name, shader.sk()); changed() }
    fun setFloatUniform(name: String, a: Float) { builder.uniform(name, a); changed() }
    fun setFloatUniform(name: String, a: Float, b: Float) { builder.uniform(name, a, b); changed() }
    fun setFloatUniform(name: String, a: Float, b: Float, c: Float) { builder.uniform(name, a, b, c); changed() }
    fun setFloatUniform(name: String, a: Float, b: Float, c: Float, d: Float) { builder.uniform(name, a, b, c, d); changed() }

    override fun make(): SkShader = builder.makeShader()
}

class RenderEffect private constructor(internal val sk: ImageFilter) {
    companion object {
        fun createBlurEffect(rx: Float, ry: Float, tile: Shader.TileMode) = RenderEffect(ImageFilter.makeBlur(sigma(rx), sigma(ry), tile.sk))
        fun createRuntimeShaderEffect(shader: RuntimeShader, input: String) = Lens(shader, input)
        fun createChainEffect(outer: Lens, inner: RenderEffect) = RenderEffect(ImageFilter.makeRuntimeShader(outer.shader.builder, outer.input, inner.sk))
    }

    class Lens internal constructor(internal val shader: RuntimeShader, internal val input: String)
}

fun RenderEffect.asComposeRenderEffect(): ComposeRenderEffect = sk.skiaComposeRenderEffect()

fun androidx.compose.ui.graphics.Path.asAndroidPath(): Path = Path(asSkiaPath())

val androidx.compose.ui.graphics.Canvas.nativeCanvas: Canvas get() = native()
