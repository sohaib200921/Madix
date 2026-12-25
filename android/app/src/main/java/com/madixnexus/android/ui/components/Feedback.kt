package com.madixnexus.android.ui.components

import android.content.ClipData
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Share
import com.madixnexus.android.data.Info
import com.madixnexus.android.ui.NoConnection
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** هيكل متلألئ أثناء التحميل */
@Composable
fun Skeleton(modifier: Modifier = Modifier, height: Dp = 72.dp, shape: RoundedCornerShape = RoundedCornerShape(20.dp)) {
    val c = Theme.c
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart), label = "x")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .glass(shape, shade = false)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = if (c.dark) 0.10f else 0.55f), Color.Transparent),
                    start = androidx.compose.ui.geometry.Offset(x * 800f, 0f),
                    end = androidx.compose.ui.geometry.Offset(x * 800f + 400f, 200f),
                ),
            ),
    )
}

@Composable
fun SkeletonList(count: Int = 6, height: Dp = 76.dp) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { repeat(count) { Skeleton(height = height) } }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, modifier: Modifier = Modifier, detail: String? = null) {
    val c = Theme.c
    Column(modifier.fillMaxWidth().padding(vertical = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp).glass(CircleShape, Pane.Round), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = Theme.t.heading, color = c.textDim, textAlign = TextAlign.Center)
        if (detail != null) {
            Spacer(Modifier.height(6.dp))
            Text(detail, style = Theme.t.caption, color = c.textFaint, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = errorIcon(message)) {
    val c = Theme.c
    Column(modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconOrb(icon, c.danger, size = 64.dp, shape = CircleShape)
        Spacer(Modifier.height(14.dp))
        Text(Fmt.prose(message), style = Theme.t.bodyStrong, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(16.dp))
        Button("إعادة المحاولة", onRetry, icon = Lucide.RefreshCw, tone = Tone.Neutral, height = 44.dp)
    }
}

/** انقطاع الاتصال بأيقونته، وما رفضه الخادم أو لم يجده بعلامة تنبيه */
private fun errorIcon(message: String): ImageVector = if (message == NoConnection) Lucide.WifiOff else Lucide.CircleAlert

/** تعذّر التحديث والبيانات السابقة ما تزال معروضة */
@Composable
fun StaleBanner(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val c = Theme.c
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .glass(shape, tint = c.danger)
            .clip(shape)
            .pressable(onClick = onRetry)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(errorIcon(message), null, tint = c.danger, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Text(Fmt.prose(message), style = Theme.t.label, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Icon(Lucide.RefreshCw, null, tint = c.danger, modifier = Modifier.size(16.dp))
    }
}

// ---------------------------------------------------------------------
// إشعار عائم أعلى الشاشة مع إمكانية التراجع
// ---------------------------------------------------------------------

enum class NoticeKind { Success, Error, Info, Warning }

data class Notice(
    val text: String, val kind: NoticeKind = NoticeKind.Success, val action: String? = null, val onAction: (() -> Unit)? = null,
    val id: Long = System.nanoTime(), internal val window: Any? = null,
)

@Stable
class NoticeState {
    var current by mutableStateOf<Notice?>(null)
        private set

    /** النوافذ المفتوحة بترتيب فتحها */
    private val windows = mutableStateListOf<Any>()

    fun show(text: String?, kind: NoticeKind = NoticeKind.Success, action: String? = null, onAction: (() -> Unit)? = null) {
        if (text.isNullOrBlank()) return
        current = Notice(Fmt.prose(text), kind, action, onAction, window = windows.lastOrNull())
    }

    fun error(text: String?) = show(text, NoticeKind.Error)
    fun dismiss() { current = null }

    /** ما يُعرض في [window]: ما ظهر وهي أعلى النوافذ. وفي الصفحة (null) الباقي، ومنه ما أُغلقت نافذته */
    internal fun shownIn(window: Any?): Notice? = current?.takeIf { n -> n.window.takeIf { it in windows } === window }

    internal fun opened(window: Any) = windows.add(window)
    internal fun closed(window: Any) = windows.remove(window)
}

val LocalNotice = staticCompositionLocalOf { NoticeState() }

private val NoticeShape = RoundedCornerShape(22.dp)

/** التنبيه أعلى الصفحة؛ وما كان لنافذة مفتوحة يظهر فيها، لأن الصفحة تحتها مموّهة */
@Composable
fun NoticeHost(state: NoticeState) {
    val n = state.current
    LaunchedEffect(n?.id) {
        if (n != null) {
            delay(if (n.action != null) 6000 else 3200)
            if (state.current?.id == n.id) state.dismiss()
        }
    }
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.TopCenter) {
        NoticeSlot(state, null, slideInVertically { -it } + fadeIn(), slideOutVertically { -it } + fadeOut())
    }
}

/** مكان تنبيهات [window]؛ يبقى نصها ظاهراً حتى تكتمل حركة اختفائها */
@Composable
private fun NoticeSlot(state: NoticeState, window: Any?, enter: EnterTransition, exit: ExitTransition, modifier: Modifier = Modifier) {
    val n = state.shownIn(window)
    val last = remember { arrayOfNulls<Notice>(1) }
    if (n != null) last[0] = n
    AnimatedVisibility(n != null, modifier, enter, exit) { last[0]?.let { NoticeCard(it) { state.dismiss() } } }
}

@Composable
private fun NoticeCard(n: Notice, onDismiss: () -> Unit) {
    val c = Theme.c
    val tint = when (n.kind) {
        NoticeKind.Success -> c.success
        NoticeKind.Error -> c.danger
        NoticeKind.Info -> c.info
        NoticeKind.Warning -> c.warning
    }
    Row(
        Modifier
            .fillMaxWidth()
            .dropShadow(NoticeShape) { radius = 28.dp.toPx(); offset = Offset(0f, 12.dp.toPx()); color = Color.Black; alpha = if (c.dark) 0.55f else 0.22f }
            .frost(NoticeShape)
            .clip(NoticeShape)
            .border(1.dp, tint.copy(alpha = 0.35f), NoticeShape)
            .clickable(onClick = onDismiss)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            when (n.kind) {
                NoticeKind.Success -> Lucide.CircleCheck
                NoticeKind.Error -> Lucide.CircleAlert
                NoticeKind.Info -> Lucide.Info
                NoticeKind.Warning -> Lucide.TriangleAlert
            }, null, tint = tint, modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(n.text, style = Theme.t.body, color = c.text, modifier = Modifier.weight(1f))
        if (n.action != null) {
            Text(
                n.action, style = Theme.t.bodyStrong, color = c.primary,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { n.onAction?.invoke(); onDismiss() }.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

/** النافذة المفتوحة: ما يظهر من تنبيهات وهي أعلى النوافذ يُعرض في [NoticeSlot] الذي فيها */
@Composable
private fun rememberNoticeWindow(state: NoticeState): Any {
    val window = remember { Any() }
    DisposableEffect(state, window) {
        state.opened(window)
        onDispose { state.closed(window) }
    }
    return window
}

// ---------------------------------------------------------------------
// النوافذ
// ---------------------------------------------------------------------

@Composable
fun Confirm(
    title: String,
    message: String? = null,
    confirm: String = "تأكيد",
    danger: Boolean = false,
    icon: ImageVector = if (danger) Lucide.TriangleAlert else Lucide.CircleHelp,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val c = Theme.c
    GlassDialog(onDismiss) {
        IconOrb(icon, if (danger) c.danger else c.primary, size = 52.dp, shape = CircleShape)
        Spacer(Modifier.height(14.dp))
        Text(Fmt.prose(title), style = Theme.t.title, color = c.text, textAlign = TextAlign.Center)
        if (message != null) {
            Spacer(Modifier.height(6.dp))
            Text(Fmt.prose(message), style = Theme.t.body, color = c.textDim, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(confirm, onConfirm, Modifier.weight(1f), tone = if (danger) Tone.Danger else Tone.Brand, height = 48.dp)
            Button("إلغاء", onDismiss, Modifier.weight(1f), tone = Tone.Neutral, height = 48.dp)
        }
    }
}

/**
 * نافذة زجاج وسط الشاشة، وما فيها من زجاج طبقات شفافة فوقها. الصفحة خلفها مموّهة، ولمسها يغلق النافذة.
 * [width] أقصى عرضها. وما زاد من محتواها عن الشاشة (هاتف بالعرض، خط كبير) يتمرّر فيها.
 */
@Composable
fun GlassDialog(onDismiss: () -> Unit, padding: PaddingValues = PaddingValues(22.dp), width: Dp = 380.dp, content: @Composable ColumnScope.() -> Unit) {
    val notice = LocalNotice.current
    val floor = rememberWindowFloor()
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, scrimAlpha = 0f)) {
        ClearWindow()
        val window = rememberNoticeWindow(notice)
        val close by rememberUpdatedState(onDismiss)
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { close() } }.safeDrawingPadding()) {
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 22.dp, vertical = 8.dp)
                    .widthIn(max = width)
                    .fillMaxWidth()
                    .pointerInput(Unit) { detectTapGestures {} }
                    .window(DialogShape, shade = true)
                    .hazy(DialogShape) { floor.depth }
                    .clip(DialogShape)
                    .verticalScroll(rememberScrollState())
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val column = this
                CompositionLocalProvider(LocalContentColor provides Theme.c.text, LocalOnGlass provides true, LocalFloor provides floor) { column.content() }
            }
            NoticeSlot(notice, window, slideInVertically { -it } + fadeIn(), slideOutVertically { -it } + fadeOut(), Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

val DialogShape = RoundedCornerShape(30.dp)
private val SheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

/** لوحة سفلية من زجاج بعنوان ومحتوى قابل للتمرير؛ scroll = false حين يكون في المحتوى قائمة تمرّر نفسها */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(title: String, onDismiss: () -> Unit, scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val c = Theme.c
    val state = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    // النافذة تُقاس أول مرة باتجاه لغة الهاتف ثم باتجاه التطبيق، فتبقى المبالغ في الصفوف متساوية الارتفاع مقلوبة: الاتجاه ثابت من البداية
    val direction = LocalLayoutDirection.current
    val notice = LocalNotice.current
    // الصفحة تتموّه مع صعود اللوحة، وتصفو مع نزولها لا بعد اختفائها
    val floor = rememberWindowFloor(state.targetValue != SheetValue.Hidden)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Color.Transparent,
        contentColor = c.text,
        scrimColor = Color.Transparent,
        shape = SheetShape,
        // المقبض والهوامش بداخل المحتوى: الزجاج يغطي اللوحة من حافتها إلى أسفل الشاشة
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        ClearWindow()
        val window = rememberNoticeWindow(notice)
        CompositionLocalProvider(LocalLayoutDirection provides direction, LocalOnGlass provides true, LocalFloor provides floor) {
            // شريط الحالة فوق اللوحة الطويلة، ولوحة المفاتيح وأزرار الهاتف تحت محتواها: ما يُكتب فيه يبقى ظاهراً
            Column(
                Modifier.fillMaxWidth().window(SheetShape, sink = 60.dp).hazy(SheetShape) { floor.depth }.windowInsetsPadding(BottomSheetDefaults.modalWindowInsets),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.padding(top = 10.dp).width(40.dp).height(4.dp).clip(CircleShape).background(c.strokeStrong))
                NoticeSlot(notice, window, expandVertically() + fadeIn(), shrinkVertically() + fadeOut(), Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .then(if (scroll) Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()) else Modifier)
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp),
                ) {
                    Text(Fmt.prose(title), style = Theme.t.title, color = c.text, modifier = Modifier.padding(top = 10.dp, bottom = 16.dp))
                    content()
                }
            }
        }
    }
}

/** اختيار من قائمة عبر لوحة سفلية */
@Composable
fun <T> Picker(label: String, options: List<T>, selected: T?, text: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, error: String? = null, allowNone: String? = null, onNone: (() -> Unit)? = null) {
    var open by remember { mutableStateOf(false) }
    PickerBox(label, selected?.let(text), allowNone ?: "—", modifier, icon, error) { open = true }
    if (open) {
        Sheet(label, onDismiss = { open = false }) {
            if (allowNone != null) {
                PickerRow(allowNone, selected == null) { onNone?.invoke(); open = false }
            }
            options.forEach { o ->
                PickerRow(text(o), o == selected) { onSelect(o); open = false }
            }
        }
    }
}

/** إطار الاختيار: تسميته وقيمته الحالية، ولمسه يفتح لوحته */
@Composable
fun PickerBox(label: String, value: String?, none: String, modifier: Modifier = Modifier, icon: ImageVector? = null, error: String? = null, onOpen: () -> Unit) {
    val c = Theme.c
    Column(modifier.fillMaxWidth()) {
        Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .well(edge = if (error != null) c.danger else c.stroke)
                .clickable(onClickLabel = label, onClick = onOpen)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = c.textFaint, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(value ?: none, style = Theme.t.body, color = if (value == null) c.textFaint else c.text, modifier = Modifier.weight(1f))
            Icon(Lucide.ChevronDown, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
        }
        if (error != null) Text(error, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 5.dp))
    }
}

