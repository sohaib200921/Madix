package com.madixnexus.desktop.ui.screens.more

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.Constellation
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Grid
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.*
import com.madixnexus.desktop.ui.screens.platform.PlatformBanners
import com.madixnexus.desktop.ui.screens.platform.platformBannerCount
import com.madixnexus.desktop.ui.theme.Brand
import com.madixnexus.desktop.ui.theme.Palette
import com.madixnexus.desktop.ui.theme.Theme

/** قسم في المزيد؛ [badge] مفتاح عدّاد من حالة المنصة (inbox أو support)، أو ai لشارة المساعد في القائمة الجانبية */
data class Module(val label: String, val icon: ImageVector, val tint: Color, val route: Any, val badge: String? = null)
data class ModuleGroup(val title: String, val items: List<Module>)

/** أقسام التطبيق المتاحة للموظف حسب صلاحياته وما يدعمه الخادم */
fun modulesFor(s: Session, c: Palette): List<ModuleGroup> {
    fun f(feature: String) = s.has(feature)
    val network = buildList {
        if (s.can("routers.view")) add(Module("أجهزة MikroTik", Lucide.Router, c.primary, RoutersR()))
        if (s.can("sessions.view")) add(Module("المتصلون", Lucide.Activity, c.success, SessionsR()))
        if (s.can("sessions.view") && f("history")) add(Module("سجل الجلسات", Lucide.History, c.info, HistoryR()))
        if (s.can("map.view") && f("map")) add(Module("الخريطة", Lucide.Map, c.accent, MapR()))
        if (s.can("map.view") && f("sites")) add(Module("الأبراج والمواقع", Lucide.RadioTower, c.primary, SitesR))
        if (s.can("routers.manage") && f("tunnels")) add(Module("الأنفاق الآمنة", Lucide.Waypoints, c.violet, TunnelsR))
        if (s.can("routers.cables") && f("cables")) add(Module("فحص الكابلات", Lucide.EthernetPort, c.accent, CablesR()))
        if (s.can("power.view") && f("power")) add(Module("الطاقة", Lucide.BatteryCharging, c.warning, PowerR))
        if (s.can("outages.view") && f("outages")) add(Module("الانقطاعات", Lucide.Unplug, c.danger, OutagesR))
        if (s.can("usage.view") && f("usage")) add(Module("الاستهلاك", Lucide.Gauge, c.violet, UsageR))
        if (s.can("devices.view") && f("net_devices")) add(Module("الأجهزة", Lucide.MonitorSmartphone, c.info, NetDevicesR))
    }
    val cards = buildList {
        if (s.can("cards.view")) add(Module("الكروت", Lucide.Ticket, c.primary, CardsR()))
        if (s.can("check.use", "cards.view")) add(Module("فحص كرت", Lucide.ScanLine, c.accent, LookupR()))
        if (s.can("cards.generate")) add(Module("توليد كروت", Lucide.WandSparkles, c.violet, GenerateR()))
        if (s.can("cards.monitor") && f("monitor")) add(Module("مراقبة الكروت", Lucide.Eye, c.success, MonitorR))
        if (s.can("cards.view")) add(Module("الدفعات", Lucide.Boxes, c.info, BatchesR))
        if (s.can("cards.print", "print.templates")) add(Module("طباعة الكروت", Lucide.Printer, c.primary, PrintR()))
        if (s.can("categories.view", "cards.view")) add(Module("الفئات", Lucide.Layers, c.warning, CategoriesR))
        if (s.can("cards.accounts") && f("cards_admin")) add(Module("الحسابات الخاصة", Lucide.KeyRound, c.accent, AccountsR))
        if (s.can("cards.import") && f("cards_admin")) add(Module("استيراد كروت", Lucide.FileUp, c.primary, ImportR))
        if (s.can("cards.short") && f("cards_admin")) add(Module("مختصر الأرقام", Lucide.Scissors, c.violet, ShortenerR()))
        if (s.can("settings.manage") && f("module_settings")) add(Module("إعدادات الكروت", Lucide.SlidersHorizontal, c.textDim, ModuleSettingsR("cards")))
    }
    val hotspot = buildList {
        if (s.can("hotspot.manage") && f("hotspot_admin")) {
            add(Module("ربط Hot Spot", Lucide.Wifi, c.primary, HotspotR))
            add(Module("صفحة الدخول", Lucide.LayoutTemplate, c.violet, LoginPageR))
        }
        if (s.can("hotspot.log") && f("hotspot_admin")) add(Module("سجل الدخول", Lucide.LogIn, c.info, LoginLogR()))
        if (s.can("hotspot.ads") && f("hotspot_admin")) add(Module("الإعلانات", Lucide.Megaphone, c.warning, HotspotAdsR))
        if (s.can("settings.manage") && f("module_settings") && f("hotspot_admin")) {
            add(Module("إعدادات Hot Spot", Lucide.SlidersHorizontal, c.textDim, ModuleSettingsR("hotspot")))
        }
    }
    val subs = buildList {
        if (s.can("subscribers.view")) add(Module("المشتركون", Lucide.Users, c.primary, SubscribersR()))
        if (s.can("plans.view", "subscribers.view") && f("plans")) add(Module("الباقات", Lucide.Package, c.violet, PlansR))
        if (s.can("subscribers.messages") && f("inbox")) add(Module("رسائل المشتركين", Lucide.Inbox, c.success, InboxR(), badge = "inbox"))
        if (s.can("subscribers.view", "areas.manage") && f("areas")) add(Module("المناطق", Lucide.MapPin, c.accent, AreasR))
        if (s.can("settings.manage") && f("module_settings")) add(Module("إعدادات المشتركين", Lucide.SlidersHorizontal, c.textDim, ModuleSettingsR("subscribers")))
    }
    val money = buildList {
        if (s.can("sales.view")) add(Module("المبيعات", Lucide.ShoppingCart, c.success, SalesR()))
        if (s.can("distributors.view")) add(Module("الموزعون", Lucide.Store, c.primary, DistributorsR))
        if (s.can("reports.view", "reports.financial", "inventory.view")) add(Module("التقارير", Lucide.ChartColumn, c.accent, ReportsR))
        if (s.can("expenses.view") && f("expenses")) add(Module("المصروفات", Lucide.Wallet, c.danger, ExpensesR))
    }
    val ops = buildList {
        if (s.can("maintenance.view", "maintenance.work", "maintenance.manage") && f("maintenance")) add(Module("الصيانة", Lucide.Wrench, c.warning, TasksR))
        if (s.can("inventory.view")) add(Module("المخزون", Lucide.Warehouse, c.info, InventoryR))
        if (s.can("sms.send", "sms.log", "sms.manage")) {
            add(Module("الرسائل", Lucide.MessageSquare, c.success, if (s.can("sms.send")) SmsR() else if (s.can("sms.log")) SmsLogR else SmsSettingsR))
        }
        if (s.can("alerts.view")) add(Module("التنبيهات", Lucide.Bell, c.danger, AlertsR))
    }
    val admin = buildList {
        if (s.can("employees.manage") && f("employees")) add(Module("الموظفون", Lucide.UserCog, c.primary, EmployeesR))
        if (s.can("audit.view") && f("audit")) add(Module("سجل النشاط", Lucide.ListChecks, c.violet, AuditR))
        if (s.can("jobs.view") && f("jobs")) add(Module("العمليات", Lucide.ListTodo, c.info, JobsR))
        if (s.can("assistant.use") && f("assistant")) add(Module("المساعد الذكي", Lucide.Sparkles, c.accent, AssistantR, badge = "ai"))
        if (s.can("telegram.manage") && f("telegram")) add(Module("بوت تيليجرام", Lucide.Send, c.info, TelegramR))
        if (s.can("settings.manage") && f("system_settings")) add(Module("إعدادات النظام", Lucide.ServerCog, c.primary, SystemSettingsR()))
        if (s.can("backup.manage") && f("system_settings")) add(Module("النسخ الاحتياطي", Lucide.Archive, c.success, BackupsR))
        if (s.user?.isOwner == true && f("server")) add(Module("الخادم", Lucide.Server, c.violet, ServerR))
        add(Module("الإعدادات", Lucide.Settings, c.textDim, SettingsR))
    }
    // ميزات المنصة: تظهر في نظام الزبون على المنصة فقط
    val platform = buildList {
        if (s.can("billing.manage") && f("billing")) add(Module("الاشتراك", Lucide.BadgeCheck, c.primary, BillingR))
        if (s.can("support.use") && f("support")) add(Module("الدعم", Lucide.LifeBuoy, c.info, SupportR, badge = "support"))
    }
    return listOf(
        ModuleGroup("الشبكة", network), ModuleGroup("الكروت", cards), ModuleGroup("Hot Spot", hotspot), ModuleGroup("المشتركون", subs),
        ModuleGroup("المالية", money), ModuleGroup("التشغيل", ops), ModuleGroup("الإدارة", admin), ModuleGroup("المنصة", platform),
    ).filter { it.items.isNotEmpty() }
}
