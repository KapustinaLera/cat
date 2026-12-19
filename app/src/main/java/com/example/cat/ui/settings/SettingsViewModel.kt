package com.example.cat.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cat.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _goal = MutableStateFlow("")
    val goal: StateFlow<String> = _goal.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        loadGoal()
    }

    private fun loadGoal() {
        viewModelScope.launch {
            _goal.value = settingsRepository.getDailyGoalSteps().toString()
        }
    }

    fun saveGoal() {
        val newGoal = _goal.value.toIntOrNull()
        if (newGoal == null || newGoal < 1000 || newGoal > 100000) {
            _error.value = "Цель должна быть от 1000 до 100 000"
            return
        }
        viewModelScope.launch {
            settingsRepository.saveDailyGoalSteps(newGoal)
            _error.value = null
            _saved.value = true
        }
    }

    fun onGoalTextChange(text: String) {
        _goal.value = text
        _saved.value = false
    }

    fun resetSavedFlag() {
        _saved.value = false
    }
}