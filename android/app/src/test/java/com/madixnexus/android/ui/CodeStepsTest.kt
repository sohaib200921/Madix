package com.madixnexus.android.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.screens.auth.LoginScreen
import com.madixnexus.android.ui.screens.settings.AccountScreen
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** رموز التحقق: استعادة كلمة المرور من شاشة الدخول، وتغيير رقم الهاتف أو البريد من الحساب، ومع خادم أقدم */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xhdpi", application = android.app.Application::class)
class CodeStepsTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var server: CodeServer
    private lateinit var app: AppContainer
    private lateinit var back: OnBackPressedDispatcher

    @After
    fun stop() = server.close()

    private fun open(s: CodeServer, signedIn: Boolean, lang: String = "ar", content: @Composable () -> Unit) {
        server = s
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking {
            app.session.load()
            app.session.signOut()
            app.session.setLoginLang(lang)
            if (signedIn) app.session.signIn(s.url, "north-net", "x", UserInfo(id = 1, name = "مدير النظام", isOwner = true), NetworkInfo(name = "شبكة الشمال"), "admin")
            else app.session.setServer(s.url)
        }
        compose.setContent {
            back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController()) { MadixTheme { Backdrop { content() } } }
        }
        compose.waitForIdle()
    }

    private fun await(text: String) {
        compose.waitUntil(15_000) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }
    private fun gone(text: String) = compose.waitUntil(15_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    private fun press(text: String) {
        val button = compose.onNode(hasText(text, substring = true) and hasClickAction())
        // زر الحفظ في شريط ثابت لا يتمرّر
        val _ = runCatching { button.performScrollTo() }
        button.performClick()
    }
    private fun type(field: Int, text: String) = compose.onAllNodes(hasSetTextAction())[field].performTextReplacement(text)
    /** المربعات تُقفل أثناء التحقق وحركته */
    private fun code(text: String) {
        compose.waitUntil(15_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasSetTextAction()).performTextInput(text)
    }

    // استعادة كلمة المرور ---------------------------------------------

    private fun forgot(contact: String = "0599111222") {
        await("نسيت كلمة المرور؟")
        press("نسيت كلمة المرور؟")
        await("استعادة كلمة المرور")
        type(0, "admin")
        type(1, contact)
        press("إرسال رمز التحقق")
    }

    @Test
    fun forgottenPasswordIsReplacedInsideTheApp() {
        open(CodeServer(), signedIn = false) { LoginScreen() }
        await("نسيت كلمة المرور؟")
        type(0, "")
        press("نسيت كلمة المرور؟")
        await("استعادة كلمة المرور")
        // الحقول الفارغة لا تصل إلى الخادم
        press("إرسال رمز التحقق")
        await("أدخل اسم المستخدم")
        await("أدخل رقم الهاتف أو البريد الإلكتروني")
        assertTrue(server.sent.isEmpty())
        // اسم لا يطابق
        type(0, "someone"); type(1, "0599111222")
        press("إرسال رمز التحقق")
        await("اسم المستخدم لا يطابق هذا الرقم أو البريد.")
        type(0, "admin")
        press("إرسال رمز التحقق")

        await("تفقّد رسائلك")
        await("0599•••222")
        compose.onNodeWithText("تحقق من الرمز").assertIsNotEnabled()
        code("000000")
        await("رمز التحقق غير صحيح أو منتهي الصلاحية.")
        // المربعات فرغت، والكتابة من أولها بأرقام عربية
        code("٤٨٢١٠٥")
        await("رقم الهاتف مؤكَّد")
        assertEquals(mapOf("flow" to "flow-code", "code" to "482105"), server.last("forgot/verify"))

        press("متابعة")
        await("كلمة مرور جديدة")
        type(0, "جديدة 123"); type(1, "غيرها 123")
        press("حفظ كلمة المرور")
        await("تأكيد كلمة المرور غير مطابق.")
        type(1, "جديدة 123")
        press("حفظ كلمة المرور")
        await("تم تغيير كلمة المرور")
        assertEquals(mapOf("flow" to "flow-pass", "password" to "جديدة 123", "password_confirmation" to "جديدة 123"), server.last("forgot/password"))

        // يعود إلى الدخول والاسم مكتوب
        press("تسجيل الدخول")
        await("مرحبًا بعودتك")
        compose.onAllNodes(hasSetTextAction())[0].assertTextContains("admin")
        assertFalse(app.session.current.signedIn)
    }

    @Test
    fun theCodeCanBeSentAgainAndGoesToTheEmailThatWasTyped() {
        open(CodeServer().apply { wait = 0 }, signedIn = false) { LoginScreen() }
        forgot("owner.one@example.com")
        await("تفقّد بريدك")
        assertEquals("owner.one@example.com", server.last("forgot")["contact"])
        press("إعادة الإرسال")
        await("أرسلنا رمز التحقق إلى هاتفك.")
        assertEquals("flow-code", server.last("forgot/resend")["flow"])
    }

    @Test
    fun theResendButtonWaitsForItsMinute() {
        open(CodeServer(), signedIn = false) { LoginScreen() }
        forgot()
        await("إعادة الإرسال بعد")
        compose.onAllNodesWithText("إعادة الإرسال").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
    }

    @Test
    fun anExpiredCodeStartsOver() {
        open(CodeServer(), signedIn = false) { LoginScreen() }
        forgot()
        await("تفقّد رسائلك")
        code("999999")
        await("انتهت المهلة. ابدأ من جديد.")
        compose.onNodeWithText("إرسال رمز التحقق").performScrollTo().assertIsEnabled()
    }

    @Test
    fun theBackButtonGoesOneStepBack() {
        open(CodeServer(), signedIn = false) { LoginScreen() }
        forgot()
        await("تفقّد رسائلك")
        compose.runOnIdle { back.onBackPressed() }
        await("استعادة كلمة المرور")
        gone("تفقّد رسائلك")
        // ما كُتب باقٍ
        compose.onAllNodes(hasSetTextAction())[1].assertTextContains("0599111222")
        compose.runOnIdle { back.onBackPressed() }
        await("مرحبًا بعودتك")
    }

    @Test
    fun recoverySpeaksTheLanguageOfTheScreen() {
        open(CodeServer("""["phone"]"""), signedIn = false, lang = "en") { LoginScreen() }
        await("Forgot password?")
        press("Forgot password?")
        await("Reset your password")
        await("Phone number")
        type(0, "admin"); type(1, "0599111222")
        press("Send the code")
        await("Check your messages")
        await("Resend in")
        code("482105")
        await("Phone number confirmed")
    }

    @Test
    fun anOlderServerRecoversInItsOwnPage() {
        open(CodeServer(recovery = null), signedIn = false) { LoginScreen() }
        await("نسيت كلمة المرور؟")
        press("نسيت كلمة المرور؟")
        compose.waitForIdle()
        assertEquals("${server.url}/auth/forgot", shadowOf(compose.activity.application).nextStartedActivity.dataString)
        compose.onNodeWithText("مرحبًا بعودتك").assertIsDisplayed()
    }

    // تغيير رقم الهاتف -------------------------------------------------

    private fun account(s: CodeServer = CodeServer()) {
        open(s, signedIn = true) { AccountScreen() }
        await("0599111222")
    }

    private fun changePhone(value: String = "0599777888") {
        compose.onAllNodesWithText("تغيير")[0].performScrollTo().performClick()
        await("رقم الهاتف الجديد")
        // حقول الحساب خلف النافذة قبل حقلها
        compose.onAllNodes(hasSetTextAction()).let { it[it.fetchSemanticsNodes().lastIndex] }.performTextInput(value)
        press("إرسال رمز التحقق")
    }

    private fun dialogCode(text: String) = compose.onAllNodes(hasSetTextAction()).let { it[it.fetchSemanticsNodes().lastIndex] }.performTextInput(text)

    @Test
    fun aNewPhoneNeedsTheOldPhonesCodeThenItsOwn() {
        account()
        changePhone("0599111222")
        await("هذا هو الرقم المسجّل في حسابك.")
        compose.onAllNodes(hasSetTextAction()).let { it[it.fetchSemanticsNodes().lastIndex] }.performTextReplacement("0599777888")
        press("إرسال رمز التحقق")

        await("تأكيد الرقم المسجّل")
        await("0599•••222")
        dialogCode("482105")
        await("تأكيد الرقم الجديد")
        await("0599•••888")
        assertEquals("flow-old", server.last("account/contact/verify")["flow"])
        gone("تأكيد الرقم المسجّل")
        dialogCode("117733")
        await("تم تغيير رقم الهاتف")
        assertEquals(mapOf("flow" to "flow-new", "code" to "117733"), server.last("account/contact/verify"))
        compose.onNode(hasText("تم") and hasClickAction()).performClick()
        gone("تم تغيير رقم الهاتف")
        // الحساب يعرض الجديد
        await("0599777888")

        // وحفظ الاسم لا يرسل الرقم ولا البريد
        press("حفظ")
        compose.waitUntil(15_000) { server.sent.any { it.first == "account" } }
        assertEquals(mapOf("name" to "مدير النظام"), server.last("account"))
    }

    @Test
    fun aLostPhoneUsesTheEmailOnFile() {
        account()
        changePhone()
        await("تأكيد الرقم المسجّل")
        press("إرسال الرمز إلى")
        await("أرسلنا رمز التحقق إلى البريد.")
        await("ow•••••e@example.com")
        assertEquals(mapOf("flow" to "flow-old", "via" to "email"), server.last("account/contact/resend"))
    }

    @Test
    fun anAccountWithNothingOnFileConfirmsWithItsPassword() {
        account(CodeServer().apply { first = "password" })
        changePhone()
        await("كلمة المرور الحالية")
        dialogCode("خطأ")
        press("تأكيد")
        await("كلمة المرور غير صحيحة.")
        compose.onAllNodes(hasSetTextAction()).let { it[it.fetchSemanticsNodes().lastIndex] }.performTextReplacement("صحيحة 1")
        press("تأكيد")
        await("تأكيد الرقم الجديد")
        assertEquals(mapOf("flow" to "flow-password", "password" to "صحيحة 1"), server.last("account/contact/verify"))
    }

    @Test
    fun anOlderServerKeepsThePhoneInTheForm() {
        account(CodeServer(verify = false))
        assertTrue(compose.onAllNodesWithText("تغيير").fetchSemanticsNodes().isEmpty())
        compose.onNode(hasText("0599111222") and hasSetTextAction()).performTextReplacement("0599777888")
        press("حفظ")
        compose.waitUntil(15_000) { server.sent.any { it.first == "account" } }
        assertEquals(mapOf("name" to "مدير النظام", "phone" to "0599777888", "email" to "owner.one@example.com"), server.last("account"))
    }
}
