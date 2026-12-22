package com.healthapp.liftiq.domain

import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.usecase.MovementVarietyAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MovementVarietyAnalyzerTest {

    private val analyzer = MovementVarietyAnalyzer()
    private val library = StarterExercises.all
    private fun ex(id: String): Exercise = library.first { it.id == id }

    @Test
    fun latPulldownAndChestSupportedRow_haveNoOverlap() {
        val overlaps = analyzer.findOverlaps(
            plan = listOf(ex("lat_pulldown"), ex("chest_supported_row")),
            library = library
        )
        assertTrue(overlaps.isEmpty())
    }

    @Test
    fun barbellRowAndChestSupportedRow_flagHorizontalPullAndSuggestVerticalPull() {
        val overlaps = analyzer.findOverlaps(
            plan = listOf(ex("barbell_row"), ex("chest_supported_row")),
            library = library
        )
        assertEquals(1, overlaps.size)
        val overlap = overlaps.first()
        assertEquals(MovementPattern.HORIZONTAL_PULL, overlap.pattern)
        assertEquals(MovementPattern.VERTICAL_PULL, overlap.suggestedPatterns.first())
        val suggestedIds = overlap.suggestedExercises.map { it.id }
        assertTrue(
            "Expected lat_pulldown or pull_up in $suggestedIds",
            "lat_pulldown" in suggestedIds || "pull_up" in suggestedIds
        )
        assertTrue(overlap.message.contains("Horizontal Pulls"))
        assertTrue(overlap.message.contains("Upper back & rhomboids"))
    }

    @Test
    fun otherPatternCustomExercises_areIgnored() {
        val customA = Exercise("c1", "Farmer Carry", MuscleGroup.BACK, "Dumbbell", isCustom = true)
        val customB = Exercise("c2", "Sled Drag", MuscleGroup.LEGS, "Sled", isCustom = true)
        val overlaps = analyzer.findOverlaps(
            plan = listOf(customA, customB),
            library = library + customA + customB
        )
        assertTrue(overlaps.isEmpty())
    }

    @Test
    fun sameExerciseTwice_isNotAnOverlap() {
        val overlaps = analyzer.findOverlaps(
            plan = listOf(ex("barbell_row"), ex("barbell_row")),
            library = library
        )
        assertTrue(overlaps.isEmpty())
    }

    @Test
    fun deadliftAndRomanianDeadlift_flagCrossMuscleHipHingeOverlap() {
        val overlaps = analyzer.findOverlaps(
            plan = listOf(ex("deadlift"), ex("romanian_deadlift")),
            library = library
        )
        assertEquals(1, overlaps.size)
        assertEquals(MovementPattern.HIP_HINGE, overlaps.first().pattern)
    }

    @Test
    fun overlapFor_returnsNullForUniqueAndNonNullForDuplicate() {
        val plan = listOf(ex("barbell_row"))
        assertNull(analyzer.overlapFor(ex("lat_pulldown"), plan, library))
        val overlap = analyzer.overlapFor(ex("seated_cable_row"), plan, library)
        assertNotNull(overlap)
        assertEquals(MovementPattern.HORIZONTAL_PULL, overlap!!.pattern)
    }

    @Test
    fun suggestionsExcludePlanExercisesAndCoveredPatterns() {
        val plan = listOf(ex("barbell_row"), ex("chest_supported_row"), ex("lat_pulldown"))
        val overlaps = analyzer.findOverlaps(plan, library)
        assertEquals(1, overlaps.size)
        val overlap = overlaps.first()
        // Vertical pull is already covered by lat_pulldown, so next complement (HIP_HINGE) should come first
        assertFalse(MovementPattern.VERTICAL_PULL in overlap.suggestedPatterns)
        assertEquals(MovementPattern.HIP_HINGE, overlap.suggestedPatterns.first())
        val planIds = plan.map { it.id }.toSet()
        assertTrue(overlap.suggestedExercises.none { it.id in planIds })
    }

    @Test
    fun starterCatalog_hasUniqueIdsNonOtherPatternsAndPrimaryTargets() {
        val ids = library.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue("Expected >= 70 starter exercises, got ${library.size}", library.size >= 70)
        library.forEach { exercise ->
            assertTrue("${exercise.id} should not be OTHER", exercise.movementPattern != MovementPattern.OTHER)
            assertTrue("${exercise.id} should have >=1 primary target", exercise.primaryTargets.isNotEmpty())
        }
    }
}
