package com.madixnexus.android.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.android.BuildConfig
import com.madixnexus.android.R
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.BioResult
import com.madixnexus.android.core.Biometric
import com.madixnexus.android.core.Launch
import com.madixnexus.android.core.LoginOutcome
import com.madixnexus.android.core.PhonePasskeys
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.Endpoint
import com.madixnexus.android.data.CodeStep
import com.madixnexus.android.data.Info
import com.madixnexus.android.data.NetworkChoice
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.Backdrop
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ButtonShape
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.CodeFace
import com.madixnexus.android.ui.components.CodeField
import com.madixnexus.android.ui.components.Faces
import com.madixnexus.android.ui.components.Faded
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.HeroShape
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.Pane
import com.madixnexus.android.ui.components.PassedFace
import com.madixnexus.android.ui.components.PassedRow
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Stretched
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.codeAnswer
import com.madixnexus.android.ui.components.findActivity
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.gleam
import com.madixnexus.android.ui.components.motionAllowed
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.target
import com.madixnexus.android.ui.components.well
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.modeFor
import java.time.Year
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer

/*
 * شاشة الدخول: الشعار واسم المنتج فوق الجليد، وتحتهما بطاقة زجاجية واحدة تتبدّل خطواتها بداخلها
 * (الدخول، ثم اختيار الشبكة، ثم رمز التحقق، أو استعادة كلمة المرور). حين يزيد عرض الشاشة عن ارتفاعها: الشعار في جهة والبطاقة في الأخرى.
 * لغة هذه الشاشة وحدها تتبدّل بين العربية والإنجليزية، ورسائل الخادم تصل بنفس اللغة.
 */

/** بعد Code خطوات الاستعادة: الحساب، ثم رمزه، ثم وجه النجاح، ثم كلمة المرور، ثم وجه انتهائها */
private enum class Step { Credentials, Choose, Code, Find, Reset, Proven, Renew, Renewed }

/** قائمة الشبكات تبقى بعد تدوير الشاشة، كالخطوة نفسها */
private val NetworksSaver = Saver<List<NetworkChoice>, String>(
    save = { AppJson.encodeToString(ListSerializer(NetworkChoice.serializer()), it) },
    restore = { AppJson.decodeFromString(ListSerializer(NetworkChoice.serializer()), it) },
)

// ---------------------------------------------------------------------
// النصوص بالعربية والإنجليزية
// ---------------------------------------------------------------------

