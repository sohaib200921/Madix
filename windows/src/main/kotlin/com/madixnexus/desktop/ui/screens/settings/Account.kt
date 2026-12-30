package com.madixnexus.desktop.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.BuildConfig
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.LoginOutcome
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.core.long
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.os.MadixRes
import com.madixnexus.desktop.core.os.SystemClock
import com.madixnexus.desktop.core.str
import com.madixnexus.desktop.data.AccountTelegram
import com.madixnexus.desktop.data.DeviceSession
import com.madixnexus.desktop.data.NetworkItem
import com.madixnexus.desktop.data.body
import com.madixnexus.desktop.gfx.compose
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.brand.brandMark
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.CodeField
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.InfoCard
import com.madixnexus.desktop.ui.components.InfoRow
import com.madixnexus.desktop.ui.components.ListRow
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Runner
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.SettingRow
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.rememberCopy
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.MainR
import com.madixnexus.desktop.ui.notify.label
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.bytes
import com.madixnexus.desktop.ui.theme.Mono
import com.madixnexus.desktop.ui.theme.Theme
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------
// الحساب
// ---------------------------------------------------------------------

@Composable
fun AccountScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val run = rememberRunner()
    val (state, loader) = rememberLoader("account") { app.repo.account() }
    val load by state
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var current by rememberSaveable { mutableStateOf("") }
    var newPass by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var filled by rememberSaveable { mutableStateOf(false) }
    // رمز الربط بتيليجرام ولحظة انتهائه (بساعة الجهاز منذ إقلاعه)
    var code by rememberSaveable { mutableStateOf<String?>(null) }
    var codeUntil by rememberSaveable { mutableLongStateOf(0L) }
    var unlink by remember { mutableStateOf(false) }
    var contact by remember { mutableStateOf<Contact?>(null) }

    LaunchedEffect(load.data) {
        val a = load.data?.account ?: return@LaunchedEffect
        if (!filled) { name = a.name; phone = a.phone; email = a.email; filled = true }
    }

    // الربط يكتمل في تيليجرام: تُفحص الحالة ما دام الرمز معروضاً وعند العودة إلى التطبيق
    val linked = load.data?.telegram?.linked == true
    RefreshOnReturn { loader.refresh(silent = true) }
    Every(4_000, enabled = code != null) { loader.tick() }
    LaunchedEffect(linked) {
        if (linked && code != null) {
            code = null
            notice.show("تم ربط حسابك بتيليجرام")
        }
    }

    fun newCode() = run.fetch(key = "tg-code", block = { app.repo.accountTelegramCode() }) { r ->
        codeUntil = SystemClock.elapsedRealtime() + (r.long("seconds") ?: 600) * 1000
        code = r.str("code")
    }

    Screen(
        "الحساب",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = {
            if (load.data != null) ActionBar {
                Button("حفظ", {
                    run.run(onDone = { r ->
                        val token = r.raw.str("token")
                        if (token != null) {
                            app.scope.launch { app.auth.afterPasswordChange(token) }
                            current = ""; newPass = ""; confirm = ""
                        }
                        app.scope.launch { app.auth.refreshIdentity() }
                    }) {
                        app.repo.accountUpdate(
                            // الرقم والبريد يتغيّران برموز التحقق لا مع الحفظ، إلا في خادم أقدم
                            (if (load.data?.account?.verifyContact == true) mapOf("name" to name) else mapOf("name" to name, "phone" to phone, "email" to email)) +
                                if (newPass.isNotBlank()) mapOf("current_password" to current, "new_password" to newPass, "new_password_confirmation" to confirm) else emptyMap(),
                        )
                    }
                }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("main"))
            }
        },
    ) {
        loaded(load, { loader.refresh() }) { data ->
            val a = data.account
            item(key = "info") {
                InfoCard(
                    listOf(
                        "اسم المستخدم" to a.username,
                        "الصفة" to if (a.isOwner) "المالك" else "موظف",
                        "التحقق بخطوتين" to if (a.twoFactor) "مفعّل" else "غير مفعّل",
                        "آخر دخول" to Fmt.dateTime(a.lastLoginAt),
                    ),
                )
            }
            item(key = "form") {
                Glass(Modifier.fillMaxWidth()) {
                    Field(name, { name = it }, "الاسم", icon = Lucide.User, error = run.err("name"))
                    Spacer(Modifier.height(12.dp))
                    if (a.verifyContact) {
                        ContactBox(Contact.Phone, a.phone) { contact = Contact.Phone }
                        Spacer(Modifier.height(12.dp))
                        ContactBox(Contact.Email, a.email) { contact = Contact.Email }
                    } else {
                        Field(phone, { phone = it }, "الهاتف", icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = run.err("phone"))
                        Spacer(Modifier.height(12.dp))
                        Field(email, { email = it }, "البريد الإلكتروني", icon = Lucide.Mail, keyboard = KeyboardType.Email, ltr = true, error = run.err("email"))
                    }
                }
            }
            item(key = "pass-title") { SectionTitle("كلمة المرور") }
            item(key = "pass") {
                Glass(Modifier.fillMaxWidth()) {
                    Field(current, { current = it }, "كلمة المرور الحالية", icon = Lucide.Lock, password = true, ltr = true, error = run.err("current_password"))
                    Spacer(Modifier.height(12.dp))
                    Field(newPass, { newPass = it }, "كلمة المرور الجديدة", icon = Lucide.KeyRound, password = true, ltr = true, error = run.err("new_password"))
                    Spacer(Modifier.height(12.dp))
                    Field(confirm, { confirm = it }, "تأكيد كلمة المرور", icon = Lucide.KeyRound, password = true, ltr = true, imeAction = ImeAction.Done, error = run.err("new_password_confirmation"))
                }
            }
            data.telegram?.let { t ->
                item(key = "telegram") { TelegramCard(t, run, onLink = ::newCode, onUnlink = { unlink = true }) }
            }
        }
    }

    contact?.let { kind ->
        ContactDialog(kind, onDismiss = { contact = null }) { loader.refresh(silent = true) }
    }
    code?.let { value ->
        TelegramCodeSheet(value, codeUntil, load.data?.telegram?.bot.orEmpty(), run.isBusy("tg-code"), onNew = ::newCode, onDismiss = { code = null })
    }
    if (unlink) {
        Confirm("إلغاء ربط حسابك على تيليجرام؟", confirm = "إلغاء الربط", danger = true, icon = Lucide.Link2Off, onDismiss = { unlink = false }) {
            unlink = false
            run.run(key = "tg-unlink", onDone = { loader.refresh(silent = true) }) { app.repo.accountTelegramUnlink() }
        }
    }
}

