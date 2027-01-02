package com.madixnexus.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.os.Prefs
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.ui.components.Backdrop
import com.madixnexus.desktop.ui.components.CardShape
import com.madixnexus.desktop.ui.components.Ices
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.rememberBeat
import com.madixnexus.desktop.ui.theme.Designs
import com.madixnexus.desktop.ui.theme.Effects
import com.madixnexus.desktop.ui.theme.MadixTheme
import org.jetbrains.skiko.GraphicsApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.math.abs

/** التأثيرات الخفيفة: متى تعمل، وأن الشكل بها هو نفسه */
class EffectsTest {
    @get:Rule
    val ui = createComposeRule()

    private val file = File.createTempFile("effects", ".json").apply { delete() }

    @Before
    fun fresh() = reset()

    @After
    fun tidy() {
        reset()
        file.delete()
    }

    private fun reset() {
        file.delete()
        Effects.load(Prefs(file))
        Effects.drawnBy(GraphicsApi.DIRECT3D)
    }

    private fun gaps(ms: Float) = List(40) { ms }

    @Test
    fun theProcessorDrawsLightly() {
        assertFalse(Effects.light)
        Effects.drawnBy(GraphicsApi.SOFTWARE_FAST)
        assertTrue(Effects.light)
        // الزجاج صور محفوظة في الأصل، ولا يُحسب حياً إلا لمن اختار ذلك
        assertTrue(Effects.still)
        // الاختيار بيد المستخدم
        Effects.choose(Effects.Choice.Full)
        assertFalse(Effects.light || Effects.still)
        Effects.choose(Effects.Choice.Light)
        Effects.drawnBy(GraphicsApi.DIRECT3D)
        assertTrue(Effects.light)
        Effects.load(Prefs(file))
        assertEquals(Effects.Choice.Light, Effects.choice)
    }

    @Test
    fun aSlowScreenIsRememberedOnlyWhenItRepeats() {
        Effects.measured(gaps(16f) + List(6) { 900f })
        assertFalse("توقف عابر", Effects.light)
        Effects.measured(gaps(120f))
        assertTrue(Effects.light)
        // مرة واحدة: التشغيل التالي يبدأ كاملاً ويقيس من جديد
        Effects.load(Prefs(file))
        assertFalse(Effects.light)
        Effects.measured(gaps(120f))
        Effects.load(Prefs(file))
        assertTrue(Effects.light)
        Effects.choose(Effects.Choice.Auto)
        assertFalse(Effects.light)
        Effects.load(Prefs(file))
        assertFalse(Effects.light)
    }

    @Test
    fun aGoodRunClearsAnOldSlowOne() {
        Effects.measured(gaps(120f))
        Effects.load(Prefs(file))
        Effects.measured(gaps(16f))
        Effects.load(Prefs(file))
        Effects.measured(gaps(120f))
        Effects.load(Prefs(file))
        assertFalse(Effects.light)
    }

    private class Focus(override val isWindowFocused: Boolean) : WindowInfo {
        override val containerSize = IntSize(800, 600)
    }

    private fun beat(focused: Boolean): State<Float> {
        lateinit var beat: State<Float>
        ui.mainClock.autoAdvance = false
        ui.setContent { CompositionLocalProvider(LocalWindowInfo provides Focus(focused)) { beat = rememberBeat(1000, rest = 0.45f) } }
        ui.mainClock.advanceTimeBy(330)
        return beat
    }

    @Test
    fun theBeatMovesInFrontOfTheUser() {
        val beat = beat(focused = true)
        val before = beat.value
        ui.mainClock.advanceTimeBy(200)
        assertTrue("$before ← ${beat.value}", before > 0f && beat.value > before)
    }

    @Test
    fun theBeatRestsBehindOtherWindows() = assertEquals(0.45f, beat(focused = false).value)

    @Test
    fun theBeatRestsWhenLight() {
        Effects.choose(Effects.Choice.Light)
        assertEquals(0.45f, beat(focused = true).value)
    }

    /** البطاقات بصورتها المحفوظة كما هي مرسومة طبقة طبقة، في كل تصميم */
    @Test
    fun cardsLookTheSame() {
        val design = androidx.compose.runtime.mutableStateOf(Designs.all.first())
        val dark = androidx.compose.runtime.mutableStateOf(false)
        ui.setContent {
            MadixTheme(if (dark.value) ThemeMode.Dark else ThemeMode.Light, null, design.value, design.value) {
                Backdrop {
                    Box(Modifier.fillMaxSize().testTag("page")) {
                        Box(Modifier.padding(60.dp).size(300.dp, 180.dp).glass(CardShape))
                        Box(Modifier.padding(start = 420.dp, top = 60.dp).size(56.dp).glass(CardShape, Pane.Round))
                        Box(Modifier.padding(start = 60.dp, top = 300.dp).size(200.dp, 60.dp).glass(CardShape, Pane.Lit))
                    }
                }
            }
        }
        fun take(choice: Effects.Choice): PixelMap {
            ui.runOnIdle { Effects.choose(choice) }
            ui.waitUntil(20_000) { Ices.started }
            repeat(3) {
                Thread.sleep(150)
                ui.mainClock.advanceTimeBy(600)
                ui.waitForIdle()
            }
            return ui.onNodeWithTag("page").captureToImage().toPixelMap()
        }
        for (d in Designs.all) for (night in listOf(false, true)) {
            ui.runOnIdle { design.value = d; dark.value = night }
            val full = take(Effects.Choice.Full)
            val light = take(Effects.Choice.Light)
            var far = 0
            for (y in 0 until full.height step 3) for (x in 0 until full.width step 3) {
                val a = full[x, y]
                val b = light[x, y]
                if (maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue)) > 0.1f) far++
            }
            assertTrue("${d.key} $night: $far", far <= full.width * full.height / 9 / 500)
        }
    }
}
