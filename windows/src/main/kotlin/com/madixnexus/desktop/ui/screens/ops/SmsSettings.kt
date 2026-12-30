package com.madixnexus.desktop.ui.screens.ops

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.arr
import com.madixnexus.desktop.core.double
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.str
import com.madixnexus.desktop.data.KeyLabel
import com.madixnexus.desktop.data.SmsCountry
import com.madixnexus.desktop.data.SmsProvider
import com.madixnexus.desktop.data.SmsSettings
import com.madixnexus.desktop.data.SmsTemplate
import com.madixnexus.desktop.data.body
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
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.PickerBox
import com.madixnexus.desktop.ui.components.PickerRow
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.SavedSecret
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SearchPicker
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Stepper
import com.madixnexus.desktop.ui.components.Switch
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.choice
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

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

    /** تشغيل الرسائل النصية والدولة والمزوّد، وبيانات كل مزوّد بمفتاح «المزوّد/الحقل» */
    var on by mutableStateOf(false)
    var country by mutableStateOf("")
    var provider by mutableStateOf("")
    val fields = mutableStateMapOf<String, String>()

    /** المزوّد المختار في النموذج؛ null في خادم أقدم لا يعرف إلا TweetSMS */
    val chosen: SmsProvider? get() = base?.providers?.firstOrNull { it.id == provider }
    /** حقول TweetSMS الأساسية: مفتاحه واسم المرسل */
    val tweet: Boolean get() = base?.providers.isNullOrEmpty() || chosen?.special == true

    fun fill(d: SmsSettings) {
        base = d
        apiKey = ""
        removeKey = false
        sender = d.sender
        remindDays = d.remindDays
        on = d.enabled == true
        country = d.country
        provider = d.provider
        fields.clear()
        d.providers.forEach { p -> p.fields.forEach { f -> fields["${p.id}/${f.key}"] = if (f.secret) "" else f.value } }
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
            return apiKey.isNotBlank() || removeKey || sender.trim() != d.sender || remindDays != d.remindDays || gatewayDirty(d) ||
                d.auto.any { a -> enabled[a.key] != a.enabled || texts[a.key]?.text != a.text }
        }

    private fun gatewayDirty(d: SmsSettings): Boolean {
        if (d.providers.isEmpty()) return false
        if (on != (d.enabled == true) || country != d.country || provider != d.provider) return true
        val p = chosen ?: return false
        return p.fields.any { f -> fields["${p.id}/${f.key}"].orEmpty().trim() != if (f.secret) "" else f.value.trim() }
    }

    fun body(): Map<String, Any?> {
        val d = base ?: return emptyMap()
        return buildMap {
            put("api_key", apiKey.trim().ifEmpty { null })
            put("remove_key", removeKey && apiKey.isBlank())
            put("sender", sender.trim())
            put("remind_days", remindDays.coerceIn(1, 30))
            if (d.providers.isNotEmpty()) {
                put("country", country)
                put("provider", provider)
                put("enabled", on)
                // حقل سري فارغ: يبقى المحفوظ على الخادم
                chosen?.takeIf { !it.special }?.let { p -> put("pf", mapOf(p.id to p.fields.associate { f -> f.key to fields["${p.id}/${f.key}"].orEmpty().trim() })) }
            }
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

    // الرصيد وأسماء المرسل يعرضها TweetSMS وحده؛ غيره رصيده في لوحة المزوّد
    val hasKey = load.data?.let { it.hasKey && it.current?.special != false } == true
    LaunchedEffect(hasKey) {
        if (!hasKey) link = null else if (link == null) check(false)
    }

    fun save() {
        val body = vm.body()
        val keyChanged = vm.apiKey.isNotBlank() || vm.removeKey || vm.provider != vm.base?.provider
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
                if (f?.hasKey == true && f.current?.special != false) check(false)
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
                    RoundIcon(Lucide.RotateCcw, { vm.base?.let(vm::fill) }, size = 54.dp, label = "تراجع")
                    Button("حفظ التغييرات", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"))
                }
            }
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 130.dp) { s ->
            item(key = "link") {
                LinkCard(s, link, checking, Modifier.padding(bottom = 14.dp)) { check(true) }
            }
            if (s.providers.isNotEmpty()) {
                item(key = "gateway") { GatewayCard(vm, s, run::err, Modifier.padding(bottom = 14.dp)) }
            }
            if (vm.tweet) item(key = "connect") {
                Section(Lucide.KeyRound, if (s.providers.isEmpty()) "الربط" else "TweetSMS", Modifier.padding(bottom = 14.dp)) {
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
                    vm.chosen?.let { ProviderSite(it) }
                }
            }
            vm.chosen?.takeIf { !it.special }?.let { p ->
                item(key = "provider:${p.id}") { ProviderFields(vm, p, run::err, Modifier.padding(bottom = 14.dp)) }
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
                                text.text, style = Theme.t.caption, color = c.textFaint, maxLines = 2, overflow = TextOverflow.Ellipsis,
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
                        Button("إرسال", { sendTest() }, icon = Lucide.Send, loading = run.isBusy("test"), enabled = valid && s.ready)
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

/** حالة الإرسال: المزوّد وهل ضبطه كامل والرسائل تعمل، ومع TweetSMS رصيده والمرسل وزر الفحص */
@Composable
private fun LinkCard(s: SmsSettings, link: SmsLink?, checking: Boolean, modifier: Modifier, onCheck: () -> Unit) {
    val c = Theme.c
    val tweet = s.current?.special != false
    val stopped = s.enabled == false
    val tint = when {
        !s.ready -> c.warning
        stopped -> c.textDim
        !tweet || link?.ok == true -> c.success
        link == null -> c.info
        else -> c.danger
    }
    val title = when {
        !s.ready -> if (s.providers.isEmpty()) "غير مربوط" else "غير مضبوط"
        stopped -> "الرسائل متوقفة"
        !tweet -> "مفعّلة"
        link == null -> if (checking) "جارٍ الفحص…" else "مربوط"
        link.ok -> "الربط يعمل"
        else -> "تعذّر الاتصال"
    }
    Glass(modifier.fillMaxWidth(), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(if (!s.ready || stopped || link?.ok == false) Lucide.Unplug else Lucide.ShieldCheck, tint, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.current?.name ?: if (s.providers.isEmpty()) "TweetSMS" else "مزوّد الرسائل", style = Theme.t.label, color = c.textDim)
                Text(title, style = Theme.t.heading, color = c.text, maxLines = 1)
            }
            if (tweet && s.hasKey) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    if (checking) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = tint, strokeWidth = 2.2.dp)
                    } else {
                        RoundIcon(Lucide.RefreshCw, onCheck, tint = tint, label = "تحديث الرصيد")
                    }
                }
            }
        }
        if (!s.ready && s.missing.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Chips { s.missing.forEach { Tag(it, c.warning, icon = Lucide.TriangleAlert) } }
        }
        if (tweet && s.hasKey) {
            Spacer(Modifier.height(14.dp))
            Hairline()
            Spacer(Modifier.height(12.dp))
            Row {
                Figure(link?.balance ?: if (checking) "…" else "—", "رصيد الرسائل", Modifier.weight(1f), color = if (link?.ok == true) c.text else c.textDim)
                Figure(s.sender.ifBlank { "—" }, "المرسل", Modifier.weight(1f))
            }
            if (link?.ok == false) {
                Spacer(Modifier.height(10.dp))
                Text(link.message, style = Theme.t.caption, color = c.danger)
            }
        }
    }
}

