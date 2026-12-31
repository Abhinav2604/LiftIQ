package com.healthapp.liftiq.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.healthapp.liftiq.AppContainer
import com.healthapp.liftiq.data.ai.CoachDownloadProgress
import com.healthapp.liftiq.data.ai.CoachModelStatus
import com.healthapp.liftiq.data.ai.CoachResult
import com.healthapp.liftiq.data.ai.OnDeviceCoachService
import com.healthapp.liftiq.data.backup.BackupException
import com.healthapp.liftiq.data.backup.BackupPreview
import com.healthapp.liftiq.data.backup.DataBackupService
import com.healthapp.liftiq.data.backup.ImportMode
import com.healthapp.liftiq.ui.components.formatBackupCountsSummary
import com.healthapp.liftiq.ui.components.formatDisplayNumber
import com.healthapp.liftiq.ui.components.formatWeightWithUnit
import com.healthapp.liftiq.data.health.HealthDataSource
import com.healthapp.liftiq.data.health.HealthSdkStatus
import com.healthapp.liftiq.data.health.RecoveryRepository
import com.healthapp.liftiq.data.preferences.InMemoryThemePreferenceStore
import com.healthapp.liftiq.data.preferences.InMemoryTrainingGoalPreferenceStore
import com.healthapp.liftiq.data.preferences.InMemoryWeightUnitPreferenceStore
import com.healthapp.liftiq.data.preferences.ThemePreferenceStore
import com.healthapp.liftiq.data.preferences.TrainingGoalPreferenceStore
import com.healthapp.liftiq.data.preferences.WeightUnitPreferenceStore
import com.healthapp.liftiq.data.repository.WorkoutRepository
import com.healthapp.liftiq.data.timer.RestTimerManager
import com.healthapp.liftiq.data.timer.RestTimerNotifier
import com.healthapp.liftiq.data.timer.RestTimerState
import com.healthapp.liftiq.domain.model.CompletedWorkout
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.Routine
import com.healthapp.liftiq.domain.model.RoutineExercise
import com.healthapp.liftiq.domain.model.RoutineSetTemplate
import com.healthapp.liftiq.domain.model.TargetMuscle
import com.healthapp.liftiq.domain.model.TrainingGoal
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSession
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.domain.usecase.WorkoutRecommendationEngine
import com.healthapp.liftiq.ui.theme.LiftIqPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.roundToInt

data class CoachUiState(
    val modelStatus: CoachModelStatus = CoachModelStatus.UNAVAILABLE,
    val isGenerating: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadBytes: Long = 0L,
    val latestResult: CoachResult? = null,
    val errorMessage: String? = null
)

data class PendingBackupImport(
    val uriString: String,
    val preview: BackupPreview
)

data class LiftIqUiState(
    val selectedPalette: LiftIqPalette = LiftIqPalette.VOLT_LIME,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val trainingGoal: TrainingGoal = TrainingGoal.HYPERTROPHY,
    val exercises: List<Exercise> = emptyList(),
    val selectedExerciseId: String? = null,
    val selectedExercise: Exercise? = null,
    val activeSession: WorkoutSession? = null,
    val sessionSets: List<WorkoutSet> = emptyList(),
    val completedWorkouts: List<CompletedWorkout> = emptyList(),
    val allSets: List<WorkoutSet> = emptyList(),
    val lastSessionSetsByExercise: Map<String, List<WorkoutSet>> = emptyMap(),
    val activeWorkoutExerciseIds: List<String> = emptyList(),
    val activeExerciseRestSeconds: Map<String, Int> = emptyMap(),
    val isActiveWorkoutMinimized: Boolean = false,
    val recentSets: List<WorkoutSet> = emptyList(),
    val exerciseSetCounts: Map<String, Int> = emptyMap(),
    val selectedExerciseHistory: List<WorkoutSet> = emptyList(),
    val weeklySetsByMuscleGroup: Map<MuscleGroup, Int> = MuscleGroup.entries.associateWith { 0 },
    val routines: List<Routine> = emptyList(),
    val activeRoutine: Routine? = null,
    val recovery: RecoveryMetrics = RecoveryMetrics(),
    val healthSdkStatus: HealthSdkStatus = HealthSdkStatus.UNAVAILABLE,
    val hasHealthPermissions: Boolean = false,
    val canWriteHealthWorkouts: Boolean = false,
    val canReadHealthRecovery: Boolean = false,
    val isManualOverrideActive: Boolean = false,
    val recommendation: ExerciseRecommendation = ExerciseRecommendation(
        suggestedWeightKg = 0.0,
        suggestedReps = 8,
        isJunkVolumeWarning = false,
        readinessState = ReadinessState.UNKNOWN,
        rationale = "Select an exercise and log a baseline set to unlock personalized progression."
    ),
    val recommendationsByExercise: Map<String, ExerciseRecommendation> = emptyMap(),
    val coachUiState: CoachUiState = CoachUiState(),
    val coachResultsByExercise: Map<String, CoachResult> = emptyMap(),
    val coachGeneratingExerciseId: String? = null,
    val defaultRestSeconds: Int = 90,
    val hasNotificationPermission: Boolean = false,
    val canPostPromotedNotifications: Boolean = false,
    val dataTransferInProgress: Boolean = false,
    val pendingImport: PendingBackupImport? = null,
    val snackbarMessage: String? = null
) {
    val effectiveWeeklyJunkThreshold: Int
        get() = if (recommendation.readinessState == ReadinessState.FATIGUED) {
            trainingGoal.fatiguedWeeklyJunkThreshold
        } else {
            trainingGoal.defaultWeeklyJunkThreshold
        }

    fun loggedSetCount(exerciseId: String): Int = exerciseSetCounts[exerciseId] ?: 0
}

