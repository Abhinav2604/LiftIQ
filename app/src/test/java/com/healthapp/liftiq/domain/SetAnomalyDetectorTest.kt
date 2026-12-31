package com.healthapp.liftiq.domain

import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.domain.usecase.SetAnomalyDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetAnomalyDetectorTest {

    private fun set(
        id: String = "s1",
        weightKg: Double,
        reps: Int
    ) = WorkoutSet(
        id = id,
        sessionId = "sess1",
        exerciseId = "bench_press",
        weightKg = weightKg,
        reps = reps,
        rpe = 8.0,
        performedAtEpochMs = 1_000L
    )

    @Test
    fun normalProgressionAndPrSets_returnNull() {
        val history = listOf(
            set(id = "s1", weightKg = 100.0, reps = 8),
            set(id = "s2", weightKg = 105.0, reps = 6)
        )

        assertNull(
            SetAnomalyDetector.detect(
                exerciseName = "Bench Press",
                weightKg = 110.0,
                reps = 8,
                history = history
            )
        )
        assertNull(
            SetAnomalyDetector.detect(
                exerciseName = "Bench Press",
                weightKg = 120.0,
                reps = 5,
                history = history
            )
        )
    }

    @Test
    fun threeTimesMaxVolume_triggersForWeightSpikeAndRepSpike() {
        val history = listOf(
            set(id = "s1", weightKg = 100.0, reps = 5) // max volume = 500 kg, max weight = 100 kg
        )

        // Weight spike: 300 kg x 5 = 1,500 kg (3x volume)
        val weightSpikeNudge = SetAnomalyDetector.detect(
            exerciseName = "Bench Press",
            weightKg = 300.0,
            reps = 5,
            history = history,
            weightUnit = WeightUnit.KG
        )
        assertNotNull(weightSpikeNudge)
        assertEquals("Double-check this set?", weightSpikeNudge!!.title)
        assertTrue(weightSpikeNudge.message.contains("1,500 kg"))
        assertTrue(weightSpikeNudge.message.contains("3×"))
        assertTrue(weightSpikeNudge.message.contains("500 kg"))
        assertTrue(weightSpikeNudge.message.contains("Bench Press"))

        // Rep spike: 100 kg x 15 = 1,500 kg (3x volume without weight spike)
        val repSpikeNudge = SetAnomalyDetector.detect(
            exerciseName = "Bench Press",
            weightKg = 100.0,
            reps = 15,
            history = history,
            weightUnit = WeightUnit.KG
        )
        assertNotNull(repSpikeNudge)
        assertEquals("Double-check this set?", repSpikeNudge!!.title)
        assertTrue(repSpikeNudge.message.contains("1,500 kg"))
        assertTrue(repSpikeNudge.message.contains("3×"))
    }

    @Test
    fun threeTimesMaxWeightOnLowRepSet_triggersWeightNudge() {
        val history = listOf(
            set(id = "s1", weightKg = 100.0, reps = 10) // max volume = 1000 kg, max weight = 100 kg
        )

        // 300 kg x 1 = 300 kg (< 3x volume, but 3x max weight)
        val nudge = SetAnomalyDetector.detect(
            exerciseName = "Back Squat",
            weightKg = 300.0,
            reps = 1,
            history = history,
            weightUnit = WeightUnit.KG
        )
        assertNotNull(nudge)
        assertEquals("Double-check this set?", nudge!!.title)
        assertTrue(nudge.message.contains("300 kg"))
        assertTrue(nudge.message.contains("3×"))
        assertTrue(nudge.message.contains("100 kg"))
        assertTrue(nudge.message.contains("Back Squat"))
    }

    @Test
    fun emptyHistory_triggersAbsoluteThresholdsOnlyForExtremeValues() {
        // Normal first-time set returns null
        assertNull(
            SetAnomalyDetector.detect(
                exerciseName = "Deadlift",
                weightKg = 100.0,
                reps = 8,
                history = emptyList()
            )
        )

        // > 500 kg triggers absolute high weight nudge
        val highWeightNudge = SetAnomalyDetector.detect(
            exerciseName = "Leg Press",
            weightKg = 550.0,
            reps = 5,
            history = emptyList(),
            weightUnit = WeightUnit.KG
        )
        assertNotNull(highWeightNudge)
        assertTrue(highWeightNudge!!.message.contains("550 kg"))
        assertTrue(highWeightNudge.message.contains("unusually heavy"))

        // <= 500 kg but > 15,000 kg single-set volume triggers absolute high volume nudge
        val highVolumeNudge = SetAnomalyDetector.detect(
            exerciseName = "Leg Press",
            weightKg = 200.0,
            reps = 80, // 16,000 kg
            history = emptyList(),
            weightUnit = WeightUnit.KG
        )
        assertNotNull(highVolumeNudge)
        assertTrue(highVolumeNudge!!.message.contains("16,000 kg"))
        assertTrue(highVolumeNudge.message.contains("unusually high"))
    }

    @Test
    fun bodyweightAndNonPositiveInputs_returnNull() {
        val history = listOf(set(id = "s1", weightKg = 20.0, reps = 10))
        assertNull(
            SetAnomalyDetector.detect(
                exerciseName = "Pull-Up",
                weightKg = 0.0,
                reps = 20,
                history = history
            )
        )
        assertNull(
            SetAnomalyDetector.detect(
                exerciseName = "Pull-Up",
                weightKg = -5.0,
                reps = 10,
                history = history
            )
        )
        assertNull(
            SetAnomalyDetector.detect(
                exerciseName = "Pull-Up",
                weightKg = 100.0,
                reps = 0,
                history = history
            )
        )
        assertNull(
            SetAnomalyDetector.detect(
                exerciseName = "Pull-Up",
                weightKg = Double.NaN,
                reps = 10,
                history = history
            )
        )
    }

    @Test
    fun messagesFormatCleanlyInLbs() {
        val history = listOf(
            set(id = "s1", weightKg = WeightUnit.LBS.toKg(100.0), reps = 5) // 500 lbs
        )

        val volumeNudge = SetAnomalyDetector.detect(
            exerciseName = "Bench Press",
            weightKg = WeightUnit.LBS.toKg(300.0),
            reps = 5, // 1,500 lbs
            history = history,
            weightUnit = WeightUnit.LBS
        )
        assertNotNull(volumeNudge)
        assertTrue(volumeNudge!!.message.contains("1,500 lbs"))
        assertTrue(volumeNudge.message.contains("500 lbs"))

        val weightNudge = SetAnomalyDetector.detect(
            exerciseName = "Bench Press",
            weightKg = WeightUnit.LBS.toKg(300.0),
            reps = 1,
            history = listOf(set(id = "s1", weightKg = WeightUnit.LBS.toKg(100.0), reps = 10)),
            weightUnit = WeightUnit.LBS
        )
        assertNotNull(weightNudge)
        assertTrue(weightNudge!!.message.contains("300 lbs"))
        assertTrue(weightNudge.message.contains("100 lbs"))
    }
}
