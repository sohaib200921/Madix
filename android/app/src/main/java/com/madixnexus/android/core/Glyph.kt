package com.madixnexus.android.core

import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.core.graphics.withTranslation

/** أيقونات التطبيق نفسها خارج واجهته: في الإشعارات وبطاقات الشاشة الرئيسية */
object Glyph {
    /** [icon] بلون [ink] في مربع ضلعه [size] أعلاه عند [x] و[y] */
    fun draw(canvas: Canvas, icon: ImageVector, x: Float, y: Float, size: Float, ink: Int, weight: Float = 1f) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val alpha = ink ushr 24
        canvas.withTranslation(x, y) {
            scale(size / icon.viewportWidth, size / icon.viewportHeight)
            icon.root.forEach { node ->
                val p = node as? VectorPath ?: return@forEach
                val path = p.pathData.toPath().apply { fillType = p.pathFillType }.asAndroidPath()
                if (p.fill != null) {
                    paint.style = Paint.Style.FILL
                    paint.color = ink
                    paint.alpha = (alpha * p.fillAlpha).toInt()
                    drawPath(path, paint)
                }
                if (p.stroke != null) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = p.strokeLineWidth * weight
                    paint.color = ink
                    paint.alpha = (alpha * p.strokeAlpha).toInt()
                    drawPath(path, paint)
                }
            }
        }
    }
}
