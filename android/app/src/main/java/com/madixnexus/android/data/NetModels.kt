package com.madixnexus.android.data

import com.madixnexus.android.core.Prose
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------
// إدارة أجهزة MikroTik: النموذج، معالج الربط، والأقسام الحية
// ---------------------------------------------------------------------

@Serializable
data class RouterStats(
    @SerialName("cards_present") val cardsPresent: Int = 0,
    @SerialName("cards_missing") val cardsMissing: Int = 0,
    val subscribers: Int = 0,
    @SerialName("sessions_today") val sessionsToday: Int = 0,
    @SerialName("pending_tasks") val pendingTasks: Int = 0,
)

@Serializable data class RouterApi(val host: String = "", val port: Int = 8728, val ssl: Boolean = false, val user: String = "")
@Serializable data class RouterAi(val offered: Boolean = false, val available: Boolean = false, val label: String? = null)

@Serializable
data class RouterAdmin(
    val active: Boolean = true,
    @SerialName("polled_at") val polledAt: String? = null,
    val site: String? = null,
    val api: RouterApi? = null,
    val stats: RouterStats = RouterStats(),
    val tabs: List<String> = emptyList(),
    val connecting: Boolean = false,
    val ai: RouterAi = RouterAi(),
)

@Serializable data class TunnelOption(val id: Long = 0, val name: String = "", val address: String = "", val router: String? = null)

@Serializable
data class RouterOptions(
    val areas: List<IdName> = emptyList(),
    val sites: List<IdName> = emptyList(),
    val tunnels: List<TunnelOption> = emptyList(),
    val tunnel: Boolean = false,
    @SerialName("panel_ok") val panelOk: Boolean = true,
    val count: Int = 0,
    val max: Int? = null,
) {
    val full: Boolean get() = max != null && count >= max
}

@Serializable
data class RouterValues(
    val id: Long = 0,
    val name: String = "",
    @SerialName("area_id") val areaId: Long? = null,
    @SerialName("site_id") val siteId: Long? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val host: String = "",
    @SerialName("api_port") val apiPort: Int = 8728,
    @SerialName("api_ssl") val apiSsl: Boolean = false,
    @SerialName("api_username") val apiUsername: String = "",
    @SerialName("wan_interface") val wanInterface: String = "",
    @SerialName("is_active") val isActive: Boolean = true,
    val notes: String = "",
)

@Serializable data class RouterFormData(val router: RouterValues = RouterValues())

@Serializable data class TestIface(val name: String = "", val type: String = "", val running: Boolean = false)

@Serializable
data class RouterTest(
    val message: Prose? = null,
    val latency: Int = 0,
    val identity: String? = null,
    val version: String? = null,
    val board: String? = null,
    val uptime: String? = null,
    val interfaces: List<TestIface> = emptyList(),
)

@Serializable
data class ConnectRouter(
    val id: Long = 0,
    val name: String = "",
    val host: String = "",
    val port: Int = 8728,
    val user: String = "",
    val status: String = "",
    val identity: String? = null,
)

@Serializable
data class ConnectInfo(
    val router: ConnectRouter = ConnectRouter(),
    val tunnel: Boolean = false,
    val ready: Boolean = false,
    val command: String? = null,
    val expires: String? = null,
    val script: String? = null,
    @SerialName("script_error") val scriptError: String? = null,
    val file: String = "",
)

@Serializable data class ConnectStep(val state: String = "wait", val detail: Prose? = null)

@Serializable
data class ConnectStatus(
    val steps: Map<String, ConnectStep> = emptyMap(),
    val done: Boolean = false,
    val router: ConnectRouter = ConnectRouter(),
)

@Serializable
data class Diagnosis(
    val level: String = "",
    @SerialName("level_label") val levelLabel: String = "",
    val text: String = "",
    val reachable: Boolean = true,
)

// الأقسام الحية -----------------------------------------------------------

@Serializable
data class HsActive(
    val id: String = "",
    val user: String = "",
    val device: String? = null,
    val mac: String = "",
    val address: String = "",
    val uptime: Long = 0,
    val left: Long? = null,
    val down: Long = 0,
    val up: Long = 0,
    @SerialName("login_by") val loginBy: String = "",
    val server: String = "",
    val owner: String? = null,
    @SerialName("owner_id") val ownerId: Long? = null,
)

