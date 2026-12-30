package com.pokerassistant.share

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RulesPageTest {
    @Test
    fun pageCarriesTheRulesAndTheLevelColors() {
        val page = viewerPage(ApplicationProvider.getApplicationContext()).toString(Charsets.UTF_8)
        System.getProperty("java.io.tmpdir")?.let { File(it, "viewer-preview.html").writeText(page) }
        assertFalse("/*RULES*/" in page)
        assertFalse("/*GRADIENTS*/" in page)
        assertTrue("Royal flush" in page)
        assertTrue("Quinte flush royale" in page)
        assertTrue("#d3f5e8" in page && "#ffe3cf" in page) // first and last level
    }
}
