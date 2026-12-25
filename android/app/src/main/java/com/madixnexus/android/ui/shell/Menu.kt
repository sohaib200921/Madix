package com.madixnexus.android.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.madixnexus.android.BuildConfig
import com.madixnexus.android.R
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Initial
import com.madixnexus.android.ui.components.LocalOnGlass
import com.madixnexus.android.ui.components.Pane
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.iconPlate
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.searchNorm
import com.madixnexus.android.ui.components.window
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.CardsR
import com.madixnexus.android.ui.nav.ControlR
import com.madixnexus.android.ui.nav.RoutersR
import com.madixnexus.android.ui.nav.SalesR
import com.madixnexus.android.ui.nav.SessionsR
import com.madixnexus.android.ui.nav.SubscribersR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.more.Module
import com.madixnexus.android.ui.screens.more.ModuleGroup
import com.madixnexus.android.ui.screens.more.moduleBadges
import com.madixnexus.android.ui.screens.more.modulesFor
import com.madixnexus.android.ui.screens.settings.LogoutConfirm
import com.madixnexus.android.ui.theme.BadgeRed
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** أقسام المجموعات التي تطابق كل الكلمات في اسم القسم أو كلماته الأخرى أو اسم مجموعته */
internal fun menuFilter(groups: List<ModuleGroup>, words: List<String>): List<ModuleGroup> =
    if (words.isEmpty()) groups
    else groups.mapNotNull { g ->
        val gn = searchNorm(g.title)
        g.items.filter { m -> "${searchNorm(m.label)} ${searchNorm(m.keys)} $gn".let { hay -> words.all { it in hay } } }
            .takeIf { it.isNotEmpty() }?.let { g.copy(items = it) }
    }

/** قائمة الموقع: صفحات عامة، ثم صفحات الشبكة الأساسية مفتوحة، ثم أقسام ينفتح كل منها على صفحاته */
internal class MenuPlan(val top: ModuleGroup, val core: ModuleGroup, val sections: List<ModuleGroup>) {
    val all: List<ModuleGroup> get() = listOf(top, core) + sections
}

private val TopPages = listOf("غرفة التحكم", "المساعد الذكي")
private val CorePages = listOf("أجهزة MikroTik", "المتصلون", "خطوط الإنترنت", "جودة الروابط", "الأبراج والمواقع", "RADIUS")

private class Section(val title: String, val icon: ImageVector, vararg val pages: String)

/** أقسام قائمة الموقع بترتيبها وأيقوناتها، وصفحات كل قسم في التطبيق */
private val Sections by lazy {
    listOf(
        Section(
            "أدوات الشبكة", Lucide.Network, "فحص الكابلات", "الأنفاق الآمنة", "الدخول إلى الأجهزة", "الاستهلاك", "سجل الجلسات", "الأجهزة", "الخريطة", "مسارات الشبكة",
            "مركز المتابعة", "الشبكة الآمنة", "الطاقة", "الانقطاعات", "المناطق", "الصيانة", "الفني الميداني",
        ),
        Section(
            "الكروت", Lucide.Ticket, "الكروت", "مراقبة الكروت", "توليد كروت", "الحسابات الخاصة", "مختصر الأرقام", "الدفعات", "الفئات", "فحص كرت", "طباعة الكروت",
            "استيراد كروت", "إعدادات الكروت",
        ),
        Section("المخزون", Lucide.Warehouse, "المخزون"),
        Section("المشتركون", Lucide.Users, "المشتركون", "الباقات", "رسائل المشتركين", "إعدادات المشتركين"),
        Section("المبيعات والمالية", Lucide.ShoppingCart, "المبيعات", "الموزعون", "العمولات والأهداف", "المصروفات", "الفواتير والعقود"),
        Section("Hot Spot", Lucide.Wifi, "ربط Hot Spot", "صفحة الدخول", "سجل الدخول", "الإعلانات", "إعدادات Hot Spot"),
        Section("الرسائل النصية", Lucide.Send, "الرسائل"),
        Section("بوت تيليجرام", Lucide.Bot, "بوت تيليجرام"),
        Section("التقارير", Lucide.ChartColumn, "التقارير", "حاسبة «لو»"),
        Section("مكتبة التصاميم", Lucide.SwatchBook, "مكتبة التصاميم"),
        Section("الإدارة", Lucide.Settings, "الموظفون", "سجل النشاط", "التنبيهات", "العمليات", "إعدادات النظام", "النسخ الاحتياطي", "الخادم", "الإعدادات"),
        Section("المنصة", Lucide.BadgeCheck, "الاشتراك", "الدعم"),
    )
}

