package com.madixnexus.android.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.collectLatest

/**
 * ما تُفتح النوافذ فوقه: الصفحة كلها، أو نافذة فوقها أخرى. ما دامت فوقه نافذة يُرى من خلف زجاج بلون الخلفية
 * ([hazy]) بدل أن يُعتَّم بالأسود، ويصفو بهدوء حين تنغلق.
 * [open] النوافذ المفتوحة بترتيب فتحها، قائمة واحدة للصفحة ونوافذها: قد تفتح الصفحةُ الثانيةَ لا النافذةُ التي تحتها.
 */
@Stable
class Floor internal constructor(internal val open: SnapshotStateList<Floor>, shown: Boolean = true) {
    /** النافذة ظاهرة؛ واللوحة السفلية لا تُحسب منذ بدأت تنزل */
    internal var shown by mutableStateOf(shown)
    private val haze = Animatable(0f)

    /** صفر: كما هو. واحد: خلف الزجاج كله */
    val depth: Float get() = haze.value

    /** الصفحة نفسها ليست في القائمة، فكل ما فيها فوقها */
    private val covered get() = open.drop(open.indexOf(this) + 1).any { it.shown }

    internal suspend fun follow() = snapshotFlow { covered }.collectLatest { covered ->
        val goal = if (covered) 1f else 0f
        if (haze.value != goal) haze.animateTo(goal, tween(if (covered) 340 else 260, easing = Settle))
    }

    private companion object {
        val Settle = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    }
}

val LocalFloor = staticCompositionLocalOf<Floor?> { null }

/** أرضية الصفحة كلها */
@Composable
internal fun rememberFloor(): Floor {
    val floor = remember { Floor(mutableStateListOf()) }
    LaunchedEffect(floor) { floor.follow() }
    return floor
}

/** أرضية نافذة، تُستدعى من حيث تُفتح: ما تحتها كله خلف الزجاج ما دامت [shown] */
@Composable
internal fun rememberWindowFloor(shown: Boolean = true): Floor {
    val open = LocalFloor.current?.open
    val floor = remember(open) { Floor(open ?: mutableStateListOf(), shown) }
    SideEffect { floor.shown = shown }
    DisposableEffect(floor) {
        floor.open.add(floor)
        onDispose { floor.open.remove(floor) }
    }
    LaunchedEffect(floor) { floor.follow() }
    return floor
}

/** داخل نافذة: بلا تعتيم من النظام ولا شريط خلف أزرار الهاتف، وأيقوناته بلون الوضع لا بلون نافذة سوداء */
@Composable
internal fun ClearWindow() {
    val view = LocalView.current
    val dark = Theme.c.dark
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.setDimAmount(0f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}
