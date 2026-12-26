package com.madixnexus.android

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color as Ink
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.madixnexus.android.core.NightMode
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.MadixRoot
import com.madixnexus.android.ui.components.Ices
import com.madixnexus.android.ui.components.animated
import com.madixnexus.android.ui.notify.Landing
import com.madixnexus.android.ui.theme.Looked
import com.madixnexus.android.ui.theme.splash
import kotlinx.coroutines.launch
import java.util.Locale

/** أطول انتظار للخلفية بعد تحميل الجلسة حين لا إقلاع متحركاً، بالملّي ثانية */
private const val SPLASH_LIMIT = 700L

/** النشاط الوحيد في التطبيق: يستضيف واجهة Compose بالكامل */
class MainActivity : FragmentActivity() {

    private val container: AppContainer get() = (application as MadixApp).container

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base.createConfigurationContext(arabic()))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Landing.read(intent)?.let { container.landing.value = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val app = container
        val opening = app.opening
        if (savedInstanceState == null) app.landing.value = Landing.read(intent)
        // عند فتح التطبيق من الصفر. ومن أعاده النظام إلى صفحته، أو عاد من المتصفح، أو أطفأ الحركات في هاتفه يدخل مباشرة
        if (!app.opened && savedInstanceState == null && intent.action == Intent.ACTION_MAIN && animated(this)) opening.begin()
        // إعدادات الهاتف التي رُسمت بها شاشة النظام: ثيم التطبيق قد يبدّلها بعد لحظات
        val was = createConfigurationContext(Configuration(resources.configuration))
        // حتى تُحمَّل الجلسة وتُرسم الخلفية بوضعها، ولا تطول إن تأخر الرسم على هاتف ضعيف
        var loadedAt = 0L
        splash.setKeepOnScreenCondition {
            val now = SystemClock.uptimeMillis()
            if (loadedAt == 0L && app.session.current.loaded) loadedAt = now
            if (opening.playing) !opening.ready else loadedAt == 0L || !Ices.started && now - loadedAt < SPLASH_LIMIT
        }
        // تُرفع دون تلاشٍ: تحتها أول لحظة من الإقلاع المتحرك مطابقة لها
        if (opening.playing && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) splash.setOnExitAnimationListener {
            it.remove()
            opening.handOver()
        }
        // الجلسة قد تكون محمّلة من مهمة خلفية سبقت فتح التطبيق، والتحديث يكتمل ولو أُعيد إنشاء النشاط
        if (!app.opened) {
            app.opened = true
            app.scope.launch {
                app.boot()
                if (app.session.current.signedIn) {
                    app.auth.refreshFeatures()
                    app.auth.refreshIdentity()
                }
            }
        }
        setContent {
            val session by app.session.state.collectAsState()
            // شاشة الإقلاع في المرة التالية بلون الثيم المختار
            val systemDark = isSystemInDarkTheme()
            val own = session.splash(systemDark)
            LaunchedEffect(session.loaded) { if (session.loaded) opening.from(Ink(NightMode.ground(was, own))) }
            LaunchedEffect(session.loaded, session.theme, own) {
                if (!session.loaded) return@LaunchedEffect
                NightMode.sync(this@MainActivity, session.theme)
                NightMode.splash(this@MainActivity, own)
            }
            CompositionLocalProvider(LocalApp provides app) {
                Looked(session, app.looks) { if (session.loaded) MadixRoot() }
            }
        }
    }
}

/**
 * الواجهة عربية دائماً مع أرقام لاتينية. لا يُفرض إلا اللغة واتجاهها: نسخة كاملة من إعدادات الهاتف كانت تثبّت معها
 * الوضع الليلي ومقاس الشاشة عند الفتح، فلا يصل تغيّرهما إلى الواجهة والنشاط يبقى كما هو.
 */
internal fun arabic() = Configuration().apply { setLocale(Locale.forLanguageTag("ar")) }
