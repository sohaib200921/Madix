package com.madixnexus.desktop.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.amountInput
import com.madixnexus.desktop.core.latin
import com.madixnexus.desktop.core.map.Spot
import com.madixnexus.desktop.data.ActionResult
import com.madixnexus.desktop.data.KeyLabel
import com.madixnexus.desktop.data.ModuleSettings
import com.madixnexus.desktop.data.SettingField
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.components.sideLine
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.SmsSettingsR
import com.madixnexus.desktop.ui.nav.TelegramR
import com.madixnexus.desktop.ui.notify.label
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.Panel
import com.madixnexus.desktop.ui.screens.subs.ErrLine
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.on
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first

// ---------------------------------------------------------------------
// إعدادات يصفها الخادم: حقول مسطّحة (الكروت، المشتركون، Hot Spot)
// أو أقسام لكل منها حقوله (الانقطاعات)
// ---------------------------------------------------------------------

private val ModuleTitles = mapOf("cards" to "إعدادات الكروت", "subscribers" to "إعدادات المشتركين", "hotspot" to "إعدادات Hot Spot")

class SettingsFormModel : ViewModel() {
    var ready = false
    val values = mutableStateMapOf<String, String>()

    fun fill(fields: List<SettingField>) {
        ready = true
        fields.forEach { values[it.name] = it.value }
    }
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
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val vm: SettingsFormModel = viewModel(key = key) { SettingsFormModel() }
    val (state, loader) = rememberLoader(key) { load() }
    val loadState by state
    val data = loadState.data

