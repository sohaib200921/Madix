package com.madixnexus.android.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.BioResult
import com.madixnexus.android.core.Biometric
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Blueprint
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Constellation
import com.madixnexus.android.ui.components.Stretched
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.findActivity
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.softShadow
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.launch

/** شاشة القفل: فتح محلي بالبصمة دون الحاجة للخادم، وتتبع ثيم التطبيق */
@Composable
fun LockScreen() {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = Theme.c
    var message by remember { mutableStateOf<String?>(null) }
    var invalid by remember { mutableStateOf(false) }

    fun unlock() {
        val record = s.bio
        val activity = context.findActivity() ?: return
        scope.launch {
            val cipher = app.auth.bioCipher()
            if (record == null || cipher == null) {
                invalid = true
                message = "تغيّرت بصمات الجهاز. سجّل الدخول بكلمة المرور."
                return@launch
            }
            when (val r = Biometric.prompt(activity, "فتح التطبيق", s.user?.name, cipher)) {
                is BioResult.Ok -> {
                    // التحقق من أن المفتاح فكّ الرمز فعلاً بعد المصادقة
                    val ok = runCatching { app.auth.verifyUnlock(r.cipher ?: cipher, record.sealedToken) }.getOrDefault(false)
                    if (ok) app.lock.unlock() else message = "تعذّر التحقق من البصمة."
                }
                is BioResult.Error -> message = r.message
                BioResult.Cancelled -> Unit
            }
        }
    }

    fun signOut() {
        scope.launch {
            if (invalid) app.auth.disableBiometric()
            app.auth.logout()
            app.lock.reset()
        }
    }

    LaunchedEffect(Unit) { unlock() }
    BackHandler { context.findActivity()?.moveTaskToBack(true) }

    val t = rememberInfiniteTransition(label = "lock")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart), label = "pulse")
    val name = s.user?.name?.ifBlank { null } ?: s.lastUsername

    val dark = c.dark
    // لون البصمة وحلقتها: سماوي على الكحلي، وأزرق العلامة على الفاتح
    val ring = if (dark) Brand.Cyan else Brand.Electric
    Box(Modifier.fillMaxSize().background(if (dark) Brush.verticalGradient(listOf(Color(0xFF0A1640), Color(0xFF03060F))) else SolidColor(c.bg))) {
        if (!dark) Blueprint(Modifier.matchParentSize(), sky = Color(0xFFD0DEFF), grid = 0.55f)
        Constellation(
            Modifier.fillMaxSize(),
            color = if (dark) Brand.Ice else Brand.Royal, accent = if (dark) Brand.Cyan else Brand.Electric,
            count = 22, intensity = if (dark) 0.6f else 0.45f,
        )
        BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
            val room = maxHeight - 48.dp
            val finger = @Composable {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(132.dp)
                            .drawBehind {
                                val r = size.minDimension / 2
                                drawCircle(ring.copy(alpha = 0.35f * (1f - pulse)), radius = r * (0.55f + 0.45f * pulse), style = Stroke(2.dp.toPx()))
                                drawCircle(Brand.Electric.copy(alpha = if (dark) 0.18f else 0.10f), radius = r * 0.52f)
                            }
                            .clip(CircleShape)
                            .pressable(onClick = ::unlock),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Lucide.Fingerprint, "فتح بالبصمة", tint = ring, modifier = Modifier.size(52.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    message?.let {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.danger.copy(alpha = 0.12f)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Lucide.CircleAlert, null, tint = c.danger, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(it, style = Theme.t.body, color = c.text, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    if (invalid) {
                        Button("الدخول بكلمة المرور", ::signOut, Modifier.fillMaxWidth(), icon = Lucide.KeyRound)
                    } else {
                        Button("تسجيل الخروج", ::signOut, Modifier.fillMaxWidth(), icon = Lucide.LogOut, tone = Tone.Neutral, height = 50.dp)
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            Stretched(room, Modifier.align(Alignment.TopCenter).verticalScroll(rememberScrollState()).padding(24.dp).widthIn(max = 460.dp), bottom = finger) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(
                        Modifier
                            .size(96.dp)
                            .then(if (dark) Modifier else Modifier.softShadow(CircleShape, Brand.Electric, elevation = 16.dp))
                            .clip(CircleShape)
                            .background(Brush.linearGradient(Brand.Gradient))
                            .border(2.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(name.take(1).uppercase(), style = Theme.t.hero, color = Color.White)
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(name, style = Theme.t.title, color = c.text, textAlign = TextAlign.Center)
                    s.network?.name?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(2.dp))
                        Text(it, style = Theme.t.body, color = c.textDim)
                    }
                }
            }
        }
    }
}
