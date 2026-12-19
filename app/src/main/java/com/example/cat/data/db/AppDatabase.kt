package com.example.cat.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.cat.data.db.dao.DailyRecordDao
import com.example.cat.data.db.dao.SettingsDao
import com.example.cat.data.db.entity.DailyRecordEntity
import com.example.cat.data.db.entity.SettingsEntity

@Database(
    entities = [DailyRecordEntity::class, SettingsEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dailyRecordDao(): DailyRecordDao
    abstract fun settingsDao(): SettingsDao
}