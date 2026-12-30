package com.madixnexus.desktop.core.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.NetworkInterface

/**
 * شبكة الجهاز ما دام التطبيق يعمل: يُبلَّغ onChange حين تتوفر شبكة (moved: انتقل إليها الآن)، وحين تنقطع.
 * وعودة الجهاز من السكون انتقال أيضاً: ما كان مفتوحاً قبله مات.
 */
object Reach {
    private const val EVERY = 3_000L

    /** فجوة بين نبضتين أطول من هذا: كان الجهاز نائماً */
    private const val SLEPT = 20_000L

    fun watch(scope: CoroutineScope, onChange: (up: Boolean, moved: Boolean) -> Unit) = scope.launch {
        var was = addresses()
        var at = System.currentTimeMillis()
        while (true) {
            delay(EVERY)
            val now = System.currentTimeMillis()
            val slept = now - at > SLEPT
            at = now
            val next = addresses()
            when {
                next.isEmpty() -> if (was.isNotEmpty()) onChange(false, false)
                next != was -> onChange(true, true)
                slept -> onChange(true, true)
            }
            was = next
        }
    }

    /** عناوين البطاقات العاملة، بلا العنوان الداخلي */
    private suspend fun addresses(): Set<String> = withContext(Dispatchers.IO) {
        runCatching {
            NetworkInterface.networkInterfaces().filter { it.isUp && !it.isLoopback && !it.isVirtual }
                .flatMap { it.inetAddresses() }.filter { !it.isLinkLocalAddress && !it.isLoopbackAddress }
                .map { it.hostAddress.substringBefore('%') }.toList().toSet()
        }.getOrDefault(emptySet())
    }
}
