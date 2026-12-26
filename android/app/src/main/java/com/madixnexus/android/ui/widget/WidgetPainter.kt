package com.madixnexus.android.ui.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.madixnexus.android.R
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Glyph
import com.madixnexus.android.ui.components.PageSurface
import com.madixnexus.android.ui.components.RichPainter
import com.madixnexus.android.ui.components.black
import com.madixnexus.android.ui.components.flowPath
import com.madixnexus.android.ui.components.haze
import com.madixnexus.android.ui.components.iceKey
import com.madixnexus.android.ui.components.lookOf
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Design
import com.madixnexus.android.ui.theme.Faces
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Type
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** بطاقات الشاشة الرئيسية */
enum class WidgetKind(val title: String) { Network("الشبكة الآن"), Sales("مبيعات اليوم"), Devices("أجهزة MikroTik") }

/** ترتيب بطاقة الشبكة حسب مقاسها: العدد وحده، أو بجانبه المبيعات والأجهزة، أو فوقهما */
internal enum class Shape3 { Narrow, Flat, Tall }

internal fun shapeOf(size: DpSize) = when {
    size.width < 260.dp -> Shape3.Narrow
    size.height < 230.dp -> Shape3.Flat
    else -> Shape3.Tall
}

/** ما يخص الضغط أيضاً: مناطقه في [R.layout.widget] بالمقاسات نفسها */
internal val HeadHeight = 46.dp
internal const val SIDE = 0.42f
internal val FootHeight = 74.dp

private val Pad = 16.dp
private val Corner = 28.dp

/**
 * يرسم بطاقات الشاشة الرئيسية بألوان التصميم وخطوطه نفسها، صورةً بالمقاس المطلوب: مشغّل الهاتف لا يعرض خط ثمانية ولا التدرجات.
 * [clear]: يشفّ عن خلفية الهاتف قليلاً.
 */
internal class WidgetPainter(private val context: Context, private val design: Design, private val palette: Palette, private val clear: Boolean) {
    private val resolver = createFontFamilyResolver(context)
    private val type = Type(Faces.display(context))

    /** [scale] بكسلات الوحدة الواحدة */
    fun bitmap(kind: WidgetKind, state: WidgetState, size: DpSize, scale: Float): Bitmap {
        val w = (size.width.value * scale).roundToInt().coerceAtLeast(1)
        val h = (size.height.value * scale).roundToInt().coerceAtLeast(1)
        val out = ImageBitmap(w, h)
        // خط الهاتف الكبير لا يكسر البطاقة: يكبر قليلاً فقط
        val density = Density(scale, context.resources.configuration.fontScale.coerceIn(0.85f, 1.15f))
        CanvasDrawScope().draw(density, LayoutDirection.Rtl, Canvas(out), Size(w.toFloat(), h.toFloat())) { paint(kind, state) }
        return out.asAndroidBitmap()
    }

