package com.pokerassistant.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ComponentsTest {
    @Test
    fun formatStackGroupsThousandsWithNoBreakSpace() {
        assertEquals('\u00A0', formatStack(1850)[1])
        assertEquals("1\u00A0850", formatStack(1850))
        assertEquals("950", formatStack(950))
        assertEquals("1\u00A0234\u00A0567", formatStack(1234567))
    }
}
