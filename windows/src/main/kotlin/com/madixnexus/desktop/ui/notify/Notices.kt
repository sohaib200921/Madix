package com.madixnexus.desktop.ui.notify

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.type
import com.madixnexus.desktop.core.AppJson
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Glyph
import com.madixnexus.desktop.core.b64
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.os.MadixRes
import com.madixnexus.desktop.core.os.PowerShell
import com.madixnexus.desktop.core.os.Startup
import com.madixnexus.desktop.core.push.PushGroup
import com.madixnexus.desktop.core.push.PushItem
import com.madixnexus.desktop.core.unb64
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.gfx.Canvas
import com.madixnexus.desktop.gfx.LinearGradient
import com.madixnexus.desktop.gfx.Paint
import com.madixnexus.desktop.gfx.Shader
import com.madixnexus.desktop.gfx.createBitmap
import com.madixnexus.desktop.ui.brand.SvgImage
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.screens.cards.bytes
import com.madixnexus.desktop.ui.screens.ops.typeIcon
import com.madixnexus.desktop.ui.theme.Design
import java.io.File
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneId
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.put
import kotlinx.serialization.serializer

/** إلى أين يفتح التطبيق من إشعار أو بطاقة: لحساب بعينه ([owner])، على تنبيه أو على صفحة */
data class Landing(val owner: String, val item: PushItem? = null, val page: String? = null)

/** ما يصل من إشعار ضُغط: فتح وجهته، أو «تمت القراءة» */
sealed interface Tap {
    data class Open(val landing: Landing) : Tap
    data class Read(val id: Long, val owner: String) : Tap
}

/**
 * رابط الإشعار: يعود به ويندوز إلى التطبيق ولو أُغلق. فيه رمز لا يعرفه غير هذا الجهاز،
 * فلا يفتح موقعٌ في المتصفح التطبيقَ على صفحة ولا يعلّم تنبيهاً كمقروء.
 */
internal class Links(private val key: String) {
    fun open(to: Landing): String = link("open", to.owner, to.page.orEmpty(), to.item?.let { b64(AppJson.encodeToString(PushItem.serializer(), it).toByteArray()) }.orEmpty())
    fun read(id: Long, owner: String): String = link("read", owner, id.toString(), "")

    private fun link(what: String, owner: String, a: String, b: String) = "${Startup.SCHEME}:$what/$key/${b64(owner.toByteArray())}/${b64(a.toByteArray())}/$b"

    fun parse(text: String): Tap? = runCatching {
        val p = text.removePrefix("${Startup.SCHEME}:").trimStart('/').split('/')
        if (p.size < 5 || p[1] != key) return null
        val owner = String(unb64(p[2]))
        val a = String(unb64(p[3]))
        when (p[0]) {
            "open" -> Tap.Open(Landing(owner, p[4].ifEmpty { null }?.let { AppJson.decodeFromString(PushItem.serializer(), String(unb64(it))) }, a.ifEmpty { null }))
            "read" -> Tap.Read(a.toLong(), owner)
            else -> null
        }
    }.getOrNull()
}

/** إشعار جاهز للعرض. [tag] الجديد بالوسم نفسه يحل محل القديم، و[quiet] يذهب إلى مركز الإشعارات بلا نافذة */
internal class Toast(val tag: String, val xml: String, val quiet: Boolean, val title: String, val text: String, val danger: Boolean)

/** من يعرض الإشعارات: ويندوز، أو بديل في الاختبارات */
internal interface Toaster {
    suspend fun allowed(): Boolean
    suspend fun show(list: List<Toast>)
    suspend fun remove(tags: List<String>)
    suspend fun clear()
}

/** إشعارات ويندوز الرسمية (Toast): تبقى في مركز الإشعارات، وتتبع وضع التركيز وإعدادات الصوت في الجهاز */
internal class WindowsToaster(private val fallback: (Toast) -> Unit) : Toaster {
    private companion object {
        const val LOAD = "\$null=[Windows.UI.Notifications.ToastNotificationManager,Windows.UI.Notifications,ContentType=WindowsRuntime]; " +
            "\$null=[Windows.Data.Xml.Dom.XmlDocument,Windows.Data.Xml.Dom,ContentType=WindowsRuntime]; " +
            "\$n=[Windows.UI.Notifications.ToastNotificationManager]::CreateToastNotifier('${Startup.APP_ID}'); "
        const val HISTORY = "[Windows.UI.Notifications.ToastNotificationManager]::History"
        const val GROUP = "madix"
        const val DONE = "MADIX-OK"
    }

    override suspend fun allowed(): Boolean = withContext(Dispatchers.IO) {
        // تعذّر السؤال ليس منعاً: يُعرض الإشعار بطريقة أخرى
        val r = PowerShell.run("$LOAD Write-Output (\"SET=\" + \$n.Setting)")?.substringAfter("SET=", "")?.trim().orEmpty()
        !r.startsWith("Disabled")
    }

