package com.madixnexus.android.ui

import androidx.compose.ui.graphics.Color
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.LinesR
import com.madixnexus.android.ui.nav.RadiusR
import com.madixnexus.android.ui.nav.RoutersR
import com.madixnexus.android.ui.screens.more.Module
import com.madixnexus.android.ui.screens.more.ModuleGroup
import com.madixnexus.android.ui.screens.more.modulesFor
import com.madixnexus.android.ui.shell.menuFilter
import com.madixnexus.android.ui.components.searchNorm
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
