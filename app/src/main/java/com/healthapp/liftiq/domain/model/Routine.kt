package com.healthapp.liftiq.domain.model

data class RoutineExercise(
    val exerciseId: String,
    val targetSets: Int = 3
)

data class Routine(
    val id: String,
    val name: String,
    val exercises: List<RoutineExercise>,
    val updatedAtEpochMs: Long
)
