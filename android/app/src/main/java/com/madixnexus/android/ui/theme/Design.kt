package com.madixnexus.android.ui.theme

import androidx.annotation.StyleRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.madixnexus.android.R

/**
 * ما يميّز تصميماً عن غيره فوق ألوان نصوصه: لون ما يُضغط، وزر +، ورسم الرئيسية، ونوع أسطحه.
 * [solid] أسطح مصمتة بظل ناعم؛ وبدونه زجاج: فوق الجليد، أو فوق صفحته الملوّنة [mist] بصبغة [glass].
 */
@Immutable
class Skin(
    val action: List<Color>,
    /** لون التصميم أغمق قليلاً لما هو مختار وصغير */
    val deep: Color,
    /** الأرضية التي يُقاس عليها وضوح الألوان القادمة من البيانات */
    val ground: Color,
    /** ظل ما يلمع بلون التصميم */
    val cast: Color,
    /** عتمة أعلى الحقول الغائرة */
    val well: Color,
    /** فقاعة رسالتي */
    val said: List<Color>,
    val heat: List<Color>,
    val series: List<Color>,
    val orb: OrbInk,
    val pulse: PulseInk,
    val solid: Solid? = null,
    /** لون التصميم في أعمدة الرسم وخطوطه، ولونه حين يُخفَّف أرضيةً لأيقونة أو صف مختار. بدونهما يُشتقان من لونه */
    val trace: Color = Color.Unspecified,
    val tint: Color = Color.Unspecified,
    /** غامقه لما يُكتب فوق لون فاتح مصمت */
    val night: Color = Color(0xFF071D40),
    /** صفحته ملوّنة بتدرّج وأضواء، وبدونها لون واحد */
    val mist: Mist? = null,
    /** ما يُكتب فوق لون الأزرار [action] */
    val ink: Color = Color.White,
    val glass: Glass? = null,
    /** ما قُرئ من التنبيهات أخفّ من غيره، ويبقى واضحاً */
    val past: Float = 0.88f,
    /** حصص الأجهزة من المتصلين، من أكبرها إلى أصغرها */
    val shares: List<Color> = emptyList(),
) {
    /** صفحته من عنده، لا جليد التصميم الأصلي */
    val own get() = solid != null || mist != null
}

/**
 * صبغة الزجاج فوق صفحة غير الجليد: بياض البطاقة [milk] من أعلاها إلى أسفلها، ولون ظلها [shade].
 * و[night] ما يغمق به زجاج النوافذ في الداكن: أعلاه ثم وسطه ثم أسفله.
 */
@Immutable
class Glass(val milk: List<Float>, val shade: Color, val night: List<Color> = emptyList())

/** صفحة ملوّنة: تدرّج [base] من أعلى الشاشة إلى [end] من ارتفاعها، وفوقه [silk] إن كان، وأضواء ناعمة، وحبيبات خفيفة بقوة [grain] */
@Immutable
class Mist(val base: List<Color>, val glows: List<Glow> = emptyList(), val end: Float = 1f, val grain: Float = 0f, val silk: Silk? = null)

/** ضوء بيضوي مركزه [x] و[y] ونصفا قطره [rx] و[ry]، كلها من عرض الشاشة وارتفاعها */
@Immutable
class Glow(val x: Float, val y: Float, val rx: Float, val ry: Float, val color: Color)

/** زر + الطافي: جسمه ولمعته وحافته السفلى وظلّاه، وضوؤه على القاع ([pool] ثم [spill])، ولون علامته. و[mid] ما بين لوني جسمه */
@Immutable
class OrbInk(val top: Color, val bottom: Color, val shine: Color, val rim: Color, val far: Color, val near: Color, val pool: Color, val spill: Color, val plus: Color = Color.White, val mid: List<Color> = emptyList()) {
    val body = listOf(top) + mid + bottom
}

/** خط رسم الرئيسية: بدايته ونهايته وما بينهما ([mid])، وما يملأ تحته، وقلب نقاطه */
@Immutable
class PulseInk(val from: Color, val deep: Color, val fill: Color, val core: Color, val mid: List<Color> = emptyList()) {
    val line = listOf(from) + mid + deep
}

