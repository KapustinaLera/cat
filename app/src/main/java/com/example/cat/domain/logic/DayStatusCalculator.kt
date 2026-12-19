package com.example.cat.domain.logic

import com.example.cat.domain.model.DayStatus
import com.example.cat.domain.model.StepSource
import java.time.LocalDate

object DayStatusCalculator {
    fun calculate(
        date: LocalDate,
        steps: Int?,
        goal: Int,
        source: StepSource,
        today: LocalDate = LocalDate.now()
    ): DayStatus {
        if (source == StepSource.NONE || steps == null) {
            return DayStatus.NO_DATA
        }
        return when {
            steps >= goal -> DayStatus.GOAL_MET
            date == today -> DayStatus.IN_PROGRESS
            else -> DayStatus.MISSED
        }
    }
}