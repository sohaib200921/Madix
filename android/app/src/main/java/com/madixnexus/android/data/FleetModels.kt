package com.madixnexus.android.data

import androidx.compose.runtime.getValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// نماذج صفحات خادم 2.8.0: غرفة التحكم، مركز المتابعة، خطوط الإنترنت، جودة الروابط،
// RADIUS، الشبكة الآمنة، الدخول إلى الأجهزة، الفواتير والعقود، العمولات والأهداف، حاسبة «لو»

// غرفة التحكم -----------------------------------------------------------

@Serializable
data class ControlRoom(
    val now: Long = 0,
    /** فرق توقيت الشبكة عن UTC بالثواني */
    val tz: Int? = null,
    val online: ControlOnline = ControlOnline(),
    val routers: ControlRouters = ControlRouters(),
    /** null بلا صلاحية المبيعات أو التقارير المالية */
    val money: ControlMoney? = null,
    /** null بلا صلاحية خطوط الإنترنت */
    val lines: ControlLines? = null,
    /** الانقطاعات الجارية، null بلا صلاحية سجل الانقطاعات */
    val outages: Int? = null,
    val alerts: ControlAlerts? = null,
)

@Serializable data class ControlOnline(val total: Int = 0, val hotspot: Int = 0, val ppp: Int = 0)

@Serializable
data class ControlRouters(val total: Int = 0, val online: Int = 0, val rx: Long = 0, val tx: Long = 0, val list: List<ControlRouter> = emptyList())

@Serializable
data class ControlRouter(
    val id: Long = 0,
    val name: String = "",
    val site: String? = null,
    val status: String = "",
    val clients: Int = 0,
    val cpu: Int? = null,
    val bps: Long = 0,
    val since: String? = null,
)

@Serializable data class ControlMoney(val sales: Double = 0.0, val cards: Int = 0, val collected: Double = 0.0)

@Serializable data class ControlLines(val total: Int = 0, val counts: LineStateCounts = LineStateCounts(), val list: List<ControlLine> = emptyList())

@Serializable data class LineStateCounts(val up: Int = 0, val degraded: Int = 0, val down: Int = 0, val unknown: Int = 0)

@Serializable
data class ControlLine(
    val id: Long = 0,
    val name: String = "",
    val router: String? = null,
    val state: String = "",
    val bps: Long = 0,
    val rtt: Double? = null,
    val loss: Double? = null,
)

@Serializable data class ControlAlerts(val unread: Int = 0, val list: List<ControlAlert> = emptyList())

@Serializable
data class ControlAlert(
    val id: Long = 0,
    val type: String = "",
    val level: String = "info",
    val title: String = "",
    val router: String? = null,
    val at: String? = null,
    val read: Boolean = false,
    /** تنبيه يستحق صوتاً (الحرج، والانقطاعات وما شابهها) */
    val sound: Boolean = false,
)

// تفاصيل بطاقات لوحة التحكم -----------------------------------------------

@Serializable
data class DashDetails(
    val rx: Long = 0,
    val tx: Long = 0,
    /** آخر ساعة كل خمس دقائق، وآخرها القراءة الحالية */
    val live: List<DashLive> = emptyList(),
    val routers: List<DashRouter> = emptyList(),
    val stock: List<DashStock> = emptyList(),
    val expiring: List<DashExpiring> = emptyList(),
    /** null بلا صلاحية المبيعات أو التقارير المالية */
    val money: DashMoney? = null,
)

@Serializable data class DashLive(val ago: Int = 0, val online: Int = 0, val rx: Long = 0, val tx: Long = 0)

@Serializable
data class DashRouter(
    val id: Long = 0,
    val name: String = "",
    val status: String = "",
    val cpu: Int? = null,
    val users: Int = 0,
    val rx: Long = 0,
    val tx: Long = 0,
    @SerialName("last_seen") val lastSeen: String? = null,
    val area: String? = null,
)

@Serializable
data class DashStock(
    val id: Long = 0,
    val name: String = "",
    val color: String? = null,
    val available: Int = 0,
    @SerialName("low_stock") val lowStock: Int = 0,
)

