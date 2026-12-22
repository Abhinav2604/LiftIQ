package com.healthapp.liftiq.domain

import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
