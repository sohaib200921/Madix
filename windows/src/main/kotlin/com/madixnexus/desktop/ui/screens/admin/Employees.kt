package com.madixnexus.desktop.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.data.Employee
import com.madixnexus.desktop.data.EmployeeOptions
import com.madixnexus.desktop.data.PermGroup
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionBar
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Chips
import com.madixnexus.desktop.ui.components.ChoiceRow
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.FitLine
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.SettingRow
import com.madixnexus.desktop.ui.components.Switch
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.TileShape
import com.madixnexus.desktop.ui.components.cells
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.iconPlate
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.EmployeeFormR
import com.madixnexus.desktop.ui.notify.label
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.OptionRow
import com.madixnexus.desktop.ui.screens.settings.Contact
import com.madixnexus.desktop.ui.screens.settings.ContactBox
import com.madixnexus.desktop.ui.screens.settings.ContactDialog
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.over
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

// ---------------------------------------------------------------------
// الموظفون
// ---------------------------------------------------------------------

@Composable
fun EmployeesScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val (state, loader) = rememberLoader("employees") { app.repo.employees().items }
    val load by state
    RefreshOnReturn { loader.refresh(silent = true) }
    Screen(
        "الموظفون", subtitle = load.data?.let { "${Fmt.int(it.size)} موظف" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { RoundIcon(Lucide.UserPlus, { nav.navigate(EmployeeFormR()) }, tint = c.primary, label = "إضافة موظف") },
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 96.dp) { list ->
            if (list.isEmpty()) item(key = "empty") { EmptyState(Lucide.Users, "لا يوجد موظفون") }
            cells(list, key = { it.id }) { e -> EmployeeCard(e) { nav.navigate(EmployeeFormR(e.id)) } }
        }
    }
}

/** الحرفان الأولان من الاسم لصورة الموظف */
internal fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1) }.ifBlank { "؟" }

/** الحرفان على قرص زجاج أزرق، وللمالك بلون التاج */
@Composable
fun Avatar(name: String, owner: Boolean = false, size: Dp = 46.dp) {
    val tint = if (owner) Theme.c.warning else Theme.c.primary
    Box(Modifier.size(size).iconPlate(tint, CircleShape), contentAlignment = Alignment.Center) {
        FitLine(initials(name), Theme.t.heading.copy(fontSize = (size.value * 0.36f).sp, lineHeight = (size.value * 0.5f).sp), tint)
    }
}

@Composable
private fun EmployeeCard(e: Employee, onClick: () -> Unit) {
    val c = Theme.c
    val disabled = e.status == "disabled"
    Glass(Modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(22.dp), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Avatar(e.name, e.isOwner)
                if (e.isOwner) {
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape).background(c.raised).padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Lucide.Crown, null, tint = c.warning, modifier = Modifier.size(12.dp)) }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.name, style = Theme.t.bodyStrong, color = if (disabled) c.textFaint else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (e.self) {
                        Spacer(Modifier.width(6.dp))
                        Tag("أنت", c.primary)
                    }
                }
                Text(Fmt.ltr("@${e.username}"), style = Theme.t.caption, color = c.textDim, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Tag(e.role.ifBlank { "صلاحيات مخصصة" }, if (e.isOwner) c.warning else c.info)
                Spacer(Modifier.height(4.dp))
                Text(e.lastLoginAt?.let { Fmt.ago(it) } ?: "لم يدخل بعد", style = Theme.t.caption, color = c.textFaint)
            }
        }
        Spacer(Modifier.height(10.dp))
        Chips {
            if (disabled) Tag("موقوف", c.danger, icon = Lucide.Ban)
            if (!e.isOwner) Tag("${Fmt.int(e.permCount)} صلاحية", c.textDim, icon = Lucide.KeyRound)
            if (e.routerScope == "selected") Tag("${Fmt.int(e.routerCount)} جهاز", c.textDim, icon = Lucide.Router)
            if (e.twoFactor) Tag("تحقق بخطوتين", c.success, icon = Lucide.ShieldCheck)
            if (e.appCount > 0) Tag("${Fmt.int(e.appCount)}", c.violet, icon = Lucide.Smartphone)
        }
    }
}

