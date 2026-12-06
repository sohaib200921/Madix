package com.madixnexus.android.ui.hotspot

import com.madixnexus.android.core.net.formFields
import com.madixnexus.android.data.ReadyCard
import com.madixnexus.android.data.ReadyPage
import com.madixnexus.android.ui.screens.hotspot.BatchFiles
import com.madixnexus.android.ui.screens.hotspot.ReadyPageModel
import com.madixnexus.android.ui.screens.hotspot.fullHex
import com.madixnexus.android.ui.screens.hotspot.pageBatches
import com.madixnexus.android.ui.screens.hotspot.pageRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** مصمّم صفحة الدخول: دفعات الرفع، جذر المجلد، رموز الألوان، وحقول الحفظ كما يرسلها الموقع */
class LoginPageTest {

    @Test
    fun batchesFollowTheWebsite() {
        val files = listOf("a.zip" to 1_000L, "b.zip" to 2_000L, "style.css" to 10L, "login.html" to 10L) + (1..40).map { "img$it.png" to 100_000L }
        val out = pageBatches(files, { it.first }, { it.second })
        assertEquals(listOf(1, 1, 18, 18, 6), out.map { it.size })
        assertEquals(listOf("a.zip"), out[0].map { it.first })
        assertEquals(listOf("b.zip"), out[1].map { it.first })
        // الصفحات قبل بقية الملفات
        assertEquals("login.html", out[2].first().first)
        assertTrue(out.all { it.size <= BatchFiles })
        assertEquals(files.toSet(), out.flatten().toSet())
        // الحجم يقسم الدفعات أيضاً
        val big = (1..5).map { "v$it.mp3" to 2_000_000L }
        assertEquals(listOf(3, 2), pageBatches(big, { it.first }, { it.second }).map { it.size })
    }

    @Test
    fun folderRootIsTheNearestLoginPage() {
        assertEquals("", pageRoot(listOf("login.html", "css/a.css")))
        assertEquals("hotspot/", pageRoot(listOf("hotspot/login.html", "hotspot/img/x.png", "readme.txt")))
        assertEquals("site/", pageRoot(listOf("site/old/login.html", "site/LOGIN.htm")))
        assertEquals("", pageRoot(listOf("a/b.css")))
    }

    @Test
    fun colorCodes() {
        assertEquals("#aabbcc", fullHex("abc"))
        assertEquals("#0e7490", fullHex("#0E7490"))
        assertNull(fullHex("12345"))
        assertNull(fullHex("ggg"))
    }

    @Test
    fun readyPageSendsEveryField() {
        val vm = ReadyPageModel().apply {
            fill(ReadyPage(name = "شبكة", cards = listOf(ReadyCard(id = 3, on = false, badge = " جديد ", desc = ""))))
        }
        val b = vm.body()
        assertEquals("auto", b["color"])
        assertEquals(false, b["remove_logo"])
        assertEquals(mapOf("3" to mapOf("on" to false, "badge" to "جديد", "desc" to "")), b["cards"])
        vm.removeLogo = true
        vm.color = "#be123c"
        val fields = formFields(vm.body()).toMap()
        assertEquals("#be123c", fields["color"])
        assertEquals("1", fields["remove_logo"])
        assertEquals("0", fields["cards[3][on]"])
        assertEquals("جديد", fields["cards[3][badge]"])
        assertEquals("1", fields["show_prices"])
    }
}
