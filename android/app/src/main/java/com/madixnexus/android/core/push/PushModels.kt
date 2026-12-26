package com.madixnexus.android.core.push

import com.madixnexus.android.core.Prose
import com.madixnexus.android.core.store.Session
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * اختيارات الإشعارات على هذا الهاتف. [asked] عُرض تفعيلها مرة، و[instant] الخط المفتوح مع الخادم وبدونه فحص كل ربع ساعة.
 * [off] أقسام أطفأها، و[saleMin] أقل بيعة يُبلَّغ بها. ساعات الهدوء بالدقائق من منتصف الليل بساعة الهاتف.
 */
@Serializable
data class PushPrefs(
    val on: Boolean = false,
    val asked: Boolean = false,
    val instant: Boolean = true,
    val off: Set<String> = emptySet(),
    val saleMin: Int = 200,
    val quiet: Boolean = false,
    val quietFrom: Int = 23 * 60,
    val quietTo: Int = 7 * 60,
) {
    /** [minute] داخل ساعات الهدوء، ولو عبرت منتصف الليل */
    fun hushed(minute: Int): Boolean = quiet && quietFrom != quietTo &&
        if (quietFrom < quietTo) minute in quietFrom until quietTo else minute >= quietFrom || minute < quietTo

    /** ما يختلف به ما يرسله الخادم: تغيّره يفتح الخط من جديد */
    val query: Map<String, Any?> get() = mapOf("off" to off.sorted().joinToString(","), "sale_min" to saleMin)
}

@Serializable data class PushGroup(val key: String = "", val label: String = "")

@Serializable
data class PushOpen(
    val live: Boolean = false,
    val ticket: String? = null,
    val path: String = "/api/push/stream",
    /** ثوانٍ بين نبضتين من الخادم */
    val beat: Int = 120,
    val groups: List<PushGroup> = emptyList(),
    val cursor: String = "",
)

@Serializable
data class PushInbox(
    val items: List<PushItem> = emptyList(),
    val more: Int = 0,
    val cursor: String = "",
    val groups: List<PushGroup> = emptyList(),
)

/** إشعار واحد. [kind]: تنبيه أو بيعة أو تجربة، و[tag] الشيء الذي يخصه: الجديد عنه يحل محل القديم */
@Serializable
data class PushItem(
    val id: Long = 0,
    val kind: String = "alert",
    val group: String = "",
    val tag: String = "",
    val type: String = "",
    val level: String = "info",
    val title: Prose = "",
    val message: Prose? = null,
    @SerialName("router_id") val routerId: Long? = null,
    val router: String? = null,
    val ref: String? = null,
    @SerialName("type_label") val typeLabel: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

/** حال وصول الإشعارات: الخط مفتوح، أو يُفتح، أو فحص كل ربع ساعة، أو الهاتف بلا إنترنت، أو منعها النظام، أو متوقفة */
enum class PushState { Off, Denied, Connecting, Live, Slow, Offline }

/** لمن الإشعارات: الحساب على شبكته. تبديله يبدأ من جديد */
internal fun Session.pushOwner(): String? = user?.takeIf { signedIn }?.let { "$server|${tenant.orEmpty()}|${it.id}" }

/** الحساب يستقبل إشعارات: الخادم يدعمها ولصاحبه ما يُبلَّغ به */
internal val Session.canPush: Boolean get() = signedIn && has("push") && can("alerts.view", "sales.view")
