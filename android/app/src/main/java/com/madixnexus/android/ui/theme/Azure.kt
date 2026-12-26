package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// اللازوردي: بطاقات بيضاء على أبيض مزرقّ، وحرير لازوردي لبطاقة المتصلين وللباقة الأولى
// ---------------------------------------------------------------------

private val Navy = Color(0xFF0B1A3F)

/** بدرجة تُقرأ عليها الكتابة البيضاء الصغيرة أينما وقعت */
private val Lapis = Silk(listOf(Color(0xFF1C56EE), Color(0xFF2360F2), Color(0xFF1746D8), Color(0xFF3A3FE6), Color(0xFF1A64DC), Color(0xFF1442C8)), seed = 6f, shine = 0.03f)

private val AzureLightSkin = Skin(
    action = listOf(Color(0xFF2A66F0), Color(0xFF1746D0)),
    deep = Color(0xFF1746D8),
    ground = Color(0xFFE8F0FF),
    cast = Color(0xFF143A96),
    well = Color(0x0A0B1A3F),
    said = listOf(Color(0xFF255CE0), Color(0xFF1746D0)),
    heat = listOf(Color(0x1F1A52E6), Color(0xFF5B8CFF), Color(0xFF0C2A86)),
    series = listOf(0xFF1F5BEA, 0xFFB8720E, 0xFF7A4FD8, 0xFF0B8A72, 0xFFC2478F, 0xFF3E8FB8).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF4D88FF), bottom = Color(0xFF1442C8), shine = Color(0x99C8DEFF), rim = Color(0xFFA9C6FF),
        far = Color(0xFF143A96), near = Color(0xFF0B1A3F), pool = Color(0xFF2B6BFF), spill = Color(0xFF8FB3FF),
    ),
    pulse = PulseInk(from = Color(0xFF7FA8FF), deep = Color(0xFF1746D8), fill = Color(0xFF3D77F7), core = Color.White),
    solid = Solid(
        card = Color.White, inner = Color(0xFFF2F6FF), lit = Color(0xFFDFE9FF), thumb = Color.White, bar = Color.White, line = Color.Transparent,
        shade = Color(0xFF143CAA), shadeAlpha = 0.26f, cover = 0.34f, dusk = Color(0x290E2C78),
    ),
    trace = Color(0xFF2E66EE),
    tint = Color(0xFF3D77F7),
    night = Navy,
)

private val AzureDarkSkin = Skin(
    action = listOf(Color(0xFF336BEE), Color(0xFF1D4ED6)),
    deep = Color(0xFFC6D8FF),
    ground = Color(0xFF24397E),
    cast = Color(0xFF02051A),
    well = Color(0x29000000),
    said = listOf(Color(0xFF255CE0), Color(0xFF1746D0)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFF4C80F5), Color(0xFFDDE8FF)),
    series = listOf(0xFF4E80F5, 0xFFC4861F, 0xFF9A74F4, 0xFF1F9E85, 0xFFD9609F, 0xFF3F9AC4).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF6B9CFF), bottom = Color(0xFF1E50DC), shine = Color(0x99DCE8FF), rim = Color(0xFFC6D8FF),
        far = Color(0xFF02051A), near = Color(0xFF070E28), pool = Color(0xFF3D77F7), spill = Color(0xFF6B9CFF),
    ),
    pulse = PulseInk(from = Color(0xFF5E8FFA), deep = Color(0xFFDCE7FF), fill = Color(0xFF4C80F5), core = Color(0xFF14204A)),
    solid = Solid(
        card = Color(0xFF131E47), inner = Color(0xFF1A2757), lit = Color(0xFF22326A), thumb = Color(0xFF34498E), bar = Color(0xFF131E47), line = Color(0x26C6D8FF),
        shade = Color(0xFF02051A), shadeAlpha = 0.6f, cover = 0.34f, dusk = Color(0x6602051A),
    ),
    trace = Color(0xFF6B9CFF),
    tint = Color(0xFF4C80F5),
    night = Navy,
)

