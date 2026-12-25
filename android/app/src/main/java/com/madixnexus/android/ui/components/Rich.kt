package com.madixnexus.android.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.theme.LocalPalette
import com.madixnexus.android.ui.theme.Rich
import kotlin.random.Random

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
                .rich(rich)
                .then(if (onClick != null) Modifier.tap(press, onClick = onClick) else Modifier)
                .padding(padding),
        ) {
            val column = this
            CompositionLocalProvider(LocalOnGlass provides true) { column.content() }
        }
    }
}

/** تدرّج مائل من أعلى إلى أسفل، وضوء من الزاوية العليا اليمنى وآخر من السفلى اليسرى، وحبيبات خفيفة */
private fun Modifier.rich(r: Rich): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    // ميل 165 درجة كما في التصميم
    val lean = h * 0.268f
    val ramp = Brush.linearGradient(r.ramp, Offset(w / 2 - lean / 2, 0f), Offset(w / 2 + lean / 2, h))
    fun light(color: Color, at: Offset, reach: Float) =
        Brush.radialGradient(0f to color, 0.2f to color.copy(alpha = color.alpha * 0.52f), 0.5f to color.copy(alpha = color.alpha * 0.2f), 1f to color.copy(alpha = 0f), center = at, radius = reach)
    val glow = if (r.glow.alpha > 0f) light(r.glow, Offset(w, -h * 0.06f), maxOf(w * 0.66f, h * 0.78f)) else null
    val spill = if (r.spill.alpha > 0f) light(r.spill, Offset(0f, h), maxOf(w * 0.62f, h * 0.72f)) else null
    onDrawBehind {
        drawRect(ramp)
        glow?.let { drawRect(it) }
        spill?.let { drawRect(it) }
        if (r.grain > 0f) drawRect(Grain, alpha = r.grain)
    }
}

/** حبيبات بيضاء وسوداء دقيقة تكسر نعومة التدرّج، تتكرر فلا يظهر لها حد */
private val Grain: ShaderBrush by lazy {
    val side = 192
    val random = Random(7)
    val dots = IntArray(side * side) {
        val v = random.nextInt(-90, 91)
        if (v >= 0) (v shl 24) or 0xFFFFFF else (-v shl 24)
    }
    val tile = Bitmap.createBitmap(dots, side, side, Bitmap.Config.ARGB_8888)
    ShaderBrush(BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT))
}
