package com.madixnexus.android.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.ActionResult
import com.madixnexus.android.data.TelegramData
import com.madixnexus.android.data.TgChat
import com.madixnexus.android.data.TgLink
import com.madixnexus.android.data.TgStaff
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.ListRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.MiniAction
import com.madixnexus.android.ui.components.PickerChip
import com.madixnexus.android.ui.components.Runner
import com.madixnexus.android.ui.components.SavedSecret
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.Switch
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TimeField
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.nav.TelegramLinksR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.screens.network.Banner
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

// ---------------------------------------------------------------------
// بوت تيليجرام: الإدارة والتقارير المجدولة وخدمة الزبائن
// الحقول بأسماء نموذج الموقع (notify__telegram_token ...) وتُحفظ كلها معاً
// ---------------------------------------------------------------------

class TelegramModel : ViewModel() {
    var ready = false
    val values = mutableStateMapOf<String, String>()

    fun fill(d: TelegramData) {
        ready = true
        RemoveToken.values.forEach { values.remove(it) }
        values.putAll(d.values)
    }

    /** النموذج كاملاً كما في الموقع، ومعه إزالة رمز محفوظ إن طُلبت ولم يُكتب مكانه رمز جديد */
    fun body(d: TelegramData): Map<String, String> {
        val form = d.values.keys.associateWith { k -> (values[k] ?: "").trim() }
        return form + RemoveToken.filter { (token, flag) -> form[token].isNullOrEmpty() && values[flag] == "1" }.values.associateWith { "1" }
    }
}

private const val Enabled = "notify__telegram_enabled"
private const val Token = "notify__telegram_token"
private const val Chat = "notify__telegram_chat"
private const val CustomerToken = "telegram__customer_token"
private const val Actions = "telegram__actions"

/** حقل الرمز، وخيار إزالته في نموذج الموقع */
private val RemoveToken = mapOf(Token to "remove_token", CustomerToken to "remove_customer_token")

