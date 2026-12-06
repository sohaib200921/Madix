package com.madixnexus.android.core

import android.app.Application
import android.content.Intent
import com.madixnexus.android.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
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
}
