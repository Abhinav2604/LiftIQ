package com.healthapp.liftiq.data.health

import android.content.Context
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.RecoverySource
import com.healthapp.liftiq.domain.model.WorkoutSession
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

enum class HealthSdkStatus {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

interface HealthDataSource {
    fun getSdkStatus(): HealthSdkStatus
    fun requiredPermissions(): Set<String>
    suspend fun getGrantedPermissions(): Set<String>
    suspend fun fetchRecoveryMetrics(nowEpochMs: Long = System.currentTimeMillis()): RecoveryMetrics
    suspend fun writeWorkoutSession(session: WorkoutSession): Boolean
}

class AndroidHealthConnectDataSource(
    private val context: Context
) : HealthDataSource {

    private val appContext: Context = context.applicationContext

    private val weightReadPermission = HealthPermission.getReadPermission(WeightRecord::class)
    private val sleepReadPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
    private val rhrReadPermission = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
    private val exerciseReadPermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    private val exerciseWritePermission = HealthPermission.getWritePermission(ExerciseSessionRecord::class)

    override fun getSdkStatus(): HealthSdkStatus {
        return try {
            when (HealthConnectClient.getSdkStatus(appContext)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthSdkStatus.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthSdkStatus.UPDATE_REQUIRED
                else -> HealthSdkStatus.UNAVAILABLE
            }
        } catch (_: Throwable) {
            HealthSdkStatus.UNAVAILABLE
        }
    }

    override fun requiredPermissions(): Set<String> {
        return setOf(
            weightReadPermission,
            sleepReadPermission,
            rhrReadPermission,
            exerciseReadPermission,
            exerciseWritePermission
        )
    }

    override suspend fun getGrantedPermissions(): Set<String> {
        val client = getClientOrNull() ?: return emptySet()
        return try {
            client.permissionController.getGrantedPermissions()
        } catch (_: Throwable) {
            emptySet()
        }
    }

    override suspend fun fetchRecoveryMetrics(nowEpochMs: Long): RecoveryMetrics {
        val client = getClientOrNull() ?: return RecoveryMetrics(
            fetchedAtEpochMs = nowEpochMs,
            source = RecoverySource.NONE
        )

        val granted = try {
            client.permissionController.getGrantedPermissions()
        } catch (_: Throwable) {
            return RecoveryMetrics(
                fetchedAtEpochMs = nowEpochMs,
                source = RecoverySource.NONE
            )
        }

        val now = Instant.ofEpochMilli(nowEpochMs)

        val latestWeightKg = if (weightReadPermission in granted) {
            readLatestWeightKg(client, now)
        } else {
            null
        }

        val sleepHours = if (sleepReadPermission in granted) {
            readTotalSleepHours(client, now)
        } else {
            null
        }

        val (latestRhrBpm, baselineRhrBpm) = if (rhrReadPermission in granted) {
            readRestingHeartRateStats(client, now)
        } else {
            null to null
        }

        val hasAnyMetric = latestWeightKg != null ||
            sleepHours != null ||
            latestRhrBpm != null ||
            baselineRhrBpm != null

        return RecoveryMetrics(
            latestWeightKg = latestWeightKg,
            sleepHours = sleepHours,
            restingHeartRateBpm = latestRhrBpm,
            baselineRhrBpm = baselineRhrBpm,
            fetchedAtEpochMs = nowEpochMs,
            source = if (hasAnyMetric) RecoverySource.HEALTH_CONNECT else RecoverySource.NONE
        )
    }

    override suspend fun writeWorkoutSession(session: WorkoutSession): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (exerciseWritePermission !in granted) {
                return false
            }

            val startInstant = Instant.ofEpochMilli(session.startedAtEpochMs)
            val rawEndMs = session.endedAtEpochMs ?: System.currentTimeMillis()
            val safeEndMs = if (rawEndMs > session.startedAtEpochMs) {
                rawEndMs
            } else {
                session.startedAtEpochMs + TimeUnit.MINUTES.toMillis(1)
            }
            val endInstant = Instant.ofEpochMilli(safeEndMs)
            val zoneId = ZoneId.systemDefault()

            val record = ExerciseSessionRecord(
                startTime = startInstant,
                startZoneOffset = zoneId.rules.getOffset(startInstant),
                endTime = endInstant,
                endZoneOffset = zoneId.rules.getOffset(endInstant),
                metadata = Metadata.manualEntry(
                    clientRecordId = session.id
                ),
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
                title = session.title.ifBlank { "LiftIQ Workout" }
            )

            client.insertRecords(listOf(record))
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        if (getSdkStatus() != HealthSdkStatus.AVAILABLE) {
            return null
        }
        return try {
            HealthConnectClient.getOrCreate(appContext)
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun readLatestWeightKg(
        client: HealthConnectClient,
        now: Instant
    ): Double? {
        return try {
            val start = now.minus(Duration.ofDays(30))
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, now)
                )
            )
            response.records.maxByOrNull { it.time }?.weight?.inKilograms
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun readTotalSleepHours(
        client: HealthConnectClient,
        now: Instant
    ): Double? {
        return try {
            val windowStart = now.minus(Duration.ofHours(24))
            // Fetch slightly earlier start times so overnight sessions ending in the last 24h are included.
            val queryStart = now.minus(Duration.ofHours(48))
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(queryStart, now)
                )
            )
            val sessionsEndingInLast24h = response.records.filter { record ->
                !record.endTime.isBefore(windowStart) && !record.endTime.isAfter(now)
            }
            if (sessionsEndingInLast24h.isEmpty()) {
                return null
            }
            val totalSeconds = sessionsEndingInLast24h.sumOf { record ->
                Duration.between(record.startTime, record.endTime).seconds.coerceAtLeast(0L)
            }
            totalSeconds / 3600.0
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun readRestingHeartRateStats(
        client: HealthConnectClient,
        now: Instant
    ): Pair<Double?, Double?> {
        return try {
            val start14Days = now.minus(Duration.ofDays(14))
            val start7Days = now.minus(Duration.ofDays(7))
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = RestingHeartRateRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start14Days, now)
                )
            )
            val records14d = response.records
            if (records14d.isEmpty()) {
                return null to null
            }

            val latest7d = records14d
                .filter { !it.time.isBefore(start7Days) }
                .maxByOrNull { it.time }
                ?.beatsPerMinute
                ?.toDouble()

            val baseline14d = records14d
                .map { it.beatsPerMinute.toDouble() }
                .average()
                .takeIf { !it.isNaN() }

            latest7d to baseline14d
        } catch (_: Throwable) {
            null to null
        }
    }

    companion object {
        fun createPermissionContract(): ActivityResultContract<Set<String>, Set<String>> {
            return PermissionController.createRequestPermissionResultContract()
        }
    }
}
