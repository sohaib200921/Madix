package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// العاجي: ورق عاجي وبني غامق وبرونزي، والأرقام على الصفحة نفسها بين خطوط رفيعة
// ---------------------------------------------------------------------

private val Espresso = Color(0xFF2A1C12)
private val Cream = Color(0xFFF8E8CD)

private val IvoryLightSkin = Skin(
    action = listOf(Color(0xFF5E4130), Color(0xFF2A1A0F)),
    deep = Color(0xFF6E421B),
    ground = Color(0xFFEBE0CD),
    cast = Color(0xFF3A2413),
    well = Color(0x0D46321A),
    said = listOf(Color(0xFF6B4A33), Color(0xFF3A2617)),
    heat = listOf(Color(0x1F8B5A2B), Color(0xFFC99E6B), Color(0xFF4A2A10)),
    series = listOf(0xFF9A5B1E, 0xFF1F7FA8, 0xFFC2415B, 0xFFBE820F, 0xFF8A4FA8, 0xFF0F7C58).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF6A4A36), bottom = Color(0xFF26170D), shine = Color(0x66FFF0DA), rim = Color(0xFFD9B88A),
        far = Color(0xFF3A2413), near = Color(0xFF1C1008), pool = Color(0xFFC99E6B), spill = Color(0xFFE6D2B2), plus = Color(0xFFF6E0BE),
    ),
    pulse = PulseInk(from = Color(0xFFC99E6B), deep = Color(0xFF6E421B), fill = Color(0xFFC08A52), core = Color(0xFFFFFDF8)),
    solid = Solid(
        card = Color(0xFFFFFDF8), inner = Color(0xFFF8F3E9), lit = Color(0xFFF1E8D8), thumb = Color(0xFFFFFDF8), bar = Color(0xFFFFFDF8), line = Color.Transparent,
        shade = Color(0xFF46300F), shadeAlpha = 0.24f, cover = 0.34f, dusk = Color(0x293A2413), warm = true, ring = Color(0xFFD8C9AE),
    ),
    trace = Color(0xFFA86B32),
    tint = Color(0xFFB07D42),
    night = Espresso,
    ink = Cream,
)

private val IvoryDarkSkin = Skin(
    action = listOf(Color(0xFF8E5F32), Color(0xFF5C3917)),
    deep = Color(0xFFF1D6AC),
    ground = Color(0xFF4A3724),
    cast = Color(0xFF080502),
    well = Color(0x33000000),
    said = listOf(Color(0xFF855830), Color(0xFF5C3917)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFFC08A4C), Color(0xFFFBE6C6)),
    series = listOf(0xFFCC8A45, 0xFFA07BD8, 0xFFB8922A, 0xFF2FA08C, 0xFF5B93E0, 0xFFDB6479).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFF7E4C4), bottom = Color(0xFFC79A62), shine = Color(0xCCFFFFFF), rim = Color(0xFFFFF6E6),
        far = Color(0xFF080502), near = Color(0xFF120B05), pool = Color(0xFFC79A62), spill = Color(0xFF8A6238), plus = Espresso,
    ),
    pulse = PulseInk(from = Color(0xFFB5834C), deep = Color(0xFFF7E0B8), fill = Color(0xFFC99E6B), core = Color(0xFF17110B)),
    solid = Solid(
        card = Color(0xFF241A11), inner = Color(0xFF302417), lit = Color(0xFF3A2C1D), thumb = Color(0xFF5B4329), bar = Color(0xFF241A11), line = Color(0x24F0D5AC),
        shade = Color(0xFF060301), shadeAlpha = 0.6f, cover = 0.34f, dusk = Color(0x66080502), warm = true, ring = Color(0x52E3BE8C),
    ),
    trace = Color(0xFFC99656),
    tint = Color(0xFFD0A066),
    night = Espresso,
    ink = Color(0xFFFFF6E6),
)

