package com.healthapp.liftiq.domain

import com.healthapp.liftiq.data.preferences.InMemoryTrainingGoalPreferenceStore
import com.healthapp.liftiq.data.preferences.InMemoryWeightUnitPreferenceStore
import com.healthapp.liftiq.domain.model.TrainingGoal
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.ui.components.formatCompactVolume
import com.healthapp.liftiq.ui.components.formatDisplayNumber
import com.healthapp.liftiq.ui.components.formatFullVolume
import com.healthapp.liftiq.ui.components.formatWeightValue
import com.healthapp.liftiq.ui.components.formatWeightWithUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightUnitAndFormattersTest {

    @Test
    fun weightUnit_conversionsAndRoundTrips() {
        assertEquals(100.0, WeightUnit.KG.fromKg(100.0), 1e-6)
        assertEquals(100.0, WeightUnit.KG.toKg(100.0), 1e-6)

        assertEquals(220.462262, WeightUnit.LBS.fromKg(100.0), 1e-5)
        assertEquals(100.0, WeightUnit.LBS.toKg(WeightUnit.LBS.fromKg(100.0)), 1e-9)
        assertEquals(63.5029318, WeightUnit.LBS.toKg(140.0), 1e-5)
    }

    @Test
    fun weightUnit_boundsFitWithinCanonicalKgBounds() {
        assertEquals(100_000.0, WeightUnit.MAX_SET_WEIGHT_KG, 0.0)
        assertEquals(100_000.0, WeightUnit.KG.maxSetWeightDisplay, 0.0)
        assertEquals(220_000.0, WeightUnit.LBS.maxSetWeightDisplay, 0.0)
        assertTrue(WeightUnit.LBS.toKg(WeightUnit.LBS.maxSetWeightDisplay) <= WeightUnit.MAX_SET_WEIGHT_KG)

        assertEquals(20.0, WeightUnit.KG.minBodyWeightDisplay, 0.0)
        assertEquals(400.0, WeightUnit.KG.maxBodyWeightDisplay, 0.0)
        assertEquals(45.0, WeightUnit.LBS.minBodyWeightDisplay, 0.0)
        assertEquals(880.0, WeightUnit.LBS.maxBodyWeightDisplay, 0.0)
        assertTrue(WeightUnit.LBS.toKg(WeightUnit.LBS.minBodyWeightDisplay) >= 20.0)
        assertTrue(WeightUnit.LBS.toKg(WeightUnit.LBS.maxBodyWeightDisplay) <= 400.0)

        assertEquals(2.5, WeightUnit.KG.defaultProgressionIncrementDisplay, 0.0)
        assertEquals(5.0, WeightUnit.LBS.defaultProgressionIncrementDisplay, 0.0)
    }

    @Test
    fun fromNameOrDefault_fallsBackSafely() {
        assertEquals(WeightUnit.LBS, WeightUnit.fromNameOrDefault("LBS"))
        assertEquals(WeightUnit.KG, WeightUnit.fromNameOrDefault("UNKNOWN"))
        assertEquals(WeightUnit.KG, WeightUnit.fromNameOrDefault(null))

        assertEquals(TrainingGoal.STRENGTH, TrainingGoal.fromNameOrDefault("STRENGTH"))
        assertEquals(TrainingGoal.MAINTAIN, TrainingGoal.fromNameOrDefault("MAINTAIN"))
        assertEquals(TrainingGoal.HYPERTROPHY, TrainingGoal.fromNameOrDefault("UNKNOWN"))
        assertEquals(TrainingGoal.HYPERTROPHY, TrainingGoal.fromNameOrDefault(null))
    }

    @Test
    fun inMemoryPreferenceStores_saveAndLoad() {
        val unitStore = InMemoryWeightUnitPreferenceStore()
        assertEquals(WeightUnit.KG, unitStore.load())
        unitStore.save(WeightUnit.LBS)
        assertEquals(WeightUnit.LBS, unitStore.load())

        val goalStore = InMemoryTrainingGoalPreferenceStore()
        assertEquals(TrainingGoal.HYPERTROPHY, goalStore.load())
        goalStore.save(TrainingGoal.STRENGTH)
        assertEquals(TrainingGoal.STRENGTH, goalStore.load())
    }

    @Test
    fun formatDisplayNumber_handlesDecimalsNegativeZeroAndNonFinite() {
        assertEquals("0", formatDisplayNumber(0.0))
        assertEquals("0", formatDisplayNumber(-0.0))
        assertEquals("0", formatDisplayNumber(-0.04))
        assertEquals("-0.4", formatDisplayNumber(-0.4))
        assertEquals("100", formatDisplayNumber(100.0))
        assertEquals("82.5", formatDisplayNumber(82.5))
        assertEquals("140", formatDisplayNumber(140.00000000000003))
        assertEquals("—", formatDisplayNumber(Double.NaN))
        assertEquals("—", formatDisplayNumber(Double.POSITIVE_INFINITY))
    }

    @Test
    fun formatWeightValueAndWithUnit_kgAndLbs() {
        assertEquals("82.5", formatWeightValue(82.5, WeightUnit.KG))
        assertEquals("82.5 kg", formatWeightWithUnit(82.5, WeightUnit.KG))
        assertEquals("100 kg", formatWeightWithUnit(100.0, WeightUnit.KG))

        val oneFortyKg = WeightUnit.LBS.toKg(140.0)
        assertEquals("140", formatWeightValue(oneFortyKg, WeightUnit.LBS))
        assertEquals("140 lbs", formatWeightWithUnit(oneFortyKg, WeightUnit.LBS))
        assertEquals("220.5 lbs", formatWeightWithUnit(100.0, WeightUnit.LBS))
    }

    @Test
    fun formatFullVolume_andCompactVolume_kgAndLbs() {
        assertEquals("1,250 kg", formatFullVolume(1250.0, WeightUnit.KG))
        assertEquals("850 kg", formatCompactVolume(850.0, WeightUnit.KG))
        assertEquals("1.3t", formatCompactVolume(1250.0, WeightUnit.KG))

        val thousandLbsInKg = WeightUnit.LBS.toKg(1000.0)
        val fiveHundredLbsInKg = WeightUnit.LBS.toKg(500.0)
        assertEquals("1,000 lbs", formatFullVolume(thousandLbsInKg, WeightUnit.LBS))
        assertEquals("500 lbs", formatCompactVolume(fiveHundredLbsInKg, WeightUnit.LBS))
        assertEquals("2.2k lbs", formatCompactVolume(1000.0, WeightUnit.LBS))
    }

    @Test
    fun formatFullVolume_andCompactVolume_doNotOverflowIntMaxValue() {
        val hugeKg = 3_000_000_000.0
        assertEquals("3,000,000,000 kg", formatFullVolume(hugeKg, WeightUnit.KG))
        assertEquals("3.0B kg", formatCompactVolume(hugeKg, WeightUnit.KG))
        assertEquals("1.5M kg", formatCompactVolume(1_500_000.0, WeightUnit.KG))

        val twoMillionLbsInKg = WeightUnit.LBS.toKg(2_000_000.0)
        assertEquals("2.0M lbs", formatCompactVolume(twoMillionLbsInKg, WeightUnit.LBS))

        val threeBillionLbsInKg = WeightUnit.LBS.toKg(3_000_000_000.0)
        assertEquals("3,000,000,000 lbs", formatFullVolume(threeBillionLbsInKg, WeightUnit.LBS))
        assertEquals("3.0B lbs", formatCompactVolume(threeBillionLbsInKg, WeightUnit.LBS))
    }
}
