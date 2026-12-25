package com.madixnexus.android.ui.screens.network
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.core.map.HeatStops
import com.madixnexus.android.core.map.metersBetween
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.MapCan
import com.madixnexus.android.data.MapData
import com.madixnexus.android.data.MapDevice
import com.madixnexus.android.data.MapHeat
import com.madixnexus.android.data.MapNode
import com.madixnexus.android.data.MapOptions
import com.madixnexus.android.data.MapReplay
import com.madixnexus.android.ui.Load
import com.madixnexus.android.ui.components.Act
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.ActionGrid
import com.madixnexus.android.ui.components.AppIcon
import com.madixnexus.android.ui.components.Banner
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.DateDialog
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FieldPair
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Runner
import com.madixnexus.android.ui.components.SearchPicker
import com.madixnexus.android.ui.components.SearchSheet
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Switch
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileShape
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.sideScroll
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

// ---------------------------------------------------------------------
// أدوات الخريطة كما في الموقع: الطبقات، والبحث، والاستهلاك، وإعادة تشغيل اليوم،
// والإضافة والتحريك والربط من الخريطة نفسها
// ---------------------------------------------------------------------

/** مسافة على الأرض: 850 م أو 2.4 كم */
internal fun distanceText(meters: Double): String = if (meters < 995) "${Fmt.int((meters / 10).roundToInt() * 10)} م" else "${Fmt.num((meters / 100).roundToInt() / 10.0)} كم"

internal fun coordsText(lat: Double, lng: Double): String = Fmt.ltr(String.format(Locale.US, "%.6f, %.6f", lat, lng))

private fun siteType(t: String) = when (t) {
    "tower" -> "برج"
    "station" -> "محطة"
    "office" -> "مكتب"
    "box" -> "نقطة توزيع"
    "other" -> "أخرى"
    else -> "موقع"
}

private fun linkType(t: String) = when (t) {
    "wireless" -> "لاسلكي"
    "fiber" -> "فايبر"
    "cable" -> "كابل"
    else -> "أخرى"
}

/** أيقونة العنصر ولونه في البطاقات والقوائم */
@Composable
internal fun markLook(m: Mark): Pair<ImageVector, Color> {
    val c = Theme.c
    return when (m) {
        is Mark.Site -> siteIcon(m.s.type) to c.primary
        is Mark.Router -> Lucide.Router to Status.router(c, m.r.status).color
        is Mark.Point -> Lucide.Wifi to c.ink(NodeColor)
        is Mark.Sub -> Lucide.User to Status.subscriber(c, m.s.state).color
        is Mark.Link -> Lucide.Waypoints to linkColor(m.l.type)
    }
}

/** ما يُفعل بعنصر من بطاقته */
internal enum class MarkAct { Open, Link, Move, Edit, Remove }

// ---------------------------------------------------------------------
// بطاقة العنصر المختار
// ---------------------------------------------------------------------

