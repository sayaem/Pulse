package com.example.ui.insights

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PulseApplication
import com.example.R
import com.example.data.DailyHealthRecord
import com.example.data.HealthMetricsCalculator
import com.example.data.UnitSystem
import com.example.data.UserPreferences
import com.example.ui.components.BarChartEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class BadgeType {
    FIRST_5K,
    TEN_K,
    STREAK_7,
    HYDRATION_HERO,
    SLEEP_CHAMP,
    CENTURY_CLUB,
}

data class AchievementBadge(
    val type: BadgeType,
    val titleRes: Int,
    val descRes: Int,
    val unlocked: Boolean,
)

sealed interface InsightsUiState {
    data object Loading : InsightsUiState
    data class Ready(
        val thisWeekSteps: Int,
        val lastWeekSteps: Int,
        val weekChangePercent: Int,
        val isPositiveChange: Boolean,
        val lastNightSleepHours: Float,
        val sleepQualityScore: Int,
        val sleepGoalHours: Float,
        val sleepChartEntries: List<BarChartEntry>,
        val waterChartEntries: List<BarChartEntry>,
        val waterGoalChartValue: Float,
        val unitSystem: UnitSystem,
        val badges: List<AchievementBadge>,
        val hasAnyData: Boolean,
    ) : InsightsUiState

    data class Error(val message: String) : InsightsUiState
}

class InsightsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PulseApplication
    private val repository = app.repository
    private val refreshTick = MutableStateFlow(0)

    val uiState: StateFlow<InsightsUiState> = combine(
        repository.observeAllRecords(),
        repository.userPreferencesFlow,
        refreshTick,
    ) { records: List<DailyHealthRecord>, prefs: UserPreferences, _ ->
        val recordMap = records.associateBy { it.date }
        val today = LocalDate.now()
        val shortDayFmt = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())

        val thisWeekSteps = (0..6).sumOf { offset ->
            recordMap[today.minusDays(offset.toLong()).toString()]?.steps ?: 0
        }
        val lastWeekSteps = (7..13).sumOf { offset ->
            recordMap[today.minusDays(offset.toLong()).toString()]?.steps ?: 0
        }
        val weekChangePct = when {
            lastWeekSteps > 0 -> (((thisWeekSteps - lastWeekSteps).toFloat() / lastWeekSteps) * 100f).roundToInt()
            thisWeekSteps > 0 -> 100
            else -> 0
        }

        val todayRecord = recordMap[today.toString()]
        val lastNightSleepMin = todayRecord?.sleepMinutes ?: 0
        val sleepQuality = HealthMetricsCalculator.sleepQualityScore(
            sleepMinutes = lastNightSleepMin,
            sleepGoalMinutes = prefs.sleepGoalMinutes,
            bedtimeMinutes = todayRecord?.bedtimeMinutes,
        )

        val sleepEntries = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val min = recordMap[date.toString()]?.sleepMinutes ?: 0
            val hours = min / 60f
            BarChartEntry(
                label = date.format(shortDayFmt).take(3),
                value = hours,
                formattedValue = String.format(Locale.getDefault(), "%.1f hrs", hours),
            )
        }

        val waterEntries = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val ml = recordMap[date.toString()]?.waterMl ?: 0
            val chartVal = if (prefs.unitSystem == UnitSystem.METRIC) {
                ml.toFloat()
            } else {
                ml / 29.5735f
            }
            BarChartEntry(
                label = date.format(shortDayFmt).take(3),
                value = chartVal,
                formattedValue = HealthMetricsCalculator.formatWaterAmount(ml, prefs.unitSystem),
            )
        }

        val waterGoalChartVal = if (prefs.unitSystem == UnitSystem.METRIC) {
            prefs.waterGoalMl.toFloat()
        } else {
            prefs.waterGoalMl / 29.5735f
        }

        val maxSteps = records.maxOfOrNull { it.steps } ?: 0
        val totalSteps = records.sumOf { it.steps }
        val hydrationGoalDays = records.count { it.waterMl >= prefs.waterGoalMl }
        val sleepSevenPlusDays = records.count { it.sleepMinutes >= 420 }
        val bestStreak = computeBestStreak(records, prefs.stepGoal.coerceAtLeast(1))

        val badges = listOf(
            AchievementBadge(
                type = BadgeType.FIRST_5K,
                titleRes = R.string.badge_first_5k_title,
                descRes = R.string.badge_first_5k_desc,
                unlocked = maxSteps >= 5000,
            ),
            AchievementBadge(
                type = BadgeType.TEN_K,
                titleRes = R.string.badge_ten_k_title,
                descRes = R.string.badge_ten_k_desc,
                unlocked = maxSteps >= 10000,
            ),
            AchievementBadge(
                type = BadgeType.STREAK_7,
                titleRes = R.string.badge_streak_7_title,
                descRes = R.string.badge_streak_7_desc,
                unlocked = bestStreak >= 7,
            ),
            AchievementBadge(
                type = BadgeType.HYDRATION_HERO,
                titleRes = R.string.badge_hydration_hero_title,
                descRes = R.string.badge_hydration_hero_desc,
                unlocked = hydrationGoalDays >= 3,
            ),
            AchievementBadge(
                type = BadgeType.SLEEP_CHAMP,
                titleRes = R.string.badge_sleep_champ_title,
                descRes = R.string.badge_sleep_champ_desc,
                unlocked = sleepSevenPlusDays >= 5,
            ),
            AchievementBadge(
                type = BadgeType.CENTURY_CLUB,
                titleRes = R.string.badge_century_title,
                descRes = R.string.badge_century_desc,
                unlocked = totalSteps >= 100000,
            ),
        )

        val hasData = records.any { it.steps > 0 || it.waterMl > 0 || it.sleepMinutes > 0 }

        InsightsUiState.Ready(
            thisWeekSteps = thisWeekSteps,
            lastWeekSteps = lastWeekSteps,
            weekChangePercent = weekChangePct,
            isPositiveChange = weekChangePct >= 0,
            lastNightSleepHours = lastNightSleepMin / 60f,
            sleepQualityScore = sleepQuality,
            sleepGoalHours = prefs.sleepGoalMinutes / 60f,
            sleepChartEntries = sleepEntries,
            waterChartEntries = waterEntries,
            waterGoalChartValue = waterGoalChartVal,
            unitSystem = prefs.unitSystem,
            badges = badges,
            hasAnyData = hasData,
        ) as InsightsUiState
    }
        .catch { emit(InsightsUiState.Error(it.localizedMessage ?: "Unable to load insights")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = InsightsUiState.Loading,
        )

    fun retry() {
        refreshTick.value++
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

    private fun computeBestStreak(records: List<DailyHealthRecord>, stepGoal: Int): Int {
        val metDates = records
            .filter { it.steps >= stepGoal }
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .sorted()
        if (metDates.isEmpty()) return 0

        var best = 1
        var current = 1
        for (i in 1 until metDates.size) {
            if (metDates[i] == metDates[i - 1].plusDays(1)) {
                current++
                if (current > best) best = current
            } else if (metDates[i] != metDates[i - 1]) {
                current = 1
            }
        }
        return best
    }
}
