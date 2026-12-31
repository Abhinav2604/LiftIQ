package com.healthapp.liftiq.domain

import com.healthapp.liftiq.domain.model.CompletedWorkout
import com.healthapp.liftiq.domain.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class GymAttendanceCalculatorTest {

    private val utc = ZoneId.of("UTC")

    private fun workoutAt(
        id: String,
        date: LocalDate,
        hour: Int = 10,
        minute: Int = 0,
        zoneId: ZoneId = utc
    ): CompletedWorkout {
        val startedMs = date.atTime(hour, minute).atZone(zoneId).toInstant().toEpochMilli()
        return CompletedWorkout(
            session = WorkoutSession(
                id = id,
                title = "Workout $id",
                startedAtEpochMs = startedMs,
                endedAtEpochMs = startedMs + 3_600_000L
            ),
            sets = emptyList()
        )
    }

    @Test
    fun `empty workouts produce zero streaks and 7 days for this week`() {
        val today = LocalDate.of(2026, 12, 16) // Wednesday
        val summary = GymAttendanceCalculator.summarize(
            completedWorkouts = emptyList(),
            today = today,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )

        assertEquals(0, summary.currentDayStreak)
        assertEquals(0, summary.bestDayStreak)
        assertEquals(0, summary.currentWeekStreak)
        assertEquals(0, summary.bestWeekStreak)
        assertFalse(summary.visitedToday)
        assertEquals(0, summary.workoutsThisWeek)
        assertEquals(0, summary.visitedDaysThisWeek)
        assertTrue(summary.visitedDates.isEmpty())
        assertTrue(summary.workoutsByDate.isEmpty())
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 14),
                LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 12, 16),
                LocalDate.of(2026, 12, 17),
                LocalDate.of(2026, 12, 18),
                LocalDate.of(2026, 12, 19),
                LocalDate.of(2026, 12, 20)
            ),
            summary.thisWeekDays
        )
    }

    @Test
    fun `current day streak counts consecutive days ending today`() {
        val today = LocalDate.of(2026, 12, 16)
        val workouts = listOf(
            workoutAt("w1", today),
            workoutAt("w2", today.minusDays(1)),
            workoutAt("w3", today.minusDays(2))
        )

        val summary = GymAttendanceCalculator.summarize(
            completedWorkouts = workouts,
            today = today,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )

        assertEquals(3, summary.currentDayStreak)
        assertEquals(3, summary.bestDayStreak)
        assertTrue(summary.visitedToday)
        assertEquals(3, summary.workoutsThisWeek)
        assertEquals(3, summary.visitedDaysThisWeek)
    }

    @Test
    fun `current day streak preserves grace period when visited yesterday but not today`() {
        val today = LocalDate.of(2026, 12, 16)
        val workouts = listOf(
            workoutAt("w1", today.minusDays(1)),
            workoutAt("w2", today.minusDays(2)),
            workoutAt("w3", today.minusDays(3))
        )

        val summary = GymAttendanceCalculator.summarize(
            completedWorkouts = workouts,
            today = today,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )

        assertEquals(3, summary.currentDayStreak)
        assertEquals(3, summary.bestDayStreak)
        assertFalse(summary.visitedToday)
    }

    @Test
    fun `current day streak resets to zero when last visit was 2 or more days ago while retaining best`() {
        val today = LocalDate.of(2026, 12, 16)
        val workouts = listOf(
            workoutAt("w1", today.minusDays(2)),
            workoutAt("w2", today.minusDays(3)),
            workoutAt("w3", today.minusDays(4)),
            workoutAt("w4", today.minusDays(5))
        )

        val summary = GymAttendanceCalculator.summarize(
            completedWorkouts = workouts,
            today = today,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )

        assertEquals(0, summary.currentDayStreak)
        assertEquals(4, summary.bestDayStreak)
        assertFalse(summary.visitedToday)
    }

    @Test
    fun `multiple workouts on same day count as one visited day but all workouts this week`() {
        val today = LocalDate.of(2026, 12, 16) // Wednesday
        val workouts = listOf(
            workoutAt("morning", today, hour = 8),
            workoutAt("evening", today, hour = 19),
            workoutAt("yesterday", today.minusDays(1), hour = 18)
        )

        val summary = GymAttendanceCalculator.summarize(
            completedWorkouts = workouts,
            today = today,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )

        assertEquals(2, summary.currentDayStreak)
        assertEquals(2, summary.bestDayStreak)
        assertEquals(2, summary.visitedDaysThisWeek)
        assertEquals(3, summary.workoutsThisWeek)
        assertEquals(listOf("evening", "morning"), summary.workoutsByDate[today]?.map { it.session.id })
    }

    @Test
    fun `weekly streak tracks consecutive weeks for non-daily patterns and grace week`() {
        // Mon/Wed/Fri pattern across 3 consecutive weeks, ending on previous week (grace period in current week)
        val currentWednesday = LocalDate.of(2026, 12, 23)
        val workouts = listOf(
            // Week of Nov 30
            workoutAt("w1", LocalDate.of(2026, 11, 30)),
            workoutAt("w2", LocalDate.of(2026, 12, 2)),
            workoutAt("w3", LocalDate.of(2026, 12, 4)),
            // Week of Dec 7
            workoutAt("w4", LocalDate.of(2026, 12, 7)),
            workoutAt("w5", LocalDate.of(2026, 12, 9)),
            workoutAt("w6", LocalDate.of(2026, 12, 11)),
            // Week of Dec 14 (last week)
            workoutAt("w7", LocalDate.of(2026, 12, 14)),
            workoutAt("w8", LocalDate.of(2026, 12, 16)),
            workoutAt("w9", LocalDate.of(2026, 12, 18))
        )

        val graceSummary = GymAttendanceCalculator.summarize(
            completedWorkouts = workouts,
            today = currentWednesday,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )
        assertEquals(0, graceSummary.currentDayStreak)
        assertEquals(3, graceSummary.currentWeekStreak)
        assertEquals(3, graceSummary.bestWeekStreak)

        // Adding a workout in the current week extends the week streak to 4
        val activeWeekSummary = GymAttendanceCalculator.summarize(
            completedWorkouts = workouts + workoutAt("w10", currentWednesday),
            today = currentWednesday,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )
        assertEquals(1, activeWeekSummary.currentDayStreak)
        assertEquals(4, activeWeekSummary.currentWeekStreak)
        assertEquals(4, activeWeekSummary.bestWeekStreak)
    }

    @Test
    fun `weekly streak respects Sunday vs Monday firstDayOfWeek`() {
        // 2026-12-13 is Sunday, 2026-12-14 is Monday.
        val sunday = LocalDate.of(2026, 12, 13)
        val monday = LocalDate.of(2026, 12, 14)
        val today = LocalDate.of(2026, 12, 16) // Wednesday

        val workouts = listOf(
            workoutAt("sun", sunday),
            workoutAt("mon", monday)
        )

        // With Monday start: Sunday belongs to Dec 7 week, Monday belongs to Dec 14 week -> 2 weeks
        val mondayStartSummary = GymAttendanceCalculator.summarize(
            completedWorkouts = workouts,
            today = today,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )
        assertEquals(2, mondayStartSummary.currentWeekStreak)
        assertEquals(1, mondayStartSummary.workoutsThisWeek)

        // With Sunday start: both Sunday and Monday belong to Dec 13 week -> 1 week
        val sundayStartSummary = GymAttendanceCalculator.summarize(
            completedWorkouts = workouts,
            today = today,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.SUNDAY
        )
        assertEquals(1, sundayStartSummary.currentWeekStreak)
        assertEquals(2, sundayStartSummary.workoutsThisWeek)
    }

    @Test
    fun `timezone shifts workout date across midnight boundary`() {
        val laZone = ZoneId.of("America/Los_Angeles")
        // 2026-12-17T03:00:00Z is 2026-12-16 19:00 PST
        val instant = Instant.parse("2026-12-17T03:00:00Z")
        val workout = CompletedWorkout(
            session = WorkoutSession(
                id = "late-night",
                title = "Evening Lift",
                startedAtEpochMs = instant.toEpochMilli(),
                endedAtEpochMs = instant.toEpochMilli() + 3_600_000L
            ),
            sets = emptyList()
        )

        val utcSummary = GymAttendanceCalculator.summarize(
            completedWorkouts = listOf(workout),
            today = LocalDate.of(2026, 12, 17),
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )
        assertEquals(setOf(LocalDate.of(2026, 12, 17)), utcSummary.visitedDates)
        assertTrue(utcSummary.visitedToday)

        val laSummary = GymAttendanceCalculator.summarize(
            completedWorkouts = listOf(workout),
            today = LocalDate.of(2026, 12, 16),
            zoneId = laZone,
            firstDayOfWeek = DayOfWeek.MONDAY
        )
        assertEquals(setOf(LocalDate.of(2026, 12, 16)), laSummary.visitedDates)
        assertTrue(laSummary.visitedToday)
    }

    @Test
    fun `future dated workouts do not inflate or break current streaks`() {
        val today = LocalDate.of(2026, 12, 16)
        val workouts = listOf(
            workoutAt("yesterday", today.minusDays(1)),
            workoutAt("today", today),
            workoutAt("future_day", today.plusDays(1)),
            workoutAt("future_week", today.plusWeeks(1))
        )

        val summary = GymAttendanceCalculator.summarize(
            completedWorkouts = workouts,
            today = today,
            zoneId = utc,
            firstDayOfWeek = DayOfWeek.MONDAY
        )

        assertEquals(2, summary.currentDayStreak)
        assertEquals(1, summary.currentWeekStreak)
    }

    @Test
    fun `buildMonthGrid aligns Sunday start, Monday start, leap Feb 2024, and exact 28-day Feb 2026`() {
        // December 2026 starts on Tuesday (2026-12-01 is Tuesday)
        val dec2026 = YearMonth.of(2026, 12)
        val decSundayStart = GymAttendanceCalculator.buildMonthGrid(dec2026, DayOfWeek.SUNDAY)
        assertEquals(0, decSundayStart.size % 7)
        assertEquals(null, decSundayStart[0]) // Sun
        assertEquals(null, decSundayStart[1]) // Mon
        assertEquals(LocalDate.of(2026, 12, 1), decSundayStart[2]) // Tue
        assertEquals(LocalDate.of(2026, 12, 31), decSundayStart[32])
        assertEquals(35, decSundayStart.size)

        val decMondayStart = GymAttendanceCalculator.buildMonthGrid(dec2026, DayOfWeek.MONDAY)
        assertEquals(0, decMondayStart.size % 7)
        assertEquals(null, decMondayStart[0]) // Mon
        assertEquals(LocalDate.of(2026, 12, 1), decMondayStart[1]) // Tue
        assertEquals(LocalDate.of(2026, 12, 31), decMondayStart[31])
        assertEquals(35, decMondayStart.size)

        // Feb 2024 (leap year, 29 days, 2024-02-01 is Thursday)
        val feb2024 = YearMonth.of(2024, 2)
        val feb2024Monday = GymAttendanceCalculator.buildMonthGrid(feb2024, DayOfWeek.MONDAY)
        assertEquals(35, feb2024Monday.size)
        assertEquals(listOf(null, null, null), feb2024Monday.take(3))
        assertEquals(LocalDate.of(2024, 2, 1), feb2024Monday[3])
        assertEquals(LocalDate.of(2024, 2, 29), feb2024Monday[31])

        // Feb 2026 (28 days, 2026-02-01 is Sunday) -> exact 4 rows with Sunday start
        val feb2026 = YearMonth.of(2026, 2)
        val feb2026Sunday = GymAttendanceCalculator.buildMonthGrid(feb2026, DayOfWeek.SUNDAY)
        assertEquals(28, feb2026Sunday.size)
        assertEquals(LocalDate.of(2026, 2, 1), feb2026Sunday.first())
        assertEquals(LocalDate.of(2026, 2, 28), feb2026Sunday.last())
    }
}
