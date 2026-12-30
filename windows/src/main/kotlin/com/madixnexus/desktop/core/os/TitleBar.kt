package com.madixnexus.desktop.core.os

import androidx.compose.ui.window.Window
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.ptr.IntByReference

/** شريط عنوان النافذة بلون الصفحة: ويندوز 11 يأخذ اللون نفسه، وويندوز 10 يأخذ الوضع الفاتح أو الداكن */
object TitleBar {
    private const val DARK = 20
    private const val DARK_OLD = 19
    private const val CAPTION = 35
    private const val INK = 36

    private interface Dwm : Library {
        fun DwmSetWindowAttribute(window: HWND, attribute: Int, value: IntByReference, size: Int): Int
    }

    private val dwm: Dwm? by lazy { if (Os.windows) runCatching { Native.load("dwmapi", Dwm::class.java) }.getOrNull() else null }

    /** [ground] و[ink] بصيغة ARGB */
    fun paint(window: java.awt.Window, dark: Boolean, ground: Int, ink: Int) {
        val lib = dwm ?: return
        runCatching {
            val handle = HWND(Native.getComponentPointer(window))
            fun put(attribute: Int, value: Int) = lib.DwmSetWindowAttribute(handle, attribute, IntByReference(value), 4)
            if (put(DARK, if (dark) 1 else 0) != 0) put(DARK_OLD, if (dark) 1 else 0)
            put(CAPTION, bgr(ground))
            put(INK, bgr(ink))
        }
    }

    private fun bgr(argb: Int) = (argb and 0xFF shl 16) or (argb and 0xFF00) or (argb shr 16 and 0xFF)
}

/** تسمح النسخة الجديدة للمفتوحة بأن تظهر فوق غيرها: ويندوز يمنع ذلك إلا لمن ضغط عليه المستخدم */
object Foreground {
    private interface Desk : Library {
        fun AllowSetForegroundWindow(process: Int): Boolean
    }

    fun hand() {
        if (!Os.windows) return
        val _ = runCatching { Native.load("user32", Desk::class.java).AllowSetForegroundWindow(-1) }
    }
}
