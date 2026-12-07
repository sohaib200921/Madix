package com.madixnexus.android.ui.screens.ops

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.double
import com.madixnexus.android.core.long
import com.madixnexus.android.core.str
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.PickedSub
import com.madixnexus.android.data.SmsDetail
import com.madixnexus.android.data.SmsInfo
import com.madixnexus.android.data.SmsPage
import com.madixnexus.android.data.SmsRow
import com.madixnexus.android.data.SmsTemplate
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DateTimeField
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.PickerChip
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.SmsLogR
import com.madixnexus.android.ui.nav.SmsMessageR
import com.madixnexus.android.ui.nav.SmsR
import com.madixnexus.android.ui.nav.SmsSettingsR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.ceil

// ---------------------------------------------------------------------
// أدوات الرسائل (مطابقة لما يحسبه الخادم)
// ---------------------------------------------------------------------

/** رقم جوال بصيغة 9725XXXXXXXX، أو null إن لم يكن صالحاً */
internal fun smsNumber(raw: String): String? {
    var s = buildString {
        raw.forEach { ch ->
            when (ch) {
                in '٠'..'٩' -> append('0' + (ch - '٠'))
                in '۰'..'۹' -> append('0' + (ch - '۰'))
                in '0'..'9' -> append(ch)
            }
        }
    }
    if (s.startsWith("00")) s = s.drop(2)
    if (s.startsWith("970") || s.startsWith("972")) s = s.drop(3)
    s = s.trimStart('0')
    return if (Regex("^5\\d{8}$").matches(s)) "972$s" else null
}

/** عدد المقاطع: 70 حرفاً للنص العربي و160 للاتيني */
internal fun smsSegments(text: String): Int {
    val len = text.codePointCount(0, text.length)
    if (len == 0) return 0
    val unicode = text.any { it.code > 0x7F }
    return ceil(len / if (unicode) 70.0 else 160.0).toInt()
}

/** الأرقام اليدوية: الصالحة (بلا تكرار) وغير الصالحة */
private fun numbersState(text: String): Pair<Int, Int> {
    val ok = mutableSetOf<String>()
    var bad = 0
    text.split(Regex("[\\s,،;]+")).filter { it.isNotBlank() }.forEach { p ->
        val n = smsNumber(p)
        if (n != null) ok += n else bad++
    }
    return ok.size to bad
}

/** معاينة بقيم مثال */
internal fun smsPreview(text: String, network: String, currency: String): String = text
    .replace("{الاسم}", "أحمد خالد")
    .replace("{اسم_المستخدم}", "ahmad")
    .replace("{الباقة}", "باقة 20M")
    .replace("{تاريخ_الانتهاء}", LocalDate.now().plusDays(3).toString())
    .replace("{الأيام_المتبقية}", "3")
    .replace("{المستحق}", "50 $currency")
    .replace("{الشبكة}", network)

private val Token = Regex("\\{[^{}\\s]+\\}")

/** تلوين المتغيرات {…} داخل النص */
internal fun smsTokens(text: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    Token.findAll(text).forEach { addStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold), it.range.first, it.range.last + 1) }
}

@Suppress("DEPRECATION") // يرافق حقل الرسالة بالقيمة؛ انظر HANDOFF (مطبّات معروفة)
internal class SmsTokenHighlight(private val color: Color) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText = TransformedText(smsTokens(text.text, color), OffsetMapping.Identity)
    override fun equals(other: Any?): Boolean = other is SmsTokenHighlight && other.color == color
    override fun hashCode(): Int = color.hashCode()
}

/** إدراج متغير عند موضع المؤشر (أو مكان التحديد) ضمن الحد الأقصى للطول */
internal fun TextFieldValue.withToken(token: String, max: Int): TextFieldValue {
    val a = minOf(selection.start, selection.end).coerceIn(0, text.length)
    val b = maxOf(selection.start, selection.end).coerceIn(0, text.length)
    val next = text.substring(0, a) + token + text.substring(b)
    return if (next.length <= max) TextFieldValue(next, TextRange(a + token.length)) else this
}