/** [can] صلاحيات التعديل، وnull قبل وصولها أو على خادم أقدم. [openSites] للموظف صفحة تفاصيل المواقع */
@Composable
internal fun MarkCard(m: Mark, scene: Scene, can: MapCan?, openSites: Boolean, onPick: (Mark) -> Unit, onAct: (MarkAct) -> Unit, onClose: () -> Unit) {
    val c = Theme.c
    val (icon, tint) = markLook(m)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconOrb(icon, tint, size = 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val title = if (m is Mark.Link) "${Fmt.iso(m.l.a.name)} ⟷ ${Fmt.iso(m.l.b.name)}" else m.name
            Text(title, style = Theme.t.title, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val under = when (m) {
                is Mark.Site -> listOfNotNull(siteType(m.s.type), m.s.area, m.s.height?.let { "${Fmt.int(it)} م" })
                is Mark.Router -> emptyList()
                is Mark.Point -> listOf("راوتر")
                is Mark.Sub -> listOfNotNull(m.s.plan, m.s.site)
                is Mark.Link -> listOfNotNull(m.l.label)
            }.filter { it.isNotBlank() }
            if (under.isNotEmpty()) Text(under.dots(), style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        RoundIcon(Lucide.X, onClose, size = 34.dp, tint = c.textDim, label = "إغلاق")
    }
    when (m) {
        is Mark.Site -> {
            Spacer(Modifier.height(10.dp))
            Chips {
                Tag("${Fmt.int(m.s.routers)} جهاز", c.success, icon = Lucide.Router)
                Tag("${Fmt.int(m.s.subscribers)} مشترك", c.accent, icon = Lucide.Users)
                if (m.s.units > 0) Tag("${Fmt.int(m.s.units)} قطعة", c.violet, icon = Lucide.Package)
            }
            m.s.address?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            // أجهزة الموقع: المرسومة فوقه متراكبة، فتُختار من هنا
            scene.routersAt[m.s.id]?.let { mine ->
                Spacer(Modifier.height(10.dp))
                Row(Modifier.sideScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    mine.forEach { r -> ActionChip(r.name, Lucide.Router, { onPick(r) }, tint = Status.router(c, r.r.status).color) }
                }
            }
        }
        is Mark.Router -> {
            val st = Status.router(c, m.r.status)
            Spacer(Modifier.height(10.dp))
            Chips {
                Tag(st.label, st.color)
                Tag("${Fmt.int(m.r.clients)} متصل", c.primary, icon = Lucide.Users)
                m.r.cpu?.let { Tag("المعالج ${Fmt.percent(it)}", c.warning, icon = Lucide.Cpu) }
                if (m.r.bps > 0) Tag(Fmt.bps(m.r.bps), c.accent, icon = Lucide.Activity)
            }
            m.r.site?.let { name ->
                Spacer(Modifier.height(8.dp))
                // موقع الجهاز، وإن كان على الخريطة يُفتح منه
                val home = scene.find("site:${m.r.siteId}")
                if (home != null) ActionChip(name, Lucide.RadioTower, { onPick(home) })
                else Text(name, style = Theme.t.caption, color = c.textDim)
            }
        }
        is Mark.Sub -> {
            val st = Status.subscriber(c, m.s.state)
            Spacer(Modifier.height(10.dp))
            Chips {
                Tag(st.label, st.color)
                if (m.s.online) Tag("متصل", c.success, icon = Lucide.Wifi)
            }
        }
        is Mark.Link -> {
            Spacer(Modifier.height(10.dp))
            Chips {
                Tag(linkType(m.l.type), linkColor(m.l.type))
                m.l.capacity?.takeIf { it.isNotBlank() }?.let { Tag(Fmt.iso(it), c.primary, icon = Lucide.Gauge) }
                Tag(distanceText(m.meters), c.textDim, icon = Lucide.Ruler)
                if (m.bps > 0) Tag(Fmt.bps(m.bps), c.accent, icon = Lucide.Activity)
            }
        }
        is Mark.Point -> Unit
    }

    if (can?.manage == true) {
        val edits = when (m) {
            is Mark.Site -> listOf(MarkAct.Link, MarkAct.Move, MarkAct.Edit)
            is Mark.Router -> listOfNotNull(MarkAct.Link, MarkAct.Move, MarkAct.Edit.takeIf { can.rename }, MarkAct.Remove.takeIf { m.r.own })
            is Mark.Point -> listOf(MarkAct.Link, MarkAct.Move, MarkAct.Edit, MarkAct.Remove)
            is Mark.Sub -> listOfNotNull(MarkAct.Move.takeIf { can.subscribers })
            is Mark.Link -> listOf(MarkAct.Remove)
        }
        if (edits.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.sideScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                edits.forEach { act ->
                    when (act) {
                        MarkAct.Link -> ActionChip("رابط", Lucide.Waypoints, { onAct(act) }, tint = c.violet)
                        MarkAct.Move -> ActionChip("تحريك", Lucide.Move, { onAct(act) }, tint = c.accent)
                        MarkAct.Edit -> ActionChip("تعديل", Lucide.Pencil, { onAct(act) })
                        MarkAct.Remove -> ActionChip(
                            if (m is Mark.Router) "إزالة من الخريطة" else if (m is Mark.Link) "حذف الرابط" else "حذف",
                            if (m is Mark.Router) Lucide.MapPinOff else Lucide.Trash2, { onAct(act) }, tint = c.danger,
                        )
                        MarkAct.Open -> Unit
                    }
                }
            }
        }
    }
    val open = when (m) {
        is Mark.Site -> if (openSites) "تفاصيل الموقع" to Lucide.RadioTower else null
        is Mark.Router -> "تفاصيل الجهاز" to Lucide.Router
        is Mark.Sub -> "ملف المشترك" to Lucide.User
        else -> null
    }
    if (open != null) {
        Spacer(Modifier.height(12.dp))
        Button(open.first, { onAct(MarkAct.Open) }, Modifier.fillMaxWidth(), icon = open.second, height = 46.dp)
    }
}

// ---------------------------------------------------------------------
// الطبقات
// ---------------------------------------------------------------------

/** ما في لوحة الطبقات من أدوات الخادم 2.9.0؛ كل واحدة null تُخفي مكانها */
internal class LayerTools(val onHeat: (() -> Unit)?, val onReplay: (() -> Unit)?, val onSaveView: (() -> Unit)?)

@Composable
internal fun LayersSheet(
    data: MapData, hidden: Set<MapLayer>, labels: Boolean, satellite: Boolean, subscribers: Boolean, tools: LayerTools,
    onSatellite: (Boolean) -> Unit, onLayer: (MapLayer, Boolean) -> Unit, onLabels: (Boolean) -> Unit, onDismiss: () -> Unit,
) {
    val c = Theme.c
    Sheet("الطبقات", onDismiss) {
        Segmented(listOf("خريطة", "قمر صناعي"), if (satellite) 1 else 0, { onSatellite(it == 1) })
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(20.dp))) {
            @Composable
            fun row(layer: MapLayer, icon: ImageVector, tint: Color, count: Int, legend: (@Composable () -> Unit)? = null) =
                LayerRow(icon, tint, layer.label, layer !in hidden, { onLayer(layer, it) }, count, legend)
            row(MapLayer.Sites, Lucide.RadioTower, c.primary, data.sites.size)
            Hairline()
            row(MapLayer.Routers, Lucide.Router, c.success, data.routers.size) {
                Legend(Status.router(c, "online").color, "متصل")
                Legend(Status.router(c, "offline").color, "غير متصل")
                Legend(Status.router(c, "unknown").color, "غير معروف")
            }
            Hairline()
            row(MapLayer.Nodes, Lucide.Wifi, c.ink(NodeColor), data.nodes.size)
            if (subscribers) {
                Hairline()
                row(MapLayer.Subs, Lucide.Users, c.accent, data.subscribers.size) {
                    Legend(Status.subscriber(c, "active").color, "فعّال")
                    Legend(Status.subscriber(c, "expiring").color, "ينتهي قريباً")
                    Legend(Status.subscriber(c, "expired").color, "منتهٍ أو موقوف")
                    Legend(Status.subscriber(c, "active").color, "متصل الآن", ring = true)
                }
            }
            Hairline()
            row(MapLayer.Links, Lucide.Waypoints, c.violet, data.links.size) {
                listOf("wireless", "fiber", "cable", "other").forEach { Legend(linkColor(it), linkType(it), line = true) }
            }
            Hairline()
            LayerRow(Lucide.Tag, c.textDim, "الأسماء", labels, onLabels)
        }
        val missing = listOfNotNull(
            data.unplaced.sites.takeIf { it > 0 }?.let { "${Fmt.int(it)} موقع" },
            data.unplaced.routers.takeIf { it > 0 }?.let { "${Fmt.int(it)} جهاز MikroTik" },
        )
        if (missing.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Banner(Lucide.MapPinOff, "بدون إحداثيات: ${missing.dots()}", c.warning)
        }
        if (tools.onHeat != null || tools.onReplay != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                tools.onHeat?.let { ToolTile(Lucide.Flame, "الاستهلاك", "آخر 24 ساعة", c.warning, Modifier.weight(1f), it) }
                tools.onReplay?.let { ToolTile(Lucide.History, "إعادة تشغيل اليوم", "الأجهزة والمتصلون", c.violet, Modifier.weight(1f), it) }
            }
        }
        tools.onSaveView?.let {
            Spacer(Modifier.height(12.dp))
            Button("حفظ هذا العرض كافتراضي", it, Modifier.fillMaxWidth(), icon = Lucide.Save, tone = Tone.Neutral, height = 48.dp)
        }
    }
}

