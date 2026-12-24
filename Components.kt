package com.example.gamehub.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gamehub.ui.theme.EcoGreen
import com.example.gamehub.ui.theme.Energy
import com.example.gamehub.ui.theme.GlassCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(GlassCard)
            .then(if (accent != null) Modifier.border(1.dp, accent.copy(alpha = 0.5f), shape) else Modifier)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun StatChip(label: String, value: String) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp)
    }
}

@Composable
fun StatusBadge(granted: Boolean) {
    val color = if (granted) EcoGreen else Energy
    Text(
        if (granted) "Granted" else "Pending",
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun PermissionRow(title: String, granted: Boolean, onGrant: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        StatusBadge(granted)
        if (!granted) {
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onGrant) { Text("Grant", fontSize = 12.sp) }
        }
    }
}

/** Four-axis radar. Values are 0 to 100. Labels are shown as a legend below. */
@Composable
fun RadarChart(values: List<Int>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = center
        val r = min(size.width, size.height) / 2.6f
        val n = values.size

        fun point(i: Int, frac: Float): Offset {
            val angle = (-PI / 2 + i * 2 * PI / n).toFloat()
            return Offset(c.x + cos(angle) * r * frac, c.y + sin(angle) * r * frac)
        }

        for (ring in 1..4) {
            val path = Path()
            for (i in 0 until n) {
                val p = point(i, ring / 4f)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
            drawPath(path, Color.White.copy(alpha = 0.08f), style = Stroke(1.dp.toPx()))
        }
        for (i in 0 until n) {
            drawLine(Color.White.copy(alpha = 0.12f), c, point(i, 1f), strokeWidth = 1.dp.toPx())
        }

        val data = Path()
        values.forEachIndexed { i, v ->
            val p = point(i, v.coerceIn(0, 100) / 100f)
            if (i == 0) data.moveTo(p.x, p.y) else data.lineTo(p.x, p.y)
        }
        data.close()
        drawPath(data, color.copy(alpha = 0.25f))
        drawPath(data, color, style = Stroke(2.dp.toPx()))
    }
}
