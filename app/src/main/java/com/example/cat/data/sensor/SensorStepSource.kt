package com.example.cat.data.sensor

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.cat.domain.repository.StepSourceRepository
import com.example.cat.domain.repository.StepSourceResult
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SensorStepSource @Inject constructor(
    @ApplicationContext private val context: Context
) : StepSourceRepository {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("step_prefs", Context.MODE_PRIVATE)

    override fun getRequiredPermissions(): Set<String> = setOf(
        "android.permission.ACTIVITY_RECOGNITION"
    )

    override suspend fun hasPermission(): Boolean {
        return PackageManager.PERMISSION_GRANTED ==
                ContextCompat.checkSelfPermission(
                    context,
                    "android.permission.ACTIVITY_RECOGNITION"
                )
    }

    override suspend fun getStepsForDate(date: LocalDate): StepSourceResult {
        if (!hasPermission()) return StepSourceResult.NoPermission

        val today = LocalDate.now()

        // Прошлый день: читаем сохранённое значение по дате
        if (date != today) {
            val key = "steps_$date"
            if (prefs.contains(key)) {
                val stored = prefs.getInt(key, 0)
                Log.d("SensorSteps", "Шаги за $date из истории: $stored")
                return StepSourceResult.Success(stored)
            }
            // Важно: НЕ возвращаем 0, если данных нет
            return StepSourceResult.NoData
        }

        // Сегодня
        val currentCumulativeSteps = prefs.getFloat("current_cumulative_steps", -1f)
        if (currentCumulativeSteps < 0f) {
            Log.d("SensorSteps", "Сервис ещё не прислал данные")
            return StepSourceResult.Success(0)
        }

        val storedDate = prefs.getString("base_date", "")
        val baseSteps = if (storedDate == today.toString()) {
            prefs.getFloat("base_steps", currentCumulativeSteps)
        } else {
            currentCumulativeSteps
        }

        val steps = (currentCumulativeSteps - baseSteps).toInt().coerceAtLeast(0)
        Log.d("SensorSteps", "Шаги за сегодня: $steps (база: $baseSteps, текущие: $currentCumulativeSteps)")
        return StepSourceResult.Success(steps)
    }

    fun getPrefs(): SharedPreferences = prefs
}