/** طبقة بمفتاحها: عدد ما فيها، ودلالة ألوانها تحت اسمها */
@Composable
private fun LayerRow(icon: ImageVector, tint: Color, label: String, on: Boolean, onChange: (Boolean) -> Unit, count: Int? = null, legend: (@Composable () -> Unit)? = null) {
    val c = Theme.c
    Row(
        Modifier.fillMaxWidth().pressable(haptic = false) { onChange(!on) }.padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconOrb(icon, tint, size = 34.dp, dim = !on)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = Theme.t.body, color = if (on) c.text else c.textDim)
                if (count != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(Fmt.int(count), style = Theme.t.label, color = c.textFaint)
                }
            }
            if (legend != null) {
                Spacer(Modifier.height(3.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { legend() }
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(on, onChange)
    }
}

/** لون ومعناه: نقطة، أو نقطة بحلقة، أو خط */
@Composable
private fun Legend(color: Color, text: String, ring: Boolean = false, line: Boolean = false) {
    val ink = if (line) color else Theme.c.mark(color)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            when {
                line -> Modifier.width(14.dp).height(3.dp).clip(CircleShape).background(ink)
                ring -> Modifier.size(11.dp).clip(CircleShape).background(ink.copy(alpha = 0.35f)).padding(2.dp).clip(CircleShape).background(ink)
                else -> Modifier.size(7.dp).clip(CircleShape).background(ink)
            },
        )
        Spacer(Modifier.width(5.dp))
        Text(text, style = Theme.t.caption, color = Theme.c.textDim)
    }
}

