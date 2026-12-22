package com.healthapp.liftiq.domain.model

data class WorkoutSession(
    val id: String,
    val title: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long?,
    val routineId: String? = null
) {
    val isActive: Boolean
        get() = endedAtEpochMs == null
}