/** تشغيل الرسائل، والدولة التي تُرسل إليها، والمزوّد */
@Composable
private fun GatewayCard(vm: SmsSettingsModel, s: SmsSettings, err: (String) -> String?, modifier: Modifier) {
    var pick by remember { mutableStateOf(false) }
    Section(Lucide.Globe, "مزوّد الرسائل", modifier) {
        Spacer(Modifier.height(14.dp))
        ToggleRow("تشغيل الرسائل النصية", vm.on, { vm.on = it }, icon = Lucide.MessageSquare)
        Spacer(Modifier.height(12.dp))
        SearchPicker(
            "الدولة", s.countries, s.countries.firstOrNull { it.code == vm.country }, SmsCountry::name, { vm.country = it.code },
            icon = Lucide.MapPin, error = err("country"), detail = { Fmt.ltr("+${it.dial}") }, hay = { "${it.name} ${it.en} ${it.code} +${it.dial}" },
        )
        Spacer(Modifier.height(12.dp))
        PickerBox("المزوّد", vm.chosen?.name, "اختر المزوّد", icon = Lucide.Send, error = err("provider")) { pick = true }
    }
    if (pick) ProviderSheet(s.providers, vm.country, vm.provider, { pick = false }) { vm.provider = it.id; pick = false }
}

