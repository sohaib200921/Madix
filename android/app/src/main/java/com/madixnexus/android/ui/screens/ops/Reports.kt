package com.madixnexus.android.ui.screens.ops

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.CardSheet
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Pdf
import com.madixnexus.android.core.Share
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.FullReport
import com.madixnexus.android.data.Heatmap
import com.madixnexus.android.data.ReportChart
import com.madixnexus.android.data.ReportColumn
import com.madixnexus.android.data.ReportNote
import com.madixnexus.android.data.ReportStat
import com.madixnexus.android.data.ReportTable
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.ExportSheet
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.TileShape
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.nice
import com.madixnexus.android.ui.components.niceBytes
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberExporter
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.YearReviewR
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import java.time.LocalDate
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/** التقارير: الأنواع التسعة كما في الموقع، بفترات جاهزة أو مخصصة، مع رسم وخريطة ذروة وجداول قابلة للتصدير */
@Composable
fun ReportsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val loader = rememberParamLoader("reports", mapOf("type" to "", "preset" to "30d", "from" to "", "to" to "")) { p ->
        app.repo.reportRun(p.s("type"), p.s("preset"), p.s("from"), p.s("to"))
    }
    val load by loader.state.collectAsState()
    var custom by rememberSaveable { mutableStateOf(false) }
    var exportTable by rememberSaveable { mutableStateOf<Int?>(null) }
    var printing by rememberSaveable { mutableStateOf(false) }
    val exporter = rememberExporter()
    val d = load.data
    val dim = if (load.loading && d != null) 0.45f else 1f

    Screen(
        "التقارير",
        subtitle = d?.let { periodText(it.from, it.to) },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (d != null) RoundIcon(Lucide.Printer, { printing = true }, tint = c.text)
            if (s.can("reports.view", "reports.financial")) RoundIcon(Lucide.Sparkles, { nav.navigate(YearReviewR()) }, tint = c.violet)
        },
    ) {
        if (d != null) {
            if (d.types.size > 1) {
                item(key = "types") {
                    Rail(d.types, { it.key == d.type }, { it.label }, { loader.set("type", it.key) }, icon = { lucideIcon(it.icon) })
                }
            }
            item(key = "period") {
                val presets = d.presets.map { it.key to it.label } + ("" to if (d.preset == "") periodText(d.from, d.to) else "فترة مخصصة")
                Rail(
                    presets, { it.first == d.preset }, { it.second },
                    { if (it.first == "") custom = true else loader.setAll(mapOf("preset" to it.first, "from" to "", "to" to "")) },
                    icon = { if (it.first == "") Lucide.CalendarDays else Lucide.Clock }, small = true,
                )
            }
        }
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 120.dp) { r ->
            val body = r.report
            if (body.stats.isNotEmpty()) {
                item(key = "stats:${r.type}") {
                    Box(Modifier.alpha(dim)) { Grid(body.stats, columns = 2) { st, m -> StatCard(st, m) } }
                }
            }
            if (body.insights.isNotEmpty()) item(key = "notes:${r.type}") { NotesCard(body.insights, Modifier.alpha(dim)) }
            body.chart?.let { ch -> item(key = "chart:${r.type}") { ChartCard(ch, r.currency, Modifier.alpha(dim)) } }
            body.heatmap?.let { h -> item(key = "heat:${r.type}") { HeatCard(h, Modifier.alpha(dim)) } }
            body.tables.forEachIndexed { i, t ->
                item(key = "table:${r.type}:$i") { TableCard(t, r, i, exporter.busy, { exportTable = i }, Modifier.alpha(dim)) }
            }
        }
    }

    if (custom) {
        val cur = d
        RangeSheet(cur?.from.orEmpty(), cur?.to.orEmpty(), onDismiss = { custom = false }) { from, to ->
            custom = false
            loader.setAll(mapOf("preset" to "", "from" to from, "to" to to))
        }
    }
    val table = exportTable?.let { i -> d?.report?.tables?.getOrNull(i)?.let { i to it } }
    if (d != null && table != null) {
        ExportSheet(table.second.title, { exportTable = null }) { csv ->
            exportTable = null
            exporter.export("reports/export", reportQuery(d) + ("t" to table.first), csv)
        }
    }
    if (printing && d != null) PrintSheet(d) { printing = false }
}

