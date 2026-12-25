package com.madixnexus.android.ui.components

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerFormatter
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.amountInput
import com.madixnexus.android.core.latin
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.over
import kotlinx.coroutines.flow.filter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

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
fun CodeField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, length: Int = 6, failed: Boolean = false, onDone: (() -> Unit)? = null) {
    val c = Theme.c
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { val _ = runCatching { focus.requestFocus() } }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
        BasicTextField(
            value = value,
            onValueChange = { v ->
                val digits = v.latin().filter(Char::isDigit).take(length)
                onChange(digits)
                if (digits.length == length && digits != value) onDone?.invoke()
            },
            modifier = modifier.focusRequester(focus),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            singleLine = true,
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = TextStyle(color = Color.Transparent),
            decorationBox = { inner ->
                // النص نفسه لا يُرى: خاناته هي ما يُقرأ
                Box(Modifier.size(1.dp).graphicsLayer { alpha = 0f }) { inner() }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    repeat(length) { i ->
                        val ch = value.getOrNull(i)?.toString() ?: ""
                        val active = i == value.length
                        Box(
                            Modifier
                                .weight(1f, fill = false)
                                .size(width = 50.dp, height = 58.dp)
                                .well(RoundedCornerShape(17.dp), if (failed) c.danger else if (active) c.primary else c.stroke, if (active || failed) 1.6.dp else 1.dp),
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
                .well(edge = if (error != null) c.danger else c.stroke)
                .pressable(haptic = false) { open = true }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = c.textFaint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(value.replace('-', '/').ifBlank { "—" }, style = Theme.t.body, color = if (value.isBlank()) c.textFaint else c.text, modifier = Modifier.weight(1f), maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = Theme.t.body.fontSize))
            if (clearable && value.isNotBlank()) {
                Icon(Lucide.X, "مسح", tint = c.textFaint, modifier = Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).pressable { onChange("") })
            }
        }
        if (error != null) Text(Fmt.prose(error), style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 5.dp))
    }
    if (open) DateDialog(value, { onChange(it); open = false }, { open = false })
}

/** نافذة اختيار يوم؛ [min] و[max] أول يوم وآخر يوم يمكن اختياره */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(value: String, onPick: (String) -> Unit, onDismiss: () -> Unit, min: String? = null, max: String? = null) {
    val state = remember { calendar(value, min, max) }
    PickerDialog("اختيار", { state.selectedDateMillis?.let { onPick(day(it).toString()) } ?: onDismiss() }, onDismiss, CalendarWidth) { Calendar(state) }
}

/** المنتقي يعدّ الأيام بتوقيت غرينتش */
private fun day(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
private fun ms(d: LocalDate): Long = d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun ms(date: String?): Long? = date?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }?.let(::ms)

/** أيام المنتقي وأرقامه كبقية التطبيق أياً كانت لغة الهاتف، والأسبوع من السبت */
private val CalendarWords = Locale.forLanguageTag("ar-EG-u-nu-latn")

@OptIn(ExperimentalMaterial3Api::class)
private fun calendar(value: String?, min: String? = null, max: String? = null): DatePickerState {
    val days = (ms(min) ?: Long.MIN_VALUE)..(ms(max) ?: Long.MAX_VALUE)
    return DatePickerState(
        CalendarWords,
        initialSelectedDateMillis = ms(value) ?: ms(Fmt.today()),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis in days
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
private object DayWords : DatePickerFormatter {
    override fun formatMonthYear(monthMillis: Long?, locale: CalendarLocale) = monthMillis?.let { Fmt.month(day(it).toString()) }
    override fun formatDate(dateMillis: Long?, locale: CalendarLocale, forContentDescription: Boolean) =
        dateMillis?.let(::day)?.let { "${Fmt.weekday(it)} ${Fmt.longDate(it)}" }
}

/** عرض منتقي التاريخ كما صُمّم؛ وفي نافذة أضيق منه يصغر كله بدل أن تُقصّ أيامه */
private val CalendarWidth = 360.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Calendar(state: DatePickerState) {
    val c = Theme.c
    BoxWithConstraints {
        val density = LocalDensity.current
        val fit = (maxWidth / CalendarWidth).coerceAtMost(1f)
        CompositionLocalProvider(LocalDensity provides Density(density.density * fit, density.fontScale)) {
            DatePicker(
                state = state,
                dateFormatter = DayWords,
                title = null,
                headline = {
                    val picked = state.selectedDateMillis?.let(::day)
                    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 12.dp)) {
                        Text(picked?.let(Fmt::weekday).orEmpty(), style = Theme.t.label, color = c.textDim)
                        Text(picked?.let(Fmt::longDate) ?: "—", style = Theme.t.display.copy(fontSize = 28.sp, lineHeight = 42.sp), color = c.text)
                    }
                },
                showModeToggle = false,
                colors = DatePickerDefaults.colors(
                    containerColor = Color.Transparent, headlineContentColor = c.text, dividerColor = c.stroke,
                    weekdayContentColor = c.textDim, dayContentColor = c.text, selectedDayContainerColor = c.primary, selectedDayContentColor = over(c.primary),
                    todayDateBorderColor = c.primary, todayContentColor = c.primary, navigationContentColor = c.text,
                    yearContentColor = c.text, selectedYearContainerColor = c.primary, selectedYearContentColor = over(c.primary), currentYearContentColor = c.primary,
                ),
            )
        }
    }
}

