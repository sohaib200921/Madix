package com.madixnexus.desktop.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.BuildConfig
import com.madixnexus.desktop.core.Biometric
import com.madixnexus.desktop.core.store.MenuStyle
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SettingRow
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Switch
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.AboutR
import com.madixnexus.desktop.ui.nav.AccountR
import com.madixnexus.desktop.ui.nav.NetworksR
import com.madixnexus.desktop.ui.nav.SecurityR
import com.madixnexus.desktop.ui.shell.tabsFor
import com.madixnexus.desktop.ui.theme.Brand
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.paletteFor
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    val c = Theme.c
    var enroll by remember { mutableStateOf(false) }
    var disable by remember { mutableStateOf(false) }
    var logout by remember { mutableStateOf(false) }
    val bioAvailable by produceState(Biometric.knownAvailable()) { value = Biometric.warmUp() }

    Screen("الإعدادات") {
        item(key = "me") {
            Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate(AccountR) }, padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(Brand.Gradient)), contentAlignment = Alignment.Center) {
                        Text((s.user?.name ?: "M").take(1).uppercase(), style = Theme.t.title, color = Color.White)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.user?.name ?: "", style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("@${s.user?.username ?: ""}", style = Theme.t.caption, color = c.textDim)
                    }
                    Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
                }
            }
        }
        item(key = "theme") {
            Section("المظهر") {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeMode.Light to "فاتح", ThemeMode.Dark to "داكن", ThemeMode.Black to "أسود", ThemeMode.System to "تلقائي").forEach { (mode, label) ->
                        ThemeSwatch(mode, label, s.theme == mode, Modifier.weight(1f)) { scope.launch { app.session.setTheme(mode) } }
                    }
                }
            }
        }
        item(key = "security") {
            Section("الأمان") {
                SettingRow(
                    Lucide.Fingerprint, "الدخول عبر Windows Hello",
                    subtitle = if (!bioAvailable) "غير مفعّل على هذا الجهاز" else if (s.bio != null) "مفعّل" else null,
                    tint = c.accent,
                    trailing = {
                        Switch(s.bio != null, { on -> if (on) enroll = true else disable = true }, enabled = bioAvailable && s.has("biometric"))
                    },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.MonitorSmartphone, "الأجهزة والجلسات", tint = c.primary, onClick = { nav.navigate(SecurityR) })
            }
        }
        item(key = "network") {
            Section("الشبكة") {
                if (s.has("networks")) {
                    SettingRow(Lucide.Network, "تبديل الشبكة", subtitle = s.network?.name, tint = c.violet, onClick = { nav.navigate(NetworksR) })
                    Hairline(Modifier.padding(horizontal = 14.dp))
                }
                SettingRow(Lucide.Globe, "الخادم", subtitle = s.server.substringAfter("://"), tint = c.info, trailing = null)
            }
        }
        item(key = "about") {
            Section(null) {
                SettingRow(Lucide.Info, "حول التطبيق", subtitle = "الإصدار ${BuildConfig.VERSION_NAME}", tint = c.textDim, onClick = { nav.navigate(AboutR) })
            }
        }
        item(key = "logout") {
            Button("تسجيل الخروج", { logout = true }, Modifier.fillMaxWidth(), icon = Lucide.LogOut, tone = Tone.Danger)
        }
    }

    if (enroll) EnrollSheet(onDismiss = { enroll = false }) { pass, done ->
        scope.launch {
            app.auth.enrollBiometric(pass)
                .onSuccess { enroll = false; notice.show("تم تفعيل الدخول عبر Windows Hello.") }
                .onFailure { done(it.friendly()) }
        }
    }
    if (disable) Confirm("إيقاف الدخول عبر Windows Hello؟", confirm = "إيقاف", danger = true, onDismiss = { disable = false }) {
        disable = false
        scope.launch { app.auth.disableBiometric(); notice.show("تم إيقاف الدخول عبر Windows Hello.") }
    }
    if (logout) Confirm("تسجيل الخروج؟", confirm = "خروج", danger = true, icon = Lucide.LogOut, onDismiss = { logout = false }) {
        logout = false
        scope.launch { app.auth.logout(); app.lock.reset() }
    }
}

