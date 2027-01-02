package com.madixnexus.desktop.core

import com.madixnexus.desktop.ui.screens.subs.dayCount
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

/** صيغ العرض المشتركة: الزمن النسبي، والأحجام والسرعات معزولة الاتجاه داخل النص العربي */
class FormatTest {

    private val now = LocalDateTime.of(2026, 12, 20, 17, 0, 0)

    @Test
    fun agoNeverSaysZeroMinutes() {
        assertEquals("الآن", Fmt.ago("2026-12-20 16:59:30", now))
        assertEquals("منذ 1 د", Fmt.ago("2026-12-20 16:59:10", now))
        assertEquals("منذ 1 د", Fmt.ago("2026-12-20 16:58:30", now))
        assertEquals("منذ 30 د", Fmt.ago("2026-12-20 16:30:00", now))
        assertEquals("منذ 2 س", Fmt.ago("2026-12-20 15:00:00", now))
    }

    @Test
    fun measuresAreWrittenInArabic() {
        assertEquals("65.5 ميغابت".nb(), Fmt.measure("65.5", "Mbps"))
        assertEquals("${left("−3")}\u00A0فولت", Fmt.measure("−3", "V"))
        assertEquals("${left("12 / 34")}\u00A0غيغابايت", Fmt.measure("12 / 34", "GB"))
        assertEquals("ما لا اسم عربياً له يبقى بترتيبه", left("-81 dBm"), Fmt.measure("-81", "dBm"))
        assertEquals("${left("5/10")}\u00A0ميغابت", Fmt.limits("5M/10M"))
        assertEquals("${left("512/—")}\u00A0كيلوبت", Fmt.limits("512k/0"))
        assertEquals("512 كيلوبت / 3 ميغابت".nb(), Fmt.limits("512k/3M").replace(" / ", "\u00A0/\u00A0"))
        assertEquals("بلا حد", Fmt.limits("0/0"))
        assertEquals("auto", Fmt.limits("auto"))
        assertEquals(left("7.16"), Fmt.version("7.16 (stable)"))
        assertEquals("—", Fmt.ago(null, now))
    }

    /** الأحجام والسرعات كما يكتبها الموقع نفسه (fmt_bytes وfmt_rate) ووحداتها بالعربية: الباقة 10 غيغابايت تظهر 10 في الاثنين */
    @Test
    fun sizesAndRatesReadAsOnTheSite() {
        assertEquals("0 بايت".nb(), Fmt.bytes(0))
        assertEquals("1,000 بايت".nb(), Fmt.bytes(1000))
        assertEquals("1 كيلوبايت".nb(), Fmt.bytes(1024))
        assertEquals("10 غيغابايت".nb(), Fmt.bytes(10L * 1024 * 1024 * 1024))
        assertEquals("512 ميغابايت".nb(), Fmt.bytes(512L * 1024 * 1024))
        assertEquals("1.2 تيرابايت".nb(), Fmt.bytes(1_300_000_000_000))
        assertEquals("—", Fmt.bytes(null))
        assertEquals("950 بت".nb(), Fmt.bps(950))
        assertEquals("65.5 ميغابت".nb(), Fmt.bps(65_500_000))
        assertEquals("442 ميغابت".nb(), Fmt.bps(442_343_951))
        assertEquals("1.3 غيغابت".nb(), Fmt.bps(1_250_000_000))
    }

