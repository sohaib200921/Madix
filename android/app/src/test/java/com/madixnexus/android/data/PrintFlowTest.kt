package com.madixnexus.android.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.CardPainter
import com.madixnexus.android.core.CardSheet
import com.madixnexus.android.core.long
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.store.PlainVault
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * طباعة الكروت من التطبيق مقابل الخادم المحلي (dev/local-server.sh): القوالب والمصادر كما في صفحة الطباعة،
 * وحفظ القالب ونسخه وحذفه، ورسم الصفحات. يُتخطّى إن لم يكن الخادم يعمل.
 * لا يعلّم كروتاً كمطبوعة، والقوالب والدفعة المؤقتة التي ينشئها يحذفها في آخره.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrintFlowTest {

    private lateinit var app: AppContainer
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(context, PlainVault())
        runBlocking { LocalServer.signIn(app) }
    }

    private suspend fun failure(block: suspend () -> Unit): ApiException =
        runCatching { block() }.exceptionOrNull() as? ApiException ?: error("كان متوقعاً أن يرفض الخادم الطلب")

    @Test
    fun printPageCarriesTemplatesSourcesAndFields() = runBlocking<Unit> {
        val i = app.repo.print()
        assertTrue(i.can.print && i.can.templates)
        assertTrue(i.templates.isNotEmpty())
        assertEquals(1, i.templates.count { it.isDefault })
        assertTrue(i.templates.all { it.cols in 1..20 && it.rows in 1..40 && it.cardWidth >= 1 && it.cardHeight >= 1 })
        assertTrue(i.templates.first { it.isDefault }.design.elements.isNotEmpty())
        assertTrue(i.papers.any { it.key == "A4" && it.width == 210.0 && it.height == 297.0 })
        assertTrue(i.papers.any { it.key == "custom" })
        assertTrue(i.fields.any { it.key == "username" } && i.fields.any { it.key == "price" })
        assertTrue(i.sample["username"]?.isNotBlank() == true)
        assertTrue(i.sample.keys.containsAll(i.fields.map { it.key }))
        assertTrue(i.batches.isNotEmpty() && i.batches.all { it.unprinted in 0..it.cards })
        assertTrue(i.categories.isNotEmpty())
        assertEquals(5000, i.max)
        // روابط الصور كاملة لكل صورة في التصاميم
        assertTrue(i.images.values.all { it.startsWith("http") })
    }

    @Test
    fun cardsFromEverySource() = runBlocking<Unit> {
        val i = app.repo.print()
        val b = i.batches.first { it.cards in 3..5000 }
        val batch = app.repo.printCards(PrintSource.Batch(b.id, unprinted = false))
        assertEquals(b.cards, batch.cards.size)
        assertEquals(batch.ids.size, batch.cards.size)
        assertEquals(batch.ids.sorted(), batch.ids)
        assertTrue(batch.cards.all { it["username"]?.isNotBlank() == true && it["serial"]?.length == 6 && it.containsKey("price") })
        assertTrue(batch.cards.all { c -> c.keys.containsAll(i.fields.map { it.key }) })
        if (b.unprinted < b.cards) {
            val fresh = runCatching { app.repo.printCards(PrintSource.Batch(b.id, unprinted = true)).ids }.getOrDefault(emptyList())
            assertEquals(b.unprinted, fresh.size)
        }

        val three = batch.ids.take(3)
        assertEquals(three, app.repo.printCards(PrintSource.Ids(three)).ids)
        assertEquals(three, app.repo.printCards(PrintSource.Range(three.first(), three.last())).ids.filter { it in three })

        val k = i.categories.first { it.unprinted > 0 }
        val two = app.repo.printCards(PrintSource.Category(k.id, 2, unprinted = true))
        assertEquals(2, two.ids.size)

        val none = failure { app.repo.printCards(PrintSource.Ids(listOf(999_999_999))) }
        assertEquals(422, none.status)
        assertEquals("لا توجد كروت ضمن التحديد.", none.message)
        assertEquals(422, failure { app.repo.printCards(PrintSource.Range(10, 5)) }.status)
    }

    @Test
    fun manyIdsAreRequestedInChunks() = runBlocking<Unit> {
        // الأرقام الكثيرة تُطلب على دفعات (250 في كل طلب) وتعود كلها مرة واحدة.
        // دفعة مؤقتة بعدد يتجاوز الدفعة الواحدة، دون رفعها لأجهزة MikroTik، تُحذف في آخره
        val made = app.repo.generate(
            mapOf(
                "category_id" to app.repo.categories().items.first().id, "quantity" to 320, "username_length" to 10,
                "charset" to "digits", "password_mode" to "same", "password_length" to 4, "with_short" to false,
                "router_mode" to "all", "push_now" to false, "batch_name" to "دفعة اختبار الطباعة", "notes" to null,
            ),
        )
        val id = made.newId ?: error("لا رقم للدفعة الجديدة")
        try {
            val pool = app.repo.printCards(PrintSource.Batch(id, unprinted = false)).ids
            assertEquals(320, pool.size)
            val many = app.repo.printCards(PrintSource.Ids(pool + pool.take(40)))
            assertEquals(pool.sorted(), many.ids.sorted())
            assertEquals(pool.size, many.cards.size)
            assertEquals(pool.size, many.cards.map { it["username"] }.toSet().size)
        } finally {
            app.repo.batchDelete(id, force = true)
        }
    }

    @Test
    fun templateIsSavedCopiedAndDeleted() = runBlocking<Unit> {
        val name = "اختبار التطبيق ${System.currentTimeMillis() % 100000}"
        val design = CardDesign(
            CardStyle(bg = "#fdf6e3", border = true, borderColor = "#2453d6", radius = 3.0, cutMarks = true),
            listOf(
                CardElement(id = "e1", type = "rect", x = 0.0, y = 70.0, w = 100.0, h = 30.0, bg = "#0f172a", radius = 1.5),
                CardElement(id = "e2", type = "text", text = "{network}", x = 4.0, y = 4.0, w = 60.0, size = 8.0, weight = 700, color = "#0f172a", align = "right"),
                CardElement(id = "e3", type = "text", text = "{username}", x = 4.0, y = 34.0, w = 62.0, size = 12.0, weight = 600, font = "mono", ls = 1.5, bg = "#e2e8f0", radius = 1.0),
                CardElement(id = "e4", type = "text", text = "{price} · {validity}", x = 4.0, y = 76.0, w = 92.0, size = 6.5, weight = 500, color = "#ffffff", align = "left", fit = false),
                CardElement(id = "e5", type = "qr", data = "{username}", x = 72.0, y = 6.0, w = 24.0, color = "#0f172a"),
                CardElement(id = "e6", type = "logo", x = 4.0, y = 18.0, w = 12.0),
                CardElement(id = "e7", type = "image", x = 40.0, y = 18.0, w = 10.0),
            ),
        )
        val t = PrintTemplate(name = name, paper = "A4", cols = 3, rows = 8, marginTop = 10.0, marginRight = 9.0, marginBottom = 10.0, marginLeft = 9.0, gapX = 3.0, gapY = 2.5, design = design)
        val saved = app.repo.templateSave(t)
        assertEquals("تم حفظ القالب.", saved.message)
        val id = requireNotNull(saved.raw.long("id"))

        val back = app.repo.print().templates.first { it.id == id }
        assertEquals(name, back.name)
        assertEquals(design, back.design)
        assertEquals(t.cardWidth, back.cardWidth, 1e-9)
        assertEquals(t.cardHeight, back.cardHeight, 1e-9)
        assertFalse(back.isDefault)
        assertNull(back.categoryId)

        // الاتجاه الأفقي يبدّل مقاس الورق القياسي، والمخصص يبقى بمقاسه
        app.repo.templateSave(back.copy(paperWidth = 297.0, paperHeight = 210.0))
        app.repo.print().templates.first { it.id == id }.let {
            assertEquals(297.0, it.paperWidth, 1e-9)
            assertEquals(210.0, it.paperHeight, 1e-9)
        }
        val k = app.repo.print().categories.first()
        app.repo.templateSave(back.copy(paper = "custom", paperWidth = 100.0, paperHeight = 150.0, cols = 2, rows = 5, categoryId = k.id))
        app.repo.print().templates.first { it.id == id }.let {
            assertEquals("custom", it.paper)
            assertEquals(100.0, it.paperWidth, 1e-9)
            assertEquals(150.0, it.paperHeight, 1e-9)
            assertEquals(k.id, it.categoryId)
            assertEquals(k.name, it.categoryName)
        }

        assertEquals("أدخل اسماً للقالب (حتى 100 حرف).", failure { app.repo.templateSave(t.copy(id = id, name = "  ")) }.message)
        assertTrue(failure { app.repo.templateSave(t.copy(id = id, cols = 20)) }.message.startsWith("مقاس الكرت الناتج صغير جداً"))

        val copy = app.repo.templateDuplicate(id)
        val copyId = requireNotNull(copy.newId)
        app.repo.print().templates.first { it.id == copyId }.let {
            assertEquals("$name (نسخة)", it.name)
            assertFalse(it.isDefault)
            assertEquals(design, it.design)
        }

        val gone = app.repo.templateDelete(copyId)
        assertNotNull(gone.undo)
        app.repo.templateDelete(id)
        assertTrue(app.repo.print().templates.none { it.id == id || it.id == copyId })
    }

    /**
     * صفحة أولى بكل قالب لكروت أول دفعة، صورةً وملف PDF في build/shots/print (لمقارنتها بصفحة الطباعة في الموقع).
     * مع أرقام الكروت والقوالب في job.json.
     */
    @Test
    fun pagesRenderForEveryTemplate() = runBlocking<Unit> {
        val i = app.repo.print()
        val images: Map<String, Bitmap> = i.images.mapNotNull { (path, url) -> app.repo.image(url)?.let { CardSheet.decode(it) }?.let { path to it } }.toMap()
        assertEquals(i.images.keys, images.keys)
        val b = i.batches.first { it.cards >= 8 }
        val job = app.repo.printCards(PrintSource.Batch(b.id, unprinted = false))
        val out = File("build/shots/print").apply { mkdirs() }
        val painter = CardPainter(context, images, i.logo)
        // ملفات PDF تحتاج أندرويد نفسه (لا يحاكيها Robolectric)، فتُكتب حيث تعمل
        val pdf = runCatching { PdfDocument().apply { finishPage(startPage(PdfDocument.PageInfo.Builder(10, 10, 1).create())); close() } }.isSuccess
        for (t in i.templates) {
            val cards = job.cards.take(t.perPage)
            val page = CardSheet.pageBitmap(painter, t, cards, (t.paperWidth / 25.4 * 192).toInt())
            File(out, "${t.id}.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (pdf) {
                val bytes = ByteArrayOutputStream().also { CardSheet.pdf(painter, t, job.cards, it) }.toByteArray()
                assertEquals("%PDF", String(bytes, 0, 4))
                File(out, "${t.id}.pdf").writeBytes(bytes)
            }
        }
        File(out, "job.json").writeText(
            """{"ids":[${job.ids.joinToString(",")}],"templates":[${i.templates.joinToString(",") { "{\"id\":${it.id},\"per\":${it.perPage}}" }}]}""",
        )
    }
}
