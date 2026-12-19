package com.madixnexus.desktop.gfx

import org.jetbrains.skia.FontFeature
import org.jetbrains.skia.paragraph.Alignment
import org.jetbrains.skia.paragraph.Direction
import org.jetbrains.skia.paragraph.Paragraph
import org.jetbrains.skia.paragraph.ParagraphBuilder
import org.jetbrains.skia.paragraph.ParagraphStyle
import org.jetbrains.skia.paragraph.TextStyle
import kotlin.math.ceil

/** اتجاه النص: أول حرف له اتجاه، أو اتجاه ثابت */
interface TextDirectionHeuristic {
    fun isRtl(text: CharSequence, start: Int, count: Int): Boolean
}

object TextDirectionHeuristics {
    private fun firstStrong(text: CharSequence, start: Int, count: Int): Boolean? {
        for (i in start until (start + count).coerceAtMost(text.length)) {
            when (Character.getDirectionality(text[i])) {
                Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
                Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
            }
        }
        return null
    }

    val LTR = object : TextDirectionHeuristic { override fun isRtl(text: CharSequence, start: Int, count: Int) = false }
    val RTL = object : TextDirectionHeuristic { override fun isRtl(text: CharSequence, start: Int, count: Int) = true }
    val FIRSTSTRONG_LTR = object : TextDirectionHeuristic { override fun isRtl(text: CharSequence, start: Int, count: Int) = firstStrong(text, start, count) ?: false }
    val FIRSTSTRONG_RTL = object : TextDirectionHeuristic { override fun isRtl(text: CharSequence, start: Int, count: Int) = firstStrong(text, start, count) ?: true }
    val ANYRTL_LTR = object : TextDirectionHeuristic {
        override fun isRtl(text: CharSequence, start: Int, count: Int) = (start until (start + count).coerceAtMost(text.length)).any {
            Character.getDirectionality(text[it]).let { d -> d == Character.DIRECTIONALITY_RIGHT_TO_LEFT || d == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC }
        }
    }
}

object TextUtils {
    enum class TruncateAt { START, MIDDLE, END, MARQUEE }
}

object Layout {
    enum class Alignment { ALIGN_NORMAL, ALIGN_OPPOSITE, ALIGN_CENTER }
}

/** تشكيل النص بـ Skia (HarfBuzz): العربية المتصلة والاتجاهان وخصائص الخط مثل 'dlig' و 'tnum' */
internal object TextShaper {
    class Line(private val p: Paragraph, val width: Float, private val baseline: Float) {
        fun draw(c: org.jetbrains.skia.Canvas, x: Float, y: Float, @Suppress("UNUSED_PARAMETER") paint: Paint) {
            p.paint(c, x, y - baseline)
        }
    }

    fun features(settings: String?): Array<FontFeature> {
        if (settings.isNullOrBlank()) return emptyArray()
        return settings.split(',').mapNotNull { raw ->
            val t = raw.trim()
            val m = Regex("""^['"]?([A-Za-z0-9 ]{4})['"]?\s*(on|off|\d+)?$""").find(t) ?: return@mapNotNull null
            val v = when (val x = m.groupValues[2]) { "", "on" -> 1; "off" -> 0; else -> x.toInt() }
            FontFeature(m.groupValues[1], v)
        }.toTypedArray()
    }

    fun style(p: Paint): TextStyle = TextStyle().apply {
        color = p.color
        fontSize = p.textSize
        fontFamilies = arrayOf(p.face().family)
        if (p.letterSpacing != 0f) letterSpacing = p.letterSpacing * p.textSize
        val f = features(p.fontFeatureSettings)
        if (f.isNotEmpty()) addFontFeatures(f)
    }

    fun line(text: String, p: Paint): Line {
        val ps = ParagraphStyle().apply {
            textStyle = style(p)
            maxLinesCount = 1
        }
        val para = ParagraphBuilder(ps, Typeface.collection).pushStyle(style(p)).addText(text).build()
        para.layout(1e7f)
        return Line(para, para.maxIntrinsicWidth, para.alphabeticBaseline)
    }
}

/** نص متعدد الأسطر يلتف بعرض محدد (بديل StaticLayout) */
class StaticLayout private constructor(private val p: Paragraph, val width: Int) {
    val height: Int get() = ceil(p.height).toInt()
    val lineCount: Int get() = p.lineNumber.toInt()

    private val lines by lazy { p.lineMetrics }

    fun getLineWidth(line: Int): Float = lines.getOrNull(line)?.width?.toFloat() ?: 0f
    fun getLineTop(line: Int): Int = lines.getOrNull(line)?.let { (it.baseline - it.ascent).toInt() } ?: 0
    fun getLineBottom(line: Int): Int = lines.getOrNull(line)?.let { (it.baseline + it.descent).toInt() } ?: height
    fun getLineBaseline(line: Int): Int = lines.getOrNull(line)?.baseline?.toInt() ?: 0
    fun getLineMax(line: Int): Float = getLineWidth(line)

    fun draw(canvas: Canvas) { p.paint(canvas.sk, 0f, 0f) }

    class Builder private constructor(private val text: String, private val paint: Paint, private val width: Int) {
        private var align = Layout.Alignment.ALIGN_NORMAL
        private var dir: TextDirectionHeuristic = TextDirectionHeuristics.FIRSTSTRONG_LTR
        private var add = 0f
        private var mult = 1f
        private var maxLines = Int.MAX_VALUE
        private var ellipsize: TextUtils.TruncateAt? = null

        fun setAlignment(a: Layout.Alignment) = apply { align = a }
        fun setTextDirection(d: TextDirectionHeuristic) = apply { dir = d }
        fun setLineSpacing(spacingAdd: Float, spacingMult: Float) = apply { add = spacingAdd; mult = spacingMult }
        fun setIncludePad(@Suppress("UNUSED_PARAMETER") pad: Boolean) = this
        fun setMaxLines(n: Int) = apply { maxLines = n }
        fun setEllipsize(e: TextUtils.TruncateAt?) = apply { ellipsize = e }
        fun setBreakStrategy(@Suppress("UNUSED_PARAMETER") s: Int) = this
        fun setHyphenationFrequency(@Suppress("UNUSED_PARAMETER") f: Int) = this

        fun build(): StaticLayout {
            val rtl = dir.isRtl(text, 0, text.length)
            val ts = TextShaper.style(paint).apply {
                if (mult != 1f) height = mult
            }
            val ps = ParagraphStyle().apply {
                textStyle = ts
                direction = if (rtl) Direction.RTL else Direction.LTR
                alignment = when (align) {
                    Layout.Alignment.ALIGN_NORMAL -> Alignment.START
                    Layout.Alignment.ALIGN_OPPOSITE -> Alignment.END
                    Layout.Alignment.ALIGN_CENTER -> Alignment.CENTER
                }
                if (maxLines != Int.MAX_VALUE) maxLinesCount = maxLines
                if (ellipsize != null) ellipsis = "…"
            }
            val para = ParagraphBuilder(ps, Typeface.collection).pushStyle(ts).addText(text).build()
            para.layout(width.toFloat())
            return StaticLayout(para, width)
        }

        companion object {
            fun obtain(text: CharSequence, start: Int, end: Int, paint: Paint, width: Int): Builder =
                Builder(text.subSequence(start, end).toString(), paint, width)
        }
    }
}