/** أقسام الموظف مرتّبة كقائمة الموقع؛ ما له تبويب في الشريط السفلي يفتح تبويبه لا نسخة ثانية منه */
internal fun menuPlan(s: Session, c: Palette, tabs: List<Tab>): MenuPlan {
    fun tab(m: Module) = when (m.route) {
        RoutersR() -> Tab.Network
        CardsR() -> Tab.Cards
        SubscribersR() -> Tab.Subscribers
        SalesR() -> Tab.Sales
        else -> null
    }?.takeIf { it in tabs }?.let { m.copy(route = it) } ?: m

    val pages = modulesFor(s, c).flatMap { it.items }.map(::tab).associateByTo(LinkedHashMap()) { it.label }
    fun take(names: List<String>) = names.mapNotNull { pages.remove(it) }
    val home = if (Tab.Home in tabs) listOf(Module("لوحة التحكم", Lucide.LayoutDashboard, c.primary, Tab.Home, keys = "الرئيسية")) else emptyList()
    val top = ModuleGroup("", home + take(TopPages))
    val core = ModuleGroup("الشبكة", take(CorePages))
    val sections = Sections.map { d ->
        val items = take(d.pages.toList())
        // قسم من صفحة واحدة يظهر باسم القسم
        ModuleGroup(d.title, if (d.pages.size == 1) items.map { it.copy(label = d.title, keys = "${it.keys} ${it.label}") } else items, d.icon)
    }
    // صفحة جديدة لم يُحدَّد قسمها بعد لا تختفي من القائمة
    val rest = pages.values.toList()
    return MenuPlan(top, core, sections.map { if (it.title == "الإدارة") it.copy(items = it.items + rest) else it }.filter { it.items.isNotEmpty() })
}

private val PanelShape = RoundedCornerShape(topEnd = 36.dp, bottomEnd = 36.dp)
private val RowShape = RoundedCornerShape(19.dp)

/** حافة الصف قبل أيقونته، ومنها يُحسب مكان خط الأقسام */
private val RowPad = 9.dp
private val TileSize = 40.dp
private val LeafSize = 36.dp

/** بداية أيقونة الصفحة داخل قسمها */
private val LeafStart = RowPad + TileSize + 6.dp

/**
 * القائمة الجانبية كقائمة الموقع: بطاقة الشبكة بأرقامها الحية، ثم البحث، ثم الصفحات والأقسام.
 * كل قسم سطر بعدد صفحاته ينفتح تحته، وتتذكر القائمة ما تُرك مفتوحاً. تُختار بدل صفحة «المزيد» من الإعدادات.
 */