@Serializable
data class PppActive(
    val id: String = "",
    val user: String = "",
    val service: String = "",
    val mac: String = "",
    val address: String = "",
    val uptime: Long = 0,
    val owner: String? = null,
    @SerialName("owner_id") val ownerId: Long? = null,
)

@Serializable
data class TabActive(
    val hotspot: List<HsActive> = emptyList(),
    val ppp: List<PppActive> = emptyList(),
    @SerialName("can_disconnect") val canDisconnect: Boolean = false,
    @SerialName("can_block") val canBlock: Boolean = false,
)

@Serializable
data class HsHost(
    val id: String = "",
    val name: String? = null,
    val mac: String = "",
    val address: String = "",
    val state: String = "guest",
    val uptime: Long = 0,
    val idle: Long = 0,
    val down: Long = 0,
    val up: Long = 0,
)

@Serializable
data class DhcpLease(
    val id: String = "",
    val name: String? = null,
    val mac: String = "",
    val address: String = "",
    val server: String = "",
    val status: String = "",
    @SerialName("last_seen") val lastSeen: Long = 0,
    val dynamic: Boolean = false,
)

@Serializable
data class TabHosts(
    val hosts: List<HsHost> = emptyList(),
    val leases: List<DhcpLease> = emptyList(),
    @SerialName("can_block") val canBlock: Boolean = false,
)

@Serializable
data class LocalUser(
    val id: String = "",
    val name: String = "",
    val profile: String = "",
    val uptime: Long = 0,
    val bytes: Long = 0,
    @SerialName("limit_uptime") val limitUptime: Long = 0,
    @SerialName("limit_bytes") val limitBytes: Long = 0,
    val mac: String? = null,
    val disabled: Boolean = false,
    val comment: String = "",
    val managed: Boolean = false,
    val owner: String? = null,
    @SerialName("owner_id") val ownerId: Long? = null,
)

@Serializable
data class TabUsers(
    val users: List<LocalUser> = emptyList(),
    val matched: Int = 0,
    val total: Int = 0,
    val managed: Int = 0,
    val profiles: List<String> = emptyList(),
)

@Serializable
data class PppSecret(
    val id: String = "",
    val name: String = "",
    val service: String = "",
    val profile: String = "",
    @SerialName("remote_address") val remoteAddress: String? = null,
    @SerialName("caller_id") val callerId: String? = null,
    @SerialName("last_logout") val lastLogout: String? = null,
    val disabled: Boolean = false,
    val managed: Boolean = false,
    val owner: String? = null,
    @SerialName("owner_id") val ownerId: Long? = null,
)

@Serializable
data class PppProfile(
    val name: String = "",
    val rate: String? = null,
    val local: String? = null,
    val remote: String? = null,
    val dns: String? = null,
    @SerialName("only_one") val onlyOne: String? = null,
)

@Serializable data class TabPpp(val secrets: List<PppSecret> = emptyList(), val profiles: List<PppProfile> = emptyList())

@Serializable
data class IpBinding(
    val id: String = "",
    val mac: String? = null,
    val address: String? = null,
    val type: String = "regular",
    val server: String = "all",
    val comment: String = "",
    val disabled: Boolean = false,
)

@Serializable data class TabBindings(val bindings: List<IpBinding> = emptyList())

@Serializable data class WalledHost(val id: String = "", val host: String? = null, val action: String = "allow", val hits: Long = 0, val comment: String = "")
@Serializable data class WalledIp(val id: String = "", val host: String? = null, val address: String? = null, val action: String = "accept", val comment: String = "")
@Serializable data class TabWalled(val hosts: List<WalledHost> = emptyList(), val ips: List<WalledIp> = emptyList())

@Serializable
data class RouterIface(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    val running: Boolean = false,
    val disabled: Boolean = false,
    val mac: String? = null,
    val rx: Long = 0,
    val tx: Long = 0,
    @SerialName("link_up") val linkUp: String? = null,
    @SerialName("link_downs") val linkDowns: Int = 0,
    val comment: String = "",
    val dynamic: Boolean = false,
    val wan: Boolean = false,
    val locked: String? = null,
)

