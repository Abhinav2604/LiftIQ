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

data class CompletedWorkout(
    val session: WorkoutSession,
    val sets: List<WorkoutSet>
) {
    val totalSets: Int get() = sets.size
    val totalVolumeKg: Double get() = sets.sumOf { it.weightKg * it.reps }
    val durationMs: Long get() = ((session.endedAtEpochMs ?: session.startedAtEpochMs) - session.startedAtEpochMs).coerceAtLeast(0L)
}
