package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// اللافندر: زجاج أبيض فوق حرير بنفسجي فاتح، ونيلي لما يبرز
// ---------------------------------------------------------------------

private val Indigo = Color(0xFF1F1A4A)

private val LavenderDay = Mist(
    base = listOf(Color(0xFFDCD3FE), Color(0xFFD5CCFE), Color(0xFFE6DAFC)),
    silk = Silk(listOf(Color(0xFFEFE9FF), Color(0xFFD9CCFF), Color(0xFFC4C6FF), Color(0xFFE7D6FB), Color(0xFFF7F0FF)), seed = 5f, shine = 0.5f),
)

private val LavenderNight = Mist(
    base = listOf(Color(0xFF231A55), Color(0xFF1E1D54), Color(0xFF231746)),
    silk = Silk(listOf(Color(0xFF1A1440), Color(0xFF2A1F66), Color(0xFF162660), Color(0xFF38215A), Color(0xFF100C28)), seed = 5f, shine = 0.03f),
)

private val LavenderLightSkin = Skin(
    action = listOf(Color(0xFF6A5AE8), Color(0xFF4031BE)),
    deep = Color(0xFF4636C8),
    ground = Color(0xFFE6E0FD),
    cast = Color(0xFF32279E),
    well = Color(0x0D1F1A4A),
    said = listOf(Color(0xFF6455E0), Color(0xFF4031BE)),
    heat = listOf(Color(0x59FFFFFF), Color(0xFF7565EE), Color(0xFF251A78)),
    series = listOf(0xFF6A55E8, 0xFF0B8A72, 0xFFB97A10, 0xFFB0479A, 0xFF2676ED, 0xFFD8386E).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF8A78FF), bottom = Color(0xFF3D2FC4), shine = Color(0x99D7CDFF), rim = Color(0xFFC6BBFF),
        far = Color(0xFF3C2DBE), near = Color(0xFF241A78), pool = Color(0xFF6A55FF), spill = Color(0xFFB4A6FF),
    ),
    pulse = PulseInk(from = Color(0xFFA99BFF), deep = Color(0xFF4636C8), fill = Color(0xFF6A55FF), core = Color.White),
    trace = Color(0xFF5546D6),
    tint = Color(0xFF6A55FF),
    night = Indigo,
    mist = LavenderDay,
    glass = Glass(milk = listOf(0.78f, 0.58f, 0.46f), shade = Color(0xFF4637AA)),
)

private val LavenderDarkSkin = Skin(
    action = listOf(Color(0xFF7565EE), Color(0xFF4738C4)),
    deep = Color(0xFFD6CEFF),
    ground = Color(0xFF3A3170),
    cast = Color(0xFF06041A),
    well = Color(0x29000000),
    said = listOf(Color(0xFF6455E0), Color(0xFF4334BE)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFF7463EC), Color(0xFFE6E0FF)),
    series = listOf(0xFF8F7DFF, 0xFF1F9E85, 0xFFC4861F, 0xFFE0567A, 0xFF4E8FF0, 0xFFC97B5A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF9C8CFF), bottom = Color(0xFF4B3BD6), shine = Color(0x99E4DCFF), rim = Color(0xFFCFC5FF),
        far = Color(0xFF06041A), near = Color(0xFF0C0930), pool = Color(0xFF7A66FF), spill = Color(0xFF8E7DF5),
    ),
    pulse = PulseInk(from = Color(0xFF8472F2), deep = Color(0xFFDCD5FF), fill = Color(0xFF8472FF), core = Color(0xFF1E1850)),
    trace = Color(0xFF9C8CFF),
    tint = Color(0xFF8472FF),
    night = Indigo,
    mist = LavenderNight,
    glass = Glass(milk = emptyList(), shade = Color.Black, night = listOf(Color(0xFF30276C), Color(0xFF1B1547), Color(0xFF241C56))),
)

internal val LavenderLight = Palette(
    dark = false,
    bg = Color(0xFFEBE5FD),
    bgDeep = Color(0xFFDFD7FA),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0x8CFFFFFF),
    glass = Color(0xA6FFFFFF),
    stroke = Color(0x215046BE),
    strokeStrong = Color(0x4D5046BE),
    text = Indigo,
    textDim = Color(0xFF4F4979),
    textFaint = Color(0xFF524C7C),
    primary = Color(0xFF4636C8),
    accent = Color(0xFF7A2592),
    success = Color(0xFF0B5C37),
    warning = Color(0xFF774200),
    danger = Color(0xFF9C1738),
    info = Color(0xFF0C5290),
    violet = Color(0xFF5C2BA6),
    glow = Color(0xFF6A55FF),
    raised = Color(0xFFF6F3FF),
    track = Color(0x265546D6),
    skin = LavenderLightSkin,
)

internal val LavenderDark = Palette(
    dark = true,
    bg = Color(0xFF110D2A),
    bgDeep = Color(0xFF0B081D),
    surface = Color(0xFF241C56),
    surfaceHigh = Color(0x1AFFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x1FE0DAFF),
    strokeStrong = Color(0x40E0DAFF),
    text = Color(0xFFF4F1FF),
    textDim = Color(0xFFD8D2F2),
    textFaint = Color(0xFFD0C9EE),
    primary = Color(0xFFDDD6FF),
    accent = Color(0xFFE9CCFF),
    success = Color(0xFF9BE5C2),
    warning = Color(0xFFFFD28A),
    danger = Color(0xFFFFC0C6),
    info = Color(0xFFAEDDF9),
    violet = Color(0xFFD9C2FF),
    glow = Color(0xFF7A66FF),
    raised = Color(0xFF1E1850),
    track = Color(0x26E0DAFF),
    skin = LavenderDarkSkin,
)

internal val LavenderBlack = LavenderDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF14102F),
)

private val OnIndigo = LavenderDark.on(
    card = Color(0xFF3D2FA8), text = Color.White, dim = Color(0xFFE9E4FF), shade = Color(0xFF2A1F86), shadeAlpha = 0.5f,
    pulse = PulseInk(from = Color(0xFFB7AAFF), deep = Color.White, fill = Color(0xFFDDD6FF), core = Color(0xFF3D2FA8)),
)
private val OnMidnight = LavenderDark.on(card = Color(0xFF3D2FA8), text = Color.White, dim = Color(0xFFE9E4FF), shade = Color(0xFF06041A), shadeAlpha = 0.55f)
private val OnLilac = LavenderLight.on(Color(0xFFC3B8FF), Indigo, Color(0xFF332C66), Color(0xFF4637AA), 0.34f)
private val OnPearl = LavenderLight.on(Color(0xFFEFEBFF), Indigo, Color(0xFF4F4979), Color(0xFF4637AA), 0.30f)

internal val LavenderBoard = Board(
    hero = null, glass = true,
    light = listOf(
        Rich(OnIndigo, listOf(Color(0xFF5B4BD8), Color(0xFF2E2290)), glow = Color(0xFF9C8CFF)),
        Rich(OnIndigo, listOf(Color(0xFF7A48C8), Color(0xFF45208A)), glow = Color(0xFFB98CF0)),
        Rich(OnLilac, listOf(Color(0xFFD6CEFF), Color(0xFFAC9EF4)), sheen = 0.3f),
        Rich(OnPearl, listOf(Color(0xFFFBFAFF), Color(0xFFE2DBFF))),
    ),
    dark = listOf(
        Rich(OnMidnight, listOf(Color(0xFF5546CE), Color(0xFF2A1F84)), glow = Color(0xFF8F7DFF)),
        Rich(OnMidnight, listOf(Color(0xFF6E40B8), Color(0xFF3D1C7C)), glow = Color(0xFFA87CE6)),
        Rich(OnMidnight, listOf(Color(0xFF2F4A9E), Color(0xFF192A66)), glow = Color(0xFF6C8CE8)),
        Rich(OnLilac, listOf(Color(0xFFCDC4FF), Color(0xFFA698F0)), sheen = 0.26f),
    ),
    blocks = listOf(Block.Stock, Block.Stopped, Block.Devices),
    pile = Pile.Rings,
)
