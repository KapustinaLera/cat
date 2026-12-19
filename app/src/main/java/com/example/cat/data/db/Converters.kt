package com.example.cat.data.db

import androidx.room.TypeConverter
import com.example.cat.domain.model.CatBodyStage
import com.example.cat.domain.model.CatMood
import com.example.cat.domain.model.DayStatus
import com.example.cat.domain.model.StepSource
import java.time.LocalDate

class Converters {
    // Конвертация даты в число (дни с 1970 года) и обратно
    @TypeConverter
    fun fromEpochDay(epochDay: Long?): LocalDate? {
        return epochDay?.let { LocalDate.ofEpochDay(it) }
    }

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? {
        return date?.toEpochDay()
    }

    // Конвертация Enum в String и обратно (Room умеет это сам, но для надежности добавим)
    @TypeConverter
    fun fromStepSource(value: StepSource): String = value.name
    @TypeConverter
    fun toStepSource(value: String): StepSource = StepSource.valueOf(value)

    @TypeConverter
    fun fromDayStatus(value: DayStatus): String = value.name
    @TypeConverter
    fun toDayStatus(value: String): DayStatus = DayStatus.valueOf(value)

    @TypeConverter
    fun fromCatMood(value: CatMood): String = value.name
    @TypeConverter
    fun toCatMood(value: String): CatMood = CatMood.valueOf(value)

    @TypeConverter
    fun fromCatBodyStage(value: CatBodyStage?): String? = value?.name
    @TypeConverter
    fun toCatBodyStage(value: String?): CatBodyStage? = value?.let { CatBodyStage.valueOf(it) }
}