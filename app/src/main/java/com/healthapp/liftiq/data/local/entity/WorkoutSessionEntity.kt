package com.healthapp.liftiq.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.healthapp.liftiq.domain.model.WorkoutSession

@Entity(
    tableName = "workout_sessions",
    indices = [
        Index(value = ["endedAtEpochMs", "startedAtEpochMs"])
    ]
)
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long?,
    val routineId: String?
) {
    fun toDomain(): WorkoutSession = WorkoutSession(
        id = id,
        title = title,
        startedAtEpochMs = startedAtEpochMs,
        endedAtEpochMs = endedAtEpochMs,
        routineId = routineId
    )

    companion object {
        fun fromDomain(session: WorkoutSession): WorkoutSessionEntity = WorkoutSessionEntity(
            id = session.id,
            title = session.title,
            startedAtEpochMs = session.startedAtEpochMs,
            endedAtEpochMs = session.endedAtEpochMs,
            routineId = session.routineId
        )
    }
}
