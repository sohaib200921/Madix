package com.madixnexus.android.ui.screens.platform

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Launch
import com.madixnexus.android.core.Picked
import com.madixnexus.android.core.Share
import com.madixnexus.android.core.net.Download
import com.madixnexus.android.core.net.Upload
import com.madixnexus.android.data.BankAccount
import com.madixnexus.android.data.BillingAccount
import com.madixnexus.android.data.BillingData
import com.madixnexus.android.data.PlatformPayment
import com.madixnexus.android.data.PlatformPlan
import com.madixnexus.android.data.TransferRequest
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Constellation
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RingGauge
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberCopy
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.InvoiceR
import com.madixnexus.android.ui.nav.TransferR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.hotspot.CheckRow
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------
// اشتراك الحساب في المنصة: الحالة، الباقات، طلب التجديد بتحويل بنكي، الطلبات، الفواتير، والبريد
// ---------------------------------------------------------------------

private const val RECEIPT_MAX = 6L * 1024 * 1024

private val ReceiptTypes = arrayOf("image/jpeg", "image/png", "image/webp", "application/pdf")

private fun heroColors(a: BillingAccount): List<Color> = when {
    a.phase == "grace" -> listOf(Color(0xFF7C2D12), Color(0xFFC2410C), Color(0xFFF59E0B))
    a.phase == "readonly" || a.phase == "blocked" -> listOf(Color(0xFF450A0A), Color(0xFFB91C1C), Color(0xFFE11D48))
    a.trial -> listOf(Color(0xFF2E1065), Color(0xFF6D28D9), Color(0xFF2563EB))
    else -> listOf(Color(0xFF14286E), Color(0xFF1D4ED8), Color(0xFF0E7490))
}

internal fun transferColor(c: Palette, status: String): Color = when (status) {
    "approved" -> c.success
    "rejected" -> c.danger
    else -> c.warning
}

private fun money(v: Double, currency: String) = Fmt.ltr(Fmt.money(v, currency))

/** مدة الاشتراك بالأشهر بصياغة المنصة نفسها */
internal fun monthsLabel(n: Int): String = when {
    n == 1 -> "شهر"
    n == 2 -> "شهران"
    n == 12 -> "سنة"
    n == 24 -> "سنتان"
    n in 3..10 -> "$n أشهر"
    else -> "$n شهراً"
}

