package com.madixnexus.android.ui

import androidx.compose.ui.graphics.Color
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.components.searchNorm
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.LinesR
import com.madixnexus.android.ui.nav.RadiusR
import com.madixnexus.android.ui.nav.RoutersR
import com.madixnexus.android.ui.screens.more.Module
import com.madixnexus.android.ui.screens.more.ModuleGroup
import com.madixnexus.android.ui.screens.more.modulesFor
import com.madixnexus.android.ui.shell.Tab
import com.madixnexus.android.ui.shell.menuFilter
import com.madixnexus.android.ui.shell.menuPlan
import com.madixnexus.android.ui.theme.LightPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** البحث في القائمة، وظهور أقسامها حسب الصلاحية وما يدعمه الخادم */
class MenuTest {

    private val groups = listOf(
        ModuleGroup("الشبكة", listOf(
            Module("أجهزة MikroTik", Lucide.Router, Color.Blue, RoutersR(), keys = "راوتر مايكروتك"),
            Module("خطوط الإنترنت", Lucide.Globe, Color.Blue, LinesR, keys = "الخط المزود"),
        )),
        ModuleGroup("أدوات الشبكة", listOf(Module("RADIUS", Lucide.ShieldCheck, Color.Blue, RadiusR, keys = "User Manager راديوس السيرفر"))),
    )

    private fun find(q: String) = menuFilter(groups, searchNorm(q).split(' ').filter { it.isNotEmpty() }).flatMap { it.items }.map { it.label }

    @Test
    fun searchMatchesNamesKeywordsAndGroups() {
        assertEquals(listOf("RADIUS"), find("راديوس"))
        assertEquals(listOf("RADIUS"), find("user manager"))
        assertEquals(listOf("أجهزة MikroTik"), find("مايكروتك"))
        assertEquals(listOf("خطوط الإنترنت"), find("انترنت"))
        assertEquals(3, find("الشبكة").size)
        assertEquals(emptyList<String>(), find("لا وجود له"))
    }

    private val newPages = setOf(
        "غرفة التحكم", "خطوط الإنترنت", "جودة الروابط", "مسارات الشبكة", "RADIUS", "مركز المتابعة", "الدخول إلى الأجهزة",
        "الشبكة الآمنة", "العمولات والأهداف", "الفواتير والعقود", "حاسبة «لو»",
    )
    private val features = setOf("control", "lines", "links", "metro", "radius", "operations", "logins", "filter", "commissions", "bills", "whatif")

    private fun pages(s: Session) = modulesFor(s, LightPalette).flatMap { it.items }.map { it.label }.toSet()

    @Test
    fun ownerSeesNewPagesOnlyWhenTheServerHasThem() {
        val owner = UserInfo(isOwner = true, opsTabs = listOf("incidents"))
        assertTrue(pages(Session(user = owner, features = features)).containsAll(newPages))
        assertEquals(emptySet<String>(), pages(Session(user = owner)) intersect newPages)
    }

    private val everything = features + setOf(
        "map", "sites", "cables", "tunnels", "power", "outages", "usage", "history", "net_devices", "monitor", "cards_admin", "module_settings", "hotspot_admin", "plans", "inbox",
        "areas", "expenses", "maintenance", "field", "employees", "audit", "jobs", "assistant", "telegram", "system_settings", "server", "billing", "support",
    )

    /** القائمة الجانبية مرتّبة كقائمة الموقع: كل صفحة فيها مرة واحدة، ولا صفحة نُسي تحديد قسمها */
    @Test
    fun sideMenuHoldsEveryPageOnce() {
        val s = Session(user = UserInfo(isOwner = true, opsTabs = listOf("incidents")), features = everything)
        val all = modulesFor(s, LightPalette).flatMap { it.items }
        assertTrue("${all.size}", all.size > 50)
        val plan = menuPlan(s, LightPalette, emptyList())
        val routes = plan.all.flatMap { it.items }.map { it.route }
        assertEquals(all.map { it.route }.toSet(), routes.toSet())
        assertEquals(all.size, routes.size)
        assertEquals(
            listOf("أدوات الشبكة", "الكروت", "المخزون", "المشتركون", "المبيعات والمالية", "Hot Spot", "الرسائل النصية", "بوت تيليجرام", "التقارير", "مكتبة التصاميم", "الإدارة", "المنصة"),
            plan.sections.map { it.title },
        )
        // ما لم يُحدَّد قسمه يُضاف إلى آخر الإدارة
        assertEquals(
            listOf("الموظفون", "سجل النشاط", "التنبيهات", "العمليات", "إعدادات النظام", "النسخ الاحتياطي", "الخادم", "الإعدادات"),
            plan.sections.first { it.title == "الإدارة" }.items.map { it.label },
        )
    }

    @Test
    fun sideMenuOpensTheTabOfAPageThatHasOne() {
        val s = Session(user = UserInfo(isOwner = true), features = everything)
        fun route(label: String, tabs: List<Tab>) = menuPlan(s, LightPalette, tabs).all.flatMap { it.items }.first { it.label == label }.route
        assertEquals(Tab.Network, route("أجهزة MikroTik", listOf(Tab.Home, Tab.Network)))
        assertEquals(RoutersR(), route("أجهزة MikroTik", listOf(Tab.Home)))
        assertEquals(Tab.Home, route("لوحة التحكم", listOf(Tab.Home)))
        assertEquals(Tab.Sales, route("المبيعات", listOf(Tab.Home, Tab.Sales)))
        // موظف بلا أي صلاحية: الإعدادات ومكتبة التصاميم وحدهما
        assertEquals(listOf("مكتبة التصاميم", "الإدارة"), menuPlan(Session(user = UserInfo()), LightPalette, emptyList()).all.filter { it.items.isNotEmpty() }.map { it.title })
    }

    @Test
    fun employeeSeesOnlyPermittedPages() {
        fun allowed(vararg perms: String) = pages(Session(user = UserInfo(permissions = perms.toList()), features = features)) intersect newPages
        assertEquals(emptySet<String>(), allowed())
        assertEquals(setOf("خطوط الإنترنت"), allowed("lines.view"))
        assertEquals(setOf("الفواتير والعقود"), allowed("expenses.view"))
        assertEquals(setOf("العمولات والأهداف"), allowed("distributors.view"))
        assertEquals(setOf("مسارات الشبكة"), allowed("map.view"))
        assertEquals(setOf("حاسبة «لو»"), allowed("profit.view"))
        // مركز المتابعة تحدده تبويبات الخادم لا الصلاحية وحدها
        assertTrue("مركز المتابعة" in pages(Session(user = UserInfo(opsTabs = listOf("renewals")), features = features)))
    }
}
