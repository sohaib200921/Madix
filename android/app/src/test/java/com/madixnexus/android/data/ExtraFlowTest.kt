package com.madixnexus.android.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.ui.screens.sales.DistributorFormModel
import com.madixnexus.android.ui.screens.subs.rowErrors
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

/** ميزات 3.1.0 على الخادم المحلي (dev/local-server.sh): الاستيراد الذكي، وضبط الاستهلاك، وهدف الموزع، وترتيب الباقات */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class ExtraFlowTest {

    private lateinit var app: AppContainer

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
    }

    @Test
    fun pastedListBecomesSubscribers() = runBlocking<Unit> {
        assertTrue(app.session.current.has("smart_import"))
        val info = app.repo.importInfo()
        val plan = info.plans.first()
        val parsed = app.repo.importParse("مشترك اختبار 1 0590000071\nمشترك اختبار 2 0590000072", emptyList())
        assertTrue(parsed.rows.isNotEmpty())

        val rows = listOf(ImportRow(name = "مشترك اختبار أ", phone = "0590000071"), ImportRow(name = "", phone = "12"), ImportRow(name = "مشترك اختبار ب", plan = "لا وجود لها"))
        // صف بلا اسم، وصفوف بلا باقة ولا افتراضية: الأخطاء على صفوفها ولا يُحفظ شيء
        val e = runCatching { app.repo.importSave(rows, null, null) }.exceptionOrNull() as ApiException
        val wrong = rowErrors(e.body)
        assertTrue("$wrong", wrong[1]?.containsKey("name") == true && wrong[0]?.containsKey("plan") == true)

        val done = app.repo.importSave(rows.filter { it.name.isNotEmpty() }, plan.id, info.routers.firstOrNull()?.id)
        assertTrue(done.message.orEmpty().isNotBlank())
        val made = app.repo.subscribers(1, mapOf("q" to "مشترك اختبار")).items
        try {
            assertEquals(setOf("مشترك اختبار أ", "مشترك اختبار ب"), made.map { it.name }.toSet())
            assertTrue(made.all { it.plan == plan.name && it.username.isNotBlank() })
        } finally {
            made.forEach { app.repo.subscriberDelete(it.id) }
        }
        assertTrue(app.repo.subscribers(1, mapOf("q" to "مشترك اختبار")).items.isEmpty())
    }

    @Test
    fun usageLimitsRoundTrip() = runBlocking<Unit> {
        val before = app.repo.usage(1).settings
        assertNotNull(before)
        fun body(s: UsageSettings) = mapOf(
            "heavy_enabled" to s.heavyEnabled, "heavy_mbps" to s.heavyMbps, "heavy_minutes" to s.heavyMinutes, "cap_down" to s.capDown, "cap_down_unit" to s.capDownUnit,
            "cap_up" to s.capUp, "cap_up_unit" to s.capUpUnit, "cap_minutes" to s.capMinutes, "auto_cap" to s.autoCap,
        )
        try {
            app.repo.usageSettings(body(before!!.copy(heavyEnabled = true, heavyMbps = "35", heavyMinutes = 5, capDown = "512", capDownUnit = "k", capMinutes = 180)))
            app.repo.usage(1).let {
                assertEquals(35_000_000L, it.threshold)
                assertEquals("35" to 5, it.settings!!.heavyMbps to it.settings.heavyMinutes)
                assertEquals("512" to "k", it.settings.capDown to it.settings.capDownUnit)
                assertEquals(180, it.settings.capMinutes)
            }
            assertTrue(runCatching { app.repo.usageSettings(body(before.copy(heavyMbps = "0"))) }.exceptionOrNull() is ApiException)
        } finally {
            app.repo.usageSettings(body(before!!))
        }
        assertEquals(before, app.repo.usage(1).settings)
    }

    @Test
    fun distributorTargetAndStatement() = runBlocking<Unit> {
        val id = app.repo.distributors().items.first().id
        val before = app.repo.distributor(id)
        assertNotNull(before.defaultTarget)
        val form = DistributorFormModel().apply { fill(before.distributor!!) }
        try {
            form.target = "750"
            form.commissionOff = true
            app.repo.distributorSave(id, form.body(commission = true))
            app.repo.distributor(id).distributor!!.let {
                assertEquals(750, it.targetCards)
                assertTrue(it.commissionOff)
            }
        } finally {
            app.repo.distributorSave(id, DistributorFormModel().apply { fill(before.distributor!!) }.body(commission = true))
        }
        val after = app.repo.distributor(id).distributor!!
        assertEquals(before.distributor!!.targetCards to before.distributor.commissionOff, after.targetCards to after.commissionOff)

        val sheet = app.repo.download("distributors/$id/statement", mapOf("format" to "xlsx"))
        assertTrue(sheet.name.endsWith(".xlsx"))
        assertEquals("PK", String(sheet.bytes, 0, 2, Charsets.US_ASCII))
        assertTrue(app.repo.download("distributors/$id/statement", mapOf("format" to "csv")).name.endsWith(".csv"))
    }

    @Test
    fun plansKeepTheirNewOrder() = runBlocking<Unit> {
        val before = app.repo.plans()
        assertTrue(before.can.order)
        val ids = before.items.map { it.id }
        try {
            app.repo.plansOrder(ids.reversed())
            assertEquals(ids.reversed(), app.repo.plans().items.map { it.id })
        } finally {
            app.repo.plansOrder(ids)
        }
        assertEquals(ids, app.repo.plans().items.map { it.id })
    }
}
