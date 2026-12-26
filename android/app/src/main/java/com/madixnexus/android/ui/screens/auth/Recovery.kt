package com.madixnexus.android.ui.screens.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.CodeStep
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.CodeText
import com.madixnexus.android.ui.components.PassedRow
import com.madixnexus.android.ui.components.until
import com.madixnexus.android.ui.icons.Lucide

/*
 * استعادة كلمة المرور داخل بطاقة الدخول: اسم المستخدم مع الهاتف أو البريد المسجّل، ثم الرمز، ثم كلمة مرور جديدة.
 */

/** النصوص بلغتي شاشة الدخول */
internal class RecoveryCopy(
    val title: String, val intro: (List<String>) -> String, val contact: (List<String>) -> String, val contactHint: (List<String>) -> String, val send: String,
    val checkPhone: String, val checkEmail: String, val phoneOk: String, val emailOk: String, val next: String, val otherContact: String,
    val fresh: String, val forUser: String, val password: String, val confirm: String, val passwordHint: String, val confirmHint: String, val save: String,
    val changed: String, val code: CodeText,
) {
    companion object {
        private fun <T> pick(channels: List<String>, both: T, phone: T, email: T) = if (channels.size > 1) both else if (channels.firstOrNull() == "email") email else phone

        val Arabic = RecoveryCopy(
            title = "استعادة كلمة المرور",
            intro = { pick(it, "اسم المستخدم، والهاتف أو البريد المسجّل في الحساب", "اسم المستخدم ورقم الهاتف المسجّل في الحساب", "اسم المستخدم والبريد المسجّل في الحساب") },
            contact = { pick(it, "رقم الهاتف أو البريد الإلكتروني", "رقم الهاتف", "البريد الإلكتروني") },
            contactHint = { pick(it, "أدخل رقم الهاتف أو البريد الإلكتروني", "أدخل رقم الهاتف", "أدخل البريد الإلكتروني") },
            send = "إرسال رمز التحقق", checkPhone = "تفقّد رسائلك", checkEmail = "تفقّد بريدك",
            phoneOk = "رقم الهاتف مؤكَّد", emailOk = "البريد الإلكتروني مؤكَّد", next = "متابعة", otherContact = "تغيير الهاتف أو البريد",
            fresh = "كلمة مرور جديدة", forUser = "للمستخدم", password = "كلمة المرور الجديدة", confirm = "تأكيد كلمة المرور",
            passwordHint = "أدخل كلمة المرور الجديدة", confirmHint = "أعد كتابة كلمة المرور", save = "حفظ كلمة المرور",
            changed = "تم تغيير كلمة المرور", code = CodeText.Arabic,
        )
        val English = RecoveryCopy(
            title = "Reset your password",
            intro = { pick(it, "Your username, and the phone number or email address of the account.", "Your username and the phone number of the account.", "Your username and the email address of the account.") },
            contact = { pick(it, "Phone number or email address", "Phone number", "Email address") },
            contactHint = { pick(it, "Enter your phone number or email address", "Enter your phone number", "Enter your email address") },
            send = "Send the code", checkPhone = "Check your messages", checkEmail = "Check your inbox",
            phoneOk = "Phone number confirmed", emailOk = "Email confirmed", next = "Continue", otherContact = "Use another phone or email",
            fresh = "New password", forUser = "For user", password = "New password", confirm = "Confirm password",
            passwordHint = "Enter a new password", confirmHint = "Type the password again", save = "Save password",
            changed = "Password changed", code = CodeText.English,
        )
    }
}

/** ما كُتب ووصل من الخادم في خطوات الاستعادة: يبقى بعد تدوير الشاشة. كلمة المرور الجديدة لا تُحفظ */
@Stable
internal class Recovery(contact: String = "", sent: CodeStep = CodeStep(), proven: CodeStep = CodeStep(), until: Long = 0L) {
    var contact by mutableStateOf(contact)
    /** أين أُرسل الرمز */
    var sent by mutableStateOf(sent)
    /** إذن كلمة المرور الجديدة بعد الرمز الصحيح */
    var proven by mutableStateOf(proven)
    var until by mutableLongStateOf(until)
    var note by mutableStateOf<String?>(null)
    var contactMissing by mutableStateOf(false)
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")
    var passwordMissing by mutableStateOf(false)
    var confirmMissing by mutableStateOf(false)

