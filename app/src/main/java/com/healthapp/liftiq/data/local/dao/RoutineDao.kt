package com.healthapp.liftiq.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RoutineDao {

    @Query("SELECT * FROM routines ORDER BY updatedAtEpochMs DESC")
    abstract fun observeRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routine_exercises ORDER BY routineId ASC, position ASC")
    abstract fun observeAllRoutineExercises(): Flow<List<RoutineExerciseEntity>>

    @Query("SELECT * FROM routines WHERE id = :routineId LIMIT 1")
    abstract suspend fun getRoutineById(routineId: String): RoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRoutineExercises(items: List<RoutineExerciseEntity>)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    abstract suspend fun deleteExercisesForRoutine(routineId: String)

    @Query("DELETE FROM routines WHERE id = :routineId")
    abstract suspend fun deleteRoutine(routineId: String)

    @Transaction
    open suspend fun replaceRoutine(
        routine: RoutineEntity,
        items: List<RoutineExerciseEntity>
    ) {
        insertRoutine(routine)
        deleteExercisesForRoutine(routine.id)
        if (items.isNotEmpty()) {
            insertRoutineExercises(items)
        }
    }

    @Transaction
    open suspend fun deleteRoutineWithExercises(routineId: String) {
        deleteExercisesForRoutine(routineId)
        deleteRoutine(routineId)
    }
}
