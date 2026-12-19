package com.madixnexus.desktop.core

import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.os.Os
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher

sealed interface BioResult {
    data class Ok(val cipher: Cipher?) : BioResult
    data object Cancelled : BioResult
    data class Error(val message: String) : BioResult
}

/**
 * Windows Hello (البصمة أو الوجه أو رمز PIN) عبر UserConsentVerifier في ويندوز 10 و11.
 * يُستدعى من PowerShell المدمج في ويندوز، فلا يحتاج التطبيق مكتبات أصلية إضافية.
 */
object Biometric {
    @Volatile private var cached: Boolean? = null

    private const val PRELUDE = """
${'$'}ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
${'$'}asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { ${'$'}_.Name -eq 'AsTask' -and ${'$'}_.GetParameters().Count -eq 1 -and ${'$'}_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await(${'$'}op, ${'$'}type) { ${'$'}t = ${'$'}asTask.MakeGenericMethod(${'$'}type).Invoke(${'$'}null, @(${'$'}op)); ${'$'}null = ${'$'}t.Wait(-1); ${'$'}t.Result }
${'$'}null = [Windows.Security.Credentials.UI.UserConsentVerifier, Windows.Security.Credentials.UI, ContentType = WindowsRuntime]
"""

    private fun run(script: String, timeoutSec: Long): String? = runCatching {
        val encoded = Base64.getEncoder().encodeToString((PRELUDE + script).toByteArray(Charsets.UTF_16LE))
        val p = ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden", "-EncodedCommand", encoded)
            .redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        if (!p.waitFor(timeoutSec, TimeUnit.SECONDS)) {
            p.destroyForcibly()
            return null
        }
        out.trim().lines().lastOrNull { it.isNotBlank() }?.trim()
    }.getOrNull()

    /** Windows Hello مفعّل على هذا الجهاز لهذا المستخدم */
    fun available(@Suppress("UNUSED_PARAMETER") context: Context? = null): Boolean {
        cached?.let { return it }
        if (!Os.windows) return false.also { cached = it }
        val r = run("Await ([Windows.Security.Credentials.UI.UserConsentVerifier]::CheckAvailabilityAsync()) ([Windows.Security.Credentials.UI.UserConsentVerifierAvailability])", 20)
        return (r == "Available").also { cached = it }
    }

    /** نتيجة الفحص المحفوظة فقط، دون تشغيل PowerShell (للواجهة) */
    fun knownAvailable(): Boolean = cached ?: false

    suspend fun warmUp() = withContext(Dispatchers.IO) { available() }

    suspend fun prompt(title: String, subtitle: String?, cipher: Cipher?): BioResult = withContext(Dispatchers.IO) {
        if (!Os.windows) return@withContext BioResult.Error("Windows Hello غير متاح على هذا الجهاز.")
        val message = listOfNotNull(title, subtitle?.takeIf { it.isNotBlank() }).joinToString(" - ").replace("'", "''")
        val r = run("Await ([Windows.Security.Credentials.UI.UserConsentVerifier]::RequestVerificationAsync('$message')) ([Windows.Security.Credentials.UI.UserConsentVerificationResult])", 180)
        when (r) {
            "Verified" -> BioResult.Ok(cipher)
            "Canceled" -> BioResult.Cancelled
            "RetriesExhausted" -> BioResult.Error("محاولات كثيرة، استعمل كلمة المرور.")
            "DeviceNotPresent", "NotConfiguredForUser", "DisabledByPolicy" -> BioResult.Error("Windows Hello غير مفعّل على هذا الجهاز.")
            "DeviceBusy" -> BioResult.Error("Windows Hello مشغول، حاول بعد قليل.")
            else -> BioResult.Error("تعذّر التحقق عبر Windows Hello.")
        }
    }
}
