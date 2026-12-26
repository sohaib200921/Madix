package com.madixnexus.android.core.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

/** شبكة الهاتف ما دام التطبيق يعمل: يُبلَّغ onChange حين تتوفر شبكة (moved: انتقل إليها الآن)، وحين يتأكد وصولها إلى الإنترنت، وحين تنقطع */
object Reach {
    fun watch(context: Context, onChange: (up: Boolean, moved: Boolean) -> Unit) {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            private var verified = false

            override fun onAvailable(network: Network) {
                verified = false
                onChange(true, true)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val now = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                if (now && !verified) onChange(true, false)
                verified = now
            }

            override fun onLost(network: Network) {
                verified = false
                onChange(false, false)
            }
        }
        val _ = runCatching { manager.registerDefaultNetworkCallback(callback) }
    }
}
