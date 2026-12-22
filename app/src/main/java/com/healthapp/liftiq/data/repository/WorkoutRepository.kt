package com.healthapp.liftiq.data.repository

import com.healthapp.liftiq.data.local.dao.ExerciseDao
import com.healthapp.liftiq.data.local.dao.RoutineDao
import com.healthapp.liftiq.data.local.dao.WorkoutSessionDao
import com.healthapp.liftiq.data.local.dao.WorkoutSetDao
import com.healthapp.liftiq.data.local.entity.ExerciseEntity
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSessionEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.Routine
import com.healthapp.liftiq.domain.model.RoutineExercise
import com.healthapp.liftiq.domain.model.TargetMuscle
import com.healthapp.liftiq.domain.model.WorkoutSession
import com.healthapp.liftiq.domain.model.WorkoutSet
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

interface WorkoutRepository {
    fun observeExercises(): Flow<List<Exercise>>
    fun observeActiveSession(): Flow<WorkoutSession?>
    fun observeSetsForSession(sessionId: String): Flow<List<WorkoutSet>>
    fun observeRecentSets(limit: Int = 30): Flow<List<WorkoutSet>>
    fun observeExerciseHistory(exerciseId: String): Flow<List<WorkoutSet>>
    fun observeWeeklySetsByMuscleGroup(
        nowEpochMs: Long = System.currentTimeMillis()
    ): Flow<Map<MuscleGroup, Int>>

    fun observeRoutines(): Flow<List<Routine>>

    suspend fun addCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: String,
        movementPattern: MovementPattern = MovementPattern.OTHER,
        primaryTargets: List<TargetMuscle> = emptyList(),
        instructions: List<String> = emptyList()
    ): Exercise

    suspend fun startSession(
        title: String = "Strength Session",
        nowEpochMs: Long = System.currentTimeMillis(),
        routineId: String? = null
    ): WorkoutSession

    suspend fun finishSession(
        sessionId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): WorkoutSession?

    suspend fun logSet(
        exerciseId: String,
        weightKg: Double,
        reps: Int,
        rpe: Double,
        sessionId: String? = null,
        performedAtEpochMs: Long = System.currentTimeMillis()
    ): WorkoutSet

    suspend fun deleteSet(setId: String)

    suspend fun saveRoutine(
        routineId: String?,
        name: String,
        items: List<RoutineExercise>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Routine

    suspend fun deleteRoutine(routineId: String)
}

