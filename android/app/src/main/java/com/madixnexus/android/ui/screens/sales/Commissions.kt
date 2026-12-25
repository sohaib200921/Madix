package com.madixnexus.android.ui.screens.sales

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.amountInput
import com.madixnexus.android.core.dots
import com.madixnexus.android.core.latin
import com.madixnexus.android.data.CommissionRow
import com.madixnexus.android.data.CommissionsBoard
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.GlassBox
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileRows
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.DistributorR
import com.madixnexus.android.ui.rememberParamLoader
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import java.time.YearMonth

// ---------------------------------------------------------------------
// العمولات والأهداف: ترتيب الموزعين في الشهر، وبلوغ الهدف، والعمولة وتسويتها، كما في الموقع.
// ---------------------------------------------------------------------

/** الشهر الذي قبل أو بعد شهر بصيغة yyyy-MM */
private fun shift(month: String, by: Long): String =
    runCatching { YearMonth.parse(month).plusMonths(by).toString() }.getOrDefault(month)

@Composable
fun CommissionsScreen(initial: String?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val manage = s.can("distributors.manage")
    val pay = s.can("distributors.payments")
    val loader = rememberParamLoader("commissions", mapOf("month" to initial.orEmpty())) { p ->
        app.repo.commissions(p.s("month").ifBlank { null })
    }
    val load by loader.state.collectAsState()
    RefreshOnReturn { loader.refresh(silent = true) }
    var settings by remember { mutableStateOf(false) }
    var settling by remember { mutableStateOf<CommissionRow?>(null) }
    var undoing by remember { mutableStateOf<CommissionRow?>(null) }
    val d = load.data

    fun done() {
        app.changed()
        loader.refresh(silent = true)
    }

    fun go(month: String) = loader.set("month", if (d != null && month >= d.current) "" else month)

    Screen(
        "العمولات والأهداف", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (manage && d != null) RoundIcon(Lucide.SlidersHorizontal, { settings = true }, label = "العمولة والهدف")
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 140.dp) { b ->
            item(key = "month") { MonthPager(b, onPrev = { go(shift(b.month, -1)) }, onNext = { go(shift(b.month, 1)) }) }
            item(key = "stats") { BoardStats(b, currency) }
            item(key = "board") {
                BoardPanel(
                    b, currency, pay,
                    busy = { run.busy?.endsWith(":$it") == true },
                    onOpen = { nav.navigate(DistributorR(it.id)) },
                    onSettle = { settling = it },
                    onUndo = { undoing = it },
                )
            }
        }
    }

    if (settings && d != null) {
        SettingsSheet(d, currency, saving = run.isBusy("save"), err = run::err, onDismiss = { settings = false }) { body ->
            run.run("save", onDone = { settings = false; done() }) { app.repo.commissionsSave(body + ("month" to if (d.month == d.current) "" else d.month)) }
        }
    }
    settling?.let { r ->
        Confirm(
            "تسوية عمولة هذا الشهر وخصمها مما على الموزع؟", message = dots(Fmt.iso(r.name), Fmt.money(r.earned, currency)),
            confirm = "تسوية", icon = Lucide.HandCoins, onDismiss = { settling = null },
        ) {
            settling = null
            val month = d?.month ?: return@Confirm
            run.run("settle:${r.id}", onDone = { done() }) { app.repo.commissionSettle(r.id, month) }
        }
    }
    undoing?.let { r ->
        Confirm(
            "إلغاء تسوية عمولة هذا الشهر؟", message = "${Fmt.iso(r.name)}\nيعود المبلغ إلى ما على الموزع.",
            confirm = "إلغاء التسوية", danger = true, icon = Lucide.Undo2, onDismiss = { undoing = null },
        ) {
            undoing = null
            val month = d?.month ?: return@Confirm
            run.run("undo:${r.id}", onDone = { done() }) { app.repo.commissionUnsettle(r.id, month) }
        }
    }
}

