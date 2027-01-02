package com.madixnexus.desktop.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** قراءة بيانات الشاشات: لا تظهر قيمة قديمة بعد إجراء، ولا يضيع مكان المستخدم في القائمة */
@OptIn(ExperimentalCoroutinesApi::class)
class LoaderTest {

    @Before
    fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun reset() = Dispatchers.resetMain()

    /** خادم يجيب حين يُطلب منه: كل قراءة تنتظر جوابها */
    private class Server<T> {
        val asked = ArrayList<CompletableDeferred<T>>()
        suspend fun read(): T = CompletableDeferred<T>().also { asked += it }.await()
    }

    private fun loader(server: Server<String>) = Loader(emptyMap()) { server.read() }

    @Test
    fun aRefreshAfterAnActionReplacesTheReadThatStartedBeforeIt() {
        val server = Server<String>()
        val vm = loader(server)
        server.asked[0].complete("قبل")
        vm.tick()
        vm.refresh(silent = true)
        assertEquals(3, server.asked.size)
        assertTrue(server.asked[1].isActive)
        server.asked[2].complete("بعد")
        assertEquals("بعد", vm.state.value.data)
        // الجواب المتأخر للقراءة الملغاة لا يعيد القيمة القديمة
        server.asked[1].complete("قبل")
        assertEquals("بعد", vm.state.value.data)
    }

    @Test
    fun thePeriodicRefreshNeverCutsARunningRead() {
        val server = Server<String>()
        val vm = loader(server)
        repeat(3) { vm.tick() }
        assertEquals(1, server.asked.size)
        server.asked[0].complete("أ")
        vm.tick()
        assertEquals(2, server.asked.size)
    }

    @Test
    fun aFormIsRefilledEvenWhenTheServerReturnsTheSameValues() {
        val server = Server<String>()
        val vm = loader(server)
        server.asked[0].complete("أ")
        val filled = ArrayList<String>()
        vm.refresh(silent = true) { filled += it }
        server.asked[1].complete("أ")
        assertEquals(listOf("أ"), filled)
        // ولا يُعاد ملؤه بالتحديث التالي، فلا يضيع ما يكتبه المستخدم
        vm.tick()
        server.asked[2].complete("ب")
        assertEquals(listOf("أ"), filled)
    }

    @Test
    fun aFormWaitsForTheReadThatSucceeds() {
        val server = Server<String>()
        val vm = loader(server)
        server.asked[0].complete("أ")
        val filled = ArrayList<String>()
        vm.refresh(silent = true) { filled += it }
        server.asked[1].completeExceptionally(IllegalStateException("انقطع"))
        assertNull(vm.state.value.error)
        vm.refresh(silent = true)
        vm.refresh(silent = true)
        server.asked[3].complete("ب")
        assertEquals(listOf("ب"), filled)
    }

    @Test
    fun aFailureIsShownOnlyToAUserWhoIsWaiting() {
        val server = Server<String>()
        val vm = loader(server)
        server.asked[0].complete("أ")
        vm.tick()
        server.asked[1].completeExceptionally(IllegalStateException("انقطع"))
        assertNull(vm.state.value.error)
        // سحب للتحديث حلّ محله تحديث صامت: المؤشر يختفي والخطأ يظهر
        vm.refresh()
        assertTrue(vm.state.value.loading)
        vm.refresh(silent = true)
        server.asked[3].completeExceptionally(IllegalStateException("انقطع"))
        assertFalse(vm.state.value.loading)
        assertEquals("انقطع", vm.state.value.error)
        assertEquals("أ", vm.state.value.data)
        vm.tick()
        server.asked[4].complete("ب")
        assertEquals(Load("ب", loading = false), vm.state.value)
    }

    /** قائمة [total] عنصراً في صفحات من عنصرين، وكل صفحة مطلوبة تُسجَّل */
    private class Rows(var total: Int) {
        val pages = ArrayList<Int>()
        fun page(n: Int): PageResult<Int> {
            pages += n
            val rows = (1..total).toList().drop((n - 1) * 2).take(2)
            return PageResult(rows, hasMore = n * 2 < total, total = total, extra = "صفحة $n")
        }
    }

