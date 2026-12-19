package com.madixnexus.desktop.core.os

import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.SwingUtilities

/** نوافذ ويندوز الأصلية لاختيار ملف أو مكان حفظه، وفتح الملفات والروابط */
object Dialogs {
    /** نافذة التطبيق الرئيسية، تُضبط عند الإقلاع */
    @Volatile var frame: Frame? = null

    private fun <T> onEdt(block: () -> T): T {
        if (SwingUtilities.isEventDispatchThread()) return block()
        var out: Result<T>? = null
        SwingUtilities.invokeAndWait { out = runCatching(block) }
        return out!!.getOrThrow()
    }

    /** اختيار ملف للفتح. [extensions] بلا نقطة، مثل listOf("png", "jpg") */
    fun open(title: String, extensions: List<String> = emptyList()): File? = onEdt {
        val d = FileDialog(frame, title, FileDialog.LOAD)
        if (extensions.isNotEmpty()) {
            d.file = extensions.joinToString(";") { "*.$it" }
            d.setFilenameFilter { _, name -> extensions.any { name.endsWith(".$it", ignoreCase = true) } }
        }
        d.isVisible = true
        val f = d.file ?: return@onEdt null
        File(d.directory ?: "", f).takeIf { it.isFile }
    }

    /** اختيار مكان الحفظ. يُضاف الامتداد إن حذفه المستخدم */
    fun save(title: String, suggested: String): File? = onEdt {
        val d = FileDialog(frame, title, FileDialog.SAVE)
        d.file = suggested
        File(System.getProperty("user.home"), "Downloads").takeIf { it.isDirectory }?.let { d.directory = it.absolutePath }
        d.isVisible = true
        val f = d.file ?: return@onEdt null
        val ext = suggested.substringAfterLast('.', "")
        val name = if (ext.isNotEmpty() && !f.endsWith(".$ext", ignoreCase = true)) "$f.$ext" else f
        File(d.directory ?: "", name)
    }

    /** فتح ملف بالبرنامج الافتراضي له في ويندوز */
    fun openFile(file: File): Boolean = runCatching {
        if (Os.windows) {
            ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", file.absolutePath).start()
        } else {
            Desktop.getDesktop().open(file)
        }
    }.isSuccess

    /** إظهار الملف محدداً في مستكشف الملفات */
    fun reveal(file: File): Boolean = runCatching {
        if (Os.windows) ProcessBuilder("explorer.exe", "/select,", file.absolutePath).start()
        else Desktop.getDesktop().open(file.parentFile)
    }.isSuccess

    /** رابط في المتصفح الافتراضي أو البرنامج المسجّل له (tel: و mailto: و https:) */
    fun browse(url: String): Boolean = runCatching {
        if (Os.windows) {
            ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start()
        } else {
            Desktop.getDesktop().browse(java.net.URI(url))
        }
    }.isSuccess
}

/** تصغير نافذة التطبيق إلى شريط المهام (بديل إرسال التطبيق للخلفية في الأندرويد) */
fun minimizeWindow() {
    Dialogs.frame?.let { f -> javax.swing.SwingUtilities.invokeLater { f.extendedState = f.extendedState or java.awt.Frame.ICONIFIED } }
}
