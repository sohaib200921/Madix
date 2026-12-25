package com.madixnexus.android.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.madixnexus.android.AppContainer
import com.madixnexus.android.LocalServer
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.Upload
import com.madixnexus.android.core.store.PlainVault
import com.madixnexus.android.ui.screens.hotspot.CustomPageModel
import com.madixnexus.android.ui.screens.hotspot.ReadyPageModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/**
 * صفحة دخول Hot Spot من التطبيق مقابل الخادم المحلي (dev/local-server.sh): الصفحة الجاهزة بحقولها وصورها،
 * و«صفحتي» بالرفع والحقول والملفات، والنشر. يُتخطّى إن لم يكن الخادم يعمل.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class LoginPageFlowTest {

    private lateinit var app: AppContainer

    @Before
    fun signIn() {
        assumeTrue("الخادم المحلي لا يعمل", LocalServer.up())
        app = AppContainer(ApplicationProvider.getApplicationContext<Context>(), PlainVault())
        runBlocking { LocalServer.signIn(app) }
    }

    @Test
    fun readyPageSavedAsIsKeepsEveryValue() = runBlocking {
        val before = app.repo.loginPage().ready
        val vm = ReadyPageModel().apply { fill(before) }
        app.repo.readySave(vm.body(), vm.files())
        assertEquals(before.copy(saved = true), app.repo.loginPage().ready.copy(saved = true))
    }

    @Test
    fun readyPageChangesImagesAndCards() = runBlocking {
        val before = app.repo.loginPage().ready
        try {
            val vm = ReadyPageModel().apply {
                fill(before)
                template = "ocean"
                name = "شبكة الاختبار"
                tagline = "إنترنت سريع"
                color = "#0e7490"
                font = "cairo"
                phone = "0599 123 456"
                payOn = true
                payLabel = "ادفع الآن"
                payLink = "https://example.com/pay"
                logo = Upload("logo", "logo.png", "image/png", png(64))
                bg = Upload("bg", "bg.png", "image/png", png(300))
                cards = cards.mapIndexed { i, c -> if (i == 0) c.copy(on = false, badge = "الأوفر", desc = "يوم كامل") else c }
            }
            app.repo.readySave(vm.body(), vm.files())
            val after = app.repo.loginPage().ready
            assertEquals("ocean", after.template)
            assertEquals("شبكة الاختبار", after.name)
            assertEquals("#0e7490", after.color)
            assertEquals("cairo", after.font)
            assertTrue(after.payOn)
            assertEquals("https://example.com/pay", after.payLink)
            assertNotNull(after.logo)
            assertNotNull(after.bg)
            after.cards.firstOrNull()?.let {
                assertFalse(it.on)
                assertEquals("الأوفر", it.badge)
                assertEquals("يوم كامل", it.desc)
            }

            // حذف الشعار يبقي الخلفية، و«لون التصميم» يعيد اللون فارغاً
            val again = ReadyPageModel().apply {
                fill(after)
                removeLogo = true
                color = ""
            }
            app.repo.readySave(again.body(), again.files())
            val last = app.repo.loginPage().ready
            assertNull(last.logo)
            assertNotNull(last.bg)
            assertEquals("", last.color)
        } finally {
            val restore = ReadyPageModel().apply {
                fill(before)
                removeLogo = before.logo == null
                removeBg = before.bg == null
                removePayIcon = before.payIcon == null
            }
            app.repo.readySave(restore.body(), emptyList())
        }
    }

    @Test
    fun readyPageRejectsRouterVariablesAndBadLinks() = runBlocking {
        val vm = ReadyPageModel().apply {
            fill(app.repo.loginPage().ready)
            ticker = "مرحباً $(username)"
            payOn = true
            payLink = "javascript:alert(1)"
        }
        val e = runCatching { app.repo.readySave(vm.body(), emptyList()) }.exceptionOrNull()
        assertTrue(e is ApiException)
        val errors = (e as ApiException).errors
        assertTrue("ticker" in errors)
        assertTrue("pay_link" in errors)
    }

    @Test
    fun customPageUploadFieldsFilesAndDelete() = runBlocking {
        val login = """
            <!DOCTYPE html><html><head><link rel="stylesheet" href="css/site.css"></head><body>
            <form name="login" action="$(link-login-only)" method="post">
            <input name="username" type="text"><input name="password" type="password"><button type="submit">دخول</button>
            </form></body></html>
        """.trimIndent()
        val css = "body{color:#123456}"
        // صفحة موجودة قبل الاختبار تعود بعده كما كانت: بملفاتها وحقولها
        val mine = app.repo.loginPage().custom.takeIf { it.has }?.let { it to app.repo.customZip("orig") }
        try {
            if (mine != null) app.repo.customDelete()
            app.repo.customUpload(
                listOf(Upload("files[0]", "login.html", "text/html", login.toByteArray()), Upload("files[1]", "site.css", "text/css", css.toByteArray())),
                paths = mapOf(0 to "login.html", 1 to "css/site.css"),
            )
            var p = app.repo.loginPage().custom
            assertTrue(p.has)
            assertNotNull(p.detect)
            assertEquals(setOf("login.html", "css/site.css"), p.files.map { it.path }.toSet())

            val fields = CustomPageModel().apply {
                fill(p)
                code = "input[name=username]"
                showAds = false
            }
            app.repo.customSelectors(fields.body())
            p = app.repo.loginPage().custom
            assertEquals("input[name=username]", p.selectors.code)
            assertFalse(p.showAds)

            val sheet = p.files.first { it.path == "css/site.css" }
            assertEquals(css, String(app.repo.customFile(sheet.id).bytes))
            assertTrue(String(app.repo.customLogin("orig").bytes).contains("link-login-only"))
            assertTrue(app.repo.customZip("orig").bytes.size > 100)

            app.repo.customFileDelete(sheet.id)
            assertFalse(app.repo.loginPage().custom.files.any { it.path == "css/site.css" })
            app.repo.customDelete()
            assertFalse(app.repo.loginPage().custom.has)
        } finally {
            val _ = runCatching { app.repo.customDelete() }
            mine?.let { (page, zip) ->
                app.repo.customUpload(listOf(Upload("files[0]", page.name.takeIf { it.endsWith(".zip") } ?: "page.zip", "application/zip", zip.bytes)))
                app.repo.customSelectors(CustomPageModel().apply { fill(page) }.body())
            }
        }
        assertEquals(mine?.first?.files?.map { it.path }?.toSet().orEmpty(), app.repo.loginPage().custom.files.map { it.path }.toSet())
    }

    @Test
    fun deployAndRestoreStartJobs() = runBlocking {
        val d = app.repo.loginPage()
        val ids = d.routers.filter { it.active }.map { it.id }
        assumeTrue("لا أجهزة MikroTik فعّالة", ids.isNotEmpty())
        if (d.panelOk) {
            assertNotNull(app.repo.pageDeploy("ready", ids).jobId)
            assertNotNull(app.repo.pageRestore(ids).jobId)
        } else {
            val e = runCatching { app.repo.pageDeploy("ready", ids) }.exceptionOrNull()
            assertTrue(e is ApiException && "panel" in e.errors)
        }
        // «صفحتي» غير موجودة: لا نشر
        if (!d.custom.has) {
            val e = runCatching { app.repo.pageDeploy("custom", ids) }.exceptionOrNull()
            assertTrue(e is ApiException)
        }
    }

    /** صورة PNG حقيقية بالحجم المطلوب */
    private fun png(edge: Int): ByteArray {
        val img = BufferedImage(edge, edge, BufferedImage.TYPE_INT_ARGB)
        for (x in 0 until edge) for (y in 0 until edge) img.setRGB(x, y, (0xFF shl 24) or ((x * 255 / edge) shl 16) or ((y * 255 / edge) shl 8) or 0x80)
        return ByteArrayOutputStream().also { ImageIO.write(img, "png", it) }.toByteArray()
    }
}
