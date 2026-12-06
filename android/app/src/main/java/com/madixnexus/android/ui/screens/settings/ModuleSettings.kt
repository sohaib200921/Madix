package com.madixnexus.android.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.SettingField
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// إعدادات قسم (الكروت، المشتركون، Hot Spot): حقول يصفها الخادم
// ---------------------------------------------------------------------

private val ModuleTitles = mapOf("cards" to "إعدادات الكروت", "subscribers" to "إعدادات المشتركين", "hotspot" to "إعدادات Hot Spot")

class ModuleSettingsModel : ViewModel() {
    var ready = false
    val values = mutableStateMapOf<String, String>()
}

@Composable
fun ModuleSettingsScreen(module: String) {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val vm: ModuleSettingsModel = viewModel(key = "module-settings:$module")
    val (state, loader) = rememberLoader("module-settings:$module") { app.repo.moduleSettings(module) }
    val load by state
    val data = load.data

    LaunchedEffect(data) {
        val d = data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        d.fields.forEach { vm.values[it.name] = it.value }
    }

    fun save() {
        val fields = data?.fields ?: return
        val body = fields.associate { f -> f.name to (vm.values[f.name] ?: f.value).let { if (f.type == "int") it.trim() else it } }
        run.run(key = "save", onDone = { loader.refresh(silent = true) }) { app.repo.moduleSettingsSave(module, body) }
    }

    Screen(
        data?.title?.ifBlank { null } ?: ModuleTitles[module] ?: "الإعدادات",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (data != null) ({
            ActionBar { Button("حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save")) }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 160.dp) { d ->
            d.notice?.takeIf { it.text.isNotBlank() }?.let { n ->
                item(key = "notice") {
                    val tint = if (n.level == "warning") c.warning else c.info
                    Glass(Modifier.fillMaxWidth(), tint = tint) {
                        Row {
                            Icon(if (n.level == "warning") Lucide.TriangleAlert else Lucide.Info, null, tint = tint, modifier = Modifier.padding(top = 2.dp, end = 10.dp))
                            Text(n.text, style = Theme.t.body, color = c.text)
                        }
                    }
                }
            }
            val values = d.fields.filter { it.type != "bool" }
            val toggles = d.fields.filter { it.type == "bool" }
            if (values.isNotEmpty()) item(key = "values") {
                Panel(Lucide.SlidersHorizontal, "القيم") {
                    values.forEachIndexed { i, f ->
                        if (i > 0) Spacer(Modifier.height(12.dp))
                        SettingInput(f, vm.values[f.name] ?: f.value, { vm.values[f.name] = it }, run.err(f.name))
                    }
                }
            }
            if (toggles.isNotEmpty()) item(key = "toggles") {
                Panel(Lucide.ToggleLeft, "الخيارات") {
                    toggles.forEachIndexed { i, f ->
                        if (i > 0) Spacer(Modifier.height(10.dp))
                        ToggleRow(f.label, (vm.values[f.name] ?: f.value) == "1", { vm.values[f.name] = if (it) "1" else "0" })
                        run.err(f.name)?.let { ErrLine(it) }
                    }
                }
            }
        }
    }
}

/** حقل واحد حسب نوعه: رقم بحدوده، اختيار، أو نص */
@Composable
private fun SettingInput(f: SettingField, value: String, onChange: (String) -> Unit, error: String?) {
    val c = Theme.c
    when (f.type) {
        "select" -> {
            val selected = f.choices.firstOrNull { it.key == value }
            if (f.choices.size <= 3 && f.choices.all { it.label.length <= 24 }) {
                Column {
                    ChoiceRow(f.label, f.choices, selected, KeyLabel::label, { onChange(it.key) })
                    error?.let { ErrLine(it) }
                }
            } else {
                Picker(f.label, f.choices, selected, KeyLabel::label, { onChange(it.key) }, error = error)
            }
        }
        "int" -> Field(
            value, { v -> onChange(v.filter { it.isDigit() }.take(6)) }, f.label,
            keyboard = KeyboardType.Number, ltr = true, error = error,
            trailing = if (f.suffix.isNotBlank()) ({ Text(f.suffix, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(horizontal = 6.dp)) }) else null,
        )
        else -> Field(value, { onChange(it.take(64)) }, f.label, ltr = f.ltr, error = error)
    }
}
