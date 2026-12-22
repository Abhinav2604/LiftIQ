package com.healthapp.liftiq.data.backup

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.healthapp.liftiq.data.local.entity.ExerciseEntity
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSessionEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity

/**
 * Backup-specific DAO. Always uses @Upsert (INSERT ... ON CONFLICT DO UPDATE) rather than
 * OnConflictStrategy.REPLACE so SQLite never fires ON DELETE CASCADE on workout_sets.
 */
@Dao
interface BackupDao {

    @Query("SELECT * FROM exercises ORDER BY id ASC")
    suspend fun getAllExercises(): List<ExerciseEntity>

    @Query("SELECT * FROM routines ORDER BY id ASC")
    suspend fun getAllRoutines(): List<RoutineEntity>

    @Query("SELECT * FROM routine_exercises ORDER BY routineId ASC, position ASC")
    suspend fun getAllRoutineExercises(): List<RoutineExerciseEntity>

    @Query("SELECT * FROM workout_sessions ORDER BY startedAtEpochMs ASC, id ASC")
    suspend fun getAllSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sets ORDER BY performedAtEpochMs ASC, id ASC")
    suspend fun getAllSets(): List<WorkoutSetEntity>

    @Upsert
    suspend fun upsertExercises(exercises: List<ExerciseEntity>)

    @Upsert
    suspend fun upsertRoutines(routines: List<RoutineEntity>)

    @Upsert
    suspend fun upsertRoutineExercises(items: List<RoutineExerciseEntity>)

    @Upsert
    suspend fun upsertSessions(sessions: List<WorkoutSessionEntity>)

    @Upsert
    suspend fun upsertSets(sets: List<WorkoutSetEntity>)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun deleteRoutineExercisesForRoutine(routineId: String)

    @Query("DELETE FROM workout_sets")
    suspend fun deleteAllWorkoutSets()

    @Query("DELETE FROM routine_exercises")
    suspend fun deleteAllRoutineExercises()

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAllWorkoutSessions()

    @Query("DELETE FROM exercises WHERE isCustom = 1")
    suspend fun deleteCustomExercises()

    @Query("UPDATE workout_sessions SET endedAtEpochMs = :endedAtEpochMs WHERE id = :sessionId")
    suspend fun updateSessionEndedAt(sessionId: String, endedAtEpochMs: Long)
}
