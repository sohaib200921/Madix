package com.madixnexus.desktop.core.os

import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.StandardOpenOption
import java.security.SecureRandom
import kotlin.concurrent.thread

/**
 * نسخة واحدة من التطبيق: فتحه مرة ثانية يُظهر النافذة المفتوحة بدل نسخة جديدة
 * (نسختان تكتبان نفس ملفات الإعدادات والجلسة).
 */
object SingleInstance {
    private var channel: FileChannel? = null
    private var lock: FileLock? = null
    private var server: ServerSocket? = null

    /** true إن كانت هذه أول نسخة؛ وإلا تُنبَّه النسخة المفتوحة ويُرجع false */
    fun acquire(home: File, onActivate: () -> Unit): Boolean {
        home.mkdirs()
        val portFile = File(home, "instance.port")
        val ch = runCatching {
            FileChannel.open(File(home, "instance.lock").toPath(), StandardOpenOption.CREATE, StandardOpenOption.WRITE)
        }.getOrNull() ?: return true
        val l = try {
            ch.tryLock()
        } catch (_: OverlappingFileLockException) {
            null
        } catch (_: Exception) {
            // نظام ملفات لا يدعم القفل: لا نمنع التشغيل
            ch.close()
            return true
        }
        if (l == null) {
            ch.close()
            signal(portFile)
            return false
        }
        channel = ch
        lock = l
        listen(portFile, onActivate)
        return true
    }

    private fun listen(portFile: File, onActivate: () -> Unit) {
        val s = runCatching { ServerSocket(0, 4, InetAddress.getLoopbackAddress()) }.getOrNull() ?: return
        val token = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        runCatching { portFile.writeText("${s.localPort} $token") }.onFailure { s.close(); return }
        server = s
        thread(name = "madix-single-instance", isDaemon = true) {
            while (!s.isClosed) {
                val c = runCatching { s.accept() }.getOrNull() ?: break
                runCatching {
                    c.use {
                        it.soTimeout = 2000
                        val line = it.getInputStream().bufferedReader().readLine()
                        if (line == token) onActivate()
                    }
                }
            }
        }
    }

    private fun signal(portFile: File) {
        runCatching {
            val (port, token) = portFile.readText().trim().split(" ", limit = 2)
            Socket(InetAddress.getLoopbackAddress(), port.toInt()).use {
                it.soTimeout = 2000
                it.getOutputStream().apply { write("$token\n".toByteArray()); flush() }
            }
        }
    }
}
