package com.madixnexus.desktop.ui.screens.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.data.ShortBatch
import com.madixnexus.desktop.data.ShortLookup
import com.madixnexus.desktop.data.ShortenerData
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.Meter
import com.madixnexus.desktop.ui.components.Picker
import com.madixnexus.desktop.ui.components.RingGauge
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.ToggleRow
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberCopy
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.CardR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.subs.ErrLine
import com.madixnexus.desktop.ui.theme.Theme

// ---------------------------------------------------------------------
// مختصِر الأرقام: رقم قصير لكل كرت يُكتب في صفحة الدخول بدل اسم المستخدم الطويل
// ---------------------------------------------------------------------

class ShortenerModel : ViewModel() {
    var ready = false
    var source by mutableStateOf("batch")
    var batch by mutableStateOf<Long?>(null)
    var category by mutableStateOf<Long?>(null)
    var op by mutableStateOf("assign")
    var length by mutableIntStateOf(6)
    var mode by mutableStateOf("random")
    var start by mutableStateOf("")
    var password by mutableIntStateOf(0)
    var overwrite by mutableStateOf(false)
    var onlyAvailable by mutableStateOf(true)
    var lookup by mutableStateOf<ShortLookup?>(null)

    /** ما يُرسل للخادم: النطاق ثم العملية وخياراتها */
    fun body(): Map<String, Any?> = buildMap {
        put("source", source)
        if (source == "batch") put("batch_id", batch)
        if (source == "category") put("category_id", category)
        put("op", op)
        put("only_available", onlyAvailable)
        if (op == "assign") {
            put("short_length", length)
            put("short_mode", mode)
            put("short_start", if (mode == "sequence") start else "")
            put("short_password_length", password)
            put("overwrite", overwrite)
        }
    }
}

@Composable
fun ShortenerScreen(batch: Long? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val copy = rememberCopy()
    val vm: ShortenerModel = viewModel(key = "shortener:$batch") { ShortenerModel() }
    val (state, loader) = rememberLoader("shortener") { app.repo.shortener(null) }
    val load by state
    var query by rememberSaveable { mutableStateOf("") }
    var clear by rememberSaveable { mutableStateOf(false) }
    val data = load.data

    LaunchedEffect(data) {
        val d = data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        vm.batch = batch?.takeIf { b -> d.batches.any { it.id == b } } ?: d.batches.firstOrNull()?.id
        vm.category = d.categories.firstOrNull()?.id
        if (d.batches.isEmpty()) vm.source = "category"
        vm.length = vm.length.coerceIn(d.short.min, d.short.max)
    }

    fun apply() {
        run.run(key = "apply", onDone = { loader.refresh(silent = true) }) { app.repo.shortenerApply(vm.body()) }
    }

    fun find() {
        val q = query.trim()
        if (q.isEmpty()) return
        run.fetch(key = "lookup", block = { app.repo.shortener(q) }) { vm.lookup = it.lookup }
    }

    val ready = data != null && when (vm.source) {
        "batch" -> vm.batch != null
        "category" -> vm.category != null
        else -> true
    }

    Screen(
        "مختصر الأرقام",
        subtitle = data?.let { "${Fmt.int(it.withShort)} من ${Fmt.int(it.total)} كرت" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (data != null) ({
            ActionBar {
                if (vm.op == "assign") {
                    Button("تخصيص الأرقام", { apply() }, Modifier.weight(1f), icon = Lucide.Scissors, loading = run.isBusy("apply"), enabled = ready)
                } else {
                    Button("إزالة الأرقام", { clear = true }, Modifier.weight(1f), icon = Lucide.CircleX, tone = Tone.Danger, loading = run.isBusy("apply"), enabled = ready)
                }
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 150.dp) { d ->
            item(key = "coverage") { Coverage(d) }
            item(key = "lookup") {
                Glass(Modifier.fillMaxWidth()) {
                    SearchBox(query, { query = it; if (it.isBlank()) vm.lookup = null }, label = "رقم مختصر أو اسم مستخدم", onSubmit = { find() })
                    AnimatedVisibility(vm.lookup != null) {
                        vm.lookup?.let { l ->
                            Column {
                                Spacer(Modifier.height(12.dp))
                                LookupResult(l, onOpen = if (s.can("cards.view") && l.found) ({ nav.navigate(CardR(l.id)) }) else null, onCopy = copy)
                            }
                        }
                    }
                }
            }
            item(key = "scope") {
                Panel(Lucide.CircleDot, "النطاق") {
                    ChoiceRow(
                        null, listOfNotNull("batch".takeIf { d.batches.isNotEmpty() }, "category", "all"), vm.source,
                        { when (it) { "batch" -> "دفعة"; "category" -> "فئة"; else -> "كل الكروت" } }, { vm.source = it },
                    )
                    AnimatedVisibility(vm.source == "batch") {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            Picker(
                                "الدفعة", d.batches, d.batches.firstOrNull { it.id == vm.batch }, ShortBatch::name, { vm.batch = it.id },
                                icon = Lucide.Boxes,
                            )
                        }
                    }
                    AnimatedVisibility(vm.source == "category") {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            Picker("الفئة", d.categories, d.categories.firstOrNull { it.id == vm.category }, IdName::name, { vm.category = it.id }, icon = Lucide.Layers)
                        }
                    }
                    run.err("source")?.let { ErrLine(it) }
                    Spacer(Modifier.height(12.dp))
                    ToggleRow("الكروت غير المستخدمة فقط", vm.onlyAvailable, { vm.onlyAvailable = it }, icon = Lucide.Ticket)
                }
            }
            item(key = "op") {
                Panel(Lucide.Hash, "العملية") {
                    ChoiceRow(null, listOf("assign", "clear"), vm.op, { if (it == "assign") "تخصيص" else "إزالة" }, { vm.op = it }, color = { if (it == "clear") c.danger else null })
                    AnimatedVisibility(vm.op == "assign") {
                        Column {
                            ShortFields(
                                d.short, vm.length, { vm.length = it }, vm.mode, { vm.mode = it }, vm.start, { vm.start = it }, vm.password, { vm.password = it },
                                error = run.err("short_length"),
                            )
                            Spacer(Modifier.height(12.dp))
                            ToggleRow("استبدال الأرقام الموجودة", vm.overwrite, { vm.overwrite = it }, icon = Lucide.RefreshCw)
                        }
                    }
                }
            }
            if (d.batches.isNotEmpty()) item(key = "batches") {
                Panel(Lucide.Boxes, "الدفعات") {
                    d.batches.take(8).forEachIndexed { i, b ->
                        if (i > 0) Spacer(Modifier.height(10.dp))
                        BatchCoverage(b, b.id == vm.batch && vm.source == "batch") { vm.source = "batch"; vm.batch = b.id }
                    }
                }
            }
        }
    }

    if (clear) {
        val scope = when (vm.source) {
            "batch" -> data?.batches?.firstOrNull { it.id == vm.batch }?.name?.let { "الدفعة $it" }
            "category" -> data?.categories?.firstOrNull { it.id == vm.category }?.name?.let { "الفئة $it" }
            else -> "كل الكروت"
        } ?: "النطاق"
        Confirm(
            "إزالة الأرقام المختصرة من $scope؟", "لن تعمل هذه الأرقام في صفحة الدخول بعد إزالتها.",
            confirm = "إزالة", danger = true, onDismiss = { clear = false },
        ) {
            clear = false
            apply()
        }
    }
}

/** نسبة الكروت التي لها رقم مختصر، وتوزيعها حسب الطول */
@Composable
private fun Coverage(d: ShortenerData) {
    val c = Theme.c
    val fraction = if (d.total > 0) d.withShort.toFloat() / d.total else 0f
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RingGauge(fraction, size = 96.dp, thickness = 9.dp, color = c.accent) {
                Text("${(fraction * 100).toInt()}٪", style = Theme.t.title, color = c.text)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(Fmt.int(d.withShort), style = Theme.t.display, color = c.text, maxLines = 1)
                Text("كرت له رقم مختصر", style = Theme.t.label, color = c.textDim)
                Spacer(Modifier.height(4.dp))
                Text("${Fmt.int(d.total - d.withShort)} بدون", style = Theme.t.caption, color = c.textFaint)
            }
        }
        if (d.lengths.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                d.lengths.forEach { l -> Tag("${Fmt.int(l.length)} خانات · ${Fmt.int(l.count)}", c.primary) }
            }
        }
    }
}

