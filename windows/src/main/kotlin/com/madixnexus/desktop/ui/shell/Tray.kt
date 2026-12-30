package com.madixnexus.desktop.ui.shell

import androidx.compose.ui.input.key.key
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import com.madixnexus.desktop.core.os.MadixRes
import com.madixnexus.desktop.gfx.bounds
import com.madixnexus.desktop.ui.brand.SvgImage
import com.madixnexus.desktop.ui.theme.Theme
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.MouseInfo
import java.awt.Point
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BaseMultiResolutionImage
import javax.swing.SwingUtilities
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.add

/** ما في قائمة الأيقونة بجانب الساعة */
internal class TrayItem(val label: String, val icon: ImageVector, val danger: Boolean = false, val onClick: () -> Unit)

/**
 * أيقونة التطبيق بجانب ساعة ويندوز: الضغط عليها يفتحه، والزر الأيمن يفتح قائمته بزجاج التصميم نفسه.
 * [onReady] يعطي ما يُظهر رسالة من الأيقونة، لمن مُنعت عنه إشعارات ويندوز.
 */
@Composable
internal fun MadixTray(tooltip: String, onOpen: () -> Unit, onReady: ((String, String) -> Unit) -> Unit, items: () -> List<TrayItem>, themed: @Composable (@Composable () -> Unit) -> Unit) {
    val open by rememberUpdatedState(onOpen)
    var menu by remember { mutableStateOf<Point?>(null) }
    val icon = remember {
        TrayIcon(trayImage(), tooltip).apply {
            isImageAutoSize = true
            addMouseListener(object : MouseAdapter() {
                override fun mouseReleased(e: MouseEvent) {
                    if (e.isPopupTrigger || e.button == MouseEvent.BUTTON3) menu = MouseInfo.getPointerInfo()?.location ?: e.locationOnScreen
                    else if (e.button == MouseEvent.BUTTON1) open()
                }
            })
        }
    }
    DisposableEffect(icon) {
        val tray = runCatching { SystemTray.getSystemTray().also { it.add(icon) } }.getOrNull()
        onReady { title, text -> if (tray != null) SwingUtilities.invokeLater { icon.displayMessage(title, text.ifBlank { " " }, TrayIcon.MessageType.NONE) } }
        onDispose {
            onReady { _, _ -> }
            tray?.remove(icon)
        }
    }
    LaunchedEffect(tooltip) { icon.toolTip = tooltip }
    menu?.let { at -> TrayMenu(at, items(), { menu = null }, themed) }
}

internal fun trayAvailable(): Boolean = runCatching { SystemTray.isSupported() }.getOrDefault(false)

/** الشعار بكل المقاسات التي قد يطلبها ويندوز، فيبقى حاداً على أي تكبير */
private fun trayImage(): java.awt.Image {
    val bytes = MadixRes.bytes("/img/brand_mark.svg")
    val sizes = listOf(16, 20, 24, 28, 32, 40, 48, 64).map { side -> SvgImage.render(bytes, side) }
    return BaseMultiResolutionImage(*sizes.toTypedArray())
}

private val MenuWidth = 236.dp
private val ItemHeight = 42.dp
private val Around = 14.dp

@Composable
private fun TrayMenu(at: Point, items: List<TrayItem>, onClose: () -> Unit, themed: @Composable (@Composable () -> Unit) -> Unit) {
    val height = ItemHeight * items.size + 16.dp + Around * 2
    val width = MenuWidth + Around * 2
    Window(
        visible = true,
        onPreviewKeyEvent = { e -> (e.key == Key.Escape).also { if (it) onClose() } },
        create = {
            ComposeWindow().apply {
                type = java.awt.Window.Type.POPUP
                isUndecorated = true
                isTransparent = true
                isResizable = false
                isAlwaysOnTop = true
                size = Dimension(width.value.toInt(), height.value.toInt())
                // فوق الأيقونة، وداخل الشاشة التي هي عليها
                val screen = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.map { it.defaultConfiguration.bounds }.firstOrNull { it.contains(at) }
                    ?: GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
                location = Point(
                    (at.x - size.width + 30).coerceIn(screen.x, maxOf(screen.x, screen.x + screen.width - size.width)),
                    (if (at.y > screen.y + screen.height / 2) at.y - size.height + 8 else at.y - 8).coerceIn(screen.y, maxOf(screen.y, screen.y + screen.height - size.height)),
                )
                addWindowFocusListener(object : WindowAdapter() {
                    override fun windowLostFocus(e: WindowEvent) = onClose()
                })
            }
        },
        dispose = ComposeWindow::dispose,
        update = {},
    ) {
        LaunchedEffect(Unit) {
            window.toFront()
            window.requestFocus()
        }
        themed { TrayPanel(items, onClose) }
    }
}

@Composable
internal fun TrayPanel(items: List<TrayItem>, onClose: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.padding(Around).width(MenuWidth)
            .dropShadow(shape) { radius = 14.dp.toPx(); offset = Offset(0f, 4.dp.toPx()); color = Color.Black; alpha = if (c.dark) 0.5f else 0.18f }
            .clip(shape).background(c.raised).border(1.dp, c.strokeStrong, shape).padding(8.dp),
    ) {
        items.forEach { m ->
            val press = remember { MutableInteractionSource() }
            val over by press.collectIsHoveredAsState()
            val ink = if (m.danger) c.danger else c.text
            Row(
                Modifier.fillMaxWidth().height(ItemHeight).clip(RoundedCornerShape(14.dp)).background(if (over) c.soft(if (c.dark) 0.16f else 0.09f) else Color.Transparent)
                    .clickable(press, null, role = Role.Button) { onClose(); m.onClick() }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(m.icon, null, tint = if (m.danger) c.danger else c.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(11.dp))
                Text(m.label, style = Theme.t.bodyStrong, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