private data class LocalMetaState(
    val selectedExerciseId: String? = null,
    val activeWorkoutExerciseIds: List<String> = emptyList(),
    val activeExerciseRestSeconds: Map<String, Int> = emptyMap(),
    val isActiveWorkoutMinimized: Boolean = false,
    val defaultRestSeconds: Int = 90,
    val hasNotificationPermission: Boolean = false,
    val canPostPromotedNotifications: Boolean = false,
    val dataTransferInProgress: Boolean = false,
    val pendingImport: PendingBackupImport? = null,
    val snackbarMessage: String? = null,
    val coachUiState: CoachUiState = CoachUiState(),
    val coachResultsByExercise: Map<String, CoachResult> = emptyMap(),
    val coachGeneratingExerciseId: String? = null
)

private data class MetaAndSettingsSlice(
    val meta: LocalMetaState,
    val routines: List<Routine>,
    val selectedPalette: LiftIqPalette,
    val weightUnit: WeightUnit,
    val trainingGoal: TrainingGoal
)

private data class WorkoutSlice(
    val exercises: List<Exercise>,
    val activeSession: WorkoutSession?,
    val sessionSets: List<WorkoutSet>,
    val completedSessions: List<WorkoutSession>,
    val allSets: List<WorkoutSet>,
    val recentSets: List<WorkoutSet>,
    val exerciseSetCounts: Map<String, Int>,
    val weeklySetsByMuscleGroup: Map<MuscleGroup, Int>
)

