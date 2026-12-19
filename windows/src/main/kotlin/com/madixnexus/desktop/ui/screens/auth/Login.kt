package com.madixnexus.desktop.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madixnexus.desktop.BuildConfig
import com.madixnexus.desktop.ui.brand.brandMark
import com.madixnexus.desktop.core.BioResult
import com.madixnexus.desktop.core.Biometric
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.LoginOutcome
import com.madixnexus.desktop.core.net.Endpoint
import com.madixnexus.desktop.data.NetworkChoice
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Blueprint
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.CodeField
import com.madixnexus.desktop.ui.components.Constellation
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.IconOrb
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.core.os.minimizeWindow
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.softShadow
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Brand
import com.madixnexus.desktop.ui.theme.Display
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.launch

private enum class Step { Credentials, Choose, Code }

/**
 * شاشة الدخول بكوكبة متحركة وشعار متوهّج، وتتبع ثيم التطبيق:
 * الفاتح «فجر» من الأزرق الباهت إلى الأبيض فوق شبكة المخطط، والداكن سماء كحلية.
 */
@Composable
fun LoginScreen() {
    val app = LocalApp.current
    val s by app.session.state.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val c = Theme.c

    var username by rememberSaveable { mutableStateOf(s.lastUsername) }
    var password by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var step by rememberSaveable { mutableStateOf(Step.Credentials) }
    var networks by remember { mutableStateOf<List<NetworkChoice>>(emptyList()) }
    var tenant by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var serverSheet by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val bio = s.bio
    val helloReady by produceState(Biometric.knownAvailable()) { value = Biometric.warmUp() }
    val bioUsable = bio != null && helloReady

    fun fail(msg: String) {
        error = msg
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(x, tween(55))
        }
    }

    fun handle(o: LoginOutcome) {
        when (o) {
            LoginOutcome.Success -> { password = ""; code = "" }
            is LoginOutcome.Choose -> { networks = o.networks; step = Step.Choose; error = null }
            is LoginOutcome.TwoFactor -> {
                if (step == Step.Code && code.isNotEmpty()) fail(o.message) else error = null
                code = ""; step = Step.Code
            }
            is LoginOutcome.Failure -> fail(o.message)
        }
    }

    fun submit() {
        if (busy) return
        if (username.isBlank() || password.isBlank()) { fail("أدخل اسم المستخدم وكلمة المرور."); return }
        focus.clearFocus()
        busy = true; error = null
        scope.launch {
            handle(app.auth.login(s.server, username, password, tenant, code.takeIf { step == Step.Code && it.isNotBlank() }))
            busy = false
        }
    }

    fun biometric() {
        val record = bio ?: return
        if (busy) return
        scope.launch {
            val cipher = app.auth.bioCipher()
            if (cipher == null) {
                app.auth.disableBiometric()
                fail("تغيّرت إعدادات Windows Hello. سجّل الدخول بكلمة المرور ثم فعّله من جديد.")
                return@launch
            }
            when (val r = Biometric.prompt("الدخول إلى Madix Nexus", record.name.ifBlank { record.username }, cipher)) {
                is BioResult.Ok -> {
                    busy = true; error = null
                    val ok = r.cipher ?: cipher
                    handle(app.auth.biometricLogin(ok))
                    busy = false
                }
                is BioResult.Error -> fail(r.message)
                BioResult.Cancelled -> Unit
            }
        }
    }

    LaunchedEffect(bioUsable) {
        if (bioUsable && !app.auth.manualLogout) biometric()
    }

    val dark = c.dark
    val cardShape = RoundedCornerShape(30.dp)
    Box(
        Modifier
            .fillMaxSize()
            .background(if (dark) Brush.verticalGradient(listOf(Color(0xFF0A1640), Color(0xFF060A18), Color(0xFF03060F))) else SolidColor(c.bg)),
    ) {
        if (!dark) Blueprint(Modifier.matchParentSize(), sky = Color(0xFFD0DEFF), grid = 0.72f)
        Constellation(
            Modifier.fillMaxWidth().fillMaxHeight(0.62f),
            color = if (dark) Brand.Ice else Brand.Royal, accent = if (dark) Brand.Cyan else Brand.Electric,
            count = 30, intensity = if (dark) 1f else 0.62f,
        )
        // توهج خافت خلف الشعار
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(Brand.Electric.copy(alpha = if (dark) 0.22f else 0.12f), Color.Transparent), center = Offset(size.width * 0.5f, size.height * 0.27f), radius = size.width * 0.8f),
                    radius = size.width * 0.8f, center = Offset(size.width * 0.5f, size.height * 0.27f),
                )
            },
        )
        // الهوية أعلى والبطاقة تحتها، والفراغ يتوزع بينهما بالتناسب مع طول الشاشة
        Column(
            Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.weight(0.8f))
            BrandEmblem(onLongPress = { serverSheet = true })
            Spacer(Modifier.height(14.dp))
            Wordmark()
            Spacer(Modifier.height(6.dp))
            Tagline("نظام إدارة الشبكة")
            Spacer(Modifier.height(32.dp))
            Spacer(Modifier.weight(1f))

            Column(
                Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .graphicsLayer { translationX = shake.value * density }
                    .then(if (dark) Modifier else Modifier.softShadow(cardShape, elevation = 22.dp))
                    .clip(cardShape)
                    .background(c.surface.copy(alpha = if (dark) 0.86f else 0.97f))
                    .background(Brush.verticalGradient(if (dark) listOf(Color.White.copy(alpha = 0.06f), Color.Transparent) else listOf(Color.White, Color(0xFFF6F9FF))))
                    .border(1.dp, if (dark) SolidColor(c.strokeStrong) else Brush.verticalGradient(listOf(Color.White, c.strokeStrong)), cardShape)
                    .drawWithContent {
                        drawContent()
                        // حافة علوية مضيئة بلون العلامة
                        val y = 0.75.dp.toPx()
                        drawLine(
                            Brush.horizontalGradient(listOf(Color.Transparent, Brand.Electric, Brand.Cyan, Color.Transparent)),
                            Offset(size.width * 0.16f, y), Offset(size.width * 0.84f, y), strokeWidth = 1.5.dp.toPx(),
                        )
                    }
                    .padding(22.dp),
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut()) },
                    label = "step",
                ) { st ->
                    Column {
                        when (st) {
                            Step.Credentials -> Credentials(
                                username, { username = it; error = null }, password, { password = it; error = null },
                                busy, bioUsable, onSubmit = ::submit, onBio = ::biometric,
                            )
                            Step.Choose -> Choose(networks, busy, onPick = { n -> tenant = n.slug; submit() }, onBack = { step = Step.Credentials; tenant = null; error = null })
                            Step.Code -> Code(code, { code = it; error = null }, busy, onSubmit = ::submit, onBack = { step = Step.Credentials; code = ""; error = null })
                        }
                    }
                }
                AnimatedVisibility(error != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Row(
                        Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.danger.copy(alpha = 0.12f)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Lucide.CircleAlert, null, tint = c.danger, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(error ?: "", style = Theme.t.body, color = c.text)
                    }
                }
            }
            // إنشاء الحساب من الموقع فقط
            AnimatedVisibility(step == Step.Credentials, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                SignupLink(Modifier.padding(top = 18.dp)) {
                    if (!Launch.web(context, BuildConfig.SIGNUP_URL)) fail("تعذّر فتح المتصفح.")
                }
            }
            Spacer(Modifier.height(20.dp))
            Spacer(Modifier.weight(0.45f))
            Text(
                "v${BuildConfig.VERSION_NAME}", style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textFaint,
                modifier = Modifier.navigationBarsPadding().padding(bottom = 12.dp),
            )
        }
    }

    if (serverSheet) ServerSheet(s.server, onDismiss = { serverSheet = false }) { url ->
        scope.launch { app.session.setServer(url) }
        serverSheet = false
    }
}