/** أوامر التنفيذ من تيليجرام بحساب الموظف وصلاحياته: حالة الربط، وربطه برمز مؤقت أو إلغاؤه */
@Composable
private fun TelegramCard(t: AccountTelegram, run: Runner, onLink: () -> Unit, onUnlink: () -> Unit) {
    val c = Theme.c
    val tint = if (t.linked && t.enabled) c.success else if (t.linked) c.warning else c.info
    Glass(Modifier.fillMaxWidth(), tint = if (t.linked) tint else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Bot, tint, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("أوامر تيليجرام", style = Theme.t.heading, color = c.text)
                if (t.linked && t.name.isNotBlank()) {
                    Text(Fmt.ltr(t.name), style = Theme.t.label, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(8.dp))
            Tag(if (t.linked) "مربوط" else "غير مربوط", if (t.linked) tint else c.textDim, icon = if (t.linked) Lucide.CircleCheck else null)
        }
        Spacer(Modifier.height(12.dp))
        if (t.linked) {
            Hairline()
            InfoRow("تاريخ الربط", Fmt.dateTime(t.linkedAt))
            Hairline()
            InfoRow("آخر أمر", if (t.lastUsedAt == null) "—" else Fmt.ago(t.lastUsedAt))
        } else {
            Text("توليد الكروت وإيقافها وتجديد الاشتراكات من تيليجرام بصلاحياتك", style = Theme.t.body, color = c.textDim)
        }
        if (!t.enabled) {
            Spacer(Modifier.height(8.dp))
            Tag("أوامر التنفيذ مطفأة على هذه الشبكة حالياً.", c.warning, icon = Lucide.TriangleAlert)
        }
        if (t.linked) {
            Spacer(Modifier.height(12.dp))
            Button("إلغاء الربط", onUnlink, Modifier.fillMaxWidth(), icon = Lucide.Link2Off, tone = Tone.Neutral, loading = run.isBusy("tg-unlink"), height = 46.dp)
        } else if (t.enabled) {
            Spacer(Modifier.height(14.dp))
            Button("ربط حسابي", onLink, Modifier.fillMaxWidth(), icon = Lucide.Link, loading = run.isBusy("tg-code"), height = 48.dp)
        }
    }
}

