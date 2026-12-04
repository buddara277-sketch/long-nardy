package ru.cosmosconnect.longnardy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.cosmosconnect.longnardy.engine.BLACK
import ru.cosmosconnect.longnardy.engine.BotLevel
import ru.cosmosconnect.longnardy.engine.Game
import ru.cosmosconnect.longnardy.engine.Phase
import ru.cosmosconnect.longnardy.engine.Position
import ru.cosmosconnect.longnardy.engine.Rules
import ru.cosmosconnect.longnardy.engine.WHITE
import ru.cosmosconnect.longnardy.engine.indexOfOwn
import kotlin.random.Random

class EngineTest {

    @Test
    fun initialPosition() {
        val p = Position.initial()
        assertEquals(15, p.count(WHITE, 0))
        assertEquals(15, p.count(BLACK, 12))
        assertEquals(360, Rules.pipCount(p, WHITE))
        assertEquals(360, Rules.pipCount(p, BLACK))
    }

    @Test
    fun nonDoubleFirstRollOneFromHead() {
        val p = Position.initial()
        for (pair in listOf(5 to 4, 6 to 5, 2 to 1, 6 to 2)) {
            val dice = Rules.diceFor(pair.first, pair.second)
            assertEquals(1, Rules.headLimit(p, WHITE, dice))
            for (t in Rules.legalTurns(p, WHITE, dice)) assertTrue(t.count { it.from == 0 } <= 1)
        }
    }

    @Test
    fun firstRollDoublesSixFourThreeTwoFromHead() {
        val p = Position.initial()
        for (d in listOf(6, 4, 3)) {
            val dice = Rules.diceFor(d, d)
            assertEquals("лимит $d-$d", 2, Rules.headLimit(p, WHITE, dice))
            assertTrue(Rules.legalTurns(p, WHITE, dice).any { it.count { m -> m.from == 0 } == 2 })
        }
    }

    @Test
    fun doublesFiveTwoOneOnlyOneFromHead() {
        val p = Position.initial()
        for (d in listOf(5, 2, 1)) {
            val dice = Rules.diceFor(d, d)
            assertEquals("лимит $d-$d", 1, Rules.headLimit(p, WHITE, dice))
            val turns = Rules.legalTurns(p, WHITE, dice)
            assertTrue(turns.all { it.count { m -> m.from == 0 } == 1 })
            assertTrue(turns.all { it.size == 4 })
        }
    }

    @Test
    fun laterTurnsAlwaysOneFromHead() {
        val p = Position.initial()
        val after = Position(p.board, p.off, WHITE, IntArray(2), booleanArrayOf(true, false), false)
        assertEquals(1, Rules.headLimit(after, WHITE, Rules.diceFor(6, 6)))
    }

    @Test
    fun cannotLandOnOpponent() {
        val b = IntArray(24)
        b[0] = 14; b[3] = 1; b[5] = -1
        val p = Position(b, IntArray(2), WHITE, intArrayOf(1, 0), booleanArrayOf(true, true), false)
        assertFalse(Rules.singleMoves(p, WHITE, 2, 1).any { it.from == 3 && it.to == 5 })
    }

    @Test
    fun bearOffRules() {
        val b = IntArray(24)
        b[indexOfOwn(WHITE, 5)] = 1
        b[indexOfOwn(WHITE, 3)] = 14
        val p = Position(b, IntArray(2), WHITE, intArrayOf(15, 0), booleanArrayOf(true, true), false)
        val moves = Rules.singleMoves(p, WHITE, 6, 1)
        assertTrue(moves.any { it.isBearOff && it.from == indexOfOwn(WHITE, 5) })
        assertFalse(moves.any { it.isBearOff && it.from == indexOfOwn(WHITE, 3) })
    }

    @Test
    fun blockRule() {
        val b = IntArray(24)
        for (i in 1..6) b[i] = 1
        b[0] = 9; b[12] = -15
        assertTrue(Rules.blockIsLegal(b, WHITE))
        val b2 = IntArray(24)
        for (i in 1..6) b2[i] = 1
        b2[0] = 9; b2[23] = -15
        assertFalse(Rules.blockIsLegal(b2, WHITE))
    }

    @Test
    fun scoring() {
        val b = IntArray(24); b[12] = -15
        val p = Position(b, intArrayOf(15, 0), WHITE, IntArray(2), booleanArrayOf(true, true), false)
        assertEquals(WHITE, Rules.winner(p))
        assertEquals(2, Rules.score(WHITE, p))
        val p2 = Position(b, intArrayOf(15, 1), WHITE, IntArray(2), booleanArrayOf(true, true), false)
        assertEquals(1, Rules.score(WHITE, p2))
    }

    @Test
    fun fullGamesAllLevels() {
        for (level in BotLevel.values()) {
            val rnd = Random(42)
            val game = Game(level, rnd)
            var guard = 0
            while (game.winner == null && guard < 10000) {
                guard++
                if (game.position.turn == WHITE) {
                    if (game.phase == Phase.IDLE) game.roll()
                    if (game.mustPass) { game.passTurn(); continue }
                    val opts = game.legalOptions.filter { it.isNotEmpty() }
                    if (opts.isEmpty()) { game.passTurn(); continue }
                    game.playMove(opts[rnd.nextInt(opts.size)].first())
                } else game.botTurn()
                val p = game.position
                assertEquals(15, p.onBoard(WHITE) + p.off[WHITE])
                assertEquals(15, p.onBoard(BLACK) + p.off[BLACK])
            }
            assertTrue("не закончилась: $level", game.winner != null)
            assertEquals(15, game.position.off[game.winner!!])
            assertTrue(game.score == 1 || game.score == 2)
        }
    }
}