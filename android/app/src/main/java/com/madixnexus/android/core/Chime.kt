package com.madixnexus.android.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** نغمات غرفة التحكم كما في الموقع: ثلاث نغمات هابطة لكل تنبيه جديد، وتتكرر للتنبيه الحرج */
object Chime {
    const val RATE = 44_100

    /** نغمة واحدة: التردد، وبدايتها ومدتها بالثواني، وشدتها */
    data class Note(val hz: Double, val at: Double, val seconds: Double, val volume: Double, val soft: Boolean = false)

    private val fall = listOf(Note(880.0, 0.0, 0.18, 0.20), Note(660.0, 0.22, 0.18, 0.20), Note(494.0, 0.44, 0.28, 0.18))

    fun alertNotes(strong: Boolean): List<Note> = if (strong) fall + fall.map { it.copy(at = it.at + 0.9) } else fall

    /** تنبيه جديد وصل */
    suspend fun alert(strong: Boolean) = play(alertNotes(strong))

    /** تأكيد قصير عند تشغيل الصوت */
    suspend fun tick() = play(listOf(Note(1318.5, 0.0, 0.2, 0.14, soft = true)))

    /** عيّنات PCM لمجموعة نغمات: تدخل النغمة سريعاً ثم تخفت، فلا طقّة في أولها أو آخرها */
    fun render(notes: List<Note>): ShortArray {
        val length = notes.maxOfOrNull { it.at + it.seconds } ?: 0.0
        val mix = DoubleArray((length * RATE).toInt() + 1)
        notes.forEach { n ->
            val start = (n.at * RATE).toInt()
            val count = min((n.seconds * RATE).toInt(), mix.size - start)
            for (i in 0 until count) {
                val t = i.toDouble() / RATE
                val wave = sin(2 * PI * n.hz * t)
                val shape = if (n.soft) wave else 2 / PI * asin(wave)
                val envelope = min(1.0, t / 0.012) * exp(-5.0 * t / n.seconds) * min(1.0, (n.seconds - t) / 0.01)
                mix[start + i] += shape * envelope * n.volume
            }
        }
        return ShortArray(mix.size) { (mix[it].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort() }
    }

    private suspend fun play(notes: List<Note>) = withContext(Dispatchers.IO) {
        val pcm = render(notes)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
        }.getOrNull() ?: return@withContext
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            delay(pcm.size * 1000L / RATE + 80)
        } catch (_: IllegalStateException) {
            // جهاز بلا مخرج صوت متاح الآن
        } finally {
            track.release()
        }
    }
}
