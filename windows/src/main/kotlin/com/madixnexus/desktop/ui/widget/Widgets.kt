package com.madixnexus.desktop.ui.widget

import com.madixnexus.desktop.core.AppJson
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.os.SystemClock
import com.madixnexus.desktop.core.push.pushOwner
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.core.store.SessionStore
import com.madixnexus.desktop.data.Repo
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.notify.Notices
import java.io.File
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.put
import kotlinx.serialization.serializer

/** بطاقة على سطح المكتب: مكانها ومقاسها، و[top] فوق النوافذ */
@Serializable
data class Placed(val kind: WidgetKind, val x: Float = Float.NaN, val y: Float = Float.NaN, val large: Boolean = false, val top: Boolean = false) {
    /** لم تُحرَّك بعد: يُختار لها مكان على طرف الشاشة */
    val fresh: Boolean get() = x.isNaN() || y.isNaN()
}

/**
 * بطاقات سطح المكتب: ما وصل من الخادم آخر مرة، ومتى تتحدث، وأماكنها.
 * تتحدث كل دقيقة ما دامت واحدة منها ظاهرة، وعند كل تغيير في التطبيق أو إشعار يصل، وبزرها.
 */
class Widgets(
    context: Context,
    private val session: SessionStore,
    private val repo: Repo,
    private val scope: CoroutineScope,
    private val changes: SharedFlow<Unit>,
) {
    private val _state = MutableStateFlow(WidgetState())
    val state: StateFlow<WidgetState> = _state

    private val prefs = context.prefs("cards")
    private val _placed = MutableStateFlow(read())

    /** ما وُضع على سطح المكتب، بترتيب إضافته */
    val placed: StateFlow<List<Placed>> = _placed

    private val _busy = MutableStateFlow(false)

    /** زر التحديث يدور */
    val busy: StateFlow<Boolean> = _busy

    private val file = File(context.filesDir, "widgets.json")
    private val asking = Mutex()
    private val adopting = Mutex()
    private var owner: String? = null
    @Volatile private var asked = 0L

    private data class Look(val owner: String?, val supported: Boolean, val network: String)

    private fun look(s: Session) = Look(s.pushOwner(), s.has("widget"), s.network?.name.orEmpty())

    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch {
            session.state.filter { it.loaded }.map(::look).distinctUntilChanged().collect {
                adopt(it)
                if (it.owner != null && it.supported && any) refresh()
            }
        }
        // بيع أو تنبيه أو مزامنة: الأرقام تلحق بها، ومرة واحدة لما يتتابع منها
        scope.launch {
            changes.debounce(3_000).collect {
                if (!any) return@collect
                // الخادم يحفظ جوابه ثواني: ما يُسأل قبلها يعود قديماً
                delay((asked + FRESH - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                refresh()
            }
        }
        scope.launch {
            _placed.map { it.isNotEmpty() }.distinctUntilChanged().collectLatest { on ->
                while (on) {
                    delay(EVERY)
                    if (session.current.loaded) refresh()
                }
            }
        }
    }

    private suspend fun adopt(l: Look) = adopting.withLock {
        val saved = if (l.owner == null) null else if (owner == l.owner) null else load()?.takeIf { it.owner == l.owner }
        if (l.owner == null) withContext(Dispatchers.IO) { file.delete() }
        val kept = _state.value.takeIf { owner == l.owner }
        owner = l.owner
        _state.value = WidgetState(l.owner != null, l.supported, l.network, saved?.data ?: kept?.data, saved?.at ?: kept?.at ?: 0, kept?.stale ?: false)
    }

    private suspend fun load(): WidgetSaved? = withContext(Dispatchers.IO) {
        try {
            AppJson.decodeFromString(WidgetSaved.serializer(), file.readText())
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /** يسأل الخادم. بلا اتصال تبقى الأرقام السابقة ومعها وقتها */
    suspend fun refresh() = asking.withLock {
        val s = session.current
        val who = s.pushOwner()
        if (who == null || !s.has("widget")) return@withLock
        asked = SystemClock.elapsedRealtime()
        try {
            val data = repo.widget()
            if (session.current.pushOwner() != who) return@withLock
            val at = System.currentTimeMillis()
            _state.value = _state.value.copy(signedIn = true, supported = true, data = data, at = at, stale = false, network = data.network.ifBlank { s.network?.name.orEmpty() })
            withContext(Dispatchers.IO) {
                val _ = runCatching { file.writeText(AppJson.encodeToString(WidgetSaved.serializer(), WidgetSaved(who, at, data))) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _state.value = _state.value.copy(stale = true)
        }
    }

    /** زر التحديث: يدور حتى يصل الجواب */
    fun tapped() {
        if (_busy.value) return
        scope.launch {
            _busy.value = true
            try {
                refresh()
            } finally {
                _busy.value = false
            }
        }
    }

    // أماكنها ----------------------------------------------------------

    val any: Boolean get() = _placed.value.isNotEmpty()
    fun has(kind: WidgetKind): Boolean = _placed.value.any { it.kind == kind }

    fun add(kind: WidgetKind, large: Boolean = false) {
        if (has(kind)) return
        save(_placed.value + Placed(kind, large = large))
        scope.launch { refresh() }
    }

    fun remove(kind: WidgetKind) = save(_placed.value.filterNot { it.kind == kind })
    fun change(kind: WidgetKind, by: (Placed) -> Placed) = save(_placed.value.map { if (it.kind == kind) by(it) else it })

    private fun save(list: List<Placed>) {
        _placed.value = list
        prefs.edit { put("placed", AppJson.encodeToString(ListSerializer(Placed.serializer()), list.filterNot { it.fresh } + list.filter { it.fresh }.map { it.copy(x = -1f, y = -1f) })) }
    }

    private fun read(): List<Placed> = runCatching {
        AppJson.decodeFromString(ListSerializer(Placed.serializer()), prefs["placed"] ?: return emptyList())
            .map { if (it.x == -1f && it.y == -1f) it.copy(x = Float.NaN, y = Float.NaN) else it }.distinctBy { it.kind }
    }.getOrDefault(emptyList())

    companion object {
        private const val EVERY = 60_000L
        private const val FRESH = 21_000L
    }
}

/** الصفحة التي تفتحها البطاقة */
internal fun pageOf(kind: WidgetKind, state: WidgetState): String? = when (kind) {
    WidgetKind.Network -> if (state.data != null && state.data.people == null) null else Notices.PAGE_SESSIONS
    WidgetKind.Sales -> Notices.PAGE_SALES
    WidgetKind.Devices -> Notices.PAGE_ROUTERS
}.takeIf { state.data != null }

/** البطاقة مرسومة: هذا ما يقرؤه قارئ الشاشة منها */
internal fun spoken(kind: WidgetKind, state: WidgetState): String {
    val d = state.data
    return when {
        !state.signedIn -> "${kind.title}: سجّل الدخول"
        kind == WidgetKind.Network && d?.people != null -> "${state.network}: ${Fmt.int(d.people.online)} متصل الآن"
        kind == WidgetKind.Sales && d?.sales != null -> "${kind.title}: ${Fmt.money(d.sales.total, d.sales.currency)}، ${salesText(d.sales.count)}"
        kind == WidgetKind.Devices && d?.devices != null -> "${kind.title}: ${Fmt.int(d.devices.online)} من ${Fmt.int(d.devices.total)}، ${stoppedText(d.devices.stopped)}"
        else -> kind.title
    }
}
