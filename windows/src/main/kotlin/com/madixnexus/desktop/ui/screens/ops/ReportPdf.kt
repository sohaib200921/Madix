package com.madixnexus.desktop.ui.screens.ops

import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.gfx.Canvas
import com.madixnexus.desktop.gfx.DashPathEffect
import com.madixnexus.desktop.gfx.Paint
import com.madixnexus.desktop.gfx.Path
import com.madixnexus.desktop.gfx.RectF
import com.madixnexus.desktop.gfx.Typeface
import com.madixnexus.desktop.gfx.Layout
import com.madixnexus.desktop.gfx.TextPaint
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import com.madixnexus.desktop.gfx.withClip
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Pdf
import com.madixnexus.desktop.core.PdfCanvas
import com.madixnexus.desktop.core.PdfFonts
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.data.FullReport
import com.madixnexus.desktop.data.ReportChart
import com.madixnexus.desktop.data.ReportColumn
import com.madixnexus.desktop.data.ReportNote
import com.madixnexus.desktop.data.ReportStat
import com.madixnexus.desktop.data.ReportTable
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

// ---------------------------------------------------------------------
// طباعة التقرير: مستند PDF أصلي بمقاس A4 كما يطبعه الموقع؛ ترويسة الشبكة وبطاقات الأرقام والرسم
// والجداول بإجمالياتها، والجدول الطويل يكمل في الصفحة التالية مع تكرار رأسه
// ---------------------------------------------------------------------

/** ما يُكتب في ترويسة المستند وتذييله */
internal data class ReportDoc(val network: String, val logo: Bitmap?, val title: String, val period: String, val prepared: String)

