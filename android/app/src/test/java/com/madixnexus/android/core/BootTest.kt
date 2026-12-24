package com.madixnexus.android.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.store.BioRecord
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.SessionStore
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** مهمة الخلفية تحمّل الجلسة قبل فتح التطبيق: قفل البصمة يبقى مطلوباً عند فتحه، ومرة واحدة لكل تشغيل */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class BootTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val user = UserInfo(id = 1, name = "مدير النظام", username = "owner1", isOwner = true)

    private fun saved(bio: Boolean): PlainVault = runBlocking {
        val vault = PlainVault().apply { bioCreate() }
        SessionStore(context, vault).run {
            load()
            signIn("http://127.0.0.1:9", "galaxy-net", "token", user, NetworkInfo(), "owner1")
            setBio(BioRecord(7, "b:device", "http://127.0.0.1:9", "galaxy-net", "owner1", "مدير النظام").takeIf { bio })
        }
        vault
    }

    /** البدء يكتمل على خيط الواجهة كما في التطبيق، فلا يُنتظر داخل runBlocking الذي يحجزه */
    private fun AppContainer.start() {
        val job = scope.launch { boot() }
        val end = System.currentTimeMillis() + 10_000
        while (!job.isCompleted && System.currentTimeMillis() < end) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(10)
        }
        assertTrue(job.isCompleted)
    }

    @Test
    fun backgroundLoadStillAsksForTheFingerprint() {
        val app = AppContainer(context, saved(bio = true))
        assertFalse(app.lock.locked)
        app.start()
        assertTrue(app.session.current.signedIn)
        assertTrue(app.lock.locked)
        // فتح التطبيق بعد مهمة الخلفية يمر من هنا مرة ثانية: لا يعيد القفل بعد فتحه
        app.lock.unlock()
        app.start()
        assertFalse(app.lock.locked)
    }

    @Test
    fun noFingerprintNoLock() {
        val app = AppContainer(context, saved(bio = false))
        app.start()
        assertTrue(app.session.current.signedIn)
        assertFalse(app.lock.locked)
    }
}
