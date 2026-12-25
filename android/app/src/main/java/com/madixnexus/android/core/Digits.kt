package com.madixnexus.android.core

/**
 * ما يُكتب من لوحة مفاتيح عربية: ١٢٫٥ تصبح 12.5. الخادم يقرأ «12٫5» صفراً، فتُحوَّل عند الكتابة.
 * الفاصلة «,» تبقى كما هي لأنها تفصل بين عناوين أو أسماء؛ والمبالغ لها [amountInput].
 */
fun String.latin(): String {
    if (none { it in '٠'..'٩' || it in '۰'..'۹' || it == '٫' }) return this
    return buildString(length) {
        for (ch in this@latin) append(
            when (ch) {
                in '٠'..'٩' -> '0' + (ch - '٠')
                in '۰'..'۹' -> '0' + (ch - '۰')
                '٫' -> '.'
                else -> ch
            },
        )
    }
}

private val Thousands = Regex("^\\d{1,3}(,\\d{3})+(\\.\\d*)?$")

/** مبلغ أو كمية: أرقام ونقطة عشرية واحدة. الفاصلة المكتوبة عشرية، وفاصلة الآلاف في رقم ملصوق (1,500) تُحذف */
fun amountInput(raw: String, max: Int = 12): String {
    val s = raw.latin().replace('٬', ',').trim()
    val clean = (if (Thousands.matches(s)) s.replace(",", "") else s.replace(',', '.')).filter { it in '0'..'9' || it == '.' }
    val dot = clean.indexOf('.')
    return (if (dot < 0) clean else clean.take(dot + 1) + clean.drop(dot + 1).replace(".", "")).take(max)
}
