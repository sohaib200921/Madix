package com.madixnexus.desktop.ui.screens.designs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.DayNight
import com.madixnexus.desktop.ui.components.Grid
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.LocalPageWidth
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.SettingRow
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.sideScroll
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.screens.settings.Mock
import com.madixnexus.desktop.ui.screens.settings.Section
import com.madixnexus.desktop.ui.screens.settings.Swatch
import com.madixnexus.desktop.ui.shell.desktopNav
import com.madixnexus.desktop.ui.shell.startRoute
import com.madixnexus.desktop.ui.theme.Design
import com.madixnexus.desktop.ui.theme.Designs
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.dayDesign
import com.madixnexus.desktop.ui.theme.houseDesign
import com.madixnexus.desktop.ui.theme.isDark
import com.madixnexus.desktop.ui.theme.modeFor
import com.madixnexus.desktop.ui.theme.modeWith
import com.madixnexus.desktop.ui.theme.newDesigns
import com.madixnexus.desktop.ui.theme.nightDesign
import com.madixnexus.desktop.ui.theme.ownDesign
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

// ---------------------------------------------------------------------
// مكتبة التصاميم: كل تصميم على نافذة حيّة ببيانات المستخدم، وتجربته على التطبيق كله، واعتماده لوضع أو للوضعين
// ---------------------------------------------------------------------

/** ما بين أول الشاشة وأسفلها من غير المعاينة: الشريط العلوي، والأزرار، واسم التصميم وما حوله */
private val Around = 66.dp + 96.dp + 212.dp

/** المعاينة تنتظر اكتمال حركة فتح الصفحة، والمجاورة بعدها */
private const val FirstLive = 300L
private const val NextLive = 650L

/** مدة بقاء التصميم أمام المستخدم قبل أن يُحسب مرئياً */
private const val SeenAfter = 900L

@Composable
fun DesignsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val trial = app.looks.trial
    val systemDark = isSystemInDarkTheme()
    val darkNow = s.theme.isDark(systemDark)

    val pages = remember(s.user) { previewPages(s) }
    var pageName by rememberSaveable { mutableStateOf(pages.firstOrNull()?.name.orEmpty()) }
    val page = pages.firstOrNull { it.name == pageName } ?: pages.firstOrNull()
    var dark by rememberSaveable { mutableStateOf(trial?.dark ?: darkNow) }

    var liked by rememberSaveable { mutableStateOf(false) }
    val favourites = remember(s.designFav) { Designs.all.filter { it.key in s.designFav } }
    val list = if (liked && favourites.isNotEmpty()) favourites else Designs.all
    val start = remember { trial?.design ?: if (dark) s.nightDesign else s.dayDesign }
    val pager = rememberPagerState(Designs.all.indexOf(start).coerceAtLeast(0)) { list.size }
    val shown = list[pager.currentPage.coerceIn(list.indices)]
    // المفضلة تتبدل قائمتها: يبقى التصميم المعروض هو نفسه ما دام فيها
    var at by rememberSaveable { mutableStateOf(start.key) }
    LaunchedEffect(shown.key, pager.isScrollInProgress) { if (!pager.isScrollInProgress) at = shown.key }
    fun filter(on: Boolean) {
        val next = if (on) favourites else Designs.all
        liked = on
        scope.launch { pager.scrollToPage(next.indexOfFirst { it.key == at }.coerceAtLeast(0)) }
    }

    val fresh = remember { s.newDesigns() }
    LaunchedEffect(at) {
        delay(SeenAfter)
        app.session.setDesignSeen(at)
    }

    var picking by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var spot by remember { mutableStateOf(Offset.Unspecified) }
    val from = { spot.takeIf { it != Offset.Unspecified } }
    fun adopt(design: Design, day: Boolean = true, night: Boolean = true) {
        val both = day && night
        val undo = app.looks.adopt(design, day, night, mode = if (both) s.modeWith(dark, darkNow) else null, from = if (both) from() else null)
        notice.show("تم اعتماد ${design.name}${if (both) "" else if (day) " للوضع الفاتح" else " للوضع الداكن"}.", action = "تراجع") { undo() }
    }

    val size = deskScale()
    Screen(
        "مكتبة التصاميم", largeTitle = false, spacing = 14.dp, bottomPadding = 120.dp,
        actions = {
            if (favourites.isNotEmpty()) {
                val on = liked
                RoundIcon(if (on) Lucide.HeartFill else Lucide.Heart, { filter(!on) }, tint = if (on) c.danger else c.text, label = if (on) "كل التصاميم" else "المفضلة")
            }
            DayNight(dark, "معاينة الوضع الفاتح", "معاينة الوضع الداكن") { night, _ -> dark = night }
        },
        bottomBar = {
            ActionBar {
                val used = s.dayDesign == shown && s.nightDesign == shown
                val trying = trial?.design == shown
                Button(
                    if (used) "معتمد" else "اعتماد", { adopt(shown) },
                    Modifier.weight(1.35f).onGloballyPositioned { spot = it.boundsInRoot().center },
                    icon = Lucide.Check, tone = if (used) Tone.Neutral else Tone.Brand, enabled = !used,
                )
                Button(
                    if (trying) "إنهاء التجربة" else "تجربة",
                    {
                        if (trying) app.looks.stop(from())
                        else {
                            app.looks.start(shown, dark, from())
                            nav.navigate(startRoute(desktopNav(s))) { popUpTo(nav.graph.id) { inclusive = true }; launchSingleTop = true }
                        }
                    },
                    Modifier.weight(1f), icon = if (trying) Lucide.X else Lucide.Monitor, tone = Tone.Neutral,
                )
            }
        },
    ) {
        item(key = "desks") {
            Desks(pager, list, Showing(page, s.modeFor(dark)), s, size) { i -> scope.launch { pager.animateScrollToPage(i) } }
        }
        if (list.size > 1) item(key = "strip") { Strip(list, shown, dark) { i -> scope.launch { pager.animateScrollToPage(i) } } }
        item(key = "name") {
            Name(shown, s, fresh = shown.key in fresh, trying = trial?.design == shown) { on -> scope.launch { app.session.setDesignFav(shown.key, on) } }
        }
        if (pages.size > 1) item(key = "pages") { Segmented(pages.map { it.label }, pages.indexOf(page), { pageName = pages[it].name }) }
        item(key = "look") {
            Section("المظهر") {
                Segmented(
                    Modes.map { it.second }, Modes.indexOfFirst { it.first == s.theme },
                    { i ->
                        val mode = Modes[i].first
                        dark = mode.isDark(systemDark)
                        app.looks.mode(mode, dark)
                    },
                    Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.Sun, "الوضع الفاتح", subtitle = s.dayDesign.name, tint = c.warning, inset = 14.dp, onClick = { picking = false })
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.Moon, "الوضع الداكن", subtitle = s.nightDesign.name, tint = c.violet, inset = 14.dp, onClick = { picking = true })
                // من اختار بنفسه يعود إلى ما اختاره المسؤول، ويتبعه كلما تغيّر
                val house = s.houseDesign?.takeIf { s.ownDesign }
                if (house != null) {
                    Hairline(Modifier.padding(horizontal = 14.dp))
                    SettingRow(Lucide.RotateCcw, "العودة إلى التصميم الافتراضي", subtitle = house.name, tint = c.accent, inset = 14.dp, onClick = {
                        val undo = app.looks.follow()
                        notice.show("تم اعتماد التصميم الافتراضي.", action = "تراجع") { undo() }
                    })
                }
            }
        }
    }

    picking?.let { night ->
        PickSheet(night, if (night) s.nightDesign else s.dayDesign, s.theme == ThemeMode.Black, onDismiss = { picking = null }) { design ->
            picking = null
            adopt(design, day = !night, night = night)
        }
    }
}