/** اسم المنتج كما يُكتب: «Madix» عريض و«Nexus» أخف، وتدرّج العلامة يسري فيه ببطء */
@Composable
private fun Wordmark() {
    val dark = Theme.c.dark
    val flow = rememberInfiniteTransition(label = "wordmark")
    val shift by flow.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse), label = "shift")
    val colors = if (dark) listOf(Color.White, Brand.Ice, Brand.Cyan) else listOf(Brand.Royal, Brand.Electric, Brand.Cyan)
    val text = remember {
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Madix") }
            withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(" Nexus") }
        }
    }
    BasicText(
        text,
        style = Theme.t.display.copy(fontFamily = Display, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = 0.3.sp, color = Color.Black, textDirection = TextDirection.Ltr),
        modifier = Modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // التدرّج يُرسم على حروف الاسم وحدها، ويُقرأ التحريك هنا كي لا يعاد التركيب كل إطار
                val w = size.width
                val start = -0.6f * w * shift
                drawRect(Brush.linearGradient(colors, start = Offset(start, 0f), end = Offset(start + 1.6f * w, 0f)), blendMode = BlendMode.SrcIn)
            },
    )
}

/** سطر تحت الاسم بين خطّين يتلاشيان نحو الخارج */
@Composable
private fun Tagline(text: String) {
    val c = Theme.c
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fade = listOf(Color.Transparent, c.textFaint.copy(alpha = 0.8f))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(28.dp).height(1.dp).background(Brush.horizontalGradient(if (rtl) fade.reversed() else fade)))
        Spacer(Modifier.width(10.dp))
        Text(text, style = Theme.t.body, color = c.textDim)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.width(28.dp).height(1.dp).background(Brush.horizontalGradient(if (rtl) fade else fade.reversed())))
    }
}

