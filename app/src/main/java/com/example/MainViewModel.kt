package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CarSpec
import com.example.data.CompletionResult
import com.example.data.ControlMode
import com.example.data.GameRepository
import com.example.data.GameSnapshotState
import com.example.data.SpeedUnit
import com.example.data.TransmissionMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    HOME, LEVELS, GARAGE, SETTINGS
}

class MainViewModel(
    private val repository: GameRepository
) : ViewModel() {

    val gameState: StateFlow<GameSnapshotState> = repository.gameState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GameSnapshotState()
        )

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _activeLevel = MutableStateFlow<Int?>(null)
    val activeLevel: StateFlow<Int?> = _activeLevel.asStateFlow()

    private val _lastCompletion = MutableStateFlow<CompletionResult?>(null)
    val lastCompletion: StateFlow<CompletionResult?> = _lastCompletion.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun startLevel(level: Int) {
        _lastCompletion.value = null
        _activeLevel.value = level.coerceIn(1, 100)
    }

    fun exitDriveScreen(returnToLevels: Boolean = false) {
        _activeLevel.value = null
        _lastCompletion.value = null
        if (returnToLevels) {
            _activeTab.value = AppTab.LEVELS
        }
    }

    fun onLevelCompleted(
        level: Int,
        elapsedSeconds: Float,
        starsEarned: Int,
        score: Int,
        nearMissCount: Int,
        topSpeedKmh: Int
    ) {
        viewModelScope.launch {
            val result = repository.recordLevelCompletion(
                level = level,
                elapsedSeconds = elapsedSeconds,
                starsEarned = starsEarned,
                score = score,
                nearMissBonusCoins = nearMissCount * 12,
                topSpeedKmh = topSpeedKmh
            )
            _lastCompletion.value = result
        }
    }

    fun onLevelFailedTopSpeed(topSpeedKmh: Int) {
        viewModelScope.launch {
            repository.recordBestSpeed(topSpeedKmh)
        }
    }

    fun buyCar(car: CarSpec, onInsufficientCoins: () -> Unit = {}) {
        viewModelScope.launch {
            val bought = repository.buyAndEquipCar(car)
            if (!bought) onInsufficientCoins()
        }
    }

    fun selectCar(carId: String) {
        viewModelScope.launch { repository.selectCar(carId) }
    }

    fun selectPaint(paintId: String) {
        viewModelScope.launch { repository.selectPaint(paintId) }
    }

    fun setControlMode(mode: ControlMode) {
        viewModelScope.launch { repository.updateControlMode(mode) }
    }

    fun setTransmissionMode(mode: TransmissionMode) {
        viewModelScope.launch { repository.updateTransmissionMode(mode) }
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        viewModelScope.launch { repository.updateSpeedUnit(unit) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateHapticsEnabled(enabled) }
    }

    fun resetProgress() {
        viewModelScope.launch { repository.resetAllProgress() }
    }

    class Factory(private val repository: GameRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