@Composable
internal fun Section(title: String?, content: @Composable () -> Unit) {
    Column {
        if (title != null) Text(title, style = Theme.t.label, color = Theme.c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        Glass(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 4.dp)) { content() }
    }
}

@Composable
private fun ThemeSwatch(mode: ThemeMode, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val dark = paletteFor(ThemeMode.Dark, true)
    val light = paletteFor(ThemeMode.Light, false)
    val black = paletteFor(ThemeMode.Black, true)
    Swatch(label, on, modifier, onClick) {
        when (mode) {
            ThemeMode.System -> Row(Modifier.fillMaxWidth()) {
                Mock(light, Modifier.weight(1f))
                Mock(dark, Modifier.weight(1f))
            }
            ThemeMode.Light -> Mock(light, Modifier.fillMaxWidth())
            ThemeMode.Dark -> Mock(dark, Modifier.fillMaxWidth())
            ThemeMode.Black -> Mock(black, Modifier.fillMaxWidth())
        }
    }
}

/** خيار بمعاينة مصغّرة وعلامة اختيار */
@Composable
private fun Swatch(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit, preview: @Composable () -> Unit) {
    val c = Theme.c
    Column(modifier.clip(RoundedCornerShape(16.dp)).pressable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(if (on) 2.dp else 1.dp, if (on) c.primary else c.stroke, RoundedCornerShape(14.dp)),
        ) {
            preview()
            if (on) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
                Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = Theme.t.label, color = if (on) c.primary else c.textDim)
    }
}

/** معاينة شكل القائمة: قائمة جانبية فوق الصفحة، أو صفحة عناصر */
@Composable
private fun MenuMock(drawer: Boolean) {
    val c = Theme.c
    val tints = listOf(c.primary, c.success, c.violet, c.warning, c.accent, c.danger)
    val bar = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp))
    Box(Modifier.fillMaxSize().background(c.bg)) {
        if (drawer) {
            Column(Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(bar.background(c.surface))
                Box(Modifier.fillMaxWidth(0.7f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(c.surfaceHigh))
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
            Column(
                Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(0.56f).background(c.surface).padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(bar.background(Brush.linearGradient(Brand.Gradient)))
                tints.take(4).forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(t.copy(alpha = 0.6f)))
                        Spacer(Modifier.width(3.dp))
                        Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.textFaint.copy(alpha = 0.4f)))
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(bar.background(Brush.linearGradient(Brand.Gradient)))
                tints.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { t ->
                            Box(
                                Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(5.dp)).background(t.copy(alpha = 0.22f))
                                    .border(1.dp, t.copy(alpha = 0.3f), RoundedCornerShape(5.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Mock(p: com.madixnexus.desktop.ui.theme.Palette, modifier: Modifier) {
    Column(modifier.height(78.dp).background(p.bg).padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(6.dp)).background(Brush.linearGradient(Brand.Gradient)))
        Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(4.dp)).background(p.surface))
        Box(Modifier.fillMaxWidth(0.6f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(p.surfaceHigh))
    }
}

@Composable
private fun EnrollSheet(onDismiss: () -> Unit, onSubmit: (String, (String) -> Unit) -> Unit) {
    var pass by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Sheet("تفعيل Windows Hello", onDismiss) {
        Field(pass, { pass = it; error = null }, "كلمة المرور", icon = Lucide.KeyRound, password = true, ltr = true, error = error, imeAction = ImeAction.Done, onDone = {
            if (pass.isNotBlank() && !busy) { busy = true; onSubmit(pass) { busy = false; error = it } }
        })
        Spacer(Modifier.height(16.dp))
        Button("تفعيل", {
            if (pass.isBlank()) { error = "أدخل كلمة المرور."; return@Button }
            busy = true
            onSubmit(pass) { busy = false; error = it }
        }, Modifier.fillMaxWidth(), icon = Lucide.Fingerprint, loading = busy)
    }
}
