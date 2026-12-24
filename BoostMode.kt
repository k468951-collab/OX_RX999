package com.example.gamehub.domain

import androidx.compose.ui.graphics.Color
import com.example.gamehub.ui.theme.EcoGreen
import com.example.gamehub.ui.theme.Energy
import com.example.gamehub.ui.theme.NeonCyan
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * radar: qualitative design profile for [Battery, Control, Comfort, Stability].
 * These are presentation values, not measurements.
 */
enum class BoostMode(val label: String, val accent: Color, val radar: List<Int>, val summary: String) {
    POWER_SAVING(
        "Power Saving", EcoGreen, listOf(90, 60, 70, 80),
        "Priority-only Do Not Disturb, rotation and brightness locked, soft green tint in the overlay."
    ),
    BALANCED(
        "Balanced", NeonCyan, listOf(70, 75, 75, 80),
        "Full Do Not Disturb, rotation and brightness locked, no tint."
    ),
    PERFORMANCE(
        "Performance", Energy, listOf(45, 95, 60, 70),
        "Full Do Not Disturb, rotation and brightness locked, soft warm tint in the overlay."
    );

    companion object {
        fun fromName(name: String?): BoostMode = entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

/** Shared mode state so the overlay and the app always agree. */
object BoostState {
    val mode = MutableStateFlow(BoostMode.BALANCED)
}
