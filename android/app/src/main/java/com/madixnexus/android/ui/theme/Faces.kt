package com.madixnexus.android.ui.theme

import android.content.Context
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.madixnexus.android.R
import java.io.File
import java.io.IOException
import java.util.Random

/** الخط الاحتياطي حين يُبنى التطبيق بلا ملفات ثمانية */
internal val Fallback = FontFamily(
    Font(R.font.alexandria_regular, FontWeight.Normal),
    Font(R.font.alexandria_medium, FontWeight.Medium),
    Font(R.font.alexandria_semibold, FontWeight.SemiBold),
    Font(R.font.alexandria_bold, FontWeight.Bold),
)

/**
 * خط ثمانية (Thmanyah Serif Display) للعناوين والأرقام. رخصته تسمح به داخل التطبيقات وتمنع نشر ملفه أو جعله سهل الاستخراج،
 * والمستودع عام: فملفاته خارجه، ومهمة sealFonts في build.gradle.kts تضعها في التطبيق مخلوطة، وتُفك هنا إلى مجلد التطبيق الخاص.
 */
internal object Faces {
    private const val SEED = 0x4D616469784EL
    private val weights = listOf("Regular" to FontWeight.Normal, "Medium" to FontWeight.Medium, "Bold" to FontWeight.Bold)

    @Volatile private var ready: FontFamily? = null

    fun display(context: Context): FontFamily = ready ?: (load(context) ?: Fallback).also { ready = it }

    private fun load(context: Context): FontFamily? = try {
        // يُمحى مع كل تحديث للتطبيق، فيُفك من جديد
        val folder = File(context.codeCacheDir, "faces").apply { mkdirs() }
        FontFamily(
            weights.map { (name, weight) ->
                val sealed = context.assets.open("faces/$name.bin").use { it.readBytes() }
                val file = File(folder, "$name.ttf")
                if (file.length() != sealed.size.toLong()) {
                    val mask = ByteArray(sealed.size).also { Random(SEED).nextBytes(it) }
                    val part = File(folder, "$name.part")
                    part.writeBytes(ByteArray(sealed.size) { i -> (sealed[i].toInt() xor mask[i].toInt()).toByte() })
                    if (!part.renameTo(file)) throw IOException("faces")
                }
                Font(file, weight)
            },
        )
    } catch (_: IOException) {
        null
    }
}
