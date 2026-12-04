package ru.cosmosconnect.longnardy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.cosmosconnect.longnardy.GameViewModel
import ru.cosmosconnect.longnardy.engine.BotLevel
import ru.cosmosconnect.longnardy.engine.Phase
import ru.cosmosconnect.longnardy.engine.WHITE

@Composable
fun GameScreen(vm: GameViewModel) {
    val s by vm.state.collectAsState()
    var showMenu by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showLevels by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF3B2415), WoodDark, Color(0xFF1C1109)))
        )
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Длинные нарды", style = MaterialTheme.typography.titleLarge,
                    color = Brass, modifier = Modifier.weight(1f)
                )
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF4A2E17)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Счёт", color = IvoryShade, fontSize = 11.sp)
                        Spacer(Modifier.width(6.dp))
                        Text("${s.matchWhite} : ${s.matchBlack}", color = Ivory, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
                IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.Menu, "Меню", tint = Brass) }
            }

            Spacer(Modifier.height(6.dp))
            PlayerStrip("Бот · ${s.level.title}", false, s.offBlack, s.pipBlack, s.botBusy)
            Spacer(Modifier.height(6.dp))

            BoardCanvas(
                board = s.board, offWhite = s.offWhite, offBlack = s.offBlack,
                selected = s.selected, movable = s.movable, targets = s.targets,
                bearOffTarget = s.bearOffDie, lastMove = s.lastMove, hintMove = s.hint,
                showNumbers = s.showNumbers,
                modifier = Modifier.fillMaxWidth().aspectRatio(1.32f),
                onTapPoint = vm::tapPoint, onTapTray = vm::tapTray
            )

            Spacer(Modifier.height(6.dp))
            PlayerStrip("Вы · белые", true, s.offWhite, s.pipWhite, !s.botBusy && s.phase != Phase.FINISHED)
            Spacer(Modifier.height(8.dp))

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF33200F)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DicePair(s.diceA, s.diceB, s.rolling, s.usedMask, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.message, color = Ivory, fontSize = 14.sp)
                    if (s.remaining.isNotEmpty()) {
                        Text("осталось: " + s.remaining.joinToString(" · "), color = Brass, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            val finished = s.winner != null
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { if (s.mustPass) vm.pass() else if (finished) vm.newGame() else vm.roll() },
                    enabled = s.mustPass || (s.phase == Phase.IDLE && !s.botBusy && !finished) || finished,
                    modifier = Modifier.weight(1.4f),
                    colors = ButtonDefaults.buttonColors(containerColor = Brass, contentColor = WoodDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(if (finished) Icons.Default.Refresh else Icons.Default.Casino, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when { finished -> "Новая партия"; s.mustPass -> "Пропустить"; else -> "Бросить зары" },
                        fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                }
                OutlinedButton(
                    onClick = vm::undo, enabled = s.canUndo,
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Undo, null, Modifier.size(16.dp), tint = Ivory)
                    Spacer(Modifier.width(4.dp))
                    Text("Отмена", color = Ivory, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = vm::showHint, enabled = s.phase == Phase.MOVING && !s.botBusy,
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Lightbulb, null, Modifier.size(16.dp), tint = Brass)
                    Spacer(Modifier.width(4.dp))
                    Text("Совет", color = Ivory, fontSize = 12.sp)
                }
            }

            TextButton(onClick = { showHistory = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("История ходов", color = IvoryShade, fontSize = 12.sp)
            }
        }

        if (finished) {
            val won = s.winner == WHITE
            AlertDialog(
                onDismissRequest = {},
                confirmButton = {
                    Button(
                        onClick = { vm.newGame() },
                        colors = ButtonDefaults.buttonColors(containerColor = Brass, contentColor = WoodDark)
                    ) { Text("Ещё партию") }
                },
                dismissButton = {
                    TextButton(onClick = { vm.newGame(keepMatch = false) }) { Text("Сбросить счёт", color = IvoryShade) }
                },
                title = { Text(if (won) "Победа!" else "Поражение", color = if (won) Highlight else Danger) },
                text = {
                    Column {
                        Text(if (s.score == 2) "МАРС — 2 очка" else "Оин — 1 очко", color = Ivory)
                        Spacer(Modifier.height(6.dp))
                        Text("Счёт матча: вы ${s.matchWhite} : ${s.matchBlack} бот", color = IvoryShade, fontSize = 13.sp)
                    }
                },
                containerColor = Color(0xFF3B2415)
            )
        }
    }

    if (showMenu) {
        AlertDialog(
            onDismissRequest = { showMenu = false },
            confirmButton = { TextButton(onClick = { showMenu = false }) { Text("Закрыть") } },
            title = { Text("Меню", color = Brass) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showMenu = false; showLevels = true }) { Text("Уровень соперника", color = Ivory) }
                    TextButton(onClick = { showMenu = false; showRules = true }) { Text("Правила длинных нард", color = Ivory) }
                    TextButton(onClick = vm::toggleNumbers) {
                        Text(if (s.showNumbers) "Скрыть номера пунктов" else "Показать номера пунктов", color = Ivory)
                    }
                    TextButton(onClick = { showMenu = false; vm.newGame() }) { Text("Новая партия", color = Ivory) }
                    TextButton(onClick = { showMenu = false; vm.newGame(keepMatch = false) }) { Text("Новый матч (сброс счёта)", color = Ivory) }
                }
            },
            containerColor = Color(0xFF3B2415)
        )
    }

    if (showLevels) {
        AlertDialog(
            onDismissRequest = { showLevels = false },
            confirmButton = { TextButton(onClick = { showLevels = false }) { Text("Отмена") } },
            title = { Text("Уровень соперника", color = Brass) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BotLevel.values().forEachIndexed { i, lvl ->
                        val active = lvl == s.level
                        TextButton(onClick = { vm.setLevel(lvl); showLevels = false }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(
                                    "${i + 1}. ${lvl.title}",
                                    color = if (active) Highlight else Ivory,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(lvl.subtitle, color = IvoryShade, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            containerColor = Color(0xFF3B2415)
        )
    }

    if (showRules) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            confirmButton = { TextButton(onClick = { showRules = false }) { Text("Понятно") } },
            title = { Text("Длинные нарды — правила", color = Brass) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Все 15 шашек стоят на «голове». Вы играете белыми и всегда начинаете.",
                        "Оба игрока движутся в одну сторону — против часовой стрелки, к своему дому.",
                        "С головы за ход снимается одна шашка. Исключение — первый ход партии при дубле 6-6, 4-4 или 3-3: тогда две.",
                        "Ставить шашку на пункт, занятый хотя бы одной шашкой соперника, нельзя — боя нет.",
                        "Дубль играется четыре раза. Нужно сыграть максимум костей; если играется только одна — обязательно большая.",
                        "Нельзя строить блок из 6 пунктов подряд, если впереди него нет ни одной шашки соперника.",
                        "Выбрасывать можно, только когда все 15 шашек в доме. Тапните шашку, затем лоток справа.",
                        "Оин — 1 очко, марс — 2 очка."
                    ).forEach { Text("• $it", color = Ivory, fontSize = 13.sp) }
                }
            },
            containerColor = Color(0xFF3B2415)
        )
    }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Закрыть") } },
            title = { Text("История ходов", color = Brass) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (s.history.isEmpty()) Text("Ходов ещё не было", color = IvoryShade)
                    s.history.forEach { Text(it, fontSize = 13.sp, color = IvoryShade) }
                }
            },
            containerColor = Color(0xFF3B2415), textContentColor = Ivory
        )
    }
}

@Composable
private fun PlayerStrip(name: String, white: Boolean, off: Int, pip: Int, active: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(if (active) Color(0xFF4A2E17) else Color(0xFF33200F))
            .border(if (active) 1.dp else 0.dp, if (active) Brass else Color.Transparent, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(16.dp).clip(CircleShape)
                .background(if (white) Ivory else Ebony)
                .border(1.dp, if (white) IvoryShade else EbonyLight, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(name, color = Ivory, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text("выброшено $off/15", color = IvoryShade, fontSize = 12.sp)
        Spacer(Modifier.width(8.dp))
        Text("путь $pip", color = BrassDim, fontSize = 11.sp)
    }
}