/**
 * الأسطح المصمتة: البطاقة، وما بداخلها، والقطعة البارزة، ومقبض ما ينزلق بين خيارات. [line] حد رفيع لما لا يكفيه ظله (الداكن).
 * [cover] ما يغطيه لون الخلفية مما وراء النوافذ، و[dusk] العتمة فوقه.
 * [warm] داكنه بعيد عن الأخضر والأزرق (أحمر، بني): القليل منهما فوقه رمادي متسخ، فيُستعمل غامقهما.
 * [ring] أزرارها الدائرية حلقات بلون الصفحة داخل هذا الخط، بلا ظل.
 * [fade] أسفل البطاقة حين تكون بطاقتها تدرّجاً. والبطاقة الشفافة تُرى منها الصفحة الملوّنة ([Mist]) لا ما يمرّ تحتها.
 */
@Immutable
class Solid(
    val card: Color, val inner: Color, val lit: Color, val thumb: Color, val bar: Color, val line: Color,
    val shade: Color, val shadeAlpha: Float, val cover: Float, val dusk: Color, val warm: Boolean = false,
    val fade: Color = Color.Unspecified, val ring: Color = Color.Unspecified,
)

/** بطاقة بارزة بتدرّج [ramp] أو [silk] مكانه، وضوء من زاويتين، و[palette] ألوان ما يُكتب عليها. [grain] قوة حبيباتها، و[sheen] قوة لمعة مائلة تمرّ عليها، و[rim] ألوان خط رفيع يدور حولها */
@Immutable
class Rich(
    val palette: Palette, val ramp: List<Color>, val glow: Color = Color.Transparent, val spill: Color = Color.Transparent,
    val grain: Float = 0f, val sheen: Float = 0f, val silk: Silk? = null, val rim: List<Color> = emptyList(),
)

/**
 * ما في الرئيسية بعد بطاقة المتصلين: مربعات الأرقام وأطولها للمبيعات ([Bento]) أو للكروت بعمود لكل باقة ([Stock])،
 * أو مربعات متساوية بلا رسم ([Tiles])، أو مربعان متجاوران برسميهما للمبيعات والسرعة ([Twin]) أو للمبيعات والكروت ([Money])، أو أرقام في شريط واحد، والإجراءات السريعة صفاً أو زرين، والمتوقف، والأجهزة قائمة أو بطاقات تُسحب.
 * و[Chart] رسم المتصلين في بطاقة وحده حين يكون في البطاقة الكبيرة غيره (حصص الأجهزة، أو خريطة الأسبوع)
 */
enum class Block { Bento, Stock, Tiles, Twin, Money, Strip, Actions, Duo, Stopped, Devices, Slides, Chart }

/** عدد المتصلين: على الطرف وتوزيعه بجانبه، أو في الوسط وتوزيعه تحته */
enum class Lead { Side, Center }

/**
 * رسم المتصلين: خط ينساب، أو أعمدة آخرها «الآن»، أو شريط بحصة كل جهاز منهم، أو حلقة بهذه الحصص حول العدد ([Ring])،
 * أو حلقة بجانبه لهوتسبوت وPPPoE ([Split])، أو أيام الأسبوع بساعاتها تغمق مع الزحام ([Heat])،
 * أو أعمدة كل واحد داخل أنبوبه ([Capsules])، أو ثلاث حلقات بجانبه للأجهزة والمشتركين والكروت ([Rings])
 */
enum class Trace { Line, Bars, Capsules, Shares, Ring, Split, Rings, Heat }

/** الباقات في صفحة الكروت: مربعات متجاورة، أو بطاقات بعضها فوق بعض كالمحفظة، أو رزمة تُقلَّب وأولها أمامها، أو رزمة مائلة كمروحة، أو شرائط بعرض الصفحة، أو حلقات في بطاقة واحدة، أو الأغلى كبيرة والباقي صغير تحتها، أو واحدة في الوسط وأطراف جارتيها وتحتها نقاط، أو أعمدة تمتلئ بقدر كروتها، أو صفوف في بطاقة واحدة تحت عدد الكروت كلها */
enum class Pile { Tiles, Wallet, Deck, Fan, Strips, Rings, First, Slide, Levels, Bars }