@Serializable data class TabInterfaces(val interfaces: List<RouterIface> = emptyList(), @SerialName("can_toggle") val canToggle: Boolean = false)

@Serializable
data class RouterQueue(
    val name: String = "",
    val target: String = "",
    @SerialName("max_limit") val maxLimit: String? = null,
    @SerialName("rate_down") val rateDown: Long = 0,
    @SerialName("rate_up") val rateUp: Long = 0,
    @SerialName("bytes_down") val bytesDown: Long = 0,
    @SerialName("bytes_up") val bytesUp: Long = 0,
    val dynamic: Boolean = false,
    val disabled: Boolean = false,
)

@Serializable data class TabQueues(val queues: List<RouterQueue> = emptyList())

@Serializable
data class Neighbor(
    val identity: String? = null,
    val `interface`: String = "",
    val address: String? = null,
    val mac: String? = null,
    val platform: String? = null,
    val board: String? = null,
    val version: String? = null,
    val uptime: String? = null,
)

@Serializable data class TabNeighbors(val neighbors: List<Neighbor> = emptyList())

@Serializable data class RouterLog(val time: String = "", val topics: String = "", val message: String = "", val level: String = "info")
@Serializable data class TabLogs(val logs: List<RouterLog> = emptyList())

@Serializable data class RouterService(val name: String = "", val port: String = "", val address: String? = null, val disabled: Boolean = false)
@Serializable data class TabTools(val services: List<RouterService> = emptyList())

@Serializable
data class RouterFile(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    val size: Long? = null,
    @SerialName("size_text") val sizeText: String? = null,
    val created: String? = null,
    val removable: Boolean = false,
)

@Serializable data class TabFiles(val files: List<RouterFile> = emptyList())

@Serializable data class ProfileCount(val profile: String = "", val count: Int = 0)

@Serializable
data class TabImport(
    val hotspot: List<ProfileCount> = emptyList(),
    val ppp: List<ProfileCount> = emptyList(),
    val categories: List<IdName> = emptyList(),
    val plans: List<IdName> = emptyList(),
    @SerialName("can_cards") val canCards: Boolean = false,
    @SerialName("can_ppp") val canPpp: Boolean = false,
)

@Serializable
data class TabSetup(
    val script: String = "",
    val key: String = "",
    val panel: String = "",
    val dir: String = "",
    @SerialName("can_deploy") val canDeploy: Boolean = false,
)

