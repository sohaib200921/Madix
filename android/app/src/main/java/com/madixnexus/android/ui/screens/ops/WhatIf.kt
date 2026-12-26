package com.madixnexus.android.ui.screens.ops

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.amountInput
import com.madixnexus.android.data.WhatIfData
import com.madixnexus.android.data.WhatIfInput
import com.madixnexus.android.data.WhatIfPriceRow
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.Params
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Segmented
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.TileRows
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.ReportsR
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToLong

// ---------------------------------------------------------------------
// حاسبة «لو»: سؤال واحد في كل مرة (سعر الكرت، برج جديد، مصروف شهري)، والجواب من أرقام الشبكة الحقيقية كما في الموقع.
// لا تحفظ شيئاً ولا تغيّر شيئاً.
// ---------------------------------------------------------------------

private val ScenarioIcons = mapOf("price" to Lucide.Tag, "tower" to Lucide.RadioTower, "cost" to Lucide.Receipt)

private val DefaultScenarios = listOf("price" to "سعر الكرت", "tower" to "برج جديد", "cost" to "مصروف شهري")

/** نسبة بلا كسور إن كانت قريبة من عدد صحيح: 12% أو 12.5% */
private fun pct(x: Double): String {
    val whole = abs(x - Math.round(x)) < 0.05
    return Fmt.ltr((if (whole) Fmt.int(Math.round(x)) else Fmt.one(x)) + "%")
}

/** مبلغ بإشارته، والأقل من نصف قرش صفر */
private fun signed(x: Double, currency: String): String = Fmt.signedMoney(if (abs(x) < 0.005) 0.0 else x, currency)

private fun tone(c: Palette, x: Double): Color = when {
    x >= 0.005 -> c.success
    x <= -0.005 -> c.danger
    else -> c.info
}

private fun count(x: Double): String = Fmt.int(x.roundToLong())

