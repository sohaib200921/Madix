package com.madixnexus.android.ui.screens.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.CategoryStat
import com.madixnexus.android.data.CategoryValues
import com.madixnexus.android.data.body
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DataUnits
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Figure
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RateUnits
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SettingRow
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TimeUnits
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.UnitField
import com.madixnexus.android.ui.components.joinRate
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.components.softShadow
import com.madixnexus.android.ui.components.splitRate
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.CardsR
import com.madixnexus.android.ui.nav.CategoryFormR
import com.madixnexus.android.ui.nav.GenerateR
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.screens.subs.ErrLine
import com.madixnexus.android.ui.screens.subs.digitsOnly
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

// ---------------------------------------------------------------------
// الفئات: كل فئة تذكرة ملوّنة بمخزونها
// ---------------------------------------------------------------------

@Composable
fun CategoriesScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    // القائمة الكاملة بالأعداد والإدارة تحتاج صلاحية الفئات؛ من يرى الكروت فقط يأخذ القائمة البسيطة
    val full = s.has("cards_admin") && s.can("categories.view")
    val (state, loader) = rememberLoader("categories:$full") { app.repo.categoryStats(full) }
    val load by state
    RefreshOnReturn { loader.refresh(silent = true) }
    val data = load.data
    val manage = data?.canManage == true
    val canGenerate = s.can("cards.generate")
    val canCards = s.can("cards.view")
    val currency = s.network?.currency ?: "₪"
    var ordering by rememberSaveable { mutableStateOf(false) }

    Screen(
        "الفئات",
        subtitle = data?.let { d -> "${Fmt.int(d.items.size)} فئة · ${Fmt.int(d.items.sumOf { it.available })} كرت متاح" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = {
            if (manage && data.items.size > 1) RoundIcon(Lucide.ArrowUpDown, { ordering = true })
            if (manage) RoundIcon(Lucide.Plus, { nav.navigate(CategoryFormR()) }, tint = Theme.c.primary)
        },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 196.dp) { d ->
            if (d.items.isEmpty()) {
                item(key = "empty") { EmptyState(Lucide.Layers, "لا توجد فئات") }
                return@loaded
            }
            if (full) item(key = "stock") { StockStrip(d.items) }
            item(key = "grid") {
                Grid(d.items, columns = 2, spacing = 12) { cat, m ->
                    CategoryTicket(
                        cat, m, currency, stock = full,
                        onOpen = if (canCards) ({ nav.navigate(CardsR(category = cat.id, title = cat.name)) }) else null,
                        onEdit = if (d.canManage) ({ nav.navigate(CategoryFormR(cat.id)) }) else null,
                        onGenerate = if (canGenerate && cat.active) ({ nav.navigate(GenerateR(cat.id)) }) else null,
                    )
                }
            }
        }
    }

    if (ordering && data != null) {
        OrderSheet(data.items, onDismiss = { ordering = false }) { loader.refresh(silent = true) }
    }
}

/** طيف المخزون: شريحة لكل فئة بعرض كروتها المتاحة، ثم المباع والمستخدم والمنتهي */
@Composable
private fun StockStrip(items: List<CategoryStat>) {
    val c = Theme.c
    val available = items.sumOf { it.available }
    val low = items.count { it.active && it.lowStock != null && it.available <= it.lowStock }
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("المخزون المتاح", style = Theme.t.label, color = c.textDim)
                FitText(Fmt.int(available), Theme.t.display, c.text)
            }
            if (low > 0) Tag("${Fmt.int(low)} منخفضة", c.warning, icon = Lucide.TriangleAlert)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(c.stroke),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items.filter { it.available > 0 }.forEach { cat ->
                Box(Modifier.weight(cat.available.toFloat()).fillMaxHeight().background(hex(cat.color)))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            Figure(Fmt.int(items.sumOf { it.sold }), "مباعة", Modifier.weight(1f), color = c.violet)
            Figure(Fmt.int(items.sumOf { it.inUse }), "قيد الاستخدام", Modifier.weight(1f), color = c.success)
            Figure(Fmt.int(items.sumOf { it.ended }), "منتهية", Modifier.weight(1f), color = c.textDim)
        }
    }
}

