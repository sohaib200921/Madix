package com.madixnexus.android.ui.shots

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.widget.WidgetData
import com.madixnexus.android.ui.widget.WidgetKind
import com.madixnexus.android.ui.widget.WidgetPainter
import com.madixnexus.android.ui.widget.WidgetState
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** صور بطاقات الشاشة الرئيسية بكل تصميم، فوق خلفية هاتف فاتحة وغامقة. تعمل بطلب: SHOTS_WIDGET */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "ar-w412dp-h915dp-xxhdpi")
class WidgetShots {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val day = listOf(212, 178, 141, 96, 71, 58, 63, 94, 148, 203, 241, 268, 287, 301, 312, 305, 298, 321, 347, 372, 391, 402, 398, 384, 408)
    private val now = System.currentTimeMillis()
    private val good = WidgetState(
        signedIn = true, network = "شبكة جلاكسي نت", at = now,
        data = WidgetData(
            WidgetData.People(408, 312, 96, day.mapIndexed { i, v -> WidgetData.Hour(((i + 11) % 24).toString().padStart(2, '0'), v) }),
            WidgetData.Devices(12, 11, listOf(WidgetData.Down("برج الرمال الرئيسي", "2026-12-26 09:40:00"))),
            WidgetData.Sales(1240.0, 48, 1105.0, "₪"), "شبكة جلاكسي نت", now / 1000,
        ),
    )

    private fun wall(dark: Boolean, w: Int, h: Int): Bitmap = createBitmap(w, h).also { b ->
        val colors = if (dark) intArrayOf(0xFF1B2A41.toInt(), 0xFF402B5C.toInt(), 0xFF0B1320.toInt()) else intArrayOf(0xFFF7C9A8.toInt(), 0xFFE8D9C5.toInt(), 0xFF9CC6D8.toInt())
        Canvas(b).drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), colors, null, Shader.TileMode.CLAMP) })
    }

    private fun sheet(name: String, dark: Boolean, scale: Float, cells: List<Triple<WidgetKind, DpSize, WidgetState>>, keys: List<String>, cols: Int = 1) {
        val gap = 14 * scale
        val wide = cells.sumOf { (it.second.width.value * scale + gap).toDouble() }.toFloat() + gap
        val high = cells.maxOf { it.second.height.value } * scale + gap
        val rows = (keys.size + cols - 1) / cols
        val out = wall(dark, (wide * cols).toInt(), (high * rows + gap).toInt())
        val canvas = Canvas(out)
        keys.forEachIndexed { r, key ->
            val d = Designs.of(key)
            var x = gap + wide * (r % cols)
            cells.forEach { (kind, size, state) ->
                val b = WidgetPainter(context, d, if (dark) d.dark else d.light, clear = true).bitmap(kind, state, size, scale)
                canvas.drawBitmap(b, x, gap + high * (r / cols), null)
                x += size.width.value * scale + gap
            }
        }
        File("build/shots/widget").mkdirs()
        File("build/shots/widget/$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun all() {
        assumeTrue(System.getenv("SHOTS_WIDGET") != null)
        val cells = listOf(
            Triple(WidgetKind.Network, DpSize(364.dp, 190.dp), good),
            Triple(WidgetKind.Sales, DpSize(175.dp, 190.dp), good),
            Triple(WidgetKind.Devices, DpSize(175.dp, 190.dp), good),
        )
        for (dark in listOf(false, true)) {
            sheet("ice-${if (dark) "dark" else "light"}", dark, 3f, cells, listOf("ice"))
            sheet("all-${if (dark) "dark" else "light"}", dark, 1.25f, cells, Designs.all.map { it.key }, cols = 2)
        }
        // صور قائمة البطاقات في مشغّل الهاتف: res/drawable-nodpi وdrawable-night-nodpi
        cells.forEach { (kind, size, state) ->
            for (dark in listOf(false, true)) {
                val b = WidgetPainter(context, Designs.Ice, if (dark) Designs.Ice.dark else Designs.Ice.light, clear = false).bitmap(kind, state.copy(at = 1_798_270_440_000), size, 2f)
                File("build/shots/widget/preview-${kind.name.lowercase()}-${if (dark) "dark" else "light"}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        val calm = good.copy(data = good.data!!.copy(devices = WidgetData.Devices(12, 12)))
        sheet("sizes", false, 1.6f, listOf(
            Triple(WidgetKind.Network, DpSize(364.dp, 290.dp), good), Triple(WidgetKind.Network, DpSize(230.dp, 190.dp), good),
            Triple(WidgetKind.Network, DpSize(300.dp, 118.dp), good), Triple(WidgetKind.Sales, DpSize(300.dp, 170.dp), good), Triple(WidgetKind.Devices, DpSize(300.dp, 170.dp), good),
        ), listOf("ice", "teal"))
        val people = good.copy(data = good.data.copy(sales = null, devices = null))
        sheet("states", false, 1.6f, listOf(
            Triple(WidgetKind.Network, DpSize(300.dp, 170.dp), WidgetState()), Triple(WidgetKind.Network, DpSize(300.dp, 170.dp), people),
            Triple(WidgetKind.Sales, DpSize(160.dp, 160.dp), people), Triple(WidgetKind.Sales, DpSize(150.dp, 110.dp), good), Triple(WidgetKind.Devices, DpSize(150.dp, 110.dp), calm), Triple(WidgetKind.Devices, DpSize(160.dp, 170.dp), calm.copy(stale = true)),
        ), listOf("ice", "ruby"))
    }
}
