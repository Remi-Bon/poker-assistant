package com.pokerassistant.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ComponentsTest {
    @Test
    fun formatStackGroupsThousandsWithNoBreakSpace() {
        assertEquals(' ', formatStack(1850)[1])
        assertEquals("1 850", formatStack(1850))
        assertEquals("950", formatStack(950))
        assertEquals("1 234 567", formatStack(1234567))
    }
}
