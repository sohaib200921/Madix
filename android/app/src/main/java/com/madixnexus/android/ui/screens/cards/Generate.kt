package com.madixnexus.android.ui.screens.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.Category
import com.madixnexus.android.data.GenerateOptions
import com.madixnexus.android.data.RouterRow
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Stepper
import com.madixnexus.android.ui.components.ToggleRow
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.BatchR
import com.madixnexus.android.ui.nav.GenerateR
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlin.random.Random

private data class GenData(val categories: List<Category>, val options: GenerateOptions, val routers: List<RouterRow>)

/** حالة النموذج في ViewModel كي تبقى عند تدوير الشاشة */
class GenerateModel : ViewModel() {
    var ready = false
    var categoryId by mutableStateOf<Long?>(null)
    var quantity by mutableIntStateOf(100)
    var usernameLength by mutableIntStateOf(8)
    var charset by mutableStateOf("digits")
    var prefix by mutableStateOf("")
    var passwordMode by mutableStateOf("same")
    var passwordLength by mutableIntStateOf(4)
    var withShort by mutableStateOf(false)
    var shortMode by mutableStateOf("random")
    var shortLength by mutableIntStateOf(6)
    var shortPass by mutableStateOf(false)
    var shortPassLength by mutableIntStateOf(4)
    var routerMode by mutableStateOf("all")
    var routers by mutableStateOf(setOf<Long>())
    var pushNow by mutableStateOf(false)
    var batchName by mutableStateOf("")
    var notes by mutableStateOf("")
}

/** نفس مجموعات الرموز المعتمدة في الخادم، للمعاينة فقط */
private val CharsetChars = mapOf(
    "digits" to "0123456789",
    "lower" to "abcdefghjkmnpqrstuvwxyz",
    "upper" to "ABCDEFGHJKMNPQRSTUVWXYZ",
    "alnum_lower" to "23456789abcdefghjkmnpqrstuvwxyz",
    "alnum" to "23456789abcdefghjkmnpqrstuvwxyzABCDEFGHJKMNPQRSTUVWXYZ",
)

