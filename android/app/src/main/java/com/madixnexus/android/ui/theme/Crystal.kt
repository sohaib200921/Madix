package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// الكريستالي: زجاج أبيض فوق حرير بلمعة ألوان خفيفة، ونيلي إلى وردي لما يبرز
// ---------------------------------------------------------------------

private val Ink = Color(0xFF16183A)

private val CrystalDay = Mist(
    base = listOf(Color(0xFFEBE7FA), Color(0xFFE3EAFB), Color(0xFFF4EAF3)),
    silk = Silk(
        listOf(Color(0xFFFDF3F8), Color(0xFFE3E6FF), Color(0xFFCFEEFB), Color(0xFFFBE3EE), Color(0xFFFFF1E2), Color(0xFFE9E2FF), Color(0xFFF6FBFF)),
        seed = 11f, shine = 0.6f,
    ),
)

private val CrystalNight = Mist(
    base = listOf(Color(0xFF1B1A45), Color(0xFF171F48), Color(0xFF231A44)),
    silk = Silk(
        listOf(Color(0xFF121030), Color(0xFF23205A), Color(0xFF123452), Color(0xFF381F50), Color(0xFF3A2540), Color(0xFF271F60), Color(0xFF0D0E24)),
        seed = 11f, shine = 0.03f,
    ),
)

private val CrystalLightSkin = Skin(
    action = listOf(Color(0xFF4F63E6), Color(0xFF7C3FCB)),
    deep = Color(0xFF4A3FC6),
    ground = Color(0xFFEFECFB),
    cast = Color(0xFF4B3BB0),
    well = Color(0x0D16183A),
    said = listOf(Color(0xFF4F5FDC), Color(0xFF7440C8)),
    heat = listOf(Color(0x59FFFFFF), Color(0xFF7C74F0), Color(0xFF2B1F7E)),
    series = listOf(0xFF5A55E0, 0xFF12876A, 0xFF8A4FD8, 0xFFD6458F, 0xFFB8720E, 0xFF1784B8).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF5B80FF), bottom = Color(0xFFC048A8), shine = Color(0xA6FFFFFF), rim = Color(0xFFEBB4E2),
        far = Color(0xFF4B3BB0), near = Color(0xFF2A1E70), pool = Color(0xFFA26BFF), spill = Color(0xFFEFA6DC),
    ),
    pulse = PulseInk(
        from = Color(0xFF2FA4DC), mid = listOf(Color(0xFF5B72FF), Color(0xFF8A4FE0)), deep = Color(0xFFD03A88),
        fill = Color(0xFF9A72FF), core = Color.White,
    ),
    trace = Color(0xFF6A60E4),
    tint = Color(0xFF6E5CF0),
    night = Ink,
    mist = CrystalDay,
    glass = Glass(milk = listOf(0.84f, 0.64f, 0.50f), shade = Color(0xFF504B96)),
)

private val CrystalDarkSkin = Skin(
    action = listOf(Color(0xFF5667E6), Color(0xFF7F41CC)),
    deep = Color(0xFFD5D0FF),
    ground = Color(0xFF332F68),
    cast = Color(0xFF05041A),
    well = Color(0x29000000),
    said = listOf(Color(0xFF4F5FDC), Color(0xFF7440C8)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFF7C74F0), Color(0xFFE9E4FF)),
    series = listOf(0xFF7F7BFF, 0xFF1F9E85, 0xFFB07AF0, 0xFFE0568F, 0xFFC4861F, 0xFF2E9FD6).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF7392FF), bottom = Color(0xFFCB55B4), shine = Color(0x99FFFFFF), rim = Color(0xFFF0C2EA),
        far = Color(0xFF05041A), near = Color(0xFF0B0930), pool = Color(0xFFA26BFF), spill = Color(0xFFD884D0),
    ),
    pulse = PulseInk(
        from = Color(0xFF5CC8F2), mid = listOf(Color(0xFF8C9BFF), Color(0xFFB48CFF)), deep = Color(0xFFFF9BD0),
        fill = Color(0xFF8C7BFF), core = Color(0xFF1B1848),
    ),
    trace = Color(0xFF9C96FF),
    tint = Color(0xFF8A7DFF),
    night = Ink,
    mist = CrystalNight,
    glass = Glass(milk = emptyList(), shade = Color.Black, night = listOf(Color(0xFF2C2966), Color(0xFF191740), Color(0xFF241D54))),
)

