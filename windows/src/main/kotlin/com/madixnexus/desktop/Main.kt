package com.madixnexus.desktop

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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.madixnexus.desktop.compat.BackDispatcher
import com.madixnexus.desktop.compat.LocalBack
import com.madixnexus.desktop.compat.Shortcuts
import com.madixnexus.desktop.core.Biometric
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.os.Dialogs
import com.madixnexus.desktop.core.os.Foreground
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.os.LocalWindowState
import com.madixnexus.desktop.core.os.MadixRes
import com.madixnexus.desktop.core.os.Os
import com.madixnexus.desktop.core.os.Prefs
import com.madixnexus.desktop.core.os.SingleInstance
import com.madixnexus.desktop.core.os.Startup
import com.madixnexus.desktop.core.os.TitleBar
import com.madixnexus.desktop.core.push.canPush
import com.madixnexus.desktop.core.push.pushOwner
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.MadixRoot
import com.madixnexus.desktop.ui.brand.SvgPainter
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.notify.Landing
import com.madixnexus.desktop.ui.notify.Tap
import com.madixnexus.desktop.ui.shell.MadixTray
import com.madixnexus.desktop.ui.shell.TrayItem
import com.madixnexus.desktop.ui.shell.trayAvailable
import com.madixnexus.desktop.ui.theme.Effects
import com.madixnexus.desktop.ui.theme.Looked
import com.madixnexus.desktop.ui.theme.MadixTheme
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.dayDesign
import com.madixnexus.desktop.ui.theme.nightDesign
import com.madixnexus.desktop.ui.widget.CardWindows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.awt.AWTEvent
import java.awt.Dimension
import java.awt.Frame
import java.awt.Toolkit
import java.awt.event.AWTEventListener
import java.awt.event.MouseEvent
import java.util.Locale
import javax.swing.SwingUtilities

/** مقاس النافذة وموضعها كما تركها المستخدم */
private class WindowMemory(private val prefs: Prefs) {
    fun size(): DpSize {
        val w = prefs["w"]?.toFloatOrNull() ?: 1360f
        val h = prefs["h"]?.toFloatOrNull() ?: 860f
        return DpSize(w.coerceIn(MIN_W, 6000f).dp, h.coerceIn(MIN_H, 4000f).dp)
    }

    fun position(): WindowPosition {
        val x = prefs["x"]?.toFloatOrNull()
        val y = prefs["y"]?.toFloatOrNull()
        return if (x != null && y != null && onScreen(x, y)) WindowPosition(x.dp, y.dp) else WindowPosition.PlatformDefault
    }

    val maximized: Boolean get() = prefs["max"] == "1"

    fun save(size: DpSize, pos: WindowPosition, placement: WindowPlacement) = prefs.edit {
        if (placement == WindowPlacement.Floating) {
            put("w", size.width.value.toString())
            put("h", size.height.value.toString())
            if (pos is WindowPosition.Absolute) {
                put("x", pos.x.value.toString())
                put("y", pos.y.value.toString())
            }
        }
        put("max", if (placement == WindowPlacement.Maximized) "1" else "0")
    }

    /** ما يُقال مرة واحدة فقط */
    fun once(key: String, say: () -> Unit) {
        if (prefs[key] == "1") return
        prefs.edit { put(key, "1") }
        say()
    }

    /** لا تُفتح النافذة خارج الشاشات إن فُصلت شاشة كانت عليها */
    private fun onScreen(x: Float, y: Float): Boolean = runCatching {
        java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any { d ->
            // حدود الشاشة ومكان النافذة بالوحدة نفسها عند أي تكبير (125% وما فوق)
            val b = d.defaultConfiguration.bounds
            x + 120 >= b.x && x <= b.x + b.width - 120 && y >= b.y - 8 && y <= b.y + b.height - 80
        }
    }.getOrDefault(false)

    companion object {
        const val MIN_W = 1024f
        const val MIN_H = 680f
    }
}

/** أرضية النافذة بكل ما فيها: تُرى قبل أول رسم للصفحة، وعند توسيع النافذة بسرعة */
private fun java.awt.Component.ground(color: java.awt.Color) {
    background = color
    if (this is java.awt.Container) components.forEach { it.ground(color) }
}

/** إظهار النافذة المفتوحة فوق غيرها، ولو كانت مصغّرة */
private fun raise() = SwingUtilities.invokeLater {
    val f = Dialogs.frame ?: return@invokeLater
    if (f.extendedState and Frame.ICONIFIED != 0) f.extendedState = f.extendedState and Frame.ICONIFIED.inv()
    f.isAlwaysOnTop = true
    f.toFront()
    f.requestFocus()
    f.isAlwaysOnTop = false
}

