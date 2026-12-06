package com.madixnexus.android.ui.screens.network

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.CableCounter
import com.madixnexus.android.data.CableFinding
import com.madixnexus.android.data.CableHistory
import com.madixnexus.android.data.CableLink
import com.madixnexus.android.data.CablePair
import com.madixnexus.android.data.CablePairLite
import com.madixnexus.android.data.CablePeer
import com.madixnexus.android.data.CablePort
import com.madixnexus.android.data.CablePorts
import com.madixnexus.android.data.CableResult
import com.madixnexus.android.data.CableRouter
import com.madixnexus.android.data.CableSettings
import com.madixnexus.android.data.CableWire
import com.madixnexus.android.data.DeepOffer
import com.madixnexus.android.data.Repo
import com.madixnexus.android.ui.Load
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.InfoRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.CableCheckR
import com.madixnexus.android.ui.nav.CableTestR
import com.madixnexus.android.ui.nav.RouterR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------
// فحص الكابلات: منافذ الأجهزة، فحص منفذ والفحص العميق، خريطة الكابلات، السجل، والفحص الدوري
// ---------------------------------------------------------------------

/** مستوى نتيجة: التسمية واللون والأيقونة */
internal class CableLevel(val label: String, val color: Color, val icon: ImageVector)

@Composable
internal fun cableLevel(level: String): CableLevel {
    val c = Theme.c
    return when (level) {
        "bad" -> CableLevel("خلل", c.danger, Lucide.CircleX)
        "warn" -> CableLevel("يحتاج انتباهاً", c.warning, Lucide.TriangleAlert)
        "info" -> CableLevel("معلومة", c.info, Lucide.Info)
        else -> CableLevel("سليم", c.success, Lucide.CircleCheck)
    }
}

/** لون حالة زوج أو سلك */
@Composable
private fun clsColor(cls: String): Color {
    val c = Theme.c
    return when (cls) {
        "bad" -> c.danger
        "warn" -> c.warning
        "muted" -> c.textFaint
        else -> c.success
    }
}

private fun sourceLabel(s: String) = when (s) {
    "deep" -> "عميق"
    "auto" -> "دوري"
    else -> "يدوي"
}

private fun metres(m: Int) = "${Fmt.int(m)} م"

private val Intervals = listOf(1, 2, 3, 6, 12, 24)

private fun intervalLabel(h: Int) = when (h) {
    1 -> "ساعة"
    2 -> "ساعتين"
    24 -> "يوم"
    in 3..10 -> "$h ساعات"
    else -> "$h ساعة"
}

/** ألوان الأزواج الأربعة بمعيار T568B */
private val PairColors = listOf(Color(0xFFF97316), Color(0xFF16A34A), Color(0xFF2563EB), Color(0xFF92400E))

private fun isArabic(s: String) = s.any { Character.UnicodeBlock.of(it) == Character.UnicodeBlock.ARABIC }

// ---------------------------------------------------------------------
// الصفحة الرئيسية
// ---------------------------------------------------------------------

@Composable
fun CablesScreen(router: Long? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val (state, loader) = rememberLoader("cables") { app.repo.cables() }
    val load by state
    var picked by rememberSaveable { mutableStateOf(router) }
    var settings by remember { mutableStateOf(false) }

    val d0 = load.data
    val routers = d0?.routers.orEmpty().distinctBy { it.id }
    val current = routers.firstOrNull { it.id == picked } ?: routers.firstOrNull { it.id == d0?.selected } ?: routers.firstOrNull()
    val ports = current?.let { r -> rememberLoader("cable-ports:${r.id}") { app.repo.cablePorts(r.id) } }
    RefreshOnReturn {
        loader.refresh(silent = true)
        ports?.second?.refresh(silent = true)
    }

    Screen(
        "فحص الكابلات",
        refreshing = load.refreshing,
        onRefresh = {
            loader.refresh()
            ports?.second?.refresh()
        },
        actions = { if (d0 != null) RoundIcon(Lucide.Timer, { settings = true }, tint = if (d0.settings.auto) c.success else c.textDim) },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 120.dp) { d ->
            item(key = "stats") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(Lucide.CircleX, "منافذ فيها خلل", Fmt.int(d.stats.bad), if (d.stats.bad > 0) c.danger else c.textFaint, Modifier.weight(1f))
                        StatTile(Lucide.TriangleAlert, "تحتاج انتباهاً", Fmt.int(d.stats.warn), if (d.stats.warn > 0) c.warning else c.textFaint, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(Lucide.CircleCheck, "سليمة في آخر فحص", Fmt.int(d.stats.ok), c.success, Modifier.weight(1f))
                        StatTile(Lucide.ScanLine, "فحوص 30 يوماً", Fmt.int(d.stats.checks), c.info, Modifier.weight(1f))
                    }
                }
            }
            if (routers.isEmpty()) {
                item(key = "none") { EmptyState(Lucide.Router, "لا توجد أجهزة MikroTik") }
            } else {
                item(key = "routers") { RouterStrip(routers, current?.id) { picked = it } }
                if (current != null && ports != null) {
                    item(key = "ports") {
                        val pl by ports.first
                        PortsPanel(pl, onReload = { ports.second.refresh() }) { p -> nav.navigate(CableTestR(current.id, p.name, current.name)) }
                    }
                }
            }
            val links = d.links.distinctBy { it.check }
            item(key = "links-title") {
                SectionTitle("خريطة الكابلات بين الأجهزة") { if (links.isNotEmpty()) Tag("${Fmt.int(links.size)} كابل", c.primary) }
            }
            if (links.isEmpty()) item(key = "links-empty") { EmptyState(Lucide.Cable, "لم تُكتشف كابلات بين الأجهزة بعد") }
            links.forEach { l -> item(key = "l${l.check}") { LinkRow(l) { nav.navigate(CableCheckR(l.check)) } } }
            item(key = "auto") { AutoCard(d.settings, d.lastScan) { settings = true } }
            val hist = d.history.distinctBy { it.id }
            item(key = "hist-title") { SectionTitle("سجل الفحوص") }
            if (hist.isEmpty()) item(key = "hist-empty") { EmptyState(Lucide.History, "لا توجد فحوص بعد") }
            hist.forEach { h -> item(key = "h${h.id}") { HistoryRow(h) { nav.navigate(CableCheckR(h.id)) } } }
        }
    }

    if (settings && d0 != null) {
        CableSettingsSheet(d0.settings, onDismiss = { settings = false }) {
            settings = false
            loader.refresh(silent = true)
        }
    }
}

/** أجهزة MikroTik كشرائح للاختيار */
@Composable
internal fun RouterStrip(routers: List<CableRouter>, current: Long?, onPick: (Long) -> Unit) {
    val c = Theme.c
    val list = rememberLazyListState(initialFirstVisibleItemIndex = routers.indexOfFirst { it.id == current }.coerceAtLeast(0))
    LazyRow(Modifier.fillMaxWidth(), state = list, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(routers, key = { it.id }) { r ->
            val on = r.id == current
            val color = if (!r.active) c.textFaint else Status.router(c, r.status).color
            val shape = RoundedCornerShape(14.dp)
            Row(
                Modifier
                    .clip(shape)
                    .background(if (on) c.primary.copy(alpha = 0.14f) else c.surface)
                    .border(1.dp, if (on) c.primary.copy(alpha = 0.7f) else c.stroke, shape)
                    .pressable { onPick(r.id) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusDot(color, pulse = on && r.active && r.status == "online")
                Spacer(Modifier.width(8.dp))
                Text(r.name, style = Theme.t.bodyStrong, color = if (on) c.text else c.textDim, maxLines = 1)
                if (!r.active) {
                    Spacer(Modifier.width(6.dp))
                    Text("موقوف", style = Theme.t.caption, color = c.textFaint)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// منافذ الجهاز
// ---------------------------------------------------------------------

@Composable
internal fun PortsPanel(load: Load<CablePorts>, onReload: () -> Unit, onOpen: (CablePort) -> Unit) {
    val c = Theme.c
    val d = load.data
    Panel(
        Lucide.EthernetPort, "منافذ الجهاز",
        trailing = {
            if (load.loading && d != null) CircularProgressIndicator(Modifier.size(18.dp), color = c.primary, strokeWidth = 2.dp)
            else RoundIcon(Lucide.RefreshCw, onReload, tint = c.textDim, size = 34.dp)
        },
    ) {
        when {
            d == null && load.error != null -> Banner(Lucide.TriangleAlert, load.error.orEmpty(), c.danger)
            d == null -> PortSkeletons()
            d.ports.isEmpty() -> EmptyState(Lucide.EthernetPort, "لا توجد منافذ Ethernet على هذا الجهاز")
            else -> PortGrid(d.ports.distinctBy { it.name }, onOpen)
        }
        if (d != null && load.error != null) {
            Spacer(Modifier.height(10.dp))
            Banner(Lucide.TriangleAlert, load.error.orEmpty(), c.warning)
        }
    }
}

@Composable
private fun PortSkeletons() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(2) { Skeleton(Modifier.weight(1f), height = 116.dp) }
            }
        }
    }
}

/** شبكة المنافذ: عمودان بارتفاع متساوٍ في كل صف */
@Composable
private fun PortGrid(ports: List<CablePort>, onOpen: (CablePort) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ports.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { p -> PortTile(p, Modifier.weight(1f).fillMaxHeight()) { onOpen(p) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PortTile(p: CablePort, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val (stateText, stateColor) = when {
        p.disabled -> "معطّل" to c.textFaint
        p.running -> "متصل" to c.success
        else -> "لا رابط" to c.danger
    }
    val last = p.last
    val lastLevel = last?.let { cableLevel(it.level) }
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(c.surface)
            .border(1.dp, if (last?.level == "bad") c.danger.copy(alpha = 0.45f) else c.stroke, shape)
            .pressable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Jack(stateColor, p.sfp, Modifier.size(width = 32.dp, height = 26.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                BasicText(
                    p.name, style = Theme.t.mono.copy(color = c.text, textDirection = TextDirection.Ltr), maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = Theme.t.mono.fontSize),
                )
                DotLabel(stateText, stateColor, pulse = p.running && !p.disabled)
            }
        }
        if (p.wan || p.sfp) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (p.wan) Tag("WAN", c.info)
                if (p.sfp) Tag("SFP", c.violet)
            }
        }
        val note = p.comment.trim().takeUnless { (p.wan && it.equals("WAN", true)) || (p.sfp && it.equals("SFP", true)) }
        if (!note.isNullOrBlank()) Text(note, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        PeerLine(p.peer)
        if (p.errors > 0 || p.linkDowns > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (p.errors > 0) MiniStat(Lucide.TriangleAlert, "${Fmt.int(p.errors)} خطأ", c.warning)
                if (p.linkDowns > 0) MiniStat(Lucide.Unplug, "${Fmt.int(p.linkDowns)} انقطاع", c.textDim)
            }
        }
        Spacer(Modifier.weight(1f))
        Hairline()
        if (last != null && lastLevel != null) DotLabel("${lastLevel.label} · ${last.ago}", lastLevel.color)
        else DotLabel("لم يُفحص بعد", c.textFaint)
    }
}

/** مقبس المنفذ: RJ45 بأطرافه الثمانية، أو قفص وحدة SFP */
@Composable
private fun Jack(color: Color, sfp: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val line = 1.6.dp.toPx()
        val body = color.copy(alpha = 0.14f)
        if (sfp) {
            val r = CornerRadius(4.dp.toPx())
            drawRoundRect(body, cornerRadius = r)
            drawRoundRect(color, cornerRadius = r, style = Stroke(line))
            val hole = h * 0.17f
            drawCircle(color, hole, Offset(w * 0.33f, h / 2), style = Stroke(line))
            drawCircle(color, hole, Offset(w * 0.67f, h / 2), style = Stroke(line))
        } else {
            val tab = w * 0.38f
            val top = h * 0.72f
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, top)
                lineTo((w + tab) / 2, top)
                lineTo((w + tab) / 2, h)
                lineTo((w - tab) / 2, h)
                lineTo((w - tab) / 2, top)
                lineTo(0f, top)
                close()
            }
            drawPath(path, body)
            drawPath(path, color, style = Stroke(line, join = StrokeJoin.Round))
            val gap = w / 9f
            for (i in 1..8) {
                drawLine(color, Offset(gap * i, h * 0.14f), Offset(gap * i, h * 0.42f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

/** الجهاز على الطرف الآخر من المنفذ في سطر */
@Composable
private fun PeerLine(peer: CablePeer?) {
    if (peer == null) return
    val c = Theme.c
    val icon = when {
        peer.kind == "many" -> Lucide.Users
        peer.system != null -> Lucide.Router
        peer.kind == "host" -> Lucide.MonitorSmartphone
        else -> Lucide.ArrowLeftRight
    }
    val text = if (peer.kind == "many") "خلفه ${Fmt.int(peer.macs)} جهازاً"
    else listOfNotNull(peer.name, peer.remotePort.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) }).joinToString(" · ")
    val tint = if (peer.remembered) c.textFaint else c.info
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, style = Theme.t.caption, color = if (peer.remembered) c.textFaint else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MiniStat(icon: ImageVector, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = Theme.t.caption, color = color, maxLines = 1)
    }
}

// ---------------------------------------------------------------------
// خريطة الكابلات، السجل، والفحص الدوري
// ---------------------------------------------------------------------

@Composable
internal fun LinkRow(l: CableLink, onClick: () -> Unit) {
    val c = Theme.c
    val lv = cableLevel(l.level)
    val farSub = when {
        l.to.port.isNotBlank() -> "المنفذ ${Fmt.ltr(l.to.port)}"
        l.to.model.isNotBlank() -> l.to.model
        l.to.address.isNotBlank() -> Fmt.ltr(l.to.address)
        else -> "—"
    } + if (l.to.id == null && l.to.kind == "neighbor") " · خارج النظام" else ""
    Glass(Modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EndText(l.from.name, "المنفذ ${Fmt.ltr(l.from.port)}", Lucide.Router, c.primary, Modifier.weight(1f))
            WireSpan(l.length, lv.color, Modifier.width(78.dp).padding(horizontal = 6.dp))
            EndText(
                l.to.name.ifBlank { "جهاز غير معروف" }, farSub,
                if (l.to.kind == "host") Lucide.MonitorSmartphone else Lucide.Router,
                if (l.to.id != null) c.primary else c.textDim, Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Tag(lv.label, lv.color, icon = lv.icon)
            l.pairs.forEach { PairChip(it) }
        }
        Spacer(Modifier.height(6.dp))
        Text(if (l.level == "ok") "آخر فحص ${Fmt.ago(l.at)}" else l.summary, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EndText(title: String, sub: String, icon: ImageVector, tint: Color, modifier: Modifier) {
    val c = Theme.c
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        IconOrb(icon, tint, size = 34.dp, iconSize = 16.dp)
        Spacer(Modifier.height(6.dp))
        Text(title, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Text(sub, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** الكابل بين طرفين مع طوله */
@Composable
private fun WireSpan(length: Int?, color: Color, modifier: Modifier) {
    val c = Theme.c
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            val y = size.height / 2
            val r = 3.dp.toPx()
            drawLine(color.copy(alpha = 0.8f), Offset(r, y), Offset(size.width - r, y), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(color, r, Offset(r, y))
            drawCircle(color, r, Offset(size.width - r, y))
        }
        Spacer(Modifier.height(4.dp))
        Text(length?.let { metres(it) } ?: "—", style = Theme.t.caption, color = if (length != null) c.text else c.textFaint, maxLines = 1)
    }
}

@Composable
private fun PairChip(p: CablePairLite) {
    val c = Theme.c
    val tone = if (p.cls == "ok") c.textDim else clsColor(p.cls)
    val extra = if (p.cls == "ok") "" else {
        val word = when (p.state) {
            "short" -> "تماس"
            "open" -> "قطع"
            else -> p.text
        }
        " · $word" + if (p.m != null && p.state in setOf("short", "open")) " ${p.m}م" else ""
    }
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(tone.copy(alpha = 0.10f)).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(hex(p.hex, c.textFaint)))
        Spacer(Modifier.width(5.dp))
        Text("${p.no}$extra", style = Theme.t.caption, color = tone, maxLines = 1)
    }
}

@Composable
internal fun HistoryRow(h: CableHistory, onClick: () -> Unit) {
    val c = Theme.c
    val lv = cableLevel(h.level)
    Glass(Modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            IconOrb(lv.icon, lv.color, size = 38.dp, iconSize = 18.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(h.port, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.text, maxLines = 1)
                    Text(" · ${h.router}", style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                }
                Text(h.summary, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tag(lv.label, lv.color)
                    Tag(sourceLabel(h.source), if (h.source == "deep") c.info else c.textDim)
                    h.length?.let { Tag(metres(it), c.accent, icon = Lucide.Ruler) }
                    Text(Fmt.ago(h.at), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun AutoCard(s: CableSettings, lastScan: String?, onClick: () -> Unit) {
    val c = Theme.c
    val tint = if (s.auto) c.success else c.textDim
    Glass(Modifier.fillMaxWidth(), onClick = onClick, tint = if (s.auto) c.success else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Timer, tint, size = 40.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("الفحص الدوري", style = Theme.t.heading, color = c.text)
                if (s.auto) {
                    Text(
                        "كل ${intervalLabel(s.intervalHours)} · حد الأخطاء ${Fmt.int(s.errorsMin)} · حد الانقطاعات ${Fmt.int(s.downsMin)}",
                        style = Theme.t.caption, color = c.textDim,
                    )
                }
                lastScan?.let { Text("آخر فحص دوري ${Fmt.ago(it)}", style = Theme.t.caption, color = c.textFaint) }
            }
            Spacer(Modifier.width(8.dp))
            Tag(if (s.auto) "يعمل" else "مطفأ", tint)
        }
    }
}

@Composable
private fun CableSettingsSheet(initial: CableSettings, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val app = LocalApp.current
    val run = rememberRunner()
    var auto by rememberSaveable { mutableStateOf(initial.auto) }
    var interval by rememberSaveable { mutableIntStateOf(initial.intervalHours) }
    var errors by rememberSaveable { mutableStateOf(initial.errorsMin.toString()) }
    var downs by rememberSaveable { mutableStateOf(initial.downsMin.toString()) }
    Sheet("الفحص الدوري", onDismiss) {
        ToggleRow("فحص المنافذ تلقائياً", auto, { auto = it }, icon = Lucide.Timer, subtitle = "تنبيه على تيليجرام عند خلل")
        if (auto) {
            Spacer(Modifier.height(16.dp))
            ChoiceRow("كل", (Intervals + interval).distinct().sorted(), interval, ::intervalLabel, { interval = it })
            run.err("interval_hours")?.let { Text(it, style = Theme.t.caption, color = Theme.c.danger, modifier = Modifier.padding(top = 6.dp)) }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Field(
                    errors, { v -> errors = v.filter(Char::isDigit).take(6) }, "حد الأخطاء", Modifier.weight(1f),
                    icon = Lucide.TriangleAlert, keyboard = KeyboardType.Number, ltr = true, error = run.err("errors_min"),
                )
                Field(
                    downs, { v -> downs = v.filter(Char::isDigit).take(4) }, "حد الانقطاعات", Modifier.weight(1f),
                    icon = Lucide.Unplug, keyboard = KeyboardType.Number, ltr = true, error = run.err("downs_min"),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(
            "حفظ", {
                // الحدود مخفية حين يكون الفحص الدوري مطفأً، فتُحفظ بآخر قيمة صالحة
                val e = if (auto) errors else (errors.toIntOrNull()?.takeIf { it in 1..100_000 } ?: initial.errorsMin).toString()
                val n = if (auto) downs else (downs.toIntOrNull()?.takeIf { it in 1..1_000 } ?: initial.downsMin).toString()
                run.run("save", onDone = { onSaved() }) {
                    app.repo.cableSettings(mapOf("auto" to auto, "interval_hours" to interval, "errors_min" to e, "downs_min" to n))
                }
            },
            Modifier.fillMaxWidth(), icon = Lucide.Save, loading = run.isBusy("save"),
        )
    }
}

// ---------------------------------------------------------------------
// فحص منفذ حيّ، ونتيجة محفوظة
// ---------------------------------------------------------------------

/** يبقى الفحص في ViewModel فلا يُعاد الطلب عند تدوير الشاشة */
class CableTestModel : ViewModel() {
    var result by mutableStateOf<CableResult?>(null)
        private set

    /** «test» أو «deep» أثناء الفحص */
    var running by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var started = false

    fun start(repo: Repo, router: Long, port: String) {
        if (started) return
        started = true
        run(repo, router, port, deep = false)
    }

    fun run(repo: Repo, router: Long, port: String, deep: Boolean) {
        if (running != null) return
        running = if (deep) "deep" else "test"
        error = null
        viewModelScope.launch {
            try {
                result = if (deep) repo.cableDeep(router, port) else repo.cableTest(router, port)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.friendly()
            } finally {
                running = null
            }
        }
    }
}

@Composable
fun CableTestScreen(router: Long, port: String, name: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val vm: CableTestModel = viewModel(key = "cable-test:$router:$port")
    var ask by remember { mutableStateOf(false) }
    LaunchedEffect(vm) { vm.start(app.repo, router, port) }
    val r = vm.result
    val running = vm.running
    val error = vm.error

    Screen(
        "فحص المنفذ ${Fmt.ltr(port)}",
        subtitle = name ?: r?.router,
        actions = { RoundIcon(Lucide.RefreshCw, { vm.run(app.repo, router, port, deep = false) }, tint = if (running != null) c.textFaint else c.textDim) },
    ) {
        when {
            running != null -> item(key = "running") { CableRunning(deep = running == "deep", port = port) }
            r == null && error != null -> item(key = "failed") { ErrorState(error, { vm.run(app.repo, router, port, deep = false) }) }
            else -> {
                if (error != null) item(key = "error") { Banner(Lucide.CircleX, error, c.danger) }
                if (r != null) cableResult(r, name, canDeep = s.can("routers.control"), onDeep = { ask = true }, onRouter = { nav.navigate(RouterR(it)) })
            }
        }
    }

    if (ask) {
        val poe = r?.deepOffer?.poe == true
        Confirm(
            "فحص عميق للمنفذ ${Fmt.ltr(port)}؟",
            message = if (poe) "سيُفصل المنفذ ثانيتين ثم يُعاد، والجهاز الذي يغذّيه سيقلع من جديد خلال دقيقة أو دقيقتين." else "سيُفصل المنفذ ثانيتين ثم يُعاد.",
            confirm = "افحص الآن", icon = Lucide.Ruler, onDismiss = { ask = false },
        ) {
            ask = false
            vm.run(app.repo, router, port, deep = true)
        }
    }
}

@Composable
fun CableCheckScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val (state, loader) = rememberLoader("cable-check:$id") { app.repo.cableCheck(id) }
    val load by state
    val r0 = load.data
    Screen(
        r0?.let { "فحص المنفذ ${Fmt.ltr(it.port)}" } ?: "نتيجة الفحص",
        subtitle = r0?.router,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 120.dp) { r ->
            cableResult(r, r.router, canDeep = false, onDeep = null, onRouter = { nav.navigate(RouterR(it)) })
            val rid = r.routerId
            if (rid != null && r.port.isNotBlank()) {
                item(key = "again") {
                    Button("فحص من جديد", { nav.navigate(CableTestR(rid, r.port, r.router)) }, Modifier.fillMaxWidth(), icon = Lucide.RefreshCw, tone = Tone.Neutral, height = 48.dp)
                }
            }
        }
    }
}

/** أثناء الفحص: إشارة تسري في الأزواج الأربعة */
@Composable
internal fun CableRunning(deep: Boolean, port: String) {
    val c = Theme.c
    val t = rememberInfiniteTransition(label = "cable")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart), label = "pulse")
    Glass(Modifier.fillMaxWidth(), tint = if (deep) c.primary else c.accent) {
        Canvas(Modifier.fillMaxWidth().height(76.dp)) {
            val gap = size.height / 5f
            val tail = 64.dp.toPx()
            val stroke = 4.dp.toPx()
            PairColors.forEachIndexed { i, col ->
                val y = gap * (i + 1)
                drawLine(col.copy(alpha = 0.2f), Offset(0f, y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
                // من الجهاز (اليمين) نحو الطرف الآخر
                val x = size.width - ((p + i * 0.17f) % 1f) * (size.width + tail)
                drawLine(
                    Brush.horizontalGradient(listOf(col, col.copy(alpha = 0f)), startX = x, endX = x + tail),
                    Offset(x, y), Offset(x + tail, y), strokeWidth = stroke, cap = StrokeCap.Round,
                )
                drawCircle(col, 4.5.dp.toPx(), Offset(x, y))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(if (deep) "فحص عميق: قياس الأزواج" else "قراءة حالة المنفذ", style = Theme.t.heading, color = c.text, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(port, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.textDim, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

// ---------------------------------------------------------------------
// عرض النتيجة
// ---------------------------------------------------------------------

/** نتيجة الفحص كأقسام متتالية في القائمة */
internal fun LazyListScope.cableResult(r: CableResult, routerName: String?, canDeep: Boolean, onDeep: (() -> Unit)?, onRouter: (Long) -> Unit) {
    item(key = "verdict") { Verdict(r, routerName) }
    item(key = "route") { CableRoute(r, routerName, onRouter) }
    if (r.pairs.isNotEmpty()) {
        item(key = "pairs") { Panel(Lucide.Cable, "الأزواج والطول") { PairsView(r) } }
        if (r.wires.isNotEmpty()) item(key = "wires") { Panel(Lucide.EthernetPort, "الأسلاك الثمانية في الرأس") { WiresView(r.wires) } }
    }
    val findings = r.findings.filterIndexed { i, f -> !(i == 0 && f.text == r.headline && r.level != "ok") }
    if (findings.isNotEmpty()) item(key = "findings") { Panel(Lucide.ScanLine, "التشخيص") { Findings(findings) } }
    val offer = r.deepOffer
    if (offer != null) {
        if (!offer.ok) item(key = "deep") { DeepBlocked(offer) }
        else if (canDeep && onDeep != null) item(key = "deep") { DeepCard(offer, onDeep) }
    }
    val peer = r.peer
    val peerRows = peerRows(peer)
    if (peer != null && peerRows.isNotEmpty()) {
        item(key = "peer") {
            Panel(if (peer.kind == "host") Lucide.Smartphone else Lucide.Router, if (peer.remembered) "الطرف الآخر (آخر ما عُرف)" else "الطرف الآخر") { KvRows(peerRows) }
        }
    }
    if (r.link.isNotEmpty()) item(key = "link") { Panel(Lucide.Gauge, "حالة الرابط") { KvRows(r.link.toPairs()) } }
    if (r.sfp.isNotEmpty()) item(key = "sfp") { Panel(Lucide.Zap, "وحدة SFP") { KvRows(r.sfp.toPairs()) } }
    if (r.links.isNotEmpty()) item(key = "downs") { Panel(Lucide.Unplug, "انقطاعات الرابط") { KvRows(r.links.toPairs()) } }
    if (r.counters.isNotEmpty()) item(key = "counters") { Panel(Lucide.Activity, "عدّادات الأخطاء") { Counters(r.counters) } }
}

private fun List<List<String>>.toPairs(): List<Pair<String, String>> = mapNotNull { row -> row.getOrNull(0)?.let { k -> k to row.getOrNull(1).orEmpty() } }

private fun peerRows(p: CablePeer?): List<Pair<String, String>> {
    if (p == null || p.kind == "many") return emptyList()
    return buildList {
        p.system?.let { add("جهاز في النظام" to it.name) }
        if (p.identity.isNotBlank() && p.identity != p.name) add("اسم الجهاز (identity)" to p.identity)
        if (p.model.isNotBlank()) add("الطراز" to p.model)
        listOf(p.platform, p.version).filter { it.isNotBlank() }.joinToString(" ").takeIf { it.isNotBlank() }?.let { add("النظام" to it) }
        if (p.remotePort.isNotBlank()) add("منفذه" to p.remotePort)
        if (p.address.isNotBlank()) add("العنوان" to p.address)
        if (p.mac.isNotBlank()) add("MAC" to p.mac)
        if (p.via.isNotBlank()) add("عُرف عبر" to p.via)
        if (p.others > 0) add("أجهزة أخرى مكتشفة على المنفذ" to Fmt.int(p.others))
        if (p.remembered) p.seen?.let { add("آخر ظهور" to Fmt.dateTime(it)) }
    }
}

@Composable
private fun Verdict(r: CableResult, routerName: String?) {
    val c = Theme.c
    val lv = cableLevel(r.level)
    val sub = buildList {
        if (r.comment.isNotBlank()) add(r.comment)
        r.router.ifBlank { routerName.orEmpty() }.takeIf { it.isNotBlank() }?.let { add(it) }
        add(r.saved?.ago?.takeIf { it.isNotBlank() } ?: "الآن")
        if (r.deep) add("فحص عميق")
        if (r.saved?.source == "auto") add("فحص دوري")
    }
    Glass(Modifier.fillMaxWidth(), tint = lv.color) {
        Row(verticalAlignment = Alignment.Top) {
            IconOrb(lv.icon, lv.color, size = 48.dp, iconSize = 24.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(lv.label, style = Theme.t.label, color = lv.color)
                Spacer(Modifier.height(2.dp))
                Text(r.headline, style = Theme.t.heading, color = c.text)
                Spacer(Modifier.height(6.dp))
                Text(sub.joinToString(" · "), style = Theme.t.caption, color = c.textDim)
            }
        }
    }
}

/** مسار الكابل: الجهاز، ثم الكابل بطوله، ثم الطرف الآخر */
@Composable
private fun CableRoute(r: CableResult, routerName: String?, onRouter: (Long) -> Unit) {
    val c = Theme.c
    val lv = cableLevel(r.level)
    val peer = r.peer
    val len = r.length ?: r.prevLength
    Glass(Modifier.fillMaxWidth()) {
        RouteEnd(
            Lucide.Router, c.primary, r.router.ifBlank { routerName ?: "جهاز MikroTik" },
            listOfNotNull("المنفذ ${Fmt.ltr(r.port)}", r.comment.takeIf { it.isNotBlank() }).joinToString(" · "),
        )
        Row(Modifier.padding(start = 17.dp).height(46.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.width(6.dp).fillMaxHeight()) {
                drawLine(
                    lv.color, Offset(size.width / 2, 4.dp.toPx()), Offset(size.width / 2, size.height - 4.dp.toPx()),
                    strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round,
                    pathEffect = if (peer == null) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
                )
            }
            Spacer(Modifier.width(18.dp))
            if (len != null) Tag(if (r.length != null) metres(len) else "${metres(len)} · آخر قياس", lv.color, icon = Lucide.Ruler)
        }
        when {
            peer?.kind == "many" -> RouteEnd(Lucide.Users, c.info, "${Fmt.int(peer.macs)} جهازاً خلف المنفذ", "مبدّل أو شبكة")
            peer != null -> {
                val sub = when {
                    peer.remotePort.isNotBlank() -> "المنفذ ${Fmt.ltr(peer.remotePort)}"
                    peer.address.isNotBlank() -> Fmt.ltr(peer.address)
                    else -> ""
                } + if (peer.remembered) " · آخر ما عُرف عليه" else ""
                val sys = peer.system
                RouteEnd(
                    if (peer.kind == "host") Lucide.Smartphone else Lucide.Router,
                    if (peer.remembered) c.textDim else c.success, peer.name ?: "—", sub,
                    onClick = sys?.let { { onRouter(it.id) } },
                )
            }
            else -> RouteEnd(Lucide.CircleHelp, c.textFaint, "الطرف الآخر غير معروف", null)
        }
    }
}

@Composable
private fun RouteEnd(icon: ImageVector, tint: Color, title: String, sub: String?, onClick: (() -> Unit)? = null) {
    val c = Theme.c
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconOrb(icon, tint, size = 40.dp, iconSize = 19.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Theme.t.bodyStrong, color = if (onClick != null) c.primary else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!sub.isNullOrBlank()) Text(sub, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onClick != null) Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
    }
}

/** الأزواج الأربعة: كل زوج سلك بطول ما قيس، وعلامة القطع أو التماس في مكانها */
@Composable
private fun PairsView(r: CableResult) {
    val c = Theme.c
    val far = (r.pairs.mapNotNull { it.m } + listOfNotNull(r.length)).maxOrNull() ?: 0
    val scaled = far > 2
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MiniStat(Lucide.Router, "الجهاز · ${Fmt.ltr(r.port)}", c.textDim)
        Spacer(Modifier.weight(1f))
        MiniStat(Lucide.EthernetPort, "الطرف الآخر", c.textDim)
    }
    Spacer(Modifier.height(12.dp))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        r.pairs.forEach { PairRow(it, far, scaled, r.length) }
    }
    if (scaled) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(metres(0), style = Theme.t.caption, color = c.textFaint)
            Spacer(Modifier.weight(1f))
            Text(metres((far + 1) / 2), style = Theme.t.caption, color = c.textFaint)
            Spacer(Modifier.weight(1f))
            Text(metres(far), style = Theme.t.caption, color = c.textFaint)
        }
    }
    val len = r.length ?: r.prevLength
    if (len != null) {
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.primary.copy(alpha = 0.08f)).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Ruler, null, tint = c.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(if (r.length != null) "طول الكابل" else "آخر طول مقاس لهذا الكابل", style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f))
            Text(metres(len), style = Theme.t.number, color = c.text)
        }
    }
}

@Composable
private fun PairRow(p: CablePair, far: Int, scaled: Boolean, length: Int?) {
    val c = Theme.c
    val color = hex(p.hex, c.textFaint)
    val tone = clsColor(p.cls)
    val m = p.m
    val pct = if (scaled && m != null) (m.toFloat() / far).coerceIn(0.02f, 1f) else 1f
    val fault = (p.state == "short" || (p.cls == "bad" && p.state == "open")) && m != null
    val end = !fault && p.state == "open" && m != null && p.cls != "muted" && m != length
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(8.dp))
            Text("الزوج ${p.no}", style = Theme.t.bodyStrong, color = c.text)
            Spacer(Modifier.width(8.dp))
            Text("${p.color} · ${p.pins}", style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(p.text + (m?.let { " · ${metres(it)}" } ?: ""), style = Theme.t.label, color = tone, maxLines = 1)
        }
        Spacer(Modifier.height(8.dp))
        WireBar(color, if (p.cls == "muted") 1f else pct, muted = p.cls == "muted", faultAt = if (fault) pct else null, short = p.state == "short", endAt = if (end) pct else null, endColor = tone)
    }
}

@Composable
private fun WireBar(color: Color, fill: Float, muted: Boolean, faultAt: Float?, short: Boolean, endAt: Float?, endColor: Color) {
    val c = Theme.c
    BoxWithConstraints(Modifier.fillMaxWidth().height(26.dp)) {
        val w = maxWidth
        Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(8.dp).clip(CircleShape).background(color.copy(alpha = 0.14f)))
        Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(fill).height(8.dp).clip(CircleShape).background(if (muted) c.textFaint.copy(alpha = 0.35f) else color))
        endAt?.let { at ->
            Box(Modifier.align(Alignment.CenterStart).offset(x = (w * at - 2.dp).coerceIn(0.dp, w - 4.dp)).size(width = 4.dp, height = 18.dp).clip(CircleShape).background(endColor))
        }
        faultAt?.let { at ->
            Box(
                Modifier.align(Alignment.CenterStart).offset(x = (w * at - 12.dp).coerceIn(0.dp, w - 24.dp)).size(24.dp).clip(CircleShape).background(c.danger),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (short) Lucide.Zap else Lucide.Scissors, null, tint = Color.White, modifier = Modifier.size(13.dp))
            }
        }
    }
}

