package com.example.cat.di

import com.example.cat.data.repository.DailyRecordRepositoryImpl
import com.example.cat.domain.repository.DailyRecordRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindDailyRecordRepository(
        dailyRecordRepositoryImpl: DailyRecordRepositoryImpl
    ): DailyRecordRepository
}