@Serializable
data class RouterTask(
    val id: Long = 0,
    val action: String = "",
    val target: String? = null,
    val status: String = "",
    val attempts: Int = 0,
    val error: Prose? = null,
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable data class TabTasks(val tasks: List<RouterTask> = emptyList())

@Serializable
data class HsServer(
    val name: String = "",
    val `interface`: String? = null,
    val profile: String = "",
    val pool: String? = null,
    val disabled: Boolean = false,
    val dir: String? = null,
    val dns: String? = null,
    @SerialName("login_by") val loginBy: String? = null,
)

@Serializable data class HsFile(val name: String = "", val role: String = "", val size: Long = 0, val created: String? = null)
@Serializable data class HsPage(val mode: String = "", val dir: String = "", val at: String = "")
@Serializable data class HsDeploy(val status: String = "", val message: Prose = "", val at: String = "")
@Serializable data class HsSdk(val name: String = "", val present: Boolean = false, val config: Boolean = false)

@Serializable
data class TabHotspot(
    val servers: List<HsServer> = emptyList(),
    val dir: String? = null,
    val files: List<HsFile> = emptyList(),
    @SerialName("active_users") val activeUsers: Int = 0,
    val page: HsPage? = null,
    val last: HsDeploy? = null,
    val sdk: HsSdk = HsSdk(),
    @SerialName("has_custom") val hasCustom: Boolean = false,
    @SerialName("can_manage") val canManage: Boolean = false,
)

// ---------------------------------------------------------------------
// الأبراج والمواقع، والروابط بينها، والأنفاق الآمنة
// ---------------------------------------------------------------------

@Serializable
data class SiteRow(
    val id: Long = 0,
    val name: String = "",
    val type: String = "tower",
    @SerialName("area_id") val areaId: Long? = null,
    val area: String? = null,
    val height: Int? = null,
    val address: String? = null,
    val notes: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val routers: Int = 0,
    val subscribers: Int = 0,
    val units: Int = 0,
    val links: Int = 0,
)

@Serializable
data class SitesList(
    val items: List<SiteRow> = emptyList(),
    val areas: List<IdName> = emptyList(),
    @SerialName("can_manage") val canManage: Boolean = false,
    val types: List<KeyLabel> = emptyList(),
    @SerialName("link_types") val linkTypes: List<KeyLabel> = emptyList(),
)

@Serializable data class SiteRouter(val id: Long = 0, val name: String = "", val status: String = "", val host: String = "", val users: Int = 0, val active: Boolean = true)

@Serializable
data class SiteSubscriber(
    val id: Long = 0,
    val name: String = "",
    val phone: String? = null,
    val status: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
    val plan: String = "",
)

@Serializable data class SiteUnit(val id: Long = 0, val item: String = "", val serial: String? = null, val mac: String? = null)

@Serializable
data class SiteLink(
    val id: Long = 0,
    @SerialName("other_id") val otherId: Long = 0,
    val other: String = "",
    val type: String = "",
    val capacity: String? = null,
    val label: String? = null,
)

@Serializable
data class SiteDetail(
    val site: SiteRow = SiteRow(),
    val routers: List<SiteRouter> = emptyList(),
    val subscribers: List<SiteSubscriber> = emptyList(),
    val units: List<SiteUnit> = emptyList(),
    val links: List<SiteLink> = emptyList(),
    val sites: List<IdName> = emptyList(),
    val areas: List<IdName> = emptyList(),
    @SerialName("can_manage") val canManage: Boolean = false,
    val types: List<KeyLabel> = emptyList(),
    @SerialName("link_types") val linkTypes: List<KeyLabel> = emptyList(),
)

@Serializable
data class TunnelRow(
    val id: Long = 0,
    val name: String = "",
    val address: String = "",
    val connected: Boolean = false,
    val handshake: String? = null,
    val rx: Long = 0,
    val tx: Long = 0,
    @SerialName("router_id") val routerId: Long? = null,
    val router: String? = null,
)

@Serializable data class TunnelsList(val available: Boolean = false, val items: List<TunnelRow> = emptyList())
@Serializable data class TunnelScript(val id: Long = 0, val name: String = "", val address: String = "", val script: String = "")

// ---------------------------------------------------------------------
// فحص الكابلات
// ---------------------------------------------------------------------

@Serializable data class CableRouter(val id: Long = 0, val name: String = "", val status: String = "", val active: Boolean = true)
@Serializable data class CableStats(val bad: Int = 0, val warn: Int = 0, val ok: Int = 0, val checks: Int = 0)

/** طرف كابل في خريطة الكابلات */
@Serializable
data class CableEnd(
    val id: Long? = null,
    val name: String = "",
    val port: String = "",
    val model: String = "",
    val address: String = "",
    val kind: String = "",
)

@Serializable
data class CablePairLite(val no: Int = 0, val hex: String = "", val color: String = "", val cls: String = "muted", val text: String = "", val m: Int? = null, val state: String = "")

@Serializable
data class CableLink(
    val from: CableEnd = CableEnd(),
    val to: CableEnd = CableEnd(),
    val both: Boolean = false,
    val check: Long = 0,
    val level: String = "ok",
    val summary: Prose = "",
    val at: String? = null,
    val length: Int? = null,
    val pairs: List<CablePairLite> = emptyList(),
)

@Serializable
data class CableHistory(
    val id: Long = 0,
    @SerialName("router_id") val routerId: Long = 0,
    val router: String = "",
    val port: String = "",
    val level: String = "ok",
    val summary: Prose = "",
    val length: Int? = null,
    val source: String = "manual",
    val by: String? = null,
    val at: String? = null,
)

@Serializable
data class CableSettings(
    val auto: Boolean = false,
    @SerialName("interval_hours") val intervalHours: Int = 6,
    @SerialName("errors_min") val errorsMin: Int = 20,
    @SerialName("downs_min") val downsMin: Int = 5,
)

@Serializable
data class CablesIndex(
    val routers: List<CableRouter> = emptyList(),
    val selected: Long = 0,
    val stats: CableStats = CableStats(),
    val links: List<CableLink> = emptyList(),
    val history: List<CableHistory> = emptyList(),
    val settings: CableSettings = CableSettings(),
    @SerialName("last_scan") val lastScan: String? = null,
    @SerialName("can_deep") val canDeep: Boolean = false,
)

@Serializable data class CableSystem(val id: Long = 0, val name: String = "")

/** الجهاز على الطرف الآخر من المنفذ */
@Serializable
data class CablePeer(
    val kind: String = "",
    val name: String? = null,
    val identity: String = "",
    val system: CableSystem? = null,
    @SerialName("remote_port") val remotePort: String = "",
    val address: String = "",
    val mac: String = "",
    val model: String = "",
    val platform: String = "",
    val version: String = "",
    val via: String = "",
    val others: Int = 0,
    val macs: Int = 0,
    val remembered: Boolean = false,
    val seen: String? = null,
)

@Serializable data class CablePortLast(val level: String = "ok", val summary: Prose = "", val ago: String = "")

@Serializable
data class CablePort(
    val name: String = "",
    val comment: String = "",
    val running: Boolean = false,
    val disabled: Boolean = false,
    @SerialName("link_downs") val linkDowns: Int = 0,
    val errors: Long = 0,
    val wan: Boolean = false,
    val sfp: Boolean = false,
    val peer: CablePeer? = null,
    val last: CablePortLast? = null,
)

@Serializable data class CablePorts(val router: IdName = IdName(), val ports: List<CablePort> = emptyList())

@Serializable data class CableFinding(val level: String = "info", val text: Prose = "", val code: String = "")

@Serializable
data class CablePair(
    val no: Int = 0,
    val pins: String = "",
    val color: String = "",
    val hex: String = "",
    val state: String = "",
    val text: String = "",
    val m: Int? = null,
    val cls: String = "ok",
)

@Serializable
data class CableWire(
    val pin: Int = 0,
    val color: String = "",
    val pair: Int = 0,
    val striped: Boolean = false,
    val hex: String = "",
    val partner: Int = 0,
    val state: String = "",
    val cls: String = "ok",
    val text: String = "",
    val m: Int? = null,
)

@Serializable
data class CableCounter(val key: String = "", val label: String = "", val group: String = "other", val total: Long = 0, val now: Long? = null, val since: Long? = null)

@Serializable data class DeepOffer(val ok: Boolean = false, val reason: Prose? = null, val poe: Boolean = false)
@Serializable data class CableSaved(val at: String? = null, val ago: String = "", val source: String = "")

/** نتيجة فحص منفذ (يدوي أو عميق أو محفوظ) */
@Serializable
data class CableResult(
    val id: Long = 0,
    val level: String = "ok",
    val headline: Prose = "",
    val findings: List<CableFinding> = emptyList(),
    val pairs: List<CablePair> = emptyList(),
    val wires: List<CableWire> = emptyList(),
    val link: List<List<String>> = emptyList(),
    val counters: List<CableCounter> = emptyList(),
    val links: List<List<String>> = emptyList(),
    val sfp: List<List<String>> = emptyList(),
    val port: String = "",
    val comment: String = "",
    val running: Boolean = false,
    val length: Int? = null,
    @SerialName("prev_length") val prevLength: Int? = null,
    val deep: Boolean = false,
    val peer: CablePeer? = null,
    val at: String? = null,
    val wan: Boolean = false,
    val router: String = "",
    @SerialName("router_id") val routerId: Long? = null,
    @SerialName("deep_offer") val deepOffer: DeepOffer? = null,
    val saved: CableSaved? = null,
)

@Serializable data class CableResultReply(val result: CableResult = CableResult())
