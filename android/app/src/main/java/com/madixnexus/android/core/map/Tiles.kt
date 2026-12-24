package com.madixnexus.android.core.map

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

/** خلفيات الخريطة، من مصادر خريطة الموقع نفسها حين لا يكون فيه مفتاح Google */
enum class MapBase(val attribution: String) {
    Street("© OpenStreetMap"),
    Satellite("Imagery © Esri");

    /** طبقات البلاطة من الأسفل للأعلى: في القمر الصناعي صورة وفوقها الحدود والأسماء */
    fun layers(z: Int, x: Int, y: Int): List<String> = when (this) {
        Street -> listOf("https://tile.openstreetmap.org/$z/$x/$y.png")
        Satellite -> listOf(
            "$ESRI/World_Imagery/MapServer/tile/$z/$y/$x",
            "$ESRI/Reference/World_Boundaries_and_Places/MapServer/tile/$z/$y/$x",
        )
    }
}

private const val ESRI = "https://server.arcgisonline.com/ArcGIS/rest/services"

/** حدود التكبير كما في خريطة الموقع */
const val MAP_MAX_ZOOM = 19
const val MAP_MIN_ZOOM = 3f

// إسقاط ميركاتور كبلاطات الخرائط: الإحداثيات في مربع العالم 0..1

fun mercX(lng: Double): Double = (lng + 180.0) / 360.0