@Composable
fun TelegramScreen() {
    val app = LocalApp.current
    val c = Theme.c
    val nav = LocalNav.current
    val run = rememberRunner()
    val vm: TelegramModel = viewModel(key = "telegram")
    val (state, loader) = rememberLoader("telegram") { app.repo.telegram() }
    val load by state
    val data = load.data
    var chats by remember { mutableStateOf<List<TgChat>>(emptyList()) }
    var month by rememberSaveable { mutableStateOf("") }
    var unlink by remember { mutableStateOf<TgStaff?>(null) }

    LaunchedEffect(data) {
        val d = data ?: return@LaunchedEffect
        if (!vm.ready) vm.fill(d)
    }
    val v = vm.values
    fun set(key: String, value: String) { v[key] = value }
    fun flag(key: String) = v[key] == "1"

    Screen(
        "بوت تيليجرام", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (data != null) ({
            ActionBar {
                Button("حفظ", {
                    val body = vm.body(data)
                    run.run(key = "save", onDone = { loader.refresh(silent = true) { vm.fill(it) } }) { app.repo.telegramSave(body) }
                }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"))
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 150.dp) { d ->
            item(key = "status") {
                StatusCard(d, flag(Enabled), run,
                    onConnect = { run.run(key = "connect", onDone = { loader.refresh(silent = true) }) { app.repo.telegramConnect() } },
                    onTest = { run.run(key = "test") { app.repo.telegramTest(v[Token].orEmpty().trim(), v[Chat].orEmpty().trim()) } },
                    onLinks = { nav.navigate(TelegramLinksR) },
                )
            }
            item(key = "setup") {
                Panel(Lucide.Bot, "البوت") {
                    ToggleRow("تفعيل البوت والتنبيهات", flag(Enabled), { set(Enabled, if (it) "1" else "0") })
                    Spacer(Modifier.height(12.dp))
                    TokenField(Token, "رمز البوت (Bot Token)", "123456789:AA...", d, v, ::set, run.err(Token))
                    Spacer(Modifier.height(12.dp))
                    Field(v[Chat].orEmpty(), { set(Chat, it) }, "معرّفات المحادثات (Chat ID)", icon = Lucide.MessageCircle, ltr = true, error = run.err(Chat))
                    Spacer(Modifier.height(8.dp))
                    ActionChip("اكتشاف المحادثات", Lucide.Search, {
                        run.fetch(key = "detect", block = { app.repo.telegramDetect(v[Token].orEmpty().trim()) }) { r -> chats = r.chats }
                    }, enabled = run.busy == null)
                    AnimatedVisibility(chats.isNotEmpty()) {
                        Column(Modifier.padding(top = 10.dp)) {
                            Chips {
                                val current = v[Chat].orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
                                chats.forEach { ch ->
                                    val on = ch.id in current
                                    ActionChip(ch.name.ifBlank { ch.id }, if (ch.type == "private") Lucide.User else Lucide.Users, {
                                        set(Chat, (if (on) current - ch.id else current + ch.id).joinToString(", "))
                                    }, tint = if (on) c.success else c.primary)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ToggleRow("الرد على الأوامر (التقارير، أجهزة MikroTik، فحص الكروت، المشتركين...)", flag("telegram__commands"), { set("telegram__commands", if (it) "1" else "0") })
                    if (Actions in d.values) {
                        Spacer(Modifier.height(12.dp))
                        ToggleRow("أوامر التنفيذ للموظفين المربوطين (توليد كروت مع PDF، إيقاف كرت، تجديد اشتراك، إعادة تشغيل جهاز MikroTik)", flag(Actions), { set(Actions, if (it) "1" else "0") })
                    }
                }
            }
            item(key = "reports") {
                Panel(Lucide.CalendarClock, "التقارير التلقائية") {
                    Schedule("التقرير اليومي", "telegram__report_daily", v, ::set, run, "daily", app.repo::telegramReport) {
                        TimeField(v["telegram__daily_time"].orEmpty(), { set("telegram__daily_time", it) }, error = run.err("telegram__daily_time") != null)
                    }
                    d.ai?.let { ai ->
                        if ("telegram__ai_summary" in d.values) {
                            Spacer(Modifier.height(10.dp))
                            Glass(Modifier.fillMaxWidth(), tint = c.violet) {
                                ToggleRow("تحليل ذكي في التقرير اليومي", flag("telegram__ai_summary"), { set("telegram__ai_summary", if (it) "1" else "0") }, icon = Lucide.Sparkles)
                                Spacer(Modifier.height(6.dp))
                                Tag(ai.label, if (ai.available) c.violet else c.textFaint, icon = Lucide.Sparkles)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val days = d.days.ifEmpty { listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت") }
                    Schedule("التقرير الأسبوعي", "telegram__report_weekly", v, ::set, run, "weekly", app.repo::telegramReport) {
                        PickerChip(
                            "اليوم", days.indices.toList(), v["telegram__weekly_day"]?.toIntOrNull()?.takeIf { it in days.indices }, { days[it] },
                            { set("telegram__weekly_day", it.toString()) }, icon = Lucide.CalendarDays,
                        )
                        Spacer(Modifier.width(8.dp))
                        TimeField(v["telegram__weekly_time"].orEmpty(), { set("telegram__weekly_time", it) }, error = run.err("telegram__weekly_time") != null)
                    }
                    Spacer(Modifier.height(10.dp))
                    Schedule("التقرير الشهري", "telegram__report_monthly", v, ::set, run, "monthly", app.repo::telegramReport) {
                        Text("أول كل شهر", style = Theme.t.caption, color = c.textDim)
                        Spacer(Modifier.width(8.dp))
                        TimeField(v["telegram__monthly_time"].orEmpty(), { set("telegram__monthly_time", it) }, error = run.err("telegram__monthly_time") != null)
                    }
                    d.monthlyPdf?.let { pdf ->
                        // الشهر المرسل الآن: السابق الكامل ما لم يُختر غيره
                        val picked = pdf.months.firstOrNull { it.key == month } ?: pdf.months.getOrNull(1) ?: pdf.months.firstOrNull()
                        Spacer(Modifier.height(10.dp))
                        Schedule("التقرير الشهري PDF", "telegram__monthly_pdf", v, ::set, run, "monthly_pdf", { app.repo.telegramReport(it, picked?.key.orEmpty()) }, enabled = pdf.available && picked != null) {
                            PickerChip("الشهر", pdf.months, picked, { it.label }, { month = it.key }, icon = Lucide.CalendarDays)
                        }
                        if (!pdf.available) {
                            Spacer(Modifier.height(10.dp))
                            Banner(Lucide.TriangleAlert, "إنشاء التقرير الشهري غير متاح على هذا الخادم. تحقّق من دعم GD وFreeType وJPEG وخطوط Cairo.", c.warning)
                        } else if (pdf.retryAt != null) {
                            Spacer(Modifier.height(10.dp))
                            Banner(Lucide.TriangleAlert, "لم يكتمل إرسال التقرير الشهري. موعد إعادة المحاولة بعد ${Fmt.dateTime(pdf.retryAt)}", c.warning)
                        }
                    }
                }
            }
            item(key = "customers") {
                Panel(Lucide.Users, "بوت الزبائن", trailing = { if (d.customerBot.isNotBlank()) Tag(Fmt.ltr("@${d.customerBot}"), c.info) }) {
                    ToggleRow("خدمة الزبائن عبر تيليجرام (رصيد الكروت، حالة الاشتراك، ربط الحساب)", flag("telegram__customers"), { set("telegram__customers", if (it) "1" else "0") })
                    Spacer(Modifier.height(12.dp))
                    TokenField(CustomerToken, "رمز بوت منفصل للزبائن", "نفس بوت الإدارة", d, v, ::set, run.err(CustomerToken))
                    Spacer(Modifier.height(8.dp))
                    ActionChip("اختبار الرمز", Lucide.Send, {
                        run.run(key = "ctest") { app.repo.telegramCustomerTest(v[CustomerToken].orEmpty().trim()) }
                    }, enabled = run.busy == null)
                    Spacer(Modifier.height(12.dp))
                    Field(
                        v["telegram__remind_days"].orEmpty(), { s -> set("telegram__remind_days", s.filter { it in '0'..'9' }.take(2)) }, "تذكير المشترك قبل الانتهاء بـ",
                        keyboard = KeyboardType.Number, ltr = true, error = run.err("telegram__remind_days"),
                        trailing = { Text("يوم", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(horizontal = 6.dp)) },
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleRow("إرسال تذكير الانتهاء وإشعار التجديد للمشتركين المرتبطين", flag("telegram__remind"), { set("telegram__remind", if (it) "1" else "0") })
                }
            }
            val staff = d.staff
            if (staff != null && (staff.isNotEmpty() || d.values[Actions] == "1")) {
                item(key = "staff") {
                    Panel(Lucide.UserRoundCheck, "الموظفون المربوطون", trailing = { if (staff.isNotEmpty()) Tag(Fmt.int(staff.size), c.primary) }) {
                        if (staff.isEmpty()) Text("لم يربط أي موظف حسابه بعد. يربط كل موظف حسابه من صفحة «الحساب».", style = Theme.t.body, color = c.textDim)
                        staff.forEachIndexed { i, m ->
                            if (i > 0) Hairline()
                            StaffRow(m, enabled = run.busy == null) { unlink = m }
                        }
                    }
                }
            }
        }
    }

    unlink?.let { m ->
        Confirm("إلغاء ربط تيليجرام لهذا الموظف؟", m.name, "إلغاء الربط", danger = true, icon = Lucide.Link2Off, onDismiss = { unlink = null }) {
            unlink = null
            run.run(key = "staff:${m.id}", onDone = { loader.patch { d -> d.copy(staff = d.staff?.filterNot { it.id == m.id }) } }) { app.repo.telegramStaffUnlink(m.id) }
        }
    }
}

/** رمز بوت: المحفوظ منه نقاط في حقل فارغ، ومعه خيار إزالته ما لم يُكتب رمز جديد */
@Composable
private fun TokenField(key: String, label: String, hint: String, d: TelegramData, v: Map<String, String>, set: (String, String) -> Unit, error: String?) {
    val stored = d.saved[key] == true
    val flag = RemoveToken.getValue(key)
    Field(
        v[key].orEmpty(), { set(key, it.trim()) }, label, icon = Lucide.KeyRound, password = true, ltr = true, error = error,
        placeholder = if (stored) SavedSecret else hint,
    )
    AnimatedVisibility(stored && v[key].isNullOrEmpty()) {
        ToggleRow("إزالة الرمز", v[flag] == "1", { set(flag, if (it) "1" else "0") }, Modifier.padding(top = 12.dp), icon = Lucide.Trash2)
    }
}

/** موظف ربط حسابه: اسمه وحسابه في تيليجرام، ومتى ربطه وآخر أمر نفّذه */
@Composable
private fun StaffRow(m: TgStaff, enabled: Boolean, onUnlink: () -> Unit) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (!m.active) {
                    Spacer(Modifier.width(8.dp))
                    Tag("غير فعّال", c.warning)
                }
            }
            if (m.tgName.isNotBlank()) Text(Fmt.ltr(m.tgName), style = Theme.t.label, color = c.info, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                "تاريخ الربط ${Fmt.date(m.linkedAt)}" + (m.lastUsedAt?.let { " · آخر أمر ${Fmt.ago(it)}" } ?: ""),
                style = Theme.t.caption, color = c.textDim, maxLines = 2,
            )
        }
        Spacer(Modifier.width(10.dp))
        MiniAction(Lucide.Link2Off, "إلغاء الربط", c.danger, enabled = enabled, onClick = onUnlink)
    }
}

/** رأس الشاشة: البوت وحالته وطريقة استقباله، مع الربط والرسالة التجريبية */
@Composable
private fun StatusCard(d: TelegramData, enabled: Boolean, run: Runner, onConnect: () -> Unit, onTest: () -> Unit, onLinks: () -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF2AABEE), Color(0xFF229ED9), Brand.Electric))),
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.Send, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (d.bot.isNotBlank()) "@${d.bot}" else "بوت تيليجرام", style = Theme.t.title.copy(textDirection = TextDirection.Ltr), color = c.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (d.enabled) Tag("مفعّل", c.success, icon = Lucide.CircleCheck) else Tag("غير مفعّل", c.textFaint)
                    when (d.mode) {
                        "webhook" -> Tag("Webhook", c.info)
                        "poll" -> Tag("عبر المهمة المجدولة", c.info)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh).pressable(onClick = onLinks).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(Fmt.int(d.stats.links), style = Theme.t.number, color = c.primary)
                Text("مشترك مرتبط", style = Theme.t.caption, color = c.textDim)
            }
            Column(Modifier.weight(1f)) {
                Text(Fmt.int(d.stats.chats), style = Theme.t.number, color = c.info)
                Text("محادثة", style = Theme.t.caption, color = c.textDim)
            }
            Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("ربط الأوامر", onConnect, Modifier.weight(1f), icon = Lucide.Link, tone = Tone.Neutral, loading = run.isBusy("connect"), enabled = enabled || d.enabled, height = 46.dp)
            Button("رسالة تجريبية", onTest, Modifier.weight(1f), icon = Lucide.Send, tone = Tone.Neutral, loading = run.isBusy("test"), height = 46.dp)
        }
    }
}

/** صف تقرير مجدول: تشغيله، موعده، وإرساله الآن */
@Composable
private fun Schedule(
    title: String, key: String, v: Map<String, String>, set: (String, String) -> Unit, run: Runner, type: String,
    send: suspend (String) -> ActionResult, enabled: Boolean = true, time: @Composable () -> Unit,
) {
    val c = Theme.c
    val on = v[key] == "1"
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surfaceHigh.copy(alpha = 0.6f)).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
            Switch(on, { set(key, if (it) "1" else "0") })
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { time() }
            MiniAction(Lucide.Send, "إرسال الآن", c.primary, enabled = enabled && run.busy == null) {
                run.run(key = "report:$type") { send(type) }
            }
        }
        run.err(key)?.let { ErrLine(it) }
    }
}

