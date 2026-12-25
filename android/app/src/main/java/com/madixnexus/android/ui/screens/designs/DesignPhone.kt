package com.madixnexus.android.ui.screens.designs

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.LocalScene
import com.madixnexus.android.ui.components.NoticeState
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.shell.ShellStill
import com.madixnexus.android.ui.shell.Tab
import com.madixnexus.android.ui.theme.Design
import com.madixnexus.android.ui.theme.MadixTheme
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.paletteFor
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** إطار الهاتف حول شاشته */
internal val Bezel = 5.dp

private val BodyShape = RoundedCornerShape(35.dp)
private val GlassShape = RoundedCornerShape(30.dp)

/** ما يُعرض على شاشة الهاتف: تبويب بوضع فاتح أو داكن */
internal data class Showing(val tab: Tab, val mode: ThemeMode)

/**
 * هاتف مصغّر عليه التطبيق نفسه بتصميم [design]: الشاشات الحقيقية ببيانات المستخدم، لا صورة عنها.
 * تُقاس بمقاس الشاشة كله ثم تُصغَّر، فما يُرى هو ما سيكون. [live] خطأ: لون التصميم وحده حتى تكتمل حركة فتح الصفحة.
 */
@Composable
internal fun DesignPhone(design: Design, showing: Showing, tabs: List<Tab>, menu: Boolean, network: NetworkInfo?, scale: Float, live: Boolean, modifier: Modifier = Modifier) {
    val ground = paletteFor(showing.mode, false, design).bg
    Box(
        modifier
            .dropShadow(BodyShape) {
                radius = 34.dp.toPx()
                spread = -12.dp.toPx()
                offset = Offset(0f, 20.dp.toPx())
                color = Color.Black
                alpha = 0.42f
            }
            .background(Metal, BodyShape)
            .border(1.dp, Rim, BodyShape)
            .padding(Bezel)
            .clip(GlassShape)
            .background(ground),
    ) {
        Crossfade(showing.takeIf { live }, Modifier.shrunk(scale), tween(260), "phone") { shown ->
            if (shown != null) Stage(design, shown, tabs, menu, network)
        }
        // فوق الشاشة ما يمنع لمسها، ويبقى السحب بين التصاميم لمن تحته
        Box(Modifier.matchParentSize().pointerInput(Unit) {}.clearAndSetSemantics { contentDescription = "معاينة ${design.name}" })
    }
}

private val Metal = Brush.linearGradient(0f to Color(0xFF4A5157), 0.3f to Color(0xFF17191C), 0.7f to Color(0xFF101214), 1f to Color(0xFF3B4146))
private val Rim = Brush.linearGradient(0f to Color(0x8CFFFFFF), 0.35f to Color(0x1FFFFFFF), 0.7f to Color(0x1FFFFFFF), 1f to Color(0x59FFFFFF))

/** ما بداخله بمقاس الشاشة كله، ويُرسم أصغر بقدر [scale] */
@Composable
private fun Modifier.shrunk(scale: Float): Modifier {
    val screen = LocalWindowInfo.current.containerSize
    return layout { measurable, _ ->
        val whole = measurable.measure(Constraints.fixed(screen.width, screen.height))
        layout((whole.width * scale).roundToInt(), (whole.height * scale).roundToInt()) {
            whole.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

@Composable
private fun Stage(design: Design, showing: Showing, tabs: List<Tab>, menu: Boolean, network: NetworkInfo?) {
    MadixTheme(showing.mode, network, design) {
        // خلفية هذا التصميم وتنبيهاته له وحده
        CompositionLocalProvider(LocalScene provides null, LocalNotice provides remember { NoticeState() }) {
            Box(Modifier.fillMaxSize().focusProperties { canFocus = false }.clearAndSetSemantics { }) {
                Backdrop { ShellStill(showing.tab, tabs, menu) }
                // الرأس الملوّن في الرئيسية يصل إلى أعلى الشاشة
                val head = design.board?.takeIf { it.flood && showing.tab == Tab.Home }?.hero?.palette?.text
                Bars(head ?: Theme.c.text)
            }
        }
    }
}

/** شريطا الهاتف كما يرسمهما النظام فوق التطبيق، وما في أعلاه بلون [head] */
@Composable
private fun Bars(head: Color) {
    val c = Theme.c
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(Modifier.fillMaxSize()) {
            if (top >= 20.dp) {
                Row(Modifier.fillMaxWidth().height(top).padding(horizontal = 26.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(remember { Fmt.now().toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm", Locale.US)) }, style = Theme.t.label.copy(fontWeight = FontWeight.SemiBold), color = head)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.Wifi, null, tint = head, modifier = Modifier.size(15.dp))
                        Icon(Lucide.Signal, null, tint = head, modifier = Modifier.size(15.dp))
                        Battery(head)
                    }
                }
                Box(Modifier.align(Alignment.TopCenter).padding(top = (top - 11.dp) / 2).size(11.dp).background(Color.Black, CircleShape))
            }
            if (bottom > 0.dp) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp.coerceAtMost(bottom / 2)).width(116.dp).height(4.dp).background(c.text.copy(alpha = 0.75f), CircleShape))
        }
    }
}

@Composable
private fun Battery(ink: Color) {
    Box(Modifier.width(21.dp).height(11.dp).border(1.2.dp, ink.copy(alpha = 0.6f), RoundedCornerShape(3.5.dp)).padding(2.2.dp)) {
        Box(Modifier.fillMaxWidth(0.8f).height(6.6.dp).background(ink, RoundedCornerShape(1.8.dp)))
    }
}
