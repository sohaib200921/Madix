package com.madixnexus.desktop.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.core.os.MadixRes
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.data.AppBackdrop
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.ui.components.LocalPageSurface
import com.madixnexus.desktop.ui.components.PageSurface
import com.madixnexus.desktop.ui.components.pageBase

// ---------------------------------------------------------------------
// الألوان: كحلي عميق + طيف العلامة (أزرق ملكي ← أزرق كهربائي ← سماوي)
// ---------------------------------------------------------------------

object Brand {
    val Royal = Color(0xFF1E3A8A)
    val Electric = Color(0xFF2563EB)
    val Cyan = Color(0xFF06B6D4)
    val Ice = Color(0xFF7DD3FC)
    val Violet = Color(0xFF7C3AED)
    val Mint = Color(0xFF10B981)
    val Amber = Color(0xFFF59E0B)
    val Coral = Color(0xFFF43F5E)
    val Gradient = listOf(Royal, Electric, Cyan)
}

@Immutable
data class Palette(
    val dark: Boolean,
    val bg: Color,
    val bgDeep: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val glass: Color,
    val stroke: Color,
    val strokeStrong: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val primary: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color,
    val violet: Color,
    val glow: Color,
) {
    val brandBrush: Brush get() = Brush.linearGradient(Brand.Gradient)
    val heroBrush: Brush
        get() = if (dark) Brush.verticalGradient(listOf(Color(0xFF0B1433), bg))
        else Brush.verticalGradient(listOf(Color(0xFFDDE7FF), bg))
}

private val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF060A18),
    bgDeep = Color(0xFF03060F),
    surface = Color(0xFF0D1428),
    surfaceHigh = Color(0xFF141D37),
    glass = Color(0x1AFFFFFF),
    stroke = Color(0x14FFFFFF),
    strokeStrong = Color(0x29FFFFFF),
    text = Color(0xFFEFF3FF),
    textDim = Color(0xFFA6B1CF),
    textFaint = Color(0xFF66708F),
    primary = Color(0xFF4C7DFF),
    accent = Brand.Cyan,
    success = Color(0xFF22D3A6),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFB5A7A),
    info = Color(0xFF60A5FA),
    violet = Color(0xFFA78BFA),
    glow = Color(0xFF2563EB),
)

private val BlackPalette = DarkPalette.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    surface = Color(0xFF0A0D16),
    surfaceHigh = Color(0xFF111522),
)

private val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFF3F6FC),
    bgDeep = Color(0xFFE7EDF9),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFF5F8FE),
    glass = Color(0xB8FFFFFF),
    stroke = Color(0x171E3A8A),
    strokeStrong = Color(0x2B1E3A8A),
    text = Color(0xFF0B1531),
    textDim = Color(0xFF465373),
    textFaint = Color(0xFF66718F),
    primary = Color(0xFF2453D6),
    accent = Color(0xFF0B7FA0),
    success = Color(0xFF04855F),
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48),
    info = Color(0xFF2563EB),
    violet = Color(0xFF7C3AED),
    glow = Color(0xFF2563EB),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

// ---------------------------------------------------------------------
// الخطوط: Alexandria للعناوين والأرقام، IBM Plex Sans Arabic للنصوص
// ---------------------------------------------------------------------

/** خط مضمّن في موارد التطبيق */
private fun res(name: String, weight: FontWeight) = Font(
    name, MadixRes.bytes("/font/$name.ttf"), weight,
)

val Display = FontFamily(
    res("alexandria_regular", FontWeight.Normal),
    res("alexandria_medium", FontWeight.Medium),
    res("alexandria_semibold", FontWeight.SemiBold),
    res("alexandria_bold", FontWeight.Bold),
)

val Body = FontFamily(
    res("plex_regular", FontWeight.Normal),
    res("plex_medium", FontWeight.Medium),
    res("plex_semibold", FontWeight.SemiBold),
    res("plex_bold", FontWeight.Bold),
)

/** خط ثابت العرض مضمّن: لا نعتمد على خطوط النظام (قد لا تتوفر فينهار رسم النص) */
val Mono = FontFamily(
    res("plex_mono_regular", FontWeight.Normal),
    res("plex_mono_medium", FontWeight.Medium),
)

/**
 * خط النظام (لمعاينة صفحات تُعرض بخط الجهاز) إن وُجد فعلاً، وإلا خط التطبيق:
 * غياب خطوط النظام الأساسية يُسقط رسم النص كله.
 */
val SystemSans: FontFamily by lazy {
    // نفس أسماء الخطوط التي يبحث عنها Compose لخط النظام في كل نظام، وبحث مطابق تماماً مثله
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val names = when {
        os.startsWith("windows") -> arrayOf("Segoe UI", "Arial")
        os.contains("mac") -> arrayOf(".AppleSystemUIFont", "Helvetica Neue", "Helvetica")
        else -> arrayOf("Noto Sans", "DejaVu Sans", "Arial")
    }
    val found = runCatching {
        val fonts = org.jetbrains.skia.paragraph.FontCollection().setDefaultFontManager(org.jetbrains.skia.FontMgr.default)
        fonts.findTypefaces(names, org.jetbrains.skia.FontStyle.NORMAL).isNotEmpty()
    }.getOrDefault(false)
    if (found) FontFamily.Default else Body
}