fun mercY(lat: Double): Double {
    val r = lat.coerceIn(-85.05112878, 85.05112878) * PI / 180.0
    return (1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0
}

/** عكس الإسقاط: خط الطول والعرض من مربع العالم */
fun lngOf(x: Double): Double = x * 360.0 - 180.0

fun latOf(y: Double): Double = atan(sinh(PI * (1.0 - 2.0 * y))) * 180.0 / PI

/** عرض العالم بالبكسل عند تكبير [zoom]، وكل بلاطة [tilePx] بكسل في مستواها */
fun worldPx(zoom: Float, tilePx: Float): Double = tilePx * 2.0.pow(zoom.toDouble())

/** أمتار البكسل الواحد عند خط العرض [lat] */
fun metersPerPx(lat: Double, zoom: Float, tilePx: Float): Double = 40_075_016.0 * cos(lat * PI / 180.0) / worldPx(zoom, tilePx)

/** المسافة على الأرض بالأمتار */
fun metersBetween(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val a = sin((lat2 - lat1) * PI / 360.0).pow(2) + cos(lat1 * PI / 180.0) * cos(lat2 * PI / 180.0) * sin((lng2 - lng1) * PI / 360.0).pow(2)
    return 2 * 6_371_008.8 * asin(sqrt(a.coerceAtMost(1.0)))
}

/** البلاطات الظاهرة: مستواها z، ومجال الأعمدة x0..x1 والصفوف y0..y1 */
data class TileRange(val z: Int, val x0: Int, val x1: Int, val y0: Int, val y1: Int)

/** البلاطات التي تغطي شاشة w × h مركزها (cx, cy) من العالم: مستوى البلاطات أقرب عدد صحيح للتكبير */
fun tileRange(cx: Double, cy: Double, zoom: Float, w: Float, h: Float, tilePx: Float): TileRange {
    val z = zoom.roundToInt().coerceIn(0, MAP_MAX_ZOOM)
    val n = 1 shl z
    val world = worldPx(zoom, tilePx)
    fun cell(v: Double) = floor(v * n).toInt().coerceIn(0, n - 1)
    return TileRange(z, cell(cx - w / 2 / world), cell(cx + w / 2 / world), cell(cy - h / 2 / world), cell(cy + h / 2 / world))
}

/** أكبر تكبير صحيح يُظهر مدى النقاط (spanX × spanY من العالم) في مساحة w × h. حده 16 كالموقع، ونقطة واحدة تُعرض بتكبير 15 */
fun fitZoom(spanX: Double, spanY: Double, w: Float, h: Float, tilePx: Float): Float {
    if (spanX <= 0.0 && spanY <= 0.0) return 15f
    val zx = if (spanX > 0) log2(w / (spanX * tilePx)) else Double.MAX_VALUE
    val zy = if (spanY > 0) log2(h / (spanY * tilePx)) else Double.MAX_VALUE
    return floor(min(zx, zy)).toFloat().coerceIn(MAP_MIN_ZOOM, 16f)
}

/** يجمع مصفوفتي ألوان 4×5 (الإزاحة بمقياس 0..255): يطبّق [first] ثم [then] */
fun chainColors(first: FloatArray, then: FloatArray): FloatArray = FloatArray(20).also { out ->
    for (r in 0 until 4) {
        for (c in 0 until 5) {
            var v = if (c == 4) then[r * 5 + 4] else 0f
            for (k in 0 until 4) v += then[r * 5 + k] * first[k * 5 + c]
            out[r * 5 + c] = v
        }
    }
}

/** مصفوفة الخريطة الداكنة كما في الموقع: invert(1) hue-rotate(180deg) brightness() contrast() */
fun darkTileMatrix(black: Boolean): FloatArray {
    val b = if (black) 0.72f else 0.92f
    val k = if (black) 1.05f else 0.9f
    val invert = floatArrayOf(-1f, 0f, 0f, 0f, 255f, 0f, -1f, 0f, 0f, 255f, 0f, 0f, -1f, 0f, 255f, 0f, 0f, 0f, 1f, 0f)
    // تدوير الصبغة 180° بمعاملات مرشّح CSS
    val hue = floatArrayOf(
        -0.574f, 1.43f, 0.144f, 0f, 0f,
        0.426f, 0.43f, 0.144f, 0f, 0f,
        0.426f, 1.43f, -0.856f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )
    val bright = floatArrayOf(b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    val shift = (0.5f - 0.5f * k) * 255f
    val contrast = floatArrayOf(k, 0f, 0f, 0f, shift, 0f, k, 0f, 0f, shift, 0f, 0f, k, 0f, shift, 0f, 0f, 0f, 1f, 0f)
    return chainColors(chainColors(chainColors(invert, hue), bright), contrast)
}

fun darkTiles(black: Boolean): ColorFilter = ColorFilter.colorMatrix(ColorMatrix(darkTileMatrix(black)))

/**
 * بلاطات الخريطة: في الذاكرة، وعلى القرص أسبوعاً على الأقل كما تطلب سياسة OpenStreetMap.
 * كل بلاطة تُطلب مرة واحدة، وتُلغى طلبات ما خرج من الشاشة، و[version] يزيد كلما وصلت بلاطة فتُرسم.
 * يُستعمل من الخيط الرئيسي فقط.
 */
class TileStore(base: OkHttpClient) {
    // OpenStreetMap يسمح باتصالين على الأكثر؛ صور Esri في طبقتين فتأخذ أكثر
    private val osm = base.newBuilder().dispatcher(Dispatcher().apply { maxRequestsPerHost = 2 }).build()
    private val other = base.newBuilder().dispatcher(Dispatcher().apply { maxRequestsPerHost = 6 }).build()
    private val main = Handler(Looper.getMainLooper())
    private val memory = object : LruCache<String, ImageBitmap>(cacheBytes()) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }
    private val calls = HashMap<String, Call>()
    private val failed = HashMap<String, Long>()

    var version by mutableIntStateOf(0)
        private set

    operator fun get(url: String): ImageBitmap? = memory.get(url)

    /** عدد البلاطات التي تُجلب الآن */
    internal val pending: Int get() = calls.size

    /** يطلب الناقص من [urls] بترتيبها (الأقرب لوسط الشاشة أولاً)، ويلغي طلبات ما لم يعد بينها */
    fun want(urls: List<String>) {
        val keep = urls.toHashSet()
        val open = calls.entries.iterator()
        while (open.hasNext()) {
            val (url, call) = open.next()
            if (url !in keep) {
                call.cancel()
                open.remove()
            }
        }
        val now = SystemClock.uptimeMillis()
        for (url in urls) {
            if (url in calls || memory.get(url) != null) continue
            val at = failed[url]
            if (at != null && now - at < RETRY_MS) continue
            fetch(url, offline = false)
        }
    }

    /** عند مغادرة الخريطة: تُلغى الطلبات ويبقى في الذاكرة ربعها لعودة سريعة */
    fun release() {
        calls.values.forEach { it.cancel() }
        calls.clear()
        failed.clear()
        memory.trimToSize(memory.maxSize() / 4)
    }

    private fun fetch(url: String, offline: Boolean) {
        val request = Request.Builder().url(url).apply { if (offline) cacheControl(CacheControl.FORCE_CACHE) }.build()
        val call = (if ("openstreetmap.org" in url) osm else other).newCall(request)
        calls[url] = call
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                main.post { finish(url, call, null, offline) }
            }

            override fun onResponse(call: Call, response: Response) {
                val image = response.use { r ->
                    if (!r.isSuccessful) null
                    else runCatching { BitmapFactory.decodeStream(r.body.byteStream()) }.getOrNull()?.asImageBitmap()?.also { it.prepareToDraw() }
                }
                main.post { finish(url, call, image, offline) }
            }
        })
    }

    private fun finish(url: String, call: Call, image: ImageBitmap?, offline: Boolean) {
        // أُلغي الطلب أو حلّ محله غيره
        if (calls[url] !== call) return
        calls.remove(url)
        when {
            image != null -> {
                memory.put(url, image)
                failed.remove(url)
                version++
            }
            // بلا شبكة: تُعرض النسخة المحفوظة على القرص ولو قديمة
            !offline -> fetch(url, offline = true)
            else -> failed[url] = SystemClock.uptimeMillis()
        }
    }

    companion object {
        private const val WEEK = 7 * 24 * 3600
        private const val RETRY_MS = 15_000L

        private fun cacheBytes(): Int = (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(48L * 1024 * 1024).toInt()

        /**
         * عميل البلاطات: منفصل عن عميل الخادم فلا يحمل رمز الدخول، ويعرّف بالتطبيق كما تطلب سياسة OpenStreetMap،
         * ويحفظ البلاطة على القرص أسبوعاً على الأقل.
         */
        fun client(cacheDir: File, userAgent: String): OkHttpClient = OkHttpClient.Builder()
            .cache(Cache(File(cacheDir, "map-tiles"), 128L * 1024 * 1024))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build()) }
            .addNetworkInterceptor { chain ->
                val r = chain.proceed(chain.request())
                if (r.isSuccessful && r.cacheControl.maxAgeSeconds < WEEK) {
                    r.newBuilder().header("Cache-Control", "public, max-age=$WEEK").removeHeader("Expires").removeHeader("Pragma").build()
                } else r
            }
            .build()
    }
}