    fun DrawScope.paint(kind: WidgetKind, state: WidgetState) {
        val rich = design.board?.hero?.takeIf { kind == WidgetKind.Network }
        val c = rich?.palette ?: palette
        val corner = Corner.toPx()
        val body = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(corner))) }
        clipPath(body) {
            drawIntoCanvas { canvas ->
                val ground = Paint().apply {
                    alpha = when {
                        !clear -> 1f
                        rich != null -> 0.97f
                        c.dark -> 0.84f
                        else -> 0.88f
                    }
                }
                canvas.saveLayer(Rect(Offset.Zero, size), ground)
                if (rich != null) RichPainter(rich).draw(this, size) else page()
                canvas.restore()
            }
        }
        edge(corner, c)
        clipPath(body) { Pen(this, TextMeasurer(resolver, LocaleList("ar"), this, LayoutDirection.Rtl, 0), c, type).write(kind, state) }
    }

    private fun Pen.write(kind: WidgetKind, state: WidgetState) {
        val pen = this
        when {
            !state.signedIn -> pen.message("سجّل الدخول")
            !state.supported -> pen.message("حدّث الخادم لعرض الأرقام")
            state.data == null -> pen.message(if (state.stale) "لا يوجد اتصال" else "جارٍ التحديث")
            else -> when (kind) {
                WidgetKind.Network -> pen.network(state, state.data)
                WidgetKind.Sales -> pen.sales(state, state.data.sales)
                WidgetKind.Devices -> pen.devices(state, state.data.devices)
            }
        }
    }

    /** صفحة التصميم من خلف بطاقته: الجليد مموّهاً وفوقه الزجاج، أو الصفحة الملوّنة، أو اللون */
    private fun DrawScope.page() {
        val skin = palette.skin
        if (palette.black) drawRect(Color.Black) else {
            val solid = skin.solid != null && skin.mist == null
            // أعلى الشاشة كما يُرى في التطبيق: بعرض البطاقة وطول شاشة هاتف
            val tall = (size.width * 2.1f).coerceAtLeast(size.height * 1.4f)
            val key = if (solid) null else iceKey(IntSize(size.width.roundToInt(), tall.roundToInt()), palette.dark, PageSurface(), skin.mist)
            if (key == null) drawRect(palette.bg)
            else drawImage(haze(key).asImageBitmap(), dstOffset = IntOffset(0, (-tall * 0.09f).roundToInt()), dstSize = IntSize(ceil(size.width).toInt(), tall.roundToInt()))
        }
        val s = skin.solid
        if (s != null) {
            drawRect(Brush.verticalGradient(listOf(s.card, if (s.fade == Color.Unspecified) s.card else s.fade)))
        } else {
            val milk = lookOf(palette).fill
            drawRect(Brush.linearGradient(0f to Color(milk[0]), 0.6f to Color(milk[1]), 1f to Color(milk[2]), start = Offset(size.width * 0.8f, 0f), end = Offset(size.width * 0.2f, size.height)))
        }
    }

    /** حدّ يلمع عند زاويتين كزجاج التطبيق، وخط رفيع لما بطاقته مصمتة داكنة */
    private fun DrawScope.edge(corner: Float, c: Palette) {
        val line = 1.dp.toPx()
        val solid = palette.skin.solid
        val ink = when {
            solid == null || c !== palette -> {
                val rim = lookOf(c).rim
                Brush.linearGradient(0f to Color(rim[0]), 0.3f to Color(rim[1]), 0.62f to Color(rim[2]), 1f to Color(rim[3]), start = Offset(size.width, 0f), end = Offset(0f, size.height))
            }
            solid.line.alpha > 0f -> Brush.verticalGradient(listOf(solid.line, solid.line))
            else -> return
        }
        val alpha = if (c === palette) 1f else 0.5f
        drawRoundRect(ink, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), CornerRadius(corner - line / 2), alpha = alpha, style = Stroke(line))
    }

    /** الكتابة والقطع فوق البطاقة: من اليمين إلى اليسار */
    private inner class Pen(private val scope: DrawScope, private val measurer: TextMeasurer, private val c: Palette, private val t: Type) {
        private val w = scope.size.width
        private val h = scope.size.height
        private val pad = scope.run { Pad.toPx() }
        private val right = w - pad
        private fun Dp.px() = scope.run { toPx() }

        private val body = t.label.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        private val small = t.caption.copy(fontSize = 11.5.sp, lineHeight = 16.sp)

        /** النص بمقاس يسعه [room]: يصغر حتى [least] من حجمه ثم يُقصّ */
        private fun fit(text: String, style: TextStyle, room: Float, least: Float = 0.55f): TextLayoutResult {
            var s = style
            var l = measurer.measure(text, s, maxLines = 1, softWrap = false)
            while (l.size.width > room && s.fontSize > style.fontSize * least) {
                s = s.copy(fontSize = s.fontSize * 0.94f, lineHeight = s.lineHeight * 0.94f)
                l = measurer.measure(text, s, maxLines = 1, softWrap = false)
            }
            return if (l.size.width <= room) l else measurer.measure(text, s, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, constraints = Constraints(maxWidth = room.toInt().coerceAtLeast(1)))
        }

        private fun put(l: TextLayoutResult, color: Color, right: Float, top: Float): Float {
            scope.drawText(l, color, Offset(right - l.size.width, top))
            return right - l.size.width
        }

        private fun put(text: String, style: TextStyle, color: Color, right: Float, top: Float, room: Float): Float = put(fit(text, style, room), color, right, top)

        /** في وسط الارتفاع [middle] */
        private fun mid(text: String, style: TextStyle, color: Color, right: Float, middle: Float, room: Float): Float =
            fit(text, style, room).let { put(it, color, right, middle - it.size.height / 2f) }

        private fun icon(icon: ImageVector, color: Color, x: Float, y: Float, size: Float) =
            scope.drawIntoCanvas { Glyph.draw(it.nativeCanvas, icon, x, y, size, color.toArgb()) }

        /** [calm] بيضاء فوق البطاقة الملوّنة: لا يختلط لونها بلونها */
        private fun orb(icon: ImageVector, tint: Color, right: Float, middle: Float, side: Dp, calm: Boolean = false) {
            val s = side.px()
            scope.drawRoundRect(if (calm) Color.White.copy(alpha = 0.18f) else c.wash(tint, chip = true), Offset(right - s, middle - s / 2), Size(s, s), CornerRadius(s * 0.32f))
            icon(icon, if (calm) c.text else c.ink(tint, 3.2f), right - s * 0.76f, middle - s * 0.26f, s * 0.52f)
        }

        private fun live(x: Float, y: Float, color: Color) {
            scope.drawCircle(color.copy(alpha = 0.24f), 7.dp.px(), Offset(x, y))
            scope.drawCircle(color, 3.6.dp.px(), Offset(x, y))
        }

        private fun tag(text: String, icon: ImageVector?, color: Color, right: Float, top: Float, room: Float): Float {
            val high = 25.dp.px()
            val ink = c.ink(color)
            val side = 9.dp.px()
            val sign = if (icon == null) 0f else 17.dp.px()
            val l = fit(text, small.copy(fontWeight = FontWeight.SemiBold), room - side * 2 - sign)
            val wide = l.size.width + side * 2 + sign
            scope.drawRoundRect(c.wash(color, chip = true), Offset(right - wide, top), Size(wide, high), CornerRadius(high / 2))
            if (icon != null) icon(icon, ink, right - side - 13.dp.px(), top + (high - 13.dp.px()) / 2, 13.dp.px())
            put(l, ink, right - side - sign, top + (high - l.size.height) / 2)
            return high
        }

        /** وقت آخر تحديث، ومعه انقطاع الاتصال إن لم تصل المحاولة الأخيرة. النتيجة: أين ينتهي من اليمين */
        private fun stamp(state: WidgetState, left: Float, middle: Float): Float {
            val color = if (state.stale) c.ink(c.warning) else c.textDim
            val l = fit(stampText(state.at), small, 80.dp.px())
            scope.drawText(l, color, Offset(left, middle - l.size.height / 2f))
            var end = left + l.size.width
            if (state.stale) {
                icon(Lucide.WifiOff, color, end + 5.dp.px(), middle - 6.5.dp.px(), 13.dp.px())
                end += 18.dp.px()
            }
            return end
        }

        fun message(text: String) {
            val mark = ContextCompat.getDrawable(context, R.drawable.ic_notice) ?: return
            val s = (h * 0.30f).coerceAtMost(46.dp.px())
            val l = fit(text, body, w - pad * 2)
            val gap = 10.dp.px()
            val top = (h - s - gap - l.size.height) / 2
            scope.drawIntoCanvas {
                mark.mutate().setTint(c.primary.toArgb())
                mark.setBounds(((w - s) / 2).toInt(), top.toInt(), ((w + s) / 2).toInt(), (top + s).toInt())
                mark.draw(it.nativeCanvas)
            }
            put(l, c.text, (w + l.size.width) / 2, top + s + gap)
        }

        private fun nothing(title: String) = message("لا صلاحية لعرض $title")

        // الشبكة الآن ---------------------------------------------------

        private fun head(state: WidgetState, refresh: Boolean): Float {
            val middle = HeadHeight.px() / 2 + 3.dp.px()
            var left = pad
            if (refresh) {
                icon(Lucide.RefreshCw, c.textDim, pad, middle - 8.dp.px(), 16.dp.px())
                left += 24.dp.px()
            }
            val end = stamp(state, left, middle)
            val mark = 22.dp.px()
            ContextCompat.getDrawable(context, R.drawable.ic_notice)?.mutate()?.let { d ->
                scope.drawIntoCanvas {
                    d.setTint(c.primary.toArgb())
                    d.setBounds((right - mark).toInt(), (middle - mark / 2).toInt(), right.toInt(), (middle + mark / 2).toInt())
                    d.draw(it.nativeCanvas)
                }
            }
            mid(state.network, body, c.text, right - mark - 8.dp.px(), middle, right - mark - 8.dp.px() - end - 10.dp.px())
            return HeadHeight.px()
        }

        fun network(state: WidgetState, d: WidgetData) {
            val shape = scope.run { shapeOf(DpSize(w.toDp(), h.toDp())) }
            val tiles = listOfNotNull(
                d.sales?.let { s -> Tile(Lucide.Banknote, c.success, { room -> money(s, room) }, "مبيعات اليوم", bad = false) },
                d.devices?.let { v ->
                    val bad = v.stopped > 0
                    Tile(Lucide.Router, if (bad) c.danger else c.info, { Fmt.ltr("${Fmt.int(v.online)}/${Fmt.int(v.total)}") }, if (bad) stoppedText(v.stopped) else "الأجهزة تعمل", bad)
                },
            )
            val top = head(state, refresh = true)
            val side = shape == Shape3.Flat && tiles.isNotEmpty() && d.people != null
            val gap = 8.dp.px()
            val edge = 12.dp.px()
            val foot = if (shape == Shape3.Tall && tiles.isNotEmpty()) FootHeight.px() else 0f
            if (side || shape == Shape3.Flat && tiles.isNotEmpty()) {
                val wide = if (d.people == null) w - edge * 2 else w * SIDE - edge
                val high = (h - top - edge - gap * (tiles.size - 1)) / tiles.size
                tiles.forEachIndexed { i, tile -> tile(tile, Rect(Offset(edge, top + i * (high + gap)), Size(wide, high))) }
            } else if (foot > 0f) {
                val wide = (w - edge * 2 - gap * (tiles.size - 1)) / tiles.size
                tiles.forEachIndexed { i, tile -> tile(tile, Rect(Offset(w - edge - (i + 1) * wide - i * gap, h - foot), Size(wide, foot - edge))) }
            }
            val p = d.people ?: return if (tiles.isEmpty()) nothing("المتصلين") else Unit
            people(p, Rect(if (side) w * SIDE else 0f, top, w, h - foot), shape)
        }

        private inner class Tile(val icon: ImageVector, val tint: Color, val value: (Float) -> String, val label: String, val bad: Boolean)

        private fun tile(tile: Tile, at: Rect) {
            // فوق البطاقة الملوّنة زجاج يضيئها، لا قطعة معتمة
            scope.drawRoundRect(if (c === palette) c.surfaceHigh else Color.White.copy(alpha = 0.13f), at.topLeft, at.size, CornerRadius(17.dp.px()))
            scope.drawRoundRect(c.stroke, at.topLeft, at.size, CornerRadius(17.dp.px()), style = Stroke(1.dp.px()))
            val side = (at.height - 14.dp.px()).coerceIn(22.dp.px(), 34.dp.px())
            val start = at.right - 10.dp.px()
            orb(tile.icon, tile.tint, start, at.center.y, scope.run { side.toDp() }, calm = c !== palette && !tile.bad)
            val x = start - side - 9.dp.px()
            val room = x - at.left - 10.dp.px()
            val value = fit(tile.value(room), t.number.copy(fontSize = 17.sp, lineHeight = 21.sp), room)
            val label = fit(tile.label, small.copy(fontSize = 10.5.sp, lineHeight = 14.sp), room, least = 0.86f)
            val both = value.size.height + label.size.height
            if (both > at.height - 4.dp.px()) put(value, c.text, x, at.center.y - value.size.height / 2f)
            else {
                val y = at.center.y - both / 2f
                put(value, c.text, x, y)
                put(label, if (tile.bad && c === palette) c.ink(c.danger) else c.textDim, x, y + value.size.height)
            }
        }

        private fun money(s: WidgetData.Sales, room: Float): String {
            val full = Fmt.money(s.total, s.currency)
            return if (measurer.measure(full, t.number.copy(fontSize = 15.sp)).size.width <= room) full else Fmt.shortMoney(s.total, s.currency)
        }

        private fun people(p: WidgetData.People, at: Rect, shape: Shape3) {
            val room = at.right - pad - at.left - 8.dp.px()
            val number = fit(Fmt.int(p.online), t.hero.copy(fontSize = 46.sp, lineHeight = 50.sp), room * 0.62f)
            val y = at.top - 2.dp.px()
            val x = put(number, c.text, right, y)
            val middle = y + number.size.height * 0.56f
            val dot = x - 13.dp.px()
            live(dot, middle, c.live)
            val label = fit("متصل", body.copy(fontWeight = FontWeight.Medium), dot - 12.dp.px() - at.left - 4.dp.px())
            put(label, c.textDim, dot - 12.dp.px(), middle - label.size.height / 2f)
            var bottom = y + number.size.height
            if (p.hotspot > 0 && p.ppp > 0 && at.bottom - bottom > 22.dp.px()) {
                val names = small.copy(fontSize = 12.sp)
                val split = fit("هوتسبوت ${Fmt.iso(Fmt.int(p.hotspot))}  ·  ${Fmt.iso("PPPoE")} ${Fmt.iso(Fmt.int(p.ppp))}", names, room)
                put(split, c.textDim, right, bottom)
                bottom += split.size.height
            }
            val tall = at.bottom - bottom
            if (p.day.size > 2 && tall >= 30.dp.px()) curve(p, Rect(at.left, bottom + 6.dp.px(), at.right, at.bottom), hours = shape == Shape3.Tall && tall > 84.dp.px(), flush = shape != Shape3.Tall)
        }

        /** يوم المتصلين: من اليسار إلى اليمين وآخره «الآن». [flush] ينزل حتى حافة البطاقة */
        private fun curve(p: WidgetData.People, at: Rect, hours: Boolean, flush: Boolean) {
            val ink = c.skin.pulse
            val values = p.day.map { it.value.toDouble() }.dropLast(1) + p.online.toDouble()
            val axis = if (hours) 20.dp.px() else 0f
            val end = at.right - pad - 2.dp.px()
            val from = if (at.left > 0f) at.left + 10.dp.px() else 0f
            val floor = at.bottom - axis - if (flush || hours) 0f else 8.dp.px()
            val top = at.top + 8.dp.px()
            val low = floor - (if (flush) 14.dp else 8.dp).px()
            val hi = values.max()
            val lo = (values.min() - (hi - values.min()) * 0.25).coerceAtLeast(0.0)
            val range = (hi - lo).takeIf { it > 0 } ?: 1.0
            val pts = values.mapIndexed { i, v -> Offset(from + (end - from) * i / (values.size - 1), if (hi <= lo) low else (low - (v - lo) / range * (low - top)).toFloat()) }
            val line = flowPath(pts)
            val fill = Path().apply {
                addPath(line)
                // يمتد بعد «الآن» حتى حافة البطاقة ويذوب، فلا ينتهي بحد قائم
                lineTo(w, pts.last().y)
                lineTo(w, floor)
                lineTo(from, floor)
                close()
            }
            scope.run {
                // أول الرسم يذوب حين يبدأ من وسط البطاقة، فلا يظهر له حد
                val melt = if (from > 0f) 0.30f else 0f
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(Rect(Offset.Zero, size), Paint())
                    drawPath(fill, Brush.verticalGradient(listOf(ink.fill.copy(alpha = 0.34f), ink.fill.copy(alpha = 0.02f)), pts.minOf { it.y }, floor))
                    translate(top = 4.dp.toPx()) { drawPath(line, ink.fill.copy(alpha = 0.13f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)) }
                    drawPath(line, Brush.horizontalGradient(ink.line, from, end), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                    val now = (end - from) / (w - from)
                    drawRect(
                        Brush.horizontalGradient(0f to if (melt > 0f) Color.Transparent else Color.Black, melt to Color.Black, now to Color.Black, 1f to Color.Transparent, startX = from, endX = w),
                        blendMode = BlendMode.DstIn,
                    )
                    canvas.restore()
                }
                val now = pts.last()
                drawCircle(ink.deep.copy(alpha = 0.20f), 9.dp.toPx(), now)
                drawCircle(ink.core, 6.dp.toPx(), now)
                drawCircle(ink.deep, 3.8.dp.toPx(), now)
            }
            if (!hours) return
            val y = at.bottom - axis + 3.dp.px()
            val last = fit("الآن", small.copy(fontWeight = FontWeight.SemiBold), 60.dp.px())
            scope.drawText(last, c.text, Offset(end - last.size.width + 2.dp.px(), y))
            listOf(0.08f, 0.33f, 0.58f).forEach { f ->
                val i = ((values.size - 1) * f).roundToInt()
                val l = fit(Fmt.ltr("${p.day[i].hour}:00"), small, 60.dp.px())
                scope.drawText(l, c.textDim, Offset(pts[i].x - l.size.width / 2f, y))
            }
        }

        // مبيعات اليوم --------------------------------------------------

        fun sales(state: WidgetState, s: WidgetData.Sales?) {
            if (s == null) return nothing("المبيعات")
            val wide = w >= 260.dp.px()
            val low = h < 128.dp.px()
            val middle = if (low) 24.dp.px() else 34.dp.px()
            orb(Lucide.Banknote, c.success, right, middle, if (low) 28.dp else 38.dp)
            stamp(state, pad, middle)
            val room = if (wide) w * 0.54f - pad else right - pad
            val tag = 25.dp.px()
            var bottom = h - 14.dp.px()
            if (!low) {
                bottom -= tag
                val change = change(s)
                if (change == null) tag("اليوم", null, c.info, right, bottom, room)
                else tag(change.first, if (change.second) Lucide.TrendingUp else Lucide.TrendingDown, if (change.second) c.success else c.warning, right, bottom, room)
                bottom -= 7.dp.px()
            }
            val label = fit(salesText(s.count), small.copy(fontSize = 12.sp), room)
            bottom -= label.size.height
            put(label, c.textDim, right, bottom)
            val amount = fit(Fmt.money(s.total, s.currency), (if (low) t.number else t.number.copy(fontSize = 31.sp, lineHeight = 38.sp)), room, least = 0.5f)
            put(amount, c.text, right, bottom - amount.size.height)
            if (wide) {
                val x = w * 0.44f
                val span = x - pad
                val most = maxOf(s.total, s.yesterday, 1.0)
                val step = 40.dp.px()
                val y = (h - step * 2) / 2 + 8.dp.px()
                bar("اليوم", s.total / most, c.mark(c.success), x, y, span)
                bar("أمس", s.yesterday / most, c.mark(c.success).copy(alpha = 0.38f), x, y + step, span)
            }
        }

        /** مقارنة بأمس حتى الساعة نفسها */
        private fun change(s: WidgetData.Sales): Pair<String, Boolean>? {
            // أول اليوم قبل أي بيع: لا يُقارن الصفر بأمس
            if (s.yesterday <= 0.0 || s.total <= 0.0) return null
            val p = ((s.total - s.yesterday) / s.yesterday * 100).roundToInt()
            return when {
                abs(p) < 1 -> "مثل أمس" to true
                p > 999 -> "أضعاف أمس" to true
                else -> "${Fmt.signed(p, "%")} عن أمس" to (p > 0)
            }
        }

        private fun bar(name: String, part: Double, color: Color, right: Float, top: Float, span: Float) {
            put(name, small, c.textDim, right, top, span)
            val y = top + 20.dp.px()
            val high = 8.dp.px()
            scope.drawRoundRect(c.track, Offset(right - span, y), Size(span, high), CornerRadius(high / 2))
            if (part > 0) {
                val wide = (span * part.toFloat()).coerceAtLeast(high)
                scope.drawRoundRect(color, Offset(right - wide, y), Size(wide, high), CornerRadius(high / 2))
            }
        }

        // أجهزة MikroTik --------------------------------------------------

        fun devices(state: WidgetState, d: WidgetData.Devices?) {
            if (d == null) return nothing("الأجهزة")
            val bad = d.stopped > 0
            val wide = w >= 260.dp.px() && bad
            val low = h < 128.dp.px()
            val middle = if (low) 24.dp.px() else 34.dp.px()
            orb(Lucide.Router, if (bad) c.danger else c.success, right, middle, if (low) 28.dp else 38.dp)
            stamp(state, pad, middle)
            val room = if (wide) w * 0.5f - pad else right - pad
            var bottom = h - 14.dp.px()
            if (!low) {
                bottom -= 25.dp.px()
                if (bad) tag(if (d.down.size == 1 && !wide) d.down[0].name else stoppedText(d.stopped), if (d.down.size == 1 && !wide) Lucide.WifiOff else null, c.danger, right, bottom, room)
                else tag(if (d.total == 0) "لا أجهزة" else stoppedText(0), Lucide.Check, c.success, right, bottom, room)
                bottom -= 9.dp.px()
                if (d.total in 1..24 && h > 150.dp.px()) {
                    bottom -= 7.dp.px()
                    strip(d, right, bottom, room)
                    bottom -= 8.dp.px()
                } else bottom += 2.dp.px()
            }
            val label = fit("أجهزة ${Fmt.iso("MikroTik")}", small.copy(fontSize = 12.sp), room)
            bottom -= label.size.height
            put(label, c.textDim, right, bottom)
            // مع شريط الأجهزة في بطاقة قصيرة: رقم أصغر قليلاً يبقى بعيداً عن الأيقونة
            val number = if (low) t.number else if (h < 190.dp.px()) t.number.copy(fontSize = 28.sp, lineHeight = 33.sp) else t.number.copy(fontSize = 31.sp, lineHeight = 38.sp)
            val count = fit(Fmt.ltr("${Fmt.int(d.online)}/${Fmt.int(d.total)}"), number, room)
            put(count, c.text, right, bottom - count.size.height)
            if (wide) {
                val x = w * 0.46f
                val rows = d.down.take(((h - 60.dp.px()) / 34.dp.px()).toInt().coerceIn(1, 3))
                rows.forEachIndexed { i, r ->
                    val y = 52.dp.px() + i * 34.dp.px() + 14.dp.px()
                    scope.drawCircle(c.mark(c.danger), 3.6.dp.px(), Offset(x - 4.dp.px(), y))
                    val since = r.since?.let { Fmt.parse(it) }?.let { at -> if (at.toLocalDate() == Fmt.today()) Fmt.time(r.since) else Fmt.dayMonth(r.since) }
                    val time = since?.let { fit(it, small, 60.dp.px()) }
                    if (time != null) scope.drawText(time, c.textDim, Offset(pad, y - time.size.height / 2f))
                    mid(r.name, body, c.text, x - 15.dp.px(), y, x - 15.dp.px() - pad - (time?.size?.width ?: 0) - 8.dp.px())
                }
            }
        }

        /** كل جهاز قطعة: المتوقف أولها بالأحمر */
        private fun strip(d: WidgetData.Devices, right: Float, top: Float, span: Float) {
            val gap = (if (d.total > 12) 2.dp else 3.dp).px()
            val each = (span - gap * (d.total - 1)) / d.total
            repeat(d.total) { i ->
                val color = if (i < d.stopped) c.mark(c.danger) else c.mark(c.success)
                scope.drawRoundRect(color, Offset(right - (i + 1) * each - i * gap, top), Size(each, 7.dp.px()), CornerRadius(3.5.dp.px()))
            }
        }
    }
}