/** الشهر المعروض مع السابق والتالي (لا شهر بعد الحالي) */
@Composable
private fun MonthPager(b: CommissionsBoard, onPrev: () -> Unit, onNext: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        GlassBox(shape = ChipShape) {
            Row(Modifier.padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Lucide.ChevronRight, onPrev, label = "الشهر السابق", size = 40.dp)
                Text(
                    Fmt.month(b.month), style = Theme.t.bodyStrong, color = Theme.c.text,
                    textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 150.dp).padding(horizontal = 8.dp), maxLines = 1,
                )
                val next = b.month < b.current
                Box(Modifier.alpha(if (next) 1f else 0.35f)) {
                    RoundIcon(Lucide.ChevronLeft, { if (next) onNext() }, label = "الشهر التالي", size = 40.dp)
                }
            }
        }
    }
}

@Composable
private fun BoardStats(b: CommissionsBoard, currency: String) {
    val c = Theme.c
    val sum = b.summary
    val best = sum.best
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        { m -> StatTile(Lucide.Crown, "أفضل موزع", best?.name ?: "—", c.warning, m, name = best != null, foot = if (best != null) "${Fmt.int(best.cards)} كرت" else "لا مبيعات") },
        { m -> StatTile(Lucide.Ticket, "كروت الموزعين", Fmt.int(sum.cards), c.info, m) },
        { m -> StatTile(Lucide.BadgeCheck, "حققوا الهدف", if (sum.withTarget > 0) Fmt.ltr("${sum.hit} / ${sum.withTarget}") else "—", c.success, m) },
        { m ->
            StatTile(
                Lucide.HandCoins, "العمولات", Fmt.money(sum.earned, currency), c.violet, m,
                foot = if (sum.unsettled > 0 && b.ended) "غير مسوّاة ${Fmt.money(sum.unsettled, currency)}" else null,
            )
        },
    )
    val columns = if (pageWiderThan(760.dp)) 4 else 2
    TileRows(tiles, columns)
}

private val BoardCols = listOf("الموزع" to 1.7f, "الكروت" to 0.6f, "المبيعات" to 0.9f, "الهدف" to 1.6f, "العمولة" to 1.0f)

@Composable
private fun BoardPanel(
    b: CommissionsBoard,
    currency: String,
    pay: Boolean,
    busy: (Long) -> Boolean,
    onOpen: (CommissionRow) -> Unit,
    onSettle: (CommissionRow) -> Unit,
    onUndo: (CommissionRow) -> Unit,
) {
    val c = Theme.c
    Panel(Lucide.BadgePercent, "ترتيب الموزعين", trailing = { Tag(Fmt.int(b.items.size), c.textDim) }) {
        if (b.items.isEmpty()) {
            EmptyState(Lucide.Store, "لا يوجد موزعون")
            return@Panel
        }
        val wide = pageWiderThan(900.dp)
        val canSettle = { r: CommissionRow -> pay && b.ended && r.settled == null && r.earned > 0 }
        // عمود الإجراءات: «تسوية» أو «مسوّاة» مع زر إلغائها
        val tools = when {
            b.items.any { it.settled != null } -> 150.dp
            b.items.any(canSettle) -> 104.dp
            else -> 0.dp
        }
        if (wide) {
            Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("#", style = Theme.t.caption, color = c.textFaint, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                BoardCols.forEach { (label, w) -> Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(w), maxLines = 1) }
                if (tools > 0.dp) Spacer(Modifier.width(tools))
            }
        }
        b.items.forEachIndexed { i, r ->
            if (i > 0) Hairline()
            if (wide) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 11.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.width(34.dp), contentAlignment = Alignment.Center) { Rank(r.rank) }
                    Who(r, Modifier.weight(BoardCols[0].second), onOpen)
                    Text(Fmt.int(r.cards), style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(BoardCols[1].second), maxLines = 1)
                    Text(Fmt.money(r.total, currency), style = Theme.t.body, color = c.text, modifier = Modifier.weight(BoardCols[2].second), maxLines = 1)
                    Goal(r, Modifier.weight(BoardCols[3].second))
                    Earned(r, currency, Modifier.weight(BoardCols[4].second))
                    if (tools > 0.dp) Tools(r, canSettle(r), pay, busy(r.id), Modifier.width(tools), onSettle, onUndo)
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Rank(r.rank)
                        Spacer(Modifier.width(10.dp))
                        Who(r, Modifier.weight(1f), onOpen)
                        Spacer(Modifier.width(8.dp))
                        Earned(r, currency, Modifier.widthIn(max = 160.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("الكروت", style = Theme.t.caption, color = c.textFaint)
                            Text(Fmt.int(r.cards), style = Theme.t.bodyStrong, color = c.text)
                        }
                        Column {
                            Text("المبيعات", style = Theme.t.caption, color = c.textFaint)
                            Text(Fmt.money(r.total, currency), style = Theme.t.body, color = c.text, maxLines = 1)
                        }
                        Goal(r, Modifier.weight(1f))
                    }
                    if (r.settled != null || canSettle(r)) {
                        Spacer(Modifier.height(8.dp))
                        Tools(r, canSettle(r), pay, busy(r.id), Modifier.fillMaxWidth(), onSettle, onUndo)
                    }
                }
            }
        }
    }
}