@Composable
private fun ToolTile(icon: ImageVector, title: String, under: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Column(
        modifier.clip(TileShape).background(c.surfaceHigh).border(1.dp, c.stroke, TileShape).pressable(onClick = onClick).padding(14.dp),
    ) {
        AppIcon(icon, tint, 38.dp)
        Spacer(Modifier.height(10.dp))
        Text(title, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(under, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------------
// الاستهلاك وإعادة تشغيل اليوم
// ---------------------------------------------------------------------

/** لون نقطة على تدرّج الاستهلاك (0 الأقل، 1 الأعلى) */
private fun heatColor(t: Float): Color {
    val i = HeatStops.indexOfFirst { it.first >= t }.coerceAtLeast(1)
    val (p0, c0) = HeatStops[i - 1]
    val (p1, c1) = HeatStops[i]
    return lerp(Color(0xFF000000 or c0.toLong()), Color(0xFF000000 or c1.toLong()), ((t - p0) / (p1 - p0)).coerceIn(0f, 1f))
}

/** المناطق الأعلى استهلاكاً في آخر 24 ساعة، فوق طبقتها على الخريطة */
@Composable
internal fun HeatCard(load: Load<MapHeat>, onRetry: () -> Unit, onClose: () -> Unit) {
    val c = Theme.c
    var all by rememberSaveable { mutableStateOf(false) }
    val areas = load.data?.areas.orEmpty().take(6)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconOrb(Lucide.Flame, c.warning, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("الاستهلاك", style = Theme.t.title, color = c.text)
            Text("آخر 24 ساعة", style = Theme.t.caption, color = c.textDim)
        }
        if (areas.size > 3) {
            RoundIcon(if (all) Lucide.ChevronDown else Lucide.ChevronUp, { all = !all }, size = 34.dp, tint = c.textDim, label = if (all) "أقل" else "كل المناطق")
            Spacer(Modifier.width(8.dp))
        }
        RoundIcon(Lucide.X, onClose, size = 34.dp, tint = c.textDim, label = "إغلاق")
    }
    Spacer(Modifier.height(12.dp))
    when {
        load.data == null && load.error != null -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(load.error, style = Theme.t.body, color = c.danger, modifier = Modifier.weight(1f))
            ActionChip("إعادة المحاولة", Lucide.RefreshCw, onRetry)
        }
        load.data == null -> Box(Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), color = c.primary, strokeWidth = 2.4.dp) }
        areas.isEmpty() -> Text("لا يوجد استهلاك في آخر 24 ساعة", style = Theme.t.body, color = c.textDim)
        else -> {
            val max = areas.maxOf { it.bytes }.coerceAtLeast(1)
            Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                areas.take(if (all) 6 else 3).forEach { a ->
                    val part = (a.bytes.toDouble() / max).toFloat()
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(a.name ?: "منطقة غير محددة", style = Theme.t.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(Fmt.bytes(a.bytes), style = Theme.t.bodyStrong, color = c.text)
                        }
                        Spacer(Modifier.height(4.dp))
                        Meter(part.coerceAtLeast(0.04f), color = heatColor(part))
                    }
                }
            }
        }
    }
}