internal class Copy(
    val en: Boolean,
    val title: String, val intro: String, val signIn: String, val noAccount: String, val signup: String,
    val username: String, val usernameHint: String, val password: String, val passwordHint: String,
    val forgot: String, val remember: String, val darkMode: String, val lightMode: String,
    val showPassword: String, val hidePassword: String, val switchTo: String,
    val tagline: String, val promise: String,
    val chooseTitle: String, val chooseIntro: String, val owner: String, val suspended: String,
    val codeTitle: String, val codeIntro: String, val codeLabel: String, val verify: String, val back: String,
    val bio: String, val bioPrompt: String, val bioFailed: String,
) {
    /** رسائل التطبيق نفسه (لا الخادم) بلغة الشاشة */
    fun say(message: String, fallback: String? = null): String {
        if (!en) return message
        Errors[message]?.let { return it }
        return if (fallback != null && message.any { it in '\u0600'..'\u06FF' }) fallback else message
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
            "لا يوجد مفتاح مرور على هذا الهاتف. سجّل الدخول بكلمة المرور." to "This phone has no passkey for your account. Sign in with your password.",
            "هذا المفتاح لم يعد مرتبطاً بالحساب. سجّل الدخول بكلمة المرور." to "This passkey is no longer linked to the account. Sign in with your password.",
            PhonePasskeys.OLD_SERVICES to "Update Google Play services on this phone, then try again.",
            PhonePasskeys.NOT_IN to "Passkey sign-in didn’t complete.",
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
    tagline = "شبكتك، تحت سيطرتك", promise = "راقب الأداء وأدِر جميع أجهزتك من مكان واحد",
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
    tagline = "Your network, your control", promise = "Monitor performance and manage all your devices in one place.",
    chooseTitle = "Choose a network", chooseIntro = "Your account has more than one network.", owner = "Owner", suspended = "Suspended",
    codeTitle = "Verification code", codeIntro = "The six-digit code from your authenticator app.", codeLabel = "Code", verify = "Verify",
    back = "Back to sign in",
    bio = "Sign in with fingerprint", bioPrompt = "Sign in with fingerprint", bioFailed = "Fingerprint sign-in didn’t complete.",
)

// ---------------------------------------------------------------------
// الشاشة
// ---------------------------------------------------------------------

/** مقاسات تتبع الشاشة: هاتف، وهاتف قصير، وعرض أكبر من الارتفاع، ولوحي */
internal class Sizes(width: Dp, height: Dp) {
    /** الشعار بجانب البطاقة لا فوقها */
    val side = width >= 600.dp && width > height
    val low = height < 740.dp
    val roomy = width >= 600.dp && height >= 640.dp

    val gutter = if (width < 350.dp) 14.dp else 20.dp
    val pad = if (low) 18.dp else 22.dp
    val mark = if (roomy) 112.dp else if (low) 70.dp else 96.dp
    val name = (if (roomy) 48 else if (low) 30 else 38).sp
    val title = (if (low) 24 else 27).sp
    val field = if (low) 56.dp else 62.dp
    val gap = if (low) 10.dp else 14.dp
}

@Composable
fun LoginScreen() {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val copy = if (s.loginLang == "en") English else Arabic
    val more = if (copy.en) RecoveryCopy.English else RecoveryCopy.Arabic
    val dark = Theme.c.dark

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
    // بعد كلمة المرور الجديدة: الاسم مكتوب، والكتابة في كلمة المرور
    var enter by remember { mutableStateOf(false) }
    val userFocus = remember { FocusRequester() }
    val passFocus = remember { FocusRequester() }
    val bio = s.bio
    val bioUsable = bio != null && Biometric.available(context)
    val recovery = rememberSaveable(saver = Recovery.Saver) { Recovery() }
    // رابط «نسيت كلمة المرور؟» يظهر فقط حين تكون الاستعادة متاحة على الخادم. وخادم أقدم من 2.10.0 استعادته من صفحة الموقع
    val info by produceState<Info?>(null, s.server) {
        value = runCatching { app.repo.info(Endpoint(s.server, null, null), root = true) }.getOrNull()
    }
    val channels = info?.recovery ?: listOf("phone", "email")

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

    // هاتف لم تُفعّل عليه البصمة بعد: مفتاح المرور من حساب صاحبه يدخله بها
    val keyUsable = !bioUsable && app.auth.keys.supported && info?.features?.contains("passkeys") == true
    var offered by rememberSaveable { mutableStateOf(false) }

    fun passkey(quiet: Boolean = false) {
        if (busy) return
        val activity = context.findActivity() ?: return
        scope.launch {
            if (!quiet) { focus.clearFocus(); busy = true; error = null }
            app.auth.passkeyLogin(activity, s.server, quiet, keep, s.loginLang)?.let(::handle)
            if (!quiet) busy = false
        }
    }

    fun backToCredentials() {
        step = Step.Credentials; tenant = null; code = ""; error = null
        recovery.clearPasswords()
    }

    /** من خطوة الرمز إلى التي قبلها: هاتف أو بريد آخر */
    fun back() = if (step == Step.Reset) { step = Step.Find; error = null } else backToCredentials()

    fun forgotten() {
        if (info?.recovery == null) {
            if (!Launch.web(context, s.server.trimEnd('/') + "/auth/forgot")) fail("تعذّر فتح المتصفح.")
            return
        }
        focus.clearFocus()
        step = Step.Find; error = null; userMissing = false; passMissing = false; recovery.contactMissing = false
    }

    fun over(message: String) {
        step = Step.Find
        fail(message)
    }

    /** طلب من طلبات الاستعادة: null يرسل الرمز أول مرة. ما انتهت مهلته يعود إلى أوله */
    fun recover(path: String?, body: Map<String, Any?>, onError: (String) -> Unit = ::fail, onDone: (CodeStep) -> Unit) {
        if (busy) return
        busy = true; error = null
        scope.launch {
            try {
                onDone(app.repo.forgot(Endpoint(s.server, null, null, s.loginLang), body, path))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (e is ApiException && e.restart) over(e.friendly()) else onError(e.friendly())
            } finally {
                busy = false
            }
        }
    }

    fun findAccount() {
        userMissing = username.isBlank()
        recovery.contactMissing = recovery.contact.isBlank()
        if (userMissing || recovery.contactMissing) return
        focus.clearFocus()
        recover(null, mapOf("username" to username.trim(), "contact" to recovery.contact.trim())) { recovery.note = null; recovery.sent(it); step = Step.Reset }
    }

    fun savePassword() {
        recovery.passwordMissing = recovery.password.isBlank()
        recovery.confirmMissing = !recovery.passwordMissing && recovery.confirm.isBlank()
        if (recovery.passwordMissing || recovery.confirmMissing) return
        focus.clearFocus()
        recover("password", mapOf("flow" to recovery.proven.flow, "password" to recovery.password, "password_confirmation" to recovery.confirm)) {
            username = it.username; password = ""; step = Step.Renewed
            recovery.clearPasswords()
        }
    }

    LaunchedEffect(bioUsable) {
        app.opening.await()
        if (bioUsable && !app.auth.manualLogout) biometric()
    }
    LaunchedEffect(keyUsable) {
        app.opening.await()
        // مرة واحدة: مفتاح محفوظ على الهاتف يُعرض وحده، وغيابه لا يظهر
        if (keyUsable && !offered && !app.auth.manualLogout) {
            offered = true
            passkey(quiet = true)
        }
    }
    LaunchedEffect(enter, step) {
        if (enter && step == Step.Credentials) {
            enter = false
            val _ = runCatching { passFocus.requestFocus() }
        }
    }
    // زر الرجوع في الهاتف يعود إلى أول خطوة بدل إغلاق التطبيق
    BackHandler(step != Step.Credentials) { if (!busy) back() }

    Backdrop {
        CompositionLocalProvider(LocalLayoutDirection provides if (copy.en) LayoutDirection.Ltr else LayoutDirection.Rtl) {
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
                val z = remember(maxWidth, maxHeight) { Sizes(maxWidth, maxHeight) }
                val room = maxHeight
                val bar = @Composable {
                    TopBar(
                        copy, dark,
                        onLanguage = { scope.launch { app.session.setLoginLang(if (copy.en) "ar" else "en") }; error = null },
                        onTheme = { scope.launch { app.session.setTheme(app.session.current.modeFor(!dark)) } },
                    )
                }
                val card = @Composable {
                    Glass(Modifier.fillMaxWidth(), shape = HeroShape, padding = PaddingValues(z.pad)) {
                        Faces(step) { st ->
                            when (st) {
                                Step.Credentials -> Credentials(
                                    z, copy,
                                    username = username, onUsername = { username = it; userMissing = false; error = null },
                                    password = password, onPassword = { password = it; passMissing = false; error = null },
                                    userMissing = userMissing, passMissing = passMissing, userFocus = userFocus, passFocus = passFocus,
                                    keep = keep, onKeep = { keep = it }, forgot = info?.let { it.forgot || !it.recovery.isNullOrEmpty() } == true, busy = busy, bio = bioUsable || keyUsable, error = error,
                                    onForgot = ::forgotten, onSubmit = ::submit, onBio = { if (bioUsable) biometric() else passkey() },
                                )
                                Step.Choose -> Choose(z, copy, networks, busy, error, onPick = { n -> tenant = n.slug; submit() })
                                Step.Code -> Code(z, copy, code, { code = it; error = null }, busy, error, onSubmit = ::submit)
                                Step.Find -> FindAccount(z, copy, more, channels, recovery, username, { username = it; userMissing = false; error = null }, userMissing, busy, error, onSubmit = ::findAccount)
                                Step.Reset -> CodeFace(
                                    if (recovery.sent.channel == "email") more.checkEmail else more.checkPhone, recovery.sent.target, more.code, recovery.until, recovery.note, other = null, sending = busy,
                                    onAgain = { recover("resend", mapOf("flow" to recovery.sent.flow), onError = { recovery.note = copy.say(it) }) { recovery.sent(it); recovery.note = it.message } },
                                    onOther = {},
                                    check = { typed ->
                                        codeAnswer({ copy.say(it) }, ::over) { recovery.proven = app.repo.forgot(Endpoint(s.server, null, null, s.loginLang), mapOf("flow" to recovery.sent.flow, "code" to typed), "verify") }
                                    },
                                    onPassed = { step = Step.Proven },
                                )
                                Step.Proven -> PassedFace(more.code.verified, recovery.rows(more, copy.username), more.next) { step = Step.Renew }
                                Step.Renew -> NewPassword(z, copy, more, recovery, busy, error, onType = { error = null }, onSubmit = ::savePassword)
                                Step.Renewed -> PassedFace(more.changed, listOf(PassedRow(Lucide.CircleUser, copy.username, username)), copy.signIn) {
                                    backToCredentials()
                                    enter = true
                                }
                            }
                        }
                    }
                }
                // تحت البطاقة: حساب جديد، أو الرجوع إلى أول خطوة
                val under = @Composable {
                    when (step) {
                        Step.Credentials -> Capsule(copy.noAccount, copy.signup) { if (!Launch.web(context, BuildConfig.SIGNUP_URL)) fail("تعذّر فتح المتصفح.") }
                        Step.Reset -> Capsule(null, more.otherContact) { if (!busy) back() }
                        Step.Renewed -> Unit
                        else -> Capsule(null, copy.back) { if (!busy) backToCredentials() }
                    }
                }
                if (z.side) SideLayout(z, copy, room, { serverSheet = true }, bar, card, under) else TallLayout(z, room, { serverSheet = true }, bar, card, under)
            }
        }
    }

    if (serverSheet) ServerSheet(s.server, onDismiss = { serverSheet = false }) { url ->
        scope.launch { app.session.setServer(url) }
        serverSheet = false
    }
}

