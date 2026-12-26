package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// الفوشيا: حرير فوشيا وبنفسجي خلف الرأس في الرئيسية والكروت، وورقة بيضاء تصعد فوقه
// ---------------------------------------------------------------------

private val Wine = Color(0xFF33102E)

/** بدرجة تُقرأ عليها الكتابة البيضاء الصغيرة أينما وقعت */
private val Magenta = Silk(listOf(0xFFC92E77, 0xFFB62780, 0xFF8C2396, 0xFF6428A6, 0xFFC42B76).map { Color(it) }, seed = 3f, shine = 0.03f)

/** ما وراء أرقام الرئيسية وباقات الكروت في الفاتح */
private val FuchsiaHead = Mist(base = listOf(Color(0xFFB62780), Color(0xFF6428A6)), silk = Magenta)

/** صفحات الداكن كلها */
private val FuchsiaNight = Mist(
    base = listOf(Color(0xFF4A1440), Color(0xFF2B1048), Color(0xFF1A0818)),
    silk = Silk(listOf(0xFF3A0F33, 0xFF5C1750, 0xFF471657, 0xFF2C1250, 0xFF4E1340, 0xFF1C0819).map { Color(it) }, seed = 3f, shine = 0.03f),
)

private val FuchsiaDay = Mist(
    base = listOf(Color(0xFFFCE4F1), Color(0xFFFDF0F8), Color(0xFFFFF7FB)),
    glows = listOf(Glow(0.94f, -0.12f, 0.92f, 0.36f, Color(0x80F5A9D2)), Glow(0f, 0.42f, 0.66f, 0.28f, Color(0x59DCC2F8))),
    end = 0.75f,
)

private val FuchsiaLightSkin = Skin(
    action = listOf(Color(0xFFC92C86), Color(0xFF8E2398)),
    deep = Color(0xFFAE2077),
    ground = Color(0xFFFCE6F2),
    cast = Color(0xFF7A1A6A),
    well = Color(0x0A33102E),
    said = listOf(Color(0xFFC02A80), Color(0xFF8E2398)),
    heat = listOf(Color(0x1FB8237E), Color(0xFFD9559F), Color(0xFF55104F)),
    series = listOf(0xFFC72C86, 0xFFB8720E, 0xFF7A4FD8, 0xFF0B8A72, 0xFF1F78C8, 0xFF8A3A55).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFF0529F), bottom = Color(0xFF9A2399), shine = Color(0x99FFD9EC), rim = Color(0xFFF9B4D8),
        far = Color(0xFF7A1A6A), near = Color(0xFF33102E), pool = Color(0xFFE0459A), spill = Color(0xFFF2A3CE),
    ),
    pulse = PulseInk(from = Color(0xFFE97FB8), deep = Color(0xFFAE2077), fill = Color(0xFFE0459A), core = Color.White),
    solid = Solid(
        card = Color.White, inner = Color(0xFFFDF2F8), lit = Color(0xFFFBE3F0), thumb = Color.White, bar = Color.White, line = Color.Transparent,
        shade = Color(0xFF7A1A6A), shadeAlpha = 0.28f, cover = 0.34f, dusk = Color(0x295E1550),
    ),
    trace = Color(0xFFC72C86),
    tint = Color(0xFFE0459A),
    night = Wine,
    mist = FuchsiaDay,
)

private val FuchsiaDarkSkin = Skin(
    action = listOf(Color(0xFFCB3289), Color(0xFF90289B)),
    deep = Color(0xFFFFCDE6),
    ground = Color(0xFF6B2C60),
    cast = Color(0xFF0A030A),
    well = Color(0x29000000),
    said = listOf(Color(0xFFC02A80), Color(0xFF8E2398)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFFD9559F), Color(0xFFFFE2F1)),
    series = listOf(0xFFE8559F, 0xFFC4861F, 0xFF9A74F4, 0xFF1F9E85, 0xFF4E8FE8, 0xFFD06A60).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFF6CB2), bottom = Color(0xFFA82BA6), shine = Color(0x99FFFFFF), rim = Color(0xFFFFC4E2),
        far = Color(0xFF0A030A), near = Color(0xFF1C0819), pool = Color(0xFFE0459A), spill = Color(0xFFC04AB4),
    ),
    pulse = PulseInk(from = Color(0xFFF08CC2), deep = Color(0xFFFFE6F3), fill = Color(0xFFE85CA8), core = Color(0xFF3A1236)),
    solid = Solid(
        card = Color(0x1EFFA6DA), fade = Color(0x12D67AC8), inner = Color(0x12FFD2EC), lit = Color(0x22FFD2EC), thumb = Color(0xFF7A3470), bar = Color(0xFF3A1637), line = Color(0x29FFD6EE),
        shade = Color(0xFF0A030A), shadeAlpha = 0.6f, cover = 0.34f, dusk = Color(0x66080208), warm = true,
    ),
    trace = Color(0xFFF07AB8),
    tint = Color(0xFFE85CA8),
    night = Wine,
    mist = FuchsiaNight,
)

