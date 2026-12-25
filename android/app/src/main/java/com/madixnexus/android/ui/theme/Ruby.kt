package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// الياقوتي: رأس ياقوتي يملأ أعلى الشاشة، وبطاقات بيضاء على وردي خفيف، وذهب وردي لما يلمع
// ---------------------------------------------------------------------

private val Wine = Color(0xFF500C20)

private val RubyLightSkin = Skin(
    action = listOf(Color(0xFFA82343), Color(0xFF6E1029)),
    deep = Color(0xFF8C1836),
    ground = Color(0xFFFBE4E3),
    cast = Color(0xFF6E0F29),
    well = Color(0x0A2A0B14),
    said = listOf(Color(0xFFA82343), Color(0xFF6E1029)),
    heat = listOf(Color(0x1F8C1836), Color(0xFFC93A5C), Color(0xFF450518)),
    series = listOf(0xFFB02A4E, 0xFFC98A12, 0xFF2676ED, 0xFF0B8A72, 0xFF7946EB, 0xFFE06A4A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFCF3F63), bottom = Color(0xFF6E0F29), shine = Color(0x99FFD5DC), rim = Color(0xFFF0A9B5),
        far = Color(0xFF6E0F29), near = Color(0xFF2A0B14), pool = Color(0xFFC93A5C), spill = Color(0xFFF2A9B6),
    ),
    pulse = PulseInk(from = Color(0xFFD9647F), deep = Color(0xFF8C1836), fill = Color(0xFFC93A5C), core = Color.White),
    solid = Solid(
        card = Color.White, inner = Color(0xFFFBF2F1), lit = Color(0xFFFBE8E7), thumb = Color.White, bar = Color.White, line = Color.Transparent,
        shade = Wine, shadeAlpha = 0.34f, cover = 0.34f, dusk = Color(0x29500C20),
    ),
    trace = Color(0xFFB02A4E),
    tint = Color(0xFFE04E46),
    night = Color(0xFF2A0B14),
)

private val RubyDarkSkin = Skin(
    action = listOf(Color(0xFFB0284A), Color(0xFF74122C)),
    deep = Color(0xFFF4CDBE),
    ground = Color(0xFF55232F),
    cast = Color(0xFF0E0204),
    well = Color(0x29000000),
    said = listOf(Color(0xFFB0284A), Color(0xFF74122C)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFFC0375A), Color(0xFFFFE3DA)),
    series = listOf(0xFFE0567A, 0xFFC4861F, 0xFF4E8FF0, 0xFF1F9E85, 0xFF9A6BFF, 0xFFC97B5A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFD24468), bottom = Color(0xFF7A1230), shine = Color(0x80FFD5DC), rim = Color(0xFFF0A9B5),
        far = Color(0xFF0A0103), near = Color(0xFF1A0409), pool = Color(0xFFB12C4E), spill = Color(0xFFD4597A),
    ),
    pulse = PulseInk(from = Color(0xFFD98A7E), deep = Color(0xFFFFE3DA), fill = Color(0xFFC0375A), core = Color(0xFF260E16)),
    solid = Solid(
        card = Color(0xFF270F17), inner = Color(0xFF361821), lit = Color(0xFF46222D), thumb = Color(0xFF5E2D3B), bar = Color(0xFF2C121B), line = Color(0x1AFFDCDC),
        shade = Color.Black, shadeAlpha = 0.55f, cover = 0.34f, dusk = Color(0x66080103), warm = true,
    ),
    trace = Color(0xFFD9647F),
    tint = Color(0xFFB0627A),
    night = Color(0xFF2A0B14),
)

internal val RubyLight = Palette(
    dark = false,
    bg = Color(0xFFFAF5F4),
    bgDeep = Color(0xFFF3E9E8),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFFBF2F1),
    glass = Color(0xFFFFFFFF),
    stroke = Color(0x1F5A0C22),
    strokeStrong = Color(0x405A0C22),
    text = Color(0xFF2A0B14),
    textDim = Color(0xFF6E545B),
    textFaint = Color(0xFF75585F),
    primary = Color(0xFF8C1836),
    accent = Color(0xFF9B4A2E),
    success = Color(0xFF0F7044),
    warning = Color(0xFF8A5000),
    danger = Color(0xFFBE1A16),
    info = Color(0xFF115E9E),
    violet = Color(0xFF6339B8),
    glow = Color(0xFFC93A5C),
    raised = Color(0xFFFFFFFF),
    track = Color(0x268C1836),
    skin = RubyLightSkin,
)

