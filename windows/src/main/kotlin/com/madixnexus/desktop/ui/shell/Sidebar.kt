package com.madixnexus.desktop.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.madixnexus.desktop.BuildConfig
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.brand.brandMark
import com.madixnexus.desktop.ui.components.BasinRise
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.GlassBox
import com.madixnexus.desktop.ui.components.Initial
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.LocalOnGlass
import com.madixnexus.desktop.ui.components.NoticeKind
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.StatusDot
import com.madixnexus.desktop.ui.components.barGlass
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.iconPlate
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.searchNorm
import com.madixnexus.desktop.ui.components.sinks
import com.madixnexus.desktop.ui.components.tap
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.RoutersR
import com.madixnexus.desktop.ui.nav.SessionsR
import com.madixnexus.desktop.ui.screens.more.moduleBadges
import com.madixnexus.desktop.ui.screens.settings.LogoutConfirm
import com.madixnexus.desktop.ui.theme.BadgeRed
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** عرض القائمة الجانبية مع هامشها حول زجاجها */
val SidebarWidth = 304.dp
private val Edge = 14.dp

private val PanelShape = RoundedCornerShape(30.dp)
private val RowShape = RoundedCornerShape(16.dp)

private val RowPad = 7.dp
private val TileSize = 34.dp
private val LeafSize = 30.dp
private val RowHeight = 44.dp
private val LeafHeight = 40.dp

/** بداية أيقونة الصفحة داخل قسمها */
private val LeafStart = RowPad + TileSize + 6.dp

private val BarHeight = 70.dp
internal val OrbSize = 58.dp
private val OrbRise = OrbSize / 2 + BasinRise
private val BarMiddle = 100.dp

/** ما في القائمة من أفعال: فتح صفحة، والحساب، والاختصارات */
class SidebarActions(val open: (NavItem) -> Unit, val account: () -> Unit, val quick: () -> Unit)

/**
 * القائمة الجانبية الدائمة: لوح زجاج فيه بطاقة الشبكة بأرقامها الحية والبحث وكل الصفحات بأقسامها،
 * وتحته الشريط بقاعه الدائري: زر الاختصارات يطفو فوق وسطه، والحساب والخروج على جانبيه.
 */
