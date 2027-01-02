package com.madixnexus.desktop.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.madixnexus.desktop.core.os.Prefs
import org.jetbrains.skiko.GraphicsApi

/**
 * ثقل الرسم على هذا الجهاز. الزجاج يُرسم بكرت الشاشة؛ وجهاز بلا كرت صالح يرسمه المعالج، فتثقل كل حركة.
 * [light]: الشكل نفسه بلا ما يُحسب من جديد في كل صورة: لا تمويه حياً، ولا انثناء عند الحواف، ولا نبض لا ينتهي.
 */
object Effects {
    enum class Choice(val label: String) { Auto("تلقائي"), Full("كاملة"), Light("خفيفة") }

    /** وسيط ما بين صورتين في شاشة الإقلاع، بالملّي ثانية: ما فوقه جهاز لا يلحق بالحركة */
    private const val SLOW = 50f
    private const val KEY = "effects"
    private const val LATE = "slow"

    var choice by mutableStateOf(Choice.Auto)
        private set

    /** المعالج هو الذي يرسم */
    private var software by mutableStateOf(false)

    /** كرت الشاشة موجود ولا يلحق */
    private var slow by mutableStateOf(false)
    private var prefs: Prefs? = null

    val light: Boolean
        get() = when (choice) {
            Choice.Auto -> software || slow
            Choice.Full -> false
            Choice.Light -> true
        }

    fun load(from: Prefs) {
        prefs = from
        choice = Choice.entries.find { it.name == from[KEY] } ?: Choice.Auto
        // بطء مرة واحدة قد يكون انشغال الجهاز لحظتها، ومرتان متتاليتان طبعه
        slow = (from[LATE]?.toIntOrNull() ?: 0) >= 2
    }

    /** الاختيار بيد المستخدم، و«تلقائي» يعيد القياس من أوله */
    fun choose(to: Choice) {
        choice = to
        slow = false
        prefs?.edit {
            put(KEY, to.name)
            remove(LATE)
        }
    }

    fun drawnBy(api: GraphicsApi) {
        software = api == GraphicsApi.SOFTWARE_COMPAT || api == GraphicsApi.SOFTWARE_FAST
    }

    /** ما بين صور شاشة الإقلاع في هذا التشغيل، بالملّي ثانية */
    fun measured(gaps: List<Float>) {
        if (light || gaps.size < 8) return
        // الوسيط لا يتأثر بتوقف عابر في أول التشغيل
        val late = gaps.sorted()[gaps.size / 2] > SLOW
        slow = late
        prefs?.edit { if (late) put(LATE, ((this[LATE]?.toIntOrNull() ?: 0) + 1).toString()) else remove(LATE) }
    }
}