@Composable
fun GenerateScreen(category: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val c = Theme.c
    val run = rememberRunner()
    val vm: GenerateModel = viewModel()
    val canRouters = s.can("routers.view")
    val (state, loader) = rememberLoader("generate") {
        coroutineScope {
            val cats = async { app.repo.categories().items.filter { it.active } }
            val opts = async { app.repo.generateOptions() }
            val routers = async { if (canRouters) runCatching { app.repo.routers().items }.getOrDefault(emptyList()) else emptyList() }
            GenData(cats.await(), opts.await(), routers.await())
        }
    }
    val load by state

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (!vm.ready) {
            vm.ready = true
            d.options.defaults.let {
                vm.usernameLength = it.usernameLength
                vm.charset = it.charset
                vm.passwordMode = it.passwordMode
                vm.passwordLength = it.passwordLength
            }
            vm.categoryId = d.categories.firstOrNull { it.id == category }?.id ?: d.categories.firstOrNull()?.id
        }
    }

    fun submit(d: GenData) {
        val body = buildMap<String, Any?> {
            put("category_id", vm.categoryId)
            put("quantity", vm.quantity.coerceIn(1, d.options.max))
            put("username_length", vm.usernameLength.coerceIn(4, 32))
            put("charset", vm.charset)
            put("prefix", vm.prefix.ifBlank { null })
            put("password_mode", vm.passwordMode)
            put("password_length", vm.passwordLength.coerceIn(3, 32))
            put("with_short", vm.withShort)
            if (vm.withShort) {
                put("short_length", vm.shortLength.coerceIn(d.options.shortMin, d.options.shortMax))
                put("short_mode", vm.shortMode)
                put("short_password_length", if (vm.shortPass) vm.shortPassLength.coerceIn(3, 16) else 0)
            }
            put("router_mode", vm.routerMode)
            if (vm.routerMode == "selected") put("routers", vm.routers.toList())
            put("push_now", vm.pushNow)
            put("batch_name", vm.batchName.trim().ifBlank { null })
            put("notes", vm.notes.trim().ifBlank { null })
        }
        run.run(key = "generate", onDone = { r ->
            val job = r.jobId
            val batch = r.redirect?.takeIf { it.contains("/batches/") }?.let { r.newId }
            when {
                job != null -> nav.navigate(JobR(job)) { popUpTo<GenerateR> { inclusive = true } }
                // كالموقع: صفحة الدفعة الجديدة
                batch != null -> nav.navigate(BatchR(batch)) { popUpTo<GenerateR> { inclusive = true } }
                else -> nav.popBackStack()
            }
        }) { app.repo.generate(body) }
    }

    val data = load.data
    Screen(
        "توليد كروت",
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (data != null && data.categories.isNotEmpty()) ({
            ActionBar {
                Button(
                    "توليد ${Fmt.int(vm.quantity)} كرت", { submit(data) }, Modifier.weight(1f),
                    icon = Lucide.WandSparkles, loading = run.isBusy("generate"),
                    enabled = vm.categoryId != null && vm.quantity > 0 && (vm.routerMode == "all" || vm.routers.isNotEmpty()),
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 140.dp) { d ->
            if (d.categories.isEmpty()) {
                item(key = "empty") { EmptyState(Lucide.Layers, "لا توجد فئات") }
                return@loaded
            }
            item(key = "categories") {
                Column {
                    Label("الفئة")
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        d.categories.forEach { cat -> CategoryTile(cat, cat.id == vm.categoryId) { vm.categoryId = cat.id } }
                    }
                    run.err("category_id")?.let { ErrText(it) }
                }
            }
            item(key = "quantity") {
                Panel(Lucide.Ticket, "العدد") {
                    Stepper(vm.quantity, { vm.quantity = it }, "عدد الكروت", min = 1, max = d.options.max, step = 10)
                    Spacer(Modifier.height(10.dp))
                    ChoiceRow(null, listOf(10, 50, 100, 500, 1000).filter { it <= d.options.max }, vm.quantity, { Fmt.int(it) }, { vm.quantity = it })
                    run.err("quantity")?.let { ErrText(it) }
                }
            }
            item(key = "codes") {
                Panel(Lucide.Hash, "الرمز") {
                    Preview(vm)
                    Spacer(Modifier.height(14.dp))
                    Stepper(vm.usernameLength, { vm.usernameLength = it }, "طول الرمز", min = 4, max = 32)
                    Spacer(Modifier.height(12.dp))
                    ChoiceRow("نوع الرموز", d.options.charsets.map { it.key }, vm.charset, { k -> d.options.charsets.firstOrNull { it.key == k }?.label ?: k }, { vm.charset = it })
                    Spacer(Modifier.height(12.dp))
                    Field(
                        vm.prefix, { v -> vm.prefix = v.filter { it.isLetterOrDigit() && it.code < 128 }.take(10) }, "البادئة",
                        icon = Lucide.Type, ltr = true, error = run.err("prefix"),
                    )
                }
            }
            item(key = "password") {
                Panel(Lucide.KeyRound, "كلمة المرور") {
                    ChoiceRow(null, listOf("same", "separate"), vm.passwordMode, { if (it == "same") "مثل الرمز" else "منفصلة" }, { vm.passwordMode = it })
                    if (vm.passwordMode == "separate") {
                        Spacer(Modifier.height(12.dp))
                        Stepper(vm.passwordLength, { vm.passwordLength = it }, "طول كلمة المرور", min = 3, max = 32)
                    }
                }
            }
            item(key = "short") {
                Panel(Lucide.Binary, "الرقم المختصر") {
                    ToggleRow("رقم مختصر لكل كرت", vm.withShort, { vm.withShort = it })
                    if (vm.withShort) {
                        Spacer(Modifier.height(12.dp))
                        ChoiceRow(null, listOf("random", "sequence"), vm.shortMode, { ShortModes[it] ?: it }, { vm.shortMode = it })
                        Spacer(Modifier.height(12.dp))
                        Stepper(vm.shortLength, { vm.shortLength = it }, "طول الرقم", min = d.options.shortMin, max = d.options.shortMax)
                        run.err("short_length")?.let { ErrText(it) }
                        Spacer(Modifier.height(12.dp))
                        ToggleRow("كلمة مرور مختصرة", vm.shortPass, { vm.shortPass = it })
                        if (vm.shortPass) {
                            Spacer(Modifier.height(12.dp))
                            Stepper(vm.shortPassLength, { vm.shortPassLength = it }, "طول كلمة المرور المختصرة", min = 3, max = 16)
                        }
                    }
                }
            }
            item(key = "routers") {
                Panel(Lucide.Router, "أجهزة MikroTik") {
                    if (d.routers.isNotEmpty()) {
                        ChoiceRow(null, listOf("all", "selected"), vm.routerMode, { if (it == "all") "كل الأجهزة" else "أجهزة محددة" }, { vm.routerMode = it })
                        if (vm.routerMode == "selected") {
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                d.routers.forEach { r ->
                                    val st = Status.router(c, r.status)
                                    OptionRow(r.name, r.host ?: st.label, st.color, r.id in vm.routers, multi = true) {
                                        vm.routers = if (r.id in vm.routers) vm.routers - r.id else vm.routers + r.id
                                    }
                                }
                            }
                            run.err("routers")?.let { ErrText(it) }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    ToggleRow("رفع الكروت إلى الأجهزة الآن", vm.pushNow, { vm.pushNow = it }, icon = Lucide.CloudUpload)
                }
            }
            item(key = "batch") {
                Panel(Lucide.Boxes, "الدفعة") {
                    Field(vm.batchName, { vm.batchName = it.take(120) }, "اسم الدفعة", icon = Lucide.Tag, error = run.err("batch_name"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.notes, { vm.notes = it.take(255) }, "ملاحظات", icon = Lucide.FileText, singleLine = false, minLines = 2)
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = Theme.t.label, color = Theme.c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
}

@Composable
private fun ErrText(text: String) {
    Text(text, style = Theme.t.caption, color = Theme.c.danger, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
}

@Composable
internal fun Panel(icon: ImageVector, title: String, trailing: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(icon, c.primary, size = 32.dp)
            Spacer(Modifier.width(10.dp))
            Text(title, style = Theme.t.heading, color = c.text, modifier = Modifier.weight(1f))
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                trailing()
            }
        }
        Spacer(Modifier.height(14.dp))
        content()
    }
}

/** فئة كتذكرة صغيرة ملونة: الاسم والسعر والمتاح */
@Composable
private fun CategoryTile(cat: Category, on: Boolean, onClick: () -> Unit) {
    val color = hex(cat.color)
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .width(150.dp)
            .height(104.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.5f))))
            .border(if (on) 2.5.dp else 0.dp, if (on) Color.White else Color.Transparent, shape)
            .pressable(onClick = onClick)
            .padding(14.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Text(cat.name, style = Theme.t.bodyStrong, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            FitText(Fmt.amount(cat.price), Theme.t.number, Color.White)
            Text("متاح ${Fmt.int(cat.available)}", style = Theme.t.caption, color = Color.White.copy(alpha = 0.8f))
        }
        if (on) {
            Box(Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(Lucide.Check, null, tint = color, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** معاينة رمز بالإعدادات الحالية: تتغير مع الطول ونوع الرموز والبادئة */
@Composable
private fun Preview(vm: GenerateModel) {
    val c = Theme.c
    val chars = CharsetChars[vm.charset] ?: CharsetChars.getValue("digits")
    val sample = remember(vm.usernameLength, vm.charset, vm.prefix) {
        vm.prefix + (1..vm.usernameLength.coerceIn(1, 32)).joinToString("") { chars[Random.nextInt(chars.length)].toString() }
    }
    val password = remember(sample, vm.passwordMode, vm.passwordLength) {
        if (vm.passwordMode == "same") sample else (1..vm.passwordLength.coerceIn(1, 32)).joinToString("") { Random.nextInt(10).toString() }
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.primary.copy(alpha = 0.08f)).border(1.dp, c.primary.copy(alpha = 0.25f), shape).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("معاينة", style = Theme.t.caption, color = c.textFaint)
            Text(sample, style = Theme.t.mono.copy(fontSize = 20.sp, letterSpacing = 2.sp, textDirection = TextDirection.Ltr), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (vm.passwordMode == "separate") {
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("كلمة المرور", style = Theme.t.caption, color = c.textFaint)
                Text(password, style = Theme.t.mono.copy(fontSize = 16.sp, textDirection = TextDirection.Ltr), color = c.textDim, maxLines = 1)
            }
        }
    }
}
