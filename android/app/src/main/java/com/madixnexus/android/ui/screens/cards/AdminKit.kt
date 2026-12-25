package com.madixnexus.android.ui.screens.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.madixnexus.android.data.IdName
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.choice
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex

/** ألوان جاهزة للفئات (ألوان العلامة وما يجاورها) */
internal val Swatches = listOf("#2453d6", "#0891b2", "#0d9488", "#059669", "#65a30d", "#d97706", "#ea580c", "#dc2626", "#db2777", "#7c3aed", "#4f46e5", "#475569")

/** اختيار اللون: دوائر جاهزة، واللون الحالي مضاف إليها إن لم يكن منها */
@Composable
internal fun ColorSwatches(value: String, onChange: (String) -> Unit) {
    val c = Theme.c
    val all = (Swatches + value.lowercase()).distinct()
    Chips {
        all.forEach { h ->
            val on = h.equals(value, ignoreCase = true)
            val color = hex(h)
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .border(if (on) 2.dp else 0.dp, if (on) c.text else Color.Transparent, CircleShape)
                    .padding(if (on) 4.dp else 0.dp)
                    .clip(CircleShape)
                    .background(color)
                    .pressable(haptic = false) { onChange(h) },
                contentAlignment = Alignment.Center,
            ) {
                if (on) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** شريحة اختيار متعدد */
@Composable
internal fun MultiChip(text: String, on: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier
            .choice(on, shape = ChipShape)
            .pressable(haptic = false, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (on) Icon(Lucide.Check, null, tint = c.primary, modifier = Modifier.size(14.dp))
        Text(text, style = Theme.t.label, color = if (on) c.primary else c.textDim)
    }
}

/** أجهزة MikroTik المسموحة: كلها أو أجهزة محددة */
@Composable
internal fun RouterScope(scope: String, onScope: (String) -> Unit, routers: List<IdName>, selected: Set<Long>, onToggle: (Long) -> Unit, error: String?) {
    Column {
        ChoiceRow(null, listOf("all", "selected"), scope, { if (it == "all") "كل أجهزة MikroTik" else "أجهزة محددة" }, onScope)
        AnimatedVisibility(scope == "selected") {
            Column {
                Spacer(Modifier.height(12.dp))
                if (routers.isEmpty()) Text("لا توجد أجهزة MikroTik", style = Theme.t.caption, color = Theme.c.textFaint)
                Chips { routers.forEach { r -> MultiChip(r.name, r.id in selected) { onToggle(r.id) } } }
            }
        }
        error?.let { ErrLine(it) }
    }
}

/** قيمة بوحدة زمنية إلى ثوانٍ (لمعاينة الحدود قبل الحفظ) */
internal fun seconds(value: String, unit: String): Long? {
    val n = value.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: return null
    val size = when (unit) { "minute" -> 60L; "day" -> 86_400L; "month" -> 2_592_000L; else -> 3_600L }
    return (n * size).toLong()
}

/** قيمة بوحدة بيانات إلى بايت */
internal fun bytes(value: String, unit: String): Long? {
    val n = value.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: return null
    return (n * if (unit == "MB") 1_048_576L else 1_073_741_824L).toLong()
}
