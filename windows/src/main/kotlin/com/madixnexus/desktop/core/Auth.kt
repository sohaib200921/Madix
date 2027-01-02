package com.madixnexus.desktop.core

import com.madixnexus.desktop.core.net.ApiException
import com.madixnexus.desktop.core.net.Endpoint
import com.madixnexus.desktop.core.os.Os
import com.madixnexus.desktop.core.store.BioRecord
import com.madixnexus.desktop.core.store.SessionStore
import com.madixnexus.desktop.core.store.Vault
import com.madixnexus.desktop.data.ActionResult
import com.madixnexus.desktop.data.Info
import com.madixnexus.desktop.data.LoginResult
import com.madixnexus.desktop.data.NetworkChoice
import com.madixnexus.desktop.data.NetworkInfo
import com.madixnexus.desktop.data.Repo
import com.madixnexus.desktop.data.UserInfo
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject
import javax.crypto.Cipher

sealed interface LoginOutcome {
    data object Success : LoginOutcome
    data class Choose(val networks: List<NetworkChoice>) : LoginOutcome
    data class TwoFactor(val message: String) : LoginOutcome
    data class Failure(val message: String) : LoginOutcome
}

/** الدخول والخروج والبصمة وتبديل الشبكة */
class AuthManager(private val session: SessionStore, private val repo: Repo, private val vault: Vault, val keys: Passkeys) {

    /** يمنع ظهور نافذة البصمة تلقائياً بعد خروج المستخدم بنفسه */
    var manualLogout = false
        private set

    /** ما أخبر به الخادم عن نفسه، قبل الدخول وبعده */
    var onInfo: (Info) -> Unit = {}

    private val deviceName: String
        get() = Os.deviceName.ifBlank { "Windows" }

    suspend fun login(
        server: String, username: String, password: String, tenant: String? = null, code: String? = null,
        remember: Boolean = session.current.remember, lang: String? = null,
    ): LoginOutcome {
        val root = Endpoint(server.trimEnd('/'), null, null, lang)
        return try {
            val r = repo.login(root, mapOf(
                "username" to username.trim(), "password" to password, "tenant" to tenant, "code" to code,
                "device" to deviceName, "platform" to "windows",
            ))
            choice(r)?.let { return it }
            val result = AppJson.decodeFromJsonElement(LoginResult.serializer(), r)
            if (result.token.isBlank()) return LoginOutcome.Failure("يحتاج النظام على الخادم إلى تحديث.")
            enter(root.server, result.tenant, result.token, result.user, result.network, username.trim(), remember)
            manualLogout = false
            LoginOutcome.Success
        } catch (e: ApiException) {
            // الخادم حتى 2.8.0 يرسل قائمة الشبكات مع ok=false، فتصل هنا كخطأ
            choice(e.body) ?: when {
                e.twoFactor -> LoginOutcome.TwoFactor(e.message)
                e.status == 404 || e.status == 405 -> LoginOutcome.Failure("يحتاج النظام على الخادم إلى تحديث.")
                else -> LoginOutcome.Failure(e.message)
            }
        } catch (e: Exception) {
            LoginOutcome.Failure(e.message ?: "تعذّر الاتصال بالخادم")
        }
    }

    /** الاسم وكلمة المرور نفساهما في أكثر من شبكة: يختار المستخدم شبكته */
    private fun choice(r: JsonObject?): LoginOutcome.Choose? {
        val list = r?.takeIf { it.bool("choose") }?.get("networks") ?: return null
        return LoginOutcome.Choose(AppJson.decodeFromJsonElement(ListSerializer(NetworkChoice.serializer()), list))
    }

    /** أقسام الخادم المتاحة (تُخفى الأقسام غير المدعومة على الخوادم الأقدم) */
    /** ميزات الخادم تُعرف قبل أن تُفتح الصفحات: صفحة تُفتح قبلها تظنّها غير موجودة ولا تطلب بياناتها */
    private suspend fun enter(
        server: String, tenant: String?, token: String, user: UserInfo, network: NetworkInfo, username: String,
        remember: Boolean = session.current.remember,
    ) {
        val info = runCatching { repo.info(Endpoint(server, tenant, token)) }.getOrNull()
        session.signIn(server, tenant, token, user, network, username, remember, info)
        if (info == null) refreshFeatures() else onInfo(info)
    }

    suspend fun refreshFeatures() {
        runCatching { repo.info() }.onSuccess { session.updateFeatures(it.api, it.features.toSet()); onInfo(it) }
    }

    /** قبل الدخول: ما تعرضه المنصة لشاشة الدخول. null إن تعذّر الوصول إليها */
    suspend fun greeting(server: String): Info? = runCatching { repo.info(Endpoint(server, null, null), root = true) }.getOrNull()?.also(onInfo)

    suspend fun refreshIdentity() {
        runCatching { repo.me() }.onSuccess { session.updateIdentity(it.user, it.network) }
    }

    suspend fun logout() {
        manualLogout = true
        repo.logout()
        session.signOut()
    }

    /** يُستدعى عند رفض الخادم للرمز: الجلسة تنتهي محلياً، وتبقى البصمة إن كانت مفعّلة */
    suspend fun expire() {
        session.signOut()
    }

    // البصمة -------------------------------------------------------------

    suspend fun enrollBiometric(password: String): Result<Unit> = runCatching {
        val s = session.current
        val r: JsonObject = repo.biometricEnroll(password, deviceName)
        val id = r.long("device_id") ?: error("رد غير متوقع من الخادم.")
        val token = r.str("device_token") ?: error("رد غير متوقع من الخادم.")
        vault.bioCreate()
        session.setBio(
            BioRecord(
                deviceId = id, sealedToken = vault.bioSeal(token), server = s.server, tenant = r.str("tenant") ?: s.tenant,
                username = s.user?.username ?: s.lastUsername, name = s.user?.name ?: "", network = s.network?.name ?: "",
            ),
        )
    }