/** منتقي الساعة داخل نافذته: الأرقام من اليسار كما تُقرأ الساعة */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Clock(state: TimePickerState) {
    val c = Theme.c
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        TimePicker(
            state,
            TimePickerDefaults.shapes(timeFieldShape = RoundedCornerShape(18.dp)),
            Modifier.padding(top = 18.dp, bottom = 8.dp),
            colors = TimePickerDefaults.colors(
                clockDialColor = c.track, selectorColor = c.primary, containerColor = Color.Transparent,
                clockDialSelectedContentColor = over(c.primary), clockDialContentColor = c.text,
                timeSelectorSelectedContainerColor = c.wash(c.primary, chip = true), timeSelectorSelectedContentColor = c.text,
                timeSelectorContainerColor = c.surfaceHigh, timeSelectorContentColor = c.textDim,
            ),
        )
    }
}

/** نافذة منتقي التاريخ أو الساعة بزرّيها */
@Composable
private fun PickerDialog(confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, width: Dp, content: @Composable () -> Unit) {
    GlassDialog(onDismiss, PaddingValues(bottom = 18.dp), width) {
        content()
        Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(confirm, onConfirm, Modifier.weight(1f), height = 48.dp)
            Button("إلغاء", onDismiss, Modifier.weight(1f), tone = Tone.Neutral, height = 48.dp)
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
            Modifier.fillMaxWidth().height(54.dp).well(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(54.dp).pressable { onChange((value + step).coerceAtMost(max)) }, contentAlignment = Alignment.Center) {
                Icon(Lucide.Plus, "زيادة", tint = c.primary, modifier = Modifier.size(20.dp))
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
                BasicTextField(
                    value = value.toString(),
                    onValueChange = { v -> v.latin().filter(Char::isDigit).take(6).toIntOrNull()?.let { onChange(it.coerceIn(0, max)) } ?: onChange(0) },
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
                Row(
                    Modifier.chip(on).pressable(haptic = false) { onSelect(o) }.padding(horizontal = 15.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    color(o)?.let { Bead(it, on) }
                    Text(text(o), style = Theme.t.label, color = if (on) Color.White else c.textDim)
                }
            }
        }
    }
}

/** حقلان في سطر واحد حين يتسع العرض، وتحت بعضهما على الهاتف: نصف الشاشة يقصّ رقم الهاتف والعنوان والاسم الطويل */
@Composable
fun FieldPair(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (pageWiderThan(480.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            first(Modifier)
            second(Modifier)
        }
    }
}

/** صف تبديل بعنوان */
@Composable
fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, subtitle: String? = null) {
    val c = Theme.c
    Row(
        modifier.fillMaxWidth().well()
            .pressable(haptic = false) { onChange(!checked) }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = c.textDim, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = Theme.t.body, color = c.text)
            if (subtitle != null) Text(subtitle, style = Theme.t.caption, color = c.textDim)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked, onChange)
    }
}

/** تاريخ ووقت بصيغة yyyy-MM-dd HH:mm: منتقي التاريخ ثم الوقت */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, clearable: Boolean = false, error: String? = null) {
    val c = Theme.c
    var step by remember { mutableIntStateOf(0) }
    var date by remember { mutableStateOf("") }
    Column(modifier.fillMaxWidth()) {
        Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .well(edge = if (error != null) c.danger else c.stroke)
                .pressable(haptic = false) { step = 1 }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.CalendarClock, null, tint = c.textFaint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            // التاريخ ثم الساعة بترتيب القراءة، كما تُعرض الأوقات في بقية التطبيق
            Text(value.replace('-', '/').replace(" ", "  ").ifBlank { "—" }, style = Theme.t.body, color = if (value.isBlank()) c.textFaint else c.text, modifier = Modifier.weight(1f), maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = Theme.t.body.fontSize))
            if (clearable && value.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Icon(Lucide.X, "مسح", tint = c.textFaint, modifier = Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).pressable { onChange("") })
            }
        }
        if (error != null) Text(Fmt.prose(error), style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 5.dp))
    }
    if (step == 1) {
        val state = remember { calendar(value) }
        PickerDialog(
            "التالي",
            {
                date = (state.selectedDateMillis?.let(::day) ?: Fmt.today()).toString()
                step = 2
            },
            { step = 0 }, CalendarWidth,
        ) { Calendar(state) }
    }
    if (step == 2) {
        val parts = value.substringAfter(' ', "").split(':')
        val now = Fmt.now().toLocalTime()
        val state = rememberTimePickerState(parts.getOrNull(0)?.toIntOrNull() ?: now.hour, parts.getOrNull(1)?.toIntOrNull() ?: now.minute, is24Hour = true)
        PickerDialog(
            "اختيار",
            {
                onChange("%s %02d:%02d".format(Locale.US, date, state.hour, state.minute))
                step = 0
            },
            { step = 0 }, clockWidth(),
        ) { Clock(state) }
    }
}

