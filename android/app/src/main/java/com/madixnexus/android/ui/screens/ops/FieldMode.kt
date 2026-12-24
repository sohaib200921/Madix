package com.madixnexus.android.ui.screens.ops

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Picked
import com.madixnexus.android.core.field.FieldState
import com.madixnexus.android.core.field.SyncResult
import com.madixnexus.android.core.field.Visit
import com.madixnexus.android.core.net.ApiClient
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.OfflineException
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.data.StockItem
import com.madixnexus.android.data.Task
import com.madixnexus.android.ui.Every
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.ActionChip
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Chips
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.MiniAction
import com.madixnexus.android.ui.components.NoticeKind
import com.madixnexus.android.ui.components.NoticeState
import com.madixnexus.android.ui.components.Overlay
import com.madixnexus.android.ui.components.PhotoView
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchPicker
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberPhoto
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.FieldTaskR
import com.madixnexus.android.ui.nav.RouterR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.nav.TaskR
import com.madixnexus.android.ui.screens.network.Banner
import com.madixnexus.android.ui.screens.settings.decimal
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import java.io.File

/** أطول ملاحظة يقبلها الخادم */
private const val NoteMax = 2400

/** صورة الزيارة: واضحة وخفيفة على شبكة ضعيفة، وأقل من حدّي الخادم (1600 بكسل و1.1MB) */
private const val PhotoEdge = 1400
private const val PhotoMax = 450_000

private val Quantity = Regex("""\d{1,7}(\.\d{1,2})?""")

/** من يعمل على المهام في الموقع، والخادم يدعم العمل الميداني */
internal fun canField(s: Session): Boolean = s.has("field") && s.can("maintenance.work", "maintenance.manage")

/** عدد الزيارات بلفظه: زيارة واحدة، زيارتان، 3 زيارات، 11 زيارة */
internal fun visitCount(n: Int): String = when {
    n == 1 -> "زيارة واحدة"
    n == 2 -> "زيارتان"
    n % 100 in 3..10 -> "${Fmt.int(n)} زيارات"
    else -> "${Fmt.int(n)} زيارة"
}

/** الكمية كما يقبلها الخادم: خانتان بعد الفاصلة وأكبر من صفر؛ null إن لم تصلح */
internal fun cleanQty(raw: String): String? {
    val v = raw.trim().trimEnd('.').let { if (it.startsWith('.')) "0$it" else it }
    return v.takeIf { Quantity.matches(it) && (it.toDoubleOrNull() ?: 0.0) > 0 }
}

/** ما يقال بعد محاولة إرسال لم تكتمل؛ ما وصل يُعلن من جذر التطبيق */
private fun NoticeState.tell(r: SyncResult) = when {
    r.reason != null -> error(r.reason)
    r.waiting > 0 -> show("محفوظة على الجهاز، وتُرسل حين يعود الاتصال.", NoticeKind.Info)
    else -> Unit
}

// ---------------------------------------------------------------------
// مهام الفني
// ---------------------------------------------------------------------

