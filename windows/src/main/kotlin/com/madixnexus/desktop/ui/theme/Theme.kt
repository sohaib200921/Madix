package com.madixnexus.desktop.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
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
import com.madixnexus.desktop.ui.screens.cards.bytes
import com.madixnexus.desktop.ui.screens.subs.tint
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.flow.map

// ---------------------------------------------------------------------
// الألوان: زجاج فوق جليد أزرق. الحبر كحلي، والألوان الدلالية غامقة في الفاتح كي تُقرأ فوق الزجاج
// ---------------------------------------------------------------------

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
    /** سطح معتم لما يطفو وحده: تلميح الرسم، والقوائم المنسدلة، والتنبيهات */
    val raised: Color,
    /** مجرى الأشرطة والمفاتيح: غائر قليلاً في الزجاج */
    val track: Color,
    /** ما يخص التصميم المختار فوق هذه الألوان: أسطحه وما يلمع فيه */
    val skin: Skin,
) {
    /** لون التصميم لامعاً لما يُضغط أو اختير: الزر الأساسي، والشريحة المختارة */
    val action: Brush get() = Brush.linearGradient(skin.action)

    /** أخضر النقطة الحية: أفتح من لون النص، فهو ضوء لا كلمة */
    val live: Color get() = if (dark) success else Color(0xFF16A34A)

    /** لون التصميم أغمق قليلاً لما هو مختار وصغير: اسم القسم المفتوح، وخط الرسم */
    val primaryDeep: Color get() = skin.deep

    /** خطّا الرسم حين يجتمعان (تنزيل ورفع، متوسط وطرف): يتمايزان لضعيف تمييز الألوان أيضاً */
    val down: Color get() = if (dark) Color(0xFF18A8C8) else Color(0xFF0A84A8)
    val up: Color get() = if (dark) Color(0xFF9A6BFF) else Color(0xFF6D3FEA)

    /** درجة على سلّم واحد من الأخف إلى الأثقل ([f] بين 0 و1): زرقاء تغمق في الفاتح وتضيء في الداكن */
    fun heat(f: Float): Color {
        val (low, mid, high) = skin.heat
        val x = f.coerceIn(0f, 1f)
        return if (x < 0.55f) lerp(low, mid, x / 0.55f) else lerp(mid, high, (x - 0.55f) / 0.45f)
    }

    /** سلاسل الرسم بترتيب ثابت: كل اثنتين متجاورتين منها تتمايزان */
    val series: List<Color> get() = skin.series

    /** لون الشريط والحلقة والنقطة: ألوان النص غامقة في الفاتح وباهتة في الداكن، وهذه أصفى. لا يُكتب بها */
    fun mark(color: Color): Color {
        if (color == primary && skin.trace != Color.Unspecified) return skin.trace
        val (h, s, v) = hsv(color)
        if (s < 0.26f || grey(s, v)) return color
        if (dark) return Color.hsv(h, max(s, if (h < 18f || h >= 300f) 0.50f else 0.58f), v)
        return when {
            h < 18f || h >= 300f -> Color.hsv(h, min(s, 0.80f), max(v, 0.89f))
            h < 62f -> Color.hsv(max(h, 36f), min(s, 0.92f), max(v, 0.87f))
            h < 185f -> Color.hsv(h, min(s, 0.85f), max(v, 0.59f))
            h < 206f -> Color.hsv(h, min(s, 0.90f), max(v, 0.68f))
            h < 236f -> Color.hsv(h, min(s, 0.84f), max(v, 0.93f))
            else -> Color.hsv(h, min(s, 0.72f), max(v, 0.91f))
        }
    }

    /** لون علامة الخريطة: واحد في الوضعين، تُرى فوقه أيقونة بيضاء وتُميَّز على خريطة فاتحة أو داكنة */
    fun pin(color: Color): Color {
        val (h, s, v) = hsv(if (color == primary && skin.trace != Color.Unspecified) skin.trace else color)
        return when {
            s < 0.26f || grey(s, v) -> Color(0xFF64748B)
            h < 18f || h >= 300f -> Color.hsv(h, 0.80f, 0.86f)
            h < 62f -> Color.hsv(h, 0.92f, 0.76f)
            h < 185f -> Color.hsv(h, 0.86f, 0.58f)
            else -> Color.hsv(h, 0.80f, 0.82f)
        }
    }

    /**
     * مسحة لون فوق الزجاج: للبطاقات، و[chip] أقوى للوسوم والقطع الصغيرة. لو خُففت ألوان النص الغامقة فوق الأزرق
     * لاتسخت، فهنا درجة مضيئة منها يسبقها بياض بقدر بعدها عن الأزرق، جُمعا في لون شفاف واحد.
     * وفي الداكن درجة عميقة من اللون يضيء فوقها نصه، ويبقى زجاج بطاقة التحذير أزرق ويحمل حدّها اللون.
     */
    fun wash(color: Color, chip: Boolean = false): Color {
        if (color == primary && skin.tint != Color.Unspecified) return soft(if (dark) (if (chip) 0.24f else 0.12f) else if (chip) 0.13f else 0.08f)
        val (h, s, v) = hsv(color)
        val warm = h in 18f..62f
        val cool = h in 185f..300f
        // فوق سطح مصمت يكفي القليل من اللون نفسه، إلا ما بعُد عن لون السطح الداكن (أحمر، ذهبي، بنفسجي):
        // خلط القليل منه رمادي متسخ، فيُستعمل غامقه بقدر أكبر
        if (skin.solid != null) return when {
            dark && h in 236f..300f && v > 0.8f && s > 0.15f -> Color.hsv(h, 0.62f, 0.56f, if (chip) 0.56f else 0.40f)
            grey(s, v) || s < 0.26f && dark -> (if (dark) Color.White else text).copy(alpha = if (chip) 0.09f else 0.05f)
            dark && warm -> Color.hsv(28f, 0.84f, 0.45f, if (chip) 0.74f else 0.56f)
            dark && (h < 18f || h >= 300f) -> Color.hsv(h, 0.76f, 0.48f, if (chip) 0.70f else 0.48f)
            dark && skin.solid.warm -> Color.hsv(h, if (h < 185f) 0.78f else 0.70f, if (h < 185f) 0.34f else 0.50f, if (chip) 0.78f else 0.56f)
            dark -> mark(color).copy(alpha = if (chip) 0.24f else 0.12f)
            else -> mark(color).copy(alpha = if (chip) 0.13f else 0.08f)
        }
        if (dark) return when {
            // ألوان ما صفحته ملوّنة أفتح، والأحمر فيها يبقى أحمر
            s < (if (skin.glass != null) 0.14f else 0.26f) || grey(s, v) -> Color.White.copy(alpha = if (chip) 0.10f else 0.06f)
            cool -> Color.hsv(h, 0.80f, 0.50f, if (chip) 0.52f else 0.34f)
            warm -> if (chip) Color.hsv(h, 0.80f, 0.42f, 0.60f) else color.copy(alpha = 0.05f)
            else -> Color.hsv(h, 0.80f, 0.46f, if (chip) 0.54f else 0.36f)
        }
        if (grey(s, v)) return Color.White.copy(alpha = if (chip) 0.55f else 0.42f)
        val (milk, dose, tone) = when {
            warm -> Triple(0.72f, 0.27f, Color.hsv(40f, 0.62f, 1f))
            h < 18f || h >= 300f -> Triple(0.54f, 0.20f, Color.hsv(h, 0.62f, 1f))
            h < 185f -> Triple(0.34f, 0.22f, Color.hsv(h, 0.60f, 0.86f))
            h >= 236f -> Triple(0.22f, 0.17f, Color.hsv(h, 0.62f, 1f))
            else -> Triple(if (chip) 0.38f else 0f, if (chip) 0.18f else 0.14f, Color.hsv(h, 0.70f, 1f))
        }
        val a = if (chip) dose * 1.35f else dose
        val alpha = 1 - (1 - milk) * (1 - a)
        return lerp(Color.White, tone, a / alpha).copy(alpha = alpha)
    }

    /** لون التصميم مخفّفاً: أرضية ما هو مختار من صف أو سطر */
    fun soft(alpha: Float): Color = (if (skin.tint == Color.Unspecified) primary else skin.tint).copy(alpha = alpha)

    /** لون من البيانات (فئة، موقع) كلمةً أو أيقونةً فوق الزجاج: يغمق في الفاتح ويفتح في الداكن بقدر ما يُقرأ */
    fun ink(color: Color, least: Float = 4.5f): Color {
        val pole = if (dark) Color.White else text
        var shown = color
        repeat(12) {
            if (contrast(shown, skin.ground) >= least) return shown
            shown = lerp(shown, pole, 0.12f)
        }
        return shown
    }
}

