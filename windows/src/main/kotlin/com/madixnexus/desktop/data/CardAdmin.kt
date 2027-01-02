package com.madixnexus.desktop.data

import com.madixnexus.desktop.core.Prose
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// إدارة الكروت: الفئات كاملة، الحسابات الخاصة، الاستيراد، مختصِر الأرقام، وإعدادات الأقسام

/** فئة كروت مع أعداد كروتها (القائمة البسيطة القديمة تُقرأ بالشكل نفسه بقيم افتراضية) */
@Serializable
data class CategoryStat(
    val id: Long = 0,
    val name: String = "",
    val price: Double = 0.0,
    val color: String = "#2563eb",
    @SerialName("time_limit") val timeLimit: Long? = null,
    val validity: Long? = null,
    @SerialName("data_limit") val dataLimit: Long? = null,
    val rate: String? = null,
    val active: Boolean = true,
    val available: Int = 0,
    val total: Int = 0,
    val sold: Int = 0,
    @SerialName("in_use") val inUse: Int = 0,
    val ended: Int = 0,
    val routers: Int = 0,
    @SerialName("shared_users") val sharedUsers: Int = 1,
    @SerialName("lock_mac") val lockMac: Boolean = false,
    @SerialName("show_on_hotspot") val showOnHotspot: Boolean = true,
    @SerialName("low_stock") val lowStock: Int? = null,
    val notes: String = "",
)

@Serializable
data class CategoryStats(val items: List<CategoryStat> = emptyList(), @SerialName("can_manage") val canManage: Boolean = false)

/** قيم نموذج الفئة كما يعرضها الموقع (القيم نصوص جاهزة للحقول) */
@Serializable
data class CategoryValues(
    val id: Long? = null,
    val name: String = "",
    val price: String = "0",
    val color: String = "#2453d6",
    @SerialName("time_value") val timeValue: String = "",
    @SerialName("time_unit") val timeUnit: String = "hour",
    @SerialName("validity_value") val validityValue: String = "",
    @SerialName("validity_unit") val validityUnit: String = "day",
    @SerialName("data_value") val dataValue: String = "",
    @SerialName("data_unit") val dataUnit: String = "GB",
    @SerialName("rate_down") val rateDown: String = "",
    @SerialName("rate_up") val rateUp: String = "",
    @SerialName("burst_rate_down") val burstRateDown: String = "",
    @SerialName("burst_rate_up") val burstRateUp: String = "",
    @SerialName("burst_threshold_down") val burstThresholdDown: String = "",
    @SerialName("burst_threshold_up") val burstThresholdUp: String = "",
    @SerialName("burst_time") val burstTime: String = "",
    @SerialName("shared_users") val sharedUsers: String = "1",
    @SerialName("lock_mac") val lockMac: Boolean = true,
    @SerialName("idle_value") val idleValue: String = "",
    @SerialName("show_on_hotspot") val showOnHotspot: Boolean = true,
    @SerialName("low_stock") val lowStock: String = "",
    @SerialName("is_active") val isActive: Boolean = true,
    val sort: String = "0",
    val notes: String = "",
    @SerialName("router_scope") val routerScope: String = "all",
    val routers: List<Long> = emptyList(),
    val cards: Int = 0,
)

@Serializable
data class CategoryForm(
    val category: CategoryValues = CategoryValues(),
    val routers: List<IdName> = emptyList(),
    @SerialName("time_units") val timeUnits: List<KeyLabel> = emptyList(),
    @SerialName("data_units") val dataUnits: List<KeyLabel> = emptyList(),
)

/** حساب خاص في القائمة */
@Serializable
data class SpecialAccount(
    val id: Long = 0,
    val username: String = "",
    val password: String? = null,
    @SerialName("username_only") val usernameOnly: Boolean = false,
    val holder: String = "",
    val notes: String = "",
    val unlimited: Boolean = false,
    val rate: String = "",
    @SerialName("time_limit") val timeLimit: Long? = null,
    @SerialName("used_seconds") val usedSeconds: Long = 0,
    val validity: Long? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("data_limit") val dataLimit: Long? = null,
    @SerialName("used_bytes") val usedBytes: Long = 0,
    @SerialName("shared_users") val sharedUsers: Int = 1,
    @SerialName("lock_mac") val lockMac: Boolean = false,
    @SerialName("bound_mac") val boundMac: String? = null,
    val status: String = "sold",
    val disabled: Boolean = false,
    val routers: Int = 0,
    val online: Int = 0,
    @SerialName("last_login_at") val lastLoginAt: String? = null,
)

@Serializable data class AccountCounts(val total: Int = 0, val usable: Int = 0, val disabled: Int = 0, val ended: Int = 0)

@Serializable
data class AccountsPage(
    val items: List<SpecialAccount> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val counts: AccountCounts = AccountCounts(),
)

