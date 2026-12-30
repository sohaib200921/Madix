package com.madixnexus.desktop.ui.screens.designs

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.ui.brand.brandMark
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.LocalScene
import com.madixnexus.desktop.ui.components.NoticeState
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.CardsR
import com.madixnexus.desktop.ui.nav.MainR
import com.madixnexus.desktop.ui.nav.SalesR
import com.madixnexus.desktop.ui.nav.SubscribersR
import com.madixnexus.desktop.ui.screens.cards.CardsScreen
import com.madixnexus.desktop.ui.screens.home.HomeScreen
import com.madixnexus.desktop.ui.screens.sales.SalesScreen
import com.madixnexus.desktop.ui.screens.subs.SubscribersScreen
import com.madixnexus.desktop.ui.shell.ShellStill
import com.madixnexus.desktop.ui.theme.Design
import com.madixnexus.desktop.ui.theme.MadixTheme
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.paletteFor
import kotlin.math.roundToInt

/** إطار النافذة حول محتواها، وشريط عنوانها */
internal val Bezel = 1.dp
internal val TitleHeight = 26.dp
internal val WindowCorner = 18.dp

private val Frame = RoundedCornerShape(WindowCorner)

/** صفحات المعاينة، بما يُسمح به للموظف */
internal enum class PreviewPage(val label: String) { Home("لوحة التحكم"), Cards("الكروت"), Subscribers("المشتركون"), Sales("المبيعات") }

internal fun previewPages(s: Session): List<PreviewPage> = buildList {
    if (s.can("dashboard.view")) add(PreviewPage.Home)
    if (s.can("cards.view")) add(PreviewPage.Cards)
    if (s.can("subscribers.view")) add(PreviewPage.Subscribers)
    if (s.can("sales.view")) add(PreviewPage.Sales)
}

private val PreviewPage.route: Any get() = when (this) {
    PreviewPage.Home -> MainR
    PreviewPage.Cards -> CardsR()
    PreviewPage.Subscribers -> SubscribersR()
    PreviewPage.Sales -> SalesR()
}

/** ما يُعرض في النافذة المصغّرة: صفحة بوضع فاتح أو داكن */
internal data class Showing(val page: PreviewPage?, val mode: ThemeMode)

/**
 * نافذة مصغّرة عليها التطبيق نفسه بتصميم [design]: القائمة الجانبية والصفحات الحقيقية ببيانات المستخدم، لا صورة عنها.
 * تُقاس بمقاس النافذة كله ثم تُصغَّر، فما يُرى هو ما سيكون. [live] خطأ: لون التصميم وحده حتى تكتمل حركة فتح الصفحة.
 */
@Composable
internal fun DesignWindow(design: Design, showing: Showing, network: NetworkInfo?, scale: Float, live: Boolean, modifier: Modifier = Modifier) {
    val p = paletteFor(showing.mode, false, design)
    Column(
        modifier
            .dropShadow(Frame) {
                radius = 34.dp.toPx()
                spread = -10.dp.toPx()
                offset = Offset(0f, 18.dp.toPx())
                color = Color.Black
                alpha = 0.36f
            }
            .clip(Frame)
            .background(p.bg)
            .border(Bezel, p.strokeStrong, Frame)
            .padding(Bezel)
            .clearAndSetSemantics { contentDescription = "معاينة ${design.name}" },
    ) {
        TitleRow(p)
        Box {
            Crossfade(showing.takeIf { live }, Modifier.shrunk(scale), tween(260), "window") { shown ->
                if (shown != null) Stage(design, shown, network)
            }
            // فوق النافذة ما يمنع الضغط داخلها، ويبقى السحب بين التصاميم لمن تحته
            Box(Modifier.matchParentSize().pointerInput(Unit) {})
        }
    }
}

/** شريط عنوان ويندوز: الشعار والاسم، وأزراره الثلاثة */
@Composable
private fun TitleRow(p: Palette) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth().height(TitleHeight).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(brandMark(), null, Modifier.size(13.dp))
            Spacer(Modifier.width(6.dp))
            Text("Madix Nexus", style = Theme.t.caption.copy(fontSize = 9.5.sp), color = p.textDim, maxLines = 1, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Minus, null, tint = p.textDim, modifier = Modifier.size(10.dp))
                Box(Modifier.size(8.dp).border(1.dp, p.textDim, RoundedCornerShape(1.5.dp)))
                Icon(Lucide.X, null, tint = p.textDim, modifier = Modifier.size(10.dp))
            }
        }
    }
}

/** ما بداخله بمقاس النافذة كله، ويُرسم أصغر بقدر [scale] */
@Composable
private fun Modifier.shrunk(scale: Float): Modifier {
    val window = LocalWindowInfo.current.containerSize
    return layout { measurable, _ ->
        val whole = measurable.measure(Constraints.fixed(window.width, window.height))
        layout((whole.width * scale).roundToInt(), (whole.height * scale).roundToInt()) {
            whole.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

/** ما يُظهر نفسه داخل المعاينة، كالقسم المفتوح في قائمتها، يمرّر قائمته وحدها ولا يسحب المكتبة إلى معاينته */
private object KeepScroll : ModifierNodeElement<KeepScrollNode>() {
    override fun create() = KeepScrollNode()
    override fun update(node: KeepScrollNode) = Unit
    override fun hashCode() = 1
    override fun equals(other: Any?) = other === this
}

private class KeepScrollNode : Modifier.Node(), BringIntoViewModifierNode {
    override suspend fun bringIntoView(childCoordinates: LayoutCoordinates, boundsProvider: () -> Rect?) = Unit
}

@Composable
private fun Stage(design: Design, showing: Showing, network: NetworkInfo?) {
    MadixTheme(showing.mode, network, design) {
        // خلفية هذا التصميم وتنبيهاته له وحده
        CompositionLocalProvider(LocalScene provides null, LocalNotice provides remember { NoticeState() }) {
            Box(Modifier.fillMaxSize().then(KeepScroll).focusProperties { canFocus = false }) {
                Backdrop {
                    ShellStill(showing.page?.route) {
                        when (showing.page) {
                            PreviewPage.Home -> HomeScreen()
                            PreviewPage.Cards -> CardsScreen()
                            PreviewPage.Subscribers -> SubscribersScreen()
                            PreviewPage.Sales -> SalesScreen()
                            null -> {}
                        }
                    }
                }
            }
        }
    }
}
