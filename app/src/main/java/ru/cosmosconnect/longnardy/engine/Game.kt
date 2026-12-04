package ru.cosmosconnect.longnardy.engine

import kotlin.random.Random

enum class Phase { IDLE, MOVING, FINISHED }

data class Dice(val a: Int, val b: Int) {
    val isDouble: Boolean get() = a == b
    fun toList(): List<Int> = Rules.diceFor(a, b)
}

/** Состояние партии. Человек всегда WHITE и всегда начинает. */
class Game(
    var level: BotLevel = BotLevel.MEDIUM,
    private val random: Random = Random.Default
) {
    var position: Position = Position.initial(WHITE); private set
    var phase: Phase = Phase.IDLE; private set
    var dice: Dice? = null; private set
    var remainingDice: MutableList<Int> = mutableListOf(); private set
    var legalOptions: List<List<Move>> = emptyList(); private set
    val playedMoves = mutableListOf<Move>()

    private var turnStart: Position? = null
    private var turnStartDice: Dice? = null
    private var historyMark = 0

    var winner: Int? = null; private set
    var score: Int = 0; private set
    val matchScore = intArrayOf(0, 0)
    var message: String = "Вы играете белыми и начинаете"; private set
    val history = mutableListOf<String>()

    val mustPass: Boolean get() = phase == Phase.MOVING && legalOptions.all { it.isEmpty() }
    val canUndo: Boolean get() = phase == Phase.MOVING && position.turn == WHITE && playedMoves.isNotEmpty()

    fun newGame(keepMatch: Boolean = true) {
        if (!keepMatch) { matchScore[0] = 0; matchScore[1] = 0 }
        position = Position.initial(WHITE)
        phase = Phase.IDLE
        dice = null
        remainingDice.clear(); legalOptions = emptyList(); playedMoves.clear()
        turnStart = null; turnStartDice = null
        winner = null; score = 0
        history.clear()
        message = "Вы играете белыми и начинаете. Бросьте зары."
    }

    fun roll(): Dice? {
        if (phase != Phase.IDLE || position.turn != WHITE) return null
        val d = Dice(random.nextInt(1, 7), random.nextInt(1, 7))
        startTurn(WHITE, d)
        return d
    }

    fun startTurn(player: Int, d: Dice) {
        dice = d
        position.headUsed[player] = 0
        playedMoves.clear()
        turnStart = position.copyDeep()
        turnStartDice = d
        historyMark = history.size
        remainingDice = d.toList().toMutableList()
        legalOptions = Rules.legalTurns(position, player, remainingDice)
        phase = Phase.MOVING
        message = when {
            mustPass && player == WHITE -> "Шашки не идут — пропустите ход"
            mustPass -> "У соперника шашки не идут"
            player == WHITE && d.isDouble -> "Дубль ${d.a}-${d.b}: четыре хода"
            player == WHITE -> "Ваш ход: ${d.a} и ${d.b}"
            else -> "Соперник думает…"
        }
    }

    fun destinationsFrom(from: Int): List<Move> {
        if (position.turn != WHITE || phase != Phase.MOVING) return emptyList()
        val res = LinkedHashMap<String, Move>()
        for (seq in legalOptions) {
            val first = seq.firstOrNull() ?: continue
            if (first.from != from) continue
            res["${first.to}:${first.die}"] = first
            if (seq.size >= 2 && seq[1].from == first.to) {
                val combined = Move(first.from, seq[1].to, first.die + seq[1].die)
                res["${combined.to}:${combined.die}"] = combined
            }
        }
        return res.values.toList()
    }

    fun movableSources(): Set<Int> {
        val s = HashSet<Int>()
        for (seq in legalOptions) seq.firstOrNull()?.let { s.add(it.from) }
        return s
    }

    fun playMove(m: Move): Boolean {
        if (phase != Phase.MOVING || position.turn != WHITE) return false
        val sequence = legalOptions.firstOrNull { seq ->
            val first = seq.firstOrNull() ?: return@firstOrNull false
            if (first == m) return@firstOrNull true
            seq.size >= 2 &&
                first.from == m.from &&
                seq[1].from == first.to &&
                seq[1].to == m.to &&
                first.die + seq[1].die == m.die
        } ?: return false
        val steps = if (m.die > 6) sequence.take(2) else sequence.take(1)
        for (step in steps) {
            position = Rules.apply(position, WHITE, step)
            playedMoves.add(step)
            remainingDice.remove(step.die)
            history.add(describe(WHITE, step))
        }
        legalOptions = if (remainingDice.isEmpty()) listOf(emptyList())
        else Rules.legalTurns(position, WHITE, remainingDice)

        val w = Rules.winner(position)
        if (w != null) { finish(w); return true }
        if (remainingDice.isEmpty()) endTurn(WHITE)
        else message = "Осталось сыграть: " + remainingDice.joinToString(", ")
        return true
    }

    private fun endTurn(player: Int) {
        position.firstMoveDone[player] = true
        val next = opponent(player)
        position = Position(
            position.board, position.off, next,
            position.headUsed, position.firstMoveDone, veryFirstTurn = false
        )
        position.headUsed[player] = 0
        playedMoves.clear()
        turnStart = null; turnStartDice = null
        dice = null
        remainingDice.clear(); legalOptions = emptyList()
        phase = Phase.IDLE
        message = if (next == WHITE) "Ваш ход — бросьте зары" else "Ход соперника…"
    }

    fun passTurn() {
        if (phase != Phase.MOVING) return
        endTurn(position.turn)
    }

    fun undoTurn(): Boolean {
        val start = turnStart ?: return false
        val d = turnStartDice ?: return false
        if (position.turn != WHITE || phase != Phase.MOVING) return false
        position = start.copyDeep()
        playedMoves.clear()
        while (history.size > historyMark) history.removeAt(history.size - 1)
        remainingDice = d.toList().toMutableList()
        legalOptions = Rules.legalTurns(position, WHITE, remainingDice)
        message = "Ход отменён. Зары: ${d.a} и ${d.b}"
        return true
    }

    fun botTurn(): Pair<Dice, List<Move>> {
        val d = Dice(random.nextInt(1, 7), random.nextInt(1, 7))
        if (position.turn != BLACK || phase == Phase.FINISHED) return d to emptyList()
        startTurn(BLACK, d)
        val usable = legalOptions.filter { it.isNotEmpty() }
        if (usable.isEmpty()) { endTurn(BLACK); return d to emptyList() }
        val chosen = Bot(level, random).chooseTurn(position, BLACK, usable)
        val played = ArrayList<Move>(chosen.size)
        for (m in chosen) {
            position = Rules.apply(position, BLACK, m)
            history.add(describe(BLACK, m))
            played.add(m)
            if (Rules.winner(position) != null) break
        }
        val w = Rules.winner(position)
        if (w != null) { finish(w); return d to played }
        endTurn(BLACK)
        return d to played
    }

    private fun finish(w: Int) {
        winner = w
        score = Rules.score(w, position)
        matchScore[w] += score
        phase = Phase.FINISHED
        val kind = if (score == 2) "МАРС" else "оин"
        message = if (w == WHITE) "Вы выиграли — $kind (+$score)" else "Соперник выиграл — $kind (+$score)"
    }

    fun describe(player: Int, m: Move): String {
        val who = if (player == WHITE) "Вы" else "Бот"
        val from = ownNumber(player, m.from)
        return if (m.isBearOff) "$who: $from → выброшена (${m.die})"
        else "$who: $from → ${ownNumber(player, m.to)} (${m.die})"
    }

    fun hint(): List<Move> {
        if (position.turn != WHITE || phase != Phase.MOVING) return emptyList()
        val usable = legalOptions.filter { it.isNotEmpty() }
        if (usable.isEmpty()) return emptyList()
        return Bot(BotLevel.HARD, random).chooseTurn(position, WHITE, usable)
    }
}
