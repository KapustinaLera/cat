package com.example.cat.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cat.domain.logic.CatBodyStageCalculator
import com.example.cat.domain.logic.CatMoodCalculator
import com.example.cat.domain.logic.DayStatusCalculator
import com.example.cat.domain.model.CatMood
import com.example.cat.domain.model.DailyRecord
import com.example.cat.domain.model.DayStatus
import com.example.cat.domain.model.StepSource
import com.example.cat.domain.repository.DailyRecordRepository
import com.example.cat.domain.repository.SettingsRepository
import com.example.cat.domain.repository.StepSourceRepository
import com.example.cat.domain.repository.StepSourceResult
import com.example.cat.domain.usecase.SyncStepsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: DailyRecordRepository,
    private val syncStepsUseCase: SyncStepsUseCase,
    private val stepSourceRepository: StepSourceRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    // Отладочное настроение: живёт только в памяти, не пишется в базу
    private var debugMoodOverride: CatMood? = null

    init {
        checkPermission()
        syncMissingDays()
        loadData()
        startAutoUpdate()
        observeSettings()
    }

    // Заполняем пропущенные дни за последнюю неделю, если их нет в базе
    private fun syncMissingDays() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val goal = settingsRepository.getDailyGoalSteps()

            for (i in 1..7) {
                val date = today.minusDays(i.toLong())
                val existingRecord = repository.getRecordForDate(date)
                if (existingRecord != null) continue

                when (val result = stepSourceRepository.getStepsForDate(date)) {
                    is StepSourceResult.Success -> {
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
                        repository.saveRecord(record)
                        Log.d("HomeVM", "Создана запись за $date: ${result.steps} шагов")
                    }
                    StepSourceResult.NoData -> {
                        // данных нет — ничего не пишем
                    }
                    StepSourceResult.NoPermission -> {
                        Log.d("HomeVM", "Нет разрешения при syncMissingDays")
                        return@launch
                    }
                    StepSourceResult.Unavailable -> {
                        // пропускаем
                    }
                    is StepSourceResult.Error -> {
                        Log.e("HomeVM", "Ошибка syncMissingDays для $date: ${result.message}")
                    }
                }
            }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.getAllSettingsFlow().collect {
                // Настройки изменились — просто перечитываем данные для UI.
                // Полную синхронизацию запускает только пользователь или таймер.
                loadData()
            }
        }
    }

    private fun startAutoUpdate() {
        viewModelScope.launch {
            while (true) {
                delay(30.seconds)
                if (!stepSourceRepository.hasPermission()) continue
                val currentGoal = settingsRepository.getDailyGoalSteps()
                val result = syncStepsUseCase(goal = currentGoal)
                if (result.isSuccess) {
                    loadData()
                }
            }
        }
    }

    fun checkPermission() {
        viewModelScope.launch {
            _hasPermission.value = stepSourceRepository.hasPermission()
        }
    }

    fun syncData() {
        viewModelScope.launch {
            // Ручная синхронизация выключает debug-режим
            debugMoodOverride = null

            // Если разрешения ещё нет — это не ошибка, просто обновляем экран
            if (!stepSourceRepository.hasPermission()) {
                checkPermission()
                loadData()
                return@launch
            }

            _uiState.value = _uiState.value.copy(isLoading = true)
            _syncError.value = null

            val today = LocalDate.now()
            syncTodayRecord(today)

            val currentGoal = settingsRepository.getDailyGoalSteps()
            val result = syncStepsUseCase(goal = currentGoal)
            if (result.isSuccess) {
                checkPermission()
                loadData()
            } else {
                _syncError.value = result.exceptionOrNull()?.message
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun onPermissionDenied() {
        _syncError.value = "Вы отклонили доступ к шагам"
    }

    private fun loadData() {
        viewModelScope.launch {
            val today = LocalDate.now()
            syncTodayRecord(today)

            val record = repository.getRecordForDate(today)
            val yesterdayRecord = repository.getRecordForDate(today.minusDays(1))
            val history = repository.getRecordsForPeriod(today.minusDays(7), today)
            val stage = CatBodyStageCalculator.calculate(history)
            val currentGoal = settingsRepository.getDailyGoalSteps()

            val overrideMood = debugMoodOverride

            // Естественное настроение:
            // 1) цель сегодня выполнена -> HAPPY
            // 2) вчера был пропуск -> SAD (пока сегодня не выполним цель)
            // 3) иначе -> NEUTRAL
            val naturalMood = when {
                record?.status == DayStatus.GOAL_MET -> CatMood.HAPPY
                yesterdayRecord?.status == DayStatus.MISSED -> CatMood.SAD
                else -> CatMood.NEUTRAL
            }

            val finalMood = overrideMood ?: naturalMood

            val phrase = when {
                overrideMood != null -> phraseForMood(overrideMood)
                finalMood == CatMood.HAPPY -> "Ура! Мы выполнили цель!"
                finalMood == CatMood.SAD -> "Вчера мы не дошли. Сегодня получится!"
                record?.status == DayStatus.IN_PROGRESS ->
                    "Ещё ${currentGoal - (record.steps ?: 0)} шагов до цели!"
                else -> "Я тут сплю. Дай знать, сколько мы прошли."
            }

            _uiState.value = HomeUiState(
                isLoading = false,
                steps = record?.steps ?: 0,
                goal = currentGoal,
                status = record?.status ?: DayStatus.NO_DATA,
                mood = finalMood,
                bodyStage = stage,
                phrase = phrase
            )
        }
    }

    private fun phraseForMood(mood: CatMood): String = when (mood) {
        CatMood.HAPPY -> "Ура! Мы выполнили цель! (debug)"
        CatMood.NEUTRAL -> "Ещё немного до цели! (debug)"
        CatMood.SAD -> "Грустно... (debug)"
    }

    private suspend fun syncTodayRecord(today: LocalDate) {
        Log.d("HomeVM", "Синхронизация записи за $today")

        val result = stepSourceRepository.getStepsForDate(today)
        Log.d("HomeVM", "Результат getStepsForDate: $result")

        if (result is StepSourceResult.Success) {
            val currentGoal = settingsRepository.getDailyGoalSteps()
            val status = DayStatusCalculator.calculate(today, result.steps, currentGoal, StepSource.SENSOR)
            val mood = CatMoodCalculator.calculate(status, today)

            val record = DailyRecord(
                date = today,
                steps = result.steps,
                goal = currentGoal,
                source = StepSource.SENSOR,
                status = status,
                mood = mood,
                bodyStageSnapshot = null
            )

            repository.saveRecord(record)
            Log.d("HomeVM", "Сохранена запись: $record")
        }
    }

    // Debug-кнопки: меняем только UI и запоминаем override, базу не трогаем
    fun simulateCatState(newMood: CatMood) {
        debugMoodOverride = newMood
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            mood = newMood,
            phrase = phraseForMood(newMood)
        )
    }

    fun seedDemoData() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val goal = settingsRepository.getDailyGoalSteps()
            // индексы: 0 — вчера, 1 — позавчера, ..., 6 — неделю назад
            val demoSteps = listOf(3200, 7500, 8100, 4500, 6800, 9000, 5500)
            for (i in 1..7) {
                val date = today.minusDays(i.toLong())
                val steps = demoSteps[i - 1]
                val status = DayStatusCalculator.calculate(date, steps, goal, StepSource.SENSOR)
                val mood = CatMoodCalculator.calculate(status, date)
                repository.saveRecord(
                    DailyRecord(
                        date = date,
                        steps = steps,
                        goal = goal,
                        source = StepSource.SENSOR,
                        status = status,
                        mood = mood,
                        bodyStageSnapshot = null
                    )
                )
            }
            loadData()
        }
    }
}