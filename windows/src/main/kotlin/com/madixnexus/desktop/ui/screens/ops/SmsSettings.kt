package com.madixnexus.desktop.ui.screens.ops

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.arr
import com.madixnexus.desktop.core.double
import com.madixnexus.desktop.core.str
import com.madixnexus.desktop.data.SmsSettings
import com.madixnexus.desktop.data.SmsTemplate
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Figure
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Stepper
import com.madixnexus.desktop.ui.components.Switch
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// ---------------------------------------------------------------------
// إعدادات الرسائل: الربط، الرسائل التلقائية، الرسالة التجريبية، القوالب
// ---------------------------------------------------------------------

/** الأحرف المقبولة في اسم المرسل (كما يتحقق الخادم) */
private const val SenderChars = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz_.,;:?@ -"

/** نتيجة فحص الربط: الحالة والرصيد وأسماء المرسل المعتمدة */
private data class SmsLink(val ok: Boolean, val message: String, val balance: String? = null, val senders: List<String> = emptyList())

/** القيم المحرّرة مقابل آخر ما حُمّل من الخادم؛ تبقى عند تدوير الشاشة */
class SmsSettingsModel : ViewModel() {
    var base by mutableStateOf<SmsSettings?>(null)
        private set
    var apiKey by mutableStateOf("")
    var removeKey by mutableStateOf(false)
    var sender by mutableStateOf("")
    var remindDays by mutableIntStateOf(3)
    val enabled = mutableStateMapOf<String, Boolean>()
    val texts = mutableStateMapOf<String, TextFieldValue>()

    fun fill(d: SmsSettings) {
        base = d
        apiKey = ""
        removeKey = false
        sender = d.sender
        remindDays = d.remindDays
        enabled.clear()
        texts.clear()
        d.auto.forEach { a ->
            enabled[a.key] = a.enabled
            texts[a.key] = TextFieldValue(a.text)
        }
    }

    val dirty: Boolean
        get() {
            val d = base ?: return false
            return apiKey.isNotBlank() || removeKey || sender.trim() != d.sender || remindDays != d.remindDays ||
                d.auto.any { a -> enabled[a.key] != a.enabled || texts[a.key]?.text != a.text }
        }

    fun body(): Map<String, Any?> {
        val d = base ?: return emptyMap()
        return buildMap {
            put("api_key", apiKey.trim().ifEmpty { null })
            put("remove_key", removeKey && apiKey.isBlank())
            put("sender", sender.trim())
            put("remind_days", remindDays.coerceIn(1, 30))
            d.auto.forEach { a ->
                put("auto_${a.key}", enabled[a.key] == true)
                put("text_${a.key}", texts[a.key]?.text?.trim().orEmpty())
            }
        }
    }
}

private fun autoIcon(key: String): ImageVector = when (key) {
    "remind" -> Lucide.Bell
    "expired" -> Lucide.CircleX
    "renew" -> Lucide.RefreshCw
    else -> Lucide.MessageSquare
}

@Composable
private fun autoColor(key: String): Color = when (key) {
    "remind" -> Theme.c.warning
    "expired" -> Theme.c.danger
    "renew" -> Theme.c.success
    else -> Theme.c.primary
}

