package com.madixnexus.android.core

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import java.util.Locale

/** فتح تطبيقات الهاتف: الاتصال والرسائل والخرائط وواتساب والمتصفح */
object Launch {
    fun dial(context: Context, phone: String): Boolean = open(context, Intent(Intent.ACTION_DIAL, "tel:${phone.trim()}".toUri()))

    fun sms(context: Context, phone: String): Boolean = open(context, Intent(Intent.ACTION_SENDTO, "smsto:${phone.trim()}".toUri()))

    /** موقع على الخريطة: تطبيق الخرائط المثبّت، وإلا خرائط Google */
    fun map(context: Context, lat: Double, lng: Double, label: String? = null): Boolean {
        val pin = "$lat,$lng" + (label?.takeIf { it.isNotBlank() }?.let { "(" + Uri.encode(it) + ")" } ?: "")
        return open(context, Intent(Intent.ACTION_VIEW, "geo:$lat,$lng?q=$pin".toUri()))
            || open(context, Intent(Intent.ACTION_VIEW, "https://www.google.com/maps/search/?api=1&query=$lat,$lng".toUri()))
    }

    /** صفحة ويب في متصفح الهاتف (خارج التطبيق) */
    fun web(context: Context, url: String): Boolean =
        open(context, Intent(Intent.ACTION_VIEW, url.toUri()).addCategory(Intent.CATEGORY_BROWSABLE))

    /** رابط واتساب (wa.me): تطبيق واتساب أو واتساب للأعمال مباشرة، وإلا المتصفح */
    fun whatsapp(context: Context, url: String): Boolean =
        listOf("com.whatsapp", "com.whatsapp.w4b").any { open(context, Intent(Intent.ACTION_VIEW, url.toUri()).setPackage(it)) } || web(context, url)

    /** إعدادات إشعارات التطبيق في الهاتف: الإذن، وصوت كل قسم */
    fun notifications(context: Context): Boolean =
        open(context, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) || details(context)

    /** نافذة النظام للسماح للتطبيق بالعمل في الخلفية بلا قيود البطارية */
    @SuppressLint("BatteryLife")
    fun background(context: Context): Boolean =
        over(context, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri())) ||
            open(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))

    private fun details(context: Context) = open(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))

    /** هواتف توقف ما يعمل في الخلفية إلا ما يُسمح له من صفحتها الخاصة */
    private val Guards = mapOf(
        "xiaomi" to listOf("com.miui.securitycenter/com.miui.permcenter.autostart.AutoStartManagementActivity"),
        "huawei" to listOf(
            "com.huawei.systemmanager/.startupmgr.ui.StartupNormalAppListActivity",
            "com.huawei.systemmanager/.optimize.process.ProtectActivity",
        ),
        "honor" to listOf("com.hihonor.systemmanager/.startupmgr.ui.StartupNormalAppListActivity", "com.huawei.systemmanager/.startupmgr.ui.StartupNormalAppListActivity"),
        "oppo" to listOf(
            "com.oplus.safecenter/.startupapp.view.StartupAppListActivity", "com.coloros.safecenter/.startupapp.StartupAppListActivity",
            "com.coloros.safecenter/.permission.startup.StartupAppListActivity", "com.oppo.safe/.permission.startup.StartupAppListActivity",
        ),
        "vivo" to listOf(
            "com.vivo.permissionmanager/.activity.BgStartUpManagerActivity", "com.iqoo.secure/.ui.phoneoptimize.BgStartUpManager",
        ),
        "transsion" to listOf("com.transsion.phonemaster/com.cyin.himgr.autostart.AutoStartActivity"),
    )

    private val Families = mapOf("redmi" to "xiaomi", "poco" to "xiaomi", "realme" to "oppo", "oneplus" to "oppo", "iqoo" to "vivo", "tecno" to "transsion", "infinix" to "transsion", "itel" to "transsion")

    private fun guard(): List<String> = Build.MANUFACTURER.lowercase(Locale.US).let { Guards[Families[it] ?: it] }.orEmpty()

    /** هذا الهاتف من هواتف «التشغيل التلقائي» */
    val guarded: Boolean get() = guard().isNotEmpty()

    /** صفحة «التشغيل التلقائي» في الهاتف، وإلا صفحة التطبيق في الإعدادات */
    fun autostart(context: Context): Boolean =
        guard().mapNotNull(ComponentName::unflattenFromString).any { open(context, Intent().setComponent(it)) } || details(context)

    /** نافذة صغيرة فوق شاشة التطبيق. بمهمة جديدة تنضم إلى إعدادات الهاتف، فتظهر فوق آخر صفحة كانت مفتوحة فيها */
    private fun over(context: Context, intent: Intent): Boolean {
        val screen = generateSequence(context) { (it as? ContextWrapper)?.baseContext }.firstNotNullOfOrNull { it as? Activity }
            ?: return open(context, intent)
        return runCatching { screen.startActivity(intent) }.isSuccess
    }

    private fun open(context: Context, intent: Intent): Boolean =
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}
