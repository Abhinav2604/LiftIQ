package com.healthapp.liftiq.domain.model

data class RoutineSetTemplate(
    val weightKg: Double? = null,
    val reps: Int = 8
)

data class RoutineExercise(
    val exerciseId: String,
    val targetSets: Int = 3,
    val restSeconds: Int = 90,
    val setTemplates: List<RoutineSetTemplate> = emptyList()
) {
    fun resolvedSetTemplates(): List<RoutineSetTemplate> {
        val count = targetSets.coerceIn(1, 15)
        if (setTemplates.size == count) return setTemplates
        val fallback = setTemplates.lastOrNull() ?: RoutineSetTemplate()
        return List(count) { idx -> setTemplates.getOrElse(idx) { fallback } }
    }
}

data class Routine(
    val id: String,
    val name: String,
    val exercises: List<RoutineExercise>,
    val updatedAtEpochMs: Long
)