private val Modes = listOf(ThemeMode.Light to "فاتح", ThemeMode.Dark to "داكن", ThemeMode.Black to "أسود", ThemeMode.System to "تلقائي")

/** نسبة تصغير النافذة: المعاينة كلها وأزرارها معاً في أول الصفحة، وجاراها يظهر منهما طرف */
@Composable
private fun deskScale(): Float {
    val window = LocalWindowInfo.current.containerSize
    val page = LocalPageWidth.current
    return with(LocalDensity.current) {
        val width = window.width.toDp()
        val height = window.height.toDp()
        minOf((height - Around).coerceAtLeast(250.dp) / height, (if (page == Dp.Unspecified) width else page).let { it - 150.dp } / width, 0.72f)
    }
}

/** النوافذ جنباً إلى جنب: المختارة في الوسط بحجمها، وجارتاها أصغر وأبهت */
@Composable
private fun Desks(pager: PagerState, list: List<Design>, showing: Showing, s: Session, scale: Float, onPick: (Int) -> Unit) {
    val window = LocalWindowInfo.current.containerSize
    val (width, height) = with(LocalDensity.current) { window.width.toDp() * scale + Bezel * 2 to window.height.toDp() * scale + Bezel * 2 + TitleHeight }
    val ground = Theme.c.bg
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val side = ((maxWidth - width) / 2).coerceAtLeast(16.dp)
        HorizontalPager(
            pager, Modifier.fillMaxWidth().height(height + 30.dp),
            contentPadding = PaddingValues(start = side, end = side, top = 4.dp), pageSize = PageSize.Fixed(width), pageSpacing = 22.dp,
            verticalAlignment = Alignment.Top,
            // قائمة المفضلة قد تقصر قبل أن يعلم العارض بعددها الجديد
            key = { list.getOrNull(it)?.key ?: it },
        ) { i ->
            val design = list.getOrNull(i) ?: return@HorizontalPager
            var live by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(if (i == pager.currentPage) FirstLive else NextLive)
                live = true
            }
            val away = { ((pager.currentPage - i) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f) }
            Box(
                Modifier
                    .graphicsLayer {
                        val k = 1f - 0.09f * away()
                        scaleX = k
                        scaleY = k
                    }
                    .clickable(interactionSource = null, indication = null, enabled = i != pager.currentPage) { onPick(i) },
            ) {
                DesignWindow(design, showing, s.network, scale, live)
                Box(Modifier.matchParentSize().drawBehind { drawRoundRect(ground, cornerRadius = CornerRadius(WindowCorner.toPx()), alpha = 0.42f * away()) })
            }
        }
        // سهمان على الطرفين: الفأرة لا تسحب
        if (list.size > 1) {
            val at = pager.currentPage
            Row(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                if (at > 0) RoundIcon(Lucide.ChevronRight, { onPick(at - 1) }, label = "السابق") else Spacer(Modifier.width(1.dp))
                if (at < list.lastIndex) RoundIcon(Lucide.ChevronLeft, { onPick(at + 1) }, label = "التالي")
            }
        }
    }
}