internal val AzureLight = Palette(
    dark = false,
    bg = Color(0xFFF2F6FF),
    bgDeep = Color(0xFFE1EAFD),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFF2F6FF),
    glass = Color(0xFFFFFFFF),
    stroke = Color(0x1F143CAA),
    strokeStrong = Color(0x40143CAA),
    text = Navy,
    textDim = Color(0xFF4A587C),
    textFaint = Color(0xFF4E5C80),
    primary = Color(0xFF1746D0),
    accent = Color(0xFF0B5C82),
    success = Color(0xFF0B6643),
    warning = Color(0xFF824B00),
    danger = Color(0xFFB3261E),
    info = Color(0xFF0E5798),
    violet = Color(0xFF5B3FC0),
    glow = Color(0xFF3D77F7),
    raised = Color(0xFFFFFFFF),
    track = Color(0x241A52E6),
    skin = AzureLightSkin,
)

internal val AzureDark = Palette(
    dark = true,
    bg = Color(0xFF0A1130),
    bgDeep = Color(0xFF060B22),
    surface = Color(0xFF131E47),
    surfaceHigh = Color(0xFF1A2757),
    glass = Color(0xFF1A2757),
    stroke = Color(0x1FD6E2FF),
    strokeStrong = Color(0x3DD6E2FF),
    text = Color(0xFFF4F7FF),
    textDim = Color(0xFFCCD6F2),
    textFaint = Color(0xFFC6D1EF),
    primary = Color(0xFFC6D8FF),
    accent = Color(0xFFB0E6F9),
    success = Color(0xFF9BE8C4),
    warning = Color(0xFFFFD28A),
    danger = Color(0xFFFFB9B2),
    info = Color(0xFFAEDDF9),
    violet = Color(0xFFD6CBFF),
    glow = Color(0xFF4C80F5),
    raised = Color(0xFF131E47),
    track = Color(0x26D6E2FF),
    skin = AzureDarkSkin,
)

internal val AzureBlack = AzureDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF0E1736),
)

/** ومجرى التبويبات عليه أخفّ من غيره: كلماته بيضاء صغيرة */
private val OnLapis = AzureDark.on(
    card = Color(0xFF1C54EA), text = Color.White, dim = Color.White, shade = Color(0xFF1040B8), shadeAlpha = 0.5f,
    pulse = PulseInk(from = Color(0xFF9DBBFF), deep = Color.White, fill = Color(0xFFDDE8FF), core = Color(0xFF1746D8)),
    action = listOf(Color.White, Color(0xFFDDE8FF)),
).copy(track = Color(0x17D6E2FF))
private val OnDawn = AzureLight.on(Color(0xFFBCD3FF), Navy, Color(0xFF2B3C66), Color(0xFF143CAA), 0.34f)
private val OnPaper = AzureLight.on(Color.White, Navy, Color(0xFF4A587C), Color(0xFF143CAA), 0.26f)
private val OnDusk = AzureDark.on(card = Color(0xFF24397E), text = Color.White, dim = Color(0xFFD8E2FF), shade = Color(0xFF02051A), shadeAlpha = 0.55f)

private val Lazuli = Rich(OnLapis, listOf(Color(0xFF1C56EE), Color(0xFF1442C8)), silk = Lapis)

internal val AzureBoard = Board(
    hero = Lazuli,
    light = listOf(
        Lazuli,
        Rich(OnDawn, listOf(Color(0xFFCFE0FF), Color(0xFFA9C6FF))),
        Rich(OnDawn, listOf(Color(0xFFE2ECFF), Color(0xFFC9DBFF))),
        Rich(OnPaper, listOf(Color.White, Color.White)),
    ),
    dark = listOf(
        Lazuli,
        Rich(OnDusk, listOf(Color(0xFF2F4AA0), Color(0xFF223780))),
        Rich(OnDusk, listOf(Color(0xFF293F8C), Color(0xFF1D2E6A))),
        Rich(OnDusk, listOf(Color(0xFF223472), Color(0xFF192756))),
    ),
    trace = Trace.Capsules, tabs = true, tabsFirst = true, pick = listOf(Color.White, Color(0xFF1746D8)),
    blocks = listOf(Block.Actions, Block.Stopped, Block.Money, Block.Devices),
    pile = Pile.First,
)
