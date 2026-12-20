package com.madixnexus.desktop.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalDateTime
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

    fun int(v: Number?): String = if (v == null) "—" else num0.format(v.toLong())
    fun num(v: Number?): String = if (v == null) "—" else num2.format(v.toDouble())
    fun one(v: Double?): String = if (v == null) "—" else num1.format(v)

    fun money(v: Number?, currency: String): String {
        if (v == null) return "—"
        val s = num2.format(v.toDouble())
        return if (currency.isBlank()) s else "$s $currency"
    }

    /** مقطع يُعرض من اليسار إلى اليمين داخل سطر عربي، فتبقى الإشارة يسار الرقم */
    fun ltr(s: String): String = "\u2066$s\u2069"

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
        return if (currency.isBlank()) s else "$s $currency"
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

    fun date(s: String?): String = parse(s)?.format(dayFmt) ?: "—"
    fun date(t: LocalDateTime): String = t.format(dayFmt)
    fun time(s: String?): String = parse(s)?.format(timeFmt) ?: "—"
    fun dateTime(s: String?): String = parse(s)?.let { "${it.format(dayFmt)}  ${it.format(timeFmt)}" } ?: "—"

    /** زمن نسبي: الآن، منذ 5 د، منذ 3 س، أمس 14:20، أو التاريخ */
    fun ago(s: String?, now: LocalDateTime = LocalDateTime.now()): String {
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
    fun until(s: String?, now: LocalDateTime = LocalDateTime.now()): String {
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

    fun greeting(hour: Int = LocalDateTime.now().hour): String = when (hour) {
        in 5..11 -> "صباح الخير"
        in 12..17 -> "نهارك سعيد"
        else -> "مساء الخير"
    }
}
