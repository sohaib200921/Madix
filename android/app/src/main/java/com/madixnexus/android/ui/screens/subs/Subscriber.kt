package com.madixnexus.android.ui.screens.subs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Launch
import com.madixnexus.android.core.amountInput
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.SessionRow
import com.madixnexus.android.data.SubscriberDetail
import com.madixnexus.android.data.SubscriberRow
import com.madixnexus.android.data.Transaction
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Act
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.ActionGrid
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.Constellation
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.InfoCard
import com.madixnexus.android.ui.components.InfoRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.coord
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberCopy
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.MapR
import com.madixnexus.android.ui.nav.SiteR
import com.madixnexus.android.ui.nav.SubscriberFormR
import com.madixnexus.android.ui.nav.TaskFormR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.NotesCard
import com.madixnexus.android.ui.screens.cards.OptionRow
import com.madixnexus.android.ui.screens.cards.PasswordSheet
import com.madixnexus.android.ui.screens.network.SessionCard
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

// ---------------------------------------------------------------------
// تفاصيل المشترك
// ---------------------------------------------------------------------

@Composable
fun SubscriberScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val copy = rememberCopy()
    val (state, loader) = rememberLoader("sub:$id") { app.repo.subscriber(id) }
    val load by state
    val d = load.data
    var op by rememberSaveable { mutableStateOf<String?>(null) }
    var allTx by rememberSaveable { mutableStateOf(false) }
    var cut by rememberSaveable { mutableStateOf<Long?>(null) }
    val busy = run.busy != null
    val currency = s.network?.currency ?: "₪"

    RefreshOnReturn { loader.refresh(silent = true) }
    // ما دام المشترك متصلاً تبقى جلساته وأرقامه حيّة
    val online = d?.subscriber?.online == true
    LaunchedEffect(online) { while (online) { delay(20_000); loader.refresh(silent = true) } }

    fun after() {
        op = null
        loader.refresh(silent = true)
    }

    fun action(a: String, extra: Map<String, Any?> = emptyMap()) =
        run.run(key = a, onDone = { after() }) { app.repo.subscriberAction(id, a, extra) }

    Screen(
        d?.subscriber?.name ?: "المشترك",
        subtitle = d?.subscriber?.plan,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (d?.can?.manage == true) RoundIcon(Lucide.Pencil, { nav.navigate(SubscriberFormR(id)) }) },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 220.dp) { data ->
            val sub = data.subscriber
            item(key = "pass") { Pass(sub, currency, copy) }
            // من لم يُفعّل بعدُ تقول البطاقة حالته، ولا يُقال إن اشتراكه انتهى
            sub.blockReason?.takeIf { sub.state != "new" }?.let { reason -> item(key = "block") { Banner(reason) } }
            if (!sub.phone.isNullOrBlank() || !sub.phone2.isNullOrBlank()) item(key = "contact") { Contact(sub) }
            item(key = "acts") {
                Actions(data, task = s.can("maintenance.manage") && s.has("maintenance")) { o ->
                    when (o) {
                        "resync" -> action("resync")
                        "task" -> nav.navigate(TaskFormR(subscriber = sub.username))
                        else -> op = o
                    }
                }
            }
            if (data.can.manage && !sub.password.isNullOrBlank()) item(key = "access") { Secret(sub.password, copy) }
            val link = linkRows(sub)
            if (link.isNotEmpty()) item(key = "link") { InfoCard(link, title = "الاتصال") }
            val info = infoRows(sub)
            if (info.isNotEmpty()) item(key = "info") { InfoCard(info, title = "البيانات") }
            if (sub.siteId != null || (sub.lat != null && sub.lng != null)) item(key = "place") {
                val canMap = s.can("map.view")
                PlaceCard(
                    sub, copy,
                    onSite = sub.siteId?.takeIf { canMap && s.has("sites") }?.let { sid -> { nav.navigate(SiteR(sid)) } },
                    onMap = if (canMap && s.has("map")) ({ nav.navigate(MapR("sub:${sub.id}")) }) else null,
                )
            }
            sub.notes?.takeIf { it.isNotBlank() }?.let { notes -> item(key = "notes") { NotesCard(notes) } }
            if (data.transactions.isNotEmpty()) {
                item(key = "tx-title") {
                    SectionTitle("السجل المالي") { BalanceTag(sub.balance, currency) }
                }
                val shown = if (allTx) data.transactions else data.transactions.take(5)
                items(shown, key = { "t${it.id}" }) { tx -> TxRow(tx, currency, data.methods) }
                if (data.transactions.size > 5) item(key = "tx-more") {
                    Button(
                        if (allTx) "عرض أقل" else "عرض الكل (${Fmt.int(data.transactions.size)})", { allTx = !allTx }, Modifier.fillMaxWidth(),
                        icon = if (allTx) Lucide.ChevronUp else Lucide.ChevronDown, tone = Tone.Neutral, height = 44.dp,
                    )
                }
            }
            if (data.sessions.isNotEmpty()) {
                item(key = "sessions") { SectionTitle("الجلسات") }
                val canCut = s.can("sessions.disconnect")
                items(data.sessions, key = { "s${it.id}" }) { row: SessionRow ->
                    SessionCard(row, onOpen = null, onDisconnect = if (canCut && row.stoppedAt == null) ({ cut = row.id }) else null, history = true)
                }
            }
        }
    }

    cut?.let { sid ->
        Confirm("قطع هذه الجلسة؟", confirm = "قطع", danger = true, icon = Lucide.Unplug, onDismiss = { cut = null }) {
            cut = null
            run.run(key = "cut", onDone = { loader.refresh(silent = true) }) { app.repo.disconnect(sid) }
        }
    }

    val data = d ?: return
    val sub = data.subscriber
    when (val o = op) {
        null -> Unit
        "renew" -> RenewSheet(data, currency, busy, run::err, { op = null }) { body ->
            run.run(key = "renew", onDone = { after() }) { app.repo.subscriberRenew(id, body) }
        }
        "tx" -> TxSheet(data, currency, busy, run::err, { op = null }) { body ->
            run.run(key = "tx", onDone = { after() }) { app.repo.subscriberTransaction(id, body) }
        }
        "suspend" -> SuspendSheet(busy, { op = null }) { reason ->
            run.run(key = "suspend", onDone = { after() }) { app.repo.subscriberStatus(id, "suspended", reason) }
        }
        "password" -> PasswordSheet(busy, { op = null }, digits = 8) { pw -> action("password", mapOf("password" to pw)) }
        "delete" -> Confirm("حذف ${sub.name}؟", confirm = "حذف", danger = true, onDismiss = { op = null }) {
            op = null
            run.run(key = "delete", onDone = { nav.popBackStack() }) { app.repo.subscriberDelete(id) }
        }
        "activate" -> Confirm("تفعيل ${sub.name}؟", confirm = "تفعيل", icon = Lucide.Play, onDismiss = { op = null }) {
            op = null
            run.run(key = "activate", onDone = { after() }) { app.repo.subscriberStatus(id, "active") }
        }
        else -> {
            val (question, verb, icon) = when (o) {
                "disconnect" -> Triple("فصل اتصال ${sub.name}؟", "فصل", Lucide.Unplug)
                "unbind" -> Triple("فك ربط المشترك بجهازه؟", "فك الربط", Lucide.Link2Off)
                else -> Triple("ربط المشترك بجهازه الحالي؟", "ربط", Lucide.Link2)
            }
            Confirm(question, message = if (o == "bind") sub.lastMac else null, confirm = verb, danger = o == "disconnect", icon = icon, onDismiss = { op = null }) {
                op = null
                action(o)
            }
        }
    }
}

