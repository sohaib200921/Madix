package com.madixnexus.android.ui.shots

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.opening.IntroScreen
import com.madixnexus.android.ui.opening.Opening
import com.madixnexus.android.ui.opening.OpeningStage
import com.madixnexus.android.ui.theme.Design
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.MadixTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لحظات شاشة الإقلاع والصفحات التعريفية بكل تصميم ووضع ومقاس. الصور في app/build/shots/opening/ */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", application = android.app.Application::class)
class OpeningShots {

    @get:Rule val compose = createComposeRule()

    @Test fun moments() = moments("phone", Moments)

    @Test @Config(qualifiers = "w860dp-h400dp-land-xhdpi")
    fun momentsSideways() = moments("land", listOf(1.6f, 2.9f))

    @Test @Config(qualifiers = "w320dp-h500dp-xhdpi")
    fun momentsSmall() = moments("small", listOf(1.6f, 2.9f))

    @Test @Config(qualifiers = "w800dp-h1180dp-hdpi")
    fun momentsTablet() = moments("tablet", listOf(1.6f, 2.9f))

    /** أندرويد 11: بلا تمويه ولا انكسار */
    @Test @Config(sdk = [30])
    fun momentsOld() = moments("old", listOf(0.9f, 2.4f, 2.7f, 2.9f, 3.1f, 3.7f))

    private fun moments(size: String, times: List<Float>) {
        val opening = Opening().apply { begin() }
        var look by mutableStateOf(Looks.first())
        var time by mutableFloatStateOf(0f)
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app) {
                key(look) {
                    MadixTheme(look.second, design = look.first) {
                        LaunchedEffect(time) { opening.hold(time) }
                        Backdrop { OpeningStage(opening, running = false) { IntroScreen { } } }
                    }
                }
            }
        }
        each(size, { look = it }) { place ->
            times.forEach {
                time = it
                settle()
                compose.onRoot().captureRoboImage("$place-${(it * 100).toInt().toString().padStart(3, '0')}.png")
            }
        }
    }

    @Test fun pages() = pages("phone")

    @Test @Config(qualifiers = "w320dp-h500dp-xhdpi")
    fun pagesSmall() = pages("small")

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun pagesShort() = pages("short")

    @Test @Config(qualifiers = "w860dp-h400dp-land-xhdpi")
    fun pagesSideways() = pages("land")

    @Test @Config(qualifiers = "w800dp-h1180dp-hdpi")
    fun pagesTablet() = pages("tablet")

    @Test @Config(qualifiers = "w1180dp-h820dp-land-hdpi")
    fun pagesTabletSideways() = pages("tablet-land")

    @Test fun pagesBigText() = pages("big-text", 1.3f)

    private fun pages(size: String, scale: Float = 1f) {
        var look by mutableStateOf(Looks.first())
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalDensity provides Density(LocalDensity.current.density, scale)) {
                key(look) { MadixTheme(look.second, design = look.first) { Backdrop { IntroScreen { } } } }
            }
        }
        each(size, { look = it }) { place ->
            repeat(3) {
                settle()
                compose.onRoot().captureRoboImage("$place-page${it + 1}.png")
                if (it < 2) compose.onNodeWithText("التالي").performClick()
            }
        }
    }

    private val app by lazy { AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault()) }

    private fun each(size: String, look: (Pair<Design, ThemeMode>) -> Unit, shoot: (String) -> Unit) = Looks.forEach {
        look(it)
        settle()
        shoot("build/shots/opening/$size/${it.first.key}-${it.second.name.lowercase()}")
    }

    /** الخلفية تُرسم خارج خيط الواجهة */
    private fun settle() {
        repeat(3) {
            compose.waitForIdle()
            Thread.sleep(160)
            compose.mainClock.advanceTimeBy(700)
        }
        compose.waitForIdle()
    }

    private companion object {
        val Moments = listOf(0f, 0.4f, 0.9f, 1.6f, 2.4f, 2.7f, 2.9f, 3.1f, 3.7f)
        /** TOUR_DESIGN بأسماء مفصولة بفاصلة يحصرها فيها */
        val Looks = Designs.all.filter { d -> System.getenv("TOUR_DESIGN")?.split(",")?.contains(d.key) ?: true }
            .flatMap { d -> listOf(ThemeMode.Light, ThemeMode.Dark, ThemeMode.Black).map { d to it } }
    }
}
