package com.madixnexus.desktop.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.latin
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.BadgeRed
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.flow.first

/** نقر مع انضغاط خفيف واهتزاز لمسي */
fun Modifier.pressable(enabled: Boolean = true, haptic: Boolean = true, scaleTo: Float = 0.975f, onClick: () -> Unit): Modifier = composed {
    val press = remember { MutableInteractionSource() }
    sinks(press, enabled, scaleTo).tap(press, enabled, haptic, onClick)
}

/** انضغاط خفيف تحت الإصبع؛ قبل رسم السطح في السلسلة فينضغط بزجاجه وظله */
internal fun Modifier.sinks(press: InteractionSource, enabled: Boolean = true, scaleTo: Float = 0.975f): Modifier = composed {
    val pressed by press.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) scaleTo else 1f, spring(Spring.DampingRatioMediumBouncy, 700f), label = "press")
    graphicsLayer { scaleX = scale; scaleY = scale }
}

internal fun Modifier.tap(press: MutableInteractionSource, enabled: Boolean = true, haptic: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val feedback = LocalHapticFeedback.current
    clickable(press, ripple(color = Theme.c.primary), enabled = enabled) {
        if (haptic) feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
    }
}

/** [Line]: حدّ بلون التصميم بلا لون داخله، بجانب زر أساسي */
enum class Tone { Brand, Neutral, Line, Danger, Success }

val ButtonShape = RoundedCornerShape(20.dp)

/** السطح الأزرق اللامع: الزر الأساسي وزر + والشريحة المختارة، بلمعة علوية وظل أزرق تحته ([glow] صفر: بلا ظل). [body] لون غيره */
fun Modifier.gleam(shape: Shape, glow: Dp = 10.dp, body: Brush? = null): Modifier = composed {
    val c = Theme.c
    val deep = c.skin.cast
    val shade = if (glow <= 0.dp) Modifier
    else Modifier.dropShadow(shape) { radius = glow.toPx() * 1.5f; spread = -glow.toPx() * 0.6f; offset = Offset(0f, glow.toPx()); color = deep; alpha = 0.62f }
    shade
        .clip(shape)
        .background(body ?: c.action)
        .background(
            // اللمعة تنتهي فوق النص: لا تفتح ما تحته
            (if (body == null) 0.30f else 0.12f).let { a ->
                Brush.verticalGradient(0f to Color.White.copy(alpha = a), 0.28f to Color.White.copy(alpha = a * 0.17f), 0.5f to Color.White.copy(alpha = 0f))
            },
        )
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.60f), Color.White.copy(alpha = 0.14f))), shape)
}

@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: Tone = Tone.Brand,
    loading: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 54.dp,
) {
    val c = Theme.c
    val press = remember { MutableInteractionSource() }
    val live = enabled && !loading
    val fg = when {
        !enabled -> c.textFaint
        tone == Tone.Brand -> c.skin.ink
        tone == Tone.Danger -> c.danger
        tone == Tone.Success -> c.success
        else -> c.text
    }
    Box(
        modifier
            .heightIn(min = height)
            .sinks(press, live)
            // المعطّل زجاج هادئ بلا لون ولا ظل، يُقرأ اسمه ولا يشفّ عمّا يمرّ تحته
            .then(
                when {
                    !enabled -> Modifier.glass(ButtonShape, Pane.Round, shade = false)
                    tone == Tone.Brand -> Modifier.gleam(ButtonShape, 10.dp)
                    tone == Tone.Neutral -> Modifier.glass(ButtonShape, Pane.Lit)
                    tone == Tone.Line -> Modifier.border(1.4.dp, c.primary.copy(alpha = 0.55f), ButtonShape)
                    else -> Modifier.glass(ButtonShape, Pane.Lit, tint = fg)
                },
            )
            .clip(ButtonShape)
            .tap(press, live, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = fg, strokeWidth = 2.4.dp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
                val size = Theme.t.bodyStrong.fontSize * 1.05f
                Text(
                    text, style = Theme.t.bodyStrong.copy(fontSize = size), color = fg, maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = size),
                )
            }
        }
    }
}