// ---------------------------------------------------------------------
// بطاقة الاشتراك: الاسم والحالة وحلقة الأيام، ثم الكعب بالأرقام
// ---------------------------------------------------------------------

@Composable
private fun Pass(sub: SubscriberRow, currency: String, copy: (String) -> Unit) {
    val c = Theme.c
    val st = Status.subscriber(c, sub.state)
    val color = st.color
    val deep = lerp(color, Color.Black, 0.58f)
    val shape = RoundedCornerShape(28.dp)
    val perforation = c.strokeStrong
    val ppp = sub.service == "ppp" || sub.service == "pppoe"
    Column(Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.stroke, shape)) {
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(color, deep)))) {
            Constellation(Modifier.matchParentSize(), color = Color.White, accent = Color.White, count = 16, seed = sub.id.toInt(), intensity = 0.45f)
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(Status.service(sub.service), icon = if (ppp) Lucide.Cable else Lucide.Wifi)
                    Spacer(Modifier.weight(1f))
                    if (sub.online) {
                        Pill("متصل", live = true)
                        Spacer(Modifier.width(6.dp))
                    }
                    Pill(st.label)
                }
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(sub.name, style = Theme.t.title.copy(fontSize = 23.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            sub.username,
                            style = Theme.t.mono.copy(fontSize = 16.sp, letterSpacing = 1.5.sp, textDirection = TextDirection.Ltr),
                            color = Color.White.copy(alpha = 0.88f), maxLines = 1,
                            modifier = Modifier.pressable(scaleTo = 0.96f) { copy(sub.username) },
                        )
                        sub.plan?.let {
                            Spacer(Modifier.height(10.dp))
                            Pill(it, faint = true, icon = Lucide.Package)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    LifeRing(sub.remaining(), Color.White, size = 104.dp, thickness = 7.dp, track = Color.White.copy(alpha = 0.2f)) {
                        RingCenter(sub)
                    }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val inset = 18.dp.toPx()
                    drawLine(
                        perforation, Offset(inset, 0f), Offset(size.width - inset, 0f), strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                    )
                }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Stub(if (sub.state == "expired") "انتهى" else "ينتهي", sub.expiresAt?.let { Fmt.date(it) } ?: "—", Modifier.weight(1f))
            Stub("سعر الباقة", sub.planPrice?.let { Fmt.money(it, currency) } ?: "—", Modifier.weight(1f))
            val (text, tint) = when {
                sub.balance > 0.004 -> "عليه ${Fmt.money(sub.balance, currency)}" to c.violet
                sub.balance < -0.004 -> "له ${Fmt.money(-sub.balance, currency)}" to c.success
                else -> "مسدّد" to c.textDim
            }
            Stub("الرصيد", text, Modifier.weight(1.2f), tint)
        }
    }
}