private val trim = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)

/**
 * أنماط النص. لا تباعد سالب بين الحروف: الخط العربي متصل فلا يُطبَّق عليه التباعد عند الرسم،
 * لكنه يُحسب عند قياس العرض، فينكسر العنوان على سطرين («الشبك» ثم «ة»).
 */
@Immutable
data class Type(
    val hero: TextStyle = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 44.sp, lineHeight = 50.sp, lineHeightStyle = trim),
    val display: TextStyle = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.sp),
    val title: TextStyle = TextStyle(fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 28.sp),
    val heading: TextStyle = TextStyle(fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    val number: TextStyle = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 26.sp, lineHeightStyle = trim),
    val body: TextStyle = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    val bodyStrong: TextStyle = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 22.sp),
    val label: TextStyle = TextStyle(fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    val caption: TextStyle = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 15.sp),
    val mono: TextStyle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.5.sp),
)

val LocalType = staticCompositionLocalOf { Type() }

object Theme {
    val c: Palette @Composable get() = LocalPalette.current
    val t: Type @Composable get() = LocalType.current
}

private fun scheme(p: Palette): ColorScheme {
    val base = if (p.dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.primary, onPrimary = Color.White, secondary = p.accent, onSecondary = Color.White,
        background = p.bg, onBackground = p.text, surface = p.surface, onSurface = p.text,
        surfaceVariant = p.surfaceHigh, onSurfaceVariant = p.textDim, outline = p.strokeStrong, outlineVariant = p.stroke,
        error = p.danger, onError = Color.White, surfaceContainer = p.surface, surfaceContainerHigh = p.surfaceHigh,
        surfaceContainerHighest = p.surfaceHigh, surfaceContainerLow = p.surface, surfaceContainerLowest = p.bg,
        inverseSurface = p.text, inverseOnSurface = p.bg, primaryContainer = p.primary.copy(alpha = 0.18f), onPrimaryContainer = p.text,
    )
}

fun paletteFor(mode: ThemeMode, systemDark: Boolean): Palette = when (mode) {
    ThemeMode.Light -> LightPalette
    ThemeMode.Dark -> DarkPalette
    ThemeMode.Black -> BlackPalette
    ThemeMode.System -> if (systemDark) DarkPalette else LightPalette
}

/**
 * خلفية الصفحات من صفحة التصاميم: لونها وملمسها، ولونا الهوية اللذان يُرسم بهما الملمس في الوضع الحالي.
 * بلا إعداد من الخادم (خادم أقدم): أبيض سادة بشفق لوني كالموقع.
 */
fun pageSurface(network: NetworkInfo?, palette: Palette, black: Boolean): PageSurface {
    val b = network?.backdrop
    val app = b?.windows ?: AppBackdrop()
    val primary = if (palette.dark) hex(network?.accent, palette.primary) else hex(network?.primary, palette.primary)
    val accent2 = if (palette.dark) hex(b?.accent2Dark, palette.violet) else hex(b?.accent2, palette.violet)
    return PageSurface(app.background, app.texture, primary, accent2, black)
}

@Composable
fun MadixTheme(mode: ThemeMode = ThemeMode.Light, network: NetworkInfo? = null, content: @Composable () -> Unit) {
    val base = paletteFor(mode, isSystemInDarkTheme())
    val surface = pageSurface(network, base, mode == ThemeMode.Black)
    val palette = base.copy(bg = pageBase(surface.background, base.dark, surface.black, surface.primary, base.bg))
    val type = Type()
    val m3Type = Typography(
        bodyLarge = type.body.copy(fontSize = 15.sp), bodyMedium = type.body, bodySmall = type.caption,
        labelLarge = type.bodyStrong, labelMedium = type.label, labelSmall = type.caption,
        titleLarge = type.title, titleMedium = type.heading, titleSmall = type.bodyStrong,
        headlineSmall = type.display, headlineMedium = type.display, headlineLarge = type.hero,
    )
    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalPageSurface provides surface,
        LocalType provides type,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(colorScheme = scheme(palette), typography = m3Type, content = content)
    }
}

/** لون من نص (#RRGGBB) مع بديل عند الخطأ */
fun hex(value: String?, fallback: Color = Brand.Electric): Color {
    val v = value?.trim()?.removePrefix("#") ?: return fallback
    return runCatching {
        when (v.length) {
            6 -> Color(("FF$v").toLong(16))
            8 -> Color(v.toLong(16))
            3 -> Color(("FF" + v.map { "$it$it" }.joinToString("")).toLong(16))
            else -> fallback
        }
    }.getOrDefault(fallback)
}
