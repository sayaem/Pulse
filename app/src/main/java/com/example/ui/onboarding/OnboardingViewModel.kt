package com.example.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PulseApplication
import com.example.service.StepCounterService
import com.example.service.WaterReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val name: String = "",
    val age: String = "28",
    val heightCm: String = "172",
    val weightKg: String = "70",
    val stepGoal: Int = 8000,
    val permissionsGranted: Boolean = false,
    val isSaving: Boolean = false,
)

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PulseApplication
    private val prefsRepo = app.preferencesRepository

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun updateName(value: String) = _uiState.update { it.copy(name = value) }
    fun updateAge(value: String) = _uiState.update { it.copy(age = value.filter { ch -> ch.isDigit() }.take(3)) }
    fun updateHeight(value: String) = _uiState.update { it.copy(heightCm = value.filter { ch -> ch.isDigit() }.take(3)) }
    fun updateWeight(value: String) = _uiState.update { it.copy(weightKg = value.filter { ch -> ch.isDigit() || ch == '.' }.take(5)) }
    fun updateStepGoal(goal: Int) = _uiState.update { it.copy(stepGoal = goal.coerceIn(1000, 50000)) }
    fun setPermissionsGranted(granted: Boolean) = _uiState.update { it.copy(permissionsGranted = granted) }

    fun completeOnboarding(onCompleted: () -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val ageVal = current.age.toIntOrNull() ?: 28
            val heightVal = current.heightCm.toIntOrNull() ?: 172
            val weightVal = current.weightKg.toFloatOrNull() ?: 70f
            prefsRepo.completeOnboarding(
                name = current.name.ifBlank { "Alex" },
                age = ageVal,
                heightCm = heightVal,
                weightKg = weightVal,
                stepGoal = current.stepGoal,
            )
            val prefs = prefsRepo.getPreferencesSnapshot()
            StepCounterService.startIfPermitted(app)
            WaterReminderScheduler.schedule(
                context = app,
                enabled = prefs.notificationsEnabled,
                hour = prefs.reminderHour,
                minute = prefs.reminderMinute,
            )
            _uiState.update { it.copy(isSaving = false) }
            onCompleted()
        }
    }
}