private fun audienceIcon(key: String): ImageVector = when (key) {
    "all" -> Lucide.Users
    "active" -> Lucide.UserCheck
    "expiring" -> Lucide.Hourglass
    "expired" -> Lucide.CalendarClock
    "suspended" -> Lucide.Pause
    "pick" -> Lucide.UserPlus
    else -> Lucide.Phone
}

private fun kindIcon(kind: String): ImageVector = when (kind) {
    "auto" -> Lucide.CalendarClock
    "test" -> Lucide.Send
    else -> Lucide.MessageSquare
}

private fun kindLabel(kind: String): String = when (kind) {
    "auto" -> "تلقائية"
    "test" -> "تجريبية"
    else -> "يدوية"
}

private val PickedSaver = listSaver<List<PickedSub>, String>(
    save = { list -> list.flatMap { listOf(it.id, it.label, it.sub, it.phone) } },
    restore = { flat -> flat.chunked(4).map { PickedSub(it[0], it[1], it[2], it[3]) } },
)

private data class SmsCount(val subscribers: Int, val numbers: Int, val invalid: Int, val total: Int)

// ---------------------------------------------------------------------
// إرسال رسالة
// ---------------------------------------------------------------------

/** إرسال رسالة نصية: المستلمون حسب الحالة والباقة والمنطقة والجهاز أو اختياراً، مع القوالب والمتغيرات والجدولة */
@Composable
fun SmsScreen(text: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val s by app.session.state.collectAsState()
    val (state, loader) = rememberLoader("sms") { app.repo.smsInfo() }
    val load by state
    var audience by rememberSaveable { mutableStateOf("all") }
    var plan by rememberSaveable { mutableStateOf<Long?>(null) }
    var area by rememberSaveable { mutableStateOf<Long?>(null) }
    var router by rememberSaveable { mutableStateOf<Long?>(null) }
    var picked by rememberSaveable(stateSaver = PickedSaver) { mutableStateOf(emptyList()) }
    var numbers by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        val t = text?.take(1000).orEmpty()
        mutableStateOf(TextFieldValue(t, TextRange(t.length)))
    }
    var later by rememberSaveable { mutableStateOf(false) }
    var at by rememberSaveable { mutableStateOf("") }
    var keep by rememberSaveable { mutableStateOf(false) }
    var keepName by rememberSaveable { mutableStateOf("") }
    var count by remember { mutableStateOf<SmsCount?>(null) }
    var counting by remember { mutableStateOf(false) }
    var balance by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }
    RefreshOnReturn { loader.refresh(silent = true) }

    val d = load.data
    val narrow = audience != "pick" && audience != "none"
    val filters: Map<String, Any?> = mapOf(
        "state" to audience,
        "plan" to plan.takeIf { narrow }, "area" to area.takeIf { narrow }, "router" to router.takeIf { narrow },
        "pick" to picked.map { it.id }.takeIf { audience == "pick" },
        "numbers" to numbers.trim().ifEmpty { null },
    )
    LaunchedEffect(filters, d != null) {
        if (d == null) return@LaunchedEffect
        counting = true
        delay(400)
        count = runCatching {
            val j = app.repo.smsCount(filters)
            SmsCount(j.long("subscribers")?.toInt() ?: 0, j.long("numbers")?.toInt() ?: 0, j.long("invalid")?.toInt() ?: 0, j.long("total")?.toInt() ?: 0)
        }.getOrNull()
        counting = false
    }
    LaunchedEffect(d?.configured) {
        if (d?.configured != true) return@LaunchedEffect
        balance = runCatching { app.repo.smsStatus() }.fold(
            { j -> j.double("balance")?.let { Fmt.num(it) } ?: j.str("balance_text") ?: "—" },
            { "—" },
        )
    }
    val text = body.text
    val segments = smsSegments(text)
    val total = count?.total ?: 0

    fun send() {
        val date = at.substringBefore(' ', "")
        val time = at.substringAfter(' ', "")
        run.run("send", onDone = { r ->
            body = TextFieldValue("")
            picked = emptyList()
            numbers = ""
            later = false
            at = ""
            keep = false
            keepName = ""
            loader.refresh(silent = true)
            r.newId?.let { nav.navigate(SmsMessageR(it)) }
        }) {
            app.repo.smsSend(
                filters + mapOf(
                    "body" to text.trim(), "schedule" to later, "date" to date.takeIf { later }, "time" to time.takeIf { later },
                    "template_name" to keepName.trim().takeIf { keep && it.isNotEmpty() },
                ),
            )
        }
    }

    Screen(
        "رسالة نصية",
        subtitle = d?.sender?.takeIf { it.isNotBlank() },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (d?.can?.log == true) RoundIcon(Lucide.History, { nav.navigate(SmsLogR) })
            if (d?.can?.manage == true) RoundIcon(Lucide.Settings, { nav.navigate(SmsSettingsR) })
        },
        spacing = 0.dp,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 110.dp) { info ->
            item(key = "status") {
                SmsStatus(info, balance, Modifier.padding(bottom = 14.dp)) { nav.navigate(SmsSettingsR) }
            }
            item(key = "to-title") {
                SectionTitle("المستلمون") {
                    if (count != null || counting) {
                        Tag(if (counting && count == null) "…" else "${Fmt.int(total)} مستلم", if (total > 0) c.primary else c.textDim, icon = Lucide.Users)
                    }
                }
            }
            item(key = "audience") {
                Rail(
                    info.states, { it.key == audience }, { it.label }, { audience = it.key },
                    Modifier.padding(bottom = 10.dp), icon = { audienceIcon(it.key) }, small = true,
                )
            }
            if (narrow && (info.plans.isNotEmpty() || info.areas.isNotEmpty() || info.routers.isNotEmpty())) {
                item(key = "narrow") {
                    Row(Modifier.padding(bottom = 10.dp)) {
                        Chips {
                            if (info.plans.isNotEmpty()) {
                                PickerChip("الباقة", info.plans, info.plans.firstOrNull { it.id == plan }, IdName::name, { plan = it.id }, icon = Lucide.Package, allowNone = "كل الباقات", onNone = { plan = null })
                            }
                            if (info.areas.isNotEmpty()) {
                                PickerChip("المنطقة", info.areas, info.areas.firstOrNull { it.id == area }, IdName::name, { area = it.id }, icon = Lucide.MapPin, allowNone = "كل المناطق", onNone = { area = null })
                            }
                            if (info.routers.isNotEmpty()) {
                                PickerChip("جهاز MikroTik", info.routers, info.routers.firstOrNull { it.id == router }, IdName::name, { router = it.id }, icon = Lucide.Router, allowNone = "كل الأجهزة", onNone = { router = null })
                            }
                        }
                    }
                }
            }
            if (audience == "pick") {
                item(key = "pick") {
                    PickBox(picked, Modifier.padding(bottom = 10.dp), onAdd = { p -> if (picked.none { it.id == p.id }) picked = picked + p }) { p -> picked = picked - p }
                }
            }
            item(key = "numbers") {
                Column(Modifier.padding(bottom = 6.dp)) {
                    Field(
                        numbers, { numbers = it.take(5000) }, "أرقام إضافية", icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true,
                        singleLine = false, minLines = 2, error = run.err("numbers"),
                    )
                    val (ok, bad) = numbersState(numbers)
                    if (ok > 0 || bad > 0) {
                        Spacer(Modifier.height(8.dp))
                        Chips {
                            if (ok > 0) Tag("${Fmt.int(ok)} صالح", c.success, icon = Lucide.Check)
                            if (bad > 0) Tag("${Fmt.int(bad)} غير صالح", c.danger, icon = Lucide.X)
                        }
                    }
                }
            }
            count?.takeIf { it.total > 0 }?.let { n ->
                item(key = "breakdown") {
                    Text(
                        listOfNotNull(
                            n.subscribers.takeIf { it > 0 }?.let { "${Fmt.int(it)} مشترك" },
                            n.numbers.takeIf { it > 0 }?.let { "${Fmt.int(it)} رقم" },
                        ).joinToString(" · "),
                        style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 8.dp),
                    )
                }
            }
            item(key = "text-title") { SectionTitle("النص", Modifier.padding(top = 6.dp)) }
            if (info.templates.isNotEmpty()) {
                item(key = "templates") {
                    Rail(
                        info.templates, { it.body == text }, SmsTemplate::name,
                        { t -> body = TextFieldValue(t.body.take(1000), TextRange(t.body.length.coerceAtMost(1000))) },
                        Modifier.padding(bottom = 10.dp), icon = { Lucide.FileText }, small = true,
                    )
                }
            }
            item(key = "editor") {
                Column(Modifier.padding(bottom = 10.dp)) {
                    SmsEditor(body, { body = it }, run.err("body"))
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${Fmt.int(text.codePointCount(0, text.length))} حرف · ${Fmt.int(segments)} ${if (segments == 1) "مقطع" else "مقاطع"}",
                            style = Theme.t.caption, color = c.textDim, modifier = Modifier.weight(1f),
                        )
                        if (segments > 0 && total > 0) {
                            Text("≈ ${Fmt.int(segments * total)} رسالة", style = Theme.t.caption, color = c.info)
                        }
                    }
                }
            }
            if (info.placeholders.isNotEmpty()) {
                item(key = "tokens") {
                    Row(Modifier.padding(bottom = 12.dp)) {
                        Chips { info.placeholders.forEach { p -> SmsTokenChip(p) { body = body.withToken(p, 1000) } } }
                    }
                }
            }
            if (text.isNotBlank()) {
                item(key = "preview") {
                    SmsBubble(smsPreview(text, s.network?.name.orEmpty(), s.network?.currency ?: "₪"), Modifier.padding(bottom = 14.dp))
                }
            }
            item(key = "options") {
                Glass(Modifier.fillMaxWidth().padding(bottom = 14.dp), padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                    ToggleRow("إرسال في موعد لاحق", later, { later = it }, icon = Lucide.CalendarClock)
                    AnimatedVisibility(later) {
                        DateTimeField(at, { at = it }, "الموعد", Modifier.padding(top = 4.dp, bottom = 10.dp), error = run.err("date"))
                    }
                    Hairline()
                    ToggleRow("حفظ النص كقالب", keep, { keep = it }, icon = Lucide.Save)
                    AnimatedVisibility(keep) {
                        Field(keepName, { keepName = it.take(80) }, "اسم القالب", Modifier.padding(top = 4.dp, bottom = 10.dp), icon = Lucide.FileText)
                    }
                }
            }
            item(key = "send") {
                val ready = info.configured && text.isNotBlank() && total > 0 && (!later || at.isNotBlank()) && (!keep || keepName.isNotBlank())
                Button(
                    when {
                        later -> "جدولة الرسالة"
                        total > 0 -> "إرسال إلى ${Fmt.int(total)}"
                        else -> "إرسال"
                    },
                    { confirm = true }, Modifier.fillMaxWidth(), icon = if (later) Lucide.CalendarClock else Lucide.Send,
                    loading = run.isBusy("send"), enabled = ready,
                )
            }
        }
    }

    if (confirm) {
        val units = segments * total
        Confirm(
            if (later) "جدولة الرسالة إلى ${Fmt.int(total)} مستلم؟" else "إرسال الرسالة إلى ${Fmt.int(total)} مستلم؟",
            "${Fmt.int(units)} رسالة تقريباً" + if (later && at.isNotBlank()) " · ${Fmt.dateTime("$at:00")}" else "",
            confirm = if (later) "جدولة" else "إرسال", icon = Lucide.Send, onDismiss = { confirm = false },
        ) {
            confirm = false
            send()
        }
    }
}

