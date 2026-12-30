package com.madixnexus.desktop.core

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.os.Dialogs
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File

/**
 * حفظ الملفات التي يولّدها التطبيق (جداول CSV وصور وPDF) وفتحها.
 * على ويندوز: نافذة «حفظ باسم» الأصلية، ثم يُفتح الملف بالبرنامج الافتراضي له.
 */
object Share {
    private fun dir(context: Context): File = File(context.cacheDir, "exports").apply { mkdirs() }

    /** اسم ملف آمن: بلا محارف ممنوعة في أنظمة الملفات */
    private fun safe(name: String): String = name.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "-").trim('-').ifBlank { "export" }

    /** حذف محارف العزل الاتجاهي (U+2066 و U+2069) التي يضيفها الخادم حول الأرقام */
    fun plain(s: String): String = s.replace(Marks, "").replace('\u00A0', ' ')

    private val Marks = Regex("[\u200E\u200F\u2066-\u2069]")

    private fun cell(s: String): String {
        val v = plain(s)
        return if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
    }

    /** آخر ملف حُفظ، للاختبارات */
    @Volatile var last: File? = null
        private set

    /** جدول CSV بترميز UTF-8 مع علامة BOM كي يفتحه Excel بالعربية بشكل صحيح */
    fun csv(context: Context, name: String, header: List<String>, rows: List<List<String>>) {
        val text = (listOf(header) + rows).joinToString("\r\n") { r -> r.joinToString(",") { cell(it) } }
        save(context, safe(name) + ".csv", ("\uFEFF" + text).toByteArray(Charsets.UTF_8))
    }

    /** ملف جاهز من الخادم (مثل تصدير Excel) باسمه وامتداده */
    fun file(context: Context, name: String, bytes: ByteArray, @Suppress("UNUSED_PARAMETER") mime: String) {
        val ext = name.substringAfterLast('.', "").takeIf { it.isNotBlank() && it.length <= 5 }
        val base = if (ext != null) name.dropLast(ext.length + 1) else name
        save(context, safe(base) + (ext?.let { ".$it" } ?: ""), bytes)
    }

    /** فتح ملف في البرنامج المناسب (مثل قارئ PDF) دون سؤال عن مكان الحفظ */
    fun view(context: Context, name: String, bytes: ByteArray, @Suppress("UNUSED_PARAMETER") mime: String) {
        val file = File(dir(context), safe(name.substringBeforeLast('.')) + "." + name.substringAfterLast('.', "bin"))
        file.writeBytes(bytes)
        last = file
        if (!Dialogs.openFile(file)) Dialogs.reveal(file)
    }

    fun png(context: Context, name: String, bitmap: ImageBitmap) {
        val data = Image.makeFromBitmap(bitmap.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG) ?: return
        save(context, safe(name) + ".png", data.bytes)
    }

    /** نافذة «حفظ باسم»، ثم فتح الملف. إن تعذّرت النافذة (بلا شاشة) يُحفظ في مجلد التصدير */
    private fun save(context: Context, name: String, bytes: ByteArray) {
        val target = if (java.awt.GraphicsEnvironment.isHeadless()) File(dir(context), name) else Dialogs.save("حفظ", name) ?: return
        target.parentFile?.mkdirs()
        target.writeBytes(bytes)
        last = target
        if (!java.awt.GraphicsEnvironment.isHeadless()) {
            if (!Dialogs.openFile(target)) Dialogs.reveal(target)
        }
    }
}