@Composable
fun SmsSettingsScreen() {
    val app = LocalApp.current
    val c = Theme.c
    val notice = LocalNotice.current
    val run = rememberRunner()
    val scope = rememberCoroutineScope()
    val vm: SmsSettingsModel = viewModel(key = "sms-settings-form") { SmsSettingsModel() }
    val (state, loader) = rememberLoader("sms-settings") { app.repo.smsSettings() }
    val load by state
    var link by remember { mutableStateOf<SmsLink?>(null) }
    var checking by remember { mutableStateOf(false) }
    var phone by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<SmsTemplate?>(null) }
    var removing by remember { mutableStateOf<SmsTemplate?>(null) }
    RefreshOnReturn { loader.refresh(silent = true) }

    // يُملأ النموذج عند أول تحميل، ويُحدَّث من الخادم ما دام بلا تعديلات معلّقة
    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (vm.base == null || (!vm.dirty && vm.base != d)) vm.fill(d)
    }

    fun check(manual: Boolean) {
        if (checking) return
        checking = true
        scope.launch {
            val r = try {
                val j = app.repo.smsStatus()
                SmsLink(
                    ok = true,
                    message = j.str("message") ?: "الربط يعمل.",
                    balance = j.double("balance")?.let { Fmt.num(it) } ?: j.str("balance_text"),
                    senders = j.arr("senders")?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty) }.orEmpty(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                SmsLink(false, e.friendly())
            } finally {
                checking = false
            }
            link = r
            if (manual) {
                if (r.ok) notice.show(r.message) else notice.error(r.message)
            }
        }
    }

    val hasKey = load.data?.hasKey == true
    LaunchedEffect(hasKey) {
        if (!hasKey) link = null else if (link == null) check(false)
    }

    fun save() {
        val body = vm.body()
        val keyChanged = vm.apiKey.isNotBlank() || vm.removeKey
        var fresh: SmsSettings? = null
        run.run("save", onDone = {
            val f = fresh
            if (f != null) {
                loader.patch { f }
                vm.fill(f)
            } else {
                vm.apiKey = ""
                vm.removeKey = false
                loader.refresh(silent = true)
            }
            if (keyChanged) {
                link = null
                if (f?.hasKey == true) check(false)
            }
        }) {
            val r = app.repo.smsSettingsSave(body)
            fresh = runCatching { app.repo.smsSettings() }.getOrNull()
            r
        }
    }

    fun sendTest() {
        run.fetch("test", block = { app.repo.smsTest(phone.trim()) }) { j -> notice.show(j.str("message") ?: "تم الإرسال.") }
    }

    Screen(
        "إعدادات الرسائل",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        spacing = 0.dp,
        bottomBar = {
            AnimatedVisibility(vm.dirty, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                ActionBar {
                    RoundIcon(Lucide.RotateCcw, { vm.base?.let(vm::fill) }, size = 54.dp)
                    Button("حفظ التغييرات", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"))
                }
            }
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 130.dp) { s ->
            item(key = "link") {
                LinkCard(s.hasKey, link, checking, s.sender, Modifier.padding(bottom = 14.dp)) { check(true) }
            }
            item(key = "connect") {
                Section(Lucide.KeyRound, "الربط", Modifier.padding(bottom = 14.dp)) {
                    Spacer(Modifier.height(14.dp))
                    Field(
                        vm.apiKey, { vm.apiKey = it.trim().take(200) }, if (s.hasKey) "مفتاح ربط جديد" else "مفتاح الربط (API Key)",
                        icon = Lucide.KeyRound, password = true, ltr = true,
                    )
                    AnimatedVisibility(s.hasKey && vm.apiKey.isBlank()) {
                        ToggleRow("إزالة المفتاح", vm.removeKey, { vm.removeKey = it }, Modifier.padding(top = 12.dp), icon = Lucide.Trash2)
                    }
                    Spacer(Modifier.height(12.dp))
                    Field(
                        vm.sender, { v -> vm.sender = v.filter { it in SenderChars }.take(11) }, "اسم المرسل",
                        icon = Lucide.BadgeCheck, ltr = true, error = run.err("sender"),
                    )
                    val senders = link?.senders.orEmpty()
                    if (senders.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Chips { senders.forEach { n -> SenderChip(n, n == vm.sender.trim()) { vm.sender = n } } }
                    }
                }
            }
            item(key = "auto-title") { SectionTitle("الرسائل التلقائية") }
            s.auto.forEach { a ->
                item(key = "auto:${a.key}") {
                    val on = vm.enabled[a.key] == true
                    val text = vm.texts[a.key] ?: TextFieldValue("")
                    Section(
                        autoIcon(a.key), a.label, Modifier.padding(bottom = 12.dp), tint = if (on) autoColor(a.key) else c.textDim,
                        trailing = { Switch(on, { vm.enabled[a.key] = it }) },
                    ) {
                        AnimatedVisibility(on) {
                            Column(Modifier.padding(top = 14.dp)) {
                                if (a.key == "remind") {
                                    Stepper(vm.remindDays, { vm.remindDays = it }, "أيام التذكير", min = 1, max = 30)
                                    run.err("remind_days")?.let { ErrLine(it) }
                                    Spacer(Modifier.height(12.dp))
                                }
                                SmsEditor(text, { vm.texts[a.key] = it }, run.err("text_${a.key}"), max = 600, minLines = 3)
                                Spacer(Modifier.height(6.dp))
                                SmsCounter(text.text, 600)
                                if (s.placeholders.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Chips { s.placeholders.forEach { p -> SmsTokenChip(p) { vm.texts[a.key] = text.withToken(p, 600) } } }
                                }
                            }
                        }
                        AnimatedVisibility(!on && text.text.isNotBlank()) {
                            Text(
                                text.text, style = Theme.t.caption, color = c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                }
            }
            item(key = "test") {
                Section(Lucide.Send, "رسالة تجريبية", Modifier.padding(top = 2.dp, bottom = 14.dp), tint = c.info) {
                    Spacer(Modifier.height(14.dp))
                    val valid = smsNumber(phone) != null
                    Row(verticalAlignment = Alignment.Bottom) {
                        Field(
                            phone, { phone = it.take(20) }, "رقم الجوال", Modifier.weight(1f), icon = Lucide.Smartphone,
                            keyboard = KeyboardType.Phone, ltr = true, imeAction = ImeAction.Send, onDone = { if (valid) sendTest() },
                        )
                        Spacer(Modifier.width(10.dp))
                        Button("إرسال", { sendTest() }, icon = Lucide.Send, loading = run.isBusy("test"), enabled = valid && s.hasKey)
                    }
                }
            }
            item(key = "tpl-title") {
                SectionTitle("القوالب") {
                    ActionChip("قالب", Lucide.Plus, { editing = SmsTemplate() })
                }
            }
            if (s.templates.isEmpty()) {
                item(key = "tpl-empty") { EmptyLine(Lucide.FileText, "لا توجد قوالب") }
            }
            items(s.templates, key = { "tpl:${it.id}" }) { t ->
                TemplateRow(t, Modifier.padding(bottom = 10.dp), onEdit = { editing = t }, onDelete = { removing = t })
            }
        }
    }

    editing?.let { t ->
        TemplateSheet(
            t, load.data?.placeholders.orEmpty(), run.isBusy("template"), run.err("name"), run.err("body"),
            onDismiss = { editing = null },
        ) { name, body ->
            run.run("template", onDone = {
                editing = null
                loader.refresh(silent = true)
            }) { app.repo.smsTemplateSave(t.id.takeIf { it > 0 }, name.trim(), body.trim()) }
        }
    }

    removing?.let { t ->
        Confirm("حذف القالب؟", t.name, confirm = "حذف", danger = true, onDismiss = { removing = null }) {
            removing = null
            run.run("del:${t.id}", onDone = {
                loader.patch { d -> d.copy(templates = d.templates.filterNot { it.id == t.id }) }
            }) { app.repo.smsTemplateDelete(t.id) }
        }
    }
}

/** حالة الربط مع TweetSMS: الرصيد والمرسل وزر الفحص */
@Composable
private fun LinkCard(hasKey: Boolean, link: SmsLink?, checking: Boolean, sender: String, modifier: Modifier, onCheck: () -> Unit) {
    val c = Theme.c
    val tint = when {
        !hasKey -> c.warning
        link == null -> c.info
        link.ok -> c.success
        else -> c.danger
    }
    val title = when {
        !hasKey -> "غير مربوط"
        link == null -> if (checking) "جارٍ الفحص…" else "مربوط"
        link.ok -> "الربط يعمل"
        else -> "تعذّر الاتصال"
    }
    Glass(modifier.fillMaxWidth(), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(if (!hasKey || link?.ok == false) Lucide.Unplug else Lucide.ShieldCheck, tint, size = 46.dp, iconSize = 22.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("TweetSMS", style = Theme.t.label, color = c.textDim)
                Text(title, style = Theme.t.heading, color = c.text, maxLines = 1)
            }
            if (hasKey) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    if (checking) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = tint, strokeWidth = 2.2.dp)
                    } else {
                        RoundIcon(Lucide.RefreshCw, onCheck, tint = tint)
                    }
                }
            }
        }
        if (hasKey) {
            Spacer(Modifier.height(14.dp))
            Hairline()
            Spacer(Modifier.height(12.dp))
            Row {
                Figure(link?.balance ?: if (checking) "…" else "—", "رصيد الرسائل", Modifier.weight(1f), color = if (link?.ok == true) c.text else c.textDim)
                Figure(sender.ifBlank { "—" }, "المرسل", Modifier.weight(1f))
            }
            if (link?.ok == false) {
                Spacer(Modifier.height(10.dp))
                Text(link.message, style = Theme.t.caption, color = c.danger)
            }
        }
    }
}

