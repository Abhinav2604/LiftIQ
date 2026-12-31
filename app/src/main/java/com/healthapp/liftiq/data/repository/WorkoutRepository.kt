package com.healthapp.liftiq.data.repository

import androidx.room.withTransaction
import com.healthapp.liftiq.data.local.LiftIqDatabase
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

interface WorkoutRepository {
    fun observeExercises(): Flow<List<Exercise>>
    fun observeActiveSession(): Flow<WorkoutSession?>
    fun observeCompletedSessions(): Flow<List<WorkoutSession>> = flowOf(emptyList())
    fun observeSetsForSession(sessionId: String): Flow<List<WorkoutSet>>
    fun observeAllSets(): Flow<List<WorkoutSet>> = flowOf(emptyList())
    fun observeRecentSets(limit: Int = 30): Flow<List<WorkoutSet>>
    fun observeExerciseHistory(exerciseId: String): Flow<List<WorkoutSet>>
    fun observeExerciseSetCounts(): Flow<Map<String, Int>> = flowOf(emptyMap())
    fun observeWeeklySetsByMuscleGroup(
        nowEpochMs: Long = System.currentTimeMillis()
    ): Flow<Map<MuscleGroup, Int>>
    fun observeRollingWeeklySetsByMuscleGroup(
        clockMs: () -> Long = System::currentTimeMillis
    ): Flow<Map<MuscleGroup, Int>> = observeWeeklySetsByMuscleGroup(clockMs())
    fun refreshWeeklyWindow() = Unit

    fun observeRoutines(): Flow<List<Routine>>

    suspend fun addCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: String,
        movementPattern: MovementPattern = MovementPattern.OTHER,
        primaryTargets: List<TargetMuscle> = emptyList(),
        emphasis: String = "",
        instructions: List<String> = emptyList(),
        parentExerciseId: String? = null,
        variationLabel: String? = null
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

    suspend fun discardActiveSession() = Unit

    suspend fun deleteSession(sessionId: String) = Unit

    suspend fun logSet(
        exerciseId: String,
        weightKg: Double,
        reps: Int,
        rpe: Double,
        sessionId: String? = null,
        performedAtEpochMs: Long = System.currentTimeMillis()
    ): WorkoutSet