/** الفترة كما يفهمها الخادم: الجاهزة باسمها، والمخصصة بتاريخيها */
internal fun reportQuery(r: FullReport): Map<String, Any?> =
    mapOf("type" to r.type) + if (r.preset.isNotBlank()) mapOf("preset" to r.preset) else mapOf("from" to r.from, "to" to r.to)

/** طباعة التقرير PDF أصلي: طباعة مباشرة أو مشاركة أو فتح */
@Composable
private fun PrintSheet(r: FullReport, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val context = LocalContext.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    var busy by remember { mutableStateOf<String?>(null) }

    fun run(kind: String) {
        if (busy != null) return
        busy = kind
        scope.launch {
            try {
                val logo = s.network?.logo?.takeIf { it.isNotBlank() }?.let { url ->
                    runCatching { app.repo.image(url) }.getOrNull()?.let { CardSheet.decode(it, 400) }
                }
                val doc = reportDoc(r, s.network?.name.orEmpty(), logo, s.user?.name, Fmt.now())
                val bytes = withContext(Dispatchers.Default) { reportPdf(context, r, doc) }
                val name = "report-${r.type}-${r.from}-${r.to}.pdf"
                when (kind) {
                    "print" -> if (!Pdf.print(context, name, bytes)) notice.error("تعذّرت الطباعة على هذا الجهاز.")
                    "open" -> Share.view(context, name, bytes, "application/pdf")
                    else -> Share.file(context, name, bytes, "application/pdf")
                }
                onDismiss()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                notice.error(e.friendly())
            } finally {
                busy = null
            }
        }
    }

    Sheet("طباعة التقرير", onDismiss) {
        Button("طباعة", { run("print") }, Modifier.fillMaxWidth(), icon = Lucide.Printer, loading = busy == "print")
        Spacer(Modifier.height(10.dp))
        Button("مشاركة PDF", { run("share") }, Modifier.fillMaxWidth(), icon = Lucide.Share2, tone = Tone.Neutral, loading = busy == "share")
        Spacer(Modifier.height(10.dp))
        Button("فتح", { run("open") }, Modifier.fillMaxWidth(), icon = Lucide.Maximize2, tone = Tone.Neutral, loading = busy == "open")
    }
}

internal fun periodText(from: String, to: String): String =
    if (from.isBlank()) "" else if (from == to) Fmt.date(from) else "${Fmt.date(from)} — ${Fmt.date(to)}"