/** بطاقة قسم: رأس بأيقونة وعنوان وعنصر طرفي، ثم المحتوى */
@Composable
private fun Section(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    tint: Color = Theme.c.primary,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Theme.c
    Glass(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(11.dp)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(title, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
        content()
    }
}

/** اسم مرسل معتمد يُختار بلمسة */
@Composable
private fun SenderChip(name: String, on: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .clip(shape)
            .background(if (on) c.success.copy(alpha = 0.14f) else c.surfaceHigh)
            .border(1.dp, if (on) c.success.copy(alpha = 0.5f) else c.stroke, shape)
            .pressable(haptic = false, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (on) Lucide.CircleCheck else Lucide.BadgeCheck, null, tint = if (on) c.success else c.textFaint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(name, style = Theme.t.mono, color = if (on) c.success else c.text, maxLines = 1)
    }
}

/** عدّاد النص: المقاطع والطول من الحد الأقصى */
@Composable
private fun SmsCounter(text: String, max: Int) {
    val c = Theme.c
    val segments = smsSegments(text)
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (segments > 0) "${Fmt.int(segments)} ${if (segments == 1) "مقطع" else "مقاطع"}" else "",
            style = Theme.t.caption, color = c.textDim, modifier = Modifier.weight(1f),
        )
        Text(Fmt.ltr("${Fmt.int(text.length)} / ${Fmt.int(max)}"), style = Theme.t.caption, color = if (text.length >= max) c.warning else c.textFaint)
    }
}

