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
import com.healthapp.liftiq.data.health.HealthDataSource
import com.healthapp.liftiq.data.health.HealthSdkStatus
import com.healthapp.liftiq.data.health.RecoveryRepository
import com.healthapp.liftiq.data.repository.WorkoutRepository
import com.healthapp.liftiq.data.timer.RestTimerManager
import com.healthapp.liftiq.data.timer.RestTimerNotifier
import com.healthapp.liftiq.data.timer.RestTimerState
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.Routine
import com.healthapp.liftiq.domain.model.RoutineExercise
import com.healthapp.liftiq.domain.model.TargetMuscle
import com.healthapp.liftiq.domain.model.WorkoutSession
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.domain.usecase.MovementOverlap
import com.healthapp.liftiq.domain.usecase.MovementVarietyAnalyzer
import com.healthapp.liftiq.domain.usecase.WorkoutRecommendationEngine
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
    val exercises: List<Exercise> = emptyList(),
    val selectedExerciseId: String? = null,
    val selectedExercise: Exercise? = null,
    val activeSession: WorkoutSession? = null,
    val sessionSets: List<WorkoutSet> = emptyList(),
    val recentSets: List<WorkoutSet> = emptyList(),
    val exerciseSetCounts: Map<String, Int> = emptyMap(),
    val selectedExerciseHistory: List<WorkoutSet> = emptyList(),
    val weeklySetsByMuscleGroup: Map<MuscleGroup, Int> = MuscleGroup.entries.associateWith { 0 },
    val routines: List<Routine> = emptyList(),
    val activeRoutine: Routine? = null,
    val selectedExerciseOverlap: MovementOverlap? = null,
    val similarInSession: Map<String, String> = emptyMap(),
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
    val coachUiState: CoachUiState = CoachUiState(),
    val defaultRestSeconds: Int = 90,
    val hasNotificationPermission: Boolean = false,
    val canPostPromotedNotifications: Boolean = false,
    val dataTransferInProgress: Boolean = false,
    val pendingImport: PendingBackupImport? = null,
    val snackbarMessage: String? = null
) {
    val effectiveWeeklyJunkThreshold: Int
        get() = if (recommendation.readinessState == ReadinessState.FATIGUED) 14 else 16

    fun loggedSetCount(exerciseId: String): Int = exerciseSetCounts[exerciseId] ?: 0
}

private data class LocalMetaState(
    val selectedExerciseId: String? = null,
    val defaultRestSeconds: Int = 90,
    val hasNotificationPermission: Boolean = false,
    val canPostPromotedNotifications: Boolean = false,
    val dataTransferInProgress: Boolean = false,
    val pendingImport: PendingBackupImport? = null,
    val snackbarMessage: String? = null,
    val coachUiState: CoachUiState = CoachUiState()
)

