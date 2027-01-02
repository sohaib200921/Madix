package com.madixnexus.desktop.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.os.Os
import com.madixnexus.desktop.ui.LocalStill
import com.madixnexus.desktop.ui.theme.Effects
import kotlinx.coroutines.delay

/** الحركات الزخرفية تتوقف حين يطفئ المستخدم حركات ويندوز من إعداداته */
internal fun animated(@Suppress("UNUSED_PARAMETER") context: Context) = Os.animations

@Composable
internal fun motionAllowed(): Boolean {
    val context = LocalContext.current
    return remember(context) { animated(context) }
}

/** ما بين خطوتين من نبض لا ينتهي */
private const val STEP = 50

/**
 * نبض لا ينتهي من 0 إلى 1 كل [ms]. كل خطوة منه تعيد رسم النافذة كلها، فخطواته عشرون في الثانية لا بسرعة الشاشة،
 * ويقف عند [rest] حين لا تكون النافذة أمام المستخدم وفي التأثيرات الخفيفة. يُقرأ عند الرسم لا عند التركيب.
 */
@Composable
internal fun rememberBeat(ms: Int, rest: Float): State<Float> {
    val beat = remember { mutableFloatStateOf(rest) }
    val run = LocalWindowInfo.current.isWindowFocused && !Effects.light && !LocalStill.current
    LaunchedEffect(run, ms) {
        var at = 0
        beat.floatValue = if (run) 0f else rest
        while (run) {
            delay(STEP.toLong())
            at = (at + STEP) % ms
            beat.floatValue = at / ms.toFloat()
        }
    }
    return beat
}