/**
 * اختيار من قائمة طويلة (كالدول): بحث أعلى اللوحة، والصفوف تُبنى عند ظهورها، وتفتح عند المختار.
 * [hay] النص الذي يُبحث فيه، و[detail] قيمة قصيرة في طرف الصف، و[value] المختار كما يظهر في الإطار.
 */
@Composable
fun <T> SearchPicker(
    label: String,
    options: List<T>,
    selected: T?,
    text: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    error: String? = null,
    detail: (T) -> String? = { null },
    hay: (T) -> String = text,
    value: (T) -> String = { o -> detail(o)?.let { "${text(o)}  $it" } ?: text(o) },
    leading: (@Composable (T) -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    PickerBox(label, selected?.let(value), "—", modifier, icon, error) { open = true }
    if (open) SearchSheet(label, options, text, { onSelect(it); open = false }, { open = false }, selected, detail, hay, leading)
}

/** لوحة بحث في قائمة: يُبحث في [hay] بأي ترتيب للكلمات، و[leading] ما يسبق اسم كل صف */
@Composable
fun <T> SearchSheet(
    title: String,
    options: List<T>,
    text: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    selected: T? = null,
    detail: (T) -> String? = { null },
    hay: (T) -> String = text,
    leading: (@Composable (T) -> Unit)? = null,
) {
    var query by remember { mutableStateOf("") }
    // يُوحَّد النص مرة واحدة، فتبقى الكتابة سلسة في القوائم الطويلة
    val hays = remember(options) { options.map { searchNorm(hay(it)) } }
    val shown = remember(hays, query) {
        val words = searchNorm(query).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) options else options.filterIndexed { i, _ -> words.all { it in hays[i] } }
    }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (options.indexOf(selected) - 2).coerceAtLeast(0))
    LaunchedEffect(query) { if (query.isNotEmpty()) list.scrollToItem(0) }
    Sheet(title, onDismiss, scroll = false) {
        SearchBox(query, { query = it }, onSubmit = { shown.firstOrNull()?.let(onSelect) })
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false), state = list) {
            items(shown) { o -> PickerRow(text(o), o == selected, detail(o), leading?.let { { it(o) } }) { onSelect(o) } }
        }
        if (shown.isEmpty()) EmptyState(Lucide.Search, "لا نتائج")
    }
}

