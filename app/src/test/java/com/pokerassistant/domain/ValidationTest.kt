package com.pokerassistant.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ValidationTest {
    @Test
    fun validateAcceptsDefaults() = assertEquals(emptyList<GameError>(), Settings().validate())

    @Test
    fun validateRejectsZeroHandsPerLevel() =
        assertEquals(listOf(GameError.HANDS_PER_LEVEL_NOT_POSITIVE), Settings(handsPerLevel = 0).validate())

    @Test
    fun validateRejectsEmptyLevels() =
        assertEquals(listOf(GameError.LEVELS_EMPTY), Settings(levels = emptyList()).validate())

    @Test
    fun validateRejectsZeroStack() =
        assertEquals(listOf(GameError.STACK_NOT_POSITIVE), Settings(startingStack = 0).validate())

    @Test
    fun validateReturnsEachErrorOnce() =
        assertEquals(
            listOf(GameError.STACK_NOT_POSITIVE, GameError.HANDS_PER_LEVEL_NOT_POSITIVE, GameError.LEVELS_EMPTY),
            Settings(startingStack = -5, handsPerLevel = -1, levels = emptyList()).validate(),
        )

    @Test
    fun namesAcceptValid() = assertEquals(emptyList<GameError>(), validateNames(listOf("Léa", "Tom")))

    @Test
    fun namesRejectBlank() = assertEquals(listOf(GameError.NAME_BLANK), validateNames(listOf(" ", "Tom")))

    @Test
    fun namesRejectDuplicateIgnoringCaseAndSpaces() =
        assertEquals(listOf(GameError.NAME_DUPLICATE), validateNames(listOf("Léa", " léa ")))

    @Test
    fun namesRejectTooLong() {
        assertEquals(listOf(GameError.NAME_TOO_LONG), validateNames(listOf("a".repeat(17), "Tom")))
        assertEquals(emptyList<GameError>(), validateNames(listOf("a".repeat(16), "Tom")))
    }

    @Test
    fun namesRejectTooFew() = assertEquals(listOf(GameError.TOO_FEW_PLAYERS), validateNames(listOf("Léa")))

    @Test
    fun namesRejectTooMany() =
        assertEquals(listOf(GameError.TOO_MANY_PLAYERS), validateNames((1..11).map { "P$it" }))

    @Test
    fun namesReturnDistinctErrorsInEnumOrder() =
        assertEquals(
            listOf(GameError.NAME_BLANK, GameError.NAME_DUPLICATE),
            validateNames(listOf(" ", "", "a", "A")),
        )
}
