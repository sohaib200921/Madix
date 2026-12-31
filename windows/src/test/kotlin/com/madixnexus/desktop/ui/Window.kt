package com.madixnexus.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.IdlingResource
import androidx.compose.ui.test.InternalTestApi
import androidx.compose.ui.test.MainTestClock
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.DesktopComposeTestRule
import androidx.compose.ui.unit.Density
import com.madixnexus.desktop.TestContext
import com.madixnexus.desktop.core.os.LocalContext
import org.junit.runner.Description
import org.junit.runners.model.Statement

/** مقاس نافذة الاختبار بالـ dp ودقة شاشتها، على الصنف كله أو على اختبار منه */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
annotation class Window(val width: Int, val height: Int, val density: Float = 1f)

/** قاعدة اختبارات الواجهة: نافذة بمقاس [Window]، ومعها مجلد تطبيق الاختبارات كما في النافذة الرئيسية */
@OptIn(ExperimentalTestApi::class, InternalTestApi::class)
class WindowRule : ComposeContentTestRule {
    private lateinit var rule: DesktopComposeTestRule

    override fun apply(base: Statement, description: Description): Statement {
        val w = description.getAnnotation(Window::class.java) ?: description.testClass.getAnnotation(Window::class.java) ?: Window(1280, 800)
        val test = DesktopComposeUiTest((w.width * w.density).toInt(), (w.height * w.density).toInt(), density = Density(w.density), useStandardTestDispatcherForComposition = true)
        // القاعدة الجاهزة بمقاس واحد لا يتغير، ومنشئها هذا داخلي في المكتبة
        rule = DesktopComposeTestRule::class.java.getConstructor(DesktopComposeUiTest::class.java).newInstance(test)
        return rule.apply(base, description)
    }

    override fun setContent(composable: @Composable () -> Unit) = rule.setContent { CompositionLocalProvider(LocalContext provides TestContext.app, content = composable) }
    override val density: Density get() = rule.density
    override val mainClock: MainTestClock get() = rule.mainClock
    override fun <T> runOnUiThread(action: () -> T): T = rule.runOnUiThread(action)
    override fun <T> runOnIdle(action: () -> T): T = rule.runOnIdle(action)
    override fun waitForIdle() = rule.waitForIdle()
    override suspend fun awaitIdle() = rule.awaitIdle()
    override fun waitUntil(timeoutMillis: Long, condition: () -> Boolean) = until("الشرط لم يتحقق بعد $timeoutMillis ms", timeoutMillis, condition)
    override fun waitUntil(conditionDescription: String, timeoutMillis: Long, condition: () -> Boolean) = until("«$conditionDescription» لم يتحقق بعد $timeoutMillis ms", timeoutMillis, condition)

    /** الانتظار الجاهز يقدّم الحركة إطاراً واحداً في كل محاولة، ورسم النافذة الكاملة هنا بطيء: حركة ثانيتين تأخذ دقيقة */
    private fun until(failure: String, timeoutMillis: Long, condition: () -> Boolean) {
        val end = System.nanoTime() + timeoutMillis * 1_000_000
        while (!condition()) {
            if (System.nanoTime() > end) throw ComposeTimeoutException(failure)
            if (mainClock.autoAdvance) mainClock.advanceTimeBy(STEP)
            Thread.sleep(10)
        }
    }
    override fun waitUntilNodeCount(matcher: SemanticsMatcher, count: Int, timeoutMillis: Long) = rule.waitUntilNodeCount(matcher, count, timeoutMillis)
    override fun waitUntilAtLeastOneExists(matcher: SemanticsMatcher, timeoutMillis: Long) = rule.waitUntilAtLeastOneExists(matcher, timeoutMillis)
    override fun waitUntilExactlyOneExists(matcher: SemanticsMatcher, timeoutMillis: Long) = rule.waitUntilExactlyOneExists(matcher, timeoutMillis)
    override fun waitUntilDoesNotExist(matcher: SemanticsMatcher, timeoutMillis: Long) = rule.waitUntilDoesNotExist(matcher, timeoutMillis)
    override fun registerIdlingResource(idlingResource: IdlingResource) = rule.registerIdlingResource(idlingResource)
    override fun unregisterIdlingResource(idlingResource: IdlingResource) = rule.unregisterIdlingResource(idlingResource)
    override fun onNode(matcher: SemanticsMatcher, useUnmergedTree: Boolean): SemanticsNodeInteraction = rule.onNode(matcher, useUnmergedTree)
    override fun onAllNodes(matcher: SemanticsMatcher, useUnmergedTree: Boolean): SemanticsNodeInteractionCollection = rule.onAllNodes(matcher, useUnmergedTree)

    private companion object {
        const val STEP = 64L
    }
}
