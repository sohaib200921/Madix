package com.madixnexus.android.ui.screens.auth

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.madixnexus.android.BuildConfig
import com.madixnexus.android.R
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.BioResult
import com.madixnexus.android.core.Biometric
import com.madixnexus.android.core.Launch
import com.madixnexus.android.core.LoginOutcome
import com.madixnexus.android.core.latin
import com.madixnexus.android.core.net.Endpoint
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.NetworkChoice
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.findActivity
import com.madixnexus.android.ui.components.motionAllowed
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import java.time.Year
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * شاشة الدخول كما في تصميم Madix Nexus:
 * النموذج في جهة، ولوحة المدينة بشبكتها المضيئة في الجهة الأخرى (وفي أعلى الشاشة حين تضيق).
 * الألوان والخطوط والمقاسات والحركة منقولة من ملف التصميم نفسه، وتتبع الوضع الفاتح أو الداكن للتطبيق.
 * لغة هذه الشاشة وحدها تتبدّل بين العربية والإنجليزية، ورسائل الخادم تصل بنفس اللغة.
 */

private enum class Step { Credentials, Choose, Code }

/** قائمة الشبكات تبقى بعد تدوير الشاشة، كالخطوة نفسها */
private val NetworksSaver = Saver<List<NetworkChoice>, String>(
    save = { AppJson.encodeToString(ListSerializer(NetworkChoice.serializer()), it) },
    restore = { AppJson.decodeFromString(ListSerializer(NetworkChoice.serializer()), it) },
)

// ---------------------------------------------------------------------
// ألوان التصميم
// ---------------------------------------------------------------------

@Immutable
private class Ink(
    val surface: Color, val ink: Color, val text: Color, val muted: Color, val icon: Color, val hint: Color,
    val border: Color, val hover: Color, val accent: Color, val accentHover: Color, val error: Color, val tick: Color,
)

private val LightInk = Ink(
    surface = Color(0xFFFFFFFF), ink = Color(0xFF101D38), text = Color(0xFF293650), muted = Color(0xFF63718B),
    icon = Color(0xFF7A89A4), hint = Color(0xFF73819A), border = Color(0xFFD9E0EC), hover = Color(0xFFF1F6FF),
    accent = Color(0xFF145EF5), accentHover = Color(0xFF074BD7), error = Color(0xFFC02F4C), tick = Color(0xFFC0C9D9),
)

private val DarkInk = Ink(
    surface = Color(0xFF0E172B), ink = Color(0xFFF4F8FF), text = Color(0xFFDAE4F8), muted = Color(0xFFA3B1CD),
    icon = Color(0xFFA3B4D2), hint = Color(0xFF95A5BF), border = Color(0xFF33445E), hover = Color(0xFF192843),
    accent = Color(0xFF73ADFF), accentHover = Color(0xFFA5CEFF), error = Color(0xFFFF8CA4), tick = Color(0xFF50617C),
)

/** الانتقال بين الوضعين يتدرّج بهدوء بدل القفز */
@Composable
private fun rememberInk(dark: Boolean): Ink {
    val to = if (dark) DarkInk else LightInk
    val spec = tween<Color>(320)
    return Ink(
        surface = animateColorAsState(to.surface, spec, label = "surface").value,
        ink = animateColorAsState(to.ink, spec, label = "ink").value,
        text = animateColorAsState(to.text, spec, label = "text").value,
        muted = animateColorAsState(to.muted, spec, label = "muted").value,
        icon = animateColorAsState(to.icon, spec, label = "icon").value,
        hint = animateColorAsState(to.hint, spec, label = "hint").value,
        border = animateColorAsState(to.border, spec, label = "border").value,
        hover = animateColorAsState(to.hover, spec, label = "hover").value,
        accent = animateColorAsState(to.accent, spec, label = "accent").value,
        accentHover = animateColorAsState(to.accentHover, spec, label = "accentHover").value,
        error = animateColorAsState(to.error, spec, label = "error").value,
        tick = animateColorAsState(to.tick, spec, label = "tick").value,
    )
}

private val Checked = Color(0xFF1866FA)
private val Night = Color(0xFF0C359C)

// ---------------------------------------------------------------------
// الخطوط: Manrope للاتيني و Alexandria للعربي، بالأوزان نفسها في التصميم
// ---------------------------------------------------------------------

private val W350 = FontWeight(350)
private val W550 = FontWeight(550)
private val W650 = FontWeight(650)

private val LatinFace: FontFamily by lazy {
    FontFamily(
        Font(R.font.manrope_regular, FontWeight.Normal), Font(R.font.manrope_medium, FontWeight.Medium),
        Font(R.font.manrope_semibold, FontWeight.SemiBold), Font(R.font.manrope_bold, FontWeight.Bold),
        Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
    )
}

private val ArabicFace: FontFamily by lazy {
    FontFamily(
        Font(R.font.alexandria_w350, W350), Font(R.font.alexandria_regular, FontWeight.Normal), Font(R.font.alexandria_medium, FontWeight.Medium),
        Font(R.font.alexandria_w550, W550), Font(R.font.alexandria_semibold, FontWeight.SemiBold), Font(R.font.alexandria_w650, W650),
        Font(R.font.alexandria_bold, FontWeight.Bold),
    )
}

private fun Char.isArabic() = this in '\u0600'..'\u06FF' || this in '\u0750'..'\u077F' || this in '\uFB50'..'\uFDFF' || this in '\uFE70'..'\uFEFF'

/** الخط المناسب لنص كتبه المستخدم: العربي بخطه واللاتيني بخطه */
private fun faceFor(text: String): FontFamily = if (text.any { it.isArabic() }) ArabicFace else LatinFace

