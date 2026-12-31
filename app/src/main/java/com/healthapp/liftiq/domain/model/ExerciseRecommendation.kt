package com.healthapp.liftiq.domain.model

enum class ReadinessState {
    OPTIMAL,
    MODERATE,
    FATIGUED,
    UNKNOWN
}

data class ExerciseRecommendation(
    val suggestedWeightKg: Double,
    val suggestedReps: Int,
    val isJunkVolumeWarning: Boolean,
    val readinessState: ReadinessState,
    val rationale: String,
    val goal: TrainingGoal = TrainingGoal.HYPERTROPHY,
    val weightUnit: WeightUnit = WeightUnit.KG
)
