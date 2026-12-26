package com.madixnexus.android.core.store

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.BuildConfig
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** بعد التحديث من 3.0.0: الجلسة والبصمة المحفوظتان على خادمه المدمج تنتقلان إلى خادم التطبيق، والخادم المختار يدوياً يبقى */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class SessionStoreTest {

    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val user = UserInfo(id = 1, name = "مدير النظام", username = "owner1", isOwner = true)

    @Test
    fun sessionOnTheOldBuiltInServerMovesToTheAppServer() = runBlocking {
        val vault = PlainVault().apply { bioCreate() }
        val before = SessionStore(context, vault)
        before.load()
        before.signIn("https://madix.kozow.com/NEXUS/", "galaxy-net", "token-1", user, NetworkInfo(name = "شبكة"), "owner1")
        before.setBio(BioRecord(7, "b:device", "https://madix.kozow.com/NEXUS", "galaxy-net", "owner1", "مدير النظام"))

        val after = SessionStore(context, vault)
        after.load()
        val s = after.current
        assertEquals(BuildConfig.SERVER_URL, s.server)
        assertEquals(BuildConfig.SERVER_URL, s.bio?.server)
        // الدخول نفسه باقٍ: الشبكة والرمز والمستخدم ورقم جهاز البصمة
        assertEquals("galaxy-net", s.tenant)
        assertEquals("token-1", s.token)
        assertTrue(s.signedIn)
        assertEquals(7L, s.bio?.deviceId)
        assertEquals("galaxy-net", s.bio?.tenant)
    }

    @Test
    fun chosenServerStaysAsItIs() = runBlocking {
        val vault = PlainVault().apply { bioCreate() }
        val before = SessionStore(context, vault)
        before.load()
        before.signIn("https://net.example.org", "galaxy-net", "token-2", user, NetworkInfo(), "owner1")
        before.setBio(BioRecord(3, "b:device", "https://net.example.org", "galaxy-net", "owner1", "مدير النظام"))

        val after = SessionStore(context, vault)
        after.load()
        assertEquals("https://net.example.org", after.current.server)
        assertEquals("https://net.example.org", after.current.bio?.server)
        assertEquals("token-2", after.current.token)
    }

    /** ضغطات سريعة ورا بعضها: لا تضيع واحدة، ويُحفظ آخر ما اختير */
    @Test
    fun quickChangesAreAllKeptInOrder() = runBlocking {
        val store = SessionStore(context, PlainVault())
        store.load()
        val kinds = (1..12).map { "kind$it" }
        val taps = kinds.flatMapIndexed { i, kind ->
            listOf(
                launch { store.setPush { it.copy(off = it.off + kind) } },
                launch { store.setDesignFav(kind, true) },
                launch { store.setQuick(listOf("pick$i")) },
                launch { store.setMenuButton(i % 2 == 0) },
            )
        }
        taps.joinAll()

        val after = SessionStore(context, PlainVault())
        after.load()
        for (s in listOf(store.current, after.current)) {
            assertEquals(kinds.toSet(), s.push.off)
            assertEquals(kinds.toSet(), s.designFav)
            assertEquals(listOf("pick11"), s.quick)
            assertEquals(false, s.menuButton)
        }
    }
}
