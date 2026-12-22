package com.healthapp.liftiq.data.local.entity

import androidx.room.Entity

@Entity(
    tableName = "routine_exercises",
    primaryKeys = ["routineId", "position"]
)
data class RoutineExerciseEntity(
    val routineId: String,
    val position: Int,
    val exerciseId: String,
    val targetSets: Int
)
