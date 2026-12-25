package com.madixnexus.android

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.madixnexus.android.core.NightMode
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.MadixRoot
import com.madixnexus.android.ui.components.Ices
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.launch
import java.util.Locale

/** أطول انتظار للخلفية بعد تحميل الجلسة، بالملّي ثانية */
private const val SPLASH_LIMIT = 700L

/** النشاط الوحيد في التطبيق: يستضيف واجهة Compose بالكامل */
class MainActivity : FragmentActivity() {

    private val container: AppContainer get() = (application as MadixApp).container

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base.createConfigurationContext(arabic()))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val app = container
        // حتى تُحمَّل الجلسة وتُرسم الخلفية بوضعها، ولا تطول إن تأخر الرسم على هاتف ضعيف
        var loadedAt = 0L
        splash.setKeepOnScreenCondition {
            val now = SystemClock.uptimeMillis()
            if (loadedAt == 0L && app.session.current.loaded) loadedAt = now
            loadedAt == 0L || !Ices.started && now - loadedAt < SPLASH_LIMIT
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
            LaunchedEffect(session.loaded, session.theme) {
                if (session.loaded) NightMode.sync(this@MainActivity, session.theme)
            }
            CompositionLocalProvider(LocalApp provides app) {
                MadixTheme(session.theme, session.network) {
                    if (session.loaded) MadixRoot()
                }
            }
        }
    }
}

/**
 * الواجهة عربية دائماً مع أرقام لاتينية. لا يُفرض إلا اللغة واتجاهها: نسخة كاملة من إعدادات الهاتف كانت تثبّت معها
 * الوضع الليلي ومقاس الشاشة عند الفتح، فلا يصل تغيّرهما إلى الواجهة والنشاط يبقى كما هو.
 */
internal fun arabic() = Configuration().apply { setLocale(Locale.forLanguageTag("ar")) }
