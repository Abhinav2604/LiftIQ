package com.healthapp.liftiq.domain

import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.TargetMuscle
import com.healthapp.liftiq.ui.components.exerciseArtworkRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterExercisesTest {

    private val catalog = StarterExercises.all

    @Test
    fun catalog_hasAtLeastSeventyEntries() {
        assertTrue("Expected >= 70 starter exercises, got ${catalog.size}", catalog.size >= 70)
    }

    @Test
    fun catalog_idsAreUniqueAndLowerSnakeCase() {
        val ids = catalog.map { it.id }
        assertEquals("Exercise ids must be unique", ids.size, ids.toSet().size)
        val snakeCase = Regex("^[a-z0-9]+(_[a-z0-9]+)*$")
        catalog.forEach { exercise ->
            assertTrue("Id '${exercise.id}' must be lower_snake_case", snakeCase.matches(exercise.id))
        }
    }

    @Test
    fun catalog_namesAreUniqueCaseInsensitive() {
        val names = catalog.map { it.name.trim().lowercase() }
        assertEquals("Exercise names must be unique (case-insensitive)", names.size, names.toSet().size)
    }

    @Test
    fun catalog_everyExerciseHasValidInstructions() {
        catalog.forEach { exercise ->
            val steps = exercise.instructions
            assertTrue(
                "${exercise.id} should have 3-4 instructions, got ${steps.size}",
                steps.size in 3..4
            )
            steps.forEachIndexed { index, step ->
                assertTrue("${exercise.id} step $index must not be blank", step.isNotBlank())
                assertFalse("${exercise.id} step $index must not contain newlines", step.contains('\n'))
                assertFalse("${exercise.id} step $index must not contain carriage returns", step.contains('\r'))
                assertTrue(
                    "${exercise.id} step $index is too long (${step.length} chars): $step",
                    step.length <= 115
                )
            }
        }
    }

    @Test
    fun catalog_everyExerciseHasPrimaryTargetsEmphasisAndKnownPattern() {
        catalog.forEach { exercise ->
            assertTrue(
                "${exercise.id} must have >= 1 primary target",
                exercise.primaryTargets.isNotEmpty()
            )
            assertTrue(
                "${exercise.id} must have a non-blank emphasis",
                exercise.emphasis.isNotBlank()
            )
            assertTrue(
                "${exercise.id} must not use MovementPattern.OTHER",
                exercise.movementPattern != MovementPattern.OTHER
            )
            assertTrue(
                "${exercise.id} must have non-blank equipment",
                exercise.equipment.isNotBlank()
            )
        }
    }

    @Test
    fun catalog_coversAllMuscleGroups() {
        val byGroup = catalog.groupBy { it.muscleGroup }
        MuscleGroup.entries.forEach { group ->
            assertTrue(
                "Expected at least 8 exercises for $group, got ${byGroup[group]?.size ?: 0}",
                (byGroup[group]?.size ?: 0) >= 8
            )
        }
    }

    @Test
    fun movementPatternComplements_keepDefaultFirstElements() {
        assertEquals(MovementPattern.HORIZONTAL_PUSH, MovementPattern.complementsFor(MuscleGroup.CHEST).first())
        assertEquals(MovementPattern.VERTICAL_PULL, MovementPattern.complementsFor(MuscleGroup.BACK).first())
        assertEquals(MovementPattern.SQUAT, MovementPattern.complementsFor(MuscleGroup.LEGS).first())
        assertEquals(MovementPattern.VERTICAL_PUSH, MovementPattern.complementsFor(MuscleGroup.SHOULDERS).first())
        assertEquals(MovementPattern.ELBOW_FLEXION, MovementPattern.complementsFor(MuscleGroup.ARMS).first())
        assertEquals(MovementPattern.ANTI_EXTENSION, MovementPattern.complementsFor(MuscleGroup.CORE).first())
    }

    @Test
    fun catalog_preservesOriginalTwentySixIds() {
        val expectedOriginalIds = setOf(
            "bench_press",
            "dumbbell_bench_press",
            "incline_dumbbell_press",
            "cable_fly",
            "pull_up",
            "lat_pulldown",
            "barbell_row",
            "chest_supported_row",
            "seated_cable_row",
            "deadlift",
            "back_squat",
            "leg_press",
            "romanian_deadlift",
            "bulgarian_split_squat",
            "leg_curl",
            "leg_extension",
            "standing_calf_raise",
            "overhead_press",
            "lateral_raise",
            "face_pull",
            "barbell_curl",
            "hammer_curl",
            "triceps_pushdown",
            "overhead_triceps_extension",
            "plank",
            "cable_crunch"
        )
        val actualIds = catalog.map { it.id }.toSet()
        assertTrue(
            "Missing original ids: ${expectedOriginalIds - actualIds}",
            actualIds.containsAll(expectedOriginalIds)
        )
    }

    @Test
    fun catalog_everyExercisePatternIsInComplementsForItsMuscleGroup() {
        catalog.forEach { exercise ->
            val allowedPatterns = MovementPattern.complementsFor(exercise.muscleGroup)
            assertTrue(
                "${exercise.id} has pattern ${exercise.movementPattern} which is not in complementsFor(${exercise.muscleGroup}): $allowedPatterns",
                exercise.movementPattern in allowedPatterns
            )
        }
    }

    @Test
    fun catalog_tier1MovementPatternClassifications() {
        val byId = catalog.associateBy { it.id }

        assertEquals(MovementPattern.DECLINE_PUSH, byId.getValue("chest_dips").movementPattern)
        assertEquals(MovementPattern.DECLINE_PUSH, byId.getValue("decline_bench_press").movementPattern)
        assertEquals(MovementPattern.COMPOUND_TRICEPS, byId.getValue("triceps_dips").movementPattern)
        assertEquals(MovementPattern.COMPOUND_TRICEPS, byId.getValue("close_grip_bench_press").movementPattern)
        assertEquals(MovementPattern.LAT_PULLOVER, byId.getValue("straight_arm_pulldown").movementPattern)
        assertEquals(MovementPattern.UPRIGHT_PULL, byId.getValue("upright_row").movementPattern)
        assertEquals(MovementPattern.EXTERNAL_ROTATION_PULL, byId.getValue("face_pull").movementPattern)
        assertEquals(MovementPattern.ANTI_LATERAL_FLEXION, byId.getValue("side_plank").movementPattern)
    }

    @Test
    fun catalog_tier3TargetAndNamingFixes() {
        val byId = catalog.associateBy { it.id }

        assertEquals(listOf(TargetMuscle.MID_CHEST), byId.getValue("cable_fly").primaryTargets)
        assertFalse(TargetMuscle.FRONT_DELTS in byId.getValue("cable_woodchop").secondaryTargets)
        assertFalse(TargetMuscle.CALVES in byId.getValue("step_up").secondaryTargets)
        assertTrue(byId.getValue("bulgarian_split_squat").secondaryTargets.isNotEmpty())
        assertEquals("Lying Leg Curl", byId.getValue("leg_curl").name)
    }

    @Test
    fun catalog_variationHierarchyInvariantsHold() {
        val byId = catalog.associateBy { it.id }
        val baseExercises = catalog.filter { it.parentExerciseId == null }
        val variations = catalog.filter { it.parentExerciseId != null }

        assertTrue("Expected starter variations in catalog", variations.isNotEmpty())

        baseExercises.forEach { base ->
            assertNull("${base.id} is a base exercise and must have null parentExerciseId", base.parentExerciseId)
            assertNull("${base.id} is a base exercise and must have null variationLabel", base.variationLabel)
            assertFalse("${base.id} must have isVariation == false", base.isVariation)
            assertEquals(base.id, base.baseExerciseId)
        }

        val seenParentLabels = mutableSetOf<Pair<String, String>>()
        variations.forEach { variation ->
            val parentId = variation.parentExerciseId!!
            assertTrue("${variation.id} must have isVariation == true", variation.isVariation)
            assertTrue("${variation.id} cannot parent itself", parentId != variation.id)

            val parent = byId[parentId]
            assertNotNull("${variation.id} references missing parentExerciseId '$parentId'", parent)
            assertNull(
                "${variation.id} references '${parent!!.id}' which is itself a variation (no nested hierarchy allowed)",
                parent.parentExerciseId
            )

            val label = variation.variationLabel
            assertTrue(
                "${variation.id} must have a non-blank variationLabel",
                !label.isNullOrBlank()
            )
            val normalizedKey = parentId to label!!.trim().lowercase()
            assertTrue(
                "Duplicate variationLabel '${label}' under parent '$parentId' (on ${variation.id})",
                seenParentLabels.add(normalizedKey)
            )

            assertEquals(
                "${variation.id} muscleGroup must match parent ${parent.id}",
                parent.muscleGroup,
                variation.muscleGroup
            )
            assertEquals(
                "${variation.id} movementPattern must match parent ${parent.id}",
                parent.movementPattern,
                variation.movementPattern
            )
            assertEquals(parent.id, variation.baseExerciseId)
        }
    }

    @Test
    fun catalog_everyStarterExerciseAndVariationResolvesArtwork() {
        catalog.forEach { exercise ->
            val resId = exerciseArtworkRes(exercise.id, exercise.parentExerciseId)
            assertNotNull(
                "Expected non-null artwork resource for ${exercise.id} (parent=${exercise.parentExerciseId})",
                resId
            )
        }
    }

    @Test
    fun catalog_keyVariationFamiliesExist() {
        val byParent = catalog
            .filter { it.parentExerciseId != null }
            .groupBy { it.parentExerciseId!! }
            .mapValues { (_, list) -> list.map { it.id }.toSet() }

        val latPulldownVariations = byParent.getValue("lat_pulldown")
        assertTrue("lat_pulldown_wide_grip" in latPulldownVariations)
        assertTrue("lat_pulldown_neutral_grip" in latPulldownVariations)
        assertTrue("lat_pulldown_close_v_bar" in latPulldownVariations)
        assertTrue("lat_pulldown_underhand" in latPulldownVariations)
        assertTrue("lat_pulldown_single_arm" in latPulldownVariations)

        val legPressVariations = byParent.getValue("leg_press")
        assertTrue("leg_press_low_narrow" in legPressVariations)
        assertTrue("leg_press_high_wide" in legPressVariations)
        assertTrue("leg_press_single_leg" in legPressVariations)

        val benchPressVariations = byParent.getValue("bench_press")
        assertTrue("bench_press_wide_grip" in benchPressVariations)
        assertTrue("bench_press_paused" in benchPressVariations)
    }
}