    /** المبالغ بمنزلتين إن كان فيها كسر، والتقريب كالخادم: النصف إلى أعلى */
    @Test
    fun amountsKeepBothDecimals() {
        assertEquals("45\u00A0₪", Fmt.money(45.0, "₪"))
        assertEquals("45.50\u00A0₪", Fmt.money(45.5, "₪"))
        assertEquals("1,962.75\u00A0₪", Fmt.money(1962.75, "₪"))
        assertEquals("12.35\u00A0₪", Fmt.money(12.345, "₪"))
        assertEquals("${left("−40.50")}\u00A0₪", Fmt.money(-40.5, "₪"))
        assertEquals("${left("+0.50")}\u00A0₪", Fmt.signedMoney(0.5, "₪"))
        assertEquals("1.50", Fmt.amount(1.5))
        assertEquals("0.3", Fmt.one(0.25))
        // المختصر: كامل حتى عشرة آلاف، والعملة في موضعها بعده
        assertEquals("9,999.50\u00A0₪", Fmt.shortMoney(9999.5, "₪"))
        assertEquals("\u200F12.4\u00A0ألف\u200F\u00A0₪", Fmt.shortMoney(12_400.0, "₪"))
        assertEquals("\u200F1.25\u00A0مليون\u200F\u00A0₪", Fmt.shortMoney(1_250_000.0, "₪"))
        assertEquals(right("12.4\u00A0ألف\u00A0USD"), Fmt.shortMoney(12_400.0, "USD"))
    }

    @Test
    fun rateSplitsValueAndUnit() {
        assertEquals("—" to "ميغابت", Fmt.rate(null))
        assertEquals("0" to "كيلوبت", Fmt.rate(0))
        assertEquals("850" to "كيلوبت", Fmt.rate(850_000))
        assertEquals("1" to "ميغابت", Fmt.rate(1_000_000))
        assertEquals("65.5" to "ميغابت", Fmt.rate(65_500_000))
        assertEquals("442" to "ميغابت", Fmt.rate(442_343_951))
        assertEquals("1.25" to "غيغابت", Fmt.rate(1_250_000_000))
        assertEquals("2" to "غيغابت", Fmt.rate(2_000_000_000))
    }

    // اللاتيني معزول باتجاه اليسار (2066 وإغلاقها 2069)، والمختلط بين علامتي اتجاه اليمين (200F)
    private fun String.nb() = replace(' ', '\u00A0')
    private fun left(s: String) = "\u2066$s\u2069"
    private fun right(s: String) = "\u200F$s\u200F"

    @Test
    fun latinNamesDoNotPullTheNumberBesideThem() {
        assertEquals("برج الرمال", Fmt.iso("برج الرمال"))
        assertEquals("2 قطعة", Fmt.iso("2 قطعة"))
        assertEquals("2026/12/24", Fmt.iso("2026/12/24"))
        assertEquals(left("LiteBeam 5AC"), Fmt.iso("LiteBeam 5AC"))
        assertEquals("ما يبدأ برقم وفيه شرطة ينقلب بعد العربية", left("10-ali"), Fmt.iso("10-ali"))
        assertEquals("ولو كان كله أرقاماً", left("0599-123456"), Fmt.iso("0599-123456"))
        assertEquals("مدى مكتوب بالعربية كما هو", "من 5-10 أيام", Fmt.iso("من 5-10 أيام"))
        assertEquals(right("بطارية 100Ah"), Fmt.iso("بطارية 100Ah"))
        // لا عزل داخل عزل: أندرويد يقلب ترتيبه إن سبقه رقم في السطر
        assertEquals("1.4 غيغابايت".nb(), Fmt.iso(Fmt.bytes(1_500_000_000)))
        assertEquals(left("−40\u00A0USD"), Fmt.money(-40, "USD"))
        assertEquals("${left("LiteBeam 5AC")}\u00A0· 2 قطعة", dots("LiteBeam 5AC", "2 قطعة"))
        // النقطة تلتصق بما قبلها: لا يبدأ سطر بها حين يضيق العرض
        assertEquals("برج الرمال\u00A0· غزة", listOf("برج الرمال", "غزة").dots())
        assertEquals("", emptyList<String>().dots())
    }

    @Test
    fun percentSignStaysRightOfItsNumber() {
        assertEquals("خصم ${left("10%")}", "خصم ${Fmt.percent(10)}")
        assertEquals(left("12.5%"), Fmt.percent(12.5))
        assertEquals(left("−3%"), Fmt.percent(-3))
        assertEquals("—", Fmt.percent(null))
    }

