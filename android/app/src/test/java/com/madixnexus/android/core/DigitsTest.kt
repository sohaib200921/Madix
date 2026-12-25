package com.madixnexus.android.core

import com.madixnexus.android.ui.screens.settings.decimal
import org.junit.Assert.assertEquals
import org.junit.Test

/** ما يُكتب من لوحة مفاتيح عربية يصل الخادم بصيغة يقرؤها: «12٫5» عنده صفر */
class DigitsTest {

    @Test
    fun arabicAndPersianDigits() {
        assertEquals("0599123456", "٠٥٩٩١٢٣٤٥٦".latin())
        assertEquals("12.5", "۱۲٫۵".latin())
        // غير الأرقام يبقى كما كُتب: الفاصلة بين خادمي DNS، وكلمات المرور
        assertEquals("8.8.8.8,1.1.1.1", "8.8.8.8,1.1.1.1".latin())
        assertEquals("برج 3", "برج ٣".latin())
    }

    @Test
    fun amounts() {
        assertEquals("12.5", amountInput("١٢٫٥"))
        // لوحة مفاتيح فاصلتها العشرية «,»
        assertEquals("12.", amountInput("12,"))
        assertEquals("12.5", amountInput("12,5"))
        // رقم ملصوق بفاصلة الآلاف لا يصير واحداً ونصفاً
        assertEquals("1500", amountInput("1,500"))
        assertEquals("1234567.25", amountInput(" 1,234,567.25 "))
        assertEquals("2500", amountInput("٢٬٥٠٠"))
        assertEquals("1.55", amountInput("1.5.5"))
        assertEquals("20", amountInput("20 شيكل"))
        assertEquals("", amountInput("-"))
        assertEquals("123456", amountInput("1234567", 6))
    }

    @Test
    fun decimalKeepsTwoPlaces() {
        assertEquals("999.99", decimal("99999.999", 3))
        assertEquals("65.5", decimal("٦٥٫٥", 3))
        assertEquals(".5", decimal(".5", 3))
    }
}
