package com.example.data

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

object HealthMetricsCalculator {

    fun strideLengthMeters(heightCm: Int): Float {
        return (heightCm.coerceIn(120, 230) * 0.415f) / 100f
    }

    fun distanceKm(steps: Int, heightCm: Int): Float {
        return (steps.coerceAtLeast(0) * strideLengthMeters(heightCm)) / 1000f
    }

    fun formatDistance(steps: Int, heightCm: Int, unitSystem: UnitSystem): Pair<String, String> {
        val km = distanceKm(steps, heightCm)
        return when (unitSystem) {
            UnitSystem.METRIC -> String.format(Locale.getDefault(), "%.2f", km) to "km"
            UnitSystem.IMPERIAL -> String.format(Locale.getDefault(), "%.2f", km * 0.621371f) to "mi"
        }
    }

    fun caloriesKcal(steps: Int, weightKg: Float): Int {
        val weightScale = weightKg.coerceIn(35f, 200f) / 70f
        return (steps.coerceAtLeast(0) * 0.04f * weightScale).roundToInt()
    }

    fun activeMinutes(steps: Int): Int {
        return (steps.coerceAtLeast(0) / 100f).roundToInt()
    }

    fun overallDailyScore(
        steps: Int,
        stepGoal: Int,
        waterMl: Int,
        waterGoalMl: Int,
        sleepMinutes: Int,
        sleepGoalMinutes: Int,
    ): Int {
        val stepRatio = (steps.toFloat() / stepGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
        val waterRatio = (waterMl.toFloat() / waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
        val sleepRatio = (sleepMinutes.toFloat() / sleepGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
        return ((stepRatio * 0.50f + waterRatio * 0.25f + sleepRatio * 0.25f) * 100f).roundToInt()
    }

    fun sleepQualityScore(
        sleepMinutes: Int,
        sleepGoalMinutes: Int,
        bedtimeMinutes: Int?,
    ): Int {
        if (sleepMinutes <= 0) return 0
        val durationRatio = (sleepMinutes.toFloat() / sleepGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
        val durationPoints = (durationRatio * 75f).roundToInt()
        val consistencyPoints = when (bedtimeMinutes) {
            null -> 15
            in (21 * 60)..(23 * 60 + 30) -> 25
            in (20 * 60)..(24 * 60 + 30) -> 18
            else -> 10
        }
        return (durationPoints + consistencyPoints).coerceIn(0, 100)
    }

    fun formatWaterAmount(ml: Int, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> "${formatInteger(ml)} ml"
            UnitSystem.IMPERIAL -> {
                val oz = (ml / 29.5735f).roundToInt()
                "$oz oz"
            }
        }
    }

    fun formatWeight(weightKg: Float, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> String.format(Locale.getDefault(), "%.0f kg", weightKg)
            UnitSystem.IMPERIAL -> String.format(Locale.getDefault(), "%.0f lbs", weightKg * 2.20462f)
        }
    }

    fun formatHeight(heightCm: Int, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> "$heightCm cm"
            UnitSystem.IMPERIAL -> {
                val totalInches = (heightCm / 2.54f).roundToInt()
                val feet = totalInches / 12
                val inches = totalInches % 12
                "${feet}'${inches}\""
            }
        }
    }

    fun formatInteger(value: Int): String {
        return NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)
    }

    fun computeDurationMinutes(bedtimeHour: Int, bedtimeMin: Int, wakeHour: Int, wakeMin: Int): Int {
        val bedTotal = bedtimeHour * 60 + bedtimeMin
        val wakeTotal = wakeHour * 60 + wakeMin
        return if (wakeTotal > bedTotal) {
            wakeTotal - bedTotal
        } else {
            (24 * 60 - bedTotal) + wakeTotal
        }
    }
}
