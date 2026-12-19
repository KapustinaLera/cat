package com.example.cat.di

import com.example.cat.data.sensor.SensorStepSource
import com.example.cat.domain.repository.StepSourceRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SensorModule {
    @Binds
    @Singleton
    abstract fun bindStepSourceRepository(
        sensorStepSource: SensorStepSource
    ): StepSourceRepository
}