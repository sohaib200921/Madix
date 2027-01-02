package com.madixnexus.desktop.core.net

import com.madixnexus.desktop.BuildConfig
import com.madixnexus.desktop.core.AppJson
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.bool
import com.madixnexus.desktop.core.obj
import com.madixnexus.desktop.core.str
import com.madixnexus.desktop.core.toJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** خطأ أعاده الخادم برسالة مفهومة */
class ApiException(
    val status: Int,
    override val message: String,
    val errors: Map<String, String> = emptyMap(),
    val body: JsonObject? = null,
) : Exception(message) {
    val twoFactor: Boolean get() = body?.bool("two_factor") == true
    val twoFactorRequired: Boolean get() = body?.bool("two_factor_required") == true
    val reset: Boolean get() = body?.bool("reset") == true
    /** انتهت مهلة خطوات التحقق برمز: تبدأ من أولها */
    val restart: Boolean get() = body?.bool("restart") == true
    val readonly: Boolean get() = body?.bool("readonly") == true
    val blocked: Boolean get() = status == 403 && body?.bool("blocked") == true
    val unauthorized: Boolean get() = status == 401
}

/** تعذّر الوصول إلى الخادم أصلاً */
class OfflineException(cause: Throwable? = null) : Exception("تعذّر الاتصال بالخادم", cause)

/** ملف نزل من الخادم */
class Download(val bytes: ByteArray, val name: String, val mime: String)

/** ملف يُرفع مع الطلب في الحقل field */
class Upload(val field: String, val name: String, val mime: String, val bytes: ByteArray)

/**
 * موقع الطلب: جذر الخادم أو شبكة محددة فيه.
 * lang: لغة رسائل الخادم لطلبات شاشة الدخول وحدها (الخادم يترجم ردوده حسب ملف تعريف اللغة)
 */
data class Endpoint(val server: String, val tenant: String?, val token: String?, val lang: String? = null)

class ApiClient(private val endpoint: () -> Endpoint) {

    /** يُستدعى عند انتهاء صلاحية رمز الدخول */
    @Volatile var onUnauthorized: (() -> Unit)? = null