@Serializable
data class AccountValues(
    val id: Long? = null,
    val username: String = "",
    val password: String = "",
    val holder: String = "",
    val notes: String = "",
    val unlimited: Boolean = false,
    @SerialName("rate_down") val rateDown: String = "",
    @SerialName("rate_down_unit") val rateDownUnit: String = "M",
    @SerialName("rate_up") val rateUp: String = "",
    @SerialName("rate_up_unit") val rateUpUnit: String = "M",
    @SerialName("burst_rate_down") val burstRateDown: String = "",
    @SerialName("burst_rate_down_unit") val burstRateDownUnit: String = "M",
    @SerialName("burst_rate_up") val burstRateUp: String = "",
    @SerialName("burst_rate_up_unit") val burstRateUpUnit: String = "M",
    @SerialName("burst_threshold_down") val burstThresholdDown: String = "",
    @SerialName("burst_threshold_down_unit") val burstThresholdDownUnit: String = "M",
    @SerialName("burst_threshold_up") val burstThresholdUp: String = "",
    @SerialName("burst_threshold_up_unit") val burstThresholdUpUnit: String = "M",
    @SerialName("burst_time") val burstTime: String = "",
    @SerialName("time_value") val timeValue: String = "",
    @SerialName("time_unit") val timeUnit: String = "hour",
    @SerialName("validity_value") val validityValue: String = "",
    @SerialName("validity_unit") val validityUnit: String = "day",
    @SerialName("data_value") val dataValue: String = "",
    @SerialName("data_unit") val dataUnit: String = "GB",
    @SerialName("shared_users") val sharedUsers: String = "1",
    @SerialName("idle_value") val idleValue: String = "",
    @SerialName("lock_mac") val lockMac: Boolean = false,
    val enabled: Boolean = true,
    @SerialName("router_scope") val routerScope: String = "all",
    val routers: List<Long> = emptyList(),
    val status: String? = null,
)

/** ما جرى على الحساب حتى الآن */
@Serializable
data class AccountFacts(
    @SerialName("first_login_at") val firstLoginAt: String? = null,
    @SerialName("last_login_at") val lastLoginAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("from_first") val fromFirst: Boolean = false,
    @SerialName("used_seconds") val usedSeconds: Long = 0,
    @SerialName("time_left") val timeLeft: Long? = null,
    @SerialName("used_bytes") val usedBytes: Long = 0,
    @SerialName("data_left") val dataLeft: Long? = null,
    @SerialName("bound_mac") val boundMac: String? = null,
)

@Serializable
data class AccountForm(
    val account: AccountValues = AccountValues(),
    val facts: AccountFacts? = null,
    val routers: List<IdName> = emptyList(),
    @SerialName("time_units") val timeUnits: List<KeyLabel> = emptyList(),
    @SerialName("data_units") val dataUnits: List<KeyLabel> = emptyList(),
    @SerialName("rate_units") val rateUnits: List<KeyLabel> = emptyList(),
    @SerialName("code_case") val codeCase: String = "none",
)

/** خيارات الأرقام المختصرة */
@Serializable
data class ShortOptions(
    val modes: List<KeyLabel> = emptyList(),
    val min: Int = 3,
    val max: Int = 16,
    @SerialName("max_password") val maxPassword: Int = 16,
)

@Serializable data class ImportGuess(val username: Int = 0, val password: Int = -1, val serial: Int = -1, val header: Boolean = false)

/** ما قرأه الخادم من الملف أو النص الملصق */
@Serializable
data class ImportPreview(
    val token: String = "",
    val rows: Int = 0,
    val columns: Int = 1,
    val preview: List<List<String>> = emptyList(),
    val guess: ImportGuess = ImportGuess(),
    val categories: List<IdName> = emptyList(),
    val short: ShortOptions = ShortOptions(),
)

@Serializable
data class ShortBatch(
    val id: Long = 0,
    val name: String = "",
    val category: String = "",
    val total: Int = 0,
    @SerialName("with_short") val withShort: Int = 0,
)

@Serializable data class ShortLength(val length: Int = 0, val count: Int = 0)

@Serializable
data class ShortLookup(
    val found: Boolean = false,
    val id: Long = 0,
    val username: String = "",
    @SerialName("short_code") val shortCode: String? = null,
    @SerialName("short_password") val shortPassword: String? = null,
    val category: String = "",
)

@Serializable
data class ShortenerData(
    val total: Int = 0,
    @SerialName("with_short") val withShort: Int = 0,
    val lengths: List<ShortLength> = emptyList(),
    val batches: List<ShortBatch> = emptyList(),
    val categories: List<IdName> = emptyList(),
    val short: ShortOptions = ShortOptions(),
    val lookup: ShortLookup? = null,
)

/** حقل إعداد: رقم، اختيار، تبديل، أو نص */
@Serializable
data class SettingField(
    val key: String = "",
    val name: String = "",
    val label: Prose = "",
    val type: String = "text",
    val value: String = "",
    val choices: List<KeyLabel> = emptyList(),
    val min: Int? = null,
    val max: Int? = null,
    val suffix: String = "",
    val ltr: Boolean = false,
    /** يظهر الحقل فقط حين يكون مفتاح التبديل المسمّى هنا مفعّلاً */
    @SerialName("when") val showWhen: String? = null,
    /** مثال يظهر داخل الحقل الفارغ */
    val placeholder: String = "",
    /** تنبيه تحت الحقل، مثل قناة إرسال لم تُضبط بعد */
    val warn: String? = null,
    /** صفحة ضبط هذه القناة: telegram أو sms */
    val open: String? = null,
)

@Serializable data class SettingNotice(val level: String = "info", val text: String = "")

/** إعدادات يصفها الخادم: حقول مسطّحة، أو أقسام لكل منها حقوله */
@Serializable
data class ModuleSettings(
    val module: String = "",
    val title: Prose = "",
    val fields: List<SettingField> = emptyList(),
    val notice: SettingNotice? = null,
    val sections: List<SettingsSection> = emptyList(),
    val badge: SettingBadge? = null,
    /** أسماء تُرسل مع الحفظ بقيمة 1: بدونها يعدّ الخادم أقسامها غير مرسلة ولا يغيّرها */
    val forms: List<String> = emptyList(),
) {
    /** كل الحقول، من الأقسام إن وُجدت */
    val all: List<SettingField> get() = fields + sections.flatMap { it.fields }
}
