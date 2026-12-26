package com.madixnexus.android.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.core.store.MenuStyle
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.core.store.SessionStore
import com.madixnexus.android.core.store.ThemeMode
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import com.madixnexus.android.ui.components.LocalMenuButton
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.screens.cards.CardsScreen
import com.madixnexus.android.ui.screens.network.NetworkScreen
import com.madixnexus.android.ui.screens.sales.SalesScreen
import com.madixnexus.android.ui.screens.settings.SettingsScreen
import com.madixnexus.android.ui.screens.subs.SubscribersScreen
import com.madixnexus.android.ui.shell.MainShell
import com.madixnexus.android.ui.theme.Designs
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** زر القائمة أعلى الشاشة: مخفي حتى يُظهره المستخدم من الإعدادات، ويفتح القائمة الجانبية، ولا يضيق به رأس في أي تصميم */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xhdpi", application = android.app.Application::class)
class MenuButtonTest {

    @get:Rule val compose = createComposeRule()

    private val server = MockWebServer()
    private lateinit var app: AppContainer
    private var design by mutableStateOf(Designs.Ice)
    private var scale by mutableStateOf(1f)

    private fun json(body: String) = MockResponse.Builder().code(200).addHeader("Content-Type", "application/json").body(body).build()

    @Before
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath
                return when {
                    path.endsWith("/dashboard") -> json("""{"ok":true,"unread":120,"kpi":{"online":180,"routers_total":3,"routers_online":3,"cards_available":87},"routers":[],"online24":[]}""")
                    path.endsWith("/subscribers") -> json("""{"ok":true,"page":1,"total":1284,"items":[{"id":1,"name":"مشترك","username":"sub1001"}]}""")
                    path.endsWith("/sales") -> json("""{"ok":true,"page":1,"total":1284,"items":[]}""")
                    path.endsWith("/cards") -> json("""{"ok":true,"page":1,"total":1284,"items":[],"counts":{"new":24}}""")
                    path.endsWith("/routers") -> json("""{"ok":true,"can_manage":true,"items":[]}""")
                    path.endsWith("/categories") -> json("""{"ok":true,"items":[]}""")
                    else -> MockResponse.Builder().code(404).body("""{"ok":false}""").build()
                }
            }
        }
        server.start()
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking {
            app.session.signIn(server.url("/").toString().trimEnd('/'), "net", "t", UserInfo(id = 9, name = "مدير النظام", isOwner = true), NetworkInfo(name = "شبكة"), "owner")
            app.session.updateFeatures(3, setOf("smart_import"))
            app.session.setMenu(MenuStyle.Drawer)
            app.session.setMenuButton(false)
        }
    }

    @After
    fun stop() = server.close()

    private fun show(page: @Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController(), LocalDensity provides Density(LocalDensity.current.density, scale)) {
            MadixTheme(ThemeMode.Light, design = design) { page() }
        }
    }

    private fun shown() = compose.onAllNodesWithContentDescription(Open).fetchSemanticsNodes().isNotEmpty()

    private fun choose(on: Boolean) {
        runBlocking { app.session.setMenuButton(on) }
        compose.waitForIdle()
    }

    @Test
    fun hiddenUntilChosenThenOpensTheSideMenu() {
        show { MainShell() }
        compose.waitForIdle()
        assertFalse(shown())
        choose(true)
        assertTrue(shown())
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
        fun at() = compose.onAllNodesWithContentDescription("إغلاق القائمة").fetchSemanticsNodes().map { it.positionInRoot.x }
        fun menuOut() = at().any { it >= 0f && it < screen.right }
        assertFalse("${at()} $screen", menuOut())
        compose.onNodeWithContentDescription(Open).performClick()
        compose.waitForIdle()
        assertTrue(menuOut())
        compose.onNodeWithContentDescription("إغلاق القائمة").performClick()
        compose.waitForIdle()
        assertFalse(menuOut())
        // لا قائمة جانبية تُفتح: لا زر لها
        runBlocking { app.session.setMenu(MenuStyle.Grid) }
        compose.waitForIdle()
        assertFalse(shown())
        runBlocking { app.session.setMenu(MenuStyle.Drawer) }
        choose(false)
        assertFalse(shown())
    }

    @Test
    fun theChoiceIsKept() {
        fun reopened() = SessionStore(ApplicationProvider.getApplicationContext(), PlainVault()).also { runBlocking { it.load() } }.current.menuButton
        assertFalse(reopened())
        runBlocking { app.session.setMenuButton(true) }
        assertTrue(reopened())
        runBlocking { app.session.setMenuButton(false) }
        assertFalse(reopened())
    }

    @Test
    @Config(qualifiers = "w360dp-h1600dp-xhdpi")
    fun settingsShowAndHideIt() {
        show { SettingsScreen() }
        compose.onNodeWithText(Row).assertExists()
        val row = compose.onNodeWithText(Row).fetchSemanticsNode().boundsInRoot
        val mine = compose.onAllNodes(hasClickAction()).let { all -> all[all.fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.center.y in row.top..row.bottom }] }
        mine.performClick()
        compose.waitUntil(5_000) { app.session.current.menuButton }
        mine.performClick()
        compose.waitUntil(5_000) { !app.session.current.menuButton }
        // صفحة «عناصر» بدل القائمة الجانبية: لا معنى للزر
        compose.onNodeWithText("عناصر").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText(Row).fetchSemanticsNodes().isEmpty() }
    }

    /** رأس الرئيسية على أضيق هاتف: الزر والاسم والتنبيهات ومفتاح الوضع متتابعة لا يلمس بعضها بعضاً، والاسم كامل */
    @Test
    fun homeHeadHasRoomInEveryDesign() {
        show { MainShell() }
        choose(true)
        for (s in listOf(1f, 1.3f)) for (d in Designs.all) {
            scale = s
            design = d
            compose.waitForIdle()
            val row = listOf(Open, "التنبيهات", "الوضع الفاتح", "الوضع الداكن").map { bounds(it) }
            val name = text("مدير النظام")
            val said = "${d.name} $s: $row ${name.first}"
            // من اليمين: الزر، ثم الاسم، ثم التنبيهات، ثم الشمس والقمر
            assertTrue(said, name.first.right <= row[0].left && row[1].right <= name.first.left && maxOf(row[2].right, row[3].right) <= row[1].left)
            assertTrue(said, minOf(row[2].left, row[3].left) >= 0f && row[0].right <= compose.onRoot().fetchSemanticsNode().boundsInRoot.right)
            assertFalse("${d.name} $s", cut(name.second))
        }
    }

    /** عناوين الصفحات الرئيسية كاملة بجانب الزر وأزرارها */
    @Test
    fun titlesStayWholeBesideIt() {
        var page by mutableStateOf<@Composable () -> Unit>({})
        show { CompositionLocalProvider(LocalMenuButton provides {}) { page() } }
        val pages = listOf<Pair<String, @Composable () -> Unit>>(
            "الشبكة" to { NetworkScreen() }, "الكروت" to { CardsScreen(root = true) }, "المشتركون" to { SubscribersScreen(root = true) }, "المبيعات" to { SalesScreen(root = true) },
        )
        for ((title, content) in pages) for (d in listOf(Designs.Ice, Designs.Teal, Designs.Ruby, Designs.Crystal)) for (s in listOf(1f, 1.3f)) {
            page = content
            design = d
            scale = s
            compose.waitUntil(10_000) { compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }
            compose.waitForIdle()
            val open = bounds(Open)
            val (at, layout) = text(title)
            assertTrue("$title ${d.name} $s", at.right <= open.left)
            assertFalse("$title ${d.name} $s", cut(layout))
        }
    }

    /** في الهاتف يجتمع التصدير والاستيراد في نافذة، ويبقى كل منهما يعمل */
    @Test
    fun subscribersKeepTheirActions() {
        show { CompositionLocalProvider(LocalMenuButton provides {}) { SubscribersScreen(root = true) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("المزيد").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(0, compose.onAllNodesWithContentDescription("تصدير").fetchSemanticsNodes().size)
        compose.onNodeWithContentDescription("المزيد").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("استيراد ذكي").assertHasClickAction()
        compose.onNodeWithText("تصدير").performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasText("1,284 مشترك", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Excel").assertExists()
    }

    private fun bounds(label: String): Rect = compose.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot

    /** أعلى موضع للنص، وتخطيطه */
    private fun text(value: String): Pair<Rect, TextLayoutResult> {
        val nodes = compose.onAllNodesWithText(value, useUnmergedTree = true)
        // القائمة الجانبية مغلقة بجانب الشاشة، وفيها الاسم أيضاً
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val node = nodes.fetchSemanticsNodes().filter { it.boundsInRoot.left < screen.right }.minBy { it.boundsInRoot.top }
        val out = mutableListOf<TextLayoutResult>()
        val _ = node.config[SemanticsActions.GetTextLayoutResult].action!!(out)
        return node.boundsInRoot to out.single()
    }

    private fun cut(t: TextLayoutResult) = t.hasVisualOverflow || (0 until t.lineCount).any { t.isLineEllipsized(it) }

    private companion object {
        const val Open = "فتح القائمة"
        const val Row = "زر القائمة أعلى الشاشة"
    }
}
