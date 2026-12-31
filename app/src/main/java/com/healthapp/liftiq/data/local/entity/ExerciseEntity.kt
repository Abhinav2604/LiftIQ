package com.healthapp.liftiq.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.TargetMuscle

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val isCustom: Boolean,
    val movementPattern: String?,
    val primaryTargets: String?,
    val secondaryTargets: String?,
    val emphasis: String?,
    val instructions: String? = null,
    val parentExerciseId: String? = null,
    val variationLabel: String? = null
) {
    fun toDomain(): Exercise = Exercise(
        id = id,
        name = name,
        muscleGroup = MuscleGroup.entries.firstOrNull { it.name == muscleGroup } ?: MuscleGroup.CORE,
        equipment = equipment,
        isCustom = isCustom,
        movementPattern = movementPattern?.let { raw ->
            MovementPattern.entries.firstOrNull { it.name == raw }
        } ?: MovementPattern.OTHER,
        primaryTargets = parseTargets(primaryTargets),
        secondaryTargets = parseTargets(secondaryTargets),
        emphasis = emphasis.orEmpty(),
        instructions = decodeInstructions(instructions),
        parentExerciseId = parentExerciseId?.trim()?.ifEmpty { null },
        variationLabel = variationLabel?.trim()?.ifEmpty { null }
    )

    companion object {
        fun fromDomain(exercise: Exercise): ExerciseEntity = ExerciseEntity(
            id = exercise.id,
            name = exercise.name,
            muscleGroup = exercise.muscleGroup.name,
            equipment = exercise.equipment,
            isCustom = exercise.isCustom,
            movementPattern = exercise.movementPattern.name,
            primaryTargets = exercise.primaryTargets.joinToString(",") { it.name },
            secondaryTargets = exercise.secondaryTargets.joinToString(",") { it.name },
            emphasis = exercise.emphasis,
            instructions = encodeInstructions(exercise.instructions),
            parentExerciseId = exercise.parentExerciseId?.trim()?.ifEmpty { null },
            variationLabel = exercise.variationLabel?.trim()?.ifEmpty { null }
        )

        /** Steps are stored newline-separated; newlines inside a step are flattened to spaces. */
        fun encodeInstructions(steps: List<String>): String =
            steps.map { it.replace('\n', ' ').trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n")

        fun decodeInstructions(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        }

        private fun parseTargets(raw: String?): List<TargetMuscle> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapNotNull { name -> TargetMuscle.entries.firstOrNull { it.name == name } }
        }
    }
}
