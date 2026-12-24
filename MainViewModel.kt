package com.example.gamehub.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gamehub.data.GameDetector
import com.example.gamehub.data.GameHubPrefs
import com.example.gamehub.data.GameItem
import com.example.gamehub.data.Telemetry
import com.example.gamehub.data.TelemetryRepository
import com.example.gamehub.domain.BoostMode
import com.example.gamehub.domain.BoostState
import com.example.gamehub.domain.GameModeController
import com.example.gamehub.domain.Permissions
import com.example.gamehub.overlay.OverlayService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = GameHubPrefs(app)
    private val telemetryRepo = TelemetryRepository(app)
    private val pm = app.packageManager

    val mode: StateFlow<BoostMode> =
        prefs.mode.stateIn(viewModelScope, SharingStarted.Eagerly, BoostMode.BALANCED)

    private val _games = MutableStateFlow<List<GameItem>>(emptyList())
    val games: StateFlow<List<GameItem>> = _games.asStateFlow()

    private val _telemetry = MutableStateFlow(Telemetry())
    val telemetry: StateFlow<Telemetry> = _telemetry.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    init {
        viewModelScope.launch { mode.collect { BoostState.mode.value = it } }
        viewModelScope.launch {
            prefs.manualGames.combine(prefs.removedGames) { manual, removed -> manual to removed }
                .collect { (manual, removed) ->
                    _games.value = withContext(Dispatchers.IO) { GameDetector.detect(pm, manual, removed) }
                }
        }
        viewModelScope.launch {
            while (isActive) {
                val snap = telemetryRepo.snapshot()
                _telemetry.value = snap.copy(latencyMs = telemetryRepo.latencyMs())
                delay(3000)
            }
        }
    }

    private val app get() = getApplication<Application>()

    fun setMode(m: BoostMode) {
        viewModelScope.launch {
            prefs.setMode(m)
            BoostState.mode.value = m
            applyMode(m)
        }
    }

    fun applyCurrentMode() {
        viewModelScope.launch { applyMode(mode.value) }
    }

    private suspend fun applyMode(m: BoostMode) {
        val notes = GameModeController.apply(app, prefs, m)
        _notice.value = notes.joinToString(" ").ifBlank { null }
    }

    fun restore() {
        viewModelScope.launch { _notice.value = GameModeController.restore(app, prefs) }
    }

    fun notesFlow(pkg: String) = prefs.note(pkg)

    fun setNote(pkg: String, text: String) {
        viewModelScope.launch { prefs.setNote(pkg, text) }
    }

    fun addGame(pkg: String) {
        viewModelScope.launch { prefs.addGame(pkg) }
    }

    fun removeGame(pkg: String) {
        viewModelScope.launch { prefs.removeGame(pkg) }
    }

    suspend fun launchableApps(): List<GameItem> =
        withContext(Dispatchers.IO) { GameDetector.launchable(pm) }

    fun launchIntent(pkg: String): Intent? = GameDetector.launchIntent(pm, pkg)

    fun startOverlay() {
        if (!Permissions.canOverlay(app)) {
            _notice.value = "Grant 'Display over other apps' in Display & Focus to use the floating dashboard."
            return
        }
        ContextCompat.startForegroundService(app, Intent(app, OverlayService::class.java))
    }

    fun stopOverlay() {
        app.stopService(Intent(app, OverlayService::class.java))
    }

    fun clearNotice() {
        _notice.value = null
    }
}
