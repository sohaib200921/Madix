package com.madixnexus.desktop.core

import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.os.Dialogs
import java.net.URLEncoder
import kotlinx.coroutines.flow.filter

/** فتح البرامج الخارجية: المتصفح والخرائط وواتساب، والاتصال عبر البرنامج المسجّل لروابط tel: في ويندوز */
object Launch {
    fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8).replace("+", "%20")

    fun dial(@Suppress("UNUSED_PARAMETER") context: Context, phone: String): Boolean = Dialogs.browse("tel:" + phone.trim().filter { it.isDigit() || it == '+' })

    fun sms(@Suppress("UNUSED_PARAMETER") context: Context, phone: String): Boolean = Dialogs.browse("sms:" + phone.trim().filter { it.isDigit() || it == '+' })

    /** موقع على خرائط Google في المتصفح */
    fun map(@Suppress("UNUSED_PARAMETER") context: Context, lat: Double, lng: Double, @Suppress("UNUSED_PARAMETER") label: String? = null): Boolean =
        Dialogs.browse("https://www.google.com/maps/search/?api=1&query=" + enc("$lat,$lng"))

    /** صفحة ويب في المتصفح (خارج التطبيق) */
    fun web(@Suppress("UNUSED_PARAMETER") context: Context, url: String): Boolean = Dialogs.browse(url)

    /** رابط واتساب (wa.me): تطبيق واتساب لسطح المكتب إن كان مثبتاً (يلتقط الرابط)، وإلا المتصفح */
    fun whatsapp(@Suppress("UNUSED_PARAMETER") context: Context, url: String): Boolean {
        val m = Regex("""wa\.me/(\d+)(?:\?text=(.*))?""").find(url)
        if (m != null) {
            val app = "whatsapp://send?phone=" + m.groupValues[1] + (m.groupValues[2].takeIf { it.isNotEmpty() }?.let { "&text=$it" } ?: "")
            if (whatsappInstalled() && Dialogs.browse(app)) return true
        }
        return Dialogs.browse(url)
    }

    private fun whatsappInstalled(): Boolean = runCatching {
        if (!com.madixnexus.desktop.core.os.Os.windows) return false
        val p = ProcessBuilder("reg", "query", "HKCR\\whatsapp").redirectErrorStream(true).start()
        p.inputStream.readAllBytes()
        p.waitFor() == 0
    }.getOrDefault(false)

    /** إعدادات الإشعارات في ويندوز */
    fun notifications(): Boolean = Dialogs.browse("ms-settings:notifications")
}
