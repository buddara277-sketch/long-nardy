package ru.cosmosconnect.longnardy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.cosmosconnect.longnardy.engine.BLACK
import ru.cosmosconnect.longnardy.engine.Bot
import ru.cosmosconnect.longnardy.engine.BotLevel
import ru.cosmosconnect.longnardy.engine.Dice
import ru.cosmosconnect.longnardy.engine.Game
import ru.cosmosconnect.longnardy.engine.Move
import ru.cosmosconnect.longnardy.engine.Phase
import ru.cosmosconnect.longnardy.engine.Position
import ru.cosmosconnect.longnardy.engine.Rules
import ru.cosmosconnect.longnardy.engine.WHITE
import kotlin.random.Random

data class UiState(
    val board: IntArray = IntArray(24).also { it[0] = 15; it[12] = -15 },
    val offWhite: Int = 0,
    val offBlack: Int = 0,
    val level: BotLevel = BotLevel.MEDIUM,
    val phase: Phase = Phase.IDLE,
    val diceA: Int? = null,
    val diceB: Int? = null,
    val rolling: Boolean = false,
    val usedMask: List<Boolean> = listOf(false, false),
    val remaining: List<Int> = emptyList(),
    val message: String = "",
    val selected: Int? = null,
    val movable: Set<Int> = emptySet(),
    val targets: Map<Int, Int> = emptyMap(),
    val bearOffDie: Int? = null,
    val lastMove: Pair<Int, Int>? = null,
    val hint: Pair<Int, Int>? = null,
    val mustPass: Boolean = false,
    val canUndo: Boolean = false,
    val winner: Int? = null,
    val score: Int = 0,
    val matchWhite: Int = 0,
    val matchBlack: Int = 0,
    val history: List<String> = emptyList(),
    val showNumbers: Boolean = true,
    val botBusy: Boolean = false,
    val pipWhite: Int = 360,
    val pipBlack: Int = 360
)

class GameViewModel : ViewModel() {

    private val game = Game(BotLevel.MEDIUM, Random(System.nanoTime()))
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var selected: Int? = null
    private var lastMove: Pair<Int, Int>? = null
    private var hint: Pair<Int, Int>? = null
    private var showNumbers = true
    private var busy = false

    init {
        sync()
        viewModelScope.launch {
            delay(550)
            roll()
        }
    }

    fun setLevel(level: BotLevel) { game.level = level; sync() }

    fun newGame(keepMatch: Boolean = true) {
        if (busy) return
        game.newGame(keepMatch)
        selected = null; lastMove = null; hint = null
        sync()
    }

    fun toggleNumbers() { showNumbers = !showNumbers; sync() }

    fun roll() {
        if (busy || game.phase != Phase.IDLE || game.position.turn != WHITE) return
        viewModelScope.launch {
            busy = true
            val d = game.roll()
            selected = null; hint = null; lastMove = null
            sync(rolling = true, diceOverride = d)
            delay(430)
            busy = false
            sync()
            maybeAutoPass()
        }
    }

    fun tapPoint(index: Int) {
        if (busy || game.phase != Phase.MOVING || game.position.turn != WHITE) return
        val sel = selected
        if (sel != null) {
            val dest = game.destinationsFrom(sel).firstOrNull { it.to == index }
            if (dest != null) { doMove(dest); return }
        }
        selected = if (index in game.movableSources() && selected != index) index else null
        hint = null
        sync()
    }

    fun tapTray(player: Int) {
        if (busy || player != WHITE || game.phase != Phase.MOVING) return
        val s = selected ?: return
        val m = game.destinationsFrom(s).firstOrNull { it.isBearOff } ?: return
        doMove(m)
    }

    private fun doMove(m: Move) {
        if (!game.playMove(m)) return
        lastMove = m.from to m.to
        hint = null; selected = null
        sync()
        when {
            game.phase == Phase.FINISHED -> Unit
            game.position.turn == BLACK -> runBot()
            else -> maybeAutoPass()
        }
    }

