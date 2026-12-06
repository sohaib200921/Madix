package com.madixnexus.android.ui.screens.platform

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Launch
import com.madixnexus.android.data.AccountBlocked
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Constellation
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.findActivity
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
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
    val tint = if (b.severe) Color(0xFFFB7185) else Color(0xFFFBBF24)
    val colors = if (b.severe) listOf(Color(0xFF12040A), Color(0xFF4C0519), Color(0xFF9F1239))
    else listOf(Color(0xFF140C02), Color(0xFF5A2A04), Color(0xFFB45309))

    BackHandler { if (s.signedIn) context.findActivity()?.moveTaskToBack(true) else app.platform.clearBlocked() }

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

    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(colors))
            // لا يصل اللمس إلى ما خلف الشاشة
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        Constellation(Modifier.fillMaxSize(), color = Color.White, accent = tint, count = 26, seed = 41, intensity = 0.45f)
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Beacon(if (b.severe) Lucide.Lock else Lucide.CalendarClock, tint)
            Spacer(Modifier.height(28.dp))
            s.network?.name?.takeIf { s.signedIn && it.isNotBlank() }?.let { name ->
                Text(
                    name, style = Theme.t.label, color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp),
                )
                Spacer(Modifier.height(14.dp))
            }
            Text(b.title, style = Theme.t.display, color = Color.White, textAlign = TextAlign.Center)
            if (b.reason.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(b.reason, style = Theme.t.body, color = Color.White.copy(alpha = 0.82f), textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 420.dp))
            }
            Spacer(Modifier.height(32.dp))
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                b.whatsapp?.let { link -> WhatsAppAction { Launch.whatsapp(context, link) } }
                if (s.signedIn) {
                    Button("إعادة المحاولة", { retry() }, Modifier.fillMaxWidth(), icon = Lucide.RefreshCw, tone = Tone.Neutral, loading = busy == "retry")
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(
                Modifier.clip(RoundedCornerShape(14.dp)).pressable(enabled = busy == null) { if (s.signedIn) leave() else app.platform.clearBlocked() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (s.signedIn) Lucide.LogOut else Lucide.ChevronRight, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (s.signedIn) "تسجيل الخروج" else "رجوع", style = Theme.t.bodyStrong, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

/** زر واتساب بلونه المعروف ليبقى واضحاً فوق الخلفية الداكنة */
@Composable
private fun WhatsAppAction(onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().height(54.dp).clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFF15803D), Color(0xFF22C55E))))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape).pressable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.MessageCircle, null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text("تواصل عبر واتساب", style = Theme.t.bodyStrong, color = Color.White)
    }
}

/** أيقونة الحالة تنبض بحلقات تتسع وتتلاشى */
@Composable
private fun Beacon(icon: ImageVector, tint: Color) {
    val t = rememberInfiniteTransition(label = "beacon")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "p")
    Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val base = size.minDimension / 2f
            repeat(2) { i ->
                val f = (p + i * 0.5f) % 1f
                drawCircle(tint.copy(alpha = (1f - f) * 0.45f), radius = base * (0.45f + 0.55f * f), style = Stroke(width = 2.dp.toPx()))
            }
        }
        Box(
            Modifier.size(84.dp).clip(CircleShape).background(Brush.linearGradient(listOf(tint.copy(alpha = 0.35f), tint.copy(alpha = 0.12f))))
                .border(1.dp, tint.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(36.dp)) }
    }
}