/** تشغيل يوم مضى: اللحظة المختارة وحالة التشغيل. تبقى عند تدوير الشاشة */
@Stable
internal class ReplayClock(slot: Int = -1, date: String? = null) {
    /** -1 قبل وصول اليوم */
    var slot by mutableIntStateOf(slot)

    /** null: اليوم الحالي */
    var date by mutableStateOf(date)
    var playing by mutableStateOf(false)

    companion object {
        val Saver = listSaver<ReplayClock, Any?>(save = { listOf(it.slot, it.date) }, restore = { ReplayClock(it[0] as Int, it[1] as String?) })
    }
}

/** شريط إعادة اليوم: الوقت ومتصلوه والمواقع المنقطعة، ومنحنى اليوم الذي يُسحب عليه المؤشر */
@Composable
internal fun ReplayCard(load: Load<MapReplay>, clock: ReplayClock, onDate: (String) -> Unit, onRetry: () -> Unit, onClose: () -> Unit) {
    val c = Theme.c
    val day = load.data
    val last = remember(day) { day?.last(System.currentTimeMillis()) ?: 0 }
    var picking by remember { mutableStateOf(false) }
    val slot = clock.slot.coerceIn(0, last)
    LaunchedEffect(clock.playing, day) {
        while (clock.playing && day != null) {
            delay(400)
            if (clock.slot >= last) clock.playing = false else clock.slot++
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconOrb(Lucide.History, c.violet, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (day == null) "—" else MapReplay.time(slot), style = Theme.t.number, color = c.text)
        }
        if (day != null) {
            val down = day.downSites(slot)
            Tag(Fmt.int(day.clients(slot)), c.primary, icon = Lucide.Users)
            Spacer(Modifier.width(6.dp))
            Tag(Fmt.int(down), if (down > 0) c.danger else c.textDim, icon = Lucide.Unplug)
            Spacer(Modifier.width(10.dp))
        }
        RoundIcon(Lucide.X, onClose, size = 34.dp, tint = c.textDim, label = "إغلاق")
    }
    Spacer(Modifier.height(10.dp))
    when {
        day == null && load.error != null -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(load.error, style = Theme.t.body, color = c.danger, modifier = Modifier.weight(1f))
            ActionChip("إعادة المحاولة", Lucide.RefreshCw, onRetry)
        }
        day == null -> Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), color = c.primary, strokeWidth = 2.4.dp) }
        else -> DayCurve(day, slot, last, Modifier.graphicsLayer { alpha = if (load.loading) 0.5f else 1f }) {
            clock.playing = false
            clock.slot = it
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppIcon(if (clock.playing) Lucide.Pause else Lucide.Play, c.violet, 42.dp, label = if (clock.playing) "إيقاف" else "تشغيل") {
            if (day == null) return@AppIcon
            if (!clock.playing && clock.slot >= last) clock.slot = 0
            clock.playing = !clock.playing
        }
        Spacer(Modifier.weight(1f))
        val shown = day?.date.orEmpty()
        fun near(by: Long): String? = runCatching { LocalDate.parse(shown).plusDays(by).toString() }.getOrNull()?.takeIf { d -> day != null && d in day.min..day.max }
        val before = near(-1)
        val after = near(1)
        RoundIcon(Lucide.ChevronRight, { before?.let(onDate) }, tint = if (before != null) c.text else c.textFaint, label = "اليوم السابق")
        ActionChip(if (shown.isEmpty()) "—" else Fmt.date(shown), Lucide.CalendarDays, { picking = day != null })
        RoundIcon(Lucide.ChevronLeft, { after?.let(onDate) }, tint = if (after != null) c.text else c.textFaint, label = "اليوم التالي")
    }
    if (picking && day != null) DateDialog(day.date, { picking = false; onDate(it) }, { picking = false }, day.min, day.max)
}

