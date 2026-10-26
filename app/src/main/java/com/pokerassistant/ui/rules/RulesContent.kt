package com.pokerassistant.ui.rules

import com.pokerassistant.ui.components.CardFace
import com.pokerassistant.ui.components.Suit

enum class RulesTab(val label: String) {
    MAINS("Mains"),
    DEROULE("Déroulé"),
    RELANCES("Relances"),
    CAS_DURS("Cas durs"),
}

/** [counted] = how many cards from the left form the hand; the others are shown dimmed. */
data class HandExample(val name: String, val definition: String, val cards: List<CardFace>, val counted: Int)

private fun hand(vararg cards: Pair<String, Suit>) = cards.map { CardFace(it.first, it.second) }

private val S = Suit.SPADES
private val H = Suit.HEARTS
private val D = Suit.DIAMONDS
private val C = Suit.CLUBS

/** Texas Hold'em hand rankings, strongest first. */
val handExamples: List<HandExample> = listOf(
    HandExample("Quinte flush royale", "10 à l'As, même couleur", hand("A" to S, "K" to S, "Q" to S, "J" to S, "10" to S), 5),
    HandExample("Quinte flush", "5 cartes qui se suivent, même couleur", hand("9" to H, "8" to H, "7" to H, "6" to H, "5" to H), 5),
    HandExample("Carré", "4 cartes de même valeur", hand("K" to S, "K" to H, "K" to D, "K" to C, "3" to D), 4),
    HandExample("Full", "Un brelan et une paire", hand("Q" to S, "Q" to H, "Q" to D, "8" to C, "8" to S), 5),
    HandExample("Couleur", "5 cartes de même couleur, sans suite", hand("A" to D, "J" to D, "8" to D, "6" to D, "3" to D), 5),
    HandExample(
        "Quinte",
        "5 cartes qui se suivent, couleurs mélangées (l'As vaut haut ou bas : A-2-3-4-5 ou 10-V-D-R-A, pas de R-A-2)",
        hand("9" to S, "8" to H, "7" to D, "6" to C, "5" to S),
        5,
    ),
    HandExample("Brelan", "3 cartes de même valeur", hand("7" to S, "7" to H, "7" to D, "K" to C, "2" to S), 3),
    HandExample("Double paire", "Deux paires", hand("J" to S, "J" to D, "4" to H, "4" to C, "A" to S), 4),
    HandExample("Paire", "2 cartes de même valeur", hand("10" to S, "10" to H, "A" to D, "7" to C, "3" to S), 2),
    HandExample("Carte haute", "Aucune combinaison : la plus haute carte compte", hand("A" to S, "J" to D, "8" to H, "5" to C, "2" to S), 1),
)