    @Test
    fun unitsAndMoneyStayBesideTheirNumber() {
        assertEquals("ساعة", Fmt.unit("ساعة"))
        assertEquals(left("°C"), Fmt.unit("°C"))
        assertEquals("1,250\u00A0₪", Fmt.money(1250, "₪"))
        assertEquals(left("1,250\u00A0USD"), Fmt.money(1250, "USD"))
        assertEquals("1,250", Fmt.money(1250, ""))
        assertEquals("—", Fmt.money(null, "₪"))
        assertEquals("${left("+5")}\u00A0₪", Fmt.signedMoney(5, "₪"))
        assertEquals("—", Fmt.signedMoney(null, "₪"))
        // الملفات والبحث بلا علامات اتجاه ولا مسافات خاصة
        assertEquals("1,250 USD", Share.plain(Fmt.money(1250, "USD")))
        assertEquals("بطارية 100Ah", Share.plain(Fmt.iso("بطارية 100Ah")))
    }

    @Test
    fun serverAmountsAndPeriodsTurnIntoTheAppsShape() {
        assertEquals("من \u200F1,250\u00A0₪", Fmt.prose("من ${left("1,250 ₪")}"))
        assertEquals("ربح \u200F${left("−40")}\u00A0₪", Fmt.prose("ربح ${left("-40 ₪")}"))
        assertEquals("\u200F760.50\u00A0د.أ", Fmt.prose(left("760.50 د.أ")))
        assertEquals("العملة اللاتينية تبقى بعد رقمها كما في بقية التطبيق", left("40 USD"), Fmt.prose(left("40 USD")))
        assertEquals("بين \u200F2026/12/01 — 2026/12/24", Fmt.prose("بين ${left("2026-12-01 — 2026-12-24")}"))
        assertEquals("الحجم ${"2.4 غيغابايت".nb()}", Fmt.prose("الحجم ${left("2.4 GB")}"))
        assertEquals("بلا علامات", Fmt.prose("بلا علامات"))
    }