@Composable
fun BillingScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val context = LocalContext.current
    val (state, loader) = rememberLoader("billing") { app.repo.billing() }
    val load by state
    val run = rememberRunner()
    var receipt by remember { mutableStateOf<Pair<TransferRequest, Download>?>(null) }

    RefreshOnReturn { loader.refresh(silent = true); app.platform.refresh(force = true) }

    fun openReceipt(r: TransferRequest) {
        run.fetch("receipt:${r.id}", block = { app.repo.receipt(r.id) }) { dl ->
            if (r.receipt == "pdf" || dl.mime.contains("pdf")) Share.view(context, "receipt-${r.id}.pdf", dl.bytes, "application/pdf")
            else receipt = r to dl
        }
    }

    Screen(
        "الاشتراك",
        subtitle = load.data?.account?.name,
        refreshing = load.refreshing, onRefresh = { loader.refresh() }, spacing = 12.dp,
        bottomBar = if (load.data?.plans?.isNotEmpty() == true) ({
            ActionBar {
                Button("طلب تجديد أو ترقية", { nav.navigate(TransferR(load.data?.account?.planId)) }, Modifier.weight(1f), icon = Lucide.Upload)
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 150.dp) { d ->
            item(key = "hero") { Hero(d) }
            d.whatsapp?.let { wa ->
                item(key = "wa") {
                    Glass(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconOrb(Lucide.MessageCircle, Theme.c.success, size = 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("تفعيل الاشتراك وتجديده عبر واتساب", style = Theme.t.bodyStrong, color = Theme.c.text)
                                if (wa.number.isNotBlank()) LtrText(wa.number, color = Theme.c.textDim, strong = true)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button("تواصل عبر واتساب", { Launch.whatsapp(context, wa.link) }, Modifier.fillMaxWidth(), icon = Lucide.MessageCircle, tone = Tone.Success, height = 46.dp)
                    }
                }
            }
            item(key = "plans-title") { SectionTitle("الباقات") }
            if (d.plans.isEmpty()) {
                item(key = "plans-empty") { EmptyState(Lucide.Package, "لا توجد باقات معروضة حالياً") }
            } else {
                item(key = "plans") {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) { d.plans.forEach { p -> PlanCard(p, d.currency) { nav.navigate(TransferR(p.id)) } } }
                }
            }
            item(key = "req-title") { SectionTitle("طلباتي") }
            item(key = "requests") {
                Glass(Modifier.fillMaxWidth(), padding = PaddingValues(6.dp)) {
                    if (d.requests.isEmpty()) Text("لا توجد طلبات.", style = Theme.t.body, color = Theme.c.textDim, modifier = Modifier.padding(12.dp))
                    d.requests.forEach { r -> RequestRow(r, busy = run.isBusy("receipt:${r.id}")) { openReceipt(r) } }
                }
            }
            item(key = "inv-title") { SectionTitle("الفواتير") }
            item(key = "payments") {
                Glass(Modifier.fillMaxWidth(), padding = PaddingValues(6.dp)) {
                    if (d.payments.isEmpty()) Text("لا توجد فواتير.", style = Theme.t.body, color = Theme.c.textDim, modifier = Modifier.padding(12.dp))
                    d.payments.forEach { p -> PaymentRow(p) { nav.navigate(InvoiceR(p.id)) } }
                }
            }
            item(key = "email") {
                EmailCard(d.account.email) { email -> loader.patch { x -> x.copy(account = x.account.copy(email = email)) } }
            }
        }
    }

    receipt?.let { (r, dl) ->
        val bitmap = remember(dl) { BitmapFactory.decodeByteArray(dl.bytes, 0, dl.bytes.size) }
        Sheet("صورة التحويل", { receipt = null }) {
            if (bitmap != null) {
                Image(
                    bitmap.asImageBitmap(), "صورة التحويل",
                    Modifier.fillMaxWidth().heightIn(max = 520.dp).clip(RoundedCornerShape(16.dp)).background(Theme.c.surfaceHigh),
                    contentScale = ContentScale.Fit,
                )
            } else {
                Text("تعذّرت قراءة الصورة.", style = Theme.t.body, color = Theme.c.textDim)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                "مشاركة", { Share.file(context, dl.name.ifBlank { "receipt-${r.id}.jpg" }, dl.bytes, dl.mime) },
                Modifier.fillMaxWidth(), icon = Lucide.Share2, tone = Tone.Neutral,
            )
        }
    }
}

/** حالة الاشتراك: الباقة، المرحلة، تاريخ الانتهاء، والأيام المتبقية */
@Composable
private fun Hero(d: BillingData) {
    val a = d.account
    val shape = RoundedCornerShape(26.dp)
    val current = d.plans.firstOrNull { it.current }
    Box(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(heroColors(a))).border(1.dp, Color.White.copy(alpha = 0.15f), shape)) {
        Constellation(Modifier.matchParentSize(), color = Color.White, accent = Brand.Ice, count = 12, seed = 19, intensity = 0.4f)
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (a.phase == "ok") Lucide.BadgeCheck else Lucide.CalendarClock, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        a.planName ?: if (a.trial) "الفترة التجريبية" else "اشتراك مفعّل", style = Theme.t.title, color = Color.White,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(a.phaseLabel, Color.White, onHero = true)
                    if (d.pending > 0) Tag("طلب بانتظار الموافقة", Color.White, icon = Lucide.Hourglass, onHero = true)
                }
                Spacer(Modifier.height(10.dp))
                val end = Fmt.ltr(Fmt.date(a.end))
                val until = Fmt.ltr(Fmt.date(a.phaseEnds))
                Text(
                    when {
                        a.end == null -> "بدون تاريخ انتهاء"
                        a.phase == "ok" -> "ينتهي في $end"
                        a.phase == "grace" -> "انتهى في $end · يعمل النظام كاملاً حتى $until"
                        else -> "انتهى في $end · العرض فقط حتى $until"
                    },
                    style = Theme.t.body, color = Color.White.copy(alpha = 0.88f),
                )
            }
            if (a.phase == "ok" && a.end != null && a.daysLeft != null) {
                Spacer(Modifier.width(12.dp))
                val span = ((current?.months ?: 1) * 30).coerceAtLeast(a.daysLeft)
                RingGauge((a.daysLeft.toFloat() / span.coerceAtLeast(1)).coerceIn(0.02f, 1f), size = 92.dp, thickness = 8.dp, color = Color.White) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (a.daysLeft == 0) "<1" else Fmt.int(a.daysLeft), style = Theme.t.number, color = Color.White)
                        Text("يوم", style = Theme.t.caption, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanCard(p: PlatformPlan, currency: String, onPick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(24.dp)
    val edge = when {
        p.current -> c.success
        p.featured -> c.primary
        else -> c.stroke
    }
    Column(
        Modifier.width(270.dp).clip(shape).background(c.surface)
            .then(if (p.featured) Modifier.background(c.primary.copy(alpha = 0.05f)) else Modifier)
            .border(if (p.featured || p.current) 1.6.dp else 1.dp, edge, shape).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(p.name, style = Theme.t.heading, color = c.text)
                if (p.tagline.isNotBlank()) Text(p.tagline, style = Theme.t.caption, color = c.textDim)
            }
            when {
                p.current -> Tag("باقتك الحالية", c.success)
                p.featured -> Tag("الأكثر طلباً", c.primary, icon = Lucide.Sparkles)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(Fmt.num(p.price), style = Theme.t.display.copy(textDirection = TextDirection.Ltr), color = c.text)
            Spacer(Modifier.width(6.dp))
            Text("$currency / ${p.monthsLabel}", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(bottom = 6.dp))
        }
        Spacer(Modifier.height(12.dp))
        p.lines.forEach { line ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Icon(Lucide.Check, null, tint = c.success, modifier = Modifier.padding(top = 3.dp).size(14.dp))
                Spacer(Modifier.width(8.dp))
                Text(line, style = Theme.t.body, color = c.text)
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(if (p.current) "تجديد" else "اختيار", onPick, Modifier.fillMaxWidth(), icon = Lucide.ChevronLeft, tone = if (p.featured || p.current) Tone.Brand else Tone.Neutral, height = 44.dp)
    }
}

@Composable
private fun RequestRow(r: TransferRequest, busy: Boolean, onReceipt: () -> Unit) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconOrb(Lucide.Receipt, transferColor(c, r.status), size = 38.dp, iconSize = 18.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(listOf(money(r.amount, r.currency), r.planName).filter { it.isNotBlank() }.joinToString(" · "), style = Theme.t.bodyStrong, color = c.text)
            Text(
                listOfNotNull(Fmt.dateTime(r.createdAt), r.monthsLabel.takeIf { it.isNotBlank() }, r.reference?.let { "رقم العملية ${Fmt.ltr(it)}" }).joinToString(" · "),
                style = Theme.t.caption, color = c.textDim,
            )
            r.adminNote?.takeIf { it.isNotBlank() }?.let { Text(it, style = Theme.t.caption, color = c.danger) }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Tag(r.statusLabel, transferColor(c, r.status))
            if (r.receipt != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).pressable(enabled = !busy, onClick = onReceipt).padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (r.receipt == "pdf") Lucide.FileText else Lucide.Image, null, tint = c.primary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (busy) "جارٍ الفتح" else "الإيصال", style = Theme.t.caption, color = c.primary)
                }
            }
        }
    }
}

