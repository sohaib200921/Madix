package com.madixnexus.android.ui.screens.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.MapData
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.RouterR
import com.madixnexus.android.ui.nav.SiteR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.theme.Theme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot

private sealed interface Node {
    val x: Float
    val y: Float
    data class Site(override val x: Float, override val y: Float, val s: com.madixnexus.android.data.MapSite) : Node
    data class Router(override val x: Float, override val y: Float, val r: com.madixnexus.android.data.MapRouter) : Node
    data class Sub(override val x: Float, override val y: Float, val s: com.madixnexus.android.data.MapSub) : Node
}

private class Projected(val nodes: List<Node>, val links: List<Triple<Offset, Offset, com.madixnexus.android.data.MapLink>>)

/** يحوّل الإحداثيات الجغرافية إلى مستوى 0..1 مع الحفاظ على النسب */
private fun project(d: MapData): Projected? {
    val pts = buildList {
        d.sites.forEach { add(it.lat to it.lng) }
        d.routers.forEach { add(it.lat to it.lng) }
        d.subscribers.forEach { add(it.lat to it.lng) }
    }.filter { it.first != 0.0 || it.second != 0.0 }
    if (pts.isEmpty()) return null
    val minLat = pts.minOf { it.first }
    val maxLat = pts.maxOf { it.first }
    val minLng = pts.minOf { it.second }
    val maxLng = pts.maxOf { it.second }
    val k = cos(((minLat + maxLat) / 2) * PI / 180).toFloat().coerceAtLeast(0.2f)
    val w = ((maxLng - minLng) * k).toFloat().coerceAtLeast(1e-5f)
    val h = (maxLat - minLat).toFloat().coerceAtLeast(1e-5f)
    val span = maxOf(w, h)
    fun p(lat: Double, lng: Double): Offset {
        val x = ((lng - minLng) * k).toFloat()
        val y = (maxLat - lat).toFloat()
        // توسيط داخل مربع الوحدة
        return Offset((x + (span - w) / 2) / span, (y + (span - h) / 2) / span)
    }
    val nodes = buildList<Node> {
        d.subscribers.filter { it.lat != 0.0 }.forEach { val o = p(it.lat, it.lng); add(Node.Sub(o.x, o.y, it)) }
        d.sites.filter { it.lat != 0.0 }.forEach { val o = p(it.lat, it.lng); add(Node.Site(o.x, o.y, it)) }
        d.routers.filter { it.lat != 0.0 }.forEach { val o = p(it.lat, it.lng); add(Node.Router(o.x, o.y, it)) }
    }
    val links = d.links.filter { it.a.lat != 0.0 && it.b.lat != 0.0 }.map { Triple(p(it.a.lat, it.a.lng), p(it.b.lat, it.b.lng), it) }
    return Projected(nodes, links)
}

