package com.madixnexus.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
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
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.os.LocalWindowState
import com.madixnexus.desktop.core.os.MadixRes
import com.madixnexus.desktop.core.os.Prefs
import com.madixnexus.desktop.core.os.SingleInstance
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.MadixRoot
import com.madixnexus.desktop.ui.brand.SvgPainter
import com.madixnexus.desktop.ui.theme.MadixTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.awt.Dimension
import java.awt.event.MouseEvent
import java.util.Locale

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

    /** لا تُفتح النافذة خارج الشاشات إن فُصلت شاشة كانت عليها */
    private fun onScreen(x: Float, y: Float): Boolean = runCatching {
        java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any { d ->
            val b = d.defaultConfiguration.bounds
            val scale = d.defaultConfiguration.defaultTransform.scaleX.toFloat()
            val left = b.x / scale
            val top = b.y / scale
            x + 120 >= left && x <= left + b.width / scale - 120 && y >= top - 8 && y <= top + b.height / scale - 80
        }
    }.getOrDefault(false)

    companion object {
        const val MIN_W = 1024f
        const val MIN_H = 680f
    }
}

/** إظهار النافذة المفتوحة فوق غيرها، ولو كانت مصغّرة */
private fun showWindow() = javax.swing.SwingUtilities.invokeLater {
    val f = Dialogs.frame ?: return@invokeLater
    if (f.extendedState and java.awt.Frame.ICONIFIED != 0) f.extendedState = f.extendedState and java.awt.Frame.ICONIFIED.inv()
    f.isVisible = true
    f.isAlwaysOnTop = true
    f.toFront()
    f.requestFocus()
    f.isAlwaysOnTop = false
}

fun main() {
    // الواجهة عربية دائماً، والأرقام لاتينية (تنسّقها Fmt بلغة US)
    Locale.setDefault(Locale.forLanguageTag("ar"))

    val context = Context.default()
    // التطبيق مفتوح أصلاً: تظهر نافذته وتنتهي هذه النسخة
    if (!SingleInstance.acquire(context.home) { showWindow() }) return

    val app = createApp(context)
    val memory = WindowMemory(context.prefs("window"))
    val back = BackDispatcher()

    app.scope.launch {
        app.session.load()
        app.lock.coldStart()
        if (app.session.current.signedIn) {
            app.auth.refreshFeatures()
            app.auth.refreshIdentity()
        }
    }
    // فحص Windows Hello يأخذ ثوانٍ في أول مرة: يُجرى في الخلفية كي لا يتأخر زر البصمة
    app.scope.launch(Dispatchers.IO) { Biometric.warmUp() }

    application {
        val state = rememberWindowState(
            size = remember { memory.size() },
            position = remember { memory.position() },
            placement = if (memory.maximized) WindowPlacement.Maximized else WindowPlacement.Floating,
        )
        val session by app.session.state.collectAsState()
        val icon = remember { SvgPainter(MadixRes.bytes("/img/brand_mark.svg")) }

        Window(
            onCloseRequest = {
                memory.save(state.size, state.position, state.placement)
                exitApplication()
            },
            state = state,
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
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(WindowMemory.MIN_W.toInt(), WindowMemory.MIN_H.toInt())
                Dialogs.frame = window
                // زر الفأرة الخلفي (الجانبي) يرجع كما في المتصفح
                java.awt.Toolkit.getDefaultToolkit().addAWTEventListener({ ev ->
                    val m = ev as? MouseEvent ?: return@addAWTEventListener
                    if (m.id == MouseEvent.MOUSE_RELEASED && m.button == 4 && m.component?.let { javax.swing.SwingUtilities.getWindowAncestor(it) ?: it } == window) {
                        back.dispatch()
                    }
                }, java.awt.AWTEvent.MOUSE_EVENT_MASK)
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
            CompositionLocalProvider(LocalApp provides app, LocalContext provides context, LocalBack provides back, LocalWindowState provides state) {
                MadixTheme(session.theme, session.network) {
                    if (session.loaded) MadixRoot()
                }
            }
        }
    }
}
