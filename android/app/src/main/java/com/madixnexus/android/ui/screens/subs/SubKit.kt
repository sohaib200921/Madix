package com.madixnexus.android.ui.screens.subs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.SubscriberRow
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.screens.admin.initials
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme

/** ما تبقّى من فترة الاشتراك الحالية: صفر للجديد والمنتهي */
internal fun SubscriberRow.remaining(): Float {
    val left = daysLeft ?: return 0f
    if (state == "expired" || left < 0) return 0f
    val days = (planDays ?: 30).coerceAtLeast(1)
    return ((left + 1).toFloat() / days).coerceIn(0.04f, 1f)
}

internal fun SubscriberRow.tint(p: Palette): Color = Status.subscriber(p, state).color

/** حلقة كاملة تتناقص مع اقتراب نهاية الاشتراك */
@Composable
internal fun LifeRing(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    thickness: Dp = 3.5.dp,
    track: Color = Theme.c.stroke,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(fraction) { anim.animateTo(fraction.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing)) }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = thickness.toPx()
            val inset = stroke / 2
            val arc = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
            if (anim.value > 0f) drawArc(color, -90f, 360f * anim.value, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        content()
    }
}

/** صورة المشترك: الأحرف الأولى داخل حلقة الأيام، ونقطة حيّة عند الاتصال */
@Composable
internal fun SubAvatar(row: SubscriberRow, size: Dp = 52.dp) {
    val c = Theme.c
    val color = row.tint(c)
    Box {
        LifeRing(row.remaining(), color, size = size) {
            Box(
                Modifier.size(size - 11.dp).clip(CircleShape).background(color.copy(alpha = if (c.dark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(initials(row.name), style = Theme.t.bodyStrong.copy(fontSize = (size.value * 0.30f).sp, fontWeight = FontWeight.Bold), color = color, maxLines = 1)
            }
        }
        if (row.online) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(15.dp).clip(CircleShape).background(c.bg).border(2.dp, c.bg, CircleShape),
                contentAlignment = Alignment.Center,
            ) { StatusDot(Brand.Mint, pulse = true, size = 9.dp) }
        }
    }
}

/** الرصيد بصيغة مفهومة: عليه (مستحق) أو له (رصيد دائن) */
@Composable
internal fun BalanceTag(balance: Double, currency: String, modifier: Modifier = Modifier) {
    val c = Theme.c
    when {
        balance > 0.004 -> Tag("عليه ${Fmt.money(balance, currency)}", c.violet, modifier, icon = Lucide.HandCoins)
        balance < -0.004 -> Tag("له ${Fmt.money(-balance, currency)}", c.success, modifier, icon = Lucide.Wallet)
    }
}

/** sign: ‎+1 يزيد ما على المشترك، ‎-1 يخفضه، 0 لا يمس الرصيد */
internal data class TxStyle(val label: String, val icon: ImageVector, val color: Color, val sign: Int)

/** أنواع القيود: التجديد والمستحق والاسترداد ترفع الدين، والدفعة والخصم تخفضه، والتعويض وقت لا مال */
internal fun txStyle(p: Palette, type: String): TxStyle = when (type) {
    "renewal" -> TxStyle("تجديد", Lucide.RefreshCw, p.primary, 1)
    "payment" -> TxStyle("دفعة", Lucide.Banknote, p.success, -1)
    "charge" -> TxStyle("قيد مستحق", Lucide.ReceiptText, p.warning, 1)
    "discount" -> TxStyle("خصم", Lucide.BadgePercent, p.info, -1)
    "refund" -> TxStyle("استرداد", Lucide.Undo2, p.danger, 1)
    "compensation" -> TxStyle("تعويض انقطاع", Lucide.Hourglass, p.accent, 0)
    else -> TxStyle(type, Lucide.Receipt, p.textDim, 0)
}

internal val TxTypes = listOf("payment", "charge", "discount", "refund")

/** شارة صغيرة بنقطة لونية، تُستخدم في مفتاح الحالات */
@Composable
internal fun Dot(color: Color, size: Dp = 8.dp) {
    Box(Modifier.padding(1.dp).size(size).clip(CircleShape).background(color))
}
