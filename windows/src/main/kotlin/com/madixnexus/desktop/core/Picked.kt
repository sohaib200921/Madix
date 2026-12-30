package com.madixnexus.desktop.core

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.vector.toPath
import com.madixnexus.desktop.compat.Uri
import com.madixnexus.desktop.core.net.Upload
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.gfx.BitmapFactory
import com.madixnexus.desktop.gfx.Canvas
import com.madixnexus.desktop.gfx.createBitmap
import com.madixnexus.desktop.gfx.scale
import com.madixnexus.desktop.ui.components.sheet
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** ملفات يختارها المستخدم من القرص للرفع: قراءة بحد للحجم، وتصغير الصور قبل إرسالها */
object Picked {

    /** اسم الملف وحجمه (الحجم -1 إن لم يُعرف) */
    fun info(@Suppress("UNUSED_PARAMETER") context: Context, uri: Uri): Pair<String?, Long> =
        uri.name.takeIf { it.isNotBlank() } to (if (uri.isFile) uri.length() else -1L)

    /** حجم مقروء للرسائل: 512KB أو 3MB */
    fun limit(bytes: Long): String = if (bytes >= 1_048_576 && bytes % 1_048_576 == 0L) "${bytes / 1_048_576}MB" else "${bytes / 1024}KB"

    /** ملف داخل مجلد اختاره المستخدم: مساره فيه، والملف نفسه، وحجمه */
    data class TreeFile(val path: String, val uri: Uri, val size: Long)

    /** ملفات مجلد يختاره المستخدم بمساراتها داخله، حتى [limit] ملف وعمق [depth]. الملفات والمجلدات المخفية تُترك */
    suspend fun tree(@Suppress("UNUSED_PARAMETER") context: Context, tree: Uri, limit: Int = 400, depth: Int = 8): List<TreeFile> = withContext(Dispatchers.IO) {
        val out = ArrayList<TreeFile>()
        fun walk(dir: File, prefix: String, level: Int) {
            if (level > depth || out.size >= limit) return
            val children = dir.listFiles()?.sortedBy { it.name.lowercase() } ?: return
            for (f in children) {
                if (out.size >= limit) return
                if (f.name.startsWith('.') || f.isHidden) continue
                if (f.isDirectory) walk(f, "$prefix${f.name}/", level + 1) else if (f.isFile) out += TreeFile("$prefix${f.name}", f, f.length())
            }
        }
        walk(tree, "", 0)
        out
    }

    private fun mimeOf(f: File): String {
        val ext = f.extension.lowercase()
        return Mime[ext] ?: runCatching { Files.probeContentType(f.toPath()) }.getOrNull() ?: "application/octet-stream"
    }

    private val Mime = mapOf(
        "png" to "image/png", "jpg" to "image/jpeg", "jpeg" to "image/jpeg", "webp" to "image/webp", "gif" to "image/gif", "bmp" to "image/bmp",
        "pdf" to "application/pdf", "csv" to "text/csv", "txt" to "text/plain", "tsv" to "text/tab-separated-values",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xls" to "application/vnd.ms-excel",
        "gz" to "application/gzip", "sql" to "application/sql", "php" to "text/plain",
        "html" to "text/html", "htm" to "text/html", "css" to "text/css", "js" to "application/javascript", "svg" to "image/svg+xml",
        "ico" to "image/x-icon", "json" to "application/json", "woff" to "font/woff", "woff2" to "font/woff2", "ttf" to "font/ttf",
    )

    /** نوع الملف كما يرسله النظام */
    fun type(uri: Uri): String = mimeOf(uri)

    /** الملف كما هو، بحد أقصى للحجم */
    suspend fun file(context: Context, uri: Uri, field: String, max: Long, fallbackName: String = "file"): Upload = withContext(Dispatchers.IO) {
        val (name, size) = info(context, uri)
        val label = name ?: fallbackName
        if (size > max) error("$label: الحجم أكبر من ${limit(max)}.")
        val bytes = read(uri, max) ?: error("$label: الحجم أكبر من ${limit(max)}.")
        if (bytes.isEmpty()) error("$label: الملف فارغ.")
        Upload(field, label, mimeOf(uri), bytes)
    }

