package com.madixnexus.desktop.core.os

import java.util.concurrent.TimeUnit

/** أوامر PowerShell المدمج في ويندوز، لما لا تصله جافا من واجهات النظام (الإشعارات، Windows Hello) */
object PowerShell {
    /** يمرّ النص من المدخل القياسي: طوله لا يحدّه طول سطر الأوامر. كله ASCII، والعربي فيه بترميز base64 */
    fun run(script: String, timeoutSec: Long = 30): String? {
        if (!Os.windows) return null
        return runCatching {
            val p = ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden", "-Command", "-")
                .redirectErrorStream(true).start()
            p.outputStream.use { it.write((script.trimEnd() + "\nexit\n").toByteArray(Charsets.US_ASCII)) }
            val out = StringBuilder()
            val reader = kotlin.concurrent.thread(isDaemon = true) { runCatching { out.append(p.inputStream.bufferedReader().readText()) } }
            if (!p.waitFor(timeoutSec, TimeUnit.SECONDS)) {
                p.destroyForcibly()
                return null
            }
            reader.join(2_000)
            out.toString().trim()
        }.getOrNull()
    }
}
