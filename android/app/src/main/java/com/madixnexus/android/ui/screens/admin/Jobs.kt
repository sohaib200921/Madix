package com.madixnexus.android.ui.screens.admin

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.Job
import com.madixnexus.android.data.JobState
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Meter
import com.madixnexus.android.ui.components.RingGauge
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.Status
import com.madixnexus.android.ui.components.StatusDot
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.JobR
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** أنواع العمليات كما يعرّفها الخادم: أيقونة ووصف */
private val JobTypes: Map<String, Pair<ImageVector, String>> = mapOf(
    "push_cards" to (Lucide.CloudUpload to "رفع كروت إلى MikroTik"),
    "remove_cards" to (Lucide.Trash2 to "حذف كروت من MikroTik"),
    "sync_cards" to (Lucide.RefreshCw to "تحديث كروت على MikroTik"),
    "import_router_users" to (Lucide.Download to "استيراد مستخدمي Hot Spot"),
    "import_ppp_secrets" to (Lucide.Download to "استيراد مشتركي PPP"),
    "provision_subs" to (Lucide.Users to "تطبيق مشتركين على MikroTik"),
    "deploy_sdk" to (Lucide.FileCode2 to "نشر ملفات ربط Hot Spot"),
    "profile_sync" to (Lucide.Gauge to "مزامنة ملفات السرعة"),
    "cookie_sync" to (Lucide.Cookie to "تطبيق الكوكيز"),
    "page_deploy" to (Lucide.LayoutTemplate to "نشر صفحة Hot Spot"),
    "page_restore" to (Lucide.Undo2 to "استرجاع صفحة Hot Spot"),
)

// ---------------------------------------------------------------------
// متابعة عملية: التطبيق نفسه يدفع العملية خطوة بخطوة ما دامت الشاشة ظاهرة
// ---------------------------------------------------------------------

class JobModel : ViewModel() {
    var state by mutableStateOf<JobState?>(null)
    var error by mutableStateOf<String?>(null)
    var attempt by mutableIntStateOf(0)
}