    suspend fun disableBiometric() {
        val record = session.current.bio
        if (record != null && session.current.signedIn && record.tenant == session.current.tenant) {
            val _ = runCatching { repo.biometricRevoke(record.deviceId) }
        }
        vault.bioDelete()
        session.setBio(null)
    }

    fun bioCipher(): Cipher? = vault.bioCipher()

    /** بعد تغيير كلمة المرور: رمز جديد لهذا الجهاز، وتُلغى البصمة لأن الخادم ألغى كل الأجهزة الموثوقة */
    suspend fun afterPasswordChange(token: String?) {
        if (token != null) session.updateToken(token)
        if (session.current.bio != null) {
            vault.bioDelete()
            session.setBio(null)
        }
    }

    /** فتح القفل محلياً: نجاح فك الرمز المختوم يثبت المصادقة بالبصمة */
    fun verifyUnlock(cipher: Cipher, sealed: String): Boolean = vault.bioOpen(cipher, sealed).isNotBlank()

    /** الدخول بالبصمة بعد فك رمز الجهاز بالمُشفِّر الذي صادقت عليه نافذة البصمة */
    suspend fun biometricLogin(cipher: Cipher, remember: Boolean = session.current.remember, lang: String? = null): LoginOutcome {
        val record = session.current.bio ?: return LoginOutcome.Failure("سجّل الدخول بكلمة المرور.")
        return try {
            val deviceToken = vault.bioOpen(cipher, record.sealedToken)
            val endpoint = Endpoint(record.server, record.tenant, null, lang)
            val r = repo.biometricLogin(endpoint, mapOf("device_id" to record.deviceId, "device_token" to deviceToken, "device" to deviceName, "platform" to "windows"))
            val newToken = r.deviceToken
            if (newToken != null) session.setBio(record.copy(sealedToken = vault.bioSeal(newToken)))
            enter(record.server, r.tenant ?: record.tenant, r.token, r.user, r.network, record.username, remember)
            manualLogout = false
            LoginOutcome.Success
        } catch (e: ApiException) {
            if (e.reset) {
                vault.bioDelete()
                session.setBio(null)
            }
            LoginOutcome.Failure(e.message)
        } catch (e: Exception) {
            LoginOutcome.Failure(e.message ?: "تعذّر الاتصال بالخادم")
        }
    }

    // مفاتيح المرور ------------------------------------------------------

    /**
     * الدخول بمفتاح مرور على الجهاز: بلا اسم مستخدم ولا كلمة مرور، ولو كان الجهاز جديداً.
     * null: ألغى المستخدم، أو [quiet] ولا مفتاح على الجهاز.
     */
    suspend fun passkeyLogin(server: String, quiet: Boolean, remember: Boolean = session.current.remember, lang: String? = null): LoginOutcome? {
        val root = Endpoint(server.trimEnd('/'), null, null, lang)
        var chosen = false
        return try {
            val ask = repo.passkeyRequest(root)
            val options = ask["options"].toString()
            when (val k = keys.get(options, quiet)) {
                KeyResult.Cancelled -> null
                KeyResult.None -> if (quiet) null else LoginOutcome.Failure("لا يوجد مفتاح مرور على هذا الجهاز. سجّل الدخول بكلمة المرور.")
                is KeyResult.Error -> if (quiet) null else LoginOutcome.Failure(k.message)
                is KeyResult.Ok -> {
                    chosen = true
                    val credential = AppJson.parseToJsonElement(k.json)
                    val r = try {
                        repo.passkeyLogin(root, mapOf("flow" to ask.str("flow"), "credential" to credential, "device" to deviceName, "platform" to "windows"))
                    } catch (e: ApiException) {
                        if (e.body?.bool("gone") == true) (credential as? JsonObject)?.str("id")?.let { keys.forget(options, it) }
                        throw e
                    }
                    enter(root.server, r.tenant, r.token, r.user, r.network, r.user.username, remember)
                    manualLogout = false
                    LoginOutcome.Success
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (quiet && !chosen) null else LoginOutcome.Failure(e.message ?: "تعذّر الاتصال بالخادم")
        }
    }

    /** مفتاح مرور جديد للحساب بعد كلمة المرور. false: ألغاه المستخدم في نافذة ويندوز */
    suspend fun passkeyCreate(password: String): Boolean {
        val ask = repo.passkeyOptions(password)
        return when (val k = keys.create(ask["options"].toString())) {
            is KeyResult.Ok -> {
                val _ = repo.passkeyStore(ask.str("flow"), AppJson.parseToJsonElement(k.json), deviceName)
                true
            }
            is KeyResult.Error -> error(k.message)
            KeyResult.None, KeyResult.Cancelled -> false
        }
    }

    suspend fun passkeyDelete(id: Long): ActionResult =
        repo.passkeyDelete(id).also { r -> r.raw.obj("signal")?.let { keys.keepOnly(it.toString()) } }

    // الشبكات ------------------------------------------------------------

    suspend fun switchNetwork(id: Long, code: String? = null): LoginOutcome = try {
        val r = repo.switchNetwork(id, code)
        val s = session.current
        enter(s.server, r.tenant, r.token, r.user, r.network, s.lastUsername)
        LoginOutcome.Success
    } catch (e: ApiException) {
        if (e.twoFactor) LoginOutcome.TwoFactor(e.message) else LoginOutcome.Failure(e.message)
    } catch (e: Exception) {
        LoginOutcome.Failure(e.message ?: "تعذّر الاتصال بالخادم")
    }
}
