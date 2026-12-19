package com.madixnexus.desktop.gfx

import org.apache.pdfbox.Loader
import org.apache.pdfbox.printing.Orientation
import org.apache.pdfbox.printing.PDFPageable
import java.awt.GraphicsEnvironment
import java.awt.print.PrinterJob
import javax.print.attribute.HashPrintRequestAttributeSet
import javax.print.attribute.standard.JobName
import javax.print.attribute.standard.MediaPrintableArea
import javax.print.attribute.standard.MediaSize
import javax.print.attribute.standard.MediaSizeName
import kotlin.math.abs

/** الطباعة من ويندوز: نافذة الطباعة الأصلية بكل الطابعات (ومعها Microsoft Print to PDF) */
object Printing {
    /** مقاس الورق المعروف (A4 وأخواته) ليُختار تلقائياً في نافذة الطابعة */
    private fun media(widthMm: Double, heightMm: Double): MediaSizeName? {
        val short = minOf(widthMm, heightMm)
        val long = maxOf(widthMm, heightMm)
        fun near(a: Double, b: Double) = abs(a - b) < 0.6
        return when {
            near(short, 210.0) && near(long, 297.0) -> MediaSizeName.ISO_A4
            near(short, 148.0) && near(long, 210.0) -> MediaSizeName.ISO_A5
            near(short, 297.0) && near(long, 420.0) -> MediaSizeName.ISO_A3
            near(short, 215.9) && near(long, 279.4) -> MediaSizeName.NA_LETTER
            else -> runCatching { MediaSize.findMedia(short.toFloat(), long.toFloat(), MediaSize.MM) }.getOrNull()
        }
    }

    /** ترجع false إن ألغى المستخدم أو تعذّرت الطباعة */
    fun print(name: String, pdf: ByteArray, widthMm: Double, heightMm: Double): Boolean {
        if (GraphicsEnvironment.isHeadless()) return false
        return runCatching {
            Loader.loadPDF(pdf).use { doc ->
                val job = PrinterJob.getPrinterJob()
                job.jobName = name
                // الصفحة بمقاسها الحقيقي بلا تكبير ولا تصغير، فتطابق الكروت القالب على الورق
                job.setPageable(PDFPageable(doc, Orientation.AUTO, false, 0f))
                val attrs = HashPrintRequestAttributeSet()
                attrs.add(JobName(name, null))
                media(widthMm, heightMm)?.let { attrs.add(it) }
                attrs.add(MediaPrintableArea(0f, 0f, widthMm.toFloat(), heightMm.toFloat(), MediaPrintableArea.MM))
                if (!job.printDialog(attrs)) return false
                job.print(attrs)
                true
            }
        }.getOrDefault(false)
    }
}
