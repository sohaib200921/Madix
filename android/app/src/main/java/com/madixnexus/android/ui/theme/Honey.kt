package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// العسلي: زجاج فوق حرير ذهبي، وعسلي غامق لما يُكتب، وخريطة الأسبوع مكان خط الرسم
// ---------------------------------------------------------------------

private val Bark = Color(0xFF352208)

private val HoneyDay = Mist(
    base = listOf(Color(0xFFFFF3DC), Color(0xFFFFE9C0), Color(0xFFFFF6E4)),
    silk = Silk(listOf(Color(0xFFFFFAF0), Color(0xFFFFECC6), Color(0xFFFFDD9F), Color(0xFFFFF0D2), Color(0xFFFFFCF5)), seed = 5f, shine = 0.55f),
)

private val HoneyNight = Mist(
    base = listOf(Color(0xFF2E210A), Color(0xFF211706), Color(0xFF1A1205)),
    silk = Silk(listOf(Color(0xFF191105), Color(0xFF3B2A0C), Color(0xFF563C0D), Color(0xFF332408), Color(0xFF130D03)), seed = 5f, shine = 0.03f),
)

private val HoneyLightSkin = Skin(
    action = listOf(Color(0xFFFFC655), Color(0xFFE8A01C)),
    deep = Color(0xFF8A5000),
    ground = Color(0xFFFFF0D0),
    cast = Color(0xFF8A5200),
    well = Color(0x0D352208),
    said = listOf(Color(0xFF8F5A06), Color(0xFF744400)),
    heat = listOf(Color(0xFFFFEEC9), Color(0xFFE9AE48), Color(0xFFB86600)),
    series = listOf(0xFFB87A08, 0xFFD0486E, 0xFF2272B8, 0xFF1E8A62, 0xFF8A5BD0, 0xFFA8581C).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFFC857), bottom = Color(0xFFE08E00), shine = Color(0xB3FFFFFF), rim = Color(0xFFFFE3A0),
        far = Color(0xFF8A5200), near = Color(0xFF352208), pool = Color(0xFFF2B134), spill = Color(0xFFFFD98A), plus = Bark,
    ),
    pulse = PulseInk(from = Color(0xFFFFC04A), deep = Color(0xFFC97400), fill = Color(0xFFF2B134), core = Color.White),
    trace = Color(0xFFCF860C),
    tint = Color(0xFFE8A52A),
    night = Bark,
    mist = HoneyDay,
    ink = Bark,
    glass = Glass(milk = listOf(0.86f, 0.68f, 0.54f), shade = Color(0xFF8C5A0F)),
)

private val HoneyDarkSkin = Skin(
    action = listOf(Color(0xFFFFCB5E), Color(0xFFE39C18)),
    deep = Color(0xFFFFE0A0),
    ground = Color(0xFF45320F),
    cast = Color(0xFF0B0702),
    well = Color(0x29000000),
    said = listOf(Color(0xFF8F5A06), Color(0xFF744400)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFFD08A14), Color(0xFFFFE7B4)),
    series = listOf(0xFFCC8A12, 0xFFE0607E, 0xFF4A90D8, 0xFF2FA77C, 0xFF9A78EE, 0xFFC46A3A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFFD678), bottom = Color(0xFFE39712), shine = Color(0x99FFFFFF), rim = Color(0xFFFFE9B4),
        far = Color(0xFF0B0702), near = Color(0xFF191105), pool = Color(0xFFF2B134), spill = Color(0xFFE0A030), plus = Bark,
    ),
    pulse = PulseInk(from = Color(0xFFE09A1E), deep = Color(0xFFFFE3A6), fill = Color(0xFFF2B134), core = Color(0xFF2E210A)),
    trace = Color(0xFFF0B23A),
    tint = Color(0xFFF2B134),
    night = Bark,
    mist = HoneyNight,
    ink = Bark,
    glass = Glass(milk = emptyList(), shade = Color.Black, night = listOf(Color(0xFF463310), Color(0xFF281C08), Color(0xFF38290D))),
)

internal val HoneyLight = Palette(
    dark = false,
    bg = Color(0xFFFFF4DE),
    bgDeep = Color(0xFFFFE9C2),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0x8CFFFFFF),
    glass = Color(0xA6FFFFFF),
    stroke = Color(0x218C5A0F),
    strokeStrong = Color(0x4D8C5A0F),
    text = Bark,
    textDim = Color(0xFF604823),
    textFaint = Color(0xFF634B27),
    primary = Color(0xFF7E4900),
    accent = Color(0xFF5F5200),
    success = Color(0xFF0B6140),
    warning = Color(0xFF8C3C00),
    danger = Color(0xFFA31A3D),
    info = Color(0xFF0E5798),
    violet = Color(0xFF6A2FB8),
    glow = Color(0xFFF2B134),
    raised = Color(0xFFFFFCF5),
    track = Color(0x218C5A0F),
    skin = HoneyLightSkin,
)

internal val HoneyDark = Palette(
    dark = true,
    bg = Color(0xFF191105),
    bgDeep = Color(0xFF110B03),
    surface = Color(0xFF382810),
    surfaceHigh = Color(0x1AFFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x1FFFEFCE),
    strokeStrong = Color(0x40FFEFCE),
    text = Color(0xFFFFF9EC),
    textDim = Color(0xFFE4D5B4),
    textFaint = Color(0xFFDFCFAC),
    primary = Color(0xFFFFDB8E),
    accent = Color(0xFFE6E08A),
    success = Color(0xFF9FEBC8),
    warning = Color(0xFFFFC08A),
    danger = Color(0xFFFFB9C4),
    info = Color(0xFFB0DAFB),
    violet = Color(0xFFE2CCFF),
    glow = Color(0xFFF2B134),
    raised = Color(0xFF281C0A),
    track = Color(0x26FFEFCE),
    skin = HoneyDarkSkin,
)

internal val HoneyBlack = HoneyDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF1B1306),
)

private val OnGold = HoneyLight.on(Color(0xFFF3B23A), Color(0xFF2A1A04), Color(0xFF3B2507), Color(0xFF8A5200), 0.38f)
private val OnComb = HoneyLight.on(Color(0xFFFFE2A6), Bark, Color(0xFF5B421A), Color(0xFF8A5200), 0.28f)
private val OnAmber = HoneyDark.on(card = Color(0xFF7A4A04), text = Color.White, dim = Color(0xFFFFF1D6), shade = Color(0xFF4A2C00), shadeAlpha = 0.46f)

private val HoneyPacks = listOf(
    Rich(OnAmber, listOf(Color(0xFF945C08), Color(0xFF6B4000))),
    Rich(OnGold, listOf(Color(0xFFFFC857), Color(0xFFE79E1C)), sheen = 0.2f),
    Rich(OnComb, listOf(Color(0xFFFFE5AE), Color(0xFFFCD286))),
    Rich(OnComb, listOf(Color(0xFFFFF4DA), Color(0xFFFFE7B8))),
)

internal val HoneyBoard = Board(
    hero = null, glass = true, trace = Trace.Heat,
    light = HoneyPacks, dark = HoneyPacks,
    blocks = listOf(Block.Strip, Block.Stopped, Block.Actions, Block.Chart, Block.Devices),
    pile = Pile.Bars,
)
