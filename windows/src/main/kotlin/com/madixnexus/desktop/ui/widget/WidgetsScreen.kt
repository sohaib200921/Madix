package com.madixnexus.desktop.ui.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SettingRow
import com.madixnexus.desktop.ui.components.Switch
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.launch

/** بطاقات الشاشة الرئيسية كما ستظهر، بأرقام الشبكة الآن، وإضافتها بضغطة */
@Composable
fun WidgetsScreen() {
    val app = LocalApp.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val state by app.widgets.state.collectAsState()
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { app.scope.launch { app.widgets.refresh() } }
    // نافذة الإضافة تعود إلى هنا: يُعاد عدّ ما وُضع
    RefreshOnReturn { round++ }
    val counts = remember(round) { WidgetKind.entries.associateWith { app.widgets.count(it) } }

    Screen("بطاقات الشاشة الرئيسية") {
        item(key = "network") {
            Card(WidgetKind.Network, state, s.widgetClear, 184.dp, counts.getValue(WidgetKind.Network), Modifier.widthIn(max = 520.dp).fillMaxWidth())
        }
        item(key = "small") {
            Row(Modifier.widthIn(max = 520.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(WidgetKind.Sales, state, s.widgetClear, 172.dp, counts.getValue(WidgetKind.Sales), Modifier.weight(1f))
                Card(WidgetKind.Devices, state, s.widgetClear, 172.dp, counts.getValue(WidgetKind.Devices), Modifier.weight(1f))
            }
        }
        if (!app.widgets.addable) item(key = "manual") { Banner(Lucide.LayoutGrid, "تُضاف من شاشة الهاتف الرئيسية نفسها.", c.info) }
        item(key = "clear") {
            Glass(padding = PaddingValues(0.dp)) {
                SettingRow(
                    Lucide.Blend, "خلفية شفافة", tint = c.info, inset = 14.dp,
                    trailing = { Switch(s.widgetClear, { on -> app.scope.launch { app.session.setWidgetClear(on) } }) },
                )
            }
        }
    }
}

@Composable
private fun Card(kind: WidgetKind, state: WidgetState, clear: Boolean, height: Dp, count: Int, modifier: Modifier) {
    val app = LocalApp.current
    val context = LocalContext.current
    val c = Theme.c
    val design = Theme.design
    val painter = remember(design, c, clear) { WidgetPainter(context, design, c, clear) }
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height).semantics { contentDescription = kind.title }) { painter.run { paint(kind, state) } }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(kind.title, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
            if (count > 0) {
                Spacer(Modifier.width(8.dp))
                Tag("مضافة", c.success, icon = Lucide.Check)
            }
        }
        if (app.widgets.addable) {
            Spacer(Modifier.height(10.dp))
            Button("إضافة", { app.widgets.add(kind) }, Modifier.fillMaxWidth(), icon = Lucide.Plus, tone = if (count > 0) Tone.Neutral else Tone.Brand, height = 46.dp)
        }
        Spacer(Modifier.height(8.dp))
    }
}
