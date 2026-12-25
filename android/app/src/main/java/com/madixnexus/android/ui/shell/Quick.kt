package com.madixnexus.android.ui.shell
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.AppIcon
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.Pane
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.FieldR
import com.madixnexus.android.ui.nav.GenerateR
import com.madixnexus.android.ui.nav.LookupR
import com.madixnexus.android.ui.nav.NewSaleR
import com.madixnexus.android.ui.nav.RoutersR
import com.madixnexus.android.ui.nav.SearchR
import com.madixnexus.android.ui.nav.SmartImportR
import com.madixnexus.android.ui.nav.SubscriberFormR
import com.madixnexus.android.ui.nav.TaskFormR
import com.madixnexus.android.ui.screens.more.Module
import com.madixnexus.android.ui.screens.more.ModuleGroup
import com.madixnexus.android.ui.screens.more.modulesFor
import com.madixnexus.android.ui.screens.ops.canField
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.over
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------
// اختصارات النواة: يختارها المستخدم ويرتبها من كل ما تسمح به صلاحياته، كاختصارات الموقع
// ---------------------------------------------------------------------

/** أكثر ما يُحمل على العجلة حول النواة */
internal const val QuickMax = 12

private val QuickDefaults = listOf("بيع", "فحص كرت", "توليد", "مشترك", "MikroTik")

/** كل ما يصلح اختصاراً: الإجراءات، ثم أقسام التطبيق عدا ما سبق ذكره بينها. الاسم مفتاح الاختصار فلا يتكرر */
internal fun quickCatalog(s: Session, c: Palette): List<ModuleGroup> {
    val actions = buildList {
        if (s.can("sales.create")) add(Module("بيع", Lucide.ShoppingCart, c.success, NewSaleR()))
        if (s.can("check.use", "cards.view")) add(Module("فحص كرت", Lucide.ScanLine, c.accent, LookupR()))
        if (s.can("cards.generate")) add(Module("توليد", Lucide.WandSparkles, c.violet, GenerateR()))
        if (s.can("subscribers.manage")) add(Module("مشترك", Lucide.UserPlus, c.primary, SubscriberFormR()))
        if (s.can("routers.view")) add(Module("MikroTik", Lucide.Router, c.warning, RoutersR()))
        if (canField(s)) add(Module("زيارة", Lucide.MapPinCheck, c.accent, FieldR))
        if (s.can("maintenance.manage") && s.has("maintenance")) add(Module("مهمة", Lucide.ClipboardPlus, c.warning, TaskFormR()))
        if (s.can("subscribers.manage") && s.has("smart_import")) add(Module("استيراد ذكي", Lucide.ClipboardPaste, c.violet, SmartImportR))
        add(Module("بحث", Lucide.Search, c.info, SearchR))
    }
    val taken = actions.map { it.route }
    val rest = modulesFor(s, c).map { g -> g.copy(items = g.items.filter { it.route !in taken }) }.filter { it.items.isNotEmpty() }
    return listOf(ModuleGroup("إجراءات", actions)) + rest
}

/** الاختصارات قبل أي تخصيص: كل الإجراءات، وأكثرها استعمالاً أولها */
internal fun quickDefaults(groups: List<ModuleGroup>): List<Module> = groups.first().items.sortedBy { it.label !in QuickDefaults }.take(QuickMax)

/** ما يظهر فوق النواة: اختيار المستخدم مما بقي متاحاً له، وإلا الافتراضية */
internal fun quickActions(s: Session, c: Palette): List<Module> {
    val groups = quickCatalog(s, c)
    val all = groups.flatMap { it.items }
    return s.quick.mapNotNull { name -> all.firstOrNull { it.label == name } }.take(QuickMax).ifEmpty { quickDefaults(groups) }
}

/** اختيار الاختصارات: ترتيبها بترتيب اختيارها، ورقم كل واحد عليه */
@Composable
internal fun QuickSheet(onDismiss: () -> Unit) {
    val app = LocalApp.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val scope = rememberCoroutineScope()
    val groups = remember(s.user, s.features, c) { quickCatalog(s, c) }
    val all = remember(groups) { groups.flatMap { it.items } }
    val defaults = remember(groups) { quickDefaults(groups).map { it.label } }
    var picked by rememberSaveable { mutableStateOf(quickActions(s, c).map { it.label }) }

    Sheet("تخصيص الاختصارات", onDismiss, scroll = false) {
        repeat(QuickMax / SlotsInRow) { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = if (row == QuickMax / SlotsInRow - 1) 14.dp else 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(SlotsInRow) { i ->
                    val m = picked.getOrNull(row * SlotsInRow + i)?.let { name -> all.firstOrNull { it.label == name } }
                    QuickSlot(m, Modifier.weight(1f)) { if (m != null) picked = picked - m.label }
                }
            }
        }
        Hairline()
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 10.dp)) {
            groups.forEach { g ->
                Text(g.title, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp))
                Grid(g.items, columns = 3, spacing = 6) { m, mod ->
                    val at = picked.indexOf(m.label)
                    QuickTile(m, at + 1, at >= 0 || picked.size < QuickMax, mod) { picked = if (at >= 0) picked - m.label else picked + m.label }
                }
            }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("حفظ", {
                scope.launch {
                    // الافتراضية تُحفظ فارغة، فتتبع صلاحيات المستخدم إن تغيّرت
                    app.session.setQuick(if (picked == defaults) emptyList() else picked)
                    onDismiss()
                }
            }, Modifier.weight(1f), icon = Lucide.Save, enabled = picked.isNotEmpty())
            Button("الافتراضي", { picked = defaults }, Modifier.weight(1f), icon = Lucide.RotateCcw, tone = Tone.Neutral, enabled = picked != defaults)
        }
    }
}

private const val SlotsInRow = 6

/** مكان على العجلة: اختصار يُزال بلمسه، أو فراغ */
@Composable
private fun QuickSlot(m: Module?, modifier: Modifier, onRemove: () -> Unit) {
    val c = Theme.c
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (m != null) {
            Box {
                AppIcon(m.icon, m.tint, 44.dp, CircleShape, "إزالة ${m.label}", onRemove)
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(18.dp).clip(CircleShape).background(c.raised).border(1.dp, c.strokeStrong, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Lucide.X, null, tint = c.textDim, modifier = Modifier.size(12.dp)) }
            }
        } else {
            Box(
                Modifier.size(44.dp).drawBehind {
                    drawCircle(c.strokeStrong, size.minDimension / 2 - 1.dp.toPx(), style = Stroke(1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))))
                },
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(m?.label.orEmpty(), style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** قسم في القائمة: [place] ترتيبه بين المختارة من 1، أو 0 */
@Composable
private fun QuickTile(m: Module, place: Int, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val on = place > 0
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .then(if (on) Modifier.glass(shape, Pane.Lit, tint = c.primary, shade = false) else Modifier)
            .clip(shape)
            .semantics { selected = on }
            .pressable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.45f)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            AppIcon(m.icon, m.tint, 44.dp)
            if (on) Text(
                Fmt.int(place), style = Theme.t.caption, color = over(c.primary), textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-6).dp).size(20.dp).clip(CircleShape).background(c.primary),
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(m.label, style = Theme.t.caption, color = c.text, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}
