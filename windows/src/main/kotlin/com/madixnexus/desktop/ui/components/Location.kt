package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Launch
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.core.os.WindowsLocation
import com.madixnexus.desktop.core.latin
import com.madixnexus.desktop.data.IdName
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.launch
import java.util.Locale

/** نص إحداثية للحقل: سبع منازل كحد أقصى بلا أصفار زائدة */
fun coord(v: Double?): String = v?.let { String.format(Locale.US, "%.7f", it).trimEnd('0').trimEnd('.') }.orEmpty()

/** إدخال الإحداثية: أرقام وإشارة سالب ونقطة واحدة (الأرقام العربية تُحوَّل) */
fun coordInput(raw: String): String {
    val latin = raw.latin()
    val sb = StringBuilder()
    latin.forEachIndexed { i, ch ->
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '-' && i == 0 -> sb.append(ch)
            ch == '.' && '.' !in sb -> sb.append(ch)
        }
    }
    return sb.toString().take(13)
}

/**
 * حقول الموقع كما في الموقع: البرج أو الموقع (اختياري)، والإحداثيات مع تعبئتها من موقع الجهاز الحالي (خدمة الموقع في ويندوز).
 */
@Composable
fun LocationFields(
    lat: String,
    lng: String,
    onLat: (String) -> Unit,
    onLng: (String) -> Unit,
    modifier: Modifier = Modifier,
    sites: List<IdName>? = null,
    siteId: Long? = null,
    onSite: (Long?) -> Unit = {},
    error: String? = null,
) {
    val context = LocalContext.current
    val c = Theme.c
    val locator = rememberLocator { lat, lng ->
        onLat(coord(lat))
        onLng(coord(lng))
    }
    val locating = locator.busy

    Column(modifier) {
        if (sites != null) {
            Picker(
                "البرج / الموقع", sites, sites.firstOrNull { it.id == siteId }, IdName::name, { onSite(it.id) },
                icon = Lucide.RadioTower, allowNone = "بلا موقع", onNone = { onSite(null) },
            )
            Spacer(Modifier.height(12.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Field(lat, { onLat(coordInput(it)) }, "خط العرض", Modifier.weight(1f), icon = Lucide.MapPin, keyboard = KeyboardType.Decimal, ltr = true, error = error)
            Field(lng, { onLng(coordInput(it)) }, "خط الطول", Modifier.weight(1f), keyboard = KeyboardType.Decimal, ltr = true)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (WindowsLocation.supported) ActionChip("موقعي الحالي", Lucide.LocateFixed, locator.find, enabled = !locating)
            if (locating) {
                Box(Modifier.size(28.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = c.primary, strokeWidth = 2.dp)
                }
            }
            val la = lat.toDoubleOrNull()
            val lo = lng.toDoubleOrNull()
            if (la != null && lo != null && !locating) {
                ActionChip("الخريطة", Lucide.Map, { Launch.map(context, la, lo) }, tint = c.accent)
            }
            if ((lat.isNotEmpty() || lng.isNotEmpty()) && !locating) {
                Icon(
                    Lucide.X, "مسح", tint = c.textFaint,
                    modifier = Modifier.size(34.dp).clip(CircleShape).pressable { onLat(""); onLng("") }.padding(8.dp),
                )
            }
        }
    }
}

/** طلب مكان الجهاز من ويندوز: [busy] أثناء البحث، و[find] يبدأه */
class Locator(val busy: Boolean, val find: () -> Unit)

@Composable
fun rememberLocator(onFound: (lat: Double, lng: Double) -> Unit): Locator {
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val found by rememberUpdatedState(onFound)
    var busy by remember { mutableStateOf(false) }
    return Locator(busy) {
        if (busy) return@Locator
        busy = true
        scope.launch {
            val r = try { WindowsLocation.current() } finally { busy = false }
            when (r) {
                is WindowsLocation.Result.Ok -> found(r.lat, r.lng)
                WindowsLocation.Result.Denied -> notice.error("خدمة الموقع متوقفة أو غير مسموحة في إعدادات ويندوز.")
                WindowsLocation.Result.Failed -> notice.error("تعذّر تحديد الموقع الحالي.")
            }
        }
    }
}
