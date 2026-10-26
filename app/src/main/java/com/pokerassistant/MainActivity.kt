package com.pokerassistant

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pokerassistant.data.GameStore
import com.pokerassistant.ui.GameViewModel
import com.pokerassistant.ui.PokerApp
import com.pokerassistant.ui.theme.PokerTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels {
        viewModelFactory { initializer { GameViewModel(GameStore(File(filesDir, "game.json"))) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) // the phone lies on the table for the whole game
        // Light style = dark icons, always: the gradient is pastel even when the system is in dark mode. Transparent scrim too.
        enableEdgeToEdge(SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT), SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        setContent { PokerTheme { PokerApp(viewModel) } }
    }
}
