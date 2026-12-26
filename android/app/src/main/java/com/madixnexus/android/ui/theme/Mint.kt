package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// النعناعي: زجاج أبيض فوق حرير أخضر فاتح، وأخضر عميق لما يبرز
// ---------------------------------------------------------------------

private val Fern = Color(0xFF06302A)

private val MintDay = Mist(
    base = listOf(Color(0xFFD6F2E5), Color(0xFFC9EDDF), Color(0xFFDDF6EA)),
    silk = Silk(listOf(Color(0xFFF1FDF6), Color(0xFFCDF3DF), Color(0xFFB4E9D6), Color(0xFFD9F6E6), Color(0xFFF6FFF9)), seed = 8f, shine = 0.55f),
)

private val MintNight = Mist(
    base = listOf(Color(0xFF0B3529), Color(0xFF0A2F2A), Color(0xFF0C382B)),
    silk = Silk(listOf(Color(0xFF07241B), Color(0xFF0D4534), Color(0xFF0A3337), Color(0xFF145541), Color(0xFF05170F)), seed = 8f, shine = 0.03f),
)

private val MintLightSkin = Skin(
    action = listOf(Color(0xFF12805F), Color(0xFF07563F)),
    deep = Color(0xFF0A6D52),
    ground = Color(0xFFDFF4EA),
    cast = Color(0xFF08503E),
    well = Color(0x0D06302A),
    said = listOf(Color(0xFF0F7558), Color(0xFF07563F)),
    heat = listOf(Color(0x59FFFFFF), Color(0xFF35A57F), Color(0xFF05402F)),
    series = listOf(0xFF0F8262, 0xFFB97A10, 0xFF2676ED, 0xFFB0479A, 0xFF7946EB, 0xFFD8386E).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF3FC79C), bottom = Color(0xFF07614A), shine = Color(0xD9D2FFEB), rim = Color(0xFF8FE3C4),
        far = Color(0xFF08644B), near = Color(0xFF053B2D), pool = Color(0xFF1EC78F), spill = Color(0xFF7DE0BE),
    ),
    pulse = PulseInk(from = Color(0xFF7FD3B3), deep = Color(0xFF0A6D52), fill = Color(0xFF1EB585), core = Color.White),
    trace = Color(0xFF12805F),
    tint = Color(0xFF16976F),
    night = Fern,
    mist = MintDay,
    glass = Glass(milk = listOf(0.80f, 0.58f, 0.46f), shade = Color(0xFF0A5A46)),
    shares = listOf(0xFF0B5A43, 0xFF12805F, 0xFF35A57F, 0xFF68C3A2, 0xFF92D5BA, 0xFFB5E4CF).map { Color(it) },
)

private val MintDarkSkin = Skin(
    action = listOf(Color(0xFF178C69), Color(0xFF096048)),
    deep = Color(0xFFAFF0D6),
    ground = Color(0xFF164D3E),
    cast = Color(0xFF020E0A),
    well = Color(0x29000000),
    said = listOf(Color(0xFF117A5C), Color(0xFF096048)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFF2FA57F), Color(0xFFD3FBEA)),
    series = listOf(0xFF1FA57D, 0xFFC4861F, 0xFF4E8FF0, 0xFFE0567A, 0xFF9A6BFF, 0xFFC97B5A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF55D9AF), bottom = Color(0xFF0B7558), shine = Color(0x99D2FFEB), rim = Color(0xFFA8F0D5),
        far = Color(0xFF020E0A), near = Color(0xFF041D15), pool = Color(0xFF1EC78F), spill = Color(0xFF4FD6AA),
    ),
    pulse = PulseInk(from = Color(0xFF3FBF97), deep = Color(0xFFC6F8E4), fill = Color(0xFF2FBF93), core = Color(0xFF0B2E24)),
    trace = Color(0xFF4FD6AA),
    tint = Color(0xFF2FBF93),
    night = Fern,
    mist = MintNight,
    glass = Glass(milk = emptyList(), shade = Color.Black, night = listOf(Color(0xFF104739), Color(0xFF08271F), Color(0xFF0C352A))),
    shares = listOf(0xFFC6F8E4, 0xFF86E6C4, 0xFF4FCBA2, 0xFF2BA37E, 0xFF1F7D61, 0xFF286050).map { Color(it) },
)

