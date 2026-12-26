package com.madixnexus.android.ui.shots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.NoticeHost
import com.madixnexus.android.ui.components.NoticeKind
import com.madixnexus.android.ui.components.NoticeState
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.MadixTheme
import com.madixnexus.android.ui.theme.Theme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لحظات التنبيه أعلى الشاشة: نزوله، وسحبه إلى كل جهة، وفي النوافذ، وبكل تصميم. الصور في app/build/shots/notice/ */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h400dp-xhdpi", application = android.app.Application::class)
class NoticeShots {

    @get:Rule val compose = createComposeRule()

    private var notice by mutableStateOf(NoticeState())
    private var look by mutableStateOf(Designs.Ice to ThemeMode.Light)
    private var sheet by mutableStateOf(false)
    private var ask by mutableStateOf(false)

    @Before
    fun open() = compose.setContent {
        key(look, notice) {
            MadixTheme(look.second, design = look.first) {
                CompositionLocalProvider(LocalNotice provides notice) {
                    Backdrop(above = { NoticeHost(notice) }) {
                        Column(Modifier.fillMaxSize().padding(24.dp)) { Text("مكتبة التصاميم", Modifier.padding(top = 60.dp), style = Theme.t.title, color = Theme.c.text) }
                        if (sheet) Sheet("نافذة", { sheet = false }) { Text("محتوى النافذة", color = Theme.c.text) }
                        if (ask) Confirm("متأكد؟", onDismiss = { ask = false }) { ask = false }
                    }
                }
            }
        }
    }

    private fun shoot(name: String) {
        val file = "build/shots/notice/$name.png"
        if (compose.onAllNodes(isRoot()).fetchSemanticsNodes().size > 1) captureScreenRoboImage(file) else compose.onAllNodes(isRoot())[0].captureRoboImage(file)
    }

    private fun film(name: String, frames: Int) = repeat(frames) {
        compose.mainClock.advanceTimeBy(48)
        shoot("$name-${it.toString().padStart(2, '0')}")
    }

    @Test
    fun arrivesAndFollowsTheFinger() {
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(500)
        listOf("right" to Offset(150f, 0f), "left" to Offset(-150f, 10f), "up" to Offset(0f, -100f), "down" to Offset(10f, 130f)).forEach { (name, way) ->
            compose.runOnIdle { notice.show("تم اعتماد الفيروزي", action = "تراجع") {} }
            compose.waitForIdle()
            if (name == "right") film("in", 16) else compose.mainClock.advanceTimeBy(1_000)
            compose.onNodeWithText("تم اعتماد الفيروزي").performTouchInput { down(center) }
            repeat(5) {
                compose.onNodeWithText("تم اعتماد الفيروزي").performTouchInput { moveBy(Offset(way.x.dp.toPx() / 5, way.y.dp.toPx() / 5), 16) }
                compose.mainClock.advanceTimeBy(32)
            }
            shoot("$name-held")
            compose.onNodeWithText("تم اعتماد الفيروزي").performTouchInput { up() }
            film(name, 5)
            compose.mainClock.advanceTimeBy(1_500)
        }
    }

    @Test
    fun inWindows() {
        sheet = true
        compose.waitForIdle()
        compose.runOnIdle { notice.error("الاسم مطلوب") }
        compose.mainClock.advanceTimeBy(1_000)
        shoot("sheet")
        compose.runOnIdle { sheet = false; notice.dismiss() }
        compose.waitForIdle()
        ask = true
        compose.waitForIdle()
        compose.runOnIdle { notice.show("انقطع الاتصال", NoticeKind.Warning) }
        compose.mainClock.advanceTimeBy(1_000)
        shoot("dialog")
    }

    @Test
    fun everyDesign() = Designs.all.forEach { d ->
        listOf(ThemeMode.Light, ThemeMode.Dark).forEach { m ->
            compose.runOnIdle { notice = NoticeState(); look = d to m }
            compose.waitForIdle()
            compose.runOnIdle { notice.show("تم الحفظ", action = "تراجع") {} }
            compose.mainClock.advanceTimeBy(1_000)
            Thread.sleep(110)
            compose.mainClock.advanceTimeBy(200)
            shoot("designs/${d.key}-${m.name.lowercase()}")
        }
    }
}
