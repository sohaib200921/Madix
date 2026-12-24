package com.madixnexus.android.core.field

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.madixnexus.android.MadixApp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * إرسال الزيارات الميدانية المنتظرة حين تعود الشبكة ولو كان التطبيق مغلقاً.
 * تعمل بجلسة الحساب المحفوظة، ويبقى قفل البصمة سارياً على من يفتح التطبيق بعدها ([com.madixnexus.android.AppContainer.boot]).
 */
class FieldJob : JobService() {
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = (application as MadixApp).container
        work = app.scope.launch {
            app.boot()
            val r = app.field.sync(again = false)
            jobFinished(params, r.waiting > 0)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return true
    }

    companion object {
        private const val ID = 4107

        /** تُجدول مرة واحدة ما دامت زيارات تنتظر، وتُلغى حين لا يبقى ما يُرسل */
        fun schedule(context: Context, on: Boolean) {
            val jobs = context.getSystemService(JobScheduler::class.java) ?: return
            val _ = runCatching {
                when {
                    !on -> jobs.cancel(ID)
                    jobs.getPendingJob(ID) == null -> jobs.schedule(
                        JobInfo.Builder(ID, ComponentName(context, FieldJob::class.java))
                            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                            .setBackoffCriteria(30_000, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                            .build(),
                    )
                }
            }
        }
    }
}
