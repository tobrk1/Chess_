package com.friendschess

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.friendschess.ui.ChessTheme
import com.friendschess.ui.GameScreen
import com.friendschess.ui.SetupScreen

class MainActivity : ComponentActivity() {
    private val model: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            ChessTheme {
                if (model.showGame) GameScreen(model) else SetupScreen(model)
            }
        }
    }

    /** Leaving the app pauses the game, so a phone call does not cost anyone their time. */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) model.pause()
    }
}
