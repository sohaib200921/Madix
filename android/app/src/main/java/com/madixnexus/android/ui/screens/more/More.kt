package com.madixnexus.android.ui.screens.more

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
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.AppIcon
import com.madixnexus.android.ui.components.Constellation
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.AccountsR
import com.madixnexus.android.ui.nav.AlertsR
import com.madixnexus.android.ui.nav.AreasR
import com.madixnexus.android.ui.nav.AssistantR
import com.madixnexus.android.ui.nav.AuditR
import com.madixnexus.android.ui.nav.BackupsR
import com.madixnexus.android.ui.nav.BatchesR
import com.madixnexus.android.ui.nav.BillingR
import com.madixnexus.android.ui.nav.BillsR
import com.madixnexus.android.ui.nav.CablesR
import com.madixnexus.android.ui.nav.CardsR
import com.madixnexus.android.ui.nav.CategoriesR
import com.madixnexus.android.ui.nav.CommissionsR
import com.madixnexus.android.ui.nav.ControlR
import com.madixnexus.android.ui.nav.DeviceLoginsR
import com.madixnexus.android.ui.nav.DistributorsR
import com.madixnexus.android.ui.nav.EmployeesR
import com.madixnexus.android.ui.nav.ExpensesR
import com.madixnexus.android.ui.nav.FieldR
import com.madixnexus.android.ui.nav.FilterR
import com.madixnexus.android.ui.nav.GenerateR
import com.madixnexus.android.ui.nav.HistoryR
import com.madixnexus.android.ui.nav.HotspotAdsR
import com.madixnexus.android.ui.nav.HotspotR
import com.madixnexus.android.ui.nav.ImportR
import com.madixnexus.android.ui.nav.InboxR
import com.madixnexus.android.ui.nav.InventoryR
import com.madixnexus.android.ui.nav.JobsR
import com.madixnexus.android.ui.nav.LinesR
import com.madixnexus.android.ui.nav.LinksR
import com.madixnexus.android.ui.nav.LoginLogR
import com.madixnexus.android.ui.nav.LoginPageR
import com.madixnexus.android.ui.nav.LookupR
import com.madixnexus.android.ui.nav.MapR
import com.madixnexus.android.ui.nav.MetroR
import com.madixnexus.android.ui.nav.ModuleSettingsR
import com.madixnexus.android.ui.nav.MonitorR
import com.madixnexus.android.ui.nav.NetDevicesR
import com.madixnexus.android.ui.nav.OperationsR
import com.madixnexus.android.ui.nav.OutagesR
import com.madixnexus.android.ui.nav.PlansR
import com.madixnexus.android.ui.nav.PowerR
import com.madixnexus.android.ui.nav.PrintR
import com.madixnexus.android.ui.nav.RadiusR
import com.madixnexus.android.ui.nav.ReportsR
import com.madixnexus.android.ui.nav.RoutersR
import com.madixnexus.android.ui.nav.SalesR
import com.madixnexus.android.ui.nav.ServerR
import com.madixnexus.android.ui.nav.SessionsR
import com.madixnexus.android.ui.nav.SettingsR
import com.madixnexus.android.ui.nav.ShortenerR
import com.madixnexus.android.ui.nav.SitesR
import com.madixnexus.android.ui.nav.SmsLogR
import com.madixnexus.android.ui.nav.SmsR
import com.madixnexus.android.ui.nav.SmsSettingsR
import com.madixnexus.android.ui.nav.SubscribersR
import com.madixnexus.android.ui.nav.SupportR
import com.madixnexus.android.ui.nav.SystemSettingsR
import com.madixnexus.android.ui.nav.TasksR
import com.madixnexus.android.ui.nav.TelegramR
import com.madixnexus.android.ui.nav.TunnelsR
import com.madixnexus.android.ui.nav.UsageR
import com.madixnexus.android.ui.nav.WhatIfR
import com.madixnexus.android.ui.screens.ops.canField
import com.madixnexus.android.ui.screens.platform.PlatformBanners
import com.madixnexus.android.ui.screens.platform.platformBannerCount
import com.madixnexus.android.ui.shell.Tab
import com.madixnexus.android.ui.shell.dockClearance
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter

/**
 * قسم في المزيد؛ [badge] مفتاح عدّاده ([moduleBadges])، أو ai لشارة المساعد في القائمة الجانبية.
 * [keys] كلمات أخرى يجده بها بحث القائمة.
 */
data class Module(val label: String, val icon: ImageVector, val tint: Color, val route: Any, val badge: String? = null, val keys: String = "")
data class ModuleGroup(val title: String, val items: List<Module>)

