package com.madixnexus.android.ui.nav

import kotlinx.serialization.Serializable

// مسارات التنقل (آمنة النوع)

@Serializable data object MainR

// الشبكة
@Serializable data object RoutersR
@Serializable data class RouterR(val id: Long)
@Serializable data class SessionsR(val router: Long? = null)
@Serializable data class HistoryR(val q: String? = null)
@Serializable data object MapR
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
@Serializable data object CategoriesR

// المشتركون
@Serializable data class SubscribersR(val state: String? = null, val plan: Long? = null, val area: Long? = null, val title: String? = null)
@Serializable data class SubscriberR(val id: Long)
@Serializable data class SubscriberFormR(val id: Long? = null)
@Serializable data object PlansR
@Serializable data class PlanFormR(val id: Long? = null)
@Serializable data object AreasR

// المبيعات
@Serializable data class SalesR(val distributor: Long? = null)
@Serializable data class SaleR(val id: Long)
@Serializable data class NewSaleR(val distributor: Long? = null)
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
@Serializable data object ExpensesR
@Serializable data object InventoryR
@Serializable data class InventoryItemR(val id: Long)
@Serializable data class InventoryUnitsR(val item: Long? = null, val status: String? = null)
@Serializable data class InventoryUnitR(val id: Long)
@Serializable data class InventoryMovesR(val item: Long? = null)
@Serializable data object SmsR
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

// الإعدادات
@Serializable data object SettingsR
@Serializable data object AccountR
@Serializable data object SecurityR
@Serializable data object NetworksR
@Serializable data object AboutR

/** تحويل رابط من نتائج البحث أو التنبيهات إلى شاشة في التطبيق */
fun routeFor(url: String): Any? {
    val known = setOf(
        "cards", "check", "subscribers", "routers", "sales", "distributors", "maintenance", "outages", "power", "inventory",
        "employees", "jobs", "sessions", "alerts", "reports", "monitor", "batches", "categories", "plans", "areas",
        "expenses", "usage", "devices", "audit", "sms", "map", "sites",
    )
    val query = url.substringAfter('?', "")
    val q = query.split('&').firstOrNull { it.startsWith("q=") }?.substringAfter("q=")?.let { java.net.URLDecoder.decode(it, "UTF-8") }
    val all = url.substringBefore('?').substringAfter("://").split('/').filter { it.isNotBlank() }
    val start = all.indexOfFirst { it in known }
    if (start < 0) return null
    val path = all.drop(start)
    val id = path.getOrNull(1)?.toLongOrNull()
    return when (path[0]) {
        "cards" -> if (id != null) CardR(id) else CardsR()
        "check" -> path.getOrNull(2)?.toLongOrNull()?.let { CardR(it) } ?: LookupR()
        "subscribers" -> if (id != null) SubscriberR(id) else SubscribersR()
        "routers" -> if (id != null) RouterR(id) else RoutersR
        "sales" -> if (id != null) SaleR(id) else SalesR()
        "distributors" -> if (id != null) DistributorR(id) else DistributorsR
        "maintenance" -> if (id != null) TaskR(id) else TasksR
        "outages" -> if (id != null) OutageR(id) else OutagesR
        "power" -> if (id != null) PowerDetailR(id) else PowerR
        "inventory" -> when (path.getOrNull(1)) {
            "units" -> path.getOrNull(2)?.toLongOrNull()?.let { InventoryUnitR(it) } ?: InventoryUnitsR()
            "movements" -> InventoryMovesR()
            else -> if (id != null) InventoryItemR(id) else InventoryR
        }
        "employees" -> if (id != null) EmployeeFormR(id) else EmployeesR
        "jobs" -> if (id != null) JobR(id) else JobsR
        "sessions" -> if (path.getOrNull(1) == "history") HistoryR(q) else SessionsR()
        "alerts" -> AlertsR
        "reports" -> ReportsR
        "monitor" -> MonitorR
        "batches" -> BatchesR
        "categories" -> CategoriesR
        "plans" -> PlansR
        "areas" -> AreasR
        "expenses" -> ExpensesR
        "usage" -> UsageR
        "devices" -> NetDevicesR
        "audit" -> AuditR
        "sms" -> when (path.getOrNull(1)) {
            "log" -> path.getOrNull(2)?.toLongOrNull()?.let { SmsMessageR(it) } ?: SmsLogR
            "settings" -> SmsSettingsR
            else -> SmsR
        }
        "map", "sites" -> MapR
        else -> null
    }
}
