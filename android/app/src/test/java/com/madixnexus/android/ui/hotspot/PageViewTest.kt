package com.madixnexus.android.ui.hotspot

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.webkit.WebView
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.net.Upload
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.data.CustomFile
import com.madixnexus.android.data.CustomSelectors
import com.madixnexus.android.data.PageFileView
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.nav.LoginPageR
import com.madixnexus.android.ui.nav.PageFileR
import com.madixnexus.android.ui.nav.PagePickR
import com.madixnexus.android.ui.screens.hotspot.FieldPick
import com.madixnexus.android.ui.screens.hotspot.LoginPageScreen
import com.madixnexus.android.ui.screens.hotspot.PageFileScreen
import com.madixnexus.android.ui.screens.hotspot.PagePickScreen
import com.madixnexus.android.ui.screens.hotspot.PickBridge
import com.madixnexus.android.ui.screens.hotspot.fieldPick
import com.madixnexus.android.ui.screens.hotspot.fileDocument
import com.madixnexus.android.ui.screens.hotspot.pickDocument
import com.madixnexus.android.ui.screens.hotspot.shownPages
import com.madixnexus.android.ui.theme.MadixTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.concurrent.thread

/** مستندات العرض: قاعدة العزل أول الصفحة دائماً، والنص لا يصير وسوماً */
class PageDocumentTest {

    private val rule = "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'"

    @Test
    fun policyComesRightAfterTheDocumentType() {
        val page = pickDocument("<!DOCTYPE html>\n<html dir=\"rtl\"><head><script>x()</script></head></html>")
        assertTrue(page.startsWith("<!DOCTYPE html>$rule"))
        assertTrue(page.contains("<script>x()</script>"))
        // نوع قديم بعد تعليق وسطر xml يبقى أولاً، فلا يتغيّر رسم الصفحة
        val old = "<?xml version=\"1.0\"?>\n<!-- 1 --><!-- 2 -->\n<!doctype HTML PUBLIC \"-//W3C//DTD HTML 4.01//EN\">"
        assertTrue(pickDocument("$old<html></html>").startsWith("$old<meta http-equiv=\"Content-Security-Policy\""))
        // صفحة بلا نوع، وصفحة ذكرت النوع في نصّها فقط
        assertTrue(pickDocument("<html></html>").startsWith(rule))
        assertTrue(pickDocument("<p>&lt;!doctype html&gt; <!doctype html></p>").startsWith(rule))
        assertFalse(page.contains("script-src"))
    }

    @Test
    fun pageDoesNotLeaveWhilePicking() {
        val page = pickDocument("<html><head><META content=\"0;url=http://10.0.0.1/\" HTTP-EQUIV = refresh ><meta charset=\"utf-8\"></head></html>")
        assertFalse(page.contains("10.0.0.1"))
        assertTrue(page.contains("<meta charset=\"utf-8\">"))
    }

    @Test
    fun filesAreShownAsTheyAre() {
        val code = fileDocument(PageFileView(kind = "text", text = "<b>&amp;</b>\n</pre><script>1</script>", cut = true), "#000000", "#ffffff", "#eeeeee")!!
        assertTrue(code.contains("&lt;b&gt;&amp;amp;&lt;/b&gt;\n&lt;/pre&gt;&lt;script&gt;1&lt;/script&gt;\n…</pre>"))
        val png = "data:image/png;base64,iVBORw0KGgo="
        for (kind in listOf("image", "font", "media", "text")) {
            val doc = fileDocument(PageFileView(kind = kind, mime = "video/mp4", data = png, text = "x"), "#111111", "#ffffff", "#eeeeee")!!
            assertTrue(kind, doc.indexOf(rule) in 1 until doc.indexOf("<style>"))
            assertEquals(kind, if (kind == "text") 0 else 1, doc.split(png).size - 1)
        }
        assertTrue(fileDocument(PageFileView(kind = "media", mime = "audio/mpeg", data = png), "#000", "#fff", "#eee")!!.contains("<audio controls"))
        // محتوى ليس رابط data سليماً لا يُعرض
        assertNull(fileDocument(PageFileView(kind = "image", data = "https://example.com/a.png"), "#000", "#fff", "#eee"))
        assertNull(fileDocument(PageFileView(kind = "image", data = "data:image/png,\" onerror=\"x"), "#000", "#fff", "#eee"))
        assertNull(fileDocument(PageFileView(kind = "font"), "#000", "#fff", "#eee"))
    }

    @Test
    fun picksAreReadCarefully() {
        assertEquals(FieldPick("code", "#user", form = "#enter"), fieldPick("""{"step":"code","selector":"#user","form":"#enter"}"""))
        assertNull(fieldPick("""{"step":"other","selector":"#user"}"""))
        assertNull(fieldPick("""{"step":"submit","selector":""}"""))
        assertNull(fieldPick("[]"))
        assertNull(fieldPick("x"))
    }

    @Test
    fun tabsAreTheRootPages() {
        val files = listOf(
            CustomFile(0, "login.html", "login"), CustomFile(1, "status.html", "status"), CustomFile(2, "rlogin.html", "rlogin"),
            CustomFile(3, "xml/login.html", "page"), CustomFile(4, "prices.html", "page"), CustomFile(5, "css/style.css", "style"),
        )
        assertEquals(listOf("login.html", "status.html", "prices.html"), shownPages(files).map { it.path })
    }
}

