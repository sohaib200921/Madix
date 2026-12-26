package com.madixnexus.android.ui

import com.madixnexus.android.core.AppJson
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * خادم يرد ردود رموز التحقق كما في 2.10.0: استعادة كلمة المرور، وتغيير رقم الهاتف أو البريد.
 * الرمز الصحيح أي رمز غير 000000، و999999 انتهت مهلته. [recovery] null: خادم أقدم.
 */
internal class CodeServer(private val recovery: String? = """["phone","email"]""", private val verify: Boolean = true) : AutoCloseable {
    private val server = MockWebServer()
    val sent = CopyOnWriteArrayList<Pair<String, Map<String, String?>>>()
    val url get() = server.url("/").toString().trimEnd('/')

    /** ثواني انتظار إعادة الإرسال */
    @Volatile var wait = 60
    /** أول خطوة لتغيير الرقم: old أو password (لا وجهة مسجّلة) */
    @Volatile var first = "old"
    /** يؤخر رد التحقق حتى يُفتح */
    @Volatile var hold: CountDownLatch? = null
    @Volatile var phone = "0599111222"
    private var wanted = ""
    private var email = "owner.one@example.com"

    fun last(path: String) = sent.last { it.first == path }.second

    private fun json(code: Int, body: String) = MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()
    private fun no(message: String, more: String = "") = json(422, """{"ok":false,"message":"$message"$more}""")
    private val wrong = "رمز التحقق غير صحيح أو منتهي الصلاحية."
    private val expired = no("انتهت المهلة. ابدأ من جديد.", ""","restart":true""")

    private fun code(step: String, channel: String, to: String, other: String = "null", message: String = "") =
        json(200, """{"ok":true,"step":"$step","channel":"$channel","to":"$to","flow":"flow-$step","wait":$wait,"length":6,"sent":true,"other":$other,"message":"$message"}""")

    init {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath.substringAfter("/v1/")
                val form = request.body?.utf8()?.takeIf { it.startsWith("{") }?.let { b -> AppJson.parseToJsonElement(b).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.content.takeIf { it != "null" } } }.orEmpty()
                if (request.method == "POST") sent += path to form
                return answer(request.method, path, form)
            }
        }
        server.start()
    }

    private fun answer(method: String, path: String, form: Map<String, String?>): MockResponse {
        if (path.endsWith("/verify")) hold?.await(20, TimeUnit.SECONDS)
        if (form["code"] == "999999") return expired
        if (form["code"] == "000000") return no(wrong, ""","errors":{"code":"$wrong"}""")
        return when (path) {
            "info" -> json(200, """{"ok":true,"api":3,"forgot":true${recovery?.let { ""","recovery":$it""" }.orEmpty()}}""")
            "forgot" -> when {
                form["username"] != "admin" -> no("اسم المستخدم لا يطابق هذا الرقم أو البريد.")
                form["contact"].orEmpty().contains('@') -> code("code", "email", "ow•••••e@example.com", message = "أرسلنا رمز التحقق إلى بريدك.")
                else -> code("code", "phone", "0599•••222", message = "أرسلنا رمز التحقق إلى هاتفك.")
            }
            "forgot/resend" -> code("code", "phone", "0599•••222", message = "أرسلنا رمز التحقق إلى هاتفك.")
            "forgot/verify" -> json(200, """{"ok":true,"step":"password","username":"admin","flow":"flow-pass","message":"تم التحقق."}""")
            "forgot/password" -> if (form["password"] != form["password_confirmation"]) no("تأكيد كلمة المرور غير مطابق.", ""","errors":{"password":"تأكيد كلمة المرور غير مطابق."}""")
            else json(200, """{"ok":true,"step":"done","username":"admin","message":"تم تغيير كلمة المرور."}""")
            "account" -> if (method == "GET") {
                json(200, """{"ok":true,"account":{"id":1,"name":"مدير النظام","username":"admin","phone":"$phone","email":"$email","is_owner":true${if (verify) ""","verify_contact":true""" else ""}},"sessions":[],"trusted":[],"logins":[]}""")
            } else json(200, """{"ok":true,"message":"تم الحفظ."}""")
            "account/contact" -> when {
                form["value"] == phone -> no("هذا هو الرقم المسجّل في حسابك.", ""","errors":{"phone":"هذا هو الرقم المسجّل في حسابك."}""")
                first == "password" -> { wanted = form["value"].orEmpty(); json(200, """{"ok":true,"step":"password","field":"phone","flow":"flow-password","channel":null,"to":"","wait":60,"length":6,"sent":true,"other":null,"message":""}""") }
                else -> { wanted = form["value"].orEmpty(); code("old", form["field"]!!, if (form["field"] == "email") "ow•••••e@example.com" else "0599•••222", """{"channel":"email","to":"ow•••••e@example.com"}""") }
            }
            "account/contact/resend" -> code("old", form["via"] ?: "phone", if (form["via"] == "email") "ow•••••e@example.com" else "0599•••222", message = "أرسلنا رمز التحقق إلى ${if (form["via"] == "email") "البريد" else "الهاتف"}.")
            "account/contact/verify" -> when {
                form["password"] == "خطأ" -> no("كلمة المرور غير صحيحة.", ""","errors":{"password":"كلمة المرور غير صحيحة."}""")
                form["flow"] == "flow-new" -> { phone = wanted; json(200, """{"ok":true,"step":"done","field":"phone","value":"$wanted","verified":true,"message":"تم تغيير رقم الهاتف."}""") }
                else -> code("new", "phone", "0599•••${wanted.takeLast(3)}")
            }
            "me" -> json(200, """{"ok":true,"user":{"id":1,"name":"مدير النظام","username":"admin","is_owner":true},"network":{"name":"شبكة الشمال"}}""")
            else -> json(404, """{"ok":false}""")
        }
    }

    override fun close() {
        hold?.countDown()
        server.close()
    }
}
