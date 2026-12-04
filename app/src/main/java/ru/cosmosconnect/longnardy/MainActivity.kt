package ru.cosmosconnect.longnardy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import ru.cosmosconnect.longnardy.ui.GameScreen
import ru.cosmosconnect.longnardy.ui.LongNardyTheme
import ru.cosmosconnect.longnardy.ui.WoodDark

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LongNardyTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = WoodDark) { GameScreen(vm) }
            }
        }
    }
}