/** الشعار فوق البطاقة، والصفحة تتمرّر إن طالت عن الشاشة أو ارتفعت لوحة المفاتيح */
@Composable
private fun TallLayout(z: Sizes, room: Dp, onServer: () -> Unit, bar: @Composable () -> Unit, card: @Composable () -> Unit, under: @Composable () -> Unit) {
    val enter = rememberEntrance()
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
        Stretched(room, top = { Box(Modifier.padding(horizontal = z.gutter, vertical = 12.dp)) { bar() } }, bottom = { Footer(Modifier.padding(top = 10.dp, bottom = 14.dp)) }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = z.gutter), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Brand(z, Modifier.rise(enter, 0f), center = true, onServer)
                Spacer(Modifier.height(if (z.low) 16.dp else 28.dp))
                Box(Modifier.widthIn(max = 460.dp).rise(enter, 0.22f)) { card() }
                Spacer(Modifier.height(if (z.low) 14.dp else 18.dp))
                Box(Modifier.rise(enter, 0.4f)) { under() }
            }
        }
    }
}

/** الشعار في جهة البداية ثابت، والبطاقة في الجهة الأخرى تتمرّر وحدها */
@Composable
private fun SideLayout(z: Sizes, copy: Copy, room: Dp, onServer: () -> Unit, bar: @Composable () -> Unit, card: @Composable () -> Unit, under: @Composable () -> Unit) {
    val enter = rememberEntrance()
    val c = Theme.c
    val form = @Composable { modifier: Modifier, height: Dp ->
        Column(modifier.fillMaxHeight().verticalScroll(rememberScrollState())) {
            Stretched(height) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = if (z.roomy) 24.dp else z.gutter, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.widthIn(max = 460.dp).rise(enter, 0.22f)) { card() }
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.rise(enter, 0.4f)) { under() }
                }
            }
        }
    }
    if (z.roomy) {
        Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 48.dp)) {
            Box(Modifier.padding(top = 28.dp)) { bar() }
            BoxWithConstraints(Modifier.weight(1f)) {
                val height = maxHeight
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).rise(enter, 0f)) {
                        Brand(z, Modifier, center = false, onServer)
                        Spacer(Modifier.height(22.dp))
                        Text(copy.tagline, style = Theme.t.title.copy(fontSize = 28.sp, lineHeight = 40.sp), color = c.text)
                        Spacer(Modifier.height(4.dp))
                        Text(copy.promise, style = Theme.t.body.copy(fontSize = 17.sp, lineHeight = 28.sp), color = c.textDim)
                    }
                    form(Modifier.weight(1f), height)
                }
            }
            Footer(Modifier.padding(bottom = 28.dp), center = false)
        }
    } else {
        Row(Modifier.fillMaxSize().imePadding()) {
            Column(Modifier.weight(0.44f).fillMaxHeight().padding(start = z.gutter, end = 8.dp)) {
                Box(Modifier.padding(top = 12.dp)) { bar() }
                Column(Modifier.weight(1f).fillMaxWidth().rise(enter, 0f), verticalArrangement = Arrangement.Center) { Brand(z, Modifier, center = false, onServer) }
                Footer(Modifier.padding(bottom = 12.dp), center = false)
            }
            form(Modifier.weight(0.56f), room)
        }
    }
}