@Composable
fun MapScreen(focus: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val (state, loader) = rememberLoader("map") { app.repo.map() }
    val session by app.session.state.collectAsState()
    val canSites = session.has("sites")
    val load by state
    val data = load.data
    val projected = remember(data) { data?.let(::project) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var selected by remember { mutableStateOf<Node?>(null) }
    var showSubs by remember { mutableStateOf(true) }
    var canvas by remember { mutableStateOf(IntSize.Zero) }
    var focused by remember(focus) { mutableStateOf(focus == null) }
    val measurer = rememberTextMeasurer()
    val label = Theme.t.caption
    val pulse = rememberInfiniteTransition(label = "map")
    val p by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "p")

    // فتح الخريطة على عنصر محدد (مشترك/موقع/جهاز) وتكبيرها حوله
    LaunchedEffect(projected, canvas, focused) {
        if (focused || projected == null || canvas == IntSize.Zero) return@LaunchedEffect
        focused = true
        val node = focusNode(projected, focus) ?: return@LaunchedEffect
        val side = minOf(canvas.width, canvas.height) * 0.86f
        val origin = Offset((canvas.width - side) / 2f, (canvas.height - side) / 2f)
        val target = 4f
        scale = target
        offset = Offset(canvas.width / 2f, canvas.height * 0.42f) - (origin + Offset(node.x * side, node.y * side)) * target
        selected = node
    }

    Backdrop {
        when {
            projected != null -> {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvas = it }
                        .pointerInput(projected) {
                            detectTransformGestures { centroid, pan, zoom, _ ->
                                val ns = (scale * zoom).coerceIn(0.6f, 14f)
                                // التكبير حول نقطة اللمس
                                offset = (offset - centroid) * (ns / scale) + centroid + pan
                                scale = ns
                            }
                        }
                        .pointerInput(projected, showSubs) {
                            detectTapGestures { pos ->
                                val side = minOf(size.width, size.height) * 0.86f
                                val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
                                val hit = projected.nodes.filter { showSubs || it !is Node.Sub }.minByOrNull { n ->
                                    val sp = origin * 1f + Offset(n.x * side, n.y * side)
                                    val v = sp * scale + offset
                                    hypot(v.x - pos.x, v.y - pos.y)
                                }
                                selected = hit?.takeIf { n ->
                                    val v = (origin + Offset(n.x * side, n.y * side)) * scale + offset
                                    hypot(v.x - pos.x, v.y - pos.y) < 28.dp.toPx()
                                }
                            }
                        },
                ) {
                    val side = minOf(size.width, size.height) * 0.86f
                    val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
                    fun at(x: Float, y: Float) = (origin + Offset(x * side, y * side)) * scale + offset
                    // شبكة نقطية خافتة
                    val grid = 36.dp.toPx()
                    var gx = (offset.x % grid + grid) % grid
                    while (gx < size.width) {
                        var gy = (offset.y % grid + grid) % grid
                        while (gy < size.height) { drawCircle(c.stroke, 1.2f, Offset(gx, gy)); gy += grid }
                        gx += grid
                    }
                    projected.links.forEach { (a, b, l) ->
                        val col = when (l.type) { "fiber" -> c.violet; "wireless" -> c.accent; "cable" -> c.warning; else -> c.textFaint }
                        drawLine(
                            col.copy(alpha = 0.75f), at(a.x, a.y), at(b.x, b.y), strokeWidth = 2.dp.toPx(),
                            pathEffect = if (l.type == "wireless") PathEffect.dashPathEffect(floatArrayOf(10f, 8f), phase = -p * 18f) else null,
                        )
                    }
                    projected.nodes.forEach { n ->
                        val o = at(n.x, n.y)
                        if (o.x < -40 || o.y < -40 || o.x > size.width + 40 || o.y > size.height + 40) return@forEach
                        val on = selected == n
                        when (n) {
                            is Node.Sub -> if (showSubs) {
                                val col = if (n.s.online) c.accent else Status.subscriber(c, n.s.state).color.copy(alpha = 0.7f)
                                drawCircle(col, (if (on) 6.dp else 3.dp).toPx(), o)
                            }
                            is Node.Site -> {
                                val r = 9.dp.toPx()
                                drawRoundRect(c.surfaceHigh, Offset(o.x - r, o.y - r), Size(r * 2, r * 2), CornerRadius(r * 0.45f))
                                drawRoundRect(if (on) c.primary else c.strokeStrong, Offset(o.x - r, o.y - r), Size(r * 2, r * 2), CornerRadius(r * 0.45f), style = Stroke(2.dp.toPx()))
                                drawCircle(c.primary, 2.5.dp.toPx(), o)
                                if (scale > 1.6f || on) drawText(measurer.measure(n.s.name, label.copy(color = c.text)), topLeft = Offset(o.x + r + 4f, o.y - r))
                            }
                            is Node.Router -> {
                                val col = Status.router(c, n.r.status).color
                                val r = 7.dp.toPx()
                                if (n.r.status == "online") drawCircle(col.copy(alpha = 0.35f * (1f - p)), r * (1f + 1.6f * p), o)
                                drawCircle(col, r, o)
                                drawCircle(Color.White, r * 0.38f, o)
                                if (on) drawCircle(c.text, r + 4.dp.toPx(), o, style = Stroke(1.5.dp.toPx()))
                                if (scale > 1.3f || on) drawText(measurer.measure(n.r.name, label.copy(color = c.text)), topLeft = Offset(o.x + r + 4f, o.y - r))
                            }
                        }
                    }
                }
            }
            load.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ErrorState(load.error ?: "", { loader.refresh() }) }
            data != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyState(Lucide.Map, "لا توجد مواقع على الخريطة") }
        }

        // الشريط العلوي
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Lucide.ChevronRight, { nav.popBackStack() })
                Spacer(Modifier.width(10.dp))
                Text("الخريطة", style = Theme.t.title, color = c.text, modifier = Modifier.weight(1f))
                RoundIcon(Lucide.Maximize2, { scale = 1f; offset = Offset.Zero })
                Spacer(Modifier.width(8.dp))
                RoundIcon(Lucide.RefreshCw, { loader.refresh() })
            }
            if (data != null) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tag("${data.sites.size} موقع", c.primary, icon = Lucide.RadioTower)
                    Tag("${data.routers.count { it.status == "online" }}/${data.routers.size} جهاز", c.success, icon = Lucide.Router)
                    Tag("${data.links.size} رابط", c.violet, icon = Lucide.Waypoints)
                    ActionChip(if (showSubs) "${data.subscribers.size} مشترك" else "إظهار المشتركين", Lucide.Users, { showSubs = !showSubs }, tint = if (showSubs) c.accent else c.textDim)
                }
            }
        }

        // بطاقة العنصر المحدد
        AnimatedVisibility(
            selected != null, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
        ) {
            val n = selected
            Glass(Modifier.fillMaxWidth().navigationBarsPadding().padding(14.dp)) {
                when (n) {
                    is Node.Router -> {
                        val st = Status.router(c, n.r.status)
                        Text(n.r.name, style = Theme.t.title, color = c.text)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Tag(st.label, st.color)
                            Tag("${Fmt.int(n.r.clients)} متصل", c.primary, icon = Lucide.Users)
                            n.r.cpu?.let { Tag("المعالج $it%", c.warning, icon = Lucide.Cpu) }
                            if (n.r.bps > 0) Tag(Fmt.bps(n.r.bps), c.accent, icon = Lucide.Activity)
                        }
                        n.r.site?.let { Spacer(Modifier.height(4.dp)); Text(it, style = Theme.t.caption, color = c.textDim) }
                        Spacer(Modifier.height(12.dp))
                        Button("تفاصيل الجهاز", { nav.navigate(RouterR(n.r.id)) }, Modifier.fillMaxWidth(), icon = Lucide.Router, height = 46.dp)
                    }
                    is Node.Sub -> {
                        val st = Status.subscriber(c, n.s.state)
                        Text(n.s.name, style = Theme.t.title, color = c.text)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Tag(st.label, st.color)
                            if (n.s.online) Tag("متصل", c.accent)
                            n.s.plan?.let { Tag(it, c.violet) }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button("ملف المشترك", { nav.navigate(SubscriberR(n.s.id)) }, Modifier.fillMaxWidth(), icon = Lucide.User, height = 46.dp)
                    }
                    is Node.Site -> {
                        Text(n.s.name, style = Theme.t.title, color = c.text)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Tag(siteType(n.s.type), c.primary, icon = Lucide.RadioTower)
                            Tag("${n.s.routers} جهاز", c.success)
                            Tag("${n.s.subscribers} مشترك", c.accent)
                        }
                        n.s.area?.let { Spacer(Modifier.height(4.dp)); Text(it, style = Theme.t.caption, color = c.textDim) }
                        Spacer(Modifier.height(10.dp))
                        if (canSites) Button("تفاصيل الموقع", { nav.navigate(SiteR(n.s.id)) }, Modifier.fillMaxWidth(), icon = Lucide.RadioTower, height = 46.dp)
                        else Button("إغلاق", { selected = null }, Modifier.fillMaxWidth(), tone = Tone.Neutral, height = 44.dp)
                    }
                    null -> Unit
                }
            }
        }
    }
}

/** العنصر المطلوب من صيغة الموقع: sub:12 أو site:3 أو router:7 */
private fun focusNode(p: Projected, focus: String?): Node? {
    val kind = focus?.substringBefore(':') ?: return null
    val id = focus.substringAfter(':').toLongOrNull() ?: return null
    return p.nodes.firstOrNull { n ->
        when (n) {
            is Node.Sub -> kind == "sub" && n.s.id == id
            is Node.Site -> kind == "site" && n.s.id == id
            is Node.Router -> kind == "router" && n.r.id == id
        }
    }
}

private fun siteType(t: String) = when (t) {
    "tower" -> "برج"
    "station" -> "محطة"
    "office" -> "مكتب"
    "box" -> "نقطة توزيع"
    "other" -> "أخرى"
    else -> "موقع"
}
