package com.madixnexus.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme

/**
 * شريط الكتابة أسفل المحادثات: حقل يتمدد حتى خمسة أسطر وزر إرسال،
 * وفوقه ما يلزم (تنبيه أو أزرار) عبر [header].
 */
@Composable
fun BoxScope.Composer(
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    busy: Boolean,
    placeholder: String,
    header: (@Composable () -> Unit)? = null,
    onSend: () -> Unit,
) {
    val c = Theme.c
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val canSend = enabled && !busy && value.isNotBlank()
    Column(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, c.bg.copy(alpha = 0.94f), c.bg)))
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
    ) {
        header?.let {
            it()
            Spacer(Modifier.size(8.dp))
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(c.surfaceHigh)
                    .border(1.dp, c.stroke, RoundedCornerShape(26.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, style = Theme.t.body, color = c.textFaint, maxLines = 1)
                @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    enabled = enabled,
                    maxLines = 5,
                    textStyle = Theme.t.body.copy(color = c.text, textDirection = TextDirection.Content),
                    cursorBrush = SolidColor(c.primary),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = true),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (canSend) c.brandBrush else SolidColor(c.surfaceHigh))
                    .border(1.dp, if (canSend) Color.Transparent else c.stroke, CircleShape)
                    .pressable(enabled = canSend, onClick = onSend),
                contentAlignment = Alignment.Center,
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = c.primary, strokeWidth = 2.2.dp)
                } else {
                    Icon(
                        Lucide.Send, "إرسال", tint = if (canSend) Color.White else c.textFaint,
                        modifier = Modifier.size(20.dp).graphicsLayer { if (rtl) scaleX = -1f },
                    )
                }
            }
        }
    }
}