/** درجة اللون (0..360) وتشبعه وسطوعه */
private fun hsv(color: Color): FloatArray {
    val argb = color.toArgb()
    val hsb = java.awt.Color.RGBtoHSB(argb shr 16 and 0xFF, argb shr 8 and 0xFF, argb and 0xFF, null)
    return floatArrayOf(hsb[0] * 360f, hsb[1], hsb[2])
}

/** لون بلا صبغة تُذكر: حبر خافت أو رمادي، يبقى كما هو */
private fun grey(s: Float, v: Float) = s < 0.35f && v < 0.8f || s < 0.66f && v < 0.6f

private val LightHeat = listOf(Color(0x59FFFFFF), Color(0xFF3F86F2), Color(0xFF062A78))
private val DarkHeat = listOf(Color(0x1FFFFFFF), Color(0xFF3672DC), Color(0xFFDCEBFF))
private val LightSeries = listOf(0xFF2676ED, 0xFFD98A0F, 0xFF0F8F78, 0xFF7946EB, 0xFFE62E4C, 0xFF0A84A8).map { Color(it) }
private val DarkSeries = listOf(0xFF4E8FF0, 0xFFCF9128, 0xFF1FA38B, 0xFF9A6BFF, 0xFFE8607A, 0xFF18A8C8).map { Color(it) }

