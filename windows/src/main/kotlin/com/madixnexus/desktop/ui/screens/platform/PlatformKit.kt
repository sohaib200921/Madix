package com.madixnexus.desktop.ui.screens.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.data.PlatformStatus
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.BillingR
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Theme

// ---------------------------------------------------------------------
// أدوات مشتركة لميزات المنصة: لون المستوى، شريط التنبيه، وشريط الاشتراك والإعلانات
// ---------------------------------------------------------------------

internal fun levelColor(c: Palette, level: String): Color = when (level) {
    "danger" -> c.danger
    "warning" -> c.warning
    "success" -> c.success
    else -> c.info
}

/** شريط تنبيه ملوّن: أيقونة ونص، وزر اختياري، وإغلاق اختياري */
@Composable
internal fun NoticeBar(
    icon: ImageVector,
    tint: Color,
    text: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    val c = Theme.c
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(tint.copy(alpha = if (c.dark) 0.14f else 0.09f))
            .border(1.dp, tint.copy(alpha = 0.28f), shape).padding(start = 14.dp, end = if (onClose != null) 6.dp else 14.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            title?.let { Text(it, style = Theme.t.bodyStrong, color = c.text) }
            Text(text, style = if (title == null) Theme.t.bodyStrong else Theme.t.body, color = if (title == null) c.text else c.textDim)
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                action, style = Theme.t.label, color = Color.White,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(tint).pressable(onClick = onAction).padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        if (onClose != null) {
            Box(Modifier.size(34.dp).clip(CircleShape).pressable(haptic = false, onClick = onClose), contentAlignment = Alignment.Center) {
                Icon(Lucide.X, "إغلاق", tint = c.textFaint, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** عدد أشرطة المنصة الظاهرة الآن (لإخفاء مكانها حين لا يوجد شيء) */
fun platformBannerCount(s: PlatformStatus?, dismissed: Set<Long>): Int {
    if (s == null) return 0
    return (if (s.bar != null) 1 else 0) + (if (s.announcement?.text?.isNotBlank() == true) 1 else 0) + s.announcements.count { it.id !in dismissed }
}

private fun days(n: Int, few: String): String = if (n <= 1) "يوم" else "${Fmt.int(n)} $few"

/**
 * شريط الاشتراك وإعلانات المنصة كما في رأس صفحات الموقع: القراءة فقط، فترة السماح، الفترة التجريبية،
 * قرب انتهاء الاشتراك، إعلان المنصة العام، وإعلاناتها لهذا الحساب (تُغلق على هذا الجهاز).
 */
@Composable
fun PlatformBanners(modifier: Modifier = Modifier) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val context = LocalContext.current
    val session by app.session.state.collectAsState()
    val status by app.platform.status.collectAsState()
    val dismissed by app.platform.dismissed.collectAsState()
    val c = Theme.c
    val s = status ?: return
    val bill = session.can("billing.manage")
    val renew: (() -> Unit)? = if (bill) ({ nav.navigate(BillingR) }) else null
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val ends = Fmt.ltr(Fmt.date(s.phaseEnds))
        when (s.bar) {
            "readonly" -> NoticeBar(Lucide.Eye, c.danger, "انتهى الاشتراك: النظام للقراءة فقط حتى $ends", action = renew?.let { "تجديد الاشتراك" }, onAction = renew)
            "grace" -> NoticeBar(Lucide.Hourglass, c.warning, "انتهى الاشتراك: فترة سماح حتى $ends", action = renew?.let { "تجديد الاشتراك" }, onAction = renew)
            "trial" -> {
                val left = s.daysLeft ?: 0
                val activate = renew ?: s.whatsapp?.let { link -> { Launch.whatsapp(context, link); Unit } }
                NoticeBar(
                    Lucide.Clock, c.info, "الفترة التجريبية: متبقي ${if (left == 0) "أقل من يوم" else "${Fmt.int(left)} يوم"}",
                    action = activate?.let { "تفعيل الاشتراك" }, onAction = activate,
                )
            }
            "expiring" -> NoticeBar(
                Lucide.CalendarClock, c.warning, "الاشتراك ينتهي خلال ${days(s.daysLeft ?: 0, "أيام")}",
                action = renew?.let { "تجديد الاشتراك" }, onAction = renew,
            )
        }
        s.announcement?.takeIf { it.text.isNotBlank() }?.let { NoticeBar(Lucide.Megaphone, levelColor(c, it.level), it.text) }
        s.announcements.filter { it.id !in dismissed }.forEach { a ->
            NoticeBar(
                Lucide.Megaphone, levelColor(c, a.level), a.body.ifBlank { a.title }, title = a.title.takeIf { a.body.isNotBlank() },
                onClose = { app.platform.dismiss(a.id) },
            )
        }
    }
}

/** رقم أو رابط من اليسار إلى اليمين داخل نص عربي */
@Composable
internal fun LtrText(text: String, modifier: Modifier = Modifier, color: Color = Theme.c.text, strong: Boolean = false) {
    Text(text, style = (if (strong) Theme.t.bodyStrong else Theme.t.body).copy(textDirection = TextDirection.Ltr), color = color, modifier = modifier)
}
