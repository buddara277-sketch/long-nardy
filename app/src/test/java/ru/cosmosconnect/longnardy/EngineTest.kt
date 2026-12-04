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
    @Test
    @Test
    fun blockRule() {
        // Случай 1: блок [1..6], все чёрные на пункте 0 (уже прошли блок) → нелегален
        val b1 = IntArray(24)
        for (i in 1..6) b1[i] = 1
        b1[0] = -15
        assertFalse("Блок без соперника впереди должен быть нелегален", Rules.blockIsLegal(b1, WHITE))
        
        // Случай 2: блок [1..6], чёрные на 12 (ещё не прошли блок) → легален
        val b2 = IntArray(24)
        for (i in 1..6) b2[i] = 1
        b2[0] = 9; b2[12] = -15
        assertTrue("Блок с соперником впереди должен быть легален", Rules.blockIsLegal(b2, WHITE))
        
        // Случай 3: блок через границу [22,23,0,1,2,3], чёрные на 10 (впереди) → легален
        val b3 = IntArray(24)
        for (i in intArrayOf(22,23,0,1,2,3)) b3[i] = 1
        b3[10] = -15
        assertTrue("Блок через границу с соперником впереди должен быть легален", Rules.blockIsLegal(b3, WHITE))
        
        // Случай 4: блок через границу [22,23,0,1,2,3], все чёрные на 21 (уже прошли) → нелегален
        val b4 = IntArray(24)
        for (i in intArrayOf(22,23,0,1,2,3)) b4[i] = 1
        val b4 = IntArray(24)
        for (i in intArrayOf(22,23,0,1,2,3)) b4[i] = 1
        val b4 = IntArray(24)
        for (i in intArrayOf(22,23,0,1,2,3)) b4[i] = 1
        b4[21] = -15
        assertFalse("Глухой блок через границу должен быть нелегален", Rules.blockIsLegal(b4, WHITE))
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
        val seeds = listOf(42, 123, 456, 789, 1024)
        
        for ((idx, level) in BotLevel.values().withIndex()) {
            val rnd = Random(seeds[idx % seeds.size])
            val game = Game(level, rnd)
            var guard = 0
            var consecutiveNoMoves = 0
            
            while (game.winner == null && guard < 3000) {
                guard++
                
                if (game.position.turn == WHITE) {
                    if (game.phase == Phase.IDLE) game.roll()
                    if (game.mustPass) { 
                        game.passTurn()
                        consecutiveNoMoves++
                        continue 
                    }
                    val opts = game.legalOptions.filter { it.isNotEmpty() }
                    if (opts.isEmpty()) { 
                        game.passTurn()
                        consecutiveNoMoves++
                        continue 
                    }
                    consecutiveNoMoves = 0
                    game.playMove(opts[rnd.nextInt(opts.size)].first())
                } else {
                    val (_, moves) = game.botTurn()
                    if (moves.isEmpty()) consecutiveNoMoves++ else consecutiveNoMoves = 0
                }
                
                assertTrue("Тупик на уровне $level, ход $guard", consecutiveNoMoves < 20)
                
                val p = game.position
                assertEquals(15, p.onBoard(WHITE) + p.off[WHITE])
                assertEquals(15, p.onBoard(BLACK) + p.off[BLACK])
            }
            assertTrue("Партия не закончилась за 3000 ходов на уровне $level", game.winner != null)
            assertEquals(15, game.position.off[game.winner!!])
            assertTrue(game.score == 1 || game.score == 2)
        }
    }
}