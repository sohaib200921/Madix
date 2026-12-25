package com.madixnexus.android.ui

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.ui.components.Scenery
import com.madixnexus.android.ui.theme.Design
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Rich
import com.madixnexus.android.ui.theme.contrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** كل تصميم مصمت في مكتبة التصاميم: كل كتابة فيه واضحة على كل سطح، في الفاتح والداكن والأسود، وشاشة النظام بلون إقلاعه */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class DesignColorsTest {

    private val solids = Designs.all.filter { it.light.skin.solid != null }
    private val faults = ArrayList<String>()

    private fun check(where: String, ink: Color, ground: Color, least: Float) {
        val found = contrast(ink.compositeOver(ground), ground)
        if (found < least) faults += "$where: %.2f < %.1f".format(found, least)
    }

    private fun Design.modes() = listOf("فاتح" to light, "داكن" to dark, "أسود" to black)

    @Test
    fun textIsReadableOnEverySurface() {
        for (d in solids) for ((mode, p) in d.modes()) {
            val solid = p.skin.solid!!
            val grounds = listOf("الصفحة" to p.bg, "البطاقة" to solid.card, "ما بداخلها" to solid.inner, "النافذة" to p.raised, "الشريط" to solid.bar)
            for ((name, g) in grounds) {
                val at = "${d.name} $mode، $name"
                check("$at، نص", p.text, g, 7f)
                for ((ink, color) in inks(p)) check("$at، $ink", color, g, 4.5f)
            }
            // المختار في شريط أو قائمة، والوسم بلونه
            check("${d.name} $mode، المختار", p.primary, solid.lit.compositeOver(solid.card), 4.5f)
            for ((ink, color) in inks(p)) check("${d.name} $mode، وسم $ink", color, p.wash(color, chip = true).compositeOver(solid.card), 4.5f)
            // كلمة الزر كبيرة وعريضة، ونص الرسالة عادي
            for (stop in p.skin.action) check("${d.name} $mode، زر", Color.White, stop, 4f)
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
            val cards = listOf("المتصلون" to board.hero) + board.packs(false).mapIndexed { i, r -> "باقة ${i + 1} فاتح" to r } + board.packs(true).mapIndexed { i, r -> "باقة ${i + 1} داكن" to r }
            for ((name, r) in cards) for ((spot, g) in spots(r)) {
                check("${d.name}، $name، $spot، نص", r.palette.text, g, 4.5f)
                check("${d.name}، $name، $spot، ثانوي", r.palette.textDim, g, 4.5f)
            }
        }
        assertTrue(faults.joinToString("\n"), faults.isEmpty())
    }

    private fun spots(r: Rich): List<Pair<String, Color>> {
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