/** أقسام التطبيق المتاحة للموظف حسب صلاحياته وما يدعمه الخادم */
fun modulesFor(s: Session, c: Palette, tabs: List<Tab> = emptyList()): List<ModuleGroup> {
    fun f(feature: String) = s.has(feature)
    val network = buildList {
        if (s.can("dashboard.view") && f("control")) add(Module("غرفة التحكم", Lucide.Monitor, c.primary, ControlR, keys = "شاشة الحائط"))
        if (s.can("routers.view") && Tab.Network !in tabs) add(Module("أجهزة MikroTik", Lucide.Router, c.primary, RoutersR(), keys = "راوتر مايكروتك"))
        if (s.can("sessions.view")) add(Module("المتصلون", Lucide.Activity, c.success, SessionsR(), keys = "الجلسات"))
        if (s.can("lines.view") && f("lines")) add(Module("خطوط الإنترنت", Lucide.Globe, c.info, LinesR, keys = "الخط المزود"))
        if (s.can("links.view") && f("links")) add(Module("جودة الروابط", Lucide.Signal, c.accent, LinksR, keys = "الإشارة الرابط اللاسلكي"))
        if (s.can("map.view") && f("map")) add(Module("الخريطة", Lucide.Map, c.accent, MapR()))
        if (s.can("map.view") && f("sites")) add(Module("الأبراج والمواقع", Lucide.RadioTower, c.primary, SitesR))
        if (s.can("map.view") && f("metro")) add(Module("مسارات الشبكة", Lucide.Waypoints, c.violet, MetroR(), keys = "اتجاه التغذية مختبر السعة الأبراج"))
        if (s.can("radius.manage") && f("radius")) add(Module("RADIUS", Lucide.ShieldCheck, c.success, RadiusR, keys = "User Manager راديوس السيرفر"))
    }
    val tools = buildList {
        // تبويبات مركز المتابعة تأتي من الخادم حسب صلاحيات الموظف
        if (f("operations") && s.user?.opsTabs.orEmpty().isNotEmpty()) {
            add(Module("مركز المتابعة", Lucide.ClipboardList, c.primary, OperationsR(), keys = "البلاغات متابعة التجديد مقارنة الأبراج اختبار الاستعادة"))
        }
        if (s.can("routers.logins") && f("logins")) add(Module("الدخول إلى الأجهزة", Lucide.ShieldAlert, c.danger, DeviceLoginsR(), keys = "دخول غريب محاولات فاشلة"))
        if (s.can("filter.manage") && f("filter")) add(Module("الشبكة الآمنة", Lucide.ShieldBan, c.success, FilterR, keys = "فلترة المحتوى DNS"))
        if (s.can("routers.cables") && f("cables")) add(Module("فحص الكابلات", Lucide.EthernetPort, c.accent, CablesR()))
        if (s.can("routers.manage") && f("tunnels")) add(Module("الأنفاق الآمنة", Lucide.Lock, c.violet, TunnelsR, keys = "VPN"))
        if (s.can("power.view") && f("power")) add(Module("الطاقة", Lucide.BatteryCharging, c.warning, PowerR))
        if (s.can("outages.view") && f("outages")) add(Module("الانقطاعات", Lucide.Unplug, c.danger, OutagesR))
        if (s.can("usage.view") && f("usage")) add(Module("الاستهلاك", Lucide.Gauge, c.violet, UsageR))
        if (s.can("sessions.view") && f("history")) add(Module("سجل الجلسات", Lucide.History, c.info, HistoryR()))
        if (s.can("devices.view") && f("net_devices")) add(Module("الأجهزة", Lucide.MonitorSmartphone, c.info, NetDevicesR))
    }
    val cards = buildList {
        if (s.can("cards.view") && Tab.Cards !in tabs) add(Module("الكروت", Lucide.Ticket, c.primary, CardsR()))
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
        if (s.can("subscribers.view") && Tab.Subscribers !in tabs) add(Module("المشتركون", Lucide.Users, c.primary, SubscribersR()))
        if (s.can("plans.view", "subscribers.view") && f("plans")) add(Module("الباقات", Lucide.Package, c.violet, PlansR))
        if (s.can("subscribers.messages") && f("inbox")) add(Module("رسائل المشتركين", Lucide.Inbox, c.success, InboxR(), badge = "inbox"))
        if (s.can("subscribers.view", "areas.manage") && f("areas")) add(Module("المناطق", Lucide.MapPin, c.accent, AreasR))
        if (s.can("settings.manage") && f("module_settings")) add(Module("إعدادات المشتركين", Lucide.SlidersHorizontal, c.textDim, ModuleSettingsR("subscribers")))
    }
    val money = buildList {
        if (s.can("sales.view") && Tab.Sales !in tabs) add(Module("المبيعات", Lucide.ShoppingCart, c.success, SalesR()))
        if (s.can("distributors.view")) add(Module("الموزعون", Lucide.Store, c.primary, DistributorsR))
        if (s.can("distributors.view") && f("commissions")) add(Module("العمولات والأهداف", Lucide.BadgePercent, c.violet, CommissionsR(), keys = "ترتيب الموزعين التسوية الهدف"))
        if (s.can("reports.view", "reports.financial", "inventory.view")) add(Module("التقارير", Lucide.ChartColumn, c.accent, ReportsR))
        if (s.can("expenses.view") && f("expenses")) add(Module("المصروفات", Lucide.Wallet, c.danger, ExpensesR, keys = "المصاريف والأرباح"))
        if (s.can("expenses.view") && f("bills")) add(Module("الفواتير والعقود", Lucide.CalendarClock, c.warning, BillsR, keys = "الإيجار الالتزامات الشهرية"))
        if (s.can("profit.view") && f("whatif")) add(Module("حاسبة «لو»", Lucide.Calculator, c.info, WhatIfR, keys = "لو سعر الكرت برج جديد مصروف الربح"))
    }
    val ops = buildList {
        if (s.can("maintenance.view", "maintenance.work", "maintenance.manage") && f("maintenance")) add(Module("الصيانة", Lucide.Wrench, c.warning, TasksR))
        if (canField(s)) add(Module("الفني الميداني", Lucide.MapPinCheck, c.accent, FieldR, badge = "field", keys = "زيارة صورة من الموقع قطعة بلا إنترنت بدون إنترنت مزامنة"))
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
        ModuleGroup("الشبكة", network), ModuleGroup("أدوات الشبكة", tools), ModuleGroup("الكروت", cards), ModuleGroup("Hot Spot", hotspot), ModuleGroup("المشتركون", subs),
        ModuleGroup("المالية", money), ModuleGroup("التشغيل", ops), ModuleGroup("الإدارة", admin), ModuleGroup("المنصة", platform),
    ).filter { it.items.isNotEmpty() }
}