@Composable
private fun ErrLine(text: String) {
    Text(text, style = Theme.t.caption, color = Theme.c.danger, modifier = Modifier.padding(start = 6.dp, top = 5.dp))
}

@Composable
private fun EmptyLine(icon: ImageVector, text: String) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.textFaint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = Theme.t.body, color = c.textDim)
        }
    }
}

/** قالب في القائمة: الاسم والنص بمتغيراته الملوّنة */
@Composable
private fun TemplateRow(t: SmsTemplate, modifier: Modifier, onEdit: () -> Unit, onDelete: () -> Unit) {
    val c = Theme.c
    Glass(modifier.fillMaxWidth(), onClick = onEdit, padding = PaddingValues(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.FileText, c.primary, size = 38.dp, iconSize = 18.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(smsTokens(t.body, c.primary), style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(6.dp))
            RoundIcon(Lucide.Trash2, onDelete, tint = c.danger, size = 38.dp)
        }
    }
}

/** إضافة قالب أو تعديله: الاسم والنص مع إدراج المتغيرات */
@Composable
private fun TemplateSheet(
    t: SmsTemplate,
    placeholders: List<String>,
    busy: Boolean,
    nameError: String?,
    bodyError: String?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    val c = Theme.c
    var name by rememberSaveable { mutableStateOf(t.name) }
    var body by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(t.body, TextRange(t.body.length))) }
    Sheet(if (t.id > 0) "تعديل القالب" else "قالب جديد", onDismiss) {
        Field(name, { name = it.take(80) }, "الاسم", icon = Lucide.FileText, error = nameError)
        Spacer(Modifier.height(14.dp))
        Text("النص", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        SmsEditor(body, { body = it }, bodyError, minLines = 4)
        Spacer(Modifier.height(6.dp))
        SmsCounter(body.text, 1000)
        if (placeholders.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Chips { placeholders.forEach { p -> SmsTokenChip(p) { body = body.withToken(p, 1000) } } }
        }
        Spacer(Modifier.height(18.dp))
        Button(
            "حفظ", { onSave(name, body.text) }, Modifier.fillMaxWidth(), icon = Lucide.Check, loading = busy,
            enabled = name.isNotBlank() && body.text.isNotBlank(),
        )
    }
}