/** حالة الربط: الرصيد واسم المرسل، أو التنبيه بعدم اكتمال الإعداد */
@Composable
private fun SmsStatus(info: SmsInfo, balance: String?, modifier: Modifier, onSettings: () -> Unit) {
    val c = Theme.c
    if (!info.configured) {
        Glass(modifier.fillMaxWidth(), tint = c.warning) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconOrb(Lucide.Unplug, c.warning, size = 40.dp, iconSize = 19.dp)
                Spacer(Modifier.width(12.dp))
                Text("خدمة الرسائل غير مهيّأة", style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
                if (info.can.manage) Button("الإعدادات", onSettings, icon = Lucide.Settings, tone = Tone.Neutral, height = 40.dp)
            }
        }
        return
    }
    Glass(modifier.fillMaxWidth(), tint = c.success) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Banknote, c.success, size = 40.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("رصيد الرسائل", style = Theme.t.label, color = c.textDim)
                Text(balance ?: "…", style = Theme.t.number, color = c.text, maxLines = 1)
            }
            if (info.sender.isNotBlank()) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("المرسل", style = Theme.t.caption, color = c.textDim)
                    Text(info.sender, style = Theme.t.mono, color = c.text, maxLines = 1)
                }
            }
        }
    }
}

/** اختيار مشتركين بالبحث، والمختارون شرائح تُزال بلمسة */
@Composable
private fun PickBox(picked: List<PickedSub>, modifier: Modifier, onAdd: (PickedSub) -> Unit, onRemove: (PickedSub) -> Unit) {
    val app = LocalApp.current
    val c = Theme.c
    var q by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PickedSub>>(emptyList()) }
    LaunchedEffect(q) {
        val v = q.trim()
        if (v.length < 2) {
            results = emptyList()
            return@LaunchedEffect
        }
        delay(320)
        results = runCatching { app.repo.smsRecipients(v).items }.getOrDefault(emptyList())
    }
    Column(modifier.fillMaxWidth()) {
        SearchBox(q, { q = it }, label = "اسم المشترك أو هاتفه")
        AnimatedVisibility(results.isNotEmpty()) {
            Column(
                Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surfaceHigh)
                    .border(1.dp, c.stroke, RoundedCornerShape(16.dp)),
            ) {
                val shown = results.take(8)
                shown.forEachIndexed { i, r ->
                    val on = picked.any { it.id == r.id }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .pressable(haptic = false) { if (on) onRemove(picked.first { it.id == r.id }) else onAdd(r) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (on) Lucide.CircleCheck else Lucide.UserPlus, null, tint = if (on) c.success else c.textFaint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.label, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOf(r.sub, r.phone).filter { it.isNotBlank() }.joinToString(" · "), style = Theme.t.caption, color = c.textDim, maxLines = 1)
                        }
                    }
                    if (i < shown.lastIndex) Hairline()
                }
            }
        }
        if (picked.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Chips { picked.forEach { p -> ClearChip(p.label, c.primary, icon = Lucide.User) { onRemove(p) } } }
        }
    }
}