    override suspend fun show(list: List<Toast>) = withContext(Dispatchers.IO) {
        val script = buildString {
            append(LOAD)
            list.forEach { t ->
                val xml = Base64.getEncoder().encodeToString(t.xml.toByteArray(Charsets.UTF_8))
                append("\n\$x=New-Object Windows.Data.Xml.Dom.XmlDocument; \$x.LoadXml([Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('$xml'))); ")
                append("\$t=New-Object Windows.UI.Notifications.ToastNotification \$x; \$t.Tag='${safe(t.tag)}'; \$t.Group='$GROUP'; ")
                if (t.quiet) append("\$t.SuppressPopup=\$true; ")
                append("\$n.Show(\$t); Write-Output '$DONE'")
            }
        }
        val shown = PowerShell.run(script)?.split(DONE)?.size?.minus(1) ?: 0
        if (shown < list.size) list.drop(shown).filter { !it.quiet }.forEach(fallback)
    }

    override suspend fun remove(tags: List<String>) = withContext(Dispatchers.IO) {
        if (tags.isNotEmpty()) PowerShell.run(LOAD + tags.joinToString("; ") { "$HISTORY.Remove('${safe(it)}','$GROUP','${Startup.APP_ID}')" })
        Unit
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        PowerShell.run("$LOAD $HISTORY.Clear('${Startup.APP_ID}')")
        Unit
    }

    /** الوسم 64 حرفاً على الأكثر، وبلا ما يكسر الأمر */
    private fun safe(tag: String) = tag.map { if (it.isLetterOrDigit() && it.code < 128 || it in "-_:.") it else '_' }.joinToString("").takeLast(64)
}

/** إشعارات ويندوز باسم التطبيق: لون كل إشعار وأيقونته من نوعه */
class Notices internal constructor(private val context: Context, private val toaster: Toaster, private val design: () -> Design) {
    private val store = context.prefs("notices")
    private val folder = File(context.cacheDir, "notices")
    internal val links = Links(store["key"] ?: fresh())

    @Volatile var allowed = true
        private set

