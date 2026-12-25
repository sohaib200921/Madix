package com.madixnexus.android.ui.screens.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.latin
import com.madixnexus.android.data.CardDetail
import com.madixnexus.android.data.CardRow
import com.madixnexus.android.data.LookupResult
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Act
import com.madixnexus.android.ui.components.ActionGrid
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.Constellation
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.InfoCard
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RingGauge
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberCopy
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.nav.PrintR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.network.SessionCard
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.delay
import kotlin.random.Random

// ---------------------------------------------------------------------
// تفاصيل الكرت
// ---------------------------------------------------------------------

@Composable
fun CardScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val run = rememberRunner()
    val copy = rememberCopy()
    val (state, loader) = rememberLoader("card:$id") { app.repo.card(id) }
    val load by state
    val d = load.data
    var op by rememberSaveable { mutableStateOf<String?>(null) }
    val busy = run.busy != null
    val currency = s.network?.currency ?: "₪"

    // ما دام الكرت متصلاً تبقى أرقامه حيّة
    val online = (d?.card?.online ?: 0) > 0
    LaunchedEffect(online) { while (online) { delay(15_000); loader.refresh(silent = true) } }

    fun act(o: String, extra: Map<String, Any?> = emptyMap()) {
        run.run(key = o, onDone = { r ->
            op = null
            val job = r.jobId
            when {
                job != null -> nav.navigate(JobR(job)) { if (o == "delete") popUpTo<CardR> { inclusive = true } }
                o == "delete" -> nav.popBackStack()
                else -> loader.refresh(silent = true)
            }
        }) { app.repo.cardAction(id, o, extra) }
    }

    Screen(
        d?.card?.username ?: "الكرت",
        subtitle = d?.card?.category?.takeIf { it.isNotBlank() },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { d?.card?.let { card -> RoundIcon(Lucide.Copy, { copy(card.username) }) } },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 200.dp) { data ->
            val card = data.card
            item(key = "hero") { TicketHero(card, currency, copy) }
            card.blockReason?.let { reason -> item(key = "block") { BlockBanner(reason) } }
            item(key = "usage") { UsagePanel(card) }
            item(key = "acts") { CardActions(data, { op = it }) { nav.navigate(PrintR(ids = card.id.toString())) } }
            card.notes?.takeIf { it.isNotBlank() }?.let { notes -> item(key = "notes") { NotesCard(notes) } }
            val rows = infoRows(card, currency)
            if (rows.isNotEmpty()) item(key = "info") { InfoCard(rows, title = "التفاصيل") }
            if (data.sessions.isNotEmpty()) {
                item(key = "sessions") { SectionTitle("الجلسات") }
                items(data.sessions, key = { "s${it.id}" }) { row -> SessionCard(row, onOpen = null, onDisconnect = null, history = true) }
            }
        }
    }

    val card = d?.card ?: return
    when (val o = op) {
        null -> Unit
        "password" -> PasswordSheet(busy, { op = null }) { act("password", mapOf("password" to it)) }
        "extend" -> ExtendSheet("تمديد الكرت", busy, { op = null }) { act("extend", it) }
        "disable" -> ReasonSheet("تعطيل الكرت", "تعطيل", busy, { op = null }) { act("disable", mapOf("reason" to it)) }
        "push" -> PushSheet("رفع الكرت", busy, { op = null }) { act("push", mapOf("routers" to it)) }
        "notes" -> NotesSheet(card.notes.orEmpty(), busy, { op = null }) { act("notes", mapOf("notes" to it)) }
        else -> {
            val (question, verb) = when (o) {
                "enable" -> "تفعيل الكرت؟" to "تفعيل"
                "disconnect" -> "فصل جلسات الكرت؟" to "فصل"
                "unbind" -> "فك ربط الكرت بجهازه؟" to "فك الربط"
                "reset" -> "إعادة الكرت إلى حالته الأولى؟" to "إعادة ضبط"
                "delete" -> "حذف الكرت نهائياً؟" to "حذف"
                else -> "$o؟" to "تنفيذ"
            }
            Confirm(question, confirm = verb, danger = o == "delete" || o == "reset", onDismiss = { op = null }) {
                op = null
                act(o)
            }
        }
    }
}

/** شكل التذكرة الكبيرة: فتحتان على الجانبين عند خط القطع بين الوجه والكعب */
private class HeroShape(private val cut: Dp, private val radius: Dp = 28.dp, private val notch: Dp = 13.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { radius.toPx() }
        val n = with(density) { notch.toPx() }
        val y = with(density) { cut.toPx() }.coerceAtMost(size.height)
        val body = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))) }
        val holes = Path().apply {
            addOval(Rect(Offset(0f, y), n))
            addOval(Rect(Offset(size.width, y), n))
        }
        return Outline.Generic(Path.combine(PathOperation.Difference, body, holes))
    }

    override fun equals(other: Any?) = other is HeroShape && other.cut == cut && other.radius == radius && other.notch == notch
    override fun hashCode() = cut.hashCode() * 31 + radius.hashCode()
}

