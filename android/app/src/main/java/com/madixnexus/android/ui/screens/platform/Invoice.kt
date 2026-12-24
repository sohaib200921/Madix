package com.madixnexus.android.ui.screens.platform

import android.graphics.Bitmap
import android.text.Layout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Pdf
import com.madixnexus.android.core.PdfCanvas
import com.madixnexus.android.core.Share
import com.madixnexus.android.data.InvoiceData
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.InfoRow
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max

// ---------------------------------------------------------------------
// فاتورة دفعة الاشتراك: مستند PDF أصلي بتصميم فاتورة المنصة، يُعرض ويُشارك ويُطبع
// ---------------------------------------------------------------------

private fun amountText(v: Double, currency: String) = (String.format(Locale.US, "%,.2f", v) + " " + currency).trim()

@Composable
fun InvoiceScreen(id: Long) {
    val app = LocalApp.current
    val context = LocalContext.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val (state, loader) = rememberLoader("invoice:$id") { app.repo.invoice(id) }
    val load by state
    val d = load.data
    var busy by remember { mutableStateOf<String?>(null) }
    val preview by produceState<Bitmap?>(null, d) {
        value = d?.let { x -> withContext(Dispatchers.Default) { runCatching { Pdf.bitmap(context, 2f) { drawInvoice(x) } }.getOrNull() } }
    }

    fun export(kind: String) {
        val x = d ?: return
        if (busy != null) return
        busy = kind
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.Default) { Pdf.build(context) { drawInvoice(x) } }
                val name = "invoice-${x.invoice.no.ifBlank { x.invoice.id.toString() }}.pdf"
                when (kind) {
                    "print" -> if (!Pdf.print(context, name, bytes)) notice.error("تعذّرت الطباعة على هذا الجهاز.")
                    "open" -> Share.view(context, name, bytes, "application/pdf")
                    else -> Share.file(context, name, bytes, "application/pdf")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                notice.error(e.friendly())
            } finally {
                busy = null
            }
        }
    }

    Screen(
        "الفاتورة",
        subtitle = d?.invoice?.no?.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) },
        refreshing = load.refreshing, onRefresh = { loader.refresh() }, spacing = 14.dp,
        bottomBar = if (d != null) ({
            ActionBar {
                Button("مشاركة PDF", { export("share") }, Modifier.weight(1f), icon = Lucide.Share2, loading = busy == "share")
                Button("طباعة", { export("print") }, Modifier.weight(1f), icon = Lucide.Printer, tone = Tone.Neutral, loading = busy == "print")
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 2, skeletonHeight = 220.dp) { x ->
            item(key = "summary") { Summary(x) }
            item(key = "doc") { Document(preview, opening = busy == "open") { export("open") } }
        }
    }
}

@Composable
private fun Summary(d: InvoiceData) {
    val c = Theme.c
    val inv = d.invoice
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("الإجمالي المدفوع", style = Theme.t.label, color = c.textDim)
                FitText(amountText(inv.amount, inv.currency), Theme.t.display.copy(textDirection = TextDirection.Ltr), c.text)
            }
            Tag("مدفوعة", c.success, icon = Lucide.CircleCheck, solid = true)
        }
        Spacer(Modifier.height(10.dp))
        Hairline()
        InfoRow("الرقم", inv.no.ifBlank { "—" }, mono = true)
        InfoRow("التاريخ", Fmt.date(inv.date))
        if (inv.planName.isNotBlank()) InfoRow("الباقة", inv.planName)
        if (inv.monthsLabel.isNotBlank()) InfoRow("المدة", inv.monthsLabel)
        InfoRow("سارٍ حتى", inv.paidUntil?.let { Fmt.date(it) } ?: "بدون تاريخ انتهاء")
        if (inv.method.isNotBlank()) InfoRow("طريقة الدفع", inv.method)
        if (inv.note.isNotBlank()) InfoRow("ملاحظة", inv.note)
    }
}

/** معاينة المستند كما سيُطبع؛ اللمس يفتحه في قارئ PDF */
@Composable
private fun Document(bitmap: Bitmap?, opening: Boolean, onOpen: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(14.dp)
    val image = remember(bitmap) { bitmap?.asImageBitmap() }
    Box(
        Modifier.fillMaxWidth().aspectRatio(Pdf.WIDTH / Pdf.HEIGHT).shadow(12.dp, shape).clip(shape).background(Color.White)
            .border(1.dp, c.stroke, shape).pressable(enabled = image != null && !opening, onClick = onOpen),
    ) {
        if (image != null) Image(image, "الفاتورة", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        Row(
            Modifier.align(Alignment.BottomStart).padding(10.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xE60F172A))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Maximize2, null, tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (opening) "جارٍ الفتح" else "فتح", style = Theme.t.label, color = Color.White)
        }
    }
}