/** المزوّدون في ثلاث مجموعات: مزوّدو الدولة، ثم العالميون، ثم بوابة مخصصة */
internal fun providerGroups(all: List<SmsProvider>, country: String): List<Pair<String, List<SmsProvider>>> = listOf(
    "مزوّدو دولتك" to all.filter { !it.custom && country in it.countries },
    "مزوّدون عالميون (كل الدول)" to all.filter { !it.custom && it.countries.isEmpty() },
    "غير ذلك" to all.filter { it.custom },
).filter { it.second.isNotEmpty() }

@Composable
private fun ProviderSheet(all: List<SmsProvider>, country: String, selected: String, onDismiss: () -> Unit, onPick: (SmsProvider) -> Unit) {
    val c = Theme.c
    val groups = remember(all, country) {
        val g = providerGroups(all, country)
        // المزوّد المحفوظ لدولة أخرى يبقى ظاهراً حتى يُختار غيره
        val lost = all.firstOrNull { it.id == selected && g.none { (_, list) -> it in list } }
        if (lost == null) g else listOf("المزوّد الحالي" to listOf(lost)) + g
    }
    Sheet("المزوّد", onDismiss) {
        groups.forEachIndexed { i, (title, list) ->
            Text(title, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, top = if (i == 0) 0.dp else 14.dp, bottom = 4.dp))
            list.forEach { p -> PickerRow(p.name, p.id == selected, siteName(p.site).ifBlank { null }?.let(Fmt::ltr)) { onPick(p) } }
        }
    }
}

private fun siteName(url: String): String = url.substringAfter("://").removePrefix("www.").trimEnd('/')

/** بيانات المزوّد كما يصفها الخادم؛ الحقل السري المحفوظ يظهر نقاطاً ولا يُعرض */
@Composable
private fun ProviderFields(vm: SmsSettingsModel, p: SmsProvider, err: (String) -> String?, modifier: Modifier) {
    val c = Theme.c
    Section(Lucide.KeyRound, p.name, modifier) {
        p.fields.forEachIndexed { i, f ->
            val key = "${p.id}/${f.key}"
            val value = vm.fields[key].orEmpty()
            val label = if (f.optional) "${f.label} (اختياري)" else f.label
            Spacer(Modifier.height(if (i == 0) 14.dp else 12.dp))
            if (f.options.isNotEmpty()) {
                Picker(label, f.options, f.options.firstOrNull { it.key == value }, KeyLabel::label, { vm.fields[key] = it.key }, error = err("pf_${f.key}"))
            } else {
                Field(
                    value, { v -> vm.fields[key] = v.take(if (f.multiline) 2000 else f.max) }, label, password = f.secret, ltr = true,
                    singleLine = !f.multiline, minLines = if (f.multiline) 3 else 1, error = err("pf_${f.key}"),
                    placeholder = if (f.secret && f.stored) SavedSecret else f.placeholder.ifBlank { null },
                )
            }
            if (f.hint.isNotBlank()) Text(f.hint, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.padding(start = 6.dp, top = 5.dp))
        }
        ProviderSite(p)
    }
}

/** موقع المزوّد (الحساب وبيانات الربط)، يفتح في متصفح الهاتف */
@Composable
private fun ProviderSite(p: SmsProvider) {
    val context = LocalContext.current
    if (p.site.isBlank()) return
    Spacer(Modifier.height(12.dp))
    ActionChip(Fmt.ltr(siteName(p.site)), Lucide.ExternalLink, { Launch.web(context, p.site) }, tint = Theme.c.info)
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
            IconOrb(icon, tint, size = 32.dp)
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
            .choice(on, c.success, shape)
            .pressable(haptic = false, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (on) Lucide.CircleCheck else Lucide.BadgeCheck, null, tint = if (on) c.success else c.textFaint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(Fmt.iso(name), style = Theme.t.mono, color = if (on) c.success else c.text, maxLines = 1)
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
            IconOrb(Lucide.FileText, c.primary, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(smsTokens(t.body, c.primary), style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(6.dp))
            RoundIcon(Lucide.Trash2, onDelete, tint = c.danger, size = 38.dp, label = "حذف")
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
