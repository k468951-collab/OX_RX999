package com.example.gamehub.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.gamehub.domain.Permissions
import com.example.gamehub.ui.theme.BgNavy
import com.example.gamehub.ui.theme.NeonCyan

private data class Step(
    val title: String,
    val why: String,
    val granted: Boolean,
    val action: () -> Unit
)

@Composable
fun OnboardingScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    val steps = remember(tick) {
        listOf(
            Step(
                "Display over other apps",
                "Lets the floating dashboard appear while you play. Used only for the overlay you turn on.",
                Permissions.canOverlay(ctx)
            ) { ctx.startActivity(Permissions.overlayIntent(ctx)) },
            Step(
                "Modify system settings",
                "Lets GameHub lock screen rotation and brightness mode when a Game Mode is applied.",
                Permissions.canWriteSettings(ctx)
            ) { ctx.startActivity(Permissions.writeSettingsIntent(ctx)) },
            Step(
                "Do Not Disturb access",
                "Silences notifications during a game. You can revert this from Restore.",
                Permissions.dndAccess(ctx)
            ) { ctx.startActivity(Permissions.dndIntent()) },
            Step(
                "Notifications",
                "Shows the ongoing notification that keeps the floating dashboard running.",
                Permissions.notifications(ctx)
            ) {
                if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            Step(
                "Battery: Unrestricted",
                "Stops Android from pausing the overlay in the background during long sessions.",
                Permissions.batteryUnrestricted(ctx)
            ) { ctx.startActivity(Permissions.batteryIntent()) }
        )
    }

    LazyColumn(
        Modifier.fillMaxSize().background(BgNavy).statusBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Back", color = NeonCyan) }
            }
            Text("Setup", color = Color.White, fontWeight = FontWeight.Black, fontSize = 28.sp)
            Text(
                "Each permission is optional. GameHub only uses what you grant, and every one can be revoked in system settings.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp
            )
        }

        items(steps) { step ->
            Card(
                colors = CardDefaults.cardColors(containerColor = com.example.gamehub.ui.theme.GlassCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermissionRow(step.title, step.granted, step.action)
                    Text(step.why, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = com.example.gamehub.ui.theme.GlassCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Brand setup: ${Build.MANUFACTURER}",
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(brandTip(Build.MANUFACTURER), color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Text(
                        "Menu names vary by software version. Look for the same options under the closest equivalent.",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 11.sp
                    )
                    OutlinedButton(onClick = { ctx.startActivity(Permissions.appDetailsIntent(ctx)) }) {
                        Text("Open GameHub app settings")
                    }
                }
            }
        }
    }
}

private fun brandTip(maker: String): String {
    val m = maker.lowercase()
    return when {
        listOf("xiaomi", "redmi", "poco").any { m.contains(it) } ->
            "HyperOS / MIUI: Settings > Apps > Manage apps > GameHub. Turn on Autostart, set Battery saver to No restrictions, and allow Display pop-up windows."
        listOf("oppo", "realme", "oneplus").any { m.contains(it) } ->
            "ColorOS / realme UI: Settings > Apps > GameHub. Allow background activity and Auto-launch, and set battery usage to unrestricted."
        m.contains("vivo") ->
            "Funtouch / OriginOS: i Manager > App manager > Autostart. Allow high background power consumption for GameHub."
        listOf("infinix", "tecno").any { m.contains(it) } ->
            "XOS / HiOS: Settings > Battery > App battery usage > GameHub > Unrestricted. Also enable Autostart in Phone Manager if present."
        m.contains("samsung") ->
            "One UI: Settings > Apps > GameHub > Battery > Unrestricted. Under Device care > Battery, make sure GameHub is not in sleeping apps."
        else ->
            "Stock Android: Settings > Apps > GameHub > Battery > Unrestricted."
    }
}
