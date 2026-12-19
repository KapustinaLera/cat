package com.example.cat.domain.repository

import java.time.LocalDate

sealed class StepSourceResult {
    data class Success(val steps: Int) : StepSourceResult()
    object NoPermission : StepSourceResult()
    object Unavailable : StepSourceResult()
    object NoData : StepSourceResult()          // ← добавили: данных за день просто нет
    data class Error(val message: String) : StepSourceResult()
}

interface StepSourceRepository {
    // Проверить, есть ли разрешение на чтение шагов
    suspend fun hasPermission(): Boolean
    // Получить список необходимых разрешений (для запроса)
    fun getRequiredPermissions(): Set<String>
    // Получить шаги за конкретный день
    suspend fun getStepsForDate(date: LocalDate): StepSourceResult
}