package com.madixnexus.android.ui

import com.madixnexus.android.ui.components.coord
import com.madixnexus.android.ui.components.coordInput
import com.madixnexus.android.ui.components.joinRate
import com.madixnexus.android.ui.components.splitRate
import com.madixnexus.android.ui.nav.AccountFormR
import com.madixnexus.android.ui.nav.AccountsR
import com.madixnexus.android.ui.nav.AdFormR
import com.madixnexus.android.ui.nav.BatchR
import com.madixnexus.android.ui.nav.BillingR
import com.madixnexus.android.ui.nav.BillsR
import com.madixnexus.android.ui.nav.CableCheckR
import com.madixnexus.android.ui.nav.CablesR
import com.madixnexus.android.ui.nav.CardFilters
import com.madixnexus.android.ui.nav.CardR
import com.madixnexus.android.ui.nav.CategoriesR
import com.madixnexus.android.ui.nav.CategoryFormR
import com.madixnexus.android.ui.nav.ChatR
import com.madixnexus.android.ui.nav.CommissionsR
import com.madixnexus.android.ui.nav.ControlR
import com.madixnexus.android.ui.nav.DeviceLoginsR
import com.madixnexus.android.ui.nav.DistributorR
import com.madixnexus.android.ui.nav.FieldR
import com.madixnexus.android.ui.nav.FieldTaskR
import com.madixnexus.android.ui.nav.FilterR
import com.madixnexus.android.ui.nav.HotspotAdsR
import com.madixnexus.android.ui.nav.HotspotR
import com.madixnexus.android.ui.nav.ImportR
import com.madixnexus.android.ui.nav.InboxR
import com.madixnexus.android.ui.nav.InvoiceR
import com.madixnexus.android.ui.nav.LineFormR
import com.madixnexus.android.ui.nav.LineR
import com.madixnexus.android.ui.nav.LinesR
import com.madixnexus.android.ui.nav.LinkFormR
import com.madixnexus.android.ui.nav.LinkR
import com.madixnexus.android.ui.nav.LinksR
import com.madixnexus.android.ui.nav.LoginLogR
import com.madixnexus.android.ui.nav.LoginPageR
import com.madixnexus.android.ui.nav.MapR
import com.madixnexus.android.ui.nav.MetroR
import com.madixnexus.android.ui.nav.ModuleSettingsR
import com.madixnexus.android.ui.nav.NewSaleR
import com.madixnexus.android.ui.nav.OperationsR
import com.madixnexus.android.ui.nav.OutageSettingsR
import com.madixnexus.android.ui.nav.PrintR
import com.madixnexus.android.ui.nav.RadiusR
import com.madixnexus.android.ui.nav.RouterConnectR
import com.madixnexus.android.ui.nav.RouterFormR
import com.madixnexus.android.ui.nav.RouterR
import com.madixnexus.android.ui.nav.RouterTabR
import com.madixnexus.android.ui.nav.RoutersR
import com.madixnexus.android.ui.nav.ServerR
import com.madixnexus.android.ui.nav.ShortenerR
import com.madixnexus.android.ui.nav.SiteR
import com.madixnexus.android.ui.nav.SitesR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.nav.SubscribersR
import com.madixnexus.android.ui.nav.SupportR
import com.madixnexus.android.ui.nav.SystemSettingsR
import com.madixnexus.android.ui.nav.TelegramLinksR
import com.madixnexus.android.ui.nav.TelegramR
import com.madixnexus.android.ui.nav.TemplateR
import com.madixnexus.android.ui.nav.TicketR
import com.madixnexus.android.ui.nav.TunnelsR
import com.madixnexus.android.ui.nav.WhatIfR
import com.madixnexus.android.ui.nav.routeFor
import com.madixnexus.android.ui.screens.cards.bytes
import com.madixnexus.android.ui.screens.cards.seconds
import com.madixnexus.android.ui.screens.network.RouterSections
import com.madixnexus.android.ui.screens.network.matches
import com.madixnexus.android.ui.screens.platform.monthsLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutesTest {

    @Test
    fun routerLinksOpenNativeScreens() {
        val base = "https://madix.org/galaxy-net"
        assertEquals(RoutersR(), routeFor("$base/routers"))
        assertEquals(RoutersR(area = 3), routeFor("$base/routers?area=3"))
        assertEquals(SubscribersR(area = 3), routeFor("$base/subscribers?area=3"))
        assertEquals(RouterR(7), routeFor("$base/routers/7"))
        assertEquals(RouterR(7), routeFor("$base/routers/7?tab=overview"))
        assertEquals(RouterTabR(7, "users"), routeFor("$base/routers/7?tab=users"))
        assertEquals(RouterFormR(), routeFor("$base/routers/create"))
        assertEquals(RouterFormR(7), routeFor("$base/routers/7/edit"))
        assertEquals(RouterConnectR(12), routeFor("$base/routers/connect/12"))
        assertEquals(RouterConnectR(null), routeFor("$base/routers/connect"))
    }

    @Test
    fun fieldLinks() {
        val base = "https://madix.org/galaxy-net"
        assertEquals(FieldR, routeFor("$base/field"))
        assertEquals(FieldTaskR(5), routeFor("$base/field?task=5"))
        assertEquals(FieldR, routeFor("$base/field?task=x"))
    }

    @Test
    fun networkLinks() {
        val base = "https://madix.org/galaxy-net"
        assertEquals(SitesR, routeFor("$base/sites"))
        assertEquals(SiteR(4), routeFor("$base/sites/4"))
        assertEquals(MapR(), routeFor("$base/map"))
        assertEquals(MapR("sub:12"), routeFor("$base/map?focus=sub:12"))
        assertEquals(MapR("site:3"), routeFor("$base/map?focus=site%3A3"))
        assertEquals(MapR(), routeFor("$base/map?focus=../x"))
        assertEquals(TunnelsR, routeFor("$base/tunnels?show=3"))
        assertEquals(CablesR(), routeFor("$base/cables"))
        assertEquals(CablesR(7), routeFor("$base/cables?router=7"))
        assertEquals(CableCheckR(5), routeFor("$base/cables/checks/5"))
        assertEquals(CablesR(), routeFor("$base/cables/checks/x"))
    }

    @Test
    fun hotspotAndSystemLinks() {
        val base = "https://madix.org/galaxy-net"
        assertEquals(HotspotR, routeFor("$base/hotspot"))
        assertEquals(LoginLogR(), routeFor("$base/hotspot/log"))
        assertEquals(LoginLogR(q = "ab12"), routeFor("$base/hotspot/log?q=ab12"))
        assertEquals(HotspotAdsR, routeFor("$base/hotspot/ads"))
        assertEquals(AdFormR(), routeFor("$base/hotspot/ads/create"))
        assertEquals(AdFormR(9), routeFor("$base/hotspot/ads/9/edit"))
        assertEquals(LoginPageR, routeFor("$base/hotspot/page?tab=custom"))
        assertEquals(ModuleSettingsR("hotspot"), routeFor("$base/hotspot/settings"))
        assertEquals(TelegramR, routeFor("$base/telegram"))
        assertEquals(TelegramLinksR, routeFor("$base/telegram/links"))
        assertEquals(OutageSettingsR, routeFor("$base/outages/settings"))
        assertEquals(ModuleSettingsR("subscribers"), routeFor("$base/subscribers/settings"))
        assertEquals(SystemSettingsR(), routeFor("$base/settings"))
        assertEquals(SystemSettingsR("notify"), routeFor("$base/settings?tab=notify"))
        assertEquals(ModuleSettingsR("cards"), routeFor("$base/settings?tab=cards"))
        assertEquals(TelegramR, routeFor("$base/settings?tab=telegram"))
        assertEquals(SystemSettingsR(), routeFor("$base/settings?tab=cron"))
        assertEquals(ServerR, routeFor("$base/server"))
    }

    @Test
    fun cardAdminLinks() {
        val base = "https://madix.org/galaxy-net"
        assertEquals(CategoriesR, routeFor("$base/categories"))
        assertEquals(CategoryFormR(), routeFor("$base/categories/create"))
        assertEquals(CategoryFormR(3), routeFor("$base/categories/3/edit"))
        assertEquals(AccountsR, routeFor("$base/cards/accounts"))
        assertEquals(AccountFormR(), routeFor("$base/cards/accounts/create"))
        assertEquals(AccountFormR(241), routeFor("$base/cards/accounts/241/edit"))
        assertEquals(ImportR, routeFor("$base/cards/import"))
        assertEquals(ImportR, routeFor("$base/cards/import/0123456789abcdef01234567"))
        assertEquals(ModuleSettingsR("cards"), routeFor("$base/cards/settings"))
        assertEquals(ShortenerR(), routeFor("$base/shortener"))
        assertEquals(ShortenerR(6), routeFor("$base/shortener?batch=6"))
        assertEquals(BatchR(6), routeFor("$base/batches/6"))
        assertEquals(CardR(240), routeFor("$base/cards/240"))
    }

    @Test
    fun limitsAndRates() {
        assertEquals(5400L, seconds("1.5", "hour"))
        assertEquals(600L, seconds("10", "minute"))
        assertEquals(172_800L, seconds("2", "day"))
        assertEquals(null, seconds("", "day"))
        assertEquals(null, seconds("0", "hour"))
        assertEquals(1_073_741_824L, bytes("1", "GB"))
        assertEquals(524_288_000L, bytes("500", "MB"))
        assertEquals("10" to "M", splitRate("10M"))
        assertEquals("512" to "k", splitRate("512k"))
        assertEquals("" to "M", splitRate(null))
        assertEquals("2M", joinRate("2", "M"))
        assertEquals("", joinRate(" ", "M"))
    }

    @Test
    fun everyServerTabHasALabel() {
        val server = listOf("hotspot", "active", "hosts", "users", "ppp", "bindings", "walled", "interfaces", "queues", "neighbors", "logs", "tools", "files", "import", "setup", "tasks")
        assertEquals(server, RouterSections.keys.toList())
        assertTrue(RouterSections.values.all { it.first.isNotBlank() })
    }

    @Test
    fun coordinatesFormatting() {
        assertEquals("31.52", coord(31.52))
        assertEquals("34.4512345", coord(34.45123451))
        assertEquals("-12.5", coord(-12.5))
        assertEquals("", coord(null))
        assertEquals("31.5", coordInput("٣١٫٥"))
        assertEquals("-34.45", coordInput("-34.4.5x"))
        assertEquals("3445", coordInput("34-45"))
        assertEquals(13, coordInput("1234567890.123456").length)
    }

    @Test
    fun platformLinksOpenNativeScreens() {
        val base = "https://madix.org/galaxy-net"
        assertEquals(InboxR(), routeFor("$base/inbox"))
        assertEquals(InboxR("all"), routeFor("$base/inbox?f=all"))
        assertEquals(InboxR(), routeFor("$base/inbox?f=../x"))
        assertEquals(ChatR(5), routeFor("$base/inbox/5"))
        assertEquals(SupportR, routeFor("$base/support"))
        assertEquals(TicketR(3), routeFor("$base/support/3"))
        assertEquals(BillingR, routeFor("$base/billing"))
        assertEquals(InvoiceR(2), routeFor("$base/billing/invoice/2"))
        assertEquals(BillingR, routeFor("$base/billing/invoice/x"))
        assertEquals(BillingR, routeFor("$base/billing/receipt/4"))
    }

    @Test
    fun printLinksOpenNativeScreens() {
        val base = "https://madix.org/galaxy-net"
        assertEquals(PrintR(), routeFor("$base/print"))
        assertEquals(PrintR(batch = 6), routeFor("$base/print?source=batch&batch=6"))
        assertEquals(PrintR(category = 2), routeFor("$base/print?source=category&category=2&count=40"))
        assertEquals(PrintR(ids = "240"), routeFor("$base/print?source=ids&ids=240"))
        assertEquals(PrintR(sale = 9), routeFor("$base/print/render?source=sale&sale=9&mark=1"))
        // رقم لمصدر غير المصدر المختار لا يُعتمد، وتحديد الموقع في جلسته لا ينتقل
        assertEquals(PrintR(), routeFor("$base/print?source=ids&batch=6"))
        assertEquals(PrintR(), routeFor("$base/print?source=selection"))
        assertEquals(TemplateR(), routeFor("$base/print/templates/create"))
        assertEquals(TemplateR(3), routeFor("$base/print/templates/3"))
    }

    @Test
    fun saleLinksCarryDistributorAndCategory() {
        val base = "https://madix.org/galaxy-net"
        assertEquals(NewSaleR(null), routeFor("$base/sales/create"))
        assertEquals(NewSaleR(distributor = 4), routeFor("$base/sales/create?distributor=4"))
        assertEquals(NewSaleR(distributor = null, category = 3), routeFor("$base/sales/create?category=3"))
    }

    @Test
    fun cardFiltersTravelInsideRoutes() {
        // فلاتر قائمة الكروت في المسار: المفاتيح المعروفة فقط، بترتيبها، دون الفارغة
        val f = mapOf("status" to "new", "q" to "أبو 12&3", "batch" to 6, "printed" to "", "page" to 2, "from" to null)
        val text = CardFilters.encode(f)
        assertEquals("q=" + java.net.URLEncoder.encode("أبو 12&3", "UTF-8") + "&batch=6&status=new", text)
        assertEquals(mapOf("q" to "أبو 12&3", "batch" to "6", "status" to "new"), CardFilters.decode(text))
        assertEquals(emptyMap<String, String>(), CardFilters.decode(null))
        assertEquals(mapOf("batch" to "6"), CardFilters.decode("batch=6&page=2&x=1&q=%E0%A4%A&status="))
        assertEquals("", CardFilters.encode(mapOf("q" to " ")))
    }

    @Test
    fun platformMonthsWording() {
        assertEquals("شهر", monthsLabel(1))
        assertEquals("شهران", monthsLabel(2))
        assertEquals("3 أشهر", monthsLabel(3))
        assertEquals("10 أشهر", monthsLabel(10))
        assertEquals("11 شهراً", monthsLabel(11))
        assertEquals("سنة", monthsLabel(12))
        assertEquals("18 شهراً", monthsLabel(18))
        assertEquals("سنتان", monthsLabel(24))
    }

    @Test
    fun searchMatching() {
        assertTrue(matches("", "anything"))
        assertTrue(matches("aa:bb", null, "AA:BB:CC"))
        assertFalse(matches("zz", "abc", null))
    }

    /** صفحات خادم 2.8.0 تفتح شاشاتها في التطبيق (من التنبيهات والبحث) */
    @Test
    fun newFeatureLinks() {
        val base = "https://madix.org/galaxy-net"
        assertEquals(ControlR, routeFor("$base/control"))
        assertEquals(LinesR, routeFor("$base/lines"))
        assertEquals(LineR(2), routeFor("$base/lines/2"))
        assertEquals(LineFormR(), routeFor("$base/lines/create"))
        assertEquals(LineFormR(2), routeFor("$base/lines/2/edit"))
        assertEquals(LinksR, routeFor("$base/links"))
        assertEquals(LinkR(4), routeFor("$base/links/4"))
        assertEquals(LinkFormR(4), routeFor("$base/links/4/edit"))
        assertEquals(RadiusR, routeFor("$base/radius"))
        assertEquals(FilterR, routeFor("$base/filter"))
        assertEquals(DeviceLoginsR(), routeFor("$base/routers/logins"))
        assertEquals(DeviceLoginsR("strange"), routeFor("$base/routers/logins?f=strange"))
        assertEquals(DeviceLoginsR(), routeFor("$base/routers/logins?f=../x"))
        assertEquals(MetroR(), routeFor("$base/metro"))
        assertEquals(MetroR(lab = true), routeFor("$base/metro#capacity"))
        assertEquals(OperationsR(), routeFor("$base/operations"))
        assertEquals(OperationsR("restore"), routeFor("$base/operations?tab=restore"))
        assertEquals(OperationsR(), routeFor("$base/operations?tab=unknown"))
        assertEquals(BillsR, routeFor("$base/bills"))
        assertEquals(CommissionsR(), routeFor("$base/distributors/commissions"))
        assertEquals(CommissionsR("2026-11"), routeFor("$base/distributors/commissions?month=2026-11"))
        assertEquals(CommissionsR(), routeFor("$base/distributors/commissions?month=bad"))
        assertEquals(DistributorR(4), routeFor("$base/distributors/4"))
        assertEquals(WhatIfR, routeFor("$base/whatif?q=tower&period=90"))
        assertEquals(SubscriberR(9), routeFor("$base/subscribers/9#history"))
    }
}
