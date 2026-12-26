package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// الجليدي العادي: بطاقات بيضاء فوق أزرق فاتح، بلا زجاج
// ---------------------------------------------------------------------

private val Deep = Color(0xFF0C2142)

private val FrostDay = Mist(
    base = listOf(Color(0xFFEAF2FC), Color(0xFFE1ECFA), Color(0xFFEDF5FD)),
    glows = listOf(
        Glow(0.92f, 0.08f, 0.60f, 0.30f, Color(0xFFA9CFFB)), Glow(0.04f, 0.34f, 0.60f, 0.30f, Color(0xE6BCD9FB)), Glow(0.96f, 0.66f, 0.70f, 0.34f, Color(0xD9BFE3F7)),
    ),
)

private val FrostNight = Mist(
    base = listOf(Color(0xFF0B1B36), Color(0xFF091529), Color(0xFF0A1830)),
    glows = listOf(
        Glow(0.92f, 0.06f, 0.66f, 0.30f, Color(0x7A1F4F94)), Glow(0.02f, 0.38f, 0.60f, 0.28f, Color(0x5C1C467E)), Glow(0.98f, 0.72f, 0.66f, 0.30f, Color(0x521A586E)),
    ),
)

private val FrostLightSkin = Skin(
    action = listOf(Color(0xFF2E7BE0), Color(0xFF1450B0)),
    deep = Color(0xFF1759B8),
    ground = Color(0xFFE3EEFB),
    cast = Color(0xFF18468C),
    well = Color(0x0A0C2142),
    said = listOf(Color(0xFF2268CC), Color(0xFF1450B0)),
    heat = listOf(Color(0x1F1D66CF), Color(0xFF4A90EE), Color(0xFF0C3478)),
    series = listOf(0xFF1D66CF, 0xFF0B8A72, 0xFFB97A10, 0xFFB0479A, 0xFF7946EB, 0xFFD8386E).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF5AA2FB), bottom = Color(0xFF1A58C4), shine = Color(0x99E4F0FF), rim = Color(0xFFB4D5FF),
        far = Color(0xFF18468C), near = Color(0xFF0C2F66), pool = Color(0xFF4A90EE), spill = Color(0xFFA9CFFB),
    ),
    pulse = PulseInk(from = Color(0xFF7DB4F6), deep = Color(0xFF1D5FC4), fill = Color(0xFF4A90EE), core = Color.White),
    solid = Solid(
        card = Color(0xDEFFFFFF), fade = Color(0x94FFFFFF), inner = Color(0xFFF1F7FE), lit = Color(0xFFDCE9FA), thumb = Color.White, bar = Color(0xFFF8FBFF), line = Color.Transparent,
        shade = Color(0xFF18468C), shadeAlpha = 0.30f, cover = 0.34f, dusk = Color(0x26143C78),
    ),
    trace = Color(0xFF2F78DC),
    tint = Color(0xFF3F86E8),
    night = Deep,
    mist = FrostDay,
)

private val FrostDarkSkin = Skin(
    action = listOf(Color(0xFF3377D4), Color(0xFF1A57B6)),
    deep = Color(0xFFC4DDFF),
    ground = Color(0xFF26426E),
    cast = Color(0xFF020814),
    well = Color(0x29000000),
    said = listOf(Color(0xFF2268CC), Color(0xFF1852AE)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFF4A8AE2), Color(0xFFDCEBFF)),
    series = listOf(0xFF4E8FF0, 0xFF1F9E85, 0xFFC4861F, 0xFFC06AAE, 0xFF9A6BFF, 0xFFE0567A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF6FB0FF), bottom = Color(0xFF2264D0), shine = Color(0x99E4F0FF), rim = Color(0xFFC4DDFF),
        far = Color(0xFF020814), near = Color(0xFF051228), pool = Color(0xFF4A90EE), spill = Color(0xFF6FB0FF),
    ),
    pulse = PulseInk(from = Color(0xFF5C9CEE), deep = Color(0xFFD6E8FF), fill = Color(0xFF4A90EE), core = Color(0xFF112A50)),
    solid = Solid(
        card = Color(0x1AA8CCFF), fade = Color(0x0F7FAEEE), inner = Color(0x0FCCE2FF), lit = Color(0x1ECCE2FF), thumb = Color(0xFF365A8E), bar = Color(0xFF16294A), line = Color(0x26CCE2FF),
        shade = Color(0xFF020814), shadeAlpha = 0.6f, cover = 0.34f, dusk = Color(0x66030A18),
    ),
    trace = Color(0xFF6CA8F4),
    tint = Color(0xFF5A9AF0),
    night = Deep,
    mist = FrostNight,
)

internal val FrostLight = Palette(
    dark = false,
    bg = Color(0xFFE6EFF9),
    bgDeep = Color(0xFFD6E5F6),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFF1F7FE),
    glass = Color(0xFFFFFFFF),
    stroke = Color(0x243C6EB4),
    strokeStrong = Color(0x4D3C6EB4),
    text = Deep,
    textDim = Color(0xFF405574),
    textFaint = Color(0xFF445978),
    primary = Color(0xFF1550A8),
    accent = Color(0xFF075F7A),
    success = Color(0xFF0A623C),
    warning = Color(0xFF7D4600),
    danger = Color(0xFFA31A2E),
    info = Color(0xFF0F55A8),
    violet = Color(0xFF5E30B4),
    glow = Color(0xFF4A90EE),
    raised = Color(0xFFF8FBFF),
    track = Color(0x1F1D66CF),
    skin = FrostLightSkin,
)

internal val FrostDark = Palette(
    dark = true,
    bg = Color(0xFF0B1A33),
    bgDeep = Color(0xFF071224),
    surface = Color(0xFF1B3358),
    surfaceHigh = Color(0x1AFFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x1FD6E8FF),
    strokeStrong = Color(0x40D6E8FF),
    text = Color(0xFFF4F9FF),
    textDim = Color(0xFFCCDBF0),
    textFaint = Color(0xFFC4D5EC),
    primary = Color(0xFFC4DDFF),
    accent = Color(0xFFB0ECF9),
    success = Color(0xFFB2F2D8),
    warning = Color(0xFFFFD28A),
    danger = Color(0xFFFFBCC4),
    info = Color(0xFFB8DDFF),
    violet = Color(0xFFD9CAFF),
    glow = Color(0xFF4A90EE),
    raised = Color(0xFF16294A),
    track = Color(0x26D6E8FF),
    skin = FrostDarkSkin,
)

internal val FrostBlack = FrostDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF0E1C34),
)

private val OnIce = FrostLight.on(Color(0xFFB4D2F8), Deep, Color(0xFF22395E), Color(0xFF18468C), 0.42f)
private val OnSnow = FrostLight.on(Color(0xFFF4F9FF), Deep, Color(0xFF405574), Color(0xFF18468C), 0.26f)
private val OnSea = FrostDark.on(card = Color(0xFF1F55A8), text = Color.White, dim = Color(0xFFDDEAFF), shade = Color(0xFF020814), shadeAlpha = 0.55f)
private val OnNavy = FrostDark.on(card = Color(0xFF26426E), text = Color.White, dim = Color(0xFFD2E1F6), shade = Color(0xFF020814), shadeAlpha = 0.55f)

private val Snow = Rich(OnSnow, listOf(Color(0xFFFFFFFF), Color(0xFFEAF3FE)))
private val Navy = Rich(OnNavy, listOf(Color(0xFF2C4C7E), Color(0xFF1A3056)))

internal val FrostBoard = Board(
    hero = null, glass = true, tabs = true, round = true,
    light = listOf(Rich(OnIce, listOf(Color(0xFFE3F0FF), Color(0xFF9CC6F7)), sheen = 0.36f), Snow, Snow, Snow),
    dark = listOf(Rich(OnSea, listOf(Color(0xFF2559A6), Color(0xFF143A7A)), sheen = 0.08f), Navy, Navy, Navy),
    blocks = listOf(Block.Actions, Block.Stopped, Block.Tiles, Block.Devices),
    pile = Pile.Slide,
)
