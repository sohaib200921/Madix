package com.madixnexus.android.ui.screens.hotspot

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.over

// ---------------------------------------------------------------------
// أدوات مشتركة لشاشات Hot Spot: اختيار أجهزة MikroTik ولون حالتها
// ---------------------------------------------------------------------

/** جهاز MikroTik قابل للاختيار في أوراق النشر والاسترجاع ونطاق الإعلان */
internal data class RouterOption(val id: Long, val name: String, val status: String = "", val active: Boolean = true, val note: String? = null)

internal fun statusColor(c: Palette, status: String): Color = when (status) {
    "online" -> c.success
    "offline" -> c.danger
    else -> c.textFaint
}

/** صف اختيار بدائرة تحديد متحركة */
@Composable
internal fun CheckRow(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    dot: Color? = null,
    ltrSubtitle: Boolean = false,
) {
    val c = Theme.c
    val fill by animateColorAsState(if (checked) c.primary else Color.Transparent, label = "fill")
    val tick by animateFloatAsState(if (checked) 1f else 0f, label = "tick")
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (checked) c.primary.copy(alpha = 0.08f) else Color.Transparent)
            .pressable(enabled = enabled, onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).background(fill)
                .border(1.6.dp, if (checked) c.primary else if (enabled) c.strokeStrong else c.stroke, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Lucide.Check, null, tint = over(c.primary), modifier = Modifier.size(14.dp).scale(tick))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                dot?.let { StatusDot(it); Spacer(Modifier.width(7.dp)) }
                Text(title, style = Theme.t.bodyStrong, color = if (enabled) c.text else c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it, style = Theme.t.caption.let { s -> if (ltrSubtitle) s.copy(textDirection = TextDirection.Ltr) else s },
                    color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * ورقة اختيار أجهزة MikroTik لعملية جماعية (نشر أو استرجاع): الأجهزة المتوقفة تظهر معطّلة،
 * و«الكل» يحدد الفعّالة فقط.
 */
@Composable
internal fun RoutersSheet(
    title: String,
    routers: List<RouterOption>,
    confirm: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    tone: Tone = Tone.Brand,
    busy: Boolean = false,
    error: String? = null,
    header: (@Composable () -> Unit)? = null,
    onConfirm: (List<Long>) -> Unit,
) {
    val c = Theme.c
    val usable = routers.filter { it.active }.map { it.id }
    var picked by remember { mutableStateOf(usable.toSet()) }
    Sheet(title, onDismiss) {
        header?.let { it(); Spacer(Modifier.height(12.dp)) }
        if (usable.size > 1) {
            val all = picked.containsAll(usable)
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${picked.size} من ${usable.size}", style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
                Text(
                    if (all) "إلغاء التحديد" else "تحديد الكل", style = Theme.t.label, color = c.primary,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressable { picked = if (all) emptySet() else usable.toSet() }.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            routers.forEach { r ->
                CheckRow(
                    r.name, r.id in picked, { picked = if (r.id in picked) picked - r.id else picked + r.id },
                    subtitle = if (!r.active) "متوقف" else r.note, enabled = r.active, dot = statusColor(c, r.status),
                )
            }
        }
        error?.let { ErrLine(it) }
        Spacer(Modifier.height(16.dp))
        Button(
            confirm, { onConfirm(routers.filter { it.id in picked }.map { it.id }) }, Modifier.fillMaxWidth(),
            icon = icon, tone = tone, loading = busy, enabled = picked.isNotEmpty(),
        )
    }
}