// ---------------------------------------------------------------------
// المشتركون المرتبطون ببوت الزبائن
// ---------------------------------------------------------------------

@Composable
fun TelegramLinksScreen() {
    val app = LocalApp.current
    val c = Theme.c
    val nav = LocalNav.current
    val run = rememberRunner()
    val pager = rememberPager("telegram-links") { page, f ->
        val r = app.repo.telegramLinks(page, f.s("q"))
        PageResult(r.items, r.hasMore, r.total)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    var unlink by remember { mutableStateOf<TgLink?>(null) }

    Screen(
        "المشتركون المرتبطون", subtitle = if (st.total > 0) "${Fmt.int(st.total)} مشترك" else null,
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
    ) {
        item(key = "search") { SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) }) }
        paged(st, pager::more, pager::retry, Lucide.Link2Off, "لا يوجد مشتركون مرتبطون", key = { it.id }) { l ->
            val tint = when (l.state) {
                "active" -> c.success
                "expiring" -> c.warning
                "expired", "suspended" -> c.danger
                else -> c.info
            }
            ListRow(
                l.name, subtitle = listOf(l.username, l.plan).filter { it.isNotBlank() }.dots(),
                icon = Lucide.User, tint = tint, onClick = { nav.navigate(SubscriberR(l.subscriberId)) },
                meta = {
                    Tag(l.stateLabel.ifBlank { l.state }, tint)
                    Text(Fmt.ago(l.linkedAt), style = Theme.t.caption, color = c.textFaint)
                },
                trailing = { MiniAction(Lucide.Link2Off, "إلغاء الربط", c.danger, enabled = run.busy == null) { unlink = l } },
            )
        }
    }

    unlink?.let { l ->
        Confirm("إلغاء ربط ${l.name}؟", "لن تصله رسائل البوت حتى يربط حسابه من جديد.", "إلغاء الربط", danger = true, icon = Lucide.Link2Off, onDismiss = { unlink = null }) {
            unlink = null
            run.run(key = "unlink:${l.id}", onDone = { pager.patch { list -> list.filterNot { it.id == l.id } } }) { app.repo.telegramUnlink(l.id) }
        }
    }
}
