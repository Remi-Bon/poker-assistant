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

/** One step of a hand. [board] = common cards already dealt; [holeCards] = the two private cards are shown (backs). */
data class FlowStep(val title: String, val lines: List<String>, val holeCards: Boolean, val board: Int)

data class RuleCard(val title: String, val lines: List<String>)

val flowSteps: List<FlowStep> = listOf(
    FlowStep(
        "Blinds et cartes",
        listOf(
            "Blinds : la petite blind puis la grosse blind sont posées avant la distribution.",
            "Chaque joueur reçoit 2 cartes privées.",
        ),
        holeCards = true, board = 0,
    ),
    FlowStep(
        "Pré-flop",
        listOf(
            "Premier tour d'enchères (pré-flop) : le joueur à gauche de la grosse blind parle en premier.",
            "À 2 joueurs, le donneur (petite blind) parle en premier avant le flop.",
        ),
        holeCards = true, board = 0,
    ),
    FlowStep(
        "Flop",
        listOf("Flop : 3 cartes communes. Le premier joueur actif à gauche du donneur parle en premier."),
        holeCards = false, board = 3,
    ),
    FlowStep("Turn", listOf("Turn : 4e carte commune, puis un tour d'enchères."), holeCards = false, board = 4),
    FlowStep("River", listOf("River : 5e carte commune, puis le dernier tour d'enchères."), holeCards = false, board = 5),
    FlowStep(
        "Abattage",
        listOf(
            "Abattage : chacun fait sa meilleure main de 5 cartes parmi ses 7 (2 privées + 5 communes).",
            "Au dernier tour d'enchères, le dernier joueur qui a misé ou relancé montre ses cartes en premier ; si personne n'a misé, c'est le premier joueur à gauche du donneur.",
        ),
        holeCards = false, board = 5,
    ),
)

val relanceCards: List<RuleCard> = listOf(
    RuleCard("Suivre", listOf("Suivre : égaler la plus haute mise du tour.")),
    RuleCard("Mise minimale", listOf("La mise minimale d'ouverture est égale à la grosse blind.")),
    RuleCard(
        "Relance minimale",
        listOf(
            "La relance minimale est au moins égale à la mise ou relance précédente du même tour.",
            "Ex. : mise de 100, relance d'au moins 100 de plus, soit 200 au total.",
        ),
    ),
    RuleCard(
        "All-in",
        listOf(
            "All-in : miser tout le reste de son tapis.",
            "Un joueur all-in ne peut gagner, de chaque adversaire, que le montant qu'il a lui-même misé.",
        ),
    ),
)

val hardCaseCards: List<RuleCard> = listOf(
    RuleCard(
        "Égalité",
        listOf(
            "Égalité : à mains équivalentes, le pot est partagé à parts égales.",
            "S'il reste un jeton impair, il va au premier gagnant à gauche du donneur.",
        ),
    ),
    RuleCard(
        "Kicker",
        listOf(
            "Kicker : à rang égal, la plus haute carte restante départage.",
            "Ex. : paire de Rois avec As bat paire de Rois avec Dame.",
        ),
    ),
    RuleCard("Le board peut jouer", listOf("Le board peut jouer : si les 5 cartes communes sont la meilleure main, le pot est partagé.")),
    RuleCard("Les couleurs", listOf("Les couleurs n'ont pas de rang : cœur, carreau, trèfle et pique se valent.")),
    RuleCard(
        "Pots annexes",
        listOf(
            "Pots annexes : un joueur all-in ne joue que pour les pots auxquels sa mise lui donne accès.",
            "Les mises en plus forment un pot annexe, pour ceux qui les ont payées.",
            "Ex. : A all-in 100, B et C misent 300. Pot principal 300 (A, B, C), pot annexe 400 (B, C).",
            "Chaque pot revient à la meilleure main parmi ses joueurs.",
        ),
    ),
)

/** Example hand dealt over the flow: the board grows from the left (K♠ 7♥ 2♦ Q♣ 9♠). */
val exampleBoard: List<CardFace> = listOf(
    CardFace("K", Suit.SPADES), CardFace("7", Suit.HEARTS), CardFace("2", Suit.DIAMONDS),
    CardFace("Q", Suit.CLUBS), CardFace("9", Suit.SPADES),
)
