package com.madixnexus.desktop.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.data.ActionResult
import com.madixnexus.desktop.data.KeyLabel
import com.madixnexus.desktop.data.ModuleSettings
import com.madixnexus.desktop.data.SettingField
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.screens.subs.ErrLine
import com.madixnexus.desktop.ui.theme.Theme

// ---------------------------------------------------------------------
// إعدادات يصفها الخادم: حقول مسطّحة (الكروت، المشتركون، Hot Spot)
// أو أقسام لكل منها حقوله (الانقطاعات)
// ---------------------------------------------------------------------

private val ModuleTitles = mapOf("cards" to "إعدادات الكروت", "subscribers" to "إعدادات المشتركين", "hotspot" to "إعدادات Hot Spot")

class SettingsFormModel : ViewModel() {
    var ready = false
    val values = mutableStateMapOf<String, String>()
}

@Composable
fun ModuleSettingsScreen(module: String) {
    val app = LocalApp.current
    SettingsFormScreen("module-settings:$module", ModuleTitles[module] ?: "الإعدادات", { app.repo.moduleSettings(module) }) { app.repo.moduleSettingsSave(module, it) }
}

@Composable
fun OutageSettingsScreen() {
    val app = LocalApp.current
    SettingsFormScreen("outage-settings", "إعدادات الانقطاعات", { app.repo.outageSettings() }) { app.repo.outageSettingsSave(it) }
}

