package com.madixnexus.android.ui.components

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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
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
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.latin
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme

/** نقر مع انضغاط خفيف واهتزاز لمسي */
fun Modifier.pressable(enabled: Boolean = true, haptic: Boolean = true, scaleTo: Float = 0.975f, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) scaleTo else 1f, spring(Spring.DampingRatioMediumBouncy, 700f), label = "press")
    val feedback = LocalHapticFeedback.current
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interaction, ripple(color = Theme.c.primary), enabled = enabled) {
            if (haptic) feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

enum class Tone { Brand, Neutral, Danger, Success }

/** الأزرار هنا تطفو فوق محتوى يتمرّر (شريط الأزرار أسفل الصفحة)، فلها أرضية مصمتة لا يبين ما خلفها من الزر الباهت أو الملوّن */
internal val LocalAfloat = staticCompositionLocalOf { false }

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
    val shape = RoundedCornerShape(18.dp)
    val bg: Brush = when (tone) {
        Tone.Brand -> Brush.linearGradient(listOf(Color(0xFF2A4FD8), Color(0xFF2563EB), Color(0xFF0EA5C6)))
        Tone.Danger -> SolidColor(c.danger.copy(alpha = 0.14f))
        Tone.Success -> SolidColor(c.success.copy(alpha = 0.16f))
        Tone.Neutral -> SolidColor(c.surfaceHigh)
    }
    val fg = when (tone) {
        Tone.Brand -> Color.White
        Tone.Danger -> c.danger
        Tone.Success -> c.success
        Tone.Neutral -> c.text
    }
    Box(
        modifier
            .heightIn(min = height)
            .then(if (LocalAfloat.current) Modifier.clip(shape).background(c.bg) else Modifier)
            // المعطّل يبهت كله بخلفيته، لا نصه وحده
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clip(shape)
            .background(bg)
            .then(if (tone == Tone.Neutral) Modifier.border(1.dp, c.stroke, shape) else Modifier)
            .pressable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = fg, strokeWidth = 2.4.dp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
                Text(text, style = Theme.t.bodyStrong.copy(fontSize = Theme.t.bodyStrong.fontSize * 1.05f), color = fg, maxLines = 1)
            }
        }
    }
}

/** زر أيقونة دائري زجاجي */
@Composable
fun RoundIcon(icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Theme.c.text, size: Dp = 42.dp, badge: Int = 0, label: String? = null) {
    val c = Theme.c
    Box(modifier.size(size)) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(c.glass)
                .border(1.dp, c.stroke, CircleShape)
                .pressable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = tint, modifier = Modifier.size(size * 0.46f)) }
        if (badge > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .heightIn(min = 18.dp)
                    .clip(CircleShape)
                    .background(c.danger)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) { Text(if (badge > 99) "99+" else badge.toString(), style = Theme.t.caption, color = Color.White) }
        }
    }
}

/** قيمة سرية محفوظة على الخادم: لا يعيدها، والحقل الفارغ يُبقيها كما هي */
const val SavedSecret = "••••••••••••"

private val NumericKeyboards = setOf(KeyboardType.Number, KeyboardType.Decimal, KeyboardType.Phone, KeyboardType.NumberPassword)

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
                .clip(RoundedCornerShape(16.dp))
                .background(c.surfaceHigh)
                .border(if (focused) 1.5.dp else 1.dp, border, RoundedCornerShape(16.dp))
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

/** شريط بحث مضغوط */
@Composable
fun SearchBox(query: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, label: String = "بحث", onSubmit: (() -> Unit)? = null) {
    val c = Theme.c
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceHigh)
            .border(1.dp, c.stroke, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp),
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
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(Lucide.X, null, tint = c.textFaint, modifier = Modifier.size(30.dp).clip(CircleShape).clickable { onChange("") }.padding(6.dp))
        }
    }
}

/** تبويبات بمؤشر منزلق */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Theme.c
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.surfaceHigh)
            .border(1.dp, c.stroke, RoundedCornerShape(14.dp))
            .padding(4.dp),
    ) {
        val w = maxWidth / options.size.coerceAtLeast(1)
        val x by animateDpAsState(w * selected, spring(Spring.DampingRatioLowBouncy, 500f), label = "seg")
        Box(
            Modifier
                .offset { IntOffset(x.roundToPx(), 0) }
                .width(w)
                .fillMaxHeight()
                .clip(RoundedCornerShape(11.dp))
                .background(c.brandBrush),
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, o ->
                Box(
                    Modifier
                        .width(w)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(o, style = Theme.t.label, color = if (i == selected) Color.White else c.textDim, maxLines = 1)
                }
            }
        }
    }
}

/** شرائح تصفية أفقية قابلة للتمرير */
@Composable
fun FilterChips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, counts: Map<String, Int> = emptyMap()) {
    val c = Theme.c
    val track = rememberChipTrack(selected, options.size)
    Row(
        modifier.fillMaxWidth().horizontalScroll(track.scroll).padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (key, label) ->
            val on = key == selected
            val bg by animateColorAsState(if (on) c.primary else c.surfaceHigh, label = "chip")
            Row(
                Modifier
                    .chipSpot(track, key)
                    .clip(ChipShape)
                    .background(bg)
                    .border(1.dp, if (on) Color.Transparent else c.stroke, ChipShape)
                    .pressable { onSelect(key) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(label, style = Theme.t.label, color = if (on) Color.White else c.textDim)
                counts[key]?.let {
                    Text(it.toString(), style = Theme.t.caption, color = if (on) Color.White.copy(alpha = 0.85f) else c.textFaint)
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
            .background(if (checked) c.brandBrush else SolidColor(c.strokeStrong))
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .clickable(enabled = enabled) { onChange(!checked) }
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
        trailing?.invoke()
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