internal val CrystalLight = Palette(
    dark = false,
    bg = Color(0xFFF1EEFB),
    bgDeep = Color(0xFFE6E4F7),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0x8CFFFFFF),
    glass = Color(0xA6FFFFFF),
    stroke = Color(0x21464696),
    strokeStrong = Color(0x4D464696),
    text = Ink,
    textDim = Color(0xFF4B4E72),
    textFaint = Color(0xFF4E5176),
    primary = Color(0xFF4A3FC6),
    accent = Color(0xFF7A5200),
    success = Color(0xFF0B6140),
    warning = Color(0xFF7D4600),
    danger = Color(0xFFA31A3D),
    info = Color(0xFF0E5798),
    violet = Color(0xFF6A2FB8),
    glow = Color(0xFFA26BFF),
    raised = Color(0xFFFBF9FF),
    track = Color(0x21504BAA),
    skin = CrystalLightSkin,
)

internal val CrystalDark = Palette(
    dark = true,
    bg = Color(0xFF14132F),
    bgDeep = Color(0xFF0D0C22),
    surface = Color(0xFF2A2756),
    surfaceHigh = Color(0x1AFFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x1FE6E4FF),
    strokeStrong = Color(0x40E6E4FF),
    text = Color(0xFFF5F4FF),
    textDim = Color(0xFFCFCEEA),
    textFaint = Color(0xFFC8C7E5),
    primary = Color(0xFFDAD6FF),
    accent = Color(0xFFFFD28A),
    success = Color(0xFF9FEBC8),
    warning = Color(0xFFFFD28A),
    danger = Color(0xFFFFC0CC),
    info = Color(0xFFB0DAFB),
    violet = Color(0xFFE2CCFF),
    glow = Color(0xFFA26BFF),
    raised = Color(0xFF1F1D44),
    track = Color(0x26E6E4FF),
    skin = CrystalDarkSkin,
)

internal val CrystalBlack = CrystalDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF16152E),
)

private val OnPrism = CrystalDark.on(card = Color(0xFF5548C4), text = Color.White, dim = Color(0xFFF3EFFF), shade = Color(0xFF4B3BB0), shadeAlpha = 0.46f)
private val OnNight = CrystalDark.on(card = Color(0xFF35306E), text = Color.White, dim = Color(0xFFDEDCF6), shade = Color(0xFF05041A), shadeAlpha = 0.55f)
private val OnFrost = CrystalLight.on(Color(0xFFF7F5FF), Ink, Color(0xFF4B4E72), Color(0xFF504B96), 0.26f)

private val Prism = Silk(
    listOf(Color(0xFF4A5CD0), Color(0xFF6C50CE), Color(0xFF9C4390), Color(0xFF9C4C46), Color(0xFF4F57C0), Color(0xFF2E76AC)),
    seed = 6f, shine = 0.06f, zoom = 1f,
)

internal val CrystalBoard = Board(
    hero = null, glass = true, lead = Lead.Center, tabs = true, round = true,
    light = listOf(
        Rich(OnPrism, listOf(Color(0xFF4A5CD0), Color(0xFF6C50CE)), silk = Prism),
        Rich(OnFrost, listOf(Color(0xFFFFFFFF), Color(0xFFEFECFC))),
        Rich(OnFrost, listOf(Color(0xFFFFFFFF), Color(0xFFEFECFC))),
        Rich(OnFrost, listOf(Color(0xFFFFFFFF), Color(0xFFEFECFC))),
    ),
    dark = listOf(
        Rich(OnPrism, listOf(Color(0xFF4A5CD0), Color(0xFF6C50CE)), silk = Prism),
        Rich(OnNight, listOf(Color(0xFF3C387C), Color(0xFF242050))),
        Rich(OnNight, listOf(Color(0xFF3C387C), Color(0xFF242050))),
        Rich(OnNight, listOf(Color(0xFF3C387C), Color(0xFF242050))),
    ),
    blocks = listOf(Block.Actions, Block.Strip, Block.Stopped, Block.Devices),
    pile = Pile.First,
)
