package com.madixnexus.android.core.field

import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.OfflineException
import com.madixnexus.android.data.FieldTasks
import com.madixnexus.android.data.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class FieldState(
    /** الحساب صاحب هذه البيانات؛ null قبل الدخول */
    val owner: String? = null,
    val tasks: FieldTasks? = null,
    /** آخر مرة وصلت فيها المهام من الخادم (ملّي ثانية) */
    val at: Long = 0,
    /** المنتظرة للإرسال بترتيب تسجيلها */
    val visits: List<Visit> = emptyList(),
    /** الخادم غير متاح الآن: تُعرض المهام المحفوظة وتبقى الزيارات على الجهاز */
    val offline: Boolean = false,
    val loading: Boolean = false,
    val syncing: Boolean = false,
    val error: String? = null,
)

/** نتيجة محاولة إرسال: ما وصل، وما رفضه الخادم وسبب آخره، وهل بقي ما يُعاد إرساله لاحقاً */
data class SyncResult(val sent: Int = 0, val refused: Int = 0, val reason: String? = null, val waiting: Int = 0, val offline: Boolean = false)

/**
 * العمل الميداني بلا إنترنت: مهام الفني محفوظة على هاتفه، وزياراته تُسجّل على الجهاز أولاً ثم تُرسل حين يصل الخادم.
 * رقم كل زيارة (receipt) يمنع تكرارها إن وصلت وضاع الرد، وبيانات كل حساب في مجلد مستقل.
 */
