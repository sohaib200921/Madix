package com.madixnexus.android.ui.screens.assistant

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.bool
import com.madixnexus.android.core.long
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.data.AiAction
import com.madixnexus.android.data.AiField
import com.madixnexus.android.data.AiOption
import com.madixnexus.android.data.AssistantInfo
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberCopy
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.routeFor
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.ops.smsTokens
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.math.abs
import kotlin.math.min

// ---------------------------------------------------------------------
// المحادثة: تبقى أثناء عمل التطبيق، ولكل حساب وشبكة محادثته
// ---------------------------------------------------------------------

internal enum class ActionStatus { Pending, Done, Failed, Cancelled }

/** إجراء جهّزه المساعد مع قيم نافذته وحالته بعد التأكيد */
@Stable
internal class ActionUi(val a: AiAction) {
    var status by mutableStateOf(ActionStatus.Pending)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var message by mutableStateOf<String?>(null)
    var url by mutableStateOf<String?>(null)
    var rows by mutableStateOf<List<JsonObject>>(emptyList())
    val values = mutableStateMapOf<String, Any?>()

    init {
        a.fields.forEach { f -> values[f.name] = initial(f) }
    }

    /** القيم كما ينتظرها الخادم */
    fun payload(): Map<String, Any?> = a.fields.associate { f ->
        val v = values[f.name]
        f.name to when (f.type) {
            "checkbox" -> if (v == true) 1 else 0
            "multi" -> (v as? List<*>).orEmpty()
            "select" -> v ?: ""
            else -> (v as? String).orEmpty().trim()
        }
    }

    fun text(f: AiField): String = values[f.name] as? String ?: ""

    /** صلاحية الحقول قبل التأكيد: المطلوب ممتلئ والأرقام ضمن حدودها */
    val valid: Boolean
        get() = a.fields.all { f ->
            when (f.type) {
                "checkbox", "multi" -> true
                "select" -> !f.required || values[f.name] != null
                "number" -> numberError(f, text(f)) == null && (!f.required || text(f).isNotBlank())
                else -> !f.required || text(f).isNotBlank()
            }
        }

    private fun initial(f: AiField): Any? {
        val v = f.value
        return when (f.type) {
            "select" -> f.options.firstOrNull { it.v.content == (v as? JsonPrimitive)?.content }?.v ?: f.options.firstOrNull()?.v
            "multi" -> (v as? JsonArray)?.mapNotNull { x -> f.options.firstOrNull { it.v.content == (x as? JsonPrimitive)?.content }?.v }.orEmpty()
            "checkbox" -> (v as? JsonPrimitive)?.let { it.booleanOrNull ?: (it.longOrNull?.let { n -> n != 0L }) } ?: false
            else -> (v as? JsonPrimitive)?.content.orEmpty()
        }
    }
}

internal sealed interface ChatItem {
    val id: Long
}

internal class UserMsg(override val id: Long, val text: String) : ChatItem
internal class BotMsg(override val id: Long, val text: String, val actions: List<ActionUi>) : ChatItem
internal class Thinking(override val id: Long) : ChatItem
internal class FailedMsg(override val id: Long, val text: String, val question: String) : ChatItem

@Stable
internal class ChatState {
    val items = mutableStateListOf<ChatItem>()
    val history = mutableListOf<Pair<String, String>>()
    var used by mutableStateOf<Int?>(null)
    var limit by mutableStateOf<Int?>(null)
    var busy by mutableStateOf(false)
    private var seq = 0L

    fun id(): Long = ++seq

    fun clear() {
        items.clear()
        history.clear()
    }
}

private object ChatStore {
    private var key: String? = null
    private var state: ChatState? = null

    fun get(key: String): ChatState {
        val current = state
        if (current != null && this.key == key) return current
        this.key = key
        return ChatState().also { state = it }
    }
}

/** أرقام لاتينية من أي مدخل (العربية والفارسية) */
private fun latinNumber(raw: String): String = buildString {
    raw.forEach { ch ->
        when (ch) {
            in '٠'..'٩' -> append('0' + (ch - '٠'))
            in '۰'..'۹' -> append('0' + (ch - '۰'))
            '٫', ',' -> append('.')
            else -> if (ch.isDigit() || ch == '.' || ch == '-') append(ch)
        }
    }
}

private fun plain(d: Double): String = if (d == d.toLong().toDouble()) d.toLong().toString() else d.toString()