/** الفني الميداني: مهامه محفوظة على هاتفه، وزياراته تُسجّل بلا إنترنت وتُرسل حين يعود الاتصال */
@Composable
fun FieldScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val c = Theme.c
    val st by app.field.state.collectAsState()
    LaunchedEffect(Unit) { app.field.refresh() }
    RefreshOnReturn { app.scope.launch { app.field.refresh() } }
    Every(30_000, enabled = st.offline || st.visits.any { it.refused == null }) { app.field.retry() }

    val all = st.tasks?.tasks.orEmpty()
    val (mine, rest) = remember(all) { all.partition { it.mine } }
    Screen(
        "الفني الميداني",
        subtitle = when {
            st.tasks == null -> null
            st.offline -> "آخر تحديث ${Fmt.ago(Fmt.at(st.at))}"
            else -> "المهام المفتوحة: ${Fmt.int(all.size)}"
        },
        refreshing = st.loading && st.tasks != null,
        onRefresh = {
            app.scope.launch {
                app.field.sync()
                app.field.refresh()
            }
        },
    ) {
        if (st.offline) item(key = "offline") { OfflineBanner() }
        if (st.visits.isNotEmpty()) item(key = "queue") {
            QueueCard(st) { app.scope.launch { notice.tell(app.field.sync()) } }
        }
        when {
            st.tasks == null && st.error != null -> item(key = "error") { ErrorState(st.error.orEmpty(), { app.scope.launch { app.field.refresh() } }) }
            st.tasks == null && st.offline && !st.loading -> item(key = "error") { ErrorState("لا مهام محفوظة على هذا الجهاز", { app.scope.launch { app.field.refresh() } }) }
            st.tasks == null -> items(4, key = { "wait-$it" }) { Skeleton(height = 112.dp) }
            all.isEmpty() -> item(key = "none") { EmptyState(Lucide.MapPinCheck, "لا مهام مفتوحة") }
            else -> {
                if (mine.isNotEmpty()) {
                    if (rest.isNotEmpty()) item(key = "mine") { SectionTitle("مهامي") { Tag(Fmt.int(mine.size), c.primary) } }
                    items(mine, key = { it.id }) { t -> TaskItem(t, Modifier, pending = st.visits.count { it.task == t.id }) { nav.navigate(FieldTaskR(t.id)) } }
                }
                if (rest.isNotEmpty()) {
                    if (mine.isNotEmpty()) item(key = "rest") { SectionTitle("باقي المهام") { Tag(Fmt.int(rest.size), c.textDim) } }
                    items(rest, key = { it.id }) { t -> TaskItem(t, Modifier, pending = st.visits.count { it.task == t.id }) { nav.navigate(FieldTaskR(t.id)) } }
                }
            }
        }
    }
}

@Composable
private fun OfflineBanner() = Banner(Lucide.CloudOff, "دون اتصال · الحفظ على الجهاز", Theme.c.warning)

/** كل ما ينتظر الإرسال من كل المهام */
@Composable
private fun QueueCard(st: FieldState, onSync: () -> Unit) {
    val c = Theme.c
    val nav = LocalNav.current
    Glass(Modifier.fillMaxWidth(), tint = c.warning) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.CloudUpload, c.warning, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("بانتظار المزامنة", style = Theme.t.heading, color = c.text)
                Text(visitCount(st.visits.size), style = Theme.t.caption, color = c.textDim)
            }
        }
        Spacer(Modifier.height(6.dp))
        st.visits.forEachIndexed { i, v ->
            if (i > 0) Hairline()
            VisitRow(v, titled = true, enabled = !st.syncing, onOpen = { nav.navigate(FieldTaskR(v.task)) })
        }
        Spacer(Modifier.height(8.dp))
        Button("مزامنة الآن", onSync, Modifier.fillMaxWidth(), icon = Lucide.RefreshCw, loading = st.syncing, height = 48.dp)
    }
}

