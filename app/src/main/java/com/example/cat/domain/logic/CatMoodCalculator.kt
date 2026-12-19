package com.example.cat.domain.logic

import com.example.cat.domain.model.CatMood
import com.example.cat.domain.model.DayStatus
import java.time.LocalDate

object CatMoodCalculator {
    fun calculate(
        status: DayStatus,
        date: LocalDate,
        today: LocalDate = LocalDate.now()
    ): CatMood {
        return when (status) {
            DayStatus.GOAL_MET -> CatMood.HAPPY
            DayStatus.NO_DATA -> CatMood.NEUTRAL
            DayStatus.IN_PROGRESS -> CatMood.NEUTRAL
            DayStatus.MISSED -> {
                if (date.isBefore(today)) CatMood.SAD else CatMood.NEUTRAL
            }
        }
    }
}