private fun integerOnly(f: AiField): Boolean = (f.step as? JsonPrimitive)?.content.let { it == null || it == "1" }

/** خطأ قيمة رقمية: صيغة أو حدود */
private fun numberError(f: AiField, raw: String): String? {
    if (raw.isBlank()) return null
    val d = raw.toDoubleOrNull() ?: return "رقم غير صالح"
    if (integerOnly(f) && d != d.toLong().toDouble()) return "رقم صحيح فقط"
    val lo = f.min
    val hi = f.max
    return when {
        lo != null && hi != null && (d < lo || d > hi) -> "بين ${plain(lo)} و${plain(hi)}"
        lo != null && d < lo -> "الحد الأدنى ${plain(lo)}"
        hi != null && d > hi -> "الحد الأعلى ${plain(hi)}"
        else -> null
    }
}

private fun cell(e: JsonElement?): String = when (e) {
    null -> ""
    is JsonPrimitive -> e.content
    else -> e.toString()
}

// ---------------------------------------------------------------------
// الشاشة
// ---------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val copy = rememberCopy()
    val s by app.session.state.collectAsState()
    val chat = remember(s.tenant, s.user?.id) { ChatStore.get("${s.tenant}:${s.user?.id ?: 0}") }
    val (state, loader) = rememberLoader("assistant") { app.repo.assistantInfo() }
    val load by state
    val list = rememberLazyListState()
    var input by rememberSaveable { mutableStateOf("") }
    var sheet by remember { mutableStateOf<ActionUi?>(null) }
    val info = load.data
    val ready = info?.visible == true && info.state == "ok"

    LaunchedEffect(info) {
        if (info != null) {
            chat.used = info.used
            chat.limit = info.limit
        }
    }
    // آخر الرسائل ظاهرة دائماً: عند وصول رد أو ظهور لوحة المفاتيح
    val ime = WindowInsets.isImeVisible
    LaunchedEffect(chat.items.size, ime) {
        if (chat.items.isEmpty()) return@LaunchedEffect
        delay(60)
        val n = list.layoutInfo.totalItemsCount
        if (n > 0) list.animateScrollToItem(n - 1)
    }

    fun ask(text: String) {
        val t = text.trim()
        if (t.isEmpty() || chat.busy || !ready) return
        chat.busy = true
        chat.items.add(UserMsg(chat.id(), t))
        chat.history.add("user" to t)
        val thinking = Thinking(chat.id())
        chat.items.add(thinking)
        input = ""
        // نطاق التطبيق: يكتمل الرد ولو غادر المستخدم الشاشة، ويجده عند عودته
        app.scope.launch {
            try {
                val r = app.repo.assistantAsk(chat.history.takeLast(12).map { (role, content) -> mapOf("role" to role, "content" to content) })
                chat.items.remove(thinking)
                chat.items.add(BotMsg(chat.id(), r.text, r.actions.map { ActionUi(it) }))
                chat.history.add("assistant" to r.text)
                r.used?.let { chat.used = it }
                r.limit?.let { chat.limit = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                chat.items.remove(thinking)
                if (chat.history.lastOrNull()?.first == "user") chat.history.removeAt(chat.history.lastIndex)
                chat.items.add(FailedMsg(chat.id(), e.friendly(), t))
                (e as? ApiException)?.body?.let { b ->
                    b.long("used")?.let { chat.used = it.toInt() }
                    b.long("limit")?.let { chat.limit = it.toInt() }
                }
            } finally {
                chat.busy = false
            }
        }
    }

    fun retry(m: FailedMsg) {
        val i = chat.items.indexOf(m)
        if (i > 0 && (chat.items[i - 1] as? UserMsg)?.text == m.question) chat.items.removeAt(i - 1)
        chat.items.remove(m)
        ask(m.question)
    }

    fun confirm(ui: ActionUi) {
        if (ui.busy || ui.status != ActionStatus.Pending) return
        ui.busy = true
        ui.error = null
        app.scope.launch {
            try {
                val r = app.repo.assistantConfirm(ui.a.id, ui.payload())
                ui.message = r.message
                ui.url = r.url
                ui.rows = r.rows
                ui.status = ActionStatus.Done
                app.changed()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                ui.error = e.friendly()
                if ((e as? ApiException)?.body?.bool("retry") != true) {
                    ui.message = e.friendly()
                    ui.status = ActionStatus.Failed
                }
            } finally {
                ui.busy = false
            }
        }
    }

    fun go(url: String?) {
        val route = url?.let(::routeFor) ?: return
        sheet = null
        nav.navigate(route)
    }

    Screen(
        "المساعد الذكي",
        state = list,
        refreshing = false,
        actions = {
            val used = chat.used
            val limit = chat.limit
            if (used != null && limit != null && limit > 0) UsagePill(used, limit)
            if (chat.items.isNotEmpty() && !chat.busy) RoundIcon(Lucide.RotateCcw, { chat.clear() })
        },
        bottomPadding = 104.dp,
        bottomBar = if (info?.visible == true) ({
            Composer(input, { input = it.take(2000) }, enabled = ready, busy = chat.busy) { ask(input) }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 2, skeletonHeight = 160.dp) { d ->
            if (!d.visible) {
                item(key = "off") { EmptyState(Lucide.Sparkles, d.stateLabel.ifBlank { "غير متاح" }) }
                return@loaded
            }
            if (chat.items.isEmpty()) {
                item(key = "hero") { Hero(d, s.user?.name.orEmpty()) { ask(it) } }
                return@loaded
            }
            items(chat.items, key = { it.id }) { m ->
                when (m) {
                    is UserMsg -> UserBubble(m.text)
                    is BotMsg -> BotMessage(m, onCopy = { copy(m.text) }, onOpen = { sheet = it }, onGo = ::go)
                    is Thinking -> BotRow { Bubble { Dots() } }
                    is FailedMsg -> BotRow(tint = c.danger) {
                        Bubble(tint = c.danger) {
                            Text(m.text, style = Theme.t.body, color = c.text)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier.clip(RoundedCornerShape(10.dp)).pressable(haptic = false) { retry(m) }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Lucide.RotateCcw, null, tint = c.primary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إعادة المحاولة", style = Theme.t.label, color = c.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    sheet?.let { ui ->
        ActionSheet(
            ui, onDismiss = { sheet = null },
            onConfirm = { confirm(ui) },
            onCancel = {
                ui.status = ActionStatus.Cancelled
                sheet = null
            },
            onGo = ::go,
        )
    }
}

// ---------------------------------------------------------------------
// الأجزاء
// ---------------------------------------------------------------------

/** استهلاك الشهر: مقياس صغير ورقم */
@Composable
private fun UsagePill(used: Int, limit: Int) {
    val c = Theme.c
    val f = (used.toFloat() / limit).coerceIn(0f, 1f)
    val tint = when {
        f >= 0.9f -> c.danger
        f >= 0.7f -> c.warning
        else -> c.primary
    }
    Row(
        Modifier.height(34.dp).clip(CircleShape).background(c.surfaceHigh).border(1.dp, c.stroke, CircleShape).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Meter(f, Modifier.width(34.dp), color = tint, height = 5.dp)
        Spacer(Modifier.width(8.dp))
        Text(Fmt.ltr("$used / $limit"), style = Theme.t.label, color = c.textDim, maxLines = 1)
    }
}

/** البداية: شعار متوهّج وتحية وأسئلة مقترحة */
@Composable
private fun Hero(info: AssistantInfo, name: String, onAsk: (String) -> Unit) {
    val c = Theme.c
    val ready = info.state == "ok"
    Column(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(150.dp).background(Brush.radialGradient(listOf(c.primary.copy(alpha = 0.30f), c.accent.copy(alpha = 0.10f), Color.Transparent))))
            Box(Modifier.size(84.dp).clip(CircleShape).background(c.brandBrush), contentAlignment = Alignment.Center) {
                Icon(Lucide.Sparkles, null, tint = Color.White, modifier = Modifier.size(38.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        val first = name.trim().substringBefore(' ')
        Text(if (first.isNotEmpty()) "أهلاً $first" else "المساعد الذكي", style = Theme.t.title, color = c.text, textAlign = TextAlign.Center)
        if (!ready) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.clip(CircleShape).background(c.warning.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.CircleAlert, null, tint = c.warning, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(info.stateLabel, style = Theme.t.label, color = c.warning)
            }
        }
        if (ready && info.samples.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            info.samples.forEach { q ->
                Glass(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = { onAsk(q) }, shape = RoundedCornerShape(18.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.Sparkles, null, tint = c.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(q, style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
                        Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun UserBubble(text: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(
            Modifier
                .padding(start = 48.dp)
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 6.dp, bottomStart = 20.dp))
                .background(Theme.c.brandBrush)
                .padding(horizontal = 16.dp, vertical = 11.dp),
        ) {
            Text(text, style = Theme.t.body.copy(textDirection = TextDirection.Content), color = Color.White)
        }
    }
}

/** سطر المساعد: شارته ثم المحتوى */
@Composable
private fun BotRow(tint: Color = Theme.c.primary, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(end = 28.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.padding(top = 2.dp).size(30.dp).clip(CircleShape).background(if (tint == Theme.c.primary) Theme.c.brandBrush else SolidColor(tint.copy(alpha = 0.18f))),
            contentAlignment = Alignment.Center,
        ) { Icon(Lucide.Sparkles, null, tint = if (tint == Theme.c.primary) Color.White else tint, modifier = Modifier.size(15.dp)) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun Bubble(tint: Color? = null, content: @Composable () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    Column(
        Modifier
            .clip(shape)
            .background(c.surface)
            .then(if (tint != null) Modifier.background(tint.copy(alpha = 0.08f)) else Modifier)
            .border(1.dp, tint?.copy(alpha = 0.3f) ?: c.stroke, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) { content() }
}

@Composable
private fun BotMessage(m: BotMsg, onCopy: () -> Unit, onOpen: (ActionUi) -> Unit, onGo: (String?) -> Unit) {
    val c = Theme.c
    BotRow {
        if (m.text.isNotBlank()) {
            Bubble {
                SelectionContainer {
                    Text(m.text, style = Theme.t.body.copy(textDirection = TextDirection.Content, lineHeight = Theme.t.body.lineHeight * 1.12f), color = c.text)
                }
            }
        }
        m.actions.forEach { ui ->
            Spacer(Modifier.height(10.dp))
            ActionCard(ui, { onOpen(ui) }, onGo)
        }
        if (m.text.isNotBlank()) {
            Box(Modifier.padding(top = 4.dp).size(30.dp).clip(CircleShape).pressable(haptic = false, onClick = onCopy), contentAlignment = Alignment.Center) {
                Icon(Lucide.Copy, "نسخ", tint = c.textFaint, modifier = Modifier.size(15.dp))
            }
        }
    }
}

/** ثلاث نقاط نابضة أثناء انتظار الرد */
@Composable
private fun Dots() {
    val c = Theme.c
    val t = rememberInfiniteTransition(label = "dots")
    val phase by t.animateFloat(0f, 3f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "phase")
    Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i ->
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        val k = 1f - min(1f, abs(phase - i - 0.5f))
                        alpha = 0.3f + 0.7f * k
                        translationY = -4f * k * density
                    }
                    .clip(CircleShape)
                    .background(c.primary),
            )
        }
    }
}

private fun actionIcon(a: AiAction): ImageVector = when {
    a.type == "sms" -> Lucide.MessageSquare
    a.danger -> Lucide.TriangleAlert
    else -> Lucide.Zap
}

/** بطاقة إجراء داخل المحادثة: ما سيُنفَّذ، وزر المراجعة، ثم النتيجة */
@Composable
private fun ActionCard(ui: ActionUi, onOpen: () -> Unit, onGo: (String?) -> Unit) {
    val c = Theme.c
    val a = ui.a
    val tint = when {
        ui.status == ActionStatus.Done -> c.success
        ui.status == ActionStatus.Failed -> c.danger
        ui.status == ActionStatus.Cancelled -> c.textDim
        a.type == "sms" -> c.success
        a.danger -> c.danger
        else -> c.primary
    }
    Glass(Modifier.fillMaxWidth(), tint = tint, shape = RoundedCornerShape(20.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(actionIcon(a), tint, size = 34.dp, iconSize = 16.dp)
            Spacer(Modifier.width(10.dp))
            Text(a.title, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        if (a.summary.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            if (a.type == "sms") {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceHigh).padding(12.dp),
                ) { Text(smsTokens(a.summary, c.primary), style = Theme.t.body, color = c.text) }
            } else {
                Text(a.summary, style = Theme.t.caption.copy(lineHeight = Theme.t.caption.lineHeight * 1.15f), color = c.textDim)
            }
        }
        Spacer(Modifier.height(12.dp))
        when (ui.status) {
            ActionStatus.Pending -> {
                val url = a.url
                if (url != null) {
                    if (routeFor(url) != null) Button(a.button.ifBlank { "فتح" }, { onGo(url) }, icon = Lucide.Send, height = 42.dp)
                } else {
                    Button("مراجعة", onOpen, icon = Lucide.AppWindow, tone = if (a.danger) Tone.Danger else Tone.Brand, height = 42.dp)
                }
            }
            else -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when (ui.status) {
                            ActionStatus.Done -> Lucide.CircleCheck
                            ActionStatus.Failed -> Lucide.CircleX
                            else -> Lucide.Ban
                        },
                        null, tint = tint, modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (ui.status == ActionStatus.Cancelled) "أُلغي" else ui.message.orEmpty(),
                        style = Theme.t.label, color = tint, modifier = Modifier.weight(1f), maxLines = 3, overflow = TextOverflow.Ellipsis,
                    )
                    val url = ui.url
                    if (ui.status == ActionStatus.Done && (url != null && routeFor(url) != null || ui.rows.isNotEmpty())) {
                        Text(
                            if (ui.rows.isNotEmpty()) "النتيجة" else "فتح", style = Theme.t.label, color = c.primary,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).pressable(haptic = false) { if (ui.rows.isNotEmpty()) onOpen() else onGo(url) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** نافذة الإجراء: ما سيُنفَّذ، الحقول للمراجعة والتعديل، ثم التأكيد والنتيجة */
@Composable
private fun ActionSheet(ui: ActionUi, onDismiss: () -> Unit, onConfirm: () -> Unit, onCancel: () -> Unit, onGo: (String?) -> Unit) {
    val c = Theme.c
    val a = ui.a
    Sheet(a.title, onDismiss) {
        if (ui.status == ActionStatus.Done) {
            Glass(Modifier.fillMaxWidth(), tint = c.success) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconOrb(Lucide.CircleCheck, c.success, size = 40.dp, iconSize = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(ui.message.orEmpty(), style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
                }
            }
            if (ui.rows.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                RowsTable(ui.rows)
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val url = ui.url
                if (url != null && routeFor(url) != null) {
                    Button("فتح", { onGo(url) }, Modifier.weight(1f), icon = Lucide.ExternalLink, tone = Tone.Neutral, height = 50.dp)
                }
                Button("تم", onDismiss, Modifier.weight(1f), icon = Lucide.Check, height = 50.dp)
            }
            return@Sheet
        }
        Glass(Modifier.fillMaxWidth(), tint = if (a.danger) c.warning else c.info, padding = PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(if (a.danger) Lucide.TriangleAlert else Lucide.Info, null, tint = if (a.danger) c.warning else c.info, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("ما سيُنفَّذ", style = Theme.t.label, color = c.textDim)
                    Spacer(Modifier.height(3.dp))
                    Text(a.summary, style = Theme.t.body, color = c.text)
                }
            }
        }
        val editable = ui.status == ActionStatus.Pending && !ui.busy
        a.fields.forEach { f ->
            Spacer(Modifier.height(14.dp))
            FieldInput(f, ui, editable)
        }
        ui.error?.let { e ->
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.danger.copy(alpha = 0.12f)).padding(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(Lucide.CircleAlert, null, tint = c.danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(e, style = Theme.t.body, color = c.text)
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                a.button.ifBlank { "موافق" }, onConfirm, Modifier.weight(1.4f), icon = Lucide.Check,
                tone = if (a.danger) Tone.Danger else Tone.Brand, loading = ui.busy,
                enabled = ui.status == ActionStatus.Pending && ui.valid, height = 50.dp,
            )
            Button("إلغاء", onCancel, Modifier.weight(1f), tone = Tone.Neutral, enabled = !ui.busy, height = 50.dp)
        }
    }
}

/** حقل من حقول الإجراء بحسب نوعه */
@Composable
private fun FieldInput(f: AiField, ui: ActionUi, enabled: Boolean) {
    val c = Theme.c
    when (f.type) {
        "select" -> {
            val selected = f.options.firstOrNull { it.v.content == (ui.values[f.name] as? JsonPrimitive)?.content }
            Picker(f.label, f.options, selected, AiOption::l, { if (enabled) ui.values[f.name] = it.v })
        }
        "multi" -> Column(Modifier.fillMaxWidth()) {
            Text(f.label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
            val chosen = (ui.values[f.name] as? List<*>).orEmpty().filterIsInstance<JsonPrimitive>()
            Chips {
                f.options.forEach { o ->
                    val on = chosen.any { it.content == o.v.content }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) c.primary.copy(alpha = 0.16f) else c.surfaceHigh)
                            .border(1.dp, if (on) c.primary.copy(alpha = 0.55f) else c.stroke, RoundedCornerShape(12.dp))
                            .pressable(enabled = enabled, haptic = false) {
                                ui.values[f.name] = if (on) chosen.filterNot { it.content == o.v.content } else chosen + o.v
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (on) {
                            Icon(Lucide.Check, null, tint = c.primary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(o.l, style = Theme.t.label, color = if (on) c.primary else c.text)
                    }
                }
            }
        }
        "checkbox" -> ToggleRow(f.label, ui.values[f.name] == true, { if (enabled) ui.values[f.name] = it })
        "number" -> {
            val v = ui.text(f)
            Field(
                v, { ui.values[f.name] = latinNumber(it).take(14) }, f.label,
                keyboard = if (integerOnly(f)) KeyboardType.Number else KeyboardType.Decimal, ltr = true,
                error = numberError(f, v), enabled = enabled,
            )
        }
        "textarea" -> Field(
            ui.text(f), { ui.values[f.name] = it.take(2000) }, f.label, ltr = f.mono, singleLine = false, minLines = 4, enabled = enabled,
        )
        else -> if (f.readonly) {
            ReadOnly(f.label, ui.text(f), f.mono)
        } else {
            Field(ui.text(f), { ui.values[f.name] = it.take(255) }, f.label, ltr = f.mono, enabled = enabled)
        }
    }
}

@Composable
private fun ReadOnly(label: String, value: String, mono: Boolean) {
    val c = Theme.c
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh.copy(alpha = 0.6f))
                .border(1.dp, c.stroke, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Lock, null, tint = c.textFaint, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(10.dp))
            Text(value, style = if (mono) Theme.t.mono else Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** نتيجة أمر على جهاز MikroTik: جدول قابل للتمرير أفقياً */
@Composable
private fun RowsTable(rows: List<JsonObject>) {
    val c = Theme.c
    val keys = remember(rows) { rows.flatMap { it.keys }.distinct().take(8) }
    val shown = rows.take(100)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(16.dp)),
        ) {
            Column(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
                Row(Modifier.padding(horizontal = 6.dp)) {
                    keys.forEach { k -> Text(k, style = Theme.t.label, color = c.textDim, maxLines = 1, modifier = Modifier.width(132.dp).padding(horizontal = 6.dp, vertical = 6.dp)) }
                }
                shown.forEachIndexed { i, r ->
                    Row(Modifier.background(if (i % 2 == 0) Color.Transparent else c.stroke.copy(alpha = 0.25f)).padding(horizontal = 6.dp)) {
                        keys.forEach { k ->
                            Text(cell(r[k]), style = Theme.t.mono, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(132.dp).padding(horizontal = 6.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        }
    }
    if (rows.size > shown.size) {
        Text("+${rows.size - shown.size}", style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
    }
}

/** شريط الكتابة: حقل يتمدد حتى خمسة أسطر وزر إرسال */
@Composable
private fun BoxScope.Composer(value: String, onChange: (String) -> Unit, enabled: Boolean, busy: Boolean, onSend: () -> Unit) {
    val c = Theme.c
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val canSend = enabled && !busy && value.isNotBlank()
    Row(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, c.bg.copy(alpha = 0.94f), c.bg)))
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(c.surfaceHigh)
                .border(1.dp, c.stroke, RoundedCornerShape(26.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) Text("سؤالك", style = Theme.t.body, color = c.textFaint, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                enabled = enabled,
                maxLines = 5,
                textStyle = Theme.t.body.copy(color = c.text, textDirection = TextDirection.Content),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = true),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (canSend) c.brandBrush else SolidColor(c.surfaceHigh))
                .border(1.dp, if (canSend) Color.Transparent else c.stroke, CircleShape)
                .pressable(enabled = canSend, onClick = onSend),
            contentAlignment = Alignment.Center,
        ) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(20.dp), color = c.primary, strokeWidth = 2.2.dp)
            } else {
                Icon(
                    Lucide.Send, "إرسال", tint = if (canSend) Color.White else c.textFaint,
                    modifier = Modifier.size(20.dp).graphicsLayer { if (rtl) scaleX = -1f },
                )
            }
        }
    }
}
