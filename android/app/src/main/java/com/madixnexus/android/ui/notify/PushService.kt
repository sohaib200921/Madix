package com.madixnexus.android.ui.notify

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.madixnexus.android.AppContainer
import com.madixnexus.android.MadixApp
import com.madixnexus.android.core.push.PushState
import com.madixnexus.android.core.push.pushOwner
import com.madixnexus.android.ui.widget.Widgets
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal val Context.app: AppContainer get() = (applicationContext as MadixApp).container

/** تُبقي الخط مع الخادم مفتوحاً والتطبيق مغلق. النظام يوقف التطبيق بعد دقائق من إغلاقه إن لم تعمل */
class PushService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = app
        try {
            ServiceCompat.startForeground(
                this, Notices.LINE_ID, app.push.notices.line(app.push.state.value.takeIf { it != PushState.Off } ?: PushState.Connecting, app.session.current.pushOwner()),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
            )
        } catch (_: RuntimeException) {
            // أعادها النظام والتطبيق في الخلفية: لا يُسمح بها حتى يُفتح
            running = false
            stopSelf()
            app.push.refused()
            return START_NOT_STICKY
        }
        running = true
        app.scope.launch {
            app.boot()
            app.push.held()
        }
        return START_STICKY
    }

    /** أُغلق التطبيق من قائمة التطبيقات المفتوحة، والخدمة تبقيه يعمل: ما بعده فتح جديد */
    override fun onTaskRemoved(rootIntent: Intent?) = app.closed()

    override fun onDestroy() {
        running = false
        super.onDestroy()
    }

    companion object {
        @Volatile var running = false
            private set

        /** النتيجة: هل قبل النظام الطلب. من الخلفية لا يقبله إلا حين يُستثنى التطبيق من توفير البطارية أو يُقلع الهاتف */
        fun start(context: Context): Boolean = running || try {
            ContextCompat.startForegroundService(context, Intent(context, PushService::class.java))
            true
        } catch (_: RuntimeException) {
            false
        }

        fun stop(context: Context) {
            if (!running) return
            running = false
            context.stopService(Intent(context, PushService::class.java))
        }
    }
}

/** إقلاع الهاتف وتحديث التطبيق، ومنبّه الخط، وزر «تمت القراءة» */
class PushReceiver : BroadcastReceiver() {
    @SuppressLint("UnsafeProtectedBroadcastReceiver")
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.app
        val done = goAsync()
        app.scope.launch {
            try {
                withTimeoutOrNull(9_000) {
                    app.boot()
                    when (intent.action) {
                        WATCH -> app.push.alarmed()
                        REFRESH -> {
                            app.widgets.ready()
                            app.widgets.tapped()
                        }
                        READ -> app.push.read(intent.getLongExtra(ID, 0), intent.getStringExtra(OWNER).orEmpty())
                        else -> app.push.wake()
                    }
                }
            } catch (_: Exception) {
                // بلا شبكة الآن: الخط يعيد المحاولة
            } finally {
                done.finish()
            }
        }
    }

    companion object {
        const val WATCH = "com.madixnexus.android.WATCH"
        private const val REFRESH = "com.madixnexus.android.REFRESH"
        private const val READ = "com.madixnexus.android.READ"
        private const val ID = "id"
        private const val OWNER = "owner"

        /** زر التحديث على بطاقة الشاشة الرئيسية */
        fun refresh(context: Context): PendingIntent =
            PendingIntent.getBroadcast(context, 0, Intent(context, PushReceiver::class.java).setAction(REFRESH), PendingIntent.FLAG_IMMUTABLE)

        fun read(context: Context, id: Long, owner: String): PendingIntent = PendingIntent.getBroadcast(
            context, id.toInt(), Intent(context, PushReceiver::class.java).setAction(READ).putExtra(ID, id).putExtra(OWNER, owner),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

/** الفحص كل ربع ساعة، ومعه تحديث بطاقات الشاشة الرئيسية */
class PushJob : JobService() {
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = app
        work = app.scope.launch {
            try {
                app.boot()
                if (params.jobId == Widgets.JOB) {
                    app.widgets.ready()
                    app.widgets.refresh()
                } else {
                    app.push.wake()
                    app.push.check()
                }
            } catch (_: Exception) {
                // الفحص التالي بعد ربع ساعة
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return false
    }
}