/** دخول هادئ مرة واحدة: الشعار ثم البطاقة ثم ما تحتها. لا يُعاد بعد تدوير الشاشة */
@Composable
private fun rememberEntrance(): () -> Float {
    var seen by rememberSaveable { mutableStateOf(false) }
    val motion = motionAllowed()
    val p = remember { Animatable(if (seen || !motion) 1f else 0f) }
    LaunchedEffect(Unit) {
        seen = true
        p.animateTo(1f, tween(900, easing = LinearEasing))
    }
    return { p.value }
}

/** يصعد قليلاً ويظهر؛ [after] متى يبدأ من عمر الحركة كلها */
private fun Modifier.rise(progress: () -> Float, after: Float): Modifier = graphicsLayer {
    val t = EaseOutCubic.transform(((progress() - after) / 0.6f).coerceIn(0f, 1f))
    alpha = t
    translationY = (1f - t) * 26.dp.toPx()
}

// ---------------------------------------------------------------------
// الشعار والشريط العلوي والتذييل
// ---------------------------------------------------------------------

/** الشعار على لوح زجاجي وتحته اسم المنتج؛ ضغطة مطوّلة على الشعار تفتح عنوان الخادم */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Brand(z: Sizes, modifier: Modifier, center: Boolean, onServer: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(z.mark * 0.32f)
    val light = if (c.dark) c.glow.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.72f)
    Column(modifier, horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start) {
        Box(
            Modifier
                .size(z.mark)
                // هالة ضوء خفيفة خلف الشعار
                .drawBehind { (size.width * 1.5f).let { r -> drawCircle(Brush.radialGradient(listOf(light, light.copy(alpha = 0f)), radius = r), r) } }
                .glass(shape, Pane.Lit)
                .clip(shape)
                .combinedClickable(remember { MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = onServer),
            contentAlignment = Alignment.Center,
        ) { Image(painterResource(R.drawable.brand_mark), "Madix Nexus", Modifier.size(z.mark * 0.74f)) }
        Spacer(Modifier.height(if (z.low) 10.dp else 16.dp))
        Text(
            buildAnnotatedString {
                append("Madix ")
                withStyle(SpanStyle(color = c.primary)) { append("Nexus") }
            },
            style = Theme.t.display.copy(fontSize = z.name, lineHeight = z.name * 1.25f, textDirection = TextDirection.Ltr), color = c.text, maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** اللغة في طرف والوضع الليلي في الآخر */
@Composable
private fun TopBar(copy: Copy, dark: Boolean, onLanguage: () -> Unit, onTheme: () -> Unit) {
    val c = Theme.c
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(if (dark) Lucide.Sun else Lucide.Moon, onTheme, label = if (dark) copy.lightMode else copy.darkMode)
        Row(
            Modifier.height(44.dp).glass(ChipShape, Pane.Round).clip(ChipShape).pressable(onClick = onLanguage).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Lucide.Globe, null, tint = c.text, modifier = Modifier.size(18.dp))
            Text(copy.switchTo, style = Theme.t.bodyStrong, color = c.text, maxLines = 1)
        }
    }
}

@Composable
private fun Footer(modifier: Modifier, center: Boolean = true) {
    val c = Theme.c
    val style = Theme.t.caption.copy(fontWeight = FontWeight.Medium, textDirection = TextDirection.Ltr)
    Box(modifier.fillMaxWidth(), contentAlignment = if (center) Alignment.Center else Alignment.CenterStart) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("© ${Year.now().value} Madix Nexus", style = style, color = c.textDim)
                Box(Modifier.width(1.dp).height(12.dp).background(c.strokeStrong))
                Text("v${BuildConfig.VERSION_NAME}", style = style, color = c.textDim)
            }
        }
    }
}