/** نمط نص بارتفاع سطر كما في CSS (المسافة موزعة فوق السطر وتحته بالتساوي) */
private fun textStyle(family: FontFamily, size: Float, weight: FontWeight, color: Color, line: Float = 1.3f, spacing: Float = 0f) = TextStyle(
    fontFamily = family, fontSize = size.sp, fontWeight = weight, color = color, lineHeight = (size * line).sp,
    letterSpacing = spacing.em, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

// ---------------------------------------------------------------------
// النصوص بالعربية والإنجليزية
// ---------------------------------------------------------------------

private class Copy(
    val en: Boolean,
    val title: String, val intro: String, val signIn: String, val noAccount: String, val signup: String,
    val username: String, val usernameHint: String, val password: String, val passwordHint: String,
    val forgot: String, val remember: String, val darkMode: String, val lightMode: String,
    val showPassword: String, val hidePassword: String, val switchTo: String,
    val slides: List<Pair<String, String>>,
    val chooseTitle: String, val chooseIntro: String, val owner: String, val suspended: String,
    val codeTitle: String, val codeIntro: String, val codeLabel: String, val verify: String, val back: String,
    val bio: String, val bioPrompt: String, val bioFailed: String,
) {
    val face: FontFamily get() = if (en) LatinFace else ArabicFace

    fun style(size: Float, weight: FontWeight, color: Color, line: Float = 1.3f, spacing: Float = 0f) = textStyle(face, size, weight, color, line, spacing)

    /** رسائل التطبيق نفسه (لا الخادم) بلغة الشاشة */
    fun say(message: String, fallback: String? = null): String {
        if (!en) return message
        Errors[message]?.let { return it }
        return if (fallback != null && message.any { it.isArabic() }) fallback else message
    }

    private companion object {
        val Errors = mapOf(
            "تعذّر الاتصال بالخادم" to "Can’t reach the server.",
            "يحتاج النظام على الخادم إلى تحديث." to "The server needs an update.",
            "رد غير متوقع من الخادم." to "Unexpected response from the server.",
            "حدث خطأ في الخادم." to "Something went wrong on the server.",
            "عنوان الخادم غير صالح." to "Invalid server address.",
            "محاولات كثيرة. حاول بعد قليل." to "Too many attempts. Try again shortly.",
            "تعذّر تنفيذ الطلب." to "The request couldn’t be completed.",
            "تعذّر فتح المتصفح." to "Couldn’t open the browser.",
            "سجّل الدخول بكلمة المرور." to "Sign in with your password.",
            "حدث خطأ غير متوقع." to "Something went wrong.",
            HelloChanged to "Your device fingerprints changed. Sign in with your password, then turn fingerprint sign-in on again.",
        )
    }
}

private const val HelloChanged = "تغيّرت بصمات الجهاز. سجّل الدخول بكلمة المرور ثم فعّل البصمة من جديد."

private val Arabic = Copy(
    en = false,
    title = "مرحبًا بعودتك", intro = "سجّل الدخول إلى حسابك لإدارة شبكتك", signIn = "تسجيل الدخول",
    noAccount = "ليس لديك حساب؟", signup = "أنشئ حسابًا جديدًا",
    username = "اسم المستخدم", usernameHint = "أدخل اسم المستخدم", password = "كلمة المرور", passwordHint = "أدخل كلمة المرور",
    forgot = "نسيت كلمة المرور؟", remember = "تذكّرني", darkMode = "الوضع الليلي", lightMode = "الوضع النهاري",
    showPassword = "إظهار كلمة المرور", hidePassword = "إخفاء كلمة المرور", switchTo = "English",
    slides = listOf(
        "شبكتك، تحت سيطرتك" to "راقب الأداء وأدِر جميع أجهزتك من مكان واحد",
        "أداء الشبكة بلمحة" to "تتبّع حركة البيانات واكتشف أي تباطؤ في الاتصال",
        "إدارة أسهل للمشتركين" to "تابع اشتراكات العملاء ومواعيد التجديد من لوحة واحدة",
    ),
    chooseTitle = "اختر الشبكة", chooseIntro = "حسابك مرتبط بأكثر من شبكة", owner = "مالك", suspended = "موقوفة",
    codeTitle = "رمز التحقق", codeIntro = "الرمز المكوّن من ستة أرقام في تطبيق المصادقة", codeLabel = "الرمز", verify = "تحقق",
    back = "العودة إلى تسجيل الدخول",
    bio = "الدخول بالبصمة", bioPrompt = "الدخول بالبصمة", bioFailed = "",
)

private val English = Copy(
    en = true,
    title = "Welcome back", intro = "Sign in to your account to manage your network.", signIn = "Sign in",
    noAccount = "Don’t have an account?", signup = "Create an account",
    username = "Username", usernameHint = "Enter your username", password = "Password", passwordHint = "Enter your password",
    forgot = "Forgot password?", remember = "Remember me", darkMode = "Dark mode", lightMode = "Light mode",
    showPassword = "Show password", hidePassword = "Hide password", switchTo = "العربية",
    slides = listOf(
        "Your network, your control" to "Monitor performance and manage all your devices in one place.",
        "Performance at a glance" to "Track traffic and spot slow connections as they happen.",
        "Manage your subscribers" to "Check plans and renewal dates from a single dashboard.",
    ),
    chooseTitle = "Choose a network", chooseIntro = "Your account has more than one network.", owner = "Owner", suspended = "Suspended",
    codeTitle = "Verification code", codeIntro = "The six-digit code from your authenticator app.", codeLabel = "Code", verify = "Verify",
    back = "Back to sign in",
    bio = "Sign in with fingerprint", bioPrompt = "Sign in with fingerprint", bioFailed = "Fingerprint sign-in didn’t complete.",
)

// ---------------------------------------------------------------------
// المقاسات: نفس قواعد التصميم لكل عرض وارتفاع
// ---------------------------------------------------------------------

private fun clamp(low: Float, value: Float, high: Float) = value.coerceIn(low, high)

private class Metrics(width: Dp, height: Dp, safeTop: Dp, safeBottom: Dp) {
    val vw = width.value / 100f
    val vh = height.value / 100f
    val viewport = height

    /** العرض الواسع: النموذج بجانب اللوحة */
    val wide = width.value >= 821f
    private val mid = wide && width.value <= 1090f
    private val short = wide && height.value <= 760f
    private val phoneShort = !wide && height.value <= 740f
    private val tiny = width.value <= 365f
    val tablet = !wide && width.value >= 550f && !phoneShort
    val flat = !wide && width.value >= 500f && phoneShort

    val formShare = if (mid) 0.52f else 0.5f
    val gutter = when {
        tiny -> 18f
        !wide -> clamp(23f, 6.5f * vw, 56f)
        mid -> 32f
        else -> clamp(38f, 3.8f * vw, 84f)
    }.dp
    val fieldH = when {
        wide -> if (short) 52f else 56f
        phoneShort -> 49f
        else -> 54f
    }.dp
    val radius = (if (wide) 13f else 12f).dp

    // لوحة المدينة
    val inset = clamp(16f, 1.55f * vw, 30f).dp
    val sceneRadius = clamp(24f, 2.1f * vw, 38f).dp
    val headerH = when {
        phoneShort -> clamp(166f, 27.5f * vh, 204f)
        tablet -> clamp(264f, 34f * vh, 435f)
        else -> clamp(200f, 30f * vh, 405f)
    }.dp
    val captionBottom = (if (short) 22f else clamp(32f, 5.5f * vh, 84f)).dp
    val captionInset = (if (mid) 15f else 22f).dp
    val slideTitle = if (short) clamp(25f, 2.4f * vw, 32f) else clamp(26f, 2.47f * vw, 44f)
    val slideText = if (short) 15f else clamp(14f, 1.2f * vw, 20f)
    val slideGap = (if (short) 4f else 8f).dp
    val dotsGap = (if (short) 12f else 20f).dp

    // الشريط العلوي
    val topPad = when {
        wide -> if (short) 26f else clamp(28f, 4.9f * vh, 60f)
        phoneShort -> max(14f, safeTop.value)
        else -> max(21f, safeTop.value)
    }.dp
    val brandSize = when {
        wide -> if (mid) 21f else clamp(22f, 1.85f * vw, 30f)
        tiny -> 18f
        else -> clamp(20f, 5.4f * vw, 24f)
    }
    val brandGap = (if (wide) (if (mid) 9f else 12f) else if (tiny) 7f else 9f).dp
    val logo = when {
        wide -> if (short) 43f else if (mid) 40f else clamp(44f, 3.35f * vw, 54f)
        tiny -> 34f
        else -> 39f
    }.dp
    val prefGap = (if (wide) (if (mid) 6f else 12f) else if (tiny) 0f else 4f).dp
    val prefSize = (if (wide) 42f else 38f).dp
    val prefPad = (if (wide) 9f else if (tiny) 5f else 7f).dp
    val prefInner = (if (wide) 8f else 6f).dp
    val prefFont = if (wide && !mid) 14f else 13f
    val separator = (if (wide) (if (mid) 15f else 18f) else 14f).dp
    val showSeparator = !tiny

    // النموذج
    val mainTop = (if (wide) (if (short) 28f else 44f) else if (phoneShort) 22f else clamp(26f, 4.5f * vh, 50f)).dp
    val mainBottom = (if (wide) (if (short) 28f else 44f) else if (phoneShort) 22f else 34f).dp
    val authWidth = (if (wide) clamp(420f, 31f * vw, 484f) else 460f).dp
    val h1 = when {
        wide -> if (short) 32f else if (mid) 30f else clamp(33f, 2.56f * vw, 42f)
        phoneShort -> 26f
        else -> clamp(28f, 7f * vw, 34f)
    }
    val intro = if (wide) 15f else if (tiny) 12.5f else 14f
    val introGap = (if (wide && !short) 6f else 4f).dp
    val formGap = (if (wide) (if (short) 26f else 34f) else if (phoneShort) 18f else 26f).dp
    val fieldGap = (if (wide) (if (short) 17f else 22f) else if (phoneShort) 12f else 18f).dp
    val labelGap = (if (wide) 9f else if (phoneShort) 6f else 7f).dp
    val inputGap = (if (wide) 12f else 10f).dp
    val inputStart = (if (wide) 17f else 14f).dp
    val inputFont = if (wide) 15f else 16f
    val optionsGap = (if (wide) (if (short) 14f else 17f) else if (phoneShort) 12f else 15f).dp
    val options = if (tiny) 12.5f else 13.5f
    val primaryGap = (if (wide) (if (short) 22f else 27f) else if (phoneShort) 16f else 22f).dp
    val alternateGap = (if (wide) (if (short) 22f else 28f) else if (phoneShort) 17f else 24f).dp
    val alternate = if (tiny) 12.5f else 14f

    // التذييل
    val footerBottom = when {
        wide -> if (short) 24f else clamp(28f, 4.4f * vh, 54f)
        phoneShort -> 16f
        else -> max(22f, safeBottom.value)
    }.dp
    val footer = if (wide) 13f else 12f
}

// ---------------------------------------------------------------------
// أيقونات التصميم (خط بعرض 1.75 على شبكة 24)
// ---------------------------------------------------------------------

private fun glyph(name: String, width: Float, vararg paths: String): ImageVector = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
    for (p in paths) {
        addPath(
            pathData = addPathNodes(p), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
    }
}.build()

private object Glyph {
    val Globe by lazy { glyph("globe", 1.75f, "M2.8 12a9.2 9.2 0 1 0 18.4 0a9.2 9.2 0 1 0-18.4 0", "M8 12a4 9.2 0 1 0 8 0a4 9.2 0 1 0-8 0", "M3 12h18") }
    val Moon by lazy { glyph("moon", 1.75f, "M20.9 13.2A9 9 0 0 1 10.8 3.1a9.1 9.1 0 1 0 10.1 10.1Z") }
    val Sun by lazy {
        glyph("sun", 1.75f, "M7.9 12a4.1 4.1 0 1 0 8.2 0a4.1 4.1 0 1 0-8.2 0", "M12 1.8v2M12 20.2v2M1.8 12h2m16.4 0h2M4.8 4.8l1.4 1.4m11.6 11.6 1.4 1.4m0-14.4-1.4 1.4M6.2 17.8l-1.4 1.4")
    }
    val User by lazy { glyph("user", 1.75f, "M7.9 7.5a4.1 4.1 0 1 0 8.2 0a4.1 4.1 0 1 0-8.2 0", "M4.7 20.6a7.3 6.3 0 0 1 14.6 0") }
    val Lock by lazy { glyph("lock", 1.75f, "M7.3 10.1h9.4a3 3 0 0 1 3 3v5a3 3 0 0 1-3 3h-9.4a3 3 0 0 1-3-3v-5a3 3 0 0 1 3-3z", "M7.5 10V7.2a4.5 4.5 0 1 1 9 0V10M12 14.45v2.3") }
    val Eye by lazy { glyph("eye", 1.75f, "M2 12S5.35 5 12 5s10 7 10 7-3.35 7-10 7S2 12 2 12Z", "M8.85 12a3.15 3.15 0 1 0 6.3 0a3.15 3.15 0 1 0-6.3 0") }
    val Blind by lazy {
        glyph("blind", 1.75f, "M3 3l18 18M9.8 5.25A10 10 0 0 1 12 5c6.65 0 10 7 10 7a17.5 17.5 0 0 1-2.7 3.75M6.3 6.85C3.45 8.85 2 12 2 12s3.35 7 10 7a10.8 10.8 0 0 0 5.6-1.75M9.8 9.8a3.11 3.11 0 0 0 4.4 4.4")
    }
    val Arrow by lazy { glyph("arrow", 2.1f, "M20 12H4m7-7-7 7 7 7") }
    val Tick by lazy { glyph("tick", 3f, "m5 12 4.5 4.5L19 7") }
    val Info by lazy { glyph("info", 1.75f, "M2.6 12a9.4 9.4 0 1 0 18.8 0a9.4 9.4 0 1 0-18.8 0", "M12 11v5M12 7.5v.2") }
}

// ---------------------------------------------------------------------
// الشاشة
// ---------------------------------------------------------------------

@Composable
fun LoginScreen() {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val copy = if (s.loginLang == "en") English else Arabic
    val dark = Theme.c.dark
    val ink = rememberInk(dark)

    var username by rememberSaveable { mutableStateOf(s.lastUsername) }
    var password by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var keep by rememberSaveable { mutableStateOf(s.remember) }
    var step by rememberSaveable { mutableStateOf(Step.Credentials) }
    var networks by rememberSaveable(stateSaver = NetworksSaver) { mutableStateOf(emptyList()) }
    var tenant by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var userMissing by remember { mutableStateOf(false) }
    var passMissing by remember { mutableStateOf(false) }
    var serverSheet by remember { mutableStateOf(false) }
    var slide by rememberSaveable { mutableIntStateOf(0) }
    val userFocus = remember { FocusRequester() }
    val passFocus = remember { FocusRequester() }
    val bio = s.bio
    val bioUsable = bio != null && Biometric.available(context)
    // رابط «نسيت كلمة المرور؟» يظهر فقط حين تكون الاستعادة متاحة على الخادم
    val forgot by produceState(false, s.server) {
        value = runCatching { app.repo.info(Endpoint(s.server, null, null), root = true).forgot }.getOrDefault(false)
    }

    fun fail(message: String, fallback: String? = null) {
        error = copy.say(message, fallback)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun handle(o: LoginOutcome) {
        when (o) {
            LoginOutcome.Success -> { password = ""; code = "" }
            is LoginOutcome.Choose -> { networks = o.networks; step = Step.Choose; error = null }
            is LoginOutcome.TwoFactor -> {
                // رسالة الخادم الأولى للتطبيقات القديمة التي لا حقل فيها للرمز، فلا تُعرض هنا
                if (step == Step.Code && code.isNotEmpty()) fail(o.message) else error = null
                code = ""; step = Step.Code
            }
            is LoginOutcome.Failure -> fail(o.message)
        }
    }

    fun submit() {
        if (busy) return
        userMissing = username.isBlank()
        passMissing = password.isBlank()
        if (userMissing || passMissing) {
            val _ = runCatching { if (userMissing) userFocus.requestFocus() else passFocus.requestFocus() }
            return
        }
        focus.clearFocus()
        busy = true; error = null
        scope.launch {
            handle(app.auth.login(s.server, username, password, tenant, code.takeIf { step == Step.Code && it.isNotBlank() }, keep, s.loginLang))
            busy = false
        }
    }

    fun biometric() {
        val record = bio ?: return
        if (busy) return
        val activity = context.findActivity() ?: return
        scope.launch {
            val cipher = app.auth.bioCipher()
            if (cipher == null) {
                app.auth.disableBiometric()
                fail(HelloChanged)
                return@launch
            }
            when (val r = Biometric.prompt(activity, copy.bioPrompt, record.name.ifBlank { record.username }, cipher)) {
                is BioResult.Ok -> {
                    busy = true; error = null
                    handle(app.auth.biometricLogin(r.cipher ?: cipher, keep, s.loginLang))
                    busy = false
                }
                is BioResult.Error -> fail(r.message, copy.bioFailed)
                BioResult.Cancelled -> Unit
            }
        }
    }

    fun backToCredentials() {
        step = Step.Credentials; tenant = null; code = ""; error = null
    }

    LaunchedEffect(bioUsable) {
        if (bioUsable && !app.auth.manualLogout) biometric()
    }
    // زر الرجوع في الهاتف يعود إلى أول خطوة بدل إغلاق التطبيق
    BackHandler(step != Step.Credentials) { if (!busy) backToCredentials() }

    CompositionLocalProvider(LocalLayoutDirection provides if (copy.en) LayoutDirection.Ltr else LayoutDirection.Rtl) {
        BoxWithConstraints(Modifier.fillMaxSize().background(ink.surface)) {
            val outerWide = maxWidth.value >= 821f
            BoxWithConstraints(Modifier.fillMaxSize().then(if (outerWide) Modifier.wideSafe() else Modifier)) {
                val m = Metrics(maxWidth, maxHeight, safeTop(), safeBottom())
                val topBar = @Composable { onScene: Boolean ->
                    TopBar(
                        m, ink, copy, onScene, dark,
                        onLanguage = { scope.launch { app.session.setLoginLang(if (copy.en) "ar" else "en") }; error = null },
                        onTheme = { scope.launch { app.session.setTheme(if (dark) ThemeMode.Light else ThemeMode.Dark) } },
                        onServer = { serverSheet = true },
                    )
                }
                val form = @Composable {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn(tween(320, delayMillis = 90)) togetherWith fadeOut(tween(160)) using SizeTransform(clip = false) },
                        label = "step",
                    ) { st ->
                        Column(Modifier.fillMaxWidth()) {
                            when (st) {
                                Step.Credentials -> Credentials(
                                    m, ink, copy,
                                    username = username, onUsername = { username = it; userMissing = false; error = null },
                                    password = password, onPassword = { password = it; passMissing = false; error = null },
                                    userMissing = userMissing, passMissing = passMissing, userFocus = userFocus, passFocus = passFocus,
                                    keep = keep, onKeep = { keep = it }, forgot = forgot, busy = busy, bio = bioUsable, error = error,
                                    onForgot = { if (!Launch.web(context, s.server.trimEnd('/') + "/auth/forgot")) fail("تعذّر فتح المتصفح.") },
                                    onSubmit = ::submit, onBio = ::biometric,
                                    onSignup = { if (!Launch.web(context, BuildConfig.SIGNUP_URL)) fail("تعذّر فتح المتصفح.") },
                                )
                                Step.Choose -> Choose(m, ink, copy, networks, busy, error, onPick = { n -> tenant = n.slug; submit() }, onBack = ::backToCredentials)
                                Step.Code -> Code(
                                    m, ink, copy, code, { code = it; error = null }, busy, error,
                                    onSubmit = ::submit, onBack = ::backToCredentials,
                                )
                            }
                        }
                    }
                }
                val footer = @Composable { Footer(m, ink) }
                if (m.wide) {
                    WideLayout(m, ink, copy, slide, { slide = it }, topBar, form, footer)
                } else {
                    NarrowLayout(m, ink, topBar, form, footer)
                }
            }
        }
    }

    if (serverSheet) ServerSheet(s.server, onDismiss = { serverSheet = false }) { url ->
        scope.launch { app.session.setServer(url) }
        serverSheet = false
    }
}