/** زيارة على الجهاز: صورتها وملاحظتها وقطعتها، وسبب رفضها إن رُفضت، وحذف النسخة المحلية */
@Composable
private fun VisitRow(v: Visit, titled: Boolean, enabled: Boolean, onOpen: (() -> Unit)? = null, onEdit: (() -> Unit)? = null) {
    val app = LocalApp.current
    val c = Theme.c
    var ask by remember { mutableStateOf(false) }
    val bytes by produceState<ByteArray?>(null, v.receipt) { value = if (v.photo) app.field.photo(v.receipt) else null }
    val image = rememberPhoto(bytes, 200)
    Column(
        Modifier.fillMaxWidth().then(if (onOpen != null) Modifier.pressable(onClick = onOpen) else Modifier).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (image != null) {
                Image(image, "صورة من الموقع", Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
            } else {
                IconOrb(if (v.note.isBlank()) Lucide.Package else Lucide.NotebookPen, if (v.refused != null) c.danger else c.warning, size = 48.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val head = if (titled) v.title.ifBlank { "#${v.task}" } else v.note.ifBlank { if (v.item > 0) "قطعة مستخدمة" else "صورة من الموقع" }
                Text(head, style = if (titled) Theme.t.bodyStrong else Theme.t.body, color = c.text, maxLines = if (titled) 2 else 4, overflow = TextOverflow.Ellipsis)
                Text(Fmt.ago(Fmt.at(v.at)), style = Theme.t.caption, color = c.textDim)
            }
            Spacer(Modifier.width(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onEdit != null) MiniAction(Lucide.Pencil, "تعديل", c.primary, enabled = enabled, onClick = onEdit)
                MiniAction(Lucide.Trash2, "حذف", c.danger, enabled = enabled) { ask = true }
            }
        }
        if (titled && v.note.isNotBlank()) Text(v.note, style = Theme.t.body, color = c.textDim, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (v.item > 0) PartLine(v.itemName, "${v.qty} ${unitLabel(v.unit)}")
        v.refused?.let { reason ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.TriangleAlert, null, tint = c.danger, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(reason, style = Theme.t.label, color = c.danger)
            }
        }
    }
    if (ask) Confirm("حذف هذه النسخة المحلية فقط؟", "الزيارة لم تصل الخادم، وحذفها من الجهاز نهائي.", confirm = "حذف", danger = true, onDismiss = { ask = false }) {
        ask = false
        app.scope.launch { app.field.remove(v.receipt) }
    }
}

/** قطعة صُرفت في زيارة: اسمها كاملاً وكميتها في طرف السطر */
@Composable
internal fun PartLine(name: String, amount: String) {
    val c = Theme.c
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surfaceHigh).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Package, null, tint = c.info, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(name, style = Theme.t.label, color = c.text, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(amount, style = Theme.t.label, color = c.info, maxLines = 1)
    }
}

// ---------------------------------------------------------------------
// مهمة واحدة وتسجيل زيارة لها
// ---------------------------------------------------------------------

/** الزيارة قيد الكتابة: مسودتها تُحفظ على الجهاز مع كل تعديل، فلا تضيع إن أُغلق التطبيق أو أخذت الكاميرا ذاكرته */
internal class VisitModel(private val app: AppContainer, private val task: Long) : ViewModel() {
    var note by mutableStateOf("")
        private set
    var item by mutableStateOf<StockItem?>(null)
        private set
    var qty by mutableStateOf("1")
        private set
    var photo by mutableStateOf<ByteArray?>(null)
        private set
    /** تجهيز صورة اختيرت للتو */
    var preparing by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    private var ready = false
    private var keeper: Job? = null

    val blank: Boolean get() = note.isBlank() && item == null && photo == null
    val valid: Boolean get() = !blank && !preparing && (item == null || cleanQty(qty) != null)

    init {
        viewModelScope.launch {
            app.field.draft(task)?.let { (v, p) -> if (blank) fill(v, p) }
            ready = true
        }
    }

    private fun fill(v: Visit, p: ByteArray?) {
        note = v.note
        item = if (v.item > 0) StockItem(v.item, v.itemName, v.unit) else null
        qty = v.qty.ifBlank { "1" }
        photo = p
    }

    fun note(v: String) { note = v.take(NoteMax); keep() }

    fun qty(v: String) { qty = decimal(v, 7); keep() }

    fun item(v: StockItem?) {
        if (v?.id != item?.id) qty = "1"
        item = v
        keep()
    }

    fun photo(v: ByteArray?) {
        photo = v
        app.scope.launch { app.field.saveDraftPhoto(task, v) }
    }

    /** تصغير الصورة الملتقطة أو المختارة؛ يرجع سبب التعذّر */
    fun pick(context: Context, uri: Uri, done: (Throwable?) -> Unit = {}) {
        if (preparing) return
        preparing = true
        app.scope.launch {
            val r = runCatching { Picked.image(context.applicationContext, uri, "photo", PhotoEdge, PhotoMax).bytes }
            r.onSuccess { photo(it) }
            preparing = false
            done(r.exceptionOrNull())
        }
    }