@Composable
private fun RingCenter(sub: SubscriberRow) {
    val left = sub.daysLeft
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            (sub.state == "active" || sub.state == "expiring") && left != null -> {
                Text(if (left <= 0) "اليوم" else Fmt.int(left), style = if (left <= 0) Theme.t.title else Theme.t.number.copy(fontSize = 30.sp, lineHeight = 32.sp), color = Color.White, maxLines = 1)
                Text(if (left <= 0) "ينتهي" else daysWord(left), style = Theme.t.caption, color = Color.White.copy(alpha = 0.8f))
            }
            else -> {
                val (icon, label) = when (sub.state) {
                    "new" -> Lucide.Hourglass to "لم يُفعّل"
                    "suspended" -> Lucide.Pause to "موقوف"
                    else -> Lucide.CalendarClock to "منتهي"
                }
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(4.dp))
                Text(label, style = Theme.t.label, color = Color.White.copy(alpha = 0.9f))
            }
        }
    }
}

@Composable
private fun Pill(text: String, icon: ImageVector? = null, live: Boolean = false, faint: Boolean = false) {
    Row(
        Modifier.clip(CircleShape).background(Color.White.copy(alpha = if (faint) 0.14f else 0.22f)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (live) {
            StatusDot(Brand.Mint, pulse = true, size = 6.dp)
            Spacer(Modifier.width(6.dp))
        }
        if (icon != null) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, style = Theme.t.label, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Stub(label: String, value: String, modifier: Modifier, color: Color = Theme.c.text) {
    Column(modifier) {
        Text(label, style = Theme.t.caption, color = Theme.c.textFaint)
        Text(value, style = Theme.t.bodyStrong, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Banner(text: String) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.danger.copy(alpha = 0.10f)).border(1.dp, c.danger.copy(alpha = 0.35f), shape).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.ShieldAlert, null, tint = c.danger, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = Theme.t.bodyStrong, color = c.danger)
    }
}

/** اتصال مباشر من الهاتف: مكالمة أو رسالة نصية */
@Composable
private fun Contact(sub: SubscriberRow) {
    val c = Theme.c
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        sub.phone?.takeIf { it.isNotBlank() }?.let { p ->
            ActionChip("اتصال", Lucide.Phone, { Launch.dial(ctx, p) }, tint = c.success)
            ActionChip("رسالة", Lucide.MessageSquare, { Launch.sms(ctx, p) }, tint = c.info)
        }
        sub.phone2?.takeIf { it.isNotBlank() }?.let { p ->
            ActionChip(p, Lucide.Phone, { Launch.dial(ctx, p) }, tint = c.textDim)
        }
    }
}

@Composable
private fun Actions(d: SubscriberDetail, task: Boolean, onOp: (String) -> Unit) {
    val c = Theme.c
    val sub = d.subscriber
    val acts = buildList {
        if (d.can.renew) add(Act("تجديد", Lucide.RefreshCw, c.primary) { onOp("renew") })
        if (d.can.payments) add(Act("قيد مالي", Lucide.Banknote, c.success) { onOp("tx") })
        if (d.can.status) {
            if (sub.status == "suspended") add(Act("تفعيل", Lucide.Play, c.success) { onOp("activate") })
            else add(Act("إيقاف", Lucide.Pause, c.warning) { onOp("suspend") })
        }
        if (d.can.manage) {
            if (sub.online) add(Act("فصل", Lucide.Unplug, c.danger) { onOp("disconnect") })
            if (!sub.boundMac.isNullOrBlank()) add(Act("فك الربط", Lucide.Link2Off, c.info) { onOp("unbind") })
            else if (!sub.lastMac.isNullOrBlank()) add(Act("ربط بالجهاز", Lucide.Link2, c.info) { onOp("bind") })
            if (sub.routerId != null) add(Act("مزامنة", Lucide.RotateCw, c.accent) { onOp("resync") })
            add(Act("كلمة المرور", Lucide.KeyRound, c.violet) { onOp("password") })
        }
        if (task) add(Act("مهمة صيانة", Lucide.Wrench, c.warning) { onOp("task") })
        if (d.can.delete) add(Act("حذف", Lucide.Trash2, c.danger) { onOp("delete") })
    }
    if (acts.isNotEmpty()) ActionGrid(acts, columns = 4)
}

/** كلمة مرور الدخول مخفية حتى الطلب */
@Composable
private fun Secret(password: String, copy: (String) -> Unit) {
    val c = Theme.c
    var reveal by rememberSaveable { mutableStateOf(false) }
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.KeyRound, c.violet, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("كلمة المرور", style = Theme.t.caption, color = c.textFaint)
                Text(
                    if (reveal) password else "•".repeat(password.length.coerceIn(4, 10)),
                    style = Theme.t.mono.copy(fontSize = 17.sp, letterSpacing = 2.sp, textDirection = TextDirection.Ltr), color = c.text, maxLines = 1,
                )
            }
            RoundIcon(if (reveal) Lucide.EyeOff else Lucide.Eye, { reveal = !reveal }, tint = c.textDim, size = 38.dp)
            Spacer(Modifier.width(8.dp))
            RoundIcon(Lucide.Copy, { copy(password) }, tint = c.textDim, size = 38.dp)
        }
    }
}

