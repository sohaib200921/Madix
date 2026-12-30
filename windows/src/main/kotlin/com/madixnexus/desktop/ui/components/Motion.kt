package com.madixnexus.desktop.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.os.Os

/** الحركات الزخرفية تتوقف حين يطفئ المستخدم حركات ويندوز من إعداداته */
internal fun animated(@Suppress("UNUSED_PARAMETER") context: Context) = Os.animations

@Composable
internal fun motionAllowed(): Boolean {
    val context = LocalContext.current
    return remember(context) { animated(context) }
}