/**
 * «صفحتي» مع الخادم المحلي (dev/local-server.sh): معاينة ملفاتها ملفاً بعد ملف، وتحديد الحقل والزر بالنقر حتى حفظهما.
 * محرك الصفحات هنا بديل لا يرسم؛ النقر الحقيقي داخل الصفحة يُجرَّب في متصفح. يُتخطّى إن لم يكن الخادم يعمل.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xxhdpi", application = android.app.Application::class)
class PageViewTest {

    @get:Rule val compose = createComposeRule()

    private lateinit var app: AppContainer

    private fun settle() {
        val calls = app.api.http.dispatcher
        val end = System.currentTimeMillis() + 20_000
        var quiet = 0
        while (quiet < 4 && System.currentTimeMillis() < end) {
            compose.waitForIdle()
            Thread.sleep(50)
            quiet = if (calls.runningCallsCount() == 0 && calls.queuedCallsCount() == 0) quiet + 1 else 0
        }
        compose.waitForIdle()
    }

    private fun find(v: View): WebView? = when (v) {
        is WebView -> v
        is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { find(v.getChildAt(it)) }
        else -> null
    }

    private fun web(): WebView = compose.runOnUiThread { WindowInspector.getGlobalWindowViews().firstNotNullOf { find(it) } }

    private fun shown(): String = shadowOf(web()).lastLoadDataWithBaseURL.data

    /** الصفحة التجريبية في dev/own-page إن لم تكن في الخادم صفحة؛ وتُحذف بعد الاختبار إن رفعها هو */
    private fun withPage(block: () -> Unit) {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
        val mine = runBlocking { app.repo.loginPage() }.custom.has
        if (!mine) runBlocking { app.repo.customUpload(listOf(Upload("files[0]", "own.zip", "application/zip", folder()))) }
        try {
            block()
        } finally {
            if (!mine) runBlocking { app.repo.customDelete() }
        }
    }

    private fun folder(): ByteArray {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.map { File(it, "dev/own-page") }.first { it.isDirectory }
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            root.walk().filter { it.isFile }.forEach { f ->
                zip.putNextEntry(ZipEntry(f.relativeTo(root).invariantSeparatorsPath))
                zip.write(f.readBytes())
            }
        }
        return out.toByteArray()
    }

    private fun open() {
        compose.setContent {
            val nav = rememberNavController()
            CompositionLocalProvider(LocalApp provides app, LocalNav provides nav) {
                MadixTheme {
                    NavHost(nav, LoginPageR) {
                        composable<LoginPageR> { LoginPageScreen("custom") }
                        composable<PageFileR> { PageFileScreen(it.toRoute<PageFileR>().path) }
                        composable<PagePickR> { PagePickScreen() }
                    }
                }
            }
        }
        settle()
    }

    /** ضغطة على نص في الصفحة، بعد الوصول إليه بالتمرير */
    private fun press(text: String, scroll: Boolean = false) {
        if (scroll) compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).performClick()
        settle()
    }

    @Test
    fun filesOpenOneAfterAnother() = withPage {
        open()
        press("معاينة")
        // الصفحة الكاملة بسكربتاتها، بلا جسر إلى التطبيق ولا وصول لملفات الهاتف ولا انتقال
        val view = web()
        assertTrue(shown().contains("شبكة تجريبية"))
        compose.runOnUiThread {
            assertTrue(view.settings.javaScriptEnabled)
            assertFalse(view.settings.allowFileAccess)
            assertFalse(view.settings.allowContentAccess)
            assertNull(shadowOf(view).getJavascriptInterface("MadixPick"))
            assertNull(shadowOf(view).lastLoadDataWithBaseURL.baseUrl)
        }
        compose.onNodeWithText("السابق").assertIsNotEnabled()
        // تبويبات الصفحات، ثم التنقل بين كل الملفات
        press("الحالة")
        assertTrue(shown().contains("أنت متصل"))
        press("التالي")
        compose.onNodeWithText(Fmt.ltr("css/style.css")).assertExists()
        assertTrue(shown().contains("letter-spacing:3px"))
        compose.runOnUiThread {
            assertFalse(web().settings.javaScriptEnabled)
            assertTrue(web().settings.blockNetworkLoads)
        }
        press("التالي")
        assertTrue(shown().contains("<img alt=\"\" src=\"data:image/svg+xml;base64,"))
        compose.onNodeWithText("السابق").assertIsEnabled()
    }

    @Test
    fun tappedFieldsAreSaved() = withPage {
        val before = runBlocking { app.repo.loginPage() }.custom
        try {
            open()
            press("تحديد بالنقر", scroll = true)
            compose.onNodeWithText("حفظ").assertIsNotEnabled()
            val view = web()
            assertTrue(shown().contains("default-src 'none'"))
            compose.runOnUiThread { view.webViewClient.onPageFinished(view, null) }
            assertTrue(shadowOf(view).lastEvaluatedJavascript.contains("MadixPick.picked"))
            val bridge = shadowOf(view).getJavascriptInterface("MadixPick") as PickBridge
            assertNotNull(bridge)
            // السكربت يستدعي الجسر من خيط آخر
            fun send(json: String) {
                thread { bridge.picked(json) }.join()
                settle()
            }
            send("""{"step":"code","selector":"#user","form":"#enter"}""")
            compose.onNodeWithText("إعادة").assertIsEnabled()
            send("""{"step":"submit","selector":"#enter-btn","password":"input[name=\"password\"]"}""")
            press("حفظ")
            val saved = runBlocking { app.repo.loginPage() }.custom
            assertEquals(CustomSelectors(form = "#enter", code = "#user", password = "input[name=\"password\"]", submit = "#enter-btn"), saved.selectors)
            assertEquals(before.showAds, saved.showAds)
        } finally {
            val s = before.selectors
            runBlocking {
                app.repo.customSelectors(
                    mapOf("code" to s.code, "password" to s.password, "submit" to s.submit, "form" to s.form, "adsAfter" to s.adsAfter, "show_ads" to before.showAds),
                )
            }
        }
    }
}