/** رسالة الربط التي تُرسل للبوت، ومدة صلاحيتها؛ زر البوت يفتح محادثته والرسالة مكتوبة فيها */
@Composable
private fun TelegramCodeSheet(code: String, until: Long, bot: String, busy: Boolean, onNew: () -> Unit, onDismiss: () -> Unit) {
    val c = Theme.c
    val context = LocalContext.current
    val copy = rememberCopy()
    val command = "/link $code"
    fun left() = ((until - SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0)
    var seconds by remember(until) { mutableLongStateOf(left()) }
    LaunchedEffect(until) {
        while (seconds > 0) {
            delay(1_000)
            seconds = left()
        }
    }
    val live = seconds > 0
    Sheet("ربط حسابي", onDismiss) {
        Text("أرسل هذا للبوت في المحادثة الخاصة", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.surfaceHigh)
                .border(1.dp, if (live) c.info.copy(alpha = 0.45f) else c.stroke, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                Fmt.ltr(command), style = Theme.t.mono.copy(fontSize = 20.sp, lineHeight = 28.sp), color = if (live) c.text else c.textFaint,
                modifier = Modifier.weight(1f), maxLines = 1,
            )
            if (live) RoundIcon(Lucide.Copy, { copy(command) }, tint = c.info, label = "نسخ")
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Clock, null, tint = if (live) c.textDim else c.danger, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                if (live) "صالح لمدة ${Fmt.ltr("%d:%02d".format(Locale.US, seconds / 60, seconds % 60))}" else "انتهت صلاحية الرمز",
                style = Theme.t.label, color = if (live) c.textDim else c.danger,
            )
        }
        Spacer(Modifier.height(14.dp))
        Banner(Lucide.ShieldAlert, "يجب أن تكون محادثتك مع البوت ضمن المحادثات المسموح لها في إعدادات البوت.", c.warning)
        Spacer(Modifier.height(18.dp))
        when {
            !live -> Button("رمز جديد", onNew, Modifier.fillMaxWidth(), icon = Lucide.RefreshCw, loading = busy)
            bot.isNotBlank() -> Button("فتح البوت", { Launch.web(context, "https://t.me/${Launch.enc(bot)}?text=${Launch.enc(command)}") }, Modifier.fillMaxWidth(), icon = Lucide.Send)
        }
    }
}

// ---------------------------------------------------------------------
// الأجهزة والجلسات
// ---------------------------------------------------------------------

