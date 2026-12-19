package com.example.cat.data.health

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.cat.domain.repository.StepSourceRepository
import com.example.cat.domain.repository.StepSourceResult
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class HealthConnectStepSource @Inject constructor(
    @ApplicationContext private val context: Context
) : StepSourceRepository {

    private val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class)
    )

    private val healthConnectClient by lazy {
        try {
            // Проверяем, доступен ли Health Connect на устройстве
            val status = HealthConnectClient.getSdkStatus(context)
            if (status == HealthConnectClient.SDK_AVAILABLE) {
                HealthConnectClient.getOrCreate(context)
            } else {
                Log.e("HealthConnect", "SDK Status is not available: $status")
                null
            }
        } catch (e: Exception) {
            Log.e("HealthConnect", "Error creating client", e)
            null
        }
    }

    override fun getRequiredPermissions(): Set<String> = permissions

    override suspend fun hasPermission(): Boolean {
        val client = healthConnectClient ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(permissions)
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun getStepsForDate(date: LocalDate): StepSourceResult {
        Log.d("HealthConnect", "=== ЗАПРОС ШАГОВ ДЛЯ ДАТЫ: $date ===")
        val client = healthConnectClient ?: return StepSourceResult.Unavailable

        if (!hasPermission()) {
            Log.e("HealthConnect", "No permission")
            return StepSourceResult.NoPermission
        }

        return try {
            val startOfDay = date.atStartOfDay(ZoneId.systemDefault()).toInstant()
            val endOfDay = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()

            val response = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, endOfDay)
                )
            )

            val steps = response[StepsRecord.COUNT_TOTAL]?.toInt() ?: 0
            Log.d("HealthConnect", "Получено шагов: $steps для даты $date")
            Log.d("HealthConnect", "Date: $date, Steps: $steps")
            StepSourceResult.Success(steps)
        } catch (e: Exception) {
            Log.e("HealthConnect", "Error fetching steps", e)
            StepSourceResult.Error(e.message ?: "Неизвестная ошибка")
        }
    }
}