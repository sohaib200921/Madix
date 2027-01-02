package com.madixnexus.desktop.data

import com.madixnexus.desktop.core.Prose
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// ---------------------------------------------------------------------
// مشتركة
// ---------------------------------------------------------------------

@Serializable data class IdName(val id: Long = 0, val name: String = "")
@Serializable data class KeyLabel(val key: String = "", val label: String = "")

@Serializable
data class UserInfo(
    val id: Long = 0,
    val name: String = "",
    val username: String = "",
    @SerialName("is_owner") val isOwner: Boolean = false,
    val permissions: List<String> = emptyList(),
    /** تبويبات مركز المتابعة المتاحة (فارغة حين لا تظهر الصفحة) */
    @SerialName("ops_tabs") val opsTabs: List<String> = emptyList(),
)

@Serializable
data class NetworkInfo(
    /** فرق توقيت الشبكة عن UTC بالثواني (من الخادم 2.9.0) */
    val tz: Int? = null,
    val name: String = "",
    val logo: String = "",
    val currency: String = "₪",
    val phone: String = "",
    val primary: String = "",
    val accent: String = "",
    val oled: Boolean = false,
    /** خلفية صفحات التطبيقين من صفحة التصاميم (خادم 2.8.0 فأحدث) */
    val backdrop: BackdropInfo? = null,
)

/** لون الخلفية (white، plain، tinted) وملمسها (none، mesh، dots...) كما في الموقع */
@Serializable
data class AppBackdrop(val background: String = "white", val texture: String = "mesh")

@Serializable
data class BackdropInfo(
    val windows: AppBackdrop = AppBackdrop(),
    val android: AppBackdrop = AppBackdrop(),
    /** اللون الثاني الذي يُرسم به الملمس مع لون الهوية، في الوضعين الفاتح والداكن */
    val accent2: String = "",
    @SerialName("accent2_dark") val accent2Dark: String = "",
)

@Serializable
data class Info(
    val platform: Boolean = false,
    val tenant: String? = null,
    val api: Int = 1,
    val login: String = "network",
    val features: List<String> = emptyList(),
    val version: String = "",
    val network: NetworkInfo? = null,
    /** استعادة كلمة المرور متاحة من الموقع (خادم 2.8.0 فأحدث) */
    val forgot: Boolean = false,
    /** ما تصل به رموز الاستعادة داخل التطبيق: phone وemail؛ null: خادم أقدم، والاستعادة من صفحة الموقع */
    val recovery: List<String>? = null,
    /** التصميم الافتراضي لكل تطبيق من لوحة المسؤول (خادم 2.14.0 فأحدث) */
    val designs: AppDesigns? = null,
)

@Serializable
data class AppDesigns(val windows: String = "")

/**
 * خطوة في تحقق برمز (خادم 2.10.0): استعادة كلمة المرور، وتغيير رقم الهاتف أو البريد.
 * [flow] رمز الخطوة المختوم يُعاد مع التالية، و[to] وجهة الرمز مخفي وسطها، و[wait] ثوانٍ قبل إعادة الإرسال، و[other] الوجهة المسجّلة الأخرى.
 */
@Serializable
data class CodeStep(
    val step: String = "",
    val flow: String = "",
    val channel: String? = null,
    val to: String = "",
    val wait: Int = 60,
    val sent: Boolean = true,
    val other: CodeRoute? = null,
    val username: String = "",
    val value: String = "",
    val message: String = "",
)

@Serializable data class CodeRoute(val channel: String = "", val to: String = "")

@Serializable
data class LoginResult(
    val token: String = "",
    val tenant: String? = null,
    val user: UserInfo = UserInfo(),
    val network: NetworkInfo = NetworkInfo(),
    @SerialName("device_id") val deviceId: Long? = null,
    @SerialName("device_token") val deviceToken: String? = null,
)

@Serializable data class NetworkChoice(val slug: String = "", val name: String = "", val usable: Boolean = true, val owner: Boolean = false)
@Serializable data class Me(val user: UserInfo = UserInfo(), val network: NetworkInfo = NetworkInfo(), val alerts: Int = 0)

// ---------------------------------------------------------------------
// لوحة التحكم وأجهزة MikroTik والجلسات
// ---------------------------------------------------------------------

@Serializable
data class Kpi(
    val online: Int = 0,
    @SerialName("online_hotspot") val onlineHotspot: Int = 0,
    @SerialName("online_ppp") val onlinePpp: Int = 0,
    @SerialName("routers_total") val routersTotal: Int = 0,
    @SerialName("routers_online") val routersOnline: Int = 0,
    @SerialName("cards_available") val cardsAvailable: Int = 0,
    @SerialName("cards_active") val cardsActive: Int = 0,
    @SerialName("cards_sold") val cardsSold: Int = 0,
    @SerialName("activated_today") val activatedToday: Int = 0,
    @SerialName("subs_total") val subsTotal: Int = 0,
    @SerialName("subs_active") val subsActive: Int = 0,
    @SerialName("subs_expiring") val subsExpiring: Int = 0,
    @SerialName("subs_expired") val subsExpired: Int = 0,
    val financial: Boolean = false,
    @SerialName("sales_today") val salesToday: Double = 0.0,
    @SerialName("collected_today") val collectedToday: Double = 0.0,
    val debts: Double = 0.0,
)

@Serializable data class HourPoint(val hour: String = "", val value: Double = 0.0)
@Serializable data class DatePoint(val date: String = "", val value: Double = 0.0)
@Serializable data class KeyPoint(val key: String = "", val value: Double = 0.0)

@Serializable
data class RouterRow(
    val id: Long = 0,
    val name: String = "",
    val status: String = "",
    val cpu: Int? = null,
    val memory: Int? = null,
    val hotspot: Int = 0,
    val ppp: Int = 0,
    @SerialName("last_seen") val lastSeen: String? = null,
    val area: String? = null,
    @SerialName("area_id") val areaId: Long? = null,
    val host: String? = null,
    val model: String? = null,
    val version: String? = null,
    val uptime: Long? = null,
    val rx: Long? = null,
    val tx: Long? = null,
    @SerialName("last_error") val lastError: String? = null,
    val identity: String? = null,
    val serial: String? = null,
    val architecture: String? = null,
    @SerialName("cpu_count") val cpuCount: Int? = null,
    @SerialName("memory_total") val memoryTotal: Long? = null,
    @SerialName("hdd_total") val hddTotal: Long? = null,
    @SerialName("hdd_free") val hddFree: Long? = null,
    val temperature: Double? = null,
    val voltage: Double? = null,
    val wan: String? = null,
    @SerialName("status_since") val statusSince: String? = null,
    val active: Boolean = true,
    val site: String? = null,
    @SerialName("pending_tasks") val pendingTasks: Int = 0,
    val connecting: Boolean = false,
) {
    val online: Boolean get() = status == "online"
}

