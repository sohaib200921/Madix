package com.madixnexus.desktop.core

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