/** شاشة إعدادات: تحمّل الحقول من الخادم وتحفظها كلها معاً (كل تبديل يُرسل 1 أو 0) */
@Composable
private fun SettingsFormScreen(key: String, fallbackTitle: String, load: suspend () -> ModuleSettings, save: suspend (Map<String, Any?>) -> ActionResult) {
    val c = Theme.c
    val run = rememberRunner()
    val vm: SettingsFormModel = viewModel(key = key) { SettingsFormModel() }
    val (state, loader) = rememberLoader(key) { load() }
    val loadState by state
    val data = loadState.data

    LaunchedEffect(data) {
        val d = data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        d.all.forEach { vm.values[it.name] = it.value }
    }

    Screen(
        data?.title?.ifBlank { null } ?: fallbackTitle,
        refreshing = loadState.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (data != null) ({
            ActionBar {
                Button("حفظ", {
                    val body = settingsBody(data.all, vm.values)
                    run.run(key = "save", onDone = { vm.ready = false; loader.refresh(silent = true) }) { save(body) }
                }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"))
            }
        }) else null,
    ) {
        loaded(loadState, { loader.refresh() }, skeleton = 3, skeletonHeight = 160.dp) { d ->
            d.badge?.takeIf { it.text.isNotBlank() }?.let { b ->
                item(key = "badge") {
                    Row { Tag(b.text, if (b.on) c.success else c.textFaint, icon = if (b.on) Lucide.CircleCheck else Lucide.CircleX) }
                }
            }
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
            if (d.sections.isNotEmpty()) {
                d.sections.forEach { s ->
                    item(key = "section:${s.key}") {
                        Panel(sectionIcon(s.icon), s.title) {
                            SettingFields(s.fields, vm.values, { k, v -> vm.values[k] = v }, run::err)
                        }
                    }
                }
            } else {
                val values = d.fields.filter { it.type != "bool" }
                val toggles = d.fields.filter { it.type == "bool" }
                if (values.isNotEmpty()) item(key = "values") {
                    Panel(Lucide.SlidersHorizontal, "القيم") { SettingFields(values, vm.values, { k, v -> vm.values[k] = v }, run::err) }
                }
                if (toggles.isNotEmpty()) item(key = "toggles") {
                    Panel(Lucide.ToggleLeft, "الخيارات") { SettingFields(toggles, vm.values, { k, v -> vm.values[k] = v }, run::err) }
                }
            }
        }
    }
}

/** أيقونة القسم من اسمها في الخادم */
internal fun sectionIcon(name: String): ImageVector = when (name) {
    "settings" -> Lucide.Settings
    "shield" -> Lucide.Shield
    "refresh-cw" -> Lucide.RefreshCw
    "bell" -> Lucide.Bell
    "archive" -> Lucide.Archive
    "database" -> Lucide.Database
    "unplug" -> Lucide.Unplug
    "hand-coins" -> Lucide.HandCoins
    else -> Lucide.SlidersHorizontal
}

/** القيم كما يرسلها نموذج الموقع: كل الحقول، والأرقام بلا مسافات */
internal fun settingsBody(fields: List<SettingField>, values: Map<String, String>): Map<String, Any?> =
    fields.associate { f -> f.name to (values[f.name] ?: f.value).let { if (f.type == "int" || f.type == "decimal") it.trim() else it } }

/**
 * حقول الإعدادات بترتيب الخادم. الحقل التابع لتبديل (when) يظهر تحته بخط جانبي حين يكون التبديل مفعّلاً،
 * ويبقى يُرسل عند الحفظ بقيمته.
 */
@Composable
internal fun SettingFields(fields: List<SettingField>, values: Map<String, String>, onChange: (String, String) -> Unit, error: (String) -> String?) {
    val c = Theme.c
    Column {
        fields.forEachIndexed { i, f ->
            val parent = f.showWhen
            AnimatedVisibility(parent == null || values[parent] == "1", enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(Modifier.padding(top = if (i == 0) 0.dp else 12.dp)) {
                    if (parent == null) {
                        SettingItem(f, values[f.name] ?: f.value, { onChange(f.name, it) }, error(f.name))
                    } else {
                        Row(Modifier.height(IntrinsicSize.Min)) {
                            Box(Modifier.width(2.dp).fillMaxHeight().clip(RoundedCornerShape(1.dp)).background(c.primary.copy(alpha = 0.35f)))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) { SettingItem(f, values[f.name] ?: f.value, { onChange(f.name, it) }, error(f.name)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingItem(f: SettingField, value: String, onChange: (String) -> Unit, error: String?) {
    if (f.type == "bool") {
        ToggleRow(f.label, value == "1", { onChange(if (it) "1" else "0") })
        error?.let { ErrLine(it) }
    } else {
        SettingInput(f, value, onChange, error)
    }
}

/** حقل واحد حسب نوعه: رقم صحيح أو عشري بحدوده، اختيار، أو نص بطوله الأقصى */
@Composable
internal fun SettingInput(f: SettingField, value: String, onChange: (String) -> Unit, error: String?) {
    val c = Theme.c
    val suffix: (@Composable () -> Unit)? = if (f.suffix.isNotBlank()) ({ Text(f.suffix, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(horizontal = 6.dp)) }) else null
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
            value, { v -> onChange(latin(v).filter { it in '0'..'9' }.take(digits(f.max))) }, f.label,
            keyboard = KeyboardType.Number, ltr = true, error = error, trailing = suffix,
        )
        "decimal" -> Field(
            value, { v -> onChange(decimal(v, digits(f.max))) }, f.label,
            keyboard = KeyboardType.Decimal, ltr = true, error = error, trailing = suffix,
        )
        else -> Field(value, { onChange(it.take(f.max ?: 64)) }, f.label, ltr = f.ltr, error = error, trailing = suffix)
    }
}

/** عدد خانات الجزء الصحيح المسموح بها لحدّ أعلى */
private fun digits(max: Int?): Int = (max?.toString()?.length ?: 6).coerceIn(1, 9)

/** الأرقام العربية والفاصلة العربية إلى صيغة الخادم */
private fun latin(raw: String): String = raw.map { ch ->
    when (ch) {
        in '٠'..'٩' -> '0' + (ch - '٠')
        in '۰'..'۹' -> '0' + (ch - '۰')
        '٫', ',' -> '.'
        else -> ch
    }
}.joinToString("")

/** رقم عشري: أرقام وفاصلة واحدة ورقمان بعدها على الأكثر */
private fun decimal(raw: String, digits: Int): String {
    val clean = latin(raw).filter { it in '0'..'9' || it == '.' }
    val dot = clean.indexOf('.')
    if (dot < 0) return clean.take(digits)
    val whole = clean.substring(0, dot).take(digits)
    val frac = clean.substring(dot + 1).replace(".", "").take(2)
    return "$whole.$frac"
}