@Composable
private fun PaymentRow(p: PlatformPayment, onOpen: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).pressable(onClick = onOpen).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconOrb(Lucide.Banknote, c.success, size = 38.dp, iconSize = 18.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(money(p.amount, p.currency), style = Theme.t.bodyStrong, color = c.text)
            Text(
                listOfNotNull(Fmt.date(p.createdAt), p.paidUntil?.let { "حتى ${Fmt.ltr(Fmt.date(it))}" }, p.invoiceNo.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) }).joinToString(" · "),
                style = Theme.t.caption, color = c.textDim,
            )
        }
        Row(
            Modifier.clip(RoundedCornerShape(12.dp)).background(c.primary.copy(alpha = 0.10f)).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.FileDown, null, tint = c.primary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("الفاتورة", style = Theme.t.label, color = c.primary)
        }
    }
}

@Composable
private fun EmailCard(current: String, onSaved: (String) -> Unit) {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    var email by rememberSaveable(current) { mutableStateOf(current) }
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Mail, c.info, size = 36.dp, iconSize = 17.dp)
            Spacer(Modifier.width(10.dp))
            Text("بريد الفواتير والتنبيهات", style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
            if (current.isNotBlank()) Tag("مضبوط", c.success)
        }
        Spacer(Modifier.height(12.dp))
        Field(email, { email = it.take(120) }, "البريد الإلكتروني", ltr = true, keyboard = KeyboardType.Email, error = run.err("email"))
        Spacer(Modifier.height(10.dp))
        val value = email.trim()
        Button(
            "حفظ", { run.run("email", onDone = { onSaved(value) }) { app.repo.billingEmail(value) } },
            Modifier.fillMaxWidth(), icon = Lucide.Check, tone = Tone.Neutral, height = 46.dp, loading = run.isBusy("email"), enabled = value != current,
        )
    }
}

