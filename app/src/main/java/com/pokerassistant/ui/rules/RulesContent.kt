package com.pokerassistant.ui.rules

import androidx.annotation.StringRes
import com.pokerassistant.R
import com.pokerassistant.ui.components.CardFace
import com.pokerassistant.ui.components.Suit

enum class RulesTab(@StringRes val label: Int) {
    MAINS(R.string.rules_tab_hands),
    DEROULE(R.string.rules_tab_flow),
    RELANCES(R.string.rules_tab_raises),
    CAS_DURS(R.string.rules_tab_hard_cases),
}

/** [counted] = how many cards from the left form the hand; the others are shown dimmed. */
data class HandExample(@StringRes val name: Int, @StringRes val definition: Int, val cards: List<CardFace>, val counted: Int)

private fun hand(vararg cards: Pair<String, Suit>) = cards.map { CardFace(it.first, it.second) }

private val S = Suit.SPADES
private val H = Suit.HEARTS
private val D = Suit.DIAMONDS
private val C = Suit.CLUBS

/** Texas Hold'em hand rankings, strongest first. */
val handExamples: List<HandExample> = listOf(
    HandExample(R.string.hand_royal_flush_name, R.string.hand_royal_flush_def, hand("A" to S, "K" to S, "Q" to S, "J" to S, "10" to S), 5),
    HandExample(R.string.hand_straight_flush_name, R.string.hand_straight_flush_def, hand("9" to H, "8" to H, "7" to H, "6" to H, "5" to H), 5),
    HandExample(R.string.hand_quads_name, R.string.hand_quads_def, hand("K" to S, "K" to H, "K" to D, "K" to C, "3" to D), 4),
    HandExample(R.string.hand_full_house_name, R.string.hand_full_house_def, hand("Q" to S, "Q" to H, "Q" to D, "8" to C, "8" to S), 5),
    HandExample(R.string.hand_flush_name, R.string.hand_flush_def, hand("A" to D, "J" to D, "8" to D, "6" to D, "3" to D), 5),
    HandExample(R.string.hand_straight_name, R.string.hand_straight_def, hand("9" to S, "8" to H, "7" to D, "6" to C, "5" to S), 5),
    HandExample(R.string.hand_trips_name, R.string.hand_trips_def, hand("7" to S, "7" to H, "7" to D, "K" to C, "2" to S), 3),
    HandExample(R.string.hand_two_pair_name, R.string.hand_two_pair_def, hand("J" to S, "J" to D, "4" to H, "4" to C, "A" to S), 4),
    HandExample(R.string.hand_pair_name, R.string.hand_pair_def, hand("10" to S, "10" to H, "A" to D, "7" to C, "3" to S), 2),
    HandExample(R.string.hand_high_card_name, R.string.hand_high_card_def, hand("A" to S, "J" to D, "8" to H, "5" to C, "2" to S), 1),
)

/** One step of a hand. [board] = common cards already dealt; [holeCards] = the two private cards are shown (backs). */
data class FlowStep(@StringRes val title: Int, val lines: List<Int>, val holeCards: Boolean, val board: Int)

data class RuleCard(@StringRes val title: Int, val lines: List<Int>)

val flowSteps: List<FlowStep> = listOf(
    FlowStep(R.string.flow_blinds_title, listOf(R.string.flow_blinds_1, R.string.flow_blinds_2), holeCards = true, board = 0),
    FlowStep(R.string.flow_preflop_title, listOf(R.string.flow_preflop_1, R.string.flow_preflop_2), holeCards = true, board = 0),
    FlowStep(R.string.flow_flop_title, listOf(R.string.flow_flop_1), holeCards = false, board = 3),
    FlowStep(R.string.flow_turn_title, listOf(R.string.flow_turn_1), holeCards = false, board = 4),
    FlowStep(R.string.flow_river_title, listOf(R.string.flow_river_1), holeCards = false, board = 5),
    FlowStep(R.string.flow_showdown_title, listOf(R.string.flow_showdown_1, R.string.flow_showdown_2), holeCards = false, board = 5),
)

val relanceCards: List<RuleCard> = listOf(
    RuleCard(R.string.raise_call_title, listOf(R.string.raise_call_1)),
    RuleCard(R.string.raise_min_bet_title, listOf(R.string.raise_min_bet_1)),
    RuleCard(R.string.raise_min_raise_title, listOf(R.string.raise_min_raise_1, R.string.raise_min_raise_2)),
    RuleCard(R.string.raise_allin_title, listOf(R.string.raise_allin_1, R.string.raise_allin_2)),
)

val hardCaseCards: List<RuleCard> = listOf(
    RuleCard(
        R.string.hard_show_title,
        listOf(R.string.hard_show_1, R.string.hard_show_2, R.string.hard_show_3, R.string.hard_show_4),
    ),
    RuleCard(R.string.hard_tie_title, listOf(R.string.hard_tie_1, R.string.hard_tie_2)),
    RuleCard(R.string.hard_kicker_title, listOf(R.string.hard_kicker_1, R.string.hard_kicker_2)),
    RuleCard(R.string.hard_board_title, listOf(R.string.hard_board_1)),
    RuleCard(R.string.hard_suits_title, listOf(R.string.hard_suits_1)),
    RuleCard(R.string.hard_ace_straight_title, listOf(R.string.hard_ace_straight_1, R.string.hard_ace_straight_2, R.string.hard_ace_straight_3)),
    RuleCard(R.string.hard_flush_tie_title, listOf(R.string.hard_flush_tie_1, R.string.hard_flush_tie_2)),
    RuleCard(
        R.string.hard_side_pots_title,
        listOf(R.string.hard_side_pots_1, R.string.hard_side_pots_2, R.string.hard_side_pots_3, R.string.hard_side_pots_4),
    ),
)

/** Example hand dealt over the flow: the board grows from the left (K♠ 7♥ 2♦ Q♣ 9♠). */
val exampleBoard: List<CardFace> = listOf(
    CardFace("K", Suit.SPADES), CardFace("7", Suit.HEARTS), CardFace("2", Suit.DIAMONDS),
    CardFace("Q", Suit.CLUBS), CardFace("9", Suit.SPADES),
)
