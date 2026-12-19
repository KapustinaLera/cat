package com.example.cat.domain.repository

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    /** Получить значение настройки по ключу (или default, если нет) */
    suspend fun getSetting(key: String, defaultValue: String): String

    /** Сохранить настройку */
    suspend fun saveSetting(key: String, value: String)

    /** Получить все настройки как Flow (для реактивного UI) */
    fun getAllSettingsFlow(): Flow<Map<String, String>>

    /** Получить дневную цель по шагам */
    suspend fun getDailyGoalSteps(): Int

    /** Сохранить дневную цель */
    suspend fun saveDailyGoalSteps(goal: Int)

    suspend fun isOnboardingCompleted(): Boolean
    suspend fun setOnboardingCompleted(completed: Boolean)
}