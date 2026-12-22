package com.healthapp.liftiq.data.health

import android.content.Context
import android.content.SharedPreferences
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.RecoverySource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface RecoveryRepository {
    val metrics: StateFlow<RecoveryMetrics>
    val sdkStatus: StateFlow<HealthSdkStatus>
    val hasAllPermissions: StateFlow<Boolean>
    val isManualOverrideActive: StateFlow<Boolean>

    suspend fun refreshStatus()
    suspend fun syncFromHealthConnect()
    fun applyManualOverride(
        weightKg: Double?,
        sleepHours: Double?,
        rhrBpm: Double?,
        baselineRhrBpm: Double?
    )
    fun clearManualOverride()
}

class DefaultRecoveryRepository(
    context: Context,
    private val healthDataSource: HealthDataSource
) : RecoveryRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _sdkStatus = MutableStateFlow(healthDataSource.getSdkStatus())
    override val sdkStatus: StateFlow<HealthSdkStatus> = _sdkStatus.asStateFlow()

    private val _hasAllPermissions = MutableStateFlow(false)
    override val hasAllPermissions: StateFlow<Boolean> = _hasAllPermissions.asStateFlow()

    private val initialOverride = loadManualOverride()

    private val _isManualOverrideActive = MutableStateFlow(initialOverride != null)
    override val isManualOverrideActive: StateFlow<Boolean> = _isManualOverrideActive.asStateFlow()

    private val _metrics = MutableStateFlow(initialOverride ?: RecoveryMetrics())
    override val metrics: StateFlow<RecoveryMetrics> = _metrics.asStateFlow()

    override suspend fun refreshStatus() {
        val status = healthDataSource.getSdkStatus()
        _sdkStatus.value = status
        if (status == HealthSdkStatus.AVAILABLE) {
            val required = healthDataSource.requiredPermissions()
            val granted = healthDataSource.getGrantedPermissions()
            _hasAllPermissions.value = granted.containsAll(required)
        } else {
            _hasAllPermissions.value = false
        }
    }

    override suspend fun syncFromHealthConnect() {
        refreshStatus()
        if (_isManualOverrideActive.value) {
            return
        }
        if (_sdkStatus.value != HealthSdkStatus.AVAILABLE) {
            _metrics.value = RecoveryMetrics(
                fetchedAtEpochMs = System.currentTimeMillis(),
                source = RecoverySource.NONE
            )
            return
        }
        _metrics.value = healthDataSource.fetchRecoveryMetrics()
    }

    override fun applyManualOverride(
        weightKg: Double?,
        sleepHours: Double?,
        rhrBpm: Double?,
        baselineRhrBpm: Double?
    ) {
        val now = System.currentTimeMillis()
        prefs.edit().apply {
            putBoolean(KEY_OVERRIDE_ACTIVE, true)
            putNullableDouble(KEY_WEIGHT_KG, weightKg)
            putNullableDouble(KEY_SLEEP_HOURS, sleepHours)
            putNullableDouble(KEY_RHR_BPM, rhrBpm)
            putNullableDouble(KEY_BASELINE_RHR_BPM, baselineRhrBpm)
            putLong(KEY_UPDATED_AT_MS, now)
            apply()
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
        prefs.edit().clear().apply()
        _isManualOverrideActive.value = false
        _metrics.value = RecoveryMetrics(
            fetchedAtEpochMs = System.currentTimeMillis(),
            source = RecoverySource.NONE
        )
    }

    private fun loadManualOverride(): RecoveryMetrics? {
        if (!prefs.getBoolean(KEY_OVERRIDE_ACTIVE, false)) {
            return null
        }
        return RecoveryMetrics(
            latestWeightKg = prefs.getNullableDouble(KEY_WEIGHT_KG),
            sleepHours = prefs.getNullableDouble(KEY_SLEEP_HOURS),
            restingHeartRateBpm = prefs.getNullableDouble(KEY_RHR_BPM),
            baselineRhrBpm = prefs.getNullableDouble(KEY_BASELINE_RHR_BPM),
            fetchedAtEpochMs = prefs.getLong(KEY_UPDATED_AT_MS, 0L),
            source = RecoverySource.MANUAL
        )
    }

    private fun SharedPreferences.Editor.putNullableDouble(key: String, value: Double?) {
        if (value == null || value.isNaN() || value.isInfinite()) {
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
        private const val PREFS_NAME = "liftiq_recovery_prefs"
        private const val KEY_OVERRIDE_ACTIVE = "override_active"
        private const val KEY_WEIGHT_KG = "weight_kg"
        private const val KEY_SLEEP_HOURS = "sleep_hours"
        private const val KEY_RHR_BPM = "rhr_bpm"
        private const val KEY_BASELINE_RHR_BPM = "baseline_rhr_bpm"
        private const val KEY_UPDATED_AT_MS = "updated_at_ms"
    }
}
