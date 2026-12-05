package com.madixnexus.android.ui.screens.ops

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Share
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.data.Expense
import com.madixnexus.android.data.ExpensesPage
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.Partner
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.DayHeader
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.dayHeads
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

/** أيقونة فئة المصروف ولونها كما في الموقع */
private fun categoryIcon(key: String): ImageVector = when (key) {
    "fuel" -> Lucide.Fuel
    "batteries" -> Lucide.BatteryCharging
    "rent" -> Lucide.RadioTower
    "provider" -> Lucide.Globe
    "salaries" -> Lucide.Users
    "equipment" -> Lucide.HardDrive
    "maintenance" -> Lucide.Wrench
    "transport" -> Lucide.Truck
    else -> Lucide.Ellipsis
}

private fun categoryColor(p: Palette, key: String): Color = when (key) {
    "fuel", "maintenance" -> p.warning
    "batteries" -> p.success
    "rent" -> p.violet
    "provider", "equipment" -> p.info
    "salaries" -> p.primary
    else -> p.textDim
}

/** نسبة بلا أصفار زائدة: 25 أو 12.5 */
private fun pct(v: Double): String = Fmt.plain(v)

/** المصاريف والأرباح: شهر بشهر، مع الدخل وصافي الربح وتوزيعه على الشركاء */
@Composable
fun ExpensesScreen() {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    val notice = LocalNotice.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val pager = rememberPager("expenses", mapOf("month" to "")) { page, f ->
        val r = app.repo.expenses(f.s("month").ifBlank { null }, page, f.s("category"), f.s("q"))
        PageResult(r.items, r.hasMore, r.total, if (page == 1) r else null)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val meta = st.extra as? ExpensesPage
    val month = meta?.month ?: YearMonth.now().toString()
    val category = f.s("category")
    val filtering = category.isNotBlank() || f.s("q").isNotBlank()
    val heads = remember(st.items) { dayHeads(st.items, { it.id }) { it.spentOn } }
    var editing by remember { mutableStateOf<Expense?>(null) }
    var partner by remember { mutableStateOf<Partner?>(null) }
    var picking by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    RefreshOnReturn { pager.refresh(silent = true) }

    fun export(csv: Boolean) {
        exporting = false
        if (downloading) return
        downloading = true
        scope.launch {
            try {
                val d = app.repo.download("expenses/export", mapOf("month" to month, "category" to category, "q" to f.s("q"), "format" to if (csv) "csv" else null))
                Share.file(context, d.name, d.bytes, d.mime)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                notice.error(e.friendly())
            } finally {
                downloading = false
            }
        }
    }

    Screen(
        "المصاريف والأرباح",
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
        actions = {
            RoundIcon(Lucide.Download, { exporting = true }, tint = if (downloading) c.textFaint else c.text)
            if (meta?.can?.manage == true) RoundIcon(Lucide.Plus, { editing = Expense(category = "", spentOn = LocalDate.now().toString()) }, tint = c.primary)
        },
        spacing = 0.dp,
    ) {
        item(key = "month") {
            MonthBar(month, meta?.prevMonth, meta?.nextMonth, Modifier.padding(bottom = 12.dp), onPick = { picking = true }) { pager.filter("month", it) }
        }
        meta?.let { m ->
            item(key = "hero") { Ledger(m, currency, Modifier.padding(bottom = 12.dp)) }
            if (m.byCategory.isNotEmpty()) {
                item(key = "cats-title") { SectionTitle("حسب الفئة") }
                item(key = "cats") {
                    Categories(m, category, currency, Modifier.padding(bottom = 12.dp)) { k -> pager.filter("category", if (category == k) "" else k) }
                }
            }
            if (m.profit != null) {
                item(key = "partners-title") {
                    val used = m.partners.sumOf { it.share }
                    SectionTitle("حصص الشركاء") {
                        if (m.can.partners && used < 100) RoundIcon(Lucide.Plus, { partner = Partner() }, tint = c.primary, size = 34.dp)
                    }
                }
                item(key = "partners") { Partners(m, currency, Modifier.padding(bottom = 12.dp)) { p -> if (m.can.partners) partner = p } }
            }
        }
        item(key = "list-title") {
            SectionTitle("المصاريف") {
                if (filtering && meta != null) Tag(Fmt.money(meta.filtered, currency), c.danger)
            }
        }
        item(key = "search") {
            Column(Modifier.padding(bottom = 10.dp)) {
                SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) })
                if (category.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    val label = meta?.categories?.firstOrNull { it.key == category }?.label ?: category
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(categoryColor(c, category).copy(alpha = 0.14f))
                            .pressable { pager.filter("category", "") }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(categoryIcon(category), null, tint = categoryColor(c, category), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(label, style = Theme.t.label, color = categoryColor(c, category))
                        Spacer(Modifier.width(6.dp))
                        Icon(Lucide.X, null, tint = categoryColor(c, category), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        paged(st, pager::more, pager::retry, Lucide.Receipt, if (filtering) "لا توجد نتائج" else "لا توجد مصاريف في ${Fmt.month(month)}", key = { it.id }) { x ->
            Column {
                if (x.id in heads) DayHeader(x.spentOn, top = 4.dp)
                ExpenseItem(x, currency, Modifier.padding(bottom = 8.dp), onClick = if (meta?.can?.manage == true) ({ editing = x }) else null)
            }
        }
    }

    editing?.let { x ->
        ExpenseSheet(
            x, meta, currency, run.isBusy("save"), run.isBusy("delete"), run::err,
            onDismiss = { editing = null },
            onCopy = { editing = x.copy(id = 0, spentOn = LocalDate.now().toString()) },
            onDelete = {
                run.run("delete", onDone = { editing = null; pager.refresh() }) { app.repo.expenseDelete(x.id) }
            },
        ) { body, day ->
            run.run("save", onDone = {
                editing = null
                val target = day.take(7)
                if (target != month) pager.filter("month", target) else pager.refresh()
            }) { app.repo.expenseSave(body) }
        }
    }
    partner?.let { p ->
        val used = meta?.partners?.filter { it.id != p.id }?.sumOf { it.share } ?: 0.0
        PartnerSheet(
            p, (100 - used).coerceAtLeast(0.0), run.isBusy("partner"), run.isBusy("partner-delete"), run::err,
            onDismiss = { partner = null },
            onDelete = { run.run("partner-delete", onDone = { partner = null; pager.refresh() }) { app.repo.partnerDelete(p.id) } },
        ) { body -> run.run("partner", onDone = { partner = null; pager.refresh() }) { app.repo.partnerSave(body) } }
    }
    if (picking) MonthSheet(month, { picking = false }) { picking = false; pager.filter("month", it) }
    if (exporting) {
        Sheet("تصدير ${Fmt.month(month)}", { exporting = false }) {
            Button("Excel", { export(false) }, Modifier.fillMaxWidth(), icon = Lucide.FileSpreadsheet)
            Spacer(Modifier.height(10.dp))
            Button("CSV", { export(true) }, Modifier.fillMaxWidth(), icon = Lucide.FileText, tone = Tone.Neutral)
        }
    }
}

/** التنقل بين الشهور؛ الشهر الحالي هو الأخير */
@Composable
private fun MonthBar(month: String, prev: String?, next: String?, modifier: Modifier, onPick: () -> Unit, onGo: (String) -> Unit) {
    val c = Theme.c
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(Lucide.ChevronRight, { prev?.let(onGo) }, tint = if (prev != null) c.text else c.textFaint)
        Row(
            Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .pressable(haptic = false, onClick = onPick)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.CalendarDays, null, tint = c.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(Fmt.month(month), style = Theme.t.heading, color = c.text)
        }
        RoundIcon(Lucide.ChevronLeft, { next?.let(onGo) }, tint = if (next != null) c.text else c.textFaint)
    }
}

/** بطاقة الشهر: المصاريف ومقارنتها بالشهر السابق، والدخل وصافي الربح وهامشه */
@Composable
private fun Ledger(m: ExpensesPage, currency: String, modifier: Modifier) {
    val c = Theme.c
    val diff = if (m.prev > 0) (m.spent - m.prev) / m.prev * 100 else null
    val profit = m.profit
    Glass(modifier.fillMaxWidth(), tint = c.danger) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.Receipt, c.danger, size = 40.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("المصاريف", style = Theme.t.label, color = c.textDim)
                Text(if (m.count > 0) "${Fmt.int(m.count)} مصروف" else "لا مصاريف", style = Theme.t.caption, color = c.textFaint)
            }
            if (diff != null) {
                val up = diff > 0
                Tag((if (up) "+" else "") + "${diff.roundToInt()}%", if (up) c.danger else c.success, icon = if (up) Lucide.TrendingUp else Lucide.TrendingDown)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(Fmt.money(m.spent, currency), style = Theme.t.hero.copy(fontSize = Theme.t.hero.fontSize * 0.78f), color = c.text, maxLines = 1)
        if (profit != null) {
            Spacer(Modifier.height(14.dp))
            Balance(profit.income, m.spent)
            Spacer(Modifier.height(12.dp))
            Row {
                Column(Modifier.weight(1f)) {
                    Text("الدخل المحصّل", style = Theme.t.caption, color = c.textDim)
                    Text(Fmt.money(profit.income, currency), style = Theme.t.bodyStrong, color = c.success, maxLines = 1)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(if (profit.net >= 0) "صافي الربح" else "صافي الخسارة", style = Theme.t.caption, color = c.textDim)
                    Text(Fmt.money(abs(profit.net), currency), style = Theme.t.bodyStrong, color = if (profit.net >= 0) c.success else c.danger, maxLines = 1)
                    if (profit.income > 0) Text("هامش ${(profit.net / profit.income * 100).roundToInt()}%", style = Theme.t.caption, color = c.textFaint)
                }
            }
        }
    }
}

/** شريط الدخل: الجزء الأحمر ما ذهب للمصاريف، والأخضر ما بقي ربحاً */
@Composable
private fun Balance(income: Double, spent: Double) {
    val c = Theme.c
    val target = if (income <= 0) (if (spent > 0) 1f else 0f) else (spent / income).toFloat().coerceIn(0f, 1f)
    val part by animateFloatAsState(target, tween(900), label = "balance")
    Row(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.success.copy(alpha = if (income > 0) 0.85f else 0.15f))) {
        if (part > 0f) Box(Modifier.fillMaxHeight().weight(part.coerceAtLeast(0.001f)).background(c.danger))
        if (part < 1f) Spacer(Modifier.weight((1f - part).coerceAtLeast(0.001f)))
    }
}

