package com.madixnexus.android.core

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.madixnexus.android.core.store.SessionStore

/**
 * قفل التطبيق بالبصمة: عند التشغيل، وبعد البقاء في الخلفية أكثر من ثلاث دقائق.
 * لا يعمل إلا إذا فعّل المستخدم البصمة من الإعدادات.
 */
class AppLock(private val session: SessionStore, private val timeoutMs: Long = 180_000) {
    var locked by mutableStateOf(false)
        private set
    private var hiddenAt = 0L

    private val armed: Boolean get() = session.current.signedIn && session.current.bio != null

    fun coldStart() {
        locked = armed
    }

    fun onBackground() {
        hiddenAt = SystemClock.elapsedRealtime()
    }

    fun onForeground() {
        if (hiddenAt > 0 && SystemClock.elapsedRealtime() - hiddenAt >= timeoutMs && armed) locked = true
        hiddenAt = 0
    }

    fun unlock() {
        locked = false
    }

    fun reset() {
        locked = false
        hiddenAt = 0
    }
}