    @Test
    fun returningToAListKeepsEveryPageTheUserReached() {
        val rows = Rows(7)
        val vm = Pager(emptyMap()) { page, _ -> rows.page(page) }
        vm.more()
        vm.more()
        assertEquals(listOf(1, 2, 3, 4, 5, 6), vm.state.value.items)
        rows.pages.clear()
        vm.refresh(silent = true)
        assertEquals(listOf(1, 2, 3), rows.pages)
        vm.state.value.let {
            assertEquals(listOf(1, 2, 3, 4, 5, 6), it.items)
            assertEquals(3, it.page)
            assertTrue(it.hasMore && !it.loading)
        }
        vm.more()
        assertEquals((1..7).toList(), vm.state.value.items)
        assertFalse(vm.state.value.hasMore)
        // حُذفت عناصر: تقف القراءة عند آخر صفحة موجودة
        rows.total = 3
        rows.pages.clear()
        vm.refresh(silent = true)
        assertEquals(listOf(1, 2), rows.pages)
        assertEquals(listOf(1, 2, 3), vm.state.value.items)
        assertEquals(2, vm.state.value.page)
        // السحب للتحديث يبدأ من الأولى
        vm.refresh()
        assertEquals(listOf(1, 2), vm.state.value.items)
        assertNotNull(vm.state.value.extra)
    }

    @Test
    fun thePeriodicRefreshLeavesTheNextPageAlone() {
        val server = Server<PageResult<Int>>()
        val vm = Pager(emptyMap()) { _, _ -> server.read() }
        server.asked[0].complete(PageResult(listOf(1, 2), hasMore = true, total = 4))
        vm.more()
        vm.tick()
        assertEquals(2, server.asked.size)
        server.asked[1].complete(PageResult(listOf(3, 4), hasMore = false, total = 4))
        assertEquals(listOf(1, 2, 3, 4), vm.state.value.items)
    }

    @Test
    fun aPageOpensOnWhatItLastShowed() {
        val memory = Memory()
        val server = Server<String>()
        fun open(params: Params = emptyMap()) = Loader(params, memory.Slot("page")) { server.read() }
        assertNull(open().state.value.data)
        server.asked[0].complete("أ")
        // تُفتح ثانية: ما عُرض آخر مرة يظهر في الحال بلا مؤشر تحميل، ثم يلحقه الجديد
        val vm = open()
        assertEquals(Load("أ", loading = false), vm.state.value)
        server.asked[1].complete("ب")
        assertEquals("ب", vm.state.value.data)
        // لكل معاملات ما يخصها
        assertNull(open(mapOf("days" to 7)).state.value.data)
        // تعذّرت القراءة: يبقى ما حُفظ ويُقال إنه لم يتحدث
        val late = open()
        server.asked[3].completeExceptionally(IllegalStateException("انقطع"))
        assertEquals(Load("ب", loading = false, error = "انقطع"), late.state.value)
        // بعد إجراء أو خروج لا يبقى شيء
        memory.clear()
        assertEquals(Load<String>(), open().state.value)
    }

    @Test
    fun aListOpensOnItsFirstPage() {
        val memory = Memory()
        val rows = Rows(5)
        fun open() = Pager(emptyMap(), memory.Slot("list")) { page, _ -> rows.page(page) }
        open().more()
        rows.pages.clear()
        rows.total = 1
        val server = Server<PageResult<Int>>()
        val vm = Pager(emptyMap(), memory.Slot("list")) { _, _ -> server.read() }
        vm.state.value.let {
            assertEquals(listOf(1, 2), it.items)
            assertEquals("صفحة 1", it.extra)
            assertFalse(it.initial || it.refreshing)
        }
        server.asked[0].complete(PageResult(listOf(1), hasMore = false, total = 1))
        assertEquals(listOf(1), vm.state.value.items)
        // المصفّى لا يحلّ محل القائمة كلها
        vm.filter("state", "x")
        server.asked[1].complete(PageResult(listOf(9), hasMore = false, total = 1))
        assertEquals(listOf(1), open().let { rows.pages.clear(); memory.Slot<PageResult<Int>>("list").take(emptyMap())!!.items })
    }

    @Test
    fun whatArrivesWhileThePageMovesWaitsForItToSettle() {
        val pages = MutableStateFlow<List<Int>>(listOf(1, 2))
        Calm.watch(pages)
        try {
            val server = Server<String>()
            val vm = loader(server)
            server.asked[0].complete("أ")
            assertNull(vm.state.value.data)
            pages.value = listOf(2)
            assertEquals("أ", vm.state.value.data)
        } finally {
            Calm.forget(pages)
        }
    }
}