/** متصلو اليوم كله منحنى من اليسار كباقي الرسوم، وأوقات الانقطاع حمراء أسفله، والمؤشر يُسحب فوقه */
@Composable
private fun DayCurve(day: MapReplay, slot: Int, last: Int, modifier: Modifier = Modifier, onSeek: (Int) -> Unit) {
    val c = Theme.c
    val users = remember(day) { (0 until MapReplay.SLOTS).map(day::clients) }
    val down = remember(day) { (0 until MapReplay.SLOTS).map { day.downSites(it) > 0 } }
    val top = remember(users) { users.max().coerceAtLeast(1) }
    val seek by rememberUpdatedState(onSeek)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .semantics {
                contentDescription = "الوقت"
                stateDescription = MapReplay.time(slot)
                progressBarRangeInfo = ProgressBarRangeInfo(slot.toFloat(), 0f..last.toFloat().coerceAtLeast(1f), 0)
                setProgress { v -> seek(v.roundToInt().coerceIn(0, last)); true }
            }
            .pointerInput(last) {
                fun at(x: Float) = (x / size.width * MapReplay.SLOTS).toInt().coerceIn(0, last)
                awaitEachGesture {
                    val first = awaitFirstDown()
                    first.consume()
                    seek(at(first.position.x))
                    drag(first.id) { change -> change.consume(); seek(at(change.position.x)) }
                }
            },
    ) {
        val step = size.width / MapReplay.SLOTS
        val base = size.height - 7.dp.toPx()
        val high = 6.dp.toPx()
        fun point(i: Int) = Offset((i + 0.5f) * step, base - (base - high) * users[i] / top)
        drawRoundRect(c.surfaceHigh, size = Size(size.width, base), cornerRadius = CornerRadius(12.dp.toPx()))
        // المنحنى ينتهي عند آخر قراءة، فاليوم الحالي لا يمتد إلى المستقبل
        val line = Path().apply {
            moveTo(point(0).x, point(0).y)
            for (i in 1..last) lineTo(point(i).x, point(i).y)
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(point(last).x, base)
            lineTo(point(0).x, base)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(c.violet.copy(alpha = 0.32f), c.violet.copy(alpha = 0.03f)), endY = base))
        drawPath(line, c.violet, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        down.forEachIndexed { i, off -> if (off) drawRect(c.danger, Offset(i * step, base + 3.dp.toPx()), Size(step + 0.5f, 3.dp.toPx())) }
        val o = point(slot)
        drawLine(c.text.copy(alpha = 0.55f), Offset(o.x, 0f), Offset(o.x, base), 1.5.dp.toPx())
        drawCircle(c.surface, 7.dp.toPx(), o)
        drawCircle(c.violet, 5.dp.toPx(), o)
    }
}

// ---------------------------------------------------------------------
// الإضافة والتحريك: الخريطة تتحرك تحت دبوس ثابت في وسط الشاشة
// ---------------------------------------------------------------------

