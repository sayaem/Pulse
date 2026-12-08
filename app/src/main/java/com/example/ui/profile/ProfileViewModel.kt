package com.example.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PulseApplication
import com.example.data.ThemeMode
import com.example.data.UnitSystem
import com.example.data.UserPreferences
import com.example.service.WaterReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Ready(
        val preferences: UserPreferences,
        val initials: String,
        val dataClearedAck: Boolean = false,
    ) : ProfileUiState

    data class Error(val message: String) : ProfileUiState
}

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PulseApplication
    private val repository = app.repository
    private val prefsRepo = app.preferencesRepository
    private val clearedAckFlow = MutableStateFlow(false)

    val uiState: StateFlow<ProfileUiState> = combine(
        repository.userPreferencesFlow,
        clearedAckFlow,
    ) { prefs: UserPreferences, cleared: Boolean ->
        val initials = prefs.name
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "P" }

        ProfileUiState.Ready(
            preferences = prefs,
            initials = initials,
            dataClearedAck = cleared,
        ) as ProfileUiState
    }
        .catch { emit(ProfileUiState.Error(it.localizedMessage ?: "Unable to load profile")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ProfileUiState.Loading,
        )

    fun saveProfile(name: String, age: Int, heightCm: Int, weightKg: Float) {
        viewModelScope.launch {
            prefsRepo.updateProfile(name, age, heightCm, weightKg)
        }
    }

    fun adjustStepGoal(delta: Int) {
        val current = (uiState.value as? ProfileUiState.Ready)?.preferences ?: return
        viewModelScope.launch {
            prefsRepo.updateGoals(
                stepGoal = current.stepGoal + delta,
                waterGoalMl = current.waterGoalMl,
                sleepGoalMinutes = current.sleepGoalMinutes,
            )
        }
    }

    fun adjustWaterGoal(deltaMl: Int) {
        val current = (uiState.value as? ProfileUiState.Ready)?.preferences ?: return
        viewModelScope.launch {
            prefsRepo.updateGoals(
                stepGoal = current.stepGoal,
                waterGoalMl = current.waterGoalMl + deltaMl,
                sleepGoalMinutes = current.sleepGoalMinutes,
            )
        }
    }

    fun adjustSleepGoal(deltaMinutes: Int) {
        val current = (uiState.value as? ProfileUiState.Ready)?.preferences ?: return
        viewModelScope.launch {
            prefsRepo.updateGoals(
                stepGoal = current.stepGoal,
                waterGoalMl = current.waterGoalMl,
                sleepGoalMinutes = current.sleepGoalMinutes + deltaMinutes,
            )
        }
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch {
            prefsRepo.updateUnitSystem(unitSystem)
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.updateThemeMode(themeMode)
        }
    }

    fun updateNotifications(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.updateNotifications(enabled, hour, minute)
            WaterReminderScheduler.schedule(
                context = app,
                enabled = enabled,
                hour = hour,
                minute = minute,
            )
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllHealthData()
            clearedAckFlow.value = true
        }
    }

    fun consumeClearedAck() {
        clearedAckFlow.value = false
    }
}