internal val RubyDark = Palette(
    dark = true,
    bg = Color(0xFF16060B),
    bgDeep = Color(0xFF0E0306),
    surface = Color(0xFF2E121B),
    surfaceHigh = Color(0xFF361821),
    glass = Color(0xFF361821),
    stroke = Color(0x1FFFDCDC),
    strokeStrong = Color(0x3DFFDCDC),
    text = Color(0xFFFBF0EF),
    textDim = Color(0xFFDCC3C6),
    textFaint = Color(0xFFC4A6AB),
    primary = Color(0xFFF3C6B6),
    accent = Color(0xFFF0B48E),
    success = Color(0xFF6ADFA8),
    warning = Color(0xFFFFC86B),
    danger = Color(0xFFFF958F),
    info = Color(0xFF97CBFF),
    violet = Color(0xFFCDBFFF),
    glow = Color(0xFFB12C4E),
    raised = Color(0xFF2D131C),
    track = Color(0x24FFDCDC),
    skin = RubyDarkSkin,
)

internal val RubyBlack = RubyDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF241016),
)

/** ما فوق الياقوت: أبيض، وخط الرسم ذهب وردي، وكرة الاسم كذلك */
private val OnRuby = RubyDark.on(
    card = Color(0xFF6A1029), text = Color.White, dim = Color(0xFFFBE3E4), shade = Wine, shadeAlpha = 0.6f,
    pulse = PulseInk(from = Color(0xFFE59C8C), deep = Color(0xFFFFE9DE), fill = Color(0xFFFFD9CC), core = Color(0xFF6D1029)),
    action = listOf(Color(0xFFFBE3DA), Color(0xFFDCA595)),
)
private val OnNight = RubyDark.on(card = Color(0xFF6A1029), text = Color.White, dim = Color(0xFFFBE3E4), shade = Color.Black, shadeAlpha = 0.5f)
private val OnRose = RubyLight.on(Color(0xFFD69A8E), Color(0xFF2A0B14), Color(0xFF3B121D), Wine, 0.36f)
private val OnBlush = RubyLight.on(Color(0xFFF3D3C8), Color(0xFF3A0D1A), Color(0xFF5A2A33), Wine, 0.36f)

internal val RubyBoard = Board(
    hero = Rich(OnRuby, listOf(Color(0xFF8E1735), Color(0xFF430518)), glow = Color(0xFFD3405F), spill = Color(0xFFA01D50), grain = 0.16f),
    light = listOf(
        Rich(OnRuby, listOf(Color(0xFF45101F), Color(0xFF170308)), sheen = 0.20f),
        Rich(OnRuby, listOf(Color(0xFFA52444), Color(0xFF640C24)), sheen = 0.15f),
        Rich(OnRose, listOf(Color(0xFFE2A599), Color(0xFFBE8077)), sheen = 0.40f),
        Rich(OnBlush, listOf(Color(0xFFF7DFD6), Color(0xFFDFAE9F)), sheen = 0.50f),
    ),
    dark = listOf(
        Rich(OnNight, listOf(Color(0xFF5E1C30), Color(0xFF2E0B16)), sheen = 0.16f),
        Rich(OnNight, listOf(Color(0xFFA52444), Color(0xFF640C24)), sheen = 0.15f),
        Rich(OnNight, listOf(Color(0xFF824540), Color(0xFF5A2C2B)), sheen = 0.15f),
        Rich(OnRose, listOf(Color(0xFFE2B3A6), Color(0xFFBE8577)), sheen = 0.36f),
    ),
    flood = true,
    blocks = listOf(Block.Strip, Block.Stopped, Block.Slides),
    pile = Pile.Wallet,
)