@Composable
private fun RangeSheet(from0: String, to0: String, onDismiss: () -> Unit, onApply: (String, String) -> Unit) {
    var from by rememberSaveable { mutableStateOf(from0) }
    var to by rememberSaveable { mutableStateOf(to0) }
    val today = Fmt.today()
    Sheet("فترة مخصصة", onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField(from, { from = it }, "من", Modifier.weight(1f))
            DateField(to, { to = it }, "إلى", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        val quick = listOf(
            "هذا الأسبوع" to (today.minusDays(today.dayOfWeek.value % 7L) to today),
            "آخر 90 يوماً" to (today.minusDays(89) to today),
            "السنة الماضية" to (LocalDate.of(today.year - 1, 1, 1) to LocalDate.of(today.year - 1, 12, 31)),
        )
        Rail(quick, { it.second.first.toString() == from && it.second.second.toString() == to }, { it.first }, {
            from = it.second.first.toString(); to = it.second.second.toString()
        }, small = true)
        Spacer(Modifier.height(18.dp))
        Button(
            "عرض", { val (a, b) = if (from <= to) from to to else to to from; onApply(a, b) }, Modifier.fillMaxWidth(),
            icon = Lucide.ChartColumn, enabled = from.isNotBlank() && to.isNotBlank(),
        )
    }
}

// ---------------------------------------------------------------------
// الأرقام الملخصة
// ---------------------------------------------------------------------

@Composable
private fun StatCard(st: ReportStat, modifier: Modifier) {
    val c = Theme.c
    val tint = toneColor(c, st.tone)
    Glass(modifier, shape = TileShape, padding = PaddingValues(14.dp), tint = tint) {
        IconOrb(lucideIcon(st.icon), tint, size = 32.dp)
        Spacer(Modifier.height(12.dp))
        FitText(st.value, Theme.t.number, c.text)
        Spacer(Modifier.height(2.dp))
        Text(st.label, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (st.meta.isNotBlank()) Text(st.meta, style = Theme.t.caption, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** ملاحظات مكتوبة من أرقام الفترة (التقارير الذكية) */
@Composable
private fun NotesCard(notes: List<ReportNote>, modifier: Modifier) {
    val c = Theme.c
    Box(modifier) {
        Panel(Lucide.Sparkles, "ملاحظات الفترة") {
            notes.forEachIndexed { i, n ->
                if (i > 0) Hairline()
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconOrb(lucideIcon(n.icon), toneColor(c, n.tone), size = 32.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(n.text, style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// الرسم: أعمدة مجمّعة مع خطوط فوقها
// ---------------------------------------------------------------------

private fun chartValue(format: String, v: Double, currency: String): String = when (format) {
    "money" -> Fmt.money(v, currency)
    "bytes" -> Fmt.bytes(v.toLong())
    else -> Fmt.num(v)
}

/** قيمة على المحور؛ top أعلى المحور، فتُكتب قيمه كلها بوحدة واحدة */
internal fun axisValue(format: String, v: Double, top: Double): String = when (format) {
    "bytes" -> Fmt.bytes(v.toLong())
    else -> Fmt.compact(v, top)
}

@Composable
private fun ChartCard(ch: ReportChart, currency: String, modifier: Modifier) {
    val c = Theme.c
    val colors = listOf(c.primary, c.violet, c.accent, c.warning, c.success, c.danger)
    var selected by remember(ch) { mutableStateOf<Int?>(null) }
    Glass(modifier.fillMaxWidth(), padding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                selected?.let { ch.labels.getOrNull(it) } ?: "",
                style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 1,
            )
        }
        Chips {
            ch.datasets.forEachIndexed { i, ds ->
                val color = colors[i % colors.size]
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.10f)).padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (ds.line) Box(Modifier.width(12.dp).height(3.dp).clip(CircleShape).background(color))
                    else Box(Modifier.size(9.dp).clip(RoundedCornerShape(3.dp)).background(color))
                    Spacer(Modifier.width(6.dp))
                    Text(ds.label, style = Theme.t.caption, color = c.textDim, maxLines = 1)
                    selected?.let { idx ->
                        Spacer(Modifier.width(6.dp))
                        Text(chartValue(ch.format, ds.data.getOrElse(idx) { 0.0 }, currency), style = Theme.t.label, color = color, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        ComboChart(ch, colors, selected, { selected = it })
    }
}

/**
 * مقياس الرسم: الخطوط بمقياس مستقل إن اختلف مداها كثيراً عن الأعمدة (مثل المتصلين مقابل الميغابت)،
 * وإلا تشاركها المحور فيتسع لقيمها كلها، ومنها الصافي السالب تحت الصفر. وحدّاه وخطوطه (ticks) أرقام مستديرة
 */
internal class ChartScale(bars: List<Double>, lines: List<Double>, bytes: Boolean = false) {
    private val barHi = max(bars.maxOrNull() ?: 0.0, 0.0)
    private val barLo = min(bars.minOrNull() ?: 0.0, 0.0)
    val lineHi = max(lines.maxOrNull() ?: 0.0, 0.0)
    val lineLo = min(lines.minOrNull() ?: 0.0, 0.0)
    val separate = bars.isNotEmpty() && lines.isNotEmpty() && barHi > 0 && lineHi > 0 && (lineHi / barHi > 4 || lineHi / barHi < 0.25)
    private val top = if (bars.isEmpty()) lineHi else if (separate) barHi else max(barHi, lineHi)
    private val low = if (bars.isEmpty()) lineLo else if (separate) barLo else min(barLo, lineLo)

    /** قيم خطوط الإرشاد من الأدنى إلى الأعلى؛ الأعداد الصحيحة خطوتها واحد على الأقل، والفارغ خطه الصفر وحده */
    val ticks: List<Double> = run {
        if (top <= low) return@run listOf(0.0)
        val whole = (bars + lines).all { it == floor(it) }
        val step = ((top - low) / 4).let { if (bytes) niceBytes(it) else nice(it) }.let { if (whole) max(it, 1.0) else it }
        (floor(low / step + 1e-9).toInt()..ceil(top / step - 1e-9).toInt()).map { it * step }
    }
    val lo = ticks.first()
    val hi = if (ticks.size > 1) ticks.last() else 1.0
}

private fun smooth(points: List<Offset>): Path {
    val p = Path()
    if (points.isEmpty()) return p
    p.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) {
        val a = points[i - 1]
        val b = points[i]
        val mx = (a.x + b.x) / 2f
        p.cubicTo(mx, a.y, mx, b.y, b.x, b.y)
    }
    return p
}

/** يُرسم من اليسار إلى اليمين: الزمن يتقدم مع المحور حتى في الواجهة العربية */
@Composable
private fun ComboChart(ch: ReportChart, colors: List<Color>, selected: Int?, onSelect: (Int?) -> Unit) {
    val c = Theme.c
    val t = Theme.t
    val measurer = rememberTextMeasurer()
    val anim = remember { Animatable(0f) }
    LaunchedEffect(ch) { anim.snapTo(0f); anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val n = ch.labels.size
    val current by rememberUpdatedState(selected)
    val axisW = 46.dp
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .pointerInput(n) {
                val left = axisW.toPx()
                fun slot(x: Float): Int? = if (n == 0 || x < left) null else (((x - left) / (size.width - left)) * n).toInt().coerceIn(0, n - 1)
                detectTapGestures { pos -> val i = slot(pos.x); onSelect(if (i == current) null else i) }
            }
            .pointerInput(n) {
                val left = axisW.toPx()
                fun slot(x: Float): Int? = if (n == 0) null else (((x - left) / (size.width - left)) * n).toInt().coerceIn(0, n - 1)
                detectHorizontalDragGestures(onDragStart = { onSelect(slot(it.x)) }) { change, _ -> onSelect(slot(change.position.x)) }
            },
    ) {
        if (n == 0) return@Canvas
        val left = axisW.toPx()
        val top = 6.dp.toPx()
        // تسميات قليلة طويلة (أسماء بنود لا تواريخ): تلتف على سطرين بدل أن تُبتر
        val named = n <= 6 && ch.labels.any { it.length > 9 }
        val bottomPad = (if (named) 36.dp else 22.dp).toPx()
        val w = size.width - left
        val h = size.height - top - bottomPad
        val bars = ch.datasets.withIndex().filter { !it.value.line }
        val lines = ch.datasets.withIndex().filter { it.value.line }
        val scale = ChartScale(bars.flatMap { it.value.data }, lines.flatMap { it.value.data }, ch.format == "bytes")
        val hi = scale.hi
        val lo = scale.lo
        fun y(v: Double): Float = top + ((hi - v) / (hi - lo) * h).toFloat()
        fun yLine(v: Double): Float = if (!scale.separate) y(v) else {
            val r = (scale.lineHi - scale.lineLo).takeIf { it > 0 } ?: 1.0
            top + ((scale.lineHi - v) / r * h).toFloat()
        }
        // خطوط الإرشاد وقيمها
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
        scale.ticks.forEach { v ->
            val yy = y(v)
            drawLine(c.stroke, Offset(left, yy), Offset(size.width, yy), 1f, pathEffect = if (v == 0.0) null else dash)
            val layout = measurer.measure(axisValue(ch.format, v, hi), t.caption.copy(color = c.textFaint))
            drawText(layout, topLeft = Offset(left - layout.size.width - 6.dp.toPx(), (yy - layout.size.height / 2f).coerceIn(0f, size.height - layout.size.height)))
        }
        if (lo < 0) drawLine(c.strokeStrong, Offset(left, y(0.0)), Offset(size.width, y(0.0)), 1.dp.toPx())
        val slot = w / n
        selected?.let { drawRoundRect(c.primary.copy(alpha = 0.10f), Offset(left + slot * it, top), Size(slot, h), CornerRadius(8.dp.toPx())) }
        // الأعمدة
        if (bars.isNotEmpty()) {
            val gap = if (bars.size > 1) 2.dp.toPx() else 0f
            val bw = min((slot * 0.74f - gap * (bars.size - 1)) / bars.size, 16.dp.toPx()).coerceAtLeast(1.5f)
            val groupW = bw * bars.size + gap * (bars.size - 1)
            for (i in 0 until n) {
                val x0 = left + slot * i + (slot - groupW) / 2
                bars.forEachIndexed { bi, (di, ds) ->
                    val v = ds.data.getOrElse(i) { 0.0 } * anim.value
                    if (v == 0.0) return@forEachIndexed
                    val yTop = y(max(v, 0.0))
                    val yBottom = y(min(v, 0.0))
                    val hh = max(yBottom - yTop, 1.5f)
                    val color = colors[di % colors.size]
                    val active = selected == null || selected == i
                    drawRoundRect(
                        Brush.verticalGradient(listOf(color.copy(alpha = if (active) 1f else 0.35f), color.copy(alpha = if (active) 0.6f else 0.2f)), yTop, yTop + hh),
                        Offset(x0 + bi * (bw + gap), yTop), Size(bw, hh), CornerRadius(min(bw / 2, hh / 2)),
                    )
                }
            }
        }
        // الخطوط
        lines.forEach { (di, ds) ->
            val color = colors[di % colors.size]
            val pts = (0 until n).map { i -> Offset(left + slot * i + slot / 2, yLine(ds.data.getOrElse(i) { 0.0 })) }
            if (pts.size == 1) {
                drawCircle(color, 4.dp.toPx(), pts[0])
                return@forEach
            }
            val path = smooth(pts)
            clipRect(right = left + w * anim.value) {
                drawPath(path, color.copy(alpha = 0.22f), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                drawPath(path, color, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
            }
            selected?.let { i ->
                drawCircle(color, 5.dp.toPx(), pts[i])
                drawCircle(Color.White, 2.dp.toPx(), pts[i])
            }
        }
        // تسميات المحور الأفقي
        val step = max(1, ceil(n / 6.0).toInt())
        for (i in 0 until n step step) {
            val raw = ch.labels[i]
            val label = if (!named && raw.length > 9) raw.take(8) + "…" else raw
            val layout = measurer.measure(
                label, t.caption.copy(color = if (selected == i) c.text else c.textFaint, textAlign = TextAlign.Center),
                overflow = TextOverflow.Ellipsis, maxLines = if (named) 2 else 1,
                constraints = if (named) Constraints(maxWidth = (slot - 4.dp.toPx()).toInt().coerceAtLeast(1)) else Constraints(),
            )
            val cx = left + slot * i + slot / 2
            drawText(
                layout,
                topLeft = Offset(
                    (cx - layout.size.width / 2f).coerceIn(left, size.width - layout.size.width),
                    if (named) size.height - bottomPad + 5.dp.toPx() else size.height - layout.size.height,
                ),
            )
        }
    }
}

// ---------------------------------------------------------------------
// خريطة الذروة: أيام الأسبوع × ساعات اليوم
// ---------------------------------------------------------------------

@Composable
private fun HeatCard(hm: Heatmap, modifier: Modifier) {
    val c = Theme.c
    val t = Theme.t
    var picked by remember(hm) { mutableStateOf<Pair<Int, Int>?>(null) }
    val cols = hm.rows.maxOfOrNull { it.values.size } ?: 24
    val rowH = 22.dp
    fun heat(v: Double?): Color {
        if (v == null || hm.max <= 0) return c.stroke.copy(alpha = 0.6f)
        val f = (v / hm.max).toFloat().coerceIn(0f, 1f)
        return if (f < 0.5f) lerp(c.primary.copy(alpha = 0.22f), c.accent, f / 0.5f) else lerp(c.accent, c.danger, (f - 0.5f) / 0.5f)
    }
    Glass(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Flame, c.danger, size = 32.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(hm.title, style = Theme.t.heading, color = c.text)
                val p = picked
                val text = if (p != null) {
                    val row = hm.rows[p.first]
                    val v = row.values.getOrNull(p.second)
                    dots(row.label, "%02d:00".format(Locale.US, p.second), v?.let { "${Fmt.one(it)} متصل" } ?: "—")
                } else "الأعلى ${Fmt.one(hm.max)} متصل"
                Text(text, style = Theme.t.caption, color = if (p != null) c.accent else c.textDim)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row {
            Column(Modifier.width(54.dp)) {
                hm.rows.forEach { r ->
                    Box(Modifier.height(rowH), contentAlignment = Alignment.CenterStart) {
                        Text(r.label, style = Theme.t.caption, color = c.textDim, maxLines = 1)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                val measurer = rememberTextMeasurer()
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(rowH * hm.rows.size + 18.dp)
                        .pointerInput(hm) {
                            detectTapGestures { pos ->
                                val cw = size.width / cols
                                val r = (pos.y / rowH.toPx()).toInt()
                                val col = (pos.x / cw).toInt()
                                picked = if (r in hm.rows.indices && col in 0 until cols) (r to col).takeIf { it != picked } else null
                            }
                        },
                ) {
                    val cw = size.width / cols
                    val rh = rowH.toPx()
                    val gap = 1.5.dp.toPx()
                    hm.rows.forEachIndexed { r, row ->
                        for (col in 0 until cols) {
                            val v = row.values.getOrNull(col)
                            val on = picked == (r to col)
                            drawRoundRect(
                                heat(v), Offset(col * cw + gap / 2, r * rh + gap / 2), Size(cw - gap, rh - gap), CornerRadius(3.dp.toPx()),
                            )
                            if (on) drawRoundRect(Color.White, Offset(col * cw + gap / 2, r * rh + gap / 2), Size(cw - gap, rh - gap), CornerRadius(3.dp.toPx()), style = Stroke(1.5.dp.toPx()))
                        }
                    }
                    for (hour in listOf(0, 6, 12, 18, 23)) {
                        if (hour >= cols) continue
                        val layout = measurer.measure("%02d".format(Locale.US, hour), t.caption.copy(color = c.textFaint))
                        val cx = hour * cw + cw / 2
                        drawText(layout, topLeft = Offset((cx - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width), size.height - layout.size.height))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// الجداول: عمود أول ثابت وبقية الأعمدة تتمرر أفقياً
// ---------------------------------------------------------------------

internal val NumericKinds = setOf("num", "num1", "num2", "qty", "money", "bytes", "duration", "pct")

internal fun prim(v: JsonElement?): JsonPrimitive? = (v as? JsonPrimitive)?.takeIf { it !is JsonNull }

internal fun cellText(v: JsonElement?, kind: String, currency: String): String {
    val p = prim(v) ?: return "—"
    val d = p.doubleOrNull
    val out = when (kind) {
        "num" -> d?.let { Fmt.int(it.roundToLong()) }
        "num1" -> d?.let { Fmt.one(it) }
        "num2", "qty" -> d?.let { Fmt.num(it) }
        "money" -> d?.let { Fmt.money(it, currency) }
        "bytes" -> d?.let { Fmt.bytes(it.toLong()) }
        "duration" -> d?.let { Fmt.duration(it.toLong()) }
        "pct" -> d?.let { Fmt.percent(Fmt.one(it)) }
        "datetime" -> Fmt.dateTime(p.content)
        else -> null
    } ?: Fmt.prose(p.content)
    return out.ifBlank { "—" }
}

private fun colWidth(col: ReportColumn, first: Boolean): Dp = when {
    first -> 128.dp
    col.kind == "text" || col.kind == "mono" -> 124.dp
    col.kind == "datetime" -> 136.dp
    col.kind == "money" -> 108.dp
    col.kind == "bytes" || col.kind == "duration" -> 96.dp
    else -> 84.dp
}

@Composable
private fun TableCard(t: ReportTable, r: FullReport, index: Int, exporting: Boolean, onExport: () -> Unit, modifier: Modifier) {
    val c = Theme.c
    var all by rememberSaveable(r.type, index) { mutableStateOf(false) }
    val limit = 8
    Glass(modifier.fillMaxWidth().animateContentSize(), padding = PaddingValues(top = 14.dp, bottom = 6.dp)) {
        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.title, style = Theme.t.heading, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${Fmt.int(t.rows.size)} سطر", style = Theme.t.caption, color = c.textDim)
            }
            if (t.rows.isNotEmpty()) {
                RoundIcon(Lucide.FileDown, onExport, tint = if (exporting) c.textFaint else c.accent, size = 38.dp)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (t.rows.isEmpty()) {
            Text("لا بيانات في هذه الفترة", style = Theme.t.body, color = c.textFaint, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
            return@Glass
        }
        val rows = if (all) t.rows else t.rows.take(limit)
        DataTable(t.columns, rows, t.total, r.currency)
        if (t.rows.size > limit) {
            Box(
                Modifier.fillMaxWidth().padding(top = 4.dp).pressable { all = !all }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (all) "عرض أقل" else "عرض الكل (${Fmt.int(t.rows.size)})", style = Theme.t.label, color = c.primary)
            }
        }
    }
}

@Composable
private fun DataTable(columns: List<ReportColumn>, rows: List<List<JsonElement>>, total: List<JsonElement>?, currency: String) {
    val first = columns.firstOrNull() ?: return
    val rest = columns.drop(1)
    val scroll = rememberScrollState()
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.width(colWidth(first, true))) {
            HeaderCell(first.label, colWidth(first, true), numeric = false)
            rows.forEachIndexed { i, row -> BodyCell(row.getOrNull(0), first, currency, colWidth(first, true), i, bold = false) }
            total?.let { BodyCell(it.getOrNull(0), first, currency, colWidth(first, true), -1, bold = true) }
        }
        Column(Modifier.weight(1f).horizontalScroll(scroll)) {
            Row { rest.forEach { HeaderCell(it.label, colWidth(it, false), numeric = it.kind in NumericKinds) } }
            rows.forEachIndexed { i, row ->
                Row { rest.forEachIndexed { j, col -> BodyCell(row.getOrNull(j + 1), col, currency, colWidth(col, false), i, bold = false) } }
            }
            total?.let { tot -> Row { rest.forEachIndexed { j, col -> BodyCell(tot.getOrNull(j + 1), col, currency, colWidth(col, false), -1, bold = true) } } }
        }
    }
}

@Composable
private fun HeaderCell(text: String, width: Dp, numeric: Boolean) {
    val c = Theme.c
    Box(
        Modifier.width(width).height(44.dp).background(c.surfaceHigh).padding(horizontal = 10.dp),
        contentAlignment = if (numeric) Alignment.Center else Alignment.CenterStart,
    ) {
        Text(text, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = if (numeric) TextAlign.Center else TextAlign.Start)
    }
}

@Composable
private fun BodyCell(v: JsonElement?, col: ReportColumn, currency: String, width: Dp, row: Int, bold: Boolean) {
    val c = Theme.c
    val numeric = col.kind in NumericKinds
    val text = cellText(v, col.kind, currency)
    val negative = numeric && (prim(v)?.doubleOrNull ?: 0.0) < 0 && col.kind == "money"
    val bg = when {
        bold -> c.primary.copy(alpha = 0.10f)
        row % 2 == 1 -> c.surfaceHigh.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    Box(
        Modifier.width(width).height(if (bold) 44.dp else 40.dp).background(bg).padding(horizontal = 10.dp),
        contentAlignment = if (numeric) Alignment.Center else Alignment.CenterStart,
    ) {
        Text(
            text,
            style = (if (col.kind == "mono") Theme.t.mono else Theme.t.label).let { if (bold) it.copy(fontWeight = FontWeight.Bold) else it },
            color = when {
                negative -> c.danger
                text == "—" -> c.textFaint
                else -> c.text
            },
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
