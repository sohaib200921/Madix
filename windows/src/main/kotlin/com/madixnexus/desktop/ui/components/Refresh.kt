package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.madixnexus.desktop.ui.LocalStill
import com.madixnexus.desktop.ui.theme.Theme

/** تحديث الصفحة الظاهرة بـ F5 أو Ctrl+R. آخر صفحة فُتحت هي التي تتحدث */
internal object PageRefresh {
    private val pages = ArrayList<() -> Unit>()

    fun add(refresh: () -> Unit) {
        pages += refresh
    }

    fun remove(refresh: () -> Unit) {
        pages -= refresh
    }

    /** false إن لم يكن في الصفحة ما يُحدَّث */
    fun run(): Boolean = pages.lastOrNull()?.let { it(); true } ?: false
}

/**
 * محتوى صفحة تتحدث. السحب إلى أسفل حركة هاتف: عجلة الفأرة لا رفع بعدها، فتبقى دائرة التحديث معلّقة؛
 * فالدائرة هنا لما يجري فعلاً وحده، و[top] مكانها تحت رأس الصفحة.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Refreshable(refreshing: Boolean, onRefresh: () -> Unit, top: Dp, content: @Composable BoxScope.() -> Unit) {
    val c = Theme.c
    val latest by rememberUpdatedState(onRefresh)
    val still = LocalStill.current
    DisposableEffect(still) {
        val refresh = { latest() }
        if (!still) PageRefresh.add(refresh)
        onDispose { PageRefresh.remove(refresh) }
    }
    val state = rememberPullToRefreshState()
    Box(Modifier.fillMaxSize().pullToRefresh(isRefreshing = refreshing, state = state, enabled = false) { }) {
        content()
        PullToRefreshDefaults.Indicator(
            state = state, isRefreshing = refreshing,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = top),
            containerColor = c.raised, color = c.primary,
        )
    }
}
