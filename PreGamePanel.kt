package com.example.gamehub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.gamehub.data.GameItem
import com.example.gamehub.domain.BoostMode
import com.example.gamehub.domain.Permissions
import com.example.gamehub.ui.theme.BgNavy
import kotlinx.coroutines.delay

@Composable
fun PreGamePanel(game: GameItem, vm: MainViewModel, onDismiss: () -> Unit, onLaunch: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Game Mode", "Display & Focus", "Network", "Game Notes", "Restore")
    val mode by vm.mode.collectAsState()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Row(Modifier.fillMaxSize().background(BgNavy).statusBarsPadding()) {
            Column(
                Modifier.width(120.dp).fillMaxHeight().padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(game.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                tabs.forEachIndexed { i, title ->
                    val selected = i == tab
                    Text(
                        title,
                        color = if (selected) BgNavy else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) mode.accent else Color.White.copy(alpha = 0.05f))
                            .clickable { tab = i }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Close") }
            }

            Column(Modifier.weight(1f).fillMaxHeight().padding(16.dp)) {
                Column(Modifier.weight(1f)) {
                    when (tab) {
                        0 -> GameModeTab(vm, mode)
                        1 -> DisplayTab(vm)
                        2 -> NetworkTab(vm)
                        3 -> NotesTab(vm, game)
                        else -> RestoreTab(vm)
                    }
                }
                Button(
                    onClick = onLaunch,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = mode.accent, contentColor = BgNavy)
                ) { Text("LAUNCH ${game.label.uppercase()}", fontWeight = FontWeight.Black) }
            }
        }
    }
}

@Composable
private fun GameModeTab(vm: MainViewModel, current: BoostMode) {
    Text("Game Mode", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BoostMode.entries.forEach { m ->
            FilterChip(
                selected = m == current,
                onClick = { vm.setMode(m) },
                label = { Text(m.label, fontSize = 12.sp) }
            )
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(current.summary, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
    Spacer(Modifier.height(12.dp))
    RadarChart(current.radar, current.accent, Modifier.fillMaxWidth().height(220.dp))
    Text("Battery Life · Control · Visual Comfort · Stability", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
    Spacer(Modifier.height(4.dp))
    Text("These are design profiles, not measurements.", color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp)
}

@Composable
private fun DisplayTab(vm: MainViewModel) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val overlay = remember(tick) { Permissions.canOverlay(ctx) }
    val write = remember(tick) { Permissions.canWriteSettings(ctx) }
    val dnd = remember(tick) { Permissions.dndAccess(ctx) }

    Text("Display & Focus", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    Spacer(Modifier.height(12.dp))
    PermissionRow("Display over other apps", overlay) { ctx.startActivity(Permissions.overlayIntent(ctx)) }
    Spacer(Modifier.height(10.dp))
    PermissionRow("Modify system settings", write) { ctx.startActivity(Permissions.writeSettingsIntent(ctx)) }
    Spacer(Modifier.height(10.dp))
    PermissionRow("Do Not Disturb access", dnd) { ctx.startActivity(Permissions.dndIntent()) }
    Spacer(Modifier.height(20.dp))
    Button(onClick = { vm.startOverlay() }, modifier = Modifier.fillMaxWidth()) { Text("Start floating dashboard") }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(onClick = { vm.stopOverlay() }, modifier = Modifier.fillMaxWidth()) { Text("Stop floating dashboard") }
}

@Composable
private fun NetworkTab(vm: MainViewModel) {
    val tel by vm.telemetry.collectAsState()
    Text("Network", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    Spacer(Modifier.height(12.dp))
    Text(
        tel.latencyMs?.let { "$it ms" } ?: "Unavailable",
        color = Color.White,
        fontWeight = FontWeight.Black,
        fontSize = 32.sp
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "Measured as TCP connect time to a public endpoint. Android does not expose game-server ping, so this is general network latency, not your game ping.",
        color = Color.White.copy(alpha = 0.6f),
        fontSize = 12.sp
    )
}

@Composable
private fun NotesTab(vm: MainViewModel, game: GameItem) {
    val saved by vm.notesFlow(game.pkg).collectAsState(initial = "")
    var text by remember(game.pkg) { mutableStateOf("") }
    var loaded by remember(game.pkg) { mutableStateOf(false) }

    LaunchedEffect(saved) {
        if (!loaded) {
            text = saved
            loaded = true
        }
    }
    LaunchedEffect(text) {
        if (loaded) {
            delay(500)
            vm.setNote(game.pkg, text)
        }
    }

    Text("Game Notes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    Spacer(Modifier.height(4.dp))
    Text("Your own reference notes. The app never reads or changes game files.", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        modifier = Modifier.fillMaxWidth(),
        minLines = 6,
        label = { Text("Sensitivity, HUD layout, reminders") }
    )
}

@Composable
private fun RestoreTab(vm: MainViewModel) {
    Text("Restore", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    Spacer(Modifier.height(8.dp))
    Text(
        "Puts back the rotation, brightness mode and Do Not Disturb setting that were in place before GameHub changed them.",
        color = Color.White.copy(alpha = 0.7f),
        fontSize = 13.sp
    )
    Spacer(Modifier.height(16.dp))
    OutlinedButton(onClick = { vm.restore() }, modifier = Modifier.fillMaxWidth()) { Text("Restore original settings") }
}
