package com.example.cat.data.repository

import com.example.cat.data.db.dao.SettingsDao
import com.example.cat.data.db.entity.SettingsEntity
import com.example.cat.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val settingsDao: SettingsDao
) : SettingsRepository {

    companion object {
        const val KEY_DAILY_GOAL = "daily_goal_steps"
        const val KEY_ONBOARDING = "onboarding_completed"
    }

    override suspend fun getSetting(key: String, defaultValue: String): String {
        return settingsDao.getSetting(key)?.value ?: defaultValue
    }

    override suspend fun saveSetting(key: String, value: String) {
        settingsDao.putSetting(SettingsEntity(key = key, value = value))
    }

    override fun getAllSettingsFlow(): Flow<Map<String, String>> {
        return settingsDao.getAllSettingsFlow().map { list ->
            list.associate { it.key to it.value }
        }
    }

    override suspend fun getDailyGoalSteps(): Int {
        val raw = getSetting(KEY_DAILY_GOAL, "6000")
        return raw.toIntOrNull() ?: 6000
    }

    override suspend fun saveDailyGoalSteps(goal: Int) {
        // Валидация: минимум 1000, максимум 100000
        val clamped = goal.coerceIn(1000, 100000)
        saveSetting(KEY_DAILY_GOAL, clamped.toString())
    }

    override suspend fun isOnboardingCompleted(): Boolean {
        return getSetting(KEY_ONBOARDING, "false").toBoolean()
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        saveSetting(KEY_ONBOARDING, completed.toString())
    }
}