// ---------------------------------------------------------------------
// إضافة موظف أو تعديله: البيانات، الدور، الصلاحيات، ونطاق الأجهزة
// ---------------------------------------------------------------------

private data class EmpData(val options: EmployeeOptions, val employee: Employee?)

class EmployeeFormModel : ViewModel() {
    var ready = false
    var name by mutableStateOf("")
    var username by mutableStateOf("")
    var phone by mutableStateOf("")
    var email by mutableStateOf("")
    var status by mutableStateOf("active")
    var preset by mutableStateOf<String?>(null)
    var permissions by mutableStateOf(setOf<String>())
    var scope by mutableStateOf("all")
    var routers by mutableStateOf(setOf<Long>())
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")
}

@Composable
fun EmployeeFormScreen(id: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val vm: EmployeeFormModel = viewModel(key = "employee-form:$id") { EmployeeFormModel() }
    val (state, loader) = rememberLoader("employee-form:$id") {
        coroutineScope {
            val o = async { app.repo.employeeOptions() }
            val e = async { id?.let { app.repo.employee(it).employee } }
            EmpData(o.await(), e.await())
        }
    }
    val load by state
    var danger by rememberSaveable { mutableStateOf<String?>(null) }
    var contact by remember { mutableStateOf<Contact?>(null) }

    LaunchedEffect(load.data) {
        val d = load.data ?: return@LaunchedEffect
        if (vm.ready) return@LaunchedEffect
        vm.ready = true
        d.employee?.let { e ->
            vm.name = e.name
            vm.username = e.username
            vm.phone = e.phone.orEmpty()
            vm.email = e.email.orEmpty()
            vm.status = e.status
            vm.preset = e.rolePreset
            vm.permissions = e.permissions.toSet()
            vm.scope = e.routerScope
            vm.routers = e.routers.toSet()
        }
    }

    val emp = load.data?.employee
    val owner = emp?.isOwner == true
    val self = emp?.self == true

    fun save() {
        val body = buildMap<String, Any?> {
            put("name", vm.name.trim())
            put("username", vm.username.trim())
            // رقم المستخدم نفسه وبريده يتغيّران برموز التحقق لا مع الحفظ
            if (emp?.contactLocked != true) {
                put("phone", vm.phone.trim().ifBlank { null })
                put("email", vm.email.trim().ifBlank { null })
            }
            put("status", vm.status)
            put("role_preset", vm.preset)
            put("router_scope", vm.scope)
            put("permissions", vm.permissions.toList())
            if (vm.scope == "selected") put("routers", vm.routers.toList())
            if (vm.password.isNotEmpty()) {
                put("password", vm.password)
                put("password_confirmation", vm.confirm)
            }
        }
        run.run(key = "save", onDone = { nav.popBackStack() }) { app.repo.employeeSave(id, body) }
    }

    Screen(
        if (id == null) "موظف جديد" else emp?.name ?: "الموظف",
        subtitle = emp?.let { Fmt.ltr("@${it.username}") },
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        bottomBar = if (load.data != null) ({
            ActionBar {
                Button(
                    if (id == null) "إضافة الموظف" else "حفظ", { save() }, Modifier.weight(1f), icon = Lucide.Save, loading = run.isBusy("save"),
                    enabled = vm.name.isNotBlank() && vm.username.isNotBlank() && (id != null || vm.password.length >= 8),
                )
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 130.dp) { d ->
            if (emp != null) item(key = "head") { Header(emp) }
            item(key = "info") {
                Glass(Modifier.fillMaxWidth()) {
                    Field(vm.name, { vm.name = it.take(120) }, "الاسم", icon = Lucide.User, error = run.err("name"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.username, { v -> vm.username = v.filterNot { it.isWhitespace() }.take(60) }, "اسم الدخول", icon = Lucide.UserCog, ltr = true, error = run.err("username"))
                    Spacer(Modifier.height(12.dp))
                    if (emp?.contactLocked == true) {
                        ContactBox(Contact.Phone, vm.phone) { contact = Contact.Phone }
                        Spacer(Modifier.height(12.dp))
                        ContactBox(Contact.Email, vm.email) { contact = Contact.Email }
                    } else {
                        Field(vm.phone, { vm.phone = it.take(30) }, "الهاتف", icon = Lucide.Phone, keyboard = KeyboardType.Phone, ltr = true, error = run.err("phone"))
                        Spacer(Modifier.height(12.dp))
                        Field(vm.email, { vm.email = it.trim().take(120) }, "البريد", icon = Lucide.Mail, keyboard = KeyboardType.Email, ltr = true, error = run.err("email"))
                    }
                }
            }
            item(key = "password") {
                Glass(Modifier.fillMaxWidth()) {
                    Field(vm.password, { vm.password = it.take(100) }, if (id == null) "كلمة المرور" else "كلمة مرور جديدة", icon = Lucide.KeyRound, password = true, error = run.err("password"))
                    Spacer(Modifier.height(12.dp))
                    Field(vm.confirm, { vm.confirm = it.take(100) }, "تأكيد كلمة المرور", icon = Lucide.KeyRound, password = true)
                }
            }
            if (!owner) {
                if (!self) item(key = "status") {
                    Glass(Modifier.fillMaxWidth()) {
                        ChoiceRow("الحالة", listOf("active", "disabled"), vm.status, { if (it == "active") "نشط" else "موقوف" }, { vm.status = it }, color = { if (it == "disabled") c.danger else c.success })
                    }
                }
                item(key = "role") {
                    Glass(Modifier.fillMaxWidth()) {
                        val presets = d.options.presets
                        ChoiceRow(
                            "الدور", presets.map { it.key } + "", vm.preset ?: "",
                            { k -> presets.firstOrNull { it.key == k }?.label ?: "مخصص" },
                            { k ->
                                vm.preset = k.ifBlank { null }
                                presets.firstOrNull { it.key == k }?.let { p -> vm.permissions = p.permissions.toSet() }
                            },
                        )
                    }
                }
                item(key = "perms-title") {
                    SectionTitle("الصلاحيات") { Text("${Fmt.int(vm.permissions.size)}", style = Theme.t.label, color = c.textDim) }
                }
                items(d.options.groups, key = { "g${it.label}" }) { g ->
                    PermissionGroup(g, vm.permissions) { next ->
                        vm.permissions = next
                        vm.preset = d.options.presets.firstOrNull { it.permissions.toSet() == next }?.key
                    }
                }
                item(key = "routers") {
                    Glass(Modifier.fillMaxWidth()) {
                        ChoiceRow("أجهزة MikroTik", listOf("all", "selected"), vm.scope, { if (it == "all") "كل الأجهزة" else "أجهزة محددة" }, { vm.scope = it })
                        if (vm.scope == "selected") {
                            Spacer(Modifier.height(12.dp))
                            if (d.options.routers.isEmpty()) EmptyState(Lucide.Router, "لا توجد أجهزة")
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                d.options.routers.forEach { r ->
                                    OptionRow(r.name, null, c.info, r.id in vm.routers, multi = true) {
                                        vm.routers = if (r.id in vm.routers) vm.routers - r.id else vm.routers + r.id
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (emp != null && !self && !owner) item(key = "danger") {
                Glass(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    SettingRow(Lucide.LogOut, "إنهاء كل الجلسات", tint = c.warning, onClick = { danger = "logout" })
                    if (emp.twoFactor) SettingRow(Lucide.ShieldAlert, "إلغاء التحقق بخطوتين", tint = c.warning, onClick = { danger = "2fa" })
                    SettingRow(Lucide.Trash2, "حذف الموظف", tint = c.danger, onClick = { danger = "delete" })
                }
            }
        }
    }

    contact?.let { kind ->
        ContactDialog(kind, onDismiss = { contact = null }) { if (kind == Contact.Phone) vm.phone = it else vm.email = it }
    }
    val e = emp ?: return
    danger?.let { op ->
        val (question, verb) = when (op) {
            "logout" -> "إنهاء كل جلسات ${e.name}؟" to "إنهاء"
            "2fa" -> "إلغاء التحقق بخطوتين لـ ${e.name}؟" to "إلغاء"
            else -> "حذف ${e.name} نهائياً؟" to "حذف"
        }
        Confirm(question, confirm = verb, danger = true, onDismiss = { danger = null }) {
            danger = null
            run.run(key = op, onDone = { if (op == "delete") nav.popBackStack() else loader.refresh(silent = true) }) {
                when (op) {
                    "logout" -> app.repo.employeeLogout(e.id)
                    "2fa" -> app.repo.employeeReset2fa(e.id)
                    else -> app.repo.employeeDelete(e.id)
                }
            }
        }
    }
}

@Composable
private fun Header(e: Employee) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(e.name, e.isOwner, size = 58.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Chips {
                Tag(e.role.ifBlank { "صلاحيات مخصصة" }, if (e.isOwner) c.warning else c.info, icon = if (e.isOwner) Lucide.Crown else null)
                if (e.twoFactor) Tag("تحقق بخطوتين", c.success, icon = Lucide.ShieldCheck)
            }
            Spacer(Modifier.height(6.dp))
            Text(e.lastLoginAt?.let { "آخر دخول ${Fmt.ago(it)}" } ?: "لم يدخل بعد", style = Theme.t.caption, color = c.textDim)
        }
    }
}

/** مجموعة صلاحيات قابلة للطي: عدّاد، وتحديد الكل، ثم البنود */
@Composable
private fun PermissionGroup(g: PermGroup, selected: Set<String>, onChange: (Set<String>) -> Unit) {
    val c = Theme.c
    var open by rememberSaveable(g.label) { mutableStateOf(false) }
    val keys = g.items.map { it.key }
    val count = keys.count { it in selected }
    val all = count == keys.size && keys.isNotEmpty()
    val arrow by animateFloatAsState(if (open) 180f else 0f, label = "arrow")
    val shape = TileShape
    Column(Modifier.fillMaxWidth().glass(shape, tint = if (count > 0) c.primary else Color.Unspecified, shade = false).clip(shape)) {
        Row(Modifier.fillMaxWidth().pressable(haptic = false) { open = !open }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(g.label, style = Theme.t.bodyStrong, color = c.text)
                Text("${Fmt.int(count)} من ${Fmt.int(keys.size)}", style = Theme.t.caption, color = if (count > 0) c.primary else c.textFaint)
            }
            Spacer(Modifier.width(10.dp))
            Switch(all, { on -> onChange(if (on) selected + keys else selected - keys.toSet()) })
            Spacer(Modifier.width(8.dp))
            Icon(Lucide.ChevronDown, null, tint = c.textFaint, modifier = Modifier.size(18.dp).rotate(arrow))
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) {
                g.items.forEach { p ->
                    val on = p.key in selected
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable(haptic = false) { onChange(if (on) selected - p.key else selected + p.key) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val mark = RoundedCornerShape(7.dp)
                        Box(
                            Modifier.size(20.dp).clip(mark).background(if (on) c.primary else Color.Transparent).border(1.5.dp, if (on) c.primary else c.strokeStrong, mark),
                            contentAlignment = Alignment.Center,
                        ) { if (on) Icon(Lucide.Check, null, tint = over(c.primary), modifier = Modifier.size(14.dp)) }
                        Spacer(Modifier.width(12.dp))
                        Text(p.label, style = Theme.t.body, color = if (on) c.text else c.textDim)
                    }
                }
            }
        }
    }
}