    private fun draft() = Visit(task = task, note = note, item = item?.id ?: 0, itemName = item?.name.orEmpty(), unit = item?.unit.orEmpty(), qty = if (item != null) qty else "")

    private fun keep() {
        if (!ready) return
        keeper?.cancel()
        keeper = app.scope.launch {
            delay(350)
            app.field.saveDraft(task, draft())
        }
    }

    private suspend fun reset() {
        keeper?.cancel()
        fill(Visit(), null)
        app.field.saveDraft(task, Visit(task = task))
        app.field.saveDraftPhoto(task, null)
    }

    /** الحفظ على الجهاز أولاً ثم الإرسال، ويكتمل ولو أُغلقت الصفحة. [failed] سبب تعذّر الحفظ نفسه */
    fun save(title: String, actor: String, failed: (Throwable) -> Unit, after: (SyncResult) -> Unit) {
        if (saving || !valid) return
        saving = true
        val v = draft().copy(
            receipt = ApiClient.idempotencyKey(), title = title, actor = actor, note = note.trim(),
            qty = if (item != null) cleanQty(qty).orEmpty() else "", photo = photo != null, at = System.currentTimeMillis(),
        )
        app.scope.launch {
            val error = runCatching { app.field.add(v, photo) }.exceptionOrNull()
            if (error == null) reset()
            saving = false
            if (error != null) failed(error) else after(app.field.sync(again = false))
        }
    }

    /** زيارة رفضها الخادم ترجع إلى النموذج لتُصحّح؛ لم تُسجّل هناك، فتُحفظ بعد التعديل برقم جديد */
    fun edit(v: Visit) {
        if (!blank) return
        app.scope.launch {
            val p = if (v.photo) app.field.photo(v.receipt) else null
            fill(v, p)
            app.field.saveDraft(task, draft())
            app.field.saveDraftPhoto(task, p)
            app.field.remove(v.receipt)
        }
    }
}

