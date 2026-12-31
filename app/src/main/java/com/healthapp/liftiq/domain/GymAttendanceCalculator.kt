package com.healthapp.liftiq.domain

import com.healthapp.liftiq.domain.model.CompletedWorkout
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

data class GymAttendanceSummary(
    val today: LocalDate,
    val firstDayOfWeek: DayOfWeek,
    val workoutsByDate: Map<LocalDate, List<CompletedWorkout>>,
    val visitedDates: Set<LocalDate>,
    val currentDayStreak: Int,
    val bestDayStreak: Int,
    val currentWeekStreak: Int,
    val bestWeekStreak: Int,
    val visitedToday: Boolean,
    val thisWeekDays: List<LocalDate>,
    val workoutsThisWeek: Int,
    val visitedDaysThisWeek: Int
)

object GymAttendanceCalculator {

    fun summarize(
        completedWorkouts: List<CompletedWorkout>,
        today: LocalDate? = null,
        zoneId: ZoneId = ZoneId.systemDefault(),
        firstDayOfWeek: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    ): GymAttendanceSummary {
        val effectiveToday = today ?: LocalDate.now(zoneId)
        val workoutsByDate = completedWorkouts
            .groupBy { workout ->
                Instant.ofEpochMilli(workout.session.startedAtEpochMs)
                    .atZone(zoneId)
                    .toLocalDate()
            }
            .mapValues { (_, workouts) ->
                workouts.sortedByDescending { it.session.startedAtEpochMs }
            }

        val visitedDates = workoutsByDate.keys
        val visitedToday = effectiveToday in visitedDates

        var dayCursor = when {
            visitedToday -> effectiveToday
            effectiveToday.minusDays(1) in visitedDates -> effectiveToday.minusDays(1)
            else -> null
        }
        var currentDayStreak = 0
        while (dayCursor != null && dayCursor in visitedDates) {
            currentDayStreak++
            dayCursor = dayCursor.minusDays(1)
        }

        val bestDayStreak = longestConsecutiveRun(visitedDates.sorted()) { previous, current ->
            current == previous.plusDays(1)
        }

        val visitedWeekStarts = visitedDates.mapTo(mutableSetOf()) { date ->
            weekStartOf(date, firstDayOfWeek)
        }
        val currentWeekStart = weekStartOf(effectiveToday, firstDayOfWeek)
        val eligibleWeekStarts = visitedWeekStarts.filterTo(mutableSetOf()) { weekStart ->
            !weekStart.isAfter(currentWeekStart)
        }

        var weekCursor = when {
            currentWeekStart in eligibleWeekStarts -> currentWeekStart
            currentWeekStart.minusWeeks(1) in eligibleWeekStarts -> currentWeekStart.minusWeeks(1)
            else -> null
        }
        var currentWeekStreak = 0
        while (weekCursor != null && weekCursor in eligibleWeekStarts) {
            currentWeekStreak++
            weekCursor = weekCursor.minusWeeks(1)
        }

        val bestWeekStreak = longestConsecutiveRun(visitedWeekStarts.sorted()) { previous, current ->
            current == previous.plusWeeks(1)
        }

        val thisWeekDays = (0L..6L).map { offset -> currentWeekStart.plusDays(offset) }
        val workoutsThisWeek = thisWeekDays.sumOf { day -> workoutsByDate[day]?.size ?: 0 }
        val visitedDaysThisWeek = thisWeekDays.count { day -> day in visitedDates }

        return GymAttendanceSummary(
            today = effectiveToday,
            firstDayOfWeek = firstDayOfWeek,
            workoutsByDate = workoutsByDate,
            visitedDates = visitedDates,
            currentDayStreak = currentDayStreak,
            bestDayStreak = bestDayStreak,
            currentWeekStreak = currentWeekStreak,
            bestWeekStreak = bestWeekStreak,
            visitedToday = visitedToday,
            thisWeekDays = thisWeekDays,
            workoutsThisWeek = workoutsThisWeek,
            visitedDaysThisWeek = visitedDaysThisWeek
        )
    }

    fun weekStartOf(date: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate {
        return date.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }

    fun orderedDaysOfWeek(firstDayOfWeek: DayOfWeek): List<DayOfWeek> {
        return (0L..6L).map { offset -> firstDayOfWeek.plus(offset) }
    }

    fun buildMonthGrid(yearMonth: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate?> {
        val firstOfMonth = yearMonth.atDay(1)
        val leadingNullCount = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val totalDays = yearMonth.lengthOfMonth()
        val totalCells = ((leadingNullCount + totalDays + 6) / 7) * 7
        val grid = ArrayList<LocalDate?>(totalCells)
        repeat(leadingNullCount) { grid.add(null) }
        for (day in 1..totalDays) {
            grid.add(yearMonth.atDay(day))
        }
        while (grid.size < totalCells) {
            grid.add(null)
        }
        return grid
    }

    fun visitedDaysInMonth(visitedDates: Set<LocalDate>, yearMonth: YearMonth): Int {
        return visitedDates.count { date -> YearMonth.from(date) == yearMonth }
    }

    private inline fun longestConsecutiveRun(
        sortedDates: List<LocalDate>,
        isConsecutive: (previous: LocalDate, current: LocalDate) -> Boolean
    ): Int {
        if (sortedDates.isEmpty()) return 0
        var bestRun = 1
        var currentRun = 1
        for (index in 1 until sortedDates.size) {
            if (isConsecutive(sortedDates[index - 1], sortedDates[index])) {
                currentRun++
                if (currentRun > bestRun) {
                    bestRun = currentRun
                }
            } else {
                currentRun = 1
            }
        }
        return bestRun
    }
}
