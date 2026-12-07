package com.madixnexus.android.ui.shots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.CablePorts
import com.madixnexus.android.data.CableResultReply
import com.madixnexus.android.data.CablesIndex
import com.madixnexus.android.ui.Load
import com.madixnexus.android.ui.screens.network.AutoCard
import com.madixnexus.android.ui.screens.network.CableRunning
import com.madixnexus.android.ui.screens.network.HistoryRow
import com.madixnexus.android.ui.screens.network.LinkRow
import com.madixnexus.android.ui.screens.network.PortsPanel
import com.madixnexus.android.ui.screens.network.RouterStrip
import com.madixnexus.android.ui.screens.network.cableResult
import com.madixnexus.android.ui.theme.MadixTheme
import com.madixnexus.android.ui.theme.Theme
import kotlinx.serialization.KSerializer
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطات لشاشات فحص الكابلات من ردود الخادم المحفوظة */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h2600dp-xxhdpi", application = android.app.Application::class)
class CableShots {

    @get:Rule val compose = createComposeRule()

    private fun <T> fixture(s: KSerializer<T>, name: String): T {
        val url = requireNotNull(javaClass.classLoader?.getResource("fixtures/net/$name")) { "missing fixture $name" }
        return AppJson.decodeFromString(s, url.readText())
    }

    private fun shot(name: String, mode: ThemeMode = ThemeMode.Dark, content: LazyListScope.() -> Unit) {
        compose.setContent {
            MadixTheme(mode) {
                Box(Modifier.fillMaxSize().background(Theme.c.bg)) {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
                }
            }
        }
        compose.mainClock.advanceTimeBy(400)
        compose.onRoot().captureRoboImage("build/shots/$name.png")
    }

    @Test
    fun index() {
        val d = fixture(CablesIndex.serializer(), "cables.json")
        val ports = fixture(CablePorts.serializer(), "cable-ports.json")
        shot("cables-index") {
            item { RouterStrip(d.routers, 7) {} }
            item { PortsPanel(Load(ports, loading = false), onReload = {}) {} }
            d.links.forEach { l -> item { LinkRow(l) {} } }
            item { AutoCard(d.settings, "2026-12-06 09:00:00") {} }
            d.history.take(4).forEach { h -> item { HistoryRow(h) {} } }
        }
    }

    @Test
    fun cut() {
        val r = fixture(CableResultReply.serializer(), "cable-test-cut.json").result
        shot("cable-cut") { cableResult(r, null, canDeep = true, onDeep = {}, onRouter = {}) }
    }

    @Test
    fun slowLink() {
        val r = fixture(CableResultReply.serializer(), "cable-test-link.json").result
        shot("cable-link", ThemeMode.Light) { cableResult(r, null, canDeep = true, onDeep = {}, onRouter = {}) }
    }

    @Test
    fun deepAndSfp() {
        val deep = fixture(CableResultReply.serializer(), "cable-check.json").result
        shot("cable-deep") { cableResult(deep, null, canDeep = false, onDeep = null, onRouter = {}) }
    }

    @Test
    fun sfp() {
        val r = fixture(CableResultReply.serializer(), "cable-test-sfp.json").result
        shot("cable-sfp") {
            item { CableRunning(deep = true, port = "ether2") }
            cableResult(r, null, canDeep = true, onDeep = {}, onRouter = {})
        }
    }
}
