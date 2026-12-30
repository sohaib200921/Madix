package com.madixnexus.desktop.core.map

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** أقصى ميل للخريطة: بعده يظهر الأفق وتكثر البلاطات البعيدة */
const val MAP_PITCH = 60f

/** اتجاه الخريطة المائلة أول ما تُفتح، كخريطة الموقع ثلاثية الأبعاد */
const val MAP_BEARING = -20f

/** مكان على الأرض بالبكسل من مركز الكاميرا: شرقاً وجنوباً */
class Ground(val x: Double, val y: Double)

/** مكان على الشاشة ومقياسه: 1 في وسطها ويصغر كلما ابتعد، وصفر لما خلف الكاميرا */
class Spot(val x: Float, val y: Float, val scale: Float)

/** بلاطة ومكانها على الأرض من مركز الكاميرا */
class TileCell(val z: Int, val x: Int, val y: Int, val left: Double, val top: Double, val size: Double)

/**
 * خريطة مائلة: مركز الكاميرا يبقى وسط الشاشة [w] × [h]، وهي مائلة [pitch] ومستديرة [bearing] بالدرجات.
 * المسافات على الأرض بكسلات عند تكبير الكاميرا، والارتفاع عنها بالوحدة نفسها.
 */
class Tilt(private val w: Float, private val h: Float, val pitch: Float, val bearing: Float) {
    private val cosA = cos(-bearing * PI / 180)
    private val sinA = sin(-bearing * PI / 180)
    private val cosP = cos(pitch * PI / 180)
    private val sinP = sin(pitch * PI / 180)

    /** بعد الكاميرا عن مركزها: بعد أطول ضلع، فلا يشتد المنظور على شاشة عريضة قصيرة */
    private val far = 1.5 * maxOf(w, h)

    /** أقرب ما يُرسم من الكاميرا: ما بعده خلفها أو ملاصق لها */
    private val near = far * 0.1

    /** الاتجاه على الأرض كما يظهر على الشاشة قبل الميل: يميناً ونحو الناظر */
    fun turn(x: Double, y: Double) = Ground(x * cosA - y * sinA, x * sinA + y * cosA)

    /** عكس [turn]: ما يراه الناظر يميناً ونحوه إلى شرق وجنوب */
    fun back(x: Double, y: Double) = Ground(x * cosA + y * sinA, y * cosA - x * sinA)

    /** اتجاه الكاميرا من نقطة على الأرض، بمحاور [turn] */
    fun toCamera(x: Double, y: Double): Ground = turn(x, y).let { Ground(-it.x, far * sinP - it.y) }

    private fun depth(y: Double, up: Double) = far - y * sinP - up * cosP

    fun at(x: Double, y: Double, up: Double = 0.0): Spot {
        val r = turn(x, y)
        val d = depth(r.y, up)
        if (d < near) return Spot(0f, 0f, 0f)
        val k = far / d
        return Spot((w / 2 + r.x * k).toFloat(), (h / 2 + (r.y * cosP - up * sinP) * k).toFloat(), k.toFloat())
    }

    /** ما على الأرض تحت مكان من الشاشة */
    fun ground(x: Float, y: Float): Ground {
        val v = y - h / 2.0
        val ry = v * far / (cosP * far + v * sinP).coerceAtLeast(near)
        return back((x - w / 2.0) * depth(ry, 0.0) / far, ry)
    }

    /** طرفا خط على الأرض بعد قص ما خلف الكاميرا منه؛ null إن كان كله خلفها */
    fun line(a: Ground, b: Ground): Pair<Ground, Ground>? {
        val limit = (far - near) / sinP.coerceAtLeast(1e-6)
        val ya = turn(a.x, a.y).y
        val yb = turn(b.x, b.y).y
        if (ya > limit && yb > limit) return null
        fun cut(p: Ground, q: Ground, yp: Double, yq: Double): Ground {
            if (yp <= limit) return p
            val t = (yp - limit * 0.999) / (yp - yq)
            return Ground(p.x + (q.x - p.x) * t, p.y + (q.y - p.y) * t)
        }
        return cut(a, b, ya, yb) to cut(b, a, yb, ya)
    }

    /** المصفوفة نفسها للرسم على الأرض مباشرة، بترتيب قيم com.madixnexus.desktop.gfx.Matrix */
    fun matrix(): FloatArray {
        val px = -sinP * sinA / far
        val py = -sinP * cosA / far
        val cx = w / 2.0
        val cy = h / 2.0
        return doubleArrayOf(
            cosA + cx * px, -sinA + cx * py, cx,
            cosP * sinA + cy * px, cosP * cosA + cy * py, cy,
            px, py, 1.0,
        ).map { it.toFloat() }.toFloatArray()
    }

    /**
     * البلاطات التي تغطي الشاشة ومركزها ([cx]، [cy]) من العالم: القريبة بمستوى التكبير،
     * وما يصغر على الشاشة بمستوى أقل فلا يُجلب منه ما لا يُقرأ. الأقرب لوسط الشاشة أولاً.
     */
    fun cover(cx: Double, cy: Double, zoom: Float, tilePx: Float): List<TileCell> {
        val world = worldPx(zoom, tilePx)
        val deepest = zoom.roundToInt().coerceIn(0, MAP_MAX_ZOOM)
        val view = listOf(ground(0f, 0f), ground(w, 0f), ground(w, h), ground(0f, h))
        val out = ArrayList<TileCell>()
        fun visit(z: Int, x: Int, y: Int) {
            val n = 1 shl z
            val size = world / n
            val left = (x.toDouble() / n - cx) * world
            val top = (y.toDouble() / n - cy) * world
            if (!touches(view, left, top, size)) return
            val scale = listOf(at(left, top), at(left + size, top), at(left, top + size), at(left + size, top + size))
            val fine = scale.all { it.scale > 0f && size * it.scale <= tilePx * 1.45 }
            if (z == deepest || fine) out += TileCell(z, x, y, left, top, size)
            else for (j in 0..1) for (i in 0..1) visit(z + 1, x * 2 + i, y * 2 + j)
        }
        visit(0, 0, 0)
        return out.sortedBy { c -> (c.left + c.size / 2).let { it * it } + (c.top + c.size / 2).let { it * it } }
    }

    /** هل يمس مربع البلاطة ما يظهر من الأرض؟ كلاهما محدّب، فيكفي ألا يفصل بينهما ضلع من أحدهما */
    private fun touches(view: List<Ground>, left: Double, top: Double, size: Double): Boolean {
        val right = left + size
        val bottom = top + size
        if (view.all { it.x < left } || view.all { it.x > right } || view.all { it.y < top } || view.all { it.y > bottom }) return false
        return view.indices.none { i ->
            val a = view[i]
            val b = view[(i + 1) % view.size]
            fun out(x: Double, y: Double) = (b.x - a.x) * (y - a.y) - (b.y - a.y) * (x - a.x) < 0
            out(left, top) && out(right, top) && out(right, bottom) && out(left, bottom)
        }
    }
}