@Serializable
data class DashExpiring(
    val id: Long = 0,
    val name: String = "",
    val phone: String? = null,
    val plan: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
)

@Serializable
data class DashMoney(
    @SerialName("sales_today") val salesToday: Double = 0.0,
    @SerialName("sales_qty_today") val salesQtyToday: Int = 0,
    @SerialName("collected_today") val collectedToday: Double = 0.0,
    val debts: Double = 0.0,
    val days: List<DashDay> = emptyList(),
)

@Serializable data class DashDay(val date: String = "", val value: Double = 0.0)

// تنبيه مرتبط بعنصر (سجل خط أو رابط) -------------------------------------

@Serializable
data class ItemEvent(
    val id: Long = 0,
    val level: String = "info",
    val title: String = "",
    val message: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    /** مرجع التنبيه (line:down:3 مثلاً) ومنه نوع الحدث */
    val ref: String? = null,
)

// خطوط الإنترنت ------------------------------------------------------------

@Serializable
data class LineRow(
    val id: Long = 0,
    val name: String = "",
    val provider: String? = null,
    @SerialName("router_id") val routerId: Long = 0,
    val router: String? = null,
    @SerialName("router_online") val routerOnline: Boolean = false,
    @SerialName("interface") val iface: String = "",
    val gateway: String? = null,
    @SerialName("check_ip") val checkIp: String? = null,
    val priority: Int = 1,
    @SerialName("down_mbps") val downMbps: Double? = null,
    @SerialName("up_mbps") val upMbps: Double? = null,
    @SerialName("monthly_cost") val monthlyCost: Double? = null,
    @SerialName("quota_gb") val quotaGb: Double? = null,
    val failover: Boolean = false,
    val active: Boolean = true,
    val notes: String? = null,
    /** up، degraded، down، unknown */
    val state: String = "unknown",
    @SerialName("state_changed_at") val stateChangedAt: String? = null,
    val running: Boolean? = null,
    /** فارغ إن لم يُفحص الخط بعد */
    val rx: Long? = null,
    val tx: Long? = null,
    val rtt: Double? = null,
    val loss: Double? = null,
    @SerialName("checked_at") val checkedAt: String? = null,
    val error: String? = null,
    @SerialName("applied_at") val appliedAt: String? = null,
    @SerialName("apply_error") val applyError: String? = null,
    /** بايتات اليوم والشهر */
    val today: Long = 0,
    val month: Long = 0,
)

@Serializable
data class LinesCounts(
    val all: Int = 0,
    val up: Int = 0,
    val degraded: Int = 0,
    val down: Int = 0,
    val rx: Long = 0,
    val tx: Long = 0,
    val month: Long = 0,
    val cost: Double = 0.0,
)

@Serializable
data class LinesSettings(val alerts: Boolean = true, val sms: Boolean = false, @SerialName("sms_ready") val smsReady: Boolean = false)

@Serializable
data class LinesList(val items: List<LineRow> = emptyList(), val counts: LinesCounts = LinesCounts(), val settings: LinesSettings = LinesSettings())

@Serializable data class PickRouter(val id: Long = 0, val name: String = "", val status: String = "", @SerialName("site_id") val siteId: Long? = null)

@Serializable data class PickItem(val id: Long = 0, val name: String = "")

@Serializable
data class LineOptions(
    val routers: List<PickRouter> = emptyList(),
    @SerialName("check_ips") val checkIps: List<String> = emptyList(),
    /** عناوين الفحص المستعملة على كل جهاز (رقم الجهاز نصاً) */
    val used: Map<String, List<String>> = emptyMap(),
)

@Serializable
data class LineSeries(
    val labels: List<String> = emptyList(),
    val rx: List<Double?> = emptyList(),
    val tx: List<Double?> = emptyList(),
    val rtt: List<Double?> = emptyList(),
    val loss: List<Double?> = emptyList(),
    val count: Int = 0,
)

@Serializable data class LineDay(val day: String = "", val rx: Long = 0, val tx: Long = 0)

@Serializable
data class LineSibling(val id: Long = 0, val name: String = "", val priority: Int = 1, val failover: Boolean = false, val active: Boolean = true, val state: String = "unknown")

