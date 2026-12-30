package com.madixnexus.desktop.core.os

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.window.WindowState
import java.awt.Desktop
import java.io.File
import kotlinx.coroutines.flow.filter

/**
 * مجلدات التطبيق على الجهاز (بديل Context في الأندرويد).
 * ويندوز: %LOCALAPPDATA%\Madix Nexus، وغيره: ~/.madix-nexus. المتغير MADIX_HOME يغيّره للاختبارات.
 */
class Context(val home: File) {
    val filesDir: File = File(home, "data").apply { mkdirs() }
    val cacheDir: File = File(home, "cache").apply { mkdirs() }

    private val stores = HashMap<String, Prefs>()

    /** مخزن إعدادات باسم، كل مخزن ملف JSON واحد */
    @Synchronized
    fun prefs(name: String): Prefs = stores.getOrPut(name) { Prefs(File(filesDir, "$name.json")) }

    companion object {
        fun default(): Context {
            System.getenv("MADIX_HOME")?.takeIf { it.isNotBlank() }?.let { return Context(File(it)) }
            val local = System.getenv("LOCALAPPDATA")
            val dir = if (Os.windows && !local.isNullOrBlank()) File(local, "Madix Nexus") else File(System.getProperty("user.home"), ".madix-nexus")
            return Context(dir.apply { mkdirs() })
        }
    }
}

val LocalContext = staticCompositionLocalOf<Context> { error("no Context") }

/** حالة نافذة التطبيق (ملء الشاشة)، وnull خارج النافذة كما في الاختبارات */
val LocalWindowState = staticCompositionLocalOf<WindowState?> { null }

object Os {
    val windows: Boolean = System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)

    /** اسم الجهاز كما يظهر في «الأجهزة الموثوقة» */
    val deviceName: String
        get() {
            val host = System.getenv("COMPUTERNAME")?.takeIf { it.isNotBlank() }
                ?: runCatching { java.net.InetAddress.getLocalHost().hostName }.getOrNull().orEmpty()
            val os = if (windows) "Windows" else System.getProperty("os.name").orEmpty().ifBlank { "Desktop" }
            return listOf(os, host).filter { it.isNotBlank() }.distinct().joinToString(" · ").take(100)
        }

    /** حركات ويندوز مفعّلة في إعدادات إمكانية الوصول (SPI_GETCLIENTAREAANIMATION) */
    val animations: Boolean by lazy {
        if (!windows) return@lazy true
        try {
            val on = com.sun.jna.ptr.IntByReference(1)
            SystemParameters.INSTANCE.SystemParametersInfoW(0x1042, 0, on, 0)
            on.value != 0
        } catch (_: Throwable) {
            true
        }
    }

    private interface SystemParameters : com.sun.jna.Library {
        fun SystemParametersInfoW(action: Int, param: Int, value: com.sun.jna.ptr.IntByReference, change: Int): Boolean

        companion object {
            val INSTANCE: SystemParameters by lazy { com.sun.jna.Native.load("user32", SystemParameters::class.java) }
        }
    }

    fun uptimeMs(): Long = System.nanoTime() / 1_000_000
}

/** نص الحافظة، أو فارغ */
fun clipboardText(): String = runCatching {
    java.awt.Toolkit.getDefaultToolkit().systemClipboard.getData(java.awt.datatransfer.DataFlavor.stringFlavor) as? String
}.getOrNull().orEmpty()

/** ملفات الموارد داخل التطبيق (الخطوط والصور) */
object MadixRes {
    fun bytes(path: String): ByteArray = MadixRes::class.java.getResourceAsStream(path)?.use { it.readBytes() } ?: error("resource $path")
}

/** إبقاء الجهاز والشاشة مستيقظين أثناء عملية طويلة (SetThreadExecutionState في ويندوز) */
object KeepAwake {
    private const val ES_CONTINUOUS = 0x80000000.toInt()
    private const val ES_SYSTEM_REQUIRED = 0x00000001
    private const val ES_DISPLAY_REQUIRED = 0x00000002

    fun set(on: Boolean) {
        if (!Os.windows) return
        val flags = if (on) ES_CONTINUOUS or ES_SYSTEM_REQUIRED or ES_DISPLAY_REQUIRED else ES_CONTINUOUS
        javax.swing.SwingUtilities.invokeLater {
            try {
                com.sun.jna.platform.win32.Kernel32.INSTANCE.SetThreadExecutionState(flags)
            } catch (_: Throwable) {
                // منع السكون ميزة مساعدة: فشلها لا يوقف العملية
            }
        }
    }
}
