package com.madixnexus.desktop.ui

import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.data.UserInfo
import com.madixnexus.desktop.ui.components.searchNorm
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.LinesR
import com.madixnexus.desktop.ui.nav.MainR
import com.madixnexus.desktop.ui.nav.RadiusR
import com.madixnexus.desktop.ui.nav.RoutersR
import com.madixnexus.desktop.ui.screens.more.modulesFor
import com.madixnexus.desktop.ui.shell.NavGroup
import com.madixnexus.desktop.ui.shell.NavItem
import com.madixnexus.desktop.ui.shell.desktopNav
import com.madixnexus.desktop.ui.shell.navFilter
import com.madixnexus.desktop.ui.shell.startRoute
import com.madixnexus.desktop.ui.theme.LightPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** البحث في القائمة، وظهور أقسامها حسب الصلاحية وما يدعمه الخادم */
class MenuTest {

    private val groups = listOf(
        NavGroup("الشبكة", listOf(
            NavItem("أجهزة MikroTik", Lucide.Router, RoutersR(), keys = "راوتر مايكروتك"),
            NavItem("خطوط الإنترنت", Lucide.Globe, LinesR, keys = "الخط المزود"),
        )),
        NavGroup("أدوات الشبكة", listOf(NavItem("RADIUS", Lucide.ShieldCheck, RadiusR, keys = "User Manager راديوس السيرفر"))),
    )

    private fun find(q: String) = navFilter(groups, searchNorm(q).split(' ').filter { it.isNotEmpty() }).flatMap { it.items }.map { it.label }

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

    private fun pages(s: Session) = desktopNav(s).flatMap { it.items }.map { it.label.substringBefore(" (User") }.toSet()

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

    /** القائمة الجانبية مرتّبة كقائمة الموقع: كل صفحة فيها مرة واحدة، ولا صفحة في التطبيق ناقصة منها */
    @Test
    fun sideMenuHoldsEveryPageOnce() {
        val s = Session(user = UserInfo(isOwner = true, opsTabs = listOf("incidents")), features = everything)
        val all = modulesFor(s, LightPalette).flatMap { it.items }.map { it.route }.toSet()
        assertTrue("${all.size}", all.size > 50)
        val menu = desktopNav(s)
        val routes = menu.flatMap { it.items }.map { it.route }
        assertEquals("مكررة", routes.size, routes.toSet().size)
        assertEquals("ناقصة من القائمة", emptySet<Any>(), all - routes.toSet())
        assertEquals(
            listOf(
                "أدوات الشبكة", "الكروت", "المخزون", "المشتركون", "المبيعات والمالية", "Hot Spot", "الرسائل النصية", "بوت تيليجرام", "التقارير", "الإدارة", "المنصة",
                "إعدادات التطبيق",
            ),
            menu.filter { it.dept }.map { it.title },
        )
    }

    @Test
    fun theFirstPageIsOneTheAccountMayOpen() {
        fun first(vararg perms: String) = startRoute(desktopNav(Session(user = UserInfo(permissions = perms.toList()), features = everything)))
        assertEquals(MainR, first("dashboard.view", "routers.view"))
        assertEquals(RoutersR(), first("routers.view"))
        // موظف بلا أي صلاحية: مكتبة التصاميم والإعدادات وحدهما
        assertEquals(listOf("إعدادات التطبيق"), desktopNav(Session(user = UserInfo())).map { it.title })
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
