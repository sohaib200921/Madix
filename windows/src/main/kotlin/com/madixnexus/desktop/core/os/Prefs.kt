package com.madixnexus.desktop.core.os

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * إعدادات نصية بسيطة في ملف JSON (بديل DataStore و SharedPreferences).
 * الكتابة ذرّية: ملف مؤقت ثم نقل فوق القديم، فلا يتلف الملف إن انقطع التشغيل أثناء الحفظ.
 */
class Prefs(private val file: File) {
    private val lock = Any()
    private val _data = MutableStateFlow(read())
    val data: StateFlow<Map<String, String>> = _data

    private fun read(): Map<String, String> = runCatching {
        if (!file.exists()) return emptyMap()
        val o = Json.parseToJsonElement(file.readText(Charsets.UTF_8)) as? JsonObject ?: return emptyMap()
        o.mapNotNull { (k, v) -> runCatching { v.jsonPrimitive.contentOrNull }.getOrNull()?.let { k to it } }.toMap()
    }.getOrDefault(emptyMap())

    operator fun get(key: String): String? = _data.value[key]

    fun getString(key: String, default: String?): String? = _data.value[key] ?: default

    fun edit(block: MutableMap<String, String>.() -> Unit) {
        synchronized(lock) {
            val m = _data.value.toMutableMap()
            m.block()
            if (m == _data.value) return
            write(m)
            _data.value = m
        }
    }

    private fun write(m: Map<String, String>) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(JsonObject(m.mapValues { JsonPrimitive(it.value) }).toString(), Charsets.UTF_8)
        runCatching { Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE) }
            .onFailure { Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
