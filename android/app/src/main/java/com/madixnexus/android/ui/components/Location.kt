package com.madixnexus.android.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.madixnexus.android.core.Launch
import com.madixnexus.android.data.IdName
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** نص إحداثية للحقل: سبع منازل كحد أقصى بلا أصفار زائدة */
fun coord(v: Double?): String = v?.let { String.format(Locale.US, "%.7f", it).trimEnd('0').trimEnd('.') }.orEmpty()

/** إدخال الإحداثية: أرقام وإشارة سالب ونقطة واحدة (الأرقام العربية تُحوَّل) */
fun coordInput(raw: String): String {
    val latin = raw.map { ch -> if (ch in '٠'..'٩') '0' + (ch - '٠') else if (ch == '٫') '.' else ch }.joinToString("")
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
 * حقول الموقع كما في الموقع: البرج أو الموقع (اختياري)، والإحداثيات مع تعبئتها من موقع الهاتف الحالي.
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
    val locator = rememberLocator { loc ->
        onLat(coord(loc.latitude))
        onLng(coord(loc.longitude))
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
            ActionChip("موقعي الحالي", Lucide.LocateFixed, locator.find, enabled = !locating)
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

/** طلب مكان الهاتف: [busy] أثناء البحث، و[find] يطلب الإذن إن لزم ثم يبدأ */
class Locator(val busy: Boolean, val find: () -> Unit)

@Composable
fun rememberLocator(onFound: (Location) -> Unit): Locator {
    val context = LocalContext.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val found by rememberUpdatedState(onFound)
    var busy by remember { mutableStateOf(false) }

    fun locate() {
        busy = true
        scope.launch {
            val loc = try { currentLocation(context) } finally { busy = false }
            if (loc != null) found(loc)
            else notice.error(if (!locationEnabled(context)) "خدمة الموقع متوقفة على الهاتف." else "تعذّر تحديد الموقع الحالي.")
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) locate() else notice.error("لم يُمنح إذن الوصول إلى الموقع.")
    }
    return Locator(busy) {
        if (busy) return@Locator
        if (hasLocationPermission(context)) locate()
        else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun locationEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lm.isLocationEnabled
    else lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
}

/** موقع الهاتف الحالي: آخر قراءة حديثة إن وُجدت، وإلا قراءة جديدة خلال 20 ثانية */
private suspend fun currentLocation(context: Context): Location? {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fine && !coarse) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val enabled = lm.getProviders(true)
    val provider = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManager.FUSED_PROVIDER in enabled -> LocationManager.FUSED_PROVIDER
        fine && LocationManager.GPS_PROVIDER in enabled -> LocationManager.GPS_PROVIDER
        LocationManager.NETWORK_PROVIDER in enabled -> LocationManager.NETWORK_PROVIDER
        else -> return null
    }
    val recent = enabled.mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
        .filter { System.currentTimeMillis() - it.time < 120_000 }
        .minByOrNull { it.accuracy }
    if (recent != null && recent.accuracy <= 50f) return recent
    return withTimeoutOrNull(20_000) {
        suspendCancellableCoroutine { cont ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                lm.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { loc -> if (cont.isActive) cont.resume(loc ?: recent) }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        lm.removeUpdates(this)
                        if (cont.isActive) cont.resume(location)
                    }
                }
                cont.invokeOnCancellation { lm.removeUpdates(listener) }
                lm.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
            }
        }
    } ?: recent
}
