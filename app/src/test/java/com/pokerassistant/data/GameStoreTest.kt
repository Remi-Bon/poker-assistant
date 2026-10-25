package com.pokerassistant.data

import com.pokerassistant.domain.Game
import com.pokerassistant.domain.HandResult
import com.pokerassistant.domain.Outcome
import com.pokerassistant.domain.Settings
import com.pokerassistant.domain.finishHand
import com.pokerassistant.domain.newGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GameStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun game(vararg names: String): Game =
        (newGame(names.toList(), Settings()) as Outcome.Ok).game

    private fun Game.playHand(): Game {
        val result = HandResult(mapOf(players[0].id to 100L), mapOf(players[1].id to 100L))
        return (finishHand(result) as Outcome.Ok).game
    }

    @Test
    fun saveThenLoadRoundTripsGameWithHistory() {
        val store = GameStore(File(tmp.root, "game.json"))
        val played = game("A", "B", "C").playHand().playHand()
        assertEquals(2, played.history.size)
        store.save(played)
        assertEquals(played, store.load())
    }

    @Test
    fun loadReturnsNullWhenFileMissing() {
        assertNull(GameStore(File(tmp.root, "game.json")).load())
    }

    @Test
    fun loadReturnsNullWhenFileEmptyOrCorrupt() {
        val file = File(tmp.root, "game.json")
        val store = GameStore(file)
        for (content in listOf("", "{", "not json", """{"foo": 1}""", "[1,2,3]")) {
            file.writeText(content)
            assertNull("content: $content", store.load())
        }
    }

    @Test
    fun clearDeletesTheFile() {
        val file = File(tmp.root, "game.json")
        val store = GameStore(file)
        store.save(game("A", "B"))
        assertNotNull(store.load())
        store.clear()
        assertFalse(file.exists())
        assertNull(store.load())
    }

    @Test
    fun saveOverwritesPreviousGame() {
        val store = GameStore(File(tmp.root, "game.json"))
        store.save(game("A", "B"))
        val second = game("X", "Y", "Z")
        store.save(second)
        assertEquals(second, store.load())
        assertFalse(File(tmp.root, "game.json.tmp").exists())
    }

    @Test
    fun saveCreatesMissingParentDirectories() {
        val store = GameStore(File(tmp.root, "a/b/game.json"))
        val g = game("A", "B")
        store.save(g)
        assertEquals(g, store.load())
    }
}
