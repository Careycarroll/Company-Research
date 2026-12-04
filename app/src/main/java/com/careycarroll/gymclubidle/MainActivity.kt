package com.careycarroll.gymclubidle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.careycarroll.gymclubidle.ui.GameViewModel
import com.careycarroll.gymclubidle.ui.GymClubScreen

private val GymClubColorScheme = darkColorScheme(
    primary = Color(0xFF4FC3F7),
    secondary = Color(0xFFFFB74D),
    tertiary = Color(0xFF81C784),
    background = Color(0xFF101418),
    surface = Color(0xFF181E24),
    surfaceVariant = Color(0xFF232B34)
)

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = GymClubColorScheme) {
                GymClubScreen(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.saveNow()
    }
}
