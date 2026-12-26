package com.madixnexus.android.ui

import android.app.Application
import android.app.job.JobScheduler
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.MadixApp
import com.madixnexus.android.R
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.notify.Landing
import com.madixnexus.android.ui.notify.Notices
import com.madixnexus.android.ui.notify.PushReceiver
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.contrast
import com.madixnexus.android.ui.widget.SalesWidget
import com.madixnexus.android.ui.widget.WidgetKind
import com.madixnexus.android.ui.widget.WidgetPainter
import com.madixnexus.android.ui.widget.WidgetState
import com.madixnexus.android.ui.widget.salesText
import com.madixnexus.android.ui.widget.stoppedText
import kotlinx.coroutines.launch
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.atomic.AtomicInteger

/** بطاقات الشاشة الرئيسية: ما تعرضه لكل حساب، ومتى تسأل الخادم، وإلى أين يأخذ الضغط على كل جزء منها */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = WidgetsTest.App::class, qualifiers = "ar-w412dp-h915dp-xhdpi")
class WidgetsTest {
    class App : MadixApp() {
        override fun vault() = PlainVault()
    }

    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val app get() = (context as MadixApp).container
    private val manager get() = AppWidgetManager.getInstance(context)
    private val jobs get() = context.getSystemService(JobScheduler::class.java)
    private val asked = AtomicInteger()
    private lateinit var web: MockWebServer
    @Volatile private var body = """{"ok":true,"time":1,"network":"شبكة النور","people":{"online":408,"hotspot":312,"ppp":96,"day":[{"hour":"10","value":300},{"hour":"11","value":350},{"hour":"12","value":408}]},"devices":{"total":12,"online":11,"down":[{"name":"الرمال","since":null}]},"sales":{"total":1240,"count":48,"yesterday":1105,"currency":"₪"}}"""

