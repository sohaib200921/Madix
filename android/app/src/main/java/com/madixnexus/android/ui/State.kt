package com.madixnexus.android.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.OfflineException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val LocalApp = compositionLocalOf<AppContainer> { error("AppContainer غير متوفر") }

/** صفحة تُعرض داخل صفحة (معاينة تصميم): لا تحديث دوري فيها ولا حركة لا تنتهي */
val LocalStill = staticCompositionLocalOf { false }

/** رسالة انقطاع الاتصال، وبها تُعرف حالته من بقية الأخطاء */
const val NoConnection = "تعذّر الاتصال بالخادم"

fun Throwable.friendly(): String = when (this) {
    is ApiException -> message
    is OfflineException -> NoConnection
    is kotlinx.serialization.SerializationException -> "رد غير متوقع من الخادم."
    else -> message?.takeIf { it.isNotBlank() } ?: "حدث خطأ غير متوقع."
}

typealias Params = Map<String, Any?>

data class Load<T>(val data: T? = null, val loading: Boolean = true, val error: String? = null) {
    val refreshing: Boolean get() = loading && data != null
}

/**
 * تحميل بيانات شاشة مع معاملات (فترة، نطاق، شهر...).
 * يبقى في ViewModel فيحتفظ بالبيانات والمعاملات عند تدوير الشاشة أو العودة إليها.
 */
class Loader<T>(initial: Params, private val fetch: suspend (Params) -> T) : ViewModel() {
    private val _state = MutableStateFlow(Load<T>())
    val state: StateFlow<Load<T>> = _state
    private val _params = MutableStateFlow(initial)
    val params: StateFlow<Params> = _params
    private var job: Job? = null
    private var after: ((T) -> Unit)? = null

    init { refresh() }

    /**
     * قراءة جديدة تحلّ محلّ أي قراءة جارية: الجارية قد تكون بدأت قبل الإجراء الذي طلب التحديث، فتعيد القيم القديمة.
     * silent: في الخلفية دون إظهار مؤشر التحميل أو أخطاء عابرة.
     * [done] يُستدعى بما قرأه الخادم ولو ساوى المعروض (نموذج يُعاد ملؤه بعد الحفظ)؛ وإن فشلت القراءة ينتظر التي بعدها.
     */
    fun refresh(silent: Boolean = false, done: ((T) -> Unit)? = null) {
        if (done != null) after = done
        job?.cancel()
        if (!silent) _state.update { it.copy(loading = true, error = null) }
        val p = _params.value
        job = viewModelScope.launch {
            try {
                val d = fetch(p)
                _state.value = Load(d, loading = false)
                after?.let { after = null; it(d) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                // الصامت يُخفي الخطأ، إلا إن حلّ محلّ تحميل ظاهر ينتظره المستخدم
                _state.update { if (silent && it.data != null && !it.loading) it else it.copy(loading = false, error = e.friendly()) }
            }
        }
    }

    /** التحديث الدوري: صامت، ولا يقطع قراءة جارية ولو طالت أكثر من الفترة بين تحديثين */
    fun tick() {
        if (job?.isActive != true) refresh(silent = true)
    }

    fun set(key: String, value: Any?) {
        if (_params.value[key] == value) return
        _params.update { it + (key to value) }
        refresh()
    }

    /** تغيير عدة معاملات معاً بتحميل واحد (مثل فترة مخصصة: من وإلى) */
    fun setAll(values: Params) {
        val next = _params.value + values
        if (next == _params.value) return
        _params.value = next
        refresh()
    }

    /** استبدال المعاملات كلها بتحميل واحد (سؤال جديد لا يحمل مدخلات السابق) */
    fun replace(values: Params) {
        _params.value = values
        refresh()
    }

    /** تعديل البيانات المحلية مباشرة (بعد إجراء ناجح) */
    fun patch(block: (T) -> T) {
        _state.update { s -> s.data?.let { s.copy(data = block(it)) } ?: s }
    }
}

@Composable
fun <T> rememberLoader(key: String, fetch: suspend () -> T): Pair<State<Load<T>>, Loader<T>> {
    val vm: Loader<T> = viewModel(key = "load:$key") { Loader(emptyMap()) { fetch() } }
    return vm.state.collectAsState() to vm
}

@Composable
fun <T> rememberParamLoader(key: String, initial: Params, fetch: suspend (Params) -> T): Loader<T> =
    viewModel(key = "load:$key") { Loader(initial, fetch) }

data class PageResult<T>(val items: List<T>, val hasMore: Boolean, val total: Int, val extra: Any? = null)

data class Paged<T>(
    val items: List<T> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = true,
    val total: Int = 0,
    val loading: Boolean = true,
    val error: String? = null,
    val extra: Any? = null,
    val refreshing: Boolean = false,
) {
    val initial: Boolean get() = loading && items.isEmpty() && page == 0
}

/** قائمة على صفحات مع فلاتر: تحميل تدريجي عند الوصول لآخر القائمة */
class Pager<T>(initial: Params, private val fetch: suspend (Int, Params) -> PageResult<T>) : ViewModel() {
    private val _state = MutableStateFlow(Paged<T>())
    val state: StateFlow<Paged<T>> = _state
    private val _filters = MutableStateFlow(initial)
    val filters: StateFlow<Params> = _filters
    private var job: Job? = null

