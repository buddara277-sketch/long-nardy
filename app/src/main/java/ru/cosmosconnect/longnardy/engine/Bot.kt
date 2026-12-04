package ru.cosmosconnect.longnardy.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class BotLevel(val title: String, val subtitle: String) {
    NOVICE("Новичок", "ходит почти наугад"),
    EASY("Любитель", "спешит выбрасывать шашки"),
    MEDIUM("Знаток", "держит пункты и строит блоки"),
    HARD("Мастер", "просчитывает ответ соперника"),
    EXPERT("Гроссмейстер", "перебор с ожиданием броска");
}

object Evaluator {

    fun evaluate(pos: Position, me: Int): Double {
        val opp = opponent(me)
        if (pos.off[me] == CHECKERS) return 100000.0
        if (pos.off[opp] == CHECKERS) return -100000.0

        var score = (Rules.pipCount(pos, opp) - Rules.pipCount(pos, me)).toDouble()
        score += (pos.off[me] - pos.off[opp]) * 12.0

        val home = homeRange(me)
        var occupiedHome = 0
        var stacks = 0.0
        var singles = 0
        for (i in 0 until 24) {
            val c = pos.count(me, i)
            if (c == 0) continue
            if (c >= 4) stacks += (c - 3) * 1.6
            if (c == 1 && i !in home) singles++
            if (i in home) occupiedHome++
        }
        score -= stacks * 1.2
        score -= singles * 0.8
        score += occupiedHome * 1.5

        if (pos.allInHome(me)) {
            for (n in 1..6) {
                val c = pos.count(me, indexOfOwn(me, n))
                if (c == 0) score -= 2.2 else if (c > 3) score -= (c - 3) * 1.4
            }
        }

        score += blockPressure(pos, me) * 3.2
        score -= blockPressure(pos, opp) * 3.0

        val oh = headOf(opp)
        for (k in 1..6) if (pos.count(me, (oh + k) % 24) > 0) score += (7 - k) * 0.9

        score -= pos.count(me, headOf(me)) * 0.6
        return score
    }

    private fun blockPressure(pos: Position, player: Int): Int {
        val opp = opponent(player)
        var best = 0
        var run = 0
        for (k in 0 until 48) {
            val i = k % 24
            if (pos.count(player, i) > 0) {
                run++
                if (run >= 2) {
                    val start = (i - run + 1 + 24) % 24
                    var traps = false
                    for (j in 0 until 24) {
                        if (pos.count(opp, j) == 0) continue
                        val d = (start - j + 24) % 24
                        if (d in 1..23) { traps = true; break }
                    }
                    if (traps) best = max(best, min(run, 6))
                }
            } else run = 0
        }
        return best
    }
}

class Bot(private val level: BotLevel, private val random: Random = Random.Default) {

    fun chooseTurn(pos: Position, me: Int, options: List<List<Move>>): List<Move> {
        val usable = options.filter { it.isNotEmpty() }
        if (usable.isEmpty()) return emptyList()
        if (usable.size == 1) return usable.first()
        return when (level) {
            BotLevel.NOVICE -> usable[random.nextInt(usable.size)]
            BotLevel.EASY -> greedy(pos, me, usable, 6.0)
            BotLevel.MEDIUM -> greedy(pos, me, usable, 0.6)
            BotLevel.HARD -> search(pos, me, usable, 1, 8, 6)
            BotLevel.EXPERT -> search(pos, me, usable, 2, 10, 4)
        }
    }

    private fun applyAll(pos: Position, me: Int, seq: List<Move>): Position {
        var p = pos
        for (m in seq) p = Rules.apply(p, me, m)
        return p
    }

    private fun greedy(pos: Position, me: Int, options: List<List<Move>>, noise: Double): List<Move> {
        var best = options.first()
        var bestScore = Double.NEGATIVE_INFINITY
        for (opt in options) {
            val s = Evaluator.evaluate(applyAll(pos, me, opt), me) + random.nextDouble(-noise, noise)
            if (s > bestScore) { bestScore = s; best = opt }
        }
        return best
    }

    private fun search(
        pos: Position, me: Int, options: List<List<Move>>, depth: Int, samples: Int, width: Int
    ): List<Move> {
        val opp = opponent(me)
        val rolls = ArrayList<Pair<Int, Int>>(samples)
        repeat(samples) { rolls.add(random.nextInt(1, 7) to random.nextInt(1, 7)) }

        val candidates = options
            .map { it to Evaluator.evaluate(applyAll(pos, me, it), me) }
            .sortedByDescending { it.second }
            .take(width)
            .map { it.first }

        var best = candidates.first()
        var bestScore = Double.NEGATIVE_INFINITY

        for (opt in candidates) {
            val after = applyAll(pos, me, opt)
            if (after.off[me] == CHECKERS) return opt
            var total = 0.0
            for ((a, b) in rolls) {
                val replies = Rules.legalTurns(after, opp, Rules.diceFor(a, b)).filter { it.isNotEmpty() }
                if (replies.isEmpty()) { total += Evaluator.evaluate(after, me) + 4.0; continue }
                var worst = Double.POSITIVE_INFINITY
                val limited = if (replies.size > 12) replies.take(12) else replies
                for (r in limited) {
                    val afterOpp = applyAll(after, opp, r)
                    val v = if (depth >= 2) {
                        val mine = Rules.legalTurns(afterOpp, me, Rules.diceFor(4, 3)).filter { it.isNotEmpty() }
                        if (mine.isEmpty()) Evaluator.evaluate(afterOpp, me)
                        else mine.maxOf { Evaluator.evaluate(applyAll(afterOpp, me, it), me) }
                    } else Evaluator.evaluate(afterOpp, me)
                    if (v < worst) worst = v
                }
                total += worst
            }
            val avg = total / rolls.size
            if (avg > bestScore) { bestScore = avg; best = opt }
        }
        return best
    }

    companion object {
        fun thinkDelay(level: BotLevel): Long = when (level) {
            BotLevel.NOVICE -> 350L
            BotLevel.EASY -> 450L
            BotLevel.MEDIUM -> 600L
            BotLevel.HARD -> 750L
            BotLevel.EXPERT -> 900L
        }
    }
}
