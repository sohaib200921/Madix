package com.madixnexus.desktop.core

import com.madixnexus.desktop.core.os.Dialogs
import com.madixnexus.desktop.core.os.Os
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.WString
import com.sun.jna.ptr.PointerByReference
import java.lang.ref.Reference
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

sealed interface KeyResult {
    /** جواب ويندوز كما يفهمه الخادم (WebAuthn) */
    data class Ok(val json: String) : KeyResult
    data object Cancelled : KeyResult
    /** لا مفتاح لهذا الخادم على الجهاز */
    data object None : KeyResult
    data class Error(val message: String) : KeyResult
}

/**
 * مفاتيح المرور في Windows Hello: المفتاح يبقى في الجهاز أو في مدير كلمات المرور، ويفتحه وجه صاحبه أو بصمته أو رمز PIN.
 * الخادم لا يعرف إلا نصفه العام.
 */
interface Passkeys {
    val supported: Boolean
    suspend fun create(options: String): KeyResult
    /** [quiet]: يُعرض ما هو محفوظ على الجهاز فقط، ولا يظهر شيء إن لم يوجد */
    suspend fun get(options: String, quiet: Boolean): KeyResult
    /** مفتاح حُذف من الحساب: لا يعرضه الجهاز مرة أخرى */
    suspend fun forget(options: String, credentialId: String)
    /** بعد حذف مفتاح: الجهاز يُبقي ما بقي في الحساب فقط */
    suspend fun keepOnly(accepted: String)
}

/** ما يرسله الخادم لإنشاء مفتاح أو الدخول به، بأسماء WebAuthn */
@Serializable
internal data class KeyAsk(
    val challenge: String = "",
    val rp: Rp = Rp(),
    val rpId: String = "",
    val user: User = User(),
    val pubKeyCredParams: List<Param> = emptyList(),
    val timeout: Int = 120_000,
    val excludeCredentials: List<Cred> = emptyList(),
    val allowCredentials: List<Cred> = emptyList(),
) {
    @Serializable data class Rp(val id: String = "", val name: String = "")
    @Serializable data class User(val id: String = "", val name: String = "", val displayName: String = "")
    @Serializable data class Param(val alg: Int = -7)
    @Serializable data class Cred(val id: String = "")
}

@Serializable
private data class Accepted(val rpId: String = "", val userId: String = "", val allAcceptedCredentialIds: List<String> = emptyList())