@Serializable
data class LineDetail(
    val line: LineRow = LineRow(),
    val range: String = "24h",
    val series: LineSeries = LineSeries(),
    val daily: List<LineDay> = emptyList(),
    val siblings: List<LineSibling> = emptyList(),
    val events: List<ItemEvent> = emptyList(),
)

/** منفذ مكتشف على جهاز MikroTik لنموذج الخط */
@Serializable
data class LineInterface(
    val name: String = "",
    val type: String? = null,
    val running: Boolean = false,
    val gateway: String? = null,
    val comment: String? = null,
)

@Serializable data class LineDiscovery(val interfaces: List<LineInterface> = emptyList())

// جودة الروابط --------------------------------------------------------------

@Serializable data class LinkLimits(val signal: Int? = null, val ping: Double? = null, val loss: Double? = null)

@Serializable data class LinkSpark(val kind: String = "rtt", val values: List<Double?> = emptyList())

@Serializable
data class LinkRow(
    val id: Long = 0,
    val name: String = "",
    @SerialName("site_id") val siteId: Long? = null,
    val site: String? = null,
    @SerialName("router_id") val routerId: Long = 0,
    val router: String? = null,
    @SerialName("router_online") val routerOnline: Boolean = false,
    val address: String = "",
    @SerialName("interface") val iface: String? = null,
    @SerialName("remote_mac") val remoteMac: String? = null,
    @SerialName("signal_min") val signalMin: Int? = null,
    @SerialName("ping_max") val pingMax: Double? = null,
    @SerialName("loss_max") val lossMax: Double? = null,
    val limits: LinkLimits = LinkLimits(),
    val active: Boolean = true,
    /** good، degraded، unknown */
    val state: String = "unknown",
    @SerialName("state_changed_at") val stateChangedAt: String? = null,
    val reasons: String? = null,
    @SerialName("checked_at") val checkedAt: String? = null,
    val signal: Int? = null,
    val snr: Int? = null,
    val ccq: Int? = null,
    val rate: String? = null,
    val rtt: Double? = null,
    val loss: Double? = null,
    val error: String? = null,
    val spark: LinkSpark? = null,
)

@Serializable data class LinksCounts(val all: Int = 0, val good: Int = 0, val degraded: Int = 0, val unknown: Int = 0)

@Serializable
data class LinksSettings(
    val interval: Int = 120,
    @SerialName("signal_min") val signalMin: Int = -75,
    @SerialName("ping_max") val pingMax: Double = 50.0,
    @SerialName("loss_max") val lossMax: Double = 5.0,
    val confirm: Int = 3,
    @SerialName("alert_enabled") val alertEnabled: Boolean = false,
    @SerialName("alert_back") val alertBack: Boolean = true,
    /** عدد مستلمي تنبيهات الروابط */
    val recipients: Int = 0,
)

@Serializable
data class LinksList(val items: List<LinkRow> = emptyList(), val counts: LinksCounts = LinksCounts(), val settings: LinksSettings = LinksSettings())

@Serializable
data class LinkDefaults(@SerialName("signal_min") val signalMin: Int = -75, @SerialName("ping_max") val pingMax: Double = 50.0, @SerialName("loss_max") val lossMax: Double = 5.0)

@Serializable
data class LinkOptions(val sites: List<PickItem> = emptyList(), val routers: List<PickRouter> = emptyList(), val defaults: LinkDefaults = LinkDefaults())

@Serializable
data class LinkStats(
    @SerialName("signal_min") val signalMin: Double? = null,
    @SerialName("signal_avg") val signalAvg: Double? = null,
    @SerialName("rtt_avg") val rttAvg: Double? = null,
    @SerialName("rtt_max") val rttMax: Double? = null,
    @SerialName("loss_avg") val lossAvg: Double? = null,
    @SerialName("good_pct") val goodPct: Double? = null,
)

@Serializable
data class LinkSeries(
    val labels: List<String> = emptyList(),
    val signal: List<Double?> = emptyList(),
    val rtt: List<Double?> = emptyList(),
    val loss: List<Double?> = emptyList(),
    val count: Int = 0,
    val stats: LinkStats = LinkStats(),
)

