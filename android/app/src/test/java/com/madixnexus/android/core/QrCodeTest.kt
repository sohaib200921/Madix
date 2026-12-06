package com.madixnexus.android.core

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.security.MessageDigest

/**
 * رمز QR مطابق لمكتبة الموقع: البصمات من المكتبة نفسها (public/assets/vendor/qrcode.js بالإعدادات التي يرسم بها
 * الموقع الكروت) لصفوف المربعات «1» للداكن و«0» للفاتح مفصولةً بسطر جديد. ويُقرأ الرمز بقارئ مستقل.
 */
class QrCodeTest {

    private fun fingerprint(qr: QrCode): String {
        val rows = (0 until qr.size).joinToString("\n") { r -> (0 until qr.size).joinToString("") { c -> if (qr.isDark(r, c)) "1" else "0" } }
        return MessageDigest.getInstance("SHA-256").digest(rows.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    @Test
    fun matchesTheWebsiteModuleForModule() {
        val web = mapOf(
            // النص الفارغ يُرسم مسافةً كما في الموقع
            "" to "41ab4ff20f5e31ac9a9a89bcba5deb7cbc905a98dd81b31402988caeaba1e9e8",
            "83920571" to "a123b5690027e900b8913c66d062b09ef20dc61e686c129a9a74df80c9849f3a",
            "user-ab12" to "94481e44f2880c190749bc8f860c01a065452a7f7a3516711e9ae01832339a10",
            "http://login.net/login?u=83920571&p=5521" to "7269421523b2ca25392392eb3931d5cd2d84ab9e79e8e677cd6156154fbd53b8",
            "كرت شبكة المجرة 83920571" to "a1d7c2e3b2d925b0e67da5d38c2b3827051f8dafdf4c5636b75408dd47547492",
            "a😀b" to "860e954e0f10e057bb6180f1156b85c4a4826e2cf3cdc0855b5255c13ebdf166",
            // نصف زوج بديل منفرد كما تحوّله المكتبة إلى UTF-8
            "\uD800" to "4484636106f2f8b33c9ee4d0a09f81f24bddbb5fb02a77aa54d668b6589167dd",
            // أطول نص يتسع له الإصدار الأول، والذي يليه في الإصدار الثاني، وأطول نص في الإصدار الأخير
            "7".repeat(14) to "1588a4d7423f85efcb83de8dfa77f628c1ada9bb225094f788c0b0f8bdee898b",
            "7".repeat(15) to "bfe0abae2da700b43a76e1aa429e43e3886f6873659cc6d6ee47b15aff7e08c9",
            "7".repeat(2331) to "cba2ef6857e1f46ba82ac370de9aeb7f37ac5a745f1bd8955738ac061d303bdb",
        )
        for ((text, print) in web) assertEquals(text.take(30), print, fingerprint(requireNotNull(QrCode.encode(text))))
        assertEquals(21, QrCode.encode("7".repeat(14))?.size)
        assertEquals(25, QrCode.encode("7".repeat(15))?.size)
        assertEquals(177, QrCode.encode("7".repeat(2331))?.size)
        // ما يزيد عن سعة أكبر إصدار لا يُرسم
        assertNull(QrCode.encode("7".repeat(2332)))
    }

    @Test
    fun scansBackToItsText() {
        for (text in listOf("83920571", "user-ab12", "http://login.net/login?u=83920571&p=5521", "كرت شبكة المجرة 83920571", "a😀b", "x".repeat(600))) {
            assertEquals(text, scan(requireNotNull(QrCode.encode(text))))
        }
    }

    /** الرمز بأربع نقاط للمربع وهامش أربعة مربعات بيضاء */
    private fun scan(qr: QrCode): String {
        val scale = 4
        val side = (qr.size + 8) * scale
        val pixels = ByteArray(side * side) { i ->
            val r = i / side / scale - 4
            val c = i % side / scale - 4
            if (r in 0 until qr.size && c in 0 until qr.size && qr.isDark(r, c)) 0 else -1
        }
        val source = object : LuminanceSource(side, side) {
            override fun getRow(y: Int, row: ByteArray?): ByteArray = pixels.copyOfRange(y * side, (y + 1) * side)
            override fun getMatrix(): ByteArray = pixels
        }
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)), mapOf(DecodeHintType.PURE_BARCODE to true)).text
    }
}