/** النافذة الرئيسية ظاهرة أم أُغلقت والتطبيق يعمل بجانب الساعة */
@Stable
private class Desk(private val app: AppContainer, shown: Boolean) {
    var shown by mutableStateOf(shown)
        private set

    /** شاشة الإقلاع مرة لكل تشغيل: عودة النافذة من جانب الساعة فورية */
    private var greeted = false

    init {
        if (shown) greet()
    }

    private fun greet() {
        if (greeted) return
        greeted = true
        if (Os.animations) app.opening.begin()
    }

    fun open() {
        if (!shown) {
            greet()
            shown = true
            app.scope.launch { refresh(app) }
        }
        raise()
    }

    fun close() {
        shown = false
        app.closed()
    }

    /** ما يبقيه يعمل بعد إغلاق نافذته: إشعارات مفعّلة، أو بطاقة على سطح المكتب */
    fun stays(s: Session): Boolean = trayAvailable() && s.signedIn && s.remember && (s.canPush && s.push.on || app.widgets.any)

    /** رسالة من نسخة ثانية: فتح عادي، أو ضغط على إشعار */
    suspend fun reach(message: String) {
        if (message == Startup.QUIET) return
        when (val tap = message.takeIf { it.isNotEmpty() }?.let { app.push.notices.tap(it) }) {
            is Tap.Open -> {
                app.landing.value = tap.landing
                open()
            }
            is Tap.Read -> app.push.read(tap.id, tap.owner)
            null -> open()
        }
    }
}

/** أقسام الخادم وبيانات الموظف، مرة لكل فتح */
private suspend fun refresh(app: AppContainer) {
    app.boot()
    if (!app.opened) {
        app.opened = true
        if (app.session.current.signedIn) {
            app.auth.refreshFeatures()
            app.auth.refreshIdentity()
        } else if (app.session.current.intro) {
            // أول فتح: الصفحات التعريفية قبل شاشة الدخول، وهي التي تسأل المنصة في كل فتح بعده
            app.auth.greeting(app.session.current.server)
        }
    }
}

fun main(args: Array<String>) {
    // الواجهة عربية دائماً، والأرقام لاتينية (تنسّقها Fmt بلغة US)
    Locale.setDefault(Locale.forLanguageTag("ar"))

    val context = Context.default()
    val message = args.firstOrNull { it == Startup.QUIET || it == Startup.QUIT || it.startsWith("${Startup.SCHEME}:") }.orEmpty()
    val calls = Channel<String>(Channel.UNLIMITED)
    // التطبيق مفتوح أصلاً: يصله ما طُلب وتنتهي هذه النسخة
    Foreground.hand()
    if (!SingleInstance.acquire(context.home, message) { calls.trySend(it) } || message == Startup.QUIT) return

    val app = createApp(context)
    val memory = WindowMemory(context.prefs("window"))
    Effects.load(context.prefs("window"))
    val back = BackDispatcher()
    val desk = Desk(app, shown = message.isEmpty())

    app.scope.launch { refresh(app) }
    app.scope.launch { app.push.notices.register() }
    // فحص Windows Hello يأخذ ثوانٍ في أول مرة: يُجرى في الخلفية كي لا يتأخر زره
    app.scope.launch(Dispatchers.IO) { Biometric.warmUp() }

    application {
        val session by app.session.state.collectAsState()
        val placed by app.widgets.placed.collectAsState()
        val stays = remember(session, placed) { desk.stays(session) }
        LaunchedEffect(Unit) {
            app.boot()
            if (message.isNotEmpty()) desk.reach(message)
            for (call in calls) if (call == Startup.QUIT) exitApplication() else desk.reach(call)
        }
        // بلا نافذة ولا ما يعمل من أجله: ينتهي
        LaunchedEffect(desk.shown, stays, session.loaded) {
            if (desk.shown || stays || !session.loaded) return@LaunchedEffect
            delay(1_500)
            exitApplication()
        }

        fun quit() {
            app.scope.launch { exitApplication() }
        }

        if (stays) MadixTray(
            tooltip = session.network?.name?.takeIf { it.isNotBlank() }?.let { "Madix Nexus · $it" } ?: "Madix Nexus",
            onOpen = desk::open,
            onReady = { app.trayMessage = it },
            items = {
                buildList {
                    add(TrayItem("فتح Madix Nexus", Lucide.AppWindow) { desk.open() })
                    if (session.canPush) {
                        val on = session.push.on
                        add(TrayItem(if (on) "إيقاف الإشعارات" else "تشغيل الإشعارات", if (on) Lucide.BellOff else Lucide.Bell) { app.scope.launch { app.session.setPush { it.copy(on = !on) }; app.push.wake() } })
                    }
                    add(TrayItem("خروج", Lucide.Power, danger = true) { quit() })
                }
            },
            themed = { content -> CompositionLocalProvider(LocalApp provides app) { MadixTheme(session.theme, session.network, session.dayDesign, session.nightDesign, content) } },
        )
        CardWindows(app) { page ->
            app.landing.value = session.pushOwner()?.let { Landing(it, page = page) }.takeIf { page != null }
            desk.open()
        }
        if (desk.shown) MainWindow(app, context, memory, back) {
            if (desk.stays(app.session.current)) {
                desk.close()
                memory.once("tray") { app.trayMessage("Madix Nexus", "يعمل بجانب الساعة") }
            } else exitApplication()
        }
    }
}