    @Before
    fun serve() {
        web = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    if (request.url.encodedPath.endsWith("/widget")) asked.incrementAndGet()
                    return MockResponse(body = body)
                }
            }
            start()
        }
        until("loaded", app.scope.launch { app.boot(); app.session.signOut(); app.session.setTheme(ThemeMode.Light); app.session.setWidgetClear(true) }::isCompleted)
    }

    @After fun close() = web.close()

    private fun until(what: String, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!ok()) {
            assertTrue(what, System.currentTimeMillis() < end)
            ShadowLooper.idleMainLooper()
            Thread.sleep(5)
        }
    }

    private fun wait(block: suspend () -> Unit) = until("done", app.scope.launch { block() }::isCompleted)

    private fun signIn(vararg features: String = arrayOf("widget")) = wait {
        app.session.signIn(web.url("/").toString().trimEnd('/'), "galaxy-net", "token", UserInfo(id = 1, isOwner = true), NetworkInfo(name = "شبكة النور"), "owner1")
        app.session.updateFeatures(1, features.toSet())
    }

    /** بطاقة كما يعرضها مشغّل الهاتف */
    private fun show(kind: WidgetKind, size: DpSize = DpSize(360.dp, 180.dp), night: Boolean = false): View {
        val config = Configuration(context.resources.configuration).apply {
            uiMode = uiMode and Configuration.UI_MODE_NIGHT_MASK.inv() or if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        val launcher = context.createConfigurationContext(config)
        return app.widgets.views(kind, listOf(size)).apply(launcher, FrameLayout(launcher)).also { v ->
            val d = context.resources.displayMetrics.density
            fun px(v: Float) = View.MeasureSpec.makeMeasureSpec((v * d).toInt(), View.MeasureSpec.EXACTLY)
            v.measure(px(size.width.value), px(size.height.value))
            v.layout(0, 0, v.measuredWidth, v.measuredHeight)
        }
    }

    private fun View.seen(id: Int) = findViewById<View>(id).visibility == View.VISIBLE
    private fun View.press(id: Int): Intent {
        // context هنا للبطاقة لا للتطبيق
        val phone = shadowOf(ApplicationProvider.getApplicationContext<Application>())
        phone.clearNextStartedActivities()
        findViewById<View>(id).performClick()
        return phone.nextStartedActivity
    }

    @Test
    fun showsTheNumbersAndEachPartOpensItsPage() {
        signIn()
        wait { app.widgets.refresh() }
        assertEquals(408, app.widgets.state.value.data?.people?.online)
        val v = show(WidgetKind.Network)
        assertTrue(v.seen(R.id.widget_one) && !v.seen(R.id.widget_day) && !v.seen(R.id.widget_night))
        assertTrue(v.seen(R.id.widget_side) && v.seen(R.id.widget_refresh) && !v.seen(R.id.widget_foot) && !v.seen(R.id.widget_busy))
        assertEquals("شبكة النور: 408 متصل الآن", v.findViewById<View>(R.id.widget_open).contentDescription)
        assertEquals(Notices.PAGE_SESSIONS, Landing.read(v.press(R.id.widget_open))?.page)
        assertEquals(Notices.PAGE_SALES, Landing.read(v.press(R.id.widget_side_sales))?.page)
        assertEquals(Notices.PAGE_ROUTERS, Landing.read(v.press(R.id.widget_side_devices))?.page)
        assertEquals(Notices.PAGE_SALES, Landing.read(show(WidgetKind.Sales, DpSize(170.dp, 170.dp)).press(R.id.widget_open))?.page)
        assertEquals(Notices.PAGE_ROUTERS, Landing.read(show(WidgetKind.Devices, DpSize(170.dp, 170.dp)).press(R.id.widget_open))?.page)
        val tall = show(WidgetKind.Network, DpSize(360.dp, 290.dp))
        assertTrue(tall.seen(R.id.widget_foot) && !tall.seen(R.id.widget_side))
        // الأجهزة على اليسار كما في الرسم، ولو كانت لغة الهاتف العربية
        assertTrue(tall.findViewById<View>(R.id.widget_foot_devices).left < tall.findViewById<View>(R.id.widget_foot_sales).left)
        val slim = show(WidgetKind.Network, DpSize(200.dp, 180.dp))
        assertFalse(slim.seen(R.id.widget_foot) || slim.seen(R.id.widget_side))
    }

    @Test
    fun onlyWhatTheAccountMaySee() {
        body = """{"ok":true,"network":"شبكة النور","people":{"online":7,"hotspot":7,"ppp":0,"day":[]},"devices":null,"sales":null}"""
        signIn()
        wait { app.widgets.refresh() }
        val v = show(WidgetKind.Network)
        assertFalse(v.seen(R.id.widget_side))
        body = """{"ok":true,"network":"شبكة النور","people":null,"devices":{"total":2,"online":2,"down":[]},"sales":null}"""
        wait { app.widgets.refresh() }
        assertNull(app.widgets.state.value.data?.people)
        assertFalse(show(WidgetKind.Network).seen(R.id.widget_side))
    }

    @Test
    fun followsThePhonesNightOnlyWhenTheAppDoes() {
        signIn()
        wait { app.widgets.refresh(); app.session.setTheme(ThemeMode.System) }
        val day = show(WidgetKind.Sales)
        assertTrue(day.seen(R.id.widget_day) && !day.seen(R.id.widget_night) && !day.seen(R.id.widget_one))
        val night = show(WidgetKind.Sales, night = true)
        assertTrue(night.seen(R.id.widget_night) && !night.seen(R.id.widget_day))
        fun light(v: View, id: Int) = (v.findViewById<ImageView>(id).drawable as BitmapDrawable).bitmap.let { android.graphics.Color.luminance(it.getPixel(it.width / 2, it.height / 3)) }
        assertTrue(light(day, R.id.widget_day) > 0.5f)
        assertTrue(light(night, R.id.widget_night) < 0.2f)
        wait { app.session.setTheme(ThemeMode.Black) }
        assertTrue(show(WidgetKind.Sales).seen(R.id.widget_one))
    }

    @Test
    fun keepsTheLastNumbersWithoutAConnection() {
        signIn()
        wait { app.widgets.refresh() }
        val at = app.widgets.state.value.at
        web.close()
        wait { app.widgets.refresh() }
        assertTrue(app.widgets.state.value.stale)
        assertEquals(408, app.widgets.state.value.data?.people?.online)
        assertEquals(at, app.widgets.state.value.at)
        assertNotNull(show(WidgetKind.Network))
    }

    @Test
    fun anotherAccountNeverSeesThem() {
        signIn()
        wait { app.widgets.refresh() }
        val file = java.io.File(context.noBackupFilesDir, "widgets.json")
        assertTrue(file.exists())
        wait { app.session.signOut() }
        until("cleared") { !app.widgets.state.value.signedIn }
        assertNull(app.widgets.state.value.data)
        until("file") { !file.exists() }
        val v = show(WidgetKind.Network)
        assertFalse(v.seen(R.id.widget_refresh) || v.seen(R.id.widget_side))
        assertEquals(Intent.ACTION_MAIN, v.press(R.id.widget_open).action)
        val before = asked.get()
        wait { app.widgets.refresh() }
        assertEquals(before, asked.get())
    }

    @Test
    fun olderServerIsNotAsked() {
        signIn("push")
        wait { app.widgets.refresh() }
        assertEquals(0, asked.get())
        assertFalse(app.widgets.state.value.supported)
        assertFalse(show(WidgetKind.Network).seen(R.id.widget_refresh))
    }

    @Test
    fun refreshesWhilePlacedAndStopsWhenRemoved() {
        signIn()
        val shadow = shadowOf(manager)
        assertTrue(jobs.allPendingJobs.none { it.id == 4109 })
        val id = shadow.createWidget(SalesWidget::class.java, R.layout.widget)
        until("numbers") { asked.get() >= 1 && app.widgets.state.value.data != null }
        until("job") { jobs.allPendingJobs.any { it.id == 4109 && it.isPersisted } }
        assertEquals(1, app.widgets.count(WidgetKind.Sales))
        assertEquals(0, app.widgets.count(WidgetKind.Network) + app.widgets.count(WidgetKind.Devices))
        val before = asked.get()
        PushReceiver.refresh(context).send()
        until("asked again") { asked.get() > before }
        assertNotNull(shadow.getViewFor(id))
        wait { app.session.signOut() }
        until("job gone") { jobs.allPendingJobs.none { it.id == 4109 } }
    }

    @Test
    fun drawsAtTheSizesTheLauncherAsksFor() {
        val o = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 340); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 620)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 200)
        }
        assertEquals(listOf(DpSize(340.dp, 200.dp), DpSize(620.dp, 120.dp)), app.widgets.sizes(o, WidgetKind.Network))
        assertEquals(1, app.widgets.sizes(Bundle(), WidgetKind.Sales).size)
        o.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(android.util.SizeF(300f, 150f), android.util.SizeF(500f, 90f), android.util.SizeF(0f, 0f)))
        assertEquals(listOf(DpSize(300.dp, 150.dp), DpSize(500.dp, 90.dp)), app.widgets.sizes(o, WidgetKind.Network))
    }

    /** كل ما يقبله النظام لصور البطاقة: شاشة ونصف، بأربعة مقاسات ووضعين */
    @Test
    fun staysWithinTheSystemsLimit() {
        signIn()
        wait { app.widgets.refresh(); app.session.setTheme(ThemeMode.System) }
        val sizes = listOf(DpSize(400.dp, 500.dp), DpSize(800.dp, 300.dp), DpSize(600.dp, 600.dp), DpSize(700.dp, 400.dp))
        val v = app.widgets.views(WidgetKind.Network, sizes)
        val used = RemoteViews::class.java.getMethod("estimateMemoryUsage").invoke(v) as Int
        val m = context.resources.displayMetrics
        assertTrue("$used", used <= m.widthPixels * m.heightPixels * 4 * 1.5)
    }

    /** الكتابة تُقرأ فوق أي خلفية للهاتف، بيضاء أو سوداء، في كل تصميم ووضع */
    @Test
    fun readableOverAnyWallpaper() {
        val state = WidgetState(signedIn = true)
        val bad = mutableListOf<String>()
        for (d in Designs.all) for (kind in listOf(WidgetKind.Network, WidgetKind.Sales)) for (mode in listOf("light", "dark", "black")) {
            val p = when (mode) { "light" -> d.light; "dark" -> d.dark; else -> d.black }
            val ink = d.board?.hero?.palette?.takeIf { kind == WidgetKind.Network } ?: p
            // حيث تقع الكتابة: السطر الأول، والعدد وما تحته، والمربعات
            val b = WidgetPainter(context, d, p, clear = true).bitmap(kind, state, DpSize(340.dp, 180.dp), 1f)
            for (wall in listOf(Color.White, Color.Black)) for ((x, y) in listOf(286 to 27, 60 to 27, 318 to 72, 318 to 118, 40 to 90, 40 to 150)) {
                val px = Color(b.getPixel(x, y))
                val under = Color(px.red * px.alpha + wall.red * (1 - px.alpha), px.green * px.alpha + wall.green * (1 - px.alpha), px.blue * px.alpha + wall.blue * (1 - px.alpha))
                if (contrast(ink.text, under) < 4.5f) bad += "$d $kind $mode ${if (wall == Color.White) "white" else "black"} $x,$y text ${contrast(ink.text, under)}"
                if (contrast(ink.textDim, under) < 3.2f) bad += "$d $kind $mode ${if (wall == Color.White) "white" else "black"} $x,$y dim ${contrast(ink.textDim, under)}"
            }
        }
        assertEquals(bad.joinToString("\n"), 0, bad.size)
    }

    @Test
    fun countsReadRight() {
        assertEquals(listOf("كلها تعمل", "جهاز متوقف", "جهازان متوقفان", "3 أجهزة متوقفة", "11 جهازاً متوقفاً"), listOf(0, 1, 2, 3, 11).map(::stoppedText))
        assertEquals(listOf("لا مبيعات بعد", "عملية واحدة", "عمليتان", "10 عمليات", "48 عملية"), listOf(0, 1, 2, 10, 48).map(::salesText))
    }
}
