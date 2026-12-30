package com.madixnexus.desktop.ui.brand

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.skiaCanvas
import com.madixnexus.desktop.core.os.MadixRes
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.svg.SVGDOM

/**
 * رسم ملف SVG بـ Skia مباشرة بأي مقاس: يُكبَّر من مقاسه الأصلي (width/height في الملف) إلى مساحة الرسم.
 * يُستعمل للشعار في التطبيق وفي أيقونة النافذة.
 */
class SvgPainter(bytes: ByteArray) : Painter() {
    private val dom = SVGDOM(Data.makeFromBytes(bytes))
    private val natural: Size = dom.root?.let { r -> Size(r.width.value, r.height.value) }?.takeIf { it.width > 0f && it.height > 0f } ?: Size(64f, 64f)

    override val intrinsicSize: Size get() = natural

    override fun DrawScope.onDraw() {
        drawIntoCanvas { c ->
            val k = c.skiaCanvas
            k.save()
            k.scale(size.width / natural.width, size.height / natural.height)
            dom.setContainerSize(natural.width, natural.height)
            dom.render(k)
            k.restore()
        }
    }
}

/** شعار Madix Nexus المتجهي (نفس رسم الأندرويد) */
@Composable
fun brandMark(): Painter = remember { SvgPainter(MadixRes.bytes("/img/brand_mark.svg")) }

/** الشعار صورةً بمقاس محدد، لما لا يرسمه التطبيق بنفسه: أيقونة الساعة وإشعارات ويندوز */
internal object SvgImage {
    private fun raster(svg: ByteArray, side: Int): org.jetbrains.skia.Bitmap {
        val dom = SVGDOM(Data.makeFromBytes(svg))
        val natural = dom.root?.width?.value?.takeIf { it > 0f } ?: 64f
        val out = org.jetbrains.skia.Bitmap()
        out.allocPixels(ImageInfo(side, side, ColorType.BGRA_8888, ColorAlphaType.PREMUL))
        out.erase(0)
        org.jetbrains.skia.Canvas(out).apply {
            scale(side / natural, side / natural)
            dom.setContainerSize(natural, natural)
            dom.render(this)
        }
        return out
    }

    fun png(svg: ByteArray, side: Int): ByteArray =
        org.jetbrains.skia.Image.makeFromBitmap(raster(svg, side)).encodeToData(EncodedImageFormat.PNG)?.bytes ?: ByteArray(0)

    fun render(svg: ByteArray, side: Int): BufferedImage = ImageIO.read(ByteArrayInputStream(png(svg, side)))
}
