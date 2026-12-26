package com.madixnexus.android.ui.widget

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.os.BundleCompat
import com.madixnexus.android.MainActivity
import com.madixnexus.android.R
import com.madixnexus.android.ui.notify.app
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.push.pushOwner
import com.madixnexus.android.core.store.Session
import com.madixnexus.android.core.store.SessionStore
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.Repo
import com.madixnexus.android.ui.notify.Landing
import com.madixnexus.android.ui.notify.Notices
import com.madixnexus.android.ui.notify.PushJob
import com.madixnexus.android.ui.notify.PushReceiver
import com.madixnexus.android.ui.theme.dayDesign
import com.madixnexus.android.ui.theme.nightDesign
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import kotlin.math.sqrt

/**
 * بطاقات الشاشة الرئيسية كلها: ما وصل من الخادم آخر مرة، ومتى تتحدث، ورسمها بكل مقاس يطلبه مشغّل الهاتف.
 * تتحدث كل ربع ساعة، وعند كل تغيير في التطبيق أو إشعار يصل، وبزرها.
 */
class Widgets(
    private val context: Context,
    private val session: SessionStore,
    private val repo: Repo,
    private val scope: CoroutineScope,
    private val changes: SharedFlow<Unit>,
) {
    private val _state = MutableStateFlow(WidgetState())
    val state: StateFlow<WidgetState> = _state

    private val manager: AppWidgetManager? = AppWidgetManager.getInstance(context)
    private val file = File(context.noBackupFilesDir, "widgets.json")
    private val asking = Mutex()
    private val drawing = Mutex()
    private val adopting = Mutex()
    private var owner: String? = null
    @Volatile private var asked = 0L

    /** ما يغيّر شكل البطاقات من إعدادات التطبيق */
    private data class Look(val owner: String?, val supported: Boolean, val network: String, val theme: ThemeMode, val day: String, val night: String, val clear: Boolean)

    private fun look(s: Session) = Look(s.pushOwner(), s.has("widget"), s.network?.name.orEmpty(), s.theme, s.dayDesign.key, s.nightDesign.key, s.widgetClear)

    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch {
            session.state.filter { it.loaded }.map(::look).distinctUntilChanged().collect {
                adopt(it)
                if (it.owner != null && it.supported && placed()) refresh() else render()
            }
        }
        // بيع أو تنبيه أو مزامنة: الأرقام تلحق بها، ومرة واحدة لما يتتابع منها
        scope.launch {
            changes.debounce(3_000).collect {
                if (!placed()) return@collect
                // الخادم يحفظ جوابه ثواني: ما يُسأل قبلها يعود قديماً
                delay((asked + FRESH - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                refresh()
            }
        }
    }

    /** الجلسة حُمّلت للتو في الخلفية: لا يُرسم «سجّل الدخول» قبل أن تُقرأ */
    internal suspend fun ready() = adopt(look(session.current))

    private suspend fun adopt(l: Look) = adopting.withLock {
        val saved = if (l.owner == null) null else if (owner == l.owner) null else load()?.takeIf { it.owner == l.owner }
        if (l.owner == null) withContext(Dispatchers.IO) { file.delete() }
        val kept = _state.value.takeIf { owner == l.owner }
        owner = l.owner
        _state.value = WidgetState(l.owner != null, l.supported, l.network, saved?.data ?: kept?.data, saved?.at ?: kept?.at ?: 0, kept?.stale ?: false)
    }

    private suspend fun load(): WidgetSaved? = withContext(Dispatchers.IO) {
        try {
            AppJson.decodeFromString(WidgetSaved.serializer(), file.readText())
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /** يسأل الخادم ثم يرسم. بلا اتصال تبقى الأرقام السابقة ومعها وقتها */
    suspend fun refresh() {
        asking.withLock {
            val s = session.current
            val who = s.pushOwner()
            if (who != null && s.has("widget")) {
                asked = SystemClock.elapsedRealtime()
                try {
                    val data = repo.widget()
                    if (session.current.pushOwner() == who) {
                        val at = System.currentTimeMillis()
                        _state.value = _state.value.copy(signedIn = true, supported = true, data = data, at = at, stale = false, network = data.network.ifBlank { s.network?.name.orEmpty() })
                        withContext(Dispatchers.IO) {
                            val _ = runCatching { file.writeText(AppJson.encodeToString(WidgetSaved.serializer(), WidgetSaved(who, at, data))) }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _state.value = _state.value.copy(stale = true)
                }
            }
        }
        render()
    }

    /** زر التحديث: يدور حتى يصل الجواب */
    internal suspend fun tapped() {
        spin(true)
        try {
            refresh()
        } finally {
            spin(false)
        }
    }

    private fun spin(on: Boolean) = ids(WidgetKind.Network).forEach { id ->
        val v = RemoteViews(context.packageName, R.layout.widget).apply { setViewVisibility(R.id.widget_busy, if (on) View.VISIBLE else View.GONE) }
        manager?.partiallyUpdateAppWidget(id, v)
    }

    private fun ids(kind: WidgetKind): IntArray = manager?.getAppWidgetIds(ComponentName(context, kind.provider)) ?: IntArray(0)

    fun count(kind: WidgetKind): Int = ids(kind).size
    private fun placed() = WidgetKind.entries.any { count(it) > 0 }

    /** يعرض مشغّل الهاتف نافذته لإضافة البطاقة */
    fun add(kind: WidgetKind): Boolean = manager?.isRequestPinAppWidgetSupported == true && manager.requestPinAppWidget(ComponentName(context, kind.provider), null, null)

    val addable: Boolean get() = manager?.isRequestPinAppWidgetSupported == true

    /** يرسم كل ما وُضع على الشاشة، أو [only] وحدها */
    suspend fun render(only: Int? = null) = drawing.withLock {
        schedule(placed() && session.current.signedIn)
        withContext(Dispatchers.Default) {
            WidgetKind.entries.forEach { kind ->
                ids(kind).filter { only == null || it == only }.forEach { id ->
                    val _ = runCatching { manager?.updateAppWidget(id, views(kind, sizes(manager.getAppWidgetOptions(id), kind))) }
                }
            }
        }
    }

    // الرسم -----------------------------------------------------------

    private fun painters(s: Session): List<WidgetPainter> {
        val day = s.dayDesign.let { WidgetPainter(context, it, it.light, s.widgetClear) }
        val night = s.nightDesign.let { WidgetPainter(context, it, if (s.theme == ThemeMode.Black) it.black else it.dark, s.widgetClear) }
        return when (s.theme) {
            ThemeMode.System -> listOf(day, night)
            ThemeMode.Light -> listOf(day)
            else -> listOf(night)
        }
    }

    internal fun views(kind: WidgetKind, sizes: List<DpSize>): RemoteViews {
        val s = session.current
        val state = _state.value
        val painters = painters(s)
        // ما يقبله النظام لصور البطاقة كلها: شاشة ونصف. ما زاد يُرسم بدقة أقل
        val metrics = context.resources.displayMetrics
        val dots = sizes.sumOf { (it.width.value * it.height.value).toDouble() } * painters.size * metrics.density * metrics.density
        val limit = metrics.widthPixels.toDouble() * metrics.heightPixels * (if (context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true) 0.6 else 1.2)
        val scale = metrics.density * (if (dots > limit) sqrt(limit / dots).toFloat() else 1f)
        fun one(size: DpSize) = RemoteViews(context.packageName, R.layout.widget).apply {
            if (painters.size == 1) {
                setImageViewBitmap(R.id.widget_one, painters[0].bitmap(kind, state, size, scale))
                setViewVisibility(R.id.widget_day, View.GONE)
                setViewVisibility(R.id.widget_night, View.GONE)
            } else {
                setViewVisibility(R.id.widget_one, View.GONE)
                setImageViewBitmap(R.id.widget_day, painters[0].bitmap(kind, state, size, scale))
                setImageViewBitmap(R.id.widget_night, painters[1].bitmap(kind, state, size, scale))
            }
            press(kind, state, size)
        }
        return when {
            sizes.size == 1 -> one(sizes[0])
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> RemoteViews(sizes.associate { SizeF(it.width.value, it.height.value) to one(it) })
            else -> RemoteViews(one(sizes[1]), one(sizes[0]))
        }
    }

    private fun RemoteViews.press(kind: WidgetKind, state: WidgetState, size: DpSize) {
        val who = session.current.pushOwner()
        fun open(page: String?): PendingIntent = if (who != null && page != null) Landing.pending(context, Landing(who, page = page))
        else PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val page = when (kind) {
            WidgetKind.Network -> if (state.data != null && state.data.people == null) null else Notices.PAGE_SESSIONS
            WidgetKind.Sales -> Notices.PAGE_SALES
            WidgetKind.Devices -> Notices.PAGE_ROUTERS
        }
        setOnClickPendingIntent(R.id.widget_open, open(page.takeIf { state.data != null }))
        setContentDescription(R.id.widget_open, spoken(kind, state))
        if (kind != WidgetKind.Network || !state.signedIn || !state.supported) return
        setViewVisibility(R.id.widget_refresh, View.VISIBLE)
        setContentDescription(R.id.widget_refresh, "تحديث")
        setOnClickPendingIntent(R.id.widget_refresh, PushReceiver.refresh(context))
        val d = state.data ?: return
        val shape = shapeOf(size)
        // وبلا عدد متصلين تملأ المربعات البطاقة، فالضغط عليها كلها
        if (d.people == null || shape == Shape3.Narrow || d.sales == null && d.devices == null) return
        val (row, sales, devices) = if (shape == Shape3.Tall) Triple(R.id.widget_foot, R.id.widget_foot_sales, R.id.widget_foot_devices)
        else Triple(R.id.widget_side, R.id.widget_side_sales, R.id.widget_side_devices)
        setViewVisibility(row, View.VISIBLE)
        if (d.sales == null) setViewVisibility(sales, View.GONE) else {
            setOnClickPendingIntent(sales, open(Notices.PAGE_SALES))
            setContentDescription(sales, spoken(WidgetKind.Sales, state))
        }
        if (d.devices == null) setViewVisibility(devices, View.GONE) else {
            setOnClickPendingIntent(devices, open(Notices.PAGE_ROUTERS))
            setContentDescription(devices, spoken(WidgetKind.Devices, state))
        }
    }

    /** البطاقة صورة: هذا ما يقرؤه قارئ الشاشة منها */
    private fun spoken(kind: WidgetKind, state: WidgetState): String {
        val d = state.data
        return when {
            !state.signedIn -> "${kind.title}: سجّل الدخول"
            kind == WidgetKind.Network && d?.people != null -> "${state.network}: ${Fmt.int(d.people.online)} متصل الآن"
            kind == WidgetKind.Sales && d?.sales != null -> "${kind.title}: ${Fmt.money(d.sales.total, d.sales.currency)}، ${salesText(d.sales.count)}"
            kind == WidgetKind.Devices && d?.devices != null -> "${kind.title}: ${Fmt.int(d.devices.online)} من ${Fmt.int(d.devices.total)}، ${stoppedText(d.devices.stopped)}"
            else -> kind.title
        }
    }

    /** ما تأخذه البطاقة طولياً ثم عرضياً، ومن أندرويد 12 كل المقاسات التي سيعرضها المشغّل */
    internal fun sizes(o: Bundle?, kind: WidgetKind): List<DpSize> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && o != null) {
            val exact = BundleCompat.getParcelableArrayList(o, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java).orEmpty()
                .filter { it.width > 0 && it.height > 0 }.map { DpSize(it.width.dp, it.height.dp) }.distinct().take(4)
            if (exact.isNotEmpty()) return exact
        }
        fun dim(key: String) = o?.getInt(key, 0) ?: 0
        val usual = if (kind == WidgetKind.Network) DpSize(340.dp, 180.dp) else DpSize(165.dp, 180.dp)
        val tall = DpSize(dim(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).dp, dim(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).dp)
        val wide = DpSize(dim(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).dp, dim(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).dp)
        val portrait = tall.takeIf { it.width > 40.dp && it.height > 40.dp } ?: return listOf(usual)
        return listOf(portrait, wide.takeIf { it.width > 40.dp && it.height > 40.dp } ?: portrait).distinct()
    }

    /** كل ربع ساعة ما دامت بطاقة على الشاشة والحساب مسجّل الدخول */
    @SuppressLint("MissingPermission")
    private fun schedule(on: Boolean) {
        val jobs = context.getSystemService(JobScheduler::class.java) ?: return
        val _ = runCatching {
            when {
                !on -> jobs.cancel(JOB)
                jobs.getPendingJob(JOB) == null -> jobs.schedule(
                    JobInfo.Builder(JOB, ComponentName(context, PushJob::class.java))
                        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                        .setPeriodic(15 * 60_000L)
                        .setPersisted(true)
                        .build(),
                )
            }
        }
    }

    companion object {
        const val JOB = 4109
        private const val FRESH = 21_000L
    }
}

private val WidgetKind.provider: Class<out WidgetProvider> get() = when (this) {
    WidgetKind.Network -> NetworkWidget::class.java
    WidgetKind.Sales -> SalesWidget::class.java
    WidgetKind.Devices -> DevicesWidget::class.java
}

/** ما يطلبه مشغّل الهاتف: بطاقة وُضعت أو تغيّر مقاسها أو أُزيلت آخرها */
abstract class WidgetProvider : AppWidgetProvider() {
    private fun work(context: Context, block: suspend Widgets.() -> Unit) {
        val app = context.app
        val done = goAsync()
        app.scope.launch {
            try {
                withTimeoutOrNull(9_000) {
                    app.boot()
                    app.widgets.ready()
                    app.widgets.block()
                }
            } finally {
                done?.finish()
            }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = work(context) {
        render()
        refresh()
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = work(context) { render(id) }
    override fun onDisabled(context: Context) = work(context) { render() }
}

class NetworkWidget : WidgetProvider()
class SalesWidget : WidgetProvider()
class DevicesWidget : WidgetProvider()
