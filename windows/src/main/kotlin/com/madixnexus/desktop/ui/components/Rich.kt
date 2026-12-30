package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.data.with
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.gfx.BitmapShader
import com.madixnexus.desktop.gfx.Matrix
import com.madixnexus.desktop.gfx.Shader
import com.madixnexus.desktop.gfx.compose
import com.madixnexus.desktop.gfx.createBitmap
import com.madixnexus.desktop.ui.theme.LocalPalette
import com.madixnexus.desktop.ui.theme.Rich
import com.madixnexus.desktop.ui.theme.Silk
import com.madixnexus.desktop.ui.theme.Weave
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.add

/** بطاقة بارزة بتدرّجها وضوئها، وكل ما بداخلها بألوان تُقرأ فوقها ([Rich.palette]) */
@Composable
fun RichCard(
    rich: Rich,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    corner: Dp = 28.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val press = remember { MutableInteractionSource() }
    val shape: Shape = RoundedCornerShape(corner)
    CompositionLocalProvider(LocalPalette provides rich.palette) {
        Column(
            modifier
                .then(if (onClick != null) Modifier.sinks(press) else Modifier)
                .glass(shape)
                .clip(shape)
                .rich(rich, corner)
                .then(if (onClick != null) Modifier.tap(press, onClick = onClick) else Modifier)
                .padding(padding),
        ) {
            val column = this
            CompositionLocalProvider(LocalOnGlass provides true) { column.content() }
        }
    }
}

private fun Modifier.rich(r: Rich, corner: Dp): Modifier = drawWithCache {
    val painter = RichPainter(r)
    onDrawBehind { painter.draw(this, size) }
}.rim(r.rim, corner)

/** خط رفيع تدور عليه [colors] حول بطاقة زاويتها [corner] */
internal fun Modifier.rim(colors: List<Color>, corner: Dp): Modifier = if (colors.size < 2) this else drawWithCache {
    val line = 1.5.dp.toPx()
    val ink = Brush.sweepGradient(colors + colors.first(), Offset(size.width / 2, size.height / 2))
    onDrawBehind { drawRoundRect(ink, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), CornerRadius(corner.toPx() - line / 2), style = Stroke(line)) }
}

/** تدرّج مائل من أعلى إلى أسفل، وضوء من الزاوية العليا اليمنى وآخر من السفلى اليسرى، ولمعة مائلة، وحبيبات خفيفة */
internal class RichPainter(private val r: Rich) {
    private var made = Size.Unspecified
    private var layers = emptyList<Brush>()

    private fun light(color: Color, at: Offset, reach: Float) =
        Brush.radialGradient(0f to color, 0.2f to color.copy(alpha = color.alpha * 0.52f), 0.5f to color.copy(alpha = color.alpha * 0.2f), 1f to color.copy(alpha = 0f), center = at, radius = reach)

    private fun layers(w: Float, h: Float) = buildList {
        // ميل 165 درجة كما في التصميم
        val lean = h * 0.268f
        add(r.silk?.let { silk(it, w, h) } ?: Brush.linearGradient(r.ramp, Offset(w / 2 - lean / 2, 0f), Offset(w / 2 + lean / 2, h)))
        if (r.glow.alpha > 0f) add(light(r.glow, Offset(w, -h * 0.06f), maxOf(w * 0.66f, h * 0.78f)))
        if (r.spill.alpha > 0f) add(light(r.spill, Offset(0f, h), maxOf(w * 0.62f, h * 0.72f)))
        if (r.sheen > 0f) add(sheen(w, h, r.sheen))
    }

    /** الحرير يملأ البطاقة من وسطه */
    private fun silk(silk: Silk, w: Float, h: Float): Brush {
        val sheet = silk.sheet
        val scale = maxOf(w / sheet.width, h / sheet.height)
        val place = Matrix().apply {
            setScale(scale, scale)
            postTranslate((w - sheet.width * scale) / 2, (h - sheet.height * scale) / 2)
        }
        return ShaderBrush(BitmapShader(sheet.bitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(place) }.compose())
    }

    /** لمعتان بزاوية 118 درجة: عند الطرف الأيسر، وفي الوسط أخف منها */
    private fun sheen(w: Float, h: Float, power: Float): Brush {
        val dx = 0.883f
        val dy = 0.469f
        val half = (w * dx + h * dy) / 2
        val clear = Color.White.copy(alpha = 0f)
        return Brush.linearGradient(
            0f to Color.White.copy(alpha = power), 0.32f to clear, 0.5f to Color.White.copy(alpha = power * 0.68f), 0.68f to clear,
            start = Offset(w / 2 - dx * half, h / 2 - dy * half), end = Offset(w / 2 + dx * half, h / 2 + dy * half),
        )
    }

    /** يملأ مقاس [size]، أو [shape] منه وحده بإحداثياته */
    fun draw(scope: DrawScope, size: Size, shape: Path? = null) = with(scope) {
        if (size != made) {
            made = size
            layers = layers(size.width, size.height)
        }
        fun fill(brush: Brush, alpha: Float = 1f) = if (shape == null) drawRect(brush, size = size, alpha = alpha) else drawPath(shape, brush, alpha = alpha)
        layers.forEach { fill(it) }
        if (r.grain > 0f) fill(Grain, r.grain)
    }
}

internal fun Weave.bitmap(): Bitmap = Bitmap.createBitmap(dots, width, height, Bitmap.Config.ARGB_8888)

/** حبيبات بيضاء وسوداء دقيقة تكسر نعومة التدرّج، تتكرر فلا يظهر لها حد */
internal val GrainTile: Bitmap by lazy {
    val side = 192
    val random = Random(7)
    val dots = IntArray(side * side) {
        val v = random.nextInt(-90, 91)
        if (v >= 0) (v shl 24) or 0xFFFFFF else (-v shl 24)
    }
    Bitmap.createBitmap(dots, side, side, Bitmap.Config.ARGB_8888)
}

private val Grain: ShaderBrush by lazy { ShaderBrush(BitmapShader(GrainTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).compose()) }
