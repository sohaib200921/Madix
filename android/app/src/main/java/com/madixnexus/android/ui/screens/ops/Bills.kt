package com.madixnexus.android.ui.screens.ops

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.amountInput
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.BillRow
import com.madixnexus.android.data.BillsList
import com.madixnexus.android.data.PickItem
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DateField
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Faded
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FieldPair
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.StatTile
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileRows
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.ExpensesR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.cards.Panel
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// الفواتير والعقود: الالتزامات الشهرية المتكررة، وتسجيل دفعها في المصاريف، وتذكير انتهاء العقود، كما في الموقع.
// ---------------------------------------------------------------------

/** عدد الأيام بالعربية كما في الموقع: يوم واحد، يومين، 5 أيام، 30 يوماً */
internal fun billDays(n: Int): String = when {
    n == 1 -> "يوم واحد"
    n == 2 -> "يومين"
    n in 3..10 -> "$n أيام"
    else -> "$n يوماً"
}

/** عدد الفواتير: فاتورة واحدة، فاتورتان، 5 فواتير، 12 فاتورةً */
internal fun billCount(n: Int): String = when {
    n == 1 -> "فاتورة واحدة"
    n == 2 -> "فاتورتان"
    n in 3..10 -> "$n فواتير"
    else -> "$n فاتورةً"
}

private fun remindLabel(d: Int): String = if (d == 0) "بلا تذكير" else "قبل ${billDays(d)}"

/** حالة الفاتورة هذا الشهر: النص واللون كما يحسبهما الموقع */
@Composable
private fun billState(b: BillRow): Pair<String, Color> {
    val c = Theme.c
    val days = b.status.days ?: 0
    return when (b.status.key) {
        "paused" -> "موقوفة" to c.textDim
        "ended" -> "انتهى العقد" to c.textDim
        "paid" -> "مدفوعة" to c.success
        "none" -> "لا دفعة هذا الشهر" to c.textDim
        "later" -> "تبدأ ${Fmt.date(b.status.firstDue)}" to c.textDim
        "overdue" -> "متأخرة ${billDays(-days)}" to c.danger
        "today" -> "تستحق اليوم" to c.warning
        "due" -> "تستحق بعد ${billDays(days)}" to if (days <= maxOf(1, b.remindDays)) c.warning else c.info
        else -> b.status.key to c.textDim
    }
}

private fun payable(b: BillRow) = b.status.key in setOf("due", "today", "overdue")

/** حالات يظهر معها تاريخ دفعة هذا الشهر */
private val Dated = setOf("due", "today", "overdue", "paid")

@Composable
fun BillsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val run = rememberRunner()
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val currency = s.network?.currency ?: "₪"
    val manage = s.can("expenses.manage")
    val (state, loader) = rememberLoader("bills") { app.repo.bills() }
    val load by state
    RefreshOnReturn { loader.refresh(silent = true) }
    var editing by remember { mutableStateOf<BillRow?>(null) }
    var paying by remember { mutableStateOf<BillRow?>(null) }
    var dropping by remember { mutableStateOf<BillRow?>(null) }

    fun done() {
        app.changed()
        loader.refresh(silent = true)
    }

    Screen(
        "الفواتير والعقود", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (s.can("expenses.view")) RoundIcon(Lucide.Receipt, { nav.navigate(ExpensesR) }, label = "المصاريف")
            if (manage) RoundIcon(Lucide.Plus, { editing = BillRow(id = 0, category = "rent", startsOn = Fmt.today().toString(), autoAdd = true) }, tint = c.primary, label = "فاتورة جديدة")
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 140.dp) { d ->
            item(key = "stats") { BillStats(d, currency) }
            item(key = "list") {
                BillsPanel(
                    d, currency, manage,
                    busy = { run.busy?.endsWith(":$it") == true },
                    onEdit = { editing = it },
                    onPay = { paying = it },
                    onToggle = { b -> run.run("toggle:${b.id}", onDone = { done() }) { app.repo.billToggle(b.id) } },
                    onDelete = { dropping = it },
                )
            }
        }
    }

    val d = load.data
    editing?.let { b ->
        if (d != null) {
            BillSheet(b, d, currency, saving = run.isBusy("save"), err = run::err, onDismiss = { editing = null }) { body ->
                run.run("save", onDone = { editing = null; done() }) { app.repo.billSave(body) }
            }
        }
    }
    paying?.let { b ->
        Confirm(
            "تسجيل دفع هذه الفاتورة في المصاريف بتاريخ اليوم؟", message = dots(Fmt.iso(b.name), Fmt.money(b.amount, currency)),
            confirm = "تسجيل الدفع", icon = Lucide.Check, onDismiss = { paying = null },
        ) {
            paying = null
            run.run("pay:${b.id}", onDone = { done() }) { app.repo.billPay(b.id) }
        }
    }
    dropping?.let { b ->
        Confirm("حذف هذه الفاتورة؟", message = "${Fmt.iso(b.name)}\nالمصاريف المسجّلة منها تبقى.", confirm = "حذف", danger = true, onDismiss = { dropping = null }) {
            dropping = null
            run.run("delete:${b.id}", onDone = { done() }) { app.repo.billDelete(b.id) }
        }
    }
}

