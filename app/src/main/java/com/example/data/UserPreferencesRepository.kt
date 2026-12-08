package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.pulseDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulse_preferences")

enum class UnitSystem {
    METRIC,
    IMPERIAL,
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val name: String = "Alex",
    val age: Int = 28,
    val heightCm: Int = 172,
    val weightKg: Float = 70f,
    val stepGoal: Int = 8000,
    val waterGoalMl: Int = 2500,
    val sleepGoalMinutes: Int = 480,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val reminderHour: Int = 10,
    val reminderMinute: Int = 0,
)

data class StepSensorState(
    val sensorDate: String = "",
    val sensorBaseline: Long = -1L,
    val lastSensorValue: Long = -1L,
    val carriedStepsToday: Int = 0,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val NAME = stringPreferencesKey("user_name")
        val AGE = intPreferencesKey("user_age")
        val HEIGHT_CM = intPreferencesKey("height_cm")
        val WEIGHT_KG = floatPreferencesKey("weight_kg")
        val STEP_GOAL = intPreferencesKey("step_goal")
        val WATER_GOAL_ML = intPreferencesKey("water_goal_ml")
        val SLEEP_GOAL_MINUTES = intPreferencesKey("sleep_goal_minutes")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")

        val SENSOR_DATE = stringPreferencesKey("sensor_date")
        val SENSOR_BASELINE = longPreferencesKey("sensor_baseline")
        val LAST_SENSOR_VALUE = longPreferencesKey("last_sensor_value")
        val CARRIED_STEPS_TODAY = intPreferencesKey("carried_steps_today")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.pulseDataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            name = prefs[Keys.NAME] ?: "Alex",
            age = prefs[Keys.AGE] ?: 28,
            heightCm = prefs[Keys.HEIGHT_CM] ?: 172,
            weightKg = prefs[Keys.WEIGHT_KG] ?: 70f,
            stepGoal = prefs[Keys.STEP_GOAL] ?: 8000,
            waterGoalMl = prefs[Keys.WATER_GOAL_ML] ?: 2500,
            sleepGoalMinutes = prefs[Keys.SLEEP_GOAL_MINUTES] ?: 480,
            unitSystem = prefs[Keys.UNIT_SYSTEM]?.let { runCatching { UnitSystem.valueOf(it) }.getOrNull() }
                ?: UnitSystem.METRIC,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 10,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
        )
    }

    suspend fun getPreferencesSnapshot(): UserPreferences = userPreferencesFlow.first()

    suspend fun completeOnboarding(
        name: String,
        age: Int,
        heightCm: Int,
        weightKg: Float,
        stepGoal: Int,
    ) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.NAME] = name.trim().ifEmpty { "Alex" }
            prefs[Keys.AGE] = age.coerceIn(10, 110)
            prefs[Keys.HEIGHT_CM] = heightCm.coerceIn(100, 240)
            prefs[Keys.WEIGHT_KG] = weightKg.coerceIn(30f, 250f)
            prefs[Keys.STEP_GOAL] = stepGoal.coerceIn(1000, 50000)
        }
    }

    suspend fun updateProfile(
        name: String,
        age: Int,
        heightCm: Int,
        weightKg: Float,
    ) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.NAME] = name.trim().ifEmpty { "Alex" }
            prefs[Keys.AGE] = age.coerceIn(10, 110)
            prefs[Keys.HEIGHT_CM] = heightCm.coerceIn(100, 240)
            prefs[Keys.WEIGHT_KG] = weightKg.coerceIn(30f, 250f)
        }
    }

    suspend fun updateGoals(
        stepGoal: Int,
        waterGoalMl: Int,
        sleepGoalMinutes: Int,
    ) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.STEP_GOAL] = stepGoal.coerceIn(1000, 50000)
            prefs[Keys.WATER_GOAL_ML] = waterGoalMl.coerceIn(500, 6000)
            prefs[Keys.SLEEP_GOAL_MINUTES] = sleepGoalMinutes.coerceIn(240, 720)
        }
    }

    suspend fun updateUnitSystem(unitSystem: UnitSystem) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.UNIT_SYSTEM] = unitSystem.name
        }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun updateNotifications(
        enabled: Boolean,
        hour: Int,
        minute: Int,
    ) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
            prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun getStepSensorState(): StepSensorState {
        val prefs = context.pulseDataStore.data.first()
        return StepSensorState(
            sensorDate = prefs[Keys.SENSOR_DATE] ?: "",
            sensorBaseline = prefs[Keys.SENSOR_BASELINE] ?: -1L,
            lastSensorValue = prefs[Keys.LAST_SENSOR_VALUE] ?: -1L,
            carriedStepsToday = prefs[Keys.CARRIED_STEPS_TODAY] ?: 0,
        )
    }

    suspend fun saveStepSensorState(state: StepSensorState) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.SENSOR_DATE] = state.sensorDate
            prefs[Keys.SENSOR_BASELINE] = state.sensorBaseline
            prefs[Keys.LAST_SENSOR_VALUE] = state.lastSensorValue
            prefs[Keys.CARRIED_STEPS_TODAY] = state.carriedStepsToday
        }
    }

    suspend fun resetStepSensorState(todayDate: String) {
        context.pulseDataStore.edit { prefs ->
            val lastVal = prefs[Keys.LAST_SENSOR_VALUE] ?: -1L
            prefs[Keys.SENSOR_DATE] = todayDate
            prefs[Keys.SENSOR_BASELINE] = lastVal
            prefs[Keys.CARRIED_STEPS_TODAY] = 0
        }
    }
}
