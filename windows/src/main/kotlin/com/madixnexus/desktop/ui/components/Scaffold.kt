package com.madixnexus.desktop.ui.components

import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph
import androidx.compose.runtime.collectAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/**
 * هيكل الشاشة: عنوان كبير يتقلّص إلى شريط علوي عند التمرير، مع سحب للتحديث.
 * المحتوى قائمة كسولة كي تبقى الشاشات الطويلة سلسة.
 */
@OptIn(ExperimentalMaterial3Api::class)
/** فتح القائمة الجانبية: تضعه الواجهة الرئيسية لشاشات تبويباتها حين تكون القائمة الجانبية مختارة */
val LocalMenu = staticCompositionLocalOf<(() -> Unit)?> { null }

/** زر القائمة الجانبية: ثلاث شرطات في مكان زر الرجوع */
@Composable
fun MenuButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    RoundIcon(Lucide.Menu, onClick, modifier, size = 42.dp, label = "القائمة")
}

@Composable
fun Screen(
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
    bottomBar: (@Composable BoxScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val c = Theme.c
    val nav = LocalNav.current
    val goBack = onBack ?: { nav.popBackStack(); Unit }
    // صفحة فُتحت من القائمة الجانبية لا رجوع منها (إلا إن أعطت الشاشة رجوعاً خاصاً بها)
    val root = isRootPage()
    val showBack = back && (onBack != null || !root)
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val collapsed by remember(state, largeTitle) {
        derivedStateOf { !largeTitle || state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 60 }
    }
    val barAlpha by animateFloatAsState(if (collapsed) 1f else 0f, label = "bar")

    Backdrop(modifier) {
        val side = pageGutter()
        val list: @Composable () -> Unit = {
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize().imePadding(),
                contentPadding = PaddingValues(start = side, end = side, top = top + 66.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(spacing),
            ) {
                if (largeTitle) {
                    item(key = "__title") {
                        Column(Modifier.fillMaxWidth().padding(bottom = 4.dp).graphicsLayer { alpha = 1f - barAlpha }) {
                            Text(title, style = Theme.t.display, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (subtitle != null) Text(subtitle, style = Theme.t.body, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                content()
            }
        }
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
                        containerColor = c.surfaceHigh, color = c.primary,
                    )
                },
            ) { list() }
        } else list()

        // الشريط العلوي
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(c.bg.copy(alpha = 0.96f * barAlpha), c.bg.copy(alpha = 0.80f * barAlpha))))
                .statusBarsPadding()
                .height(62.dp)
                .padding(horizontal = (side - 4.dp).coerceAtLeast(14.dp)),
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                val menu = LocalMenu.current
                if (showBack) {
                    RoundIcon(Lucide.ChevronRight, goBack, size = 42.dp, label = "رجوع")
                    Spacer(Modifier.width(10.dp))
                } else if (menu != null) {
                    MenuButton(menu)
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f).graphicsLayer { alpha = barAlpha }) {
                    Text(title, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle != null) Text(subtitle, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
            }
            if (barAlpha > 0.01f) Hairline(Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = barAlpha })
        }
        if (bottomBar != null) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding(), content = bottomBar)
        }
    }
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
    val c = Theme.c
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, c.bg.copy(alpha = 0.94f), c.bg)))
            .navigationBarsPadding()
            .padding(start = pageGutter(), end = pageGutter(), top = 22.dp, bottom = 14.dp),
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
    item: @Composable LazyItemScope.(T) -> Unit,
) {
    if (state.initial) {
        items(7, key = { "__sk$it" }) { Skeleton(height = skeletonHeight) }
        return
    }
    if (state.items.isEmpty()) {
        if (state.error != null) item(key = "__error") { ErrorState(state.error, onRetry) }
        else if (!state.loading) item(key = "__empty") { EmptyState(emptyIcon, emptyTitle) }
        return
    }
    val list = state.items.distinctBy(key)
    items(list.size, key = { key(list[it]) }) { i -> item(list[i]) }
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
            Modifier.statusBarsPadding().padding(top = 70.dp).background(c.surfaceHigh, ChipShape).padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(14.dp), color = c.primary, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text(text, style = Theme.t.label, color = c.textDim)
        }
    }
}
