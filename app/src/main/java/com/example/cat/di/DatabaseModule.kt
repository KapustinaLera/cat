package com.example.cat.di

import android.content.Context
import androidx.room.Room
import com.example.cat.data.db.AppDatabase
import com.example.cat.data.db.dao.DailyRecordDao
import com.example.cat.data.db.dao.SettingsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // 1. Создаем саму базу данных (она будет одна на всё приложение)
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "step_cat_database_v2" // Имя файла базы данных на телефоне
        ).build()
    }

    // 2. Даем доступ к запросам по дням (DailyRecordDao)
    @Provides
    fun provideDailyRecordDao(database: AppDatabase): DailyRecordDao {
        return database.dailyRecordDao()
    }

    // 3. Даем доступ к запросам по настройкам (SettingsDao)
    @Provides
    fun provideSettingsDao(database: AppDatabase): SettingsDao {
        return database.settingsDao()
    }
}