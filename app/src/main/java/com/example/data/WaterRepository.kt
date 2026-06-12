package com.example.data

import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class WaterRepository(private val waterDao: WaterDao) {

    val allLogs: Flow<List<WaterLog>> = waterDao.getAllLogs()
    
    val settings: Flow<WaterSetting?> = waterDao.getSettingsFlow()

    fun getTodayLogs(): Flow<List<WaterLog>> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return waterDao.getTodayLogs(calendar.timeInMillis)
    }

    suspend fun logWater(amountMl: Int) {
        val newLog = WaterLog(amountMl = amountMl)
        waterDao.insertLog(newLog)
    }

    suspend fun deleteLog(log: WaterLog) {
        waterDao.deleteLog(log)
    }

    suspend fun deleteLastLog() {
        val lastLog = waterDao.getLastLog()
        if (lastLog != null) {
            waterDao.deleteLog(lastLog)
        }
    }

    suspend fun getSettingsDirect(): WaterSetting {
        return waterDao.getSettingsDirect() ?: WaterSetting()
    }

    suspend fun updateSettings(dailyGoalMl: Int, intervalMinutes: Int, enabled: Boolean) {
        val setting = WaterSetting(
            id = 1L,
            dailyGoalMl = dailyGoalMl,
            reminderIntervalMinutes = intervalMinutes,
            isReminderEnabled = enabled
        )
        waterDao.saveSettings(setting)
    }
}
