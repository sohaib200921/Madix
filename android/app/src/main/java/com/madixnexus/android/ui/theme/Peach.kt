package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// الخوخي: زجاج دافئ فوق حرير خوخي، وبرتقالي محروق لما يبرز، وحصص الأجهزة حلقة حول العدد
// ---------------------------------------------------------------------

private val Cocoa = Color(0xFF32140A)

private val PeachDay = Mist(
    base = listOf(Color(0xFFFFEBDD), Color(0xFFFFDDC8), Color(0xFFFFF1E7)),
    silk = Silk(listOf(Color(0xFFFFF6EE), Color(0xFFFFDFC8), Color(0xFFFFC9AD), Color(0xFFFFE2CF), Color(0xFFFFF9F3)), seed = 7f, shine = 0.5f),
)

private val PeachNight = Mist(
    base = listOf(Color(0xFF331A0E), Color(0xFF241108), Color(0xFF1E0F08)),
    silk = Silk(listOf(Color(0xFF1B0D07), Color(0xFF43210F), Color(0xFF5C2C14), Color(0xFF3B1C10), Color(0xFF150904)), seed = 7f, shine = 0.03f),
)

private val PeachLightSkin = Skin(
    action = listOf(Color(0xFFC74A1C), Color(0xFFA23410)),
    deep = Color(0xFFA5360F),
    ground = Color(0xFFFFE9DC),
    cast = Color(0xFF8F2F0E),
    well = Color(0x0D32140A),
    said = listOf(Color(0xFFC24719), Color(0xFFA23410)),
    heat = listOf(Color(0x59FFFFFF), Color(0xFFEE8A55), Color(0xFF7E2408)),
    series = listOf(0xFFD9602C, 0xFF8A5BD0, 0xFF1E8A72, 0xFFB8720E, 0xFF1F78BE, 0xFFD6456F).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFF9259), bottom = Color(0xFFC03F14), shine = Color(0xA6FFFFFF), rim = Color(0xFFFFC9A8),
        far = Color(0xFF8F2F0E), near = Color(0xFF32140A), pool = Color(0xFFF07A3E), spill = Color(0xFFFFC09A),
    ),
    pulse = PulseInk(from = Color(0xFFF5955F), deep = Color(0xFFB03A12), fill = Color(0xFFF27D45), core = Color.White),
    trace = Color(0xFFDB6129),
    tint = Color(0xFFEE7B42),
    night = Cocoa,
    mist = PeachDay,
    glass = Glass(milk = listOf(0.86f, 0.66f, 0.52f), shade = Color(0xFFA04B23)),
    shares = listOf(Color(0xFFB93C14), Color(0xFFDD5A26), Color(0xFFF07A41), Color(0xFFF59A66), Color(0xFFF9B78B), Color(0xFFFBCBA8)),
)

private val PeachDarkSkin = Skin(
    action = listOf(Color(0xFFCC5222), Color(0xFFA23410)),
    deep = Color(0xFFFFD0B5),
    ground = Color(0xFF4A2816),
    cast = Color(0xFF0E0502),
    well = Color(0x29000000),
    said = listOf(Color(0xFFC24719), Color(0xFFA23410)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFFE9733A), Color(0xFFFFE9DC)),
    series = listOf(0xFFE8703A, 0xFF9A78EE, 0xFF2FA78C, 0xFFC4861F, 0xFF4A96DC, 0xFFE0607E).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFFA06B), bottom = Color(0xFFC84A1C), shine = Color(0x99FFFFFF), rim = Color(0xFFFFD3B8),
        far = Color(0xFF0E0502), near = Color(0xFF1B0D07), pool = Color(0xFFF07A3E), spill = Color(0xFFE0662E),
    ),
    pulse = PulseInk(from = Color(0xFFF08A55), deep = Color(0xFFFFD9C2), fill = Color(0xFFF07A3E), core = Color(0xFF331A0E)),
    trace = Color(0xFFF58A52),
    tint = Color(0xFFF07A3E),
    night = Cocoa,
    mist = PeachNight,
    glass = Glass(milk = emptyList(), shade = Color.Black, night = listOf(Color(0xFF4C2A18), Color(0xFF2B170D), Color(0xFF3C2013))),
    shares = listOf(Color(0xFFFFC9A6), Color(0xFFFF9A63), Color(0xFFF07A3E), Color(0xFFCF5C28), Color(0xFFA9481D), Color(0xFF8A3A18)),
)

internal val PeachLight = Palette(
    dark = false,
    bg = Color(0xFFFFEEE2),
    bgDeep = Color(0xFFFFE0CE),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0x8CFFFFFF),
    glass = Color(0xA6FFFFFF),
    stroke = Color(0x219A4B23),
    strokeStrong = Color(0x4D9A4B23),
    text = Cocoa,
    textDim = Color(0xFF694132),
    textFaint = Color(0xFF6C4536),
    primary = Color(0xFF9C310D),
    accent = Color(0xFF7A4E00),
    success = Color(0xFF0B6140),
    warning = Color(0xFF7D4600),
    danger = Color(0xFFA3163A),
    info = Color(0xFF0E5798),
    violet = Color(0xFF6A2FB8),
    glow = Color(0xFFF07A3E),
    raised = Color(0xFFFFFAF6),
    track = Color(0x219A4B23),
    skin = PeachLightSkin,
)

internal val PeachDark = Palette(
    dark = true,
    bg = Color(0xFF1B0D07),
    bgDeep = Color(0xFF120804),
    surface = Color(0xFF3A2116),
    surfaceHigh = Color(0x1AFFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x1FFFE6DA),
    strokeStrong = Color(0x40FFE6DA),
    text = Color(0xFFFFF5F0),
    textDim = Color(0xFFE6CFC4),
    textFaint = Color(0xFFE0C7BB),
    primary = Color(0xFFFFDCC9),
    accent = Color(0xFFF6D28C),
    success = Color(0xFF9FEBC8),
    warning = Color(0xFFFFD98A),
    danger = Color(0xFFFFB5C2),
    info = Color(0xFFB0DAFB),
    violet = Color(0xFFE2CCFF),
    glow = Color(0xFFF07A3E),
    raised = Color(0xFF2B1810),
    track = Color(0x26FFE6DA),
    skin = PeachDarkSkin,
)

internal val PeachBlack = PeachDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF1D100A),
)

private val OnEmber = PeachDark.on(card = Color(0xFFB63C13), text = Color.White, dim = Color(0xFFFFF8F4), shade = Color(0xFF8F2F0E), shadeAlpha = 0.46f)
private val OnApricot = PeachLight.on(Color(0xFFF08A55), Color(0xFF260D05), Color(0xFF331309), Color(0xFF8F2F0E), 0.36f)
private val OnCream = PeachLight.on(Color(0xFFFBC4A2), Cocoa, Color(0xFF55301F), Color(0xFF8F2F0E), 0.30f)

private val PeachPacks = listOf(
    Rich(OnEmber, listOf(Color(0xFFC2451A), Color(0xFFA2330F))),
    Rich(OnApricot, listOf(Color(0xFFF58A52), Color(0xFFE26834))),
    Rich(OnCream, listOf(Color(0xFFFBB084), Color(0xFFF08F5C))),
    Rich(OnCream, listOf(Color(0xFFFDD0B2), Color(0xFFF8B48C))),
)

internal val PeachBoard = Board(
    hero = null, glass = true, lead = Lead.Center, trace = Trace.Ring,
    light = PeachPacks, dark = PeachPacks,
    blocks = listOf(Block.Actions, Block.Stopped, Block.Strip, Block.Chart, Block.Devices),
    pile = Pile.Levels,
)
