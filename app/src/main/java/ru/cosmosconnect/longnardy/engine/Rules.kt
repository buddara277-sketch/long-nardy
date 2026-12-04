package ru.cosmosconnect.longnardy.engine

/**
 * ДЛИННЫЕ НАРДЫ — чистый движок, не зависит от Android.
 * Доска: 24 пункта, индексы 0..23 в порядке движения (против часовой стрелки).
 *   голова белых = 0 (личный номер 24), дом белых = 18..23;
 *   голова чёрных = 12,                дом чёрных = 6..11.
 */

const val WHITE = 0
const val BLACK = 1
const val HEAD_W = 0
const val HEAD_B = 12
const val OFF = -1
const val CHECKERS = 15

fun headOf(player: Int): Int = if (player == WHITE) HEAD_W else HEAD_B
fun opponent(player: Int): Int = 1 - player
fun homeRange(player: Int): IntRange = if (player == WHITE) 18..23 else 6..11
fun ownNumber(player: Int, index: Int): Int = 24 - ((index - headOf(player) + 24) % 24)
fun indexOfOwn(player: Int, number: Int): Int = (headOf(player) + (24 - number)) % 24

data class Move(val from: Int, val to: Int, val die: Int) {
    val isBearOff: Boolean get() = to == OFF
}

class Position(
    val board: IntArray,
    val off: IntArray,
    val turn: Int,
    val headUsed: IntArray,
    val firstMoveDone: BooleanArray,
    val veryFirstTurn: Boolean = true
) {
    fun count(player: Int, index: Int): Int {
        val v = board[index]
        return if (player == WHITE) maxOf(v, 0) else maxOf(-v, 0)
    }

    fun onBoard(player: Int): Int {
        var s = 0
        for (i in 0 until 24) s += count(player, i)
        return s
    }

    fun allInHome(player: Int): Boolean {
        val home = homeRange(player)
        for (i in 0 until 24) if (i !in home && count(player, i) > 0) return false
        return true
    }

    fun copyDeep(): Position =
        Position(board.copyOf(), off.copyOf(), turn, headUsed.copyOf(), firstMoveDone.copyOf(), veryFirstTurn)

    override fun equals(other: Any?): Boolean {
        if (other !is Position) return false
        return board.contentEquals(other.board) && off.contentEquals(other.off) && turn == other.turn &&
            headUsed.contentEquals(other.headUsed) && firstMoveDone.contentEquals(other.firstMoveDone) &&
            veryFirstTurn == other.veryFirstTurn
    }

    override fun hashCode(): Int {
        var r = board.contentHashCode()
        r = 31 * r + off.contentHashCode()
        r = 31 * r + turn
        r = 31 * r + headUsed.contentHashCode()
        r = 31 * r + firstMoveDone.contentHashCode()
        r = 31 * r + veryFirstTurn.hashCode()
        return r
    }

    companion object {
        fun initial(turn: Int = WHITE): Position {
            val b = IntArray(24)
            b[HEAD_W] = CHECKERS
            b[HEAD_B] = -CHECKERS
            return Position(b, IntArray(2), turn, IntArray(2), booleanArrayOf(false, false))
        }
    }
}

object Rules {

    fun isOpen(pos: Position, player: Int, index: Int): Boolean = pos.count(opponent(player), index) == 0

