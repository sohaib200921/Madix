package com.madixnexus.android.core

import java.math.BigDecimal
import java.math.RoundingMode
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
    private val num0 = Pattern("#,##0")
    private val num2 = Pattern("#,##0.##")
    private val num1 = Pattern("#,##0.#")
    private val cents = Pattern("#,##0.00")
    private val serverFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)
    private val dayFmt = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val shortDayFmt = DateTimeFormatter.ofPattern("MM/dd", Locale.US)

    /**
     * نمط أرقام يقرّب كالخادم: النصف إلى أعلى (12.25 ← 12.3) على الرقم كما يُكتب لا كما يُخزَّن.
     * القفل لأن DecimalFormat لا يحتمل خيطين معاً: التقرير يُرسم للطباعة في الخلفية والشاشة تعرض أرقامها.
     */
    private class Pattern(pattern: String) {
        private val f = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).apply { roundingMode = RoundingMode.HALF_UP }
        fun format(v: Number): String = synchronized(f) { if (v is Double && v.isFinite()) f.format(BigDecimal.valueOf(v)) else f.format(v) }
    }

    /** توقيت الشبكة كما أرسله الخادم: الأوقات الواردة منه محلية، فيُقاس عليها ولو اختلف توقيت الهاتف */
    @Volatile var zone: ZoneOffset? = null

    fun now(): LocalDateTime = zone?.let { LocalDateTime.now(it) } ?: LocalDateTime.now()
    fun today(): LocalDate = now().toLocalDate()

    fun int(v: Number?): String = if (v == null) "—" else minus(num0.format(v.toLong()))
    fun num(v: Number?): String = if (v == null) "—" else minus(num2.format(v.toDouble()))
    fun one(v: Double?): String = if (v == null) "—" else minus(num1.format(v))

    /** السالب معزول باتجاه اليسار، وإلا انتقلت إشارته إلى يمين الرقم في السطر العربي */
    private fun minus(s: String): String = if (s == "-0") "0" else if (s.startsWith('-')) ltr("−" + s.drop(1)) else s

    /** المبلغ كما في الموقع: بلا كسور إن كان صحيحاً، وإلا فبمنزلتين (45 ₪، 45.50 ₪) */
    fun money(v: Number?, currency: String): String {
        if (v == null) return "—"
        return priced(amount(v), currency)
    }

    /** رقم المبلغ وحده، لمن يكتب العملة بخط أصغر بجانبه */
    fun amount(v: Number?): String = if (v == null) "—" else minus(price(v.toDouble()))

    private fun price(v: Double): String = (if (abs(v - Math.rint(v)) < 0.005) num0 else cents).format(v)

    /** مبلغ في مساحة ضيقة: كاملاً حتى عشرة آلاف، ثم مختصراً (12.4K ₪) والعملة في موضعها المعتاد */
    fun shortMoney(v: Double, currency: String): String = when {
        abs(v) < 10_000 -> money(v, currency)
        currency.isNotBlank() && currency.none { Character.isLetter(it) } -> "\u200F${compact(v)}\u200F\u00A0$currency"
        else -> priced(compact(v), currency)
    }

    /** الرقم وعملته لا يفترقان في سطرين، والعملة اللاتينية (USD) تبقى بعد رقمها */
    private fun priced(n: String, currency: String): String = if (currency.isBlank()) n else iso("$n\u00A0$currency")

    /**
     * جملة جاهزة من الخادم أو عنوان نافذة: التاريخ والنسبة والقياس وعنوان MAC و#12 والسالب يبقى كل منها بترتيبه داخل السطر العربي.
     * وما عزله الخادم من مبالغ وفترات يعود إلى شكله في التطبيق: العملة بعد الرقم باتجاه السطر، والفترة من بدايتها إلى نهايتها.
     */
    fun prose(s: String): String {
        val arabic = s.any { it in '\u0600'..'\u06FF' }
        // «+936» و«-81 dBm» وحدهما ينقلبان أيضاً في الواجهة العربية. وما يبدأ بتاريخ يبقى كما وصل
        if (!arabic && '\u2066' !in s) return if (Mixed.matches(s) && Day.find(s) == null) ltr(slashed(s)) else s
        return Mixed.replace(s) { m -> if (m.value[0] == '\u2066') isolated(m.value) else if (arabic) ltr(slashed(m.value)) else m.value }
    }

    private fun isolated(s: String): String {
        Range.matchEntire(s)?.let { m -> return "\u200F${slashed(m.groupValues[1])} — ${slashed(m.groupValues[2])}" }
        val (sign, n, currency) = Priced.matchEntire(s)?.destructured ?: return slashed(s)
        return "\u200F" + (if (sign.isEmpty()) n else ltr((if (sign == "-") "−" else sign) + n)) + "\u00A0" + currency
    }

    /** التاريخ بالشرطة المائلة كما في بقية التطبيق، والسالب بعلامته */
    private fun slashed(s: String): String = Day.replace(s) { it.value.replace('-', '/') }.let { if (it.startsWith('-')) "−" + it.drop(1) else it }

    private val Day = Regex("(?<![A-Za-z0-9_/.:#-])(?:19|20)\\d{2}-(?:0[1-9]|1[0-2])(?:-[0-3]\\d)?(?![A-Za-z0-9_/-]|\\.[A-Za-z0-9])")
    private val Range = Regex("\u2066(\\d{4}-\\d{2}-\\d{2}) — (\\d{4}-\\d{2}-\\d{2})\u2069")
    private val Priced = Regex("\u2066([-−+]?)([\\d.,]+) ((?:\\p{Sc}|[\u0600-\u06FF.]){1,8})\u2069")

    /** ما يختل ترتيبه بعد كلمة عربية. الحروف مكتوبة صراحة: \w في أندرويد يشمل العربية وفي الاختبارات لا */
    private val Mixed = Regex(
        "\u2066[^\u2069]*\u2069" +
            "|${Day.pattern}(?: \\d{2}:\\d{2}(?::\\d{2})?)?" +
            "|(?<![A-Za-z0-9:])(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}(?![A-Za-z0-9:])" +
            "|(?<![A-Za-z0-9_#])#\\d+" +
            "|(?<![A-Za-z0-9_])\\d+•+\\d+" +
            "|(?<![A-Za-z0-9_.×])\\d+(?:\\.\\d+)? ?× ?\\d+(?:\\.\\d+)?" +
            "|(?:(?<![A-Za-z0-9_.\u0600-\u06FF])[-−+]|(?<![A-Za-z0-9_.,/:#-]))\\d+(?:[.,]\\d+)*(?: ?%| ?°C| (?:dBm|dB|ms|V|A|Ah|W|[KMG]?bps|[KMGT]?B|[MG]Hz|km|m)(?![A-Za-z0-9]))" +
            "|(?<![A-Za-z0-9_.\u0600-\u06FF])[-−+]\\d+(?:[.,]\\d+)*",
    )

    /**
     * مقطع يُعرض من اليسار إلى اليمين داخل سطر عربي، فتبقى الإشارة يسار الرقم. ما فيه من عزل سابق يُزال:
     * أندرويد يقلب ترتيب العزل المتداخل حين يسبقه رقم في السطر نفسه.
     */
    fun ltr(s: String): String = "\u2066${s.replace(Isolates, "")}\u2069"

    private val Isolates = Regex("[\u2066-\u2069]")

    /** نسبة مئوية: علامتها يمين الرقم دائماً، ولو سبقها كلام عربي */
    fun percent(v: Number?): String = if (v == null) "—" else percent(num(v))
    fun percent(v: String): String = ltr("$v%")

    /** رقم عملية أو مهمة: #12 ولو سبقه كلام عربي */
    fun id(v: Any): String = ltr("#$v")

    /** مقاس: العرض يسار علامة الضرب دائماً */
    fun size(w: Number?, h: Number?): String = ltr("${num(w)}×${num(h)}")

    /**
     * اسم أو قيمة قد تكون لاتينية (LiteBeam 5AC) بجانب غيرها في سطر عربي: تُعزل فلا تسحب الرقم الذي يليها
     * إلى اتجاهها. العربي وحده والأرقام وحدها وما عُزلت أجزاؤه من قبل كما هي، والمختلط (مختبر MADIX) تحدّه علامتا
     * اتجاه لا عزل: العزل فيه كلمتان باتجاهين، وأندرويد يقلب ترتيبهما بعد رقم في السطر.
     */
    fun iso(s: String): String {
        val bare = s.replace(Isolated, "")
        val arabic = s.any { it in '\u0600'..'\u06FF' }
        return when {
            bare.none { Character.getDirectionality(it) == Character.DIRECTIONALITY_LEFT_TO_RIGHT } -> if (!arabic && Dashed.containsMatchIn(bare)) ltr(s) else s
            arabic -> "\u200F$s\u200F"
            else -> ltr(s)
        }
    }

    private val Isolated = Regex("\u2066[^\u2069]*\u2069")

    /** أرقام بينها شرطة (0599-123456): ينقلب جزآها بعد كلمة عربية ولو خلت من الحروف */
    private val Dashed = Regex("\\d[-_]\\d")

    /** وحدة قياس بجانب رقمها: اللاتينية والرموز (°C) تُعزل باتجاهها، والعربية كما هي */
    fun unit(s: String): String = if (s.any { it in '\u0600'..'\u06FF' }) s else ltr(s)

    /** رقم بإشارته: +5 أو −12.5 */
    fun signed(v: Number?, suffix: String = ""): String = if (v == null) "—" else signed(v.toDouble(), num2::format, suffix)

    private fun signed(d: Double, text: (Double) -> String, suffix: String = ""): String = ltr((if (d > 0) "+" else if (d < 0) "−" else "") + text(abs(d)) + suffix)

    /** مبلغ بإشارته، والعملة في موضعها المعتاد */
    fun signedMoney(v: Number?, currency: String): String {
        if (v == null) return "—"
        return priced(signed(v.toDouble(), ::price), currency)
    }

    /** اختصار الأرقام الكبيرة: 12.4K و1.25M. top أكبر قيم المحور، فتُكتب قيمه كلها بوحدة واحدة (2.5K و10K) */
    fun compact(v: Double, top: Double = v): String = minus(
        when {
            abs(v) >= 1_000_000 -> num2.format(v / 1_000_000) + "M"
            abs(v) >= (if (abs(top) >= 10_000) 1_000 else 10_000) -> num1.format(v / 1_000) + "K"
            else -> num2.format(v)
        },
    )

    /**
     * الحجم بوحدته، ويبقى من اليسار إلى اليمين داخل السطر العربي: 1.2 GB. الوحدة 1024 كما يخزّن الخادم حدود
     * الباقات ويعرضها الموقع: باقة 10 GB تظهر 10 GB لا 10.7
     */
    fun bytes(b: Long?): String {
        if (b == null) return "—"
        var v = b.toDouble().coerceAtLeast(0.0)
        var i = 0
        while (v >= 1024 && i < ByteUnits.lastIndex) { v /= 1024; i++ }
        return ltr(num1.format(v) + " " + ByteUnits[i])
    }

    private val ByteUnits = listOf("B", "KB", "MB", "GB", "TB", "PB")

    /** السرعة بوحدتها (1000)، من اليسار إلى اليمين كذلك: 65.5 Mbps، ومن 100 فأكثر بلا كسور كما في الموقع */
    fun bps(b: Long?): String {
        if (b == null) return "—"
        var v = b.toDouble()
        var i = 0
        while (v >= 1000 && i < RateUnits.lastIndex) { v /= 1000; i++ }
        return ltr((if (i == 0 || v >= 100) num0 else num1).format(v) + " " + RateUnits[i])
    }

    private val RateUnits = listOf("bps", "Kbps", "Mbps", "Gbps")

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

    /** مدة بالكلمات للحدود: ساعة، 3 أيام، 30 يوماً. [of] لما يأتي بعد «من»: يومين لا يومان */
    fun span(seconds: Long?, of: Boolean = false): String {
        if (seconds == null || seconds <= 0) return "بلا حد"
        val days = seconds / 86400.0
        val hours = seconds / 3600.0
        return when {
            seconds % 86400 == 0L -> days(days.roundToLong(), of)
            seconds % 3600 == 0L -> hours(hours.roundToLong(), of)
            seconds >= 3600 -> "${num1.format(hours)} ساعة"
            else -> "${seconds / 60} دقيقة"
        }
    }

    private fun days(n: Long, of: Boolean) = when {
        n == 1L -> "يوم"
        n == 2L -> if (of) "يومين" else "يومان"
        n in 3..10 -> "$n أيام"
        else -> "$n يوماً"
    }

    private fun hours(n: Long, of: Boolean) = when {
        n == 1L -> "ساعة"
        n == 2L -> if (of) "ساعتين" else "ساعتان"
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

    /** وقت حدث في سجل: الساعة وحدها لليوم، ومعها اليوم لما قبله، والتاريخ كاملاً لسنة أخرى. التاريخ قبل الساعة بترتيب القراءة كما في [dateTime] */
    fun stamp(s: String?, now: LocalDateTime = Fmt.now()): String {
        val t = parse(s) ?: return "—"
        return when {
            t.toLocalDate() == now.toLocalDate() -> t.format(timeFmt)
            t.year == now.year -> "${t.format(shortDayFmt)}  ${t.format(timeFmt)}"
            else -> dateTime(s)
        }
    }

    fun dateTime(s: String?): String = parse(s)?.let { "${it.format(dayFmt)}  ${it.format(timeFmt)}" } ?: "—"

    /** وقت كتبه جهاز MikroTik: «2026-12-05 22:10:01» في الإصدارات الحديثة و«dec/05/2026 22:10:01» في القديمة. ما لا يُفهم يبقى كما هو */
    fun device(s: String): String {
        val old = OldRouterOs.matchEntire(s.trim())?.destructured?.let { (m, d, y, t) ->
            val month = Months.indexOf(m.lowercase(Locale.US)) + 1
            if (month == 0) null else "$y-${two(month)}-$d $t"
        }
        return dateTime(old ?: s).takeIf { it != "—" } ?: s
    }

    private val OldRouterOs = Regex("([a-zA-Z]{3})/(\\d{2})/(\\d{4}) (\\d{2}:\\d{2}:\\d{2})")
    private val Months = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private fun two(n: Int) = n.toString().padStart(2, '0')

    /** اسم ملف أو مسار طويل: ينتقل إلى السطر التالي بعد / أو - أو _ أو نقطة، لا في وسط كلمة */
    fun path(s: String): String = s.replace(PathMark, "$0\u200B")

    private val PathMark = Regex("[/._-](?=[^/._-])")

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

    /** «ديسمبر 2026»: أسماء الشهور كما في الموقع وما يرسله الخادم */
    fun month(ym: String): String {
        val parts = ym.split("-")
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return ym
        return "${MonthNames[(m - 1).coerceIn(0, 11)]} ${parts[0]}"
    }

    /** «25 ديسمبر 2026» */
    fun longDate(d: LocalDate): String = "${d.dayOfMonth} ${MonthNames[d.monthValue - 1]} ${d.year}"

    /** «الجمعة» */
    fun weekday(d: LocalDate): String = DayNames[d.dayOfWeek.value % 7]

    private val MonthNames = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    private val DayNames = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")

    /** رقم لحقل إدخال: بلا فواصل آلاف ولا أصفار زائدة (150 أو 37.5) */
    fun plain(v: Double?): String {
        if (v == null) return ""
        return BigDecimal.valueOf((v * 100).roundToLong(), 2).stripTrailingZeros().toPlainString()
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
fun Iterable<String>.dots(): String = joinToString("\u00A0· ") { Fmt.iso(it) }

fun dots(vararg parts: String): String = parts.asIterable().dots()
