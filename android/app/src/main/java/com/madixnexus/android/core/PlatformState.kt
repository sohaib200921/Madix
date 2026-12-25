package com.madixnexus.android.core

import android.content.Context
import androidx.core.content.edit
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.store.SessionStore
import com.madixnexus.android.data.AccountBlocked
import com.madixnexus.android.data.PlatformStatus
import com.madixnexus.android.data.Repo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

/**
 * حالة الحساب على المنصة: شريط الاشتراك وإعلانات المنصة وشارتا الرسائل والدعم،
 * وتوقف الحساب كله حين يرد الخادم بذلك. لا شيء من هذا على تثبيت الشبكة الواحدة.
 */
class PlatformState(context: Context, private val session: SessionStore, private val repo: Repo, private val scope: CoroutineScope) {
    private val prefs = context.applicationContext.getSharedPreferences("platform", Context.MODE_PRIVATE)

    private val _status = MutableStateFlow<PlatformStatus?>(null)
    val status: StateFlow<PlatformStatus?> = _status

    private val _blocked = MutableStateFlow<AccountBlocked?>(null)
    val blocked: StateFlow<AccountBlocked?> = _blocked

    private val _dismissed = MutableStateFlow<Set<Long>>(emptySet())
    /** إعلانات أغلقها المستخدم على هذا الجهاز (لكل شبكة) */
    val dismissed: StateFlow<Set<Long>> = _dismissed

    private var last = 0L
    private var key: String? = null

    /** الحساب على المنصة: الاشتراك والدعم متاحان */
    val available: Boolean get() = session.current.let { it.signedIn && it.has("billing") }

    /** تحديث الحالة (مرة كل نصف دقيقة على الأكثر ما لم يُفرض) */
    fun refresh(force: Boolean = false) {
        val s = session.current
        val k = "${s.tenant}:${s.user?.id}"
        if (k != key) {
            key = k
            _status.value = null
            _dismissed.value = prefs.getStringSet("dismissed:${s.tenant}", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
            last = 0
        }
        if (!available) {
            _status.value = null
            return
        }
        val now = System.currentTimeMillis()
        if (!force && now - last < 30_000) return
        last = now
        scope.launch { runCatching { repo.platformStatus() }.onSuccess { _status.value = it } }
    }

    fun dismiss(id: Long) {
        val tenant = session.current.tenant
        _dismissed.value = _dismissed.value + id
        prefs.edit { putStringSet("dismissed:$tenant", _dismissed.value.map { it.toString() }.toSet()) }
    }

    /** رد الخادم بأن الحساب كله متوقف */
    fun onBlocked(body: JsonObject) {
        _blocked.value = AccountBlocked(
            title = body.str("title") ?: "الحساب متوقف",
            reason = Fmt.prose(body.str("reason").orEmpty()),
            severe = body.bool("severe"),
            whatsapp = body.str("whatsapp")?.takeIf { it.isNotBlank() },
        )
    }

    /**
     * إعادة المحاولة: يبقى التوقف ظاهراً إلى أن يقبل الخادم الطلب من جديد.
     * يرجع خطأ الاتصال إن وُجد؛ أما بقاء الحساب متوقفاً فيجدّد السبب عبر [onBlocked].
     */
    suspend fun recheck(): Throwable? {
        if (!session.current.signedIn) {
            _blocked.value = null
            return null
        }
        return runCatching { repo.me() }.fold(
            onSuccess = {
                _blocked.value = null
                refresh(force = true)
                null
            },
            onFailure = {
                if (it is CancellationException) throw it
                if (it is ApiException && it.blocked) null else it
            },
        )
    }

    fun clearBlocked() {
        _blocked.value = null
    }
}
