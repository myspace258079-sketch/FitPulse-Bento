package com.fitpulse.bento.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HealthActivity(
    val steps: Long,
    val activeCalories: Double,
    val hasActiveCaloriesRecords: Boolean
)

class HealthConnectManager(context: Context) {
    private val appContext = context.applicationContext
    private val client by lazy { HealthConnectClient.getOrCreate(appContext) }
    private val providerPackageName = "com.google.android.apps.healthdata"

    val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    )

    fun availability(): Int = HealthConnectClient.getSdkStatus(
        appContext,
        providerPackageName
    )

    suspend fun grantedPermissions(): Set<String> = client.permissionController.getGrantedPermissions()

    suspend fun readToday(): HealthActivity {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val end = Instant.now()
        val steps = client.readRecords(
            ReadRecordsRequest(
                recordType = StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        ).records.sumOf { it.count }
        val calorieRecords = client.readRecords(
            ReadRecordsRequest(
                recordType = ActiveCaloriesBurnedRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        ).records
        val calories = calorieRecords.sumOf { it.energy.inKilocalories }
        return HealthActivity(
            steps = steps,
            activeCalories = calories,
            hasActiveCaloriesRecords = calorieRecords.isNotEmpty()
        )
    }
}
