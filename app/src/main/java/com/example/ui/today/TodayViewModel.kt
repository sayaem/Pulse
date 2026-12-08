package com.example.ui.today

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PulseApplication
import com.example.R
import com.example.data.DailyHealthRecord
import com.example.data.HealthMetricsCalculator
import com.example.data.UnitSystem
import com.example.data.UserPreferences
import com.example.service.StepCounterService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface TodayUiState {
    data object Loading : TodayUiState
    data class Ready(
        val userName: String,
        val formattedDate: String,
        val greetingRes: Int,
        val steps: Int,
        val stepGoal: Int,
        val waterMl: Int,
        val waterGoalMl: Int,
        val sleepMinutes: Int,
        val sleepGoalMinutes: Int,
        val overallScore: Int,
        val distanceValue: String,
        val distanceUnit: String,
        val caloriesKcal: Int,
        val activeMinutes: Int,
        val unitSystem: UnitSystem,
        val hasStepSensor: Boolean,
        val hasActivityPermission: Boolean,
        val dailyTipRes: Int,
    ) : TodayUiState

    data class Error(val message: String) : TodayUiState
}

class TodayViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PulseApplication
    private val repository = app.repository

    private val hasActivityPermissionFlow = MutableStateFlow(
        StepCounterService.hasActivityPermission(app),
    )

    private val tipResources = listOf(
        R.string.tip_1,
        R.string.tip_2,
        R.string.tip_3,
        R.string.tip_4,
        R.string.tip_5,
        R.string.tip_6,
        R.string.tip_7,
    )

    val uiState: StateFlow<TodayUiState> = combine(
        repository.observeTodayRecord(),
        repository.userPreferencesFlow,
        hasActivityPermissionFlow,
    ) { record: DailyHealthRecord?, prefs: UserPreferences, hasPerm: Boolean ->
        val steps = record?.steps ?: 0
        val waterMl = record?.waterMl ?: 0
        val sleepMin = record?.sleepMinutes ?: 0

        val (distVal, distUnit) = HealthMetricsCalculator.formatDistance(
            steps = steps,
            heightCm = prefs.heightCm,
            unitSystem = prefs.unitSystem,
        )
        val calories = HealthMetricsCalculator.caloriesKcal(steps, prefs.weightKg)
        val activeMin = HealthMetricsCalculator.activeMinutes(steps)
        val score = HealthMetricsCalculator.overallDailyScore(
            steps = steps,
            stepGoal = prefs.stepGoal,
            waterMl = waterMl,
            waterGoalMl = prefs.waterGoalMl,
            sleepMinutes = sleepMin,
            sleepGoalMinutes = prefs.sleepGoalMinutes,
        )

        val today = LocalDate.now()
        val hour = LocalTime.now().hour
        val greetingRes = when {
            hour < 12 -> R.string.greeting_morning
            hour < 17 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
        val dateText = today.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
        val tipRes = tipResources[today.dayOfYear % tipResources.size]

        TodayUiState.Ready(
            userName = prefs.name,
            formattedDate = dateText,
            greetingRes = greetingRes,
            steps = steps,
            stepGoal = prefs.stepGoal,
            waterMl = waterMl,
            waterGoalMl = prefs.waterGoalMl,
            sleepMinutes = sleepMin,
            sleepGoalMinutes = prefs.sleepGoalMinutes,
            overallScore = score,
            distanceValue = distVal,
            distanceUnit = distUnit,
            caloriesKcal = calories,
            activeMinutes = activeMin,
            unitSystem = prefs.unitSystem,
            hasStepSensor = repository.hasStepCounterSensor(),
            hasActivityPermission = hasPerm,
            dailyTipRes = tipRes,
        ) as TodayUiState
    }
        .catch { emit(TodayUiState.Error(it.localizedMessage ?: "Unable to load today's data")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TodayUiState.Loading,
        )

    fun refreshPermissionState() {
        val granted = StepCounterService.hasActivityPermission(app)
        hasActivityPermissionFlow.value = granted
        if (granted) {
            StepCounterService.startIfPermitted(app)
        }
    }

    fun addWater250Ml() {
        viewModelScope.launch {
            repository.addWater(250)
        }
    }

    fun addManualSteps(steps: Int = 500) {
        viewModelScope.launch {
            repository.addManualSteps(steps)
        }
    }

    fun logSleep(bedtimeHour: Int, bedtimeMin: Int, wakeHour: Int, wakeMin: Int) {
        viewModelScope.launch {
            val duration = HealthMetricsCalculator.computeDurationMinutes(
                bedtimeHour,
                bedtimeMin,
                wakeHour,
                wakeMin,
            )
            repository.logSleep(
                sleepMinutes = duration,
                bedtimeMinutes = bedtimeHour * 60 + bedtimeMin,
                wakeTimeMinutes = wakeHour * 60 + wakeMin,
            )
        }
    }
}
