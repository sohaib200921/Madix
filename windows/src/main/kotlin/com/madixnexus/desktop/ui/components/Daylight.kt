package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.ui.theme.Brand
import kotlin.random.Random

private val Ink = Color(0xFF1E3A8A)

/**
 * طبقة الوضع الفاتح «مخطّط هندسي»: سماء باهتة من لون العلامة، توهّجات ناعمة،
 * شبكة مخطط تتلاشى نحو الأسفل مع علامات تقاطع، وحبيبات خفيفة تعطي السطح ملمساً.
 * ترسم مرة وتُحفظ؛ لا تتأثر بالتمرير.
 */
@Composable
fun Blueprint(modifier: Modifier = Modifier, sky: Color = Color(0xFFDDE7FF), grid: Float = 0.62f, glow: Float = 1f) {
    val grain = rememberGrain()
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val skyBrush = Brush.verticalGradient(0f to sky, 0.45f to sky.copy(alpha = 0f), endY = h)
            val blue = Brush.radialGradient(listOf(Brand.Electric.copy(alpha = 0.15f * glow), Color.Transparent), center = Offset(w * 0.96f, h * 0.02f), radius = w * 0.95f)
            val cyan = Brush.radialGradient(listOf(Brand.Cyan.copy(alpha = 0.11f * glow), Color.Transparent), center = Offset(0f, h * 0.34f), radius = w * 0.8f)
            val violet = Brush.radialGradient(listOf(Brand.Violet.copy(alpha = 0.06f * glow), Color.Transparent), center = Offset(w * 0.86f, h * 0.92f), radius = w * 0.9f)
            val step = 24.dp.toPx()
            val bottom = h * grid
            val minor = Brush.verticalGradient(listOf(Ink.copy(alpha = 0.05f), Ink.copy(alpha = 0f)), startY = 0f, endY = bottom)
            val major = Brush.verticalGradient(listOf(Ink.copy(alpha = 0.085f), Ink.copy(alpha = 0f)), startY = 0f, endY = bottom)
            val arm = 3.dp.toPx()
            val hair = 1.dp.toPx() * 0.6f
            val texture = ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated))
            // الشبكة متمركزة أفقياً كي تبدو متناظرة على أي عرض
            val startX = (w % step) / 2f
            onDrawBehind {
                drawRect(skyBrush)
                drawRect(blue)
                drawRect(cyan)
                drawRect(violet)
                if (grid > 0f) {
                    var i = 0
                    var x = startX
                    while (x <= w) {
                        drawLine(if (i % 4 == 0) major else minor, Offset(x, 0f), Offset(x, bottom), hair)
                        x += step; i++
                    }
                    var j = 1
                    var y = step
                    while (y < bottom) {
                        val fade = 1f - y / bottom
                        val strong = j % 4 == 0
                        drawLine(Ink.copy(alpha = (if (strong) 0.085f else 0.05f) * fade), Offset(0f, y), Offset(w, y), hair)
                        if (strong) {
                            // علامات «+» عند تقاطعات الخطوط الرئيسية
                            var k = 0
                            var cx = startX
                            while (cx <= w) {
                                if (k % 4 == 0) {
                                    val a = Brand.Electric.copy(alpha = 0.22f * fade)
                                    drawLine(a, Offset(cx - arm, y), Offset(cx + arm, y), hair * 1.6f)
                                    drawLine(a, Offset(cx, y - arm), Offset(cx, y + arm), hair * 1.6f)
                                }
                                cx += step; k++
                            }
                        }
                        y += step; j++
                    }
                }
                drawRect(texture)
            }
        },
    )
}

/** حبيبات ناعمة قابلة للتكرار: نقاط فاتحة وداكنة بشفافية منخفضة جداً */
@Composable
private fun rememberGrain(): ImageBitmap = remember {
    val n = 96
    val rnd = Random(2026)
    val px = IntArray(n * n) {
        val a = rnd.nextInt(0, 16)
        if (rnd.nextBoolean()) (a shl 24) or 0x0B1531 else (a shl 24) or 0xFFFFFF
    }
    org.jetbrains.skia.Bitmap().also { b ->
        b.allocPixels(org.jetbrains.skia.ImageInfo(n, n, org.jetbrains.skia.ColorType.BGRA_8888, org.jetbrains.skia.ColorAlphaType.UNPREMUL))
        val bytes = ByteArray(n * n * 4)
        px.forEachIndexed { i, v ->
            bytes[i * 4] = (v and 0xFF).toByte()
            bytes[i * 4 + 1] = ((v shr 8) and 0xFF).toByte()
            bytes[i * 4 + 2] = ((v shr 16) and 0xFF).toByte()
            bytes[i * 4 + 3] = ((v ushr 24) and 0xFF).toByte()
        }
        b.installPixels(bytes)
    }.asComposeImageBitmap()
}