@Composable
fun WhatIfScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val loader = rememberParamLoader("whatif", mapOf("q" to "price", "period" to 90)) { p -> app.repo.whatIf(p) }
    val load by loader.state.collectAsState()
    val params by loader.params.collectAsState()
    val d = load.data
    val want = params.s("q").ifBlank { "price" }
    val period = (params["period"] as? Int) ?: d?.period ?: 90
    // المدخلات المحلية: تُملأ من الخادم عند كل سؤال جديد (مثل متوسط دخل البرج)
    var form by remember(d?.q) { mutableStateOf(d?.input ?: WhatIfInput()) }
    var local by remember(want) { mutableStateOf<Map<String, String>>(emptyMap()) }
    // حقول عُدّلت بعد آخر حساب: يختفي خطؤها القادم من الخادم حتى الحساب التالي
    var edited by remember(want) { mutableStateOf<Set<String>>(emptySet()) }
    // آخر حساب طلبه المستخدم، فتغيير الفترة يعيده بالأرقام الجديدة
    var ran by remember(want) { mutableStateOf(want == "price") }

    fun edit(key: String, f: (WhatIfInput) -> WhatIfInput) {
        form = f(form)
        local = local - key
        edited = edited + key
    }

    fun query(q: String, p: Int, f: WhatIfInput): Params = when (q) {
        "price" -> mapOf("q" to q, "period" to p, "category" to f.category.takeIf { it > 0 }, "dir" to f.dir, "sdir" to f.sdir, "amount" to f.amount.trim(), "change" to f.change.trim())
        "tower" -> mapOf("q" to q, "period" to p, "setup" to f.setup.trim(), "monthly" to f.monthly.trim(), "income" to f.income.trim())
        else -> mapOf("q" to q, "period" to p, "kind" to f.kind, "monthly" to f.monthly.trim(), "setup" to f.setup.trim())
    }

    fun calc() {
        val required = when (want) {
            "price" -> listOf("amount" to form.amount)
            "tower" -> listOf("setup" to form.setup, "income" to form.income)
            else -> listOf("monthly" to form.monthly)
        }
        val missing = required.filter { it.second.isBlank() }.associate { it.first to "مطلوب" }
        local = missing
        if (missing.isNotEmpty()) return
        ran = true
        edited = emptySet()
        loader.replace(query(want, period, form))
    }

    fun pickPeriod(p: Int) {
        edited = emptySet()
        if (ran) loader.replace(query(want, p, form)) else loader.replace(mapOf("q" to want, "period" to p))
    }

    Screen(
        "حاسبة «لو»", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (s.can("reports.view", "reports.financial", "inventory.view")) {
                RoundIcon(Lucide.TrendingUp, { nav.navigate(ReportsR) }, label = "صافي الربح")
            }
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 160.dp) { data ->
            val scenarios = data.scenarios.map { it.key to it.label }.ifEmpty { DefaultScenarios }
            item(key = "tabs") {
                IconTabs(scenarios.map { (k, l) -> Triple(k, l, ScenarioIcons[k] ?: Lucide.Calculator) }, want) {
                    loader.replace(mapOf("q" to it, "period" to period))
                }
            }
            if (data.q != want) {
                // عند الفشل يكفي الشريط فوقها، وفيه زر الإعادة
                if (load.error == null) item(key = "wait") { Skeleton(Modifier.fillMaxWidth(), height = 260.dp) }
                return@loaded
            }
            item(key = "form") {
                val errors = data.errors.takeIf { ran }.orEmpty().filterKeys { it !in edited } + local
                AskPanel(data, want, period, form, errors, currency, busy = load.refreshing, ::edit, ::pickPeriod, ::calc)
            }
            if (!data.base.enough) {
                item(key = "empty") {
                    Panel(Lucide.ChartColumn, "النتيجة") { EmptyState(Lucide.ChartColumn, "ما في بيانات كافية لسا") }
                }
                return@loaded
            }
            item(key = "base") { BasePanel(data, currency) }
            val result = data.result
            if (result != null && data.errors.isEmpty()) {
                item(key = "result") { ResultPanel(data, currency) }
                if (data.q == "price") item(key = "rows") { RowsPanel(result.rows, result.before, result.after, currency) }
            }
        }
    }
}

