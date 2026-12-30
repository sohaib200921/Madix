package com.madixnexus.desktop.ui.screens.platform

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.madixnexus.desktop.compat.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.os.minimizeWindow
import com.madixnexus.desktop.data.AccountBlocked
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.AppIcon
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ButtonShape
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.HeroShape
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.findActivity
import com.madixnexus.desktop.ui.components.gleam
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------
// توقف الحساب كله على المنصة (انتهاء التجربة أو الاشتراك، أو الإيقاف، أو الإلغاء)
// ---------------------------------------------------------------------

/** شاشة تغطي التطبيق حين يرد الخادم بأن الحساب متوقف، مع سببه وطريق التواصل */
@Composable
fun BlockedScreen(b: AccountBlocked) {
    val app = LocalApp.current
    val context = LocalContext.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    var busy by remember { mutableStateOf<String?>(null) }
    val c = Theme.c
    val tint = if (b.severe) c.danger else c.warning

    BackHandler { if (s.signedIn) minimizeWindow() else app.platform.clearBlocked() }

    fun retry() {
        if (busy != null) return
        busy = "retry"
        scope.launch {
            try {
                app.platform.recheck()?.let { notice.error(it.friendly()) }
            } finally {
                busy = null
            }
        }
    }

    fun leave() {
        if (busy != null) return
        busy = "leave"
        scope.launch {
            try {
                app.auth.logout()
                app.lock.reset()
            } finally {
                app.platform.clearBlocked()
                busy = null
            }
        }
    }

    // لا يصل اللمس إلى ما خلف الشاشة
    Backdrop(Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {}, solid = true) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Glass(Modifier.widthIn(max = 460.dp).fillMaxWidth(), shape = HeroShape, padding = PaddingValues(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 22.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    AppIcon(if (b.severe) Lucide.Lock else Lucide.CalendarClock, tint, 64.dp, CircleShape)
                    Spacer(Modifier.height(20.dp))
                    s.network?.name?.takeIf { s.signedIn && it.isNotBlank() }?.let { name ->
                        Text(name, style = Theme.t.label, color = c.textDim, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(2.dp))
                    }
                    Text(b.title, style = Theme.t.display, color = c.text, textAlign = TextAlign.Center)
                    if (b.reason.isNotBlank()) Text(b.reason, style = Theme.t.body, color = c.textDim, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(26.dp))
                    b.whatsapp?.let { link ->
                        WhatsAppAction { Launch.whatsapp(context, link) }
                        Spacer(Modifier.height(10.dp))
                    }
                    if (s.signedIn) {
                        Button("إعادة المحاولة", { retry() }, Modifier.fillMaxWidth(), icon = Lucide.RefreshCw, tone = Tone.Neutral, loading = busy == "retry")
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(
                        Modifier.heightIn(min = 44.dp).clip(ButtonShape).pressable(enabled = busy == null) { if (s.signedIn) leave() else app.platform.clearBlocked() }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (s.signedIn) Lucide.LogOut else Lucide.ChevronRight, null, tint = c.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (s.signedIn) "تسجيل الخروج" else "رجوع", style = Theme.t.bodyStrong, color = c.primary)
                    }
                }
            }
        }
    }
}

private val WhatsAppGreen = listOf(Color(0xFF0E7F4E), Color(0xFF06603A))

/** زر واتساب بالأخضر ليُعرف من لونه */
@Composable
private fun WhatsAppAction(onClick: () -> Unit) {
    val ink = Color.White
    Row(
        Modifier.fillMaxWidth().height(54.dp).gleam(ButtonShape, glow = 0.dp, body = Brush.linearGradient(WhatsAppGreen)).pressable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.MessageCircle, null, tint = ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text("تواصل عبر واتساب", style = Theme.t.bodyStrong, color = ink)
    }
}
