package com.madixnexus.android.core.field

import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.OfflineException
import com.madixnexus.android.data.FieldTasks
import com.madixnexus.android.data.StockItem
import com.madixnexus.android.data.Task
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** العمل الميداني بلا إنترنت: لا زيارة تضيع، ولا تُرسل مرتين، ولا تختلط بين حسابين */
class FieldWorkTest {
    @get:Rule val folder = TemporaryFolder()

    private val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
    private val sent = mutableListOf<Pair<Visit, ByteArray?>>()
    private val later = mutableListOf<Boolean>()
    private var answer: suspend (Visit) -> Unit = {}
    private var tasks: suspend () -> FieldTasks = { FieldTasks("1-7", listOf(Task(id = 5, title = "تركيب", subscriberPhone = "0590000000", mine = true)), listOf(StockItem(3, "بطارية", "piece", 4.0))) }
    private lateinit var field: FieldWork

    private val a = FieldWork.owner("https://madix.org", "galaxy", 7)
    private val b = FieldWork.owner("https://madix.org", "galaxy", 8)

    private fun work() = FieldWork(
        folder.root, scope, fetch = { tasks() }, send = { v, p -> answer(v); sent += v to p }, later = { later += it }, io = Dispatchers.Unconfined, clock = { 1_000_000L },
    )

    @Before fun open() = runBlocking {
        field = work()
        field.open(a)
    }

    @After fun close() = scope.coroutineContext[Job]!!.cancel()

    private fun visit(n: Int, note: String = "ملاحظة $n", photo: Boolean = false) =
        Visit(receipt = n.toString(16).padStart(32, '0'), task = 5, title = "تركيب", actor = "1-7", note = note, photo = photo, at = n.toLong())

    private fun refuse(status: Int, message: String = "المهمة مغلقة.", body: JsonObject? = JsonObject(emptyMap())): Nothing = throw ApiException(status, message, body = body)

    @Test
    fun visitSurvivesRestartAndIsSentOnceWithItsPhoto() = runBlocking {
        answer = { throw OfflineException() }
        val photo = byteArrayOf(1, 2, 3)
        field.add(visit(2, photo = true), photo)
        field.add(visit(1), null)
        val r = field.sync()
        assertTrue(r.offline)
        assertEquals(2, r.waiting)
        assertTrue(field.state.value.offline)
        assertEquals(true, later.last())

        // تشغيل جديد للتطبيق: الزيارتان على الجهاز بترتيب تسجيلهما
        answer = {}
        field = work()
        assertTrue(field.state.value.visits.isEmpty())
        field.open(a)
        assertEquals(listOf(1L, 2L), sent.map { it.first.at })
        assertNull(sent[0].second)
        assertArrayEquals(photo, sent[1].second)
        assertTrue(field.state.value.visits.isEmpty())
        assertEquals(false, later.last())

        field.sync()
        assertEquals("لا تُرسل ثانية", 2, sent.size)
        assertTrue("لا تبقى ملفات", File(folder.root, "$a/visits").listFiles().isNullOrEmpty())
    }

    @Test
    fun refusedVisitKeepsItsReasonAndDoesNotBlockTheRest() = runBlocking {
        answer = { if (it.at == 1L) refuse(409, "الكمية المتوفرة 2 فقط.") }
        field.add(visit(1), null)
        field.add(visit(2), null)
        val r = field.sync()
        assertEquals(1, r.sent)
        assertEquals(1, r.refused)
        assertEquals("الكمية المتوفرة 2 فقط.", r.reason)
        assertEquals("المرفوضة لا تُعاد في الخلفية وحدها", false, later.last())
        assertEquals("الكمية المتوفرة 2 فقط.", field.state.value.visits.single().refused)

        // عودة الشبكة أو التطبيق لا تعيد رفع المرفوضة وصورتها كل مرة
        var tries = 0
        answer = { tries++ }
        field.retry()
        field.network(true)
        assertEquals(0, tries)

        // السبب محفوظ أيضاً على الجهاز، والمحاولة اليدوية بعد زواله تنجح بالرقم نفسه
        assertEquals("الكمية المتوفرة 2 فقط.", FieldStore(File(folder.root, a)).visits().single().refused)
        answer = {}
        assertEquals(1, field.sync().sent)
        assertEquals(visit(1).receipt, sent.last().first.receipt)
    }

    @Test
    fun serverTroubleStopsWithoutBlamingTheVisit() = runBlocking {
        field.add(visit(1), null)
        field.add(visit(2), null)
        val troubles: List<() -> Nothing> = listOf(
            { refuse(500) }, { refuse(503, body = null) }, { refuse(401) }, { refuse(429) }, { refuse(200, body = null) }, { refuse(404, body = null) },
            { refuse(403, body = JsonObject(mapOf("blocked" to kotlinx.serialization.json.JsonPrimitive(true)))) },
        )
        troubles.forEach { trouble ->
            var tries = 0
            answer = { tries++; trouble() }
            val r = field.sync()
            assertEquals(1, tries)
            assertEquals(0, r.refused)
            assertEquals(2, r.waiting)
            assertEquals(true, later.last())
            assertTrue(field.state.value.visits.all { it.refused == null })
            assertFalse(field.state.value.syncing)
        }
    }

