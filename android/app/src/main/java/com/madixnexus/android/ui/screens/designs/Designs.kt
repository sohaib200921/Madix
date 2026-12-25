package com.madixnexus.android.ui.screens.designs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.store.MenuStyle
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.Pane
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.SettingRow
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.edgeToEdge
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.sideScroll
import com.madixnexus.android.ui.components.trough
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.MainR
import com.madixnexus.android.ui.screens.settings.Mock
import com.madixnexus.android.ui.screens.settings.Section
import com.madixnexus.android.ui.screens.settings.Swatch
import com.madixnexus.android.ui.shell.Tab
import com.madixnexus.android.ui.shell.tabsFor
import com.madixnexus.android.ui.theme.Design
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.dayDesign
import com.madixnexus.android.ui.theme.isDark
import com.madixnexus.android.ui.theme.modeFor
import com.madixnexus.android.ui.theme.modeWith
import com.madixnexus.android.ui.theme.newDesigns
import com.madixnexus.android.ui.theme.nightDesign
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

// ---------------------------------------------------------------------
// مكتبة التصاميم: كل تصميم على هاتف حيّ ببيانات المستخدم، وتجربته على التطبيق كله، واعتماده لوضع أو للوضعين
// ---------------------------------------------------------------------

/** ما بين أول الشاشة وأسفلها من غير الهاتف: الشريط العلوي، والأزرار، واسم التصميم وما حوله */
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

    val tabs = remember(s.user) { tabsFor(s) }
    val menu = s.menu == MenuStyle.Drawer && tabs.size > 1
    var tabName by rememberSaveable { mutableStateOf(tabs.first().name) }
    val tab = tabs.firstOrNull { it.name == tabName } ?: tabs.first()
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

    val phone = phoneScale()
    Screen(
        "مكتبة التصاميم", largeTitle = false, spacing = 12.dp, bottomPadding = 130.dp,
        actions = {
            if (favourites.isNotEmpty()) {
                val on = liked
                RoundIcon(if (on) Lucide.HeartFill else Lucide.Heart, { filter(!on) }, tint = if (on) c.danger else c.text, label = if (on) "كل التصاميم" else "المفضلة")
            }
            DayNight(dark) { dark = it }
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
                            nav.popBackStack(MainR, inclusive = false)
                        }
                    },
                    Modifier.weight(1f), icon = if (trying) Lucide.X else Lucide.Smartphone, tone = Tone.Neutral,
                )
            }
        },
    ) {
        item(key = "phones") {
            Phones(pager, list, Showing(tab, s.modeFor(dark)), tabs, menu, s, phone) { i -> scope.launch { pager.animateScrollToPage(i) } }
        }
        if (list.size > 1) item(key = "strip") { Strip(list, shown, dark) { i -> scope.launch { pager.animateScrollToPage(i) } } }
        item(key = "name") {
            Name(shown, s, fresh = shown.key in fresh, trying = trial?.design == shown) { on -> scope.launch { app.session.setDesignFav(shown.key, on) } }
        }
        item(key = "tabs") {
            Segmented(tabs.map { if (menu && it == Tab.More) "القائمة" else it.label }, tabs.indexOf(tab), { tabName = tabs[it].name })
        }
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

/** نسبة تصغير الشاشة: الهاتف كله وأزراره معاً في أول الصفحة */
@Composable
private fun phoneScale(): Float {
    val screen = LocalWindowInfo.current.containerSize
    val bars = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return with(LocalDensity.current) {
        val height = screen.height.toDp()
        minOf((height - bars - Around).coerceIn(290.dp, 640.dp) / height, 0.72f, 560.dp / screen.width.toDp())
    }
}

/** الهواتف جنباً إلى جنب: المختار في الوسط بحجمه، وجاراه أصغر وأبهت */
@Composable
private fun Phones(pager: PagerState, list: List<Design>, showing: Showing, tabs: List<Tab>, menu: Boolean, s: Session, scale: Float, onPick: (Int) -> Unit) {
    val screen = LocalWindowInfo.current.containerSize
    val (width, height) = with(LocalDensity.current) { screen.width.toDp() * scale + Bezel * 2 to screen.height.toDp() * scale + Bezel * 2 }
    val side = with(LocalDensity.current) { ((screen.width.toDp() - width) / 2).coerceAtLeast(16.dp) }
    val ground = Theme.c.bg
    HorizontalPager(
        pager, Modifier.edgeToEdge().fillMaxWidth().height(height + 28.dp),
        contentPadding = PaddingValues(start = side, end = side, top = 4.dp), pageSize = PageSize.Fixed(width), pageSpacing = 20.dp,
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
            DesignPhone(design, showing, tabs, menu, s.network, scale, live)
            Box(Modifier.matchParentSize().drawBehind { drawRoundRect(ground, cornerRadius = CornerRadius(35.dp.toPx()), alpha = 0.42f * away()) })
        }
    }
}

/** قرص لكل تصميم بلونيه، والمختار حوله حلقة */
@Composable
private fun Strip(list: List<Design>, shown: Design, dark: Boolean, onPick: (Int) -> Unit) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().sideScroll(rememberScrollState()), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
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

/** مفتاح المعاينة بين الفاتح والداكن */
@Composable
private fun DayNight(dark: Boolean, onChange: (Boolean) -> Unit) {
    val c = Theme.c
    val x by animateDpAsState(if (dark) Side else 0.dp, spring(dampingRatio = 0.75f, stiffness = 500f), label = "sun")
    Box(Modifier.width(Side * 2 + 6.dp).height(44.dp).trough().padding(3.dp)) {
        Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(Side).fillMaxHeight().glass(CircleShape, Pane.Thumb))
        Row(Modifier.fillMaxSize()) {
            listOf(false to Lucide.Sun, true to Lucide.Moon).forEach { (night, icon) ->
                Box(
                    Modifier
                        .width(Side)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable { onChange(night) }
                        .semantics {
                            contentDescription = if (night) "معاينة الوضع الداكن" else "معاينة الوضع الفاتح"
                            selected = night == dark
                            role = Role.RadioButton
                        },
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, tint = if (night == dark) c.primary else c.textDim, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

private val Side: Dp = 38.dp

/** اختيار تصميم لوضع واحد */
@Composable
private fun PickSheet(night: Boolean, chosen: Design, black: Boolean, onDismiss: () -> Unit, onPick: (Design) -> Unit) {
    Sheet(if (night) "تصميم الوضع الداكن" else "تصميم الوضع الفاتح", onDismiss) {
        Grid(Designs.all, columns = 3) { d, m ->
            Swatch(d.name, d == chosen, m, { onPick(d) }) { Mock(if (!night) d.light else if (black) d.black else d.dark, Modifier.fillMaxWidth(), d.board?.hero) }
        }
    }
}