/** نسبة التباين كما في WCAG */
fun contrast(a: Color, b: Color): Float {
    val x = a.luminance() + 0.05f
    val y = b.luminance() + 0.05f
    return if (x > y) x / y else y / x
}

/** الكتابة فوق لون مصمت: بيضاء، أو بغامق التصميم إن كان اللون فاتحاً */
@Composable
@ReadOnlyComposable
fun over(color: Color): Color = if (color.luminance() > 0.2f) LocalPalette.current.skin.night else Color.White

/** يبقى نصه الأبيض واضحاً في الوضعين */
val ActionStops = listOf(Color(0xFF2769D6), Color(0xFF0B45B4))

/** أحمر شارة العدد (غير المقروء): واحد في الوضعين لأن رقمها أبيض دائماً */
val BadgeRed = Color(0xFFD72F49)

/** أغمق من أزرق الأزرار: يُقرأ فوقه نص أبيض طويل */
private val Said = listOf(Color(0xFF1B66DC), Color(0xFF0B47B4))

private fun iceOrb(far: Color) = OrbInk(
    top = Color(0xFF4D9DFF), bottom = Color(0xFF0D50C8), shine = Color(0xD9BEDEFF), rim = Color(0xFF96CDFF),
    far = far, near = Color(0xFF083EAA), pool = Color(0xFF1F7BFF), spill = Color(0xFF3F97FF),
)