    @Test
    fun leavingAnAccountWipesItsTasksButKeepsItsVisits() = runBlocking {
        field.refresh()
        answer = { throw OfflineException() }
        field.add(visit(1), null)
        assertTrue(File(folder.root, "$a/tasks.json").isFile)

        field.open(null)
        assertNull(field.state.value.owner)
        assertFalse("أرقام الزبائن لا تبقى بعد الخروج", File(folder.root, "$a/tasks.json").exists())

        // حساب آخر على الهاتف نفسه لا يرى زيارات الأول ولا يرسلها
        answer = {}
        field.open(b)
        field.sync()
        assertTrue(field.state.value.visits.isEmpty())
        assertTrue(sent.isEmpty())

        field.open(a)
        assertEquals(1, sent.size)
        assertNull("المهام تُنزّل من جديد", field.state.value.tasks)
        assertFalse("الحساب الفارغ لا يترك مجلداً", File(folder.root, b).exists())
    }

    @Test
    fun switchingAccountDuringAnUploadStopsTheOldQueue() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        field.add(visit(1), null)
        field.add(visit(2), null)
        answer = { gate.await() }
        val sync = launch(Dispatchers.Unconfined) { field.sync() }
        field.open(b)
        assertEquals(b, field.state.value.owner)
        gate.complete(Unit)
        sync.join()
        assertEquals("الثانية لا تُرسل بجلسة حساب آخر", 1, sent.size)
        assertTrue(field.state.value.visits.isEmpty())
        assertEquals(listOf(2L), FieldStore(File(folder.root, a)).visits().map { it.at })
    }

    @Test
    fun twoSyncsAtOnceSendEachVisitOnce() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        field.add(visit(1), null)
        answer = { gate.await() }
        val one = async(Dispatchers.Unconfined) { field.sync() }
        val two = async(Dispatchers.Unconfined) { field.sync() }
        assertTrue(field.state.value.syncing)
        gate.complete(Unit)
        assertEquals(1, one.await().sent + two.await().sent)
        assertEquals(1, sent.size)
    }

    @Test
    fun savedTasksServeOfflineAndRefreshWhenTheNetworkReturns() = runBlocking {
        field.refresh()
        assertEquals(1_000_000L, field.state.value.at)
        field = work()
        field.open(a)
        assertEquals("تركيب", field.state.value.tasks?.tasks?.single()?.title)
        assertEquals("1-7", field.state.value.tasks?.actor)

        val online = tasks
        tasks = { throw OfflineException() }
        field.refresh()
        assertTrue(field.state.value.offline)
        assertNull("غياب الاتصال ليس خطأ", field.state.value.error)
        assertNotNull(field.state.value.tasks)

        tasks = online
        field.network(true)
        assertFalse(field.state.value.offline)

        tasks = { throw ApiException(403, "لا تملك صلاحية لهذا الإجراء.") }
        field.refresh()
        assertEquals("لا تملك صلاحية لهذا الإجراء.", field.state.value.error)
        assertFalse(field.state.value.loading)
    }

    @Test
    fun draftComesBackAndEmptyDraftLeavesNothing() = runBlocking {
        val photo = byteArrayOf(9, 8)
        field.saveDraft(5, Visit(task = 5, note = "نص", item = 3, itemName = "بطارية", qty = "2"))
        field.saveDraftPhoto(5, photo)
        val (v, p) = field.draft(5)!!
        assertEquals("نص", v.note)
        assertEquals("2", v.qty)
        assertTrue(v.photo)
        assertArrayEquals(photo, p)

        field.saveDraft(5, Visit(task = 5))
        field.saveDraftPhoto(5, null)
        assertNull(field.draft(5))
        // صورة بلا نص مسودة أيضاً
        field.saveDraftPhoto(5, photo)
        assertTrue(field.draft(5)!!.first.photo)
    }

    @Test
    fun brokenFilesAreIgnored() = runBlocking {
        val store = FieldStore(File(folder.root, a))
        field.add(visit(1), null)
        val queue = File(folder.root, "$a/visits")
        File(queue, "f".repeat(32) + ".json").writeText("{\"receipt\":")
        val orphan = File(queue, "e".repeat(32) + ".jpg").apply { writeBytes(byteArrayOf(1)); setLastModified(1) }
        File(folder.root, "$a/tasks.json").writeText("<html>")
        assertEquals(1, store.visits().size)
        assertNull(store.tasks())
        store.tidy(10_000_000)
        assertFalse(orphan.exists())
        assertEquals(1, store.visits().size)
    }

    @Test
    fun accountFoldersAreDistinct() {
        assertEquals(32, a.length)
        assertEquals(a, FieldWork.owner("https://MADIX.org/", "galaxy", 7))
        assertEquals(4, setOf(a, b, FieldWork.owner("https://madix.org", null, 7), FieldWork.owner("https://other.org", "galaxy", 7)).size)
    }
}
