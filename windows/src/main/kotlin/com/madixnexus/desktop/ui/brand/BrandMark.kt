package com.madixnexus.desktop.ui.brand

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.skiaCanvas
import com.madixnexus.desktop.core.os.MadixRes
import org.jetbrains.skia.Data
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
