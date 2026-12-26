package com.madixnexus.android.ui.widget

import com.madixnexus.android.core.Fmt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** أرقام بطاقات الشاشة الرئيسية؛ ما ليس من صلاحيات الحساب غائب */
@Serializable
data class WidgetData(
    val people: People? = null,
    val devices: Devices? = null,
    val sales: Sales? = null,
    val network: String = "",
    /** وقت الخادم بالثواني */
    val time: Long = 0,
) {
    @Serializable
    data class People(val online: Int = 0, val hotspot: Int = 0, val ppp: Int = 0, val day: List<Hour> = emptyList())

    @Serializable
    data class Hour(val hour: String = "", val value: Int = 0)

    @Serializable
    data class Devices(val total: Int = 0, val online: Int = 0, val down: List<Down> = emptyList()) {
        val stopped get() = (total - online).coerceAtLeast(0)
    }

    @Serializable
    data class Down(val name: String = "", val since: String? = null)

    /** [yesterday] مبيعات أمس حتى هذه الساعة منه */
    @Serializable
    data class Sales(val total: Double = 0.0, val count: Int = 0, val yesterday: Double = 0.0, val currency: String = "")
}

/** آخر ما وصل، محفوظاً لصاحبه: البطاقة تبقى ظاهرة بلا اتصال ومعها وقت آخر تحديث */
@Serializable
data class WidgetSaved(val owner: String, @SerialName("at") val at: Long, val data: WidgetData)

/** ما تعرضه البطاقات الآن */
data class WidgetState(
    val signedIn: Boolean = false,
    /** الخادم أقدم من أن يرسل هذه الأرقام */
    val supported: Boolean = true,
    val network: String = "",
    val data: WidgetData? = null,
    val at: Long = 0,
    /** آخر محاولة لم تصل إلى الخادم */
    val stale: Boolean = false,
)

internal fun stoppedText(n: Int) = when {
    n <= 0 -> "كلها تعمل"
    n == 1 -> "جهاز متوقف"
    n == 2 -> "جهازان متوقفان"
    n <= 10 -> "${Fmt.int(n)} أجهزة متوقفة"
    else -> "${Fmt.int(n)} جهازاً متوقفاً"
}

internal fun salesText(n: Int) = when {
    n <= 0 -> "لا مبيعات بعد"
    n == 1 -> "عملية واحدة"
    n == 2 -> "عمليتان"
    n <= 10 -> "${Fmt.int(n)} عمليات"
    else -> "${Fmt.int(n)} عملية"
}

/** وقت آخر تحديث: ساعته إن كان اليوم، وإلا يومه */
internal fun stampText(at: Long): String {
    val s = Fmt.at(at)
    return if (Fmt.parse(s)?.toLocalDate() == Fmt.today()) Fmt.time(s) else Fmt.dayMonth(s)
}