private fun linkRows(sub: SubscriberRow): List<Pair<String, String?>> = listOf(
    "آخر ظهور" to (if (sub.online) "متصل الآن" else sub.lastOnline?.let { Fmt.ago(it) }),
    "آخر IP" to sub.lastIp,
    "آخر MAC" to sub.lastMac,
    "اسم الجهاز" to sub.lastDevice,
    "الجهاز المرتبط" to sub.boundMac?.let { if (sub.lockMac) "$it · مقفل" else it },
    "IP ثابت" to sub.staticIp,
    "جهاز MikroTik" to sub.router,
).filter { !it.second.isNullOrBlank() }

private fun infoRows(sub: SubscriberRow): List<Pair<String, String?>> = listOf(
    "الهاتف" to sub.phone,
    "هاتف إضافي" to sub.phone2,
    "رقم الهوية" to sub.nationalId,
    "العنوان" to sub.address,
    "المنطقة" to sub.area,
    "تاريخ الإضافة" to sub.createdAt?.let { Fmt.date(it) },
).filter { !it.second.isNullOrBlank() }

/** موقع المشترك: البرج والإحداثيات، مع فتحها على خريطة الشبكة أو في تطبيق الخرائط */
@Composable
private fun PlaceCard(sub: SubscriberRow, copy: (String) -> Unit, onSite: (() -> Unit)?, onMap: (() -> Unit)?) {
    val c = Theme.c
    val context = LocalContext.current
    val lat = sub.lat
    val lng = sub.lng
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
        Text("الموقع", style = Theme.t.heading, color = c.text, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        sub.site?.let { InfoRow("البرج / الموقع", it, valueColor = if (onSite != null) c.primary else null, onClick = onSite) }
        if (lat != null && lng != null) {
            if (sub.site != null) Hairline()
            InfoRow("الإحداثيات", Fmt.ltr("${coord(lat)}, ${coord(lng)}"), mono = true, onClick = { copy("${coord(lat)},${coord(lng)}") })
            Row(Modifier.padding(top = 4.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                onMap?.let { ActionChip("الخريطة", Lucide.Map, it, tint = c.accent) }
                ActionChip("الاتجاهات", Lucide.ExternalLink, { Launch.map(context, lat, lng, sub.name) }, tint = c.info)
            }
        }
    }
}

@Composable
private fun TxRow(tx: Transaction, currency: String, methods: List<KeyLabel>) {
    val c = Theme.c
    val st = txStyle(c, tx.type)
    val detail = listOfNotNull(
        tx.to?.let { "حتى ${Fmt.date(it)}" },
        tx.method?.takeIf { tx.type == "payment" }?.let { m -> methods.firstOrNull { it.key == m }?.label ?: m },
        tx.notes?.takeIf { it.isNotBlank() },
        tx.employee,
    ).dots()
    Glass(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(st.icon, st.color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(listOfNotNull(st.label, tx.plan).dots(), style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (detail.isNotBlank()) Text(detail, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(Fmt.money(tx.amount, currency), style = Theme.t.bodyStrong, color = if (st.sign < 0) c.success else c.text, maxLines = 1)
                Text(Fmt.date(tx.createdAt), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
            }
        }
    }
}

// ---------------------------------------------------------------------
// اللوحات: تجديد، قيد مالي، إيقاف
// ---------------------------------------------------------------------

@Composable
private fun RenewSheet(d: SubscriberDetail, currency: String, busy: Boolean, err: (String) -> String?, onDismiss: () -> Unit, onSubmit: (Map<String, Any?>) -> Unit) {
    val c = Theme.c
    val sub = d.subscriber
    var planId by rememberSaveable { mutableStateOf(sub.planId?.takeIf { id -> d.plans.any { it.id == id } } ?: d.plans.firstOrNull()?.id) }
    var periods by rememberSaveable { mutableIntStateOf(1) }
    val plan = d.plans.firstOrNull { it.id == planId }
    val due = (plan?.price ?: 0.0) * periods
    // المبلغ والمدفوع يتبعان الباقة وعدد الفترات حتى يعدّلهما الموظف بنفسه
    var amount by rememberSaveable { mutableStateOf<String?>(null) }
    var paid by rememberSaveable { mutableStateOf<String?>(null) }
    val amountText = amount ?: Fmt.plain(due)
    val paidText = paid ?: amountText
    var method by rememberSaveable { mutableStateOf(d.methods.firstOrNull()?.key ?: "cash") }
    var from by rememberSaveable { mutableStateOf("auto") }
    var notes by rememberSaveable { mutableStateOf("") }

    val now = Fmt.now()
    val end = Fmt.parse(sub.expiresAt)
    val running = end != null && end.isAfter(now)
    val start = if (from == "now" || !running) now else end
    val until = start.plusDays((plan?.days ?: 30).toLong() * periods)
    val paidValue = Fmt.toDouble(paidText) ?: 0.0

    Sheet("تجديد الاشتراك", onDismiss) {
        if (d.plans.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                d.plans.forEach { p ->
                    OptionRow(p.name, "${Fmt.money(p.price, currency)} · ${Fmt.int(p.days)} ${daysWord(p.days)}", c.primary, p.id == planId) { planId = p.id }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        Stepper(periods, { periods = it }, "عدد الفترات", min = 1, max = 36)
        err("periods")?.let { ErrLine(it) }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(amountText, { amount = amountInput(it) }, "المبلغ المستحق", Modifier.weight(1f), icon = Lucide.ReceiptText, keyboard = KeyboardType.Decimal, ltr = true, error = err("amount"))
            Field(paidText, { paid = amountInput(it) }, "المدفوع الآن", Modifier.weight(1f), icon = Lucide.Banknote, keyboard = KeyboardType.Decimal, ltr = true)
        }
        if (paidValue > 0 && d.methods.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            ChoiceRow("طريقة الدفع", d.methods.map { it.key }, method, { k -> d.methods.firstOrNull { it.key == k }?.label ?: k }, { method = it })
        }
        if (running) {
            Spacer(Modifier.height(12.dp))
            ChoiceRow("بداية الفترة", listOf("auto", "now"), from, { if (it == "auto") "من نهاية الحالية" else "من الآن" }, { from = it })
        }
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText)
        Spacer(Modifier.height(16.dp))
        Span(Fmt.date(start), Fmt.date(until))
        Spacer(Modifier.height(16.dp))
        Button(
            "تجديد", {
                onSubmit(
                    buildMap {
                        put("plan_id", planId)
                        put("periods", periods)
                        if (amount != null) put("amount", amountText)
                        put("paid", paidText.ifBlank { "0" })
                        put("method", method)
                        put("from", from)
                        if (notes.isNotBlank()) put("notes", notes.trim())
                    },
                )
            },
            Modifier.fillMaxWidth(), icon = Lucide.RefreshCw, loading = busy, enabled = planId != null,
        )
    }
}

/** الفترة الجديدة من تاريخ إلى تاريخ */
@Composable
internal fun Span(from: String, to: String) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.primary.copy(alpha = 0.08f)).border(1.dp, c.primary.copy(alpha = 0.25f), shape).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("من", style = Theme.t.caption, color = c.textFaint)
            Text(from, style = Theme.t.bodyStrong, color = c.text)
        }
        Box(Modifier.weight(1f).height(2.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(c.primary.copy(alpha = 0.2f), c.primary))))
        Icon(Lucide.ChevronLeft, null, tint = c.primary, modifier = Modifier.size(18.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text("حتى", style = Theme.t.caption, color = c.textFaint)
            Text(to, style = Theme.t.bodyStrong, color = c.primary)
        }
    }
}

