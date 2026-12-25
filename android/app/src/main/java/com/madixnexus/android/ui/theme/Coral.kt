package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// المرجاني: حرير مرجاني بألوان الغروب لبطاقة المتصلين والباقة الأولى، وبطاقات بيضاء على وردي دافئ خفيف
// ---------------------------------------------------------------------

private val Brick = Color(0xFF7A2630)

private val CoralLightSkin = Skin(
    action = listOf(Color(0xFFCF3B4C), Color(0xFFA92347)),
    deep = Color(0xFFAE2743),
    ground = Color(0xFFFBE9E4),
    cast = Color(0xFFA92347),
    well = Color(0x0A331318),
    said = listOf(Color(0xFFC93A4C), Color(0xFFA92347)),
    heat = listOf(Color(0x1FBF2F4B), Color(0xFFE0604F), Color(0xFF4A0F24)),
    series = listOf(0xFFCF3F56, 0xFF2676ED, 0xFF0B8A72, 0xFF7946EB, 0xFFB97A10, 0xFFC4529E).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFF8A68), bottom = Color(0xFFCF2F55), shine = Color(0xCCFFD7C3), rim = Color(0xFFFFBFA8),
        far = Color(0xFFBE2846), near = Color(0xFF4A1020), pool = Color(0xFFFF6A5E), spill = Color(0xFFFFB3A2),
    ),
    pulse = PulseInk(from = Color(0xFFEE7B62), deep = Color(0xFFBF2F4B), fill = Color(0xFFE25A52), core = Color.White),
    solid = Solid(
        card = Color.White, inner = Color(0xFFFCF3F0), lit = Color(0xFFFDEAE5), thumb = Color.White, bar = Color.White, line = Color.Transparent,
        shade = Brick, shadeAlpha = 0.30f, cover = 0.34f, dusk = Color(0x29641A24),
    ),
    trace = Color(0xFFD63A5A),
    tint = Color(0xFFF0603F),
    night = Color(0xFF331318),
)

private val CoralDarkSkin = Skin(
    action = listOf(Color(0xFFC93D4F), Color(0xFF8E1F3F)),
    deep = Color(0xFFFFCBBB),
    ground = Color(0xFF552A28),
    cast = Color(0xFF0D0303),
    well = Color(0x29000000),
    said = listOf(Color(0xFFC03A4C), Color(0xFF8E1F3F)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFFD95A4E), Color(0xFFFFE4DA)),
    series = listOf(0xFFE8675C, 0xFF4E8FF0, 0xFFC4861F, 0xFFC97BA0, 0xFF9A6BFF, 0xFF1F9E85).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFF8A68), bottom = Color(0xFFC22C50), shine = Color(0xA6FFD7C3), rim = Color(0xFFFFBFA8),
        far = Color(0xFF0A0202), near = Color(0xFF1A0707), pool = Color(0xFFD9503F), spill = Color(0xFFE87A62),
    ),
    pulse = PulseInk(from = Color(0xFFE8705F), deep = Color(0xFFFFE4DA), fill = Color(0xFFE05A4C), core = Color(0xFF2A1414)),
    solid = Solid(
        card = Color(0xFF2A1414), inner = Color(0xFF391D1C), lit = Color(0xFF4A2625), thumb = Color(0xFF633533), bar = Color(0xFF2F1716), line = Color(0x1AFFE0D8),
        shade = Color.Black, shadeAlpha = 0.55f, cover = 0.34f, dusk = Color(0x66080202), warm = true,
    ),
    trace = Color(0xFFE8705F),
    tint = Color(0xFFBF6A5C),
    night = Color(0xFF331318),
)

internal val CoralLight = Palette(
    dark = false,
    bg = Color(0xFFFDF6F3),
    bgDeep = Color(0xFFF8EAE5),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFFCF3F0),
    glass = Color(0xFFFFFFFF),
    stroke = Color(0x1F7A2630),
    strokeStrong = Color(0x407A2630),
    text = Color(0xFF331318),
    textDim = Color(0xFF7D565A),
    textFaint = Color(0xFF80595D),
    primary = Color(0xFFBF2F4B),
    accent = Color(0xFF97451C),
    success = Color(0xFF0F7044),
    warning = Color(0xFF8A5000),
    danger = Color(0xFFB3161B),
    info = Color(0xFF115E9E),
    violet = Color(0xFF6339B8),
    glow = Color(0xFFE25A52),
    raised = Color(0xFFFFFFFF),
    track = Color(0x26BF2F4B),
    skin = CoralLightSkin,
)

