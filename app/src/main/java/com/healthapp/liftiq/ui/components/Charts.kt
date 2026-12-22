package com.healthapp.liftiq.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

@Composable
fun E1rmLineChart(
    sets: List<WorkoutSet>,
    modifier: Modifier = Modifier
) {
    val orderedPoints = remember(sets) {
        sets
            .filter { it.estimatedOneRepMax > 0.0 }
            .sortedBy { it.performedAtEpochMs }
            .takeLast(16)
    }

    if (orderedPoints.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(20.dp)
                .semantics {
                    contentDescription = "Estimated 1RM chart is empty. Log a set to track progression."
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "No sets logged yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Log at least one set on the Workout tab to plot your estimated 1RM curve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val axisColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    val labelStyle = TextStyle(
        color = labelColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    )

    val latest = orderedPoints.last().estimatedOneRepMax
    val best = orderedPoints.maxOf { it.estimatedOneRepMax }
    val chartDescription =
        "Estimated 1RM progression across ${orderedPoints.size} sets. Latest ${formatWeightKg(latest)} kg, best ${formatWeightKg(best)} kg."

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .semantics { contentDescription = chartDescription }
    ) {
        val leftPad = 46.dp.toPx()
        val rightPad = 14.dp.toPx()
        val topPad = 16.dp.toPx()
        val bottomPad = 28.dp.toPx()

        val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        val values = orderedPoints.map { it.estimatedOneRepMax }
        val rawMin = values.minOrNull() ?: 0.0
        val rawMax = values.maxOrNull() ?: 100.0
        val spread = (rawMax - rawMin).coerceAtLeast(5.0)
        val yMin = floor((rawMin - spread * 0.25).coerceAtLeast(0.0) / 5.0) * 5.0
        val yMax = ceil((rawMax + spread * 0.25) / 5.0) * 5.0
        val yRange = (yMax - yMin).coerceAtLeast(5.0)

        val gridSteps = 3
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        for (i in 0..gridSteps) {
            val fraction = i.toFloat() / gridSteps.toFloat()
            val y = topPad + plotHeight * (1f - fraction)
            val tickVal = yMin + yRange * fraction

            drawLine(
                color = if (i == 0) axisColor else gridColor,
                start = Offset(leftPad, y),
                end = Offset(leftPad + plotWidth, y),
                strokeWidth = if (i == 0) 1.5.dp.toPx() else 1.dp.toPx(),
                pathEffect = if (i == 0) null else dashEffect
            )

            val labelLayout = textMeasurer.measure(
                text = formatWeightKg(tickVal),
                style = labelStyle
            )
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(
                    x = (leftPad - labelLayout.size.width - 8.dp.toPx()).coerceAtLeast(0f),
                    y = y - labelLayout.size.height / 2f
                )
            )
        }

        drawLine(
            color = axisColor,
            start = Offset(leftPad, topPad),
            end = Offset(leftPad, topPad + plotHeight),
            strokeWidth = 1.dp.toPx()
        )

        val points = orderedPoints.mapIndexed { index, set ->
            val x = if (orderedPoints.size == 1) {
                leftPad + plotWidth / 2f
            } else {
                leftPad + plotWidth * (index.toFloat() / (orderedPoints.size - 1).toFloat())
            }
            val normalizedY = ((set.estimatedOneRepMax - yMin) / yRange).toFloat().coerceIn(0f, 1f)
            val y = topPad + plotHeight * (1f - normalizedY)
            Offset(x, y)
        }

        if (points.size >= 2) {
            val areaPath = Path().apply {
                moveTo(points.first().x, topPad + plotHeight)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, topPad + plotHeight)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.24f),
                        primaryColor.copy(alpha = 0.01f)
                    ),
                    startY = topPad,
                    endY = topPad + plotHeight
                )
            )

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                path = linePath,
                color = primaryColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        points.forEachIndexed { index, point ->
            val isLatest = index == points.lastIndex
            drawCircle(
                color = surfaceColor,
                radius = if (isLatest) 6.5.dp.toPx() else 5.dp.toPx(),
                center = point
            )
            drawCircle(
                color = primaryColor,
                radius = if (isLatest) 4.5.dp.toPx() else 3.2.dp.toPx(),
                center = point
            )
        }

        val labelIndices = when {
            orderedPoints.size == 1 -> listOf(0)
            orderedPoints.size == 2 -> listOf(0, 1)
            else -> listOf(0, orderedPoints.size / 2, orderedPoints.lastIndex)
        }.distinct()

        labelIndices.forEach { index ->
            val dateText = formatShortDate(orderedPoints[index].performedAtEpochMs)
            val measured = textMeasurer.measure(dateText, style = labelStyle)
            val rawX = points[index].x - measured.size.width / 2f
            val clampedX = rawX.coerceIn(leftPad, (size.width - measured.size.width).coerceAtLeast(leftPad))
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = clampedX,
                    y = topPad + plotHeight + 8.dp.toPx()
                )
            )
        }
    }
}