/** كبسولة زجاج تحت البطاقة: سؤال وجوابه، أو الرجوع */
@Composable
private fun Capsule(prompt: String?, action: String, onClick: () -> Unit) {
    val c = Theme.c
    FlowRow(
        Modifier.glass(RoundedCornerShape(24.dp), Pane.Round).clip(RoundedCornerShape(24.dp)).pressable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (prompt != null) Text(prompt, style = Theme.t.body, color = c.textDim, maxLines = 1)
        Text(action, style = Theme.t.bodyStrong, color = c.primary, maxLines = 1)
    }
}

// ---------------------------------------------------------------------
// خطوات البطاقة
// ---------------------------------------------------------------------

@Composable
internal fun Heading(z: Sizes, title: String, intro: String) {
    val c = Theme.c
    Text(title, style = Theme.t.display.copy(fontSize = z.title, lineHeight = z.title * 1.4f), color = c.text)
    Spacer(Modifier.height(3.dp))
    Text(intro, style = Theme.t.body.copy(fontSize = 14.5.sp, lineHeight = 23.sp), color = c.textDim)
    Spacer(Modifier.height(if (z.low) 14.dp else 20.dp))
}

@Composable
private fun Credentials(
    z: Sizes, copy: Copy,
    username: String, onUsername: (String) -> Unit, password: String, onPassword: (String) -> Unit,
    userMissing: Boolean, passMissing: Boolean, userFocus: FocusRequester, passFocus: FocusRequester,
    keep: Boolean, onKeep: (Boolean) -> Unit, forgot: Boolean, busy: Boolean, bio: Boolean, error: String?,
    onForgot: () -> Unit, onSubmit: () -> Unit, onBio: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Heading(z, copy.title, copy.intro)
        Entry(z, username, onUsername, copy.username, Lucide.User, if (userMissing) copy.usernameHint else null, userFocus, imeAction = ImeAction.Next, onIme = { val _ = runCatching { passFocus.requestFocus() } })
        Spacer(Modifier.height(z.gap))
        Entry(z, password, onPassword, copy.password, Lucide.Lock, if (passMissing) copy.passwordHint else null, passFocus, reveal = copy.showPassword to copy.hidePassword, imeAction = ImeAction.Done, onIme = onSubmit)
        Row(Modifier.fillMaxWidth().padding(top = z.gap), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Remember(copy.remember, keep, onKeep)
            if (forgot) {
                Text(
                    copy.forgot, style = Theme.t.bodyStrong.copy(fontSize = 14.sp), color = Theme.c.primary, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).pressable(haptic = false, onClick = onForgot).padding(horizontal = 6.dp, vertical = 8.dp),
                )
            }
        }
        Alert(error)
        Row(Modifier.fillMaxWidth().padding(top = if (z.low) 12.dp else 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(copy.signIn, onSubmit, Modifier.weight(1f), loading = busy, height = z.field - 2.dp)
            if (bio) {
                Box(
                    Modifier.size(z.field - 2.dp).glass(ButtonShape, Pane.Lit).clip(ButtonShape).pressable(enabled = !busy, onClick = onBio),
                    contentAlignment = Alignment.Center,
                ) { Icon(Lucide.Fingerprint, copy.bio, tint = Theme.c.primary, modifier = Modifier.size(28.dp)) }
            }
        }
    }
}

