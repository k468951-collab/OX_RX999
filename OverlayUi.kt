package com.example.gamehub.overlay

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gamehub.data.Telemetry
import com.example.gamehub.domain.BoostMode
import com.example.gamehub.domain.BoostState
import com.example.gamehub.ui.theme.GlassCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

@Composable
fun OverlayRoot(
    expandedState: MutableState<Boolean>,
    telemetry: StateFlow<Telemetry>,
    sessionStartMs: Long,
    onDrag: (Float, Float) -> Unit,
    onMode: (BoostMode) -> Unit,
    onClose: () -> Unit
) {
    val tel by telemetry.collectAsState()
    val mode by BoostState.mode.collectAsState()
    val expanded = expandedState.value

    Box(
        Modifier.pointerInput(Unit) {
            detectDragGestures { change, drag ->
                change.consume()
                onDrag(drag.x, drag.y)
            }
        }
    ) {
        if (expanded) {
            OverlayPanel(
                tel = tel,
                mode = mode,
                sessionStartMs = sessionStartMs,
                onMode = onMode,
                onCollapse = { expandedState.value = false },
                onClose = onClose
            )
        } else {
            OverlayHandle(mode.accent) { expandedState.value = true }
        }
    }
}

@Composable
private fun OverlayHandle(accent: Color, onTap: () -> Unit) {
    Column(
        Modifier
            .size(width = 26.dp, height = 84.dp)
            .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
            .background(GlassCard.copy(alpha = 0.6f))
            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
            .clickable(onClick = onTap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        repeat(3) {
            Box(Modifier.padding(vertical = 3.dp).size(4.dp).background(accent, CircleShape))
        }
    }
}

@Composable
private fun OverlayPanel(
    tel: Telemetry,
    mode: BoostMode,
    sessionStartMs: Long,
    onMode: (BoostMode) -> Unit,
    onCollapse: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        Modifier
            .width(220.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(GlassCard.copy(alpha = 0.92f))
            .border(1.dp, mode.accent.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("BOOST", color = mode.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Hide", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.clickable(onClick = onCollapse))
                Text("Close", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.clickable(onClick = onClose))
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Gauge(value = tel.ramPercent, label = "RAM", accent = mode.accent)
            Gauge(value = tel.batteryPercent, label = "BATTERY", accent = mode.accent)
        }

        val temp = tel.batteryTempC?.let { "%.1f°C".format(it) } ?: "--"
        val latency = tel.latencyMs?.let { "$it ms" } ?: "-- ms"
        Text("Temp $temp   •   Latency $latency", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)

        SessionTimer(sessionStartMs)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BoostMode.entries.forEach { m ->
                val selected = m == mode
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) m.accent else Color.White.copy(alpha = 0.06f))
                        .clickable { onMode(m) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        when (m) {
                            BoostMode.POWER_SAVING -> "Saver"
                            BoostMode.BALANCED -> "Balanced"
                            BoostMode.PERFORMANCE -> "Perf"
                        },
                        color = if (selected) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun Gauge(value: Int, label: String, accent: Color) {
    val animated by animateFloatAsState(
        targetValue = value.coerceIn(0, 100) / 100f,
        animationSpec = tween(600),
        label = "gauge"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(64.dp)) {
                val stroke = 6.dp.toPx()
                drawArc(
                    color = Color.White.copy(alpha = 0.1f),
                    startAngle = 135f, sweepAngle = 270f, useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = 135f, sweepAngle = 270f * animated, useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Text("$value%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp)
    }
}

@Composable
private fun SessionTimer(startMs: Long) {
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(startMs) {
        while (true) {
            elapsed = (SystemClock.elapsedRealtime() - startMs) / 1000
            delay(1000)
        }
    }
    val m = elapsed / 60
    val s = elapsed % 60
    Text(
        "Session  %02d:%02d".format(m, s),
        color = Color.White.copy(alpha = 0.8f),
        fontSize = 11.sp
    )
}
