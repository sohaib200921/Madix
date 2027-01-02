package com.madixnexus.desktop.ui

import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.LocalServer
import com.madixnexus.desktop.TestContext
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.store.PlainVault
import com.madixnexus.desktop.data.FullReport
import com.madixnexus.desktop.data.KeyLabel
import com.madixnexus.desktop.data.ReportBody
import com.madixnexus.desktop.data.ReportChart
import com.madixnexus.desktop.data.ReportColumn
import com.madixnexus.desktop.data.ReportDataset
import com.madixnexus.desktop.data.ReportNote
import com.madixnexus.desktop.data.ReportStat
import com.madixnexus.desktop.data.ReportTable
import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.ui.screens.ops.ChartScale
import com.madixnexus.desktop.ui.screens.ops.ReportDoc
import com.madixnexus.desktop.ui.screens.ops.axisValue
import com.madixnexus.desktop.ui.screens.ops.reportBitmaps
import com.madixnexus.desktop.ui.screens.ops.reportDoc
import com.madixnexus.desktop.ui.screens.ops.reportQuery
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDateTime
import java.util.Locale

/**
 * طباعة التقارير وتصديرها: تقرير طويل وعريض يتوزع على صفحات برأس جدول يتكرر، وكل نوع تقرير في الخادم المحلي
 * يُرسم صفحاتٍ (الصور في build/shots/report لمقارنتها بطباعة الموقع)، وملف تصديره ينتهي بسطر الإجمالي.
 */
class ReportPdfTest {

    private val context get() = TestContext.app
    private val doc = ReportDoc("شبكة المجرة", null, "تقرير المبيعات", "2026-11-08 — 2026-12-07 · آخر 30 يوماً", "أُعدّ في 2026-12-07 01:30 · مدير النظام")
    private val out = File("build/shots/report").apply { mkdirs() }

    private fun v(x: Any?): JsonElement = when (x) {
        null -> JsonNull
        is Number -> JsonPrimitive(x)
        else -> JsonPrimitive(x.toString())
    }

    private fun day(i: Int) = String.format(Locale.US, "2026-11-%02d", i % 28 + 1)

