package com.madixnexus.android.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.field.FieldWork
import com.madixnexus.android.core.field.Visit
import com.madixnexus.android.core.net.ApiClient
import com.madixnexus.android.core.net.OfflineException
import com.madixnexus.android.core.store.PlainVault
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

/**
 * الزيارة الميدانية مقابل الخادم المحلي (dev/local-server.sh): تُسجّل بلا اتصال، وتصل مرة واحدة بصورتها وقطعتها
 * حين يعود، وما يرفضه الخادم يبقى على الجهاز بسببه. لكل اختبار مهمة ينشئها، وحذفها في آخره يعيد القطعة إلى المخزون.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FieldFlowTest {
    @get:Rule val folder = TemporaryFolder()

    private val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
    private lateinit var app: AppContainer
    private lateinit var field: FieldWork
    private var task = 0L
    private var online = true
    private var posts = 0

    @Before
    fun open() = runBlocking {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        LocalServer.signIn(app)
        assumeTrue("الخادم المحلي أقدم من 2.9.0", app.session.current.has("field"))
        task = app.repo.taskSave(
            null, mapOf("title" to "مهمة اختبار الزيارات", "type" to "repair", "priority" to "normal", "assignee_id" to app.session.current.user!!.id, "location" to "المختبر"),
        ).newId!!
        field = FieldWork(
            folder.root, scope,
            fetch = { reach { app.repo.fieldTasks() } },
            send = { v, p -> reach { posts++; app.repo.fieldVisit(v, p) } },
            io = Dispatchers.Unconfined,
        )
        field.open("owner")
        field.refresh()
    }

    @After
    fun clean() = runBlocking<Unit> {
        scope.coroutineContext[Job]!!.cancel()
        if (task > 0) app.repo.taskDelete(task)
    }

    private suspend fun <T> reach(block: suspend () -> T): T = if (online) block() else throw OfflineException()

    private fun visit(note: String = "", item: StockItem? = null, qty: String = "", photo: Boolean = false) = Visit(
        ApiClient.idempotencyKey(), task, "مهمة اختبار الزيارات", field.state.value.tasks!!.actor, note,
        item?.id ?: 0, item?.name.orEmpty(), item?.unit.orEmpty(), qty, photo, System.currentTimeMillis(),
    )

    private fun jpeg(): ByteArray = ByteArrayOutputStream().also {
        createBitmap(320, 240).apply { eraseColor(0xFF2456E6.toInt()) }.compress(Bitmap.CompressFormat.JPEG, 80, it)
    }.toByteArray()

    private suspend fun stock(id: Long): Double = app.repo.fieldTasks().items.first { it.id == id }.quantity

    @Test
    fun visitSavedOfflineArrivesOnceWithPhotoAndPart() = runBlocking<Unit> {
        val mine = field.state.value.tasks!!.tasks.first { it.id == task }
        assertTrue(mine.mine)
        assertEquals("المختبر", mine.location)
        val item = field.state.value.tasks!!.items.first { it.quantity >= 2 }
        val before = stock(item.id)

        online = false
        val v = visit("استُبدلت القطعة، والخدمة عادت.", item, "1", photo = true)
        field.add(v, jpeg())
        val waiting = field.sync()
        assertTrue(waiting.offline)
        assertEquals(1, waiting.waiting)
        assertEquals(0, posts)
        // المهام المحفوظة تبقى معروضة بلا اتصال
        field.refresh()
        assertTrue(field.state.value.offline)
        assertNotNull(field.state.value.tasks!!.tasks.firstOrNull { it.id == task })

        online = true
        val r = field.sync()
        assertEquals(1, r.sent)
        assertNull(r.reason)
        assertTrue(field.state.value.visits.isEmpty())
        assertEquals(1, posts)

        // الرد ضاع في الطريق فأُعيد الإرسال: الخادم يعرف الزيارة برقمها ولا يصرف القطعة مرتين
        app.repo.fieldVisit(v, jpeg())
        val d = app.repo.task(task)
        val report = d.reports.single()
        assertEquals("استُبدلت القطعة، والخدمة عادت.", report.note)
        assertEquals(item.name, report.item)
        assertEquals(1.0, report.qty, 0.001)
        assertTrue(report.photo)
        assertEquals(1, d.parts.size)
        assertEquals(before - 1, stock(item.id), 0.001)
        val photo = app.repo.fieldPhoto(task, report.id).bytes
        assertEquals(320, BitmapFactory.decodeByteArray(photo, 0, photo.size).width)
    }

    @Test
    fun refusedVisitStaysWithTheServersReason() = runBlocking<Unit> {
        val item = field.state.value.tasks!!.items.first()
        field.add(visit(item = item, qty = "9999999"), null)
        field.add(visit("ملاحظة تصل رغم رفض التي قبلها"), null)
        val r = field.sync()
        assertEquals(1, r.sent)
        assertEquals(1, r.refused)
        assertTrue(r.reason!!.isNotBlank())
        val left = field.state.value.visits.single()
        assertEquals(r.reason, left.refused)
        assertEquals(listOf("ملاحظة تصل رغم رفض التي قبلها"), app.repo.task(task).reports.map { it.note })
        // المرفوضة لا يُعاد إرسالها وحدها
        val before = posts
        field.retry()
        assertEquals(before, posts)
    }

    @Test
    fun closedTaskLeavesTheListAndRefusesVisits() = runBlocking<Unit> {
        val late = visit("بعد الإغلاق")
        app.repo.taskStatus(task, "done", "تم")
        field.refresh()
        assertNull(field.state.value.tasks!!.tasks.firstOrNull { it.id == task })
        field.add(late, null)
        val r = field.sync()
        assertEquals(1, r.refused)
        assertTrue(app.repo.task(task).reports.isEmpty())
    }
}
