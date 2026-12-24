package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.MetroModel
import com.madixnexus.android.data.MetroNode
import com.madixnexus.android.data.MetroScene
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// ---------------------------------------------------------------------
// أبراج ثلاثية الأبعاد: المشهد نفسه في الموقع (towers.js). كل برج بلون حالته،
// وخطوط التغذية بين الأبراج، ونقاط تتحرك على المسار المتصل الذي ينقل بيانات.
// السحب يدير المشهد، والنقر يختار البرج، والأسهم تدير وتقرّب.
// ---------------------------------------------------------------------

private val TowerPaint = mapOf(
    "up" to Color(0xFF44E7BA), "suspect" to Color(0xFFFF6B76), "branch" to Color(0xFFFFB054),
    "down" to Color(0xFFFF697F), "record" to Color(0xFFFFAB53), "unknown" to Color(0xFF9AABC6),
)
private val Steel = Color(0xFFD5E5F8)
private val Reserve = Color(0xFFB69FFF)
private val Grid = Color(0x148CBBE0)

private fun paint(n: MetroNode): Color = TowerPaint[n.status] ?: TowerPaint.getValue("unknown")

/** موضع برج على أرضية المشهد */
private class TowerSite(val n: MetroNode, val x: Float, val z: Float)

/** نقطة مسقطة على اللوحة، وd عمقها */
private class TowerPoint(val x: Float, val y: Float, val scale: Float, val d: Float)

private class TowerPlaced(val site: TowerSite, val base: TowerPoint, val top: TowerPoint)

/** صفوف المشهد: الجذور أولاً ثم فروعها طبقة بعد طبقة، والصف لا يتجاوز جذر عدد الأبراج */
private class TowerLayout(val sites: List<TowerSite>, val cols: Int, val rows: Int)

private fun towerLayout(scene: MetroScene): TowerLayout {
    val nodes = scene.nodes
    val levels = mutableListOf<List<MetroNode>>()
    val seen = mutableSetOf<Long>()
    var queue = nodes.values.filter { n -> n.parent?.let { nodes[it] } == null }
    while (queue.isNotEmpty()) {
        val layer = queue.filter { it.id !in seen }.distinctBy { it.id }
        if (layer.isEmpty()) break
        levels.add(layer)
        layer.forEach { seen.add(it.id) }
        queue = layer.flatMap { n -> n.children.mapNotNull { nodes[it] } }
    }
    nodes.values.filter { it.id !in seen }.forEach { levels.add(listOf(it)) }
    val width = max(3, ceil(sqrt(nodes.size.toDouble())).toInt())
    val lines = levels.flatMap { it.chunked(width) }
    val cols = max(1, lines.maxOfOrNull { it.size } ?: 1)
    val rows = lines.size
    val sites = lines.flatMapIndexed { j, row ->
        row.mapIndexed { i, n -> TowerSite(n, (i - (row.size - 1) / 2f) * 2.4f, (j - (rows - 1) / 2f) * 2.65f) }
    }
    return TowerLayout(sites, cols, rows)
}

