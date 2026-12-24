package com.madixnexus.android.core.field

import com.madixnexus.android.core.AppJson
import com.madixnexus.android.data.FieldTasks
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import java.io.File
import java.io.IOException

/** زيارة ميدانية على هذا الجهاز: منتظرة للإرسال، أو مسودة لم تُحفظ بعد (بلا [receipt]) */
@Serializable
data class Visit(
    /** 32 خانة ست عشرية يعرف بها الخادم الزيارة، فلا تتكرر إن أُعيد إرسالها */
    val receipt: String = "",
    val task: Long = 0,
    val title: String = "",
    /** صاحبها كما عرّفه الخادم */
    val actor: String = "",
    val note: String = "",
    val item: Long = 0,
    val itemName: String = "",
    val unit: String = "",
    val qty: String = "",
    val photo: Boolean = false,
    /** وقت تسجيلها (ملّي ثانية) */
    val at: Long = 0,
    /** سبب رفض الخادم لها في آخر محاولة */
    val refused: String? = null,
) {
    val blank: Boolean get() = note.isBlank() && item == 0L && !photo
}

/** المهام المحفوظة للعمل بلا إنترنت، ووقت وصولها من الخادم */
@Serializable
data class SavedTasks(val at: Long = 0, val data: FieldTasks = FieldTasks())

/**
 * ملفات العمل الميداني لحساب واحد في مساحة التطبيق الخاصة: المهام المحفوظة، والزيارات المنتظرة، ومسودة كل مهمة.
 * كل ملف يُكتب جانباً ثم يحل مكان القديم، فلا يبقى نصف مكتوب إن أُغلق الهاتف في منتصف الحفظ.
 */
class FieldStore(private val root: File) {
    private val tasks = File(root, "tasks.json")
    private val queue = File(root, "visits")
    private val drafts = File(root, "drafts")

    fun tasks(): SavedTasks? = read(tasks, SavedTasks.serializer())

    fun saveTasks(v: SavedTasks) = write(tasks, v, SavedTasks.serializer())

    // الزيارات المنتظرة ---------------------------------------------------

    /** بترتيب تسجيلها */
    fun visits(): List<Visit> = queue.listFiles { f -> f.name.endsWith(JSON) }.orEmpty()
        .mapNotNull { f -> read(f, Visit.serializer())?.takeIf { it.receipt + JSON == f.name && it.task > 0 } }
        .sortedWith(compareBy({ it.at }, { it.receipt }))

    fun has(receipt: String): Boolean = File(queue, receipt + JSON).isFile

    /** الصورة قبل بيانات الزيارة: لا تظهر في القائمة إلا كاملة */
    fun add(v: Visit, photo: ByteArray?) {
        if (photo != null) write(File(queue, v.receipt + JPG), photo)
        put(v)
    }

    fun put(v: Visit) = write(File(queue, v.receipt + JSON), v, Visit.serializer())

    fun photo(receipt: String): ByteArray? = bytes(File(queue, receipt + JPG))

    fun remove(receipt: String) {
        File(queue, receipt + JSON).delete()
        File(queue, receipt + JPG).delete()
    }

    // المسودات ------------------------------------------------------------

    fun draft(task: Long): Visit? = read(File(drafts, "$task$JSON"), Visit.serializer())

    fun draftPhoto(task: Long): ByteArray? = bytes(File(drafts, "$task$JPG"))

    /** المسودة الفارغة تُحذف */
    fun saveDraft(task: Long, v: Visit) {
        val file = File(drafts, "$task$JSON")
        if (v.blank) file.delete() else write(file, v, Visit.serializer())
    }

    fun saveDraftPhoto(task: Long, photo: ByteArray?) {
        val file = File(drafts, "$task$JPG")
        if (photo == null) file.delete() else write(file, photo)
    }

    // التنظيف -------------------------------------------------------------

    /** صور بلا زيارة (انقطع الحفظ قبل اكتماله) ومسودات أقدم من [age] */
    fun tidy(now: Long, age: Long = 30L * 86_400_000) {
        queue.listFiles().orEmpty().forEach { f ->
            val whole = f.name.endsWith(JSON) || (f.name.endsWith(JPG) && has(f.name.removeSuffix(JPG)))
            if (!whole && now - f.lastModified() > 60_000) f.delete()
        }
        drafts.listFiles().orEmpty().forEach { f -> if (now - f.lastModified() > age) f.delete() }
    }

    /**
     * بعد الخروج من الحساب: المهام فيها أسماء الزبائن وأرقامهم فلا تبقى على الجهاز،
     * أما الزيارات غير المرسلة والمسودات فتنتظر عودة صاحبها.
     */
    fun leave() {
        tasks.delete()
        if (queue.listFiles().isNullOrEmpty() && drafts.listFiles().isNullOrEmpty()) root.deleteRecursively()
    }

    // الملفات -------------------------------------------------------------

    /** ملف ناقص أو تالف يُعامل كأنه غير موجود */
    private fun <T> read(file: File, s: KSerializer<T>): T? =
        if (!file.isFile) null else runCatching { AppJson.decodeFromString(s, file.readText()) }.getOrNull()

    private fun bytes(file: File): ByteArray? = if (!file.isFile) null else runCatching { file.readBytes() }.getOrNull()?.takeIf { it.isNotEmpty() }

    private fun <T> write(file: File, v: T, s: KSerializer<T>) = write(file, AppJson.encodeToString(s, v).encodeToByteArray())

    private fun write(file: File, bytes: ByteArray) {
        val folder = file.parentFile ?: throw IOException("لا مجلد")
        if (!folder.isDirectory && !folder.mkdirs() && !folder.isDirectory) throw IOException("تعذّر إنشاء المجلد")
        val part = File(folder, file.name + ".part")
        try {
            part.outputStream().use {
                it.write(bytes)
                it.fd.sync()
            }
            if (!part.renameTo(file)) throw IOException("تعذّر حفظ الملف")
        } finally {
            part.delete()
        }
    }

    private companion object {
        const val JSON = ".json"
        const val JPG = ".jpg"
    }
}
