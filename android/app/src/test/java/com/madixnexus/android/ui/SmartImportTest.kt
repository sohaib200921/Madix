package com.madixnexus.android.ui

import androidx.lifecycle.SavedStateHandle
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.ImportRow
import com.madixnexus.android.ui.screens.subs.ImportLine
import com.madixnexus.android.ui.screens.subs.SmartImportModel
import com.madixnexus.android.ui.screens.subs.matchPlan
import com.madixnexus.android.ui.screens.subs.rowErrors
import com.madixnexus.android.ui.screens.subs.subscriberCount
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** الاستيراد الذكي: مطابقة الباقات كالخادم، أخطاء الصفوف بصيغتيها، وبقاء الجدول بعد إغلاق التطبيق في الخلفية */
class SmartImportTest {

    private val plans = listOf(IdName(1, "منزلي 10"), IdName(2, "منزلي 10 ميجا"), IdName(3, "Business 50"))

    @Test
    fun plansMatchLikeTheServer() {
        assertEquals(1L, matchPlan(" منزلي 10 ", plans)?.id)
        // جزء من الاسم أو أطول منه: أطول اسم مطابق
        assertEquals(2L, matchPlan("منزلي 10 ميجا شهري", plans)?.id)
        assertEquals(3L, matchPlan("business", plans)?.id)
        assertNull(matchPlan("ذهبية", plans))
        assertNull(matchPlan("  ", plans))
    }

    @Test
    fun countsReadNaturally() {
        assertEquals("مشترك واحد", subscriberCount(1))
        assertEquals("مشتركان", subscriberCount(2))
        assertEquals("مشتركين", subscriberCount(2, of = true))
        assertEquals("3 مشتركين", subscriberCount(3))
        assertEquals("10 مشتركين", subscriberCount(10))
        assertEquals("11 مشتركاً", subscriberCount(11))
        assertEquals("100 مشترك", subscriberCount(100))
        assertEquals("103 مشتركين", subscriberCount(103))
        assertEquals("300 مشترك", subscriberCount(300))
    }

    private fun errors(json: String) = rowErrors(AppJson.parseToJsonElement(json).jsonObject)

    @Test
    fun rowErrorsComeAsListOrByRowNumber() {
        assertEquals(mapOf(0 to mapOf("name" to "مطلوب"), 1 to mapOf("plan" to "اختر الباقة.")), errors("""{"errors":[{"name":"مطلوب"},{"plan":"اختر الباقة."}]}"""))
        assertEquals(mapOf(4 to mapOf("phone" to "غير صحيح", "plan" to "اختر")), errors("""{"errors":{"4":{"phone":"غير صحيح","plan":"اختر"}}}"""))
        // خطأ حقل عام لا يُنسب لصف
        assertEquals(emptyMap<Int, Map<String, String>>(), errors("""{"errors":{"router_id":"اختر جهاز MikroTik."}}"""))
        assertEquals(emptyMap<Int, Map<String, String>>(), errors("""{"message":"خطأ"}"""))
        assertEquals(emptyMap<Int, Map<String, String>>(), rowErrors(null))
    }

    @Test
    fun tableSurvivesTheAppBeingClosedInTheBackground() {
        val handle = SavedStateHandle()
        val vm = SmartImportModel(handle)
        vm.text("مشترك تجريبي 0590000001")
        vm.put(ImportLine(0, ImportRow(name = "مشترك 1", phone = "0590000001")))
        vm.put(vm.blank().copy(row = ImportRow(name = "مشترك 2")))
        vm.plan(2)
        vm.router(5)
        vm.review(true)

        val again = SmartImportModel(SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) }))
        assertEquals("مشترك تجريبي 0590000001", again.text)
        assertEquals(listOf("مشترك 1", "مشترك 2"), again.lines.map { it.row.name })
        assertEquals(2L, again.plan)
        assertEquals(5L, again.router)
        assertTrue(again.review)
    }

    @Test
    fun errorsFollowTheirRows() {
        val vm = SmartImportModel(SavedStateHandle())
        repeat(3) { vm.put(vm.blank().copy(row = ImportRow(name = "مشترك ${it + 1}"))) }
        vm.review(true)
        vm.refused(mapOf(1 to mapOf("phone" to "غير صحيح"), 2 to mapOf("plan" to "اختر الباقة.")))
        assertEquals(2, vm.wrong)
        // حذف صف سليم لا ينقل الخطأ إلى غير صفه
        vm.drop(0)
        assertEquals(listOf(mapOf("phone" to "غير صحيح"), mapOf("plan" to "اختر الباقة.")), vm.lines.map { it.errors })
        // اختيار الباقة الافتراضية يكفي لمن خطؤه الباقة فقط
        vm.plan(1)
        assertEquals(1, vm.wrong)
        // تعديل الصف يمسح خطأه
        vm.put(ImportLine(vm.lines[0].id, vm.lines[0].row.copy(phone = "0590000009")))
        assertEquals(0, vm.wrong)
        // آخر صف محذوف يعيد إلى الإدخال
        vm.lines.map { it.id }.forEach(vm::drop)
        assertFalse(vm.review)
    }
}