private val TicketCut = 0.62f

/** تذكرة الفئة: الاسم والسعر والحدود فوق خط التخريم، والمخزون والأزرار في الكعب تحته */
@Composable
internal fun CategoryTicket(
    cat: CategoryStat,
    modifier: Modifier,
    currency: String,
    stock: Boolean,
    foot: String? = null,
    onOpen: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onGenerate: (() -> Unit)? = null,
) {
    val color = hex(cat.color)
    val shape = remember { CouponShape(TicketCut) }
    val deep = lerp(color, Color.Black, 0.52f)
    val low = cat.active && cat.lowStock != null && cat.available <= cat.lowStock
    Box(
        modifier
            .height(216.dp)
            .graphicsLayer { alpha = if (cat.active) 1f else 0.6f }
            .then(if (Theme.c.dark) Modifier else Modifier.softShadow(shape, color, elevation = 8.dp))
            .clip(shape)
            .background(Brush.linearGradient(listOf(color, deep)))
            .then(if (onOpen != null) Modifier.pressable(onClick = onOpen) else Modifier),
    ) {
        // خط التخريم بين الثقبين
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height * TicketCut
            val inset = 16.dp.toPx()
            drawLine(
                Color.White.copy(alpha = 0.42f), Offset(inset, y), Offset(size.width - inset, y), 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
            )
        }
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(TicketCut).fillMaxWidth().padding(start = 14.dp, end = 12.dp, top = 13.dp, bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(cat.name, style = Theme.t.heading, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (low) Flag(Lucide.TriangleAlert, Color(0xFFFFD166))
                    if (!cat.showOnHotspot) Flag(Lucide.EyeOff, Color.White)
                    if (!cat.active) Flag(Lucide.Pause, Color.White)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    FitText(Fmt.num(cat.price), Theme.t.number, Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text(currency, style = Theme.t.label, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 2.dp))
                }
                Spacer(Modifier.weight(1f))
                TicketSpecs(cat)
            }
            Column(Modifier.weight(1f - TicketCut).fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (foot != null) {
                        Text(foot, style = Theme.t.bodyStrong, color = Color.White, maxLines = 1, modifier = Modifier.weight(1f))
                    } else {
                        Text(Fmt.int(cat.available), style = Theme.t.title, color = Color.White)
                        Spacer(Modifier.width(5.dp))
                        Text("متاح", style = Theme.t.label, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.weight(1f))
                    }
                    if (onEdit != null) TicketIcon(Lucide.Pencil, "تعديل", onEdit)
                    if (onGenerate != null) TicketIcon(Lucide.WandSparkles, "توليد", onGenerate)
                }
                if (stock && cat.total > 0) {
                    Spacer(Modifier.height(8.dp))
                    StockBar(cat)
                }
            }
        }
    }
}

/** حدود الفئة كقطع صغيرة بأيقوناتها؛ كل قطعة تبقى على سطر واحد */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TicketSpecs(cat: CategoryStat) {
    val specs = listOfNotNull(
        cat.timeLimit?.let { Lucide.Clock to Fmt.span(it) },
        cat.validity?.let { Lucide.CalendarClock to Fmt.span(it) },
        cat.dataLimit?.let { Lucide.Database to Fmt.bytes(it) },
        cat.rate?.takeIf { it.isNotBlank() }?.let { Lucide.Gauge to it },
    ).ifEmpty { listOf(Lucide.Sparkles to "بلا حدود") }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp), maxLines = 2) {
        specs.forEach { (icon, text) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(text, style = Theme.t.caption, color = Color.White.copy(alpha = 0.92f), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun TicketIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.padding(start = 4.dp).size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(16.dp)) }
}