/**
 * لوحة التصميم: لون بطاقة المتصلين الكبيرة، وبطاقات الباقات من الأغلى إلى الأرخص في الفاتح والداكن، وترتيب الرئيسية ([blocks]).
 * [flood]: لون البطاقة الكبيرة يملأ أعلى الشاشة من حافتها إلى حافتها، والرأس فوقه.
 * ومعه [head]: صفحة ملوّنة ثابتة خلف الرأس، وما بعد الأرقام على ورقة تصعد فوقها. وفي الداكن صفحة التصميم نفسها إن كانت ملوّنة.
 * [glass]: بطاقة المتصلين كبقية البطاقات بلا لون خاص بها.
 * [pills]: هوتسبوت وPPPoE كبسولتان تحت العدد في الوسط، وبدونها كلمتان بينهما خط.
 * [round]: الإجراءات السريعة دوائر كبقية أزرار التصميم، وبدونها مربعات بلونه.
 * [tabs]: رسوم المتصلين (يوم، وساعة، والسرعة) خيارات ظاهرة كلها فوق الرسم، وبدونها زر صغير يبدّلها. و[tabsFirst] فوق العدد في أعلى البطاقة. و[pick] لون المختار منها ثم لون كلمته.
 * [rim]: خط رفيع بهذه الألوان يدور حول بطاقة المتصلين الزجاجية.
 * [vivid]: بطاقات الأجهزة التي تُسحب بألوان الباقات. و[crown]: صفحة الكروت كالرئيسية، باقاتها على الصفحة الملوّنة وما بعدها على الورقة.
 */
@Immutable
class Board(
    val hero: Rich?, private val light: List<Rich>, private val dark: List<Rich>,
    val flood: Boolean = false, val blocks: List<Block> = listOf(Block.Bento, Block.Stopped, Block.Devices), val pile: Pile = Pile.Tiles,
    private val head: Mist? = null, val lead: Lead = Lead.Side, val pills: Boolean = false, val trace: Trace = Trace.Line, val glass: Boolean = false, val tabs: Boolean = false, val round: Boolean = false,
    val vivid: Boolean = false, val crown: Boolean = false, val tabsFirst: Boolean = false, val pick: List<Color> = emptyList(), val rim: List<Color> = emptyList(),
) {
    fun packs(dark: Boolean) = if (dark) this.dark else light

    /** بطاقات الباقات على الصفحة العادية. ما بطاقاته فاتحة لأنها على صفحته الملوّنة ([crown]) تأخذ هنا لون البطاقة الكبيرة */
    fun cards(dark: Boolean) = if (crown && hero != null) listOf(hero, Rich(hero.palette, hero.ramp), Rich(hero.palette, hero.ramp.reversed())) else packs(dark)

    /** بلا بطاقة كبيرة: الأرقام على الصفحة نفسها بين خطوط رفيعة، والرأس اسم بلا صورة، والأجهزة بلا أيقونات */
    val open get() = hero == null && !glass

    /** ما بعد الأرقام على ورقة */
    val sheet get() = head != null

    fun head(palette: Palette): Mist? = head?.let { palette.skin.mist?.takeIf { palette.dark } ?: it }
}

/**
 * تصميم كامل للتطبيق: ألوانه في كل وضع. وبلا [board] ترتيب الرئيسية والكروت الأصلي.
 * [splash] شاشة الإقلاع بلونه (صفر: الأصلية).
 */
@Immutable
class Design(
    val key: String, val name: String, val light: Palette, val dark: Palette, val black: Palette,
    val board: Board? = null, @param:StyleRes val splash: Int = 0,
) {
    override fun toString() = key
}

/** مكتبة التصاميم بترتيب عرضها: كل تصميم جديد يُضاف هنا */
object Designs {
    val Ice = Design("ice", "الجليدي", LightPalette, DarkPalette, BlackPalette)
    val Teal = Design("teal", "الفيروزي", TealLight, TealDark, TealBlack, TealBoard, R.style.Theme_Madix_Splash_Teal)

    val Ruby = Design("ruby", "الياقوتي", RubyLight, RubyDark, RubyBlack, RubyBoard, R.style.Theme_Madix_Splash_Ruby)

    val Violet = Design("violet", "الأرجواني", VioletLight, VioletDark, VioletBlack, VioletBoard, R.style.Theme_Madix_Splash_Violet)

    val Ivory = Design("ivory", "العاجي", IvoryLight, IvoryDark, IvoryBlack, IvoryBoard, R.style.Theme_Madix_Splash_Ivory)

    val Coral = Design("coral", "المرجاني", CoralLight, CoralDark, CoralBlack, CoralBoard, R.style.Theme_Madix_Splash_Coral)

