package com.madixnexus.android.ui.shots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.AppBackdrop
import com.madixnexus.android.data.BackdropInfo
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.IceKey
import com.madixnexus.android.ui.components.Ices
import com.madixnexus.android.ui.components.InfoCard
import com.madixnexus.android.ui.components.LocalPageSurface
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Textures
import com.madixnexus.android.ui.components.iceKey
import com.madixnexus.android.ui.theme.MadixTheme
import com.madixnexus.android.ui.theme.Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطات لخلفية الصفحات بكل ملمس ولون من صفحة التصاميم */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h420dp-xxhdpi", application = android.app.Application::class)
class BackdropShots {

    @get:Rule val compose = createComposeRule()

    private fun network(background: String, texture: String) = NetworkInfo(
        name = "شبكة التجربة", primary = "#2453d6", accent = "#5383ff",
        backdrop = BackdropInfo(
            windows = AppBackdrop("white", "none"),
            android = AppBackdrop(background, texture),
            accent2 = "#7c3aed", accent2Dark = "#a78bfa",
        ),
    )

    private data class Shot(val name: String, val mode: ThemeMode, val network: NetworkInfo?)

    /** محتوى واحد للاختبار، وتتبدّل الحالة بين اللقطات (لا يُسمح بـ setContent أكثر من مرة) */
    private fun shots(list: List<Shot>) {
        var current by mutableStateOf(list.first())
        var key: IceKey? = null
        compose.setContent {
            val s = current
            MadixTheme(s.mode, s.network) {
                key = iceKey(LocalWindowInfo.current.containerSize, Theme.c.dark, LocalPageSurface.current)
                Backdrop {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(s.name)
                        InfoCard(listOf("المتصلون الآن" to "10", "أجهزة MikroTik" to "7"))
                    }
                }
            }
        }
        list.forEach {
            current = it
            compose.waitForIdle()
            // الجليد يُرسم خارج خيط الواجهة ثم يظهر بتدرّج
            compose.waitUntil(10_000) { key?.let { k -> Ices.ready(k) != null } ?: true }
            compose.mainClock.advanceTimeBy(900)
            compose.onRoot().captureRoboImage("build/shots/backdrop/${it.name}.png")
        }
    }

    @Test
    fun texturesLight() {
        shots(Textures.map { Shot("light-$it", ThemeMode.Light, network("white", it)) })
    }

    @Test
    fun texturesDark() {
        shots(Textures.map { Shot("dark-$it", ThemeMode.Dark, network("white", it)) })
    }

    @Test
    fun colors() {
        val colors = listOf("white", "plain", "tinted").flatMap {
            listOf(Shot("color-$it-light", ThemeMode.Light, network(it, "none")), Shot("color-$it-dark", ThemeMode.Dark, network(it, "none")))
        }
        shots(
            colors + listOf(
                Shot("black-mesh", ThemeMode.Black, network("tinted", "mesh")),
                // خادم أقدم بلا إعداد: أبيض سادة بشفق لوني
                Shot("old-server", ThemeMode.Light, NetworkInfo(primary = "#2453d6", accent = "#5383ff")),
                Shot("old-server-dark", ThemeMode.Dark, NetworkInfo(primary = "#2453d6", accent = "#5383ff")),
            ),
        )
    }

    @Test
    fun windowsChoiceIgnored() {
        // اختيار الويندوز لا يؤثر على الأندرويد
        val n = network("plain", "waves")
        shots(listOf(Shot("android-own", ThemeMode.Light, n.copy(backdrop = n.backdrop?.copy(windows = AppBackdrop("tinted", "stars"))))))
    }
}