    @Test
    fun numbersInServerSentencesKeepTheirOrder() {
        assertEquals("الإشارة ${left("−81 dBm")} ضعيفة", Fmt.prose("الإشارة -81 dBm ضعيفة"))
        assertEquals("موعدها ${left("2026/12/28")} · المبلغ", Fmt.prose("موعدها 2026-12-28 · المبلغ"))
        assertEquals("عمولة شهر ${left("2026/11")} — 84 كرت", Fmt.prose("عمولة شهر 2026-11 — 84 كرت"))
        assertEquals("نسخة ${left("2026/12/25 03:00")}", Fmt.prose("نسخة 2026-12-25 03:00"))
        assertEquals("مهمة الصيانة ${left("#12")}: فحص", Fmt.prose("مهمة الصيانة #12: فحص"))
        assertEquals("الحِمل الحالي ${left("91%")}", Fmt.prose("الحِمل الحالي 91%"))
        assertEquals("تغيير رقم الهاتف إلى ${left("0599•••888")}", Fmt.prose("تغيير رقم الهاتف إلى 0599•••888"))
        assertEquals("الجهد ${"23.1 فولت".nb()} والحرارة ${left("61 °C")}", Fmt.prose("الجهد 23.1 V والحرارة 61 °C"))
        assertEquals("الورقة ${left("4×10")}", Fmt.prose("الورقة 4×10"))
        assertEquals("الهاتف ${left("+970590000001")}", Fmt.prose("الهاتف +970590000001"))
        // رقم وحده بلا كلام: إشارته ووحدته تنقلبان كذلك
        assertEquals("حظر ${left("68:D7:9A:12:34:56")}؟", Fmt.prose("حظر 68:D7:9A:12:34:56؟"))
        assertEquals("عنوان لوحده في رسالة", left("68:D7:9A:12:34:56"), Fmt.prose("68:D7:9A:12:34:56"))
        assertEquals("تاريخ في اسم ملف جزء من اسمه", "الملف 2026-12-25.rsc", Fmt.prose("الملف 2026-12-25.rsc"))
        assertEquals("وفي آخر الجملة تاريخ", "ينتهي ${left("2026/12/25")}.", Fmt.prose("ينتهي 2026-12-25."))
        assertEquals("ما عُزل اسمه يبقى كما كُتب", "حذف ${left("2026-12-25.rsc")}؟", Fmt.prose("حذف ${left("2026-12-25.rsc")}؟"))
        assertEquals(left("+936"), Fmt.prose("+936"))
        assertEquals(left("−4"), Fmt.prose("-4"))
        assertEquals("300 ميغابت".nb(), Fmt.prose("300 Mbps"))
    }

    /** ما يكتبه الخادم بالإنجليزية يُقرأ باسمه العربي، ويبقى الاسم اسماً */
    @Test
    fun serverTermsAreReadInArabic() {
        assertEquals("لا يوجد خادم هوتسبوت على جهاز MikroTik.", Fmt.prose("لا يوجد خادم Hot Spot على جهاز MikroTik."))
        assertEquals("سيرفر راديوس لا يستجيب", Fmt.prose("سيرفر User Manager لا يستجيب"))
        assertEquals("زمن الاستجابة ${"35 م.ث".nb()} (الحد 30)", Fmt.prose("ping ${left("35 ms")} (الحد 30)"))
        assertEquals("لا يستجيب", Fmt.prose("لا يستجيب للـ ping"))
        assertEquals("6 هوتسبوت، 2 PPPoE", Fmt.prose("6 Hot Spot، 2 PPP"))
        assertEquals("غرفة ${left("3 A")}", Fmt.prose("غرفة 3 A"))
        assertEquals("كامل", Fmt.prose("كامل (full)"))
        assertEquals("تعذّر الاتصال بجهاز MikroTik: 10.77.0.10:8728 — الجهاز رفض الاتصال", Fmt.prose("تعذّر الاتصال بجهاز MikroTik: 10.77.0.10:8728 — Connection refused"))
        listOf("ملف «Hotspot» محذوف", "الجهاز Hotspot-1 متوقف", "واجهة PPPoE").forEach { assertEquals(it, Fmt.prose(it)) }
    }

    @Test
    fun deviceTypesHaveArabicNames() {
        assertEquals(listOf("إيثرنت", "جسر", left("VLAN"), left("gre-tunnel")), listOf("ether", "bridge", "vlan", "gre-tunnel").map(Fmt::ifaceType))
        assertEquals(listOf("مجلد", left("html"), "نسخة احتياطية"), listOf("directory", ".html file", "backup").map(Fmt::fileType))
    }

    @Test
    fun codesAndNamesInServerSentencesStayAsTheyAre() {
        listOf(
            "CPU 91% since 2026-12-25", "حفظ backup-2026-12-25.zip", "الرابط https://madix.org/a#12", "الكرت AB-12-34", "الجوال 0590-12-3456",
            "بطارية 100Ah", "3-5 أيام", "- 5 كروت", "الجزء-5", "الجهاز 10.0.0.1/24", "ether2-5 على الجهاز", "66 هوتسبوت · 9 PPPoE", "الساعة 14:30",
            "936", "2026-12-25", "2026-12-25 03:00", "TP-Link Archer C6",
        ).forEach { assertEquals(it, Fmt.prose(it)) }
        // تمريرها مرة ثانية لا يغيّر شيئاً
        val once = Fmt.prose("تجديد حتى 2026-12-28 بخصم 10% (${left("1,250 ₪")}) للمهمة #7")
        assertEquals(once, Fmt.prose(once))
    }

    @Test
    fun serverSentencesArriveTidy() {
        val row = AppJson.decodeFromString<com.madixnexus.desktop.data.AuditRow>("""{"id":1,"action":"x","summary":"مهمة #3 بنسبة 5%"}""")
        assertEquals("مهمة ${left("#3")} بنسبة ${left("5%")}", row.summary)
        val alert = AppJson.decodeFromString<com.madixnexus.desktop.data.AlertRow>("""{"title":"تأخر 2026-12-01","message":null}""")
        assertEquals("تأخر ${left("2026/12/01")}", alert.title)
        assertEquals(null, alert.message)
        val job = AppJson.decodeFromString<com.madixnexus.desktop.data.JobState>("""{"log":["كرت #4: خطأ","ok"]}""")
        assertEquals(listOf("كرت ${left("#4")}: خطأ", "ok"), job.log)
    }

    @Test
    fun partsIsolatedBeforeAreLeftAsTheyAre() {
        val parts = "${left("LiteBeam")} · ${left("3 dBm")}"
        assertEquals(parts, Fmt.iso(parts))
        assertEquals("عملية ${left("#123")}", "عملية ${Fmt.id(123)}")
        assertEquals("${left("47×26.3")} ملم", "${Fmt.size(47, 26.3)} ملم")
    }

    @Test
    fun eventTimesAreAsShortAsTheirDayAllows() {
        assertEquals("16:30", Fmt.stamp("2026-12-20 16:30:00", now))
        assertEquals("12/19  16:30", Fmt.stamp("2026-12-19 16:30:00", now))
        assertEquals("2025/12/19  16:30", Fmt.stamp("2025-12-19 16:30:00", now))
        assertEquals("—", Fmt.stamp(null, now))
        assertEquals("12/19", Fmt.dayMonth("2026-12-19 16:30:00"))
    }

    @Test
    fun deviceTimeIsShownOnTheNetworksClock() {
        val before = Fmt.zone
        try {
            Fmt.zone = java.time.ZoneOffset.ofHours(2)
            assertEquals("1970-01-01 02:00:00", Fmt.at(0))
            Fmt.zone = java.time.ZoneOffset.ofHours(3)
            assertEquals("1970-01-01 03:00:00", Fmt.at(0))
        } finally {
            Fmt.zone = before
        }
    }

    /** أوقات أجهزة MikroTik بصيغتي الإصدارين تظهر كبقية التطبيق، وما لا يُفهم يبقى كما كتبه الجهاز */
    @Test
    fun routerTimesReadLikeTheRestOfTheApp() {
        assertEquals("2026/12/05  22:10", Fmt.device("2026-12-05 22:10:01"))
        assertEquals("2026/12/05  22:10", Fmt.device("dec/05/2026 22:10:01"))
        assertEquals("2026/01/31  00:00", Fmt.device("Jan/31/2026 00:00:59"))
        assertEquals("22:10:01", Fmt.device("22:10:01"))
        assertEquals("foo/05/2026 22:10:01", Fmt.device("foo/05/2026 22:10:01"))
    }

    /** «يومان» وحدها، و«من يومين» بعد حرف الجر، بلا «2 يومان» */
    @Test
    fun twoIsWordedByItsPlace() {
        assertEquals("يومان", Fmt.span(2 * 86400))
        assertEquals("يومين", Fmt.span(2 * 86400, of = true))
        assertEquals("ساعتان", Fmt.span(2 * 3600))
        assertEquals("ساعتين", Fmt.span(2 * 3600, of = true))
        assertEquals("3 أيام", Fmt.span(3 * 86400, of = true))
        assertEquals(listOf("يوم", "يومان", "7 أيام", "30 يوماً"), listOf(1, 2, 7, 30).map(::dayCount))
    }

    @Test
    fun longPathsBreakAfterTheirMarks() {
        assertEquals("flash/\u200Bhotspot/\u200Blogin.\u200Bhtml", Fmt.path("flash/hotspot/login.html"))
        assertEquals("ether1", Fmt.path("ether1"))
        assertEquals("a--\u200Bb.", Fmt.path("a--b."))
    }
}
