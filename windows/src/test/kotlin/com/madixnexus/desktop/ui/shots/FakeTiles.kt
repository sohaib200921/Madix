package com.madixnexus.desktop.ui.shots

import androidx.compose.foundation.layout.size
import com.madixnexus.desktop.core.map.mercX
import com.madixnexus.desktop.core.map.mercY
import com.madixnexus.desktop.data.body
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Line2D
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sinh

/**
 * بلاطات مولّدة للجولة بدل خوادم الخرائط (لا شبكة في الاختبارات): أرض وحدائق وشوارع وبحر بألوان OpenStreetMap.
 * تُرسم بإحداثيات العالم فتتصل الشوارع بين البلاطات، وأي خطأ في مواضع البلاطات يظهر كسراً فيها.
 */
internal object FakeTiles : Interceptor {

    private const val S = 256

    override fun intercept(chain: Interceptor.Chain): Response {
        val url = chain.request().url
        val seg = url.pathSegments
        val esri = "arcgisonline" in url.host
        val z = seg[seg.size - 3].toInt()
        // OpenStreetMap: z/x/y.png، و Esri: z/y/x
        val x = if (esri) seg.last().toInt() else seg[seg.size - 2].toInt()
        val y = if (esri) seg[seg.size - 2].toInt() else seg.last().substringBefore('.').toInt()
        // طبقة الأسماء فوق القمر الصناعي شفافة هنا
        val png = draw(z, x, y, imagery = esri, blank = esri && "Reference" in url.encodedPath)
        return Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
            .body(png.toResponseBody("image/png".toMediaType())).build()
    }

    private fun draw(z: Int, x: Int, y: Int, imagery: Boolean, blank: Boolean): ByteArray {
        val image = BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB)
        if (!blank) paint(image.createGraphics(), z, x, y, imagery)
        return ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
    }

    private fun paint(c: Graphics2D, z: Int, x: Int, y: Int, imagery: Boolean) {
        val n = (1 shl z).toDouble()
        fun px(lng: Double) = ((mercX(lng) * n - x) * S).toFloat()
        fun py(lat: Double) = ((mercY(lat) * n - y) * S).toFloat()
        fun lng(p: Float) = (x + p / S) / n * 360 - 180
        fun lat(p: Float) = Math.toDegrees(atan(sinh(PI * (1 - 2 * (y + p / S) / n))))
        c.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        fun rect(left: Float, top: Float, right: Float, bottom: Float) = c.fill(Rectangle2D.Float(left, top, right - left, bottom - top))
        c.color = Color(if (imagery) 0xFF56653A.toInt() else 0xFFF2EFE9.toInt())
        rect(0f, 0f, S.toFloat(), S.toFloat())

        // حدائق في بعض المربعات بين الطرق الرئيسية
        val major = 0.01
        val i0 = floor(lng(0f) / major).toInt()
        val i1 = floor(lng(S.toFloat()) / major).toInt()
        val j0 = floor(lat(S.toFloat()) / major).toInt()
        val j1 = floor(lat(0f) / major).toInt()
        if (i1 - i0 < 300 && j1 - j0 < 300) {
            c.color = Color(if (imagery) 0xFF3E5229.toInt() else 0xFFCDEBB0.toInt())
            val inset = (4f * 2f.pow(z - 15)).coerceIn(0.5f, 12f)
            for (i in i0..i1) {
                for (j in j0..j1) {
                    if ((i * 31 + j * 17).mod(7) == 0) rect(px(i * major) + inset, py((j + 1) * major) + inset, px((i + 1) * major) - inset, py(j * major) - inset)
                }
            }
        }

        // الشوارع: الحواف كلها ثم الطرق، فتلتقي التقاطعات نظيفة
        fun streets(step: Double, width: Float, fill: Long, edge: Long) {
            val a0 = floor(lng(0f) / step).toInt()
            val a1 = ceil(lng(S.toFloat()) / step).toInt()
            val b0 = floor(lat(S.toFloat()) / step).toInt()
            val b1 = ceil(lat(0f) / step).toInt()
            if (a1 - a0 > 300 || b1 - b0 > 300) return
            for ((w, color) in listOf(width + 2f to edge, width to fill)) {
                c.color = Color(color.toInt())
                c.stroke = BasicStroke(w)
                for (a in a0..a1) px(a * step).let { c.draw(Line2D.Float(it, 0f, it, S.toFloat())) }
                for (b in b0..b1) py(b * step).let { c.draw(Line2D.Float(0f, it, S.toFloat(), it)) }
            }
        }
        if (z >= 14) streets(0.0025, (3f * 2f.pow(z - 15)).coerceIn(1f, 7f), if (imagery) 0xFF8A8A7A else 0xFFFFFFFF, if (imagery) 0xFF4A4A40 else 0xFFD9D0C9)
        if (z >= 9) streets(major, (5f * 2f.pow(z - 15)).coerceIn(1.2f, 10f), if (imagery) 0xFFB5AE96 else 0xFFF7FABF, if (imagery) 0xFF4A4A40 else 0xFFDCC58C)

        // البحر غرب الساحل
        val coast = px(34.30)
        if (coast > 0) {
            c.color = Color(if (imagery) 0xFF1E3B5A.toInt() else 0xFFAAD3DF.toInt())
            rect(0f, 0f, coast.coerceAtMost(S.toFloat()), S.toFloat())
        }
    }
}