/** عدّادات الأقسام: رسائل المشتركين والدعم من المنصة، والزيارات الميدانية التي لم تُرسل بعد */
@Composable
internal fun moduleBadges(): Map<String, Int> {
    val app = LocalApp.current
    val status by app.platform.status.collectAsState()
    val field by app.field.state.collectAsState()
    return mapOf("inbox" to (status?.inboxWaiting ?: 0), "support" to (status?.supportUnread ?: 0), "field" to field.visits.size)
}

@Composable
fun MoreScreen(tabs: List<Tab>) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val groups = remember(s.user, s.features, c, tabs) { modulesFor(s, c, tabs) }
    val status by app.platform.status.collectAsState()
    val dismissed by app.platform.dismissed.collectAsState()
    val badges = moduleBadges()

    RefreshOnReturn { app.platform.refresh() }

    Screen("المزيد", back = false, bottomPadding = dockClearance()) {
        item(key = "profile") { ProfileCard(s) { nav.navigate(SettingsR) } }
        if (platformBannerCount(status, dismissed) > 0) item(key = "platform") { PlatformBanners() }
        groups.forEach { g ->
            item(key = "g-${g.title}") {
                Column {
                    Text(g.title, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp, top = 4.dp))
                    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(10.dp)) {
                        Grid(g.items, columns = 3, spacing = 6) { m, mod -> ModuleTile(m, badges[m.badge] ?: 0, mod) { nav.navigate(m.route) } }
                    }
                }
            }
        }
    }
}

/** بطاقة الموظف: اسمه وشبكته ودوره، وتفتح الإعدادات */
@Composable
internal fun ProfileCard(s: Session, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF14286E), Color(0xFF1D4ED8), Color(0xFF0E7490))))
            .border(1.dp, Color.White.copy(alpha = 0.15f), shape)
            .pressable(onClick = onClick),
    ) {
        Constellation(Modifier.matchParentSize(), color = Color.White, accent = Brand.Ice, count = 12, seed = 11, intensity = 0.45f)
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Text((s.user?.name ?: "M").take(1).uppercase(), style = Theme.t.display, color = Color.White)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.user?.name ?: "", style = Theme.t.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.network?.name ?: "", style = Theme.t.body, color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Tag(if (s.user?.isOwner == true) "المالك" else "موظف", Color.White, icon = if (s.user?.isOwner == true) Lucide.Crown else Lucide.User, onHero = true)
            }
            Icon(Lucide.Settings, "الإعدادات", tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ModuleTile(m: Module, badge: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).pressable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            AppIcon(m.icon, m.tint, 52.dp)
            if (badge > 0) {
                Text(
                    if (badge > 99) "99+" else Fmt.int(badge), style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-6).dp).defaultMinSize(minWidth = 20.dp)
                        .clip(RoundedCornerShape(10.dp)).background(c.danger).border(2.dp, c.bg, RoundedCornerShape(10.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(m.label, style = Theme.t.label, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}
