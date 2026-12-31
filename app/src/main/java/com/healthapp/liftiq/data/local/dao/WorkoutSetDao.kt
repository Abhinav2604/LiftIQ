package com.healthapp.liftiq.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

data class MuscleGroupSetCount(
    val muscleGroup: String,
    val setCount: Int
)

data class ExerciseSetCount(
    val exerciseId: String,
    val setCount: Int
)

data class MuscleGroupSetTimestamp(
    val muscleGroup: String,
    val performedAtEpochMs: Long
)

@Dao
interface WorkoutSetDao {
    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY performedAtEpochMs ASC")
    fun observeForSession(sessionId: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets ORDER BY performedAtEpochMs ASC")
    fun observeAllSets(): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets ORDER BY performedAtEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE exerciseId = :exerciseId ORDER BY performedAtEpochMs ASC")
    fun observeHistoryForExercise(exerciseId: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT exerciseId, COUNT(*) AS setCount FROM workout_sets GROUP BY exerciseId")
    fun observeExerciseSetCounts(): Flow<List<ExerciseSetCount>>

    @Query(
        """
        SELECT e.muscleGroup AS muscleGroup, COUNT(ws.id) AS setCount
        FROM workout_sets ws
        INNER JOIN exercises e ON ws.exerciseId = e.id
        WHERE ws.performedAtEpochMs >= :sinceEpochMs AND ws.performedAtEpochMs <= :untilEpochMs
        GROUP BY e.muscleGroup
        """
    )
    fun observeWeeklyCountsByMuscleGroup(
        sinceEpochMs: Long,
        untilEpochMs: Long
    ): Flow<List<MuscleGroupSetCount>>

    @Query(
        """
        SELECT e.muscleGroup AS muscleGroup, ws.performedAtEpochMs AS performedAtEpochMs
        FROM workout_sets ws
        INNER JOIN exercises e ON ws.exerciseId = e.id
        WHERE ws.performedAtEpochMs >= :sinceEpochMs
        """
    )
    fun observeSetTimestampsByMuscleGroupSince(
        sinceEpochMs: Long
    ): Flow<List<MuscleGroupSetTimestamp>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(set: WorkoutSetEntity)

    @Query("UPDATE workout_sets SET weightKg = :weightKg, reps = :reps, rpe = :rpe WHERE id = :setId")
    suspend fun updateSet(setId: String, weightKg: Double, reps: Int, rpe: Double)

    @Query("DELETE FROM workout_sets WHERE id = :setId")
    suspend fun deleteById(setId: String)
}