@Composable
internal fun TowerStage(scene: MetroScene, sel: Long?, onChoose: (Long) -> Unit) {
    val c = Theme.c
    val layout = remember(scene) { towerLayout(scene) }
    var yaw by remember { mutableFloatStateOf(-0.22f) }
    var tilt by remember { mutableFloatStateOf(0.53f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var motion by remember { mutableStateOf(true) }
    var dragging by remember { mutableStateOf(false) }
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // آخر رسم: لاختيار البرج الأقرب إلى النقرة
    val drawn = remember { mutableListOf<TowerPlaced>() }
    var unitPx by remember { mutableFloatStateOf(1f) }
    val focus = remember { FocusRequester() }
    val measurer = rememberTextMeasurer()
    val labelStyle = Theme.t.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.White)
    val moving = scene.nodes.values.any { n ->
        val src = n.parent?.let { scene.nodes[it] }
        src != null && n.state == "up" && src.state == "up" && (n.reading.rx ?: 0.0) > 0
    }
    // حركة البيانات: إطار كل 40 مللي ثانية كما في الموقع، وتتوقف عند السحب
    LaunchedEffect(motion, moving, dragging) {
        if (!motion || !moving || dragging) return@LaunchedEffect
        while (true) {
            clock = System.currentTimeMillis()
            delay(40)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(440.dp)
                .clip(RoundedCornerShape(16.dp))
                .focusRequester(focus)
                .focusable()
                .onKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (e.key) {
                        Key.DirectionLeft -> yaw -= 0.14f
                        Key.DirectionRight -> yaw += 0.14f
                        Key.DirectionUp -> zoom = min(2f, zoom + 0.1f)
                        Key.DirectionDown -> zoom = max(0.55f, zoom - 0.1f)
                        else -> return@onKeyEvent false
                    }
                    true
                }
                .pointerHoverIcon(PointerIcon.Hand)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dragging = true; focus.requestFocus() },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, amount ->
                        change.consume()
                        yaw += amount.x / density * 0.009f
                        tilt = (tilt + amount.y / density * 0.004f).coerceIn(0.28f, 1.15f)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { at ->
                        focus.requestFocus()
                        val best = drawn.minByOrNull { p ->
                            hypot(at.x - p.base.x, max(0f, max(p.top.y - at.y, at.y - p.base.y - 22 * density)))
                        } ?: return@detectTapGestures
                        val gap = hypot(at.x - best.base.x, max(0f, max(best.top.y - at.y, at.y - best.base.y - 22 * density)))
                        if (gap < max(28 * density, unitPx * 0.48f)) onChoose(best.site.n.id)
                    }
                },
        ) {
            val placed = drawStage(layout, scene, sel, yaw, tilt, zoom, if (motion) clock else null) { unitPx = it }
            drawn.clear()
            drawn.addAll(placed)
            // الأسماء فوق كل شيء، والبرج المختار أولاً حتى لا يغطيه غيره
            val occupied = mutableListOf<Triple<Float, Float, Float>>()
            val k = density
            val w = size.width
            val h = size.height
            for (p in placed.sortedByDescending { it.site.n.id == sel }) {
                val n = p.site.n
                val text = measurer.measure(
                    n.name, labelStyle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = max(1, (w - 28 * k).toInt())),
                )
                val tw = min(w - 16 * k, text.size.width + 18 * k)
                val x = min(w - tw / 2 - 4 * k, max(tw / 2 + 4 * k, p.base.x))
                val y = p.base.y + p.base.scale * 0.25f + 15 * k
                if (y > h - 14 * k || y < 12 * k || p.base.x < 0 || p.base.x > w ||
                    occupied.any { (ox, oy, ow) -> abs(ox - x) < (ow + tw) / 2 + 4 * k && abs(oy - y) < 26 * k }
                ) continue
                occupied.add(Triple(x, y, tw))
                drawRoundRect(
                    if (n.id == sel) Color(0xFF1C55CD) else Color(0xDF06152C),
                    Offset(x - tw / 2, y - 12 * k), Size(tw, 24 * k), CornerRadius(7 * k, 7 * k),
                )
                drawText(text, topLeft = Offset(x - text.size.width / 2f, y - text.size.height / 2f))
            }
            if (placed.isEmpty()) {
                val text = measurer.measure("لا توجد بيانات", labelStyle)
                drawText(text, topLeft = Offset((w - text.size.width) / 2, (h - text.size.height) / 2))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button("تدوير", { yaw += (PI / 8).toFloat() }, Modifier.weight(1f), icon = Lucide.RotateCw, tone = Tone.Neutral, height = 42.dp)
            Button(
                if (motion) "إيقاف الحركة" else "تشغيل الحركة", { motion = !motion }, Modifier.weight(1f),
                icon = if (motion) Lucide.Pause else Lucide.Play, tone = Tone.Neutral, height = 42.dp,
            )
            Button(
                "إعادة الضبط", { yaw = -0.22f; tilt = 0.53f; zoom = 1f }, Modifier.weight(1f),
                icon = Lucide.RefreshCw, tone = Tone.Neutral, height = 42.dp,
            )
        }
        sel?.let { scene.nodes[it] }?.let { n ->
            val r = n.reading
            Text(
                listOf(
                    n.name,
                    StatusLabels[n.status].orEmpty(),
                    "الجهد " + (r.power?.volt?.let { Fmt.ltr(MetroModel.number(it) + " V") } ?: "—"),
                    "الحرارة " + (r.power?.temp?.let { Fmt.ltr(MetroModel.number(it) + " °C") } ?: "—"),
                    "الإشارة " + (r.link?.dbm?.let { Fmt.ltr(MetroModel.number(it) + " dBm") } ?: "—"),
                    "تنزيل " + (r.rx?.let { Fmt.ltr("%.2f Mbps".format(java.util.Locale.US, it)) } ?: "—"),
                ).dots(),
                style = Theme.t.caption, color = c.textDim,
            )
        }
    }
}

