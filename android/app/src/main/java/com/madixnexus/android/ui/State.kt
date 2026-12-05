package com.madixnexus.android.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.OfflineException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val LocalApp = compositionLocalOf<AppContainer> { error("AppContainer غير متوفر") }

fun Throwable.friendly(): String = when (this) {
    is ApiException -> message
    is OfflineException -> "تعذّر الاتصال بالخادم"
    is kotlinx.serialization.SerializationException -> "رد غير متوقع من الخادم."
    else -> message?.takeIf { it.isNotBlank() } ?: "حدث خطأ غير متوقع."
}

data class Load<T>(val data: T? = null, val loading: Boolean = true, val error: String? = null) {
    val refreshing: Boolean get() = loading && data != null
}

/** تحميل بيانات شاشة مع إبقائها عند العودة إليها والتحديث في الخلفية */
class Loader<T>(private val fetch: suspend () -> T) : ViewModel() {
    private val _state = MutableStateFlow(Load<T>())
    val state: StateFlow<Load<T>> = _state
    private var job: Job? = null

    init { refresh() }

    /** silent: تحديث في الخلفية دون إظهار مؤشر التحميل أو أخطاء عابرة */
    fun refresh(silent: Boolean = false) {
        if (silent && job?.isActive == true) return
        job?.cancel()
        if (!silent) _state.update { it.copy(loading = true, error = null) }
        job = viewModelScope.launch {
            try {
                val d = fetch()
                _state.value = Load(d, loading = false)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (!silent || _state.value.data == null) _state.update { it.copy(loading = false, error = e.friendly()) }
            }
        }
    }

    /** تعديل البيانات المحلية مباشرة (بعد إجراء ناجح) */
    fun patch(block: (T) -> T) {
        _state.update { s -> s.data?.let { s.copy(data = block(it)) } ?: s }
    }
}

@Composable
fun <T> rememberLoader(key: String, fetch: suspend () -> T): Pair<State<Load<T>>, Loader<T>> {
    val vm: Loader<T> = viewModel(key = "load:$key") { Loader(fetch) }
    return vm.state.collectAsState() to vm
}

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

/** قائمة على صفحات: تحميل تدريجي عند الوصول لآخر القائمة */
class Pager<T>(private val fetch: suspend (Int) -> PageResult<T>) : ViewModel() {
    private val _state = MutableStateFlow(Paged<T>())
    val state: StateFlow<Paged<T>> = _state
    private var job: Job? = null

    init { load(1) }

    fun refresh() = load(1)

    fun more() {
        val s = _state.value
        if (!s.loading && s.hasMore && s.error == null) load(s.page + 1)
    }

    fun retry() {
        val s = _state.value
        load(if (s.items.isEmpty()) 1 else s.page + 1)
    }

    private fun load(page: Int) {
        job?.cancel()
        _state.update { it.copy(loading = true, error = null, refreshing = page == 1 && it.items.isNotEmpty()) }
        job = viewModelScope.launch {
            try {
                val r = fetch(page)
                _state.update {
                    val items = if (page == 1) r.items else it.items + r.items
                    Paged(items, page, r.hasMore, r.total, loading = false, extra = r.extra ?: it.extra)
                }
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
}

@Composable
fun <T> rememberPager(key: String, fetch: suspend (Int) -> PageResult<T>): Pair<State<Paged<T>>, Pager<T>> {
    val vm: Pager<T> = viewModel(key = "page:$key") { Pager(fetch) }
    return vm.state.collectAsState() to vm
}