    fun sent(step: CodeStep) {
        sent = step
        until = step.until()
    }

    fun clearPasswords() {
        password = ""
        confirm = ""
        passwordMissing = false
        confirmMissing = false
    }

    /** وجه النجاح: ما تأكّد، ولمن الحساب */
    fun rows(copy: RecoveryCopy, username: String) = listOf(
        if (sent.channel == "email") PassedRow(Lucide.Mail, copy.emailOk, sent.to) else PassedRow(Lucide.Phone, copy.phoneOk, sent.to),
        PassedRow(Lucide.CircleUser, username, proven.username),
    )

    companion object {
        val Saver = listSaver<Recovery, Any>(
            save = { listOf(it.contact, AppJson.encodeToString(CodeStep.serializer(), it.sent), AppJson.encodeToString(CodeStep.serializer(), it.proven), it.until) },
            restore = { Recovery(it[0] as String, AppJson.decodeFromString(CodeStep.serializer(), it[1] as String), AppJson.decodeFromString(CodeStep.serializer(), it[2] as String), it[3] as Long) },
        )
    }
}

/** اسم المستخدم وما سُجّل في الحساب من هاتف أو بريد */
@Composable
internal fun FindAccount(
    z: Sizes, copy: Copy, more: RecoveryCopy, channels: List<String>, r: Recovery,
    username: String, onUsername: (String) -> Unit, userMissing: Boolean, busy: Boolean, error: String?, onSubmit: () -> Unit,
) {
    val userFocus = remember { FocusRequester() }
    val contactFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { val _ = runCatching { if (username.isBlank()) userFocus.requestFocus() else contactFocus.requestFocus() } }
    Column(Modifier.fillMaxWidth()) {
        Heading(z, more.title, more.intro(channels))
        Entry(z, username, onUsername, copy.username, Lucide.User, if (userMissing) copy.usernameHint else null, userFocus, imeAction = ImeAction.Next, onIme = { val _ = runCatching { contactFocus.requestFocus() } })
        Spacer(Modifier.height(z.gap))
        Entry(
            z, r.contact, { r.contact = it.take(120); r.contactMissing = false }, more.contact(channels), if (channels.singleOrNull() == "email") Lucide.Mail else Lucide.Phone,
            if (r.contactMissing) more.contactHint(channels) else null, contactFocus, keyboard = if (channels.singleOrNull() == "phone") KeyboardType.Phone else KeyboardType.Email, imeAction = ImeAction.Done, onIme = onSubmit,
        )
        Alert(error)
        Button(more.send, onSubmit, Modifier.fillMaxWidth().padding(top = if (z.low) 14.dp else 20.dp), icon = Lucide.Send, loading = busy, height = z.field - 2.dp)
    }
}

/** كلمة المرور الجديدة مرتين */
@Composable
internal fun NewPassword(z: Sizes, copy: Copy, more: RecoveryCopy, r: Recovery, busy: Boolean, error: String?, onType: () -> Unit, onSubmit: () -> Unit) {
    val first = remember { FocusRequester() }
    val second = remember { FocusRequester() }
    LaunchedEffect(Unit) { val _ = runCatching { first.requestFocus() } }
    val reveal = copy.showPassword to copy.hidePassword
    Column(Modifier.fillMaxWidth()) {
        Heading(z, more.fresh, "${more.forUser} ${Fmt.ltr(r.proven.username)}")
        Entry(z, r.password, { r.password = it.take(100); r.passwordMissing = false; onType() }, more.password, Lucide.Lock, if (r.passwordMissing) more.passwordHint else null, first, reveal = reveal, imeAction = ImeAction.Next, onIme = { val _ = runCatching { second.requestFocus() } })
        Spacer(Modifier.height(z.gap))
        Entry(z, r.confirm, { r.confirm = it.take(100); r.confirmMissing = false; onType() }, more.confirm, Lucide.Lock, if (r.confirmMissing) more.confirmHint else null, second, reveal = reveal, imeAction = ImeAction.Done, onIme = onSubmit)
        Alert(error)
        Button(more.save, onSubmit, Modifier.fillMaxWidth().padding(top = if (z.low) 14.dp else 20.dp), icon = Lucide.Check, loading = busy, height = z.field - 2.dp)
    }
}
