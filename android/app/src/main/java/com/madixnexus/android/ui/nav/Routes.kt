package com.madixnexus.android.ui.nav

import kotlinx.serialization.Serializable
import java.net.URLDecoder
import java.net.URLEncoder

// مسارات التنقل (آمنة النوع)

@Serializable data object MainR

// الشبكة
@Serializable data class RoutersR(val area: Long? = null, val title: String? = null)
@Serializable data class RouterR(val id: Long)
@Serializable data class RouterFormR(val id: Long? = null, val host: String? = null, val name: String? = null, val lat: String? = null, val lng: String? = null)
@Serializable data class RouterConnectR(val id: Long? = null)
@Serializable data class RouterTabR(val id: Long, val tab: String, val name: String? = null)
@Serializable data class SessionsR(val router: Long? = null)
@Serializable data class HistoryR(val q: String? = null)
@Serializable data class MapR(val focus: String? = null)
@Serializable data object SitesR
@Serializable data class SiteR(val id: Long)
@Serializable data class SiteFormR(val id: Long? = null, val lat: String? = null, val lng: String? = null)
@Serializable data object TunnelsR
@Serializable data class CablesR(val router: Long? = null)
@Serializable data class CableTestR(val router: Long, val port: String, val name: String? = null)
@Serializable data class CableCheckR(val id: Long)
@Serializable data object PowerR
@Serializable data class PowerDetailR(val id: Long)
@Serializable data object OutagesR
@Serializable data class OutageR(val id: Long)
@Serializable data class OutageFormR(val id: Long? = null)
@Serializable data object UsageR
@Serializable data object NetDevicesR

// الكروت
@Serializable data class CardsR(val batch: Long? = null, val status: String? = null, val category: Long? = null, val title: String? = null)
@Serializable data class CardR(val id: Long)
@Serializable data class LookupR(val q: String? = null)
@Serializable data class GenerateR(val category: Long? = null)
@Serializable data object MonitorR
@Serializable data object BatchesR
@Serializable data class BatchR(val id: Long)
@Serializable data object CategoriesR
@Serializable data class CategoryFormR(val id: Long? = null)
@Serializable data object AccountsR
@Serializable data class AccountFormR(val id: Long? = null)
@Serializable data object ImportR
@Serializable data class ShortenerR(val batch: Long? = null)
@Serializable data class ModuleSettingsR(val module: String)

// طباعة الكروت وقوالبها
@Serializable data class PrintR(val batch: Long? = null, val category: Long? = null, val sale: Long? = null, val ids: String? = null, val filter: String? = null, val title: String? = null)
@Serializable data class TemplateR(val id: Long? = null)

// Hot Spot
@Serializable data object HotspotR
@Serializable data class LoginLogR(val result: String? = null, val reason: String? = null, val router: Long? = null, val q: String? = null)
@Serializable data object HotspotAdsR
@Serializable data class AdFormR(val id: Long? = null)
@Serializable data object LoginPageR
@Serializable data class PageFileR(val path: String)
@Serializable data object PagePickR

// المشتركون
@Serializable data class SubscribersR(val state: String? = null, val plan: Long? = null, val area: Long? = null, val title: String? = null)
@Serializable data class SubscriberR(val id: Long)
@Serializable data class SubscriberFormR(val id: Long? = null)
@Serializable data object SmartImportR
@Serializable data object PlansR
@Serializable data class PlanFormR(val id: Long? = null)
@Serializable data object AreasR

// المبيعات
@Serializable data class SalesR(val distributor: Long? = null)
@Serializable data class SaleR(val id: Long)
/** بيع جديد؛ ids أو filter لبيع كروت محددة من قائمة الكروت (بأرقامها أو كل نتائج فلاترها) */
@Serializable data class NewSaleR(val distributor: Long? = null, val category: Long? = null, val ids: String? = null, val filter: String? = null)
@Serializable data object DistributorsR
@Serializable data class DistributorR(val id: Long)
@Serializable data class DistributorFormR(val id: Long? = null)

