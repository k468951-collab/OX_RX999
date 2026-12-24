package com.example.gamehub.data

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

data class GameItem(val pkg: String, val label: String, val manual: Boolean)

object GameDetector {
    private val KNOWN_GAMES = setOf("com.dts.freefireth", "com.dts.freefiremax")

    @Suppress("DEPRECATION")
    private fun installed(pm: PackageManager): List<ApplicationInfo> =
        if (Build.VERSION.SDK_INT >= 33) pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        else pm.getInstalledApplications(0)

    fun detect(pm: PackageManager, manual: Set<String>, removed: Set<String>): List<GameItem> =
        installed(pm).asSequence()
            .filter { app ->
                app.packageName !in removed &&
                    (app.category == ApplicationInfo.CATEGORY_GAME ||
                        app.packageName in KNOWN_GAMES ||
                        app.packageName in manual)
            }
            .map { GameItem(it.packageName, pm.getApplicationLabel(it).toString(), it.packageName in manual) }
            .sortedBy { it.label.lowercase() }
            .toList()

    /** Every launchable app, used by the "Add game" picker. */
    fun launchable(pm: PackageManager): List<GameItem> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { GameItem(it.activityInfo.packageName, it.loadLabel(pm).toString(), false) }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    fun launchIntent(pm: PackageManager, pkg: String): Intent? = pm.getLaunchIntentForPackage(pkg)
}