@Composable
fun Sidebar(
    groups: List<NavGroup>, active: NavItem?, stats: NavStats, actions: SidebarActions, searchFocus: FocusRequester,
    modifier: Modifier = Modifier, orbOpen: Boolean = false, onOrbPlaced: (Offset) -> Unit = {},
) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    val badges = navBadges(stats)
    val c = Theme.c
    var query by rememberSaveable { mutableStateOf("") }
    val words = remember(query) { searchNorm(query).split(' ').filter { it.isNotEmpty() } }
    val shown = remember(groups, words) { navFilter(groups, words) }
    val scroll = rememberScrollState()
    var leaving by remember { mutableStateOf(false) }

    // فتح صفحة يمسح البحث كي تعود القائمة كاملة
    val go: (NavItem) -> Unit = { m ->
        actions.open(m)
        query = ""
    }
    // قسم الصفحة الحالية ينفتح وحده، ويبقى معه ما تركه المستخدم مفتوحاً
    val activeGroup = remember(groups, active) { groups.firstOrNull { g -> g.dept && g.items.size > 1 && active != null && active in g.items }?.title }
    LaunchedEffect(activeGroup) {
        val g = activeGroup ?: return@LaunchedEffect
        if (g !in app.session.current.menuOpen) app.session.setMenuOpen(app.session.current.menuOpen + g)
    }

    Column(modifier.width(SidebarWidth).fillMaxHeight().padding(start = Edge, top = Edge, bottom = 8.dp)) {
        GlassBox(Modifier.weight(1f).fillMaxWidth(), PanelShape) {
            Column(Modifier.fillMaxSize()) {
                NetworkCard(s, stats, Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp)) { r -> groups.flatMap { it.items }.firstOrNull { it.route == r }?.let(go) }
                SearchBox(
                    query, { query = it }, Modifier.focusRequester(searchFocus).padding(start = 10.dp, end = 10.dp, top = 10.dp),
                    label = "ابحث عن صفحة…", onSubmit = { bestMatch(shown, query)?.let(go) },
                )
                Box(Modifier.weight(1f)) {
                    Column(Modifier.fillMaxSize().melt(scroll).verticalScroll(scroll).padding(horizontal = 10.dp, vertical = 10.dp)) {
                        if (words.isEmpty()) {
                            var titled = false
                            shown.forEach { g ->
                                val one = g.items.singleOrNull()
                                when {
                                    !g.dept -> {
                                        if (g.title != null) Label(g.title)
                                        g.items.forEach { m -> PageRow(m, badges[m.badge] ?: 0, words, m == active) { go(m) } }
                                    }
                                    else -> {
                                        if (!titled) {
                                            titled = true
                                            Label("الأقسام")
                                        }
                                        // قسم بصفحة واحدة: سطر مباشر باسم القسم، كما في الموقع
                                        if (one != null) PageRow(one.copy(label = g.title.orEmpty(), icon = g.icon ?: one.icon), badges[one.badge] ?: 0, words, one == active) { go(one) }
                                        else {
                                            val open = g.title in s.menuOpen
                                            SectionRow(g, open, badges, active, go) {
                                                scope.launch { app.session.setMenuOpen(if (open) s.menuOpen - g.title.orEmpty() else s.menuOpen + g.title.orEmpty()) }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // النتائج كلها ظاهرة تحت أسماء أقسامها
                            shown.forEach { g ->
                                if (g.title != null) Label(g.title)
                                g.items.forEach { m -> PageRow(m, badges[m.badge] ?: 0, words, m == active) { go(m) } }
                            }
                            if (shown.isEmpty()) EmptyState(Lucide.Search, "لا توجد صفحة بهذا الاسم")
                        }
                    }
                }
            }
        }
        Foot(s, orbOpen, onOrbPlaced, actions.quick, actions.account) { leaving = true }
        Spacer(Modifier.height(6.dp))
        Footer(Modifier.align(Alignment.CenterHorizontally))
    }
    if (leaving) LogoutConfirm { leaving = false }
}

/** أفضل نتيجة لـ Enter في بحث القائمة: الاسم المطابق تماماً، ثم ما يبدأ بالبحث، ثم أول نتيجة */
internal fun bestMatch(groups: List<NavGroup>, query: String): NavItem? {
    val q = searchNorm(query).trim()
    val all = groups.flatMap { it.items }
    return all.firstOrNull { searchNorm(it.label) == q } ?: all.firstOrNull { searchNorm(it.label).startsWith(q) } ?: all.firstOrNull()
}

/** اسم الشبكة كما في الموقع: «شبكة X» إلا إن بدأ الاسم بها */
internal fun networkTitle(name: String): String {
    val n = name.trim()
    if (n.isEmpty()) return "Madix Nexus"
    return if (Regex("^(شبكة|network\\b|MADIX NEXUS$)", RegexOption.IGNORE_CASE).containsMatchIn(n)) n else "شبكة ${Fmt.iso(n)}"
}

/** عدّادات الصفحات: ما ينتظر من المنصة، والتنبيهات، والأجهزة المنقطعة، وزيارات لم تُرسل، وتصاميم جديدة */
@Composable
private fun navBadges(stats: NavStats): Map<String, Int> =
    moduleBadges() + mapOf("alerts" to (stats.unread ?: 0), "down" to stats.down, "online" to (stats.online ?: 0))

// ---------------------------------------------------------------------
// بطاقة الشبكة
// ---------------------------------------------------------------------

/** شعار الشبكة واسمها، والمتصلون الآن والأجهزة العاملة والسرعة؛ وكل رقم يفتح صفحته */
@Composable
private fun NetworkCard(s: Session, stats: NavStats, modifier: Modifier, onOpen: (Any) -> Unit) {
    val c = Theme.c
    Glass(modifier.fillMaxWidth(), shape = RoundedCornerShape(23.dp), padding = PaddingValues(11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val shape = RoundedCornerShape(15.dp)
            Box(Modifier.size(46.dp).glass(shape, Pane.Lit).clip(shape), contentAlignment = Alignment.Center) {
                val logo = s.network?.logo?.takeIf { it.isNotBlank() }
                if (logo != null) AsyncImage(logo, null, Modifier.fillMaxSize().padding(4.dp), contentScale = ContentScale.Fit)
                else Image(brandMark(), null, Modifier.size(36.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(networkTitle(s.network?.name.orEmpty()), style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Madix Nexus", style = Theme.t.label.copy(fontWeight = FontWeight.Bold), color = c.primary, maxLines = 1)
            }
        }
        val online = s.can("sessions.view")
        val routers = s.can("routers.view")
        if (online || routers) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (online) Figure(stats.online?.let { Fmt.int(it) }, "متصل", c.live, Modifier.weight(1f)) { onOpen(SessionsR()) }
                if (routers) {
                    Figure(stats.routersTotal?.let { Fmt.ltr("${stats.routersOnline ?: 0}/$it") }, "الأجهزة", if (stats.down > 0) c.danger else c.live, Modifier.weight(1f)) { onOpen(RoutersR()) }
                    val rate = stats.bps?.let { Fmt.rate(it) }
                    Figure(rate?.first, rate?.second ?: "السرعة", null, Modifier.weight(1f)) { onOpen(RoutersR()) }
                }
            }
        }
    }
}

@Composable
private fun Figure(value: String?, label: String, dot: Color?, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(15.dp)
    Column(modifier.glass(shape, Pane.Round, tint = c.primary, shade = false).clip(shape).pressable(onClick = onClick).padding(horizontal = 9.dp, vertical = 5.dp)) {
        Text(
            value ?: "–", style = Theme.t.title.copy(fontSize = 18.sp, lineHeight = 25.sp), color = c.text, maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 18.sp, stepSize = 0.5.sp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                StatusDot(dot, size = 6.dp)
                Spacer(Modifier.width(4.dp))
            }
            Text(label, style = Theme.t.caption, color = c.textDim, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------------
// الصفحات والأقسام
// ---------------------------------------------------------------------

@Composable
private fun Label(text: String) {
    Text(text, style = Theme.t.label.copy(fontWeight = FontWeight.SemiBold), color = Theme.c.textDim, modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 5.dp))
}

/** لون صف القائمة: الصفحة الحالية، وما تحت الفأرة */
@Composable
private fun ground(on: Boolean, press: MutableInteractionSource): Color {
    val c = Theme.c
    val over by press.collectIsHoveredAsState()
    val target = when {
        on -> c.soft(if (c.dark) 0.20f else 0.13f)
        over -> c.soft(if (c.dark) 0.10f else 0.06f)
        else -> c.soft(0f)
    }
    return animateColorAsState(target, tween(140), label = "ground").value
}

/** صفحة تُفتح مباشرة */
@Composable
private fun PageRow(m: NavItem, badge: Int, words: List<String>, on: Boolean, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .seen(on)
            .sinks(press)
            .clip(RowShape)
            .background(ground(on, press))
            .semantics { selected = on }
            .tap(press, onClick = onClick)
            .heightIn(min = RowHeight)
            .padding(horizontal = RowPad, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile(m.icon, on, TileSize)
        Spacer(Modifier.width(11.dp))
        PageName(m, badge, words, on, Modifier.weight(1f))
    }
}

/** الصفحة الحالية تظهر في القائمة ولو كانت في آخرها، بعد انفتاح قسمها */
@Composable
private fun Modifier.seen(on: Boolean): Modifier {
    val reveal = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    // بعيدة عن حافة القائمة حيث تذوب الصفوف، ومعها ما قبلها وما بعدها
    val around = with(LocalDensity.current) { 64.dp.toPx() }
    LaunchedEffect(on) {
        if (on) {
            delay(330)
            reveal.bringIntoView(Rect(0f, -around, size.width.toFloat(), size.height + around))
        }
    }
    return onSizeChanged { size = it }.bringIntoViewRequester(reveal)
}

@Composable
private fun PageName(m: NavItem, badge: Int, words: List<String>, on: Boolean, modifier: Modifier) {
    val c = Theme.c
    val label = remember(m.label, words, c) { highlight(m.label, words, SpanStyle(color = c.primary, fontWeight = FontWeight.Bold, background = c.primary.copy(alpha = 0.12f))) }
    Text(
        label, style = Theme.t.bodyStrong.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium), color = if (on) c.primaryDeep else c.text,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier,
    )
    when {
        m.badge == "ai" -> Chip("AI", c.primary)
        m.badge == "online" -> if (badge > 0) Text(Fmt.int(badge), style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(horizontal = 6.dp))
        badge <= 0 -> {}
        m.badge == "designs" -> Chip("جديد", c.primary)
        else -> Chip(if (badge > 99) "99+" else Fmt.int(badge), BadgeRed, solid = true)
    }
}

/** أيقونة على مربع زجاجي صغير، كأيقونات قائمة الموقع */
@Composable
private fun Tile(icon: ImageVector, on: Boolean, size: Dp) {
    val c = Theme.c
    Box(Modifier.size(size).iconPlate(c.primary, RoundedCornerShape(size * 0.32f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = if (on) c.primaryDeep else lerp(c.textDim, c.primary, 0.45f), modifier = Modifier.size(size * 0.52f))
    }
}

/** قسم: اسمه وعدد صفحاته وسهمه، وحين ينفتح تتدلّى منه صفحاته على خط واحد */
@Composable
private fun SectionRow(g: NavGroup, open: Boolean, badges: Map<String, Int>, active: NavItem?, onOpen: (NavItem) -> Unit, onToggle: () -> Unit) {
    val c = Theme.c
    val here = active in g.items
    val turn by animateFloatAsState(if (open) -90f else 0f, tween(260), label = "chevron")
    val branch = c.primary.copy(alpha = if (c.dark) 0.50f else 0.42f)
    val press = remember { MutableInteractionSource() }
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RowShape)
                .background(ground(false, press))
                .semantics { stateDescription = if (open) "مفتوح" else "مطوي" }
                .tap(press, haptic = false, onClick = onToggle)
                .drawBehind { if (open) trunk(branch, size.height / 2 + (TileSize / 2).toPx(), size.height) }
                .heightIn(min = RowHeight)
                .padding(horizontal = RowPad, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tile(g.icon ?: g.items.first().icon, open || here, TileSize)
            Spacer(Modifier.width(11.dp))
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    g.title.orEmpty(), style = Theme.t.bodyStrong.copy(fontWeight = if (open || here) FontWeight.SemiBold else FontWeight.Medium), color = if (here && !open) c.primaryDeep else c.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                if (!open && g.items.any { it.badge != "online" && (badges[it.badge] ?: 0) > 0 }) {
                    Spacer(Modifier.width(8.dp))
                    StatusDot(BadgeRed, size = 7.dp)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(Fmt.int(g.items.size), style = Theme.t.label, color = c.textDim)
            Spacer(Modifier.width(8.dp))
            Icon(Lucide.ChevronLeft, null, tint = c.textDim, modifier = Modifier.size(16.dp).rotate(turn))
            Spacer(Modifier.width(3.dp))
        }
        AnimatedVisibility(open, enter = expandVertically(tween(280)) + fadeIn(tween(200, 60)), exit = shrinkVertically(tween(220)) + fadeOut(tween(130))) {
            Column(Modifier.padding(bottom = 6.dp)) {
                g.items.forEachIndexed { i, m ->
                    val on = m == active
                    val leafPress = remember { MutableInteractionSource() }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .seen(on)
                            .drawBehind { leaf(branch, last = i == g.items.lastIndex) }
                            .padding(start = LeafStart - 4.dp)
                            .sinks(leafPress)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ground(on, leafPress))
                            .semantics { selected = on }
                            .tap(leafPress) { onOpen(m) }
                            .heightIn(min = LeafHeight)
                            .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Tile(m.icon, on, LeafSize)
                        Spacer(Modifier.width(10.dp))
                        PageName(m, badges[m.badge] ?: 0, emptyList(), on, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** بُعد خط القسم عن طرف الصف: تحت منتصف أيقونته، من اليمين أو اليسار حسب اللغة */
private fun DrawScope.trunkX(): Float = (RowPad + TileSize / 2).toPx().let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }

private fun DrawScope.trunk(color: Color, from: Float, to: Float) = drawLine(color, Offset(trunkX(), from), Offset(trunkX(), to), 1.5.dp.toPx(), StrokeCap.Butt)

/** غصن الصفحة: ينزل الخط ثم ينعطف إلى أيقونتها، ويتابع نزوله إن كان بعدها صفحة */
private fun DrawScope.leaf(color: Color, last: Boolean) {
    val x = trunkX()
    val to = LeafStart.toPx().let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }
    val turn = if (to < x) -1 else 1
    val mid = size.height / 2
    val r = 10.dp.toPx()
    val line = Stroke(1.5.dp.toPx(), cap = StrokeCap.Butt)
    if (!last) drawLine(color, Offset(x, 0f), Offset(x, size.height), line.width)
    drawPath(
        Path().apply {
            moveTo(x, if (last) 0f else mid - r)
            lineTo(x, mid - r)
            quadraticTo(x, mid, x + r * turn, mid)
            lineTo(to - turn * 3.dp.toPx(), mid)
        },
        color, style = line,
    )
}

/** حافتا القائمة تذوبان ما دام بعدهما ما يُمرَّر */
private fun Modifier.melt(scroll: ScrollState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val edge = 26.dp.toPx()
        val up = (scroll.value / edge).coerceIn(0f, 1f)
        val down = ((scroll.maxValue - scroll.value) / edge).coerceIn(0f, 1f)
        if (up > 0f) drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 1f - up), Color.Black), 0f, edge), Offset.Zero, Size(size.width, edge), blendMode = BlendMode.DstIn)
        if (down > 0f) {
            val y = size.height - edge
            drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Black.copy(alpha = 1f - down)), y, size.height), Offset(0f, y), Size(size.width, edge), blendMode = BlendMode.DstIn)
        }
    }

@Composable
private fun Chip(text: String, tint: Color, solid: Boolean = false) {
    Text(
        text, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr, fontWeight = FontWeight.Bold),
        color = if (solid) Color.White else tint, textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(start = 6.dp)
            .defaultMinSize(minWidth = 21.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (solid) tint else Theme.c.wash(tint, chip = true))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/** تمييز الكلمات المطابقة في اسم القسم؛ لا تمييز إن غيّر التوحيد طول النص (كالتشكيل) فلا تتطابق المواضع */
internal fun highlight(text: String, words: List<String>, style: SpanStyle): AnnotatedString {
    val n = searchNorm(text)
    if (words.isEmpty() || n.length != text.length) return AnnotatedString(text)
    val marks = words.mapNotNull { w -> n.indexOf(w).takeIf { it >= 0 }?.let { it until it + w.length } }.sortedBy { it.first }
    return buildAnnotatedString {
        var at = 0
        marks.forEach { r ->
            val from = maxOf(r.first, at)
            if (r.last + 1 <= from) return@forEach
            append(text.substring(at, from))
            withStyle(style) { append(text.substring(from, r.last + 1)) }
            at = r.last + 1
        }
        append(text.substring(at))
    }
}

// ---------------------------------------------------------------------
// الشريط أسفل القائمة
// ---------------------------------------------------------------------

/** شريط زجاجي حُفر في وسطه قاع دائري يطفو فوقه زر الاختصارات، والحساب والخروج على جانبيه */
@Composable
private fun Foot(s: Session, orbOpen: Boolean, onOrbPlaced: (Offset) -> Unit, onOrb: () -> Unit, onAccount: () -> Unit, onLeave: () -> Unit) {
    val name = s.user?.name?.takeIf { it.isNotBlank() } ?: "M"
    Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(OrbRise + BarHeight)) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(BarHeight).barGlass(null) { 1f }) {
            CompositionLocalProvider(LocalOnGlass provides true) {
                Row(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                    FootItem(name.substringBefore(' '), "الإعدادات والحساب", Modifier.weight(1f), onAccount) { Initial(name, 30.dp, Modifier.clip(CircleShape)) }
                    Spacer(Modifier.width(BarMiddle))
                    FootItem("خروج", "تسجيل الخروج", Modifier.weight(1f), onLeave) { Icon(Lucide.LogOut, null, tint = Theme.c.textDim, modifier = Modifier.size(22.dp)) }
                }
            }
        }
        // يخرج منه زر العجلة إلى وسط النافذة، فيغيب مكانه ما دامت مفتوحة
        Orb(orbOpen, onOrb, Modifier.align(Alignment.TopCenter).onGloballyPositioned { onOrbPlaced(it.boundsInRoot().center) }.alpha(if (orbOpen) 0f else 1f))
    }
}