private val HeroTop = 158.dp

@Composable
private fun TicketHero(card: CardRow, currency: String, copy: (String) -> Unit) {
    val c = Theme.c
    val color = hex(card.color)
    val st = Status.card(c, card.status, card.disabled)
    val shape = remember { HeroShape(HeroTop) }
    val deep = lerp(color, Color.Black, 0.55f)
    val perforation = c.strokeStrong
    var reveal by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.stroke, shape)) {
        Box(Modifier.fillMaxWidth().height(HeroTop).background(Brush.linearGradient(listOf(color, deep)))) {
            Constellation(Modifier.matchParentSize(), color = Color.White, accent = Color.White, count = 14, seed = card.id.toInt(), intensity = 0.5f)
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(card.category, style = Theme.t.label, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (card.online > 0) {
                        HeroPill("متصل", live = true)
                        Spacer(Modifier.width(6.dp))
                    }
                    HeroPill(st.label)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    card.username,
                    style = Theme.t.mono.copy(fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold, textDirection = TextDirection.Ltr),
                    color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.pressable(scaleTo = 0.96f) { copy(card.username) },
                )
                val chips = listOfNotNull(card.shortCode?.let { "#$it" }, card.batch)
                if (chips.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { chips.forEach { HeroPill(it, faint = true) } }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val inset = 13.dp.toPx() + 8.dp.toPx()
                    drawLine(
                        perforation, Offset(inset, 0f), Offset(size.width - inset, 0f), strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                    )
                }
                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (card.password.isNotBlank()) {
                Column(Modifier.weight(1f)) {
                    Text("كلمة المرور", style = Theme.t.caption, color = c.textFaint)
                    Text(
                        if (reveal) card.password else "•".repeat(card.password.length.coerceIn(4, 10)),
                        style = Theme.t.mono.copy(fontSize = 18.sp, letterSpacing = 2.sp, textDirection = TextDirection.Ltr), color = c.text, maxLines = 1,
                    )
                }
                MiniIcon(if (reveal) Lucide.EyeOff else Lucide.Eye) { reveal = !reveal }
                MiniIcon(Lucide.Copy) { copy(card.password) }
            } else {
                Column(Modifier.weight(1f)) {
                    Text("الإنشاء", style = Theme.t.caption, color = c.textFaint)
                    Text(Fmt.date(card.createdAt), style = Theme.t.bodyStrong, color = c.text)
                }
            }
            val price = card.salePrice ?: card.price
            if (price != null) {
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text("السعر", style = Theme.t.caption, color = c.textFaint)
                    FitText(Fmt.money(price, currency), Theme.t.number, c.text)
                }
            }
        }
    }
}

@Composable
private fun HeroPill(text: String, live: Boolean = false, faint: Boolean = false) {
    Row(
        Modifier.clip(CircleShape).background(Color.White.copy(alpha = if (faint) 0.14f else 0.22f)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (live) {
            StatusDot(Brand.Mint, pulse = true, size = 6.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = Theme.t.label, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun MiniIcon(icon: ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).pressable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Theme.c.textDim, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun BlockBanner(reason: String) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.danger.copy(alpha = 0.10f)).border(1.dp, c.danger.copy(alpha = 0.35f), shape).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.ShieldAlert, null, tint = c.danger, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(reason, style = Theme.t.bodyStrong, color = c.danger)
    }
}

/** ثلاث حلقات: الوقت والبيانات والصلاحية، بلون يشتد كلما اقترب النفاد */
@Composable
private fun UsagePanel(card: CardRow) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(start = 8.dp, end = 8.dp, top = 18.dp, bottom = 14.dp)) {
        Row(Modifier.fillMaxWidth()) {
            val time = card.timeLimit
            Gauge(
                "الوقت", time?.let { (card.usedSeconds.toFloat() / it).coerceIn(0f, 1f) },
                if (time == null) "∞" else Fmt.duration(card.timeLeft ?: (time - card.usedSeconds).coerceAtLeast(0)),
                if (time == null) "بلا حد" else "من ${Fmt.span(time)}", c.primary, Modifier.weight(1f),
            )
            val data = card.dataLimit
            Gauge(
                "البيانات", data?.let { (card.usedBytes.toFloat() / it).coerceIn(0f, 1f) },
                if (data == null) "∞" else Fmt.bytes(card.dataLeft ?: (data - card.usedBytes).coerceAtLeast(0)),
                if (data == null) "بلا حد" else "من ${Fmt.bytes(data)}", c.accent, Modifier.weight(1f),
            )
            val validity = card.validity
            val started = card.firstLogin != null
            val left = card.untilExpiry
            Gauge(
                "الصلاحية",
                when {
                    validity == null -> null
                    !started || left == null -> 0f
                    else -> (1f - left.toFloat() / validity).coerceIn(0f, 1f)
                },
                when {
                    validity == null -> "∞"
                    !started -> Fmt.duration(validity)
                    else -> Fmt.duration((left ?: 0).coerceAtLeast(0))
                },
                when {
                    validity == null -> "بلا حد"
                    !started -> "لم تبدأ"
                    else -> Fmt.date(card.expiresAt)
                },
                c.violet, Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))
        Hairline()
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, start = 10.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Activity, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("الاستخدام", style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
            Text("${Fmt.duration(card.usedSeconds)}  ·  ${Fmt.bytes(card.usedBytes)}", style = Theme.t.bodyStrong, color = c.text)
        }
    }
}

