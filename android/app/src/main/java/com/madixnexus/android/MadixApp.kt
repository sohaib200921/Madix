package com.madixnexus.android

import android.app.Application
import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.madixnexus.android.core.AppLock
import com.madixnexus.android.core.AuthManager
import com.madixnexus.android.core.Passkeys
import com.madixnexus.android.core.PhonePasskeys
import com.madixnexus.android.core.PlatformState
import com.madixnexus.android.core.field.FieldJob
import com.madixnexus.android.core.field.FieldWork
import com.madixnexus.android.core.map.TileStore
import com.madixnexus.android.core.net.ApiClient
import com.madixnexus.android.core.net.Endpoint
import com.madixnexus.android.core.net.Reach
import com.madixnexus.android.core.push.PushHub
import com.madixnexus.android.core.store.KeystoreVault
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.core.store.SessionStore
import com.madixnexus.android.core.store.Vault
import com.madixnexus.android.data.Repo
import com.madixnexus.android.ui.notify.Landing
import com.madixnexus.android.ui.notify.Notices
import com.madixnexus.android.ui.opening.Opening
import com.madixnexus.android.ui.theme.Looks
import com.madixnexus.android.ui.theme.dayDesign
import com.madixnexus.android.ui.widget.Widgets
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** الاعتماديات المشتركة للتطبيق (حقن يدوي بسيط) */
class AppContainer(context: Context, vault: Vault, passkeys: Passkeys = PhonePasskeys(context)) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val session = SessionStore(context.applicationContext, vault)
    val api = ApiClient { session.current.let { Endpoint(it.server, it.tenant, it.token) } }
    val repo = Repo(api)
    val auth = AuthManager(session, repo, vault, passkeys)
    val lock = AppLock(session)

    /** التصميم المعروض، وتجربته قبل اعتماده */
    val looks = Looks(session)
    val platform = PlatformState(context, session, repo, scope)

    /** بلاطات الخريطة، تُنشأ عند أول فتح للخريطة */
    val tiles: TileStore by lazy {
        TileStore(TileStore.client(context.applicationContext.cacheDir, "MadixNexus/${BuildConfig.VERSION_NAME} (Android; +https://madix.org)"))
    }

    /** العمل الميداني بلا إنترنت: مهام محفوظة على الجهاز وزيارات تُرسل حين يصل الخادم */
    internal val files = File(context.applicationContext.filesDir, "field")
    val field = FieldWork(
        files, scope,
        fetch = { repo.fieldTasks() }, send = { v, photo -> repo.fieldVisit(v, photo) },
        later = { on -> FieldJob.schedule(context.applicationContext, on) },
    )

    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** يُبث عند رفض الخادم لرمز الدخول */
    val expired: SharedFlow<Unit> = _expired

    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    /** يُبث بعد تغيير يمس القوائم المفتوحة (مثل التراجع عن حذف) فتتحدث بصمت */
    val changes: SharedFlow<Unit> = _changes
    fun changed() { _changes.tryEmit(Unit) }

    /** أول فتح للتطبيق في هذا التشغيل: يحدّث أقسام الخادم وبيانات الموظف مرة واحدة */
    var opened = false

    /** شاشة الإقلاع المتحركة */
    var opening = Opening()
        private set

    /** ما طلبه إشعار أو بطاقة من الشاشة الرئيسية: يُفتح بعد الدخول وفك القفل */
    val landing = MutableStateFlow<Landing?>(null)

    val push = PushHub(context.applicationContext, session, repo, api, scope, Notices(context.applicationContext) { session.current.dayDesign }) { changed() }

    val widgets = Widgets(context.applicationContext, session, repo, scope, changes)

    /** أُغلق التطبيق وبقي يعمل للإشعارات: الفتح التالي كأول تشغيل، بشاشة الإقلاع وقفل البصمة */
    fun closed() {
        opened = false
        opening = Opening()
        landing.value = null
        lock.coldStart()
        // بلا «تذكّرني» ينتهي الدخول بإغلاق التطبيق
        if (session.current.signedIn && !session.current.remember) scope.launch { auth.expire() }
    }

    private val booting = Mutex()

    /**
     * تحميل الجلسة مرة واحدة لكل تشغيل، من النشاط أو من مهمة الخلفية أيهما سبق،
     * ومعه قفل البصمة: فتح التطبيق بعد مهمة خلفية يطلب البصمة كأي تشغيل جديد.
     */
    suspend fun boot() {
        booting.withLock {
            if (!session.current.loaded) {
                session.load()
                lock.coldStart()
            }
        }
        field.open(session.current.fieldOwner())
    }

    private fun Session.fieldOwner(): String? = user?.takeIf { signedIn }?.let { FieldWork.owner(server, tenant, it.id) }

    init {
        // تبديل الحساب أو الشبكة أو الخروج: لكل حساب مهامه وزياراته
        scope.launch { session.state.filter { it.loaded }.map { it.fieldOwner() }.distinctUntilChanged().collect { field.open(it) } }
        scope.launch { field.sent.collect { changed() } }
        push.start()
        widgets.start()
        api.onBlocked = { body -> scope.launch { platform.onBlocked(body) } }
        api.onUnauthorized = {
            scope.launch {
                if (session.current.token != null) {
                    auth.expire()
                    _expired.tryEmit(Unit)
                }
            }
        }
    }
}

open class MadixApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    protected open fun vault(): Vault = KeystoreVault()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, vault())
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                container.lock.onForeground()
                container.scope.launch { container.field.retry() }
                container.push.wake()
            }

            override fun onStop(owner: LifecycleOwner) = container.lock.onBackground()
        })
        Reach.watch(this) { up, moved ->
            container.field.network(up)
            container.scope.launch { container.push.network(up, moved) }
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.api.http })) }
            .build()
}