// ---------------------------------------------------------------------
// رسم الفاتورة على صفحة A4 (بالنقاط) بالتصميم نفسه لفاتورة المنصة
// ---------------------------------------------------------------------

private const val INK = 0xFF0F172A.toInt()
private const val TEXT2 = 0xFF334155.toInt()
private const val MUTED = 0xFF64748B.toInt()
private const val BORDER = 0xFFE3E8EF.toInt()
private const val SOFT = 0xFFF8FAFC.toInt()
private const val HEAD = 0xFFEEF2F7.toInt()
private const val PRIMARY = 0xFF2453D6.toInt()
private const val SUCCESS = 0xFF15803D.toInt()
private const val SUCCESS_SOFT = 0xFFE6F5EC.toInt()

internal fun PdfCanvas.drawInvoice(d: InvoiceData) {
    val inv = d.invoice
    val m = 40f
    val right = Pdf.WIDTH - m
    val width = right - m
    val amount = amountText(inv.amount, inv.currency)

    // الترويسة: شعار المنصة واسمها، وعنوان الفاتورة ورقمها وتاريخها
    val markSize = 46f
    mark(right - markSize, m, markSize)
    val brandLeft = m + 230f
    val brandWidth = right - markSize - 12f - brandLeft
    var y = m + 3f
    y += text(d.platform.name, brandLeft, y, brandWidth, 16f, INK, fonts.bold, maxLines = 2)
    if (d.platform.tagline.isNotBlank()) text(d.platform.tagline, brandLeft, y + 2f, brandWidth, 10f, MUTED)

    val title = text("فاتورة", m, m - 4f, 220f, 26f, PRIMARY, fonts.display, align = Layout.Alignment.ALIGN_OPPOSITE)
    var my = m + title + 4f
    listOf("الرقم" to inv.no, "التاريخ" to inv.date.orEmpty().take(10)).forEach { (label, value) ->
        val v = value.ifBlank { "—" }
        val vw = measure(v, 10.5f, fonts.bold)
        text(v, m, my, vw + 2f, 10.5f, INK, fonts.bold, rtl = false)
        text(label, m + vw + 8f, my + 0.5f, 80f, 9.5f, MUTED, align = Layout.Alignment.ALIGN_OPPOSITE)
        my += 16f
    }

    y = maxOf(m + markSize, my) + 14f
    line(m, y, right, y, BORDER)
    line(right - 64f, y, right, y, PRIMARY, 2.5f)

    // الطرفان: الحساب المفوتر وحالة الدفع
    y += 20f
    val gap = 16f
    val boxW = (width - gap) / 2f
    val pad = 14f
    val inner = boxW - pad * 2
    val to = buildList {
        add(Triple(inv.tenantName, 13f, true))
        if (inv.ownerName.isNotBlank()) add(Triple(inv.ownerName, 10f, false))
        if (inv.phone.isNotBlank()) add(Triple(Fmt.ltr(inv.phone), 10f, false))
        if (inv.slug.isNotBlank()) add(Triple(Fmt.ltr("/" + inv.slug), 9f, false))
    }
    val status = buildList {
        if (inv.method.isNotBlank()) add(inv.method to TEXT2)
        if (inv.note.isNotBlank()) add(inv.note to MUTED)
    }
    val labelH = height("الحالة", inner, 9f, fonts.medium) + 6f
    val toH = labelH + to.sumOf { (t, s, b) -> (height(t, inner, s, if (b) fonts.bold else fonts.regular, maxLines = 2) + 3f).toDouble() }.toFloat()
    val paidH = labelH + 22f + status.sumOf { (t, _) -> (height(t, inner, 9.5f, maxLines = 3) + 3f).toDouble() }.toFloat()
    val boxH = maxOf(toH, paidH) + pad * 2

    // الصندوق الأيمن (البداية في العربية): فاتورة إلى
    val toLeft = right - boxW
    rect(toLeft, y, right, y + boxH, SOFT, 10f)
    frame(toLeft, y, right, y + boxH, BORDER, 10f)
    var ty = y + pad
    ty += text("فاتورة إلى", toLeft + pad, ty, inner, 9f, MUTED, fonts.medium) + 6f
    to.forEach { (t, s, b) -> ty += text(t, toLeft + pad, ty, inner, s, if (b) INK else TEXT2, if (b) fonts.bold else fonts.regular, maxLines = 2) + 3f }

    // الصندوق الأيسر: الحالة
    rect(m, y, m + boxW, y + boxH, SOFT, 10f)
    frame(m, y, m + boxW, y + boxH, BORDER, 10f)
    var sy = y + pad
    sy += text("الحالة", m + pad, sy, inner, 9f, MUTED, fonts.medium) + 6f
    val paid = "مدفوعة"
    val paidW = measure(paid, 12f, fonts.bold) + 30f
    rect(m + boxW - pad - paidW, sy - 1f, m + boxW - pad, sy + 19f, SUCCESS_SOFT, 10f)
    circle(m + boxW - pad - 11f, sy + 9f, 5f, SUCCESS)
    line(m + boxW - pad - 13.2f, sy + 9.2f, m + boxW - pad - 11.4f, sy + 11f, 0xFFFFFFFF.toInt(), 1.3f)
    line(m + boxW - pad - 11.4f, sy + 11f, m + boxW - pad - 8.4f, sy + 7.2f, 0xFFFFFFFF.toInt(), 1.3f)
    text(paid, m + boxW - pad - paidW, sy + 1f, paidW - 22f, 12f, SUCCESS, fonts.bold)
    sy += 22f
    status.forEach { (t, color) -> sy += text(t, m + pad, sy, inner, 9.5f, color, maxLines = 3) + 3f }

    // الجدول: البيان، المدة، سارٍ حتى، المبلغ
    y += boxH + 24f
    val cols = floatArrayOf(219f, 96f, 100f, width - 219f - 96f - 100f)
    val edges = FloatArray(cols.size + 1).also { e -> e[0] = right; for (i in cols.indices) e[i + 1] = e[i] - cols[i] }
    val cell = 10f
    val headH = 28f
    rect(m, y, right, y + headH, HEAD, 8f)
    listOf("البيان", "المدة", "سارٍ حتى", "المبلغ").forEachIndexed { i, h ->
        text(
            h, edges[i + 1] + cell, y + 8f, cols[i] - cell * 2, 9.5f, MUTED, fonts.bold,
            align = if (i == cols.lastIndex) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL,
        )
    }
    y += headH
    val desc = "اشتراك " + d.platform.name + if (inv.planName.isNotBlank()) " — " + inv.planName else ""
    val values = listOf(
        desc,
        inv.monthsLabel.ifBlank { "—" },
        inv.paidUntil?.take(10)?.let { Fmt.ltr(it) } ?: "بدون تاريخ انتهاء",
        Fmt.ltr(amount),
    )
    val rowH = values.mapIndexed { i, v -> height(v, cols[i] - cell * 2, 10.5f) }.max() + cell * 2 + 4f
    values.forEachIndexed { i, v ->
        text(
            v, edges[i + 1] + cell, y + cell + 2f, cols[i] - cell * 2, 10.5f, INK, if (i == 0) fonts.medium else fonts.regular,
            align = if (i == cols.lastIndex) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL,
        )
    }
    y += rowH
    line(m, y, right, y, BORDER)
    val footH = 34f
    line(m, y + footH, right, y + footH, INK, 1.2f)
    text("الإجمالي المدفوع", edges[3] + cell, y + 10f, right - edges[3] - cell * 2, 11f, INK, fonts.bold)
    text(Fmt.ltr(amount), m + cell, y + 9f, cols.last() - cell * 2, 12f, PRIMARY, fonts.bold, align = Layout.Alignment.ALIGN_OPPOSITE)
    y += footH + 24f

    // ملاحظة المنصة على الفواتير
    if (d.note.isNotBlank()) {
        val noteW = width - pad * 2 - 4f
        val h = height(d.note, noteW, 10f) + pad * 2
        rect(m, y, right, y + h, SOFT, 10f)
        frame(m, y, right, y + h, BORDER, 10f)
        rect(right - 3f, y + 8f, right, y + h - 8f, PRIMARY, 1.5f)
        text(d.note, m + pad, y + pad, noteW, 10f, TEXT2)
    }

    // التذييل: المنصة ورقمها، ومنصة التشغيل
    val footY = Pdf.HEIGHT - m - 12f
    line(m, footY - 10f, right, footY - 10f, BORDER)
    val contact = d.platform.name + if (d.platform.whatsapp.isNotBlank()) " · " + Fmt.ltr(d.platform.whatsapp) else ""
    text(contact, m + 200f, footY, width - 200f, 9f, MUTED)
    val powered = "Powered by"
    val pw = measure(powered, 8.5f)
    text(powered, m, footY + 0.5f, pw + 2f, 8.5f, MUTED, rtl = false)
    mark(m + pw + 5f, footY, 11f)
    text("Madix Nexus", m + pw + 20f, footY + 0.5f, 90f, 8.5f, INK, fonts.bold, rtl = false)
}
