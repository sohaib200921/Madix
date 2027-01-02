package com.madixnexus.desktop.ui.shell

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import com.madixnexus.desktop.compat.BackHandler
import com.madixnexus.desktop.compat.LocalBack
import com.madixnexus.desktop.compat.Shortcuts
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.LocalPageWidth
import com.madixnexus.desktop.ui.components.PageRefresh
import com.madixnexus.desktop.ui.nav.ModuleSettingsR
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** أرقام بطاقة رأس القائمة وشاراتها، تُحدَّث كل نصف دقيقة */
@Stable
class NavStats {
    var online by mutableStateOf<Int?>(null)
    var routersOnline by mutableStateOf<Int?>(null)
    var routersTotal by mutableStateOf<Int?>(null)
    var bps by mutableStateOf<Long?>(null)
    var unread by mutableStateOf<Int?>(null)

    /** أجهزة MikroTik المنقطعة: شارة حمراء على صفحتها كما في الموقع */
    val down: Int get() = ((routersTotal ?: 0) - (routersOnline ?: 0)).coerceAtLeast(0)
}

/** هل الصفحة المفتوحة هي صفحة [item] من القائمة (أو صفحة متفرعة منها)؟ */
internal fun NavBackStackEntry.matches(item: NavItem): Boolean {
    val r = item.route
    if (!destination.hasRoute(r::class)) return false
    return when (r) {
        is ModuleSettingsR -> runCatching { toRoute<ModuleSettingsR>().module == r.module }.getOrDefault(false)
        else -> true
    }
}

/** صفحة تملأ النافذة بلا القائمة الجانبية (غرفة التحكم بملء الشاشة) */
@Stable
class FocusMode {
    var on by mutableStateOf(false)
}

val LocalFocusMode = staticCompositionLocalOf { FocusMode() }

/** أرقام القائمة، لمعاينات التصاميم */
internal val LocalNavStats = staticCompositionLocalOf { NavStats() }

/**
 * هيكل التطبيق على الكمبيوتر: القائمة الجانبية الزجاجية الدائمة على اليمين، والصفحة المفتوحة بجانبها.
 * فتح صفحة من القائمة يبدأ سجلاً جديداً للرجوع (كتنقل الموقع)، وما يُفتح من داخلها يرجع بـ Esc أو زر الرجوع.
 */
@Composable
fun DesktopShell(nav: NavHostController, groups: List<NavGroup>, content: @Composable () -> Unit) {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val stats = remember { NavStats() }
    val stack by nav.currentBackStack.collectAsState()
    val pages = remember(stack) { stack.filter { it.destination !is NavGraph } }
    val items = remember(groups) { groups.flatMap { it.items } }
    val active = remember(pages, items) { pages.asReversed().firstNotNullOfOrNull { e -> items.firstOrNull { e.matches(it) } } }
    val searchFocus = remember { FocusRequester() }

    fun open(route: Any) {
        nav.navigate(route) {
            popUpTo(nav.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    // الرجوع خطوة داخل القسم المفتوح؛ ما فوق الصفحة (نافذة، تحديد، بحث) يسجّل رجوعه بعد هذا فيأخذه أولاً
    BackHandler(enabled = pages.size > 1) { nav.popBackStack() }

    // اختصارات لوحة المفاتيح: Ctrl+K للبحث في القائمة، وAlt+← للرجوع، وF5 أو Ctrl+R لتحديث الصفحة
    val back = LocalBack.current
    DisposableEffect(nav) {
        Shortcuts.handler = { e ->
            when {
                e.type != KeyEventType.KeyDown -> false
                e.isCtrlPressed && e.key == Key.K -> runCatching { searchFocus.requestFocus() }.isSuccess
                e.isAltPressed && e.key == Key.DirectionLeft -> back.dispatch()
                e.key == Key.F5 || e.isCtrlPressed && e.key == Key.R -> PageRefresh.run()
                else -> false
            }
        }
        onDispose { Shortcuts.handler = null }
    }

    // أرقام القائمة: المتصلون والتنبيهات من لوحة التحكم، وأجهزة MikroTik وسرعتها من قائمة الأجهزة
    val fresh = remember { Channel<Unit>(Channel.CONFLATED) }
    LaunchedEffect(app) { app.changes.collect { fresh.trySend(Unit) } }
    LaunchedEffect(s.user?.id, s.features) {
        while (true) {
            val dash = launch {
                if (s.can("sessions.view", "alerts.view")) {
                    try {
                        val d = app.repo.dashboard()
                        stats.online = if (s.can("sessions.view")) d.kpi.online else null
                        stats.unread = if (s.can("alerts.view")) d.unread else null
                        if (!s.can("routers.view")) {
                            stats.routersOnline = null
                            stats.routersTotal = null
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    }
                }
            }
            if (s.can("routers.view")) {
                try {
                    val list = app.repo.routers().items
                    val up = list.filter { it.status == "online" }
                    stats.routersTotal = list.size
                    stats.routersOnline = up.size
                    stats.bps = up.sumOf { (it.rx ?: 0L) + (it.tx ?: 0L) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
            dash.join()
            app.platform.refresh()
            // بيع أو تعديل: الأرقام تلحق به ولا تنتظر دورها
            val _ = withTimeoutOrNull(30_000) { fresh.receive() }
            delay(600)
        }
    }

    val focus = remember { FocusMode() }
    Row(Modifier.fillMaxSize()) {
        if (!focus.on) Sidebar(groups, active, stats, searchFocus) { open(it.route) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            CompositionLocalProvider(LocalPageWidth provides maxWidth, LocalFocusMode provides focus, LocalNavStats provides stats) { content() }
        }
    }
}

/** القائمة الجانبية وصفحة بجانبها بلا تنقل، لمعاينة تصميم: [route] الصفحة المضاءة فيها، وأرقامها آخر ما وصل */
@Composable
internal fun ShellStill(route: Any?, content: @Composable () -> Unit) {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val groups = remember(s.user, s.features) { desktopNav(s) }
    val active = remember(groups, route) { groups.flatMap { it.items }.firstOrNull { it.route == route } }
    Row(Modifier.fillMaxSize()) {
        Sidebar(groups, active, LocalNavStats.current, remember { FocusRequester() }) {}
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            CompositionLocalProvider(LocalPageWidth provides maxWidth) { content() }
        }
    }
}
