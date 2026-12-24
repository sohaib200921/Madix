package com.madixnexus.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val RowHeight = 54.dp
private val RowGap = 6.dp

/**
 * ترتيب عناصر قائمة بالسحب من المقبض ثم حفظ الترتيب كله مرة واحدة.
 * قارئ الشاشة يرتّب بأمري «أعلى» و«أسفل» على الصف نفسه.
 */
@Composable
fun <T> OrderSheet(
    title: String,
    items: List<T>,
    id: (T) -> Long,
    label: (T) -> String,
    busy: Boolean,
    onDismiss: () -> Unit,
    lead: (@Composable (T) -> Unit)? = null,
    onSave: (List<Long>) -> Unit,
) {
    val c = Theme.c
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val step = with(LocalDensity.current) { (RowHeight + RowGap).toPx() }
    val order = remember { items.toMutableStateList() }
    // إزاحة كل صف عن مكانه: المسحوب يتبع الإصبع، والبقية تنزلق إلى مكانها الجديد
    val shifts = remember { items.associate { id(it) to Animatable(0f) } }
    var dragged by remember { mutableStateOf<Long?>(null) }
    var dy by remember { mutableFloatStateOf(0f) }

    fun move(from: Int, to: Int) {
        if (from == to || from !in order.indices || to !in order.indices) return
        val dir = if (to > from) 1 else -1
        val passed = if (dir > 0) from + 1..to else to until from
        passed.forEach { i ->
            shifts[id(order[i])]?.let { a ->
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    a.snapTo(a.value + dir * step)
                    a.animateTo(0f, tween(170))
                }
            }
        }
        order.add(to, order.removeAt(from))
        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    /** ينقل المسحوب إلى الخانة التي وصل إليها */
    fun settle() {
        val from = order.indexOfFirst { id(it) == dragged }
        if (from < 0) return
        val to = (from + (dy / step).roundToInt()).coerceIn(order.indices)
        if (to != from) {
            move(from, to)
            dy -= (to - from) * step
        }
    }

    fun drop() {
        val key = dragged ?: return
        val rest = dy
        dragged = null
        dy = 0f
        shifts[key]?.let { a ->
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                a.snapTo(rest)
                a.animateTo(0f, tween(170))
            }
        }
    }

    // السحب قرب طرف القائمة الطويلة يحرّكها
    LaunchedEffect(dragged) {
        if (dragged == null) return@LaunchedEffect
        while (true) {
            withFrameNanos {}
            val top = order.indexOfFirst { id(it) == dragged } * step + dy - scroll.value
            val over = when {
                top < 0 -> top
                top + step > scroll.viewportSize -> top + step - scroll.viewportSize
                else -> 0f
            }
            if (over != 0f) {
                val moved = scroll.scrollBy(over.coerceIn(-step, step) / 6)
                if (moved != 0f) {
                    dy += moved
                    settle()
                }
            }
        }
    }

    Sheet(title, onDismiss, scroll = false) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(RowGap)) {
            order.forEachIndexed { i, item ->
                val key = id(item)
                key(key) {
                    val lifted = dragged == key
                    Row(
                        Modifier
                            .zIndex(if (lifted) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (dragged == key) dy else shifts[key]?.value ?: 0f
                                scaleX = if (lifted) 1.02f else 1f
                                scaleY = scaleX
                                shadowElevation = if (lifted) 10.dp.toPx() else 0f
                                shape = RoundedCornerShape(16.dp)
                                clip = false
                            }
                            .fillMaxWidth()
                            .height(RowHeight)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surfaceHigh)
                            .border(1.dp, if (lifted) c.primary else c.stroke, RoundedCornerShape(16.dp))
                            .semantics(mergeDescendants = true) {
                                customActions = listOfNotNull(
                                    if (i > 0) CustomAccessibilityAction("أعلى") { move(i, i - 1); true } else null,
                                    if (i < order.lastIndex) CustomAccessibilityAction("أسفل") { move(i, i + 1); true } else null,
                                )
                            }
                            .padding(start = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(Fmt.int(i + 1), style = Theme.t.label, color = c.textFaint, modifier = Modifier.width(24.dp))
                        if (lead != null) {
                            lead(item)
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(label(item), style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Box(
                            Modifier.size(RowHeight).testTag("grip:$key").pointerInput(key) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        dy = shifts[key]?.value ?: 0f
                                        dragged = key
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                    },
                                    onDragEnd = { drop() },
                                    onDragCancel = { drop() },
                                ) { change, amount ->
                                    change.consume()
                                    dy += amount
                                    settle()
                                }
                            },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Lucide.GripVertical, null, tint = if (lifted) c.primary else c.textFaint, modifier = Modifier.size(20.dp)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            "حفظ الترتيب", { onSave(order.map(id)) }, Modifier.fillMaxWidth(), icon = Lucide.Save,
            loading = busy, enabled = dragged == null && order.map(id) != items.map(id),
        )
    }
}