@Composable
fun SideMenu(drawer: DrawerState, tabs: List<Tab>, selected: Tab, modifier: Modifier = Modifier, onOpen: (Any) -> Unit, onClose: () -> Unit, onSettings: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val plan = remember(s.user, s.features, c, tabs) { menuPlan(s, c, tabs) }
    var query by rememberSaveable { mutableStateOf("") }
    val words = remember(query) { searchNorm(query).split(' ').filter { it.isNotEmpty() } }
    val found = remember(plan, words) { menuFilter(plan.all, words) }
    val badges = moduleBadges()
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    var searching by remember { mutableStateOf(false) }
    // بعد إغلاق القائمة يُمسح البحث ويُترك حقله، فلا تبقى لوحة المفاتيح فوق الصفحة
    LaunchedEffect(drawer) {
        snapshotFlow { drawer.isClosed && !drawer.isAnimationRunning }.collect { closed ->
            if (closed) {
                if (searching) focus.clearFocus()
                query = ""
            }
        }
    }
    val window = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.let { it.width.toDp() to it.height.toDp() } }
    val low = window.second < 560.dp
    // وقت الكتابة: النتائج فوق لوحة المفاتيح، ومكان بطاقة الحساب لها
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val typing by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }

    ModalDrawerSheet(
        modifier = modifier.width((window.first * 0.86f).coerceIn(280.dp, 348.dp)),
        drawerShape = PanelShape,
        drawerContainerColor = Color.Transparent,
        drawerContentColor = c.text,
        drawerTonalElevation = 0.dp,
        windowInsets = WindowInsets(0),
    ) {
        CompositionLocalProvider(LocalOnGlass provides true) {
            // تنقل القائمة التركيز إليها حين تُفتح: يأخذه إطارها لا حقل البحث، كي لا تظهر لوحة المفاتيح وحدها
            Column(Modifier.fillMaxSize().window(PanelShape).focusTarget().statusBarsPadding().imePadding()) {
                val head = @Composable { NetworkCard(s, drawer, tabs, onOpen, onClose) }
                if (!low) Box(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp)) { head() }
                SearchBox(
                    query, { query = it },
                    Modifier.onFocusChanged { searching = it.hasFocus }.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 2.dp),
                    label = "ابحث عن صفحة…",
                    onSubmit = { found.firstOrNull()?.items?.firstOrNull()?.let { onOpen(it.route) } },
                )
                var view by remember { mutableIntStateOf(0) }
                Column(Modifier.weight(1f).onSizeChanged { view = it.height }.melt(scroll).verticalScroll(scroll).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (low) Box(Modifier.padding(bottom = 8.dp)) { head() }
                    val row: @Composable (Module) -> Unit = { m -> PageRow(m, badges[m.badge] ?: 0, words, m.route == selected) { onOpen(m.route) } }
                    if (words.isEmpty()) {
                        plan.top.items.forEach { row(it) }
                        if (plan.core.items.isNotEmpty()) Label("الشبكة")
                        plan.core.items.forEach { row(it) }
                        if (plan.sections.isNotEmpty()) Label("الأقسام")
                        plan.sections.forEach { g ->
                            val one = g.items.singleOrNull()
                            if (one != null) PageRow(one, badges[one.badge] ?: 0, words, one.route == selected, icon = g.icon ?: one.icon) { onOpen(one.route) }
                            else {
                                val open = g.title in s.menuOpen
                                SectionRow(g, open, badges, words, selected, scroll, { view }, scope, onOpen) {
                                    scope.launch { app.session.setMenuOpen(if (open) s.menuOpen - g.title else s.menuOpen + g.title) }
                                }
                            }
                        }
                    } else {
                        // النتائج كلها ظاهرة تحت أسماء أقسامها
                        found.forEach { g ->
                            if (g.title.isNotEmpty()) Label(g.title)
                            g.items.forEach { row(it) }
                        }
                        if (found.isEmpty()) EmptyState(Lucide.Search, "لا توجد صفحة بهذا الاسم")
                    }
                }
                if (!typing) Person(s, onSettings)
            }
        }
    }
}