/** يرسم الأرضية والتغذية والأبراج، ويعيد مواضعها مرتبة من الأبعد إلى الأقرب */
private fun DrawScope.drawStage(
    layout: TowerLayout, scene: MetroScene, sel: Long?, yaw: Float, tilt: Float, zoom: Float, clock: Long?, unitOut: (Float) -> Unit,
): List<TowerPlaced> {
    val k = density
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF08142D), Color(0xFF113B58))))
    val sn = sin(yaw)
    val cs = cos(yaw)
    val st = sin(tilt)
    val ct = cos(tilt)
    val depth = max(1, layout.rows - 1) * 2.65f
    val breadth = max(1, layout.cols - 1) * 2.4f
    val distance = max(14f, hypot(depth, breadth) * 2.7f)
    val unit = zoom * min(
        (w - 52 * k) / (abs(sn) * depth + abs(cs) * breadth + 1),
        (h - 72 * k) / (st * (abs(cs) * depth + abs(sn) * breadth) + 2.2f),
    )
    unitOut(unit)
    fun project(x: Float, y: Float, z: Float): TowerPoint {
        val d = cs * z - sn * x
        val dz = ct * d + st * y
        val scale = unit * distance / (distance - dz)
        return TowerPoint(w / 2 + (cs * x + sn * z) * scale, h * 0.49f + (st * d - ct * (y - 0.68f)) * scale, scale, dz)
    }
    fun line(a: TowerPoint, b: TowerPoint, color: Color, width: Float = 1f, dash: FloatArray? = null) {
        drawLine(color, Offset(a.x, a.y), Offset(b.x, b.y), width * k, pathEffect = dash?.let { PathEffect.dashPathEffect(FloatArray(it.size) { i -> it[i] * k }) })
    }
    val bound = max(8f, max(depth, breadth))
    for (i in -10..10) {
        val v = i * bound / 10
        line(project(-bound, 0f, v), project(bound, 0f, v), Grid)
        line(project(v, 0f, -bound), project(v, 0f, bound), Grid)
    }
    val placed = layout.sites.map { s -> TowerPlaced(s, project(s.x, 0f, s.z), project(s.x, 1.55f, s.z)) }.sortedBy { it.base.d }
    val lookup = placed.associateBy { it.site.n.id }
    for (p in placed) {
        val n = p.site.n
        for (id in listOfNotNull(n.parent, n.backup)) {
            val src = lookup[id] ?: continue
            val reserve = id == n.backup
            val color = if (reserve) Reserve else paint(n)
            line(src.top, p.top, color, 1.8f, if (reserve) floatArrayOf(2f, 5f) else if (n.state == "up") null else floatArrayOf(6f, 4f))
            val rx = n.reading.rx ?: 0.0
            if (!reserve && n.state == "up" && src.site.n.state == "up" && rx > 0) {
                val u = if (clock != null) ((clock * (0.00024 + min(0.00032, rx * 0.000002))) % 1.0).toFloat() else 0.5f
                drawCircle(Color.White, 3 * k, Offset(src.top.x * (1 - u) + p.top.x * u, src.top.y * (1 - u) + p.top.y * u))
            }
        }
    }
    for (p in placed) {
        val n = p.site.n
        val color = paint(n)
        val chosen = n.id == sel
        val rx = p.base.scale * 0.45f
        val ry = p.base.scale * 0.22f
        drawOval(color.copy(alpha = 0x30 / 255f), Offset(p.base.x - rx, p.base.y - ry), Size(rx * 2, ry * 2))
        drawOval(if (chosen) Color.White else color, Offset(p.base.x - rx, p.base.y - ry), Size(rx * 2, ry * 2), style = Stroke((if (chosen) 2 else 1) * k))
        var prev: List<TowerPoint>? = null
        for (level in 0..4) {
            val radius = 0.26f - 0.052f * level
            val row = listOf(-1 to -1, -1 to 1, 1 to 1, 1 to -1).map { (dx, dz) -> project(p.site.x + radius * dx, level * 0.32f, p.site.z + radius * dz) }
            row.forEachIndexed { i, q ->
                val j = (i + 1) % 4
                line(q, row[j], color, 1f)
                prev?.let { before ->
                    line(before[i], q, Steel, 1.25f)
                    line(before[j], q, color.copy(alpha = 0xA6 / 255f), 0.85f)
                }
            }
            prev = row
        }
        line(project(p.site.x, 1.28f, p.site.z), p.top, Steel, 2f)
        drawCircle(color.copy(alpha = 0x42 / 255f), (if (chosen) 11 else 8) * k, Offset(p.top.x, p.top.y))
        drawCircle(color, (if (chosen) 5f else 3.4f) * k, Offset(p.top.x, p.top.y))
    }
    return placed
}