/** العرض الواسع: النموذج في جهة البداية، واللوحة بزوايا مستديرة في الجهة الأخرى */
@Composable
private fun WideLayout(
    m: Metrics, ink: Ink, copy: Copy, slide: Int, onSlide: (Int) -> Unit,
    topBar: @Composable (Boolean) -> Unit, form: @Composable () -> Unit, footer: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(m.formShare).fillMaxHeight().keyboardPadding().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().heightIn(min = m.viewport)) {
                Box(Modifier.padding(top = m.topPad, start = m.gutter, end = m.gutter)) { topBar(false) }
                Box(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = m.gutter, vertical = m.mainTop),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.widthIn(max = m.authWidth).fillMaxWidth()) { form() }
                }
                footer()
            }
        }
        Box(
            Modifier
                .weight(1f - m.formShare)
                .fillMaxHeight()
                .padding(top = m.inset, bottom = m.inset, end = m.inset)
                .clip(RoundedCornerShape(m.sceneRadius))
                .background(Night),
        ) {
            Scene(Look.Wide, slide, Modifier.fillMaxSize())
            Caption(m, copy, slide, onSlide, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** العرض الضيق: اللوحة في الأعلى، والنموذج فوقها بزاويتين مستديرتين */
@Composable
private fun NarrowLayout(m: Metrics, ink: Ink, topBar: @Composable (Boolean) -> Unit, form: @Composable () -> Unit, footer: @Composable () -> Unit) {
    val look = when {
        m.flat -> Look.Flat
        m.tablet -> Look.Tablet
        else -> Look.Phone
    }
    Column(Modifier.fillMaxSize().keyboardPadding().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().heightIn(min = m.viewport)) {
            Box(Modifier.fillMaxWidth().height(m.headerH)) {
                // اللوحة تمتد تحت حافة النموذج المستديرة
                Box(Modifier.fillMaxWidth().overhang(m.headerH + 28.dp).background(Night)) {
                    Scene(look, 0, Modifier.fillMaxSize())
                }
                Box(Modifier.padding(top = m.topPad, start = m.gutter, end = m.gutter - 8.dp)) { topBar(true) }
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(ink.surface)
                    .padding(start = m.gutter, end = m.gutter, top = m.mainTop, bottom = m.mainBottom),
                contentAlignment = if (m.tablet) Alignment.Center else Alignment.TopCenter,
            ) {
                Box(Modifier.widthIn(max = m.authWidth).fillMaxWidth()) { form() }
            }
            footer()
        }
    }
}

/** إطار بسماكة كسرية كما في CSS؛ إطار Compose يقرّب السماكة إلى بكسل كامل فيبدو أثقل */
private fun Modifier.fineBorder(width: Dp, color: Color, radius: Dp): Modifier = drawWithContent {
    drawContent()
    val w = width.toPx()
    drawRoundRect(color, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(max(radius.toPx() - w / 2, 0f)), style = Stroke(w))
}

/** يرسم المحتوى أطول من مكانه دون أن يغيّر مكانه (اللوحة تحت حافة النموذج) */
private fun Modifier.overhang(height: Dp): Modifier = layout { measurable, constraints ->
    val h = height.roundToPx()
    val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
    layout(placeable.width, constraints.maxHeight) { placeable.place(0, 0) }
}

// ---------------------------------------------------------------------
// الشريط العلوي
// ---------------------------------------------------------------------

@Composable
private fun TopBar(
    m: Metrics, ink: Ink, copy: Copy, onScene: Boolean, dark: Boolean,
    onLanguage: () -> Unit, onTheme: () -> Unit, onServer: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Brand(m, ink, onScene, onServer)
        Preferences(m, ink, copy, onScene, dark, onLanguage, onTheme)
    }
}

