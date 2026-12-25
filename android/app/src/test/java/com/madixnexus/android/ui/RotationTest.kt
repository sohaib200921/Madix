package com.madixnexus.android.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.MainActivity
import com.madixnexus.android.arabic
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.FieldPair
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.theme.MadixTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** لفّ الهاتف لا يعيد إنشاء النشاط (configChanges): ما كُتب يبقى، والصفحة تعيد ترتيب نفسها على العرض الجديد */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-port-xxhdpi", application = android.app.Application::class)
class RotationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val changes get() = context.packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0).configChanges

    /** نشاط الاختبار يعالج ما يعالجه نشاط التطبيق بنفسه، من ملف البيان الحقيقي */
    @get:Rule(order = 0)
    val sameAsTheApp = object : ExternalResource() {
        override fun before() {
            shadowOf(context.packageManager).addOrUpdateActivity(
                ActivityInfo().apply {
                    name = ComponentActivity::class.java.name
                    packageName = context.packageName
                    configChanges = changes
                },
            )
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun rotate(qualifiers: String) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        compose.waitForIdle()
    }

    @Test
    fun typedTextStaysAndTheFormUsesTheNewWidth() {
        compose.setContent {
            MadixTheme {
                var text by remember { mutableStateOf("") }
                Column {
                    Text(if (pageWiderThan(700.dp)) "عريضة" else "ضيقة")
                    FieldPair({ Field(text, { text = it }, "الاسم", it) }, { Text("الهاتف", it) })
                }
            }
        }
        val activity = compose.activity
        compose.onNodeWithText("ضيقة").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("مكتب الإدارة")
        fun top(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top
        assertTrue("الحقلان فوق بعضهما على الهاتف", top("الهاتف") > top("مكتب الإدارة"))

        rotate("w860dp-h400dp-land-xxhdpi")
        compose.onNodeWithText("عريضة").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertTextContains("مكتب الإدارة")
        assertTrue("وفي سطر واحد بعد اللف", top("الهاتف") <= top("مكتب الإدارة"))

        rotate("w400dp-h860dp-port-xxhdpi")
        compose.onNodeWithText("ضيقة").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertTextContains("مكتب الإدارة")
        assertSame("النشاط نفسه، لم يُعد إنشاؤه", activity, compose.activity)
    }

    /** اللغة وحدها مفروضة: الوضع الليلي واتجاه الشاشة وحجم الخط يصل تغيّرها من النظام */
    @Test
    fun onlyTheLanguageIsForced() {
        val phone = Configuration().apply {
            setToDefaults()
            uiMode = Configuration.UI_MODE_TYPE_NORMAL or Configuration.UI_MODE_NIGHT_YES
            orientation = Configuration.ORIENTATION_LANDSCAPE
            screenWidthDp = 860
            fontScale = 1.3f
            setLocale(java.util.Locale.ENGLISH)
        }
        val seen = Configuration(phone).apply { updateFrom(arabic()) }
        assertEquals("ar", seen.locales[0].language)
        assertEquals(Configuration.SCREENLAYOUT_LAYOUTDIR_RTL, seen.screenLayout and Configuration.SCREENLAYOUT_LAYOUTDIR_MASK)
        assertEquals(phone.uiMode, seen.uiMode)
        assertEquals(phone.orientation, seen.orientation)
        assertEquals(860, seen.screenWidthDp)
        assertEquals(1.3f, seen.fontScale, 0f)
    }
}