class RoomWorkoutRepository(
    private val exerciseDao: ExerciseDao,
    private val workoutSessionDao: WorkoutSessionDao,
    private val workoutSetDao: WorkoutSetDao,
    private val routineDao: RoutineDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : WorkoutRepository {

    override fun observeExercises(): Flow<List<Exercise>> =
        exerciseDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeActiveSession(): Flow<WorkoutSession?> =
        workoutSessionDao.observeActiveSession().map { it?.toDomain() }

    override fun observeSetsForSession(sessionId: String): Flow<List<WorkoutSet>> =
        workoutSetDao.observeForSession(sessionId).map { entities -> entities.map { it.toDomain() } }

    override fun observeRecentSets(limit: Int): Flow<List<WorkoutSet>> =
        workoutSetDao.observeRecent(limit).map { entities -> entities.map { it.toDomain() } }

    override fun observeExerciseHistory(exerciseId: String): Flow<List<WorkoutSet>> =
        workoutSetDao.observeHistoryForExercise(exerciseId).map { entities -> entities.map { it.toDomain() } }

    override fun observeWeeklySetsByMuscleGroup(nowEpochMs: Long): Flow<Map<MuscleGroup, Int>> {
        val sinceEpochMs = nowEpochMs - SEVEN_DAYS_MS
        return workoutSetDao.observeWeeklyCountsByMuscleGroup(
            sinceEpochMs = sinceEpochMs,
            // Use Long.MAX_VALUE so sets logged after the Flow is subscribed appear immediately.
            untilEpochMs = Long.MAX_VALUE
        ).map { counts ->
            val result = MuscleGroup.entries.associateWith { 0 }.toMutableMap()
            counts.forEach { entry ->
                val group = MuscleGroup.entries.firstOrNull { it.name == entry.muscleGroup }
                if (group != null) {
                    result[group] = entry.setCount
                }
            }
            result.toMap()
        }
    }

    override fun observeRoutines(): Flow<List<Routine>> = combine(
        routineDao.observeRoutines(),
        routineDao.observeAllRoutineExercises()
    ) { routines, items ->
        val byRoutine = items.groupBy { it.routineId }
        routines.map { routine ->
            val routineItems = byRoutine[routine.id]
                .orEmpty()
                .sortedBy { it.position }
                .map { RoutineExercise(exerciseId = it.exerciseId, targetSets = it.targetSets) }
            Routine(
                id = routine.id,
                name = routine.name,
                exercises = routineItems,
                updatedAtEpochMs = routine.updatedAtEpochMs
            )
        }
    }

    override suspend fun addCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: String,
        movementPattern: MovementPattern,
        primaryTargets: List<TargetMuscle>,
        instructions: List<String>
    ): Exercise = withContext(ioDispatcher) {
        val cleanedInstructions = instructions
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val exercise = Exercise(
            id = "custom_${UUID.randomUUID()}",
            name = name.trim(),
            muscleGroup = muscleGroup,
            equipment = equipment.trim(),
            isCustom = true,
            movementPattern = movementPattern,
            primaryTargets = primaryTargets,
            instructions = cleanedInstructions
        )
        exerciseDao.insert(ExerciseEntity.fromDomain(exercise))
        exercise
    }

    override suspend fun startSession(
        title: String,
        nowEpochMs: Long,
        routineId: String?
    ): WorkoutSession = withContext(ioDispatcher) {
        val session = WorkoutSession(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifEmpty { "Strength Session" },
            startedAtEpochMs = nowEpochMs,
            endedAtEpochMs = null,
            routineId = routineId
        )
        workoutSessionDao.insert(WorkoutSessionEntity.fromDomain(session))
        session
    }

    override suspend fun finishSession(
        sessionId: String,
        nowEpochMs: Long
    ): WorkoutSession? = withContext(ioDispatcher) {
        val existing = workoutSessionDao.getById(sessionId) ?: return@withContext null
        workoutSessionDao.updateEndedAt(sessionId = sessionId, endedAtEpochMs = nowEpochMs)
        existing.copy(endedAtEpochMs = nowEpochMs).toDomain()
    }

    override suspend fun logSet(
        exerciseId: String,
        weightKg: Double,
        reps: Int,
        rpe: Double,
        sessionId: String?,
        performedAtEpochMs: Long
    ): WorkoutSet = withContext(ioDispatcher) {
        val resolvedSessionId = sessionId
            ?: workoutSessionDao.getActiveSession()?.id
            ?: startSession(nowEpochMs = performedAtEpochMs).id

        val workoutSet = WorkoutSet(
            id = UUID.randomUUID().toString(),
            sessionId = resolvedSessionId,
            exerciseId = exerciseId,
            weightKg = weightKg,
            reps = reps,
            rpe = rpe,
            performedAtEpochMs = performedAtEpochMs
        )
        workoutSetDao.insert(WorkoutSetEntity.fromDomain(workoutSet))
        workoutSet
    }

    override suspend fun deleteSet(setId: String) = withContext(ioDispatcher) {
        workoutSetDao.deleteById(setId)
    }

    override suspend fun saveRoutine(
        routineId: String?,
        name: String,
        items: List<RoutineExercise>,
        nowEpochMs: Long
    ): Routine = withContext(ioDispatcher) {
        val resolvedId = routineId ?: UUID.randomUUID().toString()
        val existing = routineId?.let { routineDao.getRoutineById(it) }
        val trimmedName = name.trim()
        val routineEntity = RoutineEntity(
            id = resolvedId,
            name = trimmedName,
            createdAtEpochMs = existing?.createdAtEpochMs ?: nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
        val exerciseEntities = items.mapIndexed { index, item ->
            RoutineExerciseEntity(
                routineId = resolvedId,
                position = index,
                exerciseId = item.exerciseId,
                targetSets = item.targetSets.coerceIn(1, 10)
            )
        }
        routineDao.replaceRoutine(routineEntity, exerciseEntities)
        Routine(
            id = resolvedId,
            name = trimmedName,
            exercises = items,
            updatedAtEpochMs = nowEpochMs
        )
    }

    override suspend fun deleteRoutine(routineId: String) = withContext(ioDispatcher) {
        routineDao.deleteRoutineWithExercises(routineId)
    }

    companion object {
        private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
