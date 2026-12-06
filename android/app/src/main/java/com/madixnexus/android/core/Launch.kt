package com.madixnexus.android.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/** فتح تطبيقات الهاتف: الاتصال والرسائل والخرائط وواتساب والمتصفح */
object Launch {
    fun dial(context: Context, phone: String): Boolean = open(context, Intent(Intent.ACTION_DIAL, "tel:${phone.trim()}".toUri()))

    fun sms(context: Context, phone: String): Boolean = open(context, Intent(Intent.ACTION_SENDTO, "smsto:${phone.trim()}".toUri()))

    /** موقع على الخريطة: تطبيق الخرائط المثبّت، وإلا خرائط Google */
    fun map(context: Context, lat: Double, lng: Double, label: String? = null): Boolean {
        val pin = "$lat,$lng" + (label?.takeIf { it.isNotBlank() }?.let { "(" + Uri.encode(it) + ")" } ?: "")
        return open(context, Intent(Intent.ACTION_VIEW, "geo:$lat,$lng?q=$pin".toUri()))
            || open(context, Intent(Intent.ACTION_VIEW, "https://www.google.com/maps/search/?api=1&query=$lat,$lng".toUri()))
    }

    /** صفحة ويب في متصفح الهاتف (خارج التطبيق) */
    fun web(context: Context, url: String): Boolean =
        open(context, Intent(Intent.ACTION_VIEW, url.toUri()).addCategory(Intent.CATEGORY_BROWSABLE))

    /** رابط واتساب (wa.me): تطبيق واتساب أو واتساب للأعمال مباشرة، وإلا المتصفح */
    fun whatsapp(context: Context, url: String): Boolean =
        listOf("com.whatsapp", "com.whatsapp.w4b").any { open(context, Intent(Intent.ACTION_VIEW, url.toUri()).setPackage(it)) } || web(context, url)

    private fun open(context: Context, intent: Intent): Boolean =
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}