/** بطاقة الشبكة: شعارها واسمها، والمتصلون الآن والأجهزة العاملة والسرعة؛ وكل رقم يفتح صفحته */
@Composable
private fun NetworkCard(s: Session, drawer: DrawerState, tabs: List<Tab>, onOpen: (Any) -> Unit, onClose: () -> Unit) {
    val app = LocalApp.current
    val c = Theme.c
    val name = s.network?.name.orEmpty().trim()
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val shape = RoundedCornerShape(17.dp)
            Box(Modifier.size(52.dp).glass(shape, Pane.Lit).clip(shape), contentAlignment = Alignment.Center) {
                val logo = s.network?.logo?.takeIf { it.isNotBlank() }
                if (logo != null) AsyncImage(logo, null, Modifier.fillMaxSize().padding(4.dp), contentScale = ContentScale.Fit)
                else Image(painterResource(R.drawable.brand_mark), null, Modifier.size(40.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (name.isEmpty() || name.startsWith("شبكة")) name else "شبكة ${Fmt.iso(name)}",
                    style = Theme.t.heading, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text("Madix Nexus", style = Theme.t.label.copy(fontWeight = FontWeight.Bold), color = c.primary, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            RoundIcon(Lucide.X, onClose, size = 40.dp, label = "إغلاق القائمة")
        }
        if (s.can("dashboard.view")) {
            val (board, boardLoader) = rememberLoader("dashboard") { app.repo.dashboard() }
            val (more, moreLoader) = rememberLoader("dashboard-details") { if (app.session.current.has("dash_details")) app.repo.dashDetails() else null }
            // الأرقام تتجدد كلما فُتحت القائمة
            LaunchedEffect(drawer.isOpen) {
                if (drawer.isOpen) {
                    boardLoader.tick()
                    moreLoader.tick()
                }
            }
            val k = board.value.data?.kpi
            val x = more.value.data
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Figure(k?.let { Fmt.int(it.online) }, "متصل", c.live, Modifier.weight(1f), if (s.can("sessions.view")) ({ onOpen(SessionsR()) }) else null)
                Figure(
                    k?.let { Fmt.ltr("${it.routersOnline}/${it.routersTotal}") }, "الأجهزة", if (k != null && k.routersOnline < k.routersTotal) c.danger else c.live, Modifier.weight(1f),
                    if (s.can("routers.view")) ({ onOpen(if (Tab.Network in tabs) Tab.Network else RoutersR()) }) else null,
                )
                if (x != null || s.has("dash_details")) {
                    val (value, unit) = Fmt.rate((x?.rx ?: 0) + (x?.tx ?: 0))
                    Figure(if (x == null) null else value, if (x == null) "السرعة" else unit, null, Modifier.weight(1f), if (s.has("control")) ({ onOpen(ControlR) }) else null)
                }
            }
        }
    }
}

@Composable
private fun Figure(value: String?, label: String, dot: Color?, modifier: Modifier, onClick: (() -> Unit)?) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.glass(shape, Pane.Round, tint = c.primary, shade = false).clip(shape)
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier).padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        Text(value ?: "–", style = Theme.t.title.copy(fontSize = 21.sp, lineHeight = 28.sp), color = c.text, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                StatusDot(dot, size = 7.dp)
                Spacer(Modifier.width(5.dp))
            }
            Text(label, style = Theme.t.label, color = c.textDim, maxLines = 1)
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = Theme.t.label.copy(fontWeight = FontWeight.SemiBold), color = Theme.c.textDim, modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 6.dp))
}

/** صفحة تُفتح مباشرة */
@Composable
private fun PageRow(m: Module, badge: Int, words: List<String>, on: Boolean, icon: ImageVector = m.icon, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(if (on) c.primary.copy(alpha = if (c.dark) 0.18f else 0.11f) else Color.Transparent)
            .semantics { selected = on }
            .pressable(onClick = onClick)
            .heightIn(min = 50.dp)
            .padding(horizontal = RowPad, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile(icon, on, TileSize)
        Spacer(Modifier.width(13.dp))
        PageName(m, badge, words, on, Modifier.weight(1f))
    }
}

