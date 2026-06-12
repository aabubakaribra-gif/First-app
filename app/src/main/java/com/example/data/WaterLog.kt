package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_logs")
data class WaterLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMl: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "water_settings")
data class WaterSetting(
    @PrimaryKey val id: Long = 1L,
    val dailyGoalMl: Int = 2000,
    val reminderIntervalMinutes: Int = 60,
    val isReminderEnabled: Boolean = false
)