/** مهمة في الموقع: المكان والاتصال والتفاصيل من المحفوظ على الجهاز، وتسجيل زيارة بملاحظة وصورة وقطعة */
@Composable
fun FieldTaskScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val notice = LocalNotice.current
    val c = Theme.c
    val s by app.session.state.collectAsState()
    val st by app.field.state.collectAsState()
    val vm: VisitModel = viewModel(key = "visit:$id") { VisitModel(app, id) }
    val listed = st.tasks?.tasks?.firstOrNull { it.id == id }
    // آخر ما عُرف عنها: التحديث يستبدل القائمة، والمكتوب في النموذج لا يختفي معها
    var known by remember { mutableStateOf<Task?>(null) }
    var gone by remember { mutableStateOf(false) }
    if (listed != null && known != listed) SideEffect { known = listed; gone = false }
    val t = listed ?: known
    val visits = st.visits.filter { it.task == id }

    LaunchedEffect(Unit) { app.field.refresh() }
    RefreshOnReturn { app.scope.launch { app.field.refresh() } }
    Every(30_000, enabled = st.offline || visits.any { it.refused == null }) { app.field.retry() }
    // مفتوحة من صفحة المهمة ولم تتسع لها القائمة المنزّلة، أو أُغلقت أو أُسندت لغيره
    LaunchedEffect(listed == null, st.tasks != null, st.loading, st.offline) {
        if (listed != null || st.tasks == null || st.loading || st.offline) return@LaunchedEffect
        try {
            val d = app.repo.task(id)
            if (isOpen(d.task) && d.can.work) app.field.include(d.task) else gone = true
        } catch (_: ApiException) {
            gone = true
        } catch (_: OfflineException) {
        }
    }

    Screen(
        t?.title ?: "المهمة",
        subtitle = t?.let { x -> "#$id · " + (st.tasks?.types?.firstOrNull { it.key == x.type }?.label ?: x.type) },
        refreshing = st.loading && t != null,
        onRefresh = {
            app.scope.launch {
                app.field.sync()
                app.field.refresh()
            }
        },
        actions = {
            if (!st.offline) RoundIcon(Lucide.FileText, { nav.navigate(TaskR(id)) { popUpTo<TaskR> { inclusive = true } } }, label = "تفاصيل المهمة")
        },
        bottomBar = {
            if (t != null && !gone) ActionBar {
                Button(
                    "حفظ الزيارة",
                    {
                        vm.save(t.title, st.tasks?.actor.orEmpty(), failed = { notice.error("تعذّر الحفظ على الجهاز. تحقق من المساحة الفارغة.") }) { notice.tell(it) }
                    },
                    Modifier.weight(1f), icon = Lucide.Save, loading = vm.saving, enabled = vm.valid,
                )
            }
        },
    ) {
        if (st.offline) item(key = "offline") { OfflineBanner() }
        when {
            gone -> item(key = "gone") { Banner(Lucide.CircleStop, "المهمة مغلقة أو لم تعد مسندة إليك", c.danger) }
            t == null && st.error != null -> item(key = "error") { ErrorState(st.error.orEmpty(), { app.scope.launch { app.field.refresh() } }) }
            t == null && st.offline && !st.loading -> item(key = "error") { ErrorState("المهمة غير محفوظة على هذا الجهاز", { app.scope.launch { app.field.refresh() } }) }
            t == null -> items(3, key = { "wait-$it" }) { Skeleton(height = 130.dp) }
        }
        if (t != null) {
            item(key = "people") {
                TaskPeople(
                    t, canSub = !st.offline && s.can("subscribers.view"), canRouter = !st.offline && s.can("routers.view"), tech = !t.mine,
                    onSubscriber = { nav.navigate(SubscriberR(it)) }, onRouter = { nav.navigate(RouterR(it)) },
                )
            }
            val text = t.description?.trim().orEmpty()
            if (text.isNotEmpty() || t.priority != "normal" || t.dueOn != null) item(key = "desc") {
                Glass(Modifier.fillMaxWidth()) {
                    Chips {
                        Status.task(c, t.status).let { Tag(it.label, it.color) }
                        if (t.priority != "normal") Status.priority(c, t.priority).let { Tag(it.label, it.color, icon = Lucide.Flame) }
                        if (t.dueOn != null) Tag(dueText(t.dueOn), if (t.late) c.danger else c.textDim, icon = Lucide.CalendarClock)
                    }
                    if (text.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(text, style = Theme.t.body, color = c.text)
                    }
                }
            }
            if (!gone) {
                item(key = "form-title") { SectionTitle("زيارة جديدة") }
                item(key = "form") { VisitForm(vm, id, st.tasks?.items.orEmpty()) }
            }
        }
        if (visits.isNotEmpty()) {
            item(key = "queue-title") {
                SectionTitle("بانتظار المزامنة") {
                    ActionChip("مزامنة الآن", Lucide.RefreshCw, { app.scope.launch { notice.tell(app.field.sync()) } }, enabled = !st.syncing)
                }
            }
            item(key = "queue") {
                Glass(Modifier.fillMaxWidth(), tint = c.warning, padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                    visits.forEachIndexed { i, v ->
                        if (i > 0) Hairline()
                        // المرفوضة تُعدّل حين يكون النموذج فارغاً، فلا تمحو ما كُتب فيه
                        VisitRow(v, titled = false, enabled = !st.syncing, onEdit = if (v.refused != null && vm.blank && !gone) ({ vm.edit(v) }) else null)
                    }
                }
            }
        }
    }
}