@Serializable
data class LinkSample(
    val at: String? = null,
    val signal: Int? = null,
    val snr: Int? = null,
    val ccq: Int? = null,
    val rtt: Double? = null,
    @SerialName("rtt_max") val rttMax: Double? = null,
    val loss: Double? = null,
    val bad: Boolean = false,
)

@Serializable
data class LinkDetail(
    val link: LinkRow = LinkRow(),
    val range: String = "24h",
    /** رابط لاسلكي تُقرأ إشارته من جهاز MikroTik */
    val wireless: Boolean = false,
    val series: LinkSeries = LinkSeries(),
    val samples: List<LinkSample> = emptyList(),
    val events: List<ItemEvent> = emptyList(),
)

/** محطة لاسلكية متصلة بالجهاز، لنموذج الرابط */
@Serializable
data class LinkStation(
    @SerialName("interface") val iface: String? = null,
    val mac: String? = null,
    val signal: Int? = null,
    val snr: Int? = null,
    val ccq: Int? = null,
    val rate: String? = null,
    val ip: String? = null,
    val uptime: String? = null,
)

/** جار يراه الجهاز (MikroTik Neighbor Discovery) */
@Serializable
data class LinkNeighbor(
    val address: String? = null,
    val identity: String? = null,
    val board: String? = null,
    @SerialName("interface") val iface: String? = null,
    val mac: String? = null,
)

@Serializable data class LinkDiscovery(val wireless: List<LinkStation> = emptyList(), val neighbors: List<LinkNeighbor> = emptyList())

// RADIUS ---------------------------------------------------------------------

@Serializable data class RadiusStats(val cards: Int = 0, val subscribers: Int = 0, val pending: Int = 0, val errors: Int = 0)

@Serializable
data class RadiusRouter(
    val id: Long = 0,
    val name: String = "",
    val host: String? = null,
    val status: String = "",
    val version: String? = null,
    @SerialName("ros_major") val rosMajor: Int? = null,
    val active: Boolean = true,
    /** الجهاز يستعمل RADIUS */
    val linked: Boolean = false,
    /** عنوان الجهاز كما يراه سيرفر User Manager */
    val address: String? = null,
    @SerialName("host_ip") val hostIp: String? = null,
    val state: String? = null,
    val error: String? = null,
    @SerialName("applied_at") val appliedAt: String? = null,
    /** كروت محلية على الجهاز */
    val local: Int = 0,
)

@Serializable
data class RadiusInfo(
    val enabled: Boolean = false,
    /** off، fallback، down، up */
    val state: String = "off",
    @SerialName("down_since") val downSince: String? = null,
    @SerialName("server_id") val serverId: Long? = null,
    val address: String = "",
    @SerialName("has_secret") val hasSecret: Boolean = false,
    val interim: Int = 5,
    val interims: List<Int> = emptyList(),
    /** local أو none */
    val fallback: String = "local",
    @SerialName("fallback_after") val fallbackAfter: Int = 3,
    val stats: RadiusStats = RadiusStats(),
    val routers: List<RadiusRouter> = emptyList(),
)

// الشبكة الآمنة ----------------------------------------------------------------

@Serializable
data class FilterRouter(
    val id: Long = 0,
    val name: String = "",
    val status: String = "",
    val version: String? = null,
    @SerialName("ros_major") val rosMajor: Int? = null,
    val active: Boolean = true,
    /** للجهاز سطر إعداد */
    val has: Boolean = false,
    val enabled: Boolean = false,
    /** تغيّر الإعداد ولم يُطبَّق بعد */
    val dirty: Boolean = false,
    val applied: Boolean = false,
    @SerialName("applied_at") val appliedAt: String? = null,
    val error: String? = null,
    val warning: String? = null,
    @SerialName("checked_at") val checkedAt: String? = null,
    /** طلبات DNS المحوّلة؛ null حين لم تُقرأ بعد */
    val redirected: Long? = null,
    /** المشتركون المفلترون الآن؛ null حين لم تُقرأ بعد */
    val listed: Int? = null,
)

