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
import com.madixnexus.android.core.PlatformState
import com.madixnexus.android.core.map.TileStore
import com.madixnexus.android.core.net.ApiClient
import com.madixnexus.android.core.net.Endpoint
import com.madixnexus.android.core.store.KeystoreVault
import com.madixnexus.android.core.store.SessionStore
import com.madixnexus.android.core.store.Vault
import com.madixnexus.android.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

/** الاعتماديات المشتركة للتطبيق (حقن يدوي بسيط) */
class AppContainer(context: Context, vault: Vault) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val session = SessionStore(context.applicationContext, vault)
    val api = ApiClient { session.current.let { Endpoint(it.server, it.tenant, it.token) } }
    val repo = Repo(api)
    val auth = AuthManager(session, repo, vault)
    val lock = AppLock(session)
    val platform = PlatformState(context, session, repo, scope)

    /** بلاطات الخريطة، تُنشأ عند أول فتح للخريطة */
    val tiles: TileStore by lazy {
        TileStore(TileStore.client(context.applicationContext.cacheDir, "MadixNexus/${BuildConfig.VERSION_NAME} (Android; +https://madix.org)"))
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

class MadixApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, KeystoreVault())
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = container.lock.onForeground()
            override fun onStop(owner: LifecycleOwner) = container.lock.onBackground()
        })
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.api.http })) }
            .build()
}
