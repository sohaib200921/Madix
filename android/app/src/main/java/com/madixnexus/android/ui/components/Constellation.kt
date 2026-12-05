package com.madixnexus.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private class Star(val x: Float, val y: Float, val r: Float, val phase: Float, val orbit: Float, val speed: Float)

/**
 * كوكبة متحركة: نقاط تسبح ببطء وتتصل بخطوط حين تقترب، في إشارة إلى شبكة حيّة.
 * خفيفة على المعالج: عدد ثابت من النقاط ورسم مباشر على Canvas.
 */
@Composable
fun Constellation(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    accent: Color = Color(0xFF06B6D4),
    count: Int = 26,
    seed: Int = 7,
    linkDistance: Float = 0.26f,
    intensity: Float = 1f,
) {
    val stars = remember(count, seed) {
        val rnd = Random(seed)
        List(count) {
            Star(
                x = rnd.nextFloat(), y = rnd.nextFloat(),
                r = 1.2f + rnd.nextFloat() * 2.2f,
                phase = rnd.nextFloat() * (2 * PI).toFloat(),
                orbit = 0.012f + rnd.nextFloat() * 0.03f,
                speed = 0.6f + rnd.nextFloat() * 0.8f,
            )
        }
    }
    val t = rememberInfiniteTransition(label = "constellation")
    val time by t.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart), label = "time")

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val pts = stars.map { s ->
            val a = time * s.speed + s.phase
            Offset((s.x + cos(a) * s.orbit) * w, (s.y + sin(a * 1.3f) * s.orbit) * h)
        }
        val maxD = linkDistance * minOf(w, h) * 1.6f
        for (i in pts.indices) {
            for (j in i + 1 until pts.size) {
                val dx = pts[i].x - pts[j].x
                val dy = pts[i].y - pts[j].y
                val d = sqrt(dx * dx + dy * dy)
                if (d < maxD) {
                    val a = (1f - d / maxD) * 0.32f * intensity
                    drawLine(color.copy(alpha = a), pts[i], pts[j], strokeWidth = 1.1f, cap = StrokeCap.Round)
                }
            }
        }
        pts.forEachIndexed { i, p ->
            val s = stars[i]
            val twinkle = 0.55f + 0.45f * sin(time * 3f * s.speed + s.phase)
            val c = if (i % 5 == 0) accent else color
            drawCircle(
                Brush.radialGradient(listOf(c.copy(alpha = 0.35f * twinkle * intensity), Color.Transparent), center = p, radius = s.r * 5f),
                radius = s.r * 5f, center = p,
            )
            drawCircle(c.copy(alpha = (0.55f + 0.45f * twinkle) * intensity), radius = s.r, center = p)
        }
    }
}
