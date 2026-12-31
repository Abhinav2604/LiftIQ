package com.healthapp.liftiq.data.ai

import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.TrainingGoal
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSet
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MlKitGeminiNanoCoachServiceTest {

    private val sampleExercise = Exercise(
        id = "bench",
        name = "Barbell Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = "Barbell"
    )

    private val sampleRecommendation = ExerciseRecommendation(
        suggestedWeightKg = 82.5,
        suggestedReps = 8,
        isJunkVolumeWarning = false,
        readinessState = ReadinessState.OPTIMAL,
        rationale = "Progress by 2.5 kg."
    )

    private val sampleSets = listOf(
        WorkoutSet(
            id = "set-1",
            sessionId = "session-1",
            exerciseId = "bench",
            weightKg = 80.0,
            reps = 8,
            rpe = 8.0,
            performedAtEpochMs = 1_000L
        )
    )

    @Test
    fun checkStatus_whenModelProviderThrows_returnsUnavailableAndLogsWarning() = runTest {
        val logged = mutableListOf<Pair<String, Throwable?>>()
        val failure = IllegalStateException("Init failed")
        val service = MlKitGeminiNanoCoachService(
            modelProvider = { throw failure },
            logger = { message, error -> logged += message to error }
        )

        val status = service.checkStatus()

        assertEquals(CoachModelStatus.UNAVAILABLE, status)
        assertEquals(1, logged.size)
        assertTrue(logged.single().first.contains("IllegalStateException"))
        assertEquals(failure, logged.single().second)
    }

    @Test
    fun generateCoachingNote_whenModelProviderThrows_returnsNonBlankFallbackNote() = runTest {
        val logged = mutableListOf<Pair<String, Throwable?>>()
        val service = MlKitGeminiNanoCoachService(
            modelProvider = { throw IllegalStateException("Init failed") },
            logger = { message, error -> logged += message to error }
        )

        val result = service.generateCoachingNote(
            exercise = sampleExercise,
            recommendation = sampleRecommendation,
            recentSets = sampleSets,
            recovery = RecoveryMetrics(sleepHours = 7.8)
        )

        assertTrue(result.text.isNotBlank())
        assertFalse(result.generatedOnDevice)
        assertEquals(CoachModelStatus.UNAVAILABLE, result.modelStatus)
        assertEquals(1, logged.size)
    }

    @Test
    fun downloadModel_whenModelProviderThrows_emitsFailedAndLogsWarning() = runTest {
        val logged = mutableListOf<Pair<String, Throwable?>>()
        val service = MlKitGeminiNanoCoachService(
            modelProvider = { throw IllegalStateException("Init failed") },
            logger = { message, error -> logged += message to error }
        )

        val emissions = service.downloadModel().toList()

        assertEquals(1, emissions.size)
        assertTrue(emissions.single() is CoachDownloadProgress.Failed)
        assertEquals(1, logged.size)
    }

    @Test
    fun defaultLogger_doesNotCrashOnJvmWhenModelProviderThrows() = runTest {
        val service = MlKitGeminiNanoCoachService(
            modelProvider = { throw IllegalStateException("Init failed") }
        )

        val status = service.checkStatus()

        assertEquals(CoachModelStatus.UNAVAILABLE, status)
    }

    @Test
    fun sanitizePromptField_stripsControlCharsQuotesAndRespectsMaxLength() {
        val raw = "  Bench\n\t\r\"Press\" \u0007with very long suffix beyond sixty chars limit  "
        val sanitized = MlKitGeminiNanoCoachService.sanitizePromptField(raw, maxLength = 24)

        assertFalse(sanitized.contains('"'))
        assertFalse(sanitized.any { it.isISOControl() })
        assertTrue(sanitized.length <= 24)
        assertEquals("Bench 'Press' with very", sanitized)
        assertEquals("'", MlKitGeminiNanoCoachService.sanitizePromptField("\""))
        assertEquals("Unknown", MlKitGeminiNanoCoachService.sanitizePromptField("\n\t\u0000   "))
    }

    @Test
    fun buildGroundedPrompt_andFallback_useLbsAndStrengthOrMaintainGoal() {
        val service = MlKitGeminiNanoCoachService(
            modelProvider = { throw IllegalStateException("Unused") }
        )
        val lbsRec = ExerciseRecommendation(
            suggestedWeightKg = WeightUnit.LBS.toKg(140.0),
            suggestedReps = 5,
            isJunkVolumeWarning = false,
            readinessState = ReadinessState.OPTIMAL,
            rationale = "Progress +5 lbs to 140 lbs × 5 reps.",
            goal = TrainingGoal.STRENGTH,
            weightUnit = WeightUnit.LBS
        )
        val lbsSets = listOf(
            WorkoutSet(
                id = "set-lbs-1",
                sessionId = "session-1",
                exerciseId = "bench",
                weightKg = WeightUnit.LBS.toKg(135.0),
                reps = 6,
                rpe = 8.0,
                performedAtEpochMs = 2_000L
            )
        )

        val prompt = service.buildGroundedPrompt(
            exercise = sampleExercise,
            recommendation = lbsRec,
            recentSets = lbsSets,
            recovery = RecoveryMetrics(sleepHours = 8.0)
        )
        assertTrue(prompt.contains("Training goal: Strength"))
        assertTrue(prompt.contains("Computed target: 140 lbs for 5 reps"))
        assertTrue(prompt.contains("135 lbs x 6 reps @ RPE 8"))

        val fallback = service.buildFallbackNote(
            exercise = sampleExercise,
            recommendation = lbsRec,
            recentSets = lbsSets,
            recovery = RecoveryMetrics(sleepHours = 8.0)
        )
        assertTrue(fallback.contains("140 lbs x 5 reps"))
        assertTrue(fallback.contains("strength"))

        val maintainRec = lbsRec.copy(
            suggestedReps = 8,
            goal = TrainingGoal.MAINTAIN,
            rationale = "Maintain goal: hold 140 lbs × 8 reps."
        )
        val maintainPrompt = service.buildGroundedPrompt(
            exercise = sampleExercise,
            recommendation = maintainRec,
            recentSets = lbsSets,
            recovery = RecoveryMetrics(sleepHours = 7.5)
        )
        assertTrue(maintainPrompt.contains("Training goal: Maintain"))

        val maintainFallback = service.buildFallbackNote(
            exercise = sampleExercise,
            recommendation = maintainRec,
            recentSets = lbsSets,
            recovery = RecoveryMetrics(sleepHours = 7.5)
        )
        assertTrue(maintainFallback.contains("140 lbs x 8 reps"))
        assertTrue(maintainFallback.contains("maintain"))
    }
}