/** ترويسة التقرير كما في طباعة الموقع: «تقرير» ونوعه، والفترة واسمها، ووقت الإعداد ومن أعدّه */
internal fun reportDoc(r: FullReport, network: String, logo: Bitmap?, user: String?, now: LocalDateTime): ReportDoc {
    val preset = r.presets.firstOrNull { r.preset.isNotBlank() && it.key == r.preset }?.label
    return ReportDoc(
        network = network.ifBlank { "Madix Nexus" },
        logo = logo,
        title = "تقرير " + (r.types.firstOrNull { it.key == r.type }?.label ?: ""),
        period = listOfNotNull(periodText(r.from, r.to).takeIf { it.isNotBlank() }, preset).dots(),
        prepared = "أُعدّ في " + Fmt.ltr(now.format(PreparedFmt)) + (user?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
    )
}

private val PreparedFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

private const val INK = 0xFF0F172A.toInt()
private const val TEXT2 = 0xFF334155.toInt()
private const val MUTED = 0xFF64748B.toInt()
private const val FAINT = 0xFF94A3B8.toInt()
private const val LINE = 0xFFE2E8F0.toInt()
private const val LINE_STRONG = 0xFFCBD5E1.toInt()
private const val SOFT = 0xFFF4F6FA.toInt()
private const val HEAD = 0xFFEEF2F8.toInt()
private const val FOOT = 0xFFE6ECF6.toInt()
private const val ZEBRA = 0xFFFAFBFD.toInt()
private const val PRIMARY = 0xFF1D4ED8.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()
private val SERIES = intArrayOf(0xFF2563EB.toInt(), 0xFF7C3AED.toInt(), 0xFF0D9488.toInt(), 0xFFD97706.toInt(), 0xFF16A34A.toInt(), 0xFFDC2626.toInt())

private const val TAGLINE = "نظام إدارة الشبكات"

// هوامش الصفحة كما في الموقع: 12 مم أعلى، 11 مم جانبين، 14 مم أسفل
private const val LEFT = 31f
private const val RIGHT = Pdf.WIDTH - 31f
private const val WIDTH = RIGHT - LEFT
private const val TOP = 34f
private const val FOOT_TEXT = Pdf.HEIGHT - 40f - 10f
private const val FOOT_LINE = FOOT_TEXT - 7f
private const val LIMIT = FOOT_LINE - 10f
private const val NEXT_TOP = TOP + 22f
private const val LOGO = 36f

// الجداول
private const val TABLE_SIZE = 8.1f
private const val PAD_X = 5.25f
private const val PAD_Y = 3.75f
private const val HEAD_PAD_Y = 4.5f
private const val TITLE_H = 18f
private const val SECTION_GAP = 12f

/** مستند التقرير: صفحاته بقدر محتواه */
internal fun reportPdf(context: Context, r: FullReport, doc: ReportDoc): ByteArray {
    val pages = layout(context, r, doc)
    return Pdf.build(context, pages.size) { i -> drawPage(doc, pages, i) }
}

/** الصفحات نفسها صوراً بالرسم ذاته (للمعاينة والاختبار) */
internal fun reportBitmaps(context: Context, r: FullReport, doc: ReportDoc, scale: Float = 1.5f): List<Bitmap> {
    val pages = layout(context, r, doc)
    return pages.indices.map { i -> Pdf.bitmap(context, scale) { drawPage(doc, pages, i) } }
}

private typealias Op = PdfCanvas.() -> Unit

private fun layout(context: Context, r: FullReport, doc: ReportDoc): List<List<Op>> =
    ReportLayout(PdfCanvas(context, Canvas(Bitmap.createBitmap(1, 1)), PdfFonts(context)), r, doc).build()

private fun PdfCanvas.drawPage(doc: ReportDoc, pages: List<List<Op>>, i: Int) {
    if (i == 0) drawHead(doc) else drawRunningHead(doc)
    pages[i].forEach { op -> op() }
    drawFoot(doc, i, pages.size)
}

// ---------------------------------------------------------------------
// الترويسة والتذييل
// ---------------------------------------------------------------------

private const val BRAND_W = WIDTH * 0.5f - LOGO - 9f
private const val TITLE_W = WIDTH * 0.46f

/** ارتفاع الترويسة: الأعلى بين الشعار واسم الشبكة وصندوق العنوان */
private fun PdfCanvas.headHeight(doc: ReportDoc): Float {
    val brand = height(doc.network, BRAND_W, 12.75f, fonts.bold, maxLines = 2) + 1f + height(TAGLINE, BRAND_W, 8.25f)
    val title = height(doc.title, TITLE_W, 14.25f, fonts.bold, maxLines = 2) + 3f + height(doc.period, TITLE_W - 40f, 8.25f, fonts.medium, maxLines = 2)
    return max(LOGO, max(brand, title))
}

/** موضع خط الترويسة في الصفحة الأولى؛ المحتوى يبدأ بعده */
private fun headBottom(m: PdfCanvas, doc: ReportDoc): Float = TOP + m.headHeight(doc) + 9f

private fun PdfCanvas.drawHead(doc: ReportDoc) {
    // شعار الشبكة، أو أول حرف من اسمها كما في الموقع
    val logo = doc.logo
    if (logo != null && logo.width > 0 && logo.height > 0) {
        val ratio = logo.width.toFloat() / logo.height
        val w = if (ratio >= 1f) LOGO else LOGO * ratio
        val h = if (ratio >= 1f) LOGO / ratio else LOGO
        val box = RectF(RIGHT - LOGO, TOP, RIGHT, TOP + LOGO)
        val dst = RectF(box.centerX() - w / 2f, box.centerY() - h / 2f, box.centerX() + w / 2f, box.centerY() + h / 2f)
        canvas.withClip(Path().apply { addRoundRect(box, 9.75f, 9.75f, Path.Direction.CW) }) {
            drawBitmap(logo, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
    } else {
        rect(RIGHT - LOGO, TOP, RIGHT, TOP + LOGO, PRIMARY, 9.75f)
        val initial = doc.network.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "N"
        val ih = height(initial, LOGO, 17f, fonts.display)
        text(initial, RIGHT - LOGO, TOP + (LOGO - ih) / 2f, LOGO, 17f, WHITE, fonts.display, align = Layout.Alignment.ALIGN_CENTER)
    }
    val bx = RIGHT - LOGO - 9f - BRAND_W
    val nameH = height(doc.network, BRAND_W, 12.75f, fonts.bold, maxLines = 2)
    val tagH = height(TAGLINE, BRAND_W, 8.25f)
    var by = TOP + max(0f, (LOGO - nameH - 1f - tagH) / 2f)
    by += text(doc.network, bx, by, BRAND_W, 12.75f, INK, fonts.bold, maxLines = 2) + 1f
    text(TAGLINE, bx, by, BRAND_W, 8.25f, MUTED)

    // العنوان والفترة في نهاية السطر
    val th = text(doc.title, LEFT, TOP, TITLE_W, 14.25f, PRIMARY, fonts.bold, align = Layout.Alignment.ALIGN_OPPOSITE, maxLines = 2)
    if (doc.period.isNotBlank()) {
        val label = "الفترة:"
        val lw = measure(label, 8.25f) + 2f
        val vw = min(measure(doc.period, 8.25f, fonts.medium) + 2f, TITLE_W - lw - 4f)
        text(doc.period, LEFT, TOP + th + 3f, vw, 8.25f, INK, fonts.medium, maxLines = 2)
        text(label, LEFT + vw + 4f, TOP + th + 3f, lw, 8.25f, MUTED, maxLines = 1)
    }
    val lineY = headBottom(this, doc)
    line(LEFT, lineY, RIGHT, lineY, PRIMARY, 1.5f)
}

/** ترويسة مختصرة لما بعد الصفحة الأولى */
private fun PdfCanvas.drawRunningHead(doc: ReportDoc) {
    text(doc.network, RIGHT - WIDTH * 0.5f, TOP, WIDTH * 0.5f, 8f, TEXT2, fonts.bold, maxLines = 1)
    val sub = if (doc.period.isBlank()) doc.title else doc.title + " · " + doc.period
    text(sub, LEFT, TOP + 0.5f, WIDTH * 0.48f, 7.5f, MUTED, align = Layout.Alignment.ALIGN_OPPOSITE, maxLines = 1)
    line(LEFT, TOP + 14f, RIGHT, TOP + 14f, LINE, 0.75f)
}

private fun PdfCanvas.drawFoot(doc: ReportDoc, page: Int, pages: Int) {
    line(LEFT, FOOT_LINE, RIGHT, FOOT_LINE, LINE, 0.75f)
    text(doc.prepared, RIGHT - WIDTH * 0.42f, FOOT_TEXT, WIDTH * 0.42f, 7.5f, MUTED, maxLines = 1)
    if (pages > 1) {
        text("صفحة ${page + 1} من $pages", LEFT + WIDTH * 0.36f, FOOT_TEXT, WIDTH * 0.2f, 7.5f, FAINT, align = Layout.Alignment.ALIGN_CENTER, maxLines = 1)
    }
    val powered = "Powered by"
    val pw = measure(powered, 7.5f)
    text(powered, LEFT, FOOT_TEXT + 0.5f, pw + 2f, 7.5f, MUTED, rtl = false)
    mark(LEFT + pw + 4f, FOOT_TEXT, 10f)
    text("Madix Nexus", LEFT + pw + 17f, FOOT_TEXT + 0.5f, 80f, 7.5f, TEXT2, fonts.bold, rtl = false)
}

// ---------------------------------------------------------------------
// المحتوى: يُرتَّب أولاً على صفحات ثم يُرسم
// ---------------------------------------------------------------------

/** قياس سريع لعرض النص بسطر واحد دون إنشاء أداة لكل قياس */
private class Meter(fonts: PdfFonts) {
    private val paints = HashMap<Typeface, TextPaint>()
    private val regular = fonts.regular

    fun width(text: String, size: Float, face: Typeface = regular): Float {
        val p = paints.getOrPut(face) { TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face } }
        p.textSize = size
        return p.measureText(text)
    }
}

/** أعمدة جدول بعد ملاءمتها لعرض الصفحة: حجم الخط وهامش الخلية وعرض كل عمود */
private class ColumnFit(val size: Float, val pad: Float, val widths: FloatArray, val nowrap: BooleanArray)

/** هامش الخلية الأفقي يصغر مع الخط في الجداول العريضة */
private fun padFor(size: Float) = max(3f, PAD_X * size / TABLE_SIZE)

private fun hasData(ch: ReportChart) = ch.labels.isNotEmpty() && ch.datasets.any { ds -> ds.data.any { it != 0.0 } }

private class ReportLayout(private val m: PdfCanvas, private val r: FullReport, doc: ReportDoc) {
    private val fonts = m.fonts
    private val meter = Meter(fonts)
    private val pages = mutableListOf(mutableListOf<Op>())
    private var y = headBottom(m, doc) + 10.5f

    fun build(): List<List<Op>> {
        val body = r.report
        if (body.stats.isNotEmpty()) stats(body.stats)
        if (body.insights.isNotEmpty()) notes(body.insights)
        body.chart?.takeIf { hasData(it) }?.let { chart(it) }
        val tables = body.tables.filter { it.rows.isNotEmpty() && it.columns.isNotEmpty() }
        if (tables.isEmpty()) empty() else tables.forEach { table(it) }
        return pages
    }

    private fun add(op: Op) {
        pages.last().add(op)
    }

    private fun fits(h: Float) = y + h <= LIMIT

    private fun next() {
        pages.add(mutableListOf())
        y = NEXT_TOP
    }

    // البطاقات: أربعة أعمدة كما في الموقع
    private fun stats(stats: List<ReportStat>) {
        val cols = 4
        val gap = 6f
        val boxW = (WIDTH - gap * (cols - 1)) / cols
        val padX = 8.25f
        val padY = 6.75f
        val inner = boxW - padX * 2
        stats.chunked(cols).forEach { row ->
            val h = row.maxOf { st ->
                padY * 2 + m.height(st.label, inner, 7.9f, maxLines = 1) + 1.5f + m.height(st.value, inner, 12f, fonts.bold, maxLines = 1) +
                    if (st.meta.isNotBlank()) m.height(st.meta, inner, 7.5f, maxLines = 2) else 0f
            }
            if (!fits(h)) next()
            val top = y
            row.forEachIndexed { i, st ->
                val right = RIGHT - i * (boxW + gap)
                val left = right - boxW
                add {
                    rect(left, top, right, top + h, SOFT, 7.5f)
                    frame(left, top, right, top + h, LINE, 7.5f, 0.75f)
                    var ty = top + padY
                    ty += text(st.label, left + padX, ty, inner, 7.9f, MUTED, maxLines = 1) + 1.5f
                    ty += text(st.value, left + padX, ty, inner, 12f, INK, fonts.bold, maxLines = 1)
                    if (st.meta.isNotBlank()) text(st.meta, left + padX, ty, inner, 7.5f, MUTED, maxLines = 2)
                }
            }
            y += h + gap
        }
        y += SECTION_GAP - gap
    }

    // ملاحظات الفترة: نقاط تحت عنوانها
    private fun notes(notes: List<ReportNote>) {
        val inner = WIDTH - 12f
        val heights = notes.map { m.height(it.text, inner, 8.6f) }
        val h = TITLE_H + heights.sumOf { it.toDouble() }.toFloat() + 4f * notes.size
        if (!fits(h)) next()
        val top = y
        add {
            rect(RIGHT - 3f, top + 2f, RIGHT, top + 13.25f, PRIMARY, 1.5f)
            text("ملاحظات الفترة", LEFT, top, WIDTH - 9f, 9.75f, INK, fonts.bold, maxLines = 1)
            var ty = top + TITLE_H
            notes.forEachIndexed { i, n ->
                rect(RIGHT - 5.5f, ty + 4.4f, RIGHT - 2f, ty + 7.9f, PRIMARY, 1.75f)
                text(n.text, LEFT, ty, inner, 8.6f, TEXT2)
                ty += heights[i] + 4f
            }
        }
        y += h + SECTION_GAP
    }

    // الرسم في إطار، ووسيلة الإيضاح فوقه
    private fun chart(ch: ReportChart) {
        val pad = 7.5f
        val legend = legendRows(ch, WIDTH - pad * 2)
        val legendH = legend.size * 13f
        val plotH = 150f
        val h = pad + legendH + 6f + plotH + 14f + pad
        if (!fits(h)) next()
        val top = y
        add {
            frame(LEFT, top, RIGHT, top + h, LINE, 7.5f, 0.75f)
            legend.forEachIndexed { row, items ->
                var x = RIGHT - pad
                val ly = top + pad + row * 13f
                items.forEach { (i, w) ->
                    val ds = ch.datasets[i]
                    val color = SERIES[i % SERIES.size]
                    if (ds.line) rect(x - 10f, ly + 4.2f, x, ly + 6.6f, color, 1.2f) else rect(x - 7f, ly + 2f, x, ly + 9f, color, 1.8f)
                    text(ds.label, x - w, ly, w - 13f, 7.5f, TEXT2, maxLines = 1)
                    x -= w + 10f
                }
            }
            plot(ch, LEFT + pad, RIGHT - pad, top + pad + legendH + 6f, plotH)
        }
        y += h + SECTION_GAP
    }

    /** عناصر وسيلة الإيضاح موزعة على أسطر بعرض الإطار: (رقم المجموعة، عرض العنصر) */
    private fun legendRows(ch: ReportChart, width: Float): List<List<Pair<Int, Float>>> {
        val rows = mutableListOf(mutableListOf<Pair<Int, Float>>())
        var used = 0f
        ch.datasets.forEachIndexed { i, ds ->
            val w = min(meter.width(ds.label, 7.5f) + 15f, width)
            if (used > 0f && used + w > width) {
                rows.add(mutableListOf())
                used = 0f
            }
            rows.last().add(i to w)
            used += w + 10f
        }
        return rows
    }

    private fun empty() {
        val h = 70f
        if (!fits(h)) next()
        val top = y
        add {
            val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
                color = LINE_STRONG
                pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
            }
            canvas.drawRoundRect(LEFT, top, RIGHT, top + h, 7.5f, 7.5f, dash)
            text("لا توجد بيانات في هذه الفترة.", LEFT, top + 28f, WIDTH, 9f, MUTED, align = Layout.Alignment.ALIGN_CENTER)
        }
        y += h + SECTION_GAP
    }

    // الجداول: العنوان وعدد الأسطر، ثم رأس يتكرر في كل صفحة، والإجمالي في آخره
    private fun table(t: ReportTable) {
        val cols = t.columns
        val texts = t.rows.map { row -> cols.mapIndexed { i, col -> cellText(row.getOrNull(i), col.kind, r.currency) } }
        val total = t.total?.let { tot ->
            cols.mapIndexed { i, col ->
                val v = prim(tot.getOrNull(i))
                when {
                    v == null -> ""
                    i == 0 -> v.content
                    else -> cellText(v, col.kind, r.currency)
                }
            }
        }
        val fit = fitColumns(cols, texts, total)
        val size = fit.size
        val one = m.height("Ag", 100f, size)
        val headH = cols.indices.maxOf { i -> m.height(cols[i].label, fit.widths[i] - fit.pad * 2, size, fonts.bold, maxLines = 3) } + HEAD_PAD_Y * 2
        val heights = texts.map { rowHeight(it, fit, fonts.regular, one) }
        val totalH = total?.let { rowHeight(it, fit, fonts.bold, one) } ?: 0f
        val whole = TITLE_H + headH + heights.sum() + totalH
        val firstRows = heights.take(3).sum()
        // الجدول القصير لا ينقسم بين صفحتين، والطويل يبدأ حيث يتسع لعنوانه ورأسه وأول أسطره
        if (!fits(whole) && (t.rows.size <= 24 && whole <= LIMIT - NEXT_TOP || !fits(TITLE_H + headH + firstRows))) next()

        val titleTop = y
        val count = t.rows.size.toString()
        add {
            rect(RIGHT - 3f, titleTop + 2f, RIGHT, titleTop + 13.25f, PRIMARY, 1.5f)
            val tw = min(measure(t.title, 9.75f, fonts.bold) + 2f, WIDTH - 60f)
            text(t.title, RIGHT - 9f - tw, titleTop, tw, 9.75f, INK, fonts.bold, maxLines = 1)
            val cw = measure(count, 7.9f, fonts.medium) + 11f
            val cx = RIGHT - 9f - tw - 6f - cw
            rect(cx, titleTop + 1.5f, cx + cw, titleTop + 13.5f, SOFT, 6f)
            frame(cx, titleTop + 1.5f, cx + cw, titleTop + 13.5f, LINE, 6f, 0.75f)
            text(count, cx, titleTop + 3f, cw, 7.9f, MUTED, fonts.medium, align = Layout.Alignment.ALIGN_CENTER, rtl = false)
        }
        y += TITLE_H

        fun header() {
            val top = y
            add {
                rect(LEFT, top, RIGHT, top + headH, HEAD)
                line(LEFT, top + headH, RIGHT, top + headH, LINE_STRONG, 0.75f)
                cols.forEachIndexed { i, col -> cell(col.label, i, cols, fit, top, HEAD_PAD_Y, TEXT2, fonts.bold, 3, header = true) }
            }
            y += headH
        }
        header()
        texts.forEachIndexed { index, row ->
            val h = heights[index]
            if (!fits(h)) {
                next()
                header()
            }
            val top = y
            add {
                if (index % 2 == 1) rect(LEFT, top, RIGHT, top + h, ZEBRA)
                line(LEFT, top + h, RIGHT, top + h, LINE, 0.75f)
                row.forEachIndexed { i, v -> cell(v, i, cols, fit, top, PAD_Y, if (v == "—") FAINT else INK, fonts.regular, 3) }
            }
            y += h
        }
        if (total != null) {
            if (!fits(totalH)) {
                next()
                header()
            }
            val top = y
            add {
                rect(LEFT, top, RIGHT, top + totalH, FOOT)
                line(LEFT, top, RIGHT, top, FAINT, 1.1f)
                total.forEachIndexed { i, v -> cell(v, i, cols, fit, top, PAD_Y, INK, fonts.bold, 3) }
            }
            y += totalH
        }
        y += SECTION_GAP
    }

    private fun rowHeight(row: List<String>, fit: ColumnFit, face: Typeface, one: Float): Float {
        var h = one
        row.forEachIndexed { i, v ->
            val inner = fit.widths[i] - fit.pad * 2
            if (!fit.nowrap[i] && meter.width(v, fit.size, face) > inner) h = max(h, m.height(v, inner, fit.size, face, maxLines = 3))
        }
        return h + PAD_Y * 2
    }

    /**
     * عرض الأعمدة: عرض محتواها إن اتسعت الصفحة لها مع توزيع الباقي بنسبتها، وإلا يصغر الخط درجة بعد درجة
     * وتلتف النصوص الطويلة بينما تبقى الأرقام والتواريخ على سطر واحد
     */
    private fun fitColumns(cols: List<ReportColumn>, texts: List<List<String>>, total: List<String>?): ColumnFit {
        val nowrap = BooleanArray(cols.size) { cols[it].kind in NumericKinds || cols[it].kind == "mono" || cols[it].kind == "datetime" }
        // العرض يُقاس بالحجم نفسه في كل درجة: تصغير القياس بالنسبة لا يطابق الخط الصغير تماماً
        fun body(size: Float) = FloatArray(cols.size) { i ->
            var w = 0f
            texts.forEach { row -> w = max(w, meter.width(row[i], size)) }
            total?.let { w = max(w, meter.width(it[i], size, fonts.bold)) }
            w
        }
        fun heads(size: Float) = listOf(
            FloatArray(cols.size) { meter.width(cols[it].label, size, fonts.bold) },
            FloatArray(cols.size) { i -> cols[i].label.split(' ').maxOfOrNull { meter.width(it, size, fonts.bold) } ?: 0f },
        )
        for (size in floatArrayOf(TABLE_SIZE, 7.6f, 7.1f, 6.6f, 6.1f, 5.6f)) {
            val pad = padFor(size)
            val values = body(size)
            // الرؤوس على سطر واحد إن اتسعت، وإلا تلتف قبل أن يصغر الخط
            for (head in heads(size)) {
                val natural = FloatArray(cols.size) { max(values[it], head[it]) + 2f + pad * 2 }
                val sum = natural.sum()
                if (sum <= WIDTH) {
                    val k = WIDTH / sum
                    return ColumnFit(size, pad, FloatArray(cols.size) { natural[it] * k }, nowrap)
                }
                val flexible = natural.indices.filter { !nowrap[it] }
                val fixed = natural.indices.filter { nowrap[it] }.sumOf { natural[it].toDouble() }.toFloat()
                val mins = flexible.sumOf { min(natural[it], 64f).toDouble() }.toFloat()
                if (flexible.isNotEmpty() && fixed + mins <= WIDTH) {
                    // كل عمود نصي يأخذ من المتاح بنسبة محتواه، دون أن يقل عن حده الأدنى
                    val widths = natural.copyOf()
                    var room = WIDTH - fixed
                    var pool = flexible.sumOf { natural[it].toDouble() }.toFloat()
                    flexible.sortedBy { natural[it] }.forEach { i ->
                        val share = min(natural[i], max(min(natural[i], 64f), room * natural[i] / pool))
                        widths[i] = share
                        room -= share
                        pool -= natural[i]
                    }
                    return ColumnFit(size, pad, widths, nowrap)
                }
            }
        }
        // جدول عريض جداً: أصغر خط وعرض متناسب، وما لا يتسع يلتف
        val size = 5.6f
        val pad = padFor(size)
        val values = body(size)
        val head = heads(size)[1]
        val natural = FloatArray(cols.size) { max(values[it], head[it]) + 2f + pad * 2 }
        val k = WIDTH / natural.sum()
        return ColumnFit(size, pad, FloatArray(cols.size) { natural[it] * k }, BooleanArray(cols.size))
    }
}

/**
 * خلية جدول كما في الموقع: العمود الأول يمين الصفحة، والأرقام إلى نهاية الخلية (يسارها) وتُقرأ من اليسار
 * كقيمة مع عملتها أو وحدتها، والنص الثابت (mono) من اليسار إلى اليمين في بداية الخلية
 */
private fun PdfCanvas.cell(
    value: String,
    i: Int,
    cols: List<ReportColumn>,
    fit: ColumnFit,
    top: Float,
    padY: Float,
    color: Int,
    face: Typeface,
    maxLines: Int,
    header: Boolean = false,
) {
    if (value.isEmpty()) return
    var right = RIGHT
    for (k in 0 until i) right -= fit.widths[k]
    val w = fit.widths[i]
    val kind = cols[i].kind
    val numeric = kind in NumericKinds
    val arabic = value.any { Character.getDirectionality(it) == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC }
    val ltr = !header && numeric && !arabic
    text(
        if (!header && kind == "mono") Fmt.ltr(value) else value, right - w + fit.pad, top + padY, w - fit.pad * 2, fit.size, color, face,
        align = if (numeric && !ltr) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL,
        rtl = !ltr, maxLines = if (!header && fit.nowrap[i]) 1 else maxLines,
    )
}

// ---------------------------------------------------------------------
// الرسم: الأعمدة مجمّعة والخطوط فوقها، والزمن يتقدم من اليسار إلى اليمين كما في التطبيق والموقع
// ---------------------------------------------------------------------

private fun PdfCanvas.plot(ch: ReportChart, left0: Float, right: Float, top: Float, h: Float) {
    val n = ch.labels.size
    val axisW = 34f
    val left = left0 + axisW
    val w = right - left
    val bars = ch.datasets.withIndex().filter { !it.value.line }
    val lines = ch.datasets.withIndex().filter { it.value.line }
    val scale = ChartScale(bars.flatMap { it.value.data }, lines.flatMap { it.value.data }, ch.format == "bytes")
    val hi = scale.hi
    val lo = scale.lo
    fun y(v: Double): Float = top + ((hi - v) / (hi - lo) * h).toFloat()
    fun yLine(v: Double): Float = if (!scale.separate) y(v) else top + ((scale.lineHi - v) / ((scale.lineHi - scale.lineLo).takeIf { it > 0 } ?: 1.0) * h).toFloat()

    val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.6f
        color = LINE
        pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f)
    }
    scale.ticks.forEach { v ->
        val yy = y(v)
        if (v == 0.0) line(left, yy, right, yy, LINE_STRONG, 0.6f) else canvas.drawLine(left, yy, right, yy, dash)
        text(axisValue(ch.format, v, hi), left0, yy - 4.5f, axisW - 5f, 6.5f, FAINT, align = Layout.Alignment.ALIGN_OPPOSITE, rtl = false, maxLines = 1)
    }
    if (lo < 0) line(left, y(0.0), right, y(0.0), LINE_STRONG, 0.75f)
    val slot = w / n
    if (bars.isNotEmpty()) {
        val gap = if (bars.size > 1) 1.2f else 0f
        val bw = min((slot * 0.74f - gap * (bars.size - 1)) / bars.size, 12f).coerceAtLeast(0.8f)
        val groupW = bw * bars.size + gap * (bars.size - 1)
        for (i in 0 until n) {
            val x0 = left + slot * i + (slot - groupW) / 2
            bars.forEachIndexed { bi, (di, ds) ->
                val v = ds.data.getOrElse(i) { 0.0 }
                if (v == 0.0) return@forEachIndexed
                val yTop = y(max(v, 0.0))
                val hh = max(y(min(v, 0.0)) - yTop, 0.8f)
                val x = x0 + bi * (bw + gap)
                rect(x, yTop, x + bw, yTop + hh, SERIES[di % SERIES.size], min(min(bw / 2f, hh / 2f), 2f))
            }
        }
    }
    lines.forEach { (di, ds) ->
        val color = SERIES[di % SERIES.size]
        val xs = FloatArray(n) { left + slot * it + slot / 2 }
        val ys = FloatArray(n) { yLine(ds.data.getOrElse(it) { 0.0 }) }
        if (n == 1) {
            circle(xs[0], ys[0], 2.5f, color)
            return@forEach
        }
        val path = Path().apply {
            moveTo(xs[0], ys[0])
            for (k in 1 until n) {
                val mx = (xs[k - 1] + xs[k]) / 2f
                cubicTo(mx, ys[k - 1], mx, ys[k], xs[k], ys[k])
            }
        }
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                this.color = color
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            },
        )
    }
    // تسميات المحور الأفقي بقدر ما يتسع دون تداخل
    val labelW = 44f
    val fit = max(1.0, floor(w / labelW.toDouble()))
    val step = max(1, ceil(n / fit).toInt())
    for (i in 0 until n step step) {
        val raw = ch.labels[i]
        val label = if (raw.length > 14) raw.take(13) + "…" else raw
        val cx = left + slot * i + slot / 2
        val x = (cx - labelW / 2f).coerceIn(left - 6f, right - labelW + 6f)
        text(label, x, top + h + 4f, labelW, 6.5f, FAINT, align = Layout.Alignment.ALIGN_CENTER, maxLines = 1)
    }
}