@Composable
fun WeeklyVolumeBarChart(
    weeklySetsByMuscleGroup: Map<MuscleGroup, Int>,
    threshold: Int,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val warningColor = MaterialTheme.readinessColors.moderate
    val dangerColor = MaterialTheme.readinessColors.fatigued
    val emptyBarColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val countColor = MaterialTheme.colorScheme.onSurface
    val textMeasurer = rememberTextMeasurer()

    val entries = MuscleGroup.entries.map { group ->
        group to (weeklySetsByMuscleGroup[group] ?: 0)
    }
    val exceeding = entries.filter { it.second > threshold }.map { it.first.displayName }
    val chartDescription = buildString {
        append("Weekly working sets bar chart. Threshold is $threshold sets. ")
        append(entries.joinToString(", ") { "${it.first.displayName}: ${it.second}" })
        if (exceeding.isNotEmpty()) {
            append(". Exceeding threshold: ${exceeding.joinToString(", ")}.")
        }
    }

    val labelStyle = TextStyle(
        color = labelColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium
    )
    val countStyle = TextStyle(
        color = countColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    )
    val thresholdLabelStyle = TextStyle(
        color = dangerColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .semantics { contentDescription = chartDescription }
        ) {
            val leftPad = 8.dp.toPx()
            val rightPad = 8.dp.toPx()
            val topPad = 24.dp.toPx()
            val bottomPad = 28.dp.toPx()

            val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val maxSets = max(entries.maxOfOrNull { it.second } ?: 0, threshold)
            val yMax = ceil((maxSets + 3).toDouble() / 2.0).toFloat() * 2f

            drawLine(
                color = gridColor,
                start = Offset(leftPad, topPad + plotHeight),
                end = Offset(leftPad + plotWidth, topPad + plotHeight),
                strokeWidth = 1.dp.toPx()
            )

            val slotWidth = plotWidth / entries.size.toFloat()
            val barWidth = (slotWidth * 0.56f).coerceAtMost(38.dp.toPx())
            val cornerRadius = 8.dp.toPx()

            entries.forEachIndexed { index, (group, count) ->
                val centerX = leftPad + slotWidth * index + slotWidth / 2f
                val barLeft = centerX - barWidth / 2f

                val barColor: Color = when {
                    count == 0 -> emptyBarColor
                    count > threshold -> dangerColor
                    count >= threshold - 2 -> warningColor
                    else -> primaryColor
                }

                val heightPx = if (count == 0) {
                    6.dp.toPx()
                } else {
                    ((count.toFloat() / yMax) * plotHeight).coerceAtLeast(8.dp.toPx())
                }
                val barTop = topPad + plotHeight - heightPx

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(barLeft, barTop),
                    size = Size(barWidth, heightPx),
                    cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                )

                val valueMeasured = textMeasurer.measure(
                    text = count.toString(),
                    style = countStyle.copy(
                        color = if (count > threshold) dangerColor else countColor
                    )
                )
                drawText(
                    textLayoutResult = valueMeasured,
                    topLeft = Offset(
                        x = centerX - valueMeasured.size.width / 2f,
                        y = (barTop - valueMeasured.size.height - 4.dp.toPx()).coerceAtLeast(0f)
                    )
                )

                val shortName = when (group) {
                    MuscleGroup.SHOULDERS -> "Shldrs"
                    else -> group.displayName
                }
                val nameMeasured = textMeasurer.measure(shortName, style = labelStyle)
                drawText(
                    textLayoutResult = nameMeasured,
                    topLeft = Offset(
                        x = centerX - nameMeasured.size.width / 2f,
                        y = topPad + plotHeight + 8.dp.toPx()
                    )
                )
            }

            val thresholdY = topPad + plotHeight * (1f - (threshold.toFloat() / yMax).coerceIn(0f, 1f))
            drawLine(
                color = dangerColor.copy(alpha = 0.85f),
                start = Offset(leftPad, thresholdY),
                end = Offset(leftPad + plotWidth, thresholdY),
                strokeWidth = 1.75.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )

            val thresholdMeasured = textMeasurer.measure(
                text = "Junk limit: $threshold",
                style = thresholdLabelStyle
            )
            drawText(
                textLayoutResult = thresholdMeasured,
                topLeft = Offset(
                    x = (leftPad + plotWidth - thresholdMeasured.size.width - 2.dp.toPx()).coerceAtLeast(leftPad),
                    y = (thresholdY - thresholdMeasured.size.height - 3.dp.toPx()).coerceAtLeast(0f)
                )
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = primaryColor, label = "Productive")
            LegendDot(color = warningColor, label = "Near limit")
            LegendDot(color = dangerColor, label = "Over limit")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val previewSets = listOf(
    WorkoutSet("1", "s1", "bench_press", 70.0, 10, 8.0, 1_700_000_000_000L),
    WorkoutSet("2", "s2", "bench_press", 72.5, 10, 8.0, 1_700_259_200_000L),
    WorkoutSet("3", "s3", "bench_press", 75.0, 9, 8.5, 1_700_518_400_000L),
    WorkoutSet("4", "s4", "bench_press", 75.0, 10, 8.0, 1_700_777_600_000L),
    WorkoutSet("5", "s5", "bench_press", 77.5, 9, 8.5, 1_701_036_800_000L),
    WorkoutSet("6", "s6", "bench_press", 80.0, 8, 8.5, 1_701_296_000_000L)
)

@Preview(showBackground = true)
@Composable
private fun E1rmLineChartPreview() {
    LiftIqTheme {
        Surface {
            E1rmLineChart(
                sets = previewSets,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WeeklyVolumeBarChartPreview() {
    LiftIqTheme {
        Surface {
            WeeklyVolumeBarChart(
                weeklySetsByMuscleGroup = mapOf(
                    MuscleGroup.CHEST to 18,
                    MuscleGroup.BACK to 14,
                    MuscleGroup.LEGS to 10,
                    MuscleGroup.SHOULDERS to 15,
                    MuscleGroup.ARMS to 8,
                    MuscleGroup.CORE to 4
                ),
                threshold = 16,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
