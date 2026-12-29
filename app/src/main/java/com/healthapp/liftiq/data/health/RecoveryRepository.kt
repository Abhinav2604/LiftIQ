package com.healthapp.liftiq.data.health

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.RecoverySource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex

interface RecoveryRepository {
    val metrics: StateFlow<RecoveryMetrics>
    val sdkStatus: StateFlow<HealthSdkStatus>
    val hasAllPermissions: StateFlow<Boolean>
    val canWriteExercise: StateFlow<Boolean>
        get() = hasAllPermissions
    val canReadRecovery: StateFlow<Boolean>
        get() = hasAllPermissions
    val isManualOverrideActive: StateFlow<Boolean>

    suspend fun refreshStatus()
    suspend fun syncFromHealthConnect()
    suspend fun syncFromHealthConnect(force: Boolean): Unit = syncFromHealthConnect()
    fun applyManualOverride(
        weightKg: Double?,
        sleepHours: Double?,
        rhrBpm: Double?,
        baselineRhrBpm: Double?
    )
    fun applyManualOverride(
        weightKg: Double?,
        sleepHours: Double?,
        rhrBpm: Double?,
        baselineRhrBpm: Double?,
        commitSynchronously: Boolean
    ) = applyManualOverride(weightKg, sleepHours, rhrBpm, baselineRhrBpm)
    fun clearManualOverride()
    fun clearManualOverride(commitSynchronously: Boolean) = clearManualOverride()
}

