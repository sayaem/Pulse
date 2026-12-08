package com.example.ui.activity

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PulseApplication
import com.example.data.DailyHealthRecord
import com.example.data.HealthMetricsCalculator
import com.example.data.UserPreferences
import com.example.ui.components.BarChartEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ActivityRange {
    DAY,
    WEEK,
    MONTH,
}

data class DayActivityItem(
    val dateIso: String,
    val displayDate: String,
    val steps: Int,
    val progress: Float,
    val goalMet: Boolean,
)

data class StreakDayDot(
    val label: String,
    val goalMet: Boolean,
)

sealed interface ActivityUiState {
    data object Loading : ActivityUiState
    data class Ready(
        val selectedRange: ActivityRange,
        val chartEntries: List<BarChartEntry>,
        val stepGoal: Int,
        val totalSteps: Int,
        val averageSteps: Int,
        val bestDaySteps: Int,
        val currentStreak: Int,
        val streakDots: List<StreakDayDot>,
        val recentDays: List<DayActivityItem>,
        val hasAnyActivity: Boolean,
    ) : ActivityUiState

    data class Error(val message: String) : ActivityUiState
}

class ActivityViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PulseApplication
    private val repository = app.repository

    private val selectedRangeFlow = MutableStateFlow(ActivityRange.WEEK)

    val uiState: StateFlow<ActivityUiState> = combine(
        repository.observeAllRecords(),
        repository.userPreferencesFlow,
        selectedRangeFlow,
    ) { records: List<DailyHealthRecord>, prefs: UserPreferences, range: ActivityRange ->
        val recordMap = records.associateBy { it.date }
        val today = LocalDate.now()
        val goal = prefs.stepGoal.coerceAtLeast(1)

        val windowDays = when (range) {
            ActivityRange.DAY -> 1
            ActivityRange.WEEK -> 7
            ActivityRange.MONTH -> 30
        }

        val chartDays = when (range) {
            ActivityRange.DAY -> 5
            ActivityRange.WEEK -> 7
            ActivityRange.MONTH -> 30
        }

        val shortDayFmt = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
        val dayNumFmt = DateTimeFormatter.ofPattern("d", Locale.getDefault())
        val fullDateFmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

        val chartEntries = (chartDays - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val steps = recordMap[date.toString()]?.steps ?: 0
            val label = when (range) {
                ActivityRange.DAY -> if (offset == 0) "Today" else date.format(shortDayFmt)
                ActivityRange.WEEK -> date.format(shortDayFmt).take(3)
                ActivityRange.MONTH -> date.format(dayNumFmt)
            }
            BarChartEntry(
                label = label,
                value = steps.toFloat(),
                formattedValue = HealthMetricsCalculator.formatInteger(steps),
            )
        }

        val summaryRangeSteps = (windowDays - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            recordMap[date.toString()]?.steps ?: 0
        }
        val total = summaryRangeSteps.sum()
        val average = if (summaryRangeSteps.isNotEmpty()) total / summaryRangeSteps.size else 0
        val best = summaryRangeSteps.maxOrNull() ?: 0

        // Calculate consecutive streak ending today (or yesterday if today still in progress)
        var streak = 0
        val todayMet = (recordMap[today.toString()]?.steps ?: 0) >= goal
        var cursor = if (todayMet) today else today.minusDays(1)
        while ((recordMap[cursor.toString()]?.steps ?: 0) >= goal) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val streakDots = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val steps = recordMap[date.toString()]?.steps ?: 0
            StreakDayDot(
                label = date.format(shortDayFmt).take(1),
                goalMet = steps >= goal,
            )
        }

        val recentDays = (0 until 14).map { offset ->
            val date = today.minusDays(offset.toLong())
            val steps = recordMap[date.toString()]?.steps ?: 0
            DayActivityItem(
                dateIso = date.toString(),
                displayDate = if (offset == 0) "Today" else date.format(fullDateFmt),
                steps = steps,
                progress = (steps.toFloat() / goal).coerceIn(0f, 1f),
                goalMet = steps >= goal,
            )
        }

        ActivityUiState.Ready(
            selectedRange = range,
            chartEntries = chartEntries,
            stepGoal = goal,
            totalSteps = total,
            averageSteps = average,
            bestDaySteps = best,
            currentStreak = streak,
            streakDots = streakDots,
            recentDays = recentDays,
            hasAnyActivity = records.any { it.steps > 0 },
        ) as ActivityUiState
    }
        .catch { emit(ActivityUiState.Error(it.localizedMessage ?: "Unable to load activity history")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ActivityUiState.Loading,
        )

    fun selectRange(range: ActivityRange) {
        selectedRangeFlow.value = range
    }
}