/** محرر النص: المتغيرات ملوّنة، والإدراج عند موضع المؤشر */
@Composable
internal fun SmsEditor(value: TextFieldValue, onChange: (TextFieldValue) -> Unit, error: String?, modifier: Modifier = Modifier, max: Int = 1000, minLines: Int = 5) {
    val c = Theme.c
    var focused by remember { mutableStateOf(false) }
    val border = when {
        error != null -> c.danger
        focused -> c.primary
        else -> c.stroke
    }
    val highlight = remember(c.primary) { SmsTokenHighlight(c.primary) }
    Column(modifier.fillMaxWidth()) {
        @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
        BasicTextField(
            value = value,
            onValueChange = { v ->
                when {
                    v.text.length <= max -> onChange(v)
                    // لصق نص أطول: يُقتطع حتى الحد، أما الكتابة بعد بلوغه فتُهمل
                    value.text.length < max -> {
                        val t = v.text.take(max)
                        onChange(TextFieldValue(t, TextRange(minOf(v.selection.end, t.length))))
                    }
                }
            },
            minLines = minLines,
            textStyle = Theme.t.body.copy(color = c.text, fontSize = Theme.t.body.fontSize * 1.07f, textDirection = TextDirection.Content),
            cursorBrush = SolidColor(c.primary),
            visualTransformation = highlight,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.surfaceHigh)
                .border(if (focused) 1.5.dp else 1.dp, border, RoundedCornerShape(16.dp))
                .onFocusChanged { focused = it.isFocused }
                .padding(14.dp),
        )
        if (error != null) Text(error, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 5.dp))
    }
}

