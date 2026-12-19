package com.example.cat.domain.repository

import com.example.cat.domain.model.DailyRecord
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface DailyRecordRepository {
    suspend fun saveRecord(record: DailyRecord)
    suspend fun getRecordForDate(date: LocalDate): DailyRecord?
    fun getAllRecordsFlow(): Flow<List<DailyRecord>>
    suspend fun getRecordsForPeriod(startDate: LocalDate, endDate: LocalDate): List<DailyRecord>

}