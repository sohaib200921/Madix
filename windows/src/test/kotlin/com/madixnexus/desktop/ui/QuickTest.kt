package com.madixnexus.desktop.ui

import com.madixnexus.desktop.TestContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.core.store.Session
import com.madixnexus.desktop.core.store.SessionStore
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.data.UserInfo
import com.madixnexus.desktop.ui.shell.QuickMax
import com.madixnexus.desktop.ui.shell.QuickSheet
import com.madixnexus.desktop.ui.shell.quickActions
import com.madixnexus.desktop.ui.shell.quickCatalog
import com.madixnexus.desktop.ui.theme.LightPalette
import com.madixnexus.desktop.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** كل ميزات الخادم، ليظهر في القوائم كل قسم يعرفه التطبيق */
private val AllFeatures = setOf(
    "control", "lines", "links", "map", "sites", "metro", "radius", "operations", "logins", "filter", "cables", "tunnels", "power", "outages", "usage",
    "history", "net_devices", "monitor", "cards_admin", "module_settings", "hotspot_admin", "plans", "inbox", "areas", "commissions", "expenses", "bills",
    "whatif", "maintenance", "field", "employees", "audit", "jobs", "assistant", "telegram", "system_settings", "server", "billing", "support", "smart_import",
)

/** اختصارات النواة: الافتراضية بأكثرها استعمالاً، والمختارة بترتيبها وضمن الصلاحيات */
@Window(400, 860)
class QuickTest {

    private val owner = Session(user = UserInfo(isOwner = true, opsTabs = listOf("incidents")), features = AllFeatures)

    private fun worker(vararg perms: String) = Session(user = UserInfo(permissions = perms.toList()), features = AllFeatures)

    private fun names(s: Session) = quickActions(s, LightPalette).map { it.label }

    @Test
    fun defaultsStartWithTheMostUsed() {
        assertEquals(listOf("بيع", "فحص كرت", "توليد", "مشترك", "MikroTik", "زيارة", "مهمة", "استيراد ذكي", "بحث"), names(owner))
        assertEquals(listOf("بحث"), names(worker()))
        assertEquals(listOf("MikroTik", "زيارة", "بحث"), names(worker("routers.view", "maintenance.work")))
    }

    @Test
    fun choiceKeepsItsOrderAndRights() {
        val mine = listOf("التنبيهات", "بيع", "الفواتير والعقود")
        assertEquals(mine, names(owner.copy(quick = mine)))
        // صلاحية سُحبت أو قسم تغيّر اسمه: يختفي وحده، وإن لم يبق شيء تعود الافتراضية
        assertEquals(listOf("التنبيهات"), names(worker("alerts.view").copy(quick = mine)))
        assertEquals(listOf("بحث"), names(worker().copy(quick = mine)))
        assertEquals(names(owner), names(owner.copy(quick = listOf("قسم قديم"))))
        assertEquals(QuickMax, names(owner.copy(quick = quickCatalog(owner, LightPalette).flatMap { it.items }.map { it.label })).size)
    }

    @Test
    fun everyNameIsAKey() {
        val all = quickCatalog(owner, LightPalette).flatMap { it.items }
        assertEquals(all.size, all.map { it.label }.toSet().size)
        // القسم الذي له إجراء لا يتكرر باسم آخر
        assertEquals(all.size, all.map { it.route }.toSet().size)
        assertTrue(all.size > 45)
        assertFalse(all.any { '\n' in it.label })
    }
}

/** لوحة الاختيار: الحد الأعلى والإزالة والافتراضية، والحفظ في الجهاز */
class QuickSheetTest {

    @get:Rule val compose = WindowRule()

    @Test
    fun choosingArrangesTheOrb() {
        val context = TestContext.app
        val app = AppContainer(context, PlainVault())
        runBlocking {
            app.session.signIn("http://127.0.0.1:9", "net", "t", UserInfo(isOwner = true), NetworkInfo(name = "شبكة"), "owner")
            app.session.updateFeatures(3, AllFeatures)
            // العجلة ممتلئة: كل ما تتسع له، وليس بينها «التنبيهات»
            app.session.setQuick(quickCatalog(app.session.current, LightPalette).flatMap { it.items }.map { it.label }.filter { it != "التنبيهات" }.take(QuickMax))
        }
        val full = app.session.current.quick
        assertEquals(QuickMax, full.size)
        var open by mutableStateOf(true)
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app) { MadixTheme { if (open) QuickSheet { open = false } } }
        }
        compose.waitForIdle()
        fun tile(name: String) = compose.onNode(hasText(name) and isSelectable())
        // لا مكان لآخر
        tile("بيع").performScrollTo().assertIsSelected()
        tile("التنبيهات").performScrollTo().assertIsNotEnabled()
        // إزالة اختصار من مكانه في الأعلى تفسح لغيره، ويأخذ آخر مكان
        compose.onNodeWithContentDescription("إزالة بيع").performClick()
        tile("التنبيهات").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("حفظ").performClick()
        compose.waitUntil(5_000) { !open }
        val saved = full - "بيع" + "التنبيهات"
        assertEquals(saved, app.session.current.quick)
        // محفوظة في الجهاز، فتبقى بعد إغلاق التطبيق
        assertEquals(saved, SessionStore(context, PlainVault()).let { runBlocking { it.load() }; it.current.quick })

        open = true
        compose.waitForIdle()
        compose.onNodeWithText("الافتراضي").performClick().assertIsNotEnabled()
        compose.onNodeWithText("حفظ").performClick()
        compose.waitUntil(5_000) { !open }
        assertEquals(emptyList<String>(), app.session.current.quick)
    }
}
