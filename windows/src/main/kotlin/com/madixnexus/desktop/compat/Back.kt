package com.madixnexus.desktop.compat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * زر الرجوع على الكمبيوتر: مفتاح Esc وزر الفأرة الخلفي وزر الرجوع في رأس الصفحة.
 * آخر معالج مفعّل يُسجَّل هو الذي يأخذ الرجوع (كما في الأندرويد)، وإلا ترجع الصفحة.
 */
class BackDispatcher {
    private val handlers = ArrayList<Handler>()

    class Handler(var enabled: Boolean, var action: () -> Unit)

    fun add(h: Handler) { handlers += h }
    fun remove(h: Handler) { handlers -= h }

    /** يرجع true إن أخذ معالجٌ الرجوع */
    fun dispatch(): Boolean {
        val h = handlers.lastOrNull { it.enabled } ?: return false
        h.action()
        return true
    }
}

val LocalBack = staticCompositionLocalOf { BackDispatcher() }

@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val dispatcher = LocalBack.current
    val action = rememberUpdatedState(onBack)
    val handler = remember { BackDispatcher.Handler(enabled) { action.value() } }
    SideEffect { handler.enabled = enabled }
    DisposableEffect(dispatcher) {
        dispatcher.add(handler)
        onDispose { dispatcher.remove(handler) }
    }
}