/** الدبوس: رأسه بأيقونة العنصر وطرفه على وسط الشاشة، ويرتفع قليلاً أثناء السحب */
@Composable
internal fun BoxScope.AimPin(icon: ImageVector, tint: Color, lifted: Boolean) {
    val up by animateDpAsState(if (lifted) 10.dp else 0.dp, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "pin")
    val fill = Theme.c.pin(tint)
    Box(Modifier.align(Alignment.Center).size(width = 14.dp, height = 6.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.32f)))
    Column(Modifier.align(Alignment.Center).offset { IntOffset(0, -(up + 31.dp).roundToPx()) }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(46.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(fill).border(3.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Box(Modifier.width(3.dp).height(16.dp).background(Color.White).padding(horizontal = 0.5.dp).background(fill))
    }
}

@Composable
internal fun AimCard(title: String, lat: Double, lng: Double, action: String, busy: Boolean, onCancel: () -> Unit, onDone: () -> Unit) {
    val c = Theme.c
    Text(title, style = Theme.t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(4.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.MapPin, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(coordsText(lat, lng), style = Theme.t.label, color = c.textDim, maxLines = 1)
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(action, onDone, Modifier.weight(1.4f), icon = Lucide.Check, loading = busy, height = 48.dp)
        Button("إلغاء", onCancel, Modifier.weight(1f), tone = Tone.Neutral, enabled = !busy, height = 48.dp)
    }
}

/** ما يُضاف إلى الخريطة */
@Composable
internal fun AddSheet(onLayer: (MapLayer) -> Unit, onLink: (() -> Unit)?, onDismiss: () -> Unit) {
    val c = Theme.c
    Sheet("إضافة إلى الخريطة", onDismiss) {
        ActionGrid(
            listOfNotNull(
                Act("موقع", Lucide.RadioTower, c.primary) { onLayer(MapLayer.Sites) },
                Act("جهاز MikroTik", Lucide.Router, c.success) { onLayer(MapLayer.Routers) },
                Act("راوتر", Lucide.Wifi, c.ink(NodeColor)) { onLayer(MapLayer.Nodes) },
                onLink?.let { Act("رابط", Lucide.Waypoints, c.violet, onClick = it) },
            ),
        )
    }
}

/** جهاز MikroTik يوضع في مكان الدبوس، واسمه يُعدَّل معه لمن له إدارة الأجهزة */
@Composable
internal fun PlaceRouterSheet(options: MapOptions, lat: Double, lng: Double, run: Runner, onNew: (() -> Unit)?, onDismiss: () -> Unit, onSave: (Long, String) -> Unit) {
    var device by remember { mutableStateOf(options.routers.firstOrNull { !it.placed }) }
    var name by remember { mutableStateOf(device?.name.orEmpty()) }
    Sheet("جهاز MikroTik على الخريطة", onDismiss) {
        if (options.routers.isEmpty()) EmptyState(Lucide.Router, "لا توجد أجهزة MikroTik في النظام بعد.")
        else {
            SearchPicker(
                "الجهاز", options.routers, device, MapDevice::name, { device = it; name = it.name }, icon = Lucide.Router,
                detail = { if (it.placed) "على الخريطة" else null }, value = MapDevice::name,
            )
            if (options.can.rename && device != null) {
                Spacer(Modifier.height(12.dp))
                Field(name, { name = it.take(100) }, "الاسم على الخريطة", icon = Lucide.Tag)
            }
            Spacer(Modifier.height(12.dp))
            Spot(lat, lng)
            Spacer(Modifier.height(16.dp))
            Button(
                "حفظ", { device?.let { onSave(it.id, name.trim()) } }, Modifier.fillMaxWidth(), icon = Lucide.Check,
                loading = run.isBusy("place"), enabled = device != null && name.isNotBlank(),
            )
        }
        if (onNew != null) {
            Spacer(Modifier.height(10.dp))
            Button("إضافة جهاز جديد", onNew, Modifier.fillMaxWidth(), icon = Lucide.Plus, tone = Tone.Neutral, height = 48.dp)
        }
    }
}

/** راوتر جديد في مكان الدبوس، أو تغيير اسم راوتر موجود */
@Composable
internal fun NodeSheet(node: MapNode?, lat: Double, lng: Double, run: Runner, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(node?.name.orEmpty()) }
    Sheet(if (node == null) "راوتر جديد" else "تعديل الراوتر", onDismiss) {
        Field(name, { name = it.take(120) }, "اسم الراوتر", icon = Lucide.Wifi, error = run.err("name"))
        Spacer(Modifier.height(12.dp))
        Spot(lat, lng)
        Spacer(Modifier.height(16.dp))
        Button("حفظ", { onSave(name.trim()) }, Modifier.fillMaxWidth(), icon = Lucide.Check, loading = run.isBusy("place"), enabled = name.isNotBlank())
    }
}

@Composable
private fun Spot(lat: Double, lng: Double) {
    val c = Theme.c
    Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.MapPin, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(coordsText(lat, lng), style = Theme.t.label, color = c.textDim)
    }
}

