package com.madixnexus.desktop.ui.notify

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.os.Startup
import com.madixnexus.desktop.core.push.PushPrefs
import com.madixnexus.desktop.core.push.PushState
import com.madixnexus.desktop.core.push.canPush
import com.madixnexus.desktop.data.body
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.GlassDialog
import com.madixnexus.desktop.ui.components.Hairline
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SettingRow
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Switch
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.TimeField
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.choice
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.settings.Section
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Theme
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** حال الإشعارات بكلمة، في الإعدادات وصفحتها */
internal val PushState.label: String get() = when (this) {
    PushState.Off -> "متوقفة"
    PushState.Denied -> "يمنعها ويندوز"
    PushState.Connecting -> "جارٍ الاتصال"
    PushState.Live -> "متصلة"
    PushState.Slow -> "كل ربع ساعة"
    PushState.Offline -> "بانتظار الاتصال"
}

private fun PushState.tint(c: Palette): Color = when (this) {
    PushState.Off, PushState.Connecting -> c.textDim
    PushState.Denied -> c.danger
    PushState.Live -> c.success
    PushState.Slow -> c.info
    PushState.Offline -> c.warning
}

/** تشغيل الإشعارات، ومعها التشغيل مع ويندوز حتى تصل بعد إعادة تشغيل الجهاز */
@Composable
internal fun rememberPushOn(): () -> Unit {
    val app = LocalApp.current
    return {
        app.scope.launch {
            app.session.setPush { it.copy(on = true, asked = true) }
            app.push.wake()
            withContext(Dispatchers.IO) { Startup.set(true) }
        }
    }
}

private fun icon(group: String): ImageVector = when (group) {
    "outages" -> Lucide.WifiOff
    "power" -> Lucide.BatteryCharging
    "network" -> Lucide.Gauge
    "subs" -> Lucide.Hourglass
    "stock" -> Lucide.PackageMinus
    "bills" -> Lucide.ReceiptText
    "messages" -> Lucide.MessageCircle
    "security" -> Lucide.ShieldAlert
    "system" -> Lucide.Database
    "sales" -> Lucide.ShoppingCart
    else -> Lucide.Bell
}

private fun tint(group: String, c: Palette): Color = when (group) {
    "outages", "security" -> c.danger
    "power", "subs" -> c.warning
    "sales" -> c.success
    "network", "messages" -> c.info
    "stock" -> c.violet
    else -> c.primary
}

private fun clock(minute: Int) = "%02d:%02d".format(Locale.US, minute / 60, minute % 60)
private fun minute(clock: String) = clock.split(':').let { (it[0].toIntOrNull() ?: 0) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }

/** إعدادات الإشعارات على هذا الجهاز */
@Composable
fun NotifyScreen() {
    val app = LocalApp.current
    val c = Theme.c
    val scope = rememberCoroutineScope()
    val run = rememberRunner()
    val s by app.session.state.collectAsState()
    val state by app.push.state.collectAsState()
    val p = s.push
    val turnOn = rememberPushOn()
    val (load, loader) = rememberLoader("push") { app.repo.pushInbox(PushPrefs(), null).groups }
    val groups by load
    var boot by remember { mutableStateOf(false) }
    LaunchedEffect(p.on) { boot = withContext(Dispatchers.IO) { Startup.enabled() } }
    var amount by remember { mutableStateOf(false) }
    // العودة من إعدادات ويندوز: إذن أُعطي أو سُحب
    RefreshOnReturn {
        app.push.wake()
        loader.refresh(silent = true)
    }
    fun set(change: (PushPrefs) -> PushPrefs) {
        app.scope.launch { app.session.setPush(change) }
    }

    Screen("الإشعارات") {
        item(key = "state") {
            Glass(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconOrb(Lucide.BellRing, if (p.on) c.primary else c.textDim, size = 52.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("إشعارات ويندوز", style = Theme.t.heading, color = c.text)
                        Spacer(Modifier.height(6.dp))
                        Tag(state.label, state.tint(c), live = state == PushState.Live)
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(p.on, { on -> if (on) turnOn() else set { it.copy(on = false) } })
                }
            }
        }
        if (state == PushState.Denied) item(key = "denied") {
            Banner(Lucide.BellRing, "إشعارات Madix Nexus ممنوعة في إعدادات ويندوز.", c.danger) {
                Allow { Launch.notifications() }
            }
        }
        if (p.on) item(key = "way") {
            Section("طريقة الوصول") {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Way(Lucide.Zap, "فوري", "لحظة حدوثها", p.instant, Modifier.weight(1f)) { set { it.copy(instant = true) } }
                    Way(Lucide.Clock, "موفّر", "كل ربع ساعة", !p.instant, Modifier.weight(1f)) { set { it.copy(instant = false) } }
                }
            }
        }
        if (p.on) loaded(groups, { loader.refresh() }, skeleton = 1, skeletonHeight = 260.dp) { list ->
            if (list.isEmpty()) item(key = "none") { EmptyState(Lucide.Bell, "لا توجد إشعارات ضمن صلاحياتك") }
            else item(key = "groups") {
                Section("ما يصلك") {
                    list.forEachIndexed { i, g ->
                        val on = g.key !in p.off
                        val sale = g.key == "sales"
                        SettingRow(
                            icon(g.key), g.label, tint = tint(g.key, c), inset = 14.dp,
                            subtitle = if (sale && on) "من ${Fmt.money(p.saleMin, s.network?.currency.orEmpty())}" else null,
                            onClick = if (sale && on) ({ amount = true }) else null,
                            trailing = { Switch(on, { v -> set { it.copy(off = if (v) it.off - g.key else it.off + g.key) } }) },
                        )
                        if (i < list.lastIndex) Hairline(Modifier.padding(horizontal = 14.dp))
                    }
                }
            }
        }
        if (p.on) item(key = "quiet") {
            Section("ساعات الهدوء") {
                SettingRow(
                    Lucide.Moon, "بلا صوت إلا للخطر", tint = c.violet, inset = 14.dp,
                    trailing = { Switch(p.quiet, { v -> set { it.copy(quiet = v) } }) },
                )
                AnimatedVisibility(p.quiet) {
                    Column {
                        Hairline(Modifier.padding(horizontal = 14.dp))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("من", style = Theme.t.label, color = c.textDim)
                            Spacer(Modifier.width(8.dp))
                            TimeField(clock(p.quietFrom), { v -> set { it.copy(quietFrom = minute(v)) } })
                            Spacer(Modifier.weight(1f))
                            Text("إلى", style = Theme.t.label, color = c.textDim)
                            Spacer(Modifier.width(8.dp))
                            TimeField(clock(p.quietTo), { v -> set { it.copy(quietTo = minute(v)) } })
                        }
                    }
                }
            }
        }
        if (p.on) item(key = "device") {
            Section("الجهاز") {
                if (Startup.available) {
                    SettingRow(
                        Lucide.Rocket, "التشغيل مع ويندوز", tint = c.info, inset = 14.dp,
                        trailing = {
                            Switch(boot, { on ->
                                scope.launch { boot = withContext(Dispatchers.IO) { Startup.set(on); Startup.enabled() } }
                            })
                        },
                    )
                    Hairline(Modifier.padding(horizontal = 14.dp))
                }
                SettingRow(Lucide.Volume2, "الأصوات والظهور", tint = c.accent, inset = 14.dp, onClick = { Launch.notifications() })
            }
        }
        if (p.on) item(key = "test") {
            Button("إشعار تجريبي", {
                run.run("test", success = "أُرسل إلى جهازك", onDone = {
                    // الخط المفتوح يوقظ الجهاز وحده؛ وغيره يفحص الآن
                    if (state != PushState.Live) app.scope.launch { val _ = runCatching { app.push.check() } }
                }) { app.repo.pushTest() }
            }, Modifier.fillMaxWidth(), icon = Lucide.Send, tone = Tone.Neutral, loading = run.isBusy("test"), enabled = state != PushState.Denied)
        }
    }

    if (amount) SaleSheet(p.saleMin, s.network?.currency.orEmpty(), { amount = false }) { v ->
        amount = false
        scope.launch { app.session.setPush { it.copy(saleMin = v) } }
    }
}