internal val IvoryLight = Palette(
    dark = false,
    bg = Color(0xFFF6F1E7),
    bgDeep = Color(0xFFECE3D2),
    surface = Color(0xFFFFFDF8),
    surfaceHigh = Color(0xFFF8F3E9),
    glass = Color(0xFFFFFDF8),
    stroke = Color(0xFFE7DDCB),
    strokeStrong = Color(0xFFDCCFB8),
    text = Espresso,
    textDim = Color(0xFF6A5946),
    textFaint = Color(0xFF6F5D4A),
    primary = Color(0xFF7F4F22),
    accent = Color(0xFF56611A),
    success = Color(0xFF0E6B41),
    warning = Color(0xFF9A4A00),
    danger = Color(0xFF9C2C1D),
    info = Color(0xFF155E8C),
    violet = Color(0xFF6C4494),
    glow = Color(0xFFC08A52),
    raised = Color(0xFFFCF9F1),
    track = Color(0x268B5A2B),
    skin = IvoryLightSkin,
)

internal val IvoryDark = Palette(
    dark = true,
    bg = Color(0xFF17110B),
    bgDeep = Color(0xFF0F0A06),
    surface = Color(0xFF241A11),
    surfaceHigh = Color(0xFF302417),
    glass = Color(0xFF302417),
    stroke = Color(0x24F0D5AC),
    strokeStrong = Color(0x40F0D5AC),
    text = Color(0xFFFAF3E6),
    textDim = Color(0xFFD3C3AC),
    textFaint = Color(0xFFC7B69E),
    primary = Color(0xFFE8C592),
    accent = Color(0xFFCBD48A),
    success = Color(0xFF8FDDB4),
    warning = Color(0xFFFFC477),
    danger = Color(0xFFFFA799),
    info = Color(0xFF9CD0F0),
    violet = Color(0xFFD5BDF5),
    glow = Color(0xFFC99656),
    raised = Color(0xFF20170E),
    track = Color(0x24F0D5AC),
    skin = IvoryDarkSkin,
)

internal val IvoryBlack = IvoryDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF1A120A),
)

private val OnEspresso = IvoryDark.on(card = Color(0xFF3F2A1C), text = Cream, dim = Color(0xFFF1E1C6), shade = Color(0xFF24140A), shadeAlpha = 0.5f)
private val OnBronze = IvoryLight.on(card = Color(0xFFD3A26C), text = Color(0xFF22130A), dim = Color(0xFF38230F), shade = Color(0xFF46300F), shadeAlpha = 0.34f)
private val OnPaper = IvoryLight.on(card = Color(0xFFFFFDF8), text = Espresso, dim = Color(0xFF6A5946), shade = Color(0xFF46300F), shadeAlpha = 0.24f)

internal val IvoryBoard = Board(
    hero = null,
    light = listOf(
        Rich(OnEspresso, listOf(Color(0xFF5A3D28), Color(0xFF22150B)), sheen = 0.22f),
        Rich(OnBronze, listOf(Color(0xFFDCAB75), Color(0xFFBC8A50)), sheen = 0.40f),
        Rich(OnBronze, listOf(Color(0xFFE8D2AC), Color(0xFFCBAA7A)), sheen = 0.42f),
        Rich(OnPaper, listOf(Color(0xFFFFFDF8), Color(0xFFFBF6EB))),
    ),
    dark = listOf(
        Rich(OnEspresso, listOf(Color(0xFF64442D), Color(0xFF2E1D11)), sheen = 0.18f),
        Rich(OnBronze, listOf(Color(0xFFD3A26C), Color(0xFFB88850)), sheen = 0.34f),
        Rich(OnBronze, listOf(Color(0xFFE0CAA3), Color(0xFFC2A272)), sheen = 0.36f),
        Rich(OnPaper, listOf(Color(0xFFF5EEDF), Color(0xFFE2D6C0))),
    ),
    blocks = listOf(Block.Strip, Block.Duo, Block.Stopped, Block.Devices),
    pile = Pile.Strips,
)