/** قرص لكل تصميم بلونيه، والمختار حوله حلقة */
@Composable
private fun Strip(list: List<Design>, shown: Design, dark: Boolean, onPick: (Int) -> Unit) {
    val c = Theme.c
    val scroll = rememberScrollState()
    val at = list.indexOf(shown)
    val centre = with(LocalDensity.current) { (48.dp * at + 19.dp).toPx() }
    var placed by remember { mutableStateOf(false) }
    // المختار يبقى ظاهراً مهما طال الصف: في وسطه ما أمكن
    LaunchedEffect(at, list.size) {
        if (at < 0) return@LaunchedEffect
        val to = (centre - snapshotFlow { scroll.viewportSize }.first { it > 0 } / 2f).roundToInt().coerceAtLeast(0)
        if (placed) scroll.animateScrollTo(to) else scroll.scrollTo(to)
        placed = true
    }
    Row(Modifier.fillMaxWidth().sideScroll(scroll), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
        list.forEachIndexed { i, d ->
            val on = d == shown
            val ring by animateColorAsState(if (on) c.primary else Color.Transparent, label = "ring")
            Box(
                Modifier
                    .size(38.dp)
                    .border(2.dp, ring, CircleShape)
                    .clip(CircleShape)
                    .pressable(scaleTo = 0.9f) { onPick(i) }
                    .semantics {
                        contentDescription = d.name
                        selected = on
                        role = Role.Tab
                    }
                    .padding(5.dp),
            ) { Disc(d, dark, Modifier.fillMaxSize()) }
        }
    }
}

/** لون الصفحة ولون ما يلمع فيها، نصفين مائلين */
@Composable
internal fun Disc(d: Design, dark: Boolean, modifier: Modifier) {
    val p = if (dark) d.dark else d.light
    val shine = p.skin.action.first()
    Box(modifier.clip(CircleShape).background(Brush.linearGradient(0f to p.bg, 0.5f to p.bg, 0.5f to shine, 1f to p.skin.action.last())).border(1.dp, Theme.c.strokeStrong, CircleShape))
}

/** اسم التصميم وأين يُستعمل، وقلب المفضلة */
@Composable
private fun Name(design: Design, s: Session, fresh: Boolean, trying: Boolean, onFavourite: (Boolean) -> Unit) {
    val c = Theme.c
    val on = design.key in s.designFav
    Row(verticalAlignment = Alignment.CenterVertically) {
        AnimatedContent(design, Modifier.weight(1f), { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(90)) }, label = "name") { d ->
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Text(d.name, style = Theme.t.title, color = c.text)
                val day = s.dayDesign == d
                val night = s.nightDesign == d
                when {
                    day && night -> Tag("معتمد", c.success, icon = Lucide.Check)
                    day -> Tag("الوضع الفاتح", c.warning, icon = Lucide.Sun)
                    night -> Tag("الوضع الداكن", c.violet, icon = Lucide.Moon)
                }
                if (s.houseDesign == d) Tag("الافتراضي", c.accent)
                if (trying) Tag("تجربة", c.info)
                if (fresh) Tag("جديد", c.primary)
            }
        }
        Spacer(Modifier.width(12.dp))
        val beat by animateFloatAsState(if (on) 1f else 0.94f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow), label = "beat")
        RoundIcon(
            if (on) Lucide.HeartFill else Lucide.Heart, { onFavourite(!on) }, Modifier.graphicsLayer { scaleX = beat; scaleY = beat },
            tint = if (on) c.danger else c.textDim, label = if (on) "إزالة من المفضلة" else "إضافة إلى المفضلة",
        )
    }
}

/** اختيار تصميم لوضع واحد */
@Composable
private fun PickSheet(night: Boolean, chosen: Design, black: Boolean, onDismiss: () -> Unit, onPick: (Design) -> Unit) {
    Sheet(if (night) "تصميم الوضع الداكن" else "تصميم الوضع الفاتح", onDismiss) {
        Grid(Designs.all, columns = 3) { d, m ->
            Swatch(d.name, d == chosen, m, { onPick(d) }) { Mock(if (!night) d.light else if (black) d.black else d.dark, Modifier.fillMaxWidth(), d.board?.hero) }
        }
    }
}
