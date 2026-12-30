package com.madixnexus.desktop.ui.screens.hotspot

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.madixnexus.desktop.core.dots
import com.madixnexus.desktop.data.ReadyCard
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Body
import com.madixnexus.desktop.ui.theme.SystemSans
import com.madixnexus.desktop.ui.theme.hex

// ---------------------------------------------------------------------
// معاينة أصلية للصفحة الجاهزة: الرأس والشريط والنموذج والبطاقات وصفحات ما بعد الدخول
// بقيم تجريبية مكان متغيرات MikroTik، كما تعرضها معاينة الموقع
// ---------------------------------------------------------------------

/** صورة من الجهاز قبل الرفع أو من الخادم */
internal class Pic(val local: ImageBitmap? = null, val remote: String? = null) {
    val has: Boolean get() = local != null || remote != null
}

internal data class PreviewSpec(
    val name: String,
    val tagline: String,
    val ticker: String,
    val footer: String,
    val phone: String,
    val whatsapp: String,
    val color: String,
    val layout: String,
    val font: String,
    val logo: Pic,
    val logoPlain: Boolean,
    val bg: Pic,
    val payOn: Boolean,
    val payLabel: String,
    val payIcon: Pic,
    val showAds: Boolean,
    val showPrices: Boolean,
    val cards: List<ReadyCard>,
)

/** صفحات المعاينة: الدخول والبطاقات من الصفحة نفسها، ثم صفحات MikroTik الأخرى */
internal val PreviewPages = listOf("login" to "الدخول", "alogin" to "بعد الدخول", "status" to "الحالة", "logout" to "الخروج", "error" to "الخطأ")

private val PageInk = Color(0xFF0F172A)
private val PageDim = Color(0xFF64748B)
private val PageBg = Color(0xFFF3F5F9)

/** اسم مختصر في شريط الرأس كما يكتبه الخادم */
private fun short(name: String): String {
    val s = name.trim().replace(Regex("^(شبكة|شبكه)\\s+"), "")
    return if (s.length > 18) s.take(17) + "…" else s
}

@Composable
internal fun PagePreview(spec: PreviewSpec, page: String, onPage: (String) -> Unit, modifier: Modifier = Modifier) {
    val color = hex(spec.color)
    val family = if (spec.font == "ibm-plex") Body else SystemSans
    val cardsOn = spec.showPrices && spec.cards.any { it.on }
    Box(modifier.width(292.dp).clip(RoundedCornerShape(40.dp)).background(Color(0xFF0B1220)).padding(8.dp)) {
        Column(Modifier.fillMaxWidth().height(590.dp).clip(RoundedCornerShape(32.dp)).background(PageBg)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Hero(spec, color, family, page)
                when (page) {
                    "login" -> {
                        Ticker(spec, color, family)
                        LoginBody(spec, color, family)
                    }
                    "cards" -> CardsBody(spec, color, family)
                    else -> InfoBody(page, color, family)
                }
                Foot(spec, color, family, full = page == "login" || page == "cards")
            }
            if (cardsOn && (page == "login" || page == "cards")) BottomNav(page, color, family, onPage)
        }
    }
}

private fun txt(family: FontFamily, size: TextUnit, weight: FontWeight = FontWeight.Normal, color: Color = PageInk, ltr: Boolean = false) =
    TextStyle(fontFamily = family, fontSize = size, fontWeight = weight, color = color, lineHeight = size * 1.45f, textDirection = if (ltr) TextDirection.Ltr else TextDirection.Content)

@Composable
private fun PicView(pic: Pic, modifier: Modifier, scale: ContentScale = ContentScale.Crop) {
    when {
        pic.local != null -> Image(pic.local, null, modifier, contentScale = scale)
        pic.remote != null -> AsyncImage(pic.remote, null, modifier, contentScale = scale)
    }
}

