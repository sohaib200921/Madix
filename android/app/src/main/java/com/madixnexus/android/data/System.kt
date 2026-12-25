package com.madixnexus.android.data

import com.madixnexus.android.core.Prose
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------
// بوت تيليجرام، إعدادات النظام بأقسامها، النسخ الاحتياطي، والخادم
// ---------------------------------------------------------------------

@Serializable
data class TgAi(val available: Boolean = false, val label: String = "")

@Serializable
data class TgStats(val links: Int = 0, val chats: Int = 0)

/** إعدادات البوت بأسماء حقول النموذج (notify__telegram_token ...) */
@Serializable
data class TelegramData(
    val values: Map<String, String> = emptyMap(),
    /** الرموز المحفوظة: لا يعيدها الخادم، والحقل الفارغ يُبقيها كما هي */
    val saved: Map<String, Boolean> = emptyMap(),
    val bot: String = "",
    @SerialName("customer_bot") val customerBot: String = "",
    val enabled: Boolean = false,
    /** webhook أو poll أو فارغ قبل الربط */
    val mode: String = "",
    val ai: TgAi? = null,
    val days: List<String> = emptyList(),
    val stats: TgStats = TgStats(),
    /** التقرير الشهري كملف PDF؛ null: خادم أقدم */
    @SerialName("monthly_pdf") val monthlyPdf: TgMonthlyPdf? = null,
    /** الموظفون الذين ربطوا حساباتهم لتنفيذ الأوامر؛ null: خادم أقدم */
    val staff: List<TgStaff>? = null,
)

/** أشهر التقرير المتاحة (الأحدث أولاً)، ووقت إعادة المحاولة إن تعذّر إرسال تقرير الشهر */
@Serializable
data class TgMonthlyPdf(val available: Boolean = false, val months: List<KeyLabel> = emptyList(), @SerialName("retry_at") val retryAt: String? = null)

@Serializable
data class TgStaff(
    val id: Long = 0,
    val name: String = "",
    val username: String = "",
    val active: Boolean = true,
    @SerialName("tg_name") val tgName: String = "",
    @SerialName("linked_at") val linkedAt: String? = null,
    @SerialName("last_used_at") val lastUsedAt: String? = null,
)

@Serializable
data class TgChat(val id: String = "", val name: String = "", val type: String = "private")

@Serializable
data class TgDetect(val ok: Boolean = false, val bot: String = "", val chats: List<TgChat> = emptyList(), val message: Prose = "")

/** مشترك ربط حسابه ببوت الزبائن */
@Serializable
data class TgLink(
    val id: Long = 0,
    @SerialName("subscriber_id") val subscriberId: Long = 0,
    val name: String = "",
    val username: String = "",
    val phone: String? = null,
    val plan: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
    val state: String = "",
    @SerialName("state_label") val stateLabel: String = "",
    @SerialName("chat_id") val chatId: String = "",
    @SerialName("linked_at") val linkedAt: String = "",
)

@Serializable
data class TgLinksPage(
    val items: List<TgLink> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
)

// إعدادات بأقسام -------------------------------------------------------

@Serializable
data class SettingsSection(
    val key: String = "",
    val title: String = "",
    val icon: String = "",
    val fields: List<SettingField> = emptyList(),
    val badge: SettingBadge? = null,
    /** مسار رسالة تجريبية تُرسل بقيم القسم الحالية قبل حفظها */
    val test: String? = null,
)

@Serializable
data class SettingBadge(val text: Prose = "", val on: Boolean = false)

@Serializable
data class CronInfo(
    @SerialName("last_run") val lastRun: String? = null,
    val duration: String? = null,
    val source: String? = null,
    val healthy: Boolean = false,
    val command: String = "",
    @SerialName("command_alt") val commandAlt: String = "",
    val url: String = "",
)

@Serializable
data class SystemCan(val backup: Boolean = false)

@Serializable
data class SystemSettings(
    val sections: List<SettingsSection> = emptyList(),
    val logo: String? = null,
    /** null: المهام المجدولة يديرها الخادم */
    val cron: CronInfo? = null,
    val can: SystemCan = SystemCan(),
)

@Serializable
data class BackupFile(val name: String = "", val size: Long = 0, val time: String = "")

@Serializable
data class BackupsData(
    val items: List<BackupFile> = emptyList(),
    val auto: Boolean = false,
    val keep: Int = 14,
    @SerialName("can_restore") val canRestore: Boolean = false,
    @SerialName("confirm_word") val confirmWord: String = "استعادة",
)

// Google Drive ---------------------------------------------------------

