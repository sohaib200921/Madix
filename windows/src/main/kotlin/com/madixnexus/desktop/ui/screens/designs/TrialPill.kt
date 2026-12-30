package com.madixnexus.desktop.ui.screens.designs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.data.with
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.frost
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.isDark
import com.madixnexus.desktop.ui.theme.modeWith
import kotlin.math.roundToInt

/** بُعد الشريط عن أسفل النافذة */
private val Rest = 28.dp

/** وقت تجربة تصميم: شريط فوق كل الصفحات لاعتماده أو الرجوع عنه. يُسحب إلى أعلى وأسفل إن غطّى شيئاً */
@Composable
fun BoxScope.TrialPill(shown: Boolean) {
    val app = LocalApp.current
    val notice = LocalNotice.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val trial = app.looks.trial
    // يبقى اسمه ظاهراً حتى تكتمل حركة اختفائه
    val last = remember { arrayOf(trial) }
    if (trial != null) last[0] = trial
    val now = trial ?: last[0]
    val darkNow = s.theme.isDark(isSystemInDarkTheme())
    val density = LocalDensity.current
    val reach = with(density) { LocalWindowInfo.current.containerSize.height - (Rest + 150.dp).toPx() }
    val drop = with(density) { (Rest - 14.dp).toPx() }
    var y by rememberSaveable { mutableFloatStateOf(0f) }
    var yes by remember { mutableStateOf<Offset?>(null) }
    var no by remember { mutableStateOf<Offset?>(null) }
    AnimatedVisibility(
        shown && trial != null && !app.looks.covered, Modifier.align(Alignment.BottomCenter).padding(bottom = Rest).offset { IntOffset(0, y.roundToInt()) },
        enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut() + scaleOut(targetScale = 0.9f),
    ) {
        if (now == null) return@AnimatedVisibility
        Row(
            Modifier
                .draggable(rememberDraggableState { y = (y + it).coerceIn(-reach.coerceAtLeast(0f), drop) }, Orientation.Vertical)
                // ما بين الأزرار لا يصل لمسه إلى الصفحة تحته
                .pointerInput(Unit) {}
                .frost(ChipShape)
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Disc(now.design, now.dark, Modifier.size(26.dp))
            Spacer(Modifier.width(9.dp))
            Text(now.design.name, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(14.dp))
            Box(Modifier.onGloballyPositioned { yes = it.boundsInRoot().center }) {
                Button(
                    "اعتماد",
                    {
                        val undo = app.looks.adopt(now.design, mode = s.modeWith(now.dark, darkNow), from = yes)
                        notice.show("تم اعتماد ${now.design.name}.", action = "تراجع") { undo() }
                    },
                    icon = Lucide.Check, height = 40.dp,
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(Modifier.onGloballyPositioned { no = it.boundsInRoot().center }) { RoundIcon(Lucide.X, { app.looks.stop(no) }, size = 40.dp, label = "إنهاء التجربة") }
        }
    }
}
