package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<WaterLog>>

    @Query("SELECT * FROM water_logs WHERE timestamp >= :startOfDay ORDER BY timestamp DESC")
    fun getTodayLogs(startOfDay: Long): Flow<List<WaterLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WaterLog)

    @Delete
    suspend fun deleteLog(log: WaterLog)

    @Query("SELECT * FROM water_logs ORDER BY id DESC LIMIT 1")
    suspend fun getLastLog(): WaterLog?

    // Settings queries
    @Query("SELECT * FROM water_settings WHERE id = 1 LIMIT 1")
    fun getSettingsFlow(): Flow<WaterSetting?>

    @Query("SELECT * FROM water_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsDirect(): WaterSetting?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(setting: WaterSetting)
}
