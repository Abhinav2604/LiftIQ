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

@Dao
interface WorkoutSetDao {
    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY performedAtEpochMs ASC")
    fun observeForSession(sessionId: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets ORDER BY performedAtEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE exerciseId = :exerciseId ORDER BY performedAtEpochMs ASC")
    fun observeHistoryForExercise(exerciseId: String): Flow<List<WorkoutSetEntity>>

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(set: WorkoutSetEntity)

    @Query("DELETE FROM workout_sets WHERE id = :setId")
    suspend fun deleteById(setId: String)
}
