package com.madixnexus.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.BuildConfig
import com.madixnexus.android.core.Biometric
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.core.push.canPush
import com.madixnexus.android.core.store.MenuStyle
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SettingRow
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Switch
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.frost
import com.madixnexus.android.ui.components.gleam
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.AboutR
import com.madixnexus.android.ui.nav.AccountR
import com.madixnexus.android.ui.nav.DesignsR
import com.madixnexus.android.ui.nav.NetworksR
import com.madixnexus.android.ui.nav.NotifyR
import com.madixnexus.android.ui.nav.PasskeysR
import com.madixnexus.android.ui.nav.SecurityR
import com.madixnexus.android.ui.nav.WidgetsR
import com.madixnexus.android.ui.notify.label
import com.madixnexus.android.ui.screens.admin.Avatar
import com.madixnexus.android.ui.shell.QuickSheet
import com.madixnexus.android.ui.shell.quickActions
import com.madixnexus.android.ui.shell.tabsFor
import com.madixnexus.android.ui.theme.Design
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Rich
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.dayDesign
import com.madixnexus.android.ui.theme.isDark
import com.madixnexus.android.ui.theme.nightDesign
import kotlinx.coroutines.flow.map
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
    var arranging by rememberSaveable { mutableStateOf(false) }
    var disable by remember { mutableStateOf(false) }
    var logout by remember { mutableStateOf(false) }
    val bioAvailable = remember { Biometric.available(context) }
    val systemDark = isSystemInDarkTheme()

    Screen("الإعدادات") {
        item(key = "me") {
            Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate(AccountR) }, padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.user?.name ?: "M", size = 52.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.user?.name ?: "", style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Fmt.ltr("@${s.user?.username ?: ""}"), style = Theme.t.caption, color = c.textDim)
                    }
                    Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
                }
            }
        }
        item(key = "theme") {
            Section("المظهر") {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeMode.Light to "فاتح", ThemeMode.Dark to "داكن", ThemeMode.Black to "أسود", ThemeMode.System to "تلقائي").forEach { (mode, label) ->
                        ThemeSwatch(mode, label, s.theme == mode, s.dayDesign, s.nightDesign, Modifier.weight(1f)) { app.looks.mode(mode, mode.isDark(systemDark)) }
                    }
                }
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingRow(Lucide.SwatchBook, "مكتبة التصاميم", subtitle = listOf(s.dayDesign.name, s.nightDesign.name).distinct().dots(), tint = c.accent, inset = 14.dp, onClick = { nav.navigate(DesignsR) })
            }
        }
        item(key = "menu") {
            Section("القائمة") {
                if (tabsFor(s).size > 1) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(MenuStyle.Drawer to "قائمة جانبية", MenuStyle.Grid to "عناصر").forEach { (style, label) ->
                            Swatch(label, s.menu == style, Modifier.weight(1f), { scope.launch { app.session.setMenu(style) } }) {
                                MenuMock(drawer = style == MenuStyle.Drawer)
                            }
                        }
                    }
                    Hairline(Modifier.padding(horizontal = 14.dp))
                    if (s.menu == MenuStyle.Drawer) {
                        SettingRow(
                            Lucide.Menu, "زر القائمة أعلى الشاشة", tint = c.primary, inset = 14.dp,
                            trailing = { Switch(s.menuButton, { on -> scope.launch { app.session.setMenuButton(on) } }) },
                        )
                        Hairline(Modifier.padding(horizontal = 14.dp))
                    }
                }
                SettingRow(
                    Lucide.Zap, "تخصيص الاختصارات", subtitle = quickActions(s, c).map { it.label }.dots(), tint = c.warning, inset = 14.dp,
                    onClick = { arranging = true },
                )
            }
        }
        if (s.canPush || s.has("widget")) item(key = "phone") {
            Section("الهاتف") {
                if (s.canPush) {
                    val push by app.push.state.collectAsState()
                    SettingRow(Lucide.BellRing, "الإشعارات", subtitle = push.label, tint = c.warning, inset = 14.dp, onClick = { nav.navigate(NotifyR) })
                }
                if (s.canPush && s.has("widget")) Hairline(Modifier.padding(horizontal = 14.dp))
                if (s.has("widget")) SettingRow(Lucide.LayoutGrid, "بطاقات الشاشة الرئيسية", tint = c.info, inset = 14.dp, onClick = { nav.navigate(WidgetsR) })
            }
        }
        item(key = "security") {
            Section("الأمان") {
                SettingRow(
                    Lucide.Fingerprint, "الدخول بالبصمة", inset = 14.dp,
                    subtitle = if (!bioAvailable) "غير متاحة على هذا الجهاز" else if (s.bio != null) "مفعّلة" else null,
                    tint = c.accent,
                    trailing = {
                        Switch(s.bio != null, { on -> if (on) enroll = true else disable = true }, enabled = bioAvailable && s.has("biometric"))
                    },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                if (s.has("passkeys")) {
                    SettingRow(Lucide.KeyRound, "الدخول بدون كلمة مرور", tint = c.success, inset = 14.dp, onClick = { nav.navigate(PasskeysR) })
                    Hairline(Modifier.padding(horizontal = 14.dp))
                }
                SettingRow(Lucide.MonitorSmartphone, "الأجهزة والجلسات", tint = c.primary, inset = 14.dp, onClick = { nav.navigate(SecurityR) })
            }
        }
        item(key = "network") {
            Section("الشبكة") {
                if (s.has("networks")) {
                    SettingRow(Lucide.Network, "تبديل الشبكة", subtitle = s.network?.name, tint = c.violet, inset = 14.dp, onClick = { nav.navigate(NetworksR) })
                    Hairline(Modifier.padding(horizontal = 14.dp))
                }
                SettingRow(Lucide.Globe, "الخادم", subtitle = s.server.substringAfter("://"), tint = c.info, inset = 14.dp, trailing = null)
            }
        }
        item(key = "about") {
            Section(null) {
                SettingRow(Lucide.Info, "حول التطبيق", subtitle = "الإصدار ${Fmt.ltr(BuildConfig.VERSION_NAME)}", tint = c.textDim, inset = 14.dp, onClick = { nav.navigate(AboutR) })
            }
        }
        item(key = "logout") {
            Button("تسجيل الخروج", { logout = true }, Modifier.fillMaxWidth(), icon = Lucide.LogOut, tone = Tone.Danger)
        }
    }

    if (enroll) PasswordSheet("تفعيل البصمة", onDismiss = { enroll = false }) { pass, done ->
        scope.launch {
            app.auth.enrollBiometric(pass)
                .onSuccess { enroll = false; notice.show("تم تفعيل الدخول بالبصمة.") }
                .onFailure { done(it.friendly()) }
        }
    }
    if (arranging) QuickSheet { arranging = false }
    if (disable) Confirm("إيقاف الدخول بالبصمة؟", confirm = "إيقاف", danger = true, onDismiss = { disable = false }) {
        disable = false
        scope.launch { app.auth.disableBiometric(); notice.show("تم إيقاف الدخول بالبصمة.") }
    }
    if (logout) LogoutConfirm { logout = false }
}

