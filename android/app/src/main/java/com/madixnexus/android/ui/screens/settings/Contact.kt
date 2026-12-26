package com.madixnexus.android.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.data.CodeStep
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.CodeFace
import com.madixnexus.android.ui.components.CodeText
import com.madixnexus.android.ui.components.Faces
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FieldShape
import com.madixnexus.android.ui.components.GlassDialog
import com.madixnexus.android.ui.components.MessageOrb
import com.madixnexus.android.ui.components.PassedFace
import com.madixnexus.android.ui.components.PassedRow
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.codeAnswer
import com.madixnexus.android.ui.components.target
import com.madixnexus.android.ui.components.until
import com.madixnexus.android.ui.components.well
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/*
 * رقم الهاتف والبريد في حساب المستخدم نفسه: يتغيّران برمز إلى المسجّل حالياً، ثم رمز إلى الجديد.
 * من لا يصله رمز (لا رقم ولا بريد مسجّل) يؤكد بكلمة مروره.
 */

/** أي البيانين يتغيّر، ونصوصه */
enum class Contact(val field: String, val label: String, val change: String, val fresh: String, val old: String, val new: String) {
    Phone("phone", "الهاتف", "تغيير رقم الهاتف", "رقم الهاتف الجديد", "تأكيد الرقم المسجّل", "تأكيد الرقم الجديد"),
    Email("email", "البريد الإلكتروني", "تغيير البريد الإلكتروني", "البريد الإلكتروني الجديد", "تأكيد البريد المسجّل", "تأكيد البريد الجديد");

    val icon get() = if (this == Phone) Lucide.Phone else Lucide.Mail
}

/** البيان المسجّل في إطار كإطار الحقول، ولمسه يبدأ تغييره */
@Composable
fun ContactBox(kind: Contact, value: String, modifier: Modifier = Modifier, onChange: () -> Unit) {
    val c = Theme.c
    val action = if (value.isBlank()) "إضافة" else "تغيير"
    Column(modifier.fillMaxWidth()) {
        Text(kind.label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).well().clip(FieldShape).clickable(onClickLabel = action, onClick = onChange).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(kind.icon, null, tint = c.textFaint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                if (value.isBlank()) "—" else Fmt.ltr(value), style = Theme.t.body, color = if (value.isBlank()) c.textFaint else c.text,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Text(action, style = Theme.t.bodyStrong, color = c.primary, maxLines = 1)
        }
    }
}

private enum class Face { Ask, Password, Old, New, Done }

/** نافذة التغيير: الجديد، ثم رمز المسجّل، ثم رمز الجديد. [onChanged] القيمة كما حُفظت */
@Composable
fun ContactDialog(kind: Contact, onDismiss: () -> Unit, onChanged: (String) -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var face by remember { mutableStateOf(Face.Ask) }
    var value by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    // خطوة الخادم الحالية. ووجه كل رمز يحتفظ بخطوته هو وهو يذوب في الذي بعده
    var step by remember { mutableStateOf(CodeStep()) }
    var old by remember { mutableStateOf(CodeStep()) }
    var new by remember { mutableStateOf(CodeStep()) }
    var until by remember { mutableLongStateOf(0L) }
    var note by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun open(next: CodeStep) {
        step = next
        note = next.message.takeIf { !next.sent }
        until = next.until()
        error = null
        face = when (next.step) {
            "old" -> Face.Old.also { old = next }
            "new" -> Face.New.also { new = next }
            "password" -> Face.Password
            else -> Face.Done.also { onChanged(next.value) }
        }
    }

    fun over(message: String) {
        face = Face.Ask
        error = message
    }

    fun send(path: String?, body: Map<String, Any?>, onDone: (CodeStep) -> Unit = ::open) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                onDone(app.repo.contact(body, path))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (e is ApiException && e.restart) over(e.friendly())
                else if (face == Face.Ask || face == Face.Password) error = e.friendly()
                else note = e.friendly()
            } finally {
                busy = false
            }
        }
    }

    fun again(via: String? = null) = send("resend", mapOf("flow" to step.flow, "via" to via)) { r ->
        open(r)
        note = r.message
    }

    // الضغطة العابرة حول النافذة لا تضيّع خطوات بدأت؛ يغلقها زرها وزر الرجوع
    GlassDialog(onDismiss, PaddingValues(18.dp), outside = face == Face.Ask || face == Face.Done) {
        Box(Modifier.fillMaxWidth()) {
            Faces(face) { f ->
                when (f) {
                    Face.Ask -> Ask(kind.icon, kind.change, kind.fresh, value, { value = it.take(120); error = null }, if (kind == Contact.Phone) KeyboardType.Phone else KeyboardType.Email, error, "إرسال رمز التحقق", busy) {
                        send(null, mapOf("field" to kind.field, "value" to value.trim()))
                    }
                    Face.Password -> Ask(Lucide.Lock, "تأكيد كلمة المرور", "كلمة المرور الحالية", password, { password = it.take(100); error = null }, null, error, "تأكيد", busy) {
                        send("verify", mapOf("flow" to step.flow, "password" to password))
                    }
                    Face.Old, Face.New -> {
                        val shown = if (f == Face.Old) old else new
                        var next by remember { mutableStateOf<CodeStep?>(null) }
                        CodeFace(
                            if (f == Face.Old) kind.old else kind.new, shown.target, CodeText.Arabic, until, note, shown.other?.target, busy,
                            onAgain = { again() }, onOther = { again(shown.other?.channel) },
                            check = { code -> codeAnswer(onOver = ::over) { next = app.repo.contact(mapOf("flow" to shown.flow, "code" to code), "verify") } },
                            onPassed = { next?.let(::open) },
                        )
                    }
                    Face.Done -> PassedFace(step.message.trimEnd('.'), listOf(PassedRow(kind.icon, kind.fresh, step.value)), "تم", onDismiss)
                }
            }
            if (face != Face.Done) RoundIcon(Lucide.X, onDismiss, Modifier.align(Alignment.TopEnd), tint = Theme.c.textDim, size = 38.dp, label = "إغلاق")
        }
    }
}

/** وجه بحقل واحد: القيمة الجديدة، أو كلمة المرور ([keyboard] null) */
@Composable
private fun Ask(
    icon: ImageVector, title: String, label: String, value: String, onValue: (String) -> Unit, keyboard: KeyboardType?,
    error: String?, action: String, busy: Boolean, onSubmit: () -> Unit,
) {
    val c = Theme.c
    val input = remember { FocusRequester() }
    LaunchedEffect(Unit) { val _ = runCatching { input.requestFocus() } }
    MessageOrb(icon)
    Spacer(Modifier.height(14.dp))
    Text(title, style = Theme.t.title, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(16.dp))
    Field(
        value, onValue, label, Modifier.focusRequester(input), icon = icon, keyboard = keyboard ?: KeyboardType.Password, password = keyboard == null,
        error = error, ltr = true, imeAction = ImeAction.Done, onDone = { if (value.isNotBlank()) onSubmit() },
    )
    Spacer(Modifier.height(16.dp))
    Button(action, onSubmit, Modifier.fillMaxWidth(), icon = if (keyboard == null) Lucide.Check else Lucide.Send, loading = busy, enabled = value.isNotBlank())
}