/** رابط إنشاء حساب جديد: يفتح صفحة التسجيل في المتصفح */
@Composable
private fun SignupLink(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .then(if (c.dark) Modifier else Modifier.softShadow(shape, elevation = 8.dp))
            .clip(shape)
            .background(c.surface.copy(alpha = if (c.dark) 0.6f else 0.95f))
            .border(1.dp, c.stroke, shape)
            .pressable(onClick = onClick)
            .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Brand.Electric, Brand.Cyan))),
            contentAlignment = Alignment.Center,
        ) { Icon(Lucide.UserPlus, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
        Spacer(Modifier.width(10.dp))
        Text("ليس لديك حساب؟", style = Theme.t.body, color = c.textDim)
        Spacer(Modifier.width(6.dp))
        Text("أنشئ حساباً", style = Theme.t.bodyStrong, color = c.primary)
        Spacer(Modifier.width(6.dp))
        Icon(Lucide.ExternalLink, null, tint = c.primary, modifier = Modifier.size(15.dp))
    }
}

/** الشعار داخل حلقتين مداريتين */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrandEmblem(onLongPress: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val dark = Theme.c.dark
    val t = rememberInfiniteTransition(label = "emblem")
    val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart), label = "a")
    val breathe by t.animateFloat(0.92f, 1.06f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "b")
    val appear = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 180f)) }
    Box(
        Modifier
            .size(136.dp)
            .graphicsLayer { scaleX = appear.value; scaleY = appear.value }
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(Brand.Electric.copy(alpha = (if (dark) 0.55f else 0.30f) * breathe), Color.Transparent)), radius = size.minDimension * 0.62f * breathe)
                rotate(a) {
                    drawArc(
                        Brush.sweepGradient(listOf(Color.Transparent, (if (dark) Brand.Cyan else Brand.Electric).copy(alpha = 0.9f), Color.Transparent)),
                        0f, 260f, false, style = Stroke(1.6.dp.toPx()),
                        topLeft = Offset(size.width * 0.06f, size.height * 0.06f),
                        size = androidx.compose.ui.geometry.Size(size.width * 0.88f, size.height * 0.88f),
                    )
                }
                rotate(-a * 1.6f) {
                    drawArc(
                        Brush.sweepGradient(listOf(Color.Transparent, if (dark) Color.White.copy(alpha = 0.7f) else Brand.Cyan.copy(alpha = 0.75f), Color.Transparent)),
                        90f, 200f, false, style = Stroke(1.dp.toPx()),
                        topLeft = Offset(size.width * 0.15f, size.height * 0.15f),
                        size = androidx.compose.ui.geometry.Size(size.width * 0.70f, size.height * 0.70f),
                    )
                }
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClick = {}, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLongPress() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(brandMark(), "Madix Nexus", Modifier.size(72.dp).clip(RoundedCornerShape(21.dp)))
    }
}

