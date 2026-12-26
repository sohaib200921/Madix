package com.madixnexus.android.core

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CreatePublicKeyCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PublicKeyCredential
import androidx.credentials.SignalAllAcceptedCredentialIdsRequest
import androidx.credentials.SignalCredentialStateRequest
import androidx.credentials.SignalUnknownCredentialRequest
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialNoCreateOptionException
import androidx.credentials.exceptions.CreateCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.exceptions.domerrors.InvalidStateError
import androidx.credentials.exceptions.publickeycredential.CreatePublicKeyCredentialDomException
import androidx.credentials.exceptions.publickeycredential.SignalCredentialStateException
import kotlinx.serialization.json.JsonObject

sealed interface KeyResult {
    /** جواب الهاتف كما يفهمه الخادم (WebAuthn) */
    data class Ok(val json: String) : KeyResult
    data object Cancelled : KeyResult
    /** لا مفتاح لهذا الخادم على الهاتف */
    data object None : KeyResult
    data class Error(val message: String) : KeyResult
}

/**
 * مفاتيح المرور في مدير كلمات المرور على الهاتف: المفتاح يبقى فيه وينتقل مع حساب صاحبه إلى هاتفه الجديد،
 * ويفتحه ببصمته. الخادم لا يعرف إلا نصفه العام.
 */
interface Passkeys {
    val supported: Boolean
    suspend fun create(activity: Activity, options: String): KeyResult
    /** [quiet]: يُعرض ما هو محفوظ على الهاتف فقط، ولا يظهر شيء إن لم يوجد */
    suspend fun get(activity: Activity, options: String, quiet: Boolean): KeyResult
    /** مفتاح حُذف من الحساب: لا يعرضه الهاتف مرة أخرى */
    suspend fun forget(options: String, credentialId: String)
    /** بعد حذف مفتاح: الهاتف يُبقي ما بقي في الحساب فقط */
    suspend fun keepOnly(accepted: String)
}

class PhonePasskeys(context: Context) : Passkeys {
    private val manager by lazy { CredentialManager.create(context.applicationContext) }

    override val supported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    // قبل أندرويد 9 لا يصل إليها أحد: supported
    @SuppressLint("PublicKeyCredential")
    override suspend fun create(activity: Activity, options: String): KeyResult = try {
        when (val r = manager.createCredential(activity, CreatePublicKeyCredentialRequest(options))) {
            is CreatePublicKeyCredentialResponse -> KeyResult.Ok(r.registrationResponseJson)
            else -> KeyResult.Error(NOT_MADE)
        }
    } catch (_: CreateCredentialCancellationException) {
        KeyResult.Cancelled
    } catch (e: CreatePublicKeyCredentialDomException) {
        KeyResult.Error(if (e.domError is InvalidStateError) "مفتاح المرور محفوظ على هذا الهاتف من قبل." else NOT_MADE)
    } catch (_: CreateCredentialNoCreateOptionException) {
        KeyResult.Error("أضف قفلاً للشاشة وحساب Google إلى الهاتف أولاً.")
    } catch (_: CreateCredentialProviderConfigurationException) {
        KeyResult.Error(OLD_SERVICES)
    } catch (_: CreateCredentialException) {
        KeyResult.Error(NOT_MADE)
    }

    override suspend fun get(activity: Activity, options: String, quiet: Boolean): KeyResult = try {
        val request = GetCredentialRequest(listOf(GetPublicKeyCredentialOption(options)), null, false, null, quiet)
        when (val r = manager.getCredential(activity, request).credential) {
            is PublicKeyCredential -> KeyResult.Ok(r.authenticationResponseJson)
            else -> KeyResult.Error(NOT_IN)
        }
    } catch (_: GetCredentialCancellationException) {
        KeyResult.Cancelled
    } catch (_: NoCredentialException) {
        KeyResult.None
    } catch (_: GetCredentialProviderConfigurationException) {
        KeyResult.Error(OLD_SERVICES)
    } catch (_: GetCredentialException) {
        KeyResult.Error(NOT_IN)
    }

    override suspend fun forget(options: String, credentialId: String) {
        val rp = (AppJson.parseToJsonElement(options) as? JsonObject)?.str("rpId") ?: return
        signal(SignalUnknownCredentialRequest(toJson(mapOf("rpId" to rp, "credentialId" to credentialId)).toString()))
    }

    override suspend fun keepOnly(accepted: String) = signal(SignalAllAcceptedCredentialIdsRequest(accepted))

    /** تنبيه لمدير كلمات المرور لا طلب: هاتف لا يفهمه يبقى عليه المفتاح القديم، والخادم يرفضه */
    private suspend fun signal(request: SignalCredentialStateRequest) {
        try {
            val _ = manager.signalCredentialState(request)
        } catch (_: SignalCredentialStateException) {
        }
    }

    companion object {
        const val OLD_SERVICES = "حدّث خدمات Google Play على الهاتف ثم حاول مرة أخرى."
        const val NOT_MADE = "تعذّر إنشاء مفتاح المرور على هذا الهاتف."
        const val NOT_IN = "تعذّر الدخول بمفتاح المرور."
    }
}
