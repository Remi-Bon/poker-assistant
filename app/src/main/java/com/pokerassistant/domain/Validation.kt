package com.pokerassistant.domain

fun Settings.validate(): List<GameError> = listOfNotNull(
    GameError.STACK_NOT_POSITIVE.takeIf { startingStack <= 0 },
    GameError.HANDS_PER_LEVEL_NOT_POSITIVE.takeIf { handsPerLevel <= 0 },
    GameError.LEVELS_EMPTY.takeIf { levels.isEmpty() },
)

/** 2 to 10 names, 1 to 16 characters after trim(), unique ignoring case. Errors are distinct, in enum order. */
fun validateNames(names: List<String>): List<GameError> {
    val trimmed = names.map { it.trim() }
    val nonBlank = trimmed.filter { it.isNotEmpty() }
    val errors = setOfNotNull(
        GameError.TOO_FEW_PLAYERS.takeIf { names.size < 2 },
        GameError.TOO_MANY_PLAYERS.takeIf { names.size > 10 },
        GameError.NAME_BLANK.takeIf { nonBlank.size < trimmed.size },
        GameError.NAME_DUPLICATE.takeIf { nonBlank.map { it.lowercase() }.distinct().size < nonBlank.size },
        GameError.NAME_TOO_LONG.takeIf { trimmed.any { it.length > 16 } },
    )
    return GameError.values().filter { it in errors }
}