internal val CoralDark = Palette(
    dark = true,
    bg = Color(0xFF190A0B),
    bgDeep = Color(0xFF110607),
    surface = Color(0xFF311818),
    surfaceHigh = Color(0xFF391D1C),
    glass = Color(0xFF391D1C),
    stroke = Color(0x1FFFE0D8),
    strokeStrong = Color(0x3DFFE0D8),
    text = Color(0xFFFCF1EE),
    textDim = Color(0xFFDEC5C0),
    textFaint = Color(0xFFC8A9A4),
    primary = Color(0xFFFFB8A4),
    accent = Color(0xFFF3BC8A),
    success = Color(0xFF6ADFA8),
    warning = Color(0xFFFFC86B),
    danger = Color(0xFFFF958F),
    info = Color(0xFF97CBFF),
    violet = Color(0xFFCDBFFF),
    glow = Color(0xFFD9503F),
    raised = Color(0xFF301716),
    track = Color(0x24FFE0D8),
    skin = CoralDarkSkin,
)

internal val CoralBlack = CoralDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF241010),
)

/** ألوان الغروب بدرجة تُقرأ عليها الكتابة البيضاء الصغيرة أينما وقعت */
private val Sunset = Silk(listOf(0xFFD54730, 0xFFCF3F3E, 0xFFBD2C4F, 0xFF961C4D, 0xFFCD4139).map { Color(it) }, seed = 2f, shine = 0.03f)
private val SunsetRamp = listOf(Color(0xFFCF3F3E), Color(0xFFA22450))

/** ما فوق الحرير أبيض: أعمدة الرسم باهتة وآخرها كامل */
private val OnSunset = CoralDark.on(
    card = Color(0xFF9C2146), text = Color.White, dim = Color.White, shade = Color(0xFFA8263F), shadeAlpha = 0.62f,
    pulse = PulseInk(from = Color(0xFFFFC9BA), deep = Color.White, fill = Color(0x6BFFFFFF), core = Color(0xFFBD2C4F)),
)
private val OnWine = CoralDark.on(card = Color(0xFF5A182C), text = Color.White, dim = Color(0xFFFBE3DC), shade = Brick, shadeAlpha = 0.5f)
private val OnNight = CoralDark.on(card = Color(0xFF5A182C), text = Color.White, dim = Color(0xFFFBE3DC), shade = Color.Black, shadeAlpha = 0.5f)
private val OnPeach = CoralLight.on(Color(0xFFFAAE97), Color(0xFF331318), Color(0xFF45181D), Brick, 0.40f)
private val OnBlush = CoralLight.on(Color(0xFFFAD6CA), Color(0xFF331318), Color(0xFF5E363D), Brick, 0.36f)

internal val CoralBoard = Board(
    hero = Rich(OnSunset, SunsetRamp, silk = Sunset),
    light = listOf(
        Rich(OnSunset, SunsetRamp, silk = Sunset),
        Rich(OnPeach, listOf(Color(0xFFFFC3AB), Color(0xFFF58D7C))),
        Rich(OnWine, listOf(Color(0xFF6D1F36), Color(0xFF3A0E1E))),
        Rich(OnBlush, listOf(Color(0xFFFDE3DA), Color(0xFFF6C7B8))),
    ),
    dark = listOf(
        Rich(OnSunset, SunsetRamp, silk = Sunset),
        Rich(OnPeach, listOf(Color(0xFFF5AE95), Color(0xFFDD7A6A))),
        Rich(OnNight, listOf(Color(0xFF7A2640), Color(0xFF451426))),
        Rich(OnNight, listOf(Color(0xFF7E4138), Color(0xFF552A26))),
    ),
    blocks = listOf(Block.Actions, Block.Twin, Block.Stopped, Block.Devices),
    pile = Pile.Fan, lead = Lead.Center, pills = true, trace = Trace.Bars,
)