@Composable
private fun Hero(spec: PreviewSpec, color: Color, family: FontFamily, page: String) {
    val hero = spec.layout != "band"
    val ink = if (hero) Color.White else PageInk
    val big = page == "login" || page == "cards"
    val (icon, title) = when (page) {
        "cards" -> Lucide.CreditCard to "البطاقات"
        "alogin" -> Lucide.CircleCheck to "تم الاتصال بنجاح"
        "status" -> Lucide.Info to "حالة الاتصال"
        "logout" -> Lucide.LogOut to "تسجيل الخروج"
        "error" -> Lucide.TriangleAlert to "تنبيه"
        else -> Lucide.House to "الرئيسية"
    }
    val (dot, pill) = when (page) {
        "alogin" -> Color(0xFF22C55E) to "أنت الآن متصل بالإنترنت · اتصال آمن"
        "status" -> Color(0xFF22C55E) to "أنت متصل بشبكة ${spec.name}"
        "logout" -> Color(0xFF94A3B8) to "تم قطع الاتصال وحفظ الرصيد بنجاح"
        "error" -> Color(0xFFEF4444) to "تعذّر إتمام الدخول"
        else -> Color(0xFF22C55E) to "جميع الأنظمة تعمل بكفاءة · اتصال آمن"
    }
    val base = if (hero) Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.32f))) else Brush.verticalGradient(listOf(lerp(Color.White, color, 0.10f), PageBg))
    Box(Modifier.fillMaxWidth().background(base)) {
        if (hero && spec.bg.has) {
            PicView(spec.bg, Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(color.copy(alpha = 0.72f), lerp(color, Color.Black, 0.3f).copy(alpha = 0.88f)))))
        }
        // دوائر الزينة
        Box(Modifier.offset((-40).dp, (-50).dp).size(150.dp).clip(CircleShape).background(ink.copy(alpha = 0.07f)))
        Box(Modifier.align(Alignment.BottomStart).offset(30.dp, 40.dp).size(110.dp).clip(CircleShape).background(ink.copy(alpha = 0.05f)))
        if (!hero) Box(Modifier.fillMaxWidth().height(5.dp).background(color))
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (big) 26.dp else 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = ink, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, style = txt(family, 12.sp, FontWeight.Bold, ink), modifier = Modifier.weight(1f), maxLines = 1)
                Icon(Lucide.Globe, null, tint = ink.copy(alpha = 0.8f), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(short(spec.name), style = txt(family, 11.sp, FontWeight.Medium, ink.copy(alpha = 0.85f)), maxLines = 1)
            }
            if (page == "login") {
                Spacer(Modifier.height(18.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    LogoMark(spec, color, 62.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(spec.name, style = txt(family, 19.sp, FontWeight.Bold, if (hero) Color.White else color), textAlign = TextAlign.Center)
                    if (spec.tagline.isNotBlank()) Text(spec.tagline, style = txt(family, 11.sp, color = ink.copy(alpha = 0.82f)), textAlign = TextAlign.Center)
                }
            } else if (page == "cards") {
                Spacer(Modifier.height(18.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(ink.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                        Icon(Lucide.CreditCard, null, tint = ink, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("قسم البطاقات", style = txt(family, 18.sp, FontWeight.Bold, if (hero) Color.White else color))
                    Text("تصفح قائمة البطاقات المتاحة لخدمتك", style = txt(family, 11.sp, color = ink.copy(alpha = 0.82f)))
                }
            }
            if (page != "cards") {
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.align(Alignment.CenterHorizontally).clip(CircleShape).background(ink.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
                    Spacer(Modifier.width(7.dp))
                    Text(pill, style = txt(family, 10.sp, FontWeight.Medium, ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun LogoMark(spec: PreviewSpec, color: Color, size: androidx.compose.ui.unit.Dp) {
    val plain = spec.logoPlain && spec.logo.has
    Box(
        Modifier.size(size).clip(CircleShape).background(if (plain) Color.Transparent else Color.White)
            .border(if (plain) 0.dp else 3.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (spec.logo.has) PicView(spec.logo, Modifier.fillMaxSize().padding(if (plain) 0.dp else 8.dp), ContentScale.Fit)
        else Icon(Lucide.Wifi, null, tint = color, modifier = Modifier.size(size * 0.45f))
    }
}

@Composable
private fun Ticker(spec: PreviewSpec, color: Color, family: FontFamily) {
    Row(
        Modifier.padding(horizontal = 12.dp).offset(y = (-14).dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Zap, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        // شريط متحرك كما في الصفحة نفسها
        Text(
            spec.ticker.ifBlank { "أهلاً بك في ${spec.name}" }, style = txt(family, 11.sp, FontWeight.Medium), maxLines = 1,
            modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE),
        )
        Spacer(Modifier.width(8.dp))
        Text("09:41", style = txt(family, 11.sp, FontWeight.Bold, color, ltr = true))
    }
}

@Composable
private fun LoginBody(spec: PreviewSpec, color: Color, family: FontFamily) {
    Column(Modifier.padding(horizontal = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(Lucide.Shield, null, tint = color, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text("بوابة الدخول", style = txt(family, 13.sp, FontWeight.Bold))
                Text("سجل بيانات الحساب للإتصال", style = txt(family, 10.sp, color = PageDim))
            }
        }
        Spacer(Modifier.height(10.dp))
        FakeField(Lucide.User, "أدخل إسم المستخدم / رقم البطاقة", family)
        Spacer(Modifier.height(8.dp))
        FakeField(Lucide.Lock, "أدخل كلمة المرور", family)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).border(1.5.dp, PageDim.copy(alpha = 0.6f), RoundedCornerShape(4.dp)))
            Spacer(Modifier.width(6.dp))
            Text("حفظ بيانات الدخول", style = txt(family, 10.sp, color = PageDim), modifier = Modifier.weight(1f))
            Icon(Lucide.Shield, null, tint = Color(0xFF16A34A), modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text("اتصال آمن", style = txt(family, 10.sp, FontWeight.Medium, Color(0xFF16A34A)))
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brush.horizontalGradient(listOf(color, lerp(color, Color.Black, 0.2f)))).padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("تسجيل الدخول للإتصال", style = txt(family, 12.sp, FontWeight.Bold, Color.White))
            Spacer(Modifier.width(6.dp))
            Icon(Lucide.LogIn, null, tint = Color.White, modifier = Modifier.size(15.dp))
        }
        if (spec.payOn) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.5.dp, color, RoundedCornerShape(14.dp)).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(spec.payLabel.ifBlank { "الدفع" }, style = txt(family, 12.sp, FontWeight.Bold, color))
                Spacer(Modifier.width(6.dp))
                if (spec.payIcon.has) PicView(spec.payIcon, Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)), ContentScale.Fit)
                else Icon(Lucide.Wallet, null, tint = color, modifier = Modifier.size(16.dp))
            }
        }
        if (spec.showAds) {
            Spacer(Modifier.height(12.dp))
            AdSlot(color, family)
        }
    }
}

@Composable
private fun FakeField(icon: ImageVector, hint: String, family: FontFamily) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = PageDim, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(8.dp))
        Text(hint, style = txt(family, 11.sp, color = PageDim.copy(alpha = 0.8f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AdSlot(color: Color, family: FontFamily) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 64.dp, height = 44.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(Lucide.Megaphone, null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("الإعلانات", style = txt(family, 11.sp, FontWeight.Bold))
            Box(Modifier.padding(top = 5.dp).fillMaxWidth(0.8f).height(6.dp).clip(CircleShape).background(Color(0xFFE2E8F0)))
            Box(Modifier.padding(top = 4.dp).fillMaxWidth(0.5f).height(6.dp).clip(CircleShape).background(Color(0xFFE2E8F0)))
        }
    }
}

@Composable
private fun CardsBody(spec: PreviewSpec, color: Color, family: FontFamily) {
    val shown = spec.cards.filter { it.on }
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (shown.isEmpty()) {
            Text("لا توجد بطاقات معروضة حالياً.", style = txt(family, 11.sp, color = PageDim), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        shown.forEach { card ->
            val tint = if (card.color.isNotBlank()) hex(card.color, color) else color
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(4.dp).height(38.dp).clip(CircleShape).background(tint))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(card.name, style = txt(family, 12.sp, FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (card.badge.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                card.badge, style = txt(family, 9.sp, FontWeight.Bold, Color.White),
                                modifier = Modifier.clip(CircleShape).background(tint).padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    val facts = listOf(card.time, card.validity, card.data, card.speed).filter { it.isNotBlank() && it != "—" }
                    if (facts.isNotEmpty()) Text(facts.dots(), style = txt(family, 10.sp, color = PageDim), maxLines = 2)
                    if (card.desc.isNotBlank()) Text(card.desc, style = txt(family, 10.sp, color = PageDim), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                Text(card.priceText, style = txt(family, 13.sp, FontWeight.Bold, tint))
            }
        }
    }
}

@Composable
private fun InfoBody(page: String, color: Color, family: FontFamily) {
    val (ring, ringColor, title) = when (page) {
        "alogin" -> Triple(Lucide.Check, Color(0xFF16A34A), "أهلاً بك، تم الدخول بنجاح!")
        "status" -> Triple(Lucide.TrendingUp, color, "تفاصيل اتصالك الحالي")
        "logout" -> Triple(Lucide.LogOut, PageDim, "تم تسجيل الخروج بنجاح!")
        else -> Triple(Lucide.TriangleAlert, Color(0xFFDC2626), "تعذّر الاتصال")
    }
    val rows = when (page) {
        "alogin" -> listOf(Lucide.User to ("اسم المستخدم / البطاقة" to "12345678"), Lucide.Clock to ("وقت تسجيل الدخول" to "9:41 AM"), Lucide.Timer to ("الوقت المتبقي" to "23:59:00"))
        "status" -> listOf(
            Lucide.User to ("اسم المستخدم" to "12345678"), Lucide.Timer to ("الوقت المتبقي" to "23:12:40"), Lucide.Clock to ("مدة الاتصال الحالية" to "00:47:20"),
            Lucide.Download to ("التحميل (Download)" to "1.2 GB"), Lucide.Upload to ("الرفع (Upload)" to "86 MB"), Lucide.Globe to ("عنوان الـ IP" to "10.5.50.24"),
        )
        "logout" -> listOf(Lucide.User to ("اسم المستخدم / البطاقة" to "12345678"), Lucide.Clock to ("مدة الجلسة" to "00:47:20"), Lucide.Download to ("التحميل (Download)" to "1.2 GB"))
        else -> listOf(Lucide.CircleX to ("السبب" to "اسم المستخدم أو كلمة المرور غير صحيحة"))
    }
    val action = when (page) {
        "alogin" -> "انتقال الآن (يدوياً)"
        "status" -> "تسجيل الخروج وقطع الإتصال"
        "logout" -> "تسجيل الدخول مجدداً"
        else -> "رجوع لصفحة الدخول"
    }
    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(ringColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(ring, null, tint = ringColor, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = txt(family, 14.sp, FontWeight.Bold), textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(horizontal = 12.dp, vertical = 4.dp)) {
            rows.forEach { (icon, kv) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(kv.first, style = txt(family, 10.sp, color = PageDim), modifier = Modifier.weight(1f))
                    Text(kv.second, style = txt(family, 10.sp, FontWeight.Bold, ltr = kv.second.none { it in '؀'..'ۿ' }), maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            action, style = txt(family, 12.sp, FontWeight.Bold, Color.White), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(color).padding(vertical = 11.dp),
        )
    }
}

@Composable
private fun Foot(spec: PreviewSpec, color: Color, family: FontFamily, full: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (full) {
            Text(
                spec.footer.ifBlank { "${spec.name} خيارك الأمثل لإنترنت أسرع واتصال أقوى، مع تغطية واسعة ودعم متواصل لتجربة تصفح مميزة." },
                style = txt(family, 10.sp, color = PageDim), textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
        }
        Text("جميع الحقوق محفوظة - ${spec.name}", style = txt(family, 9.sp, color = PageDim.copy(alpha = 0.8f)), textAlign = TextAlign.Center)
        if (spec.phone.isNotBlank() || spec.whatsapp.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (spec.phone.isNotBlank()) Contact(Lucide.Phone, spec.phone, color, family, ltr = true)
                if (spec.whatsapp.isNotBlank()) Contact(Lucide.MessageCircle, "واتساب", Color(0xFF16A34A), family)
            }
        }
    }
}

@Composable
private fun Contact(icon: ImageVector, text: String, color: Color, family: FontFamily, ltr: Boolean = false) {
    Row(Modifier.clip(CircleShape).background(color.copy(alpha = 0.1f)).padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(11.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = txt(family, 10.sp, FontWeight.Bold, color, ltr = ltr))
    }
}

@Composable
private fun BottomNav(page: String, color: Color, family: FontFamily, onPage: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color.White).padding(vertical = 6.dp)) {
        listOf(Triple("login", Lucide.House, "الرئيسية"), Triple("cards", Lucide.CreditCard, "البطاقات")).forEach { (key, icon, label) ->
            val on = page == key
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).pressable(haptic = false) { onPage(key) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, tint = if (on) color else PageDim, modifier = Modifier.size(18.dp))
                Text(label, style = txt(family, 10.sp, if (on) FontWeight.Bold else FontWeight.Normal, if (on) color else PageDim))
            }
        }
    }
}