/** المرتبة: وسام للثلاثة الأوائل ورقم لمن بعدهم */
@Composable
private fun Rank(rank: Int?) {
    val c = Theme.c
    // ذهب وفضة وبرونز: معدن يلمع من أعلاه، ورقمه كحلي في الوضعين
    val medal = when (rank) {
        1 -> listOf(Color(0xFFFFE9A8), Color(0xFFE2A928))
        2 -> listOf(Color(0xFFF6F9FC), Color(0xFFA9B8CA))
        3 -> listOf(Color(0xFFF7D2B0), Color(0xFFCB8650))
        else -> null
    }
    if (medal != null) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(Brush.linearGradient(medal)).border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(Fmt.int(rank ?: 0), style = Theme.t.label.copy(fontWeight = FontWeight.Bold), color = Color(0xFF071D40)) }
    } else {
        Text(rank?.let { Fmt.int(it) } ?: "—", style = Theme.t.body, color = c.textFaint, textAlign = TextAlign.Center, modifier = Modifier.width(28.dp))
    }
}

@Composable
private fun Who(r: CommissionRow, modifier: Modifier, onOpen: (CommissionRow) -> Unit) {
    val c = Theme.c
    Column(modifier) {
        Text(
            r.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onOpen(r) },
        )
        val sub = listOfNotNull("موقوف".takeIf { !r.active }, "بلا عمولة".takeIf { r.off })
        if (sub.isNotEmpty()) Text(sub.dots(), style = Theme.t.caption, color = c.textDim, maxLines = 1)
    }
}

@Composable
private fun Goal(r: CommissionRow, modifier: Modifier) {
    val c = Theme.c
    if (r.target <= 0) {
        Text("—", style = Theme.t.body, color = c.textFaint, modifier = modifier)
        return
    }
    val p = (r.progress ?: 0.0).coerceIn(0.0, 100.0)
    val tone = when {
        r.hit -> c.success
        p >= 70 -> c.warning
        else -> c.primary
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(Fmt.ltr("${Fmt.int(r.cards)} / ${Fmt.int(r.target)}"), style = Theme.t.caption, color = c.textDim, maxLines = 1)
            if (r.hit) Tag("بلغ الهدف", c.success, icon = Lucide.Check)
        }
        Meter((p / 100).toFloat(), Modifier.fillMaxWidth(), color = tone, height = 5.dp)
    }
}

@Composable
private fun Earned(r: CommissionRow, currency: String, modifier: Modifier) {
    val c = Theme.c
    val s = r.settled
    val (amount, bonus) = when {
        s != null -> s.amount to s.bonus
        r.earned > 0 -> r.earned to r.bonus
        else -> null to 0.0
    }
    Column(modifier) {
        if (amount == null) {
            Text("—", style = Theme.t.body, color = c.textFaint)
            return@Column
        }
        Text(Fmt.money(amount, currency), style = Theme.t.bodyStrong, color = c.text, maxLines = 1)
        if (bonus > 0) Text("منها مكافأة ${Fmt.money(bonus, currency)}", style = Theme.t.caption, color = c.textDim, maxLines = 1)
    }
}

@Composable
private fun Tools(
    r: CommissionRow,
    canSettle: Boolean,
    pay: Boolean,
    busy: Boolean,
    modifier: Modifier,
    onSettle: (CommissionRow) -> Unit,
    onUndo: (CommissionRow) -> Unit,
) {
    val c = Theme.c
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
        val s = r.settled
        when {
            s != null -> {
                Tag("مسوّاة", c.violet, icon = Lucide.CircleCheck)
                if (pay) RoundIcon(Lucide.Undo2, { if (!busy) onUndo(r) }, label = "إلغاء التسوية", size = 32.dp)
            }
            canSettle -> Button("تسوية", { onSettle(r) }, icon = Lucide.HandCoins, tone = Tone.Neutral, loading = busy, height = 34.dp)
        }
    }
}