/** الشعار واسم المنتج؛ ضغطة مطوّلة على الشعار تفتح عنوان الخادم */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Brand(m: Metrics, ink: Ink, onScene: Boolean, onServer: () -> Unit) {
    val shape = RoundedCornerShape(29)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            loginMark(), "Madix Nexus",
            Modifier
                .size(m.logo)
                .then(
                    if (onScene) {
                        Modifier.drawBehind {
                            val w = 1.dp.toPx()
                            drawRoundRect(Color(0x40FFFFFF), Offset(-w, -w), Size(size.width + 2 * w, size.height + 2 * w), CornerRadius(size.width * 0.29f + w))
                        }
                    } else {
                        Modifier.cssShadow(Color(0x29185CF7), size = m.logo, radius = m.logo * 0.29f, y = 5.dp, blur = 14.dp)
                    },
                )
                .clip(shape)
                .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = onServer),
        )
        Spacer(Modifier.width(m.brandGap))
        val name = remember(onScene, ink.accent) {
            buildAnnotatedString {
                append("Madix ")
                withStyle(SpanStyle(color = if (onScene) Color.White else ink.accent)) { append("Nexus") }
            }
        }
        BasicText(
            name,
            style = textStyle(LatinFace, m.brandSize, FontWeight.ExtraBold, if (onScene) Color.White else ink.ink, 1.3f, -0.04f)
                .copy(textDirection = TextDirection.Ltr),
            maxLines = 1,
        )
    }
}

/** تبديل اللغة والوضع الليلي */
@Composable
private fun Preferences(m: Metrics, ink: Ink, copy: Copy, onScene: Boolean, dark: Boolean, onLanguage: () -> Unit, onTheme: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(m.prefGap)) {
            val language = @Composable {
                PrefButton(m, ink, onScene, copy.switchTo, onLanguage) { tint ->
                    Icon(Glyph.Globe, null, tint = tint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(m.prefInner))
                    BasicText(copy.switchTo, style = textStyle(if (copy.en) ArabicFace else LatinFace, m.prefFont, FontWeight.SemiBold, tint), maxLines = 1)
                }
            }
            val separator = @Composable {
                if (m.showSeparator) Box(Modifier.width(1.dp).height(m.separator).background(if (onScene) Color(0x54FFFFFF) else ink.border))
            }
            val theme = @Composable {
                PrefButton(m, ink, onScene, if (dark) copy.lightMode else copy.darkMode, onTheme) { tint ->
                    Crossfade(dark, animationSpec = tween(260), label = "theme") { d ->
                        Icon(if (d) Glyph.Sun else Glyph.Moon, null, tint = tint, modifier = Modifier.size(22.dp))
                    }
                }
            }
            if (copy.en) {
                theme(); separator(); language()
            } else {
                language(); separator(); theme()
            }
        }
    }
}

@Composable
private fun PrefButton(m: Metrics, ink: Ink, onScene: Boolean, label: String, onClick: () -> Unit, content: @Composable (Color) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val rest = if (onScene) Color.White else ink.text
    val tint by animateColorAsState(if (hovered && !onScene) ink.accent else rest, tween(180), label = "pref")
    val back by animateColorAsState(
        if (hovered) (if (onScene) Color(0x21FFFFFF) else ink.hover) else Color.Transparent, tween(180), label = "prefBack",
    )
    Row(
        Modifier
            .heightIn(min = m.prefSize)
            .widthIn(min = m.prefSize)
            .clip(RoundedCornerShape(11.dp))
            .background(back)
            .hoverable(interaction)
            .clickable(interaction, indication = null, role = Role.Button, onClickLabel = label, onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = m.prefPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) { content(tint) }
}

// ---------------------------------------------------------------------
// النموذج
// ---------------------------------------------------------------------

@Composable
private fun ColumnScope.Heading(m: Metrics, ink: Ink, copy: Copy, title: String, intro: String) {
    BasicText(title, style = copy.style(m.h1, if (copy.en) FontWeight.ExtraBold else FontWeight.Bold, ink.ink, 1.5f, if (copy.en) -0.042f else 0f))
    Spacer(Modifier.height(m.introGap))
    BasicText(intro, style = copy.style(m.intro, FontWeight.Normal, ink.muted, 1.85f))
    Spacer(Modifier.height(m.formGap))
}

@Composable
private fun ColumnScope.Credentials(
    m: Metrics, ink: Ink, copy: Copy,
    username: String, onUsername: (String) -> Unit, password: String, onPassword: (String) -> Unit,
    userMissing: Boolean, passMissing: Boolean, userFocus: FocusRequester, passFocus: FocusRequester,
    keep: Boolean, onKeep: (Boolean) -> Unit, forgot: Boolean, busy: Boolean, bio: Boolean, error: String?,
    onForgot: () -> Unit, onSubmit: () -> Unit, onBio: () -> Unit, onSignup: () -> Unit,
) {
    Heading(m, ink, copy, copy.title, copy.intro)
    FieldLabel(m, ink, copy, copy.username)
    InputBox(
        m, ink, copy, username, onUsername, Glyph.User, copy.usernameHint, userMissing, userFocus,
        imeAction = ImeAction.Next, onIme = { val _ = runCatching { passFocus.requestFocus() } },
    )
    FieldError(ink, copy, if (userMissing) copy.usernameHint else null)
    Spacer(Modifier.height(m.fieldGap))
    FieldLabel(m, ink, copy, copy.password)
    InputBox(
        m, ink, copy, password, onPassword, Glyph.Lock, copy.passwordHint, passMissing, passFocus,
        secret = true, imeAction = ImeAction.Done, onIme = onSubmit,
    )
    FieldError(ink, copy, if (passMissing) copy.passwordHint else null)
    Row(Modifier.fillMaxWidth().padding(top = m.optionsGap), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Remember(m, ink, copy, keep, onKeep)
        if (forgot) LinkText(copy, ink, copy.forgot, m.options, 2f, onForgot)
    }
    Alert(m, ink, copy, error)
    PrimaryButton(m, copy, copy.signIn, busy, modifier = Modifier.padding(top = m.primaryGap), onClick = onSubmit)
    if (bio) SecondaryButton(m, ink, copy, copy.bio, Lucide.Fingerprint, enabled = !busy, onClick = onBio)
    Alternate(m, ink, copy, copy.noAccount, copy.signup, onSignup)
}

@Composable
private fun ColumnScope.Choose(
    m: Metrics, ink: Ink, copy: Copy, networks: List<NetworkChoice>, busy: Boolean, error: String?,
    onPick: (NetworkChoice) -> Unit, onBack: () -> Unit,
) {
    Heading(m, ink, copy, copy.chooseTitle, copy.chooseIntro)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        networks.forEach { n -> NetworkRow(m, ink, copy, n, enabled = !busy && n.usable) { onPick(n) } }
    }
    Alert(m, ink, copy, error)
    Alternate(m, ink, copy, null, copy.back, onBack)
}