private data class RecoverySlice(
    val metrics: RecoveryMetrics,
    val sdkStatus: HealthSdkStatus,
    val hasAllPermissions: Boolean,
    val canWriteExercise: Boolean,
    val canReadRecovery: Boolean,
    val isManualOverrideActive: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class LiftIqViewModel(
    private val workoutRepository: WorkoutRepository,
    private val recoveryRepository: RecoveryRepository,
    private val recommendationEngine: WorkoutRecommendationEngine,
    private val onDeviceCoachService: OnDeviceCoachService,
    private val restTimerManager: RestTimerManager,
    private val healthDataSource: HealthDataSource,
    private val restTimerNotifier: RestTimerNotifier,
    private val dataBackupService: DataBackupService,
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val themePreferenceStore: ThemePreferenceStore = InMemoryThemePreferenceStore(),
    private val weightUnitStore: WeightUnitPreferenceStore = InMemoryWeightUnitPreferenceStore(),
    private val trainingGoalStore: TrainingGoalPreferenceStore = InMemoryTrainingGoalPreferenceStore()
) : ViewModel() {

    val restTimerState: StateFlow<RestTimerState> = restTimerManager.state

    private val weightUnitFlow = MutableStateFlow(weightUnitStore.load())
    private val trainingGoalFlow = MutableStateFlow(trainingGoalStore.load())

    private val localMetaState = MutableStateFlow(
        LocalMetaState(
            hasNotificationPermission = restTimerNotifier.hasPostNotificationPermission(),
            canPostPromotedNotifications = restTimerNotifier.canPostPromotedNotifications()
        )
    )

    private var downloadJob: Job? = null
    private val isFinishingSession = AtomicBoolean(false)

    val requiredHealthPermissions: Set<String>
        get() = healthDataSource.requiredPermissions()

    private val activeSessionFlow = workoutRepository.observeActiveSession()

    private val sessionSetsFlow = activeSessionFlow
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { sessionId ->
            if (sessionId == null) {
                flowOf(null to emptyList())
            } else {
                workoutRepository.observeSetsForSession(sessionId).map { sets ->
                    sessionId to sets
                }
            }
        }

    private val exercisesFlow = workoutRepository.observeExercises()

    private val routinesFlow = workoutRepository.observeRoutines()

    private val metaAndRoutinesFlow = combine(
        localMetaState,
        routinesFlow,
        themePreferenceStore.selectedPalette,
        weightUnitFlow,
        trainingGoalFlow
    ) { meta, routines, selectedPalette, weightUnit, trainingGoal ->
        MetaAndSettingsSlice(
            meta = meta,
            routines = routines,
            selectedPalette = selectedPalette,
            weightUnit = weightUnit,
            trainingGoal = trainingGoal
        )
    }

    private val effectiveExerciseIdFlow = combine(
        exercisesFlow,
        localMetaState.map { it.selectedExerciseId }.distinctUntilChanged()
    ) { exercises, explicitId ->
        if (explicitId != null && exercises.any { it.id == explicitId }) {
            explicitId
        } else {
            exercises.firstOrNull()?.id
        }
    }.distinctUntilChanged()

    private val selectedExerciseHistoryFlow = effectiveExerciseIdFlow.flatMapLatest { exerciseId ->
        if (exerciseId == null) {
            flowOf(null to emptyList())
        } else {
            workoutRepository.observeExerciseHistory(exerciseId).map { history ->
                exerciseId to history
            }
        }
    }

    private val completedAndAllSetsFlow = combine(
        workoutRepository.observeCompletedSessions(),
        workoutRepository.observeAllSets()
    ) { completedSessions, allSets ->
        completedSessions to allSets
    }

    private val workoutSliceFlow = combine(
        combine(exercisesFlow, activeSessionFlow, sessionSetsFlow) { exercises, activeSession, sessionSetsPair ->
            Triple(exercises, activeSession, sessionSetsPair)
        },
        combine(
            workoutRepository.observeRecentSets(limit = 100),
            workoutRepository.observeExerciseSetCounts(),
            workoutRepository.observeRollingWeeklySetsByMuscleGroup()
        ) { recentSets, exerciseSetCounts, weeklySets ->
            Triple(recentSets, exerciseSetCounts, weeklySets)
        },
        completedAndAllSetsFlow
    ) { (exercises, activeSession, sessionSetsPair), (recentSets, exerciseSetCounts, weeklySets), (completedSessions, allSets) ->
        val sessionSets = if (sessionSetsPair.first == activeSession?.id) {
            sessionSetsPair.second
        } else {
            emptyList()
        }
        WorkoutSlice(
            exercises = exercises,
            activeSession = activeSession,
            sessionSets = sessionSets,
            completedSessions = completedSessions,
            allSets = allSets,
            recentSets = recentSets,
            exerciseSetCounts = exerciseSetCounts,
            weeklySetsByMuscleGroup = weeklySets
        )
    }

    private val recoverySliceFlow = combine(
        combine(
            recoveryRepository.metrics,
            recoveryRepository.sdkStatus,
            recoveryRepository.hasAllPermissions
        ) { metrics, sdkStatus, hasPermissions ->
            Triple(metrics, sdkStatus, hasPermissions)
        },
        combine(
            recoveryRepository.canWriteExercise,
            recoveryRepository.canReadRecovery,
            recoveryRepository.isManualOverrideActive
        ) { canWrite, canRead, isManualOverride ->
            Triple(canWrite, canRead, isManualOverride)
        }
    ) { (metrics, sdkStatus, hasPermissions), (canWrite, canRead, isManualOverride) ->
        RecoverySlice(
            metrics = metrics,
            sdkStatus = sdkStatus,
            hasAllPermissions = hasPermissions,
            canWriteExercise = canWrite,
            canReadRecovery = canRead,
            isManualOverrideActive = isManualOverride
        )
    }

    val uiState: StateFlow<LiftIqUiState> = combine(
        workoutSliceFlow,
        selectedExerciseHistoryFlow,
        recoverySliceFlow,
        metaAndRoutinesFlow
    ) { workout, historyPair, recovery, (meta, routines, selectedPalette, weightUnit, trainingGoal) ->
        val resolvedExerciseId = if (
            meta.selectedExerciseId != null &&
            workout.exercises.any { it.id == meta.selectedExerciseId }
        ) {
            meta.selectedExerciseId
        } else {
            workout.exercises.firstOrNull()?.id
        }
        val (historyExerciseId, rawHistory) = historyPair
        val history = if (historyExerciseId == resolvedExerciseId) rawHistory else emptyList()
        val selectedExercise = workout.exercises.firstOrNull { it.id == resolvedExerciseId }
        val weeklyMuscleGroupSets = selectedExercise?.let {
            workout.weeklySetsByMuscleGroup[it.muscleGroup] ?: 0
        } ?: 0

        val recommendation = recommendationEngine.recommend(
            history = history,
            weeklyMuscleGroupSets = weeklyMuscleGroupSets,
            recovery = recovery.metrics,
            goal = trainingGoal,
            weightUnit = weightUnit
        )

        val activeRoutine = workout.activeSession?.routineId?.let { routineId ->
            routines.firstOrNull { it.id == routineId }
        }

        val allSetsSorted = workout.allSets.sortedBy { it.performedAtEpochMs }
        val setsBySession = allSetsSorted.groupBy { it.sessionId }
        val completedWorkouts = workout.completedSessions
            .sortedByDescending { it.startedAtEpochMs }
            .map { session ->
                CompletedWorkout(
                    session = session,
                    sets = setsBySession[session.id].orEmpty()
                )
            }

        val activeSessionId = workout.activeSession?.id
        val lastSessionSetsByExercise: Map<String, List<WorkoutSet>> = buildMap {
            val priorSetsByExercise = allSetsSorted
                .filter { it.sessionId != activeSessionId }
                .groupBy { it.exerciseId }
            priorSetsByExercise.forEach { (exerciseId, exerciseSets) ->
                val mostRecentSessionId = exerciseSets.last().sessionId
                put(
                    exerciseId,
                    exerciseSets.filter { it.sessionId == mostRecentSessionId }
                )
            }
        }

        val exerciseById = workout.exercises.associateBy { it.id }
        val sessionSetsSorted = workout.sessionSets.sortedBy { it.performedAtEpochMs }
        val activeWorkoutExerciseIds: List<String> = if (workout.activeSession != null) {
            val loggedExerciseIds = sessionSetsSorted.map { it.exerciseId }
            (meta.activeWorkoutExerciseIds + loggedExerciseIds).distinct()
        } else {
            emptyList()
        }
        val activeExerciseRestSeconds: Map<String, Int> = if (workout.activeSession != null) {
            meta.activeExerciseRestSeconds
        } else {
            emptyMap()
        }
        val isActiveWorkoutMinimized = workout.activeSession != null && meta.isActiveWorkoutMinimized

        val allSetsByExercise = allSetsSorted.groupBy { it.exerciseId }
        val recommendationsByExercise: Map<String, ExerciseRecommendation> = buildMap {
            if (resolvedExerciseId != null) {
                put(resolvedExerciseId, recommendation)
            }
            activeWorkoutExerciseIds.forEach { exerciseId ->
                if (!containsKey(exerciseId)) {
                    val exercise = exerciseById[exerciseId]
                    val weeklySets = exercise?.let {
                        workout.weeklySetsByMuscleGroup[it.muscleGroup] ?: 0
                    } ?: 0
                    put(
                        exerciseId,
                        recommendationEngine.recommend(
                            history = allSetsByExercise[exerciseId].orEmpty(),
                            weeklyMuscleGroupSets = weeklySets,
                            recovery = recovery.metrics,
                            goal = trainingGoal,
                            weightUnit = weightUnit
                        )
                    )
                }
            }
        }

        LiftIqUiState(
            selectedPalette = selectedPalette,
            weightUnit = weightUnit,
            trainingGoal = trainingGoal,
            exercises = workout.exercises,
            selectedExerciseId = resolvedExerciseId,
            selectedExercise = selectedExercise,
            activeSession = workout.activeSession,
            sessionSets = workout.sessionSets,
            completedWorkouts = completedWorkouts,
            allSets = allSetsSorted,
            lastSessionSetsByExercise = lastSessionSetsByExercise,
            activeWorkoutExerciseIds = activeWorkoutExerciseIds,
            activeExerciseRestSeconds = activeExerciseRestSeconds,
            isActiveWorkoutMinimized = isActiveWorkoutMinimized,
            recentSets = workout.recentSets,
            exerciseSetCounts = workout.exerciseSetCounts,
            selectedExerciseHistory = history,
            weeklySetsByMuscleGroup = workout.weeklySetsByMuscleGroup,
            routines = routines,
            activeRoutine = activeRoutine,
            recovery = recovery.metrics,
            healthSdkStatus = recovery.sdkStatus,
            hasHealthPermissions = recovery.hasAllPermissions,
            canWriteHealthWorkouts = recovery.canWriteExercise,
            canReadHealthRecovery = recovery.canReadRecovery,
            isManualOverrideActive = recovery.isManualOverrideActive,
            recommendation = recommendation,
            recommendationsByExercise = recommendationsByExercise,
            coachUiState = meta.coachUiState,
            coachResultsByExercise = meta.coachResultsByExercise,
            coachGeneratingExerciseId = meta.coachGeneratingExerciseId,
            defaultRestSeconds = meta.defaultRestSeconds,
            hasNotificationPermission = meta.hasNotificationPermission,
            canPostPromotedNotifications = meta.canPostPromotedNotifications,
            dataTransferInProgress = meta.dataTransferInProgress,
            pendingImport = meta.pendingImport,
            snackbarMessage = meta.snackbarMessage
        )
    }
        .flowOn(computationDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LiftIqUiState(
                selectedPalette = themePreferenceStore.selectedPalette.value,
                weightUnit = weightUnitFlow.value,
                trainingGoal = trainingGoalFlow.value,
                hasNotificationPermission = restTimerNotifier.hasPostNotificationPermission(),
                canPostPromotedNotifications = restTimerNotifier.canPostPromotedNotifications()
            )
        )

    init {
        refreshNotificationStatus()
        checkCoachStatus()
    }

    fun setPalette(palette: LiftIqPalette) {
        themePreferenceStore.setPalette(palette)
    }

    fun setWeightUnit(unit: WeightUnit) {
        weightUnitStore.save(unit)
        weightUnitFlow.value = unit
    }

    fun setTrainingGoal(goal: TrainingGoal) {
        trainingGoalStore.save(goal)
        trainingGoalFlow.value = goal
    }

    fun setActiveWorkoutMinimized(minimized: Boolean) {
        localMetaState.update { it.copy(isActiveWorkoutMinimized = minimized) }
    }

    fun selectExercise(exerciseId: String) {
        localMetaState.update { state ->
            state.copy(
                selectedExerciseId = exerciseId,
                coachUiState = state.coachUiState.copy(
                    latestResult = null,
                    errorMessage = null
                )
            )
        }
    }

    fun startSession(title: String = "Strength Session") {
        viewModelScope.launch {
            if (uiState.value.activeSession != null) return@launch
            workoutRepository.startSession(title = title)
            localMetaState.update { state ->
                state.copy(
                    activeWorkoutExerciseIds = emptyList(),
                    activeExerciseRestSeconds = emptyMap(),
                    isActiveWorkoutMinimized = false
                )
            }
            showSnackbar("Workout started.")
        }
    }

    fun startWorkoutWithExercises(
        title: String,
        exerciseIds: List<String>,
        routineId: String? = null
    ) {
        viewModelScope.launch {
            if (uiState.value.activeSession != null) {
                showSnackbar("Finish your current workout first.")
                return@launch
            }
            val safeTitle = title.trim().ifEmpty { "Strength Session" }
            val distinctIds = exerciseIds.distinct()
            val routine = routineId?.let { id ->
                uiState.value.routines.firstOrNull { it.id == id }
            }
            val restMap = routine?.exercises
                ?.associate { it.exerciseId to it.restSeconds.coerceIn(15, 600) }
                .orEmpty()
            workoutRepository.startSession(title = safeTitle, routineId = routineId)
            localMetaState.update { state ->
                val nextSelected = distinctIds.firstOrNull()
                state.copy(
                    activeWorkoutExerciseIds = distinctIds,
                    activeExerciseRestSeconds = restMap,
                    isActiveWorkoutMinimized = false,
                    selectedExerciseId = nextSelected ?: state.selectedExerciseId,
                    coachUiState = if (nextSelected != null) {
                        state.coachUiState.copy(latestResult = null, errorMessage = null)
                    } else {
                        state.coachUiState
                    }
                )
            }
            showSnackbar("Started $safeTitle.")
        }
    }

    fun startRoutine(routineId: String) {
        viewModelScope.launch {
            if (uiState.value.activeSession != null) {
                showSnackbar("Finish your current workout first.")
                return@launch
            }
            val routine = uiState.value.routines.firstOrNull { it.id == routineId } ?: return@launch
            workoutRepository.startSession(title = routine.name, routineId = routine.id)
            val exerciseIds = routine.exercises.map { it.exerciseId }.distinct()
            val restMap = routine.exercises.associate {
                it.exerciseId to it.restSeconds.coerceIn(15, 600)
            }
            localMetaState.update { state ->
                val firstId = exerciseIds.firstOrNull()
                state.copy(
                    activeWorkoutExerciseIds = exerciseIds,
                    activeExerciseRestSeconds = restMap,
                    isActiveWorkoutMinimized = false,
                    selectedExerciseId = firstId ?: state.selectedExerciseId,
                    coachUiState = if (firstId != null) {
                        state.coachUiState.copy(latestResult = null, errorMessage = null)
                    } else {
                        state.coachUiState
                    }
                )
            }
            showSnackbar("Started ${routine.name}.")
        }
    }

    fun addExerciseToActiveWorkout(exerciseId: String) {
        val currentIds = uiState.value.activeWorkoutExerciseIds
        localMetaState.update { state ->
            val merged = (currentIds + state.activeWorkoutExerciseIds).distinct()
            val updated = if (exerciseId in merged) merged else merged + exerciseId
            state.copy(
                activeWorkoutExerciseIds = updated,
                selectedExerciseId = exerciseId,
                coachUiState = state.coachUiState.copy(
                    latestResult = null,
                    errorMessage = null
                )
            )
        }
    }

    fun removeExerciseFromActiveWorkout(exerciseId: String) {
        val active = uiState.value.activeSession
        localMetaState.update { state ->
            state.copy(
                activeWorkoutExerciseIds = state.activeWorkoutExerciseIds.filterNot { it == exerciseId },
                activeExerciseRestSeconds = state.activeExerciseRestSeconds - exerciseId
            )
        }
        if (active != null) {
            viewModelScope.launch {
                val setsToDelete = workoutRepository.observeSetsForSession(active.id)
                    .first()
                    .filter { it.exerciseId == exerciseId }
                setsToDelete.forEach { set ->
                    workoutRepository.deleteSet(set.id)
                }
            }
        }
    }

    fun setExerciseRestSeconds(exerciseId: String, seconds: Int) {
        val safe = seconds.coerceIn(15, 600)
        localMetaState.update { state ->
            state.copy(activeExerciseRestSeconds = state.activeExerciseRestSeconds + (exerciseId to safe))
        }
    }

    fun saveRoutine(
        routineId: String?,
        name: String,
        items: List<RoutineExercise>
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || items.isEmpty()) {
            showSnackbar("Add a routine name and at least one exercise.")
            return
        }
        viewModelScope.launch {
            workoutRepository.saveRoutine(
                routineId = routineId,
                name = trimmed,
                items = items
            )
            showSnackbar("Routine saved.")
        }
    }

    fun deleteRoutine(routineId: String) {
        viewModelScope.launch {
            workoutRepository.deleteRoutine(routineId)
            showSnackbar("Routine deleted.")
        }
    }

    fun finishSession() {
        if (!isFinishingSession.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val currentState = uiState.value
                val active = currentState.activeSession ?: return@launch
                val loggedSets = workoutRepository.observeSetsForSession(active.id)
                    .first()
                    .sortedBy { it.performedAtEpochMs }
                val hasLoggedSets = loggedSets.isNotEmpty()
                val routineToUpdate = if (hasLoggedSets && active.routineId != null) {
                    currentState.routines.firstOrNull { it.id == active.routineId }
                } else {
                    null
                }
                val finished = workoutRepository.finishSession(active.id) ?: return@launch
                var routineUpdated = false
                if (routineToUpdate != null) {
                    val loggedByExercise = loggedSets.groupBy { it.exerciseId }
                    val hasMatchingRoutineExercise = routineToUpdate.exercises.any {
                        !loggedByExercise[it.exerciseId].isNullOrEmpty()
                    }
                    if (hasMatchingRoutineExercise) {
                        val updatedItems = routineToUpdate.exercises.map { item ->
                            val logged = loggedByExercise[item.exerciseId]
                            if (logged.isNullOrEmpty()) {
                                item
                            } else {
                                item.copy(
                                    targetSets = logged.size.coerceIn(1, 15),
                                    restSeconds = currentState.activeExerciseRestSeconds[item.exerciseId]
                                        ?: item.restSeconds,
                                    setTemplates = logged.take(15).map {
                                        RoutineSetTemplate(weightKg = it.weightKg, reps = it.reps)
                                    }
                                )
                            }
                        }
                        workoutRepository.saveRoutine(
                            routineId = routineToUpdate.id,
                            name = routineToUpdate.name,
                            items = updatedItems
                        )
                        routineUpdated = true
                    }
                }
                restTimerManager.stop()
                localMetaState.update { state ->
                    state.copy(
                        activeWorkoutExerciseIds = emptyList(),
                        activeExerciseRestSeconds = emptyMap(),
                        isActiveWorkoutMinimized = false
                    )
                }
                val canWrite = currentState.canWriteHealthWorkouts &&
                    currentState.healthSdkStatus == HealthSdkStatus.AVAILABLE
                val baseMessage = when {
                    !hasLoggedSets -> "Workout finished (no sets logged, skipped Health Connect sync)"
                    canWrite -> {
                        val synced = healthDataSource.writeWorkoutSession(finished)
                        if (synced) {
                            "Session saved and synced to Health Connect."
                        } else {
                            "Session saved locally (Health Connect sync failed)."
                        }
                    }
                    else -> "Session saved locally."
                }
                val message = if (routineUpdated) {
                    "${baseMessage.removeSuffix(".")} • Routine weights updated."
                } else {
                    baseMessage
                }
                showSnackbar(message)
            } finally {
                isFinishingSession.set(false)
            }
        }
    }

    fun discardActiveSession() {
        viewModelScope.launch {
            if (uiState.value.activeSession == null) return@launch
            workoutRepository.discardActiveSession()
            restTimerManager.stop()
            localMetaState.update { state ->
                state.copy(
                    activeWorkoutExerciseIds = emptyList(),
                    activeExerciseRestSeconds = emptyMap(),
                    isActiveWorkoutMinimized = false
                )
            }
            showSnackbar("Active workout discarded")
        }
    }

    fun deleteCompletedSession(sessionId: String) {
        viewModelScope.launch {
            workoutRepository.deleteSession(sessionId)
            showSnackbar("Workout deleted")
        }
    }

    fun refreshWeeklyVolumeWindow() {
        workoutRepository.refreshWeeklyWindow()
    }

    fun logSet(weightKg: Double, reps: Int, rpe: Double) {
        val currentState = uiState.value
        val exercise = currentState.selectedExercise
        if (exercise == null) {
            showSnackbar("Select an exercise first.")
            return
        }
        val unit = weightUnitFlow.value
        if (!isValidSetInput(weightKg, reps, rpe)) {
            showSnackbar(invalidSetInputMessage(unit))
            return
        }

        viewModelScope.launch {
            workoutRepository.logSet(
                exerciseId = exercise.id,
                weightKg = weightKg,
                reps = reps,
                rpe = rpe,
                sessionId = currentState.activeSession?.id
            )
            restTimerManager.start(
                durationSeconds = currentState.defaultRestSeconds,
                exerciseName = exercise.name
            )
            showSnackbar(
                "Logged ${formatWeightWithUnit(weightKg, unit)} × $reps @ RPE ${formatOneDecimal(rpe)} • Rest ${currentState.defaultRestSeconds}s"
            )
        }
    }

    fun logSetForExercise(
        exerciseId: String,
        weightKg: Double,
        reps: Int,
        rpe: Double,
        restSecondsOverride: Int? = null
    ) {
        val unit = weightUnitFlow.value
        if (!isValidSetInput(weightKg, reps, rpe)) {
            showSnackbar(invalidSetInputMessage(unit))
            return
        }
        val currentState = uiState.value
        val exerciseName = currentState.exercises.firstOrNull { it.id == exerciseId }?.name ?: "Exercise"
        val restSec = restSecondsOverride
            ?: currentState.activeExerciseRestSeconds[exerciseId]
            ?: currentState.defaultRestSeconds

        viewModelScope.launch {
            workoutRepository.logSet(
                exerciseId = exerciseId,
                weightKg = weightKg,
                reps = reps,
                rpe = rpe,
                sessionId = currentState.activeSession?.id
            )
            restTimerManager.start(
                durationSeconds = restSec,
                exerciseName = exerciseName
            )
            showSnackbar(
                "Logged ${formatWeightWithUnit(weightKg, unit)} × $reps @ RPE ${formatOneDecimal(rpe)} • Rest ${restSec}s"
            )
        }
    }

    fun updateLoggedSet(setId: String, weightKg: Double, reps: Int, rpe: Double) {
        val unit = weightUnitFlow.value
        if (!isValidSetInput(weightKg, reps, rpe)) {
            showSnackbar(invalidSetInputMessage(unit))
            return
        }
        viewModelScope.launch {
            workoutRepository.updateSet(
                setId = setId,
                weightKg = weightKg,
                reps = reps,
                rpe = rpe
            )
        }
    }

    private fun invalidSetInputMessage(unit: WeightUnit): String =
        "Enter valid weight (0–${formatDisplayNumber(unit.maxSetWeightDisplay)} ${unit.symbol}), reps (1–1000), and RPE (1–10)."

    private fun isValidSetInput(weightKg: Double, reps: Int, rpe: Double): Boolean =
        weightKg.isFinite() &&
            weightKg in 0.0..WeightUnit.MAX_SET_WEIGHT_KG &&
            reps in 1..1000 &&
            rpe.isFinite() &&
            rpe in 1.0..10.0

    fun deleteSet(setId: String) {
        viewModelScope.launch {
            workoutRepository.deleteSet(setId)
            showSnackbar("Set deleted.")
        }
    }

    fun addCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: String,
        movementPattern: MovementPattern = MovementPattern.OTHER,
        primaryTargets: List<TargetMuscle> = emptyList(),
        emphasis: String = "",
        instructions: List<String> = emptyList(),
        parentExerciseId: String? = null,
        variationLabel: String? = null,
        onCreated: (Exercise) -> Unit = {}
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            showSnackbar("Exercise name cannot be empty.")
            return
        }
        val safeEquipment = equipment.trim().ifEmpty { "Bodyweight" }
        viewModelScope.launch {
            val created = workoutRepository.addCustomExercise(
                name = trimmedName,
                muscleGroup = muscleGroup,
                equipment = safeEquipment,
                movementPattern = movementPattern,
                primaryTargets = primaryTargets,
                emphasis = emphasis.trim(),
                instructions = instructions,
                parentExerciseId = parentExerciseId,
                variationLabel = variationLabel?.trim()?.takeIf { it.isNotEmpty() }
            )
            selectExercise(created.id)
            showSnackbar("Added ${created.name}.")
            onCreated(created)
        }
    }

    fun setDefaultRestSeconds(seconds: Int) {
        val safe = seconds.coerceIn(15, 600)
        localMetaState.update { it.copy(defaultRestSeconds = safe) }
    }

    fun startRestTimer(seconds: Int) {
        val exerciseName = uiState.value.selectedExercise?.name ?: "Rest"
        restTimerManager.start(durationSeconds = seconds, exerciseName = exerciseName)
    }

    fun addRestSeconds(delta: Int) {
        restTimerManager.addSeconds(delta)
    }

    fun toggleRestPause() {
        restTimerManager.togglePause()
    }

    fun stopRestTimer() {
        restTimerManager.stop()
    }

    fun syncHealthConnect(force: Boolean = false) {
        viewModelScope.launch {
            recoveryRepository.syncFromHealthConnect(force = force)
        }
    }

    fun onHealthPermissionsResult(granted: Set<String>) {
        viewModelScope.launch {
            recoveryRepository.syncFromHealthConnect(force = true)
            val allGranted = granted.containsAll(healthDataSource.requiredPermissions())
            if (allGranted) {
                showSnackbar("Health Connect permissions granted and synced.")
            } else {
                showSnackbar("Some Health Connect permissions were not granted.")
            }
        }
    }

    fun applyManualRecovery(
        weightKg: Double?,
        sleepHours: Double?,
        rhrBpm: Double?,
        baselineRhrBpm: Double?
    ) {
        if (weightKg == null && sleepHours == null && rhrBpm == null && baselineRhrBpm == null) {
            showSnackbar("Enter at least one recovery metric to apply an override.")
            return
        }
        val unit = weightUnitFlow.value
        val validationError = when {
            weightKg != null && (!weightKg.isFinite() || weightKg !in 20.0..400.0) ->
                "Weight must be between ${formatDisplayNumber(unit.minBodyWeightDisplay)} and ${formatDisplayNumber(unit.maxBodyWeightDisplay)} ${unit.symbol}."
            sleepHours != null && (!sleepHours.isFinite() || sleepHours !in 0.0..24.0) ->
                "Sleep hours must be between 0 and 24."
            rhrBpm != null && (!rhrBpm.isFinite() || rhrBpm !in 25.0..220.0) ->
                "Resting heart rate must be between 25 and 220 bpm."
            baselineRhrBpm != null && (!baselineRhrBpm.isFinite() || baselineRhrBpm !in 25.0..220.0) ->
                "Baseline resting heart rate must be between 25 and 220 bpm."
            else -> null
        }
        if (validationError != null) {
            showSnackbar(validationError)
            return
        }
        try {
            recoveryRepository.applyManualOverride(
                weightKg = weightKg,
                sleepHours = sleepHours,
                rhrBpm = rhrBpm,
                baselineRhrBpm = baselineRhrBpm
            )
            showSnackbar("Manual recovery override applied.")
        } catch (e: IllegalArgumentException) {
            showSnackbar(e.message ?: "Enter valid recovery metrics.")
        }
    }

    fun clearManualRecovery() {
        recoveryRepository.clearManualOverride()
        syncHealthConnect(force = true)
        showSnackbar("Manual override cleared.")
    }

    fun checkCoachStatus(skipIfDownloading: Boolean = false) {
        if (skipIfDownloading && downloadJob?.isActive == true) return
        viewModelScope.launch {
            val status = onDeviceCoachService.checkStatus()
            localMetaState.update { state ->
                state.copy(
                    coachUiState = state.coachUiState.copy(
                        modelStatus = status,
                        isDownloading = status == CoachModelStatus.DOWNLOADING
                    )
                )
            }
        }
    }

    fun downloadCoachModel() {
        if (downloadJob?.isActive == true) return
        downloadJob = viewModelScope.launch {
            localMetaState.update { state ->
                state.copy(
                    coachUiState = state.coachUiState.copy(
                        modelStatus = CoachModelStatus.DOWNLOADING,
                        isDownloading = true,
                        downloadBytes = 0L,
                        errorMessage = null
                    )
                )
            }
            onDeviceCoachService.downloadModel()
                .catch { throwable ->
                    localMetaState.update { state ->
                        state.copy(
                            coachUiState = state.coachUiState.copy(
                                isDownloading = false,
                                errorMessage = throwable.message ?: "Model download failed."
                            )
                        )
                    }
                    checkCoachStatus()
                }
                .collect { progress ->
                    when (progress) {
                        CoachDownloadProgress.Started -> {
                            localMetaState.update { state ->
                                state.copy(
                                    coachUiState = state.coachUiState.copy(
                                        modelStatus = CoachModelStatus.DOWNLOADING,
                                        isDownloading = true,
                                        errorMessage = null
                                    )
                                )
                            }
                        }

                        is CoachDownloadProgress.Progress -> {
                            localMetaState.update { state ->
                                state.copy(
                                    coachUiState = state.coachUiState.copy(
                                        modelStatus = CoachModelStatus.DOWNLOADING,
                                        isDownloading = true,
                                        downloadBytes = progress.bytesDownloaded
                                    )
                                )
                            }
                        }

                        CoachDownloadProgress.Completed -> {
                            localMetaState.update { state ->
                                state.copy(
                                    coachUiState = state.coachUiState.copy(
                                        modelStatus = CoachModelStatus.AVAILABLE,
                                        isDownloading = false,
                                        errorMessage = null
                                    ),
                                    snackbarMessage = "Gemini Nano model ready on-device."
                                )
                            }
                        }

                        is CoachDownloadProgress.Failed -> {
                            localMetaState.update { state ->
                                state.copy(
                                    coachUiState = state.coachUiState.copy(
                                        isDownloading = false,
                                        errorMessage = progress.message
                                    ),
                                    snackbarMessage = progress.message
                                )
                            }
                            checkCoachStatus()
                        }
                    }
                }
        }
    }

    fun generateCoachingNote() {
        val exercise = uiState.value.selectedExercise
        if (exercise == null) {
            showSnackbar("Select an exercise first.")
            return
        }
        generateCoachingNoteForExercise(exercise.id)
    }

    fun generateCoachingNoteForExercise(exerciseId: String) {
        val currentState = uiState.value
        val exercise = currentState.exercises.firstOrNull { it.id == exerciseId }
        if (exercise == null) {
            showSnackbar("Select an exercise first.")
            return
        }
        if (currentState.coachUiState.isGenerating || currentState.coachGeneratingExerciseId != null) return

        val exerciseHistory = currentState.allSets
            .filter { it.exerciseId == exerciseId }
            .ifEmpty {
                if (currentState.selectedExerciseId == exerciseId) {
                    currentState.selectedExerciseHistory
                } else {
                    emptyList()
                }
            }
        val recommendation = currentState.recommendationsByExercise[exerciseId]
            ?: recommendationEngine.recommend(
                history = exerciseHistory,
                weeklyMuscleGroupSets = currentState.weeklySetsByMuscleGroup[exercise.muscleGroup] ?: 0,
                recovery = currentState.recovery,
                goal = currentState.trainingGoal,
                weightUnit = currentState.weightUnit
            )

        viewModelScope.launch {
            localMetaState.update { state ->
                state.copy(
                    coachUiState = state.coachUiState.copy(
                        isGenerating = true,
                        errorMessage = null
                    ),
                    coachGeneratingExerciseId = exerciseId
                )
            }
            val result = onDeviceCoachService.generateCoachingNote(
                exercise = exercise,
                recommendation = recommendation,
                recentSets = exerciseHistory.asReversed().take(5),
                recovery = currentState.recovery
            )
            val refreshedStatus = result.modelStatus ?: onDeviceCoachService.checkStatus()
            localMetaState.update { state ->
                state.copy(
                    coachUiState = state.coachUiState.copy(
                        modelStatus = refreshedStatus,
                        isGenerating = false,
                        latestResult = result,
                        errorMessage = null
                    ),
                    coachResultsByExercise = state.coachResultsByExercise + (exerciseId to result),
                    coachGeneratingExerciseId = null
                )
            }
        }
    }

    fun suggestedBackupFileName(): String = dataBackupService.suggestedFileName()

    fun exportData(uriString: String) {
        launchDataTransfer(genericFailureMessage = "Export failed") {
            val counts = dataBackupService.exportTo(uriString)
            val summary = formatBackupCountsSummary(counts)
            showSnackbar(if (summary != null) "Exported $summary" else "Exported an empty backup")
        }
    }

    fun previewImport(uriString: String) {
        if (localMetaState.value.dataTransferInProgress) return
        localMetaState.update { it.copy(pendingImport = null) }
        launchDataTransfer(genericFailureMessage = "Import failed") {
            val preview = dataBackupService.preview(uriString)
            localMetaState.update {
                it.copy(pendingImport = PendingBackupImport(uriString = uriString, preview = preview))
            }
        }
    }

    fun cancelImport() {
        localMetaState.update { it.copy(pendingImport = null) }
    }

    fun importData(uriString: String, mode: ImportMode) {
        if (localMetaState.value.dataTransferInProgress) return
        localMetaState.update { it.copy(pendingImport = null) }
        launchDataTransfer(genericFailureMessage = "Import failed") {
            val result = dataBackupService.importFrom(uriString, mode)
            val summary = formatBackupCountsSummary(result.counts)
            val baseMessage = if (summary != null) "Imported $summary" else "Imported an empty backup"
            val skippedSuffix = if (result.skippedRows > 0) {
                val rowWord = if (result.skippedRows == 1) "row" else "rows"
                " (${result.skippedRows} $rowWord skipped)"
            } else {
                ""
            }
            showSnackbar("$baseMessage$skippedSuffix")
        }
    }

    private fun launchDataTransfer(
        genericFailureMessage: String,
        block: suspend () -> Unit
    ) {
        if (localMetaState.value.dataTransferInProgress) return
        localMetaState.update { it.copy(dataTransferInProgress = true) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupException) {
                showSnackbar(e.message?.takeIf { it.isNotBlank() } ?: genericFailureMessage)
            } catch (_: Exception) {
                showSnackbar(genericFailureMessage)
            } finally {
                localMetaState.update { it.copy(dataTransferInProgress = false) }
            }
        }
    }

    fun refreshNotificationStatus() {
        localMetaState.update { state ->
            state.copy(
                hasNotificationPermission = restTimerNotifier.hasPostNotificationPermission(),
                canPostPromotedNotifications = restTimerNotifier.canPostPromotedNotifications()
            )
        }
    }

    fun clearSnackbar() {
        localMetaState.update { it.copy(snackbarMessage = null) }
    }

    private fun showSnackbar(message: String) {
        localMetaState.update { it.copy(snackbarMessage = message) }
    }

    private fun formatOneDecimal(value: Double): String {
        val tenths = (value * 10.0).roundToInt()
        val whole = tenths / 10
        val frac = abs(tenths % 10)
        return "$whole.$frac"
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(LiftIqViewModel::class.java)) {
                        return LiftIqViewModel(
                            workoutRepository = container.workoutRepository,
                            recoveryRepository = container.recoveryRepository,
                            recommendationEngine = container.recommendationEngine,
                            onDeviceCoachService = container.onDeviceCoachService,
                            restTimerManager = container.restTimerManager,
                            healthDataSource = container.healthDataSource,
                            restTimerNotifier = container.restTimerNotifier,
                            dataBackupService = container.dataBackupService,
                            themePreferenceStore = container.themePreferenceStore,
                            weightUnitStore = container.weightUnitPreferenceStore,
                            trainingGoalStore = container.trainingGoalPreferenceStore
                        ) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
