package ru.cosmosconnect.longnardy.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.cosmosconnect.longnardy.GameViewModel

@Composable
fun GameScreen(vm: GameViewModel) {
    val s by vm.state.collectAsState()

    Box(Modifier.fillMaxSize()) {
        BoardCanvas(
            board = s.board,
            offWhite = s.offWhite,
            offBlack = s.offBlack,
            selected = s.selected,
            movable = s.movable,
            targets = s.targets,
            bearOffTarget = s.bearOffDie,
            lastMove = s.lastMove,
            hintMove = null,
            showNumbers = false,
            modifier = Modifier.fillMaxSize(),
            onTapPoint = vm::tapPoint,
            onTapTray = vm::tapTray
        )

        if (s.diceA != null && s.diceB != null) {
            DicePair(
                a = s.diceA,
                b = s.diceB,
                rolling = s.rolling,
                usedMask = s.usedMask,
                dieSize = 34.dp,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        IconButton(
            onClick = vm::undo,
            enabled = s.canUndo,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(42.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Undo,
                contentDescription = "Отменить ход",
                tint = Ivory
            )
        }
    }
}