    private fun fresh(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.let(::b64).also { k -> store.edit { put("key", k) } }

    fun tap(text: String): Tap? = links.parse(text)

    /** إذن الإشعارات في إعدادات ويندوز الآن */
    suspend fun look() {
        allowed = toaster.allowed()
    }

    /** اسم التطبيق وأيقونته في الإشعارات */
    suspend fun register() = withContext(Dispatchers.IO) {
        if (!Startup.available) return@withContext
        val icon = File(context.filesDir, "notice.png")
        val _ = runCatching { if (!icon.isFile) icon.writeBytes(SvgImage.png(MadixRes.bytes("/img/brand_mark.svg"), 256)) }
        Startup.register(icon)
    }

    /**
     * يعرض ما استجد بترتيبه. [hushed]: ساعات الهدوء، فلا يرنّ إلا الخطر والباقي يتجمع بصمت.
     * [more] ما زاد على ما يُعرض، وله إشعار واحد يفتح صفحة التنبيهات.
     */
    suspend fun show(items: List<PushItem>, more: Int, owner: String, groups: List<PushGroup>, hushed: Boolean) {
        if (!allowed || items.isEmpty()) return
        val labels = groups.associate { it.key to it.label }
        // دفعة واحدة ترنّ مرة: آخرها، أو آخر خطر فيها
        val loud = items.indexOfLast { it.level in DANGER }.takeIf { it >= 0 } ?: items.lastIndex
        val list = withContext(Dispatchers.IO) {
            items.mapIndexed { i, item ->
                val hush = hushed && item.level !in DANGER && item.kind != "test"
                val label = labels[item.group] ?: item.typeLabel.orEmpty()
                Toast(
                    "${item.kind}:${item.tag}", toastXml(item, label, badge(item), links.open(Landing(owner, item)), if (item.kind == "alert") links.read(item.id, owner) else null, silent = i != loud || hush),
                    // دفعة كبيرة: آخر ثلاثة تظهر على الشاشة وما قبلها في مركز الإشعارات
                    quiet = hush || i < items.size - 3 && i != loud, title = item.title, text = item.message.orEmpty(), danger = item.level in DANGER,
                )
            } + listOfNotNull(
                if (more > 0) Toast("more", moreXml(more, links.open(Landing(owner, page = PAGE_ALERTS))), quiet = true, title = moreText(more), text = "", danger = false) else null,
            )
        }
        toaster.show(list)
        store.edit { items.filter { it.kind == "alert" }.forEach { put("$ALERT${it.id}", "${it.kind}:${it.tag}") } }
    }

    private fun shown(): Map<Long, String> = store.data.value.filterKeys { it.startsWith(ALERT) }.mapKeys { it.key.removePrefix(ALERT).toLongOrNull() ?: 0 }

    private suspend fun gone(ids: Map<Long, String>) {
        if (ids.isEmpty()) return
        store.edit { ids.keys.forEach { remove("$ALERT$it") } }
        // الوسم نفسه لتنبيه أحدث ما زال ظاهراً: يبقى
        val still = shown().values.toSet()
        toaster.remove(ids.values.distinct().filter { it !in still })
    }

    /** قُرئت هذه التنبيهات داخل التطبيق أو من زرها: إشعاراتها تختفي */
    suspend fun read(ids: Set<Long>) = gone(shown().filterKeys { it in ids })

    /** قُرئت التنبيهات كلها */
    suspend fun clearAlerts() = gone(shown())

    /** خروج من الحساب أو انتقال إلى شبكة أخرى: لا يبقى منه شيء على الشاشة */
    suspend fun clear() {
        store.edit { keys.removeAll { it.startsWith(ALERT) } }
        toaster.clear()
    }

    internal fun tint(level: String): Int = when (level) {
        in DANGER -> 0xFFD92D3A.toInt()
        "warning", "warn" -> 0xFFC77700.toInt()
        "success" -> 0xFF0B8F5A.toInt()
        else -> design().light.primary.toArgb()
    }

    /** أيقونة نوع الإشعار بيضاء على لونه، في ملف يقرؤه ويندوز */
    private fun badge(item: PushItem): File? = runCatching {
        val tint = tint(item.level)
        val name = when (item.kind) { "sale", "test" -> item.kind else -> item.type.filter { it.isLetterOrDigit() || it == '_' }.ifEmpty { "alert" } }
        val file = File(folder, "$name-${"%08x".format(tint)}.png")
        if (!file.isFile) {
            folder.mkdirs()
            file.outputStream().use { draw(item, tint).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        file
    }.getOrNull()

    internal fun draw(item: PushItem, tint: Int, side: Int = 192): Bitmap {
        val s = side.toFloat()
        val out = createBitmap(side, side)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, s, s, blend(tint, 0xFFFFFFFF.toInt(), 0.24f), blend(tint, 0xFF000000.toInt(), 0.1f), Shader.TileMode.CLAMP)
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
        private const val ALERT = "alert:"

        const val PAGE_PUSH = "push"
        const val PAGE_ALERTS = "alerts"
        const val PAGE_SESSIONS = "sessions"
        const val PAGE_SALES = "sales"
        const val PAGE_ROUTERS = "routers"

        private val DANGER = setOf("danger", "critical", "crit", "bad")

        private fun blend(a: Int, b: Int, k: Float): Int {
            fun ch(shift: Int) = (((a ushr shift and 0xFF) * (1 - k)) + ((b ushr shift and 0xFF) * k)).toInt() shl shift
            return ch(24) or ch(16) or ch(8) or ch(0)
        }
    }
}

internal fun moreText(more: Int) = if (more == 1) "وتنبيه آخر" else "وتنبيهات أخرى: ${Fmt.int(more)}"

private fun xml(s: String) = buildString {
    s.forEach { ch ->
        when {
            ch == '&' -> append("&amp;")
            ch == '<' -> append("&lt;")
            ch == '>' -> append("&gt;")
            ch == '"' -> append("&quot;")
            // ما لا يقبله XML من محارف التحكم
            ch < ' ' && ch != '\n' && ch != '\t' -> {}
            else -> append(ch)
        }
    }
}

/** نص الإشعار كما يقرؤه ويندوز */
internal fun toastXml(item: PushItem, label: String, badge: File?, open: String, read: String?, silent: Boolean): String {
    val at = Fmt.parse(item.createdAt)?.atZone(Fmt.zone ?: ZoneId.systemDefault())?.toInstant() ?: Instant.now()
    return buildString {
        append("<toast launch=\"${xml(open)}\" activationType=\"protocol\" displayTimestamp=\"${Instant.ofEpochSecond(at.epochSecond)}\"><visual><binding template=\"ToastGeneric\">")
        append("<text>${xml(item.title)}</text>")
        if (!item.message.isNullOrBlank()) append("<text>${xml(item.message)}</text>")
        if (label.isNotBlank()) append("<text placement=\"attribution\">${xml(label)}</text>")
        if (badge != null) append("<image placement=\"appLogoOverride\" src=\"${xml(badge.toURI().toString().replaceFirst("file:/", "file:///").replace("file:////", "file:///"))}\"/>")
        append("</binding></visual>")
        append(if (silent) "<audio silent=\"true\"/>" else "<audio src=\"ms-winsoundevent:Notification.${if (item.level in setOf("danger", "critical", "crit", "bad")) "Reminder" else "Default"}\"/>")
        if (read != null) append("<actions><action content=\"تمت القراءة\" activationType=\"protocol\" arguments=\"${xml(read)}\"/><action content=\"فتح\" activationType=\"protocol\" arguments=\"${xml(open)}\"/></actions>")
        append("</toast>")
    }
}

private fun moreXml(more: Int, open: String) =
    "<toast launch=\"${xml(open)}\" activationType=\"protocol\"><visual><binding template=\"ToastGeneric\"><text>${xml(moreText(more))}</text></binding></visual><audio silent=\"true\"/></toast>"
