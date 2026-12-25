package com.madixnexus.android.ui

import android.content.Context
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.map.TileStore
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.screens.network.LocalTiles
import com.madixnexus.android.ui.screens.network.MapScreen
import com.madixnexus.android.ui.shots.FakeTiles
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * صفحة الخريطة ببيانات الخادم المحلي (dev/local-server.sh) وبلاطات مولّدة: فتحها على موقع، والوصول من بطاقته
 * لأجهزته ثم الرجوع إليه، والطبقات، وتحريك عنصر، والاستهلاك وإعادة اليوم، وخريطة غرفة التحكم.
 * يُتخطّى إن لم يكن الخادم يعمل.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xxhdpi", application = android.app.Application::class)
class MapScreenTest {

    @get:Rule val compose = createComposeRule()

    private lateinit var app: AppContainer
    private lateinit var presses: OnBackPressedDispatcher
    private val tiles by lazy { TileStore(OkHttpClient.Builder().addInterceptor(FakeTiles).build()) }

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
    }

    /** ينتظر بيانات الخادم والبلاطات ثم الحركات */
    private fun settle() {
        val calls = app.api.http.dispatcher
        val end = System.currentTimeMillis() + 20_000
        var quiet = 0
        while (quiet < 4 && System.currentTimeMillis() < end) {
            compose.waitForIdle()
            Thread.sleep(60)
            quiet = if (calls.runningCallsCount() == 0 && calls.queuedCallsCount() == 0 && tiles.pending == 0) quiet + 1 else 0
        }
        compose.mainClock.advanceTimeBy(900)
        compose.waitForIdle()
    }

    /** ضغطة على نسبة من الشاشة، تُعتمد بعد مهلة الضغط المزدوج */
    private fun tap(x: Float, y: Float) {
        compose.onRoot().performTouchInput { click(Offset(width * x, height * y)) }
        compose.mainClock.advanceTimeBy(600)
        settle()
    }

    private fun open(focus: String? = null, embedded: Boolean = false) {
        compose.setContent {
            presses = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController(), LocalTiles provides tiles) {
                MadixTheme { MapScreen(focus, embedded) }
            }
        }
        settle()
    }

    private fun press(text: String) {
        compose.onNode(hasText(text) or hasContentDescription(text)).performClick()
        settle()
    }

    private fun back() {
        compose.runOnUiThread { presses.onBackPressed() }
        settle()
    }

    private fun gone(text: String) = compose.onAllNodesWithText(text).assertCountEquals(0)

    @Test
    fun siteCardReachesItsDevicesAndBack() {
        open("site:1")
        // الموقع المطلوب مختار، وفي بطاقته أجهزته
        compose.onNodeWithText("تفاصيل الموقع").assertExists()
        compose.onNodeWithText("الرمال الرئيسي").assertExists()
        compose.onNodeWithText("خانيونس الشرقي").performClick()
        settle()
        compose.onNodeWithText("تفاصيل الجهاز").assertExists()
        // وموقع الجهاز من بطاقته
        compose.onNodeWithText("برج الرمال").performClick()
        settle()
        compose.onNodeWithText("تفاصيل الموقع").assertExists()
        // مكان فارغ يغلق البطاقة، والضغط على علامة الموقع يفتحها: أجهزته لا تغطيها
        tap(0.8f, 0.3f)
        gone("تفاصيل الجهاز")
        gone("تفاصيل الموقع")
        tap(0.5f, 0.42f)
        compose.onNodeWithText("تفاصيل الموقع").assertExists()
    }

    /** ثلاثية الأبعاد من الزر: البطاقة نفسها بالضغط على عمود الموقع، والرجوع يغلق البطاقة ثم يعيد المسطّحة */
    @Test
    fun solidMapOpensOverTheSamePlace() {
        open("site:1")
        press("إغلاق")
        gone("تفاصيل الموقع")
        press("3D")
        compose.onNodeWithText("2D").assertExists()
        // الموقع كان فوق وسط الشاشة بقليل، فمال يميناً مع دوران الخريطة، والضغط هنا على وسط عموده
        tap(0.556f, 0.4f)
        compose.onNodeWithText("تفاصيل الموقع").assertExists()
        press("الشمال إلى أعلى")
        compose.onNodeWithText("تفاصيل الموقع").assertExists()
        back()
        gone("تفاصيل الموقع")
        compose.onNodeWithText("2D").assertExists()
        back()
        compose.onNodeWithText("3D").assertExists()
        compose.onAllNodesWithContentDescription("الشمال إلى أعلى").assertCountEquals(0)

        // التحريك والاستهلاك على المسطّحة وحدها
        press("3D")
        press("الطبقات")
        press("الاستهلاك")
        gone("2D")
        gone("3D")
        press("إغلاق")
        compose.onNodeWithText("3D").assertExists()
    }

    @Test
    fun layersHideAndReturn() {
        open("site:1")
        press("الطبقات")
        compose.onNodeWithText("حفظ هذا العرض كافتراضي").assertExists()
        press("المواقع")
        // إخفاء طبقة العنصر المختار يغلق بطاقته، ويبقى الاختيار محفوظاً في الجهاز
        gone("تفاصيل الموقع")
        assertEquals(setOf("sites"), app.session.current.mapHidden)
        press("المواقع")
        assertEquals(emptySet<String>(), app.session.current.mapHidden)
        compose.onNodeWithText("تفاصيل الموقع").assertExists()
    }

    @Test
    fun aimingMovesNothingUntilSaved() {
        open("site:1")
        press("تحريك")
        compose.onNodeWithText("حفظ المكان").assertExists()
        gone("تفاصيل الموقع")
        press("إلغاء")
        gone("حفظ المكان")
        val before = runBlocking { app.repo.map() }.sites.first { it.id == 1L }

        // نقل فعلي بضغطة على مكان آخر، ثم التراجع من الرسالة
        press("بحث في الخريطة")
        compose.onAllNodesWithText("برج الرمال").onLast().performClick()
        settle()
        press("تحريك")
        tap(0.75f, 0.35f)
        press("حفظ المكان")
        val moved = runBlocking { app.repo.map() }.sites.first { it.id == 1L }
        try {
            assertTrue(moved.lng > before.lng && moved.lat > before.lat)
            compose.onNodeWithText("تفاصيل الموقع").assertExists()
        } finally {
            runBlocking { app.repo.mapMove("site", 1, before.lat, before.lng) }
        }
    }

    @Test
    fun heatAndReplayOpenAndClose() {
        open()
        press("الطبقات")
        press("الاستهلاك")
        compose.onNodeWithText("آخر 24 ساعة").assertExists()
        press("الطبقات")
        press("إعادة تشغيل اليوم")
        gone("آخر 24 ساعة")
        val at = compose.onNodeWithContentDescription("الوقت")
        at.performTouchInput { click(Offset(1f, height / 2f)) }
        settle()
        compose.onNodeWithText("00:00").assertExists()
        press("اليوم السابق")
        // اليوم الماضي يبدأ من أوله
        compose.onNodeWithText("00:00").assertExists()
        press("إغلاق")
        compose.onAllNodesWithContentDescription("الوقت").assertCountEquals(0)
    }

    /** خريطة غرفة التحكم بلا شريط علوي ولا أدوات، ومع ذلك تُفتح على الشبكة كلها */
    @Test
    fun embeddedMapOpensOnTheNetwork() {
        open(embedded = true)
        compose.onAllNodesWithContentDescription("الطبقات").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("إضافة إلى الخريطة").assertCountEquals(0)
        // كل الشبكة ظاهرة: علامة على الأقل في وسط الشاشة الأفقي تُفتح بالضغط على اسمها
        compose.onNodeWithContentDescription("كل الشبكة").assertExists()
        assertTrue("لم تُطلب بلاطات حول الشبكة", tiles.version > 0)
    }
}
