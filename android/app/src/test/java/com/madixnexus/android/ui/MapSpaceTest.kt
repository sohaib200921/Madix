package com.madixnexus.android.ui

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.IntSize
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.map.MAP_BEARING
import com.madixnexus.android.core.map.MAP_PITCH
import com.madixnexus.android.core.map.MapBase
import com.madixnexus.android.core.map.TileStore
import com.madixnexus.android.core.map.mercX
import com.madixnexus.android.core.map.mercY
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.data.MapData
import com.madixnexus.android.data.MapEnd
import com.madixnexus.android.data.MapLink
import com.madixnexus.android.data.MapRouter
import com.madixnexus.android.data.MapSite
import com.madixnexus.android.ui.screens.network.MapPaint
import com.madixnexus.android.ui.screens.network.MapSpace
import com.madixnexus.android.ui.screens.network.MapSpaceCanvas
import com.madixnexus.android.ui.screens.network.MapStage
import com.madixnexus.android.ui.screens.network.Mark
import com.madixnexus.android.ui.screens.network.Scene
import com.madixnexus.android.ui.screens.network.rememberMapSpace
import com.madixnexus.android.ui.screens.network.rememberMapStage
import com.madixnexus.android.ui.screens.network.towerHeight
import com.madixnexus.android.ui.screens.network.turned
import com.madixnexus.android.ui.shots.FakeTiles
import com.madixnexus.android.ui.theme.MadixTheme
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** الخريطة ثلاثية الأبعاد: فتحها وإغلاقها، وما تفعله الأصابع عليها، والضغط على ما فيها، وعرض الشبكة كلها */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xxhdpi", application = android.app.Application::class)
class MapSpaceTest {

    @get:Rule val compose = createComposeRule()

    private val scene = Scene(
        MapData(
            sites = listOf(MapSite(id = 1, name = "أ", lat = 31.52, lng = 34.44), MapSite(id = 2, name = "ب", lat = 31.45, lng = 34.40)),
            routers = listOf(
                MapRouter(id = 1, name = "ج1", status = "online", siteId = 1, lat = 31.52, lng = 34.44, clients = 100),
                MapRouter(id = 2, name = "ج2", status = "online", siteId = 1, lat = 31.52, lng = 34.44, clients = 44),
                MapRouter(id = 3, name = "ج3", status = "offline", lat = 31.525, lng = 34.447, own = true),
            ),
            links = listOf(MapLink(id = "1", type = "fiber", a = MapEnd("site", 1, "أ", 31.52, 34.44), b = MapEnd("site", 2, "ب", 31.45, 34.40))),
        ),
    )
    private val site = scene.find("site:1")!!
    private lateinit var stage: MapStage
    private lateinit var space: MapSpace
    private var tapped: Mark? = null
    private var taps = 0

    private fun open(solid: Boolean = true) {
        val app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        val tiles = TileStore(OkHttpClient.Builder().addInterceptor(FakeTiles).build())
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app) {
                MadixTheme {
                    stage = rememberMapStage(embedded = false)
                    space = rememberMapSpace(stage)
                    MapSpaceCanvas(space, stage, scene, MapPaint(emptySet(), labels = false), MapBase.Street, tiles, Modifier.fillMaxSize().testTag("map")) {
                        tapped = it
                        taps++
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle {
            stage.cam.x = site.x
            stage.cam.y = site.y
            stage.cam.zoom = 14f
            if (solid) space.enter()
        }
        rest()
    }

    private fun rest(ms: Long = 900) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private val map get() = compose.onNodeWithTag("map")

    /** ما على الأرض تحت نقطة من الشاشة، من العالم */
    private fun under(o: Offset): Pair<Double, Double> = space.view().ground(o.x, o.y).let { g ->
        val zero = space.ground(0.0, 0.0)
        val one = space.ground(1.0, 1.0)
        (g.x - zero.x) / (one.x - zero.x) to (g.y - zero.y) / (one.y - zero.y)
    }

    private fun assertSame(a: Pair<Double, Double>, b: Pair<Double, Double>, slack: Double = 1e-6) {
        assertEquals(a.first, b.first, slack)
        assertEquals(a.second, b.second, slack)
    }

    /** بطاقة تبقى فوق المسطّحة: ما كان وسط الشاشة يصير وسط ما يظهر، ولو تغيّر مقاسها أو كُبّرت، ويعود بإغلاقها */
    @Test
    fun mapSlidesOutFromUnderACardThatStays() {
        open(solid = false)
        fun assertStands(at: Offset) = stage.at(site).let {
            assertEquals(at.x, it.x, 1f)
            assertEquals(at.y, it.y, 1f)
        }
        val center = Offset(stage.w / 2, stage.h / 2)
        assertStands(center)
        compose.runOnIdle { stage.cover(true) }
        rest()
        assertTrue("${stage.middle}", stage.middle.y < center.y - 40)
        assertStands(stage.middle)
        compose.runOnIdle { stage.step(1) }
        rest()
        assertEquals(15f, stage.cam.zoom, 1e-3f)
        assertStands(stage.middle)
        // دار الهاتف والبطاقة مفتوحة
        compose.runOnIdle {
            stage.area = IntSize(stage.area.width, stage.area.height / 2)
            stage.cover(true)
        }
        rest()
        assertStands(stage.middle)
        compose.runOnIdle { stage.cover(false) }
        rest()
        assertStands(Offset(stage.w / 2, stage.h / 2))
        assertEquals(Offset.Zero, stage.cam.lean)
    }

    @Test
    fun opensTiltedAndClosesFlatOnTheSamePlace() {
        open()
        assertTrue(space.on && space.open)
        assertEquals(Triple(MAP_PITCH, MAP_BEARING, 1f), Triple(space.pitch, space.bearing, space.rise))
        compose.runOnIdle { stage.cam.zoom = 14.4f; space.leave() }
        compose.mainClock.advanceTimeBy(100)
        assertTrue("تستوي بالتدريج", space.on && !space.open)
        rest()
        assertFalse(space.on)
        assertEquals(Triple(0f, 0f, 0f), Triple(space.pitch, space.bearing, space.rise))
        // مكانها هو نفسه، بتكبير صحيح
        assertEquals(14f, stage.cam.zoom, 1e-3f)
        assertEquals(site.x, stage.cam.x, 1e-9)
        assertEquals(site.y, stage.cam.y, 1e-9)
        // فتحها في وسط إغلاقها يعيدها كاملة
        compose.runOnIdle { space.enter() }
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { space.leave() }
        compose.mainClock.advanceTimeBy(100)
        compose.runOnIdle { space.enter() }
        rest()
        assertEquals(Triple(MAP_PITCH, MAP_BEARING, 1f), Triple(space.pitch, space.bearing, space.rise))
        compose.runOnIdle { space.drop() }
        assertFalse(space.on)
    }

    @Test
    fun oneFingerKeepsTheGroundUnderIt() {
        open()
        val start = Offset(300f, 700f)
        lateinit var grabbed: Pair<Double, Double>
        // بعد مسافة اللمس يلتصق المكان بالإصبع
        map.performTouchInput { down(start); moveBy(Offset(0f, 60f)) }
        compose.runOnIdle { grabbed = under(start + Offset(0f, 60f)) }
        map.performTouchInput { moveBy(Offset(250f, 500f)); moveBy(Offset(100f, 300f)); advanceEventTime(300); moveBy(Offset(0f, 0.01f)); up() }
        rest()
        assertSame(grabbed, under(start + Offset(350f, 860f)))
        assertEquals(14f, stage.cam.zoom, 0f)
        assertEquals(MAP_BEARING, space.bearing, 0f)
        assertEquals(0, taps)
    }

    @Test
    fun twoFingersZoomAndTurnAroundThem() {
        open()
        val mid = Offset(600f, 1300f)
        val was = under(mid)
        // نصف المسافة إلى مثلها مرتين: مستوى تكبير، وربع دورة مع عقارب الساعة
        map.performTouchInput {
            down(0, mid - Offset(150f, 0f)); down(1, mid + Offset(150f, 0f))
            for (i in 1..30) {
                val a = PI / 2 * i / 30
                val r = 150f + 150f * i / 30
                val d = Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
                updatePointerTo(0, mid - d); updatePointerTo(1, mid + d); move()
            }
            advanceEventTime(300); move(); up(0); up(1)
        }
        rest()
        assertSame(was, under(mid), 2e-5)
        assertTrue("${stage.cam.zoom}", stage.cam.zoom in 14.7f..15.05f)
        assertTrue("${space.bearing}", turned(space.bearing - MAP_BEARING) in -90f..-75f)
        assertEquals(MAP_PITCH, space.pitch, 0f)
    }

    @Test
    fun twoFingersUpOrDownChangeTheTilt() {
        open()
        val zoom = stage.cam.zoom
        map.performTouchInput {
            down(0, Offset(400f, 1000f)); down(1, Offset(800f, 1010f))
            repeat(20) { updatePointerBy(0, Offset(0f, 12f)); updatePointerBy(1, Offset(0f, 12f)); move() }
            up(0); up(1)
        }
        rest()
        // سحبهما لأسفل يوقف الخريطة، والتكبير والاتجاه كما هما
        assertTrue("${space.pitch}", space.pitch in 15f..35f)
        assertEquals(zoom, stage.cam.zoom, 0f)
        assertEquals(MAP_BEARING, space.bearing, 0f)
        assertSame(site.x to site.y, stage.cam.x to stage.cam.y, 1e-12)
        map.performTouchInput {
            down(0, Offset(400f, 1500f)); down(1, Offset(800f, 1500f))
            repeat(60) { updatePointerBy(0, Offset(0f, -12f)); updatePointerBy(1, Offset(0f, -12f)); move() }
            up(0); up(1)
        }
        rest()
        assertEquals("لا يتجاوز أقصى ميل", MAP_PITCH, space.pitch, 0f)
    }

    @Test
    fun compassTurnsNorthAndBack() {
        open()
        compose.runOnIdle { space.north() }
        rest()
        assertEquals(0f, space.bearing, 1e-3f)
        assertEquals(MAP_PITCH, space.pitch, 1e-3f)
        compose.runOnIdle { space.north() }
        rest()
        assertEquals(MAP_BEARING, space.bearing, 1e-3f)
    }

    @Test
    fun tapsReachColumnsDotsAndLinks() {
        open()
        val density = 3f
        val v = space.view()
        val o = space.ground(site.x, site.y)
        fun tap(at: Offset) {
            tapped = null
            val before = taps
            map.performTouchInput { click(at) }
            rest(600)
            assertEquals(before + 1, taps)
        }
        // العمود من أسفله إلى أعلاه، لا قاعدته وحدها
        val up = towerHeight(144) * density.toDouble()
        listOf(0.0, up / 2, up * 0.97).forEach { height ->
            val s = v.at(o.x, o.y, height)
            tap(Offset(s.x, s.y))
            assertEquals("$height", "site:1", tapped?.key)
        }
        val router = scene.find("router:3")!!
        space.ground(router.x, router.y).let { v.at(it.x, it.y) }.let { tap(Offset(it.x, it.y)) }
        assertEquals("router:3", tapped?.key)
        // وسط الرابط، بعيداً عن طرفيه
        val far = scene.find("site:2")!!
        space.ground(site.x + (far.x - site.x) * 0.12, site.y + (far.y - site.y) * 0.12).let { v.at(it.x, it.y) }.let { tap(Offset(it.x, it.y)) }
        assertEquals("link:1", tapped?.key)
        tap(Offset(60f, 700f))
        assertNull(tapped)

        // الضغط المزدوج يقرّب، وما تحته يبقى تحته
        val at = Offset(300f, 1000f)
        val was = under(at)
        map.performTouchInput { doubleClick(at) }
        rest()
        assertEquals(15f, stage.cam.zoom, 1e-3f)
        assertSame(was, under(at), 1e-7)
    }

    @Test
    fun wholeNetworkFitsWithItsColumns() {
        open()
        compose.runOnIdle { stage.top = 330; space.fit(scene) }
        rest()
        val v = space.view()
        val frame = stage.frame
        scene.marks.forEach { m ->
            val g = space.ground(m.x, m.y)
            listOf(0.0, space.height(m, scene)).forEach { up ->
                val s = v.at(g.x, g.y, up)
                assertTrue("${m.key} ${s.x},${s.y} $frame", s.x in frame.left - 2..frame.right + 2 && s.y in frame.top - 2..frame.bottom + 2)
            }
        }
        assertTrue("${stage.cam.zoom}", stage.cam.zoom > 11f)
        // عنصر مختار يقف وسط ما فوق بطاقته
        val m = scene.find("site:2")!!
        compose.runOnIdle { space.reveal(m, 16f) }
        rest()
        val s = space.ground(m.x, m.y).let { space.view().at(it.x, it.y) }
        assertEquals(16f, stage.cam.zoom, 1e-3f)
        assertEquals(stage.w / 2, s.x, 2f)
        assertEquals(stage.h * 0.46f, s.y, 2f)
    }

    @Test
    fun columnsGrowWithClients() {
        assertEquals(30f, towerHeight(0), 0f)
        assertEquals(150f, towerHeight(100), 1e-3f)
        assertEquals(220f, towerHeight(100_000), 0f)
        assertEquals(144, scene.clientsAt[1])
        assertNull(scene.clientsAt[2])
        assertEquals(-170f, turned(190f), 1e-3f)
        assertEquals(170f, turned(-190f), 1e-3f)
        assertEquals(20f, turned(740f), 1e-3f)
        assertEquals(mercX(34.44) to mercY(31.52), site.x to site.y)
    }
}
