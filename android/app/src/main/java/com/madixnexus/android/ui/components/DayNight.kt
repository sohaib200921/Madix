package com.madixnexus.android.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme

private val Side: Dp = 38.dp

/** مفتاح الشمس والقمر بين الفاتح والداكن. [onChange] تأخذ أيضاً وسط ما لُمس، ومنه ينفتح الشكل الجديد */
@Composable
fun DayNight(dark: Boolean, day: String = "الوضع الفاتح", night: String = "الوضع الداكن", onChange: (night: Boolean, from: Offset) -> Unit) {
    val c = Theme.c
    val x by animateDpAsState(if (dark) Side else 0.dp, spring(dampingRatio = 0.75f, stiffness = 500f), label = "sun")
    Box(Modifier.width(Side * 2 + 6.dp).height(44.dp).trough().padding(3.dp)) {
        Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(Side).fillMaxHeight().glass(CircleShape, Pane.Thumb))
        Row(Modifier.fillMaxSize()) {
            listOf(false to Lucide.Sun, true to Lucide.Moon).forEach { (moon, icon) ->
                var center by remember { mutableStateOf(Offset.Zero) }
                Box(
                    Modifier
                        .width(Side)
                        .fillMaxHeight()
                        .onGloballyPositioned { center = it.boundsInRoot().center }
                        .clip(CircleShape)
                        .clickable { if (moon != dark) onChange(moon, center) }
                        .semantics {
                            contentDescription = if (moon) night else day
                            selected = moon == dark
                            role = Role.RadioButton
                        },
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, tint = if (moon == dark) c.primary else c.textDim, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}