class FieldWork(
    private val dir: File,
    private val scope: CoroutineScope,
    private val fetch: suspend () -> FieldTasks,
    private val send: suspend (Visit, ByteArray?) -> Unit,
    /** مهمة في الخلفية ترسل ما بقي حين تعود الشبكة ولو أُغلق التطبيق؛ false تلغيها */
    private val later: (Boolean) -> Unit = {},
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow(FieldState())
    val state: StateFlow<FieldState> = _state

    private val _sent = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    /** يُبث بعدد الزيارات التي وصلت الخادم في كل إرسال */
    val sent: SharedFlow<Int> = _sent

    /** يتغير فور الخروج أو تبديل الحساب، فيتوقف إرسال جارٍ قبل الزيارة التالية */
    @Volatile private var owner: String? = null
    private val opening = Mutex()
    private val sending = Mutex()

    private fun store(o: String) = FieldStore(File(dir, o))

    private fun update(o: String, block: (FieldState) -> FieldState) = _state.update { if (it.owner == o) block(it) else it }

    /** فتح بيانات الحساب الحالي (null بعد الخروج)، ومسح مهام الحسابات الأخرى من الجهاز */
    suspend fun open(o: String?) {
        owner = o
        opening.withLock {
            if (owner != o || (_state.value.owner == o && o != null)) return
            val next = withContext(io) {
                dir.listFiles().orEmpty().filter { it.isDirectory && it.name != o }.forEach { FieldStore(it).leave() }
                if (o == null) FieldState() else store(o).run {
                    tidy(clock())
                    val saved = tasks()
                    FieldState(o, saved?.data, saved?.at ?: 0, visits())
                }
            }
            if (owner == o) _state.value = next
        }
        if (o != null) scope.launch { sync(again = false) }
    }

    /** تنزيل المهام المفتوحة وأصناف المخزون وحفظها على الجهاز؛ بلا اتصال تبقى المحفوظة */
    suspend fun refresh() {
        val o = _state.value.owner ?: return
        if (_state.value.loading) return
        update(o) { it.copy(loading = true, error = null) }
        try {
            val t = fetch()
            val now = clock()
            // تعذّر الحفظ (امتلاء الجهاز) لا يمنع عرض ما وصل
            withContext(io) { if (owner == o) attempt { store(o).saveTasks(SavedTasks(now, t)) } }
            update(o) { it.copy(tasks = t, at = now, offline = false) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: OfflineException) {
            update(o) { it.copy(offline = true) }
        } catch (e: Exception) {
            update(o) { it.copy(offline = false, error = e.message ?: "تعذّر تحميل المهام.") }
        } finally {
            update(o) { it.copy(loading = false) }
        }
    }

    /** مهمة فُتحت من صفحتها ولم تتسع لها القائمة المنزّلة */
    suspend fun include(t: Task) {
        val o = _state.value.owner ?: return
        val have = _state.value.tasks ?: return
        if (have.tasks.any { it.id == t.id }) return
        val next = have.copy(tasks = have.tasks + t)
        withContext(io) { if (owner == o) attempt { store(o).saveTasks(SavedTasks(_state.value.at, next)) } }
        update(o) { it.copy(tasks = next) }
    }

    // الزيارات -------------------------------------------------------------

    /** تُحفظ على الجهاز قبل أي إرسال. يرفع خطأ إن امتلأت ذاكرة الجهاز */
    suspend fun add(v: Visit, photo: ByteArray?) {
        val o = _state.value.owner ?: throw IllegalStateException("انتهت الجلسة. سجّل الدخول من جديد.")
        withContext(io) { store(o).add(v, photo) }
        update(o) { it.copy(visits = it.visits + v) }
        later(true)
    }

    /** حذف النسخة المحلية؛ ينتظر انتهاء إرسال جارٍ */
    suspend fun remove(receipt: String) {
        val o = _state.value.owner ?: return
        sending.withLock { drop(o, receipt) }
    }

    private suspend fun drop(o: String, receipt: String) {
        withContext(io) { store(o).remove(receipt) }
        update(o) { s -> s.copy(visits = s.visits.filterNot { it.receipt == receipt }) }
    }

    suspend fun photo(receipt: String): ByteArray? = _state.value.owner?.let { o -> withContext(io) { store(o).photo(receipt) } }

    /**
     * إرسال المنتظرة بترتيبها. ما رفضه الخادم يبقى مع سببه ولا يوقف ما بعده،
     * وعند غياب الاتصال أو تعطل الخادم يتوقف الإرسال وتبقى كلها لمحاولة لاحقة.
     * [again] يعيد إرسال ما رُفض من قبل أيضاً (قد يكون سببه زال): بطلب المستخدم فقط، لا في كل محاولة تلقائية.
     */
    suspend fun sync(again: Boolean = true): SyncResult = sending.withLock {
        val o = _state.value.owner ?: return SyncResult()
        val store = store(o)
        val waiting = withContext(io) { store.visits() }.filter { again || it.refused == null }
        if (waiting.isEmpty()) {
            later(false)
            return SyncResult()
        }
        var sent = 0
        var refused = 0
        var reason: String? = null
        var offline = false
        update(o) { it.copy(syncing = true) }
        try {
            for (v in waiting) {
                if (owner != o) break
                try {
                    send(v, if (v.photo) withContext(io) { store.photo(v.receipt) } else null)
                    drop(o, v.receipt)
                    sent++
                } catch (_: OfflineException) {
                    offline = true
                    break
                } catch (e: ApiException) {
                    if (owner != o || !e.refusal) break
                    val marked = v.copy(refused = e.message)
                    withContext(io) { attempt { store.put(marked) } }
                    update(o) { s -> s.copy(visits = s.visits.map { if (it.receipt == v.receipt) marked else it }) }
                    refused++
                    reason = e.message
                }
            }
        } finally {
            update(o) { it.copy(syncing = false, offline = if (sent + refused > 0) offline else it.offline || offline) }
        }
        val left = withContext(io) { store.visits() }.count { it.refused == null }
        if (owner == o) later(left > 0)
        if (sent > 0) _sent.tryEmit(sent)
        SyncResult(sent, refused, reason, left, offline)
    }

    /** عادت الشبكة أو عاد التطبيق إلى الواجهة: إرسال المنتظرة، وتحديث المهام إن كانت المعروضة محفوظة */
    suspend fun retry() {
        val s = _state.value
        if (s.owner == null) return
        if (s.visits.any { it.refused == null }) sync(again = false)
        if (s.offline && s.tasks != null) refresh()
    }

    /** ما يبلّغ عنه الهاتف: عودة الشبكة أو غيابها */
    fun network(up: Boolean) {
        scope.launch {
            if (up) retry() else _state.update { if (it.owner != null) it.copy(offline = true) else it }
        }
    }

    // المسودات -------------------------------------------------------------

    suspend fun draft(task: Long): Pair<Visit, ByteArray?>? = _state.value.owner?.let { o ->
        withContext(io) {
            val photo = store(o).draftPhoto(task)
            (store(o).draft(task) ?: if (photo != null) Visit(task = task) else null)?.let { it.copy(photo = photo != null) to photo }
        }
    }

    suspend fun saveDraft(task: Long, v: Visit) = quietly { it.saveDraft(task, v) }

    suspend fun saveDraftPhoto(task: Long, photo: ByteArray?) = quietly { it.saveDraftPhoto(task, photo) }

    /** المسودة راحة لا شرط: تعذّر حفظها لا يوقف الكتابة */
    private suspend fun quietly(block: (FieldStore) -> Unit) {
        val o = _state.value.owner ?: return
        withContext(io) { attempt { block(store(o)) } }
    }

    /** كتابة على الجهاز لا يوقف تعذّرها ما بعدها */
    private fun attempt(block: () -> Unit) {
        val _ = runCatching(block)
    }

    companion object {
        /** مجلد الحساب: بصمة الخادم والشبكة والموظف */
        fun owner(server: String, tenant: String?, user: Long): String =
            MessageDigest.getInstance("SHA-256").digest("${server.trimEnd('/').lowercase()}|${tenant.orEmpty()}|$user".encodeToByteArray())
                .joinToString("") { "%02x".format(it) }.take(32)
    }
}

/** رد واضح من الخادم بأن الزيارة نفسها لا تُقبل؛ غيره (جلسة منتهية، حساب متوقف، ضغط، عطل) يُعاد لاحقاً */
private val ApiException.refusal: Boolean
    get() = body != null && status in 400..499 && !blocked && status !in setOf(401, 408, 425, 429)
