package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// الوردي السماوي: زجاج فوق حرير وردي وبنفسجي وسماوي، والباقات والأجهزة بألوانه
// ---------------------------------------------------------------------

private val Plum = Color(0xFF2A1A45)

private val CandyDay = Mist(
    base = listOf(Color(0xFFFBE8F5), Color(0xFFE8E4FC), Color(0xFFE2F0FD)),
    silk = Silk(listOf(Color(0xFFFFF2F9), Color(0xFFFFD3E8), Color(0xFFDFD9FF), Color(0xFFBFE2FF), Color(0xFFEAF6FF), Color(0xFFFFE6F3)), seed = 9f, shine = 0.55f),
)

private val CandyNight = Mist(
    base = listOf(Color(0xFF2A1B3E), Color(0xFF1F1A40), Color(0xFF16203C)),
    silk = Silk(listOf(Color(0xFF150D24), Color(0xFF3D1B44), Color(0xFF2E2360), Color(0xFF14375C), Color(0xFF14122E), Color(0xFF381838)), seed = 9f, shine = 0.03f),
)

private val CandyLightSkin = Skin(
    action = listOf(Color(0xFFC2479F), Color(0xFF8F4BD8)),
    deep = Color(0xFF9A2A7C),
    ground = Color(0xFFF6ECFA),
    cast = Color(0xFF7A3FA8),
    well = Color(0x0D2A1A45),
    said = listOf(Color(0xFFB83F95), Color(0xFF8446CF)),
    heat = listOf(Color(0x59FFFFFF), Color(0xFFC77BE0), Color(0xFF5A2386)),
    series = listOf(0xFFD2489A, 0xFFC8741A, 0xFF1C7FC4, 0xFF1E8A62, 0xFF8A5BE0, 0xFFA8485A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFF86C2), bottom = Color(0xFF6C7BF0), shine = Color(0xA6FFFFFF), rim = Color(0xFFFFC4E2),
        far = Color(0xFF6A3FA0), near = Color(0xFF2A1A45), pool = Color(0xFFB88CFF), spill = Color(0xFFA8D0FF),
    ),
    pulse = PulseInk(from = Color(0xFFE0569F), mid = listOf(Color(0xFF9A72F2)), deep = Color(0xFF2E7FDC), fill = Color(0xFFB79BFF), core = Color.White),
    trace = Color(0xFFC257B4),
    tint = Color(0xFFC46BDC),
    night = Plum,
    mist = CandyDay,
    glass = Glass(milk = listOf(0.86f, 0.66f, 0.52f), shade = Color(0xFF6E4696)),
    shares = listOf(Color(0xFFF76FB0), Color(0xFF9A72F2), Color(0xFF4A97F2), Color(0xFF2FAE92), Color(0xFFF0905A), Color(0xFF8C93B8)),
)

private val CandyDarkSkin = Skin(
    action = listOf(Color(0xFFC44CA2), Color(0xFF8A4AD6)),
    deep = Color(0xFFFFCBE8),
    ground = Color(0xFF3D2C5C),
    cast = Color(0xFF07030F),
    well = Color(0x29000000),
    said = listOf(Color(0xFFB83F95), Color(0xFF8446CF)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFFC06ADA), Color(0xFFFFE4F6)),
    series = listOf(0xFFE0589F, 0xFFCC8430, 0xFF3F92DE, 0xFF2FA77C, 0xFF9A74F4, 0xFFC0607A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFFFF9ACC), bottom = Color(0xFF7C88F5), shine = Color(0x99FFFFFF), rim = Color(0xFFFFD0E8),
        far = Color(0xFF07030F), near = Color(0xFF150D24), pool = Color(0xFFB88CFF), spill = Color(0xFF8CB8F5),
    ),
    pulse = PulseInk(from = Color(0xFFFF9BD0), mid = listOf(Color(0xFFB99BFF)), deep = Color(0xFF9CD0FF), fill = Color(0xFFB88CFF), core = Color(0xFF2A1B3E)),
    trace = Color(0xFFE283CC),
    tint = Color(0xFFC97BE6),
    night = Plum,
    mist = CandyNight,
    glass = Glass(milk = emptyList(), shade = Color.Black, night = listOf(Color(0xFF3E2C5E), Color(0xFF221A3A), Color(0xFF2E2450))),
    shares = listOf(Color(0xFFFF8AC2), Color(0xFFB08CFF), Color(0xFF62AEFA), Color(0xFF3FC0A2), Color(0xFFF5A878), Color(0xFFA4ACD0)),
)

internal val CandyLight = Palette(
    dark = false,
    bg = Color(0xFFF6EEFB),
    bgDeep = Color(0xFFEAE0F6),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0x8CFFFFFF),
    glass = Color(0xA6FFFFFF),
    stroke = Color(0x216E4696),
    strokeStrong = Color(0x4D6E4696),
    text = Plum,
    textDim = Color(0xFF55456F),
    textFaint = Color(0xFF584872),
    primary = Color(0xFF962676),
    accent = Color(0xFF0B5C82),
    success = Color(0xFF0B6140),
    warning = Color(0xFF7D4600),
    danger = Color(0xFFA31A3D),
    info = Color(0xFF0E5798),
    violet = Color(0xFF5F38C4),
    glow = Color(0xFFC46BDC),
    raised = Color(0xFFFFFAFE),
    track = Color(0x216E4696),
    skin = CandyLightSkin,
)

internal val CandyDark = Palette(
    dark = true,
    bg = Color(0xFF150D24),
    bgDeep = Color(0xFF0E0819),
    surface = Color(0xFF332650),
    surfaceHigh = Color(0x1AFFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x1FF2E6FF),
    strokeStrong = Color(0x40F2E6FF),
    text = Color(0xFFFBF6FF),
    textDim = Color(0xFFDACFEA),
    textFaint = Color(0xFFD4C8E5),
    primary = Color(0xFFFFCCE8),
    accent = Color(0xFFA8E0F5),
    success = Color(0xFF9FEBC8),
    warning = Color(0xFFFFD28A),
    danger = Color(0xFFFFB9BC),
    info = Color(0xFFB0DAFB),
    violet = Color(0xFFDCCBFF),
    glow = Color(0xFFC97BE6),
    raised = Color(0xFF241A3A),
    track = Color(0x26F2E6FF),
    skin = CandyDarkSkin,
)

internal val CandyBlack = CandyDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF181126),
)

private fun day(card: Long, line: Long, fill: Long, shade: Long) = CandyLight.on(
    Color(card), Color(0xFF241338), Color(0xFF43305E), Color(shade), 0.32f, PulseInk(from = Color(fill), deep = Color(line), fill = Color(fill), core = Color.White),
)

private fun night(card: Long, line: Long, fill: Long) = CandyDark.on(
    Color(card), Color.White, Color(0xFFF4E8FA), Color(0xFF07030F), 0.5f, PulseInk(from = Color(fill), deep = Color(line), fill = Color(fill), core = Color(card)),
)

internal val CandyBoard = Board(
    hero = null, glass = true, trace = Trace.Split, vivid = true,
    light = listOf(
        Rich(day(0xFFFFB0D3, 0xFFB92A74, 0xFFF0629F, 0xFF9A2A6A), listOf(Color(0xFFFFC2DE), Color(0xFFFF9CC8))),
        Rich(day(0xFFCDBCFD, 0xFF6238C8, 0xFF8F68F0, 0xFF5A3AA8), listOf(Color(0xFFDCCFFF), Color(0xFFBFA9FB))),
        Rich(day(0xFFB1DAFD, 0xFF1767B8, 0xFF4F9CF5, 0xFF1F5E9E), listOf(Color(0xFFC9E7FF), Color(0xFF98CDFB))),
        Rich(day(0xFFFFD5C1, 0xFFB54C17, 0xFFF0905A, 0xFFA04B23), listOf(Color(0xFFFFE3D3), Color(0xFFFFC6AE))),
    ),
    dark = listOf(
        Rich(night(0xFF762758, 0xFFFFC0DE, 0xFFF06CAE), listOf(Color(0xFF8E2F6B), Color(0xFF5E1D49))),
        Rich(night(0xFF4B3490, 0xFFD9CBFF, 0xFFA584FF), listOf(Color(0xFF5B3FA8), Color(0xFF3B2874))),
        Rich(night(0xFF1A4B80, 0xFFBFE0FF, 0xFF5AA8FA), listOf(Color(0xFF1F5A96), Color(0xFF143C68))),
        Rich(night(0xFF7C4227, 0xFFFFD9C6, 0xFFF39A68), listOf(Color(0xFF94502F), Color(0xFF5F311C))),
    ),
    blocks = listOf(Block.Slides, Block.Strip, Block.Stopped, Block.Actions, Block.Chart),
)
