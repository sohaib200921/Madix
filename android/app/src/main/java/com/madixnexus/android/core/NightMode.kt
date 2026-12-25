package com.madixnexus.android.core

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.annotation.ColorInt
import androidx.annotation.StyleRes
import com.madixnexus.android.R
import com.madixnexus.android.core.store.ThemeMode

/**
 * يطابق الوضع الليلي الخاص بالتطبيق في النظام مع ثيمه (أندرويد 12 فما فوق)،
 * فتظهر شاشة الإقلاع بلون الثيم المختار. النشاط يعالج تغيّر uiMode بنفسه فلا يُعاد إنشاؤه،
 * والنظام لا يغيّر شيئاً إن كانت القيمة كما هي.
 */
object NightMode {
    fun sync(context: Context, mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val ui = context.getSystemService(UiModeManager::class.java) ?: return
        val night = when (mode) {
            ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.Dark, ThemeMode.Black -> UiModeManager.MODE_NIGHT_YES
            ThemeMode.System -> UiModeManager.MODE_NIGHT_AUTO
        }
        val _ = runCatching { ui.setApplicationNightMode(night) }
    }

    /** شاشة النظام في الفتح القادم بلون التصميم المختار؛ وصفر يعيد الأصلية */
    fun splash(activity: Activity, @StyleRes theme: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) activity.splashScreen.setSplashScreenTheme(theme)
    }

    /** لون شاشة النظام التي فُتح بها التطبيق وثيمها [theme]: يبدأ منه الإقلاع المتحرك. [was] إعدادات الهاتف لحظة الفتح */
    @ColorInt
    fun ground(was: Context, @StyleRes theme: Int): Int {
        val own = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && theme != 0) theme else R.style.Theme_Madix_Splash
        val a = was.obtainStyledAttributes(own, intArrayOf(androidx.core.splashscreen.R.attr.windowSplashScreenBackground))
        return a.getColor(0, 0).also { a.recycle() }
    }
}
