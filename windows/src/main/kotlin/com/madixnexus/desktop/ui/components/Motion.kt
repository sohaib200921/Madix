package com.madixnexus.desktop.ui.components

import com.madixnexus.desktop.core.os.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.madixnexus.desktop.core.os.LocalContext

/** الحركات الزخرفية تتوقف حين يطفئ المستخدم الحركات من إعدادات هاتفه */
internal fun animated(context: Context) = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

@Composable
internal fun motionAllowed(): Boolean {
    val context = LocalContext.current
    return remember(context) { animated(context) }
}