// التقارير والتشغيل
@Serializable data object ReportsR
@Serializable data class YearReviewR(val year: Int? = null)
@Serializable data object AlertsR
@Serializable data object TasksR
@Serializable data class TaskR(val id: Long)
@Serializable data class TaskFormR(val id: Long? = null, val router: Long? = null, val site: Long? = null, val subscriber: String? = null)
/** الفني الميداني: مهامه المحفوظة على الجهاز، ومهمة منها مع نموذج الزيارة */
@Serializable data object FieldR
@Serializable data class FieldTaskR(val id: Long)
@Serializable data object ExpensesR
@Serializable data object InventoryR
@Serializable data class InventoryItemR(val id: Long)
@Serializable data class InventoryUnitsR(val item: Long? = null, val status: String? = null)
@Serializable data class InventoryUnitR(val id: Long)
@Serializable data class InventoryMovesR(val item: Long? = null)
@Serializable data class SmsR(val text: String? = null)
@Serializable data object SmsLogR
@Serializable data class SmsMessageR(val id: Long)
@Serializable data object SmsSettingsR
@Serializable data object EmployeesR
@Serializable data class EmployeeFormR(val id: Long? = null)
@Serializable data object AuditR
@Serializable data object JobsR
@Serializable data class JobR(val id: Long)
@Serializable data object AssistantR
@Serializable data object SearchR

// إدارة النظام
@Serializable data object TelegramR
@Serializable data object TelegramLinksR
@Serializable data object OutageSettingsR
@Serializable data class SystemSettingsR(val section: String? = null)
@Serializable data object BackupsR
@Serializable data object ServerR

// المنصة: رسائل المشتركين، الدعم، والاشتراك
@Serializable data class InboxR(val f: String? = null)
@Serializable data class ChatR(val id: Long)
@Serializable data object SupportR
@Serializable data class TicketR(val id: Long)
@Serializable data object BillingR
@Serializable data class TransferR(val plan: Long? = null)
@Serializable data class InvoiceR(val id: Long)

// صفحات خادم 2.8.0
@Serializable data object ControlR
@Serializable data class OperationsR(val tab: String? = null)
/** lab: فتح مختبر السعة مباشرة (رابط /metro#capacity) */
@Serializable data class MetroR(val lab: Boolean = false)
@Serializable data object LinesR
@Serializable data class LineR(val id: Long)
@Serializable data class LineFormR(val id: Long? = null)
@Serializable data object LinksR
@Serializable data class LinkR(val id: Long)
@Serializable data class LinkFormR(val id: Long? = null)
@Serializable data object RadiusR
@Serializable data object FilterR
@Serializable data class DeviceLoginsR(val f: String? = null)
@Serializable data object BillsR
@Serializable data class CommissionsR(val month: String? = null)
@Serializable data object WhatIfR

// الإعدادات
@Serializable data object SettingsR
@Serializable data object DesignsR
@Serializable data object AccountR
@Serializable data object SecurityR
@Serializable data object NotifyR
@Serializable data object WidgetsR
@Serializable data object PasskeysR
@Serializable data object NetworksR
@Serializable data object AboutR