@Composable
private fun MainWindow(app: AppContainer, context: Context, memory: WindowMemory, back: BackDispatcher, onClose: () -> Unit) {
    val state = rememberWindowState(
        size = remember { memory.size() },
        position = remember { memory.position() },
        placement = if (memory.maximized) WindowPlacement.Maximized else WindowPlacement.Floating,
    )
    val session by app.session.state.collectAsState()
    val icon = remember { SvgPainter(MadixRes.bytes("/img/brand_mark.svg")) }
    var painted by remember { mutableStateOf(false) }
    Window(
        onCloseRequest = {
            memory.save(state.size, state.position, state.placement)
            onClose()
        },
        state = state,
        // تظهر بعد تحميل الجلسة وتلوين أرضيتها، فأول ما يُرى منها بوضع المستخدم ولونه
        visible = painted,
        title = "Madix Nexus",
        icon = icon,
        onPreviewKeyEvent = { e ->
            // Esc يرجع خطوة: يغلق ما فوق الصفحة أولاً (نافذة، بحث، تحديد) ثم يرجع للصفحة السابقة
            when {
                Shortcuts.handler?.invoke(e) == true -> true
                e.type == KeyEventType.KeyDown && e.key == Key.Escape -> back.dispatch()
                else -> false
            }
        },
    ) {
        DisposableEffect(window) {
            Effects.drawnBy(window.renderApi)
            window.minimumSize = Dimension(WindowMemory.MIN_W.toInt(), WindowMemory.MIN_H.toInt())
            Dialogs.frame = window
            // زر الفأرة الخلفي (الجانبي) يرجع كما في المتصفح
            val mouse = AWTEventListener { ev ->
                val m = ev as? MouseEvent ?: return@AWTEventListener
                if (m.id == MouseEvent.MOUSE_RELEASED && m.button == 4 && m.component?.let { SwingUtilities.getWindowAncestor(it) ?: it } == window) back.dispatch()
            }
            Toolkit.getDefaultToolkit().addAWTEventListener(mouse, AWTEvent.MOUSE_EVENT_MASK)
            onDispose {
                Toolkit.getDefaultToolkit().removeAWTEventListener(mouse)
                Dialogs.frame = null
            }
        }
        // القفل بعد التصغير مدة كافية، كخروج التطبيق إلى الخلفية في الهاتف
        LaunchedEffect(state) {
            snapshotFlow { state.isMinimized }.distinctUntilChanged().collect { min ->
                if (min) app.lock.onBackground() else app.lock.onForeground()
            }
        }
        // حفظ المقاس عند تغييره كي لا يضيع إن أُغلق التطبيق بغير زر الإغلاق
        LaunchedEffect(state) {
            snapshotFlow { Triple(state.size, state.position, state.placement) }.collectLatest { (s, p, pl) ->
                delay(600)
                memory.save(s, p, pl)
            }
        }
        // كرت الشاشة قد يتعذر بعد أول رسم أو يتغير (شاشة بعيدة، بطارية): يُراجَع ما دامت النافذة مفتوحة
        LaunchedEffect(window) {
            while (true) {
                Effects.drawnBy(window.renderApi)
                delay(2_000)
            }
        }
        // ظهرت النافذة: لا شاشة نظام قبلها تُنتظر
        LaunchedEffect(app.opening.ready) { if (app.opening.ready) app.opening.handOver() }
        CompositionLocalProvider(LocalApp provides app, LocalContext provides context, LocalBack provides back, LocalWindowState provides state) {
            Looked(session, app.looks) {
                val c = Theme.c
                LaunchedEffect(c.bg, c.dark, session.loaded) {
                    window.ground(java.awt.Color(c.bg.toArgb()))
                    TitleBar.paint(window, c.dark, c.bg.toArgb(), c.text.toArgb())
                    if (session.loaded) painted = true
                }
                // أول رسم يسبق مقاس النافذة: الصفحات تنتظره، فلا تُحسب على عرض صفر
                var sized by remember { mutableStateOf(false) }
                val room = LocalWindowInfo.current.containerSize
                LaunchedEffect(room) { if (room.width > 0 && room.height > 0) sized = true }
                if (session.loaded && sized) MadixRoot()
            }
        }
    }
}