@Composable
private fun ColumnScope.Code(
    m: Metrics, ink: Ink, copy: Copy, code: String, onCode: (String) -> Unit, busy: Boolean, error: String?,
    onSubmit: () -> Unit, onBack: () -> Unit,
) {
    Heading(m, ink, copy, copy.codeTitle, copy.codeIntro)
    FieldLabel(m, ink, copy, copy.codeLabel)
    CodeBoxes(m, ink, code, onCode, failed = error != null, onDone = onSubmit)
    Alert(m, ink, copy, error)
    PrimaryButton(m, copy, copy.verify, busy, enabled = code.length >= 6, modifier = Modifier.padding(top = m.primaryGap), onClick = onSubmit)
    Alternate(m, ink, copy, null, copy.back, onBack)
}

@Composable
private fun FieldLabel(m: Metrics, ink: Ink, copy: Copy, text: String) {
    BasicText(
        text, style = copy.style(14f, if (copy.en) FontWeight.Bold else W550, ink.text, 1.7f),
        modifier = Modifier.padding(bottom = m.labelGap),
    )
}

@Composable
private fun FieldError(ink: Ink, copy: Copy, message: String?) {
    // آخر رسالة تبقى ظاهرة وهي تختفي
    val last = remember { arrayOf("") }
    if (message != null) last[0] = message
    AnimatedVisibility(message != null, enter = fadeIn(tween(180)) + expandVertically(tween(200)), exit = fadeOut(tween(140)) + shrinkVertically(tween(180))) {
        BasicText(last[0], style = copy.style(12f, FontWeight.Normal, ink.error, 1.65f), modifier = Modifier.padding(top = 6.dp))
    }
}

/** حقل بإطار يتلوّن بهدوء عند المرور والتركيز، وحلقة خفيفة حوله وقت الكتابة */
@Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
@Composable
private fun InputBox(
    m: Metrics, ink: Ink, copy: Copy, value: String, onValue: (String) -> Unit, icon: ImageVector, hint: String,
    invalid: Boolean, requester: FocusRequester, secret: Boolean = false, imeAction: ImeAction, onIme: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    val spec = tween<Color>(180)
    val iconTint by animateColorAsState(
        when {
            invalid -> ink.error
            focused -> ink.accent
            else -> ink.icon
        }, spec, label = "icon",
    )
    val border by animateColorAsState(
        when {
            invalid -> ink.error
            focused -> ink.accent
            hovered -> ink.icon
            else -> ink.border
        }, spec, label = "border",
    )
    val ring by animateColorAsState(
        when {
            invalid -> Color(0x0FDF3B55)
            focused -> Color(0x162467FF)
            else -> Color(0x002467FF)
        }, spec, label = "ring",
    )
    val ringWidth = if (invalid) 3.dp else 4.dp
    val shape = RoundedCornerShape(m.radius)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val masked = secret && !shown
    Row(
        Modifier
            .fillMaxWidth()
            .height(m.fieldH)
            .drawBehind {
                val w = ringWidth.toPx()
                drawRoundRect(ring, Offset(-w, -w), Size(size.width + 2 * w, size.height + 2 * w), CornerRadius(m.radius.toPx() + w))
            }
            .clip(shape)
            .background(ink.surface)
            .fineBorder(1.3.dp, border, m.radius)
            .hoverable(interaction)
            .padding(start = m.inputStart, end = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(m.inputGap))
        BasicTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .focusRequester(requester)
                .onFocusChanged { focused = it.isFocused }
                .pointerHoverIcon(PointerIcon.Text),
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = if (masked) LatinFace else faceFor(value), fontSize = m.inputFont.sp, color = ink.ink,
                letterSpacing = if (masked && value.isNotEmpty()) 0.15.em else 0.em,
                textAlign = if (rtl) TextAlign.Right else TextAlign.Left, textDirection = TextDirection.Content,
            ),
            cursorBrush = SolidColor(ink.accent),
            visualTransformation = if (masked) PasswordVisualTransformation('\u2022') else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else KeyboardType.Ascii, imeAction = imeAction, autoCorrectEnabled = false),
            keyboardActions = KeyboardActions(onNext = { onIme() }, onDone = { onIme() }),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        BasicText(hint, style = copy.style(14f, FontWeight.Normal, ink.hint), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
            },
        )
        if (secret) {
            Spacer(Modifier.width(m.inputGap))
            RevealButton(ink, if (shown) copy.hidePassword else copy.showPassword, shown) { shown = !shown }
        }
    }
}

