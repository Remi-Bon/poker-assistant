package com.pokerassistant.domain

sealed interface Outcome {
    data class Ok(val game: Game) : Outcome
    data class Rejected(val errors: List<GameError>) : Outcome
}
