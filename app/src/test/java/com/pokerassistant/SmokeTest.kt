package com.pokerassistant

import org.junit.Assert.assertEquals
import org.junit.Test

class SmokeTest {
    @Test
    fun appNameIsPokerAssistant() {
        assertEquals("Poker Assistant", BuildConfigInfo.APP_NAME)
    }
}
