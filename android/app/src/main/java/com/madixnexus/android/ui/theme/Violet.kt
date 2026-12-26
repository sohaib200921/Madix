package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// الأرجواني: صفحة بنفسجية بأضواء أرجوانية، وورقة تصعد فوقها، وبطاقات شفافة عليها
// ---------------------------------------------------------------------

private val Plum = Color(0xFF2B1546)

/** ما وراء أرقام الرئيسية في الفاتح: بنفسجي مضيء حتى الورقة البيضاء */
private val VioletHead = Mist(
    base = listOf(Color(0xFF4B2489), Color(0xFF24104A)),
    glows = listOf(Glow(0.92f, -0.14f, 0.94f, 0.42f, Color(0xFF9A58E4)), Glow(-0.08f, 0.40f, 0.62f, 0.28f, Color(0xFF8F368C))),
    end = 0.62f, grain = 0.14f,
)

/** صفحات الداكن كلها */
private val VioletNight = Mist(
    base = listOf(Color(0xFF2E1650), Color(0xFF130A20)),
    glows = listOf(Glow(0.92f, -0.12f, 0.90f, 0.38f, Color(0xFF7F43C9)), Glow(-0.08f, 0.40f, 0.62f, 0.28f, Color(0xFF662A76))),
    end = 0.7f, grain = 0.14f,
)

private val VioletDay = Mist(
    base = listOf(Color(0xFFEADFFB), Color(0xFFF1EAFB), Color(0xFFF5F1FB)),
    glows = listOf(Glow(0.94f, -0.12f, 0.92f, 0.36f, Color(0x8CCBA6F6)), Glow(0f, 0.42f, 0.66f, 0.28f, Color(0x66F0C2EA))),
    end = 0.75f,
)

private val VioletLightSkin = Skin(
    action = listOf(Color(0xFF7A42C6), Color(0xFF4F2591)),
    deep = Color(0xFF6430AC),
    ground = Color(0xFFEDE3FA),
    cast = Color(0xFF3F1C78),
    well = Color(0x0A22103B),
    said = listOf(Color(0xFF7A42C6), Color(0xFF4F2591)),
    heat = listOf(Color(0x1F6A32B4), Color(0xFF9A5BE0), Color(0xFF2E1258)),
    series = listOf(0xFF7A3FD0, 0xFF0B8A72, 0xFF2676ED, 0xFFD8386E, 0xFFD98A0F, 0xFF8A5B00).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFA46DEB), bottom = Color(0xFF572899), shine = Color(0x99F0E0FF), rim = Color(0xFFD6B8FA),
        far = Color(0xFF3F1C78), near = Color(0xFF22103B), pool = Color(0xFF9A5BE0), spill = Color(0xFFD2B2F8),
    ),
    pulse = PulseInk(from = Color(0xFFB287EC), deep = Color(0xFF6430AC), fill = Color(0xFF9A5BE0), core = Color.White),
    solid = Solid(
        card = Color(0xE6FFFFFF), fade = Color(0xCCFFFFFF), inner = Color(0xFFF7F2FD), lit = Color(0xFFEDE2FB), thumb = Color.White, bar = Color.White, line = Color.Transparent,
        shade = Color(0xFF341563), shadeAlpha = 0.32f, cover = 0.34f, dusk = Color(0x293F1C78),
    ),
    trace = Color(0xFF7E43CE),
    tint = Color(0xFF9A5BE0),
    night = Plum,
    mist = VioletDay,
)

private val VioletDarkSkin = Skin(
    action = listOf(Color(0xFF7F48CB), Color(0xFF512795)),
    deep = Color(0xFFE3D0FC),
    ground = Color(0xFF55357C),
    cast = Color(0xFF07030D),
    well = Color(0x29000000),
    said = listOf(Color(0xFF7F48CB), Color(0xFF512795)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFF8D55D8), Color(0xFFF0E4FF)),
    series = listOf(0xFF9A6BFF, 0xFF1F9E85, 0xFFC4861F, 0xFFE0567A, 0xFF4E8FF0, 0xFFC97B5A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFF0E4FF), bottom = Color(0xFFB08AE4), shine = Color(0xCCFFFFFF), rim = Color.White,
        far = Color(0xFF07030D), near = Color(0xFF14081F), pool = Color(0xFFB08AE4), spill = Color(0xFF8E5ED0), plus = Plum,
    ),
    pulse = PulseInk(from = Color(0xFFA77FE0), deep = Color(0xFFF3EAFF), fill = Color(0xFF9A63E0), core = Color(0xFF24153A)),
    solid = Solid(
        card = Color(0x1EBE96F5), fade = Color(0x118C64CD), inner = Color(0x12DCC3FF), lit = Color(0x22DCC3FF), thumb = Color(0xFF5B3E86), bar = Color(0xFF2B1A43), line = Color(0x29E2CCFF),
        shade = Color(0xFF07030D), shadeAlpha = 0.6f, cover = 0.34f, dusk = Color(0x66060210), warm = true,
    ),
    trace = Color(0xFFB287EC),
    tint = Color(0xFFA272E2),
    night = Plum,
    mist = VioletNight,
)