@Composable
private fun Gauge(label: String, fraction: Float?, center: String, foot: String, color: Color, modifier: Modifier) {
    val c = Theme.c
    val tint = when {
        fraction == null -> c.textFaint
        fraction >= 0.9f -> c.danger
        fraction >= 0.7f -> c.warning
        else -> color
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        RingGauge(fraction ?: 0f, size = 84.dp, thickness = 7.dp, color = tint) {
            Text(center, style = Theme.t.label.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 1, modifier = Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = Theme.t.label, color = c.text)
        Text(foot, style = Theme.t.caption, color = c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CardActions(d: CardDetail, onOp: (String) -> Unit, onPrint: () -> Unit) {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val card = d.card
    // كل إجراءات الكرت تمر عبر صلاحية فحص الكروت، ثم صلاحية الإجراء نفسه
    val use = s.can("check.use")
    val acts = buildList {
        if (use && d.can.password) add(Act("كلمة المرور", Lucide.KeyRound, c.violet) { onOp("password") })
        if (use && d.can.actions) {
            add(Act("تمديد", Lucide.Hourglass, c.primary) { onOp("extend") })
            if (card.disabled) add(Act("تفعيل", Lucide.CircleCheck, c.success) { onOp("enable") })
            else add(Act("تعطيل", Lucide.Ban, c.warning) { onOp("disable") })
            if (card.online > 0) add(Act("فصل", Lucide.Unplug, c.danger) { onOp("disconnect") })
            if (!card.boundMac.isNullOrBlank()) add(Act("فك الربط", Lucide.Link2Off, c.info) { onOp("unbind") })
            add(Act("إعادة ضبط", Lucide.RotateCcw, c.warning) { onOp("reset") })
        }
        if (use && s.can("cards.manage") && s.can("routers.view")) add(Act("رفع", Lucide.CloudUpload, c.info) { onOp("push") })
        if (s.can("cards.print")) add(Act("طباعة", Lucide.Printer, c.primary) { onPrint() })
        if (use) add(Act("ملاحظات", Lucide.FileText, c.accent) { onOp("notes") })
        if (use && d.can.delete) add(Act("حذف", Lucide.Trash2, c.danger) { onOp("delete") })
    }
    if (acts.isNotEmpty()) ActionGrid(acts, columns = 4)
}

@Composable
internal fun NotesCard(notes: String) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.FileText, null, tint = c.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("ملاحظات", style = Theme.t.label, color = c.textDim)
        }
        Spacer(Modifier.height(8.dp))
        Text(notes, style = Theme.t.body, color = c.text)
    }
}

private fun infoRows(card: CardRow, currency: String): List<Pair<String, String?>> = listOf(
    "الدفعة" to card.batch,
    "الموزع" to card.distributor,
    "الإنشاء" to card.createdAt?.let { Fmt.dateTime(it) },
    "البيع" to card.soldAt?.let { Fmt.dateTime(it) },
    "سعر البيع" to card.salePrice?.let { Fmt.money(it, currency) },
    "أول دخول" to card.firstLogin?.let { Fmt.dateTime(it) },
    "آخر دخول" to card.lastLogin?.let { Fmt.dateTime(it) },
    "الانتهاء" to (card.expiresAt ?: card.endedAt)?.let { Fmt.dateTime(it) },
    "الجهاز المرتبط" to card.boundMac,
    "آخر MAC" to card.lastMac,
    "آخر IP" to card.lastIp,
    "اسم الجهاز" to card.lastDevice,
    "آخر MikroTik" to card.lastRouter,
).filter { !it.second.isNullOrBlank() }

@Composable
internal fun PasswordSheet(busy: Boolean, onDismiss: () -> Unit, digits: Int = 6, onSubmit: (String) -> Unit) {
    val c = Theme.c
    var pw by remember { mutableStateOf("") }
    Sheet("كلمة المرور", onDismiss) {
        Field(
            pw, { v -> pw = v.filterNot { it.isWhitespace() }.take(32) }, "كلمة المرور الجديدة",
            icon = Lucide.KeyRound, ltr = true, imeAction = ImeAction.Done, onDone = { onSubmit(pw) },
            trailing = {
                Box(Modifier.size(38.dp).clip(CircleShape).pressable { pw = (1..digits).joinToString("") { Random.nextInt(10).toString() } }, contentAlignment = Alignment.Center) {
                    Icon(Lucide.Shuffle, null, tint = c.primary, modifier = Modifier.size(18.dp))
                }
            },
        )
        Spacer(Modifier.height(16.dp))
        Button("حفظ", { onSubmit(pw) }, Modifier.fillMaxWidth(), icon = Lucide.Save, loading = busy)
    }
}

@Composable
private fun NotesSheet(initial: String, busy: Boolean, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var notes by remember { mutableStateOf(initial) }
    Sheet("ملاحظات", onDismiss) {
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 3)
        Spacer(Modifier.height(16.dp))
        Button("حفظ", { onSubmit(notes.trim()) }, Modifier.fillMaxWidth(), icon = Lucide.Save, loading = busy)
    }
}

