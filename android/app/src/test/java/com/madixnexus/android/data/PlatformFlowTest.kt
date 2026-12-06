package com.madixnexus.android.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.Upload
import com.madixnexus.android.core.store.PlainVault
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * ميزات المنصة من التطبيق مقابل الخادم المحلي (dev/local-server.sh): حالة الاشتراك وشريطه والإعلانات،
 * ورسائل المشتركين، والدعم، والاشتراك بباقاته وطلباته وفواتيره. يُتخطّى إن لم يكن الخادم يعمل.
 * لا يغيّر شيئاً في البيانات: يفتح ما قُرئ سابقاً فقط، ويجرّب التحقق دون حفظ.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class PlatformFlowTest {

    private lateinit var app: AppContainer

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
        assumeTrue("الخادم المحلي ليس على المنصة", app.session.current.has("billing"))
    }

    private suspend fun failure(block: suspend () -> Unit): ApiException =
        runCatching { block() }.exceptionOrNull() as? ApiException ?: error("كان متوقعاً أن يرفض الخادم الطلب")

    @Test
    fun statusCarriesBarAnnouncementsAndBadges() = runBlocking<Unit> {
        val s = app.repo.platformStatus()
        assertTrue(s.phase in setOf("ok", "grace", "readonly"))
        assertTrue(s.bar == null || s.bar in setOf("readonly", "grace", "trial", "expiring"))
        assertTrue(s.announcements.isNotEmpty())
        assertTrue(s.announcements.all { it.id > 0 && it.title.isNotBlank() })
        assertTrue(s.inboxWaiting >= 0 && s.supportUnread >= 0)
        assertTrue(app.session.current.has("support") && app.session.current.has("inbox"))
    }

    @Test
    fun inboxListsChatsAndOpensOne() = runBlocking<Unit> {
        val page = app.repo.inbox(1, "all")
        assertEquals("all", page.filter)
        assertTrue(page.items.isNotEmpty())
        assertTrue(page.waiting >= page.items.count { it.mine })
        val row = page.items.firstOrNull { it.unread == 0 } ?: page.items.first()
        val d = app.repo.chat(row.id)
        assertEquals(row.id, d.chat.id)
        assertTrue(d.chat.channelLabel.isNotBlank())
        assertTrue(d.messages.isNotEmpty())
        // الوقت كما هو في قاعدة البيانات كي يُقرأ ويُجمع بالأيام
        assertTrue(d.messages.all { Fmt.parse(it.at) != null })
        assertTrue(d.messages.all { it.role in setOf("user", "bot", "staff", "note") })
        val poll = app.repo.chatPoll(row.id, d.messages.maxOf { it.id })
        assertTrue(poll.messages.isEmpty())
        assertEquals(d.chat.status, poll.status)
        assertEquals(404, failure { app.repo.chat(999_999) }.status)
    }

    @Test
    fun supportTicketsAndValidation() = runBlocking<Unit> {
        val d = app.repo.tickets()
        assertTrue(d.items.isNotEmpty())
        assertTrue(d.categories.map { it.key }.containsAll(listOf("general", "billing", "technical")))
        val read = d.items.first { !it.unread }
        val t = app.repo.ticket(read.id)
        assertEquals(read.subject, t.ticket.subject)
        assertTrue(t.messages.any { it.mine } && t.messages.any { !it.mine })
        assertTrue(t.messages.filter { !it.mine }.all { it.sender == "الدعم" })
        val e = failure { app.repo.ticketOpen("", "general", "") }
        assertEquals(422, e.status)
        assertNotNull(e.errors["subject"])
        assertNotNull(e.errors["body"])
        assertEquals(d.items.size, app.repo.tickets().items.size)
        assertEquals(404, failure { app.repo.ticket(999_999) }.status)
    }

    @Test
    fun billingPlansRequestsAndInvoices() = runBlocking<Unit> {
        val b = app.repo.billing()
        assertTrue(b.account.name.isNotBlank())
        assertTrue(b.plans.isNotEmpty())
        assertTrue(b.plans.count { it.current } <= 1)
        assertTrue(b.plans.all { it.price > 0 && it.monthsLabel.isNotBlank() && it.lines.isNotEmpty() })
        assertTrue(b.banks.all { it.number.isNotBlank() })
        assertEquals(b.requests.count { it.status == "pending" }, b.pending)
        assertTrue(b.payments.isNotEmpty())

        val p = b.payments.first()
        val inv = app.repo.invoice(p.id)
        assertEquals(p.invoiceNo, inv.invoice.no)
        assertEquals(p.amount, inv.invoice.amount, 0.001)
        assertTrue(inv.platform.name.isNotBlank())
        assertEquals(404, failure { app.repo.invoice(999_999) }.status)

        b.requests.firstOrNull { it.receipt == "image" }?.let { r ->
            val dl = app.repo.receipt(r.id)
            assertTrue(dl.mime.startsWith("image/"))
            assertTrue(dl.bytes.isNotEmpty())
        }
    }

    @Test
    fun transferAndEmailValidationStoreNothing() = runBlocking<Unit> {
        val before = app.repo.billing()
        val receipt = Upload("receipt", "receipt.png", "image/png", byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
        val e = failure { app.repo.billingSubmit(mapOf("plan_id" to before.plans.first().id, "periods" to 1, "amount" to "0"), receipt) }
        assertEquals(422, e.status)
        assertEquals("أدخل المبلغ المحوَّل.", e.errors["receipt"])
        val bad = failure { app.repo.billingEmail("ليس بريداً") }
        assertEquals(422, bad.status)
        assertNotNull(bad.errors["email"])
        val after = app.repo.billing()
        assertEquals(before.requests.size, after.requests.size)
        assertEquals(before.account.email, after.account.email)
    }
}
