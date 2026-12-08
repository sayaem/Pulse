package com.example.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

class PulseRepository(
    private val context: Context,
    private val dao: DailyHealthDao,
    val preferencesRepository: UserPreferencesRepository,
) {
    private val stepMutex = Mutex()

    val userPreferencesFlow: Flow<UserPreferences> = preferencesRepository.userPreferencesFlow

    fun todayDateString(): String = LocalDate.now().toString()

    fun observeTodayRecord(): Flow<DailyHealthRecord?> {
        return dao.observeRecord(todayDateString())
    }

    fun observeRecordForDate(date: String): Flow<DailyHealthRecord?> {
        return dao.observeRecord(date)
    }

    fun observeRecordsBetween(startDate: LocalDate, endDate: LocalDate): Flow<List<DailyHealthRecord>> {
        return dao.observeRecordsBetween(startDate.toString(), endDate.toString())
    }

    fun observeAllRecords(): Flow<List<DailyHealthRecord>> {
        return dao.observeAllRecords()
    }

    fun hasStepCounterSensor(): Boolean {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        return sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }

    suspend fun processHardwareStepCount(rawStepsSinceBoot: Long): Int = stepMutex.withLock {
        val today = todayDateString()
        val state = preferencesRepository.getStepSensorState()
        val existingTodaySteps = dao.getRecord(today)?.steps ?: 0

        val (newState, computedTodaySteps) = when {
            state.sensorDate != today -> {
                val updated = StepSensorState(
                    sensorDate = today,
                    sensorBaseline = rawStepsSinceBoot,
                    lastSensorValue = rawStepsSinceBoot,
                    carriedStepsToday = existingTodaySteps,
                )
                updated to existingTodaySteps
            }

            state.sensorBaseline < 0L -> {
                val updated = StepSensorState(
                    sensorDate = today,
                    sensorBaseline = rawStepsSinceBoot,
                    lastSensorValue = rawStepsSinceBoot,
                    carriedStepsToday = existingTodaySteps,
                )
                updated to existingTodaySteps
            }

            rawStepsSinceBoot < state.lastSensorValue -> {
                // Device rebooted: preserve steps already accumulated earlier today
                val deltaBeforeReboot = (state.lastSensorValue - state.sensorBaseline)
                    .coerceAtLeast(0L)
                    .toInt()
                val carried = state.carriedStepsToday + deltaBeforeReboot
                val total = carried + rawStepsSinceBoot.toInt()
                val updated = StepSensorState(
                    sensorDate = today,
                    sensorBaseline = 0L,
                    lastSensorValue = rawStepsSinceBoot,
                    carriedStepsToday = carried,
                )
                updated to total
            }

            else -> {
                val deltaSinceBaseline = (rawStepsSinceBoot - state.sensorBaseline)
                    .coerceAtLeast(0L)
                    .toInt()
                val total = state.carriedStepsToday + deltaSinceBaseline
                val updated = state.copy(lastSensorValue = rawStepsSinceBoot)
                updated to total
            }
        }

        preferencesRepository.saveStepSensorState(newState)
        dao.setStepsForDate(today, computedTodaySteps)
        computedTodaySteps
    }

    suspend fun addManualSteps(deltaSteps: Int) = stepMutex.withLock {
        val today = todayDateString()
        val state = preferencesRepository.getStepSensorState()
        val existing = dao.getRecord(today)?.steps ?: 0
        val newTotal = (existing + deltaSteps).coerceAtLeast(0)
        val updatedState = if (state.sensorDate == today) {
            state.copy(carriedStepsToday = (state.carriedStepsToday + deltaSteps).coerceAtLeast(0))
        } else {
            StepSensorState(
                sensorDate = today,
                sensorBaseline = -1L,
                lastSensorValue = -1L,
                carriedStepsToday = newTotal,
            )
        }
        preferencesRepository.saveStepSensorState(updatedState)
        dao.setStepsForDate(today, newTotal)
    }

    suspend fun addWater(deltaMl: Int, date: String = todayDateString()) {
        dao.addWaterForDate(date, deltaMl)
    }

    suspend fun logSleep(
        sleepMinutes: Int,
        bedtimeMinutes: Int?,
        wakeTimeMinutes: Int?,
        date: String = todayDateString(),
    ) {
        dao.updateSleepForDate(date, sleepMinutes, bedtimeMinutes, wakeTimeMinutes)
    }

    suspend fun clearAllHealthData() = stepMutex.withLock {
        dao.clearAll()
        preferencesRepository.resetStepSensorState(todayDateString())
    }
}