internal val FuchsiaLight = Palette(
    dark = false,
    bg = Color(0xFFFFF7FB),
    bgDeep = Color(0xFFFAE7F2),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFFDF2F8),
    glass = Color(0xFFFFFFFF),
    stroke = Color(0x1F7A1A6A),
    strokeStrong = Color(0x407A1A6A),
    text = Wine,
    textDim = Color(0xFF684262),
    textFaint = Color(0xFF6B4565),
    primary = Color(0xFFAA1E74),
    accent = Color(0xFF6F35B8),
    success = Color(0xFF0B6643),
    warning = Color(0xFF824B00),
    danger = Color(0xFFB3261E),
    info = Color(0xFF0E5798),
    violet = Color(0xFF5B3FC0),
    glow = Color(0xFFE0459A),
    raised = Color(0xFFFFFFFF),
    track = Color(0x24AE2077),
    skin = FuchsiaLightSkin,
)

internal val FuchsiaDark = Palette(
    dark = true,
    bg = Color(0xFF1A0818),
    bgDeep = Color(0xFF110510),
    surface = Color(0xFF3A1637),
    surfaceHigh = Color(0xFF451C41),
    glass = Color(0xFF451C41),
    stroke = Color(0x1FFFD6EE),
    strokeStrong = Color(0x3DFFD6EE),
    text = Color(0xFFFDF2F9),
    textDim = Color(0xFFEBCFE2),
    textFaint = Color(0xFFE6C9DD),
    primary = Color(0xFFFFCDE6),
    accent = Color(0xFFDDCBFF),
    success = Color(0xFF9BE8C4),
    warning = Color(0xFFFFD28A),
    danger = Color(0xFFFFB9B2),
    info = Color(0xFFAEDDF9),
    violet = Color(0xFFC9CDFF),
    glow = Color(0xFFE0459A),
    raised = Color(0xFF331230),
    track = Color(0x26FFD6EE),
    skin = FuchsiaDarkSkin,
)

internal val FuchsiaBlack = FuchsiaDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF240D22),
)

private val OnMagenta = FuchsiaDark.on(
    card = Color(0xFF8C2396), text = Color.White, dim = Color.White, shade = Color(0xFF4A1050), shadeAlpha = 0.5f,
    pulse = PulseInk(from = Color(0xFFFFC2E0), deep = Color.White, fill = Color(0xFFFFD6EC), core = Color(0xFF9A2A90)),
    action = listOf(Color(0xFFFFEAF5), Color(0xFFF2A8D2)),
)

/** باقات بيضاء على الحرير، والسعر بلون التصميم */
private val OnPearl = FuchsiaLight.on(Color(0xFFFFF4FA), Wine, Color(0xFF684262), Color(0xFF4A1050), 0.42f).copy(primary = Color(0xFFAA1E74))
private val Pearl = List(4) { Rich(OnPearl, listOf(Color.White, Color(0xFFFFE9F4))) }

internal val FuchsiaBoard = Board(
    hero = Rich(OnMagenta, listOf(Color(0xFFB62780), Color(0xFF6428A6)), silk = Magenta),
    light = Pearl, dark = Pearl,
    flood = true, head = FuchsiaHead, lead = Lead.Center, crown = true,
    blocks = listOf(Block.Actions, Block.Strip, Block.Stopped, Block.Devices),
    pile = Pile.Slide,
)
