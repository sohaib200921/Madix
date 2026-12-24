package com.madixnexus.android.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import java.io.File

/** مشاركة ملفات يولّدها التطبيق (جداول CSV وصور وPDF) وفتحها، عبر مزوّد ملفات آمن */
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

    /** جدول CSV بترميز UTF-8 مع علامة BOM كي يفتحه Excel بالعربية بشكل صحيح */
    fun csv(context: Context, name: String, header: List<String>, rows: List<List<String>>) {
        val file = File(dir(context), safe(name) + ".csv")
        val text = (listOf(header) + rows).joinToString("\r\n") { r -> r.joinToString(",") { cell(it) } }
        file.writeText("\uFEFF" + text, Charsets.UTF_8)
        send(context, file, "text/csv")
    }

    /** ملف جاهز من الخادم (مثل تصدير Excel) باسمه وامتداده */
    fun file(context: Context, name: String, bytes: ByteArray, mime: String) {
        val ext = name.substringAfterLast('.', "").takeIf { it.isNotBlank() && it.length <= 5 }
        val base = if (ext != null) name.dropLast(ext.length + 1) else name
        val file = File(dir(context), safe(base) + (ext?.let { ".$it" } ?: ""))
        file.writeBytes(bytes)
        send(context, file, mime)
    }

    /** فتح ملف في تطبيق العرض المناسب (مثل قارئ PDF)، وإلا المشاركة */
    fun view(context: Context, name: String, bytes: ByteArray, mime: String) {
        val file = File(dir(context), safe(name.substringBeforeLast('.')) + "." + name.substringAfterLast('.', "bin"))
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) send(context, file, mime)
    }

    fun png(context: Context, name: String, bitmap: Bitmap) {
        val file = File(dir(context), safe(name) + ".png")
        // الصور المرسومة بالمعالج الرسومي لا تُضغط مباشرة: تُنسخ أولاً إلى ذاكرة عادية
        val soft = if (bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
        file.outputStream().use { soft.compress(Bitmap.CompressFormat.PNG, 100, it) }
        send(context, file, "image/png")
    }

    private fun send(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val intent = Intent(Intent.ACTION_SEND)
            .setType(mime)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, file.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
