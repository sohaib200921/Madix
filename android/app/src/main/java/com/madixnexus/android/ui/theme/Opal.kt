package com.madixnexus.android.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------
// الأوبال الأسود: زجاج أسود بحافة وزر يتبدّل لونهما كالأوبال، وفي الفاتح لؤلؤي وأزراره سوداء
// ---------------------------------------------------------------------

private val Onyx = Color(0xFF10121C)

/** ألوان الأوبال تدور حول بطاقة المتصلين والباقات */
private val Fire = listOf(Color(0xFF7CE7FF), Color(0xFF8F9DFF), Color(0xFFD79BFF), Color(0xFFFF9FCE), Color(0xFFFFD09C), Color(0xFFB8F5C8))

private val OpalDay = Mist(
    base = listOf(Color(0xFFEEF0F8), Color(0xFFE8E6F6), Color(0xFFF6F2F8)),
    silk = Silk(listOf(Color(0xFFF6F7FC), Color(0xFFE2ECF8), Color(0xFFE6DFF8), Color(0xFFF8E1EE), Color(0xFFE0F1F5), Color(0xFFF7F6FB)), seed = 8f, shine = 0.5f),
)

private val OpalNight = Mist(
    base = listOf(Color(0xFF12151F), Color(0xFF0D1018), Color(0xFF0A0C13)),
    silk = Silk(listOf(Color(0xFF07080D), Color(0xFF0D1018), Color(0xFF141A2A), Color(0xFF1C1730), Color(0xFF10212A), Color(0xFF07080D)), seed = 8f, shine = 0.05f),
)

private val OpalLightSkin = Skin(
    action = listOf(Color(0xFF343850), Color(0xFF14161F)),
    deep = Color(0xFF3A2F8A),
    ground = Color(0xFFECEDF8),
    cast = Color(0xFF2A2E48),
    well = Color(0x0D10121C),
    said = listOf(Color(0xFF3A3E58), Color(0xFF1C1F2C)),
    heat = listOf(Color(0x59FFFFFF), Color(0xFFA78BE8), Color(0xFF2A2560)),
    series = listOf(0xFF6B5BD8, 0xFFB8720E, 0xFF1E8A9A, 0xFFC2478F, 0xFF2F78D0, 0xFF2F8A5C).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF86DEFA), bottom = Color(0xFFFFC9B0), shine = Color(0xB3FFFFFF), rim = Color(0xFFFFFFFF),
        far = Color(0xFF2A2E48), near = Color(0xFF10121C), pool = Color(0xFFB39BFF), spill = Color(0xFFF6B8DC), plus = Onyx, mid = listOf(Color(0xFFA9A6FF), Color(0xFFE29BEC), Color(0xFFFFA6D4)),
    ),
    pulse = PulseInk(from = Color(0xFF3FB4DC), mid = listOf(Color(0xFF7C86F5), Color(0xFFB772E6)), deep = Color(0xFFC2408E), fill = Color(0xFFB39BFF), core = Color.White),
    trace = Color(0xFF7A68DC),
    tint = Color(0xFF8E7BE8),
    night = Onyx,
    mist = OpalDay,
    glass = Glass(milk = listOf(0.86f, 0.68f, 0.54f), shade = Color(0xFF4A4E72)),
)

private val OpalDarkSkin = Skin(
    action = listOf(Color(0xFF9BE2FA), Color(0xFFC9A8FF), Color(0xFFFFB4DA)),
    deep = Color(0xFFDDD8FF),
    ground = Color(0xFF2A2F4C),
    cast = Color(0xFF000000),
    well = Color(0x29000000),
    said = listOf(Color(0xFF5A52B8), Color(0xFF453C98)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFF9A8CF0), Color(0xFFF2EEFF)),
    series = listOf(0xFF8A7CF0, 0xFFC4861F, 0xFF2F9EB0, 0xFFD9609F, 0xFF4A90E0, 0xFF3FA070).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF86DEFA), bottom = Color(0xFFFFC9B0), shine = Color(0xB3FFFFFF), rim = Color(0xFFFFFFFF),
        far = Color(0xFF000000), near = Color(0xFF07080D), pool = Color(0xFFA98BFF), spill = Color(0xFFFFA6D4), plus = Onyx, mid = listOf(Color(0xFFA9A6FF), Color(0xFFE29BEC), Color(0xFFFFA6D4)),
    ),
    pulse = PulseInk(from = Color(0xFF7CE7FF), mid = listOf(Color(0xFF8F9DFF), Color(0xFFD79BFF)), deep = Color(0xFFFF9FCE), fill = Color(0xFFA98BFF), core = Color(0xFF1A1D2B)),
    trace = Color(0xFFB0A4FF),
    tint = Color(0xFF9A8CF0),
    night = Onyx,
    mist = OpalNight,
    ink = Onyx,
    glass = Glass(milk = emptyList(), shade = Color.Black, night = listOf(Color(0xFF2A3046), Color(0xFF151823), Color(0xFF1F2333))),
)

internal val OpalLight = Palette(
    dark = false,
    bg = Color(0xFFF3F4FA),
    bgDeep = Color(0xFFE6E8F2),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0x8CFFFFFF),
    glass = Color(0xA6FFFFFF),
    stroke = Color(0x214A4E72),
    strokeStrong = Color(0x4D4A4E72),
    text = Onyx,
    textDim = Color(0xFF4B4F66),
    textFaint = Color(0xFF4E5269),
    primary = Color(0xFF43349C),
    accent = Color(0xFF0B5C72),
    success = Color(0xFF0B6140),
    warning = Color(0xFF7D4600),
    danger = Color(0xFFA31A2E),
    info = Color(0xFF0E5798),
    violet = Color(0xFF5F38C4),
    glow = Color(0xFF8E7BE8),
    raised = Color(0xFFFCFCFF),
    track = Color(0x214A4E72),
    skin = OpalLightSkin,
)

internal val OpalDark = Palette(
    dark = true,
    bg = Color(0xFF07080D),
    bgDeep = Color(0xFF040508),
    surface = Color(0xFF1F2333),
    surfaceHigh = Color(0x1AFFFFFF),
    glass = Color(0x1FFFFFFF),
    stroke = Color(0x1FD7DEFF),
    strokeStrong = Color(0x40D7DEFF),
    text = Color(0xFFF6F7FB),
    textDim = Color(0xFFCDD1DF),
    textFaint = Color(0xFFC6CAD9),
    primary = Color(0xFFDDD8FF),
    accent = Color(0xFFA8ECFB),
    success = Color(0xFFA6EFC9),
    warning = Color(0xFFFFD9A0),
    danger = Color(0xFFFFB9C0),
    info = Color(0xFFB0DAFB),
    violet = Color(0xFFE2CCFF),
    glow = Color(0xFF9A8CF0),
    raised = Color(0xFF181B27),
    track = Color(0x26D7DEFF),
    skin = OpalDarkSkin,
)

internal val OpalBlack = OpalDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF12141D),
)

private val OnFire = OpalLight.on(Color(0xFFB9BCF8), Onyx, Color(0xFF23263A), Color(0xFF3A3A78), 0.45f)
private val OnMilk = OpalLight.on(Color(0xFFF6F6FC), Onyx, Color(0xFF4B4F66), Color(0xFF4A4E72), 0.24f)
private val OnCoal = OpalDark.on(card = Color(0xFF1F2333), text = Color(0xFFF6F7FB), dim = Color(0xFFCDD1DF), shade = Color.Black, shadeAlpha = 0.5f)

private val Flame = Rich(
    OnFire, listOf(Color(0xFF86DEFA), Color(0xFFC596FF)),
    silk = Silk(listOf(Color(0xFF86DEFA), Color(0xFF93A4FF), Color(0xFFC596FF), Color(0xFFFFA6D4), Color(0xFFFFC9B0), Color(0xFFA9B8FF), Color(0xFF86DEFA)), seed = 10f, shine = 0.34f),
)
private val Milk = Rich(OnMilk, listOf(Color(0xFFFFFFFF), Color(0xFFF1F0FA)), rim = Fire.map { it.copy(alpha = 0.8f) })
private val Coal = Rich(OnCoal, listOf(Color(0xFF262B3E), Color(0xFF171A26)), rim = Fire.map { it.copy(alpha = 0.55f) })

internal val OpalBoard = Board(
    hero = null, glass = true, tabs = true, pick = listOf(Color.White, Onyx), rim = Fire,
    light = listOf(Flame, Milk, Milk, Milk),
    dark = listOf(Flame, Coal, Coal, Coal),
    blocks = listOf(Block.Actions, Block.Stopped, Block.Money, Block.Devices),
    pile = Pile.Strips,
)