    /** يُستدعى حين يرد الخادم بأن الحساب كله متوقف (انتهى الاشتراك أو أُوقف)، ومعه السبب ورابط التواصل */
    @Volatile var onBlocked: ((JsonObject) -> Unit)? = null

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "MadixNexus-Windows/${BuildConfig.VERSION_NAME}")
                    .build(),
            )
        }
        .build()

    /** أوامر تطول على الخادم (نسخة احتياطية ورفعها، استعادة، تقرير PDF، رفع ملف كبير): مهلة أطول من الطلب العادي */
    private val patient: OkHttpClient by lazy {
        http.newBuilder().readTimeout(4, TimeUnit.MINUTES).callTimeout(6, TimeUnit.MINUTES).build()
    }

    fun url(path: String, root: Boolean = false, query: Map<String, Any?> = emptyMap(), override: Endpoint? = null): HttpUrl {
        val e = override ?: endpoint()
        val base = e.server.trimEnd('/').toHttpUrlOrNull() ?: throw ApiException(0, "عنوان الخادم غير صالح.")
        val b = base.newBuilder()
        if (!root && !e.tenant.isNullOrBlank()) b.addPathSegment(e.tenant)
        b.addPathSegments("api/app/v1")
        path.trim('/').split('/').filter { it.isNotEmpty() }.forEach { b.addPathSegment(it) }
        query.forEach { (k, v) ->
            when (v) {
                null -> Unit
                is Iterable<*> -> v.forEach { b.addQueryParameter("$k[]", it.toString()) }
                else -> if (v.toString().isNotEmpty()) b.addQueryParameter(k, v.toString())
            }
        }
        return b.build()
    }

    suspend fun get(path: String, query: Map<String, Any?> = emptyMap(), root: Boolean = false, override: Endpoint? = null): JsonObject {
        val e = override ?: endpoint()
        val req = Request.Builder().url(url(path, root, query, e)).get().auth(e).lang(e).build()
        return execute(req, authed = e.token != null)
    }

    suspend fun post(path: String, body: Map<String, Any?> = emptyMap(), root: Boolean = false, override: Endpoint? = null, long: Boolean = false): JsonObject {
        val e = override ?: endpoint()
        val json = jsonOf(body)
        val url = url(path, root, override = e)
        return once("$url\n$json") { key ->
            val req = Request.Builder().url(url).post(json.toRequestBody(JSON)).header("Idempotency-Key", key).auth(e).lang(e).build()
            execute(req, authed = e.token != null, long)
        }
    }

    private class Unsure(val key: String, val at: Long)

    /** أوامر انقطع الاتصال قبل وصول ردها: قد تكون نُفّذت على الخادم */
    private val unsure = object : LinkedHashMap<String, Unsure>() {
        override fun removeEldestEntry(eldest: Map.Entry<String, Unsure>) = size > 32
    }

    /**
     * كل أمر بمفتاح جديد، إلا إعادة أمر مطابق ضاع رده قبل قليل فتُرسل بمفتاحه نفسه:
     * يعيد الخادم نتيجة المرة الأولى بدل تنفيذه مرتين (بيع أو دفعة مكررة بعد انقطاع النت).
     */
    private suspend fun once(command: String, block: suspend (key: String) -> JsonObject): JsonObject {
        // بصمة الأمر لا نصه: قد يكون فيه كلمة مرور
        val id = MessageDigest.getInstance("SHA-256").digest(command.toByteArray()).joinToString("") { "%02x".format(it) }
        val key = synchronized(unsure) { unsure.remove(id) }?.takeIf { System.nanoTime() - it.at < RETRY_WINDOW }?.key ?: idempotencyKey()
        fun keep() = synchronized(unsure) { unsure[id] = Unsure(key, System.nanoTime()) }
        try {
            return block(key)
        } catch (e: OfflineException) {
            keep()
            throw e
        } catch (e: ApiException) {
            // المرة الأولى ما زالت تُنفّذ على الخادم
            if (e.body?.bool("pending") == true) keep()
            throw e
        }
    }

    /** طلب multipart: حقول نصية مع ملف اختياري */
    suspend fun upload(path: String, fields: Map<String, String> = emptyMap(), file: Upload? = null): JsonObject =
        upload(path, fields.toList(), listOfNotNull(file))

    /** طلب multipart بحقول قد يتكرر اسمها (مثل routers[]) وعدة ملفات */
    suspend fun upload(path: String, fields: List<Pair<String, String>>, files: List<Upload>, long: Boolean = false): JsonObject {
        val e = endpoint()
        val body = MultipartBody.Builder().setType(MultipartBody.FORM).apply {
            fields.forEach { (k, v) -> addFormDataPart(k, v) }
            files.forEach { f -> addFormDataPart(f.field, f.name, f.bytes.toRequestBody(f.mime.toMediaTypeOrNull())) }
            // طلب بلا أجزاء يرفضه OkHttp
            if (fields.isEmpty() && files.isEmpty()) addFormDataPart("_", "")
        }.build()
        val url = url(path, override = e)
        return once("$url\n$fields\n${files.map { listOf(it.field, it.name, it.bytes.size, it.bytes.contentHashCode()) }}") { key ->
            execute(Request.Builder().url(url).post(body).header("Idempotency-Key", key).auth(e).build(), authed = e.token != null, long)
        }
    }

    suspend fun <T> get(strategy: DeserializationStrategy<T>, path: String, query: Map<String, Any?> = emptyMap()): T =
        withContext(Dispatchers.Default) { AppJson.decodeFromJsonElement(strategy, get(path, query)) }

    /** جسم الطلب JSON دون الحقول الفارغة (null) */
    private fun jsonOf(body: Map<String, Any?>): String =
        AppJson.encodeToString(JsonObject.serializer(), toJson(body.filterValues { it != null }).jsonObject)

    private fun Request.Builder.auth(e: Endpoint): Request.Builder =
        if (e.token.isNullOrBlank()) this else header("Authorization", "Bearer ${e.token}")

    private fun Request.Builder.lang(e: Endpoint): Request.Builder =
        if (e.lang == null) this else header("Cookie", "mx_lang=${e.lang}")

    /** ملف يولّده الخادم (تصدير Excel أو CSV)؛ أخطاء الخادم تُرفع كما في الطلبات العادية */
    suspend fun download(path: String, query: Map<String, Any?> = emptyMap(), body: Map<String, Any?>? = null): Download = withContext(Dispatchers.IO) {
        val e = endpoint()
        val builder = Request.Builder().url(url(path, query = query, override = e))
        // مع body يُرسل الطلب POST (أرقام كروت كثيرة لا يتسع لها الرابط)، بلا مفتاح منع التكرار: التنزيل لا يغيّر شيئاً
        // ولا يُحفظ الملف على الخادم لإعادته
        val req = (if (body == null) builder.get() else builder.post(jsonOf(body).toRequestBody(JSON))).auth(e).build()
        call(req).use { r ->
            val type = r.header("Content-Type").orEmpty()
            // صفحة HTML مرفقة للتنزيل (مثل login.html) ملف، وغير المرفقة صفحة خطأ
            val attached = r.header("Content-Disposition").orEmpty().startsWith("attachment", ignoreCase = true)
            if (!r.isSuccessful || type.startsWith("application/json") || (type.startsWith("text/html") && !attached)) {
                parse(r, r.body.string(), authed = e.token != null)
                throw ApiException(r.code, "رد غير متوقع من الخادم.")
            }
            Download(r.body.bytes(), fileName(r.header("Content-Disposition")) ?: "export", type.substringBefore(';').trim().ifBlank { "application/octet-stream" })
        }
    }

    /** ملف عام برابطه الكامل دون رمز الدخول (صور تصاميم الكروت)؛ null إن تعذّر أو كان كبيراً */
    suspend fun bytes(url: String, limit: Long = 8L * 1024 * 1024): ByteArray? = withContext(Dispatchers.IO) {
        val target = url.toHttpUrlOrNull() ?: return@withContext null
        val response = try {
            call(Request.Builder().url(target).get().build())
        } catch (_: OfflineException) {
            return@withContext null
        }
        response.use { r ->
            val size = r.body.contentLength()
            if (!r.isSuccessful || size > limit) null else runCatching { r.body.bytes() }.getOrNull()?.takeIf { it.size <= limit }
        }
    }

    private suspend fun call(request: Request, long: Boolean = false): Response = try {
        (if (long) patient else http).newCall(request).await()
    } catch (e: IOException) {
        throw OfflineException(e)
    }

    private suspend fun execute(request: Request, authed: Boolean, long: Boolean = false): JsonObject = withContext(Dispatchers.IO) {
        call(request, long).use { r -> parse(r, r.body.string(), authed) }
    }

    private fun parse(r: Response, text: String, authed: Boolean): JsonObject {
        val obj = runCatching { AppJson.parseToJsonElement(text).jsonObject }.getOrNull()
        if (r.code == 401 && authed) {
            onUnauthorized?.invoke()
        }
        if (obj == null) {
            throw ApiException(r.code, when (r.code) {
                401 -> "انتهت الجلسة. سجّل الدخول من جديد."
                403 -> "لا تملك صلاحية لهذا الإجراء."
                404 -> "غير موجود على الخادم."
                in 500..599 -> "حدث خطأ في الخادم."
                else -> "رد غير متوقع من الخادم."
            })
        }
        val ok = obj["ok"]?.let { obj.bool("ok") } ?: r.isSuccessful
        if (r.code == 403 && obj.bool("blocked")) {
            onBlocked?.invoke(obj)
        }
        if (!r.isSuccessful || !ok) {
            val errors = obj.obj("errors")?.mapValues { (_, v) ->
                (v as? kotlinx.serialization.json.JsonPrimitive)?.content
                    ?: (v as? kotlinx.serialization.json.JsonArray)?.firstOrNull()?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                    ?: ""
            } ?: emptyMap()
            val message = obj.str("message") ?: errors.values.firstOrNull { it.isNotBlank() } ?: when (r.code) {
                403 -> "لا تملك صلاحية لهذا الإجراء."
                404 -> "غير موجود."
                429 -> "محاولات كثيرة. حاول بعد قليل."
                else -> "تعذّر تنفيذ الطلب."
            }
            // تصل جاهزة للعرض أينما عُرضت: بترتيبها الصحيح وبأسمائها العربية
            throw ApiException(r.code, Fmt.prose(message), errors.mapValues { Fmt.prose(it.value) }, obj)
        }
        return obj
    }

    /** اسم الملف من ترويسة Content-Disposition (الصيغة المرمّزة أولاً) */
    private fun fileName(header: String?): String? {
        if (header == null) return null
        Regex("filename\\*=UTF-8''([^;]+)", RegexOption.IGNORE_CASE).find(header)?.let { m ->
            runCatching { java.net.URLDecoder.decode(m.groupValues[1].trim(), "UTF-8") }.getOrNull()?.let { return it }
        }
        return Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(header)?.groupValues?.get(1)?.trim()
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
        private val random = SecureRandom()

        /** عشر دقائق: بعدها الأمر المطابق عملية جديدة قصدها المستخدم */
        private const val RETRY_WINDOW = 600_000_000_000L
        fun idempotencyKey(): String {
            val bytes = ByteArray(16).also { random.nextBytes(it) }
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}

private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (!cont.isCancelled) cont.resumeWithException(e)
        }

        override fun onResponse(call: Call, response: Response) {
            cont.resume(response) { _, _, _ -> response.close() }
        }
    })
    cont.invokeOnCancellation { val _ = runCatching { cancel() } }
}

/**
 * حقول نموذج multipart من جسم الطلب كما يرسله act: القوائم بأسماء name[]، والخرائط بأسماء name[key]،
 * والقيم المنطقية 1 أو 0، وما قيمته null لا يُرسل.
 */
fun formFields(body: Map<String, Any?>): List<Pair<String, String>> {
    val out = ArrayList<Pair<String, String>>()
    fun add(name: String, v: Any?) {
        when (v) {
            null -> Unit
            is Boolean -> out += name to if (v) "1" else "0"
            is Map<*, *> -> v.forEach { (k, x) -> add("$name[$k]", x) }
            is Iterable<*> -> v.forEach { x -> add("$name[]", x) }
            else -> out += name to v.toString()
        }
    }
    body.forEach { (k, v) -> add(k, v) }
    return out
}