/** رابط بين طرفين: الطرف الثاني مرتّب من الأقرب ومعه بُعده */
@Composable
internal fun LinkSheet(scene: Scene, from: Mark?, types: List<KeyLabel>, run: Runner, onDismiss: () -> Unit, onSave: (a: Mark, b: Mark, type: String, capacity: String, label: String) -> Unit) {
    val ends = remember(scene) { scene.marks.filter { it is Mark.Site || it is Mark.Router || it is Mark.Point }.sortedWith(compareBy({ it.layer }, { it.name })) }
    var a by remember { mutableStateOf(from) }
    var b by remember { mutableStateOf<Mark?>(null) }
    var type by remember { mutableStateOf(types.firstOrNull()) }
    var capacity by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    fun away(m: Mark): Double = a?.let { metersBetween(it.lat, it.lng, m.lat, m.lng) } ?: 0.0
    val others = remember(ends, a) { ends.filter { it.key != a?.key }.sortedBy(::away) }
    val dot: @Composable (Mark) -> Unit = { m -> markLook(m).let { (icon, tint) -> IconOrb(icon, tint, size = 32.dp) } }
    Sheet("رابط جديد", onDismiss) {
        SearchPicker(
            "من", ends, a, Mark::name, { a = it; if (b?.key == it.key) b = null }, icon = Lucide.MapPin,
            detail = { it.layer.label }, value = Mark::name, leading = dot,
        )
        Spacer(Modifier.height(12.dp))
        SearchPicker(
            "إلى", others, b, Mark::name, { b = it }, icon = Lucide.MapPin, error = run.err("b"),
            detail = { if (a == null) it.layer.label else distanceText(away(it)) }, leading = dot,
        )
        Spacer(Modifier.height(12.dp))
        ChoiceRow("النوع", types, type, KeyLabel::label, { type = it })
        Spacer(Modifier.height(12.dp))
        FieldPair(
            { Field(capacity, { capacity = it.take(40) }, "السعة", it, icon = Lucide.Gauge, ltr = true, placeholder = "300 Mbps") },
            { Field(label, { label = it.take(120) }, "الوصف", it, icon = Lucide.FileText) },
        )
        Spacer(Modifier.height(16.dp))
        Button("حفظ", {
            val x = a
            val y = b
            if (x != null && y != null) onSave(x, y, type?.key ?: "wireless", capacity.trim(), label.trim())
        }, Modifier.fillMaxWidth(), icon = Lucide.Check, loading = run.isBusy("link"), enabled = a != null && b != null)
    }
}

/** بحث في كل ما على الخريطة، والمشترك باسمه وباقته */
@Composable
internal fun FindSheet(scene: Scene, onDismiss: () -> Unit, onPick: (Mark) -> Unit) {
    val marks = remember(scene) { scene.marks.sortedWith(compareBy({ it.layer }, { it.name })) }
    SearchSheet(
        "بحث في الخريطة", marks, Mark::name, onPick, onDismiss,
        detail = { if (it is Mark.Site) siteType(it.s.type) else if (it is Mark.Router) "MikroTik" else if (it is Mark.Sub) it.s.plan else "راوتر" },
        leading = { m -> markLook(m).let { (icon, tint) -> IconOrb(icon, tint, size = 32.dp) } },
    )
}