    LaunchedEffect(data) {
        val d = data ?: return@LaunchedEffect
        if (!vm.ready) vm.fill(d.all)
    }
    // العودة من ضبط البوت أو الرسائل: يختفي تنبيه القناة، وتبقى القيم المعدّلة كما هي
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        data?.title?.ifBlank { null } ?: fallbackTitle,
        refreshing = loadState.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (data != null) ({
            ActionBar {
                Button("حفظ", {
                    val body = settingsBody(data.all, vm.values, data.forms)
                    run.run(key = "save", onDone = { loader.refresh(silent = true) { vm.fill(it.all) } }) { save(body) }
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
                        Panel(sectionIcon(s.icon), s.title, trailing = s.badge?.let { b -> { Tag(b.text, if (b.on) c.success else c.textFaint) } }) {
                            SettingFields(s.fields, vm.values, { k, v -> vm.values[k] = v }, run::err)
                            s.test?.let { path ->
                                // الرسالة التجريبية تتبع تبديل القسم الأول، وتُرسل بالقيم الظاهرة قبل حفظها
                                val master = s.fields.firstOrNull { it.type == "bool" && it.showWhen == null }
                                AnimatedVisibility(master == null || vm.values[master.name] == "1", enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                    Button(
                                        "رسالة تجريبية", { run.run(key = "test:${s.key}") { app.repo.act(path, settingsBody(s.fields, vm.values)) } },
                                        Modifier.padding(top = 14.dp).fillMaxWidth(), icon = Lucide.Send, tone = Tone.Neutral, loading = run.isBusy("test:${s.key}"), height = 46.dp,
                                    )
                                }
                            }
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

/** القيم كما يرسلها نموذج الموقع: كل الحقول، والأرقام بلا مسافات، وأسماء النماذج الفرعية [forms] بقيمة 1 */
internal fun settingsBody(fields: List<SettingField>, values: Map<String, String>, forms: List<String> = emptyList()): Map<String, Any?> =
    fields.associate { f -> f.name to (values[f.name] ?: f.value).let { if (f.type == "int" || f.type == "decimal") it.trim() else it } } + forms.associateWith { "1" }

/** عدد التبديلات فوق الحقل، أو null إن كان أحدها مطفأً فلا يظهر (التبديل نفسه قد يتبع تبديلاً آخر) */
internal fun settingDepth(f: SettingField, fields: List<SettingField>, values: Map<String, String>): Int? {
    var depth = 0
    var at: SettingField? = f
    while (true) {
        val parent = at?.showWhen ?: return depth
        if (values[parent] != "1" || depth > fields.size) return null
        depth++
        at = fields.firstOrNull { it.name == parent }
    }
}

/** رقمان متتاليان بتسميتين قصيرتين ومن المستوى نفسه يتشاركان سطراً واحداً */
internal fun settingRows(fields: List<SettingField>): List<List<SettingField>> {
    fun short(f: SettingField) = (f.type == "int" || f.type == "decimal") && f.label.length <= 18 && f.warn == null
    val out = ArrayList<List<SettingField>>()
    var i = 0
    while (i < fields.size) {
        val a = fields[i]
        val b = fields.getOrNull(i + 1)
        if (b != null && short(a) && short(b) && a.showWhen == b.showWhen) { out += listOf(a, b); i += 2 } else { out += listOf(a); i++ }
    }
    return out
}

/**
 * حقول الإعدادات بترتيب الخادم. الحقل التابع لتبديل (when) يظهر تحته بخط جانبي حين يكون التبديل مفعّلاً،
 * ويبقى يُرسل عند الحفظ بقيمته.
 */
@Composable
internal fun SettingFields(fields: List<SettingField>, values: Map<String, String>, onChange: (String, String) -> Unit, error: (String) -> String?) {
    val c = Theme.c
    val rows = remember(fields) { settingRows(fields) }
    Column {
        // مستوى الصف الظاهر قبل هذا: خطه الجانبي يمتد إلى الذي يليه في المستوى نفسه
        var above = 0
        rows.forEachIndexed { i, row ->
            val depth = settingDepth(row.first(), fields, values)
            // عند الإخفاء يبقى الحقل بمكانه حتى تنتهي الحركة
            var last by remember(row.first().name) { mutableIntStateOf(depth ?: 0) }
            if (depth != null) SideEffect { last = depth }
            val before = above
            if (depth != null) above = depth
            AnimatedVisibility(depth != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val lines = depth ?: last
                val gap = if (i == 0) 0.dp else 12.dp
                val sides = (0 until lines).fold(Modifier as Modifier) { m, n -> m.sideLine(c.primary.copy(alpha = 0.3f), 2.dp, at = 14.dp * n, top = if (n < before) 0.dp else gap) }
                Row(sides.padding(start = 14.dp * lines)) {
                    row.forEachIndexed { n, f ->
                        if (n > 0) Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f).padding(top = gap)) { SettingItem(f, values[f.name] ?: f.value, { onChange(f.name, it) }, error(f.name)) }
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
    f.warn?.takeIf { it.isNotBlank() }?.let { ChannelWarn(it, f.open) }
}

/** قناة إرسال لم تُضبط بعد، ولمسها يفتح صفحة ضبطها */
@Composable
private fun ChannelWarn(text: String, open: String?) {
    val c = Theme.c
    val nav = LocalNav.current
    val route: Any? = when (open) {
        "telegram" -> TelegramR
        "sms" -> SmsSettingsR
        else -> null
    }
    Spacer(Modifier.height(8.dp))
    ActionChip(text, Lucide.TriangleAlert, { route?.let { nav.navigate(it) } }, tint = c.warning, enabled = route != null)
}

/** حقل واحد حسب نوعه: رقم صحيح أو عشري بحدوده، اختيار، أو نص بطوله الأقصى */
@Composable
internal fun SettingInput(f: SettingField, value: String, onChange: (String) -> Unit, error: String?) {
    val c = Theme.c
    val suffix: (@Composable () -> Unit)? = if (f.suffix.isNotBlank()) ({ Text(Fmt.unit(f.suffix), style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(horizontal = 6.dp)) }) else null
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
            value, { v -> onChange(v.latin().filter { it in '0'..'9' }.take(digits(f.max))) }, f.label,
            keyboard = KeyboardType.Number, ltr = true, error = error, trailing = suffix,
        )
        "decimal" -> Field(
            value, { v -> onChange(decimal(v, digits(f.max))) }, f.label,
            keyboard = KeyboardType.Decimal, ltr = true, error = error, trailing = suffix,
        )
        else -> Field(value, { onChange(it.take(f.max ?: 64)) }, f.label, ltr = f.ltr, error = error, trailing = suffix, placeholder = f.placeholder.ifBlank { null })
    }
}

/** عدد خانات الجزء الصحيح المسموح بها لحدّ أعلى */
private fun digits(max: Int?): Int = (max?.toString()?.length ?: 6).coerceIn(1, 9)

/** رقم عشري: أرقام وفاصلة واحدة ورقمان بعدها على الأكثر */
internal fun decimal(raw: String, digits: Int): String {
    val clean = amountInput(raw, 32)
    val dot = clean.indexOf('.')
    return if (dot < 0) clean.take(digits) else clean.take(dot).take(digits) + clean.drop(dot).take(3)
}
