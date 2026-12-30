package com.madixnexus.desktop.ui.shell

import androidx.compose.ui.graphics.vector.ImageVector
import com.madixnexus.desktop.core.map.Spot
import com.madixnexus.desktop.core.push.canPush
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.ui.components.searchNorm
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.AccountsR
import com.madixnexus.desktop.ui.nav.AlertsR
import com.madixnexus.desktop.ui.nav.AreasR
import com.madixnexus.desktop.ui.nav.AssistantR
import com.madixnexus.desktop.ui.nav.AuditR
import com.madixnexus.desktop.ui.nav.BackupsR
import com.madixnexus.desktop.ui.nav.BatchesR
import com.madixnexus.desktop.ui.nav.BillingR
import com.madixnexus.desktop.ui.nav.BillsR
import com.madixnexus.desktop.ui.nav.CablesR
import com.madixnexus.desktop.ui.nav.CardsR
import com.madixnexus.desktop.ui.nav.CategoriesR
import com.madixnexus.desktop.ui.nav.CommissionsR
import com.madixnexus.desktop.ui.nav.ControlR
import com.madixnexus.desktop.ui.nav.DesignsR
import com.madixnexus.desktop.ui.nav.DeviceLoginsR
import com.madixnexus.desktop.ui.nav.DistributorsR
import com.madixnexus.desktop.ui.nav.EmployeesR
import com.madixnexus.desktop.ui.nav.ExpensesR
import com.madixnexus.desktop.ui.nav.FieldR
import com.madixnexus.desktop.ui.nav.FilterR
import com.madixnexus.desktop.ui.nav.GenerateR
import com.madixnexus.desktop.ui.nav.HistoryR
import com.madixnexus.desktop.ui.nav.HotspotAdsR
import com.madixnexus.desktop.ui.nav.HotspotR
import com.madixnexus.desktop.ui.nav.ImportR
import com.madixnexus.desktop.ui.nav.InboxR
import com.madixnexus.desktop.ui.nav.InventoryMovesR
import com.madixnexus.desktop.ui.nav.InventoryR
import com.madixnexus.desktop.ui.nav.InventoryUnitsR
import com.madixnexus.desktop.ui.nav.JobsR
import com.madixnexus.desktop.ui.nav.LinesR
import com.madixnexus.desktop.ui.nav.LinksR
import com.madixnexus.desktop.ui.nav.LoginLogR
import com.madixnexus.desktop.ui.nav.LoginPageR
import com.madixnexus.desktop.ui.nav.LookupR
import com.madixnexus.desktop.ui.nav.MainR
import com.madixnexus.desktop.ui.nav.MapR
import com.madixnexus.desktop.ui.nav.MetroR
import com.madixnexus.desktop.ui.nav.ModuleSettingsR
import com.madixnexus.desktop.ui.nav.MonitorR
import com.madixnexus.desktop.ui.nav.NetDevicesR
import com.madixnexus.desktop.ui.nav.NotifyR
import com.madixnexus.desktop.ui.nav.OperationsR
import com.madixnexus.desktop.ui.nav.OutageSettingsR
import com.madixnexus.desktop.ui.nav.OutagesR
import com.madixnexus.desktop.ui.nav.PlansR
import com.madixnexus.desktop.ui.nav.PowerR
import com.madixnexus.desktop.ui.nav.PrintR
import com.madixnexus.desktop.ui.nav.RadiusR
import com.madixnexus.desktop.ui.nav.ReportsR
import com.madixnexus.desktop.ui.nav.RoutersR
import com.madixnexus.desktop.ui.nav.SalesR
import com.madixnexus.desktop.ui.nav.ServerR
import com.madixnexus.desktop.ui.nav.SessionsR
import com.madixnexus.desktop.ui.nav.SettingsR
import com.madixnexus.desktop.ui.nav.ShortenerR
import com.madixnexus.desktop.ui.nav.SitesR
import com.madixnexus.desktop.ui.nav.SmartImportR
import com.madixnexus.desktop.ui.nav.SmsLogR
import com.madixnexus.desktop.ui.nav.SmsR
import com.madixnexus.desktop.ui.nav.SmsSettingsR
import com.madixnexus.desktop.ui.nav.SubscribersR
import com.madixnexus.desktop.ui.nav.SupportR
import com.madixnexus.desktop.ui.nav.SystemSettingsR
import com.madixnexus.desktop.ui.nav.TasksR
import com.madixnexus.desktop.ui.nav.TelegramLinksR
import com.madixnexus.desktop.ui.nav.TelegramR
import com.madixnexus.desktop.ui.nav.TunnelsR
import com.madixnexus.desktop.ui.nav.UsageR
import com.madixnexus.desktop.ui.nav.WhatIfR
import com.madixnexus.desktop.ui.nav.WidgetsR
import com.madixnexus.desktop.ui.screens.ops.canField
import kotlinx.coroutines.flow.filter
import kotlinx.serialization.json.add