/** زر أيقونة دائري زجاجي */
@Composable
fun RoundIcon(icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Theme.c.text, size: Dp = 44.dp, badge: Int = 0, label: String? = null) {
    val c = Theme.c
    val press = remember { MutableInteractionSource() }
    Box(modifier.size(size)) {
        Box(
            Modifier
                .size(size)
                .sinks(press, scaleTo = 0.92f)
                .glass(CircleShape, Pane.Round)
                .clip(CircleShape)
                .tap(press, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = tint, modifier = Modifier.size(size * 0.46f)) }
        if (badge > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .heightIn(min = 18.dp)
                    .clip(CircleShape)
                    .background(BadgeRed)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) { Text(if (badge > 99) "99+" else badge.toString(), style = Theme.t.caption, color = Color.White) }
        }
    }
}

/** قيمة سرية محفوظة على الخادم: لا يعيدها، والحقل الفارغ يُبقيها كما هي */
const val SavedSecret = "••••••••••••"

private val NumericKeyboards = setOf(KeyboardType.Number, KeyboardType.Decimal, KeyboardType.Phone, KeyboardType.NumberPassword)

val FieldShape = RoundedCornerShape(18.dp)

/** غائر في الزجاج: أرضية الحقول وما يشبهها، وحدّها [edge] يتلوّن عند التركيز والخطأ. وما كان على الصفحة نفسها يصير زجاجاً */
fun Modifier.well(shape: Shape = FieldShape, edge: Color = Color.Unspecified, width: Dp = 1.dp): Modifier = composed {
    val c = Theme.c
    val ground = if (LocalOnGlass.current) Modifier.clip(shape).background(c.surfaceHigh) else Modifier.glass(shape, Pane.Round, shade = false).clip(shape)
    then(ground)
        .background(Brush.verticalGradient(0f to c.skin.well, 0.35f to Color.Transparent))
        .border(width, if (edge == Color.Unspecified) c.stroke else edge, shape)
}

/** حقل إدخال بإطار زجاجي وتسمية ثابتة أعلاه */
@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    error: String? = null,
    ltr: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    imeAction: ImeAction = ImeAction.Next,
    onDone: (() -> Unit)? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    /** قيمة خافتة حين يكون الحقل فارغاً، كالحد العام الذي يُعمل به */
    placeholder: String? = null,
) {
    val c = Theme.c
    var focused by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }
    val border by animateColorAsState(
        when {
            error != null -> c.danger
            focused -> c.primary
            else -> c.stroke
        }, label = "border",
    )
    Column(modifier.fillMaxWidth()) {
        // حقل بلا تسمية (داخل صف له عنوانه) لا يحجز مكانها
        if (label.isNotEmpty()) {
            Text(label, style = Theme.t.label, color = if (focused) c.primary else c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .well(FieldShape, border, if (focused) 1.5.dp else 1.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = if (focused) c.primary else c.textFaint, modifier = Modifier.padding(top = if (singleLine) 0.dp else 16.dp).size(20.dp))
                Spacer(Modifier.width(10.dp))
            }
            val fieldStyle = Theme.t.body.copy(
                color = c.text,
                fontSize = Theme.t.body.fontSize * 1.07f,
                textDirection = if (ltr) TextDirection.Ltr else TextDirection.Content,
                textAlign = if (ltr) TextAlign.Left else TextAlign.Start,
            )
            // لوحة المفاتيح العربية تكتب ١٢٫٥ في الحقول الرقمية، والخادم يقرأ 12.5
            val numeric = !password && keyboard in NumericKeyboards
            @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
            BasicTextField(
                value = value,
                onValueChange = if (numeric) { v -> onChange(v.latin()) } else onChange,
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                textStyle = fieldStyle,
                decorationBox = { inner ->
                    // propagateMinConstraints: يبقى الحقل بعرضه الكامل فلا تتغير محاذاة النص
                    Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = fieldStyle.copy(color = c.textFaint), modifier = Modifier.fillMaxWidth(), maxLines = 1)
                        }
                        inner()
                    }
                },
                cursorBrush = SolidColor(c.primary),
                visualTransformation = if (password && !reveal) PasswordVisualTransformation('•') else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard, imeAction = imeAction, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }, onGo = { onDone?.invoke() }, onSearch = { onDone?.invoke() }),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 15.dp)
                    .onFocusChanged { focused = it.isFocused },
            )
            // محفوظ على الخادم والحقل فارغ: لا شيء يُكشف
            if (password && (placeholder == null || value.isNotEmpty())) {
                Icon(
                    if (reveal) Lucide.EyeOff else Lucide.Eye, null, tint = c.textFaint,
                    modifier = Modifier.size(36.dp).clip(CircleShape).clickable { reveal = !reveal }.padding(8.dp),
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
        AnimatedVisibility(error != null, enter = fadeIn(), exit = fadeOut()) {
            Text(Fmt.prose(error.orEmpty()), style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 5.dp))
        }
    }
}