/** نموذج الزيارة: صورة من الكاميرا أو المعرض، وملاحظات، وقطعة من المخزون مع كميتها */
@Composable
private fun VisitForm(vm: VisitModel, task: Long, stock: List<StockItem>) {
    val context = LocalContext.current
    val notice = LocalNotice.current
    val c = Theme.c
    val shot = remember(task) { File(File(context.cacheDir, "camera").apply { mkdirs() }, "visit-$task.jpg") }
    var full by rememberSaveable { mutableStateOf(false) }
    fun picked(uri: Uri, temp: Boolean) = vm.pick(context, uri) { e ->
        if (temp) shot.delete()
        if (e != null) notice.error(e.friendly())
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && shot.length() > 0) picked(Uri.fromFile(shot), temp = true)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) picked(uri, temp = false) }
    val image = rememberPhoto(vm.photo, 900)

    Glass(Modifier.fillMaxWidth()) {
        Text("صورة من الموقع", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        val shape = RoundedCornerShape(18.dp)
        if (vm.photo == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PhotoSource(Lucide.Camera, "الكاميرا", vm.preparing, Modifier.weight(1f)) {
                    val opened = runCatching { camera.launch(FileProvider.getUriForFile(context, context.packageName + ".files", shot)) }
                    if (opened.isFailure) notice.error("لا يوجد تطبيق كاميرا على هذا الجهاز.")
                }
                PhotoSource(Lucide.Images, "المعرض", vm.preparing, Modifier.weight(1f)) {
                    gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().height(200.dp).clip(shape).background(c.surfaceHigh).pressable { full = true }) {
                if (image != null) Image(image, "صورة من الموقع", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) { Overlay(Lucide.Trash2, "إزالة الصورة") { vm.photo(null) } }
            }
        }
        Spacer(Modifier.height(14.dp))
        Field(vm.note, vm::note, "ملاحظات الزيارة", icon = Lucide.NotebookPen, singleLine = false, minLines = 4)
        Spacer(Modifier.height(14.dp))
        val none = remember { StockItem(0, "بدون قطعة") }
        val item = vm.item
        SearchPicker(
            "قطعة مستخدمة", listOf(none) + stock, item?.let { x -> stock.firstOrNull { it.id == x.id } ?: x } ?: none, { it.name }, { vm.item(it.takeIf { x -> x.id > 0 }) },
            icon = Lucide.Package, detail = { if (it.id > 0) "${Fmt.num(it.quantity)} ${unitLabel(it.unit)}" else null }, value = { it.name },
        )
        AnimatedVisibility(item != null) {
            Column(Modifier.padding(top = 14.dp)) {
                Field(
                    vm.qty, vm::qty, "الكمية", icon = Lucide.Hash, keyboard = KeyboardType.Decimal, ltr = true,
                    error = if (vm.qty.isNotBlank() && cleanQty(vm.qty) == null) "الكمية غير صحيحة." else null,
                    trailing = { Text(unitLabel(item?.unit.orEmpty()), style = Theme.t.label, color = c.textDim) },
                )
                val have = stock.firstOrNull { it.id == item?.id }?.quantity
                if (have != null && (vm.qty.toDoubleOrNull() ?: 0.0) > have) {
                    Text("المتوفر في المخزون: ${Fmt.num(have)} ${unitLabel(item?.unit.orEmpty())}", style = Theme.t.caption, color = c.warning, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
                }
            }
        }
    }
    vm.photo?.takeIf { full }?.let { PhotoView(it, "visit-$task.jpg") { full = false } }
}

/** مصدر الصورة: زر كبير يسهل لمسه في الموقع */
@Composable
private fun PhotoSource(icon: ImageVector, label: String, busy: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.height(104.dp).clip(shape).background(c.surfaceHigh).border(1.dp, c.stroke, shape).pressable(enabled = !busy, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(24.dp), color = c.primary, strokeWidth = 2.dp)
        else IconOrb(icon, c.primary, size = 44.dp)
        Spacer(Modifier.height(8.dp))
        Text(label, style = Theme.t.label, color = c.text)
    }
}