@Composable
private fun ColumnScope.Credentials(
    username: String, onUser: (String) -> Unit, password: String, onPass: (String) -> Unit,
    busy: Boolean, bio: Boolean, onSubmit: () -> Unit, onBio: () -> Unit,
) {
    val c = Theme.c
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconOrb(Lucide.Lock, c.primary, size = 40.dp, iconSize = 19.dp)
        Spacer(Modifier.width(12.dp))
        Text("تسجيل الدخول", style = Theme.t.title, color = c.text)
    }
    Spacer(Modifier.height(18.dp))
    Field(username, onUser, "اسم المستخدم", icon = Lucide.User, ltr = true)
    Spacer(Modifier.height(12.dp))
    Field(password, onPass, "كلمة المرور", icon = Lucide.KeyRound, password = true, ltr = true, imeAction = ImeAction.Done, onDone = onSubmit)
    Spacer(Modifier.height(20.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Button("دخول", onSubmit, Modifier.weight(1f), icon = Lucide.LogIn, loading = busy)
        if (bio) {
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(c.accent.copy(alpha = 0.22f), c.primary.copy(alpha = 0.12f))))
                    .border(1.dp, c.accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .pressable(enabled = !busy, onClick = onBio),
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.Fingerprint, "الدخول عبر Windows Hello", tint = c.accent, modifier = Modifier.size(26.dp)) }
        }
    }
}

@Composable
private fun ColumnScope.Choose(networks: List<NetworkChoice>, busy: Boolean, onPick: (NetworkChoice) -> Unit, onBack: () -> Unit) {
    val c = Theme.c
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(CircleShape).pressable(onClick = onBack), contentAlignment = Alignment.Center) {
            Icon(Lucide.ChevronRight, "رجوع", tint = c.text, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text("اختر الشبكة", style = Theme.t.title, color = c.text)
    }
    Spacer(Modifier.height(12.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        networks.forEach { n ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surfaceHigh)
                    .border(1.dp, c.stroke, RoundedCornerShape(18.dp))
                    .pressable(enabled = !busy && n.usable) { onPick(n) }
                    .graphicsLayer { alpha = if (n.usable) 1f else 0.5f }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconOrb(Lucide.Network, c.primary, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(n.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(n.slug, style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                }
                if (n.owner) Tag("مالك", c.warning, icon = Lucide.Crown)
                if (!n.usable) Tag("موقوفة", c.danger)
                Spacer(Modifier.width(6.dp))
                Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ColumnScope.Code(code: String, onCode: (String) -> Unit, busy: Boolean, onSubmit: () -> Unit, onBack: () -> Unit) {
    val c = Theme.c
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(CircleShape).pressable(onClick = onBack), contentAlignment = Alignment.Center) {
            Icon(Lucide.ChevronRight, "رجوع", tint = c.text, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text("رمز التحقق", style = Theme.t.title, color = c.text)
    }
    Spacer(Modifier.height(18.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        IconOrb(Lucide.ShieldCheck, c.accent, size = 58.dp, iconSize = 26.dp, shape = CircleShape)
    }
    Spacer(Modifier.height(18.dp))
    CodeField(code, onCode, onDone = { if (code.length >= 6) onSubmit() })
    Spacer(Modifier.height(20.dp))
    Button("تحقق", onSubmit, Modifier.fillMaxWidth(), icon = Lucide.ShieldCheck, loading = busy, enabled = code.length >= 6)
}

/** تغيير عنوان الخادم: مخفي خلف ضغطة مطوّلة على الشعار */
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
