package com.example.cat.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.cat.domain.model.CatBodyStage
import com.example.cat.domain.model.CatMood
import com.example.cat.domain.model.DayStatus
import com.example.cat.domain.model.StepSource
import java.time.LocalDate

@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey
    val date: LocalDate, // Конвертер превратит её в число для базы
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