package com.madixnexus.desktop.core.push

import com.madixnexus.desktop.core.net.ApiClient
import com.madixnexus.desktop.core.net.ApiException
import com.madixnexus.desktop.core.os.SystemClock
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.core.store.SessionStore
import com.madixnexus.desktop.data.Repo
import com.madixnexus.desktop.ui.notify.Notices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.time.LocalTime

/**
 * إشعارات الجهاز كلها: من يستقبلها ومتى، والخط المفتوح أو الفحص كل ربع ساعة، وعرض ما وصل مرة واحدة.
 * التطبيق نفسه يبقى يعمل قرب الساعة بعد إغلاق نافذته، فلا يحتاج الخط خدمة منفصلة.
 * [arrived] يُستدعى حين يصل جديد، فتتحدث الصفحات المفتوحة وبطاقات سطح المكتب.
 */
class PushHub(
    private val session: SessionStore,
    private val repo: Repo,
    private val api: ApiClient,
    private val scope: CoroutineScope,
    val notices: Notices,
    private val arrived: () -> Unit,
) {
    private val _state = MutableStateFlow(PushState.Off)
    val state: StateFlow<PushState> = _state

    /** أقسام الحساب كما أرسلها الخادم آخر مرة */
    @Volatile private var groups: List<PushGroup> = emptyList()

    private val gate = Mutex()
    private var line: PushLine? = null
    private var work: Job? = null
    private var watch: Job? = null
    private var owner: String? = null

    /** ما يتوقف عليه الخط: تغيّر غيره (كساعات الهدوء) لا يقطعه */
    private data class Wish(val owner: String?, val instant: Boolean, val query: Map<String, Any?>)

    private fun wish(s: Session) = Wish(s.pushOwner(), s.push.instant, s.push.query).takeIf { s.canPush && s.push.on }

    /** ما دامت تعمل يبقى التطبيق قرب الساعة بعد إغلاق نافذته */
    val wanted: Boolean get() = wish(session.current) != null

    fun start() {
        scope.launch {
            session.state.filter { it.loaded }.map { it.pushOwner() to wish(it) }.distinctUntilChanged().collectLatest { (now, wish) ->
                if (owner != null && owner != now) notices.clear()
                // أقسام تُطفأ وتُشغّل بعضها وراء بعض: يُعاد فتح الخط مرة بعد آخرها
                if (owner == now && line != null && wish != null) delay(SETTLE)
                owner = now
                if (wish != null) notices.look()
                apply(wish)
            }
        }
    }

    /** يُعاد من الصفر مع كل تغيير: الحساب، أو طريقة الوصول، أو الأقسام، أو إذن النظام */
    private fun apply(wish: Wish?) {
        work?.cancel()
        work = null
        line = null
        expect(null)
        when {
            wish == null -> _state.value = PushState.Off
            !notices.allowed -> _state.value = PushState.Denied
            wish.instant -> {
                _state.value = PushState.Connecting
                listen()
            }
            else -> {
                _state.value = PushState.Slow
                work = scope.launch {
                    while (true) {
                        val _ = runCatching { check() }
                        delay(PushLine.SLOW)
                    }
                }
            }
        }
    }

    /** ظهرت النافذة: إذن تغيّر، أو خط يستحق أن يُجرَّب الآن */
    fun wake() {
        scope.launch {
            val s = session.current
            if (!s.loaded) return@launch
            val wish = wish(s)
            if (wish != null) notices.look()
            val fine = when {
                wish == null -> _state.value == PushState.Off
                !notices.allowed -> _state.value == PushState.Denied
                else -> work?.isActive == true && _state.value != PushState.Denied
            }
            if (fine) line?.poke() else apply(wish)
        }
    }

    private fun listen() {
        val l = PushLine(
            api.http, ::address, open = {
                repo.pushOpen(session.current.push).also {
                    remember(it.groups)
                    begin(it.cursor)
                }
            },
            check = ::check, state = { _state.value = it }, expect = ::expect, now = SystemClock::elapsedRealtime,
        )
        line = l
        work = scope.launch { l.run() }
    }

    private fun address(path: String): HttpUrl =
        session.current.server.trimEnd('/').toHttpUrl().newBuilder().addPathSegments(path.trimStart('/')).build()

    fun network(up: Boolean, moved: Boolean) {
        if (up) if (moved) line?.moved() else line?.poke()
    }

    /** مضى وقت بلا خبر من الخادم: يُسأل الخط. يتأجل مع كل نبضة */
    private fun expect(after: Long?) {
        watch?.cancel()
        watch = if (after == null) null else scope.launch {
            delay(after)
            line?.poke()
        }
    }

    private suspend fun begin(cursor: String) {
        val who = session.current.pushOwner() ?: return
        if (cursor.isNotEmpty() && session.pushCursor(who) == null) session.setPushCursor(who, cursor)
    }

    private fun remember(list: List<PushGroup>) {
        if (list.isNotEmpty()) groups = list
    }

    /**
     * يجلب ما استجد ويعرضه، ثم يحفظ أين وصل. المؤشر بعد العرض: انقطاع بينهما يعيد عرض الإشعار نفسه مكانه ولا يضيّعه.
     */
    suspend fun check() = gate.withLock {
        val s = session.current
        val who = s.pushOwner()
        if (who == null || !s.canPush || !s.push.on || !notices.allowed) return@withLock
        val cursor = session.pushCursor(who)
        val r = repo.pushInbox(s.push, cursor)
        if (session.current.pushOwner() != who || !session.current.push.on) return@withLock
        remember(r.groups)
        if (cursor != null && r.items.isNotEmpty()) {
            notices.show(r.items, r.more, who, groups, s.push.hushed(LocalTime.now().let { it.hour * 60 + it.minute }))
            arrived()
        }
        if (r.cursor.isNotEmpty() && r.cursor != cursor) session.setPushCursor(who, r.cursor)
    }

    /** «تمت القراءة» من الإشعار */
    suspend fun read(id: Long, who: String) {
        notices.read(setOf(id))
        if (session.current.pushOwner() != who) return
        try {
            repo.alertRead(id)
            arrived()
        } catch (_: ApiException) {
            // حُذف من صفحة التنبيهات: لا شيء يُقرأ
        }
    }

    private companion object {
        private const val SETTLE = 700L
    }
}
