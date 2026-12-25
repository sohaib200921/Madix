package com.madixnexus.android.ui

import androidx.compose.ui.text.input.TextFieldValue
import com.madixnexus.android.data.DriveSchedule
import com.madixnexus.android.data.SettingField
import com.madixnexus.android.data.SmsAuto
import com.madixnexus.android.data.SmsProvider
import com.madixnexus.android.data.SmsProviderField
import com.madixnexus.android.data.SmsSettings
import com.madixnexus.android.data.TelegramData
import com.madixnexus.android.ui.components.searchNorm
import com.madixnexus.android.ui.screens.admin.TelegramModel
import com.madixnexus.android.ui.screens.ops.SmsSettingsModel
import com.madixnexus.android.ui.screens.ops.providerGroups
import com.madixnexus.android.ui.screens.settings.DriveModel
import com.madixnexus.android.ui.screens.settings.settingDepth
import com.madixnexus.android.ui.screens.settings.settingRows
import com.madixnexus.android.ui.screens.settings.settingsBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** نماذج الإعدادات: ما يظهر من حقولها، وما يُرسل عند الحفظ، والقيم السرية التي لا يعيدها الخادم */
class SettingsFormsTest {

    private val alert = SettingField(name = "alert", type = "bool", value = "1")
    private val sms = SettingField(name = "sms", type = "bool", value = "0", showWhen = "alert")
    private val phone = SettingField(name = "phone", showWhen = "sms", value = "059")
    private val warm = SettingField(name = "warm", label = "تحذير عند", type = "int", value = "65")
    private val hot = SettingField(name = "hot", label = "خطر عند", type = "int", value = "75")

    @Test
    fun aFieldHidesUnderAnyClosedSwitchAboveIt() {
        val all = listOf(alert, sms, phone)
        fun depth(f: SettingField, vararg on: String) = settingDepth(f, all, on.associateWith { "1" })
        assertEquals(0, depth(alert))
        assertEquals(1, depth(sms, "alert"))
        assertEquals(2, depth(phone, "alert", "sms"))
        assertNull(depth(phone, "sms"))
        assertNull(depth(phone, "alert"))
        // تبديل يتبع نفسه خطأً من الخادم لا يُعلّق الصفحة
        val loop = SettingField(name = "x", showWhen = "x")
        assertNull(settingDepth(loop, listOf(loop), mapOf("x" to "1")))
    }

    @Test
    fun shortNumbersOfTheSameLevelShareALine() {
        assertEquals(listOf(listOf(alert), listOf(warm, hot)), settingRows(listOf(alert, warm, hot)))
        assertEquals(listOf(listOf(warm), listOf(hot.copy(showWhen = "alert"))), settingRows(listOf(warm, hot.copy(showWhen = "alert"))))
        val long = hot.copy(label = "إعادة التنبيه بعد مدة طويلة")
        assertEquals(listOf(listOf(warm), listOf(long)), settingRows(listOf(warm, long)))
    }

    @Test
    fun everyFieldIsSentWithTheFormsItBelongsTo() {
        val body = settingsBody(listOf(alert, sms, phone, warm), mapOf("sms" to "1", "warm" to " 70 "), listOf("form_alerts"))
        assertEquals(mapOf("alert" to "1", "sms" to "1", "phone" to "059", "warm" to "70", "form_alerts" to "1"), body)
    }

    private val token = "notify__telegram_token"
    private val customer = "telegram__customer_token"
    private val bot = TelegramData(
        values = mapOf("notify__telegram_enabled" to "1", token to "", customer to "", "telegram__daily_time" to "21:00"),
        saved = mapOf(token to true, customer to true),
    )

    @Test
    fun aSavedBotTokenStaysUnlessItsRemovalIsAsked() {
        val vm = TelegramModel().apply { fill(bot) }
        // الحقل الفارغ وحده يُبقي الرمز: لا خيار إزالة في الطلب
        assertEquals(bot.values, vm.body(bot))
        vm.values["remove_token"] = "1"
        assertEquals("1", vm.body(bot)["remove_token"])
        assertFalse("remove_customer_token" in vm.body(bot))
        // رمز جديد كُتب بعد طلب الإزالة يحلّ محل المحفوظ
        vm.values[token] = " 123456789:NEW "
        vm.body(bot).let {
            assertEquals("123456789:NEW", it[token])
            assertFalse("remove_token" in it)
        }
        // بعد الحفظ: لا يبقى في الحقل رمز ولا طلب إزالة
        vm.fill(bot)
        assertEquals(bot.values, vm.body(bot))
    }

