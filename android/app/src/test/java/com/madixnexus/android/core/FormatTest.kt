package com.madixnexus.android.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    fun sizesAndRatesKeepTheirOrderInArabic() {
        listOf(Fmt.bytes(1_500_000_000), Fmt.bps(65_500_000)).forEach {
            assertTrue(it, it.startsWith("\u2066") && it.endsWith("\u2069"))
        }
        assertEquals("—", Fmt.ago(null, now))
    }

    @Test
    fun rateSplitsValueAndUnit() {
        assertEquals("—" to "Mbps", Fmt.rate(null))
        assertEquals("0" to "Kbps", Fmt.rate(0))
        assertEquals("850" to "Kbps", Fmt.rate(850_000))
        assertEquals("1" to "Mbps", Fmt.rate(1_000_000))
        assertEquals("65.5" to "Mbps", Fmt.rate(65_500_000))
        assertEquals("442" to "Mbps", Fmt.rate(442_343_951))
        assertEquals("1.25" to "Gbps", Fmt.rate(1_250_000_000))
        assertEquals("2" to "Gbps", Fmt.rate(2_000_000_000))
    }

    // أول وآخر علامة العزل: يسار (2066) أو يمين (2067)، وإغلاقها (2069)
    private fun left(s: String) = "\u2066$s\u2069"
    private fun right(s: String) = "\u2067$s\u2069"

    @Test
    fun latinNamesDoNotPullTheNumberBesideThem() {
        assertEquals("برج الرمال", Fmt.iso("برج الرمال"))
        assertEquals("2 قطعة", Fmt.iso("2 قطعة"))
        assertEquals("2026/12/24", Fmt.iso("2026/12/24"))
        assertEquals(left("LiteBeam 5AC"), Fmt.iso("LiteBeam 5AC"))
        assertEquals(right("بطارية 100Ah"), Fmt.iso("بطارية 100Ah"))
        // نص فيه علامات عزل من قبل لا يوقف التطبيق
        assertEquals(left(left("1.5 GB")), Fmt.iso(Fmt.bytes(1_500_000_000)))
        assertEquals("${left("LiteBeam 5AC")} · 2 قطعة", dots("LiteBeam 5AC", "2 قطعة"))
        assertEquals("برج الرمال · غزة", listOf("برج الرمال", "غزة").dots())
        assertEquals("", emptyList<String>().dots())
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
    fun serverTextTurnsIntoTheAppsShape() {
        assertEquals("من 1,250\u00A0₪", Fmt.retell("من ${left("1,250 ₪")}", "₪"))
        assertEquals("ربح ${left("−40")}\u00A0₪", Fmt.retell("ربح ${left("-40 ₪")}", "₪"))
        assertEquals("بين 2026/12/01 — 2026/12/24", Fmt.retell("بين ${left("2026-12-01 — 2026-12-24")}", "₪"))
        assertEquals("بلا علامات", Fmt.retell("بلا علامات", "₪"))
        assertEquals("الإشارة ${left("-81 dBm")} ضعيفة", Fmt.readings("الإشارة -81 dBm ضعيفة"))
        assertEquals("من 2026-12-24", Fmt.readings("من 2026-12-24"))
    }

    @Test
    fun eventTimesAreAsShortAsTheirDayAllows() {
        assertEquals("16:30", Fmt.stamp("2026-12-20 16:30:00", now))
        assertEquals(left("12/19  16:30"), Fmt.stamp("2026-12-19 16:30:00", now))
        assertEquals(left("2025/12/19  16:30"), Fmt.stamp("2025-12-19 16:30:00", now))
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
}
