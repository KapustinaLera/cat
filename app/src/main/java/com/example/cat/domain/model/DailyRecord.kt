package com.example.cat.domain.model

import java.time.LocalDate

data class DailyRecord(
    val date: LocalDate,
    val steps: Int?,
    val goal: Int,
    val source: StepSource,
    val status: DayStatus,
    val mood: CatMood,
    val bodyStageSnapshot: CatBodyStage?,
    val distanceMeters: Int? = null,
    val activeMinutes: Int? = null,
    val updatedAt: Long = System.currentTimeMillis()
)