@Composable
private fun Choose(z: Sizes, copy: Copy, networks: List<NetworkChoice>, busy: Boolean, error: String?, onPick: (NetworkChoice) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Heading(z, copy.chooseTitle, copy.chooseIntro)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            networks.forEach { n -> NetworkRow(copy, n, enabled = !busy && n.usable) { onPick(n) } }
        }
        Alert(error)
    }
}

@Composable
private fun Code(z: Sizes, copy: Copy, code: String, onCode: (String) -> Unit, busy: Boolean, error: String?, onSubmit: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Heading(z, copy.codeTitle, copy.codeIntro)
        CodeField(code, onCode, Modifier.fillMaxWidth().semantics { contentDescription = copy.codeLabel }, failed = error != null, onDone = onSubmit)
        Alert(error)
        Button(copy.verify, onSubmit, Modifier.fillMaxWidth().padding(top = if (z.low) 14.dp else 20.dp), loading = busy, enabled = code.length >= 6, height = z.field - 2.dp)
    }
}

/** حقل غائر في الزجاج: تسميته بداخله، وتصغر وتصعد حين يُكتب فيه */
@Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
@Composable
internal fun Entry(
    z: Sizes, value: String, onValue: (String) -> Unit, label: String, icon: ImageVector, error: String?, requester: FocusRequester,
    reveal: Pair<String, String>? = null, keyboard: KeyboardType = KeyboardType.Ascii, imeAction: ImeAction, onIme: () -> Unit,
) {
    val c = Theme.c
    var focused by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    val edge by animateColorAsState(if (error != null) c.danger else if (focused) c.primary else c.stroke, tween(200), label = "edge")
    val tint by animateColorAsState(if (error != null) c.danger else if (focused) c.primary else c.textDim, tween(200), label = "tint")
    val up by animateFloatAsState(if (focused || value.isNotEmpty()) 1f else 0f, tween(180), label = "up")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val text = Theme.t.body.copy(fontSize = 16.sp, lineHeight = 24.sp)
    Column {
        Row(
            Modifier.fillMaxWidth().height(z.field).well(RoundedCornerShape(21.dp), edge, if (focused || error != null) 1.6.dp else 1.dp).padding(start = 18.dp, end = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(13.dp))
            BasicTextField(
                value = value,
                onValueChange = onValue,
                modifier = Modifier.weight(1f).fillMaxHeight().focusRequester(requester).onFocusChanged { focused = it.isFocused },
                singleLine = true,
                textStyle = text.copy(color = c.text, textAlign = if (rtl) TextAlign.Right else TextAlign.Left, textDirection = TextDirection.Content),
                cursorBrush = SolidColor(c.primary),
                visualTransformation = if (reveal != null && !shown) PasswordVisualTransformation('\u2022') else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (reveal != null) KeyboardType.Password else keyboard, imeAction = imeAction, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onNext = { onIme() }, onDone = { onIme() }),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        Text(
                            label, style = text, color = if (up > 0.5f) tint else c.textDim, maxLines = 1,
                            modifier = Modifier.graphicsLayer {
                                val k = 1f - 0.22f * up
                                scaleX = k
                                scaleY = k
                                translationY = -up * z.field.toPx() * 0.21f
                                transformOrigin = TransformOrigin(if (rtl) 1f else 0f, 0.5f)
                            },
                        )
                        Box(Modifier.fillMaxWidth().offset(y = z.field * 0.15f), propagateMinConstraints = true) { inner() }
                    }
                },
            )
            if (reveal != null) {
                Box(Modifier.size(44.dp).clip(CircleShape).pressable(haptic = false) { shown = !shown }, contentAlignment = Alignment.Center) {
                    Crossfade(shown, animationSpec = tween(200), label = "eye") { open ->
                        Icon(if (open) Lucide.EyeOff else Lucide.Eye, if (open) reveal.second else reveal.first, tint = c.textDim, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        FieldError(error)
    }
}

@Composable
private fun FieldError(message: String?) {
    // آخر رسالة تبقى ظاهرة وهي تختفي
    val last = remember { arrayOf("") }
    if (message != null) last[0] = message
    AnimatedVisibility(message != null, enter = fadeIn(tween(180)) + expandVertically(tween(200)), exit = fadeOut(tween(140)) + shrinkVertically(tween(180))) {
        Text(last[0], style = Theme.t.label, color = Theme.c.danger, modifier = Modifier.padding(start = 8.dp, top = 6.dp))
    }
}

/** «تذكّرني»: دونه لا يُحفظ رمز الدخول على الجهاز، فتنتهي الجلسة بإغلاق التطبيق */
@Composable
private fun Remember(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = Theme.c
    val box = RoundedCornerShape(8.dp)
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).toggleable(checked, role = Role.Checkbox, onValueChange = onChange).padding(end = 8.dp, top = 8.dp, bottom = 8.dp, start = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).then(if (checked) Modifier.gleam(box, glow = 3.dp) else Modifier.well(box, c.strokeStrong)), contentAlignment = Alignment.Center) {
            if (checked) Icon(Lucide.Check, null, tint = c.skin.ink, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(label, style = Theme.t.body.copy(fontSize = 14.5.sp), color = c.text, maxLines = 1)
    }
}

/** رسالة خطأ من الخادم أو الاتصال، تظهر وتختفي بهدوء */
@Composable
internal fun Alert(message: String?) {
    // آخر رسالة تبقى ظاهرة وهي تختفي
    val last = remember { arrayOf("") }
    if (message != null) last[0] = message
    val c = Theme.c
    AnimatedVisibility(message != null, enter = fadeIn(tween(220)) + expandVertically(tween(260)), exit = fadeOut(tween(160)) + shrinkVertically(tween(220))) {
        Row(
            Modifier.padding(top = 14.dp).fillMaxWidth().glass(RoundedCornerShape(18.dp), tint = c.danger, shade = false).padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(Lucide.CircleAlert, null, tint = c.danger, modifier = Modifier.padding(top = 2.dp).size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(last[0], style = Theme.t.body, color = c.text)
        }
    }
}

/** شبكة من شبكات الحساب */
@Composable
private fun NetworkRow(copy: Copy, n: NetworkChoice, enabled: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (n.usable) 1f else Faded }
            .glass(shape, Pane.Lit, shade = n.usable)
            .clip(shape)
            .pressable(enabled = enabled, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconOrb(Lucide.Network, c.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(n.name, style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(n.slug, style = Theme.t.label.copy(textDirection = TextDirection.Ltr), color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (n.owner) Tag(copy.owner, c.primary, Modifier.padding(start = 8.dp))
        if (!n.usable) Tag(copy.suspended, c.danger, Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
        Icon(Lucide.ChevronLeft, null, tint = c.textDim, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = if (copy.en) 180f else 0f })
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
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(18.dp), tint = if (ok) c.success else c.danger).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (ok) Lucide.CircleCheck else Lucide.CircleAlert, null, tint = if (ok) c.success else c.danger, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(msg, style = Theme.t.body, color = c.text)
                }
                Spacer(Modifier.height(12.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button("حفظ", { normalized()?.let(onSave) ?: run { result = false to "العنوان غير صالح." } }, Modifier.weight(1f), icon = Lucide.Save)
                Button("فحص", {
                    val u = normalized() ?: run { result = false to "العنوان غير صالح."; return@Button }
                    busy = true
                    scope.launch {
                        result = runCatching { app.repo.info(Endpoint(u, null, null), root = true) }
                            .fold({ true to (it.network?.name?.takeIf { n -> n.isNotBlank() } ?: "متصل") + (if (it.version.isNotBlank()) " · ${it.version}" else "") }, { false to it.friendly() })
                        busy = false
                    }
                }, Modifier.weight(1f), icon = Lucide.Activity, tone = Tone.Neutral, loading = busy)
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
