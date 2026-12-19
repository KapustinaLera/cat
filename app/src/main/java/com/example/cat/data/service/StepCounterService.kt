package com.example.cat.data.service

import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.IBinder
import android.util.Log
import androidx.core.content.edit
import com.example.cat.domain.logic.CatMoodCalculator
import com.example.cat.domain.logic.DayStatusCalculator
import com.example.cat.domain.model.DailyRecord
import com.example.cat.domain.model.StepSource
import com.example.cat.domain.repository.DailyRecordRepository
import com.example.cat.domain.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class StepCounterService : Service() {

    @Inject
    lateinit var dailyRecordRepository: DailyRecordRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private var currentCumulativeSteps: Float = -1f
    private lateinit var prefs: SharedPreferences
    private var isForeground = false

    private val stepListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                currentCumulativeSteps = event.values[0]
                saveCurrentSteps()
                checkDateChange()
                if (isForeground) updateNotification()
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        prefs = getSharedPreferences("step_prefs", MODE_PRIVATE)
        NotificationHelper.createNotificationChannel(this)
        Log.d("StepService", "onCreate: сервис создан")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("StepService", "onStartCommand: попытка запустить foreground")

        try {
            val notification = NotificationHelper.buildNotification(this, getTodaySteps())
            startForeground(NotificationHelper.NOTIFICATION_ID, notification)
            isForeground = true
            Log.d("StepService", "✅ Foreground режим включён")
        } catch (e: Exception) {
            Log.e("StepService", "❌ startForeground упал: ${e.message}. Работаю как background.")
            isForeground = false
        }

        // Снимаем старую регистрацию, чтобы не было дублей
        sensorManager.unregisterListener(stepListener)
        stepSensor?.let {
            sensorManager.registerListener(stepListener, it, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d("StepService", "Датчик зарегистрирован")
        } ?: Log.e("StepService", "Датчик шагов не найден")

        // Не блокируем главный поток: ждём первые данные в корутине
        serviceScope.launch {
            var attempts = 0
            while (currentCumulativeSteps < 0f && attempts < 30) {
                delay(100)
                attempts++
            }
            if (currentCumulativeSteps >= 0f) {
                checkDateChange()
                if (isForeground) updateNotification()
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(stepListener)
        serviceScope.cancel()
        Log.d("StepService", "Сервис остановлен")
    }

    private fun saveCurrentSteps() {
        prefs.edit { putFloat("current_cumulative_steps", currentCumulativeSteps) }
    }

    private fun getTodaySteps(): Int {
        if (currentCumulativeSteps < 0f) return 0
        val today = LocalDate.now().toString()
        val storedDate = prefs.getString("base_date", "").orEmpty()
        val baseSteps = if (storedDate == today) {
            prefs.getFloat("base_steps", currentCumulativeSteps)
        } else {
            currentCumulativeSteps
        }
        return (currentCumulativeSteps - baseSteps).toInt().coerceAtLeast(0)
    }

    private fun checkDateChange() {
        val today = LocalDate.now()
        val todayStr = today.toString()
        val storedDate = prefs.getString("base_date", "").orEmpty()

        if (storedDate == todayStr) return

        val baseSteps = prefs.getFloat("base_steps", currentCumulativeSteps)
        val stepsSinceBase = (currentCumulativeSteps - baseSteps).toInt().coerceAtLeast(0)
        Log.d("StepService", "Смена даты! storedDate=$storedDate, шагов с базы: $stepsSinceBase")

        val storedLocalDate = runCatching { LocalDate.parse(storedDate) }.getOrNull()
        val isReallyYesterday = storedLocalDate != null &&
                storedLocalDate == today.minusDays(1)

        if (storedLocalDate != null && isReallyYesterday) {
            // 1. Сохраняем шаги за вчера по дате
            prefs.edit {
                putInt("steps_$storedDate", stepsSinceBase)
            }

            // 2. Пишем запись в Room
            serviceScope.launch {
                val goal = settingsRepository.getDailyGoalSteps()
                val status = DayStatusCalculator.calculate(
                    date = storedLocalDate,
                    steps = stepsSinceBase,
                    goal = goal,
                    source = StepSource.SENSOR
                )
                val mood = CatMoodCalculator.calculate(status, storedLocalDate)
                val record = DailyRecord(
                    date = storedLocalDate,
                    steps = stepsSinceBase,
                    goal = goal,
                    source = StepSource.SENSOR,
                    status = status,
                    mood = mood,
                    bodyStageSnapshot = null
                )
                dailyRecordRepository.saveRecord(record)
                Log.d("StepService", "Сохранена запись за $storedLocalDate: $stepsSinceBase шагов")
            }
        } else if (storedDate.isNotEmpty()) {
            // Пропуск больше одного дня (переустановка, сервис был убит и т.п.)
            // Разбить накопленные шаги по дням нельзя — просто сбрасываем базу.
            Log.d("StepService", "Пропуск дней: $storedDate → $todayStr, шаги $stepsSinceBase не распределяются")
        }

        prefs.edit {
            putString("base_date", todayStr)
            putFloat("base_steps", currentCumulativeSteps)
            putInt("yesterday_steps", stepsSinceBase) // для совместимости
        }
    }

    private fun updateNotification() {
        val steps = getTodaySteps()
        val notification = NotificationHelper.buildNotification(this, steps)
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NotificationHelper.NOTIFICATION_ID, notification)
    }
}