/** الرأس كما يُرى: الأطراف من 1 إلى 8، ثم حالة كل سلك */
@Composable
private fun WiresView(wires: List<CableWire>) {
    val c = Theme.c
    val list = wires.sortedBy { it.pin }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(c.surfaceHigh).padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                list.forEach { WirePin(it) }
            }
            Box(Modifier.clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)).background(c.stroke).padding(horizontal = 14.dp, vertical = 4.dp)) {
                Text("RJ45 · T568B", style = Theme.t.caption, color = c.textDim)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    list.forEachIndexed { i, w ->
        WireLine(w)
        if (i < list.lastIndex) Hairline()
    }
}

@Composable
private fun WirePin(w: CableWire) {
    val c = Theme.c
    val icon = when (w.cls) {
        "bad" -> Lucide.CircleX
        "warn" -> Lucide.TriangleAlert
        "ok" -> Lucide.CircleCheck
        else -> Lucide.Minus
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${w.pin}", style = Theme.t.caption, color = c.textDim)
        Spacer(Modifier.height(4.dp))
        Swatch(w.hex, w.striped, Modifier.width(12.dp).height(54.dp))
        Spacer(Modifier.height(4.dp))
        Icon(icon, null, tint = clsColor(w.cls), modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun WireLine(w: CableWire) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Swatch(w.hex, w.striped, Modifier.width(22.dp).height(10.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("السلك ${w.pin}", style = Theme.t.bodyStrong, color = c.text)
            Text("${w.color} · الزوج ${w.pair}", style = Theme.t.caption, color = c.textDim)
        }
        Spacer(Modifier.width(8.dp))
        Text(w.text, style = Theme.t.label, color = clsColor(w.cls), textAlign = TextAlign.End, maxLines = 2, modifier = Modifier.widthIn(max = 170.dp))
    }
}

/** لون السلك، والمخطط منه أبيض بخطوط ملونة */
@Composable
private fun Swatch(hexColor: String, striped: Boolean, modifier: Modifier) {
    val color = hex(hexColor, Theme.c.textFaint)
    Canvas(modifier.clip(RoundedCornerShape(5.dp))) {
        if (striped) {
            drawRect(Color.White)
            val step = 7.dp.toPx()
            val stroke = 3.dp.toPx()
            var y = -size.width
            while (y < size.height + size.width) {
                drawLine(color, Offset(0f, y + size.width), Offset(size.width, y), strokeWidth = stroke)
                y += step
            }
        } else {
            drawRect(color)
        }
    }
}

@Composable
private fun Findings(list: List<CableFinding>) {
    val c = Theme.c
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        list.forEach { f ->
            val lv = cableLevel(f.level)
            Row(verticalAlignment = Alignment.Top) {
                Icon(lv.icon, null, tint = lv.color, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text(f.text, style = Theme.t.body, color = c.text)
            }
        }
    }
}

@Composable
private fun DeepCard(o: DeepOffer, onDeep: () -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), tint = c.primary) {
        Row(verticalAlignment = Alignment.Top) {
            IconOrb(Lucide.Ruler, c.primary, size = 42.dp, iconSize = 20.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("قياس طول الكابل ومكان القطع أو التماس", style = Theme.t.heading, color = c.text)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(if (o.poe) Lucide.Zap else Lucide.TriangleAlert, null, tint = c.warning, modifier = Modifier.padding(top = 2.dp).size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (o.poe) "المنفذ يغذّي الجهاز الآخر بالكهرباء (PoE): سينطفئ ويقلع من جديد خلال دقيقة أو دقيقتين."
                        else "ينقطع الاتصال عن الجهاز الموصول بهذا المنفذ ثوانيَ معدودة.",
                        style = Theme.t.caption, color = c.textDim,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button("فحص عميق", onDeep, Modifier.fillMaxWidth(), icon = Lucide.Ruler, height = 48.dp)
    }
}

@Composable
private fun DeepBlocked(o: DeepOffer) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), tint = c.warning) {
        Row(verticalAlignment = Alignment.Top) {
            IconOrb(Lucide.ShieldCheck, c.warning, size = 42.dp, iconSize = 20.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("القياس العميق غير متاح على هذا المنفذ", style = Theme.t.heading, color = c.text)
                o.reason?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = Theme.t.caption, color = c.textDim)
                }
            }
        }
    }
}