@Serializable
data class FilterCounts(
    val all: Int = 0,
    val rows: Int = 0,
    val on: Int = 0,
    val applied: Int = 0,
    val errors: Int = 0,
    val redirected: Long = 0,
    val listed: Int = 0,
    /** النطاقات المحجوبة (القمار والنطاقات الإضافية) */
    val blocked: Int = 0,
)

@Serializable data class FilterProvider(val key: String = "", val name: String = "", val dns: List<String> = emptyList())

@Serializable data class FilterPlan(val id: Long = 0, val name: String = "", val active: Boolean = true)

@Serializable
data class FilterSettings(
    val provider: String = "cloudflare",
    /** network أو plans */
    val scope: String = "network",
    val plans: List<Long> = emptyList(),
    val gambling: Boolean = true,
    /** نطاقات إضافية للحجب، سطر لكل نطاق */
    val block: String = "",
    /** إجبار DNS الشبكة الآمنة */
    val force: Boolean = false,
    @SerialName("max_block") val maxBlock: Int = 500,
)

@Serializable
data class FilterInfo(
    val items: List<FilterRouter> = emptyList(),
    val counts: FilterCounts = FilterCounts(),
    /** المستخدم يرى كل الأجهزة فيعدّل الإعدادات العامة */
    val global: Boolean = false,
    val providers: List<FilterProvider> = emptyList(),
    val plans: List<FilterPlan> = emptyList(),
    val settings: FilterSettings = FilterSettings(),
)

// الدخول إلى الأجهزة ------------------------------------------------------------

@Serializable
data class DeviceLogin(
    val id: Long = 0,
    @SerialName("router_id") val routerId: Long = 0,
    val router: String? = null,
    val at: String? = null,
    val user: String = "",
    val address: String? = null,
    val via: String? = null,
    val ok: Boolean = true,
    /** دخول من عنوان غير معروف */
    val strange: Boolean = false,
    val attempts: Int = 1,
    /** العنوان من العناوين المعروفة */
    val known: Boolean = false,
)

@Serializable data class LoginsDay(val logins: Int = 0, val strange: Int = 0, val failed: Int = 0)

@Serializable
data class KnownAddress(val id: Long = 0, val address: String = "", val note: String? = null, val by: String? = null, val at: String? = null)

@Serializable
data class LoginsSettings(
    val enabled: Boolean = false,
    @SerialName("fail_limit") val failLimit: Int = 5,
    val sms: Boolean = false,
    @SerialName("sms_ready") val smsReady: Boolean = false,
)

@Serializable
data class DeviceLoginsPage(
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val items: List<DeviceLogin> = emptyList(),
    val day: LoginsDay = LoginsDay(),
    val routers: List<PickItem> = emptyList(),
    val known: List<KnownAddress> = emptyList(),
    val settings: LoginsSettings = LoginsSettings(),
)

// الفواتير والعقود --------------------------------------------------------------

@Serializable
data class BillStatus(
    /** paid، due، overdue، upcoming، inactive، ended */
    val key: String = "",
    val due: String? = null,
    val days: Int? = null,
    @SerialName("first_due") val firstDue: String? = null,
)

@Serializable
data class BillRow(
    val id: Long = 0,
    val name: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    @SerialName("due_day") val dueDay: Int = 1,
    @SerialName("site_id") val siteId: Long? = null,
    val site: String? = null,
    @SerialName("starts_on") val startsOn: String? = null,
    @SerialName("auto_add") val autoAdd: Boolean = false,
    @SerialName("remind_days") val remindDays: Int = 3,
    val party: String? = null,
    val phone: String? = null,
    @SerialName("ends_on") val endsOn: String? = null,
    @SerialName("expiry_days") val expiryDays: Int = 30,
    val notes: String? = null,
    val active: Boolean = true,
    @SerialName("paid_month") val paidMonth: String? = null,
    val status: BillStatus = BillStatus(),
    /** أيام حتى انتهاء العقد */
    @SerialName("contract_days") val contractDays: Int? = null,
)

