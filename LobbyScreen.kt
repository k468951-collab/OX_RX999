package com.example.gamehub.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.clip
import com.example.gamehub.data.GameItem
import com.example.gamehub.data.Telemetry
import com.example.gamehub.domain.BoostMode
import com.example.gamehub.ui.theme.BgNavy

@Composable
fun LobbyScreen(vm: MainViewModel, onSettings: () -> Unit, onOpenGame: (GameItem) -> Unit) {
    val games by vm.games.collectAsState()
    val mode by vm.mode.collectAsState()
    val tel by vm.telemetry.collectAsState()
    val notice by vm.notice.collectAsState()
    var esports by rememberSaveable { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(BgNavy)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            TelemetryBar(tel, mode, vm::setMode, onSettings)

            notice?.let {
                Text(
                    it,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp).clickable { vm.clearNotice() }
                )
            }

            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = esports,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    (fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 10 }) togetherWith
                        fadeOut(tween(200))
                },
                label = "lobby"
            ) { isEsports ->
                if (isEsports) {
                    EsportsList(games, mode.accent, onOpenGame)
                } else {
                    StandardCarousel(games, mode, tel, onOpenGame)
                }
            }
        }

        TextButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(20.dp)
        ) { Text("+ Add game", color = Color.White.copy(alpha = 0.7f)) }

        FloatingActionButton(
            onClick = { esports = !esports },
            containerColor = mode.accent,
            contentColor = BgNavy,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp)
        ) {
            Text(if (esports) "Standard" else "Esports", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }

    if (showAdd) AddGameDialog(vm) { showAdd = false }
}

@Composable
private fun TelemetryBar(tel: Telemetry, mode: BoostMode, onMode: (BoostMode) -> Unit, onSettings: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box {
            Text(
                "${mode.label} ▾",
                color = BgNavy,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(mode.accent)
                    .clickable { menu = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                BoostMode.entries.forEach { m ->
                    DropdownMenuItem(
                        text = { Text(m.label) },
                        onClick = { onMode(m); menu = false }
                    )
                }
            }
        }
        StatChip("TEMP", tel.batteryTempC?.let { "%.0f°C".format(it) } ?: "--")
        StatChip("RAM", "${tel.ramPercent}%")
        StatChip("LATENCY", tel.latencyMs?.let { "$it ms" } ?: "--")
        Text(
            "⚙",
            color = Color.White,
            fontSize = 20.sp,
            modifier = Modifier.clickable(onClick = onSettings).padding(4.dp)
        )
    }
}

@Composable
private fun StandardCarousel(games: List<GameItem>, mode: BoostMode, tel: Telemetry, onOpen: (GameItem) -> Unit) {
    if (games.isEmpty()) {
        EmptyState()
        return
    }
    Column(Modifier.fillMaxSize()) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(games, key = { it.pkg }) { game ->
                GameCard(game, mode.accent) { onOpen(game) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatChip("BATTERY", "${tel.batteryPercent}%")
            StatChip("RAM", "${tel.ramPercent}%")
            StatChip("LATENCY", tel.latencyMs?.let { "$it ms" } ?: "--")
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun GameCard(game: GameItem, accent: Color, onStart: () -> Unit) {
    GlassCard(Modifier.width(200.dp).height(260.dp), accent = accent) {
        Box(
            Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(accent.copy(alpha = 0.15f))
                .align(Alignment.CenterHorizontally),
            contentAlignment = Alignment.Center
        ) {
            Text(game.label.take(1).uppercase(), color = accent, fontSize = 36.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(14.dp))
        Text(game.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2)
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = BgNavy)
        ) { Text("START", fontWeight = FontWeight.Black) }
    }
}

@Composable
private fun EsportsList(games: List<GameItem>, accent: Color, onOpen: (GameItem) -> Unit) {
    if (games.isEmpty()) {
        EmptyState()
        return
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        items(games, key = { it.pkg }) { game ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF101829))
                    .clickable { onOpen(game) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(game.label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text("▶", color = accent, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("No games detected yet.", color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Tap “+ Add game” to include an app.", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
    }
}

@Composable
private fun AddGameDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    var apps by remember { mutableStateOf<List<GameItem>>(emptyList()) }
    LaunchedEffect(Unit) { apps = vm.launchableApps() }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { Text("Add a game") },
        text = {
            LazyColumn(Modifier.height(380.dp)) {
                items(apps, key = { it.pkg }) { app ->
                    Text(
                        app.label,
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.addGame(app.pkg); onDismiss() }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        }
    )
}