private val LightSkin = Skin(
    past = 0.8f,
    action = ActionStops, deep = Color(0xFF0A49AD), ground = Color(0xFFB6D4FA), cast = Color(0xFF083EAA), well = Color(0xFF144696).copy(alpha = 0.07f),
    said = Said, heat = LightHeat, series = LightSeries, orb = iceOrb(Color(0xFF083EAA)),
    pulse = PulseInk(from = Color(0xFF4C95F5), deep = Color(0xFF0A49AD), fill = Color(0xFF1C6FE6), core = Color.White),
)
private val DarkSkin = Skin(
    past = 0.8f,
    action = ActionStops, deep = Color(0xFF9CC5FF), ground = Color(0xFF2A4168), cast = Color(0xFF020A1E), well = Color.Black.copy(alpha = 0.16f),
    said = Said, heat = DarkHeat, series = DarkSeries, orb = iceOrb(Color(0xFF020817)),
    pulse = PulseInk(from = Color(0xFF3F86F0), deep = Color(0xFFA9D0FF), fill = Color(0xFF4C95F5), core = Color(0xFF0B1A38)),
)

internal val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF081329),
    bgDeep = Color(0xFF040A17),
    surface = Color(0xFF101E3A),
    surfaceHigh = Color(0x17FFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x21FFFFFF),
    strokeStrong = Color(0x3DFFFFFF),
    text = Color(0xFFEAF3FF),
    textDim = Color(0xFFCBDAF2),
    textFaint = Color(0xFFB3C5E3),
    primary = Color(0xFF9CC5FF),
    accent = Color(0xFF63DAF2),
    success = Color(0xFF5CE3B8),
    warning = Color(0xFFFFC95C),
    danger = Color(0xFFFFA0AE),
    info = Color(0xFF9CCBFF),
    violet = Color(0xFFCBBBFF),
    glow = Color(0xFF2F86FF),
    raised = Color(0xFF16253F),
    track = Color(0x1FFFFFFF),
    skin = DarkSkin,
)

internal val BlackPalette = DarkPalette.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    surface = Color(0xFF0C1019),
    raised = Color(0xFF121824),
)

internal val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFCFE4FB),
    bgDeep = Color(0xFFB4D4F8),
    surface = Color(0xFFEAF3FE),
    surfaceHigh = Color(0x80FFFFFF),
    glass = Color(0x80FFFFFF),
    stroke = Color(0x29144696),
    strokeStrong = Color(0x47144696),
    text = Color(0xFF071D40),
    textDim = Color(0xFF284268),
    textFaint = Color(0xFF35507A),
    primary = Color(0xFF0E52BC),
    accent = Color(0xFF075F7A),
    success = Color(0xFF07603A),
    warning = Color(0xFF854700),
    danger = Color(0xFFA6122A),
    info = Color(0xFF0F53BE),
    violet = Color(0xFF5728BD),
    glow = Color(0xFF1F7BFF),
    raised = Color(0xFFF3F9FF),
    track = Color(0x241450AA),
    skin = LightSkin,
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

// ---------------------------------------------------------------------
// الخطوط: ثمانية (Faces) للعناوين والأسماء والأرقام، IBM Plex Sans Arabic للنصوص
// ---------------------------------------------------------------------

/** خط مضمّن في موارد التطبيق */
internal fun res(name: String, weight: FontWeight) = Font(name, MadixRes.bytes("/font/$name.ttf"), weight)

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

/** ياء ثمانية تنزل نصف حجم الخط تحت السطر: ما زاد من ارتفاع السطر كله تحته، فلا تلمس الياء ما يليها */
private val deep = LineHeightStyle(LineHeightStyle.Alignment.Top, LineHeightStyle.Trim.None)

/**
 * أنماط النص. لا تباعد سالب بين الحروف: الخط العربي متصل فلا يُطبَّق عليه التباعد عند الرسم،
 * لكنه يُحسب عند قياس العرض، فينكسر العنوان على سطرين («الشبك» ثم «ة»).
 */
@Immutable
data class Type(
    val face: FontFamily = Fallback,
    val hero: TextStyle = TextStyle(fontFamily = face, fontWeight = FontWeight.Medium, fontSize = 50.sp, lineHeight = 56.sp, lineHeightStyle = trim),
    val display: TextStyle = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 31.sp, lineHeight = 46.sp, lineHeightStyle = deep),
    val title: TextStyle = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 33.sp, lineHeightStyle = deep),
    val heading: TextStyle = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 27.sp, lineHeightStyle = deep),
    val number: TextStyle = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, lineHeightStyle = trim),
    val body: TextStyle = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    val bodyStrong: TextStyle = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, lineHeight = 22.sp),
    val label: TextStyle = TextStyle(fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    val caption: TextStyle = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    val mono: TextStyle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.5.sp),
)