internal fun b64(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
internal fun unb64(text: String): ByteArray = Base64.getUrlDecoder().decode(text.trimEnd('='))

/** ما يوقّع عليه المفتاح: الطلب ومن أين جاء */
internal fun clientData(type: String, challenge: String, rp: String): ByteArray =
    buildJsonObject {
        put("type", type)
        put("challenge", challenge)
        put("origin", "https://$rp")
        put("crossOrigin", false)
    }.toString().toByteArray(Charsets.UTF_8)

/** واجهة مفاتيح المرور الرسمية في ويندوز (webauthn.dll)، في ويندوز 10 إصدار 1903 وما بعده */
class WindowsPasskeys : Passkeys {
    private val api: WebAuthn? by lazy {
        if (!Os.windows) null else runCatching { Native.load("webauthn", WebAuthn::class.java) }.getOrNull()
    }
    private val version: Int by lazy { runCatching { api?.WebAuthNGetApiVersionNumber() ?: 0 }.getOrDefault(0) }

    override val supported: Boolean get() = version >= 1

    private fun window(): Pointer? = Dialogs.frame?.let { runCatching { Native.getComponentPointer(it) }.getOrNull() } ?: runCatching { User32Lite.api.GetForegroundWindow() }.getOrNull()

    override suspend fun create(options: String): KeyResult = withContext(Dispatchers.IO) {
        val lib = api ?: return@withContext KeyResult.Error(NOT_MADE)
        val ask = runCatching { AppJson.decodeFromString(KeyAsk.serializer(), options) }.getOrNull() ?: return@withContext KeyResult.Error(NOT_MADE)
        val client = clientData("webauthn.create", ask.challenge, ask.rp.id)
        val rp = WebAuthn.Rp(ask.rp.id, ask.rp.name)
        val user = WebAuthn.User(unb64(ask.user.id), ask.user.name, ask.user.displayName.ifBlank { ask.user.name })
        val algorithms = WebAuthn.params(ask.pubKeyCredParams.map { it.alg }.ifEmpty { listOf(-7, -257) })
        val exclude = WebAuthn.credentials(ask.excludeCredentials.map { unb64(it.id) })
        val opts = WebAuthn.MakeOptions().apply {
            dwTimeoutMilliseconds = ask.timeout
            exclude?.let { cCredentials = it.size; pCredentials = it[0].pointer }
            bRequireResidentKey = 1
            write()
        }
        val out = PointerByReference()
        val hr = lib.WebAuthNAuthenticatorMakeCredential(window(), rp, user, algorithms, WebAuthn.ClientData(client), opts, out)
        // ويندوز يقرأ القائمة بعنوانها في الذاكرة: تبقى حيّة حتى ينتهي
        Reference.reachabilityFence(exclude)
        if (hr != 0) return@withContext when (hr) {
            CANCELLED, USER_CANCELLED -> KeyResult.Cancelled
            EXISTS -> KeyResult.Error("مفتاح المرور محفوظ على هذا الجهاز من قبل.")
            else -> KeyResult.Error(NOT_MADE)
        }
        try {
            val a = WebAuthn.Attestation(out.value).apply { read() }
            val id = b64(a.credential())
            KeyResult.Ok(
                buildJsonObject {
                    put("id", id)
                    put("rawId", id)
                    put("type", "public-key")
                    putJsonObject("response") {
                        put("clientDataJSON", b64(client))
                        put("attestationObject", b64(a.attestation()))
                        putJsonArray("transports") { add("internal") }
                    }
                    putJsonObject("clientExtensionResults") {}
                }.toString(),
            )
        } finally {
            lib.WebAuthNFreeCredentialAttestation(out.value)
        }
    }

    override suspend fun get(options: String, quiet: Boolean): KeyResult = withContext(Dispatchers.IO) {
        val lib = api ?: return@withContext KeyResult.Error(NOT_IN)
        val ask = runCatching { AppJson.decodeFromString(KeyAsk.serializer(), options) }.getOrNull() ?: return@withContext KeyResult.Error(NOT_IN)
        val rp = ask.rpId.ifBlank { ask.rp.id }
        // بلا طلب من المستخدم: لا تُفتح نافذة ويندوز إلا إن كان له مفتاح على الجهاز
        if (quiet && saved(lib, rp).isEmpty()) return@withContext KeyResult.None
        val client = clientData("webauthn.get", ask.challenge, rp)
        val allow = WebAuthn.credentials(ask.allowCredentials.map { unb64(it.id) })
        val opts = WebAuthn.GetOptions().apply {
            dwTimeoutMilliseconds = ask.timeout
            allow?.let { cCredentials = it.size; pCredentials = it[0].pointer }
            write()
        }
        val out = PointerByReference()
        val hr = lib.WebAuthNAuthenticatorGetAssertion(window(), WString(rp), WebAuthn.ClientData(client), opts, out)
        Reference.reachabilityFence(allow)
        if (hr != 0) return@withContext when (hr) {
            CANCELLED, USER_CANCELLED -> KeyResult.Cancelled
            NOT_FOUND -> KeyResult.None
            else -> KeyResult.Error(NOT_IN)
        }
        try {
            val a = WebAuthn.Assertion(out.value).apply { read() }
            val id = b64(a.credential())
            KeyResult.Ok(
                buildJsonObject {
                    put("id", id)
                    put("rawId", id)
                    put("type", "public-key")
                    putJsonObject("response") {
                        put("clientDataJSON", b64(client))
                        put("authenticatorData", b64(a.data()))
                        put("signature", b64(a.signature()))
                        put("userHandle", b64(a.user()))
                    }
                    putJsonObject("clientExtensionResults") {}
                }.toString(),
            )
        } finally {
            lib.WebAuthNFreeAssertion(out.value)
        }
    }

    private class Saved(val id: ByteArray, val user: ByteArray)

    /** ما هو محفوظ على الجهاز نفسه لهذا الخادم (ويندوز 11 وتحديثات 10) */
    private fun saved(lib: WebAuthn, rp: String): List<Saved> {
        if (version < 4) return emptyList()
        val out = PointerByReference()
        val hr = runCatching { lib.WebAuthNGetPlatformCredentialList(WebAuthn.ListOptions(rp), out) }.getOrDefault(NOT_FOUND)
        if (hr != 0 || out.value == null) return emptyList()
        return try {
            val list = out.value
            val many = list.getInt(0)
            val items = list.getPointer(Native.POINTER_SIZE.toLong()) ?: return emptyList()
            (0 until many).mapNotNull { i ->
                val d = WebAuthn.Details(items.getPointer(i.toLong() * Native.POINTER_SIZE)).apply { read() }
                Saved(d.id(), d.userId())
            }
        } finally {
            lib.WebAuthNFreePlatformCredentialList(out.value)
        }
    }

    private fun delete(lib: WebAuthn, id: ByteArray) {
        if (version >= 4) runCatching { lib.WebAuthNDeletePlatformCredential(id.size, id) }
    }

    override suspend fun forget(options: String, credentialId: String) = withContext(Dispatchers.IO) {
        api?.let { delete(it, unb64(credentialId)) }
        Unit
    }

    override suspend fun keepOnly(accepted: String) = withContext(Dispatchers.IO) {
        val lib = api ?: return@withContext
        val a = runCatching { AppJson.decodeFromString(Accepted.serializer(), accepted) }.getOrNull() ?: return@withContext
        if (a.rpId.isBlank() || a.userId.isBlank()) return@withContext
        saved(lib, a.rpId).filter { b64(it.user) == a.userId.trimEnd('=') && b64(it.id) !in a.allAcceptedCredentialIds.map { id -> id.trimEnd('=') } }.forEach { delete(lib, it.id) }
    }

    companion object {
        const val NOT_MADE = "تعذّر إنشاء مفتاح المرور على هذا الجهاز."
        const val NOT_IN = "تعذّر الدخول بمفتاح المرور."
        private const val CANCELLED = 0x800704C7.toInt()
        private const val USER_CANCELLED = 0x80090036.toInt()
        private const val EXISTS = 0x8009000F.toInt()
        private const val NOT_FOUND = 0x80090011.toInt()
    }
}

@Suppress("FunctionName")
private interface User32Lite : Library {
    fun GetForegroundWindow(): Pointer?

    companion object {
        val api: User32Lite by lazy { Native.load("user32", User32Lite::class.java) }
    }
}

/** ما نحتاجه من webauthn.h، ببنيتها نفسها في الذاكرة */
@Suppress("FunctionName", "PropertyName", "unused")
internal interface WebAuthn : Library {
    fun WebAuthNGetApiVersionNumber(): Int
    fun WebAuthNAuthenticatorMakeCredential(hwnd: Pointer?, rp: Rp, user: User, params: Params, client: ClientData, options: MakeOptions, out: PointerByReference): Int
    fun WebAuthNAuthenticatorGetAssertion(hwnd: Pointer?, rp: WString, client: ClientData, options: GetOptions, out: PointerByReference): Int
    fun WebAuthNFreeCredentialAttestation(p: Pointer?)
    fun WebAuthNFreeAssertion(p: Pointer?)
    fun WebAuthNGetPlatformCredentialList(options: ListOptions, out: PointerByReference): Int
    fun WebAuthNFreePlatformCredentialList(p: Pointer?)
    fun WebAuthNDeletePlatformCredential(size: Int, id: ByteArray): Int

    @Structure.FieldOrder("dwVersion", "pwszId", "pwszName", "pwszIcon")
    class Rp(id: String, name: String) : Structure() {
        @JvmField var dwVersion = 1
        @JvmField var pwszId: WString? = WString(id)
        @JvmField var pwszName: WString? = WString(name)
        @JvmField var pwszIcon: WString? = null
    }

    @Structure.FieldOrder("dwVersion", "cbId", "pbId", "pwszName", "pwszIcon", "pwszDisplayName")
    class User(id: ByteArray, name: String, display: String) : Structure() {
        @JvmField var dwVersion = 1
        @JvmField var cbId = id.size
        @JvmField var pbId: Pointer? = memory(id)
        @JvmField var pwszName: WString? = WString(name)
        @JvmField var pwszIcon: WString? = null
        @JvmField var pwszDisplayName: WString? = WString(display)
    }

    @Structure.FieldOrder("dwVersion", "pwszCredentialType", "lAlg")
    open class Param : Structure() {
        @JvmField var dwVersion = 1
        @JvmField var pwszCredentialType: WString? = KEY
        @JvmField var lAlg = -7
    }

    @Structure.FieldOrder("cCredentialParameters", "pCredentialParameters")
    class Params : Structure() {
        @JvmField var cCredentialParameters = 0
        @JvmField var pCredentialParameters: Pointer? = null
        /** يبقى ما يشير إليه المؤشر حياً معه */
        internal var held: Array<Param>? = null
    }

    @Structure.FieldOrder("dwVersion", "cbClientDataJSON", "pbClientDataJSON", "pwszHashAlgId")
    class ClientData(json: ByteArray) : Structure() {
        @JvmField var dwVersion = 1
        @JvmField var cbClientDataJSON = json.size
        @JvmField var pbClientDataJSON: Pointer? = memory(json)
        @JvmField var pwszHashAlgId: WString? = WString("SHA-256")
    }

    @Structure.FieldOrder("dwVersion", "cbId", "pbId", "pwszCredentialType")
    open class Credential : Structure() {
        @JvmField var dwVersion = 1
        @JvmField var cbId = 0
        @JvmField var pbId: Pointer? = null
        @JvmField var pwszCredentialType: WString? = KEY
    }

    @Structure.FieldOrder(
        "dwVersion", "dwTimeoutMilliseconds", "cCredentials", "pCredentials", "cExtensions", "pExtensions", "dwAuthenticatorAttachment",
        "bRequireResidentKey", "dwUserVerificationRequirement", "dwAttestationConveyancePreference", "dwFlags",
    )
    class MakeOptions : Structure() {
        @JvmField var dwVersion = 1
        @JvmField var dwTimeoutMilliseconds = 120_000
        @JvmField var cCredentials = 0
        @JvmField var pCredentials: Pointer? = null
        @JvmField var cExtensions = 0
        @JvmField var pExtensions: Pointer? = null
        @JvmField var dwAuthenticatorAttachment = 0
        @JvmField var bRequireResidentKey = 1
        /** مطلوب: الوجه أو البصمة أو رمز PIN */
        @JvmField var dwUserVerificationRequirement = 1
        /** بلا شهادة من الجهاز */
        @JvmField var dwAttestationConveyancePreference = 1
        @JvmField var dwFlags = 0
    }

    @Structure.FieldOrder(
        "dwVersion", "dwTimeoutMilliseconds", "cCredentials", "pCredentials", "cExtensions", "pExtensions", "dwAuthenticatorAttachment",
        "dwUserVerificationRequirement", "dwFlags",
    )
    class GetOptions : Structure() {
        @JvmField var dwVersion = 1
        @JvmField var dwTimeoutMilliseconds = 120_000
        @JvmField var cCredentials = 0
        @JvmField var pCredentials: Pointer? = null
        @JvmField var cExtensions = 0
        @JvmField var pExtensions: Pointer? = null
        @JvmField var dwAuthenticatorAttachment = 0
        @JvmField var dwUserVerificationRequirement = 1
        @JvmField var dwFlags = 0
    }

    @Structure.FieldOrder(
        "dwVersion", "pwszFormatType", "cbAuthenticatorData", "pbAuthenticatorData", "cbAttestation", "pbAttestation", "dwAttestationDecodeType",
        "pvAttestationDecode", "cbAttestationObject", "pbAttestationObject", "cbCredentialId", "pbCredentialId",
    )
    class Attestation(p: Pointer?) : Structure(p) {
        @JvmField var dwVersion = 0
        @JvmField var pwszFormatType: Pointer? = null
        @JvmField var cbAuthenticatorData = 0
        @JvmField var pbAuthenticatorData: Pointer? = null
        @JvmField var cbAttestation = 0
        @JvmField var pbAttestation: Pointer? = null
        @JvmField var dwAttestationDecodeType = 0
        @JvmField var pvAttestationDecode: Pointer? = null
        @JvmField var cbAttestationObject = 0
        @JvmField var pbAttestationObject: Pointer? = null
        @JvmField var cbCredentialId = 0
        @JvmField var pbCredentialId: Pointer? = null

        fun attestation() = bytes(pbAttestationObject, cbAttestationObject)
        fun credential() = bytes(pbCredentialId, cbCredentialId)
    }

    @Structure.FieldOrder(
        "dwVersion", "cbAuthenticatorData", "pbAuthenticatorData", "cbSignature", "pbSignature",
        "credentialVersion", "cbCredentialId", "pbCredentialId", "pwszCredentialType", "cbUserId", "pbUserId",
    )
    class Assertion(p: Pointer?) : Structure(p) {
        @JvmField var dwVersion = 0
        @JvmField var cbAuthenticatorData = 0
        @JvmField var pbAuthenticatorData: Pointer? = null
        @JvmField var cbSignature = 0
        @JvmField var pbSignature: Pointer? = null
        // WEBAUTHN_CREDENTIAL مضمّنة هنا بحقولها
        @JvmField var credentialVersion = 0
        @JvmField var cbCredentialId = 0
        @JvmField var pbCredentialId: Pointer? = null
        @JvmField var pwszCredentialType: Pointer? = null
        @JvmField var cbUserId = 0
        @JvmField var pbUserId: Pointer? = null

        fun data() = bytes(pbAuthenticatorData, cbAuthenticatorData)
        fun signature() = bytes(pbSignature, cbSignature)
        fun credential() = bytes(pbCredentialId, cbCredentialId)
        fun user() = bytes(pbUserId, cbUserId)
    }

    @Structure.FieldOrder("dwVersion", "pwszRpId", "bBrowserInPrivateMode")
    class ListOptions(rp: String) : Structure() {
        @JvmField var dwVersion = 1
        @JvmField var pwszRpId: WString? = WString(rp)
        @JvmField var bBrowserInPrivateMode = 0
    }

    /** WEBAUTHN_CREDENTIAL_DETAILS: المعرّف ثم مؤشرا الموقع والمستخدم */
    @Structure.FieldOrder("dwVersion", "cbCredentialID", "pbCredentialID", "pRpInformation", "pUserInformation", "bRemovable")
    class Details(p: Pointer?) : Structure(p) {
        @JvmField var dwVersion = 0
        @JvmField var cbCredentialID = 0
        @JvmField var pbCredentialID: Pointer? = null
        @JvmField var pRpInformation: Pointer? = null
        @JvmField var pUserInformation: Pointer? = null
        @JvmField var bRemovable = 0

        fun id() = bytes(pbCredentialID, cbCredentialID)

        /** ثاني حقول المستخدم مقاس معرّفه وثالثها المعرّف */
        fun userId(): ByteArray = pUserInformation?.let { bytes(it.getPointer(8), it.getInt(4)) } ?: ByteArray(0)
    }

    companion object {
        private val KEY = WString("public-key")

        internal fun bytes(p: Pointer?, size: Int): ByteArray = if (p == null || size <= 0) ByteArray(0) else p.getByteArray(0, size)
        internal fun memory(b: ByteArray): Pointer? = if (b.isEmpty()) null else Memory(b.size.toLong()).apply { write(0, b, 0, b.size) }

        @Suppress("UNCHECKED_CAST")
        fun params(algorithms: List<Int>): Params {
            val all = Param().toArray(algorithms.size) as Array<Param>
            all.forEachIndexed { i, p -> p.lAlg = algorithms[i]; p.write() }
            return Params().apply {
                cCredentialParameters = all.size
                pCredentialParameters = all[0].pointer
                held = all
            }
        }

        @Suppress("UNCHECKED_CAST")
        fun credentials(ids: List<ByteArray>): Array<Credential>? {
            if (ids.isEmpty()) return null
            val all = Credential().toArray(ids.size) as Array<Credential>
            all.forEachIndexed { i, c -> c.cbId = ids[i].size; c.pbId = memory(ids[i]); c.write() }
            return all
        }
    }
}