@Composable
fun SecurityScreen() {
    val app = LocalApp.current
    val run = rememberRunner()
    val (state, loader) = rememberLoader("security") { app.repo.account() }
    val load by state
    val c = Theme.c
    var revoke by remember { mutableStateOf<Pair<String, DeviceSession>?>(null) }

    Screen("الأجهزة والجلسات", refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }) { data ->
            item(key = "s-title") { SectionTitle("الجلسات النشطة") }
            if (data.sessions.isEmpty()) item(key = "s-empty") { EmptyState(Lucide.Smartphone, "لا توجد جلسات") }
            data.sessions.forEach { d ->
                item(key = "s${d.id}") {
                    ListRow(
                        d.name.ifBlank { "جهاز" }, subtitle = listOfNotNull(Fmt.ago(d.lastUsedAt ?: d.createdAt), d.lastIp).dots(),
                        icon = if (d.platform == "android" || d.platform == "ios") Lucide.Smartphone else Lucide.Monitor, tint = if (d.current) c.success else c.primary,
                        meta = { if (d.current) Tag("هذا الجهاز", c.success) },
                        trailing = { if (!d.current) RevokeButton { revoke = "session" to d } },
                    )
                }
            }
            item(key = "t-title") { SectionTitle("الأجهزة الموثوقة") }
            if (data.trusted.isEmpty()) item(key = "t-empty") { EmptyState(Lucide.Fingerprint, "لا توجد أجهزة") }
            data.trusted.forEach { d ->
                item(key = "t${d.id}") {
                    ListRow(
                        d.name.ifBlank { "جهاز" }, subtitle = "أُضيف ${Fmt.date(d.createdAt)}" + (d.lastUsedAt?.let { " · آخر استخدام ${Fmt.ago(it)}" } ?: ""),
                        icon = Lucide.Fingerprint, tint = c.accent,
                        trailing = { RevokeButton { revoke = "trusted" to d } },
                    )
                }
            }
            if (data.logins.isNotEmpty()) {
                item(key = "l-title") { SectionTitle("آخر عمليات الدخول") }
                item(key = "logins") {
                    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                        data.logins.forEachIndexed { i, l ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Lucide.LogIn, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(l.summary, style = Theme.t.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(listOfNotNull(Fmt.dateTime(l.createdAt), l.ip).dots(), style = Theme.t.caption, color = c.textDim)
                                }
                            }
                            if (i < data.logins.lastIndex) Hairline()
                        }
                    }
                }
            }
        }
    }

    revoke?.let { (kind, d) ->
        Confirm(if (kind == "session") "إنهاء جلسة هذا الجهاز؟" else "إلغاء الدخول السريع على هذا الجهاز؟", message = Fmt.iso(d.name), confirm = "إلغاء", danger = true, onDismiss = { revoke = null }) {
            revoke = null
            run.run(onDone = { loader.refresh() }) { if (kind == "session") app.repo.revokeSession(d.id) else app.repo.revokeTrusted(d.id) }
        }
    }
}

@Composable
private fun RevokeButton(onClick: () -> Unit) = MiniAction(Lucide.X, "إلغاء", Theme.c.danger, onClick = onClick)

// ---------------------------------------------------------------------
// تبديل الشبكة
// ---------------------------------------------------------------------

@Composable
fun NetworksScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val (state, loader) = rememberLoader("networks") { app.repo.networks() }
    val load by state
    val c = Theme.c
    var target by remember { mutableStateOf<NetworkItem?>(null) }
    var codeFor by remember { mutableStateOf<NetworkItem?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun switch(n: NetworkItem, code: String? = null, onError: (String) -> Unit = { notice.error(it) }) {
        busy = true
        scope.launch {
            when (val r = app.auth.switchNetwork(n.id, code)) {
                LoginOutcome.Success -> {
                    codeFor = null
                    notice.show("تم الانتقال إلى ${n.name}")
                    nav.popBackStack(MainR, inclusive = false)
                }
                is LoginOutcome.TwoFactor -> { if (code != null) onError(r.message); codeFor = n }
                is LoginOutcome.Failure -> onError(r.message)
                is LoginOutcome.Choose -> Unit
            }
            busy = false
        }
    }

    Screen("الشبكات", refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }) { data ->
            if (data.items.isEmpty()) item(key = "empty") { EmptyState(Lucide.Network, "لا توجد شبكات أخرى") }
            data.items.forEach { n ->
                item(key = n.id) {
                    ListRow(
                        n.name, subtitle = n.slug, icon = Lucide.Network, tint = if (n.current) c.success else c.primary,
                        meta = {
                            if (n.current) Tag("الحالية", c.success)
                            if (!n.usable) Tag("موقوفة", c.danger)
                        },
                        onClick = if (!n.current && n.usable && !busy) ({ target = n }) else null,
                    )
                }
            }
        }
    }

    target?.let { n ->
        Confirm("الانتقال إلى ${Fmt.iso(n.name)}؟", icon = Lucide.ArrowLeftRight, confirm = "انتقال", onDismiss = { target = null }) {
            target = null
            switch(n)
        }
    }
    codeFor?.let { n ->
        var code by remember(n) { mutableStateOf("") }
        var error by remember(n) { mutableStateOf<String?>(null) }
        Sheet("رمز التحقق", onDismiss = { codeFor = null }) {
            CodeField(code, { code = it; error = null }, onDone = { if (code.length >= 6) switch(n, code) { error = it } })
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = Theme.t.body, color = c.danger)
            }
            Spacer(Modifier.height(18.dp))
            Button("تحقق", { switch(n, code) { error = it } }, Modifier.fillMaxWidth(), icon = Lucide.ShieldCheck, loading = busy, enabled = code.length >= 6)
        }
    }
}

