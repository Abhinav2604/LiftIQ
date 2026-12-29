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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

enum class HealthSdkStatus {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthSyncSnapshot(
    val sdkStatus: HealthSdkStatus,
    val grantedPermissions: Set<String>,
    val canWriteExercise: Boolean,
    val canReadRecovery: Boolean,
    val metrics: RecoveryMetrics?
)

interface HealthDataSource {
    fun getSdkStatus(): HealthSdkStatus
    fun requiredPermissions(): Set<String>
    suspend fun getGrantedPermissions(): Set<String>
    suspend fun fetchRecoveryMetrics(nowEpochMs: Long = System.currentTimeMillis()): RecoveryMetrics
    suspend fun fetchRecoveryMetrics(
        nowEpochMs: Long,
        grantedPermissions: Set<String>
    ): RecoveryMetrics = fetchRecoveryMetrics(nowEpochMs)
    suspend fun writeWorkoutSession(session: WorkoutSession): Boolean

    fun canWriteExercise(grantedPermissions: Set<String>): Boolean = false
    fun canReadRecovery(grantedPermissions: Set<String>): Boolean = false

    suspend fun readSnapshot(
        includeMetrics: Boolean,
        nowEpochMs: Long = System.currentTimeMillis()
    ): HealthSyncSnapshot {
        val status = getSdkStatus()
        if (status != HealthSdkStatus.AVAILABLE) {
            return HealthSyncSnapshot(
                sdkStatus = status,
                grantedPermissions = emptySet(),
                canWriteExercise = false,
                canReadRecovery = false,
                metrics = if (includeMetrics) {
                    RecoveryMetrics(fetchedAtEpochMs = nowEpochMs, source = RecoverySource.NONE)
                } else {
                    null
                }
            )
        }
        val granted = getGrantedPermissions()
        val canWrite = canWriteExercise(granted)
        val canRead = canReadRecovery(granted)
        val metrics = if (includeMetrics) {
            fetchRecoveryMetrics(nowEpochMs, granted)
        } else {
            null
        }
        return HealthSyncSnapshot(
            sdkStatus = status,
            grantedPermissions = granted,
            canWriteExercise = canWrite,
            canReadRecovery = canRead,
            metrics = metrics
        )
    }
}

class AndroidHealthConnectDataSource(
    private val context: Context
) : HealthDataSource {

    private val appContext: Context = context.applicationContext

    private val weightReadPermission = HealthPermission.getReadPermission(WeightRecord::class)
    private val sleepReadPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
    private val rhrReadPermission = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
    private val exerciseWritePermission = HealthPermission.getWritePermission(ExerciseSessionRecord::class)

    override fun getSdkStatus(): HealthSdkStatus {
        return try {
            when (HealthConnectClient.getSdkStatus(appContext)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthSdkStatus.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthSdkStatus.UPDATE_REQUIRED
                else -> HealthSdkStatus.UNAVAILABLE
            }
        } catch (_: Exception) {
            HealthSdkStatus.UNAVAILABLE
        }
    }

    override fun requiredPermissions(): Set<String> {
        return setOf(
            weightReadPermission,
            sleepReadPermission,
            rhrReadPermission,
            exerciseWritePermission
        )
    }

    override fun canWriteExercise(grantedPermissions: Set<String>): Boolean {
        return exerciseWritePermission in grantedPermissions
    }

    override fun canReadRecovery(grantedPermissions: Set<String>): Boolean {
        return weightReadPermission in grantedPermissions ||
            sleepReadPermission in grantedPermissions ||
            rhrReadPermission in grantedPermissions
    }

    override suspend fun getGrantedPermissions(): Set<String> {
        val (_, client) = getStatusAndClient()
        if (client == null) return emptySet()
        return readGrantedPermissions(client)
    }

    override suspend fun readSnapshot(
        includeMetrics: Boolean,
        nowEpochMs: Long
    ): HealthSyncSnapshot {
        val (status, client) = getStatusAndClient()
        if (status != HealthSdkStatus.AVAILABLE || client == null) {
            return HealthSyncSnapshot(
                sdkStatus = status,
                grantedPermissions = emptySet(),
                canWriteExercise = false,
                canReadRecovery = false,
                metrics = if (includeMetrics) {
                    RecoveryMetrics(fetchedAtEpochMs = nowEpochMs, source = RecoverySource.NONE)
                } else {
                    null
                }
            )
        }

        val granted = readGrantedPermissions(client)
        val metrics = if (includeMetrics) {
            fetchRecoveryMetricsWithClient(client, granted, nowEpochMs)
        } else {
            null
        }
        return HealthSyncSnapshot(
            sdkStatus = status,
            grantedPermissions = granted,
            canWriteExercise = canWriteExercise(granted),
            canReadRecovery = canReadRecovery(granted),
            metrics = metrics
        )
    }

    override suspend fun fetchRecoveryMetrics(nowEpochMs: Long): RecoveryMetrics {
        val (_, client) = getStatusAndClient()
        if (client == null) {
            return RecoveryMetrics(
                fetchedAtEpochMs = nowEpochMs,
                source = RecoverySource.NONE
            )
        }
        val granted = readGrantedPermissions(client)
        return fetchRecoveryMetricsWithClient(client, granted, nowEpochMs)
    }

    override suspend fun fetchRecoveryMetrics(
        nowEpochMs: Long,
        grantedPermissions: Set<String>
    ): RecoveryMetrics {
        val (_, client) = getStatusAndClient()
        if (client == null) {
            return RecoveryMetrics(
                fetchedAtEpochMs = nowEpochMs,
                source = RecoverySource.NONE
            )
        }
        return fetchRecoveryMetricsWithClient(client, grantedPermissions, nowEpochMs)
    }

    private suspend fun fetchRecoveryMetricsWithClient(
        client: HealthConnectClient,
        granted: Set<String>,
        nowEpochMs: Long
    ): RecoveryMetrics {
        val now = Instant.ofEpochMilli(nowEpochMs)

        val (latestWeightKg, sleepHours, rhrStats) = coroutineScope {
            val weightDeferred = async {
                if (weightReadPermission in granted) {
                    readLatestWeightKg(client, now)
                } else {
                    null
                }
            }
            val sleepDeferred = async {
                if (sleepReadPermission in granted) {
                    readTotalSleepHours(client, now)
                } else {
                    null
                }
            }
            val rhrDeferred = async {
                if (rhrReadPermission in granted) {
                    readRestingHeartRateStats(client, now)
                } else {
                    null to null
                }
            }
            Triple(weightDeferred.await(), sleepDeferred.await(), rhrDeferred.await())
        }

        val (latestRhrBpm, baselineRhrBpm) = rhrStats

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
        val (_, client) = getStatusAndClient()
        if (client == null) return false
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

            val sanitizedTitle = sanitizeTextField(session.title, MAX_TITLE_LENGTH)
                .ifBlank { "LiftIQ Workout" }
            val sanitizedClientRecordId = sanitizeTextField(session.id, MAX_CLIENT_RECORD_ID_LENGTH)
            val metadata = if (sanitizedClientRecordId.isNotBlank()) {
                Metadata.manualEntry(clientRecordId = sanitizedClientRecordId)
            } else {
                Metadata.manualEntry()
            }

            val record = ExerciseSessionRecord(
                startTime = startInstant,
                startZoneOffset = zoneId.rules.getOffset(startInstant),
                endTime = endInstant,
                endZoneOffset = zoneId.rules.getOffset(endInstant),
                metadata = metadata,
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
                title = sanitizedTitle
            )

            client.insertRecords(listOf(record))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private fun getStatusAndClient(): Pair<HealthSdkStatus, HealthConnectClient?> {
        val status = getSdkStatus()
        if (status != HealthSdkStatus.AVAILABLE) {
            return status to null
        }
        val client = try {
            HealthConnectClient.getOrCreate(appContext)
        } catch (_: Exception) {
            null
        }
        return status to client
    }

    private suspend fun readGrantedPermissions(client: HealthConnectClient): Set<String> {
        return try {
            client.permissionController.getGrantedPermissions()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptySet()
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
                    timeRangeFilter = TimeRangeFilter.between(start, now),
                    ascendingOrder = false,
                    pageSize = 1
                )
            )
            response.records.firstOrNull()?.weight?.inKilograms
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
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
            val totalSeconds = mergeSleepDurationSeconds(
                sessionsEndingInLast24h.map { it.startTime to it.endTime }
            )
            totalSeconds / 3600.0
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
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
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null to null
        }
    }

