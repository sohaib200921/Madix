package com.madixnexus.desktop.data

import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.LocalServer
import com.madixnexus.desktop.TestContext
import com.madixnexus.desktop.core.net.ApiException
import com.madixnexus.desktop.core.net.Download
import com.madixnexus.desktop.core.store.PlainVault
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * صفحة الدفعة، والطباعة والبيع والتصدير من التحديد، مقابل الخادم المحلي (dev/local-server.sh).
 * يولّد دفعة اختبار صغيرة دون رفعها لأجهزة MikroTik، ثم يعدّلها ويربطها بالأجهزة ويطبعها بالفلاتر ويصدّرها،
 * ويبيع كروتها من التحديد ثم يلغي البيع، ويحذفها في آخره. لا يمسّ أي بيانات أخرى، ويُتخطّى إن لم يكن الخادم يعمل.
 */
class BatchFlowTest {

    private lateinit var app: AppContainer
    private val context get() = TestContext.app

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(context, PlainVault())
        runBlocking { LocalServer.signIn(app) }
    }

    private suspend fun failure(block: suspend () -> Unit): ApiException =
        runCatching { block() }.exceptionOrNull() as? ApiException ?: error("كان متوقعاً أن يرفض الخادم الطلب")

    /** أسطر البيانات في ملف CSV بعد سطر العناوين */
    private fun rows(d: Download): List<String> {
        assertTrue(d.name, d.name.endsWith(".csv"))
        return d.bytes.toString(Charsets.UTF_8).lines().filter { it.isNotBlank() }.drop(1)
    }

    @Test
    fun batchPagePrintSellExportAndDelete() = runBlocking<Unit> {
        val category = app.repo.categories().items.first { it.price > 0 }
        val made = app.repo.generate(
            mapOf(
                "category_id" to category.id, "quantity" to 6, "username_length" to 9, "charset" to "digits",
                "password_mode" to "same", "password_length" to 4, "with_short" to false,
                "router_mode" to "all", "push_now" to false, "batch_name" to "دفعة اختبار التطبيق", "notes" to null,
            ),
        )
        // كالموقع: التوليد يحوّل إلى صفحة الدفعة الجديدة
        assertTrue(made.redirect.orEmpty(), made.redirect.orEmpty().contains("/batches/"))
        val id = made.newId ?: error("لا رقم للدفعة الجديدة")
        var deleted = false
        try {
            // الصفحة: الأرقام وأول الكروت والصلاحيات
            val d = app.repo.batch(id)
            val info = d.batch ?: error("لا بيانات للدفعة")
            assertEquals("دفعة اختبار التطبيق", info.name)
            assertEquals(category.id, info.categoryId)
            assertEquals(6, d.stats.total)
            assertEquals(6, d.stats.available)
            assertEquals(0, d.locked)
            assertEquals(6, d.sample.size)
            assertTrue(d.sample.all { it.same && it.username.length == 9 && it.password == it.username })
            assertTrue(d.can.manage && d.can.delete && d.can.export && d.can.print && d.can.sell)
            assertTrue(d.linked.isEmpty())

            // الاسم والملاحظات
            app.repo.batchSave(id, "دفعة اختبار التطبيق — معدّلة", "ملاحظة اختبار")
            app.repo.batch(id).batch!!.let {
                assertEquals("دفعة اختبار التطبيق — معدّلة", it.name)
                assertEquals("ملاحظة اختبار", it.notes)
            }

            // الأجهزة: جهاز محدد ثم كل الأجهزة، دون رفع
            val router = d.routers.firstOrNull { d.categoryRouters.isEmpty() || it.id in d.categoryRouters }
            if (router != null) {
                app.repo.batchRouters(id, listOf(router.id), pushNow = false)
                assertEquals(listOf(router.id), app.repo.batch(id).linked)
            }
            app.repo.batchRouters(id, emptyList(), pushNow = false)
            assertTrue(app.repo.batch(id).linked.isEmpty())

            // الطباعة بفلاتر قائمة الكروت: كروت الدفعة كلها مرتبة
            val printed = app.repo.printCards(PrintSource.Filter(mapOf("batch" to "$id")))
            assertEquals(6, printed.cards.size)
            assertEquals(d.sample.map { it.id }.sorted(), printed.ids)

            // التصدير: القائمة بفلاترها، والمحدد بأرقامه أو بكل نتائج البحث (طلب POST)
            assertEquals(6, rows(app.repo.download("cards/export", mapOf("batch" to id, "format" to "csv"))).size)
            val three = d.sample.take(3).map { it.id }
            assertEquals(3, rows(app.repo.download("cards/bulk", body = mapOf("action" to "export", "ids" to three, "format" to "csv"))).size)
            val all = mapOf("all_matching" to true, "batch" to "$id")
            assertEquals(6, rows(app.repo.download("cards/bulk", body = all + mapOf("action" to "export", "format" to "csv"))).size)
            val xlsx = app.repo.download("cards/bulk", body = all + ("action" to "export"))
            assertTrue(xlsx.name.endsWith(".xlsx"))
            assertEquals("PK", String(xlsx.bytes, 0, 2, Charsets.US_ASCII))

            // البيع من التحديد: باقة واحدة بسعرها، والكمية عدد الكروت المتاحة فيها
            val two = app.repo.saleSelection(mapOf("ids" to three.take(2)))
            assertEquals(2, two.count)
            val selection = app.repo.saleSelection(all)
            assertEquals(6, selection.count)
            val group = selection.groups.single()
            assertEquals(category.id, group.categoryId)
            assertEquals(6, group.n)
            assertEquals(category.price, group.price, 0.001)
            val sold = app.repo.saleCreate(
                mapOf(
                    "type" to "direct", "customer_name" to "زبون اختبار", "source" to "selection", "category_id" to group.categoryId,
                    "unit_price" to group.price.toString(), "discount" to "0", "notes" to "",
                ) + all,
            )
            val saleId = sold.newId ?: error("لا رقم لعملية البيع")
            val sale = app.repo.sale(saleId)
            assertEquals(6, sale.sale.quantity)
            assertEquals(group.price * 6, sale.sale.total, 0.001)
            assertEquals(d.sample.map { it.id }.sorted(), sale.cards.map { it.id }.sorted())
            assertEquals(6, app.repo.batch(id).let { it.stats.sold })
            // كروت العملية: طباعتها وتصديرها
            assertEquals(6, app.repo.printCards(PrintSource.Sale(saleId)).cards.size)
            assertEquals(6, rows(app.repo.download("sales/$saleId/export", mapOf("format" to "csv"))).size)
            // كروت مباعة: الحذف يحتاج تأكيداً قسرياً
            assertEquals(6, app.repo.batch(id).locked)
            val refused = failure { app.repo.batchDelete(id, force = false) }
            assertTrue(refused.message, refused.message.contains("مستخدم أو مباع"))
            // إلغاء البيع يعيدها متاحة
            app.repo.saleCancel(saleId)
            app.repo.batch(id).let {
                assertEquals(6, it.stats.available)
                assertEquals(0, it.locked)
            }

            // الحذف
            val gone = app.repo.batchDelete(id, force = false)
            assertTrue(gone.redirect.orEmpty().endsWith("/batches") || gone.jobId != null)
            deleted = true
            assertEquals(404, failure { app.repo.batch(id) }.status)
        } finally {
            if (!deleted) {
                val _ = runCatching { app.repo.batchDelete(id, force = true) }
            }
        }
    }

    @Test
    fun subscribersExportMatchesTheList() = runBlocking<Unit> {
        // اختبارات أخرى تضيف مشتركين وتحذفهم في الوقت نفسه: تُقارَن لحظة لم يتغيّر فيها عددهم
        suspend fun total() = app.repo.subscribers(1, emptyMap()).total
        var same = false
        repeat(20) {
            if (same) return@repeat
            val before = total()
            val all = rows(app.repo.download("subscribers/export", mapOf("format" to "csv")))
            if (total() == before) { assertEquals(before, all.size); same = true }
        }
        assertTrue(same)
        val xlsx = app.repo.download("subscribers/export")
        assertEquals("PK", String(xlsx.bytes, 0, 2, Charsets.US_ASCII))
    }
}
