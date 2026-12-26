package com.madixnexus.android.core.push

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import com.madixnexus.android.core.net.ApiClient
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.core.store.SessionStore
import com.madixnexus.android.data.Repo
import com.madixnexus.android.ui.notify.Notices
import com.madixnexus.android.ui.notify.PushJob
import com.madixnexus.android.ui.notify.PushReceiver
import com.madixnexus.android.ui.notify.PushService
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
 * إشعارات الهاتف كلها: من يستقبلها ومتى، والخط المفتوح أو الفحص كل ربع ساعة، وعرض ما وصل مرة واحدة.
 * [arrived] يُستدعى حين يصل جديد، فتتحدث الصفحات المفتوحة وبطاقات الشاشة الرئيسية.
 */
class PushHub(
    private val context: Context,
    private val session: SessionStore,
    private val repo: Repo,
    private val api: ApiClient,
    private val scope: CoroutineScope,
    val notices: Notices,
    private val arrived: () -> Unit,
) {
    private val _state = MutableStateFlow(PushState.Off)
    val state: StateFlow<PushState> = _state

    /** أقسام الحساب كما أرسلها الخادم آخر مرة: أسماء قنواتها */
    @Volatile private var groups: List<PushGroup> = emptyList()

    private val gate = Mutex()
    private var line: PushLine? = null
    private var work: Job? = null
    private var owner: String? = null

    /** ما يتوقف عليه الخط: تغيّر غيره (كساعات الهدوء) لا يقطعه */
    private data class Wish(val owner: String?, val instant: Boolean, val query: Map<String, Any?>)

    private fun wish(s: Session) = Wish(s.pushOwner(), s.push.instant, s.push.query).takeIf { s.canPush && s.push.on }

    fun start() {
        scope.launch {
            session.state.filter { it.loaded }.map { it.pushOwner() to wish(it) }.distinctUntilChanged().collectLatest { (now, wish) ->
                if (owner != null && owner != now) notices.clear()
                // أقسام تُطفأ وتُشغّل بعضها وراء بعض: يُعاد فتح الخط مرة بعد آخرها
                if (owner == now && line != null && wish != null) delay(SETTLE)
                owner = now
                apply(wish)
            }
        }
    }

    /** يُعاد من الصفر مع كل تغيير: الحساب، أو طريقة الوصول، أو الأقسام، أو إذن النظام */
    private fun apply(wish: Wish?) {
        work?.cancel()
        work = null
        line = null
        val ok = wish != null && notices.allowed
        schedule(ok)
        if (!ok) {
            _state.value = if (wish == null) PushState.Off else PushState.Denied
            alarm(null)
            PushService.stop(context)
            return
        }
        if (wish.instant && PushService.start(context)) {
            _state.value = PushState.Connecting
            // الخدمة نفسها تطلب التشغيل حين يقبلها النظام
            if (PushService.running) listen()
        } else {
            PushService.stop(context)
            alarm(null)
            _state.value = PushState.Slow
            work = scope.launch { check() }
        }
    }

    /** عاد التطبيق إلى الواجهة أو أقلع الهاتف: إذن تغيّر، أو خدمة أوقفها النظام */
    fun wake() {
        val s = session.current
        if (!s.loaded) return
        val wish = wish(s)
        val fine = when {
            wish == null -> _state.value == PushState.Off
            !notices.allowed -> _state.value == PushState.Denied
            wish.instant -> PushService.running && work?.isActive == true
            else -> _state.value == PushState.Slow
        }
        if (fine) line?.poke() else apply(wish)
    }

    /** الخدمة تعمل الآن: افتح الخط */
    internal fun held() {
        val wish = wish(session.current)
        if (wish == null || !wish.instant || !notices.allowed) PushService.stop(context) else if (work?.isActive != true) listen()
    }

    /** لم يسمح النظام بالخدمة الآن (بدأت من الخلفية): الفحص كل ربع ساعة حتى يُفتح التطبيق */
    internal fun refused() {
        work?.cancel()
        line = null
        if (_state.value == PushState.Off) return
        _state.value = PushState.Slow
        work = scope.launch { check() }
    }

    private fun listen() {
        work?.cancel()
        val l = PushLine(
            api.http, ::address, open = {
                repo.pushOpen(session.current.push).also {
                    remember(it.groups)
                    begin(it.cursor)
                }
            },
            check = ::check, state = ::seen, expect = ::alarm, now = SystemClock::elapsedRealtime,
        )
        line = l
        work = scope.launch { l.run() }
    }

    private fun address(path: String): HttpUrl =
        session.current.server.trimEnd('/').toHttpUrl().newBuilder().addPathSegments(path.trimStart('/')).build()

    private fun seen(state: PushState) {
        if (_state.value == state) return
        _state.value = state
        // إعادة الفتح بين حين وآخر لا تبدّل السطر الثابت
        if (PushService.running && state != PushState.Connecting) notices.showLine(state, session.current.pushOwner())
    }

    fun network(up: Boolean, moved: Boolean) {
        if (up) if (moved) line?.moved() else line?.poke()
    }

    /** المنبّه: مضى وقت بلا خبر من الخادم */
    internal suspend fun alarmed() = awake {
        val l = line
        if (l != null && work?.isActive == true) l.poke() else {
            wake()
            check()
        }
    }

    private suspend fun begin(cursor: String) {
        val who = session.current.pushOwner() ?: return
        if (cursor.isNotEmpty() && session.pushCursor(who) == null) session.setPushCursor(who, cursor)
    }

    private fun remember(list: List<PushGroup>) {
        if (list.isEmpty()) return
        groups = list
        notices.channels(list)
    }

    /**
     * يجلب ما استجد ويعرضه، ثم يحفظ أين وصل. المؤشر بعد العرض: انقطاع بينهما يعيد عرض الإشعار نفسه مكانه ولا يضيّعه.
     */
    suspend fun check() = awake {
        gate.withLock {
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

    private val lock by lazy {
        context.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "madix:push")
    }

    /** الهاتف لا ينام في منتصف الطلب، ونصف دقيقة أقصى ما يُحجز */
    @SuppressLint("WakelockTimeout")
    private suspend fun <T> awake(block: suspend () -> T): T {
        val mine = runCatching { lock.acquire(30_000) }.isSuccess
        try {
            return block()
        } finally {
            if (mine) {
                val _ = runCatching { if (lock.isHeld) lock.release() }
            }
        }
    }

    // منبّه الخط يعمل والهاتف نائم، ويتأجل مع كل نبضة: ما دام الخط سليماً لا يوقظ شيئاً
    private fun alarm(after: Long?) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, PushReceiver::class.java).setAction(PushReceiver.WATCH), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (after == null) alarms.cancel(intent)
        else alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + after, intent)
    }

    /** كل ربع ساعة: يفحص في الوضع الموفّر، ويعيد الخدمة إن أوقفها النظام في الفوري. ويبقى بعد إعادة تشغيل الهاتف */
    @SuppressLint("MissingPermission")
    private fun schedule(on: Boolean) {
        val jobs = context.getSystemService(JobScheduler::class.java) ?: return
        val _ = runCatching {
            when {
                !on -> jobs.cancel(JOB)
                jobs.getPendingJob(JOB) == null -> jobs.schedule(
                    JobInfo.Builder(JOB, ComponentName(context, PushJob::class.java))
                        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                        .setPeriodic(PushLine.SLOW)
                        .setPersisted(true)
                        .build(),
                )
            }
        }
    }

    /** يعمل التطبيق في الخلفية بلا قيود البطارية */
    val unrestricted: Boolean get() = context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true

    private companion object {
        private const val JOB = 4108
        private const val SETTLE = 700L
    }
}
