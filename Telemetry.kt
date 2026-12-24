package com.example.gamehub.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class Telemetry(
    val ramPercent: Int = 0,
    val batteryPercent: Int = 0,
    val charging: Boolean = false,
    val batteryTempC: Float? = null,
    val latencyMs: Long? = null
)

/** Real device readings only. Nothing here is simulated. */
class TelemetryRepository(private val context: Context) {

    private val activityManager =
        context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    fun snapshot(): Telemetry {
        val mem = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }
        val ram = if (mem.totalMem > 0) (((mem.totalMem - mem.availMem) * 100) / mem.totalMem).toInt() else 0

        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

        return Telemetry(
            ramPercent = ram,
            batteryPercent = if (level >= 0 && scale > 0) level * 100 / scale else 0,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            batteryTempC = if (tenths == Int.MIN_VALUE) null else tenths / 10f
        )
    }

    /** TCP connect time to a public host. This is network latency, not a game-server ping. */
    suspend fun latencyMs(host: String = "1.1.1.1", port: Int = 443): Long? =
        withContext(Dispatchers.IO) {
            try {
                val start = System.nanoTime()
                Socket().use { it.connect(InetSocketAddress(host, port), 2000) }
                (System.nanoTime() - start) / 1_000_000
            } catch (e: Exception) {
                null
            }
        }
}