/** شريط بحث مضغوط. [focus] يبدأ بالكتابة فيه فور ظهوره */
@Composable
fun SearchBox(query: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, label: String = "بحث", focus: Boolean = false, onSubmit: (() -> Unit)? = null) {
    val c = Theme.c
    val asked = remember { FocusRequester() }
    if (focus) LaunchedEffect(Unit) { asked.requestFocus() }
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .glass(ChipShape, Pane.Round)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Search, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text(label, style = Theme.t.body, color = c.textFaint)
            @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = Theme.t.body.copy(color = c.text, textDirection = TextDirection.Content),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onSearch = { onSubmit?.invoke() }),
                modifier = Modifier.fillMaxWidth().focusRequester(asked),
            )
        }
        if (query.isNotEmpty()) {
            Icon(Lucide.X, null, tint = c.textFaint, modifier = Modifier.size(30.dp).clip(CircleShape).clickable { onChange("") }.padding(6.dp))
        }
    }
}

/**
 * قطعة تُختار في نموذج أو نافذة: المختارة بمسحة من لونها وحدّه، وغيرها طبقة هادئة.
 * والتي على الصفحة مباشرة زجاج مموّه مثل غيرها
 */
fun Modifier.choice(on: Boolean, tint: Color = Color.Unspecified, shape: Shape = RoundedCornerShape(14.dp)): Modifier = composed {
    val c = Theme.c
    val color = if (tint == Color.Unspecified) c.primary else tint
    val ground = if (!LocalOnGlass.current) Modifier.glass(shape, Pane.Round, tint = if (on) color else Color.Unspecified, shade = false).clip(shape)
    else Modifier.clip(shape).background(if (on) c.wash(color, chip = true) else c.surfaceHigh)
    val edge = if (on) c.mark(color).copy(alpha = 0.72f) else c.stroke
    then(ground).then(if (on || LocalOnGlass.current) Modifier.border(if (on) 1.5.dp else 1.dp, edge, shape) else Modifier)
}

/** مجرى يتنقل فيه الاختيار: على الصفحة زجاج مموّه فلا تظهر موجتها حادة تحته، وعلى الزجاج طبقة أغمق منه */
fun Modifier.trough(shape: Shape = ChipShape): Modifier = composed {
    then(if (LocalOnGlass.current) Modifier else Modifier.glass(shape, Pane.Round, shade = false)).clip(shape).background(Theme.c.track)
}

/** تبويبات بمؤشر منزلق */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, height: Dp = 44.dp, pick: List<Color> = emptyList()) {
    val c = Theme.c
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(height)
            .trough()
            .padding(3.dp),
    ) {
        val w = maxWidth / options.size.coerceAtLeast(1)
        val x by animateDpAsState(w * selected, spring(Spring.DampingRatioLowBouncy, 500f), label = "seg")
        Box(
            Modifier
                .offset { IntOffset(x.roundToPx(), 0) }
                .width(w)
                .fillMaxHeight()
                .then(if (pick.isEmpty()) Modifier.glass(ChipShape, Pane.Thumb) else Modifier.clip(ChipShape).background(pick.first())),
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, o ->
                Box(
                    Modifier
                        .width(w)
                        .fillMaxHeight()
                        .clip(ChipShape)
                        .clickable { onSelect(i) }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    FitLine(
                        o, color = if (i != selected) c.textDim else pick.lastOrNull() ?: c.text,
                        style = if (i == selected) Theme.t.label.copy(fontWeight = FontWeight.SemiBold) else Theme.t.label,
                    )
                }
            }
        }
    }
}

