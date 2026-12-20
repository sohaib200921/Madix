package com.madixnexus.desktop.core

import com.madixnexus.desktop.BuildConfig
import org.junit.Assert.assertTrue
import org.junit.Test

/** إنشاء الحساب يفتح صفحة التسجيل في المتصفح (لا تسجيل داخل التطبيق)، والروابط كلها آمنة */
class LaunchTest {

    @Test
    fun publicLinksAreHttps() {
        listOf(BuildConfig.SIGNUP_URL, BuildConfig.PRIVACY_URL, BuildConfig.TERMS_URL).forEach { assertTrue(it, it.startsWith("https://")) }
    }
}