    val Lavender = Design("lavender", "اللافندر", LavenderLight, LavenderDark, LavenderBlack, LavenderBoard, R.style.Theme_Madix_Splash_Lavender)

    val Mint = Design("mint", "النعناعي", MintLight, MintDark, MintBlack, MintBoard, R.style.Theme_Madix_Splash_Mint)
    val Crystal = Design("crystal", "الكريستالي", CrystalLight, CrystalDark, CrystalBlack, CrystalBoard, R.style.Theme_Madix_Splash_Crystal)
    val Frost = Design("frost", "الجليدي العادي", FrostLight, FrostDark, FrostBlack, FrostBoard, R.style.Theme_Madix_Splash_Frost)

    val Peach = Design("peach", "الخوخي", PeachLight, PeachDark, PeachBlack, PeachBoard, R.style.Theme_Madix_Splash_Peach)
    val Fuchsia = Design("fuchsia", "الفوشيا", FuchsiaLight, FuchsiaDark, FuchsiaBlack, FuchsiaBoard, R.style.Theme_Madix_Splash_Fuchsia)
    val Honey = Design("honey", "العسلي", HoneyLight, HoneyDark, HoneyBlack, HoneyBoard, R.style.Theme_Madix_Splash_Honey)
    val Candy = Design("candy", "الوردي السماوي", CandyLight, CandyDark, CandyBlack, CandyBoard, R.style.Theme_Madix_Splash_Candy)
    val Azure = Design("azure", "اللازوردي", AzureLight, AzureDark, AzureBlack, AzureBoard, R.style.Theme_Madix_Splash_Azure)
    val Berry = Design("berry", "التوتي", BerryLight, BerryDark, BerryBlack, BerryBoard, R.style.Theme_Madix_Splash_Berry)
    val Opal = Design("opal", "الأوبال الأسود", OpalLight, OpalDark, OpalBlack, OpalBoard, R.style.Theme_Madix_Splash_Opal)

    val all = listOf(Ice, Teal, Ruby, Violet, Ivory, Coral, Lavender, Mint, Crystal, Frost, Peach, Fuchsia, Honey, Candy, Azure, Berry, Opal)

    /** تصميم محفوظ باسمه؛ وما لم يعد موجوداً يعود إلى الأول */
    fun of(key: String?): Design = all.firstOrNull { it.key == key } ?: Ice
}

val LocalDesign = staticCompositionLocalOf { Designs.Ice }

// ---------------------------------------------------------------------
// الفيروزي: صفحة فاتحة وبطاقات بيضاء بظل ناعم، وفيروزي عميق لما يبرز
// ---------------------------------------------------------------------

private val TealInk = Color(0xFF053238)

private val TealLightSkin = Skin(
    past = 0.8f,
    action = listOf(Color(0xFF0C7D85), Color(0xFF07595F)),
    deep = Color(0xFF0A666D),
    ground = Color(0xFFDDEEEE),
    cast = Color(0xFF07616A),
    well = Color(0x0A06383E),
    said = listOf(Color(0xFF0C7D85), Color(0xFF07595F)),
    heat = listOf(Color(0x1F0B737B), Color(0xFF29A3A6), Color(0xFF043A42)),
    series = listOf(0xFF0E8A92, 0xFFD98A0F, 0xFF2676ED, 0xFF8A5B00, 0xFF7946EB, 0xFFE62E4C).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF1CB1B1), bottom = Color(0xFF07616A), shine = Color(0x99B9F6F0), rim = Color(0xFF8CE3DD),
        far = Color(0xFF07616A), near = Color(0xFF053238), pool = Color(0xFF16A0A4), spill = Color(0xFF7FD9D6),
    ),
    pulse = PulseInk(from = Color(0xFF3DB5B3), deep = Color(0xFF0A666D), fill = Color(0xFF16A0A4), core = Color.White),
    solid = Solid(
        card = Color.White, inner = Color(0xFFF0F6F6), lit = Color(0xFFE1F2F1), thumb = Color.White, bar = Color.White, line = Color.Transparent,
        shade = TealInk, shadeAlpha = 0.34f, cover = 0.34f, dusk = Color(0x290A5A61),
    ),
)

