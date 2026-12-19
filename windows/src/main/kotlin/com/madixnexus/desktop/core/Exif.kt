package com.madixnexus.desktop.core

import com.madixnexus.desktop.gfx.Bitmap
import com.madixnexus.desktop.gfx.Matrix

/** اتجاه صور JPEG المحفوظ في بيانات EXIF (صور الكاميرا)، لتظهر كما تعرضها المتصفحات */
object Exif {

    /** قيمة الاتجاه من 1 إلى 8؛ و1 إن لم تكن الصورة JPEG أو لم يوجد الوسم */
    fun orientation(b: ByteArray): Int {
        if (b.size < 4 || b.u8(0) != 0xFF || b.u8(1) != 0xD8) return 1
        var i = 2
        while (i + 4 <= b.size) {
            if (b.u8(i) != 0xFF) return 1
            // بايتات الحشو 0xFF قبل الوسم
            while (i + 1 < b.size && b.u8(i + 1) == 0xFF) i++
            if (i + 4 > b.size) return 1
            val marker = b.u8(i + 1)
            // بداية الصورة نفسها أو نهايتها: لا بيانات EXIF بعدها
            if (marker == 0xDA || marker == 0xD9) return 1
            val len = (b.u8(i + 2) shl 8) or b.u8(i + 3)
            val end = i + 2 + len
            if (len < 2 || end > b.size) return 1
            if (marker == 0xE1 && len >= 16 && isExif(b, i + 4)) return tiffOrientation(b, i + 10, end)
            i = end
        }
        return 1
    }

    /** الصورة بعد تدويرها أو قلبها حسب الاتجاه */
    fun apply(bmp: Bitmap, orientation: Int): Bitmap {
        if (orientation !in 2..8) return bmp
        val m = Matrix()
        when (orientation) {
            2 -> m.setScale(-1f, 1f)
            3 -> m.setRotate(180f)
            4 -> m.setScale(1f, -1f)
            5 -> { m.setRotate(90f); m.postScale(-1f, 1f) }
            6 -> m.setRotate(90f)
            7 -> { m.setRotate(-90f); m.postScale(-1f, 1f) }
            8 -> m.setRotate(-90f)
        }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    private fun ByteArray.u8(i: Int): Int = this[i].toInt() and 0xFF

    private fun isExif(b: ByteArray, at: Int): Boolean =
        b.u8(at) == 'E'.code && b.u8(at + 1) == 'x'.code && b.u8(at + 2) == 'i'.code && b.u8(at + 3) == 'f'.code && b.u8(at + 4) == 0 && b.u8(at + 5) == 0

    /** وسم الاتجاه (0x0112) في أول مجموعة وسوم داخل ترويسة TIFF التي تبدأ عند [t] وتنتهي قبل [end] */
    private fun tiffOrientation(b: ByteArray, t: Int, end: Int): Int {
        if (t + 8 > end) return 1
        val le = when {
            b.u8(t) == 'I'.code && b.u8(t + 1) == 'I'.code -> true
            b.u8(t) == 'M'.code && b.u8(t + 1) == 'M'.code -> false
            else -> return 1
        }
        fun u16(p: Int): Int = if (le) b.u8(p) or (b.u8(p + 1) shl 8) else (b.u8(p) shl 8) or b.u8(p + 1)
        fun u32(p: Int): Long = if (le) u16(p).toLong() or (u16(p + 2).toLong() shl 16) else (u16(p).toLong() shl 16) or u16(p + 2).toLong()
        val offset = u32(t + 4)
        if (offset < 8 || t + offset + 2 > end) return 1
        val ifd = (t + offset).toInt()
        val count = u16(ifd)
        for (k in 0 until count) {
            val e = ifd + 2 + k * 12
            if (e + 12 > end) return 1
            if (u16(e) == 0x0112) return u16(e + 8).takeIf { it in 1..8 } ?: 1
        }
        return 1
    }
}