@Serializable
data class BillsSummary(
    val monthly: Double = 0.0,
    @SerialName("due_count") val dueCount: Int = 0,
    @SerialName("due_amount") val dueAmount: Double = 0.0,
    val overdue: Int = 0,
    val expiring: Int = 0,
)

@Serializable
data class BillsList(
    val items: List<BillRow> = emptyList(),
    val summary: BillsSummary = BillsSummary(),
    val categories: List<KeyLabel> = emptyList(),
    val sites: List<PickItem> = emptyList(),
    val remind: List<Int> = emptyList(),
    val expiry: List<Int> = emptyList(),
)

// العمولات والأهداف --------------------------------------------------------------

@Serializable data class CommissionSettled(val amount: Double = 0.0, val bonus: Double = 0.0, val cards: Int = 0, val at: String? = null)

@Serializable
data class CommissionRow(
    val id: Long = 0,
    val name: String = "",
    val phone: String? = null,
    val active: Boolean = true,
    /** موزع بلا عمولة */
    val off: Boolean = false,
    val cards: Int = 0,
    val total: Double = 0.0,
    val target: Int = 0,
    val hit: Boolean = false,
    /** نسبة بلوغ الهدف (null بلا هدف) */
    val progress: Double? = null,
    val commission: Double = 0.0,
    val bonus: Double = 0.0,
    val earned: Double = 0.0,
    val settled: CommissionSettled? = null,
    val rank: Int? = null,
)

@Serializable data class CommissionBest(val id: Long = 0, val name: String = "", val cards: Int = 0)

@Serializable
data class CommissionsSummary(
    val cards: Int = 0,
    val earned: Double = 0.0,
    @SerialName("with_target") val withTarget: Int = 0,
    val hit: Int = 0,
    val best: CommissionBest? = null,
    val unsettled: Double = 0.0,
)

@Serializable
data class CommissionCategory(val id: Long = 0, val name: String = "", val color: String? = null, val price: Double = 0.0, val commission: Double? = null)

@Serializable
data class CommissionsBoard(
    val month: String = "",
    val current: String = "",
    /** الشهر انتهى فتُسوّى عمولاته */
    val ended: Boolean = false,
    val items: List<CommissionRow> = emptyList(),
    val summary: CommissionsSummary = CommissionsSummary(),
    val categories: List<CommissionCategory> = emptyList(),
    val target: Int? = null,
    val bonus: Double? = null,
)

// حاسبة «لو» ---------------------------------------------------------------------

@Serializable data class WhatIfOption(val key: String = "", val label: String = "")

@Serializable data class WhatIfPeriod(val key: Int = 0, val label: String = "")

@Serializable
data class WhatIfInput(
    val category: Long = 0,
    val dir: String = "up",
    val sdir: String = "down",
    val amount: String = "",
    val change: String = "",
    val setup: String = "",
    val monthly: String = "",
    val income: String = "",
    val kind: String = "add",
)

@Serializable
data class WhatIfCard(
    val id: Long = 0,
    val name: String = "",
    val price: Double = 0.0,
    val qty: Double = 0.0,
    val gross: Double = 0.0,
    val commission: Double = 0.0,
)

@Serializable
data class WhatIfBase(
    val days: Int = 0,
    val from: String? = null,
    val to: String? = null,
    /** في الفترة بيانات كافية للحساب */
    val enough: Boolean = false,
    val collected: Double = 0.0,
    @SerialName("spent_other") val spentOther: Double = 0.0,
    val bills: Double = 0.0,
    @SerialName("bills_n") val billsN: Int = 0,
    val spent: Double = 0.0,
    val profit: Double = 0.0,
    val cards: List<WhatIfCard> = emptyList(),
    @SerialName("tower_income") val towerIncome: Double = 0.0,
    val towers: Int = 0,
)

@Serializable
data class WhatIfPriceRow(
    val id: Long = 0,
    val name: String = "",
    val price: Double = 0.0,
    @SerialName("new_price") val newPrice: Double = 0.0,
    val qty: Double = 0.0,
    @SerialName("new_qty") val newQty: Double = 0.0,
    /** متوسط عمولة الموزع عن الكرت */
    val commission: Double = 0.0,
    val net: Double = 0.0,
    @SerialName("new_net") val newNet: Double = 0.0,
)