internal val MintLight = Palette(
    dark = false,
    bg = Color(0xFFE4F7EE),
    bgDeep = Color(0xFFD5F0E3),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0x8CFFFFFF),
    glass = Color(0xA6FFFFFF),
    stroke = Color(0x240A6E52),
    strokeStrong = Color(0x4D0A6E52),
    text = Fern,
    textDim = Color(0xFF355A50),
    textFaint = Color(0xFF395E54),
    primary = Color(0xFF07614A),
    accent = Color(0xFF7A5200),
    success = Color(0xFF0B5C37),
    warning = Color(0xFF774200),
    danger = Color(0xFF9C1738),
    info = Color(0xFF0C5290),
    violet = Color(0xFF5C2BA6),
    glow = Color(0xFF1EC78F),
    raised = Color(0xFFF3FDF8),
    track = Color(0x260A6D52),
    skin = MintLightSkin,
)

internal val MintDark = Palette(
    dark = true,
    bg = Color(0xFF071F18),
    bgDeep = Color(0xFF041510),
    surface = Color(0xFF0D3C2F),
    surfaceHigh = Color(0x17FFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x1FD6FFEF),
    strokeStrong = Color(0x40D6FFEF),
    text = Color(0xFFF5FEFA),
    textDim = Color(0xFFC6E3D8),
    textFaint = Color(0xFFBEDDD1),
    primary = Color(0xFFBDF5DE),
    accent = Color(0xFFFFD28A),
    success = Color(0xFFA2EBC9),
    warning = Color(0xFFFFD28A),
    danger = Color(0xFFFFC0C6),
    info = Color(0xFFAEDDF9),
    violet = Color(0xFFDCC8FF),
    glow = Color(0xFF1EC78F),
    raised = Color(0xFF0B2E24),
    track = Color(0x26D6FFEF),
    skin = MintDarkSkin,
)

internal val MintBlack = MintDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF0A1F18),
)

private val OnForest = MintDark.on(
    card = Color(0xFF096048), text = Color.White, dim = Color(0xFFDDF7EC), shade = Color(0xFF08503E), shadeAlpha = 0.5f,
    pulse = PulseInk(from = Color(0xFF8FE3C4), deep = Color.White, fill = Color(0xFFD3FBEA), core = Color(0xFF096048)),
)
private val OnPine = MintDark.on(card = Color(0xFF096048), text = Color.White, dim = Color(0xFFDDF7EC), shade = Color(0xFF020E0A), shadeAlpha = 0.55f)
private val OnLeaf = MintLight.on(Color(0xFF76CFB0), Color(0xFF04271F), Color(0xFF083A2D), Color(0xFF08503E), 0.36f)
private val OnDew = MintLight.on(Color(0xFFEBF9F2), Fern, Color(0xFF355A50), Color(0xFF0A5A46), 0.28f)

internal val MintBoard = Board(
    hero = null, glass = true, lead = Lead.Center, trace = Trace.Shares,
    light = listOf(
        Rich(OnForest, listOf(Color(0xFF0F7A5C), Color(0xFF054736)), glow = Color(0xCC4FD6AA)),
        Rich(OnLeaf, listOf(Color(0xFF8FDCC0), Color(0xFF5DBF9D)), sheen = 0.2f),
        Rich(OnDew, listOf(Color(0xFFFAFFFC), Color(0xFFDDF3E9))),
        Rich(OnDew, listOf(Color(0xFFFAFFFC), Color(0xFFDDF3E9))),
    ),
    dark = listOf(
        Rich(OnPine, listOf(Color(0xFF0F7A5C), Color(0xFF05402F)), glow = Color(0xCC4FD6AA)),
        Rich(OnLeaf, listOf(Color(0xFF8FDCC0), Color(0xFF56B796)), sheen = 0.18f),
        Rich(OnPine, listOf(Color(0xFF17604B), Color(0xFF0B3529))),
        Rich(OnPine, listOf(Color(0xFF17604B), Color(0xFF0B3529))),
    ),
    blocks = listOf(Block.Actions, Block.Stopped, Block.Chart, Block.Strip, Block.Devices),
)
