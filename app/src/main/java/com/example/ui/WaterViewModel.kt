package com.example.ui

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WaterLog
import com.example.data.WaterReminderReceiver
import com.example.data.WaterRepository
import com.example.data.WaterSetting
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class WaterViewModel(
    application: Application,
    private val repository: WaterRepository
) : AndroidViewModel(application) {

    // Fetch Today's logs
    val todayLogs: StateFlow<List<WaterLog>> = repository.getTodayLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Fetch All logs for stats
    val allLogs: StateFlow<List<WaterLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Consecutive drink streak (days)
    val streakDays: StateFlow<Int> = repository.allLogs
        .map { logs -> calculateStreak(logs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Fetch current settings (default to a safe fallback)
    val settings: StateFlow<WaterSetting> = repository.settings
        .map { it ?: WaterSetting() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WaterSetting())

    // Total ML drunk today
    val todayTotalMl: StateFlow<Int> = todayLogs
        .map { logs -> logs.sumOf { it.amountMl } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Dynamic Countdown timer for in-app display
    private val _countdownSeconds = MutableStateFlow(0)
    val countdownSeconds: StateFlow<Int> = _countdownSeconds.asStateFlow()

    private val _isReminderAlertShowing = MutableStateFlow(false)
    val isReminderAlertShowing: StateFlow<Boolean> = _isReminderAlertShowing.asStateFlow()

    private var countdownJob: Job? = null

    init {
        // Collect settings and automatically start/stop countdown job
        viewModelScope.launch {
            settings.collectLatest { setting ->
                if (setting.isReminderEnabled) {
                    startCountdownTimer(setting.reminderIntervalMinutes)
                    scheduleSystemAlarm(setting.reminderIntervalMinutes)
                } else {
                    stopCountdownTimer()
                    cancelSystemAlarm()
                }
            }
        }
    }

    // Reset alert visibility
    fun dismissAlert() {
        _isReminderAlertShowing.value = false
    }

    // Save customized settings
    fun saveSettings(dailyGoalMl: Int, intervalMinutes: Int, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(dailyGoalMl, intervalMinutes, isEnabled)
        }
    }

    // Log a drink
    fun logIntake(amountMl: Int) {
        viewModelScope.launch {
            repository.logWater(amountMl)
            
            // Premium UX: reset reminder countdown and reschedule system notification when user drinks!
            val currentSettings = settings.value
            if (currentSettings.isReminderEnabled) {
                startCountdownTimer(currentSettings.reminderIntervalMinutes)
                scheduleSystemAlarm(currentSettings.reminderIntervalMinutes)
                _isReminderAlertShowing.value = false
            }
        }
    }

    // Delete last entry in case they make a mistake
    fun deleteLastLog() {
        viewModelScope.launch {
            repository.deleteLastLog()
        }
    }

    // Delete a specific log entry
    fun deleteLog(log: WaterLog) {
        viewModelScope.launch {
            repository.deleteLog(log)
        }
    }

    private fun startCountdownTimer(intervalMinutes: Int) {
        countdownJob?.cancel()
        val totalSeconds = intervalMinutes * 60
        _countdownSeconds.value = totalSeconds
        _isReminderAlertShowing.value = false

        countdownJob = viewModelScope.launch {
            while (_countdownSeconds.value > 0) {
                delay(1000L)
                _countdownSeconds.value -= 1
            }
            // Trigger in-app alert when hits 0
            _isReminderAlertShowing.value = true
        }
    }

    private fun stopCountdownTimer() {
        countdownJob?.cancel()
        countdownJob = null
        _countdownSeconds.value = 0
        _isReminderAlertShowing.value = false
    }

    // Schedule Android system alarm
    private fun scheduleSystemAlarm(intervalMinutes: Int) {
        val context = getApplication<Application>().applicationContext
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val intent = Intent(context, WaterReminderReceiver::class.java).apply {
            action = WaterReminderReceiver.ACTION_REMINDER
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTime = System.currentTimeMillis() + (intervalMinutes * 60 * 1000L)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
        } catch (e: SecurityException) {
            // Fallback for API restrictions or scheduling issues
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        }
    }

    // Cancel system alarm
    private fun cancelSystemAlarm() {
        val context = getApplication<Application>().applicationContext
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val intent = Intent(context, WaterReminderReceiver::class.java).apply {
            action = WaterReminderReceiver.ACTION_REMINDER
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
    }

    private fun calculateStreak(logs: List<WaterLog>): Int {
        if (logs.isEmpty()) return 0
        
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val loggedDates = logs.map { sdf.format(Date(it.timestamp)) }.toSet()
        
        var streak = 0
        val checkCalendar = Calendar.getInstance()
        
        // Ensure standard time is set to check today/yesterday correctly
        val hasToday = loggedDates.contains(sdf.format(checkCalendar.time))
        if (!hasToday) {
            checkCalendar.add(Calendar.DATE, -1)
            val hasYesterday = loggedDates.contains(sdf.format(checkCalendar.time))
            if (!hasYesterday) {
                return 0
            }
        } else {
            streak = 1
            checkCalendar.add(Calendar.DATE, -1)
        }
        
        while (true) {
            val dateString = sdf.format(checkCalendar.time)
            if (loggedDates.contains(dateString)) {
                streak++
                checkCalendar.add(Calendar.DATE, -1)
            } else {
                break
            }
        }
        return streak
    }
}
