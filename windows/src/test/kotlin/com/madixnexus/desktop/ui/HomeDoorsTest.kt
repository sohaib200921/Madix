package com.madixnexus.desktop.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTouchInput
import androidx.navigation.compose.rememberNavController
import com.madixnexus.desktop.core.store.ThemeMode
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.screens.home.HomeScreen
import com.madixnexus.desktop.ui.theme.Designs
import com.madixnexus.desktop.ui.theme.MadixTheme
import org.junit.Assert.assertEquals
import org.junit.Test

/** كل نافذة من نوافذ الرئيسية لها مدخل في كل تصميم، في نافذة ضيقة وعريضة: رقم أو قسم، أو خيار فوق الرسم */
abstract class HomeDoors : HomeStage() {
    protected fun reaches(part: Int) {
        kpis = ""","financial":true,"sales_today":120,"subs_total":20"""
        live()
        var at by mutableStateOf(0)
        compose.setContent {
            CompositionLocalProvider(LocalApp provides app, LocalNav provides rememberNavController()) {
                MadixTheme(ThemeMode.Light, design = design) { key(at) { HomeScreen() } }
            }
        }
        val doors = listOf(
            "المتصلون الآن" to listOf("المتصلون الآن"), "حركة الإنترنت" to listOf("ميغابت", "السرعة>السرعة الآن"), "أجهزة MikroTik" to listOf("أجهزة MikroTik"),
            "الكروت" to listOf("نشطة"), "المشتركون" to listOf("إجمالي المشتركين"), "المال اليوم" to listOf("مبيعات اليوم", "المبيعات"),
        )
        val shut = mutableListOf<String>()
        for ((n, d) in Designs.all.withIndex()) if (n % 2 == part) for ((window, ways) in doors) {
            design = d
            at++
            await("أجهزة MikroTik")
            compose.waitUntil(15_000) { compose.onAllNodesWithText("نشطة", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            compose.waitForIdle()
            val open = ways.any { way ->
                way.split('>').all { step ->
                    // الضغط على الكتابة نفسها: وسط البطاقة قد يكون خيارات الرسم
                    val target = compose.onAllNodesWithText(step, useUnmergedTree = true)
                    val there = target.fetchSemanticsNodes().isNotEmpty()
                    if (there) target[0].performTouchInput { click() }
                    compose.waitForIdle()
                    there
                }
            }
            val roots = compose.onAllNodes(isRoot()).fetchSemanticsNodes()
            if (!open || roots.size < 2 || compose.onAllNodesWithText(window).fetchSemanticsNodes().none { it.root === roots.last().root }) shut += "${d.key}: $window"
        }
        assertEquals(emptyList<String>(), shut)
    }
}

@Window(420, 3400, 0.25f) class HomeDoorsNarrowATest : HomeDoors() { @Test fun reached() = reaches(0) }
@Window(420, 3400, 0.25f) class HomeDoorsNarrowBTest : HomeDoors() { @Test fun reached() = reaches(1) }
@Window(1440, 2000, 0.25f) class HomeDoorsWideATest : HomeDoors() { @Test fun reached() = reaches(0) }
@Window(1440, 2000, 0.25f) class HomeDoorsWideBTest : HomeDoors() { @Test fun reached() = reaches(1) }
