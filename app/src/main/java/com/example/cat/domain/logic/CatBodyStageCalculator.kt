package com.example.cat.domain.logic

import com.example.cat.domain.model.CatBodyStage
import com.example.cat.domain.model.DailyRecord

object CatBodyStageCalculator {

    fun calculate(recentRecords: List<DailyRecord>): CatBodyStage {
        val validRecords = recentRecords.filter { it.steps != null && it.goal > 0 }

        if (validRecords.size < 3) {
            return CatBodyStage.CHUBBY
        }

        val totalRatio = validRecords.sumOf { record ->
            record.steps!!.toDouble() / record.goal.toDouble()
        }
        val avgRatio = totalRatio / validRecords.size

        return when {
            avgRatio >= 1.00 -> CatBodyStage.SLIM
            avgRatio >= 0.60 -> CatBodyStage.CHUBBY
            else -> CatBodyStage.FAT
        }
    }
}