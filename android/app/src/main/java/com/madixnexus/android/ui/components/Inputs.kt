package com.madixnexus.android.ui.components

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

fun Context.findActivity(): FragmentActivity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is FragmentActivity) return c
        c = c.baseContext
    }
    return null
}

/** حقل رمز التحقق: خانات منفصلة للأرقام */
@Composable
fun CodeField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, length: Int = 6, onDone: (() -> Unit)? = null) {
    val c = Theme.c
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BasicTextField(
            value = value,
            onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(length)); if (v.length >= length) onDone?.invoke() },
            modifier = modifier.focusRequester(focus),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            singleLine = true,
            cursorBrush = SolidColor(Color.Transparent),
            decorationBox = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    repeat(length) { i ->
                        val ch = value.getOrNull(i)?.toString() ?: ""
                        val active = i == value.length
                        Box(
                            Modifier
                                .size(width = 46.dp, height = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.surfaceHigh)
                                .border(if (active) 1.6.dp else 1.dp, if (active) c.primary else c.stroke, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(ch, style = Theme.t.title.copy(fontSize = 24.sp), color = c.text, textAlign = TextAlign.Center)
                        }
                    }
                }
            },
        )
    }
}

/** حقل تاريخ يفتح منتقي التاريخ؛ القيمة بصيغة yyyy-MM-dd */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, icon: ImageVector = Lucide.CalendarDays, clearable: Boolean = false, error: String? = null) {
    val c = Theme.c
    var open by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.surfaceHigh)
                .border(1.dp, if (error != null) c.danger else c.stroke, RoundedCornerShape(16.dp))
                .pressable(haptic = false) { open = true }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = c.textFaint, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(10.dp))
            Text(value.ifBlank { "—" }, style = Theme.t.body, color = if (value.isBlank()) c.textFaint else c.text, modifier = Modifier.weight(1f))
            if (clearable && value.isNotBlank()) {
                Icon(Lucide.X, "مسح", tint = c.textFaint, modifier = Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).pressable { onChange("") })
            }
        }
        if (error != null) Text(error, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 5.dp))
    }
    if (open) {
        val initial = runCatching { LocalDate.parse(value.take(10)) }.getOrNull()?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                    open = false
                }) { Text("اختيار", color = c.primary, style = Theme.t.bodyStrong) }
            },
            dismissButton = { TextButton({ open = false }) { Text("إلغاء", color = c.textDim, style = Theme.t.bodyStrong) } },
            colors = DatePickerDefaults.colors(containerColor = c.surface),
        ) {
            DatePicker(
                state = state,
                showModeToggle = false,
                colors = DatePickerDefaults.colors(
                    containerColor = c.surface, titleContentColor = c.textDim, headlineContentColor = c.text,
                    weekdayContentColor = c.textDim, dayContentColor = c.text, selectedDayContainerColor = c.primary,
                    todayDateBorderColor = c.primary, todayContentColor = c.primary, navigationContentColor = c.text,
                    yearContentColor = c.text, selectedYearContainerColor = c.primary,
                ),
            )
        }
    }
}

/** حقل رقمي صغير مع زرّي زيادة ونقصان */
@Composable
fun Stepper(value: Int, onChange: (Int) -> Unit, label: String, modifier: Modifier = Modifier, min: Int = 1, max: Int = 100000, step: Int = 1) {
    val c = Theme.c
    Column(modifier) {
        Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(
            Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(16.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(54.dp).pressable { onChange((value + step).coerceAtMost(max)) }, contentAlignment = Alignment.Center) {
                Icon(Lucide.Plus, "زيادة", tint = c.primary, modifier = Modifier.size(20.dp))
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BasicTextField(
                    value = value.toString(),
                    onValueChange = { v -> v.filter { it.isDigit() }.take(6).toIntOrNull()?.let { onChange(it.coerceIn(0, max)) } ?: onChange(0) },
                    modifier = Modifier.weight(1f),
                    textStyle = Theme.t.title.copy(color = c.text, textAlign = TextAlign.Center),
                    singleLine = true,
                    cursorBrush = SolidColor(c.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            Box(Modifier.size(54.dp).pressable { onChange((value - step).coerceAtLeast(min)) }, contentAlignment = Alignment.Center) {
                Icon(Lucide.Minus, "إنقاص", tint = c.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** خيارات قليلة على شكل شرائح قابلة للاختيار */
@Composable
fun <T> ChoiceRow(label: String?, options: List<T>, selected: T?, text: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier, color: (T) -> Color? = { null }) {
    val c = Theme.c
    Column(modifier.fillMaxWidth()) {
        if (label != null) Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Chips {
            options.forEach { o ->
                val on = o == selected
                val tint = color(o) ?: c.primary
                Box(
                    Modifier
                        .clip(ChipShape)
                        .background(if (on) tint.copy(alpha = 0.18f) else c.surfaceHigh)
                        .border(1.dp, if (on) tint.copy(alpha = 0.6f) else c.stroke, ChipShape)
                        .pressable(haptic = false) { onSelect(o) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Text(text(o), style = Theme.t.label, color = if (on) tint else c.textDim)
                }
            }
        }
    }
}

/** صف تبديل بعنوان */
@Composable
fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, subtitle: String? = null) {
    val c = Theme.c
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(16.dp))
            .pressable(haptic = false) { onChange(!checked) }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = c.textDim, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = Theme.t.body, color = c.text)
            if (subtitle != null) Text(subtitle, style = Theme.t.caption, color = c.textDim)
        }
        Switch(checked, onChange)
    }
}