@Composable
private fun AskPanel(
    d: WhatIfData,
    q: String,
    period: Int,
    form: WhatIfInput,
    errors: Map<String, String>,
    currency: String,
    busy: Boolean,
    onEdit: (String, (WhatIfInput) -> WhatIfInput) -> Unit,
    onPeriod: (Int) -> Unit,
    onCalc: () -> Unit,
) {
    val c = Theme.c
    val wide = pageWiderThan(760.dp)
    val money: @Composable () -> Unit = { Text(currency, style = Theme.t.label, color = c.textDim) }
    Panel(ScenarioIcons[q] ?: Lucide.Calculator, d.scenarios.firstOrNull { it.key == q }?.label ?: "حاسبة «لو»") {
        val periodPicker: @Composable (Modifier) -> Unit = { m ->
            Picker(
                "الأرقام من", d.periods, d.periods.firstOrNull { it.key == period }, { it.label }, { onPeriod(it.key) }, m,
                icon = Lucide.Calendar,
            )
        }
        when (q) {
            "price" -> {
                Pair2(wide, { m -> periodPicker(m) }) { m ->
                    Picker(
                        "الباقة", d.base.cards, d.base.cards.firstOrNull { it.id == form.category }, { it.name },
                        { cat -> onEdit("category") { f -> f.copy(category = cat.id) } }, m,
                        icon = Lucide.Ticket, allowNone = "كل الباقات", onNone = { onEdit("category") { f -> f.copy(category = 0) } },
                    )
                }
                Spacer(Modifier.height(14.dp))
                Pair2(wide, { m ->
                    Chooser(
                        "سعر الكرت", listOf("up" to "رفع السعر", "down" to "تخفيض السعر"), form.dir, { v -> onEdit("amount") { f -> f.copy(dir = v) } }, m,
                    ) { fm ->
                        Field(
                            form.amount, { v -> onEdit("amount") { f -> f.copy(amount = amountInput(v)) } }, "", fm,
                            keyboard = KeyboardType.Decimal, ltr = true, error = errors["amount"], trailing = money, placeholder = "0",
                        )
                    }
                }) { m ->
                    Chooser(
                        "المبيعات المتوقعة بعد التغيير", listOf("down" to "تنقص", "up" to "تزيد"), form.sdir, { v -> onEdit("change") { f -> f.copy(sdir = v) } }, m,
                    ) { fm ->
                        Field(
                            form.change, { v -> onEdit("change") { f -> f.copy(change = amountInput(v)) } }, "", fm,
                            keyboard = KeyboardType.Decimal, ltr = true, error = errors["change"], placeholder = "0",
                            trailing = { Text("%", style = Theme.t.label, color = c.textDim) },
                        )
                    }
                }
            }
            "tower" -> {
                Pair2(wide, { m -> periodPicker(m) }) { m ->
                    Field(
                        form.setup, { v -> onEdit("setup") { f -> f.copy(setup = amountInput(v)) } }, "كلفة البرج", m,
                        icon = Lucide.RadioTower, keyboard = KeyboardType.Decimal, ltr = true, error = errors["setup"], trailing = money,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Pair2(wide, { m ->
                    Field(
                        form.monthly, { v -> onEdit("monthly") { f -> f.copy(monthly = amountInput(v)) } }, "مصروفه الشهري", m,
                        icon = Lucide.Receipt, keyboard = KeyboardType.Decimal, ltr = true, error = errors["monthly"], trailing = money,
                    )
                }) { m ->
                    Column(m) {
                        Field(
                            form.income, { v -> onEdit("income") { f -> f.copy(income = amountInput(v)) } }, "دخله الشهري المتوقع",
                            icon = Lucide.Banknote, keyboard = KeyboardType.Decimal, ltr = true, error = errors["income"], trailing = money,
                        )
                        if (d.base.towers > 0) {
                            Text(
                                "متوسط دخل البرج عندك ${Fmt.money(d.base.towerIncome, currency)}",
                                style = Theme.t.caption, color = c.textFaint, modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                            )
                        }
                    }
                }
            }
            else -> {
                Pair2(wide, { m -> periodPicker(m) }) { m ->
                    Chooser(
                        "المصروف الشهري", listOf("add" to "زيادة", "save" to "توفير"), form.kind, { v -> onEdit("monthly") { f -> f.copy(kind = v) } }, m,
                    ) { fm ->
                        Field(
                            form.monthly, { v -> onEdit("monthly") { f -> f.copy(monthly = amountInput(v)) } }, "", fm,
                            keyboard = KeyboardType.Decimal, ltr = true, error = errors["monthly"], trailing = money,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Pair2(wide, { m ->
                    Field(
                        form.setup, { v -> onEdit("setup") { f -> f.copy(setup = amountInput(v)) } }, "كلفة مرة واحدة", m,
                        icon = Lucide.Wallet, keyboard = KeyboardType.Decimal, ltr = true, error = errors["setup"], trailing = money,
                    )
                }) { m -> Spacer(m) }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button("احسب", onCalc, if (wide) Modifier.width(180.dp) else Modifier.fillMaxWidth(), icon = Lucide.ChartLine, loading = busy, height = 48.dp)
        }
    }
}

/** حقلان متجاوران في الشاشة العريضة، وتحت بعض في الضيقة */
@Composable
private fun Pair2(wide: Boolean, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    }
}

/** تسمية، ثم اختيار من اثنين بجانب الحقل (رفع أو تخفيض، تنقص أو تزيد، زيادة أو توفير) */
@Composable
private fun Chooser(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier,
    field: @Composable (Modifier) -> Unit,
) {
    val c = Theme.c
    Column(modifier) {
        Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            Segmented(
                options.map { it.second }, options.indexOfFirst { it.first == selected }.coerceAtLeast(0),
                { onSelect(options[it].first) }, Modifier.weight(1.4f).height(54.dp),
            )
            field(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Tiles(tiles: List<@Composable (Modifier) -> Unit>) {
    val columns = when {
        pageWiderThan(980.dp) -> minOf(tiles.size, 5)
        pageWiderThan(640.dp) -> if (tiles.size == 4) 2 else minOf(tiles.size, 3)
        else -> 2
    }
    TileRows(tiles, columns)
}

@Composable
private fun BasePanel(d: WhatIfData, currency: String) {
    val c = Theme.c
    val b = d.base
    Panel(
        Lucide.Wallet, "الشهر الحالي بالمتوسط",
        trailing = {
            if (b.from != null && b.to != null) {
                Text(Fmt.ltr("${Fmt.date(b.from)} — ${Fmt.date(b.to)}"), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
            }
        },
    ) {
        Tiles(
            listOf(
                { m -> StatTile(Lucide.Banknote, "الدخل الشهري", Fmt.money(b.collected, currency), c.success, m) },
                { m ->
                    StatTile(
                        Lucide.Receipt, "المصاريف الشهرية", Fmt.money(b.spent, currency), c.warning, m,
                        foot = if (b.billsN > 0) "منها فواتير دورية ${Fmt.money(b.bills, currency)}" else null,
                    )
                },
                { m -> StatTile(trend(b.profit), "الربح الشهري الآن", Fmt.money(b.profit, currency), tone(c, b.profit), m) },
            ),
        )
    }
}

private fun trend(v: Double) = if (v < 0) Lucide.TrendingDown else Lucide.TrendingUp

@Composable
private fun ResultPanel(d: WhatIfData, currency: String) {
    val c = Theme.c
    val r = d.result ?: return
    val profit = d.base.profit
    val delta = r.delta
    val after = Math.round((profit + delta) * 100) / 100.0
    val setup = r.setup ?: 0.0
    val tiles = buildList<@Composable (Modifier) -> Unit> {
        add { m -> StatTile(trend(after), "الربح الشهري المتوقع", Fmt.money(after, currency), tone(c, after), m) }
        add { m ->
            StatTile(
                trend(delta), "الفرق بالشهر", signed(delta, currency), tone(c, delta), m,
                foot = if (abs(profit) >= 0.01 && abs(delta) >= 0.01) pct(delta / abs(profit) * 100) else null,
            )
        }
        add { m ->
            StatTile(
                Lucide.Calendar, "الفرق بالسنة", signed(delta * 12, currency), tone(c, delta), m,
                foot = if (setup > 0) "بعد الكلفة ${signed(delta * 12 - setup, currency)}" else null,
            )
        }
        if (setup > 0) {
            val back = r.payback
            add { m ->
                if (back != null) {
                    val whole = abs(back - Math.round(back)) < 0.05
                    val month = YearMonth.from(Fmt.today()).plusMonths(ceil(back).toLong()).toString()
                    StatTile(
                        Lucide.Hourglass, "استرداد الكلفة بالأشهر", Fmt.ltr(if (whole) Fmt.int(Math.round(back)) else Fmt.one(back)), c.info, m,
                        foot = "تقريباً في ${Fmt.ltr(month)}",
                    )
                } else {
                    StatTile(Lucide.Hourglass, "استرداد الكلفة بالأشهر", "ما بتسترد الكلفة", c.danger, m)
                }
            }
        }
        if (d.q == "price") {
            val be = r.breakeven
            val label = if (d.input.dir == "up") "أقصى نقص بالمبيعات بدون خسارة" else "زيادة المبيعات اللازمة للتعويض"
            add { m -> StatTile(Lucide.Scale, label, if (be != null) pct(abs(be)) else "ما بتتعوّض", c.violet, m) }
        }
    }
    Panel(Lucide.Sparkles, "النتيجة") { Tiles(tiles) }
}

private val RowCols = listOf("الباقة" to 1.5f, "السعر الآن" to 1f, "السعر الجديد" to 1f, "الكروت بالشهر" to 1f, "الكروت المتوقعة" to 1f, "الدخل بالشهر" to 1.1f, "الدخل المتوقع" to 1.1f)

@Composable
private fun RowsPanel(all: List<WhatIfPriceRow>, before: Double?, after: Double?, currency: String) {
    val c = Theme.c
    val rows = all.filter { it.qty > 0 }
    val commission = rows.any { it.commission > 0 }
    Panel(
        Lucide.Tag, "الباقات",
        trailing = { if (commission) Text("الدخل بعد عمولة الموزعين", style = Theme.t.caption, color = c.textFaint, maxLines = 1) },
    ) {
        if (rows.isEmpty()) {
            EmptyState(Lucide.Ticket, "ما في مبيعات كروت بهالفترة")
            return@Panel
        }
        val cells: (WhatIfPriceRow) -> List<String> = { r ->
            listOf(
                Fmt.money(r.price, currency), Fmt.money(r.newPrice, currency), count(r.qty), count(r.newQty),
                Fmt.money(r.net, currency), Fmt.money(r.newNet, currency),
            )
        }
        val total = if (rows.size > 1) {
            listOf(
                "", "", count(rows.sumOf { it.qty }), count(rows.sumOf { it.newQty }),
                Fmt.money(before ?: rows.sumOf { it.net }, currency), Fmt.money(after ?: rows.sumOf { it.newNet }, currency),
            )
        } else {
            null
        }
        if (pageWiderThan(900.dp)) {
            Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RowCols.forEach { (label, w) -> Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(w), maxLines = 1) }
            }
            rows.forEachIndexed { i, r ->
                if (i > 0) Hairline()
                TableLine(r.name, cells(r), bold = false)
            }
            if (total != null) {
                Hairline()
                TableLine("الإجمالي", total, bold = true)
            }
        } else {
            rows.forEachIndexed { i, r ->
                if (i > 0) Hairline()
                RowCard(r.name, cells(r))
            }
            if (total != null) {
                Hairline()
                RowCard("الإجمالي", total)
            }
        }
    }
}

@Composable
private fun TableLine(name: String, values: List<String>, bold: Boolean) {
    val c = Theme.c
    val style = if (bold) Theme.t.bodyStrong else Theme.t.body
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(name, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(RowCols[0].second), maxLines = 1, overflow = TextOverflow.Ellipsis)
        values.forEachIndexed { i, v ->
            Text(v, style = style, color = if (i % 2 == 1) c.text else c.textDim, modifier = Modifier.weight(RowCols[i + 1].second), maxLines = 1)
        }
    }
}

/** الباقة على الهاتف: كل رقم الآن وبجانبه المتوقع */
@Composable
private fun RowCard(name: String, values: List<String>) {
    val c = Theme.c
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(name, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1.1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("الآن", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(1f))
            Text("المتوقع", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(1f))
        }
        listOf("السعر", "الكروت بالشهر", "الدخل بالشهر").forEachIndexed { i, label ->
            val now = values[i * 2]
            val then = values[i * 2 + 1]
            if (now.isEmpty() && then.isEmpty()) return@forEachIndexed
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(label, style = Theme.t.caption, color = c.textDim, modifier = Modifier.weight(1.1f), maxLines = 1)
                Text(now, style = Theme.t.body, color = c.textDim, modifier = Modifier.weight(1f), maxLines = 1)
                Text(then, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 1)
            }
        }
    }
}