@Composable
internal fun SmsTokenChip(token: String, onClick: () -> Unit) {
    val c = Theme.c
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c.primary.copy(alpha = 0.10f))
            .border(1.dp, c.primary.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(token.trim('{', '}').replace('_', ' '), style = Theme.t.caption, color = c.primary, maxLines = 1)
    }
}

/** فقاعة رسالة كما تصل إلى الهاتف */
@Composable
internal fun SmsBubble(text: String, modifier: Modifier = Modifier, label: String? = "معاينة") {
    val c = Theme.c
    Column(modifier.fillMaxWidth()) {
        if (label != null) Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Box(
            Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp))
                .background(c.brandBrush)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(text, style = Theme.t.body, color = Color.White)
        }
    }
}

// ---------------------------------------------------------------------
// سجل الرسائل
// ---------------------------------------------------------------------

private val SmsKinds = listOf("" to "الكل", "manual" to "يدوية", "auto" to "تلقائية", "test" to "تجريبية")

/** سجل الرسائل: إحصاء الشهر، والبحث بالنص أو الرقم أو الاسم، والتصفية بالنوع */
@Composable
fun SmsLogScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val pager = rememberPager("sms-log", mapOf("q" to "", "kind" to "")) { page, f ->
        val r = app.repo.smsLog(page, f.s("q"), f.s("kind"))
        PageResult(r.items, r.hasMore, r.total, if (page == 1) r else null)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val meta = st.extra as? SmsPage
    RefreshOnReturn { pager.refresh(silent = true) }

    Screen(
        "سجل الرسائل",
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = {
            if (s.can("sms.send")) {
                RoundIcon(Lucide.Send, {
                    nav.navigate(SmsR()) {
                        launchSingleTop = true
                        popUpTo<SmsR>()
                    }
                }, tint = c.primary)
            }
        },
        spacing = 0.dp,
    ) {
        meta?.stats?.let { stats ->
            item(key = "stats") {
                Column(Modifier.padding(bottom = 12.dp)) {
                    Text("هذا الشهر", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(Lucide.CircleCheck, "أُرسلت", Fmt.int(stats.sent), c.success, Modifier.weight(1f))
                        StatTile(Lucide.CircleX, "فشلت", Fmt.int(stats.failed), if (stats.failed > 0) c.danger else c.textDim, Modifier.weight(1f))
                        StatTile(Lucide.MessageSquare, "رسائل محتسبة", Fmt.int(stats.units), c.info, Modifier.weight(1f))
                    }
                }
            }
        }
        item(key = "kinds") { FilterChips(SmsKinds, f.s("kind"), { pager.filter("kind", it) }, Modifier.padding(bottom = 10.dp)) }
        item(key = "search") { SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }, Modifier.padding(bottom = 12.dp), label = "النص أو الرقم أو الاسم") }
        paged(st, pager::more, pager::retry, Lucide.MessageSquare, if (f.s("q").isNotBlank() || f.s("kind").isNotBlank()) "لا توجد نتائج" else "لا رسائل", key = { it.id }) { m ->
            SmsCard(m, Modifier.padding(bottom = 8.dp)) { nav.navigate(SmsMessageR(m.id)) }
        }
    }
}