@Serializable
data class AlertRow(
    val id: Long = 0,
    val type: String = "",
    val level: String = "info",
    val title: Prose = "",
    val message: Prose? = null,
    val read: Boolean = false,
    @SerialName("type_label") val typeLabel: String? = null,
    @SerialName("router_id") val routerId: Long? = null,
    val router: String? = null,
    val ref: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class Dashboard(
    val kpi: Kpi = Kpi(),
    val online24: List<HourPoint> = emptyList(),
    val sales7: List<DatePoint> = emptyList(),
    val routers: List<RouterRow> = emptyList(),
    val alerts: List<AlertRow> = emptyList(),
    val unread: Int = 0,
    /** الترتيب حسب حالة الشبكة (null بلا الأبراج والمواقع) */
    val focus: DashFocus? = null,
)

/** لوحة التحكم حسب حالة الشبكة: التفضيل، والحالة (incident أو busy أو normal) وأسماء الأجهزة */
@Serializable
data class DashFocus(
    val enabled: Boolean = false,
    val state: String = "normal",
    val count: Int = 0,
    val names: List<String> = emptyList(),
    /** اشتراكات فعّالة على الأجهزة المنقطعة */
    val affected: Int? = null,
)

@Serializable
data class SessionRow(
    val id: Long = 0,
    val service: String = "",
    val username: String = "",
    val owner: String? = null,
    @SerialName("card_id") val cardId: Long? = null,
    @SerialName("sub_id") val subId: Long? = null,
    val category: String? = null,
    val router: String? = null,
    @SerialName("router_id") val routerId: Long? = null,
    val mac: String? = null,
    val ip: String? = null,
    val device: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("stopped_at") val stoppedAt: String? = null,
    val uptime: Long = 0,
    @SerialName("bytes_in") val bytesIn: Long = 0,
    @SerialName("bytes_out") val bytesOut: Long = 0,
    @SerialName("stop_reason") val stopReason: String? = null,
)

@Serializable data class Metric(val time: String = "", val cpu: Double = 0.0, val users: Double = 0.0)
@Serializable
data class RouterCan(
    val reboot: Boolean = false,
    val disconnect: Boolean = false,
    val manage: Boolean = false,
    val control: Boolean = false,
    val push: Boolean = false,
)

@Serializable
data class RouterDetail(
    val router: RouterRow = RouterRow(),
    val sessions: List<SessionRow> = emptyList(),
    val metrics: List<Metric> = emptyList(),
    val can: RouterCan = RouterCan(),
    val admin: RouterAdmin = RouterAdmin(),
)

@Serializable data class RoutersList(val items: List<RouterRow> = emptyList(), @SerialName("can_manage") val canManage: Boolean = false)

@Serializable
data class SessionsPage(
    val items: List<SessionRow> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val hotspot: Int = 0,
    val ppp: Int = 0,
    val routers: List<IdName> = emptyList(),
)

@Serializable data class AlertType(val key: String = "", val label: String = "", val count: Int = 0, val unread: Int = 0)

@Serializable
data class AlertsPage(
    val items: List<AlertRow> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val unread: Int = 0,
    val read: Int = 0,
    val types: List<AlertType> = emptyList(),
)

@Serializable data class NameColorValue(val name: String = "", val color: String = "#2563eb", val value: Double = 0.0)
@Serializable data class TopCategory(val name: String = "", val total: Double = 0.0, val qty: Int = 0)

@Serializable
data class Report(
    val period: String = "month",
    val label: String = "",
    val from: String? = null,
    val financial: Boolean = false,
    @SerialName("cards_activated") val cardsActivated: Int = 0,
    @SerialName("cards_generated") val cardsGenerated: Int = 0,
    @SerialName("subs_new") val subsNew: Int = 0,
    @SerialName("subs_renewed") val subsRenewed: Int = 0,
    val sessions: Int = 0,
    val traffic: Long = 0,
    @SerialName("by_category") val byCategory: List<NameColorValue> = emptyList(),
    @SerialName("sales_total") val salesTotal: Double = 0.0,
    @SerialName("sales_count") val salesCount: Int = 0,
    @SerialName("sales_qty") val salesQty: Int = 0,
    val collected: Double = 0.0,
    @SerialName("sub_payments") val subPayments: Double = 0.0,
    val series: List<KeyPoint> = emptyList(),
    @SerialName("top_categories") val topCategories: List<TopCategory> = emptyList(),
)

// ---------------------------------------------------------------------
// الكروت والفئات والدفعات
// ---------------------------------------------------------------------

@Serializable
data class CardRow(
    val id: Long = 0,
    val username: String = "",
    val password: String = "",
    @SerialName("short_code") val shortCode: String? = null,
    val status: String = "",
    val disabled: Boolean = false,
    val category: String = "",
    val color: String = "#2563eb",
    @SerialName("category_id") val categoryId: Long = 0,
    val batch: String? = null,
    @SerialName("batch_id") val batchId: Long? = null,
    val distributor: String? = null,
    val printed: Boolean = false,
    @SerialName("first_login") val firstLogin: String? = null,
    @SerialName("last_login") val lastLogin: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("ended_at") val endedAt: String? = null,
    @SerialName("used_seconds") val usedSeconds: Long = 0,
    @SerialName("used_bytes") val usedBytes: Long = 0,
    @SerialName("created_at") val createdAt: String? = null,
    val price: Double? = null,
    @SerialName("sale_price") val salePrice: Double? = null,
    @SerialName("sold_at") val soldAt: String? = null,
    @SerialName("bound_mac") val boundMac: String? = null,
    @SerialName("last_mac") val lastMac: String? = null,
    @SerialName("last_ip") val lastIp: String? = null,
    @SerialName("last_device") val lastDevice: String? = null,
    @SerialName("last_router") val lastRouter: String? = null,
    val router: String? = null,
    val device: String? = null,
    val notes: String? = null,
    @SerialName("time_limit") val timeLimit: Long? = null,
    @SerialName("data_limit") val dataLimit: Long? = null,
    val validity: Long? = null,
    @SerialName("time_left") val timeLeft: Long? = null,
    @SerialName("data_left") val dataLeft: Long? = null,
    @SerialName("until_expiry") val untilExpiry: Long? = null,
    @SerialName("block_reason") val blockReason: String? = null,
    val online: Int = 0,
)

@Serializable data class CardCounts(val new: Int = 0, val sold: Int = 0, val active: Int = 0, val expired: Int = 0, val depleted: Int = 0, val available: Int? = null, val disabled: Int? = null)

@Serializable
data class CardsPage(
    val items: List<CardRow> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val counts: CardCounts = CardCounts(),
)

@Serializable data class CardCan(val actions: Boolean = false, val password: Boolean = false, val delete: Boolean = false)
@Serializable data class CardDetail(val card: CardRow = CardRow(), val sessions: List<SessionRow> = emptyList(), val can: CardCan = CardCan())
@Serializable data class CardList(val items: List<CardRow> = emptyList())
@Serializable data class LookupMatch(val type: String = "", val id: Long = 0)
@Serializable data class LookupResult(val match: LookupMatch? = null, val items: List<CardRow> = emptyList())

@Serializable
data class Category(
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
)
@Serializable data class CategoriesList(val items: List<Category> = emptyList())

@Serializable
data class Batch(
    val id: Long = 0,
    val name: String = "",
    val category: String = "",
    @SerialName("category_id") val categoryId: Long = 0,
    val color: String = "#2563eb",
    val source: String = "",
    val notes: String? = null,
    val cards: Int = 0,
    /** الجديدة غير المعطّلة، كما في صفحة الدفعات */
    val available: Int = 0,
    val used: Int = 0,
    val printed: Int = 0,
    @SerialName("short_codes") val shortCodes: Int = 0,
    val employee: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class BatchInfo(
    val id: Long = 0,
    val name: String = "",
    val notes: String? = null,
    val category: String = "",
    @SerialName("category_id") val categoryId: Long = 0,
    val color: String? = null,
    val price: Double = 0.0,
    val source: String = "",
    val quantity: Int = 0,
    val employee: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class BatchStats(
    val total: Int = 0,
    val available: Int = 0,
    val sold: Int = 0,
    val active: Int = 0,
    val ended: Int = 0,
    val disabled: Int = 0,
    val printed: Int = 0,
    @SerialName("short_codes") val shortCodes: Int = 0,
    @SerialName("first_id") val firstId: Long = 0,
    @SerialName("last_id") val lastId: Long = 0,
    val bytes: Long = 0,
    val seconds: Long = 0,
)

/** من أول كروت الدفعة: كلمة المرور لمن يملك صلاحية رؤيتها، و«نفس الاسم» حين تطابق اسم المستخدم كما في الموقع */
@Serializable
data class BatchCard(
    val id: Long = 0,
    val username: String = "",
    val password: String? = null,
    val same: Boolean = false,
    @SerialName("short_code") val shortCode: String? = null,
    @SerialName("short_password") val shortPassword: String? = null,
    @SerialName("has_short_password") val hasShortPassword: Boolean = false,
    val status: String = "",
    val disabled: Boolean = false,
)

@Serializable
data class BatchCan(
    val manage: Boolean = false,
    val delete: Boolean = false,
    val export: Boolean = false,
    val print: Boolean = false,
    val short: Boolean = false,
    val sell: Boolean = false,
    val passwords: Boolean = false,
)

/** صفحة الدفعة؛ دفعة الحساب الخاص تعيد رقم كرته فقط (account) لأنها تُدار من شاشة الحساب */
@Serializable
data class BatchDetail(
    val batch: BatchInfo? = null,
    val stats: BatchStats = BatchStats(),
    /** كروت مستخدمة أو مباعة: حذف الدفعة يحتاج تأكيد الحذف القسري */
    val locked: Int = 0,
    val sample: List<BatchCard> = emptyList(),
    val routers: List<IdName> = emptyList(),
    val linked: List<Long> = emptyList(),
    /** أجهزة باقة الدفعة إن كانت الباقة مقيّدة بأجهزة محددة */
    @SerialName("category_routers") val categoryRouters: List<Long> = emptyList(),
    val can: BatchCan = BatchCan(),
    val account: Long? = null,
)

@Serializable
data class BatchesPage(
    val items: List<Batch> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
)

@Serializable
data class GenerateDefaults(
    @SerialName("username_length") val usernameLength: Int = 8,
    val charset: String = "digits",
    @SerialName("password_mode") val passwordMode: String = "same",
    @SerialName("password_length") val passwordLength: Int = 4,
)

@Serializable
data class GenerateOptions(
    val charsets: List<KeyLabel> = emptyList(),
    val max: Int = 20000,
    @SerialName("short_min") val shortMin: Int = 3,
    @SerialName("short_max") val shortMax: Int = 16,
    val defaults: GenerateDefaults = GenerateDefaults(),
)

@Serializable
data class MonitorCounts(val active: Int = 0, val online: Int = 0, val ended: Int = 0, val wrong: Int = 0)

@Serializable
data class WrongLogin(
    val id: Long = 0,
    @SerialName("created_at") val createdAt: String? = null,
    val router: String? = null,
    val login: String = "",
    val mac: String? = null,
    val ip: String? = null,
    val device: String? = null,
    val reason: String = "",
    @SerialName("card_id") val cardId: Long? = null,
    @SerialName("card_username") val cardUsername: String? = null,
    @SerialName("mac_attempts") val macAttempts: Int = 0,
    @SerialName("mac_blocked") val macBlocked: Boolean = false,
)

@Serializable
data class MonitorCard(
    val id: Long = 0,
    val username: String = "",
    val password: String = "",
    val status: String = "",
    val disabled: Boolean = false,
    val category: String = "",
    val color: String = "#2563eb",
    val distributor: String? = null,
    @SerialName("first_login") val firstLogin: String? = null,
    @SerialName("last_login") val lastLogin: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("ended_at") val endedAt: String? = null,
    @SerialName("used_seconds") val usedSeconds: Long = 0,
    @SerialName("used_bytes") val usedBytes: Long = 0,
    @SerialName("last_mac") val lastMac: String? = null,
    val router: String? = null,
    val device: String? = null,
    val online: Boolean = false,
    @SerialName("time_limit") val timeLimit: Long? = null,
    @SerialName("data_limit") val dataLimit: Long? = null,
    @SerialName("time_left") val timeLeft: Long? = null,
    @SerialName("data_left") val dataLeft: Long? = null,
    @SerialName("until_expiry") val untilExpiry: Long? = null,
)

@Serializable data class MonitorCan(val delete: Boolean = false, val block: Boolean = false)

@Serializable
data class MonitorPage(
    val items: List<JsonObject> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val tab: String = "active",
    val counts: MonitorCounts = MonitorCounts(),
    val sorts: List<KeyLabel> = emptyList(),
    val categories: List<IdName> = emptyList(),
    val routers: List<IdName> = emptyList(),
    val can: MonitorCan = MonitorCan(),
)

// ---------------------------------------------------------------------
// المشتركون والباقات
// ---------------------------------------------------------------------

@Serializable
data class SubscriberRow(
    val id: Long = 0,
    val name: String = "",
    val phone: String? = null,
    val username: String = "",
    val plan: String? = null,
    @SerialName("plan_id") val planId: Long? = null,
    val service: String = "",
    val area: String? = null,
    val router: String? = null,
    val status: String = "active",
    val state: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("days_left") val daysLeft: Int? = null,
    @SerialName("plan_days") val planDays: Int? = null,
    val balance: Double = 0.0,
    val online: Boolean = false,
    val phone2: String? = null,
    @SerialName("national_id") val nationalId: String? = null,
    val address: String? = null,
    val password: String? = null,
    @SerialName("plan_price") val planPrice: Double? = null,
    @SerialName("static_ip") val staticIp: String? = null,
    @SerialName("lock_mac") val lockMac: Boolean = false,
    @SerialName("bound_mac") val boundMac: String? = null,
    @SerialName("last_mac") val lastMac: String? = null,
    @SerialName("last_ip") val lastIp: String? = null,
    @SerialName("last_device") val lastDevice: String? = null,
    @SerialName("last_online") val lastOnline: String? = null,
    @SerialName("area_id") val areaId: Long? = null,
    @SerialName("router_id") val routerId: Long? = null,
    @SerialName("site_id") val siteId: Long? = null,
    val site: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("block_reason") val blockReason: String? = null,
)

@Serializable
data class SubscriberCounts(
    val all: Int = 0, val active: Int = 0, val expiring: Int = 0, val expired: Int = 0,
    val suspended: Int = 0, val new: Int = 0, val online: Int = 0, val debt: Int = 0,
)

@Serializable
data class SubscribersPage(
    val items: List<SubscriberRow> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val counts: SubscriberCounts = SubscriberCounts(),
)

@Serializable
data class Transaction(
    val id: Long = 0,
    val type: String = "",
    val amount: Double = 0.0,
    val plan: String? = null,
    val from: String? = null,
    val to: String? = null,
    val method: String? = null,
    val notes: String? = null,
    val employee: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable data class PlanLite(val id: Long = 0, val name: String = "", val price: Double = 0.0, val days: Int = 30, val service: String = "")
@Serializable data class SubscriberCan(val manage: Boolean = false, val renew: Boolean = false, val payments: Boolean = false, val status: Boolean = false, val delete: Boolean = false)

@Serializable
data class SubscriberDetail(
    val subscriber: SubscriberRow = SubscriberRow(),
    val transactions: List<Transaction> = emptyList(),
    val sessions: List<SessionRow> = emptyList(),
    val plans: List<PlanLite> = emptyList(),
    val methods: List<KeyLabel> = emptyList(),
    val can: SubscriberCan = SubscriberCan(),
)

@Serializable
data class SubscriberOptions(
    val plans: List<PlanLite> = emptyList(),
    val areas: List<IdName> = emptyList(),
    val routers: List<IdName> = emptyList(),
    val sites: List<IdName> = emptyList(),
    val methods: List<KeyLabel> = emptyList(),
)

@Serializable
data class Plan(
    val id: Long = 0,
    val name: String = "",
    val service: String = "",
    val price: Double = 0.0,
    val days: Int = 0,
    @SerialName("rate_down") val rateDown: String? = null,
    @SerialName("rate_up") val rateUp: String? = null,
    @SerialName("data_limit") val dataLimit: Long? = null,
    @SerialName("shared_users") val sharedUsers: Int? = null,
    val active: Boolean = true,
    val subscribers: Int = 0,
    val notes: String? = null,
    @SerialName("burst_rate_up") val burstRateUp: String? = null,
    @SerialName("burst_rate_down") val burstRateDown: String? = null,
    @SerialName("burst_threshold_up") val burstThresholdUp: String? = null,
    @SerialName("burst_threshold_down") val burstThresholdDown: String? = null,
    @SerialName("burst_time") val burstTime: Int? = null,
    @SerialName("fup_rate_up") val fupRateUp: String? = null,
    @SerialName("fup_rate_down") val fupRateDown: String? = null,
    @SerialName("local_address") val localAddress: String? = null,
    @SerialName("address_pool") val addressPool: String? = null,
    @SerialName("dns_server") val dnsServer: String? = null,
    val sort: Int = 0,
)
// الاستيراد الذكي للمشتركين ------------------------------------------------

@Serializable data class ImportAi(val offered: Boolean = false, val ok: Boolean = false, val state: String = "")

@Serializable
data class SmartImportInfo(
    val plans: List<IdName> = emptyList(),
    val routers: List<IdName> = emptyList(),
    /** موظف بأجهزة محددة لا يضيف مشتركاً بلا جهاز */
    @SerialName("router_required") val routerRequired: Boolean = false,
    val ai: ImportAi = ImportAi(),
    @SerialName("max_rows") val maxRows: Int = 300,
    @SerialName("max_images") val maxImages: Int = 3,
)

@Serializable
data class ImportRow(
    val name: String = "",
    val phone: String = "",
    val username: String = "",
    val password: String = "",
    val plan: String = "",
    val expires: String = "",
    val address: String = "",
    val notes: String = "",
)
@Serializable data class ImportRows(val rows: List<ImportRow> = emptyList(), val source: String = "text")

/** الترتيب بالسحب من خادم 2.9.0 */
@Serializable data class PlansCan(val manage: Boolean = false, val order: Boolean = false)
@Serializable data class ManageCan(val manage: Boolean = false)
@Serializable data class PlansList(val items: List<Plan> = emptyList(), val can: PlansCan = PlansCan())

@Serializable data class Area(val id: Long = 0, val name: String = "", val notes: String? = null, val routers: Int = 0, val subscribers: Int = 0, val distributors: Int = 0)
@Serializable data class AreasList(val items: List<Area> = emptyList(), val can: ManageCan = ManageCan())

// ---------------------------------------------------------------------
// المبيعات والموزعون
// ---------------------------------------------------------------------

@Serializable
data class SaleRow(
    val id: Long = 0,
    val type: String = "",
    val category: String = "",
    val color: String = "#2563eb",
    val distributor: String? = null,
    @SerialName("distributor_id") val distributorId: Long? = null,
    val customer: String? = null,
    val quantity: Int = 0,
    @SerialName("unit_price") val unitPrice: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0,
    val paid: Double = 0.0,
    val status: String = "",
    val employee: String? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class SalesPage(
    val items: List<SaleRow> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("today_total") val todayTotal: Double = 0.0,
    @SerialName("today_qty") val todayQty: Int = 0,
    val summary: SalesSummary = SalesSummary(),
    val categories: List<IdName>? = null,
    val distributors: List<IdName>? = null,
    val employees: List<IdName>? = null,
)

@Serializable data class SalesSummary(val cards: Int = 0, val total: Double = 0.0, val paid: Double = 0.0, val ops: Int = 0)

@Serializable data class SaleCan(val cancel: Boolean = false)
@Serializable data class SaleDetail(val sale: SaleRow = SaleRow(), val cards: List<CardRow> = emptyList(), val can: SaleCan = SaleCan())
@Serializable data class SaleCategory(val id: Long = 0, val name: String = "", val price: Double = 0.0, val color: String = "#2563eb", val available: Int = 0)
@Serializable data class DistributorLite(val id: Long = 0, val name: String = "", val balance: Double = 0.0, val discount: Double = 0.0)
@Serializable data class SaleOptions(val categories: List<SaleCategory> = emptyList(), val distributors: List<DistributorLite> = emptyList())

/** الكروت المتاحة للبيع من كروت محددة في قائمة الكروت، لكل باقة */
@Serializable
data class SaleGroup(
    @SerialName("category_id") val categoryId: Long = 0,
    val name: String = "",
    val n: Int = 0,
    val price: Double = 0.0,
    val color: String? = null,
)

/** كروت محددة للبيع: عددها كلها، والمتاح منها مجمّعاً حسب الباقة (البيع يحتاج باقة واحدة) */
@Serializable data class SaleSelection(val count: Int = 0, val groups: List<SaleGroup> = emptyList())

@Serializable
data class DistributorRow(
    val id: Long = 0,
    val name: String = "",
    val phone: String? = null,
    val area: String? = null,
    val balance: Double = 0.0,
    val sold: Int = 0,
    val active: Boolean = true,
    val discount: Double = 0.0,
)
@Serializable data class DistributorsCan(val manage: Boolean = false, val payments: Boolean = false, val sell: Boolean = false)

@Serializable
data class DistributorsList(
    val items: List<DistributorRow> = emptyList(),
    val areas: List<IdName> = emptyList(),
    /** هدف الشهر العام؛ غائب من خادم لا يستقبل هدف الموزع وإعفاءه من التطبيق */
    @SerialName("default_target") val defaultTarget: Int? = null,
    val can: DistributorsCan = DistributorsCan(),
)

@Serializable
data class Distributor(
    val id: Long = 0,
    val name: String = "",
    val phone: String? = null,
    val address: String? = null,
    val area: String? = null,
    @SerialName("area_id") val areaId: Long? = null,
    @SerialName("discount_percent") val discountPercent: Double = 0.0,
    val balance: Double = 0.0,
    @SerialName("is_active") val isActive: Boolean = true,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("target_cards") val targetCards: Int? = null,
    @SerialName("commission_off") val commissionOff: Boolean = false,
)

@Serializable data class DistStats(val cards: Int = 0, val total: Double = 0.0, val ops: Int = 0, val paid: Double = 0.0)
@Serializable data class QtyRow(val name: String = "", val color: String = "#2563eb", val qty: Int = 0, val total: Double = 0.0, val sold: Int = 0, val used: Int = 0)
@Serializable data class StatementRow(val date: String? = null, val type: String = "", val ref: Long = 0, val description: Prose = "", val debit: Double = 0.0, val credit: Double = 0.0, val balance: Double = 0.0)
@Serializable data class DistCan(val manage: Boolean = false, val payments: Boolean = false, val export: Boolean = false)

@Serializable
data class DistributorDetail(
    val distributor: Distributor = Distributor(),
    val stats: DistStats = DistStats(),
    @SerialName("by_category") val byCategory: List<QtyRow> = emptyList(),
    val stock: List<QtyRow> = emptyList(),
    val statement: List<StatementRow> = emptyList(),
    val methods: List<KeyLabel> = emptyList(),
    val areas: List<IdName> = emptyList(),
    @SerialName("default_target") val defaultTarget: Int? = null,
    val can: DistCan = DistCan(),
)

// ---------------------------------------------------------------------
// الرسائل والمخزون
// ---------------------------------------------------------------------

@Serializable data class SmsTemplate(val id: Long = 0, val name: String = "", val body: String = "")
@Serializable data class SmsCan(val manage: Boolean = false, val log: Boolean = false)

@Serializable
data class SmsInfo(
    val configured: Boolean = false,
    val sender: String = "",
    val states: List<KeyLabel> = emptyList(),
    val placeholders: List<String> = emptyList(),
    val templates: List<SmsTemplate> = emptyList(),
    val plans: List<IdName> = emptyList(),
    val areas: List<IdName> = emptyList(),
    val routers: List<IdName> = emptyList(),
    val can: SmsCan = SmsCan(),
)

@Serializable
data class SmsRow(
    val id: Long = 0,
    val body: String = "",
    val kind: String = "",
    val audience: String? = null,
    val recipients: Int = 0,
    val sent: Int = 0,
    val failed: Int = 0,
    val segments: Int = 1,
    val status: String = "",
    val error: Prose? = null,
    val employee: String? = null,
    val scheduled: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable data class SmsStats(val sent: Int = 0, val failed: Int = 0, val units: Int = 0)

@Serializable
data class SmsPage(
    val items: List<SmsRow> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val stats: SmsStats? = null,
)

@Serializable data class SmsRecipient(val phone: String = "", val name: String? = null, val status: String = "", @SerialName("subscriber_id") val subscriberId: Long? = null)
@Serializable data class SmsDetailCan(val retry: Boolean = false)

@Serializable
data class SmsDetail(
    val message: SmsRow = SmsRow(),
    val recipients: List<SmsRecipient> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
    val segments: Int = 1,
    val can: SmsDetailCan = SmsDetailCan(),
)

@Serializable data class SmsAuto(val key: String = "", val label: String = "", val enabled: Boolean = false, val text: String = "")

/** الدولة التي تُرسل إليها الرسائل، ورمزها الدولي يُضاف للأرقام المحلية */
@Serializable data class SmsCountry(val code: String = "", val name: String = "", val en: String = "", val dial: String = "")

/** حقل من بيانات المزوّد؛ السري منها لا يعود من الخادم، و[stored] تعني أنه محفوظ هناك */
@Serializable
data class SmsProviderField(
    val key: String = "",
    val label: String = "",
    val secret: Boolean = false,
    val optional: Boolean = false,
    val multiline: Boolean = false,
    val max: Int = 500,
    val placeholder: String = "",
    val hint: String = "",
    val options: List<KeyLabel> = emptyList(),
    val value: String = "",
    val stored: Boolean = false,
)

@Serializable
data class SmsProvider(
    val id: String = "",
    val name: String = "",
    val site: String = "",
    /** TweetSMS: مفتاحه واسم المرسل في حقول الإعدادات الأساسية */
    val special: Boolean = false,
    /** بوابة يصف المستخدم طلبها بنفسه */
    val custom: Boolean = false,
    /** فارغة: يعمل في كل الدول */
    val countries: List<String> = emptyList(),
    val fields: List<SmsProviderField> = emptyList(),
)

@Serializable
data class SmsSettings(
    @SerialName("has_key") val hasKey: Boolean = false,
    val sender: String = "",
    @SerialName("remind_days") val remindDays: Int = 3,
    val auto: List<SmsAuto> = emptyList(),
    val placeholders: List<String> = emptyList(),
    val templates: List<SmsTemplate> = emptyList(),
    /** null: خادم أقدم لا يعرف إلا TweetSMS */
    val enabled: Boolean? = null,
    val configured: Boolean = false,
    /** ما ينقص ليكتمل ضبط المزوّد */
    val missing: List<String> = emptyList(),
    val country: String = "",
    val provider: String = "",
    val countries: List<SmsCountry> = emptyList(),
    val providers: List<SmsProvider> = emptyList(),
) {
    /** المزوّد المختار؛ null في خادم أقدم */
    val current: SmsProvider? get() = providers.firstOrNull { it.id == provider }
    /** هل الإرسال جاهز: يعرفه الخادم الجديد، وفي الأقدم وجود المفتاح */
    val ready: Boolean get() = if (providers.isEmpty()) hasKey else configured
}

@Serializable data class PickedSub(val id: String = "", val label: String = "", val sub: String = "", val phone: String = "")
@Serializable data class PickList(val items: List<PickedSub> = emptyList())
@Serializable data class SubLookup(val id: Long = 0, val name: String = "", val username: String = "", val phone: String? = null)
@Serializable data class SubLookupList(val items: List<SubLookup> = emptyList())

@Serializable
data class InventoryRow(
    val id: Long = 0,
    val name: String = "",
    val sku: String? = null,
    val category: String = "",
    @SerialName("category_label") val categoryLabel: String = "",
    val unit: String = "",
    @SerialName("unit_key") val unitKey: String = "piece",
    val qty: Double = 0.0,
    @SerialName("min_qty") val minQty: Double? = null,
    val low: Boolean = false,
    val serial: Boolean = false,
    val cost: Double? = null,
    val active: Boolean = true,
    val installed: Int = 0,
    val faulty: Int = 0,
    @SerialName("last_move") val lastMove: String? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable data class InventorySummary(val items: Int = 0, val value: Double = 0.0, val low: Int = 0, val installed: Int = 0, val faulty: Int = 0)
@Serializable
data class InventoryList(
    val items: List<InventoryRow> = emptyList(),
    val categories: List<KeyLabel> = emptyList(),
    val units: List<KeyLabel> = emptyList(),
    val summary: InventorySummary = InventorySummary(),
    val inactive: Int = 0,
    val can: ManageCan = ManageCan(),
)

@Serializable
data class Movement(
    val id: Long = 0,
    val type: String = "",
    val label: String = "",
    val item: String? = null,
    @SerialName("item_id") val itemId: Long = 0,
    val unit: String? = null,
    val qty: Double = 0.0,
    val balance: Double? = null,
    @SerialName("unit_cost") val unitCost: Double? = null,
    val serial: String? = null,
    @SerialName("unit_id") val unitId: Long? = null,
    val subscriber: String? = null,
    val site: String? = null,
    val receiver: String? = null,
    val notes: Prose? = null,
    val employee: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class InvUnit(
    val id: Long = 0,
    @SerialName("item_id") val itemId: Long = 0,
    val item: String? = null,
    val serial: String = "",
    val mac: String? = null,
    val status: String = "stock",
    @SerialName("status_label") val statusLabel: String = "",
    val site: String? = null,
    @SerialName("site_id") val siteId: Long? = null,
    val subscriber: String? = null,
    @SerialName("subscriber_id") val subscriberId: Long? = null,
    @SerialName("subscriber_username") val subscriberUsername: String? = null,
    val router: String? = null,
    @SerialName("router_id") val routerId: Long? = null,
    val notes: String? = null,
    @SerialName("installed_at") val installedAt: String? = null,
    @SerialName("unit_cost") val unitCost: Double? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable data class InvStats(val received: Double = 0.0, val issued: Double = 0.0, val damaged: Double = 0.0)

@Serializable
data class InventoryDetail(
    val item: InventoryRow = InventoryRow(),
    val movements: List<Movement> = emptyList(),
    val units: List<InvUnit> = emptyList(),
    @SerialName("unit_counts") val unitCounts: Map<String, Int> = emptyMap(),
    val stats: InvStats = InvStats(),
    val types: List<KeyLabel> = emptyList(),
    val statuses: List<KeyLabel> = emptyList(),
    val categories: List<KeyLabel> = emptyList(),
    @SerialName("units_list") val unitsList: List<KeyLabel> = emptyList(),
    val sites: List<IdName> = emptyList(),
    val routers: List<IdName> = emptyList(),
    val can: ManageCan = ManageCan(),
)

@Serializable
data class UnitsPage(
    val items: List<InvUnit> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val counts: Map<String, Int> = emptyMap(),
    val statuses: List<KeyLabel> = emptyList(),
    @SerialName("item_list") val itemList: List<IdName> = emptyList(),
    val sites: List<IdName> = emptyList(),
    val can: ManageCan = ManageCan(),
)

@Serializable
data class UnitDetail(
    val unit: InvUnit = InvUnit(),
    val history: List<Movement> = emptyList(),
    val sites: List<IdName> = emptyList(),
    val routers: List<IdName> = emptyList(),
    val can: ManageCan = ManageCan(),
)

@Serializable
data class MovesPage(
    val items: List<Movement> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val from: String = "",
    val to: String = "",
    val totals: Map<String, Int> = emptyMap(),
    val types: List<KeyLabel> = emptyList(),
    @SerialName("issued_value") val issuedValue: Double = 0.0,
    @SerialName("item_list") val itemList: List<IdName>? = null,
    val employees: List<IdName>? = null,
    val sites: List<IdName>? = null,
)

// ---------------------------------------------------------------------
// الحساب والشبكات
// ---------------------------------------------------------------------

@Serializable
data class AccountInfo(
    val id: Long = 0,
    val name: String = "",
    val username: String = "",
    val phone: String = "",
    val email: String = "",
    @SerialName("is_owner") val isOwner: Boolean = false,
    @SerialName("two_factor") val twoFactor: Boolean = false,
    @SerialName("last_login_at") val lastLoginAt: String? = null,
    @SerialName("last_login_ip") val lastLoginIp: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    /** الرقم والبريد يتغيّران برموز التحقق لا مع الحفظ (خادم 2.10.0) */
    @SerialName("verify_contact") val verifyContact: Boolean = false,
)

@Serializable
data class DeviceSession(
    val id: Long = 0,
    val name: String = "",
    val platform: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("last_used_at") val lastUsedAt: String? = null,
    @SerialName("last_ip") val lastIp: String? = null,
    val current: Boolean = false,
)

@Serializable data class LoginEntry(val summary: Prose = "", val ip: String? = null, @SerialName("created_at") val createdAt: String? = null)

@Serializable
data class Account(
    val account: AccountInfo = AccountInfo(),
    val sessions: List<DeviceSession> = emptyList(),
    val trusted: List<DeviceSession> = emptyList(),
    val logins: List<LoginEntry> = emptyList(),
    /** ربط حساب الموظف بأوامر تيليجرام؛ null: خادم أقدم */
    val telegram: AccountTelegram? = null,
    /** مفاتيح المرور؛ null: خادم أقدم، أو بلا نطاق باسمه */
    val passkeys: List<PasskeyItem>? = null,
)

/** مفتاح مرور في الحساب. synced: ينتقل مع حساب صاحبه إلى هاتفه الجديد */
@Serializable
data class PasskeyItem(
    val id: Long = 0,
    val name: String = "",
    val synced: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("last_used_at") val lastUsedAt: String? = null,
)

/** ربط الموظف بأوامر التنفيذ من تيليجرام */
@Serializable
data class AccountTelegram(
    val linked: Boolean = false,
    /** الأوامر مفعّلة على الشبكة والبوت مضبوط */
    val enabled: Boolean = false,
    val name: String = "",
    @SerialName("linked_at") val linkedAt: String? = null,
    @SerialName("last_used_at") val lastUsedAt: String? = null,
    val bot: String = "",
)

@Serializable data class NetworkItem(val id: Long = 0, val slug: String = "", val name: String = "", val usable: Boolean = true, val current: Boolean = false)
@Serializable data class NetworksList(val items: List<NetworkItem> = emptyList())

// ---------------------------------------------------------------------
// الطاقة والانقطاعات والصيانة
// ---------------------------------------------------------------------

/** hot: أجهزة تجاوزت حد الحرارة؛ null في خادم لا يراقبها */
@Serializable data class PowerCounts(val ok: Int = 0, val warn: Int = 0, val crit: Int = 0, val unsupported: Int = 0, val hot: Int? = null)

@Serializable
data class PowerRow(
    val id: Long = 0,
    val name: String = "",
    val site: String? = null,
    val status: String = "",
    val state: String = "none",
    val voltage: Double? = null,
    val temperature: Double? = null,
    val warn: Double? = null,
    val crit: Double? = null,
    val min24: Double? = null,
    val max24: Double? = null,
    val spark: List<Double> = emptyList(),
    val eta: Long? = null,
    /** حالة الحرارة: ok وwarn وcrit؛ null بلا قراءة */
    @SerialName("t_state") val heat: String? = null,
    @SerialName("t_max24") val heatMax24: Double? = null,
    /** حدود خاصة بهذا الجهاز؛ null: الحدود العامة */
    @SerialName("t_warn") val heatWarn: Double? = null,
    @SerialName("t_crit") val heatCrit: Double? = null,
)

@Serializable data class PowerList(val counts: PowerCounts = PowerCounts(), val items: List<PowerRow> = emptyList(), val states: List<KeyLabel> = emptyList(), val can: ManageCan = ManageCan())

@Serializable
data class PowerSeries(
    val labels: List<String> = emptyList(),
    val avg: List<Double> = emptyList(),
    val min: List<Double> = emptyList(),
    val temp: List<Double?> = emptyList(),
    val count: Int = 0,
    val low: Double? = null,
    val high: Double? = null,
    @SerialName("t_labels") val heatLabels: List<String> = emptyList(),
    @SerialName("t_avg") val heatAvg: List<Double> = emptyList(),
    @SerialName("t_max") val heatMax: List<Double> = emptyList(),
    @SerialName("t_low") val heatLow: Double? = null,
    @SerialName("t_high") val heatHigh: Double? = null,
)

/** حدود الحرارة [تحذير، خطر]: السارية على الجهاز، والعامة للشبكة */
@Serializable data class PowerHeat(val limits: List<Double> = emptyList(), val general: List<Double> = emptyList())

@Serializable data class PowerReading(val voltage: Double? = null, val temperature: Double? = null, @SerialName("created_at") val createdAt: String? = null)

@Serializable
data class PowerDetail(
    val router: PowerRow = PowerRow(),
    val range: String = "24h",
    val ranges: List<String> = emptyList(),
    val series: PowerSeries = PowerSeries(),
    val eta: Long? = null,
    val last: PowerReading? = null,
    val can: ManageCan = ManageCan(),
    /** null: خادم أقدم بلا حدود حرارة */
    @SerialName("temp") val heat: PowerHeat? = null,
)

@Serializable
data class Outage(
    val id: Long = 0,
    val title: String = "",
    val cause: String = "",
    @SerialName("cause_label") val causeLabel: String = "",
    val source: String = "",
    val router: String? = null,
    @SerialName("router_id") val routerId: Long? = null,
    val area: String? = null,
    @SerialName("area_id") val areaId: Long? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("ended_at") val endedAt: String? = null,
    val duration: Long = 0,
    val affected: Int = 0,
    val compensated: Boolean = false,
    @SerialName("compensated_at") val compensatedAt: String? = null,
    @SerialName("compensated_days") val compensatedDays: Int? = null,
    @SerialName("compensated_count") val compensatedCount: Int? = null,
    val notes: String? = null,
    val creator: String? = null,
    val compensator: String? = null,
    @SerialName("compensated_auto") val compensatedAuto: Boolean = false,
)

@Serializable data class OutageStats(val open: Int = 0, val month: Int = 0, val seconds: Long = 0, val affected: Int = 0)
@Serializable data class OutageCan(val manage: Boolean = false, val compensate: Boolean = false)

@Serializable
data class OutagesPage(
    val items: List<Outage> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val stats: OutageStats = OutageStats(),
    val causes: List<KeyLabel> = emptyList(),
    val routers: List<IdName> = emptyList(),
    val areas: List<IdName> = emptyList(),
    @SerialName("comp_enabled") val compEnabled: Boolean = false,
    val can: OutageCan = OutageCan(),
)

@Serializable data class CompRow(val id: Long = 0, val name: String = "", val username: String = "", val days: Int = 0, @SerialName("expires_at") val expiresAt: String? = null, @SerialName("new_expires_at") val newExpiresAt: String? = null)
@Serializable data class CompPreview(val eligible: Boolean = false, val reason: String? = null, val days: Int = 0, val rows: List<CompRow> = emptyList())
@Serializable data class CompRule(@SerialName("min_hours") val minHours: Double = 6.0, @SerialName("hours_per_day") val hoursPerDay: Double = 24.0, @SerialName("max_days") val maxDays: Int = 7)

@Serializable
data class OutageDetail(
    val outage: Outage = Outage(),
    @SerialName("comp_enabled") val compEnabled: Boolean = false,
    val preview: CompPreview? = null,
    val applied: List<CompRow> = emptyList(),
    val rule: CompRule = CompRule(),
    val causes: List<KeyLabel> = emptyList(),
    val can: OutageCan = OutageCan(),
)

@Serializable
data class Task(
    val id: Long = 0,
    val title: String = "",
    val type: String = "",
    val priority: String = "normal",
    val status: String = "new",
    val assignee: String? = null,
    @SerialName("assignee_id") val assigneeId: Long? = null,
    val site: String? = null,
    @SerialName("site_id") val siteId: Long? = null,
    val router: String? = null,
    @SerialName("router_id") val routerId: Long? = null,
    val subscriber: String? = null,
    @SerialName("subscriber_id") val subscriberId: Long? = null,
    val location: String? = null,
    @SerialName("due_on") val dueOn: String? = null,
    val late: Boolean = false,
    val parts: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("done_at") val doneAt: String? = null,
    @SerialName("assignee_phone") val assigneePhone: String? = null,
    val creator: String? = null,
    @SerialName("subscriber_username") val subscriberUsername: String? = null,
    @SerialName("subscriber_phone") val subscriberPhone: String? = null,
    val description: String? = null,
    val result: String? = null,
    val where: String? = null,
    @SerialName("map_url") val mapUrl: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    /** مسندة إلى الموظف نفسه (في قائمة العمل الميداني) */
    val mine: Boolean = false,
)

@Serializable data class TaskStats(val new: Int = 0, val progress: Int = 0, val late: Int = 0, val done: Int = 0)

@Serializable
data class TasksPage(
    val items: List<Task> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val stats: TaskStats = TaskStats(),
    val all: Boolean = false,
    val employees: List<IdName> = emptyList(),
    val types: List<KeyLabel> = emptyList(),
    val priorities: List<KeyLabel> = emptyList(),
    val statuses: List<KeyLabel> = emptyList(),
    val can: ManageCan = ManageCan(),
)

@Serializable data class TaskPart(val id: Long = 0, val name: String = "", val unit: String = "", val qty: Double = 0.0, @SerialName("unit_cost") val unitCost: Double? = null, val by: String? = null, @SerialName("created_at") val createdAt: String? = null)
@Serializable data class StockItem(val id: Long = 0, val name: String = "", val unit: String = "", val quantity: Double = 0.0)
@Serializable data class HistoryEntry(val summary: Prose = "", val name: String? = null, @SerialName("created_at") val createdAt: String? = null)
@Serializable data class TaskCan(val work: Boolean = false, val manage: Boolean = false)

@Serializable
data class TaskDetail(
    val task: Task = Task(),
    val parts: List<TaskPart> = emptyList(),
    val items: List<StockItem> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val can: TaskCan = TaskCan(),
    val types: List<KeyLabel> = emptyList(),
    val priorities: List<KeyLabel> = emptyList(),
    val statuses: List<KeyLabel> = emptyList(),
    /** زيارات الفنيين الميدانية */
    val reports: List<VisitReport> = emptyList(),
)

/** زيارة ميدانية وصلت الخادم: ملاحظة، قطعة صُرفت، وصورة */
@Serializable
data class VisitReport(
    val id: Long = 0,
    val by: String? = null,
    val note: String = "",
    val item: String? = null,
    val unit: String = "",
    val qty: Double = 0.0,
    val photo: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
)

/** كل ما يحتاجه الفني بلا إنترنت: مهامه المفتوحة وأصناف المخزون */
@Serializable
data class FieldTasks(
    /** صاحب الجلسة على الخادم: تُرفض زيارة محفوظة لغيره */
    val actor: String = "",
    val tasks: List<Task> = emptyList(),
    val items: List<StockItem> = emptyList(),
    val types: List<KeyLabel> = emptyList(),
)

@Serializable
data class TaskOptions(
    val employees: List<IdName> = emptyList(),
    val sites: List<IdName> = emptyList(),
    val routers: List<IdName> = emptyList(),
    val types: List<KeyLabel> = emptyList(),
    val priorities: List<KeyLabel> = emptyList(),
)

// ---------------------------------------------------------------------
// المصروفات والأرباح
// ---------------------------------------------------------------------

@Serializable
data class Expense(
    val id: Long = 0,
    val category: String = "",
    @SerialName("category_label") val categoryLabel: String = "",
    val amount: Double = 0.0,
    @SerialName("spent_on") val spentOn: String? = null,
    val description: String? = null,
    val site: String? = null,
    @SerialName("site_id") val siteId: Long? = null,
    val by: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable data class CategoryTotal(val category: String = "", val label: String = "", val count: Int = 0, val total: Double = 0.0)
@Serializable data class SplitRow(val name: String = "", val share: Double = 0.0, val amount: Double = 0.0)
@Serializable data class SplitRest(val share: Double = 0.0, val amount: Double = 0.0)
@Serializable data class Split(val rows: List<SplitRow> = emptyList(), val rest: SplitRest = SplitRest())
@Serializable data class Profit(val income: Double = 0.0, val net: Double = 0.0, val split: Split = Split())
@Serializable data class Partner(val id: Long = 0, val name: String = "", val share: Double = 0.0, val phone: String? = null, val notes: String? = null)
@Serializable data class ExpenseCan(val manage: Boolean = false, val profit: Boolean = false, val partners: Boolean = false)

@Serializable
data class ExpensesPage(
    val items: List<Expense> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val month: String = "",
    @SerialName("prev_month") val prevMonth: String? = null,
    @SerialName("next_month") val nextMonth: String? = null,
    val filtered: Double = 0.0,
    val spent: Double = 0.0,
    val prev: Double = 0.0,
    val count: Int = 0,
    @SerialName("by_category") val byCategory: List<CategoryTotal> = emptyList(),
    val profit: Profit? = null,
    val partners: List<Partner> = emptyList(),
    val sites: List<IdName> = emptyList(),
    val categories: List<KeyLabel> = emptyList(),
    val can: ExpenseCan = ExpenseCan(),
)

// ---------------------------------------------------------------------
// الاستهلاك والأجهزة والسجلات
// ---------------------------------------------------------------------

@Serializable
data class UsageRow(
    val username: String = "",
    val kind: String = "",
    @SerialName("ref_id") val refId: Long? = null,
    val name: String? = null,
    val router: String? = null,
    val mac: String? = null,
    val ip: String? = null,
    @SerialName("rx_bps") val rxBps: Long? = null,
    @SerialName("tx_bps") val txBps: Long? = null,
    val down: Long = 0,
    val up: Long = 0,
    val uptime: Long? = null,
    val sessions: Int? = null,
    val online: Boolean = false,
    @SerialName("last_at") val lastAt: String? = null,
    val heavy: Boolean = false,
    @SerialName("heavy_since") val heavySince: String? = null,
    /** نصيبه من حمل جهاز MikroTik كله الآن بالمئة */
    val share: Int? = null,
    val cap: JsonObject? = null,
)

@Serializable
data class SpeedCap(
    val id: Long = 0,
    val kind: String = "",
    @SerialName("ref_id") val refId: Long = 0,
    val username: String = "",
    val name: String? = null,
    @SerialName("rate_down") val rateDown: String = "",
    @SerialName("rate_up") val rateUp: String = "",
    val reason: String? = null,
    val auto: Boolean = false,
    @SerialName("ends_at") val endsAt: String? = null,
    val by: String? = null,
)

@Serializable data class DefaultCap(val down: String = "2M", val up: String = "1M", val minutes: Int = 60)
@Serializable data class Duration(val minutes: Int = 60, val label: String = "")
@Serializable data class LimitCan(val limit: Boolean = false)

/** كشف السحب الزائد والسرعة المحددة الافتراضية */
@Serializable
data class UsageSettings(
    @SerialName("heavy_enabled") val heavyEnabled: Boolean = false,
    @SerialName("heavy_mbps") val heavyMbps: String = "20",
    @SerialName("heavy_minutes") val heavyMinutes: Int = 3,
    @SerialName("cap_down") val capDown: String = "2",
    @SerialName("cap_down_unit") val capDownUnit: String = "M",
    @SerialName("cap_up") val capUp: String = "1",
    @SerialName("cap_up_unit") val capUpUnit: String = "M",
    @SerialName("cap_minutes") val capMinutes: Int = 60,
    @SerialName("auto_cap") val autoCap: Boolean = false,
)

@Serializable
data class Usage(
    val days: Int = 1,
    val live: List<UsageRow> = emptyList(),
    val top: List<UsageRow> = emptyList(),
    val caps: List<SpeedCap> = emptyList(),
    val threshold: Long = 0,
    @SerialName("default_cap") val defaultCap: DefaultCap = DefaultCap(),
    val durations: List<Duration> = emptyList(),
    val heavy: Int = 0,
    val can: LimitCan = LimitCan(),
    /** لمن يملك صلاحية الإعدادات، من خادم 2.9.0 */
    val settings: UsageSettings? = null,
)

@Serializable
data class NetDevice(
    val mac: String = "",
    val hostname: String? = null,
    val ip: String? = null,
    val router: String? = null,
    @SerialName("first_seen") val firstSeen: String? = null,
    @SerialName("last_seen") val lastSeen: String? = null,
    val blocked: Boolean = false,
    @SerialName("block_reason") val blockReason: String? = null,
    @SerialName("last_card") val lastCard: String? = null,
    val online: Boolean = false,
)

@Serializable data class BlockedMac(val mac: String = "", val reason: String? = null, val by: String? = null, val hostname: String? = null, @SerialName("created_at") val createdAt: String? = null)
@Serializable data class BlockCan(val block: Boolean = false)

@Serializable
data class NetDevicesPage(
    val items: List<NetDevice> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val blocked: List<BlockedMac> = emptyList(),
    val routers: List<IdName> = emptyList(),
    val can: BlockCan = BlockCan(),
)

@Serializable
data class AuditRow(
    val id: Long = 0,
    val employee: String? = null,
    val action: String = "",
    @SerialName("action_label") val actionLabel: String = "",
    @SerialName("entity_type") val entityType: String? = null,
    val summary: Prose = "",
    val ip: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class AuditPage(
    val items: List<AuditRow> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val employees: List<IdName> = emptyList(),
    val actions: List<KeyLabel> = emptyList(),
)

@Serializable
data class Job(
    val id: Long = 0,
    val type: String = "",
    val title: Prose = "",
    val status: String = "",
    val progress: Int = 0,
    val total: Int = 0,
    val errors: Int = 0,
    val message: Prose? = null,
    val employee: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("finished_at") val finishedAt: String? = null,
)

/** حالة عملية جارية كما يعيدها كل استدعاء لتقدّمها */
@Serializable
data class JobState(
    val status: String = "pending",
    val label: Prose = "",
    val progress: Int = 0,
    val total: Int = 0,
    val errors: Int = 0,
    val message: Prose? = null,
    val log: List<Prose> = emptyList(),
    val title: Prose = "",
    val type: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("finished_at") val finishedAt: String? = null,
) {
    val running: Boolean get() = status == "pending" || status == "running"
}

@Serializable
data class JobsPage(
    val items: List<Job> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
)

@Serializable
data class HistoryPage(
    val items: List<SessionRow> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val routers: List<IdName> = emptyList(),
)

// ---------------------------------------------------------------------
// الموظفون
// ---------------------------------------------------------------------

@Serializable
data class Employee(
    val id: Long = 0,
    val name: String = "",
    val username: String = "",
    val phone: String? = null,
    val email: String? = null,
    @SerialName("is_owner") val isOwner: Boolean = false,
    val status: String = "active",
    @SerialName("role_preset") val rolePreset: String? = null,
    val role: String = "",
    @SerialName("router_scope") val routerScope: String = "all",
    @SerialName("two_factor") val twoFactor: Boolean = false,
    @SerialName("last_login_at") val lastLoginAt: String? = null,
    @SerialName("perm_count") val permCount: Int = 0,
    @SerialName("router_count") val routerCount: Int = 0,
    @SerialName("app_count") val appCount: Int = 0,
    val permissions: List<String> = emptyList(),
    val routers: List<Long> = emptyList(),
    val self: Boolean = false,
    /** حساب المستخدم نفسه: رقمه وبريده يتغيّران برموز التحقق (خادم 2.10.0) */
    @SerialName("contact_locked") val contactLocked: Boolean = false,
)

@Serializable data class EmployeesList(val items: List<Employee> = emptyList())
@Serializable data class EmployeeDetail(val employee: Employee = Employee())
@Serializable data class PermGroup(val label: String = "", val items: List<KeyLabel> = emptyList())
@Serializable data class Preset(val key: String = "", val label: String = "", val permissions: List<String> = emptyList())
@Serializable data class EmployeeOptions(val groups: List<PermGroup> = emptyList(), val presets: List<Preset> = emptyList(), val routers: List<IdName> = emptyList())

// ---------------------------------------------------------------------
// الخريطة والبحث والمساعد
// ---------------------------------------------------------------------

@Serializable
data class MapSite(
    val id: Long = 0, val name: String = "", val type: String = "", val lat: Double = 0.0, val lng: Double = 0.0,
    val area: String? = null, val routers: Int = 0, val subscribers: Int = 0,
    val height: Int? = null, val address: String? = null, val units: Int = 0,
)

/** [own] إحداثياته خاصة به؛ وإلا فهو في مكان موقعه */
@Serializable
data class MapRouter(
    val id: Long = 0, val name: String = "", val status: String = "", val lat: Double = 0.0, val lng: Double = 0.0,
    val clients: Int = 0, val cpu: Int? = null, val site: String? = null, @SerialName("site_id") val siteId: Long? = null, val bps: Long = 0,
    val own: Boolean = false,
)

@Serializable data class MapSub(val id: Long = 0, val name: String = "", val plan: String? = null, val site: String? = null, val state: String = "", val online: Boolean = false, val lat: Double = 0.0, val lng: Double = 0.0)
/** راوتر على الخريطة (طبقة «راوترات» في الموقع) */
@Serializable data class MapNode(val id: Long = 0, val name: String = "", val lat: Double = 0.0, val lng: Double = 0.0)
@Serializable data class MapEnd(val of: String = "site", val id: Long = 0, val name: String = "", val lat: Double = 0.0, val lng: Double = 0.0)

/** رابط بين موقعين برقمه، أو بين أي نقطتين على الخريطة برقم نصي مثل "m3" */
@Serializable data class MapLink(val id: String = "", val type: String = "", val capacity: String? = null, val label: String? = null, val a: MapEnd = MapEnd(), val b: MapEnd = MapEnd())

@Serializable
data class MapData(
    val sites: List<MapSite> = emptyList(),
    val routers: List<MapRouter> = emptyList(),
    val subscribers: List<MapSub> = emptyList(),
    val nodes: List<MapNode> = emptyList(),
    val links: List<MapLink> = emptyList(),
    val unplaced: Unplaced = Unplaced(),
)

@Serializable data class SearchItem(val type: String = "", val icon: String = "", val title: Prose = "", val sub: Prose? = null, val url: String = "")
@Serializable data class SearchResult(val items: List<SearchItem> = emptyList(), val actions: List<SearchItem> = emptyList())

@Serializable
data class AssistantInfo(
    val visible: Boolean = false,
    val state: String = "",
    @SerialName("state_label") val stateLabel: String = "",
    val samples: List<String> = emptyList(),
    val used: Int = 0,
    val limit: Int = 0,
)

/** خيار في حقل إجراء: القيمة كما يرسلها الخادم (رقم أو نص) والتسمية */
@Serializable data class AiOption(val v: JsonPrimitive = JsonPrimitive(""), val l: String = "")

/** حقل في نافذة إجراء جهّزه المساعد */
@Serializable
data class AiField(
    val name: String = "",
    val label: String = "",
    val type: String = "text",
    val value: JsonElement? = null,
    val options: List<AiOption> = emptyList(),
    val required: Boolean = false,
    val readonly: Boolean = false,
    val mono: Boolean = false,
    val min: Double? = null,
    val max: Double? = null,
    val step: JsonElement? = null,
)

/** إجراء جهّزه المساعد: يُنفَّذ بالتأكيد فقط، أو رابط مراجعة (مثل نص رسالة) */
@Serializable
data class AiAction(
    val id: String = "",
    val type: String = "",
    val title: String = "",
    val summary: String = "",
    val fields: List<AiField> = emptyList(),
    val button: String = "",
    val danger: Boolean = false,
    val url: String? = null,
)

@Serializable
data class AiReply(
    val ok: Boolean = false,
    val text: String = "",
    val message: Prose = "",
    val actions: List<AiAction> = emptyList(),
    val used: Int? = null,
    val limit: Int? = null,
)

@Serializable
data class AiResult(
    val ok: Boolean = false,
    val message: Prose = "",
    val rows: List<JsonObject> = emptyList(),
    val url: String? = null,
    val retry: Boolean = false,
)

// ---------------------------------------------------------------------
// التقارير الكاملة وملخص السنة
// ---------------------------------------------------------------------

@Serializable data class ReportType(val key: String = "", val label: String = "", val icon: String = "")
@Serializable data class ReportStat(val label: String = "", val value: Prose = "", val icon: String = "", val tone: String = "", val meta: Prose = "")
@Serializable data class ReportDataset(val label: String = "", val line: Boolean = false, val data: List<Double> = emptyList())
@Serializable data class ReportChart(val format: String = "num", val labels: List<String> = emptyList(), val datasets: List<ReportDataset> = emptyList())
@Serializable data class HeatRow(val label: String = "", val values: List<Double?> = emptyList())
@Serializable data class Heatmap(val title: String = "", val max: Double = 0.0, val rows: List<HeatRow> = emptyList())
@Serializable data class ReportColumn(val label: String = "", val kind: String = "text")
@Serializable data class ReportTable(val title: Prose = "", val columns: List<ReportColumn> = emptyList(), val rows: List<List<JsonElement>> = emptyList(), val total: List<JsonElement>? = null)
@Serializable data class ReportNote(val icon: String = "", val tone: String = "", val text: Prose = "")
@Serializable data class ReportBody(val stats: List<ReportStat> = emptyList(), val insights: List<ReportNote> = emptyList(), val chart: ReportChart? = null, val heatmap: Heatmap? = null, val tables: List<ReportTable> = emptyList())

@Serializable
data class FullReport(
    val currency: String = "₪",
    val types: List<ReportType> = emptyList(),
    val presets: List<KeyLabel> = emptyList(),
    val type: String = "",
    val preset: String = "",
    val from: String = "",
    val to: String = "",
    val group: String = "day",
    val report: ReportBody = ReportBody(),
)

@Serializable data class NameQty(val name: String = "", val qty: Int = 0)
@Serializable data class Tower(val name: String = "", val logins: Int = 0, val bytes: Long = 0)

@Serializable
data class YearData(
    val year: Int = 0,
    @SerialName("cards_sold") val cardsSold: Int = 0,
    val revenue: Double? = null,
    val months: List<List<Double?>> = emptyList(),
    @SerialName("best_month") val bestMonth: Int? = null,
    @SerialName("top_category") val topCategory: NameQty? = null,
    val tower: Tower? = null,
    @SerialName("cards_used") val cardsUsed: Int = 0,
    val bytes: Long = 0,
    @SerialName("new_subscribers") val newSubscribers: Int = 0,
    val renewals: Int = 0,
    @SerialName("renewals_amount") val renewalsAmount: Double? = null,
)

@Serializable
data class YearReview(
    val years: List<Int> = emptyList(),
    val year: Int = 0,
    val money: Boolean = false,
    val months: List<String> = emptyList(),
    val network: String = "",
    val summary: YearData = YearData(),
)
