package com.madixnexus.desktop.core.os

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg.HKEY_CURRENT_USER
import java.io.File

/** ما يسجّله التطبيق في ويندوز لحساب المستخدم وحده: التشغيل مع ويندوز، واسم الإشعارات، والرابط الذي يفتحه الضغط عليها */
object Startup {
    /** يبدأ في الخلفية بلا نافذة */
    const val QUIET = "--background"

    /** من المثبّت: تنتهي النسخة المفتوحة قبل تبديل ملفاتها أو إزالتها */
    const val QUIT = "--quit"
    const val APP_ID = "MadixNexus"
    const val SCHEME = "madix-nexus"

    private const val RUN = """Software\Microsoft\Windows\CurrentVersion\Run"""
    private const val NAME = "Madix Nexus"

    /** ملف التطبيق نفسه؛ null حين يعمل من بيئة التطوير */
    val exe: File? by lazy {
        ProcessHandle.current().info().command().orElse(null)?.let(::File)?.takeIf { Os.windows && it.name.equals("Madix Nexus.exe", ignoreCase = true) }
    }

    val available: Boolean get() = exe != null

    fun enabled(): Boolean = Os.windows && runCatching { Advapi32Util.registryValueExists(HKEY_CURRENT_USER, RUN, NAME) }.getOrDefault(false)

    fun set(on: Boolean): Boolean = runCatching {
        val file = exe ?: return false
        if (on) Advapi32Util.registrySetStringValue(HKEY_CURRENT_USER, RUN, NAME, "\"${file.path}\" $QUIET")
        else if (enabled()) Advapi32Util.registryDeleteValue(HKEY_CURRENT_USER, RUN, NAME)
        true
    }.getOrDefault(false)

    /** اسم الإشعارات وأيقونتها، والرابط: يُكتبان مع كل تشغيل فيتبعان مكان التثبيت */
    fun register(icon: File) {
        val file = exe ?: return
        runCatching {
            val app = """Software\Classes\AppUserModelId\$APP_ID"""
            Advapi32Util.registryCreateKey(HKEY_CURRENT_USER, app)
            Advapi32Util.registrySetStringValue(HKEY_CURRENT_USER, app, "DisplayName", NAME)
            Advapi32Util.registrySetStringValue(HKEY_CURRENT_USER, app, "IconUri", icon.path)
            val link = """Software\Classes\$SCHEME"""
            Advapi32Util.registryCreateKey(HKEY_CURRENT_USER, """$link\shell\open\command""")
            Advapi32Util.registrySetStringValue(HKEY_CURRENT_USER, link, "", "URL:$NAME")
            Advapi32Util.registrySetStringValue(HKEY_CURRENT_USER, link, "URL Protocol", "")
            Advapi32Util.registrySetStringValue(HKEY_CURRENT_USER, """$link\shell\open\command""", "", "\"${file.path}\" \"%1\"")
        }
    }
}
