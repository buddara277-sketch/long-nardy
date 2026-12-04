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
        // Случай 1: блок на 1-6, чёрные на 12 (впереди блока по ходу движения белых)
        // Блок НЕ запирает чёрных → легален
        val b = IntArray(24)
        for (i in 1..6) b[i] = 1
        b[0] = 9; b[12] = -15
        assertTrue("Блок с соперником впереди должен быть легален", Rules.blockIsLegal(b, WHITE))
        
        // Случай 2: блок на 1-6, чёрные на 23 (позади блока, блок их запирает)
        // Глухой блок → нелегален
        val b2 = IntArray(24)
        for (i in 1..6) b2[i] = 1
        b2[0] = 9; b2[23] = -15
        assertFalse("Глухой блок без соперника впереди должен быть нелегален", Rules.blockIsLegal(b2, WHITE))
        
        // Случай 3: блок через границу доски (22,23,0,1,2,3), чёрные на 10 (впереди)
        val b3 = IntArray(24)
        for (i in intArrayOf(22,23,0,1,2,3)) b3[i] = 1
        b3[10] = -15
        assertTrue("Блок через границу с соперником впереди должен быть легален", Rules.blockIsLegal(b3, WHITE))
        
        // Случай 4: блок через границу (22,23,0,1,2,3), чёрные на 20 (позади)
        val b4 = IntArray(24)
        for (i in intArrayOf(22,23,0,1,2,3)) b4[i] = 1
        b4[20] = -15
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
        for (level in BotLevel.values()) {
            val rnd = Random(42)
            val game = Game(level, rnd)
            var guard = 0
            var lastStateHash = 0L
            var sameStateCount = 0
            
            while (game.winner == null && guard < 5000) {
                guard++
                
                // Диагностика зацикливания: хешируем состояние доски
                val currentStateHash = game.position.board.contentHashCode() * 31L + 
                                       game.position.turn.toLong() * 17L +
                                       game.position.off.contentHashCode().toLong()
                if (currentStateHash == lastStateHash) {
                    sameStateCount++
                    assertTrue("Зацикливание на уровне $level, ход $guard: одинаковое состояние $sameStateCount раз подряд", 
                               sameStateCount < 100)
                } else {
                    sameStateCount = 0
                    lastStateHash = currentStateHash
                }
                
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
            assertTrue("Партия не закончилась за 5000 ходов на уровне $level (осталось ходов: ${5000-guard})", 
                       game.winner != null)
            assertEquals(15, game.position.off[game.winner!!])
            assertTrue(game.score == 1 || game.score == 2)
        }
    }
}