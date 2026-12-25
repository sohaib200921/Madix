package com.madixnexus.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

/**
 * حرير: ضوء ينساب بين [colors] بطيات ناعمة. [seed] شكل طياته، و[shine] قوة لمعتها البيضاء، و[zoom] كثافتها.
 * مقاساته بوحدات عرضها 412 كشاشة الهاتف.
 */
@Immutable
class Silk(val colors: List<Color>, private val seed: Float, private val shine: Float, private val zoom: Float = 1f) {

    /** ما يُفرش على البطاقات: يُحسب مرة واحدة لكل تصميم، وكل بطاقة تأخذ منه ما يملؤها */
    val sheet: Weave by lazy { weave(SheetWide, SheetTall, 2.5f) }

    /** نقاطه في مساحة [wide]×[tall]، نقطة كل [step] */
    fun weave(wide: Float, tall: Float, step: Float): Weave {
        val w = (wide / step).toInt().coerceAtLeast(2)
        val h = (tall / step).toInt().coerceAtLeast(2)
        val dots = IntArray(w * h)
        for (j in 0 until h) for (i in 0 until w) dots[j * w + i] = at((i + 0.5f) * wide / w, (j + 0.5f) * tall / h)
        return Weave(dots, w, h)
    }

    private fun at(x: Float, y: Float): Int {
        val u = x / Unit * zoom
        val v = y / Unit * zoom
        val a = drift(u * 0.9f + seed * 3.1f, v * 0.7f + seed * 1.7f)
        val b = drift(u * 1.2f + seed * 5f + a * 1.3f, v * 0.8f + seed * 2f + a)
        val fold = (u * 0.5f + v * 0.7f + (b - 0.5f) * 2f + seed * 0.37f) * 4.4f
        val along = ((0.5f + 0.5f * sin(fold)) * 0.84f + 0.08f + (a - 0.5f) * 0.4f).coerceIn(0f, 1f) * (colors.size - 1)
        val light = (0.5f + 0.5f * sin(fold + 1.15f)).pow(9) * shine
        val k = along.toInt().coerceAtMost(colors.size - 2)
        val f = along - k
        val from = stops[k]
        val to = stops[k + 1]
        fun part(shift: Int): Int {
            val c = (from shr shift and 0xFF) * (1f - f) + (to shr shift and 0xFF) * f
            return (c + (255f - c) * light + 0.5f).toInt().coerceIn(0, 255) shl shift
        }
        return (0xFF shl 24) or part(16) or part(8) or part(0)
    }

    private val stops = IntArray(colors.size) { colors[it].toArgb() }

    private companion object {
        const val Unit = 412f
        const val SheetWide = 380f
        const val SheetTall = 330f
    }
}

/** نقاط ملوّنة، صفاً بعد صف */
class Weave(val dots: IntArray, val width: Int, val height: Int)

/** ضجيج ناعم من ثلاث طبقات، كل واحدة أدق من التي قبلها وأخف */
private fun drift(px: Float, py: Float): Float {
    var x = px
    var y = py
    var sum = 0f
    var power = 0.5f
    var total = 0f
    repeat(3) {
        sum += power * noise(x, y)
        total += power
        x = x * 2.03f + 7.1f
        y = y * 2.03f + 3.7f
        power *= 0.52f
    }
    return sum / total
}

private fun noise(x: Float, y: Float): Float {
    val i = floor(x).toInt()
    val j = floor(y).toInt()
    var a = x - i
    var b = y - j
    a = a * a * (3 - 2 * a)
    b = b * b * (3 - 2 * b)
    fun q(m: Int, n: Int) = Grid[((n and 255) shl 8) + (m and 255)]
    return (q(i, j) * (1 - a) + q(i + 1, j) * a) * (1 - b) + (q(i, j + 1) * (1 - a) + q(i + 1, j + 1) * a) * b
}

/** قيم ثابتة بين 0 و1: الطيات نفسها في كل تشغيل */
private val Grid: FloatArray by lazy {
    var s = 11L
    FloatArray(65536) {
        s = s * 16807 % 2147483647
        s / 2147483647f
    }
}
