package com.example.gamehub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gamehub.data.GameItem
import com.example.gamehub.domain.BoostMode
import com.example.gamehub.ui.LobbyScreen
import com.example.gamehub.ui.MainViewModel
import com.example.gamehub.ui.OnboardingScreen
import com.example.gamehub.ui.PreGamePanel
import com.example.gamehub.ui.theme.BgNavy
import com.example.gamehub.ui.theme.GameHubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GameHubTheme { GameHubRoot() } }
    }
}

@Composable
private fun GameHubRoot() {
    val vm: MainViewModel = viewModel()
    val ctx = LocalContext.current
    var screen by rememberSaveable { mutableStateOf("lobby") }
    var selected by remember { mutableStateOf<GameItem?>(null) }

    Surface(Modifier.fillMaxSize(), color = BgNavy) {
        if (screen == "settings") {
            OnboardingScreen(onBack = { screen = "lobby" })
        } else {
            LobbyScreen(
                vm = vm,
                onSettings = { screen = "settings" },
                onOpenGame = { selected = it }
            )
        }
    }

    selected?.let { game ->
        PreGamePanel(
            game = game,
            vm = vm,
            onDismiss = { selected = null },
            onLaunch = {
                vm.applyCurrentMode()
                vm.startOverlay()
                vm.launchIntent(game.pkg)?.let { ctx.startActivity(it) }
                selected = null
            }
        )
    }
}
