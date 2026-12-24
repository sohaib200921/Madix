package com.madixnexus.android.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** نغمات غرفة التحكم: مدتها، وخلوّها من الطقّات والتشويه */
class ChimeTest {

    private val once = Chime.render(Chime.alertNotes(strong = false))
    private val twice = Chime.render(Chime.alertNotes(strong = true))

    @Test
    fun criticalAlertRepeatsTheSameTones() {
        assertEquals(3, Chime.alertNotes(strong = false).size)
        assertEquals(6, Chime.alertNotes(strong = true).size)
        assertEquals(0.72, once.size.toDouble() / Chime.RATE, 0.01)
        assertEquals(1.62, twice.size.toDouble() / Chime.RATE, 0.01)
    }

    @Test
    fun startsAndEndsSilentlyWithoutClipping() {
        listOf(once, twice).forEach { pcm ->
            assertTrue(abs(pcm.first().toInt()) < 40)
            assertTrue(abs(pcm.last().toInt()) < 40)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("الذروة $peak", peak in 2_000..12_000)
            // قفزة كبيرة بين عيّنتين متتاليتين تُسمع طقّة
            assertTrue(pcm.asSequence().zipWithNext().all { (a, b) -> abs(a - b) < 2_500 })
        }
    }

    @Test
    fun emptyRenderIsSafe() = assertEquals(1, Chime.render(emptyList()).size)
}