@Composable
private fun KvRows(rows: List<Pair<String, String>>) {
    rows.forEachIndexed { i, (k, v) ->
        InfoRow(k, if (isArabic(v)) v else Fmt.ltr(v))
        if (i < rows.lastIndex) Hairline()
    }
}

/** عدّادات الأخطاء: منذ التشغيل، وأثناء الفحص، ومنذ الفحص السابق */
@Composable
private fun Counters(list: List<CableCounter>) {
    val c = Theme.c
    var all by rememberSaveable { mutableStateOf(false) }
    val hot = { x: CableCounter -> x.group != "other" && ((x.now ?: 0) > 0 || (x.since ?: 0) > 0) }
    val shown = list.filter { it.total > 0 || hot(it) }
    val rows = if (all) list else shown
    if (rows.isEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.CircleCheck, null, tint = c.success, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("لا أخطاء مسجّلة على المنفذ منذ تشغيل الجهاز.", style = Theme.t.body, color = c.textDim)
        }
    }
    rows.forEachIndexed { i, x ->
        CounterRow(x, hot(x))
        if (i < rows.lastIndex) Hairline()
    }
    if (list.size > shown.size) {
        Spacer(Modifier.height(10.dp))
        ActionChip(
            if (all) "عرض أقل" else "كل العدّادات (${Fmt.int(list.size)})", if (all) Lucide.ChevronUp else Lucide.ChevronDown,
            { all = !all }, tint = c.textDim,
        )
    }
}

@Composable
private fun CounterRow(x: CableCounter, hot: Boolean) {
    val c = Theme.c
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(x.label, style = Theme.t.bodyStrong, color = if (hot) c.danger else c.text, modifier = Modifier.weight(1f))
            Text(x.key, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textFaint)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CounterCell("منذ التشغيل", Fmt.int(x.total), c.text, Modifier.weight(1f))
            CounterCell("أثناء الفحص", delta(x.now), if ((x.now ?: 0) > 0 && hot) c.danger else c.textDim, Modifier.weight(1f))
            CounterCell("منذ الفحص السابق", delta(x.since), if ((x.since ?: 0) > 0 && hot) c.danger else c.textDim, Modifier.weight(1f))
        }
    }
}

private fun delta(v: Long?): String = when {
    v == null -> "—"
    v > 0 -> Fmt.ltr("+${Fmt.int(v)}")
    else -> Fmt.int(v)
}

@Composable
private fun CounterCell(label: String, value: String, color: Color, modifier: Modifier) {
    val c = Theme.c
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(c.surfaceHigh).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(value, style = Theme.t.bodyStrong, color = color, maxLines = 1)
        Text(label, style = Theme.t.caption, color = c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
