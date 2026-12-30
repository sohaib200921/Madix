package com.madixnexus.desktop.ui.widget

import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Segmented
import com.madixnexus.desktop.ui.components.SettingRow
import com.madixnexus.desktop.ui.components.Switch
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.paint
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.launch

/** بطاقات سطح المكتب كما ستظهر، بأرقام الشبكة الآن: إضافتها بضغطة، ومقاسها، وبقاؤها فوق النوافذ */
@Composable
fun WidgetsScreen() {
    val app = LocalApp.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val state by app.widgets.state.collectAsState()
    val placed by app.widgets.placed.collectAsState()
    LaunchedEffect(Unit) { app.scope.launch { app.widgets.refresh() } }

    Screen("بطاقات سطح المكتب") {
        WidgetKind.entries.forEach { kind ->
            item(key = kind.name) { Card(kind, state, s.widgetClear, placed.firstOrNull { it.kind == kind }) }
        }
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

/** البطاقة بمقاسها الحقيقي، وبجانبها ما يخصها */
@Composable
private fun Card(kind: WidgetKind, state: WidgetState, clear: Boolean, placed: Placed?) {
    val app = LocalApp.current
    val c = Theme.c
    val design = Theme.design
    val painter = remember(design, c, clear) { WidgetPainter(design, c, clear) }
    // قبل إضافتها يُختار مقاسها هنا، وبعدها يتغير على سطح المكتب معها
    var wide by rememberSaveable { mutableStateOf(false) }
    val large = placed?.large ?: wide
    val size = sizeOf(kind, large)
    val shown = @Composable {
        Box(Modifier.width(sizeOf(WidgetKind.Network, true).width), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(size).semantics { contentDescription = spoken(kind, state) }) { painter.run { paint(kind, state) } }
        }
    }
    val controls = @Composable { modifier: Modifier ->
        Column(modifier) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(kind.title, style = Theme.t.title, color = c.text, modifier = Modifier.weight(1f, fill = false))
                if (placed != null) {
                    Spacer(Modifier.width(10.dp))
                    Tag("مضافة", c.success, icon = Lucide.Check)
                }
            }
            Spacer(Modifier.height(14.dp))
            Segmented(listOf("عادية", "كبيرة"), if (large) 1 else 0, { i ->
                val v = i == 1
                wide = v
                if (placed != null) app.widgets.change(kind) { it.copy(large = v) }
            })
            if (placed != null) SettingRow(
                Lucide.Pin, "فوق النوافذ", tint = c.accent,
                trailing = { Switch(placed.top, { v -> app.widgets.change(kind) { it.copy(top = v) } }) },
            )
            Spacer(Modifier.height(14.dp))
            if (placed == null) Button("إضافة إلى سطح المكتب", { app.widgets.add(kind, wide) }, Modifier.fillMaxWidth(), icon = Lucide.Plus)
            else Button("إزالة", { app.widgets.remove(kind) }, Modifier.fillMaxWidth(), icon = Lucide.X, tone = Tone.Neutral)
        }
    }
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= sizeOf(WidgetKind.Network, true).width + 282.dp) Row(verticalAlignment = Alignment.CenterVertically) {
                shown()
                Spacer(Modifier.width(22.dp))
                controls(Modifier.weight(1f))
            } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                shown()
                Spacer(Modifier.height(16.dp))
                controls(Modifier.fillMaxWidth())
            }
        }
    }
}