/** بالعرض تجلس أرقام الساعة بجانب قرصها */
@Composable
private fun clockWidth(): Dp = LocalWindowInfo.current.containerSize.let { if (it.width > it.height) 580.dp else 340.dp }

/** وقت بصيغة HH:mm في شريحة صغيرة تفتح منتقي الساعة */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, error: Boolean = false) {
    val c = Theme.c
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .well(shape, if (error) c.danger else c.stroke)
            .pressable(enabled = enabled, haptic = false) { open = true }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Clock, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(value.ifBlank { "--:--" }, style = Theme.t.bodyStrong, color = if (value.isBlank()) c.textFaint else c.text)
        }
    }
    if (open) {
        val parts = value.split(':')
        val state = rememberTimePickerState(parts.getOrNull(0)?.toIntOrNull() ?: 8, parts.getOrNull(1)?.toIntOrNull() ?: 0, is24Hour = true)
        PickerDialog(
            "اختيار",
            {
                onChange("%02d:%02d".format(Locale.US, state.hour, state.minute))
                open = false
            },
            { open = false }, clockWidth(),
        ) { Clock(state) }
    }
}

/** حقل رقمي بوحدة قابلة للاختيار من قائمة منسدلة (دقيقة، ساعة، يوم، ميغابايت...) */
@Composable
fun UnitField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    units: List<Pair<String, String>>,
    unit: String,
    onUnit: (String) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    error: String? = null,
) {
    val c = Theme.c
    var open by remember { mutableStateOf(false) }
    Field(
        value, { v -> onChange(amountInput(v, 9)) }, label, modifier,
        icon = icon, keyboard = KeyboardType.Decimal, error = error,
        trailing = {
            Box {
                Row(
                    Modifier.clip(ChipShape).background(c.wash(c.primary, chip = true)).pressable(haptic = false) { open = true }.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(units.firstOrNull { it.first == unit }?.second ?: unit, style = Theme.t.label, color = c.primary)
                    Spacer(Modifier.width(4.dp))
                    Icon(Lucide.ChevronDown, null, tint = c.primary, modifier = Modifier.size(14.dp))
                }
                DropdownMenu(open, { open = false }, shape = RoundedCornerShape(16.dp), containerColor = c.raised, border = BorderStroke(1.dp, c.stroke)) {
                    units.forEach { (k, l) ->
                        DropdownMenuItem(
                            text = { Text(l, style = Theme.t.body, color = if (k == unit) c.primary else c.text) },
                            onClick = { onUnit(k); open = false },
                            trailingIcon = if (k == unit) ({ Icon(Lucide.Check, null, tint = c.primary, modifier = Modifier.size(16.dp)) }) else null,
                        )
                    }
                }
            }
        },
    )
}

val TimeUnits = listOf("minute" to "دقيقة", "hour" to "ساعة", "day" to "يوم", "month" to "شهر")
val DataUnits = listOf("MB" to "ميغابايت", "GB" to "غيغابايت")
val RateUnits = listOf("k" to "كيلوبت", "M" to "ميغابت", "G" to "غيغابت")

/** سرعة مخزنة مثل 10M إلى قيمة ووحدة */
fun splitRate(rate: String?): Pair<String, String> {
    val r = rate?.trim().orEmpty()
    if (r.isEmpty()) return "" to "M"
    val unit = r.last().let { ch -> RateUnits.firstOrNull { it.first.equals(ch.toString(), ignoreCase = true) }?.first }
    return if (unit != null) r.dropLast(1) to unit else r to "M"
}

/** قيمة ووحدة إلى صيغة RouterOS (10M، 512k)؛ الفارغ يبقى فارغاً */
fun joinRate(value: String, unit: String): String = if (value.isBlank()) "" else value.trim() + unit

/** لون الخيار نقطةً قبل اسمه، بحلقة بيضاء حين تكون شريحته زرقاء */
@Composable
fun Bead(color: Color, on: Boolean) {
    Box(Modifier.size(9.dp).background(if (on) Color.White else color, CircleShape).padding(1.5.dp).background(color, CircleShape))
}