@Composable
fun JobScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val vm: JobModel = viewModel(key = "job:$id")
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val view = LocalView.current
    val job = vm.state
    var cancel by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(id, vm.attempt) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var failures = 0
            while (true) {
                try {
                    val st = app.repo.jobStep(id)
                    vm.state = st
                    vm.error = null
                    failures = 0
                    if (!st.running) break
                    delay(350)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    failures++
                    vm.error = e.friendly()
                    if (failures >= 5) break
                    delay(1500L * failures)
                }
            }
        }
    }

    // تبقى الشاشة مضاءة ما دامت العملية تتقدّم
    val running = job?.running == true
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    val type = job?.type?.let { JobTypes[it] }
    Screen(
        job?.title?.takeIf { it.isNotBlank() } ?: type?.second ?: "العملية",
        subtitle = job?.createdAt?.let { Fmt.dateTime(it) },
        bottomBar = when {
            job == null -> null
            job.running -> ({
                ActionBar { Button("إلغاء العملية", { cancel = true }, Modifier.weight(1f), icon = Lucide.CircleStop, tone = Tone.Neutral, loading = run.busy != null) }
            })
            else -> ({ ActionBar { Button("تم", { nav.popBackStack() }, Modifier.weight(1f), icon = Lucide.Check) } })
        },
    ) {
        if (job == null) {
            val err = vm.error
            item(key = "wait") {
                if (err != null) ErrorState(err, { vm.attempt++ })
                else Skeleton(height = 300.dp)
            }
            return@Screen
        }
        item(key = "hero") { JobHero(job, type?.first) }
        vm.error?.let { err ->
            item(key = "err") {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.warning.copy(alpha = 0.10f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.WifiOff, null, tint = c.warning, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(err, style = Theme.t.body, color = c.warning, modifier = Modifier.weight(1f))
                    Text(
                        "إعادة", style = Theme.t.bodyStrong, color = c.primary,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressable { vm.attempt++ }.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        if (job.log.isNotEmpty()) item(key = "log") { JobLog(job.log) }
    }

    if (cancel) {
        Confirm("إلغاء العملية؟", confirm = "إلغاء العملية", danger = true, onDismiss = { cancel = false }) {
            cancel = false
            run.run(onDone = { vm.attempt++ }) { app.repo.jobCancel(id) }
        }
    }
}

@Composable
private fun JobHero(job: JobState, icon: ImageVector?) {
    val c = Theme.c
    val st = Status.job(c, job.status)
    val fraction = if (job.total > 0) job.progress.toFloat() / job.total else if (job.status == "done") 1f else 0f
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 26.dp, horizontal = 18.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            RingGauge(fraction, size = 196.dp, thickness = 13.dp, color = st.color) {
                AnimatedContent(
                    job.status,
                    transitionSpec = { (fadeIn() + scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.6f)) togetherWith fadeOut() },
                    modifier = Modifier.align(Alignment.Center),
                    label = "job",
                ) { status ->
                    when (status) {
                        "done" -> Icon(Lucide.Check, null, tint = c.success, modifier = Modifier.size(64.dp))
                        "failed" -> Icon(Lucide.X, null, tint = c.danger, modifier = Modifier.size(60.dp))
                        "cancelled" -> Icon(Lucide.CircleStop, null, tint = c.textFaint, modifier = Modifier.size(56.dp))
                        else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (job.total > 0) {
                                Text("${(fraction * 100).toInt()}%", style = Theme.t.hero.copy(fontSize = 40.sp), color = c.text)
                                Text("${Fmt.int(job.progress)} / ${Fmt.int(job.total)}", style = Theme.t.label, color = c.textDim)
                            } else CircularProgressIndicator(Modifier.size(40.dp), color = c.primary, strokeWidth = 3.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (job.running) StatusDot(st.color, pulse = true, size = 7.dp)
                Tag(job.label.ifBlank { st.label }, st.color, solid = !job.running)
                if (job.total > 0 && !job.running) Tag("${Fmt.int(job.progress)} / ${Fmt.int(job.total)}", c.textDim)
                if (job.errors > 0) Tag("${Fmt.int(job.errors)} خطأ", c.danger, icon = Lucide.TriangleAlert)
                if (icon != null) Icon(icon, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
            }
            job.message?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, style = Theme.t.body, color = c.textDim, textAlign = TextAlign.Center)
            }
            job.finishedAt?.let {
                Spacer(Modifier.height(6.dp))
                Text(Fmt.dateTime(it), style = Theme.t.caption, color = c.textFaint)
            }
        }
    }
}

/** السجل: الأحدث أولاً بخط ثابت العرض */
@Composable
private fun JobLog(lines: List<String>) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.SquareTerminal, null, tint = c.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("السجل", style = Theme.t.heading, color = c.text)
        }
        Spacer(Modifier.height(10.dp))
        lines.asReversed().forEachIndexed { i, line ->
            val time = line.take(8).takeIf { it.length == 8 && it[2] == ':' }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Text(
                    line.removePrefix(time ?: "").trim(),
                    style = Theme.t.body.copy(fontSize = 13.sp, lineHeight = 19.sp),
                    color = if (i == 0) c.text else c.textDim, modifier = Modifier.weight(1f),
                )
                if (time != null) {
                    Spacer(Modifier.width(10.dp))
                    Text(time, style = Theme.t.mono.copy(fontSize = 11.sp, textDirection = TextDirection.Ltr), color = c.textFaint)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// العمليات
// ---------------------------------------------------------------------

@Composable
fun JobsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val pager = rememberPager("jobs") { page, _ ->
        val r = app.repo.jobs(page)
        PageResult(r.items, r.hasMore, r.total)
    }
    val st by pager.state.collectAsState()
    val anyRunning = st.items.any { it.status == "pending" || it.status == "running" }
    RefreshOnReturn { pager.refresh(silent = true) }
    LaunchedEffect(anyRunning) { while (anyRunning) { delay(5_000); pager.refresh(silent = true) } }

    Screen("العمليات", subtitle = if (st.total > 0) "${Fmt.int(st.total)} عملية" else null, refreshing = st.refreshing, onRefresh = { pager.refresh() }) {
        paged(st, pager::more, pager::retry, Lucide.Activity, "لا توجد عمليات", key = { it.id }) { job -> JobRow(job) { nav.navigate(JobR(job.id)) } }
    }
}

@Composable
private fun JobRow(job: Job, onClick: () -> Unit) {
    val c = Theme.c
    val st = Status.job(c, job.status)
    val running = job.status == "pending" || job.status == "running"
    val type = JobTypes[job.type]
    Glass(Modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(20.dp), padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(st.color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(type?.first ?: Lucide.Activity, null, tint = st.color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(job.title.ifBlank { type?.second ?: job.type }, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(job.employee, Fmt.ago(job.createdAt)).joinToString(" · "),
                    style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Tag(st.label, st.color)
                if (job.total > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text("${Fmt.int(job.progress)}/${Fmt.int(job.total)}", style = Theme.t.caption.copy(fontWeight = FontWeight.Medium), color = c.textFaint)
                }
            }
        }
        if (running && job.total > 0) {
            Spacer(Modifier.height(10.dp))
            Meter(job.progress.toFloat() / job.total, color = st.color, height = 5.dp)
        }
        if (job.errors > 0 || !job.message.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (job.errors > 0) {
                    Tag("${Fmt.int(job.errors)} خطأ", c.danger)
                    Spacer(Modifier.width(8.dp))
                }
                job.message?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = Theme.t.caption, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
