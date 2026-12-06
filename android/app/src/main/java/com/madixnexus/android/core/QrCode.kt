package com.madixnexus.android.core

import kotlin.math.abs

/**
 * رمز QR مطابق لما يرسمه الموقع نقطةً بنقطة: نقلٌ لمكتبة «QR Code Generator for JavaScript» التي يستعملها
 * (Copyright (c) 2009 Kazuhiko Arase، برخصة MIT) بإعداداته نفسها: النص بايتات UTF-8، وتصحيح الأخطاء بمستوى M،
 * وأصغر إصدار يتسع له، والقناع الأقل نقاط خسارة بحساب المكتبة.
 */
class QrCode private constructor(
    /** عدد المربعات في ضلع الرمز */
    val size: Int,
    private val modules: BooleanArray,
) {
    fun isDark(row: Int, col: Int): Boolean = modules[row * size + col]

    companion object {

        /** الرمز للنص (والنص الفارغ مسافة كما في الموقع)، أو null إن زاد عن سعة أكبر إصدار */
        fun encode(text: String): QrCode? {
            val bytes = utf8(text.ifEmpty { " " })
            val version = (1 until 40).firstOrNull { bits(bytes.size, it) <= capacity(it) * 8 } ?: 40
            if (bits(bytes.size, version) > capacity(version) * 8) return null
            val data = codewords(bytes, version)
            var mask = 0
            var least = 0.0
            for (m in 0 until 8) {
                val lost = lostPoint(Grid(version).apply { draw(data, m, test = true) })
                if (m == 0 || least > lost) {
                    least = lost
                    mask = m
                }
            }
            val grid = Grid(version).apply { draw(data, mask, test = false) }
            return QrCode(grid.n, BooleanArray(grid.n * grid.n) { grid.cells[it] == DARK })
        }

        private const val PAD0 = 0xEC
        private const val PAD1 = 0x11
        private const val MODE_BYTE = 4

        /** مستوى التصحيح M في معلومات الصيغة */
        private const val LEVEL_M = 0

        private const val G15 = (1 shl 10) or (1 shl 8) or (1 shl 5) or (1 shl 4) or (1 shl 2) or (1 shl 1) or 1
        private const val G18 = (1 shl 12) or (1 shl 11) or (1 shl 10) or (1 shl 9) or (1 shl 8) or (1 shl 5) or (1 shl 2) or 1
        private const val G15_MASK = (1 shl 14) or (1 shl 12) or (1 shl 10) or (1 shl 4) or (1 shl 1)

        private const val UNSET: Byte = -1
        private const val LIGHT: Byte = 0
        private const val DARK: Byte = 1

        /** كتل تصحيح الأخطاء بمستوى M لكل إصدار: (العدد، كل الكلمات، كلمات البيانات) مكررةً */
        private val BLOCKS = arrayOf(
            intArrayOf(1, 26, 16), intArrayOf(1, 44, 28), intArrayOf(1, 70, 44), intArrayOf(2, 50, 32),
            intArrayOf(2, 67, 43), intArrayOf(4, 43, 27), intArrayOf(4, 49, 31), intArrayOf(2, 60, 38, 2, 61, 39),
            intArrayOf(3, 58, 36, 2, 59, 37), intArrayOf(4, 69, 43, 1, 70, 44), intArrayOf(1, 80, 50, 4, 81, 51),
            intArrayOf(6, 58, 36, 2, 59, 37), intArrayOf(8, 59, 37, 1, 60, 38), intArrayOf(4, 64, 40, 5, 65, 41),
            intArrayOf(5, 65, 41, 5, 66, 42), intArrayOf(7, 73, 45, 3, 74, 46), intArrayOf(10, 74, 46, 1, 75, 47),
            intArrayOf(9, 69, 43, 4, 70, 44), intArrayOf(3, 70, 44, 11, 71, 45), intArrayOf(3, 67, 41, 13, 68, 42),
            intArrayOf(17, 68, 42), intArrayOf(17, 74, 46), intArrayOf(4, 75, 47, 14, 76, 48),
            intArrayOf(6, 73, 45, 14, 74, 46), intArrayOf(8, 75, 47, 13, 76, 48), intArrayOf(19, 74, 46, 4, 75, 47),
            intArrayOf(22, 73, 45, 3, 74, 46), intArrayOf(3, 73, 45, 23, 74, 46), intArrayOf(21, 73, 45, 7, 74, 46),
            intArrayOf(19, 75, 47, 10, 76, 48), intArrayOf(2, 74, 46, 29, 75, 47), intArrayOf(10, 74, 46, 23, 75, 47),
            intArrayOf(14, 74, 46, 21, 75, 47), intArrayOf(14, 74, 46, 23, 75, 47), intArrayOf(12, 75, 47, 26, 76, 48),
            intArrayOf(6, 75, 47, 34, 76, 48), intArrayOf(29, 74, 46, 14, 75, 47), intArrayOf(13, 74, 46, 32, 75, 47),
            intArrayOf(40, 75, 47, 7, 76, 48), intArrayOf(18, 75, 47, 31, 76, 48),
        )

        /** مراكز أنماط المحاذاة لكل إصدار */
        private val ALIGNMENT = arrayOf(
            intArrayOf(), intArrayOf(6, 18), intArrayOf(6, 22), intArrayOf(6, 26), intArrayOf(6, 30), intArrayOf(6, 34),
            intArrayOf(6, 22, 38), intArrayOf(6, 24, 42), intArrayOf(6, 26, 46), intArrayOf(6, 28, 50), intArrayOf(6, 30, 54),
            intArrayOf(6, 32, 58), intArrayOf(6, 34, 62), intArrayOf(6, 26, 46, 66), intArrayOf(6, 26, 48, 70),
            intArrayOf(6, 26, 50, 74), intArrayOf(6, 30, 54, 78), intArrayOf(6, 30, 56, 82), intArrayOf(6, 30, 58, 86),
            intArrayOf(6, 34, 62, 90), intArrayOf(6, 28, 50, 72, 94), intArrayOf(6, 26, 50, 74, 98),
            intArrayOf(6, 30, 54, 78, 102), intArrayOf(6, 28, 54, 80, 106), intArrayOf(6, 32, 58, 84, 110),
            intArrayOf(6, 30, 58, 86, 114), intArrayOf(6, 34, 62, 90, 118), intArrayOf(6, 26, 50, 74, 98, 122),
            intArrayOf(6, 30, 54, 78, 102, 126), intArrayOf(6, 26, 52, 78, 104, 130), intArrayOf(6, 30, 56, 82, 108, 134),
            intArrayOf(6, 34, 60, 86, 112, 138), intArrayOf(6, 30, 58, 86, 114, 142), intArrayOf(6, 34, 62, 90, 118, 146),
            intArrayOf(6, 30, 54, 78, 102, 126, 150), intArrayOf(6, 24, 50, 76, 102, 128, 154),
            intArrayOf(6, 28, 54, 80, 106, 132, 158), intArrayOf(6, 32, 58, 84, 110, 136, 162),
            intArrayOf(6, 26, 54, 82, 110, 138, 166), intArrayOf(6, 30, 58, 86, 114, 142, 170),
        )

        /** جدولا الأس واللوغاريتم في الحقل GF(256) بكثيرة الحدود x⁸+x⁴+x³+x²+1 */
        private val EXP = IntArray(256).also { e ->
            for (i in 0 until 8) e[i] = 1 shl i
            for (i in 8 until 256) e[i] = e[i - 4] xor e[i - 5] xor e[i - 6] xor e[i - 8]
        }
        private val LOG = IntArray(256).also { l -> for (i in 0 until 255) l[EXP[i]] = i }

        private fun mul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else EXP[(LOG[a] + LOG[b]) % 255]

        /** طول البيانات بالبتات: نوع الوضع ثم الطول ثم البايتات */
        private fun bits(count: Int, version: Int): Int = 4 + (if (version < 10) 8 else 16) + count * 8

        /** كلمات البيانات التي يتسع لها الإصدار */
        private fun capacity(version: Int): Int {
            val t = BLOCKS[version - 1]
            return (t.indices step 3).sumOf { t[it] * t[it + 2] }
        }

        /** بايتات UTF-8 كما يحسبها الموقع (ومنها نصف زوج بديل منفرد كما تعالجه المكتبة) */
        private fun utf8(s: String): IntArray {
            val out = ArrayList<Int>(s.length * 2)
            var i = 0
            while (i < s.length) {
                var c = s[i].code
                when {
                    c < 0x80 -> out += c
                    c < 0x800 -> {
                        out += 0xC0 or (c shr 6)
                        out += 0x80 or (c and 0x3F)
                    }
                    c < 0xD800 || c >= 0xE000 -> {
                        out += 0xE0 or (c shr 12)
                        out += 0x80 or ((c shr 6) and 0x3F)
                        out += 0x80 or (c and 0x3F)
                    }
                    else -> {
                        i++
                        val low = if (i < s.length) s[i].code else 0
                        c = 0x10000 + (((c and 0x3FF) shl 10) or (low and 0x3FF))
                        out += 0xF0 or (c shr 18)
                        out += 0x80 or ((c shr 12) and 0x3F)
                        out += 0x80 or ((c shr 6) and 0x3F)
                        out += 0x80 or (c and 0x3F)
                    }
                }
                i++
            }
            return out.toIntArray()
        }

        /** كلمات البيانات والتصحيح بترتيبها في الرمز (متداخلة بين الكتل) */
        private fun codewords(bytes: IntArray, version: Int): IntArray {
            val total = capacity(version)
            val buffer = Bits()
            buffer.put(MODE_BYTE, 4)
            buffer.put(bytes.size, if (version < 10) 8 else 16)
            for (b in bytes) buffer.put(b, 8)
            if (buffer.length + 4 <= total * 8) buffer.put(0, 4)
            while (buffer.length % 8 != 0) buffer.put(0, 1)
            while (buffer.length < total * 8) {
                buffer.put(PAD0, 8)
                if (buffer.length >= total * 8) break
                buffer.put(PAD1, 8)
            }
            val raw = buffer.bytes()
            val t = BLOCKS[version - 1]
            val data = ArrayList<IntArray>()
            val ecc = ArrayList<IntArray>()
            var offset = 0
            for (g in t.indices step 3) {
                repeat(t[g]) {
                    val block = raw.copyOfRange(offset, offset + t[g + 2])
                    offset += block.size
                    data += block
                    ecc += remainder(block, t[g + 1] - t[g + 2])
                }
            }
            val out = ArrayList<Int>(t.indices.step(3).sumOf { t[it] * t[it + 1] })
            for (list in listOf(data, ecc)) {
                for (i in 0 until list.maxOf { it.size }) for (block in list) if (i < block.size) out += block[i]
            }
            return out.toIntArray()
        }

        /** كلمات تصحيح الأخطاء: باقي قسمة البيانات على كثيرة حدود ريد-سولومون المولّدة */
        private fun remainder(data: IntArray, count: Int): IntArray {
            var gen = intArrayOf(1)
            for (i in 0 until count) {
                val next = IntArray(gen.size + 1)
                for (j in gen.indices) {
                    next[j] = next[j] xor gen[j]
                    next[j + 1] = next[j + 1] xor mul(gen[j], EXP[i % 255])
                }
                gen = next
            }
            val rem = IntArray(count)
            for (b in data) {
                val factor = b xor rem[0]
                for (i in 0 until count - 1) rem[i] = rem[i + 1]
                rem[count - 1] = 0
                for (i in 0 until count) rem[i] = rem[i] xor mul(gen[i + 1], factor)
            }
            return rem
        }

        private fun digits(value: Int): Int = 32 - Integer.numberOfLeadingZeros(value)

        private fun typeInfo(data: Int): Int {
            var d = data shl 10
            while (digits(d) - digits(G15) >= 0) d = d xor (G15 shl (digits(d) - digits(G15)))
            return ((data shl 10) or d) xor G15_MASK
        }

        private fun typeNumber(data: Int): Int {
            var d = data shl 12
            while (digits(d) - digits(G18) >= 0) d = d xor (G18 shl (digits(d) - digits(G18)))
            return (data shl 12) or d
        }

        private fun masked(mask: Int, i: Int, j: Int): Boolean = when (mask) {
            0 -> (i + j) % 2 == 0
            1 -> i % 2 == 0
            2 -> j % 3 == 0
            3 -> (i + j) % 3 == 0
            4 -> (i / 2 + j / 3) % 2 == 0
            5 -> (i * j) % 2 + (i * j) % 3 == 0
            6 -> ((i * j) % 2 + (i * j) % 3) % 2 == 0
            else -> ((i * j) % 3 + (i + j) % 2) % 2 == 0
        }

        /** نقاط الخسارة كما تحسبها مكتبة الموقع (لا كما في المواصفة) لاختيار القناع نفسه */
        private fun lostPoint(g: Grid): Double {
            val n = g.n
            fun dark(r: Int, c: Int) = g.cells[r * n + c] == DARK
            var lost = 0.0
            for (row in 0 until n) {
                for (col in 0 until n) {
                    var same = 0
                    val d = dark(row, col)
                    for (r in -1..1) {
                        if (row + r !in 0 until n) continue
                        for (c in -1..1) {
                            if (col + c !in 0 until n || (r == 0 && c == 0)) continue
                            if (d == dark(row + r, col + c)) same++
                        }
                    }
                    if (same > 5) lost += 3 + same - 5
                }
            }
            for (row in 0 until n - 1) {
                for (col in 0 until n - 1) {
                    var count = 0
                    if (dark(row, col)) count++
                    if (dark(row + 1, col)) count++
                    if (dark(row, col + 1)) count++
                    if (dark(row + 1, col + 1)) count++
                    if (count == 0 || count == 4) lost += 3
                }
            }
            for (row in 0 until n) {
                for (col in 0 until n - 6) {
                    if (dark(row, col) && !dark(row, col + 1) && dark(row, col + 2) && dark(row, col + 3) &&
                        dark(row, col + 4) && !dark(row, col + 5) && dark(row, col + 6)
                    ) {
                        lost += 40
                    }
                }
            }
            for (col in 0 until n) {
                for (row in 0 until n - 6) {
                    if (dark(row, col) && !dark(row + 1, col) && dark(row + 2, col) && dark(row + 3, col) &&
                        dark(row + 4, col) && !dark(row + 5, col) && dark(row + 6, col)
                    ) {
                        lost += 40
                    }
                }
            }
            val darkCount = g.cells.count { it == DARK }
            val ratio = abs(100.0 * darkCount / n / n - 50.0) / 5.0
            return lost + ratio * 10.0
        }

        /** مخزن بتات تُضاف من الأعلى */
        private class Bits {
            private val buffer = ArrayList<Int>()
            var length = 0
                private set

            fun put(num: Int, count: Int) {
                for (i in 0 until count) {
                    val index = length / 8
                    if (buffer.size <= index) buffer += 0
                    if ((num ushr (count - i - 1)) and 1 == 1) buffer[index] = buffer[index] or (0x80 ushr (length % 8))
                    length++
                }
            }

            fun bytes(): IntArray = buffer.toIntArray()
        }

        /** مربعات الرمز أثناء رسمه */
        private class Grid(private val version: Int) {
            val n = version * 4 + 17
            val cells = ByteArray(n * n) { UNSET }

            private fun set(r: Int, c: Int, dark: Boolean) {
                cells[r * n + c] = if (dark) DARK else LIGHT
            }

            fun draw(data: IntArray, mask: Int, test: Boolean) {
                probe(0, 0)
                probe(n - 7, 0)
                probe(0, n - 7)
                alignment()
                timing()
                format(mask, test)
                if (version >= 7) versionInfo(test)
                place(data, mask)
            }

            private fun probe(row: Int, col: Int) {
                for (r in -1..7) {
                    if (row + r !in 0 until n) continue
                    for (c in -1..7) {
                        if (col + c !in 0 until n) continue
                        set(
                            row + r, col + c,
                            (r in 0..6 && (c == 0 || c == 6)) || (c in 0..6 && (r == 0 || r == 6)) || (r in 2..4 && c in 2..4),
                        )
                    }
                }
            }

            private fun alignment() {
                val pos = ALIGNMENT[version - 1]
                for (row in pos) {
                    for (col in pos) {
                        if (cells[row * n + col] != UNSET) continue
                        for (r in -2..2) for (c in -2..2) set(row + r, col + c, r == -2 || r == 2 || c == -2 || c == 2 || (r == 0 && c == 0))
                    }
                }
            }

            private fun timing() {
                for (r in 8 until n - 8) if (cells[r * n + 6] == UNSET) set(r, 6, r % 2 == 0)
                for (c in 8 until n - 8) if (cells[6 * n + c] == UNSET) set(6, c, c % 2 == 0)
            }

            private fun format(mask: Int, test: Boolean) {
                val bits = typeInfo((LEVEL_M shl 3) or mask)
                for (i in 0 until 15) {
                    val on = !test && (bits shr i) and 1 == 1
                    when {
                        i < 6 -> set(i, 8, on)
                        i < 8 -> set(i + 1, 8, on)
                        else -> set(n - 15 + i, 8, on)
                    }
                }
                for (i in 0 until 15) {
                    val on = !test && (bits shr i) and 1 == 1
                    when {
                        i < 8 -> set(8, n - i - 1, on)
                        i < 9 -> set(8, 15 - i - 1 + 1, on)
                        else -> set(8, 15 - i - 1, on)
                    }
                }
                set(n - 8, 8, !test)
            }

            private fun versionInfo(test: Boolean) {
                val bits = typeNumber(version)
                for (i in 0 until 18) {
                    val on = !test && (bits shr i) and 1 == 1
                    set(i / 3, i % 3 + n - 8 - 3, on)
                    set(i % 3 + n - 8 - 3, i / 3, on)
                }
            }

            /** البيانات متعرجةً من أسفل اليمين، عمودين عمودين، مع القناع */
            private fun place(data: IntArray, mask: Int) {
                var inc = -1
                var row = n - 1
                var bit = 7
                var index = 0
                var col = n - 1
                while (col > 0) {
                    if (col == 6) col--
                    while (true) {
                        for (c in 0 until 2) {
                            if (cells[row * n + col - c] == UNSET) {
                                var dark = index < data.size && (data[index] ushr bit) and 1 == 1
                                if (masked(mask, row, col - c)) dark = !dark
                                set(row, col - c, dark)
                                bit--
                                if (bit == -1) {
                                    index++
                                    bit = 7
                                }
                            }
                        }
                        row += inc
                        if (row !in 0 until n) {
                            row -= inc
                            inc = -inc
                            break
                        }
                    }
                    col -= 2
                }
            }
        }
    }
}