// ---------------------------------------------------------------------
// فحص كرت: رقم، اسم مستخدم، رقم مختصر أو عنوان MAC
// ---------------------------------------------------------------------

/** النتائج تبقى عند الرجوع من تفاصيل الكرت */
class LookupModel : ViewModel() {
    var result by mutableStateOf<LookupResult?>(null)
    var auto = true
}

@Composable
fun LookupScreen(q: String?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val vm: LookupModel = viewModel()
    var query by rememberSaveable { mutableStateOf(q.orEmpty()) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun go() {
        val v = query.trim()
        if (v.isEmpty() || run.busy != null) return
        keyboard?.hide()
        run.fetch(block = { app.repo.lookup(v) }) { r ->
            val m = r.match
            when {
                m != null -> {
                    vm.result = null
                    nav.navigate(if (m.type == "subscriber") SubscriberR(m.id) else CardR(m.id))
                }
                r.items.size == 1 -> {
                    vm.result = r
                    nav.navigate(CardR(r.items[0].id))
                }
                else -> vm.result = r
            }
        }
    }

    LaunchedEffect(Unit) {
        if (vm.auto) {
            vm.auto = false
            if (!q.isNullOrBlank()) go() else {
                delay(280)
                val _ = runCatching { focus.requestFocus() }
            }
        }
    }

    Screen("فحص كرت") {
        item(key = "input") { ScanInput(query, { query = it }, run.busy != null, focus) { go() } }
        val r = vm.result
        if (r != null) {
            if (r.items.isEmpty()) item(key = "none") { EmptyState(Lucide.Search, "لا توجد نتائج") }
            else {
                item(key = "head") { SectionTitle("النتائج") { Text(Fmt.int(r.items.size), style = Theme.t.label, color = Theme.c.textDim) } }
                items(r.items, key = { "c${it.id}" }) { card -> CardItem(card, onClick = { nav.navigate(CardR(card.id)) }) }
            }
        }
    }
}

/** حقل الفحص: إطار متدرج ورمز كبير، وزر دائري للتنفيذ */
@Composable
private fun ScanInput(value: String, onChange: (String) -> Unit, busy: Boolean, focus: FocusRequester, onGo: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(26.dp)
    Box(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(Brand.Gradient)).padding(1.5.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(c.surface).padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 16.dp)) {
            Text("رقم الكرت", style = Theme.t.label, color = c.textDim)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
                BasicTextField(
                    value = value,
                    onValueChange = { v -> onChange(v.latin().replace("\n", "").take(40)) },
                    singleLine = true,
                    textStyle = Theme.t.mono.copy(fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = 2.sp, color = c.text, textDirection = TextDirection.Ltr),
                    cursorBrush = SolidColor(c.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false),
                    keyboardActions = KeyboardActions(onSearch = { onGo() }, onDone = { onGo() }),
                    modifier = Modifier.weight(1f).focusRequester(focus).padding(vertical = 6.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(Brand.Gradient)).pressable(enabled = !busy && value.isNotBlank(), onClick = onGo),
                    contentAlignment = Alignment.Center,
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.4.dp)
                    else Icon(Lucide.ScanLine, "فحص", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}