/** زر صغير يفتح ما يمنعه ويندوز */
@Composable
private fun Allow(onClick: () -> Unit) = Button("السماح", onClick, Modifier.widthIn(min = 84.dp), height = 40.dp)

/** خيار بأيقونته واسمه وما يعنيه بكلمتين */
@Composable
private fun Way(icon: ImageVector, title: String, detail: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Column(
        modifier.choice(on, shape = RoundedCornerShape(18.dp)).pressable(onClick = onClick).padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconOrb(icon, if (on) c.primary else c.textDim, size = 40.dp)
        Spacer(Modifier.height(10.dp))
        Text(title, style = Theme.t.bodyStrong, color = c.text)
        Text(detail, style = Theme.t.caption, color = c.textDim, textAlign = TextAlign.Center)
    }
}

/** أقل بيعة يُبلَّغ بها: مبالغ جاهزة أو مبلغ يكتبه */
@Composable
private fun SaleSheet(value: Int, currency: String, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by remember { mutableStateOf(value.toString()) }
    val amount = Fmt.toDouble(text)?.toInt()?.takeIf { it > 0 }
    Sheet("المبيعات الكبيرة", onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(100, 200, 500, 1000).forEach { v ->
                val on = amount == v
                Text(
                    Fmt.money(v, currency), style = Theme.t.label, color = if (on) Theme.c.primary else Theme.c.text, textAlign = TextAlign.Center, maxLines = 1,
                    modifier = Modifier.weight(1f).choice(on).pressable { text = v.toString() }.padding(vertical = 12.dp),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Field(
            text, { v -> text = v.filter { it.isDigit() }.take(7) }, "أقل مبلغ", icon = Lucide.Banknote, keyboard = KeyboardType.Number, ltr = true, imeAction = ImeAction.Done,
            onDone = { amount?.let(onSave) },
        )
        Spacer(Modifier.height(18.dp))
        Button("حفظ", { amount?.let(onSave) }, Modifier.fillMaxWidth(), icon = Lucide.Check, enabled = amount != null)
    }
}

/** دعوة واحدة لتشغيل الإشعارات بعد أول دخول إلى خادم يدعمها */
@Composable
internal fun PushInvite() {
    val app = LocalApp.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val due = s.canPush && !s.push.asked && !s.push.on && !app.opening.playing
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(due) {
        // بعد أن تستقر الصفحة، ولا تعترض من جاء إلى صفحة بعينها
        if (due) {
            delay(1_400)
            open = true
        }
    }
    if (!open) return
    val turnOn = rememberPushOn()
    fun close() {
        open = false
        app.scope.launch { app.session.setPush { it.copy(asked = true) } }
    }
    GlassDialog(::close, width = 400.dp) {
        IconOrb(Lucide.BellRing, c.primary, size = 72.dp)
        Spacer(Modifier.height(16.dp))
        Text("إشعارات شبكتك", style = Theme.t.title, color = c.text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text("تصلك لحظة حدوثها ولو كان التطبيق مغلقاً", style = Theme.t.body, color = c.textDim, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        val kinds = listOf(
            Triple(Lucide.WifiOff, "انقطاع جهاز وعودته", c.danger),
            Triple(Lucide.BatteryCharging, "البطاريات والطاقة", c.warning),
            Triple(Lucide.ShoppingCart, "المبيعات والاشتراكات", c.success),
        )
        kinds.forEach { (icon, text, tint) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconOrb(icon, tint, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Text(text, style = Theme.t.bodyStrong, color = c.text)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("لاحقاً", ::close, Modifier.weight(1f), tone = Tone.Neutral)
            Button("تفعيل", {
                open = false
                turnOn()
            }, Modifier.weight(1f), icon = Lucide.BellRing)
        }
    }
}