@Composable
private fun RevealButton(ink: Ink, label: String, shown: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val tint by animateColorAsState(if (hovered) ink.accent else ink.icon, tween(180), label = "reveal")
    val back by animateColorAsState(if (hovered) ink.hover else Color.Transparent, tween(180), label = "revealBack")
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(back)
            .hoverable(interaction)
            .clickable(interaction, indication = null, role = Role.Button, onClickLabel = label, onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(shown, animationSpec = tween(200), label = "eye") { open ->
            Icon(if (open) Glyph.Blind else Glyph.Eye, label, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

/** «تذكّرني»: دونه لا يُحفظ رمز الدخول على الجهاز، فتنتهي الجلسة بإغلاق التطبيق */
@Composable
private fun Remember(m: Metrics, ink: Ink, copy: Copy, checked: Boolean, onChange: (Boolean) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val spec = tween<Color>(150)
    val fill by animateColorAsState(if (checked) Checked else Color.Transparent, spec, label = "fill")
    val edge by animateColorAsState(
        when {
            checked -> Checked
            hovered -> ink.accent
            else -> ink.tick
        }, spec, label = "edge",
    )
    val tick by animateColorAsState(if (checked) Color.White else Color.Transparent, spec, label = "tick")
    val box = RoundedCornerShape(5.dp)
    Row(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .hoverable(interaction)
            .toggleable(checked, interaction, indication = null, role = Role.Checkbox, onValueChange = onChange)
            .pointerHoverIcon(PointerIcon.Hand),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(18.dp).clip(box).background(fill).fineBorder(1.4.dp, edge, 5.dp).padding(1.4.dp)) {
            Icon(Glyph.Tick, null, tint = tick, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(9.dp))
        BasicText(copy.remember, style = copy.style(m.options, FontWeight.Normal, ink.text, 2f))
    }
}

/** رابط نصي: يغمق قليلاً ويظهر خط تحته عند المرور، والخط تحت الحروف لا عليها */
@Composable
private fun LinkText(copy: Copy, ink: Ink, text: String, size: Float, line: Float, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val color by animateColorAsState(if (hovered) ink.accentHover else ink.accent, tween(150), label = "link")
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    BasicText(
        text,
        style = copy.style(size, if (copy.en) FontWeight.Bold else W550, color, line),
        onTextLayout = { layout = it },
        maxLines = 1,
        modifier = Modifier
            .drawBehind {
                val l = layout ?: return@drawBehind
                if (!hovered) return@drawBehind
                val y = l.getLineBaseline(0) + 5.dp.toPx()
                drawLine(color, Offset(l.getLineLeft(0), y), Offset(l.getLineRight(0), y), strokeWidth = 1.dp.toPx())
            }
            .hoverable(interaction)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand),
    )
}

/** رسالة خطأ من الخادم أو الاتصال، تظهر وتختفي بهدوء */
@Composable
private fun Alert(m: Metrics, ink: Ink, copy: Copy, message: String?) {
    // آخر رسالة تبقى ظاهرة وهي تختفي
    val last = remember { arrayOf("") }
    if (message != null) last[0] = message
    AnimatedVisibility(message != null, enter = fadeIn(tween(220)) + expandVertically(tween(260)), exit = fadeOut(tween(160)) + shrinkVertically(tween(220))) {
        val shape = RoundedCornerShape(m.radius)
        Row(
            Modifier
                .padding(top = m.optionsGap)
                .fillMaxWidth()
                .clip(shape)
                .background(ink.error.copy(alpha = 0.07f))
                .fineBorder(1.dp, ink.error.copy(alpha = 0.2f), m.radius)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Glyph.Info, null, tint = ink.error, modifier = Modifier.padding(top = 2.dp).size(18.dp))
            Spacer(Modifier.width(10.dp))
            BasicText(last[0], style = copy.style(13.5f, FontWeight.Normal, ink.error, 1.7f))
        }
    }
}

/** زر الدخول المتدرّج: يرتفع قليلاً ويزداد ظله عند المرور، والسهم يتقدّم خطوة */
@Composable
private fun PrimaryButton(m: Metrics, copy: Copy, text: String, busy: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val active = enabled && !busy
    val lift by animateFloatAsState(
        when {
            pressed && active -> 1f
            hovered && active -> -1f
            else -> 0f
        }, tween(200), label = "lift",
    )
    val glow by animateFloatAsState(if (hovered && active) 1f else 0f, tween(200), label = "glow")
    val dim by animateFloatAsState(if (enabled) 1f else 0.55f, tween(200), label = "dim")
    val shape = RoundedCornerShape(m.radius)
    Box(
        modifier
            .fillMaxWidth()
            .height(m.fieldH)
            .graphicsLayer { translationY = lift * density; alpha = dim }
            .cssShadow(
                lerp(Color(0x391758F1), Color(0x581758F1), glow), size = null, radius = m.radius,
                y = (6f + 3f * glow).dp, blur = (15f + 7f * glow).dp, spread = (-3f - 3f * glow).dp,
            )
            .clip(shape)
            .drawBehind {
                drawRect(cssGradient(102f, size, ButtonStops))
                if (glow > 0f) drawRect(Color.White.copy(alpha = 0.05f * glow))
                drawRect(Color(0x24FFFFFF), Offset(0f, 1.dp.toPx()), Size(size.width, 1.dp.toPx()))
            }
            .fineBorder(1.dp, Color(0x410B4DF0), m.radius)
            .hoverable(interaction)
            .clickable(interaction, indication = null, enabled = active, role = Role.Button, onClick = onClick)
            .pointerHoverIcon(if (active) PointerIcon.Hand else PointerIcon.Default),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(text, style = copy.style(16f, if (copy.en) FontWeight.Bold else FontWeight.SemiBold, Color.White, 1.75f))
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(21.dp), contentAlignment = Alignment.Center) {
                Crossfade(busy, animationSpec = tween(200), label = "busy") { b ->
                    if (b) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp, trackColor = Color.White.copy(alpha = 0.25f))
                    } else {
                        Icon(
                            Glyph.Arrow, null, tint = Color.White,
                            modifier = Modifier.size(22.dp).graphicsLayer {
                                rotationZ = if (copy.en) 180f else 0f
                                translationX = (if (copy.en) 3f else -3f) * glow * density
                            },
                        )
                    }
                }
            }
        }
    }
}

private val ButtonStops = arrayOf(0f to Color(0xFF1247EA), 0.63f to Color(0xFF1163FB), 1f to Color(0xFF167AFA))

/** تدرّج CSS بزاوية: الزاوية من الأعلى باتجاه عقارب الساعة، وطول الخط يغطي الزوايا */
private fun cssGradient(degrees: Float, size: Size, stops: Array<Pair<Float, Color>>): Brush {
    val a = degrees * PI.toFloat() / 180f
    val dx = sin(a)
    val dy = -cos(a)
    val half = (size.width * abs(dx) + size.height * abs(dy)) / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    return Brush.linearGradient(*stops, start = c - Offset(dx * half, dy * half), end = c + Offset(dx * half, dy * half))
}

private fun lerp(a: Color, b: Color, t: Float) = Color(
    red = a.red + (b.red - a.red) * t, green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t, alpha = a.alpha + (b.alpha - a.alpha) * t,
)

/** زر ثانوي بإطار رفيع (الدخول بالبصمة) */
@Composable
private fun SecondaryButton(m: Metrics, ink: Ink, copy: Copy, text: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val tint by animateColorAsState(if (hovered && enabled) ink.accent else ink.text, tween(180), label = "second")
    val edge by animateColorAsState(if (hovered && enabled) ink.accent else ink.border, tween(180), label = "secondEdge")
    val back by animateColorAsState(if (hovered && enabled) ink.hover else ink.surface, tween(180), label = "secondBack")
    val shape = RoundedCornerShape(m.radius)
    Row(
        Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .height(m.fieldH)
            .clip(shape)
            .background(back)
            .fineBorder(1.3.dp, edge, m.radius)
            .hoverable(interaction)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        BasicText(text, style = copy.style(15f, if (copy.en) FontWeight.Bold else W550, tint, 1.6f))
    }
}

/** سطر تحت النموذج: «ليس لديك حساب؟ أنشئ حسابًا جديدًا» أو رابط الرجوع */
@Composable
private fun Alternate(m: Metrics, ink: Ink, copy: Copy, prompt: String?, link: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = m.alternateGap), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (prompt != null) {
            BasicText(prompt, style = copy.style(m.alternate, FontWeight.Normal, ink.muted, 1.9f))
            Spacer(Modifier.width(7.5.dp))
        }
        LinkText(copy, ink, link, m.alternate, 1.9f, onClick)
    }
}

/** شبكة من شبكات الحساب: صف بإطار مثل الحقول */
@Composable
private fun NetworkRow(m: Metrics, ink: Ink, copy: Copy, n: NetworkChoice, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val edge by animateColorAsState(if (hovered && enabled) ink.accent else ink.border, tween(180), label = "net")
    val back by animateColorAsState(if (hovered && enabled) ink.hover else ink.surface, tween(180), label = "netBack")
    val shape = RoundedCornerShape(m.radius)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = m.fieldH + 10.dp)
            .graphicsLayer { alpha = if (n.usable) 1f else 0.55f }
            .clip(shape)
            .background(back)
            .fineBorder(1.3.dp, edge, m.radius)
            .hoverable(interaction)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .padding(horizontal = m.inputStart, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Network, null, tint = if (hovered && enabled) ink.accent else ink.icon, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(m.inputGap))
        Column(Modifier.weight(1f)) {
            BasicText(n.name, style = textStyle(faceFor(n.name), 15f, FontWeight.Medium, ink.ink, 1.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(n.slug, style = textStyle(LatinFace, 12.5f, FontWeight.Normal, ink.muted, 1.5f).copy(textDirection = TextDirection.Ltr), maxLines = 1)
        }
        if (n.owner) Pill(copy, copy.owner, ink.accent)
        if (!n.usable) Pill(copy, copy.suspended, ink.error)
        Spacer(Modifier.width(8.dp))
        Icon(
            Glyph.Arrow, null, tint = ink.icon,
            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = if (copy.en) 180f else 0f },
        )
    }
}

@Composable
private fun Pill(copy: Copy, text: String, color: Color) {
    BasicText(
        text, style = copy.style(12f, if (copy.en) FontWeight.Bold else W550, color, 1.5f),
        modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.1f)).padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/** رمز التحقق: ستة مربعات بإطار الحقول */
@Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
@Composable
private fun CodeBoxes(m: Metrics, ink: Ink, value: String, onValue: (String) -> Unit, failed: Boolean, onDone: () -> Unit) {
    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { val _ = runCatching { requester.requestFocus() } }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BasicTextField(
            value = value,
            onValueChange = { v ->
                val digits = v.latin().filter { it in '0'..'9' }.take(6)
                onValue(digits)
                if (digits.length == 6 && digits != value) onDone()
            },
            modifier = Modifier.fillMaxWidth().focusRequester(requester).onFocusChanged { focused = it.isFocused },
            singleLine = true,
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = TextStyle(color = Color.Transparent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (value.length == 6) onDone() }),
            decorationBox = { inner ->
                Box {
                    Box(Modifier.size(1.dp).graphicsLayer { alpha = 0f }) { inner() }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(6) { i ->
                            val current = focused && i == min(value.length, 5)
                            val edge by animateColorAsState(
                                when {
                                    failed -> ink.error
                                    current -> ink.accent
                                    i < value.length -> ink.icon
                                    else -> ink.border
                                }, tween(160), label = "digit",
                            )
                            val shape = RoundedCornerShape(m.radius)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(m.fieldH)
                                    .drawBehind {
                                        if (current) {
                                            val w = 4.dp.toPx()
                                            drawRoundRect(Color(0x162467FF), Offset(-w, -w), Size(size.width + 2 * w, size.height + 2 * w), CornerRadius(m.radius.toPx() + w))
                                        }
                                    }
                                    .clip(shape)
                                    .background(ink.surface)
                                    .fineBorder(1.3.dp, edge, m.radius),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(value.getOrNull(i)?.toString() ?: "", style = textStyle(LatinFace, 22f, FontWeight.SemiBold, ink.ink).copy(textAlign = TextAlign.Center))
                            }
                        }
                    }
                }
            },
        )
    }
}

// ---------------------------------------------------------------------
// التذييل
// ---------------------------------------------------------------------

@Composable
private fun Footer(m: Metrics, ink: Ink) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = m.footerBottom),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("© ${Year.now().value} Madix Nexus", style = textStyle(LatinFace, m.footer, FontWeight.Medium, ink.muted))
            Box(Modifier.width(1.dp).height(12.dp).background(ink.border))
            BasicText("v${BuildConfig.VERSION_NAME}", style = textStyle(LatinFace, 12f, FontWeight.Medium, ink.muted))
        }
    }
}

// ---------------------------------------------------------------------
// لوحة المدينة: الصورة وخطوطها المضيئة ثابتة، ونبضات الضوء والحلقات والمنارة تتحرك فوقها
// ---------------------------------------------------------------------

private enum class Look { Wide, Phone, Tablet, Flat }

/** المسارات التي تسري عليها نبضات الضوء (بإحداثيات الصورة 1122×1402) */
private val Wires = listOf(
    "M-75 701 Q169 196 561 530", "M561 530 Q1060 77 1220 720", "M134 659 Q313 320 561 530", "M561 530 Q805 338 1047 742",
    "M561 530 Q879 400 918 829", "M188 1008 Q208 516 561 530", "M-45 853 Q142 445 391 717", "M794 786 Q968 500 1175 676",
    "M-69 1050 Q236 592 377 855", "M855 978 Q1075 657 1184 838",
)

/** نقاط الوصول التي تخرج منها الحلقات: x و y والمقياس */
private val Pins = listOf(
    floatArrayOf(134f, 659f, 1f), floatArrayOf(1047f, 742f, 1f), floatArrayOf(918f, 829f, 1f),
    floatArrayOf(188f, 1008f, 1f), floatArrayOf(561f, 530f, 1.45f),
)

private val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)

private class Wiring {
    val measures = Wires.map { d -> PathMeasure().apply { setPath(PathParser().parsePathString(d).toPath(), false) } }
    val lengths = measures.map { it.length }
    val segment = Path()
    val wifi = PathParser().parsePathString("M-38-13Q0-47 38-13M-25 1Q0-21 25 1M-12 14Q0 4 12 14").toPath()
    val activity = PathParser().parsePathString("M-36 1h17l9-30 19 58 11-28h16").toPath()
    val users = PathParser().parsePathString("M-34 27a26 19 0 0 1 52 0M15-28c16 3 16 21 0 25M24 9q11 4 11 17").toPath()
}

@Composable
private fun Scene(look: Look, slide: Int, modifier: Modifier) {
    val art = rememberSceneArt()
    val motion = motionAllowed()
    val wiring = remember { Wiring() }
    val clock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(motion) {
        if (!motion) return@LaunchedEffect
        // إطارات حركة لا تنتهي: لا تُعدّ انشغالاً للواجهة (الاختبارات تنتظر هدوءها)
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { clock.longValue = it - start }
    }
    val shown by animateFloatAsState(if (art != null) 1f else 0f, tween(600), label = "scene")
    val icons = FloatArray(3)
    for (i in 0..2) icons[i] = animateFloatAsState(if (i == slide) 1f else 0f, tween(420), label = "feature$i").value
    Canvas(modifier) {
        val a = art ?: return@Canvas
        drawScene(look, a, wiring, if (motion) clock.longValue else 0L, icons, shown, motion)
    }
}

private fun DrawScope.drawScene(look: Look, art: SceneArt, wiring: Wiring, ms: Long, icons: FloatArray, shown: Float, motion: Boolean) {
    val w = size.width
    val h = size.height
    // مكان الصورة كما يحسبه التصميم لكل مقاس، فتبقى المنارة وقمة البرج في الإطار
    val artH: Float
    val artTop: Float
    if (look == Look.Wide) {
        artH = h
        artTop = 0f
    } else {
        artH = max(1.25f * w, h)
        val top = if (look == Look.Flat) 0.57f * h else max(0.59f * h, 89.dp.toPx() + 0.145f * w)
        artTop = top - 0.378f * artH
    }
    val skyH = max(artH, 1.25f * w)
    val skyTop = artTop + min(0f, 0.22f * artH - 0.285f * w)
    val s = max(w / 1122f, skyH / 1402f)
    val ox = (w - 1122f * s) / 2f
    val oy = skyTop + (skyH - 1402f * s) / 2f
    withTransform({ translate(ox, oy); scale(s, s, Offset.Zero) }) {
        drawImage(art.base, IntOffset.Zero, IntSize(art.base.width, art.base.height), IntOffset.Zero, IntSize(1122, 1402), alpha = shown, filterQuality = FilterQuality.High)
        if (motion) {
            travellers(wiring, ms, shown)
            pings(ms, shown)
        }
        if (look != Look.Flat) {
            val k = if (look == Look.Wide) 1f else 0.78f
            val cy = if (look == Look.Wide) 337f else 530f - 193f * 0.78f
            beacon(art, wiring, 561f, cy, k, icons, shown)
        }
    }
    drawRect(Brush.verticalGradient(*afterStops(look), startY = artTop, endY = artTop + artH), Offset(0f, artTop), Size(w, artH))
}

/** طبقة التعتيم السفلية فوق الصورة، لكل مقاس كما في التصميم */
private fun afterStops(look: Look): Array<Pair<Float, Color>> = when (look) {
    Look.Wide -> arrayOf(0f to Color(0x0D001763), 0.41f to Color(0x00001968), 0.56f to Color(0x15061954), 0.78f to Color(0xB3040E36), 1f to Color(0xED040F32))
    Look.Phone -> arrayOf(0.11f to Color(0xAD031758), 0.25f to Color(0x00031758), 0.40f to Color(0x00001B68), 0.70f to Color(0xA8040D35))
    Look.Tablet -> arrayOf(0.12f to Color(0xB8001453), 0.27f to Color(0x00001453), 0.50f to Color(0x00001459), 1f to Color(0xB3000B3F))
    Look.Flat -> arrayOf(0.28f to Color(0xD103134A), 0.44f to Color(0x0003134A), 0.70f to Color(0xA8040D35))
}

/** نبضات ضوء قصيرة تسري على المسارات، بمدد وتأخيرات مختلفة كي لا تتزامن */
private fun DrawScope.travellers(wiring: Wiring, ms: Long, shown: Float) {
    for (i in Wires.indices) {
        val n = i + 1
        val duration = if (n % 3 == 0) 5500.0 else 6800.0
        val delay = when {
            n % 5 == 0 -> -4500.0
            n % 3 == 0 -> -2000.0
            n % 2 == 0 -> -3000.0
            else -> 0.0
        }
        var p = (((ms - delay) % duration) / duration).toFloat()
        if (n % 2 == 0) p = 1f - p
        val start = p * 1000f
        val end = start + 42f
        dash(wiring, i, start, min(end, 1000f), shown)
        if (end > 1000f) dash(wiring, i, 0f, end - 1000f, shown)
    }
}

private fun DrawScope.dash(wiring: Wiring, i: Int, from: Float, to: Float, shown: Float) {
    val length = wiring.lengths[i]
    val path = wiring.segment
    path.reset()
    if (!wiring.measures[i].getSegment(length * from / 1000f, length * to / 1000f, path, true)) return
    drawPath(path, Glow.copy(alpha = 0.13f * shown), style = Stroke(11f, cap = StrokeCap.Round))
    drawPath(path, Glow.copy(alpha = 0.3f * shown), style = Stroke(7f, cap = StrokeCap.Round))
    drawPath(path, Color.White.copy(alpha = shown), style = Stroke(3.2f, cap = StrokeCap.Round))
}

private val Glow = Color(0xFF7EFFFF)

