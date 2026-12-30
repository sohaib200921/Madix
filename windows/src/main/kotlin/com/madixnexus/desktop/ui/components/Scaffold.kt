package com.madixnexus.desktop.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph
import androidx.navigation.NavHostController
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.core.net.ApiException
import com.madixnexus.desktop.core.str
import com.madixnexus.desktop.data.ActionResult
import com.madixnexus.desktop.ui.Load
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.Paged
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

val LocalNav = compositionLocalOf<NavHostController> { error("NavController غير متوفر") }

/** يفتح القائمة الجانبية من رأس الصفحات الرئيسية، حين يختار المستخدم زرها أعلى الشاشة. لا شيء: الزر مخفي */
val LocalMenuButton = staticCompositionLocalOf<(() -> Unit)?> { null }

/** زر القائمة أول الرأس، قبل العنوان أو الاسم */
@Composable
fun MenuButton() {
    val open = LocalMenuButton.current ?: return
    RoundIcon(Lucide.Menu, open, label = "فتح القائمة")
    Spacer(Modifier.width(8.dp))
}

/** ما يذوب من المحتوى تحت الشريط العلوي قبل أن يختفي خلفه */
private val BarFade = 16.dp

/** ارتفاع الشريط العلوي تحت ساعة الهاتف */
private val HeadBar = 62.dp

/** عرض الصفحة (بلا القائمة الجانبية) يتسع لتوزيع المحتوى على أعمدة */
@Composable
fun pageWiderThan(min: Dp): Boolean {
    val w = LocalPageWidth.current
    return (if (w == Dp.Unspecified) with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } else w) >= min
}

/**
 * هيكل الشاشة: عنوان كبير يتقلّص إلى شريط علوي عند التمرير، مع سحب للتحديث.
 * المحتوى قائمة كسولة كي تبقى الشاشات الطويلة سلسة.
 * الشاشات الرئيسية ([back] = false) وما فُتح من القائمة الجانبية عنوانها ثابت بجانب أزرارها، و[behindRows] ما يُرسم خلف صفوف القائمة.
 * [ownHead]: أول بطاقة في الصفحة تحمل العنوان نفسه (كرت، مشترك)، فلا يتكرر فوقها، ويظهر في الشريط حين تُسحب تحته.
 * [crown]: رأسها ملوّن كرأس الرئيسية في بعض التصاميم.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Screen(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    back: Boolean = true,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    state: LazyListState = rememberLazyListState(),
    spacing: Dp = 12.dp,
    bottomPadding: Dp = 120.dp,
    largeTitle: Boolean = true,
    ownHead: Boolean = false,
    bottomBar: (@Composable BoxScope.() -> Unit)? = null,
    behindRows: Modifier = Modifier,
    crown: Crown? = null,
    content: LazyListScope.() -> Unit,
) {
    val c = Theme.c
    val nav = LocalNav.current
    val goBack = onBack ?: { nav.popBackStack(); Unit }
    // صفحة فُتحت من القائمة الجانبية لا رجوع منها (إلا إن أعطت الشاشة رجوعاً خاصاً بها)
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // الشاشات الرئيسية عنوانها الكبير ثابت في الشريط بجانب أزراره، فلا يتكرر في المحتوى
    val main = !back || (onBack == null && isRootPage())
    val big = largeTitle && !main && !ownHead
    val collapsed by remember(state, big, ownHead) {
        derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > if (big || ownHead) 60 else 12 }
    }
    val barAlpha by animateFloatAsState(if (collapsed || (!main && !big && !ownHead)) 1f else 0f, label = "bar")

    // الصفحة الملوّنة خلف الرأس، وفي الداكن قد تكون صفحة التصميم نفسها فلا تُرسم ثانية
    val sheet = if (crown != null) rememberSheet(state, crown.end) else null
    val page = crown?.page?.takeIf { LocalPageSurface.current.black || c.skin.mist !== it }
    val onSheet = remember { Scene(null) }
    if (crown != null) DeepTop()

    val side = pageGutter()
    val room = LocalPageWidth.current.let { if (it == Dp.Unspecified) 0.dp else it - side * 2 }
    Backdrop(modifier) { Scenic(page) {
        val rows: @Composable () -> Unit = {
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize().imePadding().then(if (sheet != null) Modifier.sheet(sheet, top + HeadBar) else Modifier).then(behindRows),
                contentPadding = PaddingValues(start = side, end = side, top = top + 66.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(spacing),
            ) {
                if (big) {
                    item(key = "__title") {
                        // المسافة تحت العنوان واحدة في كل الصفحات، حتى التي تباعد عناصرها بنفسها
                        Column(Modifier.fillMaxWidth().padding(bottom = (16.dp - spacing).coerceAtLeast(4.dp)).graphicsLayer { alpha = 1f - barAlpha }) {
                            // السطر نسبة من حجم الخط، فيبقى تباعد السطرين متناسباً حين يصغر عنوان طويل
                            Text(
                                title, style = Theme.t.display.copy(lineHeight = 1.48.em), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = Theme.t.display.fontSize),
                            )
                            if (subtitle != null) Text(subtitle, style = Theme.t.body, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                PageRows(this, room).content()
            }
        }
        // ما على الورقة لا يرى الصفحة الملوّنة خلفها
        val list: @Composable () -> Unit = { CompositionLocalProvider(LocalScene provides if (sheet != null) onSheet else LocalScene.current) { rows() } }
        if (onRefresh != null) {
            val ptr = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = onRefresh,
                state = ptr,
                modifier = Modifier.fillMaxSize(),
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = ptr, isRefreshing = refreshing,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = top + 60.dp),
                        containerColor = c.raised, color = c.primary,
                    )
                },
            ) { list() }
        } else list()

        // الشريط العلوي: الخلفية نفسها تغطي ما يمرّ تحته، فلا يبين نص الصفحة خلف العنوان
        if (sheet != null) SheetBar(sheet, top + HeadBar, crown!!.page.base.first()) { barAlpha }
        else Box(Modifier.fillMaxWidth().height(top + HeadBar + BarFade).veil(BarFade) { barAlpha })
        OnHead(crown?.rich) { Box(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(HeadBar)
                .padding(horizontal = (side - 4.dp).coerceAtLeast(14.dp)),
        ) {
            val c = Theme.c
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                if (main) {
                    Column(Modifier.weight(1f).padding(start = 6.dp, end = 10.dp)) {
                        Text(
                            title, style = Theme.t.display.copy(lineHeight = 40.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = Theme.t.display.fontSize),
                        )
                        if (subtitle != null) Text(subtitle, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    RoundIcon(Lucide.ChevronRight, goBack, label = "رجوع")
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f).graphicsLayer { alpha = barAlpha }) {
                        // مكانهما ضيق بين زر الرجوع والأزرار: يصغران قبل أن يُقطع منهما شيء
                        Text(
                            title, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = Theme.t.heading.fontSize),
                        )
                        if (subtitle != null) Text(
                            subtitle, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = Theme.t.caption.fontSize),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        } }
        if (bottomBar != null) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding(), content = bottomBar)
        }
    } }
}

/** أقصى عرض لمحتوى الصفحة: في النافذة العريضة يتوسط المحتوى بدل أن يمتد على الشاشة كلها */
val PageMaxWidth = 1080.dp

/** الهامش الجانبي للصفحة حسب عرض المساحة المتاحة لها */
val LocalPageWidth = compositionLocalOf { Dp.Unspecified }

@Composable
fun pageGutter(max: Dp = PageMaxWidth): Dp {
    val w = LocalPageWidth.current
    if (w == Dp.Unspecified) return 24.dp
    return ((w - max) / 2).coerceAtLeast(24.dp)
}

/** هل هذه الصفحة أول صفحة في سجل الرجوع (فُتحت من القائمة الجانبية)؟ */
@Composable
fun isRootPage(): Boolean {
    val nav = LocalNav.current
    val entry = LocalViewModelStoreOwner.current as? NavBackStackEntry ?: return false
    val stack by nav.currentBackStack.collectAsState()
    return stack.firstOrNull { it.destination !is NavGraph }?.id == entry.id
}

/** شريط سفلي ثابت لأزرار الحفظ في النماذج */
@Composable
fun BoxScope.ActionBar(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .veil(26.dp, bottom = true)
            .navigationBarsPadding()
            .padding(start = pageGutter(), end = pageGutter(), top = 24.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // أزرار الحفظ بعرض معقول على الشاشة العريضة، في بداية السطر كأزرار نماذج الموقع
        Row(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * صفحة بلا قائمة: رأس ووسط وتذييل تملأ معاً [min] على الأقل، والوسط يأخذ ما بقي منها.
 * إن كان المحتوى أطول (هاتف بالعرض، خط كبير، رسالة خطأ) طالت الصفحة لتتمرّر؛ أما `weight` في عمود يتمرّر فيضغط الوسط على ما بقي.
 */
@Composable
fun Stretched(min: Dp, modifier: Modifier = Modifier, top: @Composable () -> Unit = {}, bottom: @Composable () -> Unit = {}, middle: @Composable () -> Unit) {
    Layout(listOf(top, middle, bottom), modifier) { (tops, middles, bottoms), constraints ->
        val free = Constraints.fixedWidth(constraints.maxWidth)
        val head = tops.map { it.measure(free) }
        val foot = bottoms.map { it.measure(free) }
        val rest = (min.roundToPx() - (head + foot).sumOf { it.height }).coerceAtLeast(0)
        val all = head + middles.map { it.measure(free.copy(minHeight = rest)) } + foot
        layout(constraints.maxWidth, all.sumOf { it.height }) {
            var y = 0
            all.forEach { it.place(0, y); y += it.height }
        }
    }
}

/** محتوى قابل للتحميل: هيكل أثناء التحميل، خطأ مع إعادة، أو البيانات */
fun <T> LazyListScope.loaded(load: Load<T>, onRetry: () -> Unit, skeleton: Int = 4, skeletonHeight: Dp = 96.dp, content: LazyListScope.(T) -> Unit) {
    val d = load.data
    when {
        d != null -> {
            val error = load.error
            if (error != null) item(key = "__stale") { StaleBanner(error, onRetry, Modifier.padding(bottom = 10.dp)) }
            content(d)
        }
        load.error != null -> item(key = "__error") { ErrorState(load.error, onRetry) }
        else -> items(skeleton, key = { "__sk$it" }) { Skeleton(height = skeletonHeight) }
    }
}

/** قائمة على صفحات مع تحميل تلقائي عند بلوغ آخرها */
fun <T> LazyListScope.paged(
    state: Paged<T>,
    onMore: () -> Unit,
    onRetry: () -> Unit,
    emptyIcon: ImageVector,
    emptyTitle: String,
    key: (T) -> Any,
    skeletonHeight: Dp = 78.dp,
    flat: Boolean = false,
    starts: (T) -> Boolean = { false },
    head: @Composable (T) -> Unit = {},
    item: @Composable LazyItemScope.(T) -> Unit,
) {
    if (state.initial) {
        items(7, key = { "__sk$it" }) {
            // [flat] صفوف داخل لوح واحد: هيكلها أصغر وبهامش من داخله
            if (flat) Skeleton(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), height = 48.dp, shape = RoundedCornerShape(16.dp)) else Skeleton(height = skeletonHeight)
        }
        return
    }
    if (state.items.isEmpty()) {
        if (state.error != null) item(key = "__error") { ErrorState(state.error, onRetry) }
        else if (!state.loading) item(key = "__empty") { EmptyState(emptyIcon, emptyTitle) }
        return
    }
    val list = state.items.distinctBy(key)
    if (flat) items(list.size, key = { key(list[it]) }) { i -> item(list[i]) } else cells(list, key, starts, head, item)
    item(key = "__footer") {
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            when {
                state.error != null -> Button("إعادة المحاولة", onRetry, icon = Lucide.RefreshCw, tone = Tone.Neutral, height = 42.dp)
                state.loading && !state.refreshing -> CircularProgressIndicator(Modifier.size(24.dp), color = Theme.c.primary, strokeWidth = 2.4.dp)
                state.hasMore -> LaunchedEffect(list.size) { onMore() }
            }
        }
    }
}

// ---------------------------------------------------------------------
// تنفيذ الإجراءات: انتظار، رسالة نجاح، تراجع، وأخطاء الحقول
// ---------------------------------------------------------------------

@Stable
class Runner(private val scope: CoroutineScope, private val notice: NoticeState, private val app: AppContainer) {
    var busy by mutableStateOf<String?>(null)
        private set
    var errors by mutableStateOf<Map<String, String>>(emptyMap())

    fun isBusy(key: String) = busy == key

    fun run(
        key: String = "main",
        success: String? = null,
        onUndo: (() -> Unit)? = null,
        onError: ((Throwable) -> Unit)? = null,
        onDone: (ActionResult) -> Unit = {},
        block: suspend () -> ActionResult,
    ) {
        if (busy != null) return
        scope.launch {
            busy = key
            errors = emptyMap()
            try {
                val r = block()
                val msg = r.message ?: success
                val token = r.undo
                val kind = if (r.raw.str("level") == "warning") NoticeKind.Warning else NoticeKind.Success
                if (token != null) {
                    notice.show(msg ?: "تم", kind, action = "تراجع") {
                        // نطاق التطبيق: يبقى التراجع ممكناً بعد مغادرة الشاشة (مثل حذف من شاشة التفاصيل)
                        app.scope.launch {
                            try {
                                val u = app.repo.undo(token)
                                notice.show(u.message ?: "تم التراجع", NoticeKind.Info)
                                app.changed()
                                onUndo?.invoke()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Throwable) {
                                notice.error(e.friendly())
                            }
                        }
                    }
                } else notice.show(msg, kind)
                onDone(r)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (e is ApiException && e.errors.isNotEmpty()) errors = e.errors
                if (onError != null) onError(e) else notice.error(e.friendly())
            } finally {
                busy = null
            }
        }
    }

    /** تنفيذ طلب لا يعيد نتيجة إجراء (مثل الاستعلامات) مع إدارة الانتظار والأخطاء */
    fun <T> fetch(key: String = "main", onError: ((Throwable) -> Unit)? = null, block: suspend () -> T, onDone: (T) -> Unit) {
        if (busy != null) return
        scope.launch {
            busy = key
            try {
                onDone(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (onError != null) onError(e) else notice.error(e.friendly())
            } finally {
                busy = null
            }
        }
    }

    fun err(field: String): String? = errors[field]
}

@Composable
fun rememberRunner(): Runner {
    val scope = rememberCoroutineScope()
    val notice = LocalNotice.current
    val app = LocalApp.current
    return remember { Runner(scope, notice, app) }
}

/** شارة صغيرة متحركة تظهر فوق المحتوى (مثل "جارٍ التحديث") */
@Composable
fun BoxScope.FloatingBadge(visible: Boolean, text: String, modifier: Modifier = Modifier) {
    val c = Theme.c
    AnimatedVisibility(visible, modifier.align(Alignment.TopCenter), enter = slideInVertically() + fadeIn(), exit = slideOutVertically() + fadeOut()) {
        Row(
            Modifier.statusBarsPadding().padding(top = 70.dp).frost(ChipShape).padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(14.dp), color = c.primary, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text(text, style = Theme.t.label, color = c.textDim)
        }
    }
}
