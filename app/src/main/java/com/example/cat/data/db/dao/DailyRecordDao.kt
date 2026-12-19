package com.example.cat.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cat.data.db.entity.DailyRecordEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DailyRecordDao {

    // Сохранить запись (если запись с такой датой есть - она обновится)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: DailyRecordEntity)

    // Сохранить сразу несколько записей (например, при синхронизации)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecords(records: List<DailyRecordEntity>)

    // Получить запись за конкретный день
    @Query("SELECT * FROM daily_records WHERE date = :date")
    suspend fun getRecordForDate(date: LocalDate): DailyRecordEntity?

    // Получить все записи за период (например, за последние 7 дней)
    @Query("SELECT * FROM daily_records WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC")
    suspend fun getRecordsForPeriod(startDate: LocalDate, endDate: LocalDate): List<DailyRecordEntity>

    // Получить вообще все записи (понадобится для календаря и достижений)
    @Query("SELECT * FROM daily_records ORDER BY date DESC")
    fun getAllRecordsFlow(): Flow<List<DailyRecordEntity>>
}