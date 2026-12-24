package com.madixnexus.android.core.map

import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** بقعة على طبقة الاستهلاك: مكانها من الصورة بالبكسل، وشدتها 0..1 */
class HeatSpot(val x: Float, val y: Float, val strength: Float)

/** شدة كل قيمة بين أقل القيم وأعلاها كما في خريطة الموقع: الأقل 0.3 فلا يختفي، والمتساوية كلها 0.8 */
fun heatStrengths(values: List<Long>): List<Float> {
    val max = values.maxOrNull() ?: return emptyList()
    val low = values.min()
    if (max <= 0) return values.map { 0f }
    return values.map { if (max > low) 0.3f + 0.7f * ((it - low).toDouble() / (max - low)).toFloat() else 0.8f }
}

/** نصف قطر البقعة بالبكسل: كيلومتر ونصف على الأرض، بين 40 و170 وحدة عرض. [dp] بكسلات الوحدة */
fun heatRadius(lat: Double, zoom: Float, tilePx: Float, dp: Float): Float = (1500 / metersPerPx(lat, zoom, tilePx)).toFloat().coerceIn(40 * dp, 170 * dp)

/** ألوان الحرارة من الأبرد إلى الأسخن: أزرق، أخضر، أصفر، أحمر */
val HeatStops = listOf(0f to 0x3B82F6, 0.4f to 0x22C55E, 0.7f to 0xFACC15, 1f to 0xEF4444)

private val palette = IntArray(256) { i ->
    val v = i / 255f
    val b = HeatStops.indexOfFirst { it.first >= v }.coerceAtLeast(1)
    val (p0, c0) = HeatStops[b - 1]
    val (p1, c1) = HeatStops[b]
    val t = (v - p0) / (p1 - p0)
    fun mix(shift: Int) = ((c0 shr shift and 0xFF) + ((c1 shr shift and 0xFF) - (c0 shr shift and 0xFF)) * t).roundToInt() shl shift
    mix(16) or mix(8) or mix(0)
}

/** ألوان الطبقة (ARGB) لصورة w × h: البقع المتقاربة تتجمع فتسخن، ونصف قطر كل بقعة [r] */
fun heatPixels(spots: List<HeatSpot>, w: Int, h: Int, r: Float): IntArray {
    val field = FloatArray(w * h)
    for (s in spots) {
        if (s.strength <= 0f) continue
        val x0 = floor(s.x - r).toInt().coerceAtLeast(0)
        val x1 = ceil(s.x + r).toInt().coerceAtMost(w - 1)
        for (y in floor(s.y - r).toInt().coerceAtLeast(0)..ceil(s.y + r).toInt().coerceAtMost(h - 1)) {
            val dy = y - s.y
            for (x in x0..x1) {
                val dx = x - s.x
                val d = dx * dx + dy * dy
                if (d >= r * r) continue
                val i = y * w + x
                field[i] += s.strength * (1 - sqrt(d) / r) * (1 - field[i])
            }
        }
    }
    return IntArray(w * h) { i ->
        val v = (field[i] * 255).roundToInt().coerceIn(0, 255)
        if (v == 0) 0 else (min(205, (v * 1.5f).roundToInt()) shl 24) or palette[v]
    }
}
