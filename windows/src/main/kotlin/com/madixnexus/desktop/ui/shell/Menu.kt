package com.madixnexus.desktop.ui.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

/** توحيد النص للبحث في القائمة كما في الموقع: بلا تشكيل ولا تطويل، وبتوحيد الألف والتاء المربوطة والياء والهمزات */
internal fun menuNorm(s: String): String = s.lowercase()
    .replace(Regex("[ً-ْـ]"), "")
    .replace(Regex("[أإآٱ]"), "ا")
    .replace('ة', 'ه').replace('ى', 'ي').replace('ؤ', 'و').replace('ئ', 'ي')
    .replace(Regex("\\s+"), " ").trim()

/** تمييز الكلمات المطابقة في اسم القسم؛ لا تمييز إن غيّر التوحيد طول النص (كالتشكيل) فلا تتطابق المواضع */
internal fun highlight(text: String, words: List<String>, style: SpanStyle): AnnotatedString {
    val n = menuNorm(text)
    if (words.isEmpty() || n.length != text.length) return AnnotatedString(text)
    val marks = words.mapNotNull { w -> n.indexOf(w).takeIf { it >= 0 }?.let { it until it + w.length } }.sortedBy { it.first }
    return buildAnnotatedString {
        var at = 0
        marks.forEach { r ->
            val from = maxOf(r.first, at)
            if (r.last + 1 <= from) return@forEach
            append(text.substring(at, from))
            withStyle(style) { append(text.substring(from, r.last + 1)) }
            at = r.last + 1
        }
        append(text.substring(at))
    }
}
