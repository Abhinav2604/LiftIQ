package com.healthapp.liftiq.domain.model

enum class MuscleGroup(val displayName: String) {
    CHEST("Chest"),
    BACK("Back"),
    LEGS("Legs"),
    SHOULDERS("Shoulders"),
    ARMS("Arms"),
    CORE("Core")
}

data class Exercise(
    val id: String,
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: String,
    val isCustom: Boolean = false,
    val movementPattern: MovementPattern = MovementPattern.OTHER,
    val primaryTargets: List<TargetMuscle> = emptyList(),
    val secondaryTargets: List<TargetMuscle> = emptyList(),
    val emphasis: String = "",
    /** Brief, ordered how-to steps (setup → execution → key cue). Empty when unknown. */
    val instructions: List<String> = emptyList(),
    val parentExerciseId: String? = null,
    val variationLabel: String? = null
) {
    val isVariation: Boolean get() = parentExerciseId != null
    val baseExerciseId: String get() = parentExerciseId ?: id
}
