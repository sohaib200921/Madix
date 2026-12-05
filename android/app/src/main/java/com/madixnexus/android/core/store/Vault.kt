package com.madixnexus.android.core.store

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.spec.MGF1ParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource

/**
 * حفظ الأسرار على الجهاز.
 * رمز الدخول يُشفَّر بمفتاح AES في مخزن مفاتيح Android، ورمز البصمة يُشفَّر بمفتاح RSA
 * لا يُفك إلا بعد التحقق بالبصمة، ويبطل تلقائياً عند إضافة بصمة جديدة للجهاز.
 */
interface Vault {
    fun seal(plain: String): String
    fun open(blob: String): String?
    fun bioReady(): Boolean
    fun bioCreate()
    fun bioDelete()
    fun bioSeal(plain: String): String
    /** مُشفِّر فك جاهز لربطه بنافذة البصمة، أو null إذا أُبطل المفتاح */
    fun bioCipher(): Cipher?
    fun bioOpen(cipher: Cipher, blob: String): String
}

class KeystoreVault : Vault {
    private val ks: KeyStore = KeyStore.getInstance(STORE).apply { load(null) }

    private fun aesKey(): SecretKey {
        (ks.getKey(TOKEN_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE)
        gen.init(
            KeyGenParameterSpec.Builder(TOKEN_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    override fun seal(plain: String): String {
        val c = Cipher.getInstance(AES)
        c.init(Cipher.ENCRYPT_MODE, aesKey())
        val out = c.iv + c.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    override fun open(blob: String): String? = runCatching {
        val raw = Base64.decode(blob, Base64.NO_WRAP)
        val c = Cipher.getInstance(AES)
        c.init(Cipher.DECRYPT_MODE, aesKey(), GCMParameterSpec(128, raw, 0, 12))
        String(c.doFinal(raw, 12, raw.size - 12), Charsets.UTF_8)
    }.getOrNull()

    override fun bioReady(): Boolean = ks.containsAlias(BIO_ALIAS)

    override fun bioCreate() {
        bioDelete()
        val b = KeyGenParameterSpec.Builder(BIO_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(2048)
            .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            b.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, STORE).apply { initialize(b.build()) }.generateKeyPair()
    }

    override fun bioDelete() {
        if (ks.containsAlias(BIO_ALIAS)) ks.deleteEntry(BIO_ALIAS)
    }

    override fun bioSeal(plain: String): String {
        // التشفير بالمفتاح العام لا يحتاج بصمة: يُنسخ المفتاح العام خارج المخزن
        val pub = ks.getCertificate(BIO_ALIAS).publicKey
        val key = KeyFactory.getInstance(pub.algorithm).generatePublic(X509EncodedKeySpec(pub.encoded))
        val c = Cipher.getInstance(RSA)
        c.init(Cipher.ENCRYPT_MODE, key, OAEP)
        return Base64.encodeToString(c.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }

    override fun bioCipher(): Cipher? = try {
        val key = ks.getKey(BIO_ALIAS, null) as? PrivateKey ?: return null
        Cipher.getInstance(RSA).apply { init(Cipher.DECRYPT_MODE, key, OAEP) }
    } catch (_: KeyPermanentlyInvalidatedException) {
        bioDelete()
        null
    } catch (_: Exception) {
        null
    }

    override fun bioOpen(cipher: Cipher, blob: String): String =
        String(cipher.doFinal(Base64.decode(blob, Base64.NO_WRAP)), Charsets.UTF_8)

    private companion object {
        const val STORE = "AndroidKeyStore"
        const val TOKEN_ALIAS = "madix.token.v1"
        const val BIO_ALIAS = "madix.bio.v1"
        const val AES = "AES/GCM/NoPadding"
        const val RSA = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"
        val OAEP = OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT)
    }
}

/** للاختبارات فقط: بلا تشفير */
class PlainVault : Vault {
    private var bio = false
    override fun seal(plain: String) = "p:$plain"
    override fun open(blob: String) = blob.removePrefix("p:")
    override fun bioReady() = bio
    override fun bioCreate() { bio = true }
    override fun bioDelete() { bio = false }
    override fun bioSeal(plain: String) = "b:$plain"
    override fun bioCipher(): Cipher? = null
    override fun bioOpen(cipher: Cipher, blob: String) = blob.removePrefix("b:")
}
