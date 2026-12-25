package com.madixnexus.android.data

import android.content.Context
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.ui.screens.admin.TelegramModel
import com.madixnexus.android.ui.screens.ops.SmsSettingsModel
import com.madixnexus.android.ui.screens.settings.DriveModel
import com.madixnexus.android.ui.screens.settings.settingsBody
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * حفظ صفحات الإعدادات على الخادم المحلي (dev/local-server.sh) كما تحفظها الشاشات: يُغيَّر حقل، ويُقرأ من جديد،
 * ثم يعود كل شيء كما كان. الحفظ دون تغيير لا يمسّ شيئاً، والقيم السرية تبقى على الخادم.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class SettingsFlowTest {

    private lateinit var app: AppContainer

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
    }

    @Test
    fun outageAlertLimitsAndEscalation() = runBlocking<Unit> {
        val before = app.repo.outageSettings()
        fun values(s: ModuleSettings) = s.all.associate { it.name to it.value }
        val old = values(before)
        assertTrue("$old", old.keys.containsAll(listOf("temp_warn", "temp_crit", "alert_enabled", "alert_escalate_after", "alert_numbers")))
        val new = old + mapOf(
            "notify_temp" to "1", "temp_warn" to "62.5", "temp_crit" to "81", "alert_enabled" to "1", "alert_confirm" to "7", "alert_escalate" to "1",
            "alert_escalate_after" to "50", "alert_escalate_chats" to "123456789", "alert_back" to "0",
        )
        try {
            app.repo.outageSettingsSave(settingsBody(before.all, new, before.forms))
            assertEquals(new, values(app.repo.outageSettings()))
            // حد الخطر تحت حد التحذير: خطأ على حقله ولا يُحفظ شيء
            val e = runCatching { app.repo.outageSettingsSave(settingsBody(before.all, new + ("temp_crit" to "40"), before.forms)) }.exceptionOrNull() as ApiException
            assertTrue("${e.errors}", "temp_crit" in e.errors)
            assertEquals(new, values(app.repo.outageSettings()))
        } finally {
            app.repo.outageSettingsSave(settingsBody(before.all, old, before.forms))
        }
        assertEquals(old, values(app.repo.outageSettings()))
    }

    @Test
    fun messageTextsAndAProviderOfTheWrongCountry() = runBlocking<Unit> {
        val before = app.repo.smsSettings()
        assertTrue(before.providers.size > 5 && before.countries.size > 200)
        val vm = SmsSettingsModel().apply { fill(before) }
        try {
            // حفظ دون تغيير
            app.repo.smsSettingsSave(vm.body())
            assertEquals(before, app.repo.smsSettings())

            val a = before.auto.first()
            vm.remindDays = if (before.remindDays == 5) 6 else 5
            vm.texts[a.key] = TextFieldValue("مرحباً {الاسم}، نص اختبار. {الشبكة}")
            assertTrue(vm.dirty)
            // دولة لا يعمل فيها المزوّد المختار: يرفضها الخادم ولا يُحفظ شيء
            vm.country = before.countries.first { c -> before.providers.none { it.id == before.provider && (it.countries.isEmpty() || c.code in it.countries) } }.code
            assertTrue(runCatching { app.repo.smsSettingsSave(vm.body()) }.exceptionOrNull() is ApiException)
            assertEquals(before, app.repo.smsSettings())
            vm.country = before.country
            app.repo.smsSettingsSave(vm.body())
            app.repo.smsSettings().let {
                assertEquals(vm.remindDays, it.remindDays)
                assertEquals(before.country, it.country)
                assertEquals("مرحباً {الاسم}، نص اختبار. {الشبكة}", it.auto.first { x -> x.key == a.key }.text)
                assertEquals(before.provider to before.hasKey, it.provider to it.hasKey)
            }
        } finally {
            app.repo.smsSettingsSave(vm.apply { fill(before) }.body())
        }
        assertEquals(before, app.repo.smsSettings())
    }

    @Test
    fun driveScheduleAndTheWordThatGuardsARestore() = runBlocking<Unit> {
        val before = app.repo.drive()
        assumeTrue("حساب Drive التجريبي غير مربوط (dev/google_mock.py)", before.connected)
        val vm = DriveModel().apply { fill(before.schedule) }
        try {
            vm.frequency = "daily"
            vm.time = "05:15"
            vm.keep = 9
            assertTrue(vm.dirty)
            app.repo.driveSave(vm.body())
            val saved = app.repo.drive().schedule
            assertEquals(vm.current(), saved)
            vm.fill(saved)
            assertFalse(vm.dirty)
            assertTrue(runCatching { app.repo.driveSave(vm.body() + ("time" to "29:90")) }.exceptionOrNull() is ApiException)
        } finally {
            app.repo.driveSave(DriveModel().apply { fill(before.schedule) }.body())
        }
        assertEquals(before.schedule, app.repo.drive().schedule)
        // كلمة غير كلمة التأكيد: لا تبدأ الاستعادة
        before.files.firstOrNull()?.let { f ->
            assertTrue(runCatching { app.repo.driveRestore(f.id, "نعم") }.exceptionOrNull() is ApiException)
        }
    }

    @Test
    fun botTokenIsKeptUntilItsRemovalIsAsked() = runBlocking<Unit> {
        val customer = "telegram__customer_token"
        val before = app.repo.telegram()
        assumeTrue("بوت زبائن محفوظ: رمزه لا يعود إن أُزيل", before.saved[customer] == false)
        val vm = TelegramModel().apply { fill(before) }
        try {
            vm.values[customer] = "987654321:TEST_token-for-the-local-server"
            vm.values["telegram__remind_days"] = "4"
            app.repo.telegramSave(vm.body(before))
            val saved = app.repo.telegram()
            assertEquals(true, saved.saved[customer])
            assertEquals("", saved.values[customer])
            assertEquals("4", saved.values["telegram__remind_days"])
            // حقل فارغ بعد الحفظ: الرمز باقٍ
            vm.fill(saved)
            app.repo.telegramSave(vm.body(saved))
            assertEquals(before.saved + (customer to true), app.repo.telegram().saved)
        } finally {
            vm.fill(before)
            vm.values["remove_customer_token"] = "1"
            app.repo.telegramSave(vm.body(before))
        }
        val after = app.repo.telegram()
        assertEquals(before.saved, after.saved)
        assertEquals(before.values, after.values)
    }
}
