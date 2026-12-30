package com.pokerassistant.ui.rules

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.pokerassistant.ui.components.CardFace
import com.pokerassistant.ui.components.Suit
import com.pokerassistant.ui.components.description
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RulesTest {
    @get:Rule val rule = createComposeRule()

    private fun str(@StringRes id: Int) = RuntimeEnvironment.getApplication().getString(id)

    private fun rankValue(rank: String) = when (rank) {
        "A" -> 14; "K" -> 13; "Q" -> 12; "J" -> 11
        else -> rank.toInt()
    }

    /** Name of the best poker hand in exactly 5 cards (A may be low in a straight). */
    private fun classify(cards: List<CardFace>): String {
        require(cards.size == 5)
        val values = cards.map { rankValue(it.rank) }.sorted()
        val flush = cards.map { it.suit }.distinct().size == 1
        val straight = values.distinct().size == 5 &&
            (values.last() - values.first() == 4 || values == listOf(2, 3, 4, 5, 14))
        val groups = values.groupingBy { it }.eachCount().values.sortedDescending()
        return when {
            straight && flush && values == listOf(10, 11, 12, 13, 14) -> "Quinte flush royale"
            straight && flush -> "Quinte flush"
            groups == listOf(4, 1) -> "Carré"
            groups == listOf(3, 2) -> "Full"
            flush -> "Couleur"
            straight -> "Quinte"
            groups == listOf(3, 1, 1) -> "Brelan"
            groups == listOf(2, 2, 1) -> "Double paire"
            groups == listOf(2, 1, 1, 1) -> "Paire"
            else -> "Carte haute"
        }
    }

    @Test
    fun classifyDistinguishesHands() {
        fun c(s: String) = s.split(" ").map { CardFace(it.dropLast(1), Suit.entries.first { s2 -> s2.symbol == it.takeLast(1) }) }
        assertEquals("Quinte", classify(c("A♠ 2♥ 3♦ 4♣ 5♠")))
        assertEquals("Carte haute", classify(c("K♠ A♥ 2♦ 3♣ 4♠")))
        assertEquals("Quinte flush", classify(c("A♠ 2♠ 3♠ 4♠ 5♠")))
        assertEquals("Couleur", classify(c("A♦ J♦ 8♦ 6♦ 3♦")))
    }

    @Test
    fun tabsAreInSpecOrder() {
        assertEquals(listOf("Mains", "Déroulé", "Relances", "Cas durs"), RulesTab.entries.map { str(it.label) })
    }

    @Test
    fun handExamplesAreTenStrongestFirst() {
        assertEquals(10, handExamples.size)
        assertEquals("Quinte flush royale", str(handExamples.first().name))
        assertEquals("Carte haute", str(handExamples.last().name))
        handExamples.forEach {
            assertEquals(str(it.name), 5, it.cards.size)
            assertTrue(str(it.name), it.counted in 1..5)
            assertTrue(str(it.name), str(it.definition).isNotBlank())
        }
    }

    @Test
    fun everyExampleIsReallyThatHand() {
        handExamples.forEach { assertEquals(str(it.name), str(it.name), classify(it.cards)) }
        val counted = handExamples.associate { str(it.name) to it.counted }
        assertEquals(
            mapOf(
                "Quinte flush royale" to 5, "Quinte flush" to 5, "Carré" to 4, "Full" to 5, "Couleur" to 5,
                "Quinte" to 5, "Brelan" to 3, "Double paire" to 4, "Paire" to 2, "Carte haute" to 1,
            ),
            counted,
        )
    }

    @Test
    fun handsTabShowsEveryHandNameAndItsCards() {
        rule.setContent { PokerTheme { RulesScreen(onBack = {}) } }
        handExamples.forEach { rule.onNodeWithText(str(it.name)).performScrollTo().assertExists() }
        // Every card of every example is drawn (dimmed kickers included); faces repeat across hands, so count them.
        handExamples.flatMap { it.cards }.groupingBy { it.description(RuntimeEnvironment.getApplication().resources) }.eachCount().forEach { (desc, n) ->
            rule.onAllNodesWithContentDescription(desc).assertCountEquals(n)
        }
        rule.onAllNodesWithContentDescription("As de pique").onFirst().assertExists()
        rule.onAllNodesWithContentDescription("10 de pique").onFirst().assertExists()
    }

    @Test
    fun tabsSwitchContent() {
        rule.setContent { PokerTheme { RulesScreen(onBack = {}) } }
        rule.onNodeWithText("Quinte flush royale").assertExists()
        rule.onNodeWithText("Mains").assertIsSelected()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)).assertExists()
        rule.onNodeWithText("Déroulé").performClick()
        rule.onNodeWithText("Déroulé").assertIsSelected()
        rule.onNodeWithText("Mains").assertIsNotSelected()
        rule.onNodeWithTag("tab-deroule").assertExists()
        rule.onAllNodesWithText("Quinte flush royale").assertCountEquals(0)
    }

    @Test
    fun eachTabOpensAtItsTop() {
        rule.setContent { PokerTheme { RulesScreen(onBack = {}) } }
        // Scroll the Mains tab to its end: the other tabs must not inherit that scroll position.
        rule.onNodeWithText(str(handExamples.last().name)).performScrollTo()
        rule.onNodeWithText("Déroulé").performClick()
        rule.onNodeWithText("Blinds et cartes").assertIsDisplayed()
    }

    private fun lines(cards: List<RuleCard>) = cards.flatMap { it.lines }.map(::str)

    @Test
    fun flowHasSixOrderedSteps() {
        assertEquals(
            listOf("Blinds et cartes", "Pré-flop", "Flop", "Turn", "River", "Abattage"),
            flowSteps.map { str(it.title) },
        )
        assertEquals(listOf(0, 0, 3, 4, 5, 5), flowSteps.map { it.board })
        assertEquals(listOf(true, true, false, false, false, false), flowSteps.map { it.holeCards })
    }

    @Test
    fun everyRuleLineIsNonBlankAndEveryCardHasATitle() {
        assertTrue(flowSteps.isNotEmpty() && relanceCards.isNotEmpty() && hardCaseCards.isNotEmpty())
        flowSteps.forEach {
            assertTrue(str(it.title), str(it.title).isNotBlank() && it.lines.isNotEmpty() && it.lines.all { l -> str(l).isNotBlank() })
        }
        (relanceCards + hardCaseCards).forEach {
            assertTrue(str(it.title), str(it.title).isNotBlank() && it.lines.isNotEmpty() && it.lines.all { l -> str(l).isNotBlank() })
        }
    }

    @Test
    fun originalRulesWordingIsKept() {
        val flow = listOf(
            "Blinds : la petite blind puis la grosse blind sont posées avant la distribution.",
            "Chaque joueur reçoit 2 cartes privées.",
            "Premier tour d'enchères (pré-flop) : le joueur à gauche de la grosse blind parle en premier.",
            "À 2 joueurs, le donneur (petite blind) parle en premier avant le flop.",
            "Flop : 3 cartes communes. Le premier joueur actif à gauche du donneur parle en premier.",
            "Turn : 4e carte commune, puis un tour d'enchères.",
            "River : 5e carte commune, puis le dernier tour d'enchères.",
            "Abattage : chacun fait sa meilleure main de 5 cartes parmi ses 7 (2 privées + 5 communes).",
            "Au dernier tour d'enchères, le dernier joueur qui a misé ou relancé montre ses cartes en premier ; si personne n'a misé, c'est le premier joueur à gauche du donneur.",
        )
        val relances = listOf(
            "Suivre : égaler la plus haute mise du tour.",
            "La mise minimale d'ouverture est égale à la grosse blind.",
            "La relance minimale est au moins égale à la mise ou relance précédente du même tour.",
            "Ex. : mise de 100, relance d'au moins 100 de plus, soit 200 au total.",
            "All-in : miser tout le reste de son tapis.",
            "Un joueur all-in ne peut gagner, de chaque adversaire, que le montant qu'il a lui-même misé.",
        )
        val hard = listOf(
            "Tout le monde se couche sauf un joueur : il gagne le pot sans montrer ses cartes. Ceux qui se couchent ne montrent rien non plus.",
            "Après la river, s'il reste au moins 2 joueurs (même si tout le monde a checké), c'est l'abattage : pour gagner le pot, il faut montrer ses 2 cartes.",
            "À son tour de montrer, un joueur battu peut jeter ses cartes face cachée : il renonce au pot.",
            "All-in et plus aucune enchère possible : les joueurs encore en jeu montrent leurs cartes tout de suite, avant la fin du board (règle de tournoi).",
            "Égalité : à mains équivalentes, le pot est partagé à parts égales.",
            "S'il reste un jeton impair, il va au premier gagnant à gauche du donneur.",
            "Kicker : à rang égal, la plus haute carte restante départage.",
            "Ex. : paire de Rois avec As bat paire de Rois avec Dame.",
            "Le board peut jouer : si les 5 cartes communes sont la meilleure main, le pot est partagé.",
            "Les couleurs n'ont pas de rang : cœur, carreau, trèfle et pique se valent.",
            "L'As est soit la carte la plus basse (A-2-3-4-5), soit la plus haute (10-V-D-R-A).",
            "Il ne peut pas être au milieu : D-R-A-2-3 n'est pas une quinte.",
            "Entre deux quintes, la plus haute carte gagne. A-2-3-4-5 est la plus faible (elle vaut 5).",
            "Deux joueurs ont une couleur : on compare la plus haute carte de chacune, puis la 2e, la 3e, etc. La première différence départage.",
            "Si les 5 cartes ont les mêmes valeurs, égalité : la couleur (cœur, pique…) ne départage pas.",
            "Pots annexes : un joueur all-in ne joue que pour les pots auxquels sa mise lui donne accès.",
            "Les mises en plus forment un pot annexe, pour ceux qui les ont payées.",
            "Ex. : A all-in 100, B et C misent 300. Pot principal 300 (A, B, C), pot annexe 400 (B, C).",
            "Chaque pot revient à la meilleure main parmi ses joueurs.",
        )
        assertEquals(flow, flowSteps.flatMap { it.lines }.map(::str))
        assertEquals(relances, lines(relanceCards))
        assertEquals(hard, lines(hardCaseCards))
    }

    private fun cardsIn(step: Int, description: String) = rule.onAllNodes(hasContentDescription(description) and hasAnyAncestor(hasTestTag("flow-step-$step")))

    @Test
    fun flowTabShowsStepsAndBoardCards() {
        rule.setContent { PokerTheme { RulesScreen(onBack = {}) } }
        rule.onNodeWithText("Déroulé").performClick()
        rule.onNodeWithText("Flop").performScrollTo().assertExists()
        // Example hand K♠ 7♥ 2♦ Q♣ 9♠: each step shows the board dealt so far, face up.
        listOf("Roi de pique", "7 de cœur", "2 de carreau").forEach { cardsIn(2, it).assertCountEquals(1) }
        cardsIn(2, "Dame de trèfle").assertCountEquals(0)
        listOf("Roi de pique", "7 de cœur", "2 de carreau", "Dame de trèfle").forEach { cardsIn(3, it).assertCountEquals(1) }
        cardsIn(3, "9 de pique").assertCountEquals(0)
        listOf("Roi de pique", "7 de cœur", "2 de carreau", "Dame de trèfle", "9 de pique").forEach { cardsIn(4, it).assertCountEquals(1) }
        cardsIn(0, "Carte face cachée").assertCountEquals(2)
        cardsIn(1, "Carte face cachée").assertCountEquals(2)
        cardsIn(2, "Carte face cachée").assertCountEquals(0)
    }

    @Test
    fun relancesAndHardCasesTabsShowTheirCards() {
        rule.setContent { PokerTheme { RulesScreen(onBack = {}) } }
        rule.onNodeWithText("Relances").performClick()
        rule.onNodeWithTag("tab-relances").assertExists()
        rule.onNodeWithText("All-in").performScrollTo().assertExists()
        rule.onNodeWithText("Cas durs").performClick()
        rule.onNodeWithTag("tab-cas-durs").assertExists()
        rule.onNodeWithText("Pots annexes").performScrollTo().assertExists()
    }

    @Test
    fun backButtonCallsOnBack() {
        var back = 0
        rule.setContent { PokerTheme { RulesScreen(onBack = { back++ }) } }
        rule.onNodeWithText("Retour").performClick()
        assertEquals(1, back)
    }
}