/** سطر يصغر خطه حتى يتسع كاملاً مكانه */
@Composable
internal fun FitLine(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    Text(text, modifier, color, style = style, maxLines = 1, textAlign = TextAlign.Center, autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp))
}

/** شريحة تُختار: زجاج، والمختارة زرقاء لامعة */
fun Modifier.chip(on: Boolean, shape: Shape = ChipShape): Modifier =
    (if (on) gleam(shape, glow = 5.dp) else glass(shape, Pane.Round, shade = false)).clip(shape)

/** شرائح تصفية أفقية قابلة للتمرير */
@Composable
fun FilterChips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, counts: Map<String, Int> = emptyMap()) {
    val c = Theme.c
    val track = rememberChipTrack(selected, options.size)
    Row(
        modifier.fillMaxWidth().sideScroll(track.scroll).padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (key, label) ->
            val on = key == selected
            Row(
                Modifier
                    .chipSpot(track, key)
                    .chip(on)
                    .pressable { onSelect(key) }
                    .padding(horizontal = 15.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(label, style = Theme.t.label, color = if (on) c.skin.ink else c.textDim)
                counts[key]?.let {
                    Text(it.toString(), style = Theme.t.caption, color = if (on) c.skin.ink else c.textFaint)
                }
            }
        }
    }
}

/** مفتاح تبديل مخصص */
@Composable
fun Switch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = Theme.c
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, spring(Spring.DampingRatioMediumBouncy, 600f), label = "sw")
    Box(
        Modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(if (checked) c.action else SolidColor(c.strokeStrong))
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(3.dp),
    ) {
        // في الواجهة العربية يبدأ المقبض من اليمين (بداية السطر) ويتحرك نحو نهايته عند التفعيل
        Box(Modifier.align(Alignment.CenterStart).offset { IntOffset(x.roundToPx(), 0) }.size(22.dp).clip(CircleShape).background(Color.White))
    }
}

/** سطر إعداد بأيقونة وعنوان ومحتوى طرفي؛ [inset] هامشه الجانبي حين تكون بطاقته بلا حشوة، فتغطي الموجة عرض البطاقة كله */
@Composable
fun SettingRow(icon: ImageVector, title: String, modifier: Modifier = Modifier, subtitle: String? = null, tint: Color = Theme.c.primary, inset: Dp = 0.dp, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = { Icon(Lucide.ChevronLeft, null, tint = Theme.c.textFaint, modifier = Modifier.size(18.dp)) }) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(horizontal = inset, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconOrb(icon, tint, size = 36.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Theme.t.bodyStrong, color = Theme.c.text)
            if (subtitle != null) Text(subtitle, style = Theme.t.caption, color = Theme.c.textDim)
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

/** رقم كبير مع تسمية صغيرة */
@Composable
fun BigStat(value: String, label: String, modifier: Modifier = Modifier, color: Color = Theme.c.text, style: TextStyle = Theme.t.number) {
    Column(modifier) {
        FitText(value, style, color)
        Spacer(Modifier.height(4.dp))
        Text(label, style = Theme.t.caption, color = Theme.c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

val ContentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 140.dp)

/** شريط يُسحب: مجرى غائر يمتلئ بالأزرق، ومقبضه قرص أبيض بحافة زرقاء */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassSlider(value: Float, onChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier) {
    val c = Theme.c
    val state = remember(range.start, range.endInclusive) { SliderState(value, valueRange = range) }
    // القيمة عند صاحب الشاشة، والشريط يتبعها إن تغيرت من غيره
    LaunchedEffect(state, value) { state.value = value }
    Slider(
        value, { state.value = it; onChange(it) }, modifier, valueRange = range,
        thumb = { Box(Modifier.size(26.dp).shadow(4.dp, CircleShape).background(Color.White, CircleShape).padding(5.dp).background(c.action, CircleShape)) },
        track = { s ->
            Box(Modifier.fillMaxWidth().height(8.dp).clip(ChipShape).background(c.track)) {
                Box(Modifier.fillMaxWidth((if (range.endInclusive > range.start) (s.value - range.start) / (range.endInclusive - range.start) else 0f).coerceIn(0f, 1f)).fillMaxHeight().clip(ChipShape).background(c.action))
            }
        },
    )
}
