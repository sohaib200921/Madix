package com.madixnexus.android.ui.notify

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Bundle
import android.service.notification.StatusBarNotification
import androidx.annotation.ColorInt
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import com.madixnexus.android.MainActivity
import com.madixnexus.android.R
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.Glyph
import com.madixnexus.android.core.push.PushGroup
import com.madixnexus.android.core.push.PushItem
import com.madixnexus.android.core.push.PushState
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.screens.ops.typeIcon
import com.madixnexus.android.ui.theme.Design
import java.time.ZoneId

/** إلى أين يفتح التطبيق من إشعار أو بطاقة: لحساب بعينه ([owner])، على تنبيه أو على صفحة */
data class Landing(val owner: String, val item: PushItem? = null, val page: String? = null) {
    companion object {
        const val ACTION = "com.madixnexus.android.OPEN"
        private const val OWNER = "owner"
        private const val ITEM = "item"
        private const val PAGE = "page"

        fun intent(context: Context, landing: Landing): Intent = Intent(context, MainActivity::class.java)
            .setAction(ACTION)
            // عنوان يميّز كل وجهة: بدونه يعدّ النظام النيّات كلها واحدة ويفتح آخرها
            .setData(Uri.fromParts("madix", landing.page ?: "${landing.item?.kind}:${landing.item?.tag}:${landing.item?.id}", null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(OWNER, landing.owner)
            .putExtra(PAGE, landing.page)
            .putExtra(ITEM, landing.item?.let { AppJson.encodeToString(PushItem.serializer(), it) })

        fun read(intent: Intent?): Landing? {
            if (intent?.action != ACTION || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            val owner = intent.getStringExtra(OWNER) ?: return null
            val item = intent.getStringExtra(ITEM)?.let { runCatching { AppJson.decodeFromString(PushItem.serializer(), it) }.getOrNull() }
            return Landing(owner, item, intent.getStringExtra(PAGE))
        }

        fun pending(context: Context, landing: Landing): PendingIntent =
            PendingIntent.getActivity(context, 0, intent(context, landing), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}

/** إشعارات أندرويد باسم التطبيق: قناة لكل قسم، ولون كل إشعار وأيقونته من نوعه */
class Notices(private val context: Context, private val design: () -> Design) {
    private val manager = NotificationManagerCompat.from(context)

    val allowed: Boolean get() = manager.areNotificationsEnabled()

    /** قنوات الأقسام تظهر في إعدادات الهاتف بأسمائها، فلكل قسم صوته */
    fun channels(groups: List<PushGroup>) {
        groups.forEach { g ->
            val urgent = g.key in URGENT
            channel(g.key, g.label, if (urgent) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT) {
                enableVibration(true)
                vibrationPattern = if (urgent) longArrayOf(0, 90, 80, 90, 80, 220) else longArrayOf(0, 60, 70, 60)
                enableLights(true)
            }
        }
    }

    private fun channel(id: String, name: String, importance: Int, more: NotificationChannel.() -> Unit = {}) {
        manager.createNotificationChannel(NotificationChannel(id, name, importance).apply(more))
    }

    /** السطر الثابت ما دام الخط مفتوحاً: صامت، وبلا أيقونة في شريط الحالة */
    fun line(state: PushState, owner: String?): Notification {
        channel(LINE, "حالة الاتصال", NotificationManager.IMPORTANCE_MIN) { setShowBadge(false) }
        return NotificationCompat.Builder(context, LINE)
            .setSmallIcon(R.drawable.ic_notice)
            .setColor(design().light.primary.toArgb())
            .setContentTitle(if (state == PushState.Live) "Madix Nexus متصل" else if (state == PushState.Offline) "Madix Nexus بانتظار الاتصال" else "Madix Nexus")
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_DEFERRED)
            .setContentIntent(Landing.pending(context, Landing(owner.orEmpty(), page = PAGE_PUSH)))
            .build()
    }

    @SuppressLint("MissingPermission")
    fun showLine(state: PushState, owner: String?) {
        if (allowed) manager.notify(LINE_ID, line(state, owner))
    }

    /**
     * يعرض ما استجد بترتيبه. [hushed]: ساعات الهدوء، فلا يرنّ إلا الخطر والباقي يتجمع بصمت.
     * [more] ما زاد على ما يُعرض، وله إشعار واحد يفتح صفحة التنبيهات.
     */
    @SuppressLint("MissingPermission")
    fun show(items: List<PushItem>, more: Int, owner: String, groups: List<PushGroup>, hushed: Boolean) {
        if (!allowed || items.isEmpty()) return
        channels(groups)
        val labels = groups.associate { it.key to it.label }
        items.forEachIndexed { i, item ->
            // دفعة واحدة ترنّ مرة: آخرها، أو آخر خطر فيها
            val rings = i == (items.indexOfLast { it.level in DANGER }.takeIf { it >= 0 } ?: items.lastIndex)
            val silent = !rings || (hushed && item.level !in DANGER && item.kind != "test")
            if (item.group !in labels) channels(listOf(PushGroup(item.group, item.typeLabel ?: "Madix Nexus")))
            manager.notify("${item.kind}:${item.tag}", ITEM_ID, build(item, owner, labels[item.group] ?: item.typeLabel.orEmpty(), silent))
        }
        if (more > 0) manager.notify("more", ITEM_ID, extra(more, owner, items.last().group))
        gather(items.map { it.title })
    }

    private fun build(item: PushItem, owner: String, label: String, silent: Boolean): Notification {
        val tint = tint(item.level)
        val at = Fmt.parse(item.createdAt)?.atZone(Fmt.zone ?: ZoneId.systemDefault())?.toInstant()?.toEpochMilli() ?: System.currentTimeMillis()
        val b = NotificationCompat.Builder(context, item.group)
            .setSmallIcon(R.drawable.ic_notice)
            .setLargeIcon(badge(item, tint))
            .setColor(tint)
            .setContentTitle(item.title)
            .setContentText(item.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(item.message))
            .setSubText(label.ifEmpty { null })
            .setWhen(at)
            .setShowWhen(true)
            // جهاز متوقف: كم مضى على انقطاعه يعدّ وحده حتى يعود
            .setUsesChronometer(item.type == "router_down")
            .setAutoCancel(true)
            .setSilent(silent)
            .setGroup(GROUP)
            .setCategory(if (item.kind == "sale") NotificationCompat.CATEGORY_EVENT else NotificationCompat.CATEGORY_STATUS)
            .setPriority(if (item.group in URGENT) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(covered(item.group, label, tint, at))
            .setContentIntent(Landing.pending(context, Landing(owner, item)))
            .addExtras(Bundle().apply { putLong(ALERT, if (item.kind == "alert") item.id else 0) })
        if (item.kind == "alert") b.addAction(0, "تمت القراءة", PushReceiver.read(context, item.id, owner))
        if (item.kind == "test") b.setTimeoutAfter(60_000)
        return b.build()
    }

    /** ما يظهر على شاشة القفل حين يُخفي المستخدم المحتوى: القسم فقط */
    private fun covered(channel: String, label: String, tint: Int, at: Long): Notification =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notice).setColor(tint).setWhen(at).setShowWhen(true)
            .setContentTitle("Madix Nexus").setContentText(label.ifEmpty { "تنبيه جديد" })
            .build()

    private fun extra(more: Int, owner: String, channel: String): Notification = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_notice)
        .setColor(design().light.primary.toArgb())
        .setContentTitle(if (more == 1) "وتنبيه آخر" else "وتنبيهات أخرى: ${Fmt.int(more)}")
        .setAutoCancel(true).setSilent(true).setGroup(GROUP)
        .setContentIntent(Landing.pending(context, Landing(owner, page = PAGE_ALERTS)))
        .build()

    /** عنوان واحد يجمع إشعارات التطبيق ما دامت أكثر من واحد. [fresh] ما عُرض الآن وقد لا يكون النظام سجّله بعد */
    @SuppressLint("MissingPermission")
    private fun gather(fresh: List<String> = emptyList()) {
        val shown = shown()
        val titles = (fresh.asReversed() + shown.sortedByDescending { it.postTime }.mapNotNull { it.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() }).distinct()
        if (titles.size < 2 || !allowed) {
            manager.cancel(GROUP_ID)
            return
        }
        channel(LINE, "حالة الاتصال", NotificationManager.IMPORTANCE_MIN) { setShowBadge(false) }
        manager.notify(
            GROUP_ID,
            NotificationCompat.Builder(context, LINE)
                .setSmallIcon(R.drawable.ic_notice).setColor(design().light.primary.toArgb())
                .setContentTitle("Madix Nexus").setContentText(titles.first())
                .setStyle(NotificationCompat.InboxStyle().also { s -> titles.take(6).forEach(s::addLine) })
                .setGroup(GROUP).setGroupSummary(true).setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
                .setSilent(true).setAutoCancel(true)
                .build(),
        )
    }

    private fun shown(): List<StatusBarNotification> =
        runCatching { manager.activeNotifications }.getOrDefault(emptyList()).filter { it.notification.group == GROUP && it.id == ITEM_ID }

    /** قُرئت هذه التنبيهات داخل التطبيق أو من زرها: إشعاراتها تختفي */
    fun read(ids: Set<Long>) {
        val gone = shown().filter { s -> s.notification.extras.getLong(ALERT).let { it > 0 && it in ids } }
        if (gone.isEmpty()) return
        gone.forEach { manager.cancel(it.tag, it.id) }
        if (shown().count { s -> gone.none { it.key == s.key } } < 2) manager.cancel(GROUP_ID)
    }

    /** قُرئت التنبيهات كلها */
    fun clearAlerts() = read(shown().map { it.notification.extras.getLong(ALERT) }.filter { it > 0 }.toSet())

    /** خروج من الحساب أو انتقال إلى شبكة أخرى: لا يبقى منه شيء على الشاشة */
    fun clear() {
        shown().forEach { manager.cancel(it.tag, it.id) }
        manager.cancel(GROUP_ID)
    }

    @ColorInt
    private fun tint(level: String): Int = when (level) {
        in DANGER -> 0xFFD92D3A.toInt()
        "warning", "warn" -> 0xFFC77700.toInt()
        "success" -> 0xFF0B8F5A.toInt()
        else -> design().light.primary.toArgb()
    }

    /** أيقونة نوع الإشعار بيضاء على لونه */
    internal fun badge(item: PushItem, tint: Int): Bitmap {
        val side = context.resources.getDimensionPixelSize(android.R.dimen.notification_large_icon_width).coerceAtLeast(96)
        val s = side.toFloat()
        val out = createBitmap(side, side)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, s, s, ColorUtils.blendARGB(tint, 0xFFFFFFFF.toInt(), 0.24f), ColorUtils.blendARGB(tint, 0xFF000000.toInt(), 0.1f), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(0f, 0f, s, s, s * 0.3f, s * 0.3f, paint)
        val icon = when (item.kind) {
            "sale" -> Lucide.ShoppingCart
            "test" -> Lucide.BellRing
            else -> typeIcon(item.type)
        }
        Glyph.draw(canvas, icon, s * 0.23f, s * 0.23f, s * 0.54f, 0xFFFFFFFF.toInt(), 1.1f)
        return out
    }

    companion object {
        const val LINE_ID = 71
        private const val ITEM_ID = 72
        private const val GROUP_ID = 73
        private const val LINE = "line"
        private const val GROUP = "madix"
        private const val ALERT = "alert"

        const val PAGE_PUSH = "push"
        const val PAGE_ALERTS = "alerts"
        const val PAGE_SESSIONS = "sessions"
        const val PAGE_SALES = "sales"
        const val PAGE_ROUTERS = "routers"

        private val URGENT = setOf("outages", "power", "security")
        private val DANGER = setOf("danger", "critical", "crit", "bad")
    }
}