internal val VioletLight = Palette(
    dark = false,
    bg = Color(0xFFF5F1FB),
    bgDeep = Color(0xFFEAE1F6),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFF7F2FD),
    glass = Color(0xFFFFFFFF),
    stroke = Color(0x1F3B1A6E),
    strokeStrong = Color(0x403B1A6E),
    text = Color(0xFF22103B),
    textDim = Color(0xFF5B4C72),
    textFaint = Color(0xFF605177),
    primary = Color(0xFF6430AC),
    accent = Color(0xFF842B9E),
    success = Color(0xFF0E6B41),
    warning = Color(0xFF824B00),
    danger = Color(0xFFB81D38),
    info = Color(0xFF115E9E),
    violet = Color(0xFF3D4BC0),
    glow = Color(0xFF9A5BE0),
    raised = Color(0xFFFFFFFF),
    track = Color(0x266430AC),
    skin = VioletLightSkin,
)

internal val VioletDark = Palette(
    dark = true,
    bg = Color(0xFF130A20),
    bgDeep = Color(0xFF0C0616),
    surface = Color(0xFF2B1A43),
    surfaceHigh = Color(0xFF35214F),
    glass = Color(0xFF35214F),
    stroke = Color(0x1FDCC3FF),
    strokeStrong = Color(0x3DDCC3FF),
    text = Color(0xFFF6F1FC),
    textDim = Color(0xFFDACEEA),
    textFaint = Color(0xFFD6CAE8),
    primary = Color(0xFFE0CAFB),
    accent = Color(0xFFEBC2F8),
    success = Color(0xFF9BE5C2),
    warning = Color(0xFFFFD28A),
    danger = Color(0xFFFFB8BF),
    info = Color(0xFFAEDDF9),
    violet = Color(0xFFC1CCFF),
    glow = Color(0xFF9A63E0),
    raised = Color(0xFF24153A),
    track = Color(0x24DCC3FF),
    skin = VioletDarkSkin,
)

internal val VioletBlack = VioletDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF1C102D),
)

/** ما فوق البنفسجي: أبيض، وخط الرسم من بنفسجي مضيء إلى أبيض، وكرة الاسم لؤلؤية */
private val OnViolet = VioletDark.on(
    card = Color(0xFF41207A), text = Color.White, dim = Color(0xFFEEE4FB), shade = Color(0xFF1B0B38), shadeAlpha = 0.6f,
    pulse = PulseInk(from = Color(0xFFB98FF2), deep = Color.White, fill = Color(0xFFE3CCFF), core = Color(0xFF4A2878)),
    action = listOf(Color(0xFFEFE2FF), Color(0xFFB08AE4)),
)
private val OnDusk = VioletDark.on(card = Color(0xFF41207A), text = Color.White, dim = Color(0xFFEEE4FB), shade = Color(0xFF07030D), shadeAlpha = 0.6f)
private val OnLilac = VioletLight.on(Color(0xFFC3A5EE), Plum, Color(0xFF3B2160), Color(0xFF341563), 0.36f)

internal val VioletBoard = Board(
    hero = Rich(OnViolet, listOf(Color(0xFF5A2B9E), Color(0xFF24104A)), glow = Color(0xFF9A58E4), spill = Color(0xFF93388F), grain = 0.14f),
    light = listOf(
        Rich(OnViolet, listOf(Color(0xFF6A35AC), Color(0xFF2E1454)), glow = Color(0xD1C79CF6), spill = Color(0xFF8A3F98), grain = 0.14f),
        Rich(OnViolet, listOf(Color(0xFF8D3892), Color(0xFF431750)), glow = Color(0xFFBE62B8), spill = Color(0xFF5B3BA8), grain = 0.14f),
        Rich(OnViolet, listOf(Color(0xFF4B43AE), Color(0xFF211A5A)), glow = Color(0xFF7C78E0), spill = Color(0xFF6B3BA8), grain = 0.14f),
        Rich(OnLilac, listOf(Color(0xFFD9C3F8), Color(0xFFAD8BE0)), sheen = 0.34f),
    ),
    dark = listOf(
        Rich(OnDusk, listOf(Color(0xFF5A2F92), Color(0xFF251040)), glow = Color(0xFFBE92F0), spill = Color(0xFF7A3A8F), grain = 0.14f),
        Rich(OnDusk, listOf(Color(0xFF7C3283), Color(0xFF3A1448)), glow = Color(0xFFB45CB0), spill = Color(0xFF52359A), grain = 0.14f),
        Rich(OnDusk, listOf(Color(0xFF433C9C), Color(0xFF1D174E)), glow = Color(0xFF7470D6), spill = Color(0xFF5E349A), grain = 0.14f),
        Rich(OnLilac, listOf(Color(0xFFD0B8F2), Color(0xFFAE8FE0)), sheen = 0.30f),
    ),
    flood = true, head = VioletHead, lead = Lead.Center,
    blocks = listOf(Block.Strip, Block.Actions, Block.Stopped, Block.Devices),
    pile = Pile.Deck,
)