// ---------------------------------------------------------------------
// طلب تجديد أو ترقية بتحويل بنكي
// ---------------------------------------------------------------------

@Composable
fun TransferScreen(plan: Long? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val (state, loader) = rememberLoader("billing-transfer") { app.repo.billing() }
    val load by state
    Screen("طلب تجديد أو ترقية", subtitle = "تحويل بنكي", refreshing = load.refreshing, onRefresh = { loader.refresh() }, spacing = 12.dp) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 120.dp) { d ->
            if (d.plans.isEmpty()) {
                item(key = "empty") { EmptyState(Lucide.Package, "لا توجد باقات معروضة حالياً") }
                return@loaded
            }
            item(key = "form") {
                TransferForm(d, plan) {
                    app.changed()
                    app.platform.refresh(force = true)
                    nav.popBackStack()
                }
            }
        }
    }
}

@Composable
private fun TransferForm(d: BillingData, initialPlan: Long?, onSent: () -> Unit) {
    val app = LocalApp.current
    val context = LocalContext.current
    val c = Theme.c
    val run = rememberRunner()
    val copy = rememberCopy()
    val scope = rememberCoroutineScope()
    var planId by rememberSaveable { mutableLongStateOf(d.plans.firstOrNull { it.id == initialPlan }?.id ?: d.plans.firstOrNull { it.current }?.id ?: d.plans.first().id) }
    var periods by rememberSaveable { mutableIntStateOf(1) }
    var amount by rememberSaveable { mutableStateOf("") }
    var touched by rememberSaveable { mutableStateOf(false) }
    var bank by rememberSaveable { mutableStateOf(d.banks.firstOrNull()?.id) }
    var reference by rememberSaveable { mutableStateOf("") }
    var sender by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var file by remember { mutableStateOf<Upload?>(null) }
    var fileError by remember { mutableStateOf<String?>(null) }
    var reading by remember { mutableStateOf(false) }
    val p = d.plans.firstOrNull { it.id == planId } ?: d.plans.first()
    val total = Math.round(p.price * periods * 100) / 100.0
    // المبلغ يتبع الباقة والمدد ما لم يعدّله المستخدم بنفسه (كما في صفحة الاشتراك)
    LaunchedEffect(planId, periods) { if (!touched) amount = Fmt.plain(total) }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        reading = true
        fileError = null
        scope.launch {
            try {
                val type = context.contentResolver.getType(uri).orEmpty()
                file = if (type == "application/pdf") Picked.file(context, uri, "receipt", RECEIPT_MAX, "receipt.pdf")
                else Picked.image(context, uri, "receipt", edge = 2200, max = 3_000_000)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fileError = e.message ?: "تعذّرت قراءة الملف."
            } finally {
                reading = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Glass(Modifier.fillMaxWidth()) {
            Text("الباقة", style = Theme.t.label, color = c.textDim)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                d.plans.forEach { x ->
                    CheckRow(
                        x.name, x.id == planId, { planId = x.id; touched = false },
                        subtitle = "${Fmt.num(x.price)} ${d.currency} / ${x.monthsLabel}" + if (x.current) " · باقتك الحالية" else "",
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Stepper(periods, { periods = it }, "عدد المدد", min = 1, max = 12)
            Spacer(Modifier.height(12.dp))
            Field(
                amount, { amount = it.take(14); touched = true }, "المبلغ المحوَّل (${d.currency})",
                icon = Lucide.Banknote, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("amount"),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "${monthsLabel(p.months * periods)} · ${money(total, d.currency)}",
                style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp),
            )
        }
        if (d.banks.isNotEmpty()) {
            Glass(Modifier.fillMaxWidth()) {
                Text("حوِّل إلى", style = Theme.t.label, color = c.textDim)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.banks.forEach { b -> BankOption(b, b.id == bank, { bank = b.id }) { copy(b.number) } }
                }
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Field(reference, { reference = it.take(80) }, "رقم العملية", icon = Lucide.Hash, ltr = true)
            Spacer(Modifier.height(10.dp))
            Field(sender, { sender = it.take(120) }, "اسم المحوِّل", icon = Lucide.User)
            Spacer(Modifier.height(10.dp))
            Field(note, { note = it.take(255) }, "ملاحظة", icon = Lucide.FileText)
        }
        ReceiptPicker(file, reading, fileError ?: run.err("receipt"), onPick = { pick.launch(ReceiptTypes) }, onRemove = { file = null })
        Button(
            "إرسال الطلب", {
                val f = file ?: return@Button
                run.run("send", onDone = { onSent() }) {
                    app.repo.billingSubmit(
                        mapOf(
                            "plan_id" to planId, "periods" to periods, "amount" to amount.trim(), "bank_account_id" to bank,
                            "reference" to reference.trim(), "sender_name" to sender.trim(), "note" to note.trim(),
                        ),
                        f,
                    )
                }
            },
            Modifier.fillMaxWidth(), icon = Lucide.Send, loading = run.isBusy("send"),
            enabled = file != null && (Fmt.toDouble(amount) ?: 0.0) > 0.0 && !reading,
        )
    }
}

@Composable
private fun BankOption(b: BankAccount, selected: Boolean, onSelect: () -> Unit, onCopy: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (selected) c.primary.copy(alpha = 0.08f) else Color.Transparent)
            .border(if (selected) 1.6.dp else 1.dp, if (selected) c.primary else c.stroke, shape).pressable(onClick = onSelect).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(20.dp).clip(CircleShape).border(1.6.dp, if (selected) c.primary else c.strokeStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Box(Modifier.size(10.dp).clip(CircleShape).background(c.primary)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(b.label, style = Theme.t.bodyStrong, color = c.text)
            if (b.holder.isNotBlank()) Text(b.holder, style = Theme.t.caption, color = c.textDim)
            Text(b.number, style = Theme.t.bodyStrong.copy(textDirection = TextDirection.Ltr), color = c.text)
            if (b.details.isNotBlank()) Text(b.details, style = Theme.t.caption, color = c.textFaint)
        }
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.primary.copy(alpha = 0.10f)).pressable(onClick = onCopy),
            contentAlignment = Alignment.Center,
        ) { Icon(Lucide.Copy, "نسخ الرقم", tint = c.primary, modifier = Modifier.size(16.dp)) }
    }
}

