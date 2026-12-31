package com.healthapp.liftiq.domain.model

enum class TrainingGoal(
    val displayName: String,
    val shortLabel: String,
    val subtitle: String,
    val minTargetReps: Int,
    val maxTargetReps: Int,
    val defaultWeeklyJunkThreshold: Int,
    val fatiguedWeeklyJunkThreshold: Int,
    val progressionRpeCeiling: Double,
    val moderateProgressionRpeCeiling: Double
) {
    HYPERTROPHY(
        displayName = "Hypertrophy",
        shortLabel = "Hypertrophy",
        subtitle = "8–10 reps · Muscle growth & double progression",
        minTargetReps = 8,
        maxTargetReps = 10,
        defaultWeeklyJunkThreshold = 16,
        fatiguedWeeklyJunkThreshold = 14,
        progressionRpeCeiling = 8.5,
        moderateProgressionRpeCeiling = 8.0
    ),
    STRENGTH(
        displayName = "Strength",
        shortLabel = "Strength",
        subtitle = "4–6 reps · Prioritize heavier loads",
        minTargetReps = 4,
        maxTargetReps = 6,
        defaultWeeklyJunkThreshold = 12,
        fatiguedWeeklyJunkThreshold = 10,
        progressionRpeCeiling = 8.5,
        moderateProgressionRpeCeiling = 8.0
    ),
    MAINTAIN(
        displayName = "Maintain",
        shortLabel = "Maintain",
        subtitle = "Hold current load & reps · Low fatigue",
        minTargetReps = 6,
        maxTargetReps = 10,
        defaultWeeklyJunkThreshold = 10,
        fatiguedWeeklyJunkThreshold = 8,
        progressionRpeCeiling = 8.0,
        moderateProgressionRpeCeiling = 7.5
    );

    companion object {
        fun fromNameOrDefault(name: String?): TrainingGoal =
            entries.firstOrNull { it.name == name } ?: HYPERTROPHY
    }
}
