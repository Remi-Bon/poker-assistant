package com.pokerassistant.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlindGradientTest {
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun anchorsMatchTheSpecValues() {
        assertEquals(Color(0xFFD3F5E8), blindGradient(0).top)
        assertEquals(Color(0xFFAEC9F6), blindGradient(2).mid)
        assertEquals(Color(0xFFA99BE0), blindGradient(4).bottom)
        assertEquals(Color(0xFFF28B78), blindGradient(6).chip)
    }

    @Test
    fun clampsOutsideTheRange() {
        assertEquals(blindGradient(0), blindGradient(-3))
        assertEquals(blindGradient(6), blindGradient(40))
    }

    @Test
    fun interpolatesBetweenAnchors() {
        val a = blindGradient(0).top
        val b = blindGradient(2).top
        val m = blindGradient(1).top
        fun between(x: Float, lo: Float, hi: Float) = x > minOf(lo, hi) && x < maxOf(lo, hi)
        assertTrue(between(m.red, a.red, b.red))
        assertTrue(between(m.green, a.green, b.green))
        assertTrue(between(m.blue, a.blue, b.blue))
    }

    @Test
    fun inkAndInkSoftReadOnEveryGradientColor() {
        for (i in 0..6) {
            val g = blindGradient(i)
            for (bg in listOf(g.top, g.mid, g.bottom)) {
                assertTrue("Ink on $bg at $i", contrast(Ink, bg) >= 4.5)
                assertTrue("InkSoft on $bg at $i", contrast(InkSoft, bg) >= 4.5)
            }
        }
    }

    @Test
    fun errorInkReadsOnEveryGradientColor() {
        for (i in 0..6) {
            val g = blindGradient(i)
            for (bg in listOf(g.top, g.mid, g.bottom)) {
                assertTrue("ErrorInk on $bg at $i", contrast(ErrorInk, bg) >= 4.5)
            }
        }
    }

    // Text sits on GlassFill (white 42%) painted over the gradient: composite with straight alpha, then measure.
    @Test
    fun everyTextColorReadsOnGlassOverEveryGradientColor() {
        val texts = mapOf("Ink" to Ink, "InkSoft" to InkSoft, "ErrorInk" to ErrorInk)
        for (i in 0..6) {
            val g = blindGradient(i)
            for (bg in listOf(g.top, g.mid, g.bottom)) {
                val glass = GlassFill.compositeOver(bg)
                for ((name, text) in texts) {
                    val ratio = contrast(text, glass)
                    assertTrue("$name on glass over $bg at $i: $ratio", ratio >= 4.5)
                }
            }
        }
    }

    @Test
    fun inkOnInkButtonReads() {
        assertTrue(contrast(OnInk, Ink) >= 4.5)
    }
}