    private fun save(name: String, pages: List<Bitmap>) = pages.forEachIndexed { i, b ->
        File(out, "$name-${i + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val long = FullReport(
        currency = "₪", type = "sales", preset = "30d", from = "2026-11-08", to = "2026-12-07",
        presets = listOf(KeyLabel("30d", "آخر 30 يوماً")),
        report = ReportBody(
            stats = (1..6).map { ReportStat("مؤشر رقم $it", "${it * 1250} ₪", meta = if (it % 2 == 0) "مقارنة بالفترة السابقة" else "") },
            chart = ReportChart(
                "money", (1..30).map { day(it) },
                listOf(ReportDataset("المبيعات", false, (1..30).map { (it % 7) * 120.0 + 40 }), ReportDataset("التحصيل", true, (1..30).map { (it % 5) * 90.0 + 25 })),
            ),
            tables = listOf(
                ReportTable(
                    "حسب اليوم",
                    listOf(ReportColumn("اليوم", "text"), ReportColumn("الكروت", "num"), ReportColumn("المبيعات", "money"), ReportColumn("العمليات", "num")),
                    (1..130).map { listOf(v(day(it)), v(it), v(it * 12.5), v(it * 3)) },
                    listOf(v("الإجمالي"), v(8515), v(106437.5), v(null)),
                ),
                ReportTable(
                    "جدول عريض",
                    (1..12).map { ReportColumn("العمود رقم $it", if (it == 1) "text" else "money") },
                    (1..20).map { r -> (1..12).map { c -> if (c == 1) v("الصف $r باسم طويل يلتف على سطرين") else v(r * 1234.5 + c) } },
                ),
                ReportTable("بلا أسطر", listOf(ReportColumn("الاسم", "text")), emptyList()),
            ),
        ),
    )

    @Test
    fun longAndWideTablesFlowAcrossPages() {
        val pages = reportBitmaps(context, long, doc, 1f)
        // 130 سطراً بعد البطاقات والرسم تحتاج ثلاث صفحات على الأقل، ثم الجدول العريض
        assertTrue("الصفحات: ${pages.size}", pages.size in 4..8)
        assertTrue(pages.all { it.width == 595 && it.height == 842 })
        save("long", pages)

        // تقرير بلا بيانات: صفحة واحدة فيها «لا توجد بيانات»
        val empty = reportBitmaps(context, long.copy(report = ReportBody()), doc, 1f)
        assertEquals(1, empty.size)
        save("empty", empty)
    }

    @Test
    fun smartNotesPrintUnderTheFigures() {
        val body = long.report.copy(tables = emptyList())
        val notes = listOf("المبيعات أعلى بنسبة 18% من الفترة السابقة", "أفضل يوم 2026-11-14 بقيمة 880 ₪", "ملاحظة طويلة تلتف على أكثر من سطر ".repeat(8).trim()).map { ReportNote(text = it) }
        fun ink(b: Bitmap) = (b.height - 60 downTo 0 step 2).first { y -> (40 until b.width - 40 step 3).any { x -> b.getPixel(x, y) != b.getPixel(2, y) } }
        val plain = reportBitmaps(context, long.copy(report = body), doc, 1f)
        val noted = reportBitmaps(context, long.copy(report = body.copy(insights = notes)), doc, 1f)
        assertEquals(1, plain.size)
        assertEquals(1, noted.size)
        save("notes", noted)
        // الملاحظات الثلاث تزيد المحتوى أربعة أسطر على الأقل
        assertTrue("${ink(plain.first())} → ${ink(noted.first())}", ink(noted.first()) > ink(plain.first()) + 48)
    }

    @Test
    fun chartAxisHoldsNegativeLines() {
        // صافي الربح السالب يشارك الأعمدة محورها فيتسع له تحت الصفر
        val shared = ChartScale(listOf(100.0, 400.0), listOf(-150.0, 300.0))
        assertFalse(shared.separate)
        assertEquals(listOf(-200.0, 0.0, 200.0, 400.0), shared.ticks)
        // مدى مختلف كثيراً: مقياس مستقل للخطوط
        val separate = ChartScale(listOf(1.0, 3.0), listOf(200.0, 500.0))
        assertTrue(separate.separate)
        assertEquals(3.0, separate.hi, 0.0)
        assertEquals(500.0, separate.lineHi, 0.0)
        assertEquals(-5.0, ChartScale(emptyList(), listOf(-5.0, 10.0)).lo, 0.0)
    }

    @Test
    fun chartAxisIsWrittenInRoundNumbers() {
        fun axis(format: String, vararg v: Double) = ChartScale(v.toList(), emptyList(), format == "bytes").let { s -> s.ticks.map { axisValue(format, it, s.hi) } }
        assertEquals(listOf("0", "2,000", "4,000", "6,000", "8,000"), axis("money", 6448.25, 1977.75))
        assertEquals(listOf("0", "2.5 ألف", "5 ألف", "7.5 ألف", "10 ألف"), axis("money", 9999.0).map(Share::plain))
        assertEquals(listOf("0", "500 ألف", "1 مليون", "1.5 مليون"), axis("money", 1_400_000.0).map(Share::plain))
        // أعداد صحيحة قليلة: لا أنصاف على المحور
        assertEquals(listOf("0", "1", "2"), axis("num", 2.0, 1.0))
        assertEquals(listOf("0"), axis("num", 0.0, 0.0))
        // الأحجام مستديرة بوحدتها
        val gb = 1024.0 * 1024 * 1024
        assertEquals(listOf("0 بايت", "5 غيغابايت", "10 غيغابايت", "15 غيغابايت", "20 غيغابايت"), axis("bytes", 18.6 * gb).map(Share::plain))
        assertEquals(listOf("0 بايت", "256 غيغابايت", "512 غيغابايت", "768 غيغابايت", "1 تيرابايت"), axis("bytes", 1000 * gb).map(Share::plain))
    }

    @Test
    fun periodGoesToTheServerAsPresetOrDates() {
        assertEquals(mapOf("type" to "sales", "preset" to "30d"), reportQuery(long))
        assertEquals(
            mapOf("type" to "sales", "from" to "2026-11-01", "to" to "2026-11-30"),
            reportQuery(long.copy(preset = "", from = "2026-11-01", to = "2026-11-30")),
        )
    }

    @Test
    fun everyReportTypePrintsAndExportsWithItsTotal() = runBlocking<Unit> {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        val app = AppContainer(context, PlainVault())
        LocalServer.signIn(app)
        val first = app.repo.reportRun("", "30d", "", "")
        assertTrue(first.types.size >= 2)
        for (t in first.types) {
            val r = app.repo.reportRun(t.key, "30d", "", "")
            assertEquals(t.key, r.type)
            val d = reportDoc(r, "شبكة المجرة", null, "مدير النظام", LocalDateTime.of(2026, 12, 7, 1, 30))
            assertEquals("تقرير " + t.label, d.title)
            assertTrue(d.period.endsWith("· " + r.presets.first { it.key == "30d" }.label))
            val pages = reportBitmaps(context, r, d, 2f)
            assertTrue(pages.isNotEmpty())
            save(t.key, pages)
            r.report.tables.forEachIndexed { i, table ->
                if (table.rows.isEmpty()) return@forEachIndexed
                val csv = app.repo.download("reports/export", reportQuery(r) + ("t" to i) + ("format" to "csv"))
                assertTrue(csv.name.endsWith(".csv"))
                val lines = csv.bytes.toString(Charsets.UTF_8).lines().filter { it.isNotBlank() }
                val total = table.total
                assertEquals("${t.key}/$i", 1 + table.rows.size + if (total != null) 1 else 0, lines.size)
                if (total != null) assertTrue(lines.last().contains((total.first() as JsonPrimitive).content))
            }
        }
        val r = app.repo.reportRun("sales", "30d", "", "")
        val xlsx = app.repo.download("reports/export", reportQuery(r) + ("t" to 0))
        assertTrue(xlsx.name.endsWith(".xlsx"))
        assertEquals("PK", String(xlsx.bytes, 0, 2, Charsets.US_ASCII))

        // الفترة المخصصة بتاريخيها
        val custom = app.repo.reportRun("sales", "", "2026-11-01", "2026-11-30")
        assertEquals("", custom.preset)
        assertEquals(mapOf("type" to "sales", "from" to "2026-11-01", "to" to "2026-11-30"), reportQuery(custom))
    }
}