class DefaultRecoveryRepository(
    context: Context,
    private val healthDataSource: HealthDataSource,
    private val elapsedRealtimeMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val syncTtlMs: Long = SYNC_TTL_MS
) : RecoveryRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val syncMutex = Mutex()
    @Volatile
    private var lastSyncElapsedMs: Long = Long.MIN_VALUE

    private val _sdkStatus = MutableStateFlow(healthDataSource.getSdkStatus())
    override val sdkStatus: StateFlow<HealthSdkStatus> = _sdkStatus.asStateFlow()

    private val _hasAllPermissions = MutableStateFlow(false)
    override val hasAllPermissions: StateFlow<Boolean> = _hasAllPermissions.asStateFlow()

    private val _canWriteExercise = MutableStateFlow(false)
    override val canWriteExercise: StateFlow<Boolean> = _canWriteExercise.asStateFlow()

    private val _canReadRecovery = MutableStateFlow(false)
    override val canReadRecovery: StateFlow<Boolean> = _canReadRecovery.asStateFlow()

    private val initialOverride = loadManualOverride()

    private val _isManualOverrideActive = MutableStateFlow(initialOverride != null)
    override val isManualOverrideActive: StateFlow<Boolean> = _isManualOverrideActive.asStateFlow()

    private val _metrics = MutableStateFlow(initialOverride ?: RecoveryMetrics())
    override val metrics: StateFlow<RecoveryMetrics> = _metrics.asStateFlow()

    override suspend fun refreshStatus() {
        val snapshot = healthDataSource.readSnapshot(includeMetrics = false)
        applySnapshotStatus(snapshot)
    }

    override suspend fun syncFromHealthConnect() {
        syncFromHealthConnect(force = false)
    }

    override suspend fun syncFromHealthConnect(force: Boolean) {
        if (force) {
            syncMutex.lock()
        } else if (!syncMutex.tryLock()) {
            return
        }

        try {
            val nowElapsed = elapsedRealtimeMs()
            if (!force && lastSyncElapsedMs != Long.MIN_VALUE && (nowElapsed - lastSyncElapsedMs) in 0L until syncTtlMs) {
                return
            }

            val shouldFetchMetrics = !_isManualOverrideActive.value
            val nowEpochMs = System.currentTimeMillis()
            val snapshot = healthDataSource.readSnapshot(
                includeMetrics = shouldFetchMetrics,
                nowEpochMs = nowEpochMs
            )
            applySnapshotStatus(snapshot)

            if (!_isManualOverrideActive.value) {
                _metrics.value = snapshot.metrics ?: RecoveryMetrics(
                    fetchedAtEpochMs = nowEpochMs,
                    source = RecoverySource.NONE
                )
            }
            lastSyncElapsedMs = elapsedRealtimeMs()
        } finally {
            syncMutex.unlock()
        }
    }

    private fun applySnapshotStatus(snapshot: HealthSyncSnapshot) {
        _sdkStatus.value = snapshot.sdkStatus
        if (snapshot.sdkStatus == HealthSdkStatus.AVAILABLE) {
            val required = healthDataSource.requiredPermissions()
            _hasAllPermissions.value = snapshot.grantedPermissions.containsAll(required)
            _canWriteExercise.value = snapshot.canWriteExercise
            _canReadRecovery.value = snapshot.canReadRecovery
        } else {
            _hasAllPermissions.value = false
            _canWriteExercise.value = false
            _canReadRecovery.value = false
        }
    }

    override fun applyManualOverride(
        weightKg: Double?,
        sleepHours: Double?,
        rhrBpm: Double?,
        baselineRhrBpm: Double?
    ) {
        applyManualOverride(
            weightKg = weightKg,
            sleepHours = sleepHours,
            rhrBpm = rhrBpm,
            baselineRhrBpm = baselineRhrBpm,
            commitSynchronously = false
        )
    }

    override fun applyManualOverride(
        weightKg: Double?,
        sleepHours: Double?,
        rhrBpm: Double?,
        baselineRhrBpm: Double?,
        commitSynchronously: Boolean
    ) {
        validateOverrideValue(weightKg, MIN_WEIGHT_KG, MAX_WEIGHT_KG, "Weight")
        validateOverrideValue(sleepHours, MIN_SLEEP_HOURS, MAX_SLEEP_HOURS, "Sleep hours")
        validateOverrideValue(rhrBpm, MIN_RHR_BPM, MAX_RHR_BPM, "Resting heart rate")
        validateOverrideValue(baselineRhrBpm, MIN_RHR_BPM, MAX_RHR_BPM, "Baseline resting heart rate")

        val now = System.currentTimeMillis()
        val editor = prefs.edit().apply {
            putBoolean(KEY_OVERRIDE_ACTIVE, true)
            putNullableDouble(KEY_WEIGHT_KG, weightKg)
            putNullableDouble(KEY_SLEEP_HOURS, sleepHours)
            putNullableDouble(KEY_RHR_BPM, rhrBpm)
            putNullableDouble(KEY_BASELINE_RHR_BPM, baselineRhrBpm)
            putLong(KEY_UPDATED_AT_MS, now)
        }
        if (commitSynchronously) {
            check(editor.commit()) { "Failed to persist manual recovery override." }
        } else {
            editor.apply()
        }
        _isManualOverrideActive.value = true
        _metrics.value = RecoveryMetrics(
            latestWeightKg = weightKg,
            sleepHours = sleepHours,
            restingHeartRateBpm = rhrBpm,
            baselineRhrBpm = baselineRhrBpm,
            fetchedAtEpochMs = now,
            source = RecoverySource.MANUAL
        )
    }

    override fun clearManualOverride() {
        clearManualOverride(commitSynchronously = false)
    }

    override fun clearManualOverride(commitSynchronously: Boolean) {
        val editor = prefs.edit().clear()
        if (commitSynchronously) {
            check(editor.commit()) { "Failed to clear manual recovery override." }
        } else {
            editor.apply()
        }
        lastSyncElapsedMs = Long.MIN_VALUE
        _isManualOverrideActive.value = false
        _metrics.value = RecoveryMetrics(
            fetchedAtEpochMs = System.currentTimeMillis(),
            source = RecoverySource.NONE
        )
    }

    private fun validateOverrideValue(
        value: Double?,
        min: Double,
        max: Double,
        label: String
    ) {
        if (value == null) return
        require(value.isFinite() && value in min..max) {
            "$label must be between $min and $max."
        }
    }

    private fun loadManualOverride(): RecoveryMetrics? {
        if (!prefs.getBoolean(KEY_OVERRIDE_ACTIVE, false)) {
            return null
        }
        return RecoveryMetrics(
            latestWeightKg = prefs.getNullableDouble(KEY_WEIGHT_KG)
                ?.takeIf { it.isFinite() && it in MIN_WEIGHT_KG..MAX_WEIGHT_KG },
            sleepHours = prefs.getNullableDouble(KEY_SLEEP_HOURS)
                ?.takeIf { it.isFinite() && it in MIN_SLEEP_HOURS..MAX_SLEEP_HOURS },
            restingHeartRateBpm = prefs.getNullableDouble(KEY_RHR_BPM)
                ?.takeIf { it.isFinite() && it in MIN_RHR_BPM..MAX_RHR_BPM },
            baselineRhrBpm = prefs.getNullableDouble(KEY_BASELINE_RHR_BPM)
                ?.takeIf { it.isFinite() && it in MIN_RHR_BPM..MAX_RHR_BPM },
            fetchedAtEpochMs = prefs.getLong(KEY_UPDATED_AT_MS, 0L),
            source = RecoverySource.MANUAL
        )
    }

    private fun SharedPreferences.Editor.putNullableDouble(key: String, value: Double?) {
        if (value == null || !value.isFinite()) {
            remove(key)
        } else {
            putLong(key, java.lang.Double.doubleToRawLongBits(value))
        }
    }

    private fun SharedPreferences.getNullableDouble(key: String): Double? {
        if (!contains(key)) {
            return null
        }
        return java.lang.Double.longBitsToDouble(getLong(key, 0L))
    }

    companion object {
        const val SYNC_TTL_MS = 60_000L
        const val MIN_WEIGHT_KG = 20.0
        const val MAX_WEIGHT_KG = 400.0
        const val MIN_SLEEP_HOURS = 0.0
        const val MAX_SLEEP_HOURS = 24.0
        const val MIN_RHR_BPM = 25.0
        const val MAX_RHR_BPM = 220.0

        private const val PREFS_NAME = "liftiq_recovery_prefs"
        private const val KEY_OVERRIDE_ACTIVE = "override_active"
        private const val KEY_WEIGHT_KG = "weight_kg"
        private const val KEY_SLEEP_HOURS = "sleep_hours"
        private const val KEY_RHR_BPM = "rhr_bpm"
        private const val KEY_BASELINE_RHR_BPM = "baseline_rhr_bpm"
        private const val KEY_UPDATED_AT_MS = "updated_at_ms"
    }
}
