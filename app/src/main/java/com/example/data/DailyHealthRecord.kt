package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_health")
data class DailyHealthRecord(
    @PrimaryKey val date: String,
    val steps: Int = 0,
    val waterMl: Int = 0,
    val sleepMinutes: Int = 0,
    val bedtimeMinutes: Int? = null,
    val wakeTimeMinutes: Int? = null,
)