private data class WorkoutSlice(
    val exercises: List<Exercise>,
    val activeSession: WorkoutSession?,
    val sessionSets: List<WorkoutSet>,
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
    private val varietyAnalyzer: MovementVarietyAnalyzer = MovementVarietyAnalyzer(),
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    val restTimerState: StateFlow<RestTimerState> = restTimerManager.state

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

    private val metaAndRoutinesFlow = combine(localMetaState, routinesFlow) { meta, routines ->
        meta to routines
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
        }
    ) { (exercises, activeSession, sessionSetsPair), (recentSets, exerciseSetCounts, weeklySets) ->
        val sessionSets = if (sessionSetsPair.first == activeSession?.id) {
            sessionSetsPair.second
        } else {
            emptyList()
        }
        WorkoutSlice(
            exercises = exercises,
            activeSession = activeSession,
            sessionSets = sessionSets,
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
    ) { workout, historyPair, recovery, (meta, routines) ->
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
            recovery = recovery.metrics
        )

        val activeRoutine = workout.activeSession?.routineId?.let { routineId ->
            routines.firstOrNull { it.id == routineId }
        }

        val exerciseById = workout.exercises.associateBy { it.id }
        val sessionPlan: List<Exercise> = if (workout.activeSession != null) {
            val loggedExercises = workout.sessionSets
                .sortedBy { it.performedAtEpochMs }
                .mapNotNull { exerciseById[it.exerciseId] }
            val routineExercises = activeRoutine?.exercises
                .orEmpty()
                .mapNotNull { exerciseById[it.exerciseId] }
            (loggedExercises + routineExercises).distinctBy { it.id }
        } else {
            emptyList()
        }

        val selectedExerciseOverlap = if (workout.activeSession != null && selectedExercise != null) {
            val planMinusSelected = sessionPlan.filter { it.id != selectedExercise.id }
            varietyAnalyzer.overlapFor(
                candidate = selectedExercise,
                plan = planMinusSelected,
                library = workout.exercises
            )
        } else {
            null
        }

        val similarInSession: Map<String, String> = if (workout.activeSession != null && sessionPlan.isNotEmpty()) {
            buildMap {
                workout.exercises.forEach { candidate ->
                    if (candidate.movementPattern != MovementPattern.OTHER) {
                        val match = sessionPlan.firstOrNull {
                            it.id != candidate.id && it.movementPattern == candidate.movementPattern
                        }
                        if (match != null) {
                            put(candidate.id, match.name)
                        }
                    }
                }
            }
        } else {
            emptyMap()
        }

        LiftIqUiState(
            exercises = workout.exercises,
            selectedExerciseId = resolvedExerciseId,
            selectedExercise = selectedExercise,
            activeSession = workout.activeSession,
            sessionSets = workout.sessionSets,
            recentSets = workout.recentSets,
            exerciseSetCounts = workout.exerciseSetCounts,
            selectedExerciseHistory = history,
            weeklySetsByMuscleGroup = workout.weeklySetsByMuscleGroup,
            routines = routines,
            activeRoutine = activeRoutine,
            selectedExerciseOverlap = selectedExerciseOverlap,
            similarInSession = similarInSession,
            recovery = recovery.metrics,
            healthSdkStatus = recovery.sdkStatus,
            hasHealthPermissions = recovery.hasAllPermissions,
            canWriteHealthWorkouts = recovery.canWriteExercise,
            canReadHealthRecovery = recovery.canReadRecovery,
            isManualOverrideActive = recovery.isManualOverrideActive,
            recommendation = recommendation,
            coachUiState = meta.coachUiState,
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
                hasNotificationPermission = restTimerNotifier.hasPostNotificationPermission(),
                canPostPromotedNotifications = restTimerNotifier.canPostPromotedNotifications()
            )
        )

    init {
        refreshNotificationStatus()
        checkCoachStatus()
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
            showSnackbar("Workout started.")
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
            routine.exercises.firstOrNull()?.let { first ->
                selectExercise(first.exerciseId)
            }
            showSnackbar("Started ${routine.name}.")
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
                val hasLoggedSets = workoutRepository.observeSetsForSession(active.id).first().isNotEmpty()
                val finished = workoutRepository.finishSession(active.id) ?: return@launch
                restTimerManager.stop()
                val canWrite = currentState.canWriteHealthWorkouts &&
                    currentState.healthSdkStatus == HealthSdkStatus.AVAILABLE
                val message = when {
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
            showSnackbar("Active workout discarded")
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
        if (
            !weightKg.isFinite() ||
            weightKg !in 0.0..2000.0 ||
            reps !in 1..1000 ||
            !rpe.isFinite() ||
            rpe !in 1.0..10.0
        ) {
            showSnackbar("Enter valid weight (0–2000 kg), reps (1–1000), and RPE (1–10).")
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
                "Logged ${formatWeight(weightKg)} kg × $reps @ RPE ${formatOneDecimal(rpe)} • Rest ${currentState.defaultRestSeconds}s"
            )
        }
    }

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
        instructions: List<String> = emptyList(),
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
                instructions = instructions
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
        val validationError = when {
            weightKg != null && (!weightKg.isFinite() || weightKg !in 20.0..400.0) ->
                "Weight must be between 20 and 400 kg."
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

    fun checkCoachStatus() {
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
        val currentState = uiState.value
        val exercise = currentState.selectedExercise
        if (exercise == null) {
            showSnackbar("Select an exercise first.")
            return
        }
        if (currentState.coachUiState.isGenerating) return

        viewModelScope.launch {
            localMetaState.update { state ->
                state.copy(
                    coachUiState = state.coachUiState.copy(
                        isGenerating = true,
                        errorMessage = null
                    )
                )
            }
            val result = onDeviceCoachService.generateCoachingNote(
                exercise = exercise,
                recommendation = currentState.recommendation,
                recentSets = currentState.selectedExerciseHistory.asReversed().take(5),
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
                    )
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

    private fun formatWeight(value: Double): String {
        val rounded = (value * 10.0).roundToInt()
        return if (rounded % 10 == 0) "${rounded / 10}" else formatOneDecimal(value)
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
                            dataBackupService = container.dataBackupService
                        ) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