/** تأكيد الخروج، من الإعدادات ومن القائمة الجانبية */
@Composable
internal fun LogoutConfirm(onDismiss: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val unsent = app.field.state.collectAsState().value.visits.size
    Confirm(
        "تسجيل الخروج؟", if (unsent > 0) "زيارات ميدانية لم تُرسل بعد: ${Fmt.int(unsent)}. تبقى على هذا الجهاز وتُرسل حين تدخل بالحساب نفسه." else null,
        confirm = "خروج", danger = true, icon = Lucide.LogOut, onDismiss = onDismiss,
    ) {
        // الخروج يُكمل ولو أُغلقت الصفحة التي طُلب منها
        app.scope.launch { app.auth.logout(); app.lock.reset() }
        onDismiss()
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
private fun ThemeSwatch(mode: ThemeMode, label: String, on: Boolean, day: Design, night: Design, modifier: Modifier, onClick: () -> Unit) {
    Swatch(label, on, modifier, onClick) {
        when (mode) {
            ThemeMode.System -> Row(Modifier.fillMaxWidth()) {
                Mock(day.light, Modifier.weight(1f), day.board?.hero)
                Mock(night.dark, Modifier.weight(1f), night.board?.hero)
            }
            ThemeMode.Light -> Mock(day.light, Modifier.fillMaxWidth(), day.board?.hero)
            ThemeMode.Dark -> Mock(night.dark, Modifier.fillMaxWidth(), night.board?.hero)
            ThemeMode.Black -> Mock(night.black, Modifier.fillMaxWidth(), night.board?.hero)
        }
    }
}

/** خيار بمعاينة مصغّرة وعلامة اختيار */
@Composable
internal fun Swatch(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit, preview: @Composable () -> Unit) {
    val c = Theme.c
    Column(modifier.clip(RoundedCornerShape(16.dp)).pressable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(if (on) 2.dp else 1.dp, if (on) c.primary else c.stroke, RoundedCornerShape(14.dp)),
        ) {
            preview()
            // العلامة بلون بطاقة المعاينة الملوّنة، فتفصلها عنها حلقة بيضاء
            val ring = if (Theme.design.board?.hero != null) Modifier.border(1.5.dp, Color.White, CircleShape) else Modifier
            if (on) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp).gleam(CircleShape, glow = 0.dp).then(ring), contentAlignment = Alignment.Center) {
                Icon(Lucide.Check, null, tint = c.skin.ink, modifier = Modifier.size(12.dp))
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
    val tints = listOf(c.primary, c.success, c.violet, c.warning, c.accent, c.danger).map(c::mark)
    Box(Modifier.fillMaxSize()) {
        if (drawer) {
            Mock(c, Modifier.fillMaxSize(), Theme.design.board?.hero)
            Column(
                Modifier.align(Alignment.CenterStart).padding(5.dp).fillMaxHeight().fillMaxWidth(0.6f).frost(RoundedCornerShape(9.dp)).padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.fillMaxWidth().height(12.dp).gleam(RoundedCornerShape(5.dp), glow = 0.dp))
                tints.take(4).forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(t, RoundedCornerShape(3.dp)))
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.weight(1f).height(4.dp).background(c.textFaint.copy(alpha = 0.4f), CircleShape))
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().background(ground(c)).padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.fillMaxWidth(0.5f).height(7.dp).background(c.textFaint.copy(alpha = 0.55f), CircleShape))
                tints.chunked(3).forEach { row ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { t ->
                            Box(Modifier.weight(1f).fillMaxHeight().mockPane(c, 7.dp), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(12.dp).background(t, RoundedCornerShape(4.dp)))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ground(p: Palette) = Brush.verticalGradient(listOf(p.bg, p.bgDeep))

private fun Modifier.mockPane(p: Palette, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return background(p.glass, shape).border(1.dp, if (p.dark) p.stroke else Color.White.copy(alpha = 0.75f), shape)
}

/** الصفحة مصغّرة بألوان [p]: لوح كبير وبلاطتان وشريط أسفل فيه زر +. و[hero] اللوح الملوّن في التصاميم التي لها واحد */
@Composable
internal fun Mock(p: Palette, modifier: Modifier, hero: Rich? = null) {
    Column(modifier.fillMaxHeight().background(ground(p)).padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        val top = if (hero == null) Modifier.mockPane(p, 8.dp) else Modifier.background(Brush.verticalGradient(hero.ramp), RoundedCornerShape(8.dp))
        val ink = hero?.palette ?: p
        Column(Modifier.fillMaxWidth().weight(1f).then(top).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.fillMaxWidth(0.45f).height(4.dp).background(ink.textFaint.copy(alpha = 0.5f), CircleShape))
            Box(Modifier.fillMaxWidth(0.7f).height(7.dp).background(ink.primary, CircleShape))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(2) { Box(Modifier.weight(1f).height(15.dp).mockPane(p, 6.dp)) }
        }
        Box(Modifier.fillMaxWidth().height(13.dp), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(9.dp).mockPane(p, 5.dp))
            Box(Modifier.size(9.dp).background(p.action, CircleShape))
        }
    }
}

/** كلمة المرور قبل تفعيل دخول جديد إلى الحساب */
@Composable
internal fun PasswordSheet(title: String, onDismiss: () -> Unit, onSubmit: (String, (String) -> Unit) -> Unit) {
    var pass by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Sheet(title, onDismiss) {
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
