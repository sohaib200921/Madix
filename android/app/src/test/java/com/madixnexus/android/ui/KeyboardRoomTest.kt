package com.madixnexus.android.ui

import android.content.Context
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.shell.SideMenu
import com.madixnexus.android.ui.shell.Tab
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** ما يأخذه النظام من الشاشة: محتوى النوافذ السفلية والقائمة تحت شريط الحالة، وفوق لوحة المفاتيح وأزرار الهاتف */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi", application = android.app.Application::class)
class KeyboardRoomTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val screen = 740.dp
    private val bar = 24.dp
    private val buttons = 48.dp
    private val keyboard = 300.dp

    /** ما يرسله النظام إلى النافذة عند ظهور لوحة المفاتيح أو إخفائها */
    private fun system(window: View, typing: Boolean) {
        val d = window.resources.displayMetrics.density
        fun px(v: Dp) = (v.value * d).toInt()
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, px(bar), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, px(buttons)))
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, if (typing) px(keyboard) else 0))
                .setVisible(WindowInsetsCompat.Type.ime(), typing)
                .build()
            ViewCompat.dispatchApplyWindowInsets(window, insets)
        }
        compose.waitForIdle()
    }

    private fun sheet(fields: Int) {
        compose.setContent {
            MadixTheme(ThemeMode.Light) {
                Sheet("نافذة", {}) {
                    repeat(fields) { Field("", {}, "خانة ${it + 1}") }
                    Button("حفظ", {})
                }
            }
        }
        compose.waitForIdle()
    }

    private val window get() = ShadowDialog.getLatestDialog().window!!.decorView

    private fun top(text: String) = compose.onNodeWithText(text).getBoundsInRoot().top
    private fun bottom(text: String) = compose.onNodeWithText(text).getBoundsInRoot().bottom

    @Test
    fun shortSheetRisesAboveTheKeyboard() {
        sheet(1)
        system(window, typing = false)
        assertTrue("فوق أزرار الهاتف: ${bottom("حفظ")}", bottom("حفظ") <= screen - buttons)
        system(window, typing = true)
        assertTrue("فوق لوحة المفاتيح: ${bottom("حفظ")}", bottom("حفظ") <= screen - keyboard)
        system(window, typing = false)
        assertTrue("عادت مكانها: ${bottom("حفظ")}", bottom("حفظ") > screen - keyboard)
    }

    @Test
    fun tallSheetStaysBelowTheStatusBar() {
        sheet(12)
        system(window, typing = false)
        assertTrue("تحت شريط الحالة: ${top("نافذة")}", top("نافذة") >= bar)
        system(window, typing = true)
        compose.onNodeWithText("حفظ").performScrollTo()
        assertTrue("آخرها فوق لوحة المفاتيح: ${bottom("حفظ")}", bottom("حفظ") <= screen - keyboard)
        compose.onNodeWithText("نافذة").performScrollTo()
        assertTrue("وأولها تحت شريط الحالة: ${top("نافذة")}", top("نافذة") >= bar)
    }

    @Test
    fun menuResultsStayAboveTheKeyboard() {
        val app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { app.session.signIn("http://127.0.0.1:9", "demo", "x", UserInfo(id = 1, name = "مدير النظام", isOwner = true), NetworkInfo(name = "المجرة"), "owner1") }
        compose.runOnUiThread { compose.activity.enableEdgeToEdge() }
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController()) {
                MadixTheme(ThemeMode.Light) {
                    val drawer = rememberDrawerState(DrawerValue.Open)
                    ModalNavigationDrawer({ SideMenu(drawer, emptyList(), Tab.Home, onOpen = {}, onClose = {}, onSettings = {}) }, drawerState = drawer) { Box {} }
                }
            }
        }
        compose.waitForIdle()
        val decor = compose.activity.window.decorView
        system(decor, typing = false)
        compose.onAllNodesWithText("مدير النظام").assertCountEquals(1)
        compose.onNode(hasSetTextAction()).performTextInput("ال")
        system(decor, typing = true)
        compose.onAllNodesWithText("مدير النظام").assertCountEquals(0)
        val last = compose.onAllNodesWithText("الإعدادات")
        assertTrue(last.fetchSemanticsNodes().isNotEmpty())
        last[0].performScrollTo()
        assertTrue("${last[0].getBoundsInRoot()}", last[0].getBoundsInRoot().bottom <= screen - keyboard)
        system(decor, typing = false)
        compose.onAllNodesWithText("مدير النظام").assertCountEquals(1)
    }
}
