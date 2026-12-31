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

    @Test
    fun declinePush_dipsDoNotOverlapBenchPress_butOverlapDeclineBenchPress() {
        assertTrue(
            analyzer.findOverlaps(listOf(ex("bench_press"), ex("chest_dips")), library).isEmpty()
        )
        val overlaps = analyzer.findOverlaps(
            plan = listOf(ex("decline_bench_press"), ex("chest_dips")),
            library = library
        )
        assertEquals(1, overlaps.size)
        assertEquals(MovementPattern.DECLINE_PUSH, overlaps.first().pattern)
    }

    @Test
    fun compoundTriceps_dipsDoNotOverlapBenchPress_butOverlapCloseGripBenchPress() {
        assertTrue(
            analyzer.findOverlaps(listOf(ex("bench_press"), ex("triceps_dips")), library).isEmpty()
        )
        val overlaps = analyzer.findOverlaps(
            plan = listOf(ex("close_grip_bench_press"), ex("triceps_dips")),
            library = library
        )
        assertEquals(1, overlaps.size)
        assertEquals(MovementPattern.COMPOUND_TRICEPS, overlaps.first().pattern)
    }

    @Test
    fun tier1DistinctPatterns_haveNoOverlapWithAdjacentPatterns() {
        assertTrue(
            analyzer.findOverlaps(listOf(ex("pull_up"), ex("straight_arm_pulldown")), library).isEmpty()
        )
        assertTrue(
            analyzer.findOverlaps(listOf(ex("lateral_raise"), ex("upright_row")), library).isEmpty()
        )
        assertTrue(
            analyzer.findOverlaps(listOf(ex("face_pull"), ex("reverse_pec_deck")), library).isEmpty()
        )
        assertTrue(
            analyzer.findOverlaps(listOf(ex("pallof_press"), ex("side_plank")), library).isEmpty()
        )
    }

    @Test
    fun complementaryPairs_haveNoOverlap() {
        val complementaryPairs = listOf(
            "standing_calf_raise" to "seated_calf_raise",
            "triceps_pushdown" to "overhead_triceps_extension",
            "barbell_curl" to "hammer_curl",
            "incline_dumbbell_curl" to "preacher_curl",
            "leg_curl" to "seated_leg_curl",
            "back_squat" to "leg_press",
            "romanian_deadlift" to "kettlebell_swing"
        )
        complementaryPairs.forEach { (firstId, secondId) ->
            val overlaps = analyzer.findOverlaps(listOf(ex(firstId), ex(secondId)), library)
            assertTrue(
                "Expected no overlap between $firstId and $secondId, got $overlaps",
                overlaps.isEmpty()
            )
        }
    }

    @Test
    fun sameGroupSuggestions_onlySuggestExercisesFromMatchingMuscleGroup() {
        val legOverlaps = analyzer.findOverlaps(
            plan = listOf(ex("leg_press"), ex("hack_squat")),
            library = library
        )
        assertEquals(1, legOverlaps.size)
        val legOverlap = legOverlaps.first()
        assertEquals(MovementPattern.SQUAT, legOverlap.pattern)
        assertTrue(legOverlap.suggestedExercises.isNotEmpty())
        assertTrue(legOverlap.suggestedExercises.all { it.muscleGroup == MuscleGroup.LEGS })
        assertFalse("back_extension" in legOverlap.suggestedExercises.map { it.id })

        val chestOverlaps = analyzer.findOverlaps(
            plan = listOf(ex("incline_dumbbell_press"), ex("incline_barbell_bench")),
            library = library
        )
        assertEquals(1, chestOverlaps.size)
        val chestOverlap = chestOverlaps.first()
        assertEquals(MovementPattern.INCLINE_PUSH, chestOverlap.pattern)
        assertTrue(chestOverlap.suggestedExercises.isNotEmpty())
        assertTrue(chestOverlap.suggestedExercises.all { it.muscleGroup == MuscleGroup.CHEST })
        assertFalse("close_grip_bench_press" in chestOverlap.suggestedExercises.map { it.id })
    }

    @Test
    fun findOverlaps_isOrderIndependentForSuggestions() {
        val deadlift = ex("deadlift")
        val rdl = ex("romanian_deadlift")

        val forward = analyzer.findOverlaps(listOf(deadlift, rdl), library)
        val reverse = analyzer.findOverlaps(listOf(rdl, deadlift), library)

        assertEquals(1, forward.size)
        assertEquals(1, reverse.size)
        assertEquals(forward.first().suggestedPatterns, reverse.first().suggestedPatterns)
        assertEquals(forward.first().suggestedExercises, reverse.first().suggestedExercises)
    }

    @Test
    fun overlapMessages_useCorrectIndefiniteArticlesAcrossAllPairs() {
        val invalidArticles = listOf(
            "Try a Incline",
            "Try a Elbow",
            "Try a Anti-",
            "Try a Upright",
            "Try a External"
        )
        for (i in library.indices) {
            for (j in i + 1 until library.size) {
                val overlaps = analyzer.findOverlaps(listOf(library[i], library[j]), library)
                overlaps.forEach { overlap ->
                    invalidArticles.forEach { badPhrase ->
                        assertFalse(
                            "Invalid indefinite article '$badPhrase' in message for ${library[i].id} + ${library[j].id}: ${overlap.message}",
                            overlap.message.contains(badPhrase)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun overlapWarningsFor_returnsSimilarExerciseNameOrNull() {
        val warnings = analyzer.overlapWarningsFor(
            listOf(ex("barbell_row"), ex("bench_press")),
            library
        )
        assertEquals("Similar to Barbell Row", warnings["seated_cable_row"])
        assertNull(warnings["chest_dips"])

        val declineWarnings = analyzer.overlapWarningsFor(
            listOf(ex("decline_bench_press")),
            library
        )
        assertEquals("Similar to Decline Bench Press", declineWarnings["chest_dips"])
    }

    @Test
    fun parentAndVariation_flagOverlap() {
        val overlaps = analyzer.findOverlaps(
            plan = listOf(ex("lat_pulldown"), ex("lat_pulldown_wide_grip")),
            library = library
        )
        assertEquals(1, overlaps.size)
        val overlap = overlaps.first()
        assertEquals(MovementPattern.VERTICAL_PULL, overlap.pattern)
        assertEquals(setOf("lat_pulldown", "lat_pulldown_wide_grip"), overlap.exercises.map { it.id }.toSet())
    }

    @Test
    fun siblingVariations_flagOverlap() {
        val overlaps = analyzer.findOverlaps(
            plan = listOf(ex("lat_pulldown_wide_grip"), ex("lat_pulldown_neutral_grip")),
            library = library
        )
        assertEquals(1, overlaps.size)
        val overlap = overlaps.first()
        assertEquals(MovementPattern.VERTICAL_PULL, overlap.pattern)
        assertEquals(
            setOf("lat_pulldown_wide_grip", "lat_pulldown_neutral_grip"),
            overlap.exercises.map { it.id }.toSet()
        )
    }

    @Test
    fun otherPatternCustomSiblingVariations_flagOverlap() {
        val varA = Exercise(
            id = "custom_carry_a",
            name = "Custom Carry (Heavy)",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Trap Bar",
            isCustom = true,
            movementPattern = MovementPattern.OTHER,
            parentExerciseId = "custom_carry_base",
            variationLabel = "Heavy"
        )
        val varB = Exercise(
            id = "custom_carry_b",
            name = "Custom Carry (Single-Arm)",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Kettlebell",
            isCustom = true,
            movementPattern = MovementPattern.OTHER,
            parentExerciseId = "custom_carry_base",
            variationLabel = "Single-Arm"
        )

        val overlaps = analyzer.findOverlaps(
            plan = listOf(varA, varB),
            library = library + varA + varB
        )
        assertEquals(1, overlaps.size)
        assertEquals(MovementPattern.OTHER, overlaps.first().pattern)
        assertEquals(setOf("custom_carry_a", "custom_carry_b"), overlaps.first().exercises.map { it.id }.toSet())

        val warnings = analyzer.overlapWarningsFor(listOf(varA), listOf(varB))
        assertEquals("Similar to Custom Carry (Heavy)", warnings["custom_carry_b"])
    }

    @Test
    fun complementaryPairs_stillHaveNoOverlapWithVariations() {
        val complementaryWithVariations = listOf(
            "back_squat" to "leg_press_high_wide",
            "overhead_triceps_extension" to "triceps_pushdown_rope"
        )
        complementaryWithVariations.forEach { (firstId, secondId) ->
            val overlaps = analyzer.findOverlaps(listOf(ex(firstId), ex(secondId)), library)
            assertTrue(
                "Expected no overlap between $firstId and $secondId, got $overlaps",
                overlaps.isEmpty()
            )
        }

        val legWarnings = analyzer.overlapWarningsFor(listOf(ex("back_squat")), library)
        assertNull(legWarnings["leg_press_high_wide"])
        val armWarnings = analyzer.overlapWarningsFor(listOf(ex("overhead_triceps_extension")), library)
        assertNull(armWarnings["triceps_pushdown_rope"])
    }

    @Test
    fun overlapSuggestions_excludePlanSiblingVariationsAndPreferCanonicalBaseExercises() {
        val overlaps = analyzer.findOverlaps(
            plan = listOf(ex("barbell_row"), ex("chest_supported_row")),
            library = library
        )
        assertEquals(1, overlaps.size)
        val suggested = overlaps.first().suggestedExercises
        assertTrue(suggested.isNotEmpty())
        assertTrue(
            "Expected canonical base exercises in suggestions, got ${suggested.map { it.id }}",
            suggested.all { !it.isVariation }
        )

        // When a variation of lat_pulldown is already in the plan, neither lat_pulldown nor its siblings
        // may appear in suggestions, and VERTICAL_PULL counts as covered.
        val withPulldownVariation = analyzer.findOverlaps(
            plan = listOf(ex("barbell_row"), ex("chest_supported_row"), ex("lat_pulldown_wide_grip")),
            library = library
        )
        assertEquals(1, withPulldownVariation.size)
        val suggestionsWithVariationInPlan = withPulldownVariation.first().suggestedExercises
        assertFalse(MovementPattern.VERTICAL_PULL in withPulldownVariation.first().suggestedPatterns)
        assertTrue(suggestionsWithVariationInPlan.none { it.baseExerciseId == "lat_pulldown" })
        assertTrue(suggestionsWithVariationInPlan.none { it.baseExerciseId == "barbell_row" })
        assertTrue(suggestionsWithVariationInPlan.none { it.baseExerciseId == "chest_supported_row" })
        assertTrue(suggestionsWithVariationInPlan.all { !it.isVariation })
    }
}
