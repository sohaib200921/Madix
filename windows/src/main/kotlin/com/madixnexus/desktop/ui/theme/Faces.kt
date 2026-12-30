package com.madixnexus.desktop.ui.theme

import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import com.madixnexus.desktop.core.os.MadixRes
import java.util.Random
import kotlinx.coroutines.flow.map

/** الخط الاحتياطي حين يُبنى التطبيق بلا ملفات ثمانية */
internal val Fallback = FontFamily(
    res("alexandria_regular", FontWeight.Normal),
    res("alexandria_medium", FontWeight.Medium),
    res("alexandria_semibold", FontWeight.SemiBold),
    res("alexandria_bold", FontWeight.Bold),
)

/**
 * خط ثمانية (Thmanyah Serif Display) للعناوين والأرقام. رخصته تسمح به داخل التطبيقات وتمنع نشر ملفه أو جعله سهل الاستخراج،
 * والمستودع عام: فملفاته خارجه، ومهمة sealFonts في build.gradle.kts تضعها في التطبيق مخلوطة، وتُفك هنا في الذاكرة فقط.
 */
internal object Faces {
    private const val SEED = 0x4D616469784EL
    private val weights = listOf("Regular" to FontWeight.Normal, "Medium" to FontWeight.Medium, "Bold" to FontWeight.Bold)

    private val ready: FontFamily by lazy { load() ?: Fallback }

    fun display(): FontFamily = ready

    /** ملف الخط كما هو في الذاكرة، لرسم Skia المباشر؛ null إن بُني التطبيق بلا ثمانية */
    fun bytes(name: String): ByteArray? {
        val sealed = MadixRes::class.java.getResourceAsStream("/faces/$name.bin")?.use { it.readBytes() } ?: return null
        val mask = ByteArray(sealed.size).also { Random(SEED).nextBytes(it) }
        return ByteArray(sealed.size) { i -> (sealed[i].toInt() xor mask[i].toInt()).toByte() }
    }

    private fun load(): FontFamily? {
        val fonts = weights.map { (name, weight) -> Font("thmanyah-$name", bytes(name) ?: return null, weight) }
        return FontFamily(fonts)
    }
}