@Composable
internal fun ErrLine(text: String) {
    Text(text, style = Theme.t.caption, color = Theme.c.danger, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
}

@Composable
private fun TxSheet(d: SubscriberDetail, currency: String, busy: Boolean, err: (String) -> String?, onDismiss: () -> Unit, onSubmit: (Map<String, Any?>) -> Unit) {
    val c = Theme.c
    val balance = d.subscriber.balance
    var type by rememberSaveable { mutableStateOf("payment") }
    var amount by rememberSaveable { mutableStateOf(if (balance > 0) Fmt.plain(balance) else "") }
    var method by rememberSaveable { mutableStateOf(d.methods.firstOrNull()?.key ?: "cash") }
    var notes by rememberSaveable { mutableStateOf("") }
    val value = Fmt.toDouble(amount) ?: 0.0
    val after = balance + txStyle(c, type).sign * value

    Sheet("قيد مالي", onDismiss) {
        ChoiceRow("النوع", TxTypes, type, { txStyle(c, it).label }, { type = it }, color = { txStyle(c, it).color })
        Spacer(Modifier.height(12.dp))
        Field(amount, { amount = amountInput(it) }, "المبلغ", icon = Lucide.Coins, keyboard = KeyboardType.Decimal, ltr = true, error = err("amount"))
        if (type == "payment" && d.methods.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            ChoiceRow("طريقة الدفع", d.methods.map { it.key }, method, { k -> d.methods.firstOrNull { it.key == k }?.label ?: k }, { method = it })
        }
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("الرصيد بعد القيد", style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
            val (text, tint) = when {
                after > 0.004 -> "عليه ${Fmt.money(after, currency)}" to c.violet
                after < -0.004 -> "له ${Fmt.money(-after, currency)}" to c.success
                else -> "مسدّد" to c.success
            }
            Text(text, style = Theme.t.bodyStrong, color = tint)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            "تسجيل", {
                onSubmit(
                    buildMap {
                        put("type", type)
                        put("amount", amount)
                        if (type == "payment") put("method", method)
                        if (notes.isNotBlank()) put("notes", notes.trim())
                    },
                )
            },
            Modifier.fillMaxWidth(), icon = Lucide.Check, loading = busy, enabled = value > 0,
        )
    }
}

@Composable
private fun SuspendSheet(busy: Boolean, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var reason by rememberSaveable { mutableStateOf("") }
    Sheet("إيقاف المشترك", onDismiss) {
        Field(reason, { reason = it.take(255) }, "السبب", icon = Lucide.FileText, onDone = { onSubmit(reason.trim()) })
        Spacer(Modifier.height(16.dp))
        Button("إيقاف", { onSubmit(reason.trim()) }, Modifier.fillMaxWidth(), icon = Lucide.Pause, tone = Tone.Danger, loading = busy)
    }
}