@Composable
private fun PageName(m: Module, badge: Int, words: List<String>, on: Boolean, modifier: Modifier) {
    val c = Theme.c
    val label = remember(m.label, words, c) { highlight(m.label, words, SpanStyle(color = c.primary, fontWeight = FontWeight.Bold, background = c.primary.copy(alpha = 0.12f))) }
    Text(
        label, style = Theme.t.bodyStrong.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium), color = if (on) c.primaryDeep else c.text,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier,
    )
    if (m.badge == "ai") Chip("AI", c.primary)
    if (m.badge == "designs" && badge > 0) Chip("جديد", c.primary)
    else if (badge > 0) Chip(if (badge > 99) "99+" else Fmt.int(badge), BadgeRed, solid = true)
}

/** أيقونة على مربع زجاجي صغير، كأيقونات قائمة الموقع؛ وأيقونة القسم المفتوح أزرق صريح */
@Composable
private fun Tile(icon: ImageVector, on: Boolean, size: Dp) {
    val c = Theme.c
    Box(Modifier.size(size).iconPlate(c.primary, RoundedCornerShape(size * 0.32f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = if (on) c.primaryDeep else lerp(c.textDim, c.primary, 0.45f), modifier = Modifier.size(20.dp))
    }
}

/** قسم: اسمه وعدد صفحاته وسهمه، وحين ينفتح تتدلّى منه صفحاته على خط واحد */
@Composable
private fun SectionRow(
    g: ModuleGroup, open: Boolean, badges: Map<String, Int>, words: List<String>, selected: Tab, scroll: ScrollState, view: () -> Int, scope: CoroutineScope,
    onOpen: (Any) -> Unit, onToggle: () -> Unit,
) {
    val c = Theme.c
    val here = g.items.any { it.route == selected }
    val turn by animateFloatAsState(if (open) -90f else 0f, tween(260), label = "chevron")
    val ground by animateColorAsState(if (open) c.primary.copy(alpha = if (c.dark) 0.16f else 0.10f) else Color.Transparent, tween(260), label = "ground")
    val branch = c.primary.copy(alpha = if (c.dark) 0.50f else 0.42f)
    val density = LocalDensity.current
    var top by remember { mutableIntStateOf(0) }
    var tall by remember { mutableIntStateOf(0) }
    Column(Modifier.onPlaced { top = it.positionInParent().y.toInt() }) {
        Row(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { tall = it.height }
                .clip(RowShape)
                .background(ground)
                .semantics { stateDescription = if (open) "مفتوح" else "مطوي" }
                .pressable(haptic = false, scaleTo = 1f) {
                    onToggle()
                    // ما ينفتح تحت حافة القائمة يصعد حتى يظهر كله، ويبقى اسم القسم ظاهراً فوقه
                    if (!open) scope.launch {
                        val leaves = with(density) { (46.dp * g.items.size + 20.dp).roundToPx() }
                        val goal = minOf(top - with(density) { 12.dp.roundToPx() }, top + tall + leaves - view())
                        if (goal <= scroll.value) return@launch
                        delay(110)
                        scroll.animateScrollTo(goal, tween(360))
                        if (scroll.value < goal) scroll.animateScrollTo(goal)
                    }
                }
                .drawBehind { if (open) trunk(branch, Offset(0f, size.height / 2 + (TileSize / 2).toPx()), size.height) }
                .heightIn(min = 50.dp)
                .padding(horizontal = RowPad, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tile(g.icon ?: g.items.first().icon, open || here, TileSize)
            Spacer(Modifier.width(13.dp))
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    g.title, style = Theme.t.bodyStrong.copy(fontWeight = if (open || here) FontWeight.SemiBold else FontWeight.Medium), color = if (here && !open) c.primaryDeep else c.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                if (!open && g.items.any { (badges[it.badge] ?: 0) > 0 }) {
                    Spacer(Modifier.width(8.dp))
                    StatusDot(Color(0xFFE0384C), size = 8.dp)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(Fmt.int(g.items.size), style = Theme.t.label, color = c.textDim)
            Spacer(Modifier.width(10.dp))
            Icon(Lucide.ChevronLeft, null, tint = c.textDim, modifier = Modifier.size(18.dp).rotate(turn))
            Spacer(Modifier.width(3.dp))
        }
        AnimatedVisibility(open, enter = expandVertically(tween(300)) + fadeIn(tween(220, 60)), exit = shrinkVertically(tween(240)) + fadeOut(tween(140))) {
            Column(Modifier.padding(bottom = 8.dp)) {
                g.items.forEachIndexed { i, m ->
                    val on = m.route == selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .drawBehind { leaf(branch, last = i == g.items.lastIndex) }
                            .padding(start = LeafStart - 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (on) c.primary.copy(alpha = if (c.dark) 0.18f else 0.11f) else Color.Transparent)
                            .semantics { this.selected = on }
                            .pressable { onOpen(m.route) }
                            .heightIn(min = 46.dp)
                            .padding(start = 4.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Tile(m.icon, on, LeafSize)
                        Spacer(Modifier.width(12.dp))
                        PageName(m, badges[m.badge] ?: 0, words, on, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** بُعد خط القسم عن طرف الصف: تحت منتصف أيقونته، من اليمين أو اليسار حسب اللغة */
private fun DrawScope.trunkX(): Float = (RowPad + TileSize / 2).toPx().let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }

private fun DrawScope.trunk(color: Color, from: Offset, to: Float) =
    drawLine(color, Offset(trunkX(), from.y), Offset(trunkX(), to), 1.6.dp.toPx(), StrokeCap.Butt)

/** غصن الصفحة: ينزل الخط ثم ينعطف إلى أيقونتها، ويتابع نزوله إن كان بعدها صفحة */
private fun DrawScope.leaf(color: Color, last: Boolean) {
    val x = trunkX()
    val to = LeafStart.toPx().let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }
    val turn = if (to < x) -1 else 1
    val mid = size.height / 2
    val r = 12.dp.toPx()
    val line = Stroke(1.6.dp.toPx(), cap = StrokeCap.Butt)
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
        val edge = 30.dp.toPx()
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
            .defaultMinSize(minWidth = 22.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (solid) tint else Theme.c.wash(tint, chip = true))
            .padding(horizontal = 7.dp, vertical = 1.dp),
    )
}

/** أسفل القائمة: المستخدم ودوره (ويفتح الإعدادات)، وإصدار التطبيق، والخروج */
@Composable
private fun Person(s: Session, onSettings: () -> Unit) {
    val c = Theme.c
    var leaving by remember { mutableStateOf(false) }
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.stroke))
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 8.dp, end = 12.dp, top = 9.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).pressable(onClick = onSettings).padding(horizontal = 6.dp, vertical = 4.dp)
                    .semantics { contentDescription = "الإعدادات" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // بلا ظلها الأزرق: حد الصف كان يقصّه من تحت
                Initial(s.user?.name?.takeIf { it.isNotBlank() } ?: "M", 42.dp, Modifier.clip(CircleShape))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.user?.name.orEmpty(), style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (s.user?.isOwner == true) "المالك" else "موظف", style = Theme.t.label, color = c.textDim, maxLines = 1)
                }
            }
            Text(
                Fmt.ltr(BuildConfig.VERSION_NAME.substringBefore('-')), style = Theme.t.label.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp).glass(ChipShape, Pane.Round, shade = false).padding(horizontal = 11.dp, vertical = 5.dp),
            )
            Box(
                Modifier.size(44.dp).glass(CircleShape, Pane.Round).clip(CircleShape).pressable { leaving = true },
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.LogOut, "تسجيل الخروج", tint = c.text, modifier = Modifier.size(20.dp)) }
        }
    }
    if (leaving) LogoutConfirm { leaving = false }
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