/** موعد الإرسال المجدول ما زال قادماً */
private fun upcoming(at: String?): Boolean = Fmt.parse(at)?.isAfter(LocalDateTime.now()) == true

@Composable
private fun SmsCard(m: SmsRow, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val status = Status.sms(c, m.status)
    val scheduled = m.status == "queued" && upcoming(m.scheduled)
    Glass(modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(20.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(kindIcon(m.kind), status.color, size = 40.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(m.audience?.takeIf { it.isNotBlank() } ?: kindLabel(m.kind), style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(kindLabel(m.kind), m.employee, Fmt.ago(m.createdAt)).joinToString(" · "),
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (scheduled) Tag("مجدولة", c.violet, icon = Lucide.CalendarClock) else Tag(status.label, status.color)
        }
        Spacer(Modifier.height(10.dp))
        Text(smsTokens(m.body, c.primary), style = Theme.t.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Mini(Lucide.Users, Fmt.int(m.recipients), c.textDim)
            Mini(Lucide.CircleCheck, Fmt.int(m.sent), if (m.sent > 0) c.success else c.textFaint)
            if (m.failed > 0) Mini(Lucide.CircleX, Fmt.int(m.failed), c.danger)
            if (m.segments > 1) Mini(Lucide.Layers, "× ${Fmt.int(m.segments)}", c.textDim)
            if (scheduled) {
                Spacer(Modifier.weight(1f))
                Text(Fmt.dateTime(m.scheduled), style = Theme.t.caption, color = c.violet, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Mini(icon: ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = Theme.t.label, color = tint, maxLines = 1)
    }
}

// ---------------------------------------------------------------------
// رسالة واحدة
// ---------------------------------------------------------------------

private val RecipientStates = listOf("" to "الكل", "sent" to "أُرسلت", "failed" to "فشلت", "pending" to "بالانتظار")

/** رسالة واحدة: النص والتقدّم والمستلمون، مع إعادة الإرسال للفاشلة */
@Composable
fun SmsMessageScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val s by app.session.state.collectAsState()
    val loader = rememberParamLoader("sms:$id", mapOf("status" to "")) { p -> app.repo.smsMessage(id, p.s("status")) }
    val load by loader.state.collectAsState()
    val p by loader.params.collectAsState()
    var retrying by remember { mutableStateOf(false) }
    RefreshOnReturn { loader.refresh(silent = true) }
    val m = load.data?.message
    // متابعة حيّة أثناء الإرسال
    val live = m != null && (m.status == "sending" || (m.status == "queued" && !upcoming(m.scheduled)))
    LaunchedEffect(live) {
        while (live) {
            delay(3500)
            loader.refresh(silent = true)
        }
    }

    Screen(
        "رسالة #$id",
        subtitle = m?.audience,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 120.dp) { d ->
            val msg = d.message
            item(key = "head") { MessageHead(d) }
            item(key = "bubble") { SmsBubble(msg.body, label = null) }
            msg.error?.takeIf { it.isNotBlank() }?.let { e ->
                item(key = "error") {
                    Glass(Modifier.fillMaxWidth(), tint = c.danger) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Lucide.CircleAlert, null, tint = c.danger, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(e, style = Theme.t.body, color = c.text)
                        }
                    }
                }
            }
            if (d.can.retry && msg.failed > 0 && msg.status != "sending") {
                item(key = "retry") {
                    Button(
                        "إعادة الإرسال إلى ${Fmt.int(msg.failed)}", { retrying = true }, Modifier.fillMaxWidth(),
                        icon = Lucide.RotateCcw, tone = Tone.Neutral, loading = run.isBusy("retry"),
                    )
                }
            }
            item(key = "rcpt-title") { SectionTitle("المستلمون") { Tag(Fmt.int(msg.recipients), c.textDim) } }
            item(key = "rcpt-filter") {
                val pending = (msg.recipients - msg.sent - msg.failed).coerceAtLeast(0)
                val counts = mapOf("" to msg.recipients, "sent" to (d.counts["sent"] ?: msg.sent), "failed" to (d.counts["failed"] ?: msg.failed), "pending" to (d.counts["pending"] ?: pending))
                FilterChips(RecipientStates.filter { it.first == "" || (counts[it.first] ?: 0) > 0 || it.first == p.s("status") }, p.s("status"), { loader.set("status", it) }, counts = counts)
            }
            item(key = "rcpt") {
                if (d.recipients.isEmpty()) {
                    Glass(Modifier.fillMaxWidth()) { Text("لا مستلمين", style = Theme.t.body, color = c.textDim) }
                } else {
                    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                        d.recipients.forEachIndexed { i, r ->
                            val sid = r.subscriberId
                            val open = sid != null && s.can("subscribers.view")
                            val tint = when (r.status) {
                                "sent" -> c.success
                                "failed" -> c.danger
                                else -> c.textDim
                            }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .then(if (open) Modifier.pressable(haptic = false) { nav.navigate(SubscriberR(sid)) } else Modifier)
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(tint))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(r.name?.takeIf { it.isNotBlank() } ?: Fmt.ltr(r.phone), style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (!r.name.isNullOrBlank()) Text(Fmt.ltr(r.phone), style = Theme.t.caption, color = c.textDim, maxLines = 1)
                                }
                                Text(
                                    when (r.status) {
                                        "sent" -> "أُرسلت"
                                        "failed" -> "فشلت"
                                        else -> "بالانتظار"
                                    },
                                    style = Theme.t.label, color = tint,
                                )
                            }
                            if (i < d.recipients.lastIndex) Hairline()
                        }
                    }
                }
            }
        }
    }

    if (retrying) {
        val msg = load.data?.message
        Confirm("إعادة الإرسال إلى ${Fmt.int(msg?.failed ?: 0)} مستلم؟", confirm = "إعادة الإرسال", icon = Lucide.RotateCcw, onDismiss = { retrying = false }) {
            retrying = false
            run.run("retry", onDone = { r ->
                r.newId?.let {
                    nav.navigate(SmsMessageR(it)) { popUpTo<SmsMessageR> { inclusive = true } }
                }
            }) { app.repo.smsRetry(id) }
        }
    }
}