private val TealDarkSkin = Skin(
    past = 0.8f,
    action = listOf(Color(0xFF12858B), Color(0xFF0A5E65)),
    deep = Color(0xFF7ADEDA),
    ground = Color(0xFF245359),
    cast = Color(0xFF010C0E),
    well = Color(0x29000000),
    said = listOf(Color(0xFF118389), Color(0xFF0A5E65)),
    heat = listOf(Color(0x1FFFFFFF), Color(0xFF1F9297), Color(0xFFD6FBF7)),
    series = listOf(0xFF17A2A6, 0xFFCF9128, 0xFF4E8FF0, 0xFFB07A2C, 0xFF9A6BFF, 0xFFE8607A).map { Color(it) },
    orb = OrbInk(
        top = Color(0xFF27C0BF), bottom = Color(0xFF0A6D75), shine = Color(0x80B9F6F0), rim = Color(0xFF7FDAD5),
        far = Color(0xFF000708), near = Color(0xFF01171A), pool = Color(0xFF17A0A3), spill = Color(0xFF2FB6B5),
    ),
    pulse = PulseInk(from = Color(0xFF1FA3A5), deep = Color(0xFF9AF0EA), fill = Color(0xFF21A6A8), core = Color(0xFF0B2327)),
    solid = Solid(
        card = Color(0xFF0E272B), inner = Color(0xFF17363B), lit = Color(0xFF1D444A), thumb = Color(0xFF2A5960), bar = Color(0xFF123237), line = Color(0x1AD2FFFB),
        shade = Color.Black, shadeAlpha = 0.55f, cover = 0.34f, dusk = Color(0x66000708),
    ),
)

private val TealLight = Palette(
    dark = false,
    bg = Color(0xFFEEF4F4),
    bgDeep = Color(0xFFE3EDED),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFF0F6F6),
    glass = Color(0xFFFFFFFF),
    stroke = Color(0x1F0A4F55),
    strokeStrong = Color(0x400A4F55),
    text = Color(0xFF06282D),
    textDim = Color(0xFF47636A),
    textFaint = Color(0xFF4C676D),
    primary = Color(0xFF096970),
    accent = Color(0xFF0B6A8C),
    success = Color(0xFF0F7044),
    warning = Color(0xFF8A5000),
    danger = Color(0xFFB3261E),
    info = Color(0xFF115E9E),
    violet = Color(0xFF6339B8),
    glow = Color(0xFF16A0A4),
    raised = Color(0xFFFFFFFF),
    track = Color(0x260B737B),
    skin = TealLightSkin,
)

private val TealDark = Palette(
    dark = true,
    bg = Color(0xFF06181B),
    bgDeep = Color(0xFF041113),
    surface = Color(0xFF12323A),
    surfaceHigh = Color(0xFF17363B),
    glass = Color(0xFF17363B),
    stroke = Color(0x1FD2FFFB),
    strokeStrong = Color(0x3DD2FFFB),
    text = Color(0xFFE9F7F6),
    textDim = Color(0xFFBAD2D3),
    textFaint = Color(0xFF9DB8BA),
    primary = Color(0xFF7ADEDA),
    accent = Color(0xFF85CDF3),
    success = Color(0xFF6ADFA8),
    warning = Color(0xFFFFC86B),
    danger = Color(0xFFFFA59E),
    info = Color(0xFF97CBFF),
    violet = Color(0xFFCDBFFF),
    glow = Color(0xFF17A0A3),
    raised = Color(0xFF112E33),
    track = Color(0x24D2FFFB),
    skin = TealDarkSkin,
)

private val TealBlack = TealDark.copy(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF000000),
    raised = Color(0xFF0D2124),
)

/** ألوان بطاقة بارزة: لونها وظلها، وما يُكتب عليها. وما يُضغط فوقها طبقة شفافة من لون الكتابة، و[action] ما يلمع عليها */
internal fun Palette.on(
    card: Color, text: Color, dim: Color, shade: Color, shadeAlpha: Float, pulse: PulseInk = skin.pulse, action: List<Color> = skin.action,
): Palette = copy(
    text = text, textDim = dim, textFaint = dim, primary = text, stroke = text.copy(alpha = 0.14f), strokeStrong = text.copy(alpha = 0.34f), raised = card,
    skin = Skin(
        action, text, card, skin.cast, skin.well, skin.said, skin.heat, skin.series, skin.orb, pulse,
        Solid(
            card = card, inner = text.copy(alpha = 0.12f), lit = text.copy(alpha = 0.18f), thumb = text.copy(alpha = 0.26f), bar = card, line = Color.Transparent,
            shade = shade, shadeAlpha = shadeAlpha, cover = 0.3f, dusk = Color.Transparent,
        ),
    ),
)