    fun pass() {
        if (busy || !game.mustPass) return
        game.passTurn()
        selected = null
        sync()
        if (game.position.turn == BLACK) runBot()
    }

    private fun maybeAutoPass() {
        if (!game.mustPass || game.position.turn != WHITE) return
        viewModelScope.launch {
            delay(1100)
            if (!busy && game.mustPass && game.position.turn == WHITE) {
                game.passTurn(); sync()
                if (game.position.turn == BLACK) runBot()
            }
        }
    }

    fun undo() {
        if (busy) return
        if (game.undoTurn()) { selected = null; lastMove = null; hint = null; sync() }
    }

    fun showHint() {
        if (busy || game.phase != Phase.MOVING || game.position.turn != WHITE) return
        viewModelScope.launch {
            val seq = withContext(Dispatchers.Default) { game.hint() }
            val m = seq.firstOrNull() ?: return@launch
            hint = m.from to m.to
            selected = m.from
            sync()
        }
    }

    private fun runBot() {
        if (busy) return
        viewModelScope.launch {
            busy = true
            sync()
            delay(300)
            val before = game.position.copyDeep()
            val result = withContext(Dispatchers.Default) { game.botTurn() }
            val dice = result.first
            val moves = result.second
            val finished = game.phase == Phase.FINISHED
            val finalPos = game.position.copyDeep()

            sync(diceOverride = dice, rolling = true, boardOverride = before)
            delay(430)

            var visual = before
            for (m in moves) {
                visual = Rules.apply(visual, BLACK, m)
                lastMove = m.from to m.to
                sync(boardOverride = visual, diceOverride = dice)
                delay(Bot.thinkDelay(game.level) / 2)
            }
            busy = false
            if (finished) {
                sync(boardOverride = finalPos, diceOverride = dice)
            } else {
                sync()
                delay(350)
                if (!busy && game.phase == Phase.IDLE && game.position.turn == WHITE) roll()
            }
        }
    }

    private fun sync(
        rolling: Boolean = false,
        diceOverride: Dice? = null,
        boardOverride: Position? = null
    ) {
        val pos = boardOverride ?: game.position
        val d = diceOverride ?: game.dice
        val sel = selected
        val dests = if (sel != null) game.destinationsFrom(sel) else emptyList()
        val total = if (d != null) d.toList().size else 0
        val usedCount = (total - game.remainingDice.size).coerceAtLeast(0)
        val mask = when {
            d == null -> listOf(false, false)
            d.isDouble -> listOf(usedCount >= 2, usedCount >= 4)
            else -> {
                val played = game.playedMoves.map { it.die }
                listOf(d.a in played, d.b in played)
            }
        }

        _state.value = UiState(
            board = pos.board.copyOf(),
            offWhite = pos.off[WHITE],
            offBlack = pos.off[BLACK],
            level = game.level,
            phase = game.phase,
            diceA = d?.a,
            diceB = d?.b,
            rolling = rolling,
            usedMask = mask,
            remaining = game.remainingDice.toList(),
            message = game.message,
            selected = sel,
            movable = if (game.position.turn == WHITE && game.phase == Phase.MOVING && !busy) game.movableSources() else emptySet(),
            targets = dests.filter { !it.isBearOff }.associate { it.to to it.die },
            bearOffDie = dests.firstOrNull { it.isBearOff }?.die,
            lastMove = lastMove,
            hint = hint,
            mustPass = game.mustPass && !busy,
            canUndo = game.canUndo && !busy,
            winner = game.winner,
            score = game.score,
            matchWhite = game.matchScore[WHITE],
            matchBlack = game.matchScore[BLACK],
            history = game.history.takeLast(40).reversed(),
            showNumbers = showNumbers,
            botBusy = busy,
            pipWhite = Rules.pipCount(pos, WHITE),
            pipBlack = Rules.pipCount(pos, BLACK)
        )
    }
}