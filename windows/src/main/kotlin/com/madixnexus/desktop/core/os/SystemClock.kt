package com.madixnexus.desktop.core.os

/** ساعة لا تتأثر بتغيير وقت الجهاز */
object SystemClock {
    fun elapsedRealtime(): Long = System.nanoTime() / 1_000_000
}