/**
 * صفحة في القائمة الجانبية. [badge] مفتاح عدّاد: down (أجهزة منقطعة)، online (المتصلون)،
 * inbox وsupport (من حالة المنصة)، alerts (تنبيهات غير مقروءة)، ai (شارة المساعد).
 * [keys] كلمات إضافية للبحث في القائمة (مثل اسم الصفحة حين يُعرض القسم باسمه).
 */
data class NavItem(val label: String, val icon: ImageVector, val route: Any, val badge: String? = null, val keys: String = "")

/** مجموعة في القائمة: بلا عنوان (أعلى القائمة)، أو «الشبكة» المفتوحة، أو قسم يُطوى من «الأقسام» */
data class NavGroup(val title: String?, val items: List<NavItem>, val dept: Boolean = false, val icon: ImageVector? = null)

/**
 * أقسام التطبيق بترتيب قائمة الموقع («الشبكة والأقسام»): صفحات الشبكة الأساسية مفتوحة،
 * وباقي صفحاتها قسم «أدوات الشبكة»، وكل قسم آخر يُطوى ويُفتح. كل صفحة بصلاحيتها وبما يدعمه الخادم.
 */
fun desktopNav(s: Session): List<NavGroup> {
    fun f(feature: String) = s.has(feature)
    val top = buildList {
        if (s.can("dashboard.view")) add(NavItem("لوحة التحكم", Lucide.LayoutDashboard, MainR, keys = "الرئيسية"))
        if (s.can("dashboard.view") && f("control")) add(NavItem("غرفة التحكم", Lucide.Monitor, ControlR, keys = "شاشة الحائط"))
        if (s.can("assistant.use") && f("assistant")) add(NavItem("المساعد الذكي", Lucide.Sparkles, AssistantR, badge = "ai"))
    }
    val core = buildList {
        if (s.can("routers.view")) add(NavItem("أجهزة MikroTik", Lucide.Router, RoutersR(), badge = "down", keys = "راوتر مايكروتك"))
        if (s.can("sessions.view")) add(NavItem("المتصلون الآن", Lucide.Activity, SessionsR(), badge = "online", keys = "الجلسات"))
        if (s.can("lines.view") && f("lines")) add(NavItem("خطوط الإنترنت", Lucide.Globe, LinesR, keys = "الإنترنت الخط"))
        if (s.can("links.view") && f("links")) add(NavItem("جودة الروابط", Lucide.Signal, LinksR, keys = "الإشارة الرابط اللاسلكي"))
        if (s.can("map.view") && f("sites")) add(NavItem("الأبراج والمواقع", Lucide.RadioTower, SitesR))
        if (s.can("radius.manage") && f("radius")) add(NavItem("RADIUS (User Manager)", Lucide.ShieldCheck, RadiusR, keys = "User Manager راديوس السيرفر"))
    }
    val tools = buildList {
        if (s.can("routers.cables") && f("cables")) add(NavItem("فحص الكابلات", Lucide.Cable, CablesR()))
        if (s.can("routers.manage") && f("tunnels")) add(NavItem("الأنفاق الآمنة", Lucide.Waypoints, TunnelsR))
        if (s.can("routers.logins") && f("logins")) add(NavItem("الدخول إلى الأجهزة", Lucide.ShieldAlert, DeviceLoginsR(), keys = "دخول غريب محاولات فاشلة"))
        if (s.can("usage.view") && f("usage")) add(NavItem("الاستهلاك الزائد", Lucide.Gauge, UsageR))
        if (s.can("sessions.view") && f("history")) add(NavItem("سجل الجلسات", Lucide.History, HistoryR()))
        if (s.can("devices.view") && f("net_devices")) add(NavItem("الأجهزة", Lucide.Smartphone, NetDevicesR))
        if (s.can("map.view") && f("map")) add(NavItem("خريطة الشبكة", Lucide.Map, MapR()))
        if (s.can("map.view") && f("metro")) add(NavItem("مسارات الشبكة", Lucide.Waypoints, MetroR(), keys = "اتجاه التغذية مختبر السعة الأبراج"))
        // مركز المتابعة: يظهر حين يتاح للموظف تبويب واحد على الأقل (كما في الموقع)
        if (f("operations") && s.user?.opsTabs.orEmpty().isNotEmpty()) {
            add(NavItem("مركز المتابعة", Lucide.Activity, OperationsR(), keys = "البلاغات متابعة التجديد مقارنة الأبراج اختبار الاستعادة"))
        }
        if (s.can("filter.manage") && f("filter")) add(NavItem("الشبكة الآمنة", Lucide.ShieldBan, FilterR, keys = "فلترة المحتوى DNS"))
        if (s.can("power.view") && f("power")) add(NavItem("مراقبة الطاقة", Lucide.Zap, PowerR))
        if (s.can("outages.view") && f("outages")) add(NavItem("سجل الانقطاعات", Lucide.Unplug, OutagesR))
        if (s.can("settings.manage") && s.can("outages.view") && f("outages") && f("system_settings")) {
            add(NavItem("إعدادات الانقطاعات", Lucide.Settings, OutageSettingsR))
        }
        if (s.can("subscribers.view", "areas.manage") && f("areas")) add(NavItem("المناطق", Lucide.MapPin, AreasR))
        if (s.can("maintenance.view", "maintenance.work", "maintenance.manage") && f("maintenance")) {
            add(NavItem("مهام الصيانة", Lucide.Wrench, TasksR))
        }
        if (canField(s)) add(NavItem("الفني الميداني", Lucide.MapPinCheck, FieldR, badge = "field", keys = "زيارة صورة من الموقع قطعة بلا إنترنت بدون إنترنت"))
    }
    val cards = buildList {
        if (s.can("cards.view")) add(NavItem("الكروت", Lucide.Ticket, CardsR()))
        if (s.can("cards.monitor") && f("monitor")) add(NavItem("متابعة الكروت", Lucide.CreditCard, MonitorR))
        if (s.can("cards.generate")) add(NavItem("توليد كروت", Lucide.WandSparkles, GenerateR()))
        if (s.can("cards.accounts") && f("cards_admin")) add(NavItem("الحسابات الخاصة", Lucide.UserPlus, AccountsR))
        if (s.can("cards.short") && f("cards_admin")) add(NavItem("اختصار الأرقام", Lucide.Link, ShortenerR()))
        if (s.can("cards.view")) add(NavItem("الدفعات", Lucide.Boxes, BatchesR))
        if (s.can("categories.view", "cards.view")) add(NavItem("الباقات", Lucide.Layers, CategoriesR, keys = "الفئات"))
        if (s.can("check.use", "cards.view")) add(NavItem("فحص الكرت", Lucide.ScanLine, LookupR()))
        if (s.can("cards.print", "print.templates")) add(NavItem("طباعة الكروت", Lucide.Printer, PrintR(), keys = "قوالب"))
        if (s.can("cards.import") && f("cards_admin")) add(NavItem("استيراد كروت", Lucide.FileUp, ImportR))
        if (s.can("settings.manage") && f("module_settings")) add(NavItem("إعدادات الكروت", Lucide.Settings, ModuleSettingsR("cards")))
    }
    val inventory = buildList {
        if (s.can("inventory.view")) {
            add(NavItem("الأصناف", Lucide.Warehouse, InventoryR))
            add(NavItem("الأجهزة المرقّمة", Lucide.Barcode, InventoryUnitsR()))
            add(NavItem("حركات المخزون", Lucide.ArrowLeftRight, InventoryMovesR()))
        }
    }
    val subs = buildList {
        if (s.can("subscribers.view")) add(NavItem("المشتركون", Lucide.Users, SubscribersR()))
        if (s.can("plans.view", "subscribers.view") && f("plans")) add(NavItem("باقات الاشتراك", Lucide.Package, PlansR))
        if (s.can("subscribers.manage") && f("smart_import")) add(NavItem("استيراد ذكي", Lucide.ClipboardPaste, SmartImportR, keys = "إكسل واتساب لصق قائمة"))
        if (s.can("subscribers.messages") && f("inbox")) add(NavItem("رسائل المشتركين", Lucide.MessageSquare, InboxR(), badge = "inbox"))
        if (s.can("settings.manage") && f("module_settings")) add(NavItem("إعدادات المشتركين", Lucide.Settings, ModuleSettingsR("subscribers")))
    }
    val money = buildList {
        if (s.can("sales.view")) add(NavItem("المبيعات", Lucide.ShoppingCart, SalesR()))
        if (s.can("distributors.view")) add(NavItem("الموزعون", Lucide.Store, DistributorsR))
        if (s.can("distributors.view") && f("commissions")) add(NavItem("العمولات والأهداف", Lucide.BadgePercent, CommissionsR(), keys = "الأهداف ترتيب الموزعين التسوية"))
        if (s.can("expenses.view") && f("expenses")) add(NavItem("المصاريف والأرباح", Lucide.Receipt, ExpensesR))
        if (s.can("expenses.view") && f("bills")) add(NavItem("الفواتير والعقود", Lucide.CalendarClock, BillsR, keys = "الإيجار العقود الالتزامات الشهرية"))
    }
    val hotspot = buildList {
        if (f("hotspot_admin")) {
            if (s.can("hotspot.manage")) {
                add(NavItem("ربط Hot Spot", Lucide.Wifi, HotspotR))
                add(NavItem("صفحة الدخول", Lucide.LayoutTemplate, LoginPageR))
            }
            if (s.can("hotspot.log")) add(NavItem("سجل الدخول", Lucide.ListChecks, LoginLogR()))
            if (s.can("hotspot.ads")) add(NavItem("إعلانات الصفحة", Lucide.Megaphone, HotspotAdsR))
            if (s.can("settings.manage") && f("module_settings")) add(NavItem("إعدادات Hot Spot", Lucide.Settings, ModuleSettingsR("hotspot")))
        }
    }
    val sms = buildList {
        if (s.can("sms.send", "sms.log", "sms.manage")) {
            val route: Any = if (s.can("sms.send")) SmsR() else if (s.can("sms.log")) SmsLogR else SmsSettingsR
            add(NavItem("إرسال رسالة", Lucide.Send, route, keys = "sms"))
        }
    }
    val telegram = buildList {
        if (s.can("telegram.manage") && f("telegram")) {
            add(NavItem("إعداد البوت والتقارير", Lucide.Bot, TelegramR))
            add(NavItem("المشتركون المرتبطون", Lucide.Link, TelegramLinksR))
        }
    }
    val reports = buildList {
        if (s.can("reports.view", "reports.financial", "inventory.view")) add(NavItem("التقارير", Lucide.ChartColumn, ReportsR))
        if (s.can("profit.view") && f("whatif")) add(NavItem("حاسبة «لو»", Lucide.Calculator, WhatIfR, keys = "لو سعر الكرت برج جديد مصروف الربح"))
    }
    val admin = buildList {
        if (s.can("employees.manage") && f("employees")) add(NavItem("الموظفون", Lucide.UserCog, EmployeesR))
        if (s.can("audit.view") && f("audit")) add(NavItem("سجل العمليات", Lucide.ClipboardList, AuditR))
        if (s.can("alerts.view")) add(NavItem("التنبيهات", Lucide.Bell, AlertsR, badge = "alerts"))
        if (s.can("jobs.view") && f("jobs")) add(NavItem("العمليات الجارية", Lucide.Hourglass, JobsR))
        if (s.can("settings.manage") && f("system_settings")) add(NavItem("الإعدادات", Lucide.Settings, SystemSettingsR(), keys = "إعدادات النظام"))
        if (s.can("backup.manage") && f("system_settings")) add(NavItem("النسخ الاحتياطي", Lucide.Archive, BackupsR))
        if (s.user?.isOwner == true && f("server")) add(NavItem("الخادم", Lucide.Server, ServerR))
    }
    val platform = buildList {
        if (s.can("billing.manage") && f("billing")) add(NavItem("الاشتراك", Lucide.BadgeCheck, BillingR))
        if (s.can("support.use") && f("support")) add(NavItem("الدعم", Lucide.MessageCircle, SupportR, badge = "support"))
    }
    // إعدادات التطبيق والحساب لكل موظف (في الموقع من رابط الاسم أسفل القائمة): هنا أيضاً كي يجدها البحث
    val app = buildList {
        add(NavItem("مكتبة التصاميم", Lucide.SwatchBook, DesignsR, badge = "designs", keys = "المظهر الثيم الألوان الجليدي الفيروزي"))
        if (s.canPush) add(NavItem("الإشعارات", Lucide.BellRing, NotifyR, keys = "تنبيهات ويندوز ساعات الهدوء"))
        if (f("widget")) add(NavItem("بطاقات سطح المكتب", Lucide.LayoutGrid, WidgetsR, keys = "المتصلون المبيعات"))
        add(NavItem("إعدادات التطبيق", Lucide.SlidersHorizontal, SettingsR, keys = "حسابي الحساب المظهر القفل البصمة"))
    }

    return listOf(
        NavGroup(null, top),
        NavGroup("الشبكة", core),
        NavGroup("أدوات الشبكة", tools, dept = true, icon = Lucide.Network),
        NavGroup("الكروت", cards, dept = true, icon = Lucide.Ticket),
        NavGroup("المخزون", inventory, dept = true, icon = Lucide.Warehouse),
        NavGroup("المشتركون", subs, dept = true, icon = Lucide.Users),
        NavGroup("المبيعات والمالية", money, dept = true, icon = Lucide.ShoppingCart),
        NavGroup("Hot Spot", hotspot, dept = true, icon = Lucide.Wifi),
        NavGroup("الرسائل النصية", sms, dept = true, icon = Lucide.Send),
        NavGroup("بوت تيليجرام", telegram, dept = true, icon = Lucide.Bot),
        NavGroup("التقارير", reports, dept = true, icon = Lucide.ChartColumn),
        NavGroup("الإدارة", admin, dept = true, icon = Lucide.Settings),
        NavGroup("المنصة", platform, dept = true, icon = Lucide.BadgeCheck),
        NavGroup("إعدادات التطبيق", app, dept = true, icon = Lucide.SlidersHorizontal),
    ).filter { it.items.isNotEmpty() }
}

/** أول صفحة تُفتح: لوحة التحكم إن كانت مسموحة، وإلا أول صفحة في القائمة */
fun startRoute(groups: List<NavGroup>): Any = groups.firstNotNullOfOrNull { it.items.firstOrNull() }?.route ?: SettingsR

/** توحيد النص للبحث كما في الموقع، ومطابقة كل الكلمات في اسم الصفحة أو قسمها أو كلماتها الإضافية */
internal fun navFilter(groups: List<NavGroup>, words: List<String>): List<NavGroup> =
    if (words.isEmpty()) groups
    else groups.mapNotNull { g ->
        val gn = searchNorm(g.title.orEmpty())
        g.items.filter { m -> "${searchNorm(m.label)} ${searchNorm(m.keys)} $gn".let { hay -> words.all { it in hay } } }
            .takeIf { it.isNotEmpty() }?.let { g.copy(items = it) }
    }
