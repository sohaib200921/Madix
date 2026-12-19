package com.madixnexus.desktop.compat

import androidx.compose.ui.input.key.KeyEvent

/** اختصارات لوحة المفاتيح على مستوى النافذة؛ يضعها هيكل التطبيق ويرجع true إن أخذ المفتاح */
object Shortcuts {
    @Volatile var handler: ((KeyEvent) -> Boolean)? = null
}