@Composable
private fun MessageHead(d: SmsDetail) {
    val c = Theme.c
    val m = d.message
    val scheduled = m.status == "queued" && upcoming(m.scheduled)
    val status = Status.sms(c, m.status)
    val tint = if (scheduled) c.violet else status.color
    Glass(Modifier.fillMaxWidth(), tint = tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(if (scheduled) Lucide.CalendarClock else kindIcon(m.kind), tint, size = 52.dp, iconSize = 24.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(if (scheduled) "مجدولة" else status.label, style = Theme.t.title, color = tint)
                Text(
                    if (scheduled) Fmt.dateTime(m.scheduled) else listOfNotNull(kindLabel(m.kind), m.employee, Fmt.ago(m.createdAt)).joinToString(" · "),
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val done = m.sent + m.failed
        if (m.status == "sending" && m.recipients > 0) {
            Spacer(Modifier.height(14.dp))
            Meter((done.toFloat() / m.recipients).coerceIn(0f, 1f), Modifier.fillMaxWidth(), color = c.info, height = 6.dp)
        }
        Spacer(Modifier.height(14.dp))
        Hairline()
        Spacer(Modifier.height(12.dp))
        Row {
            Column(Modifier.weight(1f)) {
                Text(Fmt.int(m.recipients), style = Theme.t.number, color = c.text)
                Text("مستلم", style = Theme.t.caption, color = c.textDim)
            }
            Column(Modifier.weight(1f)) {
                Text(Fmt.int(m.sent), style = Theme.t.number, color = if (m.sent > 0) c.success else c.textDim)
                Text("أُرسلت", style = Theme.t.caption, color = c.textDim)
            }
            Column(Modifier.weight(1f)) {
                Text(Fmt.int(m.failed), style = Theme.t.number, color = if (m.failed > 0) c.danger else c.textDim)
                Text("فشلت", style = Theme.t.caption, color = c.textDim)
            }
            Column(Modifier.weight(1f)) {
                Text(Fmt.int(d.segments), style = Theme.t.number, color = c.text)
                Text(if (d.segments == 1) "مقطع" else "مقاطع", style = Theme.t.caption, color = c.textDim)
            }
        }
    }
}