/** تحويل رابط من نتائج البحث أو التنبيهات إلى شاشة في التطبيق */
fun routeFor(link: String): Any? {
    val fragment = link.substringAfter('#', "")
    val url = link.substringBefore('#')
    val known = setOf(
        "cards", "check", "subscribers", "routers", "sales", "distributors", "maintenance", "outages", "power", "inventory",
        "employees", "jobs", "sessions", "alerts", "reports", "monitor", "batches", "categories", "plans", "areas",
        "expenses", "usage", "devices", "audit", "sms", "map", "sites", "tunnels", "cables", "shortener",
        "hotspot", "telegram", "settings", "server", "inbox", "support", "billing", "print",
        "control", "lines", "links", "radius", "filter", "metro", "operations", "bills", "whatif", "field",
    )
    val query = url.substringAfter('?', "").split('&').filter { '=' in it }.associate { p ->
        p.substringBefore('=') to runCatching { java.net.URLDecoder.decode(p.substringAfter('='), "UTF-8") }.getOrDefault("")
    }
    val q = query["q"]?.takeIf { it.isNotBlank() }
    val all = url.substringBefore('?').substringAfter("://").split('/').filter { it.isNotBlank() }
    val start = all.indexOfFirst { it in known }
    if (start < 0) return null
    val path = all.drop(start)
    val id = path.getOrNull(1)?.toLongOrNull()
    val create = path.getOrNull(1) == "create"
    val edit = id != null && path.getOrNull(2) == "edit"
    return when (path[0]) {
        "cards" -> when {
            path.getOrNull(1) == "generate" -> GenerateR()
            path.getOrNull(1) == "monitor" -> MonitorR
            path.getOrNull(1) == "import" -> ImportR
            path.getOrNull(1) == "settings" -> ModuleSettingsR("cards")
            path.getOrNull(1) == "accounts" -> {
                val account = path.getOrNull(2)?.toLongOrNull()
                when {
                    path.getOrNull(2) == "create" -> AccountFormR()
                    account != null -> AccountFormR(account)
                    else -> AccountsR
                }
            }
            id != null -> CardR(id)
            else -> CardsR()
        }
        "check" -> path.getOrNull(2)?.toLongOrNull()?.let { CardR(it) } ?: LookupR(q)
        "subscribers" -> when {
            path.getOrNull(1) == "settings" -> ModuleSettingsR("subscribers")
            path.getOrNull(1) == "import-smart" -> SmartImportR
            create -> SubscriberFormR()
            edit -> SubscriberFormR(id)
            id != null -> SubscriberR(id)
            else -> SubscribersR(area = query["area"]?.toLongOrNull())
        }
        "routers" -> when {
            create -> RouterFormR(lat = query["lat"], lng = query["lng"])
            path.getOrNull(1) == "connect" -> RouterConnectR(path.getOrNull(2)?.toLongOrNull())
            path.getOrNull(1) == "logins" -> DeviceLoginsR(query["f"]?.takeIf { it in setOf("strange", "failed") })
            edit -> RouterFormR(id)
            id != null -> query["tab"]?.takeIf { it.isNotBlank() && it != "overview" }?.let { RouterTabR(id, it) } ?: RouterR(id)
            else -> RoutersR(area = query["area"]?.toLongOrNull())
        }
        "sales" -> when {
            create -> NewSaleR(distributor = query["distributor"]?.toLongOrNull(), category = query["category"]?.toLongOrNull())
            id != null -> SaleR(id)
            else -> SalesR()
        }
        "distributors" -> when {
            path.getOrNull(1) == "commissions" -> CommissionsR(query["month"]?.takeIf { Regex("""\d{4}-\d{2}""").matches(it) })
            create -> DistributorFormR()
            edit -> DistributorFormR(id)
            id != null -> DistributorR(id)
            else -> DistributorsR
        }
        "maintenance" -> when {
            create -> TaskFormR()
            edit -> TaskFormR(id)
            id != null -> TaskR(id)
            else -> TasksR
        }
        "field" -> query["task"]?.toLongOrNull()?.let { FieldTaskR(it) } ?: FieldR
        "outages" -> when {
            path.getOrNull(1) == "settings" -> OutageSettingsR
            create -> OutageFormR()
            id != null -> OutageR(id)
            else -> OutagesR
        }
        "power" -> if (id != null) PowerDetailR(id) else PowerR
        "inventory" -> when (path.getOrNull(1)) {
            "units" -> path.getOrNull(2)?.toLongOrNull()?.let { InventoryUnitR(it) } ?: InventoryUnitsR()
            "movements" -> InventoryMovesR()
            else -> if (id != null) InventoryItemR(id) else InventoryR
        }
        "employees" -> when {
            create -> EmployeeFormR()
            id != null -> EmployeeFormR(id)
            else -> EmployeesR
        }
        "jobs" -> if (id != null) JobR(id) else JobsR
        "sessions" -> if (path.getOrNull(1) == "history") HistoryR(q) else SessionsR()
        "alerts" -> AlertsR
        "reports" -> if (path.getOrNull(1) == "year") YearReviewR() else ReportsR
        "monitor" -> MonitorR
        "whatif" -> WhatIfR
        "batches" -> if (id != null) BatchR(id) else BatchesR
        "categories" -> when {
            create -> CategoryFormR()
            edit -> CategoryFormR(id)
            else -> CategoriesR
        }
        "shortener" -> ShortenerR(query["batch"]?.toLongOrNull())
        "plans" -> when {
            create -> PlanFormR()
            edit -> PlanFormR(id)
            else -> PlansR
        }
        "areas" -> AreasR
        "expenses" -> ExpensesR
        "usage" -> UsageR
        "devices" -> NetDevicesR
        "audit" -> AuditR
        "sms" -> when (path.getOrNull(1)) {
            "log" -> path.getOrNull(2)?.toLongOrNull()?.let { SmsMessageR(it) } ?: SmsLogR
            "settings" -> SmsSettingsR
            else -> SmsR(query["text"]?.takeIf { it.isNotBlank() })
        }
        "map" -> MapR(query["focus"]?.takeIf { Regex("(sub|site|router|node):\\d+").matches(it) })
        "sites" -> when {
            create -> SiteFormR(lat = query["lat"], lng = query["lng"])
            edit -> SiteFormR(id)
            id != null -> SiteR(id)
            else -> SitesR
        }
        "metro" -> MetroR(lab = fragment == "capacity")
        "bills" -> BillsR
        "operations" -> OperationsR(query["tab"]?.takeIf { it in setOf("incidents", "renewals", "compare", "restore") })
        "tunnels" -> TunnelsR
        "cables" -> when (path.getOrNull(1)) {
            "checks" -> path.getOrNull(2)?.toLongOrNull()?.let { CableCheckR(it) } ?: CablesR()
            else -> CablesR(query["router"]?.toLongOrNull())
        }
        "hotspot" -> when (path.getOrNull(1)) {
            "log" -> LoginLogR(q = q)
            "ads" -> {
                val ad = path.getOrNull(2)?.toLongOrNull()
                when {
                    path.getOrNull(2) == "create" -> AdFormR()
                    ad != null -> AdFormR(ad)
                    else -> HotspotAdsR
                }
            }
            "page" -> LoginPageR
            "settings" -> ModuleSettingsR("hotspot")
            else -> HotspotR
        }
        "telegram" -> if (path.getOrNull(1) == "links") TelegramLinksR else TelegramR
        "settings" -> {
            // تبويبات صفحة الإعدادات في الموقع، وما انتقل منها إلى صفحات أخرى
            val tab = query["tab"].orEmpty()
            when (tab) {
                "cards", "subscribers", "hotspot" -> ModuleSettingsR(tab)
                "telegram" -> TelegramR
                "general", "security", "sync", "notify", "retention", "backup" -> SystemSettingsR(tab)
                else -> SystemSettingsR()
            }
        }
        "server" -> ServerR
        "control" -> ControlR
        "lines" -> when {
            create -> LineFormR()
            edit -> LineFormR(id)
            id != null -> LineR(id)
            else -> LinesR
        }
        "links" -> when {
            create -> LinkFormR()
            edit -> LinkFormR(id)
            id != null -> LinkR(id)
            else -> LinksR
        }
        "radius" -> RadiusR
        "filter" -> FilterR
        "inbox" -> if (id != null) ChatR(id) else InboxR(query["f"]?.takeIf { it in setOf("waiting", "open", "all") })
        "support" -> if (id != null) TicketR(id) else SupportR
        "billing" -> if (path.getOrNull(1) == "invoice") path.getOrNull(2)?.toLongOrNull()?.let { InvoiceR(it) } ?: BillingR else BillingR
        "print" -> when {
            path.getOrNull(1) == "templates" -> TemplateR(path.getOrNull(2)?.toLongOrNull())
            else -> PrintR(
                batch = query["batch"]?.toLongOrNull()?.takeIf { query["source"] == "batch" },
                category = query["category"]?.toLongOrNull()?.takeIf { query["source"] == "category" },
                sale = query["sale"]?.toLongOrNull()?.takeIf { query["source"] == "sale" },
                ids = query["ids"]?.takeIf { query["source"] == "ids" && it.isNotBlank() },
            )
        }
        else -> null
    }
}

/**
 * فلاتر قائمة الكروت في مسار شاشة (طباعة «كل النتائج» أو بيعها) بصيغة الرابط، بمفاتيح فلاتر القائمة نفسها في الخادم
 */
object CardFilters {
    val KEYS = listOf("q", "category", "batch", "status", "distributor", "printed", "from", "to", "short")

    fun encode(filters: Map<String, Any?>): String = KEYS.mapNotNull { k ->
        filters[k]?.toString()?.takeIf { it.isNotBlank() }?.let { k + "=" + URLEncoder.encode(it, "UTF-8") }
    }.joinToString("&")

    fun decode(text: String?): Map<String, String> = text.orEmpty().split('&').mapNotNull { p ->
        val k = p.substringBefore('=')
        val v = runCatching { URLDecoder.decode(p.substringAfter('=', ""), "UTF-8") }.getOrDefault("")
        if (k in KEYS && v.isNotBlank()) k to v else null
    }.toMap()
}
