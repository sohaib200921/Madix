package com.madixnexus.desktop

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.madixnexus.desktop.core.AppLock
import com.madixnexus.desktop.core.AuthManager
import com.madixnexus.desktop.core.PlatformState
import com.madixnexus.desktop.core.map.TileStore
import com.madixnexus.desktop.core.net.ApiClient
import com.madixnexus.desktop.core.net.Endpoint
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.store.DesktopVault
import com.madixnexus.desktop.core.store.SessionStore
import com.madixnexus.desktop.core.store.Vault
import com.madixnexus.desktop.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.swing.Swing
import java.io.File

/** الاعتماديات المشتركة للتطبيق (حقن يدوي بسيط) */
class AppContainer(val context: Context, vault: Vault) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Swing)
    val session = SessionStore(context, vault)
    val api = ApiClient { session.current.let { Endpoint(it.server, it.tenant, it.token) } }
    val repo = Repo(api)
    val auth = AuthManager(session, repo, vault)
    val lock = AppLock(session)
    val platform = PlatformState(context, session, repo, scope)

    /** بلاطات الخريطة، تُنشأ عند أول فتح للخريطة */
    val tiles: TileStore by lazy {
        TileStore(TileStore.client(context.cacheDir, "MadixNexus/${BuildConfig.VERSION_NAME} (Windows; +https://madix.org)"))
    }

    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** يُبث عند رفض الخادم لرمز الدخول */
    val expired: SharedFlow<Unit> = _expired

    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    /** يُبث بعد تغيير يمس القوائم المفتوحة (مثل التراجع عن حذف) فتتحدث بصمت */
    val changes: SharedFlow<Unit> = _changes
    fun changed() { _changes.tryEmit(Unit) }

    init {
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
    return app
}