    /**
     * صورة جاهزة للرفع: أطول ضلع لا يتجاوز [edge] وحجمها لا يتجاوز [max] بايت.
     * الصورة الصغيرة أصلاً بصيغة PNG أو JPG أو WEBP تُرسل كما هي؛ غيرها تُصغّر وتُضغط
     * (PNG إن كانت شفافة و[alpha] مطلوب، وإلا JPG).
     */
    suspend fun image(context: Context, uri: Uri, field: String, edge: Int, max: Int, alpha: Boolean = false): Upload = withContext(Dispatchers.IO) {
        val (name, size) = info(context, uri)
        val type = mimeOf(uri)
        val base = (name ?: "image").substringBeforeLast('.').ifBlank { "image" }
        val raw = read(uri, 40_000_000) ?: error("الصورة كبيرة جداً.")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("الملف المختار ليس صورة.")
        // صورة مقلوبة الاتجاه (وسم EXIF) تُعاد كتابتها: الخادم لا يقرأ الوسم
        if (type in Accepted && size in 1..max.toLong() && max(bounds.outWidth, bounds.outHeight) <= edge && raw.isNotEmpty() && Exif.orientation(raw) == 1) {
            return@withContext Upload(field, name ?: "$base.${Ext[type]}", type, raw)
        }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= edge) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: error("تعذّرت قراءة الصورة.")
        // صور الكاميرا تُدار كما التُقطت
        val bitmap = Exif.apply(decoded, Exif.orientation(raw))
        val png = alpha && bitmap.hasAlpha()
        val bytes = fit(bitmap, edge, max, png)
        if (png) Upload(field, "$base.png", "image/png", bytes) else Upload(field, "$base.jpg", "image/jpeg", bytes)
    }

    /** تصغير تدريجي حتى يصير الحجم تحت الحد */
    private fun fit(start: Bitmap, edge: Int, max: Int, png: Boolean): ByteArray {
        var bitmap = start
        var target = edge
        repeat(12) {
            if (max(bitmap.width, bitmap.height) > target) bitmap = scaled(bitmap, target)
            val bytes = if (png) encode(bitmap, Bitmap.CompressFormat.PNG, 100) else jpeg(bitmap, max)
            if (bytes.size <= max) return bytes
            target = (max(bitmap.width, bitmap.height) * 0.8f).roundToInt().coerceAtLeast(32)
        }
        error("تعذّر تصغير الصورة إلى ${limit(max.toLong())}.")
    }

    private val Accepted = setOf("image/png", "image/jpeg", "image/webp")
    private val Ext = mapOf("image/png" to "png", "image/jpeg" to "jpg", "image/webp" to "webp")

    private fun read(uri: Uri, max: Long): ByteArray? = runCatching {
        uri.inputStream().use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                if (out.size() > max) return null
            }
            out.toByteArray()
        }
    }.getOrElse { error("تعذّرت قراءة الملف.") }

    /** صورة في الذاكرة بحجم قريب من [edge] لأطول ضلع وباتجاهها الصحيح؛ null إن لم تكن صورة */
    fun preview(bytes: ByteArray, edge: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample(max(bounds.outWidth, bounds.outHeight), edge) }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.let { Exif.apply(it, Exif.orientation(bytes)) }
    }.getOrNull()

    /** أكبر تصغير (من قوى 2) يبقى معه الضلع الأطول فوق المطلوب */
    private fun sample(longest: Int, edge: Int): Int {
        var n = 1
        while (longest / (n * 2) >= edge) n *= 2
        return n
    }

    private fun scaled(b: Bitmap, edge: Int): Bitmap {
        val m = max(b.width, b.height)
        val w = (b.width.toLong() * edge / m).toInt().coerceAtLeast(1)
        val h = (b.height.toLong() * edge / m).toInt().coerceAtLeast(1)
        return b.scale(w, h)
    }

    private fun encode(b: Bitmap, format: Bitmap.CompressFormat, quality: Int): ByteArray =
        ByteArrayOutputStream().also { b.compress(format, quality, it) }.toByteArray()

    /** JPG بأعلى جودة تحت الحد (من 88 نزولاً إلى 60) */
    private fun jpeg(b: Bitmap, max: Int): ByteArray {
        val flat = if (b.hasAlpha()) {
            // الشفافية تصير بيضاء بدل السواد الافتراضي في JPG
            createBitmap(b.width, b.height).also { out ->
                Canvas(out).apply { drawColor(0xFFFFFFFF.toInt()); drawBitmap(b, 0f, 0f, null) }
            }
        } else b
        var q = 88
        var bytes = encode(flat, Bitmap.CompressFormat.JPEG, q)
        while (bytes.size > max && q > 60) {
            q -= 8
            bytes = encode(flat, Bitmap.CompressFormat.JPEG, q)
        }
        return bytes
    }
}