val LocalType = staticCompositionLocalOf { Type() }

object Theme {
    val c: Palette @Composable get() = LocalPalette.current
    val t: Type @Composable get() = LocalType.current
    val design: Design @Composable get() = LocalDesign.current
}

private fun scheme(p: Palette): ColorScheme {
    val base = if (p.dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.primary, onPrimary = Color.White, secondary = p.accent, onSecondary = Color.White,
        background = p.bg, onBackground = p.text, surface = p.raised, onSurface = p.text,
        surfaceVariant = p.raised, onSurfaceVariant = p.textDim, outline = p.strokeStrong, outlineVariant = p.stroke,
        error = p.danger, onError = Color.White, surfaceContainer = p.raised, surfaceContainerHigh = p.raised,
        surfaceContainerHighest = p.raised, surfaceContainerLow = p.raised, surfaceContainerLowest = p.bg,
        inverseSurface = p.text, inverseOnSurface = p.bg, primaryContainer = p.primary.copy(alpha = 0.18f), onPrimaryContainer = p.text,
    )
}

fun ThemeMode.isDark(systemDark: Boolean) = this == ThemeMode.Dark || this == ThemeMode.Black || this == ThemeMode.System && systemDark

fun paletteFor(mode: ThemeMode, systemDark: Boolean, design: Design = Designs.Ice): Palette = when {
    mode == ThemeMode.Black -> design.black
    mode.isDark(systemDark) -> design.dark
    else -> design.light
}

/**
 * خلفية التطبيق من صفحة التصاميم: لونها وملمسها، ولونا الهوية اللذان يُرسم بهما الملمس في الوضع الحالي.
 * بلا إعداد من الخادم (خادم أقدم): جليد أزرق بطيّاته. وتصاميم المكتبة خلفيتها منها، ويُرسم الملمس فوقها بلونيه.
 */
fun pageSurface(network: NetworkInfo?, palette: Palette, black: Boolean): PageSurface {
    val b = network?.backdrop
    val app = b?.android ?: AppBackdrop()
    if (palette.skin.own) return PageSurface(app.background, app.texture, palette.primary, palette.accent, black)
    val primary = if (palette.dark) hex(network?.accent, palette.primary) else hex(network?.primary, palette.primary)
    val accent2 = if (palette.dark) hex(b?.accent2Dark, palette.violet) else hex(b?.accent2, palette.violet)
    return PageSurface(app.background, app.texture, primary, accent2, black)
}

/** [design] تصميم النهار، و[night] لما يُعرض داكناً */
@Composable
fun MadixTheme(mode: ThemeMode = ThemeMode.Light, network: NetworkInfo? = null, design: Design = Designs.Ice, night: Design = design, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val shown = if (mode.isDark(dark)) night else design
    val palette = paletteFor(mode, dark, shown)
    val surface = pageSurface(network, palette, mode == ThemeMode.Black)
    val type = remember { Type(Faces.display()) }
    val m3Type = Typography(
        bodyLarge = type.body.copy(fontSize = 15.sp), bodyMedium = type.body, bodySmall = type.caption,
        labelLarge = type.bodyStrong, labelMedium = type.label, labelSmall = type.caption,
        titleLarge = type.title, titleMedium = type.heading, titleSmall = type.bodyStrong,
        headlineSmall = type.display, headlineMedium = type.display, headlineLarge = type.hero, displayLarge = type.hero,
    )
    CompositionLocalProvider(
        LocalDesign provides shown,
        LocalPalette provides palette,
        LocalPageSurface provides surface,
        LocalType provides type,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(colorScheme = scheme(palette), typography = m3Type, content = content)
    }
}

/** لون من نص (#RRGGBB) مع بديل عند الخطأ */
fun hex(value: String?, fallback: Color = Color(0xFF2563EB)): Color {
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
