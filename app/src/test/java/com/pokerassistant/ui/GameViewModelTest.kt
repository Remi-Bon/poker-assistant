package com.pokerassistant.ui

import com.pokerassistant.data.GameStore
import com.pokerassistant.domain.BlindLevels
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.HandResult
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GameViewModelTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var file: File

    @Before
    fun setUp() {
        file = File(tmp.root, "game.json")
    }

    private fun viewModel() = GameViewModel(GameStore(file))

    private fun started(): GameViewModel = viewModel().also {
        assertTrue(it.startNewGame(listOf("Ann", "Bob", "Cid"), Settings()).isEmpty())
    }

    @Test
    fun startsWithoutGameWhenStoreEmpty() {
        assertNull(viewModel().game.value)
    }

    @Test
    fun resumesSavedGameOnCreation() {
        val saved = started().game.value
        assertNotNull(saved)
        assertEquals(saved, viewModel().game.value)
    }

    @Test
    fun startNewGamePersistsGame() {
        val vm = started()
        assertEquals(3, vm.game.value!!.players.size)
        assertEquals(vm.game.value, GameStore(file).load())
    }

    @Test
    fun startNewGameScalesAutoBlindsToTheChipsInPlay() {
        val few = viewModel().also { it.startNewGame(listOf("A", "B"), Settings()) }.game.value!!.settings
        val many = viewModel().also { it.startNewGame(List(10) { i -> "P$i" }, Settings()) }.game.value!!.settings
        assertEquals(20L, few.levels.first().bigBlind)
        assertEquals(20L, many.levels.first().bigBlind)
        assertTrue(many.levels.last().bigBlind > few.levels.last().bigBlind)
        assertTrue(many.growth > few.growth)
    }

    @Test
    fun startNewGameLeavesFixedIncreaseBlindsUntouched() {
        val fixed = Settings(fixedIncrement = 500)
        val vm = viewModel().also { it.startNewGame(listOf("A", "B", "C"), fixed) }
        assertEquals(fixed, vm.game.value!!.settings)
        assertEquals(BlindLevels.generate(20, 12), vm.game.value!!.settings.levels)
    }

    @Test
    fun rejectedActionKeepsStateAndFileUntouched() {
        val vm = started()
        val before = vm.game.value
        val bytes = file.readBytes()
        val modified = file.lastModified()

        assertEquals(listOf(GameError.NOTHING_TO_UNDO), vm.undo())
        assertEquals(listOf(GameError.UNBALANCED), vm.finishHand(HandResult(mapOf(1L to 10L), mapOf(2L to 5L))))
        assertEquals(listOf(GameError.UNKNOWN_PLAYER), vm.setPlayerStatus(99, PlayerStatus.ABSENT))

        assertEquals(before, vm.game.value)
        assertTrue(bytes.contentEquals(file.readBytes()))
        assertEquals(modified, file.lastModified())
    }

    @Test
    fun rejectedNewGameKeepsExistingGame() {
        val vm = started()
        val before = vm.game.value
        assertEquals(listOf(GameError.TOO_FEW_PLAYERS), vm.startNewGame(listOf("Solo"), Settings()))
        assertEquals(before, vm.game.value)
        assertEquals(before, GameStore(file).load())
    }

    @Test
    fun finishHandPersistsAfterEachHand() {
        val vm = started()
        assertTrue(vm.finishHand(HandResult(mapOf(1L to 100L), mapOf(2L to 100L))).isEmpty())
        assertEquals(2, vm.game.value!!.handNumber)
        assertEquals(vm.game.value, GameStore(file).load())

        assertTrue(vm.finishHand(null).isEmpty())
        assertEquals(3, vm.game.value!!.handNumber)
        assertEquals(vm.game.value, GameStore(file).load())
    }

    @Test
    fun rosterAndSettingsActionsPersist() {
        val vm = started()
        assertTrue(vm.addPlayer("Dan", afterPlayerId = 1, stack = 500).isEmpty())
        assertEquals(listOf("Ann", "Dan", "Bob", "Cid"), vm.game.value!!.players.map { it.name })
        assertTrue(vm.setPlayerStatus(2, PlayerStatus.ABSENT).isEmpty())
        assertTrue(vm.movePlayer(4, 0).isEmpty())
        assertTrue(vm.updateSettings(Settings(handsPerLevel = 3)).isEmpty())
        val game = vm.game.value!!
        assertEquals(4L, game.players.first().id)
        assertEquals(PlayerStatus.ABSENT, game.players.first { it.id == 2L }.status)
        assertEquals(3, game.settings.handsPerLevel)
        assertEquals(game, GameStore(file).load())
    }

    @Test
    fun abandonGameClearsStateAndFile() {
        val vm = started()
        vm.abandonGame()
        assertNull(vm.game.value)
        assertFalse(file.exists())
        assertNull(viewModel().game.value)
    }

    @Test
    fun undoPersists() {
        val vm = started()
        val initial = vm.game.value
        vm.finishHand(null)
        assertTrue(vm.undo().isEmpty())
        assertEquals(initial, vm.game.value)
        assertEquals(initial, GameStore(file).load())
    }

    @Test
    fun failedSaveStillUpdatesState() {
        val notADir = tmp.newFile("plain")
        val vm = GameViewModel(GameStore(File(notADir, "game.json"))) // parent is a file: every save throws
        assertTrue(vm.startNewGame(listOf("Ann", "Bob"), Settings()).isEmpty())
        assertTrue(vm.finishHand(null).isEmpty())
        assertEquals(2, vm.game.value!!.handNumber)
    }
}
