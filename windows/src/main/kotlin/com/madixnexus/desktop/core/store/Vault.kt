package com.madixnexus.desktop.core.store

import com.madixnexus.desktop.core.os.Os
import com.sun.jna.platform.win32.Crypt32Util
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * حفظ الأسرار على الجهاز.
 * رمز الدخول يُشفَّر بمفتاح AES، والمفتاح نفسه محمي بحماية بيانات ويندوز (DPAPI) لحساب المستخدم الحالي:
 * لا يفكّه إلا هذا المستخدم على هذا الجهاز. رمز Windows Hello مشفّر بمفتاح ثانٍ منفصل
 * لا يُعطى للتطبيق إلا بعد نجاح التحقق في نافذة Windows Hello.
 */
interface Vault {
    fun seal(plain: String): String
    fun open(blob: String): String?
    fun bioReady(): Boolean
    fun bioCreate()
    fun bioDelete()
    fun bioSeal(plain: String): String
    /** مُشفِّر فك جاهز لربطه بنافذة Windows Hello، أو null إذا حُذف المفتاح */
    fun bioCipher(): Cipher?
    fun bioOpen(cipher: Cipher, blob: String): String
}

class DesktopVault(private val dir: File) : Vault {
    private val random = SecureRandom()

    private fun keyFile(name: String) = File(dir, "$name.key")

    /** حماية المفتاح: DPAPI على ويندوز، وصلاحيات المالك فقط على غيره (للتطوير) */
    private fun protect(raw: ByteArray): ByteArray = if (Os.windows) Crypt32Util.cryptProtectData(raw) else raw

    private fun unprotect(raw: ByteArray): ByteArray = if (Os.windows) Crypt32Util.cryptUnprotectData(raw) else raw

    private fun readKey(name: String): ByteArray? = runCatching {
        val f = keyFile(name)
        if (!f.isFile) null else unprotect(f.readBytes()).takeIf { it.size == 32 }
    }.getOrNull()

    private fun writeKey(name: String, key: ByteArray) {
        dir.mkdirs()
        val f = keyFile(name)
        f.writeBytes(protect(key))
        if (!Os.windows) {
            try {
                Files.setPosixFilePermissions(f.toPath(), PosixFilePermissions.fromString("rw-------"))
            } catch (_: Exception) {
                // نظام ملفات بلا صلاحيات POSIX
            }
        }
    }

    @Synchronized
    private fun key(name: String, create: Boolean): ByteArray? {
        readKey(name)?.let { return it }
        if (!create) return null
        val k = ByteArray(32).also(random::nextBytes)
        writeKey(name, k)
        return k
    }

    private fun encrypt(key: ByteArray, plain: String): String {
        val c = Cipher.getInstance(AES)
        val iv = ByteArray(12).also(random::nextBytes)
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        return Base64.getEncoder().encodeToString(iv + c.doFinal(plain.toByteArray(Charsets.UTF_8)))
    }

    private fun decrypt(key: ByteArray, blob: String): String {
        val raw = Base64.getDecoder().decode(blob)
        val c = Cipher.getInstance(AES)
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, raw, 0, 12))
        return String(c.doFinal(raw, 12, raw.size - 12), Charsets.UTF_8)
    }

    override fun seal(plain: String): String = encrypt(key(TOKEN, true)!!, plain)

    override fun open(blob: String): String? = runCatching { decrypt(key(TOKEN, false) ?: return null, blob) }.getOrNull()

    override fun bioReady(): Boolean = keyFile(BIO).isFile

    override fun bioCreate() {
        bioDelete()
        key(BIO, true)
    }

    override fun bioDelete() {
        keyFile(BIO).delete()
    }

    override fun bioSeal(plain: String): String = encrypt(key(BIO, true)!!, plain)

    /**
     * مُشفِّر يُسلَّم لنافذة Windows Hello، ويرجع منها بعد التحقق فقط. المفتاح مربوط به في الذاكرة،
     * والفك الحقيقي في [bioOpen] بمتجه التهيئة المحفوظ مع النص.
     */
    override fun bioCipher(): Cipher? {
        val k = key(BIO, false) ?: return null
        return Cipher.getInstance(AES).also { synchronized(held) { held[it] = k } }
    }

    override fun bioOpen(cipher: Cipher, blob: String): String {
        val k = synchronized(held) { held[cipher] } ?: error("Windows Hello")
        return decrypt(k, blob)
    }

    private val held = java.util.WeakHashMap<Cipher, ByteArray>()

    private companion object {
        const val TOKEN = "token"
        const val BIO = "hello"
        const val AES = "AES/GCM/NoPadding"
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
