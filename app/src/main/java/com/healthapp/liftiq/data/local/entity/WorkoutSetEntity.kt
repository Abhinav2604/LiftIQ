package com.healthapp.liftiq.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.healthapp.liftiq.domain.model.WorkoutSet

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["exerciseId"]),
        Index(value = ["performedAtEpochMs"]),
        Index(value = ["sessionId", "performedAtEpochMs"]),
        Index(value = ["exerciseId", "performedAtEpochMs"])
    ]
)
data class WorkoutSetEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val exerciseId: String,
    val weightKg: Double,
    val reps: Int,
    val rpe: Double,
    val performedAtEpochMs: Long
) {
    fun toDomain(): WorkoutSet = WorkoutSet(
        id = id,
        sessionId = sessionId,
        exerciseId = exerciseId,
        weightKg = weightKg,
        reps = reps,
        rpe = rpe,
        performedAtEpochMs = performedAtEpochMs
    )

    companion object {
        fun fromDomain(set: WorkoutSet): WorkoutSetEntity = WorkoutSetEntity(
            id = set.id,
            sessionId = set.sessionId,
            exerciseId = set.exerciseId,
            weightKg = set.weightKg,
            reps = set.reps,
            rpe = set.rpe,
            performedAtEpochMs = set.performedAtEpochMs
        )
    }
}
