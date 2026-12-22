package com.healthapp.liftiq.domain.model

enum class RecoverySource {
    HEALTH_CONNECT,
    MANUAL,
    NONE
}

data class RecoveryMetrics(
    val latestWeightKg: Double? = null,
    val sleepHours: Double? = null,
    val restingHeartRateBpm: Double? = null,
    val baselineRhrBpm: Double? = null,
    val fetchedAtEpochMs: Long = 0L,
    val source: RecoverySource = RecoverySource.NONE
)
