package com.madixnexus.desktop

import com.madixnexus.desktop.core.AppJson
import com.madixnexus.desktop.data.LoginResult
import java.io.File
import java.net.HttpURLConnection
import java.net.URI

/**
 * الخادم المحلي للاختبارات (dev/local-server.sh). الخادم يقبل 30 محاولة دخول كل 10 دقائق من العنوان نفسه،
 * فتشترك الاختبارات كلها في جلسة واحدة محفوظة في build/، ولا تُطلب جلسة جديدة إلا إن رفض الخادم المحفوظة.
 */
object LocalServer {
    const val URL = "http://127.0.0.1:8090"
    private const val USER = "owner1"
    private const val TENANT = "galaxy-net"
    private val cache = File("build/local-server-session.json")

    fun up(): Boolean = runCatching { request("$URL/api/app/v1/info").first == 200 }.getOrDefault(false)

    /** يدخل التطبيق بجلسة الاختبارات المشتركة كما يفعل الدخول من الشاشة */
    suspend fun signIn(app: AppContainer) {
        app.session.load()
        val r = session()
        app.session.signIn(URL, r.tenant, r.token, r.user, r.network, USER)
        app.auth.refreshFeatures()
        app.auth.refreshIdentity()
    }

    @Synchronized
    private fun session(): LoginResult {
        saved()?.let { return it }
        val (code, body) = request(
            "$URL/api/app/v1/login",
            """{"username":"$USER","password":"Owner12345","tenant":"$TENANT","device":"Tests","platform":"windows"}""",
        )
        val r = runCatching { AppJson.decodeFromString(LoginResult.serializer(), body) }.getOrNull()
        check(code == 200 && r != null && r.token.isNotBlank()) { "تعذّر الدخول ($code): $body" }
        cache.parentFile?.mkdirs()
        cache.writeText(body)
        return r
    }

    /** الجلسة المحفوظة ما دام الخادم يقبلها */
    private fun saved(): LoginResult? = runCatching {
        val r = AppJson.decodeFromString(LoginResult.serializer(), cache.readText())
        r.takeIf { it.token.isNotBlank() && request("$URL/${it.tenant ?: TENANT}/api/app/v1/me", token = it.token).first == 200 }
    }.getOrNull()

    private fun request(url: String, json: String? = null, token: String? = null): Pair<Int, String> {
        val c = URI(url).toURL().openConnection() as HttpURLConnection
        c.connectTimeout = 1500
        c.readTimeout = 20_000
        token?.let { c.setRequestProperty("Authorization", "Bearer $it") }
        c.setRequestProperty("Accept", "application/json")
        if (json != null) {
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(json.toByteArray()) }
        }
        val code = c.responseCode
        val body = (if (code < 400) c.inputStream else c.errorStream)?.use { it.readBytes().decodeToString() }.orEmpty()
        return code to body
    }
}