/** حلقة تتسع وتخفت حول كل نقطة وصول */
private fun DrawScope.pings(ms: Long, shown: Float) {
    val p = (ms % 4200L) / 4200f
    val scale = 0.5f + EaseOut.transform(p)
    val opacity = if (p < 0.25f) 0.65f * EaseOut.transform(p / 0.25f) else 0.65f * (1f - EaseOut.transform((p - 0.25f) / 0.75f))
    val color = Color(0xFFC4F3FF).copy(alpha = opacity * shown)
    for (pin in Pins) {
        drawCircle(color, radius = 35f * scale * pin[2], center = Offset(pin[0], pin[1]), style = Stroke(1.5f * scale * pin[2]))
    }
}

/** المنارة فوق البرج، ورمز الشريحة الحالية داخلها */
private fun DrawScope.beacon(art: SceneArt, wiring: Wiring, cx: Float, cy: Float, k: Float, icons: FloatArray, shown: Float) {
    val px = art.beacon.width
    withTransform({ translate(cx - 253f * k, cy - 253f * k); scale(k * 506f / px, k * 506f / px, Offset.Zero) }) {
        drawImage(art.beacon, IntOffset.Zero, IntSize(px, px), IntOffset.Zero, IntSize(px, px), alpha = shown, filterQuality = FilterQuality.High)
    }
    withTransform({ translate(cx, cy); scale(k, k, Offset.Zero) }) {
        val line = Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (icons[0] > 0f) {
            val c = Color.White.copy(alpha = icons[0] * shown)
            drawPath(wiring.wifi, c, style = line)
            drawCircle(c, 5.4f, Offset(0f, 28f))
        }
        if (icons[1] > 0f) drawPath(wiring.activity, Color.White.copy(alpha = icons[1] * shown), style = line)
        if (icons[2] > 0f) {
            val c = Color.White.copy(alpha = icons[2] * shown)
            val thin = Stroke(6.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(c, 14f, Offset(-8f, -16f), style = thin)
            drawPath(wiring.users, c, style = thin)
        }
    }
}

/** عنوان الشريحة ووصفها ونقاط التنقل بينها */
@Composable
private fun Caption(m: Metrics, copy: Copy, slide: Int, onSlide: (Int) -> Unit, modifier: Modifier) {
    val d = LocalDensity.current.density
    val shadow = Shadow(Color(0x70031137), Offset(0f, 2f * d), 14f * d)
    Column(
        modifier.fillMaxWidth().padding(start = m.captionInset, end = m.captionInset, bottom = m.captionBottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = slide,
            transitionSpec = { fadeIn(tween(420, delayMillis = 80)) togetherWith fadeOut(tween(220)) using SizeTransform(clip = false) },
            label = "slide",
        ) { i ->
            val (title, text) = copy.slides[i]
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(
                    title,
                    style = copy.style(m.slideTitle, if (copy.en) FontWeight.ExtraBold else W650, Color.White, 1.6f, if (copy.en) -0.042f else 0f)
                        .copy(textAlign = TextAlign.Center, shadow = shadow),
                )
                Spacer(Modifier.height(m.slideGap))
                BasicText(
                    text,
                    style = copy.style(m.slideText, if (copy.en) FontWeight.Medium else W350, Color(0xFFE0EAFF), 1.9f)
                        .copy(textAlign = TextAlign.Center, shadow = shadow),
                )
            }
        }
        Spacer(Modifier.height(m.dotsGap))
        Row(verticalAlignment = Alignment.CenterVertically) {
            repeat(copy.slides.size) { i -> Dot(i == slide, copy.slides[i].first) { onSlide(i) } }
        }
    }
}

@Composable
private fun Dot(active: Boolean, label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val width by animateDpAsState(if (active) 30.dp else 8.dp, tween(240), label = "dot")
    val margin by animateDpAsState(if (active) 6.dp else 0.dp, tween(240), label = "dotMargin")
    val color by animateColorAsState(
        when {
            active -> Color.White
            hovered -> Color(0xCDFFFFFF)
            else -> Color(0x66FFFFFF)
        }, tween(240), label = "dotColor",
    )
    Box(
        Modifier
            .widthIn(min = 22.dp)
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .hoverable(interaction)
            .clickable(interaction, indication = null, role = Role.Tab, onClickLabel = label, onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = margin),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(width).height(8.dp).clip(CircleShape).background(color))
    }
}

// ---------------------------------------------------------------------
// عنوان الخادم: مخفي خلف ضغطة مطوّلة على الشعار
// ---------------------------------------------------------------------

@Composable
private fun ServerSheet(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val c = Theme.c
    var url by remember { mutableStateOf(current) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun normalized(): String? {
        val u = url.trim().trimEnd('/')
        return if (u.startsWith("http://") || u.startsWith("https://")) u else null
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Sheet("الخادم", onDismiss) {
            Field(url, { url = it; result = null }, "عنوان الخادم", icon = Lucide.Globe, ltr = true, imeAction = ImeAction.Done)
            Spacer(Modifier.height(12.dp))
            result?.let { (ok, msg) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background((if (ok) c.success else c.danger).copy(alpha = 0.12f)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (ok) Lucide.CircleCheck else Lucide.CircleAlert, null, tint = if (ok) c.success else c.danger, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(msg, style = Theme.t.body, color = c.text)
                }
                Spacer(Modifier.height(12.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button("فحص", {
                    val u = normalized() ?: run { result = false to "العنوان غير صالح."; return@Button }
                    busy = true
                    scope.launch {
                        result = runCatching { app.repo.info(Endpoint(u, null, null), root = true) }
                            .fold({ true to (it.network?.name?.takeIf { n -> n.isNotBlank() } ?: "متصل") + (if (it.version.isNotBlank()) " · ${it.version}" else "") }, { false to it.friendly() })
                        busy = false
                    }
                }, Modifier.weight(1f), icon = Lucide.Activity, tone = Tone.Neutral, loading = busy)
                Button("حفظ", { normalized()?.let(onSave) ?: run { result = false to "العنوان غير صالح." } }, Modifier.weight(1f), icon = Lucide.Save)
            }
            if (current != BuildConfig.SERVER_URL) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "الخادم الافتراضي", style = Theme.t.bodyStrong, color = c.primary, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable { onSave(BuildConfig.SERVER_URL) }.padding(12.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------
// ما يخص الأندرويد: الصور والشعار والظل وأشرطة النظام
// ---------------------------------------------------------------------

private class SceneArt(val base: ImageBitmap, val beacon: ImageBitmap)

private fun decode(resources: Resources, id: Int): ImageBitmap =
    BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()

/** الصورة والمنارة تُفكّان في الخلفية عند فتح الشاشة، وتُترك للذاكرة بعد الدخول */
@Composable
private fun rememberSceneArt(): SceneArt? {
    val resources = LocalResources.current
    return produceState<SceneArt?>(null) {
        value = withContext(Dispatchers.Default) {
            runCatching { SceneArt(decode(resources, R.drawable.login_scene), decode(resources, R.drawable.login_beacon)) }.getOrNull()
        }
    }.value
}

@Composable
private fun safeTop(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

@Composable
private fun safeBottom(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** النموذج يرتفع فوق لوحة المفاتيح */
private fun Modifier.keyboardPadding(): Modifier = imePadding()

/** العرض الواسع (الأجهزة اللوحية بالعرض) يبقى بين شريطي النظام */
private fun Modifier.wideSafe(): Modifier = systemBarsPadding()

@Composable
private fun loginMark(): Painter = painterResource(R.drawable.login_mark)

/**
 * ظل CSS (box-shadow) بإزاحة وتمويه وانتشار، يُرسم خلف العنصر قبل قصّه.
 * size: مقاس مربع ثابت للعنصر إن وُجد، وإلا مقاس العنصر نفسه. التمويه يحتاج أندرويد 9 فأحدث، وقبله لا يُرسم ظل (الظل الحاد أقبح من غيابه).
 */
private fun Modifier.cssShadow(color: Color, size: Dp?, radius: Dp, y: Dp, blur: Dp, spread: Dp = 0.dp): Modifier = drawBehind {
    if (color.alpha <= 0f) return@drawBehind
    val w = size?.toPx() ?: this.size.width
    val h = size?.toPx() ?: this.size.height
    val s = spread.toPx()
    val r = radius.toPx() + s
    val sigma = blur.toPx() / 2f
    if (sigma <= 0.5f || android.os.Build.VERSION.SDK_INT < 28) return@drawBehind
    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            // نصف قطر أندرويد يقابل الانحراف المعياري بمعادلة Skia نفسها
            maskFilter = BlurMaskFilter((sigma - 0.5f) / 0.57735f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.nativeCanvas.drawRoundRect(-s, y.toPx() - s, w + s, h + y.toPx() + s, max(r, 0f), max(r, 0f), paint)
    }
}