    companion object {
        private const val MAX_TITLE_LENGTH = 100
        private const val MAX_CLIENT_RECORD_ID_LENGTH = 128
        private val WHITESPACE_REGEX = Regex("\\s+")

        internal fun sanitizeTextField(raw: String, maxLength: Int): String {
            return raw
                .map { ch -> if (ch.isISOControl()) ' ' else ch }
                .joinToString("")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
                .take(maxLength)
                .trim()
        }

        internal fun mergeSleepDurationSeconds(intervals: List<Pair<Instant, Instant>>): Long {
            val validSorted = intervals
                .filter { (start, end) -> end.isAfter(start) }
                .sortedBy { (start, _) -> start }
            if (validSorted.isEmpty()) {
                return 0L
            }

            var totalSeconds = 0L
            var currentStart = validSorted[0].first
            var currentEnd = validSorted[0].second

            for (index in 1 until validSorted.size) {
                val (nextStart, nextEnd) = validSorted[index]
                if (!nextStart.isAfter(currentEnd)) {
                    if (nextEnd.isAfter(currentEnd)) {
                        currentEnd = nextEnd
                    }
                } else {
                    totalSeconds += Duration.between(currentStart, currentEnd).seconds.coerceAtLeast(0L)
                    currentStart = nextStart
                    currentEnd = nextEnd
                }
            }
            totalSeconds += Duration.between(currentStart, currentEnd).seconds.coerceAtLeast(0L)
            return totalSeconds
        }

        fun createPermissionContract(): ActivityResultContract<Set<String>, Set<String>> {
            return PermissionController.createRequestPermissionResultContract()
        }
    }
}