    init { load(1) }

    /**
     * إعادة التحميل من الصفحة الأولى. الصامت لا يُظهر مؤشر السحب، ويقرأ كل ما وصل إليه المستخدم من الصفحات:
     * لو اكتفى بالأولى لقصرت القائمة وضاع مكانه فيها كلما عاد من تفاصيل عنصر.
     */
    fun refresh(silent: Boolean = false) = load(1, silent = silent)

    /** التحديث الدوري: صامت، ولا يقطع قراءة جارية (صفحة تالية طلبها المستخدم مثلاً) */
    fun tick() {
        if (job?.isActive != true) refresh(silent = true)
    }

    fun more() {
        val s = _state.value
        if (!s.loading && s.hasMore && s.error == null) load(s.page + 1)
    }

    fun retry() {
        val s = _state.value
        load(if (s.items.isEmpty()) 1 else s.page + 1)
    }

    /** تغيير فلتر وإعادة التحميل؛ البحث النصي يتأخر قليلاً حتى يتوقف المستخدم عن الكتابة */
    fun filter(key: String, value: Any?, debounce: Boolean = false) {
        if (_filters.value[key] == value) return
        _filters.update { it + (key to value) }
        if (debounce) load(1, 380) else load(1)
    }

    /** تغيير عدة فلاتر معاً بتحميل واحد (مثل الفترة: من وإلى) */
    fun filterAll(values: Params) {
        val next = _filters.value + values
        if (next == _filters.value) return
        _filters.value = next
        load(1)
    }

    private fun load(page: Int, wait: Long = 0, silent: Boolean = false) {
        job?.cancel()
        _state.update { it.copy(loading = true, error = null, refreshing = !silent && page == 1 && it.items.isNotEmpty() && wait == 0L) }
        val f = _filters.value
        val last = if (silent) maxOf(1, _state.value.page) else page
        job = viewModelScope.launch {
            try {
                if (wait > 0) delay(wait)
                var at = page
                var r = fetch(at, f)
                val rows = r.items.toMutableList()
                var extra = r.extra
                while (at < last && r.hasMore) {
                    r = fetch(++at, f)
                    rows += r.items
                    extra = r.extra ?: extra
                }
                _state.update { Paged(if (page == 1) rows else it.items + rows, at, r.hasMore, r.total, loading = false, extra = extra ?: it.extra) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(loading = false, refreshing = false, error = e.friendly()) }
            }
        }
    }

    /** تعديل العناصر المحمّلة مباشرة (بعد إجراء ناجح) */
    fun patch(block: (List<T>) -> List<T>) {
        _state.update { it.copy(items = block(it.items)) }
    }

    /** تعديل البيانات المرافقة للقائمة (مثل العدادات) دون إعادة التحميل */
    fun patchExtra(block: (Any?) -> Any?) {
        _state.update { it.copy(extra = block(it.extra)) }
    }
}

@Composable
fun <T> rememberPager(key: String, initial: Params = emptyMap(), fetch: suspend (Int, Params) -> PageResult<T>): Pager<T> =
    viewModel(key = "page:$key") { Pager(initial, fetch) }

/** قراءة الفلاتر */
fun Params.s(key: String): String = this[key]?.toString() ?: ""
fun Params.l(key: String): Long? = when (val v = this[key]) {
    is Number -> v.toLong()
    is String -> v.toLongOrNull()
    else -> null
}

/** تحديث صامت كلما عادت الشاشة إلى الواجهة (بعد إضافة أو تعديل في شاشة أخرى، أو العودة للتطبيق) */
@Composable
fun RefreshOnReturn(refresh: () -> Unit) {
    val app = LocalApp.current
    val latest by rememberUpdatedState(refresh)
    var first by rememberSaveable { mutableStateOf(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (first) first = false else latest()
    }
    LaunchedEffect(app) { app.changes.collect { latest() } }
}

/** تحديث دوري ما دامت الشاشة ظاهرة فقط: يتوقف في الخلفية ويُستأنف عند العودة */
@Composable
fun Every(ms: Long, key: Any? = Unit, enabled: Boolean = true, block: suspend () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latest by rememberUpdatedState(block)
    val on = enabled && !LocalStill.current
    LaunchedEffect(key, on, ms) {
        if (!on) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(ms)
                latest()
            }
        }
    }
}