// ---------------------------------------------------------------------
// حول التطبيق
// ---------------------------------------------------------------------

@Composable
fun AboutScreen() {
    val app = LocalApp.current
    val context = LocalContext.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    var license by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun open(title: String, file: String) {
        val text = runCatching { MadixRes.bytes("/licenses/$file").toString(Charsets.UTF_8) }.getOrDefault("")
        license = title to text
    }

    Screen("حول التطبيق") {
        item(key = "brand") {
            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.foundation.Image(
                    com.madixnexus.desktop.ui.brand.brandMark(), null,
                    Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)),
                )
                Spacer(Modifier.height(12.dp))
                Text("Madix Nexus", style = Theme.t.title.copy(textDirection = TextDirection.Ltr), color = c.text)
                Text("الإصدار ${Fmt.ltr(BuildConfig.VERSION_NAME)}", style = Theme.t.caption, color = c.textDim)
            }
        }
        item(key = "info") {
            InfoCard(
                listOf(
                    "الخادم" to s.server.substringAfter("://"),
                    "الشبكة" to (s.network?.name ?: "—"),
                    "واجهة الخادم" to if (s.api > 0) "v${s.api}" else "—",
                ),
            )
        }
        item(key = "licenses-title") { SectionTitle("التراخيص") }
        item(key = "licenses") {
            Section(null) {
                SettingRow(Lucide.Type, "خط Alexandria", subtitle = "SIL Open Font License 1.1", tint = c.textDim, inset = 14.dp, onClick = { open("Alexandria", "alexandria-ofl.txt") })
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.Type, "خط IBM Plex Sans Arabic", subtitle = "SIL Open Font License 1.1", tint = c.textDim, inset = 14.dp, onClick = { open("IBM Plex Sans Arabic", "ibm-plex-sans-arabic-ofl.txt") })
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.Type, "خط ثمانية", subtitle = "© ثمانية للنشر والتوزيع", tint = c.textDim, inset = 14.dp, trailing = null)
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.Type, "خط IBM Plex Mono", subtitle = "SIL Open Font License 1.1", tint = c.textDim, onClick = { open("IBM Plex Mono", "ibm-plex-mono-ofl.txt") })
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.Sparkles, "أيقونات Lucide", subtitle = "ISC License", tint = c.textDim, inset = 14.dp, trailing = null)
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.QrCode, "مولّد رموز QR (Kazuhiko Arase)", subtitle = "MIT License", tint = c.textDim, inset = 14.dp, onClick = { open("QR Code Generator", "qrcode-generator-mit.txt") })
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.CodeXml, "Compose Multiplatform · Kotlin · OkHttp · Coil · PDFBox · JNA", subtitle = "Apache License 2.0", tint = c.textDim, inset = 14.dp, trailing = null)
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.CodeXml, "Eclipse Temurin (OpenJDK)", subtitle = "GPLv2 + Classpath Exception", tint = c.textDim, inset = 14.dp, trailing = null)
            }
        }
    }

    license?.let { (title, text) ->
        Sheet(title, onDismiss = { license = null }) {
            Text(text, style = Theme.t.mono.copy(fontSize = Theme.t.caption.fontSize, textDirection = TextDirection.Ltr), color = c.textDim)
        }
    }
}

