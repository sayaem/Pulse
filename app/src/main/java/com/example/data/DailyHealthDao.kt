package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyHealthDao {

    @Query("SELECT * FROM daily_health WHERE date = :date LIMIT 1")
    fun observeRecord(date: String): Flow<DailyHealthRecord?>

    @Query("SELECT * FROM daily_health WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun observeRecordsBetween(startDate: String, endDate: String): Flow<List<DailyHealthRecord>>

    @Query("SELECT * FROM daily_health ORDER BY date DESC")
    fun observeAllRecords(): Flow<List<DailyHealthRecord>>

    @Query("SELECT * FROM daily_health WHERE date = :date LIMIT 1")
    suspend fun getRecord(date: String): DailyHealthRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: DailyHealthRecord)

    @Transaction
    suspend fun setStepsForDate(date: String, steps: Int) {
        val existing = getRecord(date) ?: DailyHealthRecord(date = date)
        upsertRecord(existing.copy(steps = steps.coerceAtLeast(0)))
    }

    @Transaction
    suspend fun addWaterForDate(date: String, deltaMl: Int) {
        val existing = getRecord(date) ?: DailyHealthRecord(date = date)
        upsertRecord(existing.copy(waterMl = (existing.waterMl + deltaMl).coerceAtLeast(0)))
    }

    @Transaction
    suspend fun updateSleepForDate(
        date: String,
        sleepMinutes: Int,
        bedtimeMinutes: Int?,
        wakeTimeMinutes: Int?,
    ) {
        val existing = getRecord(date) ?: DailyHealthRecord(date = date)
        upsertRecord(
            existing.copy(
                sleepMinutes = sleepMinutes.coerceAtLeast(0),
                bedtimeMinutes = bedtimeMinutes,
                wakeTimeMinutes = wakeTimeMinutes,
            )
        )
    }

    @Query("DELETE FROM daily_health")
    suspend fun clearAll()
}
