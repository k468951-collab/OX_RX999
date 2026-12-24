package com.example.gamehub.domain

import android.app.NotificationManager
import android.content.Context
import android.provider.Settings
import com.example.gamehub.data.GameHubPrefs
import com.example.gamehub.data.Snapshot

/** Applies only settings the user has granted this app permission to change. */
object GameModeController {

    suspend fun apply(context: Context, prefs: GameHubPrefs, mode: BoostMode): List<String> {
        val notes = mutableListOf<String>()
        val resolver = context.contentResolver
        val nm = context.getSystemService(NotificationManager::class.java)
        val canWrite = Settings.System.canWrite(context)
        val hasDnd = nm.isNotificationPolicyAccessGranted

        prefs.saveSnapshotIfAbsent(
            Snapshot(
                rotation = Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 1),
                brightnessMode = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0),
                dndFilter = nm.currentInterruptionFilter
            )
        )

        if (hasDnd) {
            nm.setInterruptionFilter(
                if (mode == BoostMode.POWER_SAVING) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_NONE
            )
        } else {
            notes += "Grant Do Not Disturb access to enable focus mode."
        }

        if (canWrite) {
            Settings.System.putInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 0)
            Settings.System.putInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
        } else {
            notes += "Grant 'Modify system settings' to lock rotation and brightness."
        }
        return notes
    }

    suspend fun restore(context: Context, prefs: GameHubPrefs): String {
        val snap = prefs.readSnapshot() ?: return "Nothing to restore yet. Apply a mode first."
        val resolver = context.contentResolver
        val nm = context.getSystemService(NotificationManager::class.java)

        if (Settings.System.canWrite(context)) {
            Settings.System.putInt(resolver, Settings.System.ACCELEROMETER_ROTATION, snap.rotation)
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, snap.brightnessMode)
        }
        if (nm.isNotificationPolicyAccessGranted) nm.setInterruptionFilter(snap.dndFilter)
        prefs.clearSnapshot()
        return "Original settings restored."
    }
}