/** النتيجة: سعر الكرت (rows، before، after، breakeven) أو برج ومصروف (setup، payback)، وكلها بفرق شهري delta */
@Serializable
data class WhatIfResult(
    val rows: List<WhatIfPriceRow> = emptyList(),
    val before: Double? = null,
    val after: Double? = null,
    val delta: Double = 0.0,
    /** نسبة تغيّر المبيعات التي يتساوى عندها الربح */
    val breakeven: Double? = null,
    val setup: Double? = null,
    /** أشهر استرداد التكلفة */
    val payback: Double? = null,
)

@Serializable
data class WhatIfData(
    val q: String = "price",
    val period: Int = 90,
    @SerialName("in") val input: WhatIfInput = WhatIfInput(),
    val errors: Map<String, String> = emptyMap(),
    val result: WhatIfResult? = null,
    val base: WhatIfBase = WhatIfBase(),
    val scenarios: List<WhatIfOption> = emptyList(),
    val periods: List<WhatIfPeriod> = emptyList(),
    @SerialName("min_days") val minDays: Int = 7,
)

// مركز المتابعة --------------------------------------------------------------------

@Serializable
data class OpsReport(
    val id: Long = 0,
    val name: String = "",
    val body: String? = null,
    @SerialName("reported_at") val reportedAt: String? = null,
    @SerialName("closed_at") val closedAt: String? = null,
)

@Serializable
data class OpsOutage(
    val id: Long = 0,
    val title: String = "",
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("ended_at") val endedAt: String? = null,
    val seconds: Long = 0,
    val people: Int = 0,
    /** أيام عُوّضت للمشتركين */
    val credited: Int = 0,
    val cost: Double = 0.0,
    /** الإيراد المعرّض للخسارة */
    val exposure: Double = 0.0,
    val parts: Double = 0.0,
    val labour: Double = 0.0,
    @SerialName("task_id") val taskId: Long? = null,
    @SerialName("task_status") val taskStatus: String? = null,
    val tech: String? = null,
    val reports: List<OpsReport> = emptyList(),
)

@Serializable
data class OpsTotal(val people: Int = 0, val seconds: Long = 0, val days: Int = 0, val cost: Double = 0.0, val exposure: Double = 0.0)

@Serializable
data class OpsFollow(
    val id: Long = 0,
    val name: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
    val days: Int = 0,
    val events: Int = 0,
    val unresolved: Int = 0,
    val renewals: Int = 0,
    val recent: String? = null,
)

@Serializable
data class OpsCompare(
    val id: Long = 0,
    val name: String = "",
    val subs: Int = 0,
    val profit: Double = 0.0,
    val stability: Double? = null,
    val episodes: Int = 0,
    val seconds: Long = 0,
    /** لا جلسات مسجّلة في الفترة: يُعرض «—» */
    val bytes: Long? = null,
    val jobs: Int = 0,
    val parts: Double = 0.0,
)

@Serializable
data class RestoreCheck(
    val id: Long = 0,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("finished_at") val finishedAt: String? = null,
    val archive: String? = null,
    val tables: Int = 0,
    @SerialName("duration_ms") val durationMs: Long? = null,
    /** ok أو مرحلة الفشل */
    val stage: String = "",
    @SerialName("stage_label") val stageLabel: String = "",
)

@Serializable
data class OperationsData(
    val tabs: List<KeyLabel> = emptyList(),
    val tab: String = "",
    val from: String = "",
    val to: String = "",
    /** المبالغ ظاهرة للمستخدم */
    val money: Boolean = false,
    val total: OpsTotal = OpsTotal(),
    val outages: List<OpsOutage> = emptyList(),
    val follow: List<OpsFollow> = emptyList(),
    val sites: List<PickItem> = emptyList(),
    val selected: List<Long> = emptyList(),
    val rows: List<OpsCompare> = emptyList(),
    val last: String? = null,
    val checks: List<RestoreCheck> = emptyList(),
)