/** الفئات بأشرطة نسبية؛ لمس الفئة يصفّي القائمة بها */
@Composable
private fun Categories(m: ExpensesPage, selected: String, currency: String, modifier: Modifier, onPick: (String) -> Unit) {
    val c = Theme.c
    val top = m.byCategory.maxOfOrNull { it.total }?.takeIf { it > 0 } ?: 1.0
    Glass(modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
        m.byCategory.forEachIndexed { i, cat ->
            val tint = categoryColor(c, cat.category)
            val on = selected == cat.category
            val share = if (m.spent > 0) cat.total / m.spent * 100 else 0.0
            Column(
                Modifier
                    .fillMaxWidth()
                    .alpha(if (selected.isBlank() || on) 1f else 0.5f)
                    .pressable(haptic = false) { onPick(cat.category) }
                    .padding(vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconOrb(categoryIcon(cat.category), tint, size = 32.dp, iconSize = 15.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(cat.label, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${Fmt.int(cat.count)} مصروف · ${share.roundToInt()}%", style = Theme.t.caption, color = c.textDim)
                    }
                    Text(Fmt.money(cat.total, currency), style = Theme.t.bodyStrong, color = c.text, maxLines = 1)
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(c.surfaceHigh)) {
                    Box(Modifier.fillMaxWidth((cat.total / top).toFloat().coerceIn(0.02f, 1f)).fillMaxHeight().clip(CircleShape).background(tint))
                }
            }
            if (i < m.byCategory.lastIndex) Hairline()
        }
    }
}

/** حصص الشركاء من صافي الشهر؛ الخسارة تظهر كمبلغ يتحمّله الشريك */
@Composable
private fun Partners(m: ExpensesPage, currency: String, modifier: Modifier, onEdit: (Partner) -> Unit) {
    val c = Theme.c
    val split = m.profit?.split
    Glass(modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
        if (m.partners.isEmpty()) {
            Text("لا يوجد شركاء", style = Theme.t.body, color = c.textDim, modifier = Modifier.padding(vertical = 12.dp))
        }
        m.partners.forEachIndexed { i, p ->
            val amount = split?.rows?.getOrNull(i)?.amount ?: 0.0
            ShareRow(pct(p.share) + "%", p.name, (if (amount < 0) "يتحمّل " else "") + Fmt.money(abs(amount), currency), if (amount < 0) c.danger else c.success, c.primary, onClick = if (m.can.partners) ({ onEdit(p) }) else null)
            if (i < m.partners.lastIndex || (split?.rest?.share ?: 0.0) > 0) Hairline()
        }
        val rest = split?.rest
        if (m.partners.isNotEmpty() && rest != null && rest.share > 0) {
            ShareRow(pct(rest.share) + "%", "غير موزّع", Fmt.money(abs(rest.amount), currency), c.textDim, c.textFaint, onClick = null)
        }
    }
}

@Composable
private fun ShareRow(share: String, name: String, amount: String, amountColor: Color, chip: Color, onClick: (() -> Unit)?) {
    val c = Theme.c
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(haptic = false, onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.widthIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(chip.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { Text(share, style = Theme.t.label, color = chip, maxLines = 1) }
        Spacer(Modifier.width(12.dp))
        Text(name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(amount, style = Theme.t.bodyStrong, color = amountColor, maxLines = 1)
    }
}

@Composable
private fun ExpenseItem(x: Expense, currency: String, modifier: Modifier, onClick: (() -> Unit)?) {
    val c = Theme.c
    val tint = categoryColor(c, x.category)
    Glass(modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(20.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(categoryIcon(x.category), tint, size = 40.dp, iconSize = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(x.description?.takeIf { it.isNotBlank() } ?: x.categoryLabel, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(x.categoryLabel.takeIf { !x.description.isNullOrBlank() }, x.site, x.by).joinToString(" · ").ifBlank { Fmt.date(x.spentOn) },
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(Fmt.money(x.amount, currency), style = Theme.t.bodyStrong, color = c.text, maxLines = 1)
        }
    }
}

/** تسجيل مصروف أو تعديله، مع التكرار بتاريخ اليوم والحذف */
@Composable
private fun ExpenseSheet(
    x: Expense,
    meta: ExpensesPage?,
    currency: String,
    saving: Boolean,
    deleting: Boolean,
    err: (String) -> String?,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onSave: (Map<String, Any?>, String) -> Unit,
) {
    val c = Theme.c
    val categories: List<KeyLabel> = meta?.categories.orEmpty()
    val sites: List<IdName> = meta?.sites.orEmpty()
    // مفتاح الحالة: تغيّر المصروف (أو نسخه) يعيد تعبئة الحقول
    val key = "${x.id}:${x.spentOn}:${x.amount}"
    var category by rememberSaveable(key) { mutableStateOf(x.category.ifBlank { categories.firstOrNull()?.key ?: "other" }) }
    var amount by rememberSaveable(key) { mutableStateOf(if (x.amount > 0) Fmt.plain(x.amount) else "") }
    var day by rememberSaveable(key) { mutableStateOf(x.spentOn ?: LocalDate.now().toString()) }
    var description by rememberSaveable(key) { mutableStateOf(x.description.orEmpty()) }
    var site by rememberSaveable(key) { mutableStateOf(x.siteId) }
    val editing = x.id > 0

    Sheet(if (editing) "تعديل المصروف" else "مصروف جديد", onDismiss) {
        Text("الفئة", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Grid(categories, columns = 3, spacing = 8) { cat, m ->
            val on = cat.key == category
            val tint = categoryColor(c, cat.key)
            Column(
                m
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (on) tint.copy(alpha = 0.16f) else c.surfaceHigh)
                    .border(if (on) 1.5.dp else 1.dp, if (on) tint.copy(alpha = 0.7f) else c.stroke, RoundedCornerShape(16.dp))
                    .pressable { category = cat.key }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(categoryIcon(cat.key), null, tint = if (on) tint else c.textDim, modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(5.dp))
                Text(cat.label, style = Theme.t.caption, color = if (on) tint else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        err("category")?.let { Text(it, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(top = 4.dp)) }
        Spacer(Modifier.height(14.dp))
        Field(
            amount, { amount = it }, "المبلغ", icon = Lucide.Banknote, keyboard = KeyboardType.Decimal, ltr = true, error = err("amount"),
            trailing = { Text(currency, style = Theme.t.label, color = c.textDim) },
        )
        Spacer(Modifier.height(12.dp))
        DateField(day, { day = it }, "التاريخ", error = err("spent_on"))
        Spacer(Modifier.height(12.dp))
        Field(description, { description = it.take(255) }, "البيان", icon = Lucide.FileText, error = err("description"))
        if (sites.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Picker("الموقع", sites, sites.firstOrNull { it.id == site }, IdName::name, { site = it.id }, icon = Lucide.RadioTower, allowNone = "بدون", onNone = { site = null })
        }
        Spacer(Modifier.height(18.dp))
        Button(
            "حفظ", {
                onSave(
                    mapOf(
                        "id" to x.id.takeIf { editing }, "category" to category, "amount" to amount.trim(), "spent_on" to day,
                        "description" to description.trim(), "site_id" to site,
                    ),
                    day,
                )
            },
            Modifier.fillMaxWidth(), icon = Lucide.Save, loading = saving, enabled = amount.isNotBlank() && day.isNotBlank(),
        )
        if (editing) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button("تكرار بتاريخ اليوم", onCopy, Modifier.weight(1f), icon = Lucide.Copy, tone = Tone.Neutral, height = 48.dp)
                Button("حذف", onDelete, Modifier.weight(1f), icon = Lucide.Trash2, tone = Tone.Danger, loading = deleting, height = 48.dp)
            }
        }
    }
}

@Composable
private fun PartnerSheet(
    p: Partner,
    available: Double,
    saving: Boolean,
    deleting: Boolean,
    err: (String) -> String?,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (Map<String, Any?>) -> Unit,
) {
    val c = Theme.c
    var name by rememberSaveable(p.id) { mutableStateOf(p.name) }
    var share by rememberSaveable(p.id) { mutableStateOf(if (p.share > 0) Fmt.plain(p.share) else "") }
    var phone by rememberSaveable(p.id) { mutableStateOf(p.phone.orEmpty()) }
    var notes by rememberSaveable(p.id) { mutableStateOf(p.notes.orEmpty()) }
    val editing = p.id > 0
    Sheet(if (editing) p.name else "شريك جديد", onDismiss) {
        Field(name, { name = it.take(120) }, "اسم الشريك", icon = Lucide.User, error = err("name"))
        Spacer(Modifier.height(12.dp))
        Field(
            share, { share = it }, "النسبة", icon = Lucide.Percent, keyboard = KeyboardType.Decimal, ltr = true, error = err("share"),
            trailing = { Text("من ${pct(available)}%", style = Theme.t.label, color = c.textDim) },
        )
        Spacer(Modifier.height(12.dp))
        Field(phone, { phone = it.take(30) }, "الهاتف", icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = err("phone"))
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, error = err("notes"))
        Spacer(Modifier.height(18.dp))
        Button(
            "حفظ", { onSave(mapOf("id" to p.id.takeIf { editing }, "name" to name.trim(), "share" to share.trim(), "phone" to phone.trim(), "notes" to notes.trim())) },
            Modifier.fillMaxWidth(), icon = Lucide.Save, loading = saving, enabled = name.isNotBlank() && share.isNotBlank(),
        )
        if (editing) {
            Spacer(Modifier.height(10.dp))
            Button("حذف الشريك", onDelete, Modifier.fillMaxWidth(), icon = Lucide.Trash2, tone = Tone.Danger, loading = deleting, height = 48.dp)
        }
    }
}

/** اختيار شهر: السنة ثم الشهر، حتى الشهر الحالي */
@Composable
private fun MonthSheet(month: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val c = Theme.c
    val now = YearMonth.now()
    val current = runCatching { YearMonth.parse(month) }.getOrDefault(now)
    var year by remember { mutableIntStateOf(current.year) }
    val years = (now.year - 6..now.year).toList()
    Sheet("الشهر", onDismiss) {
        Rail(years, { it == year }, { it.toString() }, { year = it }, small = true)
        Spacer(Modifier.height(14.dp))
        Grid((1..12).toList(), columns = 3, spacing = 8) { m, mod ->
            val ym = YearMonth.of(year, m)
            val enabled = !ym.isAfter(now)
            val on = ym == current
            Box(
                mod
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) c.primary.copy(alpha = 0.16f) else c.surfaceHigh)
                    .border(1.dp, if (on) c.primary.copy(alpha = 0.7f) else c.stroke, RoundedCornerShape(14.dp))
                    .alpha(if (enabled) 1f else 0.35f)
                    .pressable(enabled = enabled) { onPick(ym.toString()) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(Fmt.month(ym.toString()).substringBeforeLast(' '), style = Theme.t.label, color = if (on) c.primary else c.text, maxLines = 1)
            }
        }
    }
}