    /**
     * Запрет глухого блока из 6 подряд.
     * Блок допустим только если хотя бы одна шашка соперника находится
     * ВПЕРЕДИ блока по ходу движения (т.е. блок её не запирает полностью).
     * Оба игрока движутся в сторону увеличения индекса (mod 24).
     */
    /**
     * Запрет глухого блока из 6 подряд.
     * Блок допустим только если хотя бы одна шашка соперника находится
     * ЗА блоком (позади него по ходу движения), т.е. блок что-то запирает.
     * Если все шашки соперника уже прошли блок — блок нелегален.
     * Оба игрока движутся в сторону увеличения индекса (mod 24).
     */
    /**
     * Запрет глухого блока из 6 подряд.
     * Блок допустим только если хотя бы одна шашка соперника находится
     * ПОЗАДИ блока (т.е. блок её запирает).
     * Если все шашки соперника уже прошли блок — блок нелегален.
     * Оба игрока движутся в сторону увеличения индекса (mod 24).
     */
    fun blockIsLegal(board: IntArray, player: Int): Boolean {
        val opp = opponent(player)
        val oppIdx = ArrayList<Int>(CHECKERS)
        for (i in 0 until 24) {
            val c = if (opp == WHITE) maxOf(board[i], 0) else maxOf(-board[i], 0)
            if (c > 0) oppIdx.add(i)
        }
        if (oppIdx.isEmpty()) return true
        
        var run = 0
        var lastMineIndex = -1
        for (k in 0 until 48) {
            val i = k % 24
            val mine = if (player == WHITE) board[i] > 0 else board[i] < 0
            if (mine) {
                run++
                lastMineIndex = i
                // Проверяем ровно когда достигли 6 подряд занятых пунктов
                if (run == 6) {
                    val end = lastMineIndex
                    val start = (end - 5 + 24) % 24
                    
                    // Ищем шашку соперника ПОЗАДИ блока:
                    // диапазон (end, start) по модулю 24
                    var behind = false
                    for (oi in oppIdx) {
                        val distFromEnd = (oi - end + 24) % 24
                        // Шашка позади, если она дальше от конца блока, 
                        // чем расстояние от конца до начала блока (которое = 24-5=19 для блока из 6)
                        // Но проще: шашка позади, если distFromEnd > 0 и distFromEnd < (24 - 6 + 1) = 19
                        // Нет, ещё проще: шашка позади блока, если она НЕ впереди и НЕ внутри
                        // Впереди = distFromEnd >= 6 && distFromEnd <= 18 (диапазон после блока до начала)
                        // Внутри = невозможно (там наши шашки)
                        // Позади = distFromEnd > 18 (т.е. между концом блока и началом по кругу)
                        
                        // Пересчитаем: блок занимает [start..end] включительно = 6 пунктов
                        // "Позади" = пункты от (end+1) до (start-1) по модулю 24 = 18 пунктов
                        // Но нам нужно: есть ли шашка в диапазоне (end, start) по ходу движения?
                        // Расстояние от end до oi по ходу движения:
                        val distToEndToOi = (oi - end + 24) % 24
                        // Расстояние от end до start по ходу движения (длина "позади"):
                        val distToEndToStart = (start - end + 24) % 24  // = 19 для блока из 6
                        
                        // Шашка позади блока, если 0 < distToEndToOi < distToEndToStart
                        if (distToEndToOi > 0 && distToEndToOi < distToEndToStart) {
                            behind = true
                            break
                        }
                    }
                    if (!behind) return false
                }
            } else {
                run = 0
            }
        }
        return true
    }

    /** Проходит ли ОДНА шашка с головы все кости подряд? */
    fun oneCheckerCanPlayFull(pos: Position, player: Int, dice: List<Int>): Boolean {
        val head = headOf(player)
        if (pos.count(player, head) == 0 || dice.isEmpty()) return true

        fun rec(p: Position, from: Int, rem: List<Int>): Boolean {
            if (rem.isEmpty()) return true
            val tried = HashSet<Int>()
            for (d in rem) {
                if (!tried.add(d)) continue
                val to = (from + d) % 24
                if (!isOpen(p, player, to)) continue
                val np = apply(p, player, Move(from, to, d))
                if (!blockIsLegal(np.board, player)) continue
                val rest = rem.toMutableList().also { it.remove(d) }
                if (rec(np, to, rest)) return true
            }
            return false
        }

        val tried = HashSet<Int>()
        for (d in dice) {
            if (!tried.add(d)) continue
            val to = (head + d) % 24
            if (!isOpen(pos, player, to)) continue
            val np = apply(pos, player, Move(head, to, d))
            if (!blockIsLegal(np.board, player)) continue
            val rest = dice.toMutableList().also { it.remove(d) }
            if (rec(np, to, rest)) return true
        }
        return false
    }

    /** Послабление в 2 шашки — только первый ход партии и только дубль 6-6 / 4-4 / 3-3. */
    fun headLimit(pos: Position, player: Int, dice: List<Int>): Int {
        if (!pos.veryFirstTurn || pos.firstMoveDone[player]) return 1
        if (dice.size != 4) return 1
        return if (oneCheckerCanPlayFull(pos, player, dice)) 1 else 2
    }