/** نتيجة البحث: الرقم المختصر وكلمة مروره وما يقابله */
@Composable
private fun LookupResult(l: ShortLookup, onOpen: (() -> Unit)?, onCopy: (String) -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    if (!l.found) {
        Row(
            Modifier.fillMaxWidth().clip(shape).background(c.danger.copy(alpha = 0.08f)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.CircleX, null, tint = c.danger, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("لا يوجد كرت بهذا الرقم", style = Theme.t.body, color = c.text)
        }
        return
    }
    Column(
        Modifier.fillMaxWidth().clip(shape).background(c.primary.copy(alpha = 0.07f)).border(1.dp, c.primary.copy(alpha = 0.3f), shape)
            .then(if (onOpen != null) Modifier.pressable(onClick = onOpen) else Modifier).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("الرقم المختصر", style = Theme.t.caption, color = c.textDim)
                Text(
                    l.shortCode ?: "—", style = Theme.t.number.copy(textDirection = TextDirection.Ltr), color = c.text,
                    modifier = Modifier.pressable(haptic = false) { l.shortCode?.let(onCopy) },
                )
            }
            l.shortPassword?.let { pw ->
                Column(horizontalAlignment = Alignment.End) {
                    Text("كلمة المرور", style = Theme.t.caption, color = c.textDim)
                    Text(pw, style = Theme.t.number.copy(textDirection = TextDirection.Ltr), color = c.violet)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Fmt.ltr(l.username), style = Theme.t.mono, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Tag(l.category, c.info)
            if (onOpen != null) {
                Spacer(Modifier.width(6.dp))
                Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** دفعة مع نسبة كروتها المختصرة؛ لمسها يجعلها النطاق */
@Composable
private fun BatchCoverage(b: ShortBatch, on: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    val fraction = if (b.total > 0) b.withShort.toFloat() / b.total else 0f
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (on) c.primary.copy(alpha = 0.08f) else c.surfaceHigh)
            .border(1.dp, if (on) c.primary.copy(alpha = 0.5f) else c.stroke, RoundedCornerShape(14.dp))
            .pressable(haptic = false, onClick = onClick)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(b.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Box(Modifier.clip(ChipShape).background(c.surface).padding(horizontal = 8.dp, vertical = 2.dp)) {
                Text("${Fmt.int(b.withShort)}/${Fmt.int(b.total)}", style = Theme.t.label, color = c.textDim)
            }
        }
        Text(b.category, style = Theme.t.caption, color = c.textFaint, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        Meter(fraction, color = c.accent, height = 5.dp)
    }
}
