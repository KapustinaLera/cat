package com.example.cat.ui.home

import com.example.cat.domain.model.CatBodyStage
import com.example.cat.domain.model.CatMood
import com.example.cat.domain.model.DayStatus

data class HomeUiState(
    val isLoading: Boolean = true,
    val steps: Int = 0,
    val goal: Int = 6000,
    val status: DayStatus = DayStatus.NO_DATA,
    val mood: CatMood = CatMood.NEUTRAL,
    val bodyStage: CatBodyStage = CatBodyStage.CHUBBY,
    val phrase: String = "Привет! Давай разомнемся?"
)