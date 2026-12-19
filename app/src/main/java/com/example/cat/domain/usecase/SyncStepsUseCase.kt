package com.example.cat.domain.usecase

import android.util.Log
import com.example.cat.domain.logic.CatMoodCalculator
import com.example.cat.domain.logic.DayStatusCalculator
import com.example.cat.domain.model.DailyRecord
import com.example.cat.domain.model.StepSource
import com.example.cat.domain.repository.DailyRecordRepository
import com.example.cat.domain.repository.StepSourceRepository
import com.example.cat.domain.repository.StepSourceResult
import java.time.LocalDate
import javax.inject.Inject

class SyncStepsUseCase @Inject constructor(
    private val stepSourceRepository: StepSourceRepository,
    private val dailyRecordRepository: DailyRecordRepository
) {
    suspend operator fun invoke(goal: Int = 6000): Result<Unit> {
        val today = LocalDate.now()
        val startDate = today.minusDays(6)
        var hasErrors = false

        for (i in 0..6) {
            val date = startDate.plusDays(i.toLong())
            when (val result = stepSourceRepository.getStepsForDate(date)) {
                is StepSourceResult.Success -> {
                    val existing = dailyRecordRepository.getRecordForDate(date)
                    val isPast = date != today

                    if (isPast && existing?.steps != null) {
                        // За прошлый день запись уже есть — не трогаем её
                        Log.d("SyncUseCase", "Пропуск перезаписи за $date: уже есть ${existing.steps} шагов")
                    } else {
                        val status = DayStatusCalculator.calculate(date, result.steps, goal, StepSource.SENSOR)
                        val mood = CatMoodCalculator.calculate(status, date)
                        val record = DailyRecord(
                            date = date,
                            steps = result.steps,
                            goal = goal,
                            source = StepSource.SENSOR,
                            status = status,
                            mood = mood,
                            bodyStageSnapshot = null
                        )
                        dailyRecordRepository.saveRecord(record)
                    }
                }
                StepSourceResult.NoData -> {
                    // За этот день данных нет — пропускаем
                }
                StepSourceResult.NoPermission -> {
                    return Result.failure(Exception("Нет разрешения на шаги"))
                }
                StepSourceResult.Unavailable -> {
                    if (date == today) {
                        return Result.failure(Exception("Датчик шагов недоступен"))
                    }
                }
                is StepSourceResult.Error -> {
                    hasErrors = true
                }
            }
        }
        return if (hasErrors) Result.failure(Exception("Были ошибки при синхронизации")) else Result.success(Unit)
    }
}