@Composable
private fun FootItem(label: String, says: String, modifier: Modifier, onClick: () -> Unit, icon: @Composable () -> Unit) {
    val press = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxHeight()
            .padding(vertical = 6.dp)
            .sinks(press, scaleTo = 0.94f)
            .clip(ChipShape)
            .background(ground(false, press))
            .semantics { contentDescription = says }
            .tap(press, onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.height(2.dp))
        Text(label, style = Theme.t.caption.copy(fontWeight = FontWeight.SemiBold), color = Theme.c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** زر الاختصارات: كرة لامعة بلون التصميم */
@Composable
internal fun Orb(open: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, side: Dp = OrbSize) {
    val press = remember { MutableInteractionSource() }
    val over by press.collectIsHoveredAsState()
    val turn by animateFloatAsState(if (open) 45f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), label = "turn")
    val lift by animateFloatAsState(if (over && !open) 1.05f else 1f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "lift")
    val ink = Theme.c.skin.orb
    Box(
        modifier
            .size(side)
            .graphicsLayer { scaleX = lift; scaleY = lift }
            .sinks(press, scaleTo = 0.93f)
            .dropShadow(CircleShape) {
                radius = 22.dp.toPx()
                spread = -9.dp.toPx()
                offset = Offset(0f, 14.dp.toPx())
                color = ink.far
                alpha = 0.72f
            }
            .dropShadow(CircleShape) {
                radius = 8.dp.toPx()
                spread = -2.dp.toPx()
                offset = Offset(0f, 4.dp.toPx())
                color = ink.near
                alpha = 0.3f
            }
            .drawWithCache {
                val r = size.minDimension / 2
                val body = Brush.linearGradient(*ink.body.mapIndexed { i, it -> 0.78f * i / (ink.body.size - 1) to it }.toTypedArray(), start = Offset(size.width * 0.6f, 0f), end = Offset(size.width * 0.4f, size.height))
                val shine = Brush.radialGradient(0f to ink.shine, 0.62f to ink.shine.copy(alpha = 0f), center = Offset(r, r * 0.12f), radius = r * 1.6f)
                val rim = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.9f), 0.4f to Color.White.copy(alpha = 0.28f), 0.7f to Color.White.copy(alpha = 0.3f), 1f to ink.rim.copy(alpha = 0.95f))
                val line = 1.2.dp.toPx()
                onDrawBehind {
                    drawCircle(body)
                    drawCircle(shine)
                    drawCircle(rim, radius = r - line / 2, style = Stroke(line))
                }
            }
            .clip(CircleShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(press, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Lucide.Plus, "اختصارات سريعة", tint = ink.plus, modifier = Modifier.size(side * 0.45f).rotate(turn))
    }
}

/** تحت الشريط سطر واحد: التوقيع، ورابطا سياسة الخصوصية وشروط الخدمة (يفتحان في المتصفح) */
@Composable
private fun Footer(modifier: Modifier = Modifier) {
    val c = Theme.c
    val context = LocalContext.current
    val notice = LocalNotice.current
    val ink = if (c.dark) c.textDim else c.text
    fun open(url: String) {
        if (!Launch.web(context, url)) notice.show("تعذّر فتح المتصفح.", NoticeKind.Error)
    }
    val by = remember {
        buildAnnotatedString {
            append("by ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Sohaib") }
        }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(by, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr, fontWeight = FontWeight.Medium), color = ink, maxLines = 1, modifier = Modifier.padding(horizontal = 5.dp))
        Text("·", style = Theme.t.caption, color = ink)
        FooterLink("سياسة الخصوصية", ink) { open(BuildConfig.PRIVACY_URL) }
        Text("·", style = Theme.t.caption, color = ink)
        FooterLink("شروط الخدمة", ink) { open(BuildConfig.TERMS_URL) }
    }
}

@Composable
private fun FooterLink(label: String, ink: Color, onClick: () -> Unit) {
    Text(
        label, style = Theme.t.caption.copy(fontWeight = FontWeight.Medium), color = ink, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).pointerHoverIcon(PointerIcon.Hand).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 5.dp, vertical = 2.dp),
    )
}