/** توحيد النص للبحث: بلا تشكيل ولا تطويل، وبتوحيد الألف والتاء المربوطة والياء والهمزات */
fun searchNorm(s: String): String = Share.plain(s).lowercase()
    .replace(Regex("[ً-ْـ]"), "")
    .replace(Regex("[أإآٱ]"), "ا")
    .replace('ة', 'ه').replace('ى', 'ي').replace('ؤ', 'و').replace('ئ', 'ي')
    .replace(Regex("\\s+"), " ").trim()

/** اختيار مختصر على شكل شريحة: تظهر التسمية، ثم القيمة المختارة بلون العلامة */
@Composable
fun <T> PickerChip(
    label: String,
    options: List<T>,
    selected: T?,
    text: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    allowNone: String? = null,
    onNone: (() -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    val c = Theme.c
    val on = selected != null
    val tint = if (on) c.primary else c.textDim
    Row(
        modifier
            .glass(ChipShape, if (on) Pane.Lit else Pane.Round, tint = if (on) c.primary else Color.Unspecified, shade = false)
            .clip(ChipShape)
            .clickable { open = true }
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (on) c.primary else c.textFaint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(selected?.let(text) ?: label, style = Theme.t.label, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(4.dp))
        Icon(Lucide.ChevronDown, null, tint = if (on) c.primary else c.textFaint, modifier = Modifier.size(14.dp))
    }
    if (open) {
        Sheet(label, onDismiss = { open = false }) {
            if (allowNone != null) {
                PickerRow(allowNone, selected == null) { onNone?.invoke(); open = false }
            }
            options.forEach { o ->
                PickerRow(text(o), o == selected) { onSelect(o); open = false }
            }
        }
    }
}

private val RowShape = RoundedCornerShape(18.dp)

@Composable
fun PickerRow(text: String, on: Boolean, detail: String? = null, leading: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .then(if (on) Modifier.glass(RowShape, Pane.Lit, tint = c.primary, shade = false) else Modifier)
            .clip(RowShape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (leading == null) 14.dp else 10.dp, vertical = if (leading == null) 14.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(12.dp))
        }
        Text(text, style = Theme.t.body, color = if (on) c.primary else c.text, modifier = Modifier.weight(1f))
        if (detail != null) Text(detail, style = Theme.t.label, color = if (on) c.primary else c.textDim, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
        if (on) Icon(Lucide.Check, null, tint = c.primary, modifier = Modifier.padding(start = 8.dp).size(18.dp))
    }
}

/** نسخ نص إلى الحافظة؛ الأنظمة الحديثة تُظهر تأكيدها الخاص، والأقدم تأخذ تنبيهاً قصيراً */
@Composable
fun rememberCopy(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    return remember(clipboard, notice, scope) {
        { text ->
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("MADIX", text)))
                if (Build.VERSION.SDK_INT < 33) notice.show("تم النسخ", NoticeKind.Info)
            }
        }
    }
}
