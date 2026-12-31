package com.healthapp.liftiq.ui.viewmodel

import com.healthapp.liftiq.data.ai.CoachDownloadProgress
import com.healthapp.liftiq.data.ai.CoachModelStatus
import com.healthapp.liftiq.data.ai.CoachResult
import com.healthapp.liftiq.data.ai.OnDeviceCoachService
import com.healthapp.liftiq.data.backup.BackupCounts
import com.healthapp.liftiq.data.backup.BackupException
import com.healthapp.liftiq.data.backup.BackupPreview
import com.healthapp.liftiq.data.backup.DataBackupService
import com.healthapp.liftiq.data.backup.ImportMode
import com.healthapp.liftiq.data.backup.ImportResult
import com.healthapp.liftiq.data.health.HealthDataSource
import com.healthapp.liftiq.data.health.HealthSdkStatus
import com.healthapp.liftiq.data.health.RecoveryRepository
import com.healthapp.liftiq.data.preferences.InMemoryTrainingGoalPreferenceStore
import com.healthapp.liftiq.data.preferences.InMemoryWeightUnitPreferenceStore
import com.healthapp.liftiq.data.repository.WorkoutRepository
import com.healthapp.liftiq.data.timer.RestTimerManager
import com.healthapp.liftiq.data.timer.RestTimerNotifier
import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.RecoverySource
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LiftIqViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeWorkoutRepository(
        initialExercises: List<Exercise> = listOf(
            Exercise(id = "bench", name = "Barbell Bench Press", muscleGroup = MuscleGroup.CHEST, equipment = "Barbell"),
            Exercise(id = "squat", name = "Barbell Squat", muscleGroup = MuscleGroup.LEGS, equipment = "Barbell")
        )
    ) : WorkoutRepository {
        private val exercisesFlow = MutableStateFlow(initialExercises)
        private val sessionsFlow = MutableStateFlow<List<WorkoutSession>>(emptyList())
        private val setsFlow = MutableStateFlow<List<WorkoutSet>>(emptyList())
        private val routinesFlow = MutableStateFlow<List<Routine>>(emptyList())
        private var nextSetIndex = 1
        private var nextSessionIndex = 1
        private var nextExerciseIndex = 1
        private var nextRoutineIndex = 1

        override fun observeExercises(): Flow<List<Exercise>> = exercisesFlow
        override fun observeActiveSession(): Flow<WorkoutSession?> =
            sessionsFlow.map { list -> list.lastOrNull { it.endedAtEpochMs == null } }

        override fun observeCompletedSessions(): Flow<List<WorkoutSession>> =
            sessionsFlow.map { list ->
                list.filter { it.endedAtEpochMs != null }
                    .sortedByDescending { it.startedAtEpochMs }
            }

        override fun observeSetsForSession(sessionId: String): Flow<List<WorkoutSet>> =
            setsFlow.map { list -> list.filter { it.sessionId == sessionId } }

        override fun observeAllSets(): Flow<List<WorkoutSet>> =
            setsFlow.map { list -> list.sortedBy { it.performedAtEpochMs } }

        override fun observeRecentSets(limit: Int): Flow<List<WorkoutSet>> =
            setsFlow.map { list -> list.sortedByDescending { it.performedAtEpochMs }.take(limit) }

        override fun observeExerciseHistory(exerciseId: String): Flow<List<WorkoutSet>> =
            setsFlow.map { list -> list.filter { it.exerciseId == exerciseId } }

        override fun observeExerciseSetCounts(): Flow<Map<String, Int>> =
            setsFlow.map { list -> list.groupingBy { it.exerciseId }.eachCount() }

        override fun observeWeeklySetsByMuscleGroup(nowEpochMs: Long): Flow<Map<MuscleGroup, Int>> =
            setsFlow.map { list ->
                val exerciseById = exercisesFlow.value.associateBy { it.id }
                val counts = MuscleGroup.entries.associateWith { 0 }.toMutableMap()
                list.forEach { set ->
                    val group = exerciseById[set.exerciseId]?.muscleGroup
                    if (group != null) {
                        counts[group] = (counts[group] ?: 0) + 1
                    }
                }
                counts.toMap()
            }

        override fun observeRollingWeeklySetsByMuscleGroup(
            clockMs: () -> Long
        ): Flow<Map<MuscleGroup, Int>> = observeWeeklySetsByMuscleGroup(clockMs())

        var weeklyWindowRefreshes = 0
        override fun refreshWeeklyWindow() {
            weeklyWindowRefreshes += 1
        }

        override fun observeRoutines(): Flow<List<Routine>> = routinesFlow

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
        ): Exercise {
            val cleanedInstructions = instructions.map { it.trim() }.filter { it.isNotEmpty() }
            val ex = Exercise(
                id = "custom_${nextExerciseIndex++}",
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
            exercisesFlow.value = exercisesFlow.value + ex
            return ex
        }

        override suspend fun startSession(
            title: String,
            nowEpochMs: Long,
            routineId: String?
        ): WorkoutSession {
            val session = WorkoutSession(
                id = "session_${nextSessionIndex++}",
                title = title,
                startedAtEpochMs = nowEpochMs,
                endedAtEpochMs = null,
                routineId = routineId
            )
            sessionsFlow.value = sessionsFlow.value + session
            return session
        }

        override suspend fun finishSession(sessionId: String, nowEpochMs: Long): WorkoutSession? {
            val active = sessionsFlow.value.firstOrNull { it.id == sessionId && it.endedAtEpochMs == null }
                ?: return null
            val finished = active.copy(endedAtEpochMs = nowEpochMs)
            sessionsFlow.value = sessionsFlow.value.map { if (it.id == sessionId) finished else it }
            return finished
        }

        var discardCalls = 0
        override suspend fun discardActiveSession() {
            discardCalls += 1
            val active = sessionsFlow.value.lastOrNull { it.endedAtEpochMs == null } ?: return
            setsFlow.value = setsFlow.value.filterNot { it.sessionId == active.id }
            sessionsFlow.value = sessionsFlow.value.filterNot { it.id == active.id }
        }

        override suspend fun deleteSession(sessionId: String) {
            setsFlow.value = setsFlow.value.filterNot { it.sessionId == sessionId }
            sessionsFlow.value = sessionsFlow.value.filterNot { it.id == sessionId }
        }

        override suspend fun logSet(
            exerciseId: String,
            weightKg: Double,
            reps: Int,
            rpe: Double,
            sessionId: String?,
            performedAtEpochMs: Long
        ): WorkoutSet {
            val resolvedSession = sessionId
                ?: sessionsFlow.value.lastOrNull { it.endedAtEpochMs == null }?.id
                ?: startSession(nowEpochMs = performedAtEpochMs).id
            val created = WorkoutSet(
                id = "set_${nextSetIndex++}",
                sessionId = resolvedSession,
                exerciseId = exerciseId,
                weightKg = weightKg,
                reps = reps,
                rpe = rpe,
                performedAtEpochMs = performedAtEpochMs
            )
            setsFlow.value = setsFlow.value + created
            return created
        }

        override suspend fun updateSet(setId: String, weightKg: Double, reps: Int, rpe: Double) {
            setsFlow.value = setsFlow.value.map { set ->
                if (set.id == setId) set.copy(weightKg = weightKg, reps = reps, rpe = rpe) else set
            }
        }

        override suspend fun deleteSet(setId: String) {
            setsFlow.value = setsFlow.value.filterNot { it.id == setId }
        }

        override suspend fun saveRoutine(
            routineId: String?,
            name: String,
            items: List<RoutineExercise>,
            nowEpochMs: Long
        ): Routine {
            val id = routineId ?: "routine_${nextRoutineIndex++}"
            val saved = Routine(id = id, name = name, exercises = items, updatedAtEpochMs = nowEpochMs)
            routinesFlow.value = listOf(saved) + routinesFlow.value.filterNot { it.id == id }
            return saved
        }

        override suspend fun deleteRoutine(routineId: String) {
            routinesFlow.value = routinesFlow.value.filterNot { it.id == routineId }
        }
    }

    private class FakeRecoveryRepository(
        initialSdkStatus: HealthSdkStatus = HealthSdkStatus.UNAVAILABLE,
        initialHasAllPermissions: Boolean = false,
        initialCanWriteExercise: Boolean = initialHasAllPermissions,
        initialCanReadRecovery: Boolean = initialHasAllPermissions
    ) : RecoveryRepository {
        private val _metrics = MutableStateFlow(RecoveryMetrics())
        override val metrics: StateFlow<RecoveryMetrics> = _metrics

        private val _sdkStatus = MutableStateFlow(initialSdkStatus)
        override val sdkStatus: StateFlow<HealthSdkStatus> = _sdkStatus

        private val _hasAllPermissions = MutableStateFlow(initialHasAllPermissions)
        override val hasAllPermissions: StateFlow<Boolean> = _hasAllPermissions

        private val _canWriteExercise = MutableStateFlow(initialCanWriteExercise)
        override val canWriteExercise: StateFlow<Boolean> = _canWriteExercise

        private val _canReadRecovery = MutableStateFlow(initialCanReadRecovery)
        override val canReadRecovery: StateFlow<Boolean> = _canReadRecovery

        private val _isManualOverrideActive = MutableStateFlow(false)
        override val isManualOverrideActive: StateFlow<Boolean> = _isManualOverrideActive

        var syncCalls = mutableListOf<Boolean>()

        override suspend fun refreshStatus() = Unit
        override suspend fun syncFromHealthConnect() {
            syncCalls.add(false)
        }
        override suspend fun syncFromHealthConnect(force: Boolean) {
            syncCalls.add(force)
        }

        override fun applyManualOverride(
            weightKg: Double?,
            sleepHours: Double?,
            rhrBpm: Double?,
            baselineRhrBpm: Double?
        ) {
            _isManualOverrideActive.value = true
            _metrics.value = RecoveryMetrics(
                latestWeightKg = weightKg,
                sleepHours = sleepHours,
                restingHeartRateBpm = rhrBpm,
                baselineRhrBpm = baselineRhrBpm,
                fetchedAtEpochMs = 1_000L,
                source = RecoverySource.MANUAL
            )
        }

        override fun clearManualOverride() {
            _isManualOverrideActive.value = false
            _metrics.value = RecoveryMetrics()
        }
    }

    private class FakeHealthDataSource(
        var sdkStatusValue: HealthSdkStatus = HealthSdkStatus.UNAVAILABLE,
        var writeResult: Boolean = false
    ) : HealthDataSource {
        val writtenSessions = mutableListOf<WorkoutSession>()
        override fun getSdkStatus(): HealthSdkStatus = sdkStatusValue
        override fun requiredPermissions(): Set<String> = emptySet()
        override suspend fun getGrantedPermissions(): Set<String> = emptySet()
        override suspend fun fetchRecoveryMetrics(nowEpochMs: Long): RecoveryMetrics = RecoveryMetrics()
        override suspend fun writeWorkoutSession(session: WorkoutSession): Boolean {
            writtenSessions.add(session)
            return writeResult
        }
    }

    private class FakeOnDeviceCoachService : OnDeviceCoachService {
        var checkStatusCalls = 0
        var lastRecentSets: List<WorkoutSet> = emptyList()
        var resultToReturn = CoachResult(
            text = "Keep your shoulders pinned and drive smoothly for 8 clean reps.",
            generatedOnDevice = true,
            statusMessage = "Gemini Nano on-device"
        )

        override suspend fun checkStatus(): CoachModelStatus {
            checkStatusCalls += 1
            return CoachModelStatus.AVAILABLE
        }
        override fun downloadModel(): Flow<CoachDownloadProgress> = emptyFlow()

        override suspend fun generateCoachingNote(
            exercise: Exercise,
            recommendation: ExerciseRecommendation,
            recentSets: List<WorkoutSet>,
            recovery: RecoveryMetrics?
        ): CoachResult {
            lastRecentSets = recentSets
            return resultToReturn
        }

        override fun close() = Unit
    }

    private class FakeRestTimerNotifier : RestTimerNotifier {
        var lastShownRemaining: Int? = null
        var lastShownExercise: String? = null
        var dismissCount = 0

        override fun showOrUpdate(
            exerciseName: String,
            remainingSeconds: Int,
            totalSeconds: Int,
            isPaused: Boolean
        ) {
            lastShownExercise = exerciseName
            lastShownRemaining = remainingSeconds
        }

        override fun dismiss() {
            dismissCount += 1
        }

        override fun hasPostNotificationPermission(): Boolean = true
        override fun canPostPromotedNotifications(): Boolean = false
    }

    private class FakeDataBackupService : DataBackupService {
        var suggestedName = "liftiq-backup-2026-12-22.json"
        var exportResult = BackupCounts(
            customExercises = 0,
            routines = 3,
            sessions = 42,
            sets = 610,
            includesRecoveryOverride = false
        )
        var importResult = ImportResult(
            counts = BackupCounts(
                customExercises = 1,
                routines = 2,
                sessions = 5,
                sets = 24,
                includesRecoveryOverride = true
            ),
            skippedRows = 2
        )
        var exportError: Throwable? = null
        var previewError: Throwable? = null
        var importError: Throwable? = null
        var exportGate: CompletableDeferred<Unit>? = null
        var previewGate: CompletableDeferred<Unit>? = null
        var importGate: CompletableDeferred<Unit>? = null
        var previewResult = BackupPreview(
            counts = BackupCounts(
                customExercises = 2,
                routines = 1,
                sessions = 3,
                sets = 20,
                includesRecoveryOverride = false
            ),
            exportedAtEpochMs = 1_766_361_600_000L
        )
        val exportCalls = mutableListOf<String>()
        val previewCalls = mutableListOf<String>()
        val importCalls = mutableListOf<Pair<String, ImportMode>>()

        override suspend fun exportTo(uriString: String): BackupCounts {
            exportCalls.add(uriString)
            exportGate?.await()
            exportError?.let { throw it }
            return exportResult
        }

        override suspend fun preview(uriString: String): BackupPreview {
            previewCalls.add(uriString)
            previewGate?.await()
            previewError?.let { throw it }
            return previewResult
        }

        override suspend fun importFrom(uriString: String, mode: ImportMode): ImportResult {
            importCalls.add(uriString to mode)
            importGate?.await()
            importError?.let { throw it }
            return importResult
        }

        override fun suggestedFileName(nowEpochMs: Long): String = suggestedName
    }

    private fun createViewModel(
        timerScope: TestScope,
        initialExercises: List<Exercise> = listOf(
            Exercise(id = "bench", name = "Barbell Bench Press", muscleGroup = MuscleGroup.CHEST, equipment = "Barbell"),
            Exercise(id = "squat", name = "Barbell Squat", muscleGroup = MuscleGroup.LEGS, equipment = "Barbell")
        ),
        dataBackupService: FakeDataBackupService = FakeDataBackupService(),
        recoveryRepository: FakeRecoveryRepository = FakeRecoveryRepository(),
        healthDataSource: FakeHealthDataSource = FakeHealthDataSource(),
        workoutRepository: FakeWorkoutRepository = FakeWorkoutRepository(initialExercises = initialExercises),
        weightUnitStore: InMemoryWeightUnitPreferenceStore = InMemoryWeightUnitPreferenceStore(),
        trainingGoalStore: InMemoryTrainingGoalPreferenceStore = InMemoryTrainingGoalPreferenceStore()
    ): Triple<LiftIqViewModel, FakeRestTimerNotifier, FakeOnDeviceCoachService> {
        val notifier = FakeRestTimerNotifier()
        val coach = FakeOnDeviceCoachService()
        val timerManager = RestTimerManager(
            notifier = notifier,
            dispatcher = testDispatcher,
            scope = timerScope,
            elapsedRealtimeProvider = { timerScope.testScheduler.currentTime },
            wallClockProvider = { timerScope.testScheduler.currentTime }
        )
        val viewModel = LiftIqViewModel(
            workoutRepository = workoutRepository,
            recoveryRepository = recoveryRepository,
            recommendationEngine = WorkoutRecommendationEngine(),
            onDeviceCoachService = coach,
            restTimerManager = timerManager,
            healthDataSource = healthDataSource,
            restTimerNotifier = notifier,
            dataBackupService = dataBackupService,
            computationDispatcher = testDispatcher,
            weightUnitStore = weightUnitStore,
            trainingGoalStore = trainingGoalStore
        )
        return Triple(viewModel, notifier, coach)
    }

    @Test
    fun logSet_addsSetToLists_updatesRecommendation_andStartsRestTimer() = runTest(testDispatcher) {
        val (viewModel, notifier, _) = createViewModel(this)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        assertEquals("bench", viewModel.uiState.value.selectedExercise?.id)
        assertTrue(viewModel.uiState.value.sessionSets.isEmpty())
        assertTrue(viewModel.uiState.value.recentSets.isEmpty())
        assertEquals(0.0, viewModel.uiState.value.recommendation.suggestedWeightKg, 0.001)

        viewModel.logSet(weightKg = 100.0, reps = 10, rpe = 8.0)
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(1, state.sessionSets.size)
        assertEquals(1, state.recentSets.size)
        assertEquals(1, state.selectedExerciseHistory.size)
        assertEquals(100.0, state.sessionSets.first().weightKg, 0.001)
        assertEquals(10, state.sessionSets.first().reps)
        assertEquals(8.0, state.sessionSets.first().rpe, 0.001)

        // Recommendation should now progress +2.5 kg to 102.5 x 8
        assertEquals(102.5, state.recommendation.suggestedWeightKg, 0.001)
        assertEquals(8, state.recommendation.suggestedReps)

        // Rest timer should be running for 90s default on separate restTimerState stream
        val restTimer = viewModel.restTimerState.value
        assertTrue(restTimer.isRunning)
        assertEquals(90, restTimer.totalSeconds)
        assertEquals(90, restTimer.remainingSeconds)
        assertEquals("Barbell Bench Press", restTimer.exerciseName)
        assertEquals("Barbell Bench Press", notifier.lastShownExercise)
        assertEquals(90, notifier.lastShownRemaining)

        viewModel.stopRestTimer()
        collectJob.cancel()
    }

    @Test
    fun applyManualRecovery_sleepFiveHours_flipsReadinessToFatiguedAndUpdatesRecommendation() =
        runTest(testDispatcher) {
            val (viewModel, _, _) = createViewModel(this)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            viewModel.logSet(weightKg = 100.0, reps = 10, rpe = 8.0)
            runCurrent()
            assertEquals(102.5, viewModel.uiState.value.recommendation.suggestedWeightKg, 0.001)
            assertEquals(ReadinessState.UNKNOWN, viewModel.uiState.value.recommendation.readinessState)

            viewModel.applyManualRecovery(
                weightKg = 78.5,
                sleepHours = 5.0,
                rhrBpm = 60.0,
                baselineRhrBpm = 58.0
            )
            runCurrent()

            val state = viewModel.uiState.value
            assertTrue(state.isManualOverrideActive)
            assertEquals(ReadinessState.FATIGUED, state.recommendation.readinessState)
            // With sleep < 6h and RPE 8.0 (< 8.5), load increase is capped (holds 100 kg).
            assertEquals(100.0, state.recommendation.suggestedWeightKg, 0.001)
            assertEquals(14, state.effectiveWeeklyJunkThreshold)

            viewModel.stopRestTimer()
            collectJob.cancel()
        }

    @Test
    fun generateCoachingNote_updatesCoachUiStateLatestResult() = runTest(testDispatcher) {
        val (viewModel, _, coach) = createViewModel(this)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        assertEquals(CoachModelStatus.AVAILABLE, viewModel.uiState.value.coachUiState.modelStatus)

        viewModel.generateCoachingNote()
        runCurrent()

        val result = viewModel.uiState.value.coachUiState.latestResult
        assertNotNull(result)
        assertEquals(coach.resultToReturn.text, result?.text)
        assertTrue(result?.generatedOnDevice == true)
        assertEquals(false, viewModel.uiState.value.coachUiState.isGenerating)

        collectJob.cancel()
    }

    @Test
    fun startRoutine_startsSessionWithRoutineIdAndPopulatesActiveRoutine() = runTest(testDispatcher) {
        val (viewModel, _, _) = createViewModel(this, initialExercises = StarterExercises.all)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        viewModel.saveRoutine(
            routineId = null,
            name = "Back Day",
            items = listOf(
                RoutineExercise("lat_pulldown", targetSets = 4),
                RoutineExercise("chest_supported_row", targetSets = 3)
            )
        )
        runCurrent()

        val saved = viewModel.uiState.value.routines.firstOrNull()
        assertNotNull(saved)
        viewModel.startRoutine(saved!!.id)
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(saved.id, state.activeSession?.routineId)
        assertEquals(saved.id, state.activeRoutine?.id)
        assertEquals("lat_pulldown", state.selectedExerciseId)
        assertEquals("Back Day", state.activeSession?.title)

        collectJob.cancel()
    }

    @Test
    fun addCustomExercise_preservesCleanedInstructions_selectsExercise_andInvokesOnCreated() =
        runTest(testDispatcher) {
            val (viewModel, _, _) = createViewModel(this)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            var createdFromCallback: Exercise? = null
            viewModel.addCustomExercise(
                name = "Meadows Row",
                muscleGroup = MuscleGroup.BACK,
                equipment = "Landmine",
                movementPattern = MovementPattern.HORIZONTAL_PULL,
                primaryTargets = listOf(TargetMuscle.LATS, TargetMuscle.UPPER_BACK),
                instructions = listOf(
                    "  Stand perpendicular to the barbell end.  ",
                    "",
                    "   ",
                    "Pull elbow toward your hip and pause."
                ),
                onCreated = { createdFromCallback = it }
            )
            runCurrent()

            val expectedSteps = listOf(
                "Stand perpendicular to the barbell end.",
                "Pull elbow toward your hip and pause."
            )
            assertNotNull(createdFromCallback)
            assertEquals(expectedSteps, createdFromCallback?.instructions)

            val state = viewModel.uiState.value
            assertEquals(createdFromCallback?.id, state.selectedExerciseId)
            assertEquals(expectedSteps, state.selectedExercise?.instructions)
            assertEquals("Added Meadows Row.", state.snackbarMessage)

            collectJob.cancel()
        }

    @Test
    fun addCustomExercise_persistsEmphasisParentExerciseIdAndVariationLabel() =
        runTest(testDispatcher) {
            val (viewModel, _, _) = createViewModel(this)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            var createdFromCallback: Exercise? = null
            viewModel.addCustomExercise(
                name = "Bench Press (Larsen)",
                muscleGroup = MuscleGroup.CHEST,
                equipment = "Barbell",
                movementPattern = MovementPattern.HORIZONTAL_PUSH,
                primaryTargets = listOf(TargetMuscle.MID_CHEST),
                emphasis = "Chest stability without leg drive",
                instructions = listOf("Lift feet off the floor", "Press under control"),
                parentExerciseId = "bench",
                variationLabel = "  Larsen  ",
                onCreated = { createdFromCallback = it }
            )
            runCurrent()

            val created = createdFromCallback
            assertNotNull(created)
            assertEquals("Chest stability without leg drive", created?.emphasis)
            assertEquals("bench", created?.parentExerciseId)
            assertEquals("Larsen", created?.variationLabel)
            assertTrue(created?.isVariation == true)
            assertEquals("bench", created?.baseExerciseId)

            val selected = viewModel.uiState.value.selectedExercise
            assertEquals(created?.id, selected?.id)
            assertEquals("Chest stability without leg drive", selected?.emphasis)
            assertEquals("bench", selected?.parentExerciseId)
            assertEquals("Larsen", selected?.variationLabel)
            assertEquals("Added Bench Press (Larsen).", viewModel.uiState.value.snackbarMessage)

            collectJob.cancel()
        }

    @Test
    fun exportData_success_surfacesCountsInSnackbarAndDelegatesUri() = runTest(testDispatcher) {
        val backupService = FakeDataBackupService()
        val (viewModel, _, _) = createViewModel(this, dataBackupService = backupService)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        assertEquals("liftiq-backup-2026-12-22.json", viewModel.suggestedBackupFileName())

        viewModel.exportData("content://backup/export.json")
        runCurrent()

        assertEquals(listOf("content://backup/export.json"), backupService.exportCalls)
        assertEquals("Exported 3 routines, 42 workouts, 610 sets", viewModel.uiState.value.snackbarMessage)
        assertFalse(viewModel.uiState.value.dataTransferInProgress)

        backupService.exportResult = BackupCounts(0, 0, 1, 0, includesRecoveryOverride = false)
        viewModel.exportData("content://backup/single-workout.json")
        runCurrent()
        assertEquals("Exported 1 workout", viewModel.uiState.value.snackbarMessage)

        backupService.exportResult = BackupCounts(0, 0, 0, 0, includesRecoveryOverride = false)
        viewModel.exportData("content://backup/empty.json")
        runCurrent()
        assertEquals("Exported an empty backup", viewModel.uiState.value.snackbarMessage)

        collectJob.cancel()
    }

    @Test
    fun previewImport_successPopulatesPendingImport_andCancelClearsIt() = runTest(testDispatcher) {
        val backupService = FakeDataBackupService()
        val gate = CompletableDeferred<Unit>()
        backupService.previewGate = gate
        val (viewModel, _, _) = createViewModel(this, dataBackupService = backupService)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        assertNull(viewModel.uiState.value.pendingImport)

        viewModel.previewImport("content://backup/preview.json")
        runCurrent()
        assertTrue(viewModel.uiState.value.dataTransferInProgress)
        assertNull(viewModel.uiState.value.pendingImport)

        gate.complete(Unit)
        runCurrent()
        assertFalse(viewModel.uiState.value.dataTransferInProgress)
        assertEquals(listOf("content://backup/preview.json"), backupService.previewCalls)
        assertEquals(
            PendingBackupImport("content://backup/preview.json", backupService.previewResult),
            viewModel.uiState.value.pendingImport
        )
        assertNull(viewModel.uiState.value.snackbarMessage)

        viewModel.cancelImport()
        runCurrent()
        assertNull(viewModel.uiState.value.pendingImport)

        collectJob.cancel()
    }

    @Test
    fun previewImport_failureSurfacesSnackbarAndLeavesPendingImportNull() = runTest(testDispatcher) {
        val backupService = FakeDataBackupService()
        backupService.previewError = BackupException("This file isn't a valid LiftIQ backup")
        val (viewModel, _, _) = createViewModel(this, dataBackupService = backupService)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        viewModel.previewImport("content://backup/corrupt.json")
        runCurrent()

        assertFalse(viewModel.uiState.value.dataTransferInProgress)
        assertNull(viewModel.uiState.value.pendingImport)
        assertEquals("This file isn't a valid LiftIQ backup", viewModel.uiState.value.snackbarMessage)

        collectJob.cancel()
    }

    @Test
    fun importData_mergeAndReplace_passModeThroughClearPendingImportAndFormatCounts() =
        runTest(testDispatcher) {
            val backupService = FakeDataBackupService()
            val (viewModel, _, _) = createViewModel(this, dataBackupService = backupService)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            viewModel.previewImport("content://backup/merge.json")
            runCurrent()
            assertNotNull(viewModel.uiState.value.pendingImport)

            viewModel.importData("content://backup/merge.json", ImportMode.MERGE)
            runCurrent()

            assertNull(viewModel.uiState.value.pendingImport)
            assertEquals(
                "Imported 1 custom exercise, 2 routines, 5 workouts, 24 sets, recovery override (2 rows skipped)",
                viewModel.uiState.value.snackbarMessage
            )

            backupService.importResult = ImportResult(
                counts = BackupCounts(0, 0, 0, 0, includesRecoveryOverride = false),
                skippedRows = 0
            )
            viewModel.importData("content://backup/empty.json", ImportMode.REPLACE)
            runCurrent()

            assertEquals(
                listOf(
                    "content://backup/merge.json" to ImportMode.MERGE,
                    "content://backup/empty.json" to ImportMode.REPLACE
                ),
                backupService.importCalls
            )
            assertEquals("Imported an empty backup", viewModel.uiState.value.snackbarMessage)

            collectJob.cancel()
        }

    @Test
    fun exportAndImport_backupExceptionSurfacesMessage_andOtherExceptionsShowGenericMessage() =
        runTest(testDispatcher) {
            val backupService = FakeDataBackupService()
            val (viewModel, _, _) = createViewModel(this, dataBackupService = backupService)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            backupService.exportError = BackupException("Unsupported backup version")
            viewModel.exportData("content://backup/bad.json")
            runCurrent()
            assertEquals("Unsupported backup version", viewModel.uiState.value.snackbarMessage)
            assertFalse(viewModel.uiState.value.dataTransferInProgress)

            backupService.exportError = IllegalStateException("Disk full")
            viewModel.exportData("content://backup/fail.json")
            runCurrent()
            assertEquals("Export failed", viewModel.uiState.value.snackbarMessage)

            backupService.importError = BackupException("Invalid JSON file")
            viewModel.importData("content://backup/corrupt.json", ImportMode.MERGE)
            runCurrent()
            assertEquals("Invalid JSON file", viewModel.uiState.value.snackbarMessage)

            backupService.importError = RuntimeException("Boom")
            viewModel.importData("content://backup/crash.json", ImportMode.REPLACE)
            runCurrent()
            assertEquals("Import failed", viewModel.uiState.value.snackbarMessage)
            assertFalse(viewModel.uiState.value.dataTransferInProgress)

            collectJob.cancel()
        }

    @Test
    fun dataTransfer_tracksInProgressFlagAndIgnoresConcurrentCalls() = runTest(testDispatcher) {
        val backupService = FakeDataBackupService()
        val gate = CompletableDeferred<Unit>()
        backupService.exportGate = gate
        val (viewModel, _, _) = createViewModel(this, dataBackupService = backupService)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        assertFalse(viewModel.uiState.value.dataTransferInProgress)

        viewModel.exportData("content://backup/first.json")
        runCurrent()
        assertTrue(viewModel.uiState.value.dataTransferInProgress)

        // Second export or import while in progress should be ignored
        viewModel.exportData("content://backup/second.json")
        viewModel.importData("content://backup/third.json", ImportMode.MERGE)
        runCurrent()
        assertEquals(listOf("content://backup/first.json"), backupService.exportCalls)
        assertTrue(backupService.importCalls.isEmpty())

        gate.complete(Unit)
        runCurrent()
        assertFalse(viewModel.uiState.value.dataTransferInProgress)
        assertEquals("Exported 3 routines, 42 workouts, 610 sets", viewModel.uiState.value.snackbarMessage)

        collectJob.cancel()
    }

    @Test
    fun restTimerTicks_doNotTriggerUiStateEmissions() = runTest(testDispatcher) {
        val (viewModel, _, _) = createViewModel(this)
        var emissions = 0
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { emissions += 1 }
        }

        runCurrent()
        viewModel.startRestTimer(seconds = 90)
        runCurrent()
        val emissionsAfterStart = emissions

        advanceTimeBy(3_000L)
        runCurrent()

        assertEquals(87, viewModel.restTimerState.value.remainingSeconds)
        assertEquals(emissionsAfterStart, emissions)

        viewModel.stopRestTimer()
        collectJob.cancel()
    }

    @Test
    fun logSet_rejectsNonFiniteAndOutOfRangeValues() = runTest(testDispatcher) {
        val (viewModel, _, _) = createViewModel(this)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        val invalidInputs = listOf(
            Triple(Double.NaN, 8, 8.0),
            Triple(Double.POSITIVE_INFINITY, 8, 8.0),
            Triple(-1.0, 8, 8.0),
            Triple(100_000.5, 8, 8.0),
            Triple(100.0, 0, 8.0),
            Triple(100.0, 1001, 8.0),
            Triple(100.0, 8, 0.5),
            Triple(100.0, 8, 10.5),
            Triple(100.0, 8, Double.NaN)
        )
        invalidInputs.forEach { (weight, reps, rpe) ->
            viewModel.logSet(weightKg = weight, reps = reps, rpe = rpe)
            runCurrent()
            assertEquals(0, viewModel.uiState.value.sessionSets.size)
            assertEquals(
                "Enter valid weight (0–100000 kg), reps (1–1000), and RPE (1–10).",
                viewModel.uiState.value.snackbarMessage
            )
            viewModel.clearSnackbar()
            runCurrent()
        }

        collectJob.cancel()
    }

    @Test
    fun finishSession_writesWhenCanWriteExerciseEvenWithoutAllPermissions_andSkipsEmptySessions() =
        runTest(testDispatcher) {
            val recoveryRepo = FakeRecoveryRepository(
                initialSdkStatus = HealthSdkStatus.AVAILABLE,
                initialHasAllPermissions = false,
                initialCanWriteExercise = true,
                initialCanReadRecovery = false
            )
            val healthSource = FakeHealthDataSource(
                sdkStatusValue = HealthSdkStatus.AVAILABLE,
                writeResult = true
            )
            val (viewModel, _, _) = createViewModel(
                timerScope = this,
                recoveryRepository = recoveryRepo,
                healthDataSource = healthSource
            )
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            assertTrue(viewModel.uiState.value.canWriteHealthWorkouts)
            assertFalse(viewModel.uiState.value.hasHealthPermissions)

            // Empty session must skip Health Connect write.
            viewModel.startSession("Empty Session")
            runCurrent()
            viewModel.finishSession()
            runCurrent()
            assertTrue(healthSource.writtenSessions.isEmpty())
            assertEquals(
                "Workout finished (no sets logged, skipped Health Connect sync)",
                viewModel.uiState.value.snackbarMessage
            )

            // Session with >=1 set writes when canWriteHealthWorkouts == true.
            viewModel.startSession("Upper Day")
            runCurrent()
            viewModel.logSet(weightKg = 80.0, reps = 8, rpe = 8.0)
            runCurrent()
            viewModel.finishSession()
            runCurrent()
            assertEquals(1, healthSource.writtenSessions.size)
            assertEquals(
                "Session saved and synced to Health Connect.",
                viewModel.uiState.value.snackbarMessage
            )

            viewModel.stopRestTimer()
            collectJob.cancel()
        }

    @Test
    fun discardActiveSession_deletesSessionAndStopsRestTimer() = runTest(testDispatcher) {
        val workoutRepo = FakeWorkoutRepository()
        val (viewModel, notifier, _) = createViewModel(this, workoutRepository = workoutRepo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        viewModel.startSession("Temp Session")
        runCurrent()
        viewModel.logSet(weightKg = 60.0, reps = 10, rpe = 7.0)
        runCurrent()
        assertNotNull(viewModel.uiState.value.activeSession)
        assertTrue(viewModel.restTimerState.value.isRunning)

        val dismissCountBefore = notifier.dismissCount
        viewModel.discardActiveSession()
        runCurrent()

        assertEquals(1, workoutRepo.discardCalls)
        assertNull(viewModel.uiState.value.activeSession)
        assertTrue(viewModel.uiState.value.sessionSets.isEmpty())
        assertFalse(viewModel.restTimerState.value.isRunning)
        assertTrue(notifier.dismissCount > dismissCountBefore)
        assertEquals("Active workout discarded", viewModel.uiState.value.snackbarMessage)

        collectJob.cancel()
    }

    @Test
    fun applyManualRecovery_rejectsOutOfRangeValuesWithSnackbar() = runTest(testDispatcher) {
        val (viewModel, _, _) = createViewModel(this)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        viewModel.applyManualRecovery(weightKg = 10.0, sleepHours = null, rhrBpm = null, baselineRhrBpm = null)
        runCurrent()
        assertFalse(viewModel.uiState.value.isManualOverrideActive)
        assertEquals("Weight must be between 20 and 400 kg.", viewModel.uiState.value.snackbarMessage)

        viewModel.applyManualRecovery(weightKg = null, sleepHours = 25.0, rhrBpm = null, baselineRhrBpm = null)
        runCurrent()
        assertFalse(viewModel.uiState.value.isManualOverrideActive)
        assertEquals("Sleep hours must be between 0 and 24.", viewModel.uiState.value.snackbarMessage)

        viewModel.applyManualRecovery(weightKg = null, sleepHours = null, rhrBpm = Double.NaN, baselineRhrBpm = null)
        runCurrent()
        assertFalse(viewModel.uiState.value.isManualOverrideActive)
        assertEquals("Resting heart rate must be between 25 and 220 bpm.", viewModel.uiState.value.snackbarMessage)

        viewModel.applyManualRecovery(weightKg = null, sleepHours = null, rhrBpm = null, baselineRhrBpm = 250.0)
        runCurrent()
        assertFalse(viewModel.uiState.value.isManualOverrideActive)
        assertEquals("Baseline resting heart rate must be between 25 and 220 bpm.", viewModel.uiState.value.snackbarMessage)

        collectJob.cancel()
    }

    @Test
    fun generateCoachingNote_reusesModelStatusAndPassesNewestSetsFirst() = runTest(testDispatcher) {
        val (viewModel, _, coach) = createViewModel(this)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        val statusChecksAfterInit = coach.checkStatusCalls
        viewModel.logSet(weightKg = 80.0, reps = 10, rpe = 7.0)
        runCurrent()
        viewModel.logSet(weightKg = 90.0, reps = 8, rpe = 8.0)
        runCurrent()

        coach.resultToReturn = CoachResult(
            text = "Solid progression.",
            generatedOnDevice = true,
            modelStatus = CoachModelStatus.DOWNLOADABLE
        )
        viewModel.generateCoachingNote()
        runCurrent()

        assertEquals(statusChecksAfterInit, coach.checkStatusCalls)
        assertEquals(CoachModelStatus.DOWNLOADABLE, viewModel.uiState.value.coachUiState.modelStatus)
        assertEquals(listOf(90.0, 80.0), coach.lastRecentSets.map { it.weightKg })

        viewModel.stopRestTimer()
        collectJob.cancel()
    }

    @Test
    fun loggedSetCount_usesExerciseSetCountsBeyondRecentSetsCap() = runTest(testDispatcher) {
        val workoutRepo = FakeWorkoutRepository()
        val (viewModel, _, _) = createViewModel(this, workoutRepository = workoutRepo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        repeat(105) { idx ->
            workoutRepo.logSet(
                exerciseId = "bench",
                weightKg = 60.0,
                reps = 8,
                rpe = 7.0,
                performedAtEpochMs = idx.toLong()
            )
        }
        runCurrent()

        assertEquals(100, viewModel.uiState.value.recentSets.size)
        assertEquals(105, viewModel.uiState.value.loggedSetCount("bench"))

        collectJob.cancel()
    }

    @Test
    fun finishRoutineSession_autoUpdatesLoggedExerciseTemplatesTargetSetsAndRest_whilePreservingUnlogged() =
        runTest(testDispatcher) {
            val workoutRepo = FakeWorkoutRepository(initialExercises = StarterExercises.all)
            val (viewModel, _, _) = createViewModel(this, workoutRepository = workoutRepo)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            val benchTemplate = listOf(RoutineSetTemplate(weightKg = 75.0, reps = 10))
            val squatTemplate = listOf(RoutineSetTemplate(weightKg = 110.0, reps = 5))
            viewModel.saveRoutine(
                routineId = null,
                name = "Full Body",
                items = listOf(
                    RoutineExercise(
                        exerciseId = "barbell_bench_press",
                        targetSets = 3,
                        restSeconds = 90,
                        setTemplates = benchTemplate
                    ),
                    RoutineExercise(
                        exerciseId = "barbell_squat",
                        targetSets = 4,
                        restSeconds = 150,
                        setTemplates = squatTemplate
                    )
                )
            )
            runCurrent()

            val savedRoutine = viewModel.uiState.value.routines.single()
            viewModel.startRoutine(savedRoutine.id)
            runCurrent()

            viewModel.setExerciseRestSeconds("barbell_bench_press", 120)
            runCurrent()

            // Log 2 sets for bench with explicit timestamps so ordering is deterministic.
            val activeSessionId = viewModel.uiState.value.activeSession!!.id
            workoutRepo.logSet(
                exerciseId = "barbell_bench_press",
                weightKg = 82.5,
                reps = 8,
                rpe = 8.0,
                sessionId = activeSessionId,
                performedAtEpochMs = 1_000L
            )
            workoutRepo.logSet(
                exerciseId = "barbell_bench_press",
                weightKg = 85.0,
                reps = 6,
                rpe = 9.0,
                sessionId = activeSessionId,
                performedAtEpochMs = 2_000L
            )
            runCurrent()

            viewModel.finishSession()
            runCurrent()

            val updatedRoutine = viewModel.uiState.value.routines.single()
            val updatedBench = updatedRoutine.exercises[0]
            val preservedSquat = updatedRoutine.exercises[1]

            assertEquals("barbell_bench_press", updatedBench.exerciseId)
            assertEquals(2, updatedBench.targetSets)
            assertEquals(120, updatedBench.restSeconds)
            assertEquals(
                listOf(
                    RoutineSetTemplate(weightKg = 82.5, reps = 8),
                    RoutineSetTemplate(weightKg = 85.0, reps = 6)
                ),
                updatedBench.setTemplates
            )

            assertEquals("barbell_squat", preservedSquat.exerciseId)
            assertEquals(4, preservedSquat.targetSets)
            assertEquals(150, preservedSquat.restSeconds)
            assertEquals(squatTemplate, preservedSquat.setTemplates)
            assertTrue(
                viewModel.uiState.value.snackbarMessage?.contains("Routine weights updated.") == true
            )

            collectJob.cancel()
        }

    @Test
    fun lastSessionSetsByExercise_returnsMostRecentCompletedSessionSetsAndIgnoresActiveSession() =
        runTest(testDispatcher) {
            val workoutRepo = FakeWorkoutRepository()
            val (viewModel, _, _) = createViewModel(this, workoutRepository = workoutRepo)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            val s1 = workoutRepo.startSession(title = "Old Session", nowEpochMs = 1_000L)
            workoutRepo.logSet("bench", weightKg = 70.0, reps = 10, rpe = 7.0, sessionId = s1.id, performedAtEpochMs = 1_100L)
            workoutRepo.finishSession(s1.id, nowEpochMs = 1_500L)

            val s2 = workoutRepo.startSession(title = "Latest Completed", nowEpochMs = 2_000L)
            workoutRepo.logSet("bench", weightKg = 80.0, reps = 8, rpe = 8.0, sessionId = s2.id, performedAtEpochMs = 2_100L)
            workoutRepo.logSet("bench", weightKg = 82.5, reps = 7, rpe = 8.5, sessionId = s2.id, performedAtEpochMs = 2_200L)
            workoutRepo.finishSession(s2.id, nowEpochMs = 2_500L)

            val s3 = workoutRepo.startSession(title = "Active Session", nowEpochMs = 3_000L)
            workoutRepo.logSet("bench", weightKg = 90.0, reps = 5, rpe = 9.0, sessionId = s3.id, performedAtEpochMs = 3_100L)
            runCurrent()

            val lastBenchSets = viewModel.uiState.value.lastSessionSetsByExercise["bench"]
            assertNotNull(lastBenchSets)
            assertEquals(listOf(80.0, 82.5), lastBenchSets!!.map { it.weightKg })
            assertTrue(lastBenchSets.all { it.sessionId == s2.id })

            collectJob.cancel()
        }

    @Test
    fun completedWorkouts_listsNewestFirstAndDeleteCompletedSessionRemovesIt() =
        runTest(testDispatcher) {
            val workoutRepo = FakeWorkoutRepository()
            val (viewModel, _, _) = createViewModel(this, workoutRepository = workoutRepo)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            val older = workoutRepo.startSession(title = "Older Lift", nowEpochMs = 1_000L)
            workoutRepo.logSet("bench", weightKg = 60.0, reps = 10, rpe = 7.0, sessionId = older.id, performedAtEpochMs = 1_100L)
            workoutRepo.finishSession(older.id, nowEpochMs = 2_000L)

            val newer = workoutRepo.startSession(title = "Newer Lift", nowEpochMs = 5_000L)
            workoutRepo.logSet("squat", weightKg = 100.0, reps = 5, rpe = 8.0, sessionId = newer.id, performedAtEpochMs = 5_100L)
            workoutRepo.logSet("squat", weightKg = 105.0, reps = 5, rpe = 8.5, sessionId = newer.id, performedAtEpochMs = 5_200L)
            workoutRepo.finishSession(newer.id, nowEpochMs = 6_000L)
            runCurrent()

            val completed = viewModel.uiState.value.completedWorkouts
            assertEquals(listOf(newer.id, older.id), completed.map { it.session.id })
            assertEquals(2, completed.first().totalSets)
            assertEquals(1025.0, completed.first().totalVolumeKg, 0.001)

            viewModel.deleteCompletedSession(older.id)
            runCurrent()

            assertEquals(listOf(newer.id), viewModel.uiState.value.completedWorkouts.map { it.session.id })
            assertEquals("Workout deleted", viewModel.uiState.value.snackbarMessage)

            collectJob.cancel()
        }

    @Test
    fun activeWorkoutExercises_startAddAndRemoveManageIdsAndActiveSets() =
        runTest(testDispatcher) {
            val exercises = listOf(
                Exercise(id = "bench", name = "Bench Press", muscleGroup = MuscleGroup.CHEST, equipment = "Barbell"),
                Exercise(id = "squat", name = "Squat", muscleGroup = MuscleGroup.LEGS, equipment = "Barbell"),
                Exercise(id = "row", name = "Barbell Row", muscleGroup = MuscleGroup.BACK, equipment = "Barbell")
            )
            val (viewModel, _, _) = createViewModel(this, initialExercises = exercises)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            viewModel.startWorkoutWithExercises(
                title = "Push & Pull",
                exerciseIds = listOf("bench", "squat", "bench")
            )
            runCurrent()

            assertEquals("Push & Pull", viewModel.uiState.value.activeSession?.title)
            assertEquals(listOf("bench", "squat"), viewModel.uiState.value.activeWorkoutExerciseIds)
            assertEquals("bench", viewModel.uiState.value.selectedExerciseId)
            assertFalse(viewModel.uiState.value.isActiveWorkoutMinimized)

            viewModel.addExerciseToActiveWorkout("row")
            runCurrent()
            assertEquals(listOf("bench", "squat", "row"), viewModel.uiState.value.activeWorkoutExerciseIds)
            assertEquals("row", viewModel.uiState.value.selectedExerciseId)

            viewModel.logSetForExercise("squat", weightKg = 100.0, reps = 5, rpe = 8.0)
            runCurrent()
            assertEquals(1, viewModel.uiState.value.sessionSets.count { it.exerciseId == "squat" })

            viewModel.removeExerciseFromActiveWorkout("squat")
            runCurrent()
            assertEquals(listOf("bench", "row"), viewModel.uiState.value.activeWorkoutExerciseIds)
            assertTrue(viewModel.uiState.value.sessionSets.none { it.exerciseId == "squat" })

            viewModel.stopRestTimer()
            collectJob.cancel()
        }

    @Test
    fun logSetForExercise_andUpdateLoggedSet_persistChangesAndUseExerciseRestSeconds() =
        runTest(testDispatcher) {
            val (viewModel, _, _) = createViewModel(this)
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            viewModel.startWorkoutWithExercises(title = "Leg Focus", exerciseIds = listOf("bench", "squat"))
            runCurrent()
            viewModel.setExerciseRestSeconds("squat", 150)
            runCurrent()

            viewModel.logSetForExercise(exerciseId = "squat", weightKg = 120.0, reps = 5, rpe = 8.5)
            runCurrent()

            val logged = viewModel.uiState.value.sessionSets.single()
            assertEquals("squat", logged.exerciseId)
            assertEquals(120.0, logged.weightKg, 0.001)
            assertEquals(5, logged.reps)
            assertEquals(8.5, logged.rpe, 0.001)
            assertEquals(150, viewModel.restTimerState.value.totalSeconds)
            assertEquals("Barbell Squat", viewModel.restTimerState.value.exerciseName)

            viewModel.updateLoggedSet(setId = logged.id, weightKg = 125.0, reps = 6, rpe = 9.0)
            runCurrent()

            val updated = viewModel.uiState.value.sessionSets.single()
            assertEquals(125.0, updated.weightKg, 0.001)
            assertEquals(6, updated.reps)
            assertEquals(9.0, updated.rpe, 0.001)

            viewModel.stopRestTimer()
            collectJob.cancel()
        }

    @Test
    fun setPalette_updatesSelectedPaletteInUiState() = runTest(testDispatcher) {
        val (viewModel, _, _) = createViewModel(this)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        runCurrent()
        assertEquals(LiftIqPalette.VOLT_LIME, viewModel.uiState.value.selectedPalette)

        viewModel.setPalette(LiftIqPalette.HEVY_COBALT)
        runCurrent()
        assertEquals(LiftIqPalette.HEVY_COBALT, viewModel.uiState.value.selectedPalette)

        viewModel.setPalette(LiftIqPalette.PULSE_VIOLET)
        runCurrent()
        assertEquals(LiftIqPalette.PULSE_VIOLET, viewModel.uiState.value.selectedPalette)

        collectJob.cancel()
    }

    @Test
    fun setWeightUnitAndTrainingGoal_persistAndRecomputeRecommendationsAndThresholds() =
        runTest(testDispatcher) {
            val unitStore = InMemoryWeightUnitPreferenceStore()
            val goalStore = InMemoryTrainingGoalPreferenceStore()
            val (viewModel, _, _) = createViewModel(
                timerScope = this,
                weightUnitStore = unitStore,
                trainingGoalStore = goalStore
            )
            val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            runCurrent()
            assertEquals(WeightUnit.KG, viewModel.uiState.value.weightUnit)
            assertEquals(TrainingGoal.HYPERTROPHY, viewModel.uiState.value.trainingGoal)
            assertEquals(16, viewModel.uiState.value.effectiveWeeklyJunkThreshold)

            viewModel.startWorkoutWithExercises("Upper", listOf("bench", "squat"))
            runCurrent()
            val oneThirtyFiveKg = WeightUnit.LBS.toKg(135.0)
            viewModel.logSetForExercise("bench", weightKg = oneThirtyFiveKg, reps = 10, rpe = 8.0)
            runCurrent()

            viewModel.setWeightUnit(WeightUnit.LBS)
            runCurrent()
            assertEquals(WeightUnit.LBS, unitStore.load())
            assertEquals(WeightUnit.LBS, viewModel.uiState.value.weightUnit)
            assertEquals(WeightUnit.LBS, viewModel.uiState.value.recommendation.weightUnit)
            assertEquals(WeightUnit.LBS, viewModel.uiState.value.recommendationsByExercise["squat"]?.weightUnit)
            assertEquals(140.0, WeightUnit.LBS.fromKg(viewModel.uiState.value.recommendation.suggestedWeightKg), 0.001)
            assertTrue(viewModel.uiState.value.recommendation.rationale.contains("+5 lbs"))

            viewModel.setTrainingGoal(TrainingGoal.STRENGTH)
            runCurrent()
            assertEquals(TrainingGoal.STRENGTH, goalStore.load())
            assertEquals(TrainingGoal.STRENGTH, viewModel.uiState.value.trainingGoal)
            assertEquals(TrainingGoal.STRENGTH, viewModel.uiState.value.recommendation.goal)
            assertEquals(4, viewModel.uiState.value.recommendation.suggestedReps)
            assertEquals(4, viewModel.uiState.value.recommendationsByExercise["squat"]?.suggestedReps)
            assertEquals(12, viewModel.uiState.value.effectiveWeeklyJunkThreshold)

            viewModel.setTrainingGoal(TrainingGoal.MAINTAIN)
            runCurrent()
            assertEquals(10, viewModel.uiState.value.effectiveWeeklyJunkThreshold)
            assertEquals(oneThirtyFiveKg, viewModel.uiState.value.recommendation.suggestedWeightKg, 0.001)
            assertEquals(10, viewModel.uiState.value.recommendation.suggestedReps)

            // Validation message reflects LBS range
            viewModel.logSet(weightKg = -1.0, reps = 8, rpe = 8.0)
            runCurrent()
            assertEquals(
                "Enter valid weight (0–220000 lbs), reps (1–1000), and RPE (1–10).",
                viewModel.uiState.value.snackbarMessage
            )

            viewModel.applyManualRecovery(weightKg = 10.0, sleepHours = null, rhrBpm = null, baselineRhrBpm = null)
            runCurrent()
            assertEquals(
                "Weight must be between 45 and 880 lbs.",
                viewModel.uiState.value.snackbarMessage
            )

            // Logged snackbar uses active unit
            viewModel.logSet(weightKg = WeightUnit.LBS.toKg(140.0), reps = 8, rpe = 7.5)
            runCurrent()
            assertTrue(viewModel.uiState.value.snackbarMessage?.startsWith("Logged 140 lbs × 8") == true)

            viewModel.stopRestTimer()
            collectJob.cancel()
        }
}