/** العمولة عن كل كرت لكل باقة، والهدف الشهري، ومكافأة بلوغه */
@Composable
private fun SettingsSheet(
    b: CommissionsBoard,
    currency: String,
    saving: Boolean,
    err: (String) -> String?,
    onDismiss: () -> Unit,
    onSave: (Map<String, Any?>) -> Unit,
) {
    val c = Theme.c
    var target by remember { mutableStateOf(b.target?.takeIf { it > 0 }?.toString().orEmpty()) }
    var bonus by remember { mutableStateOf(b.bonus?.takeIf { it > 0 }?.let { Fmt.plain(it) }.orEmpty()) }
    val rates = remember { mutableStateMapOf<Long, String>().apply { b.categories.forEach { put(it.id, it.commission?.takeIf { v -> v > 0 }?.let { v -> Fmt.plain(v) }.orEmpty()) } } }
    var local by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    fun save() {
        val bad = mutableMapOf<String, String>()
        val t = Fmt.toDouble(target)
        if (target.isNotBlank() && (t == null || t < 0 || t % 1.0 != 0.0 || t > 1_000_000)) bad["target"] = "اكتب عدد كروت صحيحاً للهدف."
        val g = Fmt.toDouble(bonus)
        if (bonus.isNotBlank() && (g == null || g < 0 || g > 9_999_999)) bad["bonus"] = "اكتب مبلغاً صحيحاً للمكافأة."
        val clean = rates.mapValues { (_, v) -> if (v.isBlank()) "" else Fmt.toDouble(v)?.takeIf { it in 0.0..99_999.0 }?.let { Fmt.plain(it) } }
        if (clean.values.any { it == null }) bad["rate"] = "اكتب عمولة صحيحة لكل باقة (رقم من صفر فأكثر)."
        local = bad
        if (bad.isNotEmpty()) return
        onSave(
            mapOf(
                "target" to (t?.toLong()?.toString() ?: ""),
                "bonus" to (g?.let { Fmt.plain(it) } ?: ""),
                "rate" to clean.mapKeys { it.key.toString() },
            ),
        )
    }

    fun error(k: String) = local[k] ?: err(k)

    Sheet("العمولة والهدف", onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(
                target, { target = it.latin().filter(Char::isDigit).take(7); local = local - "target" }, "هدف الشهر لكل موزع (كروت)", Modifier.weight(1f),
                icon = Lucide.Target, keyboard = KeyboardType.Number, ltr = true, error = error("target"), placeholder = "0",
            )
            Field(
                bonus, { bonus = amountInput(it); local = local - "bonus" }, "مكافأة بلوغ الهدف", Modifier.weight(1f),
                icon = Lucide.Gift, keyboard = KeyboardType.Decimal, ltr = true, error = error("bonus"), placeholder = "0",
                trailing = { Text(currency, style = Theme.t.label, color = c.textDim) },
            )
        }
        Spacer(Modifier.height(16.dp))
        Text("العمولة عن كل كرت", style = Theme.t.label, color = c.textDim)
        Spacer(Modifier.height(8.dp))
        if (b.categories.isEmpty()) {
            Text("لا توجد باقات", style = Theme.t.body, color = c.textFaint)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            b.categories.forEach { cat ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surfaceHigh).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(hex(cat.color)))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(cat.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(Fmt.money(cat.price, currency), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                    }
                    Field(
                        rates[cat.id].orEmpty(), { rates[cat.id] = amountInput(it); local = local - "rate" }, "", Modifier.width(136.dp),
                        keyboard = KeyboardType.Decimal, ltr = true, placeholder = "0",
                        trailing = { Text(currency, style = Theme.t.label, color = c.textDim) },
                    )
                }
            }
        }
        error("rate")?.let { Text(it, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(top = 6.dp)) }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Check, loading = saving)
            Button("إلغاء", onDismiss, Modifier.weight(1f), tone = Tone.Neutral)
        }
    }
}
