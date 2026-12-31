package com.healthapp.liftiq.domain

import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.RecoverySource
import com.healthapp.liftiq.domain.model.TrainingGoal
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.domain.usecase.WorkoutRecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutRecommendationEngineTest {

    private val engine = WorkoutRecommendationEngine()

    private fun set(
        id: String,
        sessionId: String,
        weightKg: Double,
        reps: Int,
        rpe: Double,
        performedAtEpochMs: Long,
        exerciseId: String = "bench_press"
    ) = WorkoutSet(
        id = id,
        sessionId = sessionId,
        exerciseId = exerciseId,
        weightKg = weightKg,
        reps = reps,
        rpe = rpe,
        performedAtEpochMs = performedAtEpochMs
    )

    @Test
    fun emptyHistory_withoutRecovery_returnsBaselineAndUnknownReadiness() {
        val rec = engine.recommend(history = emptyList(), weeklyMuscleGroupSets = 0, recovery = null)

        assertEquals(0.0, rec.suggestedWeightKg, 0.001)
        assertEquals(8, rec.suggestedReps)
        assertFalse(rec.isJunkVolumeWarning)
        assertEquals(ReadinessState.UNKNOWN, rec.readinessState)
        assertTrue(rec.rationale.contains("No logged sets yet"))
    }

    @Test
    fun emptyHistory_withRecoveryMetrics_surfacesReadinessContext() {
        val recovery = RecoveryMetrics(
            sleepHours = 7.8,
            restingHeartRateBpm = 56.0,
            baselineRhrBpm = 56.0,
            source = RecoverySource.HEALTH_CONNECT
        )
        val rec = engine.recommend(history = emptyList(), weeklyMuscleGroupSets = 0, recovery = recovery)

        assertEquals(0.0, rec.suggestedWeightKg, 0.001)
        assertEquals(8, rec.suggestedReps)
        assertFalse(rec.isJunkVolumeWarning)
        assertEquals(ReadinessState.OPTIMAL, rec.readinessState)
        assertTrue(rec.rationale.contains("Optimal"))
        assertTrue(rec.rationale.contains("7.8h sleep"))
        assertTrue(rec.rationale.contains("No logged sets yet"))
    }

    @Test
    fun doubleProgression_topRepsAtLowRpe_addsTwoPointFiveKgAndResetsToMinReps() {
        val history = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 10, rpe = 8.5, performedAtEpochMs = 1_000L)
        )
        val rec = engine.recommend(history = history)

        assertEquals(102.5, rec.suggestedWeightKg, 0.001)
        assertEquals(8, rec.suggestedReps)
        assertFalse(rec.isJunkVolumeWarning)
        assertEquals(ReadinessState.UNKNOWN, rec.readinessState)
        assertTrue(rec.rationale.contains("+2.5 kg"))
    }

    @Test
    fun doubleProgression_insideRepRange_holdsWeightAndAddsOneRep() {
        val history = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 8, rpe = 8.0, performedAtEpochMs = 1_000L)
        )
        val rec = engine.recommend(history = history)

        assertEquals(100.0, rec.suggestedWeightKg, 0.001)
        assertEquals(9, rec.suggestedReps)
        assertFalse(rec.isJunkVolumeWarning)
        assertTrue(rec.rationale.contains("Hold 100 kg"))
    }

    @Test
    fun doubleProgression_topRepsButHighRpeUnderCeiling_holdsAtMaxReps() {
        val history = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 80.0, reps = 10, rpe = 9.0, performedAtEpochMs = 1_000L)
        )
        val rec = engine.recommend(history = history)

        assertEquals(80.0, rec.suggestedWeightKg, 0.001)
        assertEquals(10, rec.suggestedReps)
        assertFalse(rec.isJunkVolumeWarning)
    }

    @Test
    fun highRpe_triggersFivePercentDeloadRoundedToHalfKg() {
        // 87.5 * 0.95 = 83.125 -> rounded to nearest 0.5 kg = 83.0
        val history = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 87.5, reps = 8, rpe = 9.5, performedAtEpochMs = 1_000L)
        )
        val rec = engine.recommend(history = history)

        assertEquals(83.0, rec.suggestedWeightKg, 0.001)
        assertEquals(8, rec.suggestedReps)
        assertTrue(rec.rationale.contains("Deload 5%"))

        // 100 * 0.95 = 95.0
        val rec100 = engine.recommend(
            history = listOf(set("s2", "sess1", 100.0, 9, 10.0, 2_000L))
        )
        assertEquals(95.0, rec100.suggestedWeightKg, 0.001)
        assertEquals(8, rec100.suggestedReps)

        // 65 * 0.95 = 61.75 -> rounded to nearest 0.5 kg = 62.0
        val rec65 = engine.recommend(
            history = listOf(set("s3", "sess1", 65.0, 8, 9.5, 3_000L))
        )
        assertEquals(62.0, rec65.suggestedWeightKg, 0.001)
    }

    @Test
    fun sharpSessionOverSessionRepDrop_atSameOrLowerLoad_triggersDeload() {
        val history = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 10, rpe = 8.0, performedAtEpochMs = 1_000L),
            set(id = "s2", sessionId = "sess2", weightKg = 100.0, reps = 8, rpe = 8.0, performedAtEpochMs = 2_000L)
        )
        val rec = engine.recommend(history = history)

        assertEquals(95.0, rec.suggestedWeightKg, 0.001)
        assertEquals(8, rec.suggestedReps)
        assertTrue(rec.rationale.contains("sharp rep drop"))
    }

    @Test
    fun fewerRepsAtHeavierLoad_isNotASharpRepDrop() {
        val history = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 10, rpe = 8.0, performedAtEpochMs = 1_000L),
            set(id = "s2", sessionId = "sess2", weightKg = 105.0, reps = 8, rpe = 8.0, performedAtEpochMs = 2_000L)
        )
        val rec = engine.recommend(history = history)

        // Should hold 105 kg and push for 9 reps rather than deloading.
        assertEquals(105.0, rec.suggestedWeightKg, 0.001)
        assertEquals(9, rec.suggestedReps)
        assertFalse(rec.rationale.contains("Deload"))
        assertFalse(rec.rationale.contains("sharp rep drop"))
    }

    @Test
    fun sleepUnderSixHours_triggersFatiguedReadinessAndCapsLoadIncrease() {
        val recovery = RecoveryMetrics(sleepHours = 5.5, source = RecoverySource.MANUAL)
        val history = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 10, rpe = 8.0, performedAtEpochMs = 1_000L)
        )
        val rec = engine.recommend(history = history, recovery = recovery)

        assertEquals(ReadinessState.FATIGUED, rec.readinessState)
        assertEquals(100.0, rec.suggestedWeightKg, 0.001)
        assertEquals(10, rec.suggestedReps)
        assertTrue(rec.rationale.contains("capped while fatigued"))
    }

    @Test
    fun sleepUnderSixHours_withRpeAtLeastEightPointFive_triggersDeload() {
        val recovery = RecoveryMetrics(sleepHours = 5.0, source = RecoverySource.MANUAL)
        val history = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 10, rpe = 8.5, performedAtEpochMs = 1_000L)
        )
        val rec = engine.recommend(history = history, recovery = recovery)

        assertEquals(ReadinessState.FATIGUED, rec.readinessState)
        assertEquals(95.0, rec.suggestedWeightKg, 0.001)
        assertEquals(8, rec.suggestedReps)
        assertTrue(rec.rationale.contains("Deload 5%"))
        assertTrue(rec.rationale.contains("fatigued readiness"))
    }

    @Test
    fun elevatedRhr_triggersFatiguedAndLowersJunkVolumeThresholdToFourteen() {
        val recovery = RecoveryMetrics(
            sleepHours = 7.5,
            restingHeartRateBpm = 65.0,
            baselineRhrBpm = 60.0, // +5 bpm -> FATIGUED
            source = RecoverySource.HEALTH_CONNECT
        )
        val flatHistory = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 9, rpe = 8.0, performedAtEpochMs = 1_000L),
            set(id = "s2", sessionId = "sess2", weightKg = 100.0, reps = 9, rpe = 8.0, performedAtEpochMs = 2_000L)
        )

        val atThreshold = engine.recommend(
            history = flatHistory,
            weeklyMuscleGroupSets = 14,
            recovery = recovery
        )
        assertEquals(ReadinessState.FATIGUED, atThreshold.readinessState)
        assertFalse(atThreshold.isJunkVolumeWarning)

        val aboveThreshold = engine.recommend(
            history = flatHistory,
            weeklyMuscleGroupSets = 15,
            recovery = recovery
        )
        assertEquals(ReadinessState.FATIGUED, aboveThreshold.readinessState)
        assertTrue(aboveThreshold.isJunkVolumeWarning)
        assertTrue(aboveThreshold.rationale.contains("14-set threshold"))
    }

    @Test
    fun moderateReadiness_bySleepOrRhr_progressesAtEightPointZeroAndHoldsAtEightPointFive() {
        val sleepModerate = RecoveryMetrics(sleepHours = 6.5, source = RecoverySource.MANUAL)
        val rhrModerate = RecoveryMetrics(
            sleepHours = 8.0,
            restingHeartRateBpm = 63.0,
            baselineRhrBpm = 60.0, // +3 bpm -> MODERATE
            source = RecoverySource.HEALTH_CONNECT
        )

        val historyAt8 = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 10, rpe = 8.0, performedAtEpochMs = 1_000L)
        )
        val recSleepProgress = engine.recommend(history = historyAt8, recovery = sleepModerate)
        assertEquals(ReadinessState.MODERATE, recSleepProgress.readinessState)
        assertEquals(102.5, recSleepProgress.suggestedWeightKg, 0.001)
        assertEquals(8, recSleepProgress.suggestedReps)

        val recRhrProgress = engine.recommend(history = historyAt8, recovery = rhrModerate)
        assertEquals(ReadinessState.MODERATE, recRhrProgress.readinessState)
        assertEquals(102.5, recRhrProgress.suggestedWeightKg, 0.001)
        assertEquals(8, recRhrProgress.suggestedReps)

        val historyAt85 = listOf(
            set(id = "s2", sessionId = "sess1", weightKg = 100.0, reps = 10, rpe = 8.5, performedAtEpochMs = 1_000L)
        )
        val recSleepHold = engine.recommend(history = historyAt85, recovery = sleepModerate)
        assertEquals(ReadinessState.MODERATE, recSleepHold.readinessState)
        assertEquals(100.0, recSleepHold.suggestedWeightKg, 0.001)
        assertEquals(10, recSleepHold.suggestedReps)

        val recRhrHold = engine.recommend(history = historyAt85, recovery = rhrModerate)
        assertEquals(ReadinessState.MODERATE, recRhrHold.readinessState)
        assertEquals(100.0, recRhrHold.suggestedWeightKg, 0.001)
        assertEquals(10, recRhrHold.suggestedReps)
    }

    @Test
    fun junkVolume_triggersAboveDefaultThresholdWhenFlat_andDoesNotTriggerWhenProgressing() {
        val flatHistory = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 9, rpe = 8.0, performedAtEpochMs = 1_000L),
            set(id = "s2", sessionId = "sess2", weightKg = 100.0, reps = 9, rpe = 8.0, performedAtEpochMs = 2_000L)
        )
        val at16 = engine.recommend(history = flatHistory, weeklyMuscleGroupSets = 16)
        assertFalse(at16.isJunkVolumeWarning)

        val at17 = engine.recommend(history = flatHistory, weeklyMuscleGroupSets = 17)
        assertTrue(at17.isJunkVolumeWarning)
        assertTrue(at17.rationale.contains("16-set threshold"))

        val progressingHistory = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 8, rpe = 8.0, performedAtEpochMs = 1_000L),
            set(id = "s2", sessionId = "sess2", weightKg = 100.0, reps = 10, rpe = 8.0, performedAtEpochMs = 2_000L)
        )
        val progressingAt20 = engine.recommend(history = progressingHistory, weeklyMuscleGroupSets = 20)
        assertFalse(progressingAt20.isJunkVolumeWarning)
    }

    @Test
    fun outOfOrderSessions_precomputedLatestTimestampSelectsCorrectPreviousSession() {
        val history = listOf(
            set(id = "s3", sessionId = "sess3", weightKg = 100.0, reps = 8, rpe = 8.0, performedAtEpochMs = 3_000L),
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 6, rpe = 8.0, performedAtEpochMs = 1_000L),
            set(id = "s2", sessionId = "sess2", weightKg = 100.0, reps = 10, rpe = 8.0, performedAtEpochMs = 2_000L)
        )
        // sess2 (10 reps @ 100 kg) precedes sess3 (8 reps @ 100 kg), so sharp rep drop triggers deload.
        val rec = engine.recommend(history = history)

        assertEquals(95.0, rec.suggestedWeightKg, 0.001)
        assertEquals(8, rec.suggestedReps)
        assertTrue(rec.rationale.contains("sharp rep drop"))
    }

    @Test
    fun workoutSetEstimatedOneRepMax_epleyFormulaAndZeroGuards() {
        val standard = set("s1", "sess1", weightKg = 100.0, reps = 10, rpe = 8.0, performedAtEpochMs = 1L)
        // 100 * (1 + 10/30) = 133.3333...
        assertEquals(133.3333, standard.estimatedOneRepMax, 0.001)

        val zeroWeight = set("s2", "sess1", weightKg = 0.0, reps = 10, rpe = 8.0, performedAtEpochMs = 1L)
        assertEquals(0.0, zeroWeight.estimatedOneRepMax, 0.0001)

        val negativeWeight = set("s3", "sess1", weightKg = -20.0, reps = 10, rpe = 8.0, performedAtEpochMs = 1L)
        assertEquals(0.0, negativeWeight.estimatedOneRepMax, 0.0001)

        val zeroReps = set("s4", "sess1", weightKg = 100.0, reps = 0, rpe = 8.0, performedAtEpochMs = 1L)
        assertEquals(0.0, zeroReps.estimatedOneRepMax, 0.0001)

        val negativeReps = set("s5", "sess1", weightKg = 100.0, reps = -3, rpe = 8.0, performedAtEpochMs = 1L)
        assertEquals(0.0, negativeReps.estimatedOneRepMax, 0.0001)
    }

    @Test
    fun strengthGoal_usesFourToSixRepRange_andTwelveOrTenJunkThresholds() {
        val emptyRec = engine.recommend(history = emptyList(), goal = TrainingGoal.STRENGTH)
        assertEquals(4, emptyRec.suggestedReps)
        assertEquals(TrainingGoal.STRENGTH, emptyRec.goal)
        assertTrue(emptyRec.rationale.contains("4 clean reps"))

        val progressHistory = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 6, rpe = 8.5, performedAtEpochMs = 1_000L)
        )
        val progressed = engine.recommend(history = progressHistory, goal = TrainingGoal.STRENGTH)
        assertEquals(102.5, progressed.suggestedWeightKg, 0.001)
        assertEquals(4, progressed.suggestedReps)
        assertTrue(progressed.rationale.contains("+2.5 kg"))

        val buildHistory = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 4, rpe = 8.0, performedAtEpochMs = 1_000L)
        )
        val build = engine.recommend(history = buildHistory, goal = TrainingGoal.STRENGTH)
        assertEquals(100.0, build.suggestedWeightKg, 0.001)
        assertEquals(5, build.suggestedReps)

        assertEquals(12, engine.effectiveWeeklyJunkThreshold(ReadinessState.OPTIMAL, TrainingGoal.STRENGTH))
        assertEquals(10, engine.effectiveWeeklyJunkThreshold(ReadinessState.FATIGUED, TrainingGoal.STRENGTH))

        val flatHistory = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 5, rpe = 8.0, performedAtEpochMs = 1_000L),
            set(id = "s2", sessionId = "sess2", weightKg = 100.0, reps = 5, rpe = 8.0, performedAtEpochMs = 2_000L)
        )
        assertFalse(engine.recommend(flatHistory, weeklyMuscleGroupSets = 12, goal = TrainingGoal.STRENGTH).isJunkVolumeWarning)
        val overDefault = engine.recommend(flatHistory, weeklyMuscleGroupSets = 13, goal = TrainingGoal.STRENGTH)
        assertTrue(overDefault.isJunkVolumeWarning)
        assertTrue(overDefault.rationale.contains("12-set threshold"))

        val fatigued = RecoveryMetrics(sleepHours = 5.0, source = RecoverySource.MANUAL)
        assertFalse(
            engine.recommend(flatHistory, weeklyMuscleGroupSets = 10, recovery = fatigued, goal = TrainingGoal.STRENGTH)
                .isJunkVolumeWarning
        )
        val overFatigued = engine.recommend(
            flatHistory,
            weeklyMuscleGroupSets = 11,
            recovery = fatigued,
            goal = TrainingGoal.STRENGTH
        )
        assertTrue(overFatigued.isJunkVolumeWarning)
        assertTrue(overFatigued.rationale.contains("10-set threshold"))
    }

    @Test
    fun maintainGoal_holdsLoadAndReps_deloadsOnlyOnHighFatigue_andUsesTenOrEightThresholds() {
        val emptyRec = engine.recommend(history = emptyList(), goal = TrainingGoal.MAINTAIN)
        assertEquals(8, emptyRec.suggestedReps)
        assertEquals(TrainingGoal.MAINTAIN, emptyRec.goal)
        assertTrue(emptyRec.rationale.contains("Maintenance baseline"))
        assertTrue(emptyRec.rationale.contains("RPE 7"))

        val topRepHistory = listOf(
            set(id = "s1", sessionId = "sess1", weightKg = 100.0, reps = 10, rpe = 7.5, performedAtEpochMs = 1_000L)
        )
        val optimalHold = engine.recommend(
            history = topRepHistory,
            recovery = RecoveryMetrics(sleepHours = 8.0, source = RecoverySource.MANUAL),
            goal = TrainingGoal.MAINTAIN
        )
        assertEquals(100.0, optimalHold.suggestedWeightKg, 0.001)
        assertEquals(10, optimalHold.suggestedReps)
        assertTrue(optimalHold.rationale.contains("Maintain goal: hold 100 kg × 10 reps"))

        val fatiguedHold = engine.recommend(
            history = listOf(set("s1", "sess1", 100.0, 8, 7.5, 1_000L)),
            recovery = RecoveryMetrics(sleepHours = 5.0, source = RecoverySource.MANUAL),
            goal = TrainingGoal.MAINTAIN
        )
        assertEquals(ReadinessState.FATIGUED, fatiguedHold.readinessState)
        assertEquals(100.0, fatiguedHold.suggestedWeightKg, 0.001)
        assertEquals(8, fatiguedHold.suggestedReps)
        assertTrue(fatiguedHold.rationale.contains("Maintain mode while fatigued"))

        val fatiguedDeload = engine.recommend(
            history = listOf(set("s1", "sess1", 100.0, 8, 8.0, 1_000L)),
            recovery = RecoveryMetrics(sleepHours = 5.0, source = RecoverySource.MANUAL),
            goal = TrainingGoal.MAINTAIN
        )
        assertEquals(95.0, fatiguedDeload.suggestedWeightKg, 0.001)
        assertEquals(6, fatiguedDeload.suggestedReps)
        assertTrue(fatiguedDeload.rationale.contains("Deload 5%"))

        val highRpeDeload = engine.recommend(
            history = listOf(set("s1", "sess1", 100.0, 8, 9.5, 1_000L)),
            goal = TrainingGoal.MAINTAIN
        )
        assertEquals(95.0, highRpeDeload.suggestedWeightKg, 0.001)
        assertEquals(6, highRpeDeload.suggestedReps)

        assertEquals(10, engine.effectiveWeeklyJunkThreshold(ReadinessState.OPTIMAL, TrainingGoal.MAINTAIN))
        assertEquals(8, engine.effectiveWeeklyJunkThreshold(ReadinessState.FATIGUED, TrainingGoal.MAINTAIN))
    }

    @Test
    fun lbsUnit_addsFiveLbs_roundsDeloadToOneLb_andFormatsRationaleInLbs() {
        val history135 = listOf(
            set(
                id = "s1",
                sessionId = "sess1",
                weightKg = WeightUnit.LBS.toKg(135.0),
                reps = 10,
                rpe = 8.0,
                performedAtEpochMs = 1_000L
            )
        )
        val progressed = engine.recommend(history = history135, weightUnit = WeightUnit.LBS)
        assertEquals(WeightUnit.LBS, progressed.weightUnit)
        assertEquals(140.0, WeightUnit.LBS.fromKg(progressed.suggestedWeightKg), 0.001)
        assertEquals(8, progressed.suggestedReps)
        assertTrue(progressed.rationale.contains("+5 lbs"))
        assertTrue(progressed.rationale.contains("140 lbs"))

        // 185 * 0.95 = 175.75 -> rounds to 176 lbs
        val history185 = listOf(
            set(
                id = "s2",
                sessionId = "sess1",
                weightKg = WeightUnit.LBS.toKg(185.0),
                reps = 8,
                rpe = 9.5,
                performedAtEpochMs = 1_000L
            )
        )
        val deloaded = engine.recommend(history = history185, weightUnit = WeightUnit.LBS)
        assertEquals(176.0, WeightUnit.LBS.fromKg(deloaded.suggestedWeightKg), 0.001)
        assertTrue(deloaded.rationale.contains("176 lbs"))
    }

    @Test
    fun hypertrophyGoal_preservesConstructorOverrides() {
        val custom = WorkoutRecommendationEngine(
            minTargetReps = 10,
            maxTargetReps = 12,
            defaultWeeklyJunkThreshold = 20,
            fatiguedWeeklyJunkThreshold = 15
        )
        assertEquals(20, custom.effectiveWeeklyJunkThreshold(ReadinessState.OPTIMAL, TrainingGoal.HYPERTROPHY))
        assertEquals(15, custom.effectiveWeeklyJunkThreshold(ReadinessState.FATIGUED, TrainingGoal.HYPERTROPHY))
        val rec = custom.recommend(emptyList(), goal = TrainingGoal.HYPERTROPHY)
        assertEquals(10, rec.suggestedReps)
    }
}