/** صورة التحويل أو ملف PDF: اختيار، ومعاينة، وإزالة */
@Composable
private fun ReceiptPicker(file: Upload?, reading: Boolean, error: String?, onPick: () -> Unit, onRemove: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(20.dp)
    Column {
        if (file == null) {
            Column(
                Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.4.dp, if (error != null) c.danger else c.strokeStrong, shape)
                    .pressable(enabled = !reading, onClick = onPick).padding(vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconOrb(Lucide.Upload, c.primary, size = 46.dp)
                Spacer(Modifier.height(8.dp))
                Text(if (reading) "جارٍ تجهيز الملف" else "صورة التحويل", style = Theme.t.bodyStrong, color = c.text)
                Text("JPG · PNG · WebP · PDF", style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textFaint)
            }
        } else {
            val preview = remember(file) { if (file.mime.startsWith("image/")) BitmapFactory.decodeByteArray(file.bytes, 0, file.bytes.size) else null }
            Row(
                Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.stroke, shape).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (preview != null) {
                    Image(preview.asImageBitmap(), null, Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                } else {
                    IconOrb(Lucide.FileText, c.danger, size = 64.dp, iconSize = 26.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(file.name, style = Theme.t.bodyStrong.copy(textDirection = TextDirection.Ltr), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${Fmt.one(file.bytes.size / 1024.0 / 1024.0)} MB", style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textDim)
                }
                Box(Modifier.size(36.dp).clip(CircleShape).pressable(onClick = onRemove), contentAlignment = Alignment.Center) {
                    Icon(Lucide.X, "إزالة", tint = c.textDim, modifier = Modifier.size(18.dp))
                }
            }
        }
        error?.let { ErrLine(it) }
    }
}
