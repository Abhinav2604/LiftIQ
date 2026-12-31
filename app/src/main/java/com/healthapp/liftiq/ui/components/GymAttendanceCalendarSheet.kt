package com.healthapp.liftiq.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healthapp.liftiq.domain.GymAttendanceCalculator
import com.healthapp.liftiq.domain.GymAttendanceSummary
import com.healthapp.liftiq.domain.model.CompletedWorkout
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSession
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun WeeklyStreakCard(
    summary: GymAttendanceSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val readinessColors = MaterialTheme.readinessColors

    val (headline, flameTint) = when {
        summary.currentDayStreak > 0 ->
            "${summary.currentDayStreak}-day streak" to readinessColors.moderate
        summary.currentWeekStreak > 0 ->
            "${summary.currentWeekStreak}-week streak" to MaterialTheme.colorScheme.primary
        else ->
            "No active streak" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val subtext = if (summary.visitedDates.isEmpty()) {
        "Log a workout to start your streak"
    } else {
        "${summary.visitedDaysThisWeek} of 7 days this week · Best ${summary.bestDayStreak}d"
    }

    val accessibilityText = buildString {
        append(headline)
        append(". ")
        append(subtext)
        append(". Tap to open gym calendar.")
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = accessibilityText },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = flameTint.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = flameTint,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtext,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (summary.currentDayStreak > 0 && summary.currentWeekStreak > 0) {
                        StatusPill(
                            label = "${summary.currentWeekStreak}w",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                summary.thisWeekDays.forEach { day ->
                    val isVisited = day in summary.visitedDates
                    val isToday = day == summary.today
                    val isFuture = day.isAfter(summary.today)
                    val weekdayLetter = day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale)

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = weekdayLetter,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                        )

                        val circleBackground = when {
                            isVisited -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.surfaceContainerHigh
                            isFuture -> Color.Transparent
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        }
                        val circleBorder = if (!isVisited && isToday) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        }
                        val numberColor = when {
                            isVisited -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.primary
                            isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Surface(
                            modifier = Modifier.size(32.dp),
                            shape = CircleShape,
                            color = circleBackground,
                            border = circleBorder
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = if (isVisited || isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = numberColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymAttendanceCalendarSheet(
    summary: GymAttendanceSummary,
    onSelectWorkout: (String) -> Unit,
    onDismiss: () -> Unit,
    weightUnit: WeightUnit = WeightUnit.KG
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        GymAttendanceCalendarSheetContent(
            summary = summary,
            weightUnit = weightUnit,
            onSelectWorkout = onSelectWorkout,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun GymAttendanceCalendarSheetContent(
    summary: GymAttendanceSummary,
    onSelectWorkout: (String) -> Unit,
    onDismiss: () -> Unit,
    weightUnit: WeightUnit = WeightUnit.KG
) {
    val locale = Locale.getDefault()
    val readinessColors = MaterialTheme.readinessColors
    val currentMonth = remember(summary.today) { YearMonth.from(summary.today) }
    var displayedMonthKey by rememberSaveable { mutableStateOf(currentMonth.toString()) }
    val displayedMonth = remember(displayedMonthKey) { YearMonth.parse(displayedMonthKey) }

    val initialSelectedDateIso = remember(summary.today, summary.visitedDates, currentMonth) {
        when {
            summary.today in summary.visitedDates -> summary.today.toString()
            else -> (latestVisitedDateInMonth(summary.visitedDates, currentMonth) ?: summary.today).toString()
        }
    }
    var selectedDateIso by rememberSaveable { mutableStateOf<String?>(initialSelectedDateIso) }
    val selectedDate = remember(selectedDateIso) { selectedDateIso?.let(LocalDate::parse) }

    val monthYearFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMMM yyyy", locale) }
    val selectedDayHeaderFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEE, MMM d", locale) }
    val emptyDayNoteFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMM d", locale) }
    val fullDateFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMMM d, yyyy", locale) }

    val orderedWeekdays = remember(summary.firstDayOfWeek) {
        GymAttendanceCalculator.orderedDaysOfWeek(summary.firstDayOfWeek)
    }

    fun navigateToMonth(targetMonth: YearMonth) {
        displayedMonthKey = targetMonth.toString()
        val currentSelected = selectedDate
        if (currentSelected == null || YearMonth.from(currentSelected) != targetMonth) {
            selectedDateIso = if (targetMonth == currentMonth && summary.today in summary.visitedDates) {
                summary.today.toString()
            } else {
                latestVisitedDateInMonth(summary.visitedDates, targetMonth)?.toString()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Gym Calendar",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val dayNoun = if (summary.visitedDates.size == 1) "day" else "days"
                Text(
                    text = "${summary.visitedDates.size} gym $dayNoun logged",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (displayedMonth != currentMonth) {
                    TextButton(
                        onClick = {
                            displayedMonthKey = currentMonth.toString()
                            selectedDateIso = summary.today.toString()
                        }
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StreakStatTile(
                label = "Day Streak",
                value = "${summary.currentDayStreak}d",
                icon = Icons.Rounded.LocalFireDepartment,
                accentColor = if (summary.currentDayStreak > 0) {
                    readinessColors.moderate
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f)
            )
            StreakStatTile(
                label = "Week Streak",
                value = "${summary.currentWeekStreak}w",
                icon = Icons.Rounded.DateRange,
                accentColor = if (summary.currentWeekStreak > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f)
            )
            StreakStatTile(
                label = "Best Streak",
                value = "${summary.bestDayStreak}d",
                icon = Icons.Rounded.EmojiEvents,
                accentColor = if (summary.bestDayStreak > 0) {
                    readinessColors.optimal
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f)
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { navigateToMonth(displayedMonth.minusMonths(1)) }) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    AnimatedContent(
                        targetState = displayedMonth,
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            fadeIn(animationSpec = tween(durationMillis = 200)) togetherWith
                                fadeOut(animationSpec = tween(durationMillis = 150))
                        },
                        label = "calendar_month_header"
                    ) { targetMonth ->
                        val visitedInTargetMonth = remember(summary.visitedDates, targetMonth) {
                            GymAttendanceCalculator.visitedDaysInMonth(summary.visitedDates, targetMonth)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = monthYearFormatter.format(targetMonth),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val monthDayNoun = if (visitedInTargetMonth == 1) "day" else "days"
                            Text(
                                text = "$visitedInTargetMonth gym $monthDayNoun",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = { navigateToMonth(displayedMonth.plusMonths(1)) },
                        enabled = displayedMonth < currentMonth
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = if (displayedMonth < currentMonth) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    orderedWeekdays.forEach { dayOfWeek ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = displayedMonth,
                    transitionSpec = {
                        val isForward = targetState > initialState
                        val enter = slideInHorizontally(
                            animationSpec = tween(
                                durationMillis = 220,
                                easing = FastOutSlowInEasing
                            )
                        ) { width -> if (isForward) width / 4 else -width / 4 } +
                            fadeIn(animationSpec = tween(durationMillis = 200))
                        val exit = slideOutHorizontally(
                            animationSpec = tween(
                                durationMillis = 220,
                                easing = FastOutSlowInEasing
                            )
                        ) { width -> if (isForward) -width / 4 else width / 4 } +
                            fadeOut(animationSpec = tween(durationMillis = 150))
                        enter togetherWith exit
                    },
                    label = "calendar_month_grid"
                ) { targetMonth ->
                    val targetMonthGridRows = remember(targetMonth, summary.firstDayOfWeek) {
                        GymAttendanceCalculator.buildMonthGrid(targetMonth, summary.firstDayOfWeek).chunked(7)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        targetMonthGridRows.forEach { weekRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                weekRow.forEach { date ->
                                    if (date == null) {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                        )
                                    } else {
                                        val workouts = summary.workoutsByDate[date].orEmpty()
                                        CalendarDayCell(
                                            date = date,
                                            workoutCount = workouts.size,
                                            isToday = date == summary.today,
                                            isFuture = date.isAfter(summary.today),
                                            isSelected = date == selectedDate,
                                            fullDateFormatter = fullDateFormatter,
                                            onClick = { selectedDateIso = date.toString() },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalendarLegendItem(
                        label = "Visited",
                        dotColor = MaterialTheme.colorScheme.primary,
                        outlined = false
                    )
                    CalendarLegendItem(
                        label = "Today",
                        dotColor = MaterialTheme.colorScheme.primary,
                        outlined = true
                    )
                }
            }
        }

        if (selectedDate != null) {
            val selectedWorkouts = summary.workoutsByDate[selectedDate].orEmpty()
            if (selectedWorkouts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedDayHeaderFormatter.format(selectedDate),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val workoutNoun = if (selectedWorkouts.size == 1) "workout" else "workouts"
                    StatusPill(
                        label = "${selectedWorkouts.size} $workoutNoun",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectedWorkouts.forEach { workout ->
                        CompactCalendarWorkoutCard(
                            workout = workout,
                            weightUnit = weightUnit,
                            onClick = { onSelectWorkout(workout.session.id) }
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "No gym visit logged on ${emptyDayNoteFormatter.format(selectedDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = "No gym visits logged in ${monthYearFormatter.format(displayedMonth)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun StreakStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    workoutCount: Int,
    isToday: Boolean,
    isFuture: Boolean,
    isSelected: Boolean,
    fullDateFormatter: DateTimeFormatter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVisited = workoutCount > 0
    val description = buildString {
        append(fullDateFormatter.format(date))
        if (isToday) append(", today")
        if (isVisited) {
            val noun = if (workoutCount == 1) "workout" else "workouts"
            append(", $workoutCount $noun logged")
        } else if (!isFuture) {
            append(", no workout logged")
        }
    }

    val containerColor = when {
        isVisited -> MaterialTheme.colorScheme.primary
        isSelected -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color.Transparent
    }
    val textColor = when {
        isVisited -> MaterialTheme.colorScheme.onPrimary
        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        isToday -> MaterialTheme.colorScheme.primary
        isSelected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderStroke = when {
        isVisited && isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
        !isVisited && isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        !isVisited && isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
        else -> null
    }

    Box(
        modifier = modifier
            .height(42.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        val circleModifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .let { mod ->
                if (borderStroke != null) {
                    mod.border(borderStroke, CircleShape)
                } else {
                    mod
                }
            }
            .let { mod ->
                if (!isFuture) {
                    mod.clickable(role = Role.Button, onClick = onClick)
                } else {
                    mod
                }
            }

        Box(
            modifier = circleModifier,
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = if (isVisited || isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor
                )
                if (workoutCount > 1) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimary)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendItem(
    label: String,
    dotColor: Color,
    outlined: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .let { mod ->
                    if (outlined) {
                        mod.border(1.5.dp, dotColor.copy(alpha = 0.7f), CircleShape)
                    } else {
                        mod.background(dotColor, CircleShape)
                    }
                }
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CompactCalendarWorkoutCard(
    workout: CompletedWorkout,
    weightUnit: WeightUnit,
    onClick: () -> Unit
) {
    val setUnit = if (workout.totalSets == 1) "set" else "sets"
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = workout.session.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = formatDuration(workout.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = formatVolume(workout.totalVolumeKg, weightUnit),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${workout.totalSets} $setUnit",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open workout details",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun latestVisitedDateInMonth(
    visitedDates: Set<LocalDate>,
    yearMonth: YearMonth
): LocalDate? {
    return visitedDates
        .asSequence()
        .filter { YearMonth.from(it) == yearMonth }
        .maxOrNull()
}

private fun formatDuration(durationMs: Long): String {
    val totalMinutes = (durationMs.coerceAtLeast(0L) / 60_000L).toInt()
    return when {
        totalMinutes < 1 -> "< 1m"
        totalMinutes < 60 -> "${totalMinutes}m"
        else -> {
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            String.format(Locale.getDefault(), "%dh %02dm", hours, minutes)
        }
    }
}

private fun formatVolume(volumeKg: Double, weightUnit: WeightUnit): String {
    val converted = weightUnit.fromKg(volumeKg)
    val safe = if (converted.isFinite()) converted.coerceAtLeast(0.0).roundToLong() else 0L
    return "${NumberFormat.getIntegerInstance(Locale.getDefault()).format(safe)} ${weightUnit.symbol}"
}

@Preview(showBackground = true)
@Composable
private fun WeeklyStreakCardPreview() {
    val summary = previewAttendanceSummary()
    LiftIqTheme {
        Surface(color = Color.Black, modifier = Modifier.padding(16.dp)) {
            WeeklyStreakCard(summary = summary, onClick = {})
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GymAttendanceCalendarSheetContentPreview() {
    val summary = previewAttendanceSummary()
    LiftIqTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            GymAttendanceCalendarSheetContent(
                summary = summary,
                onSelectWorkout = {},
                onDismiss = {}
            )
        }
    }
}

private fun previewAttendanceSummary(): GymAttendanceSummary {
    val zoneId = ZoneId.of("UTC")
    val today = LocalDate.of(2026, 12, 16)
    fun epochOn(date: LocalDate, hour: Int = 9): Long =
        date.atTime(hour, 0).atZone(zoneId).toInstant().toEpochMilli()

    val workouts = listOf(
        CompletedWorkout(
            session = WorkoutSession(
                id = "w1",
                title = "Push Day A",
                startedAtEpochMs = epochOn(today, 17),
                endedAtEpochMs = epochOn(today, 18)
            ),
            sets = listOf(
                WorkoutSet("s1", "w1", "bench_press", 80.0, 8, 8.0, epochOn(today, 17)),
                WorkoutSet("s2", "w1", "overhead_press", 50.0, 8, 8.5, epochOn(today, 17))
            )
        ),
        CompletedWorkout(
            session = WorkoutSession(
                id = "w2",
                title = "Pull Day",
                startedAtEpochMs = epochOn(today.minusDays(1), 18),
                endedAtEpochMs = epochOn(today.minusDays(1), 19)
            ),
            sets = listOf(
                WorkoutSet("s3", "w2", "barbell_row", 75.0, 8, 8.0, epochOn(today.minusDays(1), 18))
            )
        ),
        CompletedWorkout(
            session = WorkoutSession(
                id = "w3",
                title = "Leg Day",
                startedAtEpochMs = epochOn(today.minusDays(2), 18),
                endedAtEpochMs = epochOn(today.minusDays(2), 19)
            ),
            sets = listOf(
                WorkoutSet("s4", "w3", "back_squat", 110.0, 5, 8.5, epochOn(today.minusDays(2), 18))
            )
        )
    )
    return GymAttendanceCalculator.summarize(
        completedWorkouts = workouts,
        today = today,
        zoneId = zoneId,
        firstDayOfWeek = DayOfWeek.MONDAY
    )
}