    private val tweet = SmsProvider(id = "tweetsms", name = "TweetSMS", special = true, countries = listOf("PS"))
    private val local = SmsProvider(
        id = "hot", name = "HotSMS", countries = listOf("PS"),
        fields = listOf(SmsProviderField(key = "user", value = "madix"), SmsProviderField(key = "pass", secret = true, stored = true)),
    )
    private val world = SmsProvider(id = "twilio", name = "Twilio")
    private val saudi = SmsProvider(id = "taqnyat", name = "Taqnyat", countries = listOf("SA"))
    private val own = SmsProvider(id = "custom", name = "مزوّد آخر", custom = true)
    private val messages = SmsSettings(
        enabled = true, country = "PS", provider = "hot", sender = "MADIX", remindDays = 3,
        providers = listOf(tweet, local, world, saudi, own), auto = listOf(SmsAuto(key = "remind", enabled = true, text = "تذكير")),
    )

    @Test
    fun providersOfTheChosenCountryComeFirst() {
        fun ids(country: String) = providerGroups(messages.providers, country).map { (title, list) -> title to list.map { it.id } }
        assertEquals(listOf("مزوّدو دولتك" to listOf("tweetsms", "hot"), "مزوّدون عالميون (كل الدول)" to listOf("twilio"), "غير ذلك" to listOf("custom")), ids("PS"))
        assertEquals(listOf("مزوّدون عالميون (كل الدول)", "غير ذلك"), ids("EG").map { it.first })
    }

    @Test
    fun aSavedProviderSecretIsNeverSentBackOrCountedAsAChange() {
        val vm = SmsSettingsModel().apply { fill(messages) }
        assertFalse(vm.dirty)
        assertEquals(mapOf("hot" to mapOf("user" to "madix", "pass" to "")), vm.body()["pf"])
        vm.fields["hot/pass"] = "سر"
        assertTrue(vm.dirty)
        vm.fill(messages)
        assertFalse(vm.dirty)
        vm.texts["remind"] = TextFieldValue("تذكير جديد")
        assertTrue(vm.dirty)
        vm.body().let {
            assertEquals("تذكير جديد", it["text_remind"])
            assertEquals(true, it["auto_remind"])
            assertEquals("PS" to "hot", it["country"] to it["provider"])
        }
        // المزوّد الأصلي حقوله مستقلة ولا تُرسل ضمن حقول المزوّدين
        vm.provider = "tweetsms"
        assertTrue(vm.tweet)
        assertFalse("pf" in vm.body())
    }

    @Test
    fun aKeyRemovalYieldsToANewKey() {
        val vm = SmsSettingsModel().apply { fill(messages.copy(hasKey = true)) }
        vm.removeKey = true
        assertEquals(true, vm.body()["remove_key"])
        vm.apiKey = " abc "
        vm.body().let {
            assertEquals(false, it["remove_key"])
            assertEquals("abc", it["api_key"])
        }
    }

    @Test
    fun aQuietRefreshKeepsTheUploadTimeBeingEdited() {
        val saved = DriveSchedule(enabled = true, frequency = "daily", weekday = "5", time = "03:30", keep = 10)
        val vm = DriveModel()
        assertFalse(vm.dirty)
        vm.fill(saved)
        assertFalse(vm.dirty)
        vm.time = "04:00"
        vm.fill(saved)
        assertTrue(vm.dirty)
        assertEquals("04:00", vm.body()["time"])
        vm.fill(saved.copy(time = "04:00"))
        assertFalse(vm.dirty)
    }

    @Test
    fun searchIgnoresHowAWordIsSpelled() {
        assertEquals(searchNorm("أحمد"), searchNorm("احمد"))
        assertEquals(searchNorm("مكتبة"), searchNorm("مكتبه"))
        assertEquals(searchNorm("مُصطفى"), searchNorm("مصطفي"))
        assertEquals("hap ac2", searchNorm("  hAP\u00A0  \u2066ac2\u2069 "))
    }
}
