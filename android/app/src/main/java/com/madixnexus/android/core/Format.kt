package com.madixnexus.android.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** تنسيق الأرقام والمدد والتواريخ بأرقام لاتينية وتسميات عربية */
object Fmt {
    private val sym = DecimalFormatSymbols(Locale.US)
    private val num0 = DecimalFormat("#,##0", sym)
    private val num2 = DecimalFormat("#,##0.##", sym)
    private val num1 = DecimalFormat("0.#", sym)
    private val serverFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)
    private val dayFmt = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val shortDayFmt = DateTimeFormatter.ofPattern("MM/dd", Locale.US)

    /** توقيت الشبكة كما أرسله الخادم: الأوقات الواردة منه محلية، فيُقاس عليها ولو اختلف توقيت الهاتف */
    @Volatile var zone: ZoneOffset? = null

    fun now(): LocalDateTime = zone?.let { LocalDateTime.now(it) } ?: LocalDateTime.now()
    fun today(): LocalDate = now().toLocalDate()

    fun int(v: Number?): String = if (v == null) "—" else minus(num0.format(v.toLong()))
    fun num(v: Number?): String = if (v == null) "—" else minus(num2.format(v.toDouble()))
    fun one(v: Double?): String = if (v == null) "—" else minus(num1.format(v))

    /** السالب معزول باتجاه اليسار، وإلا انتقلت إشارته إلى يمين الرقم في السطر العربي */
    private fun minus(s: String): String = if (s == "-0") "0" else if (s.startsWith('-')) ltr("−" + s.drop(1)) else s

    fun money(v: Number?, currency: String): String {
        if (v == null) return "—"
        return priced(num(v), currency)
    }

    /** الرقم وعملته لا يفترقان في سطرين، والعملة اللاتينية (USD) تبقى بعد رقمها */
    private fun priced(n: String, currency: String): String = if (currency.isBlank()) n else iso("$n\u00A0$currency")

    /**
     * نص من الخادم فيه مبالغ وفترات معزولة من اليسار إلى اليمين: تُعاد إلى شكلها في التطبيق،
     * العملة بعد الرقم باتجاه السطر، والفترة من بدايتها إلى نهايتها كما تُقرأ بالعربية
     */
    fun retell(s: String, currency: String): String {
        if ('\u2066' !in s) return s
        val dates = IsolatedRange.replace(s) { m -> "${date(m.groupValues[1])} — ${date(m.groupValues[2])}" }
        if (currency.isBlank()) return dates
        return Regex("\u2066([-−+]?)([\\d.,]+) " + Regex.escape(currency) + "\u2069").replace(dates) { m ->
            val (sign, n) = m.destructured
            (if (sign.isEmpty()) n else ltr((if (sign == "-") "−" else sign) + n)) + "\u00A0" + currency
        }
    }

    private val IsolatedRange = Regex("\u2066(\\d{4}-\\d{2}-\\d{2}) — (\\d{4}-\\d{2}-\\d{2})\u2069")

    /** قياسات سالبة داخل نص عربي من الخادم (-81 dBm): الإشارة تبقى يسار الرقم والوحدة بعده */
    fun readings(s: String): String = Negative.replace(s) { ltr(it.value) }

    private val Negative = Regex("(?<![\\w\u2066])[-−]\\d+(?:[.,]\\d+)*(?: ?(?:dBm|dB|ms|V|°C|%))?")

    /** مقطع يُعرض من اليسار إلى اليمين داخل سطر عربي، فتبقى الإشارة يسار الرقم */
    fun ltr(s: String): String = "\u2066$s\u2069"

    /**
     * اسم أو قيمة قد تكون لاتينية (LiteBeam 5AC) بجانب غيرها في سطر عربي: تُعزل فلا تسحب الرقم الذي يليها
     * إلى اتجاهها. العربي وحده والأرقام وحدها كما هي.
     */
    fun iso(s: String): String = when {
        s.none { Character.getDirectionality(it) == Character.DIRECTIONALITY_LEFT_TO_RIGHT } -> s
        s.any { it in '\u0600'..'\u06FF' } -> "\u2067$s\u2069"
        else -> ltr(s)
    }

    /** وحدة قياس بجانب رقمها: اللاتينية والرموز (°C) تُعزل باتجاهها، والعربية كما هي */
    fun unit(s: String): String = if (s.any { it in '\u0600'..'\u06FF' }) s else ltr(s)

    /** رقم بإشارته: +5 أو −12.5 */
    fun signed(v: Number?, suffix: String = ""): String {
        if (v == null) return "—"
        val d = v.toDouble()
        val sign = if (d > 0) "+" else if (d < 0) "−" else ""
        return ltr(sign + num2.format(abs(d)) + suffix)
    }

    /** مبلغ بإشارته، والعملة في موضعها المعتاد */
    fun signedMoney(v: Number?, currency: String): String {
        if (v == null) return "—"
        val s = signed(v)
        return priced(s, currency)
    }

    /** اختصار الأرقام الكبيرة: 12.4K */
    fun compact(v: Double): String = when {
        abs(v) >= 1_000_000 -> num1.format(v / 1_000_000) + "M"
        abs(v) >= 10_000 -> num1.format(v / 1_000) + "K"
        else -> num2.format(v)
    }

    /** الحجم بوحدته، ويبقى من اليسار إلى اليمين داخل السطر العربي: 1.2 GB */
    fun bytes(b: Long?): String {
        if (b == null) return "—"
        val v = b.toDouble()
        return ltr(when {
            v >= 1e12 -> num1.format(v / 1e12) + " TB"
            v >= 1e9 -> num1.format(v / 1e9) + " GB"
            v >= 1e6 -> num1.format(v / 1e6) + " MB"
            v >= 1e3 -> num1.format(v / 1e3) + " KB"
            else -> num0.format(v) + " B"
        })
    }

    /** السرعة بوحدتها، من اليسار إلى اليمين كذلك: 65.5 Mbps */
    fun bps(b: Long?): String {
        if (b == null) return "—"
        val v = b.toDouble()
        return ltr(when {
            v >= 1e9 -> num1.format(v / 1e9) + " Gbps"
            v >= 1e6 -> num1.format(v / 1e6) + " Mbps"
            v >= 1e3 -> num1.format(v / 1e3) + " Kbps"
            else -> num0.format(v) + " bps"
        })
    }

    /** السرعة رقماً ووحدة منفصلين: 465 و Mbps */
    fun rate(bps: Long?): Pair<String, String> {
        val b = bps ?: return "—" to "Mbps"
        fun trim(v: Double, digits: Int): String = String.format(Locale.US, "%.${digits}f", v).trimEnd('0').trimEnd('.')
        return when {
            b < 1_000_000 -> Math.round(b / 1000.0).toString() to "Kbps"
            b < 1_000_000_000 -> {
                val m = b / 1_000_000.0
                (if (m < 100) trim(m, 1) else Math.round(m).toString()) to "Mbps"
            }
            else -> trim(b / 1_000_000_000.0, 2) to "Gbps"
        }
    }

    /** مدة مختصرة: 3ي 4س، 2س 15د، 40د، 35ث */
    fun duration(seconds: Long?): String {
        if (seconds == null) return "—"
        val s = abs(seconds)
        val d = s / 86400
        val h = (s % 86400) / 3600
        val m = (s % 3600) / 60
        return when {
            d > 0 -> if (h > 0) "${d}ي ${h}س" else "${d}ي"
            h > 0 -> if (m > 0) "${h}س ${m}د" else "${h}س"
            m > 0 -> "${m}د"
            else -> "${s}ث"
        }
    }

    /** مدة بالكلمات للحدود: ساعة، 3 أيام، 30 يوماً */
    fun span(seconds: Long?): String {
        if (seconds == null || seconds <= 0) return "بلا حد"
        val days = seconds / 86400.0
        val hours = seconds / 3600.0
        return when {
            seconds % 86400 == 0L -> days(days.roundToLong())
            seconds % 3600 == 0L -> hours(hours.roundToLong())
            seconds >= 3600 -> "${num1.format(hours)} ساعة"
            else -> "${seconds / 60} دقيقة"
        }
    }

    private fun days(n: Long) = when {
        n == 1L -> "يوم"
        n == 2L -> "يومان"
        n in 3..10 -> "$n أيام"
        else -> "$n يوماً"
    }

    private fun hours(n: Long) = when {
        n == 1L -> "ساعة"
        n == 2L -> "ساعتان"
        n in 3..10 -> "$n ساعات"
        else -> "$n ساعة"
    }

    fun parse(s: String?): LocalDateTime? {
        if (s.isNullOrBlank()) return null
        return runCatching { LocalDateTime.parse(s.take(19), serverFmt) }.getOrNull()
            ?: runCatching { LocalDate.parse(s.take(10)).atStartOfDay() }.getOrNull()
    }

    /** وقت محفوظ على الجهاز (ملّي ثانية) بصيغة أوقات الخادم وتوقيت الشبكة، لتأخذه بقية الدوال */
    fun at(ms: Long): String = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), zone ?: ZoneId.systemDefault()).format(serverFmt)

    fun date(s: String?): String = parse(s)?.format(dayFmt) ?: "—"
    fun date(t: LocalDateTime): String = t.format(dayFmt)
    fun time(s: String?): String = parse(s)?.format(timeFmt) ?: "—"
    /** اليوم والشهر بلا سنة للجداول الضيقة: 12/24 */
    fun dayMonth(s: String?): String = parse(s)?.format(shortDayFmt) ?: "—"

    /** وقت حدث في سجل: الساعة وحدها لليوم، ومعها اليوم لما قبله، والتاريخ كاملاً لسنة أخرى */
    fun stamp(s: String?, now: LocalDateTime = Fmt.now()): String {
        val t = parse(s) ?: return "—"
        return when {
            t.toLocalDate() == now.toLocalDate() -> t.format(timeFmt)
            t.year == now.year -> ltr("${t.format(shortDayFmt)}  ${t.format(timeFmt)}")
            else -> ltr("${t.format(dayFmt)}  ${t.format(timeFmt)}")
        }
    }

    fun dateTime(s: String?): String = parse(s)?.let { "${it.format(dayFmt)}  ${it.format(timeFmt)}" } ?: "—"

    /** زمن نسبي: الآن، منذ 5 د، منذ 3 س، أمس 14:20، أو التاريخ */
    fun ago(s: String?, now: LocalDateTime = Fmt.now()): String {
        val t = parse(s) ?: return "—"
        val sec = ChronoUnit.SECONDS.between(t, now)
        if (sec < 0) return dateTime(s)
        return when {
            sec < 45 -> "الآن"
            sec < 3600 -> "منذ ${maxOf(1, sec / 60)} د"
            sec < 86400 && t.toLocalDate() == now.toLocalDate() -> "منذ ${sec / 3600} س"
            t.toLocalDate() == now.toLocalDate().minusDays(1) -> "أمس ${t.format(timeFmt)}"
            sec < 7 * 86400 -> "منذ ${sec / 86400} ي"
            else -> t.format(dayFmt)
        }
    }

    /** الوقت المتبقي حتى تاريخ: بعد 3ي، انتهى */
    fun until(s: String?, now: LocalDateTime = Fmt.now()): String {
        val t = parse(s) ?: return "—"
        val sec = ChronoUnit.SECONDS.between(now, t)
        return if (sec <= 0) "انتهى" else "بعد ${duration(sec)}"
    }

    fun month(ym: String): String {
        val months = listOf("كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران", "تموز", "آب", "أيلول", "تشرين الأول", "تشرين الثاني", "كانون الأول")
        val parts = ym.split("-")
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return ym
        return "${months[(m - 1).coerceIn(0, 11)]} ${parts[0]}"
    }

    /** رقم لحقل إدخال: بلا فواصل آلاف ولا أصفار زائدة (150 أو 37.5) */
    fun plain(v: Double?): String {
        if (v == null) return ""
        return java.math.BigDecimal.valueOf((v * 100).roundToLong(), 2).stripTrailingZeros().toPlainString()
    }

    /** قراءة رقم كتبه المستخدم بأرقام عربية أو لاتينية */
    fun toDouble(s: String): Double? {
        val latin = buildString {
            s.trim().forEach { ch ->
                append(
                    when (ch) {
                        in '٠'..'٩' -> '0' + (ch - '٠')
                        in '۰'..'۹' -> '0' + (ch - '۰')
                        '٫', ',' -> '.'
                        else -> ch
                    },
                )
            }
        }
        return latin.toDoubleOrNull()
    }

    fun greeting(hour: Int = Fmt.now().hour): String = when (hour) {
        in 5..11 -> "صباح الخير"
        in 12..17 -> "نهارك سعيد"
        else -> "مساء الخير"
    }
}

/** أجزاء سطر واحد تفصلها نقطة (اسم · قيمة · وقت)، كل جزء معزول عن اتجاه جاره */
fun Iterable<String>.dots(): String = joinToString(" · ") { Fmt.iso(it) }

fun dots(vararg parts: String): String = parts.asIterable().dots()
