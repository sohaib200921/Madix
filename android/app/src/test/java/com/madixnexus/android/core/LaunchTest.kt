package com.madixnexus.android.core

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.provider.Settings
import android.view.ContextThemeWrapper
import com.madixnexus.android.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** إنشاء الحساب يفتح صفحة التسجيل في متصفح الهاتف، ولا تسجيل داخل التطبيق */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LaunchTest {

    @Test
    fun signupOpensInBrowser() {
        val app = RuntimeEnvironment.getApplication()
        assertTrue(BuildConfig.SIGNUP_URL.startsWith("https://"))
        assertTrue(Launch.web(app, BuildConfig.SIGNUP_URL))
        val intent = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(BuildConfig.SIGNUP_URL, intent.dataString)
        assertTrue(intent.hasCategory(Intent.CATEGORY_BROWSABLE))
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    /** نافذة البطارية تنفتح فوق التطبيق نفسه، ولو جاء الطلب من نافذة داخله، لا فوق إعدادات الهاتف */
    @Test
    fun batteryWindowOpensOverTheApp() {
        val screen = Robolectric.buildActivity(Activity::class.java).setup().get()
        for (from in listOf(screen, ContextThemeWrapper(screen, android.R.style.Theme_DeviceDefault))) {
            assertTrue(Launch.background(from))
            val intent = shadowOf(screen).nextStartedActivity
            assertEquals(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, intent.action)
            assertEquals("package:${screen.packageName}", intent.dataString)
            assertEquals(0, intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /** بلا شاشة مفتوحة يبقى الطلب صالحاً */
    @Test
    fun batteryWindowOpensWithoutAScreenToo() {
        val app = RuntimeEnvironment.getApplication()
        assertTrue(Launch.background(app))
        assertTrue(shadowOf(app).nextStartedActivity.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }
}
