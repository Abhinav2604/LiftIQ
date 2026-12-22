package com.healthapp.liftiq.domain.model

data class WorkoutSet(
    val id: String,
    val sessionId: String,
    val exerciseId: String,
    val weightKg: Double,
    val reps: Int,
    val rpe: Double,
    val performedAtEpochMs: Long
) {
    val estimatedOneRepMax: Double
        get() = if (weightKg > 0.0 && reps > 0) weightKg * (1.0 + reps / 30.0) else 0.0
}