    fun singleMoves(pos: Position, player: Int, die: Int, limit: Int = 1): List<Move> {
        val res = ArrayList<Move>(24)
        val head = headOf(player)
        val canTakeHead = pos.headUsed[player] < limit && pos.count(player, head) > 0

        for (from in 0 until 24) {
            if (pos.count(player, from) == 0) continue
            if (from == head && !canTakeHead) continue
            val to = (from + die) % 24
            if (isOpen(pos, player, to)) res.add(Move(from, to, die))
        }

        if (pos.allInHome(player)) {
            val exact = indexOfOwn(player, die)
            if (pos.count(player, exact) > 0) {
                res.add(Move(exact, OFF, die))
            } else {
                var higher = false
                for (k in (die + 1)..6) {
                    if (pos.count(player, indexOfOwn(player, k)) > 0) { higher = true; break }
                }
                if (!higher) {
                    for (k in (die - 1) downTo 1) {
                        val idx = indexOfOwn(player, k)
                        if (pos.count(player, idx) > 0) { res.add(Move(idx, OFF, die)); break }
                    }
                }
            }
        }
        return res
    }

    fun apply(pos: Position, player: Int, m: Move): Position {
        val np = pos.copyDeep()
        val sign = if (player == WHITE) 1 else -1
        np.board[m.from] -= sign
        if (m.to == OFF) np.off[player]++ else np.board[m.to] += sign
        if (m.from == headOf(player)) np.headUsed[player]++
        return np
    }

    fun maxPlayable(pos: Position, player: Int, dice: List<Int>, limit: Int): Int {
        if (dice.isEmpty()) return 0
        var best = 0
        val tried = HashSet<Int>()
        for (d in dice) {
            if (!tried.add(d)) continue
            val moves = singleMoves(pos, player, d, limit)
            if (moves.isEmpty()) continue
            val rest = dice.toMutableList().also { it.remove(d) }
            for (m in moves) {
                val np = apply(pos, player, m)
                if (!blockIsLegal(np.board, player)) continue
                val v = 1 + maxPlayable(np, player, rest, limit)
                if (v > best) best = v
                if (best == dice.size) return best
            }
        }
        return best
    }

    /** Полные варианты хода: максимум костей, при равенстве — максимум очков. */
    fun legalTurns(pos: Position, player: Int, dice: List<Int>): List<List<Move>> {
        if (dice.isEmpty()) return listOf(emptyList())
        val limit = headLimit(pos, player, dice)
        val need = maxPlayable(pos, player, dice, limit)
        if (need == 0) return listOf(emptyList())
        val results = ArrayList<List<Move>>()
        var bestSum = -1

        fun consider(acc: List<Move>) {
            if (acc.size != need) return
            val sum = acc.sumOf { it.die }
            if (sum > bestSum) { bestSum = sum; results.clear(); results.add(acc) }
            else if (sum == bestSum) results.add(acc)
        }

        fun rec(p: Position, remaining: List<Int>, acc: List<Move>) {
            if (acc.size == need) { consider(acc); return }
            if (remaining.isEmpty() || acc.size + remaining.size < need) return
            val tried = HashSet<Int>()
            for (d in remaining) {
                if (!tried.add(d)) continue
                val moves = singleMoves(p, player, d, limit)
                if (moves.isEmpty()) continue
                val rest = remaining.toMutableList().also { it.remove(d) }
                for (m in moves) {
                    val np = apply(p, player, m)
                    if (!blockIsLegal(np.board, player)) continue
                    rec(np, rest, acc + m)
                }
            }
        }

        rec(pos, dice, emptyList())
        return results.distinctBy { seq -> seq.joinToString("|") { "${it.from}>${it.to}:${it.die}" } }
    }

    fun diceFor(a: Int, b: Int): List<Int> = if (a == b) listOf(a, a, a, a) else listOf(a, b)

    fun winner(pos: Position): Int? = when {
        pos.off[WHITE] == CHECKERS -> WHITE
        pos.off[BLACK] == CHECKERS -> BLACK
        else -> null
    }

    fun score(winner: Int, pos: Position): Int = if (pos.off[opponent(winner)] == 0) 2 else 1

    fun pipCount(pos: Position, player: Int): Int {
        var s = 0
        for (i in 0 until 24) s += pos.count(player, i) * ownNumber(player, i)
        return s
    }
}