private val Deep = TealDark.on(
    card = Color(0xFF064A52), text = Color.White, dim = Color(0xFFEAFBF9), shade = Color(0xFF03343B), shadeAlpha = 0.62f,
    pulse = PulseInk(from = Color(0xFF8FE3DC), deep = Color.White, fill = Color(0xFFD6FFFA), core = Color(0xFF066068)),
)

/** البطاقة الداكنة بلا ظلها الملوّن: لا يُرى على خلفية داكنة */
private val DeepNight = TealDark.on(card = Color(0xFF064A52), text = Color.White, dim = Color(0xFFEAFBF9), shade = Color.Black, shadeAlpha = 0.5f)

private val TealBoard = Board(
    hero = Rich(Deep, listOf(Color(0xFF0A7079), Color(0xFF03343B)), glow = Color(0xFF29BDB7), spill = Color(0xFF0F8FA6), grain = 0.16f),
    light = listOf(
        Rich(Deep, listOf(Color(0xFF0B7A82), Color(0xFF043A42)), glow = Color(0xFF29BDB9), grain = 0.16f),
        Rich(TealLight.on(Color(0xFF3FB1B0), Color(0xFF04292E), Color(0xFF04292E), TealInk, 0.36f), listOf(Color(0xFF55C5C2), Color(0xFF2BA3A6))),
        Rich(TealLight.on(Color(0xFFB4E1DF), Color(0xFF06282D), Color(0xFF17454B), TealInk, 0.30f), listOf(Color(0xFFC9ECEA), Color(0xFF9FD6D4))),
        Rich(TealLight.on(Color.White, Color(0xFF06282D), Color(0xFF47636A), TealInk, 0.34f), listOf(Color.White, Color.White)),
    ),
    dark = listOf(
        Rich(DeepNight, listOf(Color(0xFF0B7A82), Color(0xFF043A42)), glow = Color(0xFF29BDB9), grain = 0.16f),
        Rich(TealDark.on(Color(0xFF155F66), Color.White, Color(0xFFDDF3F1), Color.Black, 0.5f), listOf(Color(0xFF1A737A), Color(0xFF0F4C53))),
        Rich(TealDark.on(Color(0xFF12414A), Color(0xFFE9F7F6), Color(0xFFC3DCDC), Color.Black, 0.5f), listOf(Color(0xFF184B52), Color(0xFF10363C))),
        Rich(TealDark, listOf(Color(0xFF0E272B), Color(0xFF0E272B))),
    ),
)

// ---------------------------------------------------------------------
// بطاقات الصفحات التعريفية بلون الجليدي
// ---------------------------------------------------------------------

private val Royal = DarkPalette.on(
    card = Color(0xFF123F9E), text = Color.White, dim = Color(0xFFE3EEFF), shade = Color(0xFF0A2C78), shadeAlpha = 0.6f,
    pulse = PulseInk(from = Color(0xFF9CC8FF), deep = Color.White, fill = Color(0xFFDCEBFF), core = Color(0xFF1B55C8)),
)

internal val IceNightCards = listOf(
    Rich(Royal, listOf(Color(0xFF2560DC), Color(0xFF0B2A78)), glow = Color(0xFF3FC4F2), grain = 0.12f),
    Rich(Royal, listOf(Color(0xFF3A6DC4), Color(0xFF234A92))),
    Rich(Royal, listOf(Color(0xFF34548C), Color(0xFF21396A))),
)

internal val IceCards = listOf(
    Rich(Royal, listOf(Color(0xFF2560DC), Color(0xFF0B2A78)), glow = Color(0xFF3FC4F2), grain = 0.12f),
    Rich(LightPalette.on(Color(0xFF7FB4FA), Color(0xFF07214F), Color(0xFF0F2F66), Color(0xFF0A3278), 0.36f), listOf(Color(0xFF9CC9FF), Color(0xFF6BA3F2))),
    Rich(LightPalette.on(Color(0xFFD3E7FF), Color(0xFF07214F), Color(0xFF23446F), Color(0xFF0A3278), 0.30f), listOf(Color(0xFFE6F2FF), Color(0xFFBBD8FB))),
)