@Composable
private fun Flag(icon: ImageVector, tint: Color) {
    Box(Modifier.padding(start = 4.dp).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
    }
}

/** شريط صغير: متاح، مباع، قيد الاستخدام، منتهٍ (بدرجات الأبيض) */
@Composable
private fun StockBar(cat: CategoryStat) {
    val parts = listOf(cat.available to 0.95f, cat.sold to 0.62f, cat.inUse to 0.4f, cat.ended to 0.2f).filter { it.first > 0 }
    Row(
        Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.12f)),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        parts.forEach { (n, a) -> Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(Color.White.copy(alpha = a))) }
    }
}

/** ترتيب الفئات كما تظهر في صفحة الدخول وشاشة البيع */
@Composable
private fun OrderSheet(items: List<CategoryStat>, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val app = LocalApp.current
    val c = Theme.c
    val run = rememberRunner()
    var order by remember { mutableStateOf(items) }
    fun move(from: Int, to: Int) {
        if (to !in order.indices) return
        order = order.toMutableList().apply { add(to, removeAt(from)) }
    }
    Sheet("ترتيب الفئات", onDismiss) {
        order.forEachIndexed { i, cat ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Fmt.int(i + 1), style = Theme.t.label, color = c.textFaint, modifier = Modifier.width(24.dp))
                Box(Modifier.size(14.dp).clip(CircleShape).background(hex(cat.color)))
                Spacer(Modifier.width(10.dp))
                Text(cat.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                RoundIcon(Lucide.ChevronUp, { move(i, i - 1) }, size = 36.dp, tint = if (i > 0) c.text else c.textFaint)
                Spacer(Modifier.width(6.dp))
                RoundIcon(Lucide.ChevronDown, { move(i, i + 1) }, size = 36.dp, tint = if (i < order.lastIndex) c.text else c.textFaint)
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(
            "حفظ الترتيب", {
                run.run(key = "order", onDone = { onSaved(); onDismiss() }) { app.repo.categoriesOrder(order.map { it.id }) }
            },
            Modifier.fillMaxWidth(), icon = Lucide.Save, loading = run.isBusy("order"), enabled = order != items,
        )
    }
}

// ---------------------------------------------------------------------
// نموذج الفئة
// ---------------------------------------------------------------------

class CategoryFormModel : ViewModel() {
    var ready = false
    var name by mutableStateOf("")
    var price by mutableStateOf("")
    var color by mutableStateOf("#2453d6")
    var time by mutableStateOf("")
    var timeUnit by mutableStateOf("hour")
    var validity by mutableStateOf("")
    var validityUnit by mutableStateOf("day")
    var data by mutableStateOf("")
    var dataUnit by mutableStateOf("GB")
    var down by mutableStateOf("")
    var downUnit by mutableStateOf("M")
    var up by mutableStateOf("")
    var upUnit by mutableStateOf("M")
    var burst by mutableStateOf(false)
    var burstDown by mutableStateOf("")
    var burstDownUnit by mutableStateOf("M")
    var burstUp by mutableStateOf("")
    var burstUpUnit by mutableStateOf("M")
    var thresholdDown by mutableStateOf("")
    var thresholdDownUnit by mutableStateOf("M")
    var thresholdUp by mutableStateOf("")
    var thresholdUpUnit by mutableStateOf("M")
    var burstTime by mutableStateOf("")
    var shared by mutableIntStateOf(1)
    var lockMac by mutableStateOf(true)
    var idle by mutableStateOf("")
    var hotspot by mutableStateOf(true)
    var lowStock by mutableStateOf("")
    var active by mutableStateOf(true)
    var sort by mutableStateOf("0")
    var notes by mutableStateOf("")
    var scope by mutableStateOf("all")
    var routers by mutableStateOf(setOf<Long>())

    fun fill(v: CategoryValues) {
        name = v.name
        price = v.price
        color = v.color
        time = v.timeValue
        timeUnit = v.timeUnit
        validity = v.validityValue
        validityUnit = v.validityUnit
        data = v.dataValue
        dataUnit = v.dataUnit
        splitRate(v.rateDown).let { (n, u) -> down = n; downUnit = u }
        splitRate(v.rateUp).let { (n, u) -> up = n; upUnit = u }
        splitRate(v.burstRateDown).let { (n, u) -> burstDown = n; burstDownUnit = u }
        splitRate(v.burstRateUp).let { (n, u) -> burstUp = n; burstUpUnit = u }
        splitRate(v.burstThresholdDown).let { (n, u) -> thresholdDown = n; thresholdDownUnit = u }
        splitRate(v.burstThresholdUp).let { (n, u) -> thresholdUp = n; thresholdUpUnit = u }
        burstTime = v.burstTime
        burst = listOf(burstDown, burstUp, thresholdDown, thresholdUp, burstTime).any { it.isNotBlank() }
        shared = v.sharedUsers.toIntOrNull() ?: 1
        lockMac = v.lockMac
        idle = v.idleValue
        hotspot = v.showOnHotspot
        lowStock = v.lowStock
        active = v.isActive
        sort = v.sort
        notes = v.notes
        scope = v.routerScope
        routers = v.routers.toSet()
    }

    /** ما يُرسل للخادم عند الحفظ */
    fun body(): Map<String, Any?> = buildMap {
        put("name", name.trim())
        put("price", price.ifBlank { "0" })
        put("color", color)
        put("time_value", time)
        put("time_unit", timeUnit)
        put("validity_value", validity)
        put("validity_unit", validityUnit)
        put("data_value", data)
        put("data_unit", dataUnit)
        put("rate_down", joinRate(down, downUnit))
        put("rate_up", joinRate(up, upUnit))
        put("burst_rate_down", if (burst) joinRate(burstDown, burstDownUnit) else "")
        put("burst_rate_up", if (burst) joinRate(burstUp, burstUpUnit) else "")
        put("burst_threshold_down", if (burst) joinRate(thresholdDown, thresholdDownUnit) else "")
        put("burst_threshold_up", if (burst) joinRate(thresholdUp, thresholdUpUnit) else "")
        put("burst_time", if (burst) burstTime else "")
        put("shared_users", shared)
        put("lock_mac", lockMac)
        put("idle_value", idle)
        put("show_on_hotspot", hotspot)
        put("low_stock", lowStock)
        put("is_active", active)
        put("sort", sort.ifBlank { "0" })
        put("notes", notes.trim())
        put("router_scope", scope)
        put("routers", if (scope == "selected") routers.toList() else emptyList<Long>())
    }

    /** الفئة كما ستظهر بعد الحفظ (للمعاينة الحية) */
    fun preview(id: Long?): CategoryStat = CategoryStat(
        id = id ?: 0,
        name = name.ifBlank { "فئة جديدة" },
        price = Fmt.toDouble(price) ?: 0.0,
        color = color,
        timeLimit = seconds(time, timeUnit),
        validity = seconds(validity, validityUnit),
        dataLimit = bytes(data, dataUnit),
        rate = listOf(joinRate(down, downUnit), joinRate(up, upUnit)).filter { it.isNotEmpty() }.joinToString(" / ").ifEmpty { null },
        active = active,
        showOnHotspot = hotspot,
    )
}

@Composable
fun CategoryFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val currency = s.network?.currency ?: "₪"
    val vm: CategoryFormModel = viewModel(key = "category-form:$id")
    val (state, loader) = rememberLoader("category-form:$id") { app.repo.categoryForm(id) }
    val load by state
    var delete by rememberSaveable { mutableStateOf(false) }
    val form = load.data

    LaunchedEffect(form) {
        val f = form ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        vm.fill(f.category)
    }

    fun save() {
        run.run(key = "save", onDone = { r ->
            val job = r.jobId
            if (job != null) nav.navigate(JobR(job)) { popUpTo<CategoryFormR> { inclusive = true } } else nav.popBackStack()
        }) { app.repo.categorySave(id, vm.body()) }
    }

    Screen(
        if (id == null) "فئة جديدة" else form?.category?.name ?: "الفئة",
        subtitle = form?.category?.takeIf { id != null }?.let { "${Fmt.int(it.cards)} كرت" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (form != null) ({
            ActionBar {
                Button(
                    if (id == null) "إضافة الفئة" else "حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Save,
                    loading = run.isBusy("save"), enabled = vm.name.isNotBlank() && vm.price.isNotBlank(),
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 150.dp) { f ->
            item(key = "preview") {
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                    CategoryTicket(
                        vm.preview(id), Modifier.width(212.dp), currency, stock = false,
                        foot = if (id == null) "فئة جديدة" else "${Fmt.int(f.category.cards)} كرت",
                    )
                }
            }
            item(key = "basic") {
                Panel(Lucide.Ticket, "الفئة") {
                    Field(vm.name, { vm.name = it.take(100) }, "اسم الفئة", icon = Lucide.Tag, error = run.err("name"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.price, { vm.price = digitsOnly(it) }, "السعر ($currency)", icon = Lucide.Coins, keyboard = KeyboardType.Decimal, ltr = true, error = run.err("price"))
                    Spacer(Modifier.height(14.dp))
                    Text("اللون", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    ColorSwatches(vm.color) { vm.color = it }
                    run.err("color")?.let { ErrLine(it) }
                }
            }
            item(key = "limits") {
                Panel(Lucide.Hourglass, "الحدود") {
                    UnitField(vm.time, { vm.time = it }, "مدة الاستخدام", TimeUnits, vm.timeUnit, { vm.timeUnit = it }, icon = Lucide.Clock, error = run.err("time_value"))
                    Spacer(Modifier.height(12.dp))
                    UnitField(vm.validity, { vm.validity = it }, "الصلاحية من أول دخول", TimeUnits, vm.validityUnit, { vm.validityUnit = it }, icon = Lucide.CalendarClock, error = run.err("validity_value"))
                    Spacer(Modifier.height(12.dp))
                    UnitField(vm.data, { vm.data = it }, "حجم البيانات", DataUnits, vm.dataUnit, { vm.dataUnit = it }, icon = Lucide.Database, error = run.err("data_value"))
                }
            }
            item(key = "speed") {
                Panel(Lucide.Gauge, "السرعة والأجهزة") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UnitField(vm.down, { vm.down = it }, "التنزيل", RateUnits, vm.downUnit, { vm.downUnit = it }, Modifier.weight(1f), icon = Lucide.ArrowDown, error = run.err("rate_down"))
                        UnitField(vm.up, { vm.up = it }, "الرفع", RateUnits, vm.upUnit, { vm.upUnit = it }, Modifier.weight(1f), icon = Lucide.ArrowUp, error = run.err("rate_up"))
                    }
                    Spacer(Modifier.height(12.dp))
                    Stepper(vm.shared, { vm.shared = it }, "عدد الأجهزة", min = 0, max = 100)
                    run.err("shared_users")?.let { ErrLine(it) }
                    Spacer(Modifier.height(12.dp))
                    Field(vm.idle, { v -> vm.idle = v.filter { it.isDigit() }.take(5) }, "مهلة الخمول (دقيقة)", icon = Lucide.Timer, keyboard = KeyboardType.Number, ltr = true, error = run.err("idle_value"))
                    Spacer(Modifier.height(12.dp))
                    ToggleRow("ربط الكرت بأول جهاز", vm.lockMac, { vm.lockMac = it }, icon = Lucide.Fingerprint)
                }
            }
            item(key = "burst") {
                Panel(Lucide.Zap, "الدفعة") {
                    ToggleRow("سرعة دفعة مؤقتة", vm.burst, { vm.burst = it }, icon = Lucide.Rocket)
                    AnimatedVisibility(vm.burst) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UnitField(vm.burstDown, { vm.burstDown = it }, "دفعة التنزيل", RateUnits, vm.burstDownUnit, { vm.burstDownUnit = it }, Modifier.weight(1f), error = run.err("burst_rate_down"))
                                UnitField(vm.burstUp, { vm.burstUp = it }, "دفعة الرفع", RateUnits, vm.burstUpUnit, { vm.burstUpUnit = it }, Modifier.weight(1f), error = run.err("burst_rate_up"))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UnitField(vm.thresholdDown, { vm.thresholdDown = it }, "عتبة التنزيل", RateUnits, vm.thresholdDownUnit, { vm.thresholdDownUnit = it }, Modifier.weight(1f), error = run.err("burst_threshold_down"))
                                UnitField(vm.thresholdUp, { vm.thresholdUp = it }, "عتبة الرفع", RateUnits, vm.thresholdUpUnit, { vm.thresholdUpUnit = it }, Modifier.weight(1f), error = run.err("burst_threshold_up"))
                            }
                            Spacer(Modifier.height(12.dp))
                            Field(vm.burstTime, { v -> vm.burstTime = v.filter { it.isDigit() }.take(4) }, "زمن الدفعة (ثانية)", icon = Lucide.Timer, keyboard = KeyboardType.Number, ltr = true, error = run.err("burst_time"))
                        }
                    }
                }
            }
            item(key = "routers") {
                Panel(Lucide.Router, "أجهزة MikroTik") {
                    RouterScope(
                        vm.scope, { vm.scope = it }, f.routers, vm.routers,
                        { r -> vm.routers = if (r in vm.routers) vm.routers - r else vm.routers + r }, run.err("routers"),
                    )
                }
            }
            item(key = "display") {
                Panel(Lucide.SlidersHorizontal, "العرض") {
                    ToggleRow("الفئة متاحة", vm.active, { vm.active = it }, icon = Lucide.CircleCheck)
                    Spacer(Modifier.height(10.dp))
                    ToggleRow("تظهر في صفحة الدخول", vm.hotspot, { vm.hotspot = it }, icon = Lucide.Wifi)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field(vm.lowStock, { v -> vm.lowStock = v.filter { it.isDigit() }.take(6) }, "حد تنبيه المخزون", Modifier.weight(1f), icon = Lucide.TriangleAlert, keyboard = KeyboardType.Number, ltr = true, error = run.err("low_stock"))
                        Field(vm.sort, { v -> vm.sort = v.filter { it.isDigit() || it == '-' }.take(6) }, "الترتيب", Modifier.weight(1f), icon = Lucide.ArrowUpDown, keyboard = KeyboardType.Number, ltr = true, error = run.err("sort"))
                    }
                    Spacer(Modifier.height(12.dp))
                    Field(vm.notes, { vm.notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 2, error = run.err("notes"))
                }
            }
            if (id != null) item(key = "danger") {
                Glass(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    SettingRow(
                        Lucide.RefreshCw, "مزامنة السرعة مع MikroTik", tint = c.accent,
                        onClick = {
                            run.run(key = "sync", onDone = { r -> r.jobId?.let { nav.navigate(JobR(it)) } }) { app.repo.categorySync(id) }
                        },
                    )
                    if (f.category.cards == 0) SettingRow(Lucide.Trash2, "حذف الفئة", tint = c.danger, onClick = { delete = true })
                }
            }
        }
    }

    if (delete && id != null) {
        Confirm("حذف ${vm.name}؟", confirm = "حذف", danger = true, onDismiss = { delete = false }) {
            delete = false
            run.run(key = "delete", onDone = { nav.popBackStack() }) { app.repo.categoryDelete(id) }
        }
    }
}
