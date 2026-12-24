package com.madixnexus.android.ui

import com.madixnexus.android.ui.screens.ops.cleanQty
import com.madixnexus.android.ui.screens.ops.visitCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** نصوص الزيارة الميدانية: العدد بلفظه العربي، والكمية كما يقبلها الخادم */
class FieldTextTest {
    @Test
    fun visitsAreCountedInArabic() {
        assertEquals("زيارة واحدة", visitCount(1))
        assertEquals("زيارتان", visitCount(2))
        assertEquals("3 زيارات", visitCount(3))
        assertEquals("10 زيارات", visitCount(10))
        assertEquals("11 زيارة", visitCount(11))
        assertEquals("103 زيارات", visitCount(103))
    }

    @Test
    fun quantityIsCleanedOrRefused() {
        assertEquals("2", cleanQty(" 2 "))
        assertEquals("2.5", cleanQty("2.5"))
        assertEquals("3", cleanQty("3."))
        assertEquals("0.5", cleanQty(".5"))
        assertNull(cleanQty(""))
        assertNull(cleanQty("0"))
        assertNull(cleanQty("0.00"))
        assertNull(cleanQty("1.234"))
        assertNull(cleanQty("12345678"))
    }
}
