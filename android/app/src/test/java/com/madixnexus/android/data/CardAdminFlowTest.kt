package com.madixnexus.android.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.LoginOutcome
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.ui.screens.cards.AccountFormModel
import com.madixnexus.android.ui.screens.cards.CategoryFormModel
import com.madixnexus.android.ui.screens.cards.ImportModel
import com.madixnexus.android.ui.screens.cards.ShortenerModel
import com.madixnexus.android.ui.screens.cards.bytes
import com.madixnexus.android.ui.screens.cards.seconds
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
import java.net.HttpURLConnection
import java.net.URL

/**
 * إدارة الكروت من التطبيق مقابل الخادم المحلي (dev/local-server.sh): كل نموذج يرسل ما يقبله الخادم،
 * والحفظ دون تعديل لا يغيّر شيئاً. يُتخطّى إن لم يكن الخادم يعمل.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class CardAdminFlowTest {

    private lateinit var app: AppContainer

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", serverUp())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking {
            app.session.load()
            val outcome = app.auth.login(SERVER, "owner1", "Owner12345", "galaxy-net")
            check(outcome == LoginOutcome.Success) { "تعذّر الدخول: $outcome" }
            app.auth.refreshIdentity()
        }
    }

    /** رقم مختلف في كل تشغيل كي لا تتعارض البيانات مع تشغيل سابق */
    private fun unique(): Long = System.currentTimeMillis() % 100_000_000L

    @Test
    fun categorySavedAsIsKeepsEveryValue() = runBlocking {
        val id = app.repo.categoryStats(true).items.first().id
        val before = app.repo.categoryForm(id).category
        val vm = CategoryFormModel().apply { fill(before) }
        val r = app.repo.categorySave(id, vm.body())
        // لا تغيير في ملف السرعة، فلا عملية مزامنة
        assertEquals("/categories", r.redirect)
        assertEquals(before, app.repo.categoryForm(id).category)
    }

    @Test
    fun categoryCreateEditDelete() = runBlocking {
        val vm = CategoryFormModel().apply {
            fill(app.repo.categoryForm(null).category)
            name = "فئة اختبار ${unique()}"
            price = "2.5"
            time = "90"; timeUnit = "minute"
            validity = "3"; validityUnit = "day"
            data = "500"; dataUnit = "MB"
            down = "3"; downUnit = "M"
            up = "512"; upUnit = "k"
            burst = true
            burstDown = "6"; burstUp = "1"; burstUpUnit = "M"
            thresholdDown = "2"; thresholdUp = "256"; thresholdUpUnit = "k"
            burstTime = "8"
            shared = 2
            idle = "15"
            lowStock = "5"
            hotspot = false
        }
        assertEquals("/categories", app.repo.categorySave(null, vm.body()).redirect)
        val created = app.repo.categoryStats(true).items.single { it.name == vm.name }
        assertEquals(5400L, created.timeLimit)
        assertEquals(259_200L, created.validity)
        assertEquals(524_288_000L, created.dataLimit)
        assertFalse(created.showOnHotspot)
        assertEquals(5, created.lowStock)

        val back = app.repo.categoryForm(created.id).category
        assertEquals(5400L, seconds(back.timeValue, back.timeUnit))
        assertEquals(524_288_000L, bytes(back.dataValue, back.dataUnit))
        assertEquals("3M", back.rateDown)
        assertEquals("512k", back.rateUp)
        assertEquals("6M", back.burstRateDown)
        assertEquals("256k", back.burstThresholdUp)
        assertEquals("8", back.burstTime)
        assertEquals("2", back.sharedUsers)
        assertEquals("15", back.idleValue)

        // إيقاف الدفعة يمسح قيمها
        val edit = CategoryFormModel().apply { fill(back); burst = false }
        app.repo.categorySave(created.id, edit.body())
        val cleared = app.repo.categoryForm(created.id).category
        assertEquals("", cleared.burstRateDown)
        assertEquals("", cleared.burstTime)

        assertEquals("/categories", app.repo.categoryDelete(created.id).redirect)
        assertTrue(app.repo.categoryStats(true).items.none { it.id == created.id })
    }

    @Test
    fun categoriesOrderRoundTrip() = runBlocking {
        val ids = app.repo.categoryStats(true).items.map { it.id }
        assumeTrue(ids.size > 1)
        app.repo.categoriesOrder(ids.reversed())
        assertEquals(ids.reversed(), app.repo.categoryStats(true).items.map { it.id })
        app.repo.categoriesOrder(ids)
        assertEquals(ids, app.repo.categoryStats(true).items.map { it.id })
    }

    @Test
    fun specialAccountLifecycle() = runBlocking {
        val name = "t${unique()}"
        val vm = AccountFormModel().apply {
            fill(app.repo.accountForm(null).account)
            username = name
            password = "pw5678"
            holder = "مدير النظام"
            time = "2"; timeUnit = "hour"
            down = "512"; downUnit = "k"
            up = "1"; upUnit = "M"
            shared = 2
            lockMac = true
        }
        assertEquals("/cards/accounts", app.repo.accountSave(null, vm.body(creating = true)).redirect)
        val acc = app.repo.accounts(1, mapOf("q" to name)).items.single { it.username == name }
        assertEquals(7200L, acc.timeLimit)
        assertEquals(2, acc.sharedUsers)
        assertTrue(acc.lockMac)
        assertEquals("مدير النظام", acc.holder)
        assertFalse(acc.disabled)

        // الحفظ دون تعديل يُبقي كل القيم
        val form = app.repo.accountForm(acc.id)
        val same = AccountFormModel().apply { fill(form.account) }
        app.repo.accountSave(acc.id, same.body(creating = false))
        assertEquals(form.account, app.repo.accountForm(acc.id).account)

        app.repo.accountState(acc.id, false)
        assertTrue(app.repo.accounts(1, mapOf("q" to name)).items.single().disabled)
        app.repo.accountState(acc.id, true)
        assertFalse(app.repo.accounts(1, mapOf("q" to name)).items.single().disabled)

        val gone = app.repo.accountDelete(acc.id)
        assertTrue(gone.redirect == "/cards/accounts" || gone.jobId != null)
        assertTrue(app.repo.accounts(1, mapOf("q" to name)).items.isEmpty())
    }

    @Test
    fun importThenShorten() = runBlocking {
        val first = 7_700_000_000L + unique()
        val p = app.repo.importStage("username,password\n$first,1111\n${first + 1},2222\n", null)
        assertEquals(3, p.rows)
        assertEquals(2, p.columns)
        assertEquals(24, p.token.length)
        assertEquals(p.rows, app.repo.importPreview(p.token).rows)

        val vm = ImportModel().apply {
            take(p)
            skipHeader = true
            batchName = "اختبار استيراد ${unique()}"
            withShort = true
            shortLength = 5
        }
        assertEquals(0, vm.userCol)
        assertEquals(1, vm.passCol)
        assertNotNull(vm.category)
        val r = app.repo.importCommit(p.token, vm.body())
        assertTrue(r.redirect.orEmpty().startsWith("/batches/"))
        val batch = r.newId!!
        assertEquals(5, app.repo.shortener(first.toString()).lookup?.shortCode?.length)

        val assign = ShortenerModel().apply { source = "batch"; this.batch = batch; length = 7; overwrite = true; onlyAvailable = false }
        app.repo.shortenerApply(assign.body())
        val found = app.repo.shortener(first.toString()).lookup
        assertTrue(found?.found == true)
        assertEquals(7, found?.shortCode?.length)
        assertEquals(found?.id, app.repo.shortener(found?.shortCode).lookup?.id)

        val clear = ShortenerModel().apply { source = "batch"; this.batch = batch; op = "clear"; onlyAvailable = false }
        app.repo.shortenerApply(clear.body())
        assertNull(app.repo.shortener(first.toString()).lookup?.shortCode)
        assertFalse(app.repo.shortener("x${unique()}").lookup?.found ?: true)
    }

    @Test
    fun moduleSettingsSavedAsIs() = runBlocking {
        for (module in listOf("cards", "subscribers", "hotspot")) {
            val d = app.repo.moduleSettings(module)
            assertTrue(d.fields.isNotEmpty())
            app.repo.moduleSettingsSave(module, d.fields.associate { it.name to it.value })
            assertEquals(d.fields.map { it.value }, app.repo.moduleSettings(module).fields.map { it.value })
        }
    }

    private companion object {
        const val SERVER = "http://127.0.0.1:8090"

        fun serverUp(): Boolean = runCatching {
            val c = URL("$SERVER/api/app/v1/info").openConnection() as HttpURLConnection
            c.connectTimeout = 1500
            c.readTimeout = 4000
            c.responseCode == 200
        }.getOrDefault(false)
    }
}