@Serializable
data class DriveSchedule(
    val enabled: Boolean = false,
    val frequency: String = "daily",
    /** يوم الأسبوع كما في الخادم: 0 الأحد حتى 6 السبت */
    val weekday: String = "0",
    val time: String = "03:00",
    val keep: Int = 14,
)

@Serializable
data class DriveLast(val at: String? = null, val name: String = "", val size: Long = 0, val error: Prose = "")

@Serializable
data class DriveFile(val id: String = "", val name: String = "", val size: Long = 0, val time: String = "")

/** بيانات OAuth للتثبيت المستقل: صاحب الخادم يضعها بنفسه */
@Serializable
data class DriveClient(val id: String = "", @SerialName("has_secret") val hasSecret: Boolean = false, val redirect: String = "")

/** النسخ إلى Google Drive: الحساب المربوط، موعد النسخ، والملفات المحفوظة هناك */
@Serializable
data class DriveData(
    /** المنصة (أو صاحب الخادم) وضعت بيانات Google */
    val ready: Boolean = false,
    val connected: Boolean = false,
    val account: String = "",
    /** نتيجة آخر محاولة ربط، تظهر مرة واحدة */
    val notice: SettingNotice? = null,
    val schedule: DriveSchedule = DriveSchedule(),
    val frequencies: List<KeyLabel> = emptyList(),
    val days: List<KeyLabel> = emptyList(),
    val last: DriveLast = DriveLast(),
    val files: List<DriveFile> = emptyList(),
    @SerialName("files_error") val filesError: String? = null,
    @SerialName("can_restore") val canRestore: Boolean = false,
    @SerialName("confirm_word") val confirmWord: String = "استعادة",
    val client: DriveClient? = null,
)

// الخادم ---------------------------------------------------------------

@Serializable
data class SrvHost(val domain: String = "", val ip: String = "", val os: String = "", val uptime: Long = 0)

@Serializable
data class SrvCpu(val usage: Double = 0.0, val cores: Int = 1, val load: List<Double> = emptyList())

/** الذاكرة والقرص بالميغابايت */
@Serializable
data class SrvMem(
    val used: Double = 0.0,
    val total: Double = 0.0,
    @SerialName("swap_used") val swapUsed: Double = 0.0,
    @SerialName("swap_total") val swapTotal: Double = 0.0,
)

@Serializable
data class SrvDisk(val used: Double = 0.0, val total: Double = 0.0)

@Serializable
data class SrvSsl(val expires: Long = 0)

@Serializable
data class SrvUpdates(val pending: Int = 0, val security: Int = 0, val reboot: Boolean = false)

@Serializable
data class SrvBackupItem(val time: Long = 0, val dbs: Int = 0, val size: Long = 0)

@Serializable
data class SrvBackup(val last: Long = 0, val count: Int = 0, val size: Long = 0, val list: List<SrvBackupItem> = emptyList())

@Serializable
data class SrvCron(val last: Long = 0)

@Serializable
data class SrvSoftware(val php: String = "", val db: String = "")

@Serializable
data class SrvTunnel(val available: Boolean = false, val total: Int = 0, val connected: Int = 0)

@Serializable
data class SrvAlert(val id: Long = 0, val time: Long = 0, val level: String = "info", val text: Prose = "")

@Serializable
data class SrvOffsite(val enabled: Boolean = false, val last: String? = null, val status: String? = null)

@Serializable
data class SrvConfig(
    @SerialName("token_set") val tokenSet: Boolean = false,
    val chat: String? = null,
    val alerts: Boolean = true,
    val offsite: Boolean = false,
    @SerialName("pass_set") val passSet: Boolean = false,
)

/** حالة الخادم كما يكتبها محرك MADIX كل دقيقة، مع إعدادات إشعاراته */
@Serializable
data class ServerStatus(
    val now: Long = 0,
    val fresh: Boolean = false,
    val time: Long = 0,
    val version: String = "",
    val host: SrvHost = SrvHost(),
    val cpu: SrvCpu = SrvCpu(),
    val mem: SrvMem = SrvMem(),
    val disk: SrvDisk = SrvDisk(),
    /** الخدمة غائبة (null) لا تُعرض */
    val services: Map<String, Boolean?> = emptyMap(),
    val ssl: SrvSsl? = null,
    val updates: SrvUpdates = SrvUpdates(),
    val backup: SrvBackup = SrvBackup(),
    @SerialName("backup_pending") val backupPending: Boolean = false,
    val cron: SrvCron = SrvCron(),
    val software: SrvSoftware = SrvSoftware(),
    val tunnel: SrvTunnel = SrvTunnel(),
    val alerts: List<SrvAlert> = emptyList(),
    val offsite: SrvOffsite = SrvOffsite(),
    val database: Long = 0,
    val config: SrvConfig = SrvConfig(),
)
