package com.madixnexus.android.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.compose.foundation.layout.size
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.madixnexus.android.core.net.Upload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/** ملفات يختارها المستخدم للرفع: قراءة بحد للحجم، وتصغير الصور قبل إرسالها */
object Picked {

    /** اسم الملف وحجمه كما يعرضهما مزوّد المحتوى (الحجم -1 إن لم يُعرف) */
    fun info(context: Context, uri: Uri): Pair<String?, Long> {
        var name: String? = null
        var size = -1L
        val _ = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { i -> name = c.getString(i) }
                    c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 && !c.isNull(it) }?.let { i -> size = c.getLong(i) }
                }
            }
        }
        return name to size
    }

    /** حجم مقروء للرسائل: 512KB أو 3MB */
    fun limit(bytes: Long): String = if (bytes >= 1_048_576 && bytes % 1_048_576 == 0L) "${bytes / 1_048_576}MB" else "${bytes / 1024}KB"

    /** ملف داخل مجلد اختاره المستخدم: مساره فيه، ورابطه، وحجمه (-1 إن لم يُعرف) */
    data class TreeFile(val path: String, val uri: Uri, val size: Long)

    /**
     * ملفات مجلد يختاره المستخدم (OpenDocumentTree) بمساراتها داخله، حتى [limit] ملف وعمق [depth].
     * الملفات والمجلدات المخفية (تبدأ بنقطة) تُترك.
     */
    suspend fun tree(context: Context, tree: Uri, limit: Int = 400, depth: Int = 8): List<TreeFile> = withContext(Dispatchers.IO) {
        val out = ArrayList<TreeFile>()
        val cols = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE,
        )
        fun walk(doc: String, prefix: String, level: Int) {
            if (level > depth || out.size >= limit) return
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, doc)
            context.contentResolver.query(children, cols, null, null, null)?.use { c ->
                while (c.moveToNext() && out.size < limit) {
                    val id = c.getString(0) ?: continue
                    val name = c.getString(1) ?: continue
                    if (name.startsWith('.')) continue
                    if (c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) walk(id, "$prefix$name/", level + 1)
                    else out += TreeFile("$prefix$name", DocumentsContract.buildDocumentUriUsingTree(tree, id), if (c.isNull(3)) -1 else c.getLong(3))
                }
            }
        }
        walk(DocumentsContract.getTreeDocumentId(tree), "", 0)
        out
    }

    /** الملف كما هو، بحد أقصى للحجم */
    suspend fun file(context: Context, uri: Uri, field: String, max: Long, fallbackName: String = "file"): Upload = withContext(Dispatchers.IO) {
        val (name, size) = info(context, uri)
        val label = name ?: fallbackName
        if (size > max) error("$label: الحجم أكبر من ${limit(max)}.")
        val bytes = read(context, uri, max) ?: error("$label: الحجم أكبر من ${limit(max)}.")
        if (bytes.isEmpty()) error("$label: الملف فارغ.")
        Upload(field, label, context.contentResolver.getType(uri) ?: "application/octet-stream", bytes)
    }

    /**
     * صورة جاهزة للرفع: أطول ضلع لا يتجاوز [edge] وحجمها لا يتجاوز [max] بايت.
     * الصورة الصغيرة أصلاً بصيغة PNG أو JPG أو WEBP تُرسل كما هي؛ غيرها تُصغّر وتُضغط
     * (PNG إن كانت شفافة و[alpha] مطلوب، وإلا JPG).
     */
    suspend fun image(context: Context, uri: Uri, field: String, edge: Int, max: Int, alpha: Boolean = false): Upload = withContext(Dispatchers.IO) {
        val (name, size) = info(context, uri)
        val type = context.contentResolver.getType(uri).orEmpty()
        val base = (name ?: "image").substringBeforeLast('.').ifBlank { "image" }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("الملف المختار ليس صورة.")
        if (type in Accepted && size in 1..max.toLong() && max(bounds.outWidth, bounds.outHeight) <= edge) {
            val raw = read(context, uri, max.toLong())
            // صورة مقلوبة الاتجاه (وسم EXIF) تُعاد كتابتها: الخادم لا يقرأ الوسم
            if (raw != null && raw.isNotEmpty() && Exif.orientation(raw) == 1) return@withContext Upload(field, name ?: "$base.${Ext[type]}", type, raw)
        }
        val bitmap = decode(context, uri, bounds.outWidth, bounds.outHeight, edge)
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

    private fun read(context: Context, uri: Uri, max: Long): ByteArray? =
        context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                if (out.size() > max) return null
            }
            out.toByteArray()
        } ?: error("تعذّرت قراءة الملف.")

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

    /** فك الصورة بحجم قريب من المطلوب، مع تدوير صور الكاميرا كما التُقطت */
    private fun decode(context: Context, uri: Uri, width: Int, height: Int, edge: Int): Bitmap {
        val longest = max(width, height)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val m = max(w, h)
                if (m > edge) d.setTargetSize((w.toLong() * edge / m).toInt().coerceAtLeast(1), (h.toLong() * edge / m).toInt().coerceAtLeast(1))
            }
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample(longest, edge) }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: error("تعذّرت قراءة الصورة.")
        // وسم الاتجاه في أول الملف
        val head = context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(128 * 1024)
            var n = 0
            while (n < buf.size) {
                val got = input.read(buf, n, buf.size - n)
                if (got < 0) break
                n += got
            }
            buf.copyOf(n)
        }
        return Exif.apply(bitmap, head?.let(Exif::orientation) ?: 1)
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
                android.graphics.Canvas(out).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(b, 0f, 0f, null) }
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