@Composable
private fun BillStats(d: BillsList, currency: String) {
    val c = Theme.c
    val sum = d.summary
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        { m -> StatTile(Lucide.CalendarClock, "الالتزامات الشهرية", Fmt.money(sum.monthly, currency), c.primary, m, foot = if (d.items.isEmpty()) "لا فواتير" else billCount(d.items.size)) },
        { m -> StatTile(Lucide.Hourglass, "مستحقة هذا الشهر", Fmt.money(sum.dueAmount, currency), c.warning, m, foot = if (sum.dueCount == 0) "لا شيء مستحق" else billCount(sum.dueCount)) },
        { m -> StatTile(if (sum.overdue > 0) Lucide.CircleAlert else Lucide.CircleCheck, "متأخرة", Fmt.int(sum.overdue), if (sum.overdue > 0) c.danger else c.success, m) },
        { m -> StatTile(Lucide.FileCheck, "عقود تنتهي خلال 60 يوماً", Fmt.int(sum.expiring), c.violet, m) },
    )
    val columns = if (pageWiderThan(760.dp)) 4 else 2
    TileRows(tiles, columns)
}

private val BillCols = listOf("الاسم" to 1.6f, "الفئة" to 1.15f, "المبلغ" to 0.85f, "الدفع" to 1.2f, "هذا الشهر" to 1.15f, "العقد" to 0.95f)

@Composable
private fun BillsPanel(
    d: BillsList,
    currency: String,
    manage: Boolean,
    busy: (Long) -> Boolean,
    onEdit: (BillRow) -> Unit,
    onPay: (BillRow) -> Unit,
    onToggle: (BillRow) -> Unit,
    onDelete: (BillRow) -> Unit,
) {
    val c = Theme.c
    Panel(Lucide.CalendarClock, "الفواتير الدورية", trailing = { Tag(Fmt.int(d.items.size), c.textDim) }) {
        if (d.items.isEmpty()) {
            EmptyState(Lucide.CalendarClock, "لا توجد فواتير دورية")
            return@Panel
        }
        val labels = d.categories.associate { it.key to it.label }
        val wide = pageWiderThan(940.dp)
        // عمود الأدوات: يتسع لزر «تسجيل الدفع» حين توجد فاتورة مستحقة
        val tools = when {
            !manage -> 0.dp
            d.items.any(::payable) -> 268.dp
            else -> 118.dp
        }
        if (wide) {
            Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BillCols.forEach { (label, w) -> Text(label, style = Theme.t.caption, color = c.textFaint, modifier = Modifier.weight(w), maxLines = 1) }
                if (manage) Spacer(Modifier.width(tools))
            }
        }
        d.items.forEachIndexed { i, b ->
            if (i > 0) Hairline()
            val muted = Modifier.alpha(if (b.active) 1f else Faded)
            if (wide) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val cell = { k: Int -> Modifier.weight(BillCols[k].second).then(muted) }
                    BillName(b, cell(0))
                    Box(cell(1)) { CategoryTag(b.category, labels) }
                    Text(Fmt.money(b.amount, currency), style = Theme.t.bodyStrong, color = c.text, modifier = cell(2), maxLines = 1)
                    PayDay(b, cell(3))
                    MonthState(b, cell(4))
                    Contract(b, cell(5))
                    if (manage) {
                        BillTools(b, busy(b.id), Modifier.width(tools), onEdit, onPay, onToggle, onDelete)
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                    BillCard(b, currency, labels, muted)
                    if (manage) {
                        Spacer(Modifier.height(10.dp))
                        BillTools(b, busy(b.id), Modifier.fillMaxWidth(), onEdit, onPay, onToggle, onDelete)
                    }
                }
            }
        }
    }
}

/** الفاتورة على الهاتف: الاسم والمبلغ والحالة، ثم موعد الدفع والعقد جنباً إلى جنب */
@Composable
private fun BillCard(b: BillRow, currency: String, labels: Map<String, String>, modifier: Modifier) {
    val c = Theme.c
    val key = if (b.category in labels) b.category else "other"
    val (state, tone) = billState(b)
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(categoryIcon(key), categoryColor(c, key), dim = !b.active)
            Spacer(Modifier.width(12.dp))
            BillName(b, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(Fmt.money(b.amount, currency), style = Theme.t.bodyStrong, color = c.text, maxLines = 1)
                Spacer(Modifier.height(5.dp))
                Tag(state, tone)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceHigh).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text("الدفع", style = Theme.t.caption, color = c.textFaint)
                Text("يوم ${b.dueDay}", style = Theme.t.bodyStrong, color = c.text, maxLines = 1)
                if (b.status.due != null && b.status.key in Dated) Text(Fmt.date(b.status.due), style = Theme.t.caption, color = c.textDim, maxLines = 1)
            }
            Column(Modifier.weight(1f)) {
                Text("العقد", style = Theme.t.caption, color = c.textFaint)
                Contract(b, Modifier, strong = true)
            }
        }
        Text(
            "${labels[key] ?: "أخرى"} · ${if (b.autoAdd) "تُضاف تلقائياً" else "يدوياً"} · ${remindLabel(b.remindDays)}",
            style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(start = 2.dp, top = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BillName(b: BillRow, modifier: Modifier) {
    val c = Theme.c
    Column(modifier) {
        Text(b.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val sub = listOfNotNull(
            b.site?.takeIf { it.isNotBlank() },
            b.party?.takeIf { it.isNotBlank() },
            b.phone?.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) },
        )
        if (sub.isNotEmpty()) Text(sub.dots(), style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CategoryTag(key: String, labels: Map<String, String>) {
    val c = Theme.c
    val k = if (key in labels) key else "other"
    Tag(labels[k] ?: "أخرى", categoryColor(c, k), icon = categoryIcon(k))
}

@Composable
private fun PayDay(b: BillRow, modifier: Modifier) {
    val c = Theme.c
    Column(modifier) {
        Text("يوم ${b.dueDay}", style = Theme.t.body, color = c.text, maxLines = 1)
        Text(
            "${if (b.autoAdd) "تُضاف تلقائياً" else "يدوياً"} · ${remindLabel(b.remindDays)}",
            style = Theme.t.caption, color = c.textFaint, maxLines = 2,
        )
    }
}

@Composable
private fun MonthState(b: BillRow, modifier: Modifier) {
    val c = Theme.c
    val (label, tone) = billState(b)
    Column(modifier) {
        Tag(label, tone)
        if (b.status.key in Dated && b.status.due != null) {
            Text(Fmt.date(b.status.due), style = Theme.t.caption, color = c.textFaint, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
        }
    }
}

@Composable
private fun Contract(b: BillRow, modifier: Modifier, strong: Boolean = false) {
    val c = Theme.c
    val left = b.contractDays
    Column(modifier) {
        if (left == null || b.endsOn == null) {
            Text("—", style = Theme.t.body, color = c.textFaint)
            return@Column
        }
        Text(Fmt.date(b.endsOn), style = if (strong) Theme.t.bodyStrong else Theme.t.body, color = c.text, maxLines = 1)
        when {
            left < 0 -> Text("انتهى", style = Theme.t.caption, color = c.danger)
            left <= 60 -> Text(
                if (left == 0) "ينتهي اليوم" else "بعد ${billDays(left)}",
                style = Theme.t.caption, color = if (left <= b.expiryDays) c.warning else c.textFaint,
            )
        }
    }
}

@Composable
private fun BillTools(
    b: BillRow,
    busy: Boolean,
    modifier: Modifier,
    onEdit: (BillRow) -> Unit,
    onPay: (BillRow) -> Unit,
    onToggle: (BillRow) -> Unit,
    onDelete: (BillRow) -> Unit,
) {
    val c = Theme.c
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
        if (payable(b)) {
            Button("تسجيل الدفع", { onPay(b) }, icon = Lucide.Check, tone = Tone.Neutral, loading = busy, height = 36.dp)
            Spacer(Modifier.width(2.dp))
        }
        RoundIcon(Lucide.Pencil, { onEdit(b) }, tint = c.textDim, size = 34.dp, label = "تعديل")
        RoundIcon(if (b.active) Lucide.Pause else Lucide.Play, { onToggle(b) }, tint = c.textDim, size = 34.dp, label = if (b.active) "إيقاف" else "تشغيل")
        RoundIcon(Lucide.Trash2, { onDelete(b) }, tint = c.danger, size = 34.dp, label = "حذف")
    }
}

/** فاتورة جديدة أو تعديلها، والعقد المرتبط بها */
@Composable
private fun BillSheet(
    b: BillRow,
    d: BillsList,
    currency: String,
    saving: Boolean,
    err: (String) -> String?,
    onDismiss: () -> Unit,
    onSave: (Map<String, Any?>) -> Unit,
) {
    val c = Theme.c
    val editing = b.id > 0
    var name by remember { mutableStateOf(b.name) }
    var category by remember { mutableStateOf(b.category.ifBlank { "rent" }) }
    var amount by remember { mutableStateOf(if (b.amount > 0) Fmt.plain(b.amount) else "") }
    var day by remember { mutableIntStateOf(b.dueDay.coerceIn(1, 31)) }
    var starts by remember { mutableStateOf(b.startsOn ?: Fmt.today().toString()) }
    var remind by remember { mutableIntStateOf(b.remindDays) }
    var site by remember { mutableStateOf(b.siteId) }
    var auto by remember { mutableStateOf(b.autoAdd) }
    var party by remember { mutableStateOf(b.party.orEmpty()) }
    var phone by remember { mutableStateOf(b.phone.orEmpty()) }
    var ends by remember { mutableStateOf(b.endsOn.orEmpty()) }
    var expiry by remember { mutableIntStateOf(b.expiryDays) }
    var notes by remember { mutableStateOf(b.notes.orEmpty()) }
    val remindOptions = d.remind.ifEmpty { listOf(0, 1, 2, 3, 5, 7) }
    val expiryOptions = d.expiry.ifEmpty { listOf(7, 15, 30, 60, 90) }

    Sheet(if (editing) "تعديل فاتورة" else "فاتورة جديدة", onDismiss) {
        Field(name, { name = it.take(120) }, "الاسم", icon = Lucide.CalendarClock, error = err("name"))
        Spacer(Modifier.height(14.dp))
        CategoryGrid(d.categories, category, { category = it }, err("category"))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(
                amount, { amount = amountInput(it) }, "المبلغ الشهري", Modifier.weight(1f), icon = Lucide.Banknote,
                keyboard = KeyboardType.Decimal, ltr = true, error = err("amount"),
                trailing = { Text(currency, style = Theme.t.label, color = c.textDim) },
            )
            Picker("يوم الدفع من كل شهر", (1..31).toList(), day, { it.toString() }, { day = it }, Modifier.weight(1f), error = err("due_day"))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(starts, { starts = it }, "تبدأ من", Modifier.weight(1f), error = err("starts_on"))
            Picker("التذكير قبل الدفع", remindOptions, remind, ::remindLabel, { remind = it }, Modifier.weight(1f), icon = Lucide.Bell)
        }
        if (d.sites.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Picker(
                "البرج", d.sites, d.sites.firstOrNull { it.id == site }, PickItem::name, { site = it.id }, icon = Lucide.RadioTower,
                allowNone = "—", onNone = { site = null },
            )
        }
        Spacer(Modifier.height(12.dp))
        ToggleRow("تُضاف إلى المصاريف تلقائياً في يوم الدفع", auto, { auto = it }, icon = Lucide.Receipt)

        Row(Modifier.padding(top = 20.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.FileText, null, tint = c.textDim, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("العقد", style = Theme.t.heading, color = c.text)
        }
        FieldPair(
            { Field(party, { party = it.take(120) }, "المؤجّر أو الجهة", it, icon = Lucide.User, error = err("party")) },
            { Field(phone, { phone = it.take(30) }, "الهاتف", it, icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = err("phone")) },
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(ends, { ends = it }, "ينتهي العقد", Modifier.weight(1f), clearable = true, error = err("ends_on"))
            Picker("التذكير بانتهاء العقد", expiryOptions, expiry, { "قبل ${billDays(it)}" }, { expiry = it }, Modifier.weight(1f), icon = Lucide.Bell)
        }
        Spacer(Modifier.height(12.dp))
        Field(notes, { notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, error = err("notes"))
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                "حفظ", {
                    onSave(
                        mapOf(
                            "id" to b.id.takeIf { editing }, "name" to name.trim(), "category" to category, "amount" to amount.trim(),
                            "due_day" to day, "starts_on" to starts, "remind_days" to remind, "site_id" to site, "auto_add" to auto,
                            "party" to party.trim(), "phone" to phone.trim(), "ends_on" to ends, "expiry_days" to expiry, "notes" to notes.trim(),
                        ),
                    )
                },
                Modifier.weight(1f), icon = Lucide.Check, loading = saving,
                enabled = name.isNotBlank() && amount.isNotBlank() && starts.isNotBlank(), height = 50.dp,
            )
            Button("إلغاء", onDismiss, Modifier.weight(1f), tone = Tone.Neutral, height = 50.dp)
        }
    }
}
