package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// التوتي: زجاج داكن فوق حرير توتي، ووردي مضيء لما يبرز، وثلاث حلقات بجانب العدد
// ---------------------------------------------------------------------

private val Plum = Color(0xFF2C0D30)

private val BerryDay = Mist(
    base = listOf(Color(0xFFF9E8F4), Color(0xFFEED8EE), Color(0xFFFBF0F8)),
    silk = Silk(listOf(Color(0xFFFDF2F9), Color(0xFFF7D2E8), Color(0xFFE9C2E8), Color(0xFFDCC6F3), Color(0xFFF8E2F2), Color(0xFFFDF0F8)), seed = 4f, shine = 0.5f),
)

private val BerryNight = Mist(
    base = listOf(Color(0xFF34103A), Color(0xFF1E0A28), Color(0xFF190820)),
    silk = Silk(listOf(Color(0xFF16071C), Color(0xFF3A0F42), Color(0xFF6D1A5C), Color(0xFF43124C), Color(0xFF1F0A2A), Color(0xFF16071C)), seed = 4f, shine = 0.03f),
)

private val BerryLightSkin = Skin(
    action = listOf(Color(0xFFB8348E), Color(0xFF7A2290)),
    deep = Color(0xFF8E2076),
    ground = Color(0xFFF9E6F3),
    cast = Color(0xFF5A1660),
    well = Color(0x0D2C0D30),
    said = listOf(Color(0xFFA92E86), Color(0xFF7A2290)),
    heat = listOf(Color(0x59FFFFFF), Color(0xFFCF62AC), Color(0xFF4A0F52)),
    series = listOf(0xFFB8347F, 0xFF1E8A72, 0xFF8A5BD0, 0xFFB8720E, 0xFF2F78C4, 0xFFA8485A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFF08CC4), bottom = Color(0xFF8A2A9E), shine = Color(0xA6FFFFFF), rim = Color(0xFFF9C4E2),
        far = Color(0xFF5A1660), near = Color(0xFF2C0D30), pool = Color(0xFFD2489E), spill = Color(0xFFE6A8E0),
    ),
    pulse = PulseInk(from = Color(0xFFE48AC4), mid = listOf(Color(0xFFC05CC0)), deep = Color(0xFF7A2290), fill = Color(0xFFD673BC), core = Color.White),
    trace = Color(0xFFB23C96),
    tint = Color(0xFFD05CB0),
    night = Plum,
    mist = BerryDay,
    glass = Glass(milk = listOf(0.84f, 0.64f, 0.5f), shade = Color(0xFF6A2870)),
    shares = listOf(Color(0xFFC8347F), Color(0xFF7E4CD8), Color(0xFFC06A1E)),
)

private val BerryDarkSkin = Skin(
    action = listOf(Color(0xFFCC4494), Color(0xFF8C2F9E)),
    deep = Color(0xFFFFCEE8),
    ground = Color(0xFF4C1E50),
    cast = Color(0xFF07020A),
    well = Color(0x29000000),
    said = listOf(Color(0xFFA92E86), Color(0xFF7A2290)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFFD35AA8), Color(0xFFFFE2F3)),
    series = listOf(0xFFE060A0, 0xFF1F9E85, 0xFF9A74F4, 0xFFC4861F, 0xFF4A90E0, 0xFFD0686E).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFF9FD0), bottom = Color(0xFF7D2BB0), shine = Color(0x99FFF0FA), rim = Color(0xFFFFC8E6),
        far = Color(0xFF07020A), near = Color(0xFF16071C), pool = Color(0xFFFF5FB0), spill = Color(0xFFC46BE0), mid = listOf(Color(0xFFC0399A)),
    ),
    pulse = PulseInk(from = Color(0xFFB06BFF), mid = listOf(Color(0xFFE08AE0)), deep = Color(0xFFFFB3DA), fill = Color(0xFFB06BFF), core = Color(0xFF2A0F30)),
    trace = Color(0xFFE87CBC),
    tint = Color(0xFFE264B0),
    night = Plum,
    mist = BerryNight,
    glass = Glass(milk = emptyList(), shade = Color.Black, night = listOf(Color(0xFF4A1F4C), Color(0xFF260F2C), Color(0xFF371640))),
    shares = listOf(Color(0xFFFF8FC7), Color(0xFFC9A2FF), Color(0xFFFFC79A)),
)

internal val BerryLight = Palette(
    dark = false,
    bg = Color(0xFFFAEEF7),
    bgDeep = Color(0xFFF0DCEC),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0x8CFFFFFF),
    glass = Color(0xA6FFFFFF),
    stroke = Color(0x216A2870),
    strokeStrong = Color(0x4D6A2870),
    text = Plum,
    textDim = Color(0xFF5E4060),
    textFaint = Color(0xFF614363),
    primary = Color(0xFF861C70),
    accent = Color(0xFF4B3AA8),
    success = Color(0xFF0B6140),
    warning = Color(0xFF7D4600),
    danger = Color(0xFFA31A2E),
    info = Color(0xFF0E5798),
    violet = Color(0xFF5F38C4),
    glow = Color(0xFFD05CB0),
    raised = Color(0xFFFFFAFD),
    track = Color(0x216A2870),
    skin = BerryLightSkin,
)

internal val BerryDark = Palette(
    dark = true,
    bg = Color(0xFF16071C),
    bgDeep = Color(0xFF0E0412),
    surface = Color(0xFF381640),
    surfaceHigh = Color(0x1AFFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x1FFFDCF2),
    strokeStrong = Color(0x40FFDCF2),
    text = Color(0xFFFFF4FB),
    textDim = Color(0xFFE6CDE0),
    textFaint = Color(0xFFE0C6DA),
    primary = Color(0xFFFFCEE8),
    accent = Color(0xFFCFC6FF),
    success = Color(0xFF9FEBC8),
    warning = Color(0xFFFFD28A),
    danger = Color(0xFFFFB9BC),
    info = Color(0xFFB0DAFB),
    violet = Color(0xFFDCCBFF),
    glow = Color(0xFFE264B0),
    raised = Color(0xFF281030),
    track = Color(0x26FFDCF2),
    skin = BerryDarkSkin,
)

internal val BerryBlack = BerryDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF1C0A22),
)

private fun deep(card: Long) = BerryDark.on(card = Color(card), text = Color.White, dim = Color(0xFFFFEAF6), shade = Color(0xFF07020A), shadeAlpha = 0.55f)

/** الباقات داكنة في الوضعين: رزمة توتية على الزجاج */
private val BerryPacks = listOf(
    Rich(deep(0xFF862478), listOf(Color(0xFFA62C8A), Color(0xFF4C1670)), glow = Color(0x59FF86C4)),
    Rich(deep(0xFF72236E), listOf(Color(0xFF8A2A7C), Color(0xFF5A1C60))),
    Rich(deep(0xFF501A52), listOf(Color(0xFF64205F), Color(0xFF3D1346))),
    Rich(deep(0xFF3C1444), listOf(Color(0xFF4E1A54), Color(0xFF2E0F38))),
)

internal val BerryBoard = Board(
    hero = null, glass = true, trace = Trace.Rings,
    light = BerryPacks, dark = BerryPacks,
    blocks = listOf(Block.Chart, Block.Stopped, Block.Strip, Block.Actions, Block.Devices),
    pile = Pile.Deck,
)
