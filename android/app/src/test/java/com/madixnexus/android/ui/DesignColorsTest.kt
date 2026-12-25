package com.madixnexus.android.ui

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.ui.components.Scenery
import com.madixnexus.android.ui.theme.Design
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.Mist
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Rich
import com.madixnexus.android.ui.theme.Solid
import com.madixnexus.android.ui.theme.contrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.hypot

/** كل تصميم مصمت في مكتبة التصاميم: كل كتابة فيه واضحة على كل سطح، في الفاتح والداكن والأسود، وشاشة النظام بلون إقلاعه */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class DesignColorsTest {

    private val solids = Designs.all.filter { it.light.skin.solid != null }
    private val faults = ArrayList<String>()

    private fun check(where: String, ink: Color, ground: Color, least: Float) = check(where, ink, listOf(ground), least)

    /** أضعف مكان من [grounds] هو الحكم */
    private fun check(where: String, ink: Color, grounds: List<Color>, least: Float) {
        val (ground, found) = grounds.map { it to contrast(ink.compositeOver(it), it) }.minBy { it.second }
        if (found < least) faults += "$where: %.2f < %.1f على %08X".format(found, least, ground.toArgb())
    }

    /** ألوان صفحة ملوّنة من أول الكتابة في رأسها، أي [from]، حتى [to] من ارتفاعها */
    private fun points(mist: Mist, from: Float = 0.055f, to: Float = 1f): List<Color> = (0..24).flatMap { j ->
        val y = from + (to - from) * j / 24
        (0..12).map { i ->
            val x = 0.05f + 0.9f * i / 12
            val along = (y / mist.end).coerceAtMost(1f) * (mist.base.size - 1)
            val at = along.toInt().coerceAtMost(mist.base.size - 2)
            mist.glows.fold(lerp(mist.base[at], mist.base[at + 1], along - at)) { under, g ->
                val far = hypot((x - g.x) / g.rx, (y - g.y) / g.ry)
                val alpha = if (far < 0.5f) 1f - 1.12f * far else (0.88f * (1f - far)).coerceAtLeast(0f)
                g.color.copy(alpha = g.color.alpha * alpha).compositeOver(under)
            }
        }
    }

    /** ما تُكتب عليه صفحات التصميم: لون واحد، أو كل نقاط صفحته الملوّنة. والأسود بلا صفحة ملوّنة */
    private fun Design.pages(p: Palette, from: Float = 0.055f): List<Color> = p.skin.mist?.takeIf { p !== black }?.let { points(it, from) + p.bg } ?: listOf(p.bg)

    /** بطاقة شفافة فوق كل نقاط الصفحة، من أعلاها إلى أسفلها */
    private fun Solid.over(pages: List<Color>): List<Color> {
        val ends = if (fade == Color.Unspecified) listOf(card) else listOf(card, lerp(card, fade, 0.5f), fade)
        return if (ends.all { it.alpha == 1f }) ends else pages.flatMap { page -> ends.map { it.compositeOver(page) } }.distinct()
    }

    private fun Color.on(grounds: List<Color>) = grounds.map { compositeOver(it) }

    private fun Design.modes() = listOf("فاتح" to light, "داكن" to dark, "أسود" to black)

    @Test
    fun textIsReadableOnEverySurface() {
        for (d in solids) for ((mode, p) in d.modes()) {
            val solid = p.skin.solid!!
            val pages = d.pages(p)
            // أول بطاقة في أي صفحة تحت رأسها
            val cards = solid.over(d.pages(p, from = 0.085f))
            val sheet = solid.over(listOf(p.raised))
            val grounds = listOf(
                "الصفحة" to pages, "البطاقة" to cards, "ما بداخلها" to solid.inner.on(cards), "النافذة" to listOf(p.raised), "بطاقة في نافذة" to sheet, "الشريط" to listOf(solid.bar),
            )
            for ((name, g) in grounds) {
                val at = "${d.name} $mode، $name"
                check("$at، نص", p.text, g, 7f)
                for ((ink, color) in inks(p)) check("$at، $ink", color, g, 4.5f)
            }
            // المختار في شريط أو قائمة، والوسم بلونه
            check("${d.name} $mode، المختار", p.primary, solid.lit.on(cards), 4.5f)
            for ((ink, color) in inks(p)) check("${d.name} $mode، وسم $ink", color, p.wash(color, chip = true).on(cards), 4.5f)
            // كلمة الزر كبيرة وعريضة، ونص الرسالة عادي
            for (stop in p.skin.action) check("${d.name} $mode، زر", p.skin.ink, stop, 4f)
            for (stop in p.skin.said) check("${d.name} $mode، رسالة", Color.White, stop, 4.5f)
        }
        assertTrue(faults.joinToString("\n"), faults.isEmpty())
    }

    private fun inks(p: Palette) = listOf(
        "ثانوي" to p.textDim, "خافت" to p.textFaint, "لون التصميم" to p.primary, "إبراز" to p.accent, "نجاح" to p.success,
        "تحذير" to p.warning, "خطر" to p.danger, "معلومة" to p.info, "بنفسجي" to p.violet,
    )

    /** بطاقة المتصلين والباقات: كتابتها على كل تدرّجها، وتحت لمعتها */
    @Test
    fun textIsReadableOnColouredCards() {
        for (d in solids) {
            val board = d.board ?: continue
            // الأرقام على الصفحة الملوّنة خلف الرأس
            val hero = board.hero
            if (hero != null) for ((mode, p) in d.modes()) board.head(p)?.let { head ->
                check("${d.name} $mode، الرأس، نص", hero.palette.text, points(head, to = 0.62f), 7f)
                check("${d.name} $mode، الرأس، ثانوي", hero.palette.textDim, points(head, to = 0.62f), 4.5f)
            }
            val cards = listOfNotNull(board.hero?.let { "المتصلون" to it }) + board.packs(false).mapIndexed { i, r -> "باقة ${i + 1} فاتح" to r } + board.packs(true).mapIndexed { i, r -> "باقة ${i + 1} داكن" to r }
            for ((name, r) in cards) for ((spot, g) in spots(r)) {
                check("${d.name}، $name، $spot، نص", r.palette.text, g, 4.5f)
                check("${d.name}، $name، $spot، ثانوي", r.palette.textDim, g, 4.5f)
            }
        }
        assertTrue(faults.joinToString("\n"), faults.isEmpty())
    }

    private fun spots(r: Rich): List<Pair<String, Color>> {
        // الحرير بكل نقاطه: أفتحها وأغمقها
        r.silk?.sheet?.let { sheet ->
            val all = sheet.dots.map { Color(it) }
            return listOf("أفتح الحرير" to all.maxBy { it.luminance() }, "أغمق الحرير" to all.minBy { it.luminance() })
        }
        val ends = r.ramp.first() to r.ramp.last()
        val plain = listOf("أعلى" to ends.first, "وسط" to lerp(ends.first, ends.second, 0.5f), "أسفل" to ends.second)
        // اللمعة عند الطرف الأيسر أقواها، والاسم والسعر بعد أولها
        return if (r.sheen > 0f) plain + ("لمعة" to Color.White.copy(alpha = r.sheen * 0.7f).compositeOver(ends.first)) else plain
    }

    /** شاشة النظام قبل الإقلاع بلون أول لقطة منه، فلا ومضة بينهما */
    @Test
    fun systemSplashMatchesTheOpening() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        for (night in listOf(false, true)) {
            RuntimeEnvironment.setQualifiers(if (night) "+night" else "+notnight")
            for (d in solids) {
                val themed = ContextThemeWrapper(app, d.splash)
                val a = themed.obtainStyledAttributes(intArrayOf(androidx.core.splashscreen.R.attr.windowSplashScreenBackground))
                val system = Color(a.getColor(0, 0))
                a.recycle()
                val drawn = Scenery.still(night, (if (night) d.dark else d.light).glow)
                for ((x, y) in listOf(system.red to drawn.red, system.green to drawn.green, system.blue to drawn.blue)) {
                    assertEquals("${d.name} ${if (night) "داكن" else "فاتح"}: ${Integer.toHexString(system.toArgb())} و${Integer.toHexString(drawn.toArgb())}", x, y, 2.5f / 255)
                }
            }
        }
    }

    /** لكل تصميم مفتاح واسم وأربع باقات تتمايز، في الوضعين */
    @Test
    fun everyDesignIsComplete() {
        assertEquals(Designs.all.size, Designs.all.map { it.key }.toSet().size)
        assertEquals(Designs.all.size, Designs.all.map { it.name }.toSet().size)
        for (d in solids) {
            assertEquals(d, Designs.of(d.key))
            for (night in listOf(false, true)) assertEquals(d.name, 4, d.board!!.packs(night).size)
            for ((mode, p) in d.modes()) assertEquals("${d.name} $mode", 6, p.skin.series.toSet().size)
            assertEquals(d.name, Color.Black, d.black.bg)
        }
    }
}