    suspend fun updateSet(setId: String, weightKg: Double, reps: Int, rpe: Double) = Unit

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
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val database: LiftIqDatabase? = null
) : WorkoutRepository {

    private val sessionWriteMutex = Mutex()
    private val weeklyWindowTrigger = MutableStateFlow(0L)

    override fun observeExercises(): Flow<List<Exercise>> =
        exerciseDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeActiveSession(): Flow<WorkoutSession?> =
        workoutSessionDao.observeActiveSession().map { it?.toDomain() }

    override fun observeCompletedSessions(): Flow<List<WorkoutSession>> =
        workoutSessionDao.observeCompletedSessions().map { entities -> entities.map { it.toDomain() } }

    override fun observeSetsForSession(sessionId: String): Flow<List<WorkoutSet>> =
        workoutSetDao.observeForSession(sessionId).map { entities -> entities.map { it.toDomain() } }

    override fun observeAllSets(): Flow<List<WorkoutSet>> =
        workoutSetDao.observeAllSets().map { entities -> entities.map { it.toDomain() } }

    override fun observeRecentSets(limit: Int): Flow<List<WorkoutSet>> =
        workoutSetDao.observeRecent(limit).map { entities -> entities.map { it.toDomain() } }

    override fun observeExerciseHistory(exerciseId: String): Flow<List<WorkoutSet>> =
        workoutSetDao.observeHistoryForExercise(exerciseId).map { entities -> entities.map { it.toDomain() } }

    override fun observeExerciseSetCounts(): Flow<Map<String, Int>> =
        workoutSetDao.observeExerciseSetCounts().map { rows ->
            rows.associate { it.exerciseId to it.setCount }
        }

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

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeRollingWeeklySetsByMuscleGroup(
        clockMs: () -> Long
    ): Flow<Map<MuscleGroup, Int>> = weeklyWindowTrigger.flatMapLatest {
        val initialSince = clockMs() - SEVEN_DAYS_MS
        workoutSetDao.observeSetTimestampsByMuscleGroupSince(initialSince).map { rows ->
            val cutoff = clockMs() - SEVEN_DAYS_MS
            val result = MuscleGroup.entries.associateWith { 0 }.toMutableMap()
            rows.forEach { entry ->
                if (entry.performedAtEpochMs >= cutoff) {
                    val group = MuscleGroup.entries.firstOrNull { it.name == entry.muscleGroup }
                    if (group != null) {
                        result[group] = (result[group] ?: 0) + 1
                    }
                }
            }
            result.toMap()
        }
    }

    override fun refreshWeeklyWindow() {
        weeklyWindowTrigger.value = weeklyWindowTrigger.value + 1L
    }

    override fun observeRoutines(): Flow<List<Routine>> = combine(
        routineDao.observeRoutines(),
        routineDao.observeAllRoutineExercises()
    ) { routines, items ->
        // SQL orders routine_exercises by routineId ASC, position ASC; groupBy preserves that order.
        val byRoutine = items.groupBy { it.routineId }
        routines.map { routine ->
            val routineItems = byRoutine[routine.id]
                .orEmpty()
                .map {
                    RoutineExercise(
                        exerciseId = it.exerciseId,
                        targetSets = it.targetSets,
                        restSeconds = it.restSeconds,
                        setTemplates = RoutineExerciseEntity.decodeSetTemplates(it.setTemplatesJson)
                    )
                }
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
        emphasis: String,
        instructions: List<String>,
        parentExerciseId: String?,
        variationLabel: String?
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
            emphasis = emphasis.trim(),
            instructions = cleanedInstructions,
            parentExerciseId = parentExerciseId?.trim()?.ifEmpty { null },
            variationLabel = variationLabel?.trim()?.ifEmpty { null }
        )
        exerciseDao.insert(ExerciseEntity.fromDomain(exercise))
        exercise
    }

    override suspend fun startSession(
        title: String,
        nowEpochMs: Long,
        routineId: String?
    ): WorkoutSession = withContext(ioDispatcher) {
        sessionWriteMutex.withLock {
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
    }

    override suspend fun finishSession(
        sessionId: String,
        nowEpochMs: Long
    ): WorkoutSession? = withContext(ioDispatcher) {
        sessionWriteMutex.withLock {
            val existing = workoutSessionDao.getById(sessionId) ?: return@withLock null
            workoutSessionDao.updateEndedAt(sessionId = sessionId, endedAtEpochMs = nowEpochMs)
            existing.copy(endedAtEpochMs = nowEpochMs).toDomain()
        }
    }

    override suspend fun discardActiveSession() = withContext(ioDispatcher) {
        sessionWriteMutex.withLock {
            val discardBlock: suspend () -> Unit = {
                val active = workoutSessionDao.getActiveSession()
                if (active != null) {
                    workoutSessionDao.deleteById(active.id)
                }
            }
            if (database != null) {
                database.withTransaction { discardBlock() }
            } else {
                discardBlock()
            }
        }
    }

    override suspend fun deleteSession(sessionId: String) = withContext(ioDispatcher) {
        sessionWriteMutex.withLock {
            val deleteBlock: suspend () -> Unit = {
                workoutSessionDao.deleteById(sessionId)
            }
            if (database != null) {
                database.withTransaction { deleteBlock() }
            } else {
                deleteBlock()
            }
        }
    }

    override suspend fun logSet(
        exerciseId: String,
        weightKg: Double,
        reps: Int,
        rpe: Double,
        sessionId: String?,
        performedAtEpochMs: Long
    ): WorkoutSet = withContext(ioDispatcher) {
        sessionWriteMutex.withLock {
            val insertBlock: suspend () -> WorkoutSet = {
                val resolvedSessionId = sessionId
                    ?: workoutSessionDao.getActiveSession()?.id
                    ?: run {
                        val session = WorkoutSession(
                            id = UUID.randomUUID().toString(),
                            title = "Strength Session",
                            startedAtEpochMs = performedAtEpochMs,
                            endedAtEpochMs = null,
                            routineId = null
                        )
                        workoutSessionDao.insert(WorkoutSessionEntity.fromDomain(session))
                        session.id
                    }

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
            if (database != null) {
                database.withTransaction { insertBlock() }
            } else {
                insertBlock()
            }
        }
    }

    override suspend fun updateSet(setId: String, weightKg: Double, reps: Int, rpe: Double) =
        withContext(ioDispatcher) {
            workoutSetDao.updateSet(setId = setId, weightKg = weightKg, reps = reps, rpe = rpe)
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
        val normalizedItems = items.map { item ->
            val clamped = item.copy(
                targetSets = item.targetSets.coerceIn(1, 15),
                restSeconds = item.restSeconds.coerceIn(15, 600)
            )
            if (clamped.setTemplates.isNotEmpty()) {
                clamped.copy(setTemplates = clamped.resolvedSetTemplates())
            } else {
                clamped
            }
        }
        val exerciseEntities = normalizedItems.mapIndexed { index, item ->
            RoutineExerciseEntity(
                routineId = resolvedId,
                position = index,
                exerciseId = item.exerciseId,
                targetSets = item.targetSets,
                restSeconds = item.restSeconds,
                setTemplatesJson = RoutineExerciseEntity.encodeSetTemplates(item.setTemplates)
            )
        }
        routineDao.replaceRoutine(routineEntity, exerciseEntities)
        Routine(
            id = resolvedId,
            name = trimmedName,
            exercises = normalizedItems,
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
