package com.madixnexus.desktop

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.madixnexus.desktop.core.AppLock
import com.madixnexus.desktop.core.AuthManager
import com.madixnexus.desktop.core.Passkeys
import com.madixnexus.desktop.core.PlatformState
import com.madixnexus.desktop.core.WindowsPasskeys
import com.madixnexus.desktop.core.field.FieldWork
import com.madixnexus.desktop.core.map.TileStore
import com.madixnexus.desktop.core.net.ApiClient
import com.madixnexus.desktop.core.net.Endpoint
import com.madixnexus.desktop.core.net.Reach
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.push.PushHub
import com.madixnexus.desktop.core.store.DesktopVault
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.core.store.SessionStore
import com.madixnexus.desktop.core.store.Vault
import com.madixnexus.desktop.data.Repo
import com.madixnexus.desktop.ui.Memory
import com.madixnexus.desktop.ui.notify.Landing
import com.madixnexus.desktop.ui.notify.Notices
import com.madixnexus.desktop.ui.notify.Toaster
import com.madixnexus.desktop.ui.notify.WindowsToaster
import com.madixnexus.desktop.ui.opening.Opening
import com.madixnexus.desktop.ui.theme.Looks
import com.madixnexus.desktop.ui.theme.dayDesign
import com.madixnexus.desktop.ui.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/** الاعتماديات المشتركة للتطبيق (حقن يدوي بسيط) */
class AppContainer internal constructor(val context: Context, vault: Vault, passkeys: Passkeys = WindowsPasskeys(), toaster: Toaster? = null) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Swing.immediate)
    val session = SessionStore(context, vault)
    val api = ApiClient { session.current.let { Endpoint(it.server, it.tenant, it.token) } }
    val repo = Repo(api)
    val auth = AuthManager(session, repo, vault, passkeys)
    val lock = AppLock(session)

    /** التصميم المعروض، وتجربته قبل اعتماده */
    val looks = Looks(session)
    val platform = PlatformState(context, session, repo, scope)

    init {
        // التصميم الافتراضي يصل مع أول رد: ينتظر شاشة الإقلاع فلا تتبدل ألوانها وهي تتحرك
        auth.onInfo = { info ->
            scope.launch {
                opening.await()
                looks.house(info.designs?.windows.orEmpty())
            }
        }
    }

    /** آخر ما عُرض في الصفحات */
    val memory = Memory()

    /** بلاطات الخريطة، تُنشأ عند أول فتح للخريطة */
    val tiles: TileStore by lazy {
        TileStore(TileStore.client(context.cacheDir, "MadixNexus/${BuildConfig.VERSION_NAME} (Windows; +https://madix.org)"))
    }

    /** العمل الميداني بلا إنترنت: مهام محفوظة على الجهاز وزيارات تُرسل حين يصل الخادم */
    internal val files = File(context.filesDir, "field")
    val field = FieldWork(
        files, scope,
        fetch = { repo.fieldTasks() }, send = { v, photo -> repo.fieldVisit(v, photo) },
        // التطبيق يعمل في الخلفية: يعيد المحاولة وحده كل ربع ساعة وعند عودة الشبكة
        later = { on -> later(on) },
    )

    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** يُبث عند رفض الخادم لرمز الدخول */
    val expired: SharedFlow<Unit> = _expired

    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    /** يُبث بعد تغيير يمس القوائم المفتوحة (مثل التراجع عن حذف) فتتحدث بصمت */
    val changes: SharedFlow<Unit> = _changes
    fun changed() { memory.clear(); _changes.tryEmit(Unit) }

    /** أول فتح للتطبيق في هذا التشغيل: يحدّث أقسام الخادم وبيانات الموظف مرة واحدة */
    var opened = false

    /** شاشة الإقلاع المتحركة */
    var opening = Opening()
        private set

    /** ما طلبه إشعار أو بطاقة من الشاشة الرئيسية: يُفتح بعد الدخول وفك القفل */
    val landing = MutableStateFlow<Landing?>(null)

    /** رسالة صينية النظام حين لا تصل إشعارات ويندوز نفسها؛ تضبطها النافذة الرئيسية */
    @Volatile var trayMessage: (title: String, text: String) -> Unit = { _, _ -> }

    val push = PushHub(session, repo, api, scope, Notices(context, toaster ?: WindowsToaster { trayMessage(it.title, it.text) }) { session.current.dayDesign }) { changed() }

    val widgets = Widgets(context, session, repo, scope, changes)

    /** أُغلق التطبيق وبقي يعمل للإشعارات: الفتح التالي كأول تشغيل، بشاشة الإقلاع وقفل البصمة */
    fun closed() {
        opened = false
        opening = Opening()
        landing.value = null
        lock.coldStart()
        // بلا «تذكّرني» ينتهي الدخول بإغلاق التطبيق
        if (session.current.signedIn && !session.current.remember) scope.launch { auth.expire() }
    }

    private var retrying: Job? = null

    private fun later(on: Boolean) {
        retrying?.cancel()
        retrying = if (on) scope.launch {
            while (true) {
                delay(15 * 60_000L)
                field.retry()
            }
        } else null
    }

    private val booting = Mutex()

    /**
     * تحميل الجلسة مرة واحدة لكل تشغيل، من النافذة أو من الخلفية أيهما سبق،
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
        scope.launch { session.state.filter { it.loaded }.map { it.fieldOwner() }.distinctUntilChanged().collect { memory.clear(); field.open(it) } }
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

/** إنشاء التطبيق: المجلدات والخزنة والصور من الشبكة عبر عميل الخادم نفسه (يحمل رمز الدخول) */
fun createApp(context: Context = Context.default()): AppContainer {
    val app = AppContainer(context, DesktopVault(File(context.filesDir, "keys")))
    SingletonImageLoader.setSafe { pc: PlatformContext ->
        ImageLoader.Builder(pc)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { app.api.http })) }
            .build()
    }
    Reach.watch(app.scope) { up, moved ->
        app.field.network(up)
        app.push.network(up, moved)
    }
    return app
}
