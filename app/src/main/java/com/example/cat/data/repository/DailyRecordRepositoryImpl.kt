package com.example.cat.data.repository

import com.example.cat.data.db.dao.DailyRecordDao
import com.example.cat.data.db.entity.DailyRecordEntity
import com.example.cat.domain.model.DailyRecord
import com.example.cat.domain.repository.DailyRecordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class DailyRecordRepositoryImpl @Inject constructor(
    private val dao: DailyRecordDao
) : DailyRecordRepository {

    override suspend fun saveRecord(record: DailyRecord) {
        dao.upsertRecord(record.toEntity())
    }

    override suspend fun getRecordForDate(date: LocalDate): DailyRecord? {
        return dao.getRecordForDate(date)?.toDomain()
    }

    override fun getAllRecordsFlow(): Flow<List<DailyRecord>> {
        return dao.getAllRecordsFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getRecordsForPeriod(startDate: LocalDate, endDate: LocalDate): List<DailyRecord> {
        return dao.getRecordsForPeriod(startDate, endDate).map { it.toDomain() }
    }

    private fun DailyRecordEntity.toDomain(): DailyRecord {
        return DailyRecord(
            date = this.date,
            steps = this.steps,
            goal = this.goal,
            source = this.source,
            status = this.status,
            mood = this.mood,
            bodyStageSnapshot = this.bodyStageSnapshot,
            distanceMeters = this.distanceMeters,
            activeMinutes = this.activeMinutes,
            updatedAt = this.updatedAt
        )
    }

    private fun DailyRecord.toEntity(): DailyRecordEntity {
        return DailyRecordEntity(
            date = this.date,
            steps = this.steps,
            goal = this.goal,
            source = this.source,
            status = this.status,
            mood = this.mood,
            bodyStageSnapshot = this.bodyStageSnapshot,
            distanceMeters = this.distanceMeters,
            activeMinutes = this.activeMinutes,
            updatedAt = this.updatedAt
        )
    }
}