package com.healthapp.liftiq.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

private data class ChartGridLine(
    val y: Float,
    val isAxis: Boolean,
    val labelLayout: TextLayoutResult,
    val labelTopLeft: Offset
)

private data class CachedDateLabel(
    val layout: TextLayoutResult,
    val topLeft: Offset
)

private data class CachedVolumeBar(
    val color: Color,
    val topLeft: Offset,
    val size: Size,
    val valueLayout: TextLayoutResult,
    val valueTopLeft: Offset,
    val nameLayout: TextLayoutResult,
    val nameTopLeft: Offset
)

@Composable
fun E1rmLineChart(
    sets: List<WorkoutSet>,
    modifier: Modifier = Modifier,
    weightUnit: WeightUnit = WeightUnit.KG
) {
    val orderedPoints = remember(sets) {
        sets
            .filter { it.estimatedOneRepMax.isFinite() && it.estimatedOneRepMax > 0.0 }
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

    val labelStyle = remember(labelColor) {
        TextStyle(
            color = labelColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum"
        )
    }

    val bounds = remember(orderedPoints, weightUnit) {
        val rawMin = orderedPoints.minOf { weightUnit.fromKg(it.estimatedOneRepMax) }
        val rawMax = orderedPoints.maxOf { weightUnit.fromKg(it.estimatedOneRepMax) }
        val rawSpread = rawMax - rawMin
        val spread = if (rawSpread.isFinite()) rawSpread.coerceAtLeast(5.0) else 5.0
        val yMin = floor((rawMin - spread * 0.25).coerceAtLeast(0.0) / 5.0) * 5.0
        val yMax = ceil((rawMax + spread * 0.25) / 5.0) * 5.0
        val rawRange = yMax - yMin
        val yRange = if (rawRange.isFinite() && rawRange > 0.0) rawRange.coerceAtLeast(5.0) else 5.0
        Triple(yMin, yRange, rawMax)
    }
    val yMin = bounds.first
    val yRange = bounds.second
    val best = bounds.third
    val latest = weightUnit.fromKg(orderedPoints.last().estimatedOneRepMax)
    val chartDescription = remember(orderedPoints.size, latest, best, weightUnit) {
        "Estimated 1RM progression across ${orderedPoints.size} sets. Latest ${formatDisplayNumber(latest)} ${weightUnit.symbol}, best ${formatDisplayNumber(best)} ${weightUnit.symbol}."
    }

    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(orderedPoints) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .semantics { contentDescription = chartDescription }
            .drawWithCache {
                val leftPad = 46.dp.toPx()
                val rightPad = 14.dp.toPx()
                val topPad = 16.dp.toPx()
                val bottomPad = 28.dp.toPx()

                val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                val axisStrokeWidth = 1.5.dp.toPx()
                val gridStrokeWidth = 1.dp.toPx()
                val lineStroke = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                val gridSteps = 3
                val gridLines = (0..gridSteps).map { i ->
                    val fraction = i.toFloat() / gridSteps.toFloat()
                    val y = topPad + plotHeight * (1f - fraction)
                    val tickVal = yMin + yRange * fraction
                    val labelLayout = textMeasurer.measure(
                        text = formatDisplayNumber(tickVal),
                        style = labelStyle
                    )
                    ChartGridLine(
                        y = y,
                        isAxis = i == 0,
                        labelLayout = labelLayout,
                        labelTopLeft = Offset(
                            x = (leftPad - labelLayout.size.width - 8.dp.toPx()).coerceAtLeast(0f),
                            y = y - labelLayout.size.height / 2f
                        )
                    )
                }

                val points = orderedPoints.mapIndexed { index, set ->
                    val x = if (orderedPoints.size == 1) {
                        leftPad + plotWidth / 2f
                    } else {
                        leftPad + plotWidth * (index.toFloat() / (orderedPoints.size - 1).toFloat())
                    }
                    val normalizedRaw = (weightUnit.fromKg(set.estimatedOneRepMax) - yMin) / yRange
                    val normalizedY = if (normalizedRaw.isFinite()) {
                        normalizedRaw.toFloat().coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    Offset(x, topPad + plotHeight * (1f - normalizedY))
                }

                val areaPath = if (points.size >= 2) {
                    Path().apply {
                        moveTo(points.first().x, topPad + plotHeight)
                        points.forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, topPad + plotHeight)
                        close()
                    }
                } else {
                    null
                }
                val areaBrush = if (areaPath != null) {
                    Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.24f),
                            primaryColor.copy(alpha = 0.01f)
                        ),
                        startY = topPad,
                        endY = topPad + plotHeight
                    )
                } else {
                    null
                }
                val linePath = if (points.size >= 2) {
                    Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                } else {
                    null
                }

                val labelIndices = when {
                    orderedPoints.size == 1 -> listOf(0)
                    orderedPoints.size == 2 -> listOf(0, 1)
                    else -> listOf(0, orderedPoints.size / 2, orderedPoints.lastIndex)
                }.distinct()

                val dateLabels = labelIndices.map { index ->
                    val dateText = formatShortDate(orderedPoints[index].performedAtEpochMs)
                    val measured = textMeasurer.measure(dateText, style = labelStyle)
                    val rawX = points[index].x - measured.size.width / 2f
                    val clampedX = rawX.coerceIn(leftPad, (size.width - measured.size.width).coerceAtLeast(leftPad))
                    CachedDateLabel(
                        layout = measured,
                        topLeft = Offset(
                            x = clampedX,
                            y = topPad + plotHeight + 8.dp.toPx()
                        )
                    )
                }

                val latestOuterRadius = 6.5.dp.toPx()
                val pointOuterRadius = 5.dp.toPx()
                val latestInnerRadius = 4.5.dp.toPx()
                val pointInnerRadius = 3.2.dp.toPx()

                onDrawBehind {
                    gridLines.forEach { grid ->
                        drawLine(
                            color = if (grid.isAxis) axisColor else gridColor,
                            start = Offset(leftPad, grid.y),
                            end = Offset(leftPad + plotWidth, grid.y),
                            strokeWidth = if (grid.isAxis) axisStrokeWidth else gridStrokeWidth,
                            pathEffect = if (grid.isAxis) null else dashEffect
                        )
                        drawText(
                            textLayoutResult = grid.labelLayout,
                            topLeft = grid.labelTopLeft
                        )
                    }

                    drawLine(
                        color = axisColor,
                        start = Offset(leftPad, topPad),
                        end = Offset(leftPad, topPad + plotHeight),
                        strokeWidth = gridStrokeWidth
                    )

                    clipRect(right = size.width * revealProgress.value) {
                        if (areaPath != null && areaBrush != null) {
                            drawPath(path = areaPath, brush = areaBrush)
                        }
                        if (linePath != null) {
                            drawPath(path = linePath, color = primaryColor, style = lineStroke)
                        }

                        points.forEachIndexed { index, point ->
                            val isLatest = index == points.lastIndex
                            drawCircle(
                                color = surfaceColor,
                                radius = if (isLatest) latestOuterRadius else pointOuterRadius,
                                center = point
                            )
                            drawCircle(
                                color = primaryColor,
                                radius = if (isLatest) latestInnerRadius else pointInnerRadius,
                                center = point
                            )
                        }
                    }

                    dateLabels.forEach { label ->
                        drawText(
                            textLayoutResult = label.layout,
                            topLeft = label.topLeft
                        )
                    }
                }
            }
    )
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

    val entries = remember(weeklySetsByMuscleGroup) {
        MuscleGroup.entries.map { group ->
            group to (weeklySetsByMuscleGroup[group] ?: 0)
        }
    }
    val chartDescription = remember(entries, threshold) {
        val exceeding = entries.filter { it.second > threshold }.map { it.first.displayName }
        buildString {
            append("Weekly working sets bar chart. Threshold is $threshold sets. ")
            append(entries.joinToString(", ") { "${it.first.displayName}: ${it.second}" })
            if (exceeding.isNotEmpty()) {
                append(". Exceeding threshold: ${exceeding.joinToString(", ")}.")
            }
        }
    }

    val labelStyle = remember(labelColor) {
        TextStyle(
            color = labelColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
    val countStyle = remember(countColor) {
        TextStyle(
            color = countColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
        )
    }
    val overCountStyle = remember(dangerColor) {
        TextStyle(
            color = dangerColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
        )
    }
    val thresholdLabelStyle = remember(dangerColor) {
        TextStyle(
            color = dangerColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .semantics { contentDescription = chartDescription }
                .drawWithCache {
                    val leftPad = 8.dp.toPx()
                    val rightPad = 8.dp.toPx()
                    val topPad = 24.dp.toPx()
                    val bottomPad = 28.dp.toPx()

                    val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val safeThreshold = threshold.coerceAtLeast(1)
                    val maxSets = max(entries.maxOfOrNull { it.second } ?: 0, safeThreshold)
                    val yMax = (ceil((maxSets + 3).toDouble() / 2.0).toFloat() * 2f).coerceAtLeast(2f)

                    val slotWidth = plotWidth / entries.size.toFloat()
                    val barWidth = (slotWidth * 0.56f).coerceAtMost(38.dp.toPx())
                    val cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    val emptyHeight = 6.dp.toPx()
                    val minNonEmptyHeight = 8.dp.toPx()
                    val gridStrokeWidth = 1.dp.toPx()
                    val thresholdStrokeWidth = 1.75.dp.toPx()
                    val thresholdDashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    val thresholdLineColor = dangerColor.copy(alpha = 0.85f)

                    val cachedBars = entries.mapIndexed { index, (group, count) ->
                        val centerX = leftPad + slotWidth * index + slotWidth / 2f
                        val barLeft = centerX - barWidth / 2f

                        val barColor: Color = when {
                            count == 0 -> emptyBarColor
                            count > threshold -> dangerColor
                            count >= threshold - 2 -> warningColor
                            else -> primaryColor
                        }

                        val heightPx = if (count == 0) {
                            emptyHeight
                        } else {
                            ((count.toFloat() / yMax) * plotHeight).coerceAtLeast(minNonEmptyHeight)
                        }
                        val barTop = topPad + plotHeight - heightPx

                        val valueMeasured = textMeasurer.measure(
                            text = count.toString(),
                            style = if (count > threshold) overCountStyle else countStyle
                        )
                        val shortName = when (group) {
                            MuscleGroup.SHOULDERS -> "Shldrs"
                            else -> group.displayName
                        }
                        val nameMeasured = textMeasurer.measure(shortName, style = labelStyle)

                        CachedVolumeBar(
                            color = barColor,
                            topLeft = Offset(barLeft, barTop),
                            size = Size(barWidth, heightPx),
                            valueLayout = valueMeasured,
                            valueTopLeft = Offset(
                                x = centerX - valueMeasured.size.width / 2f,
                                y = (barTop - valueMeasured.size.height - 4.dp.toPx()).coerceAtLeast(0f)
                            ),
                            nameLayout = nameMeasured,
                            nameTopLeft = Offset(
                                x = centerX - nameMeasured.size.width / 2f,
                                y = topPad + plotHeight + 8.dp.toPx()
                            )
                        )
                    }

                    val thresholdY = topPad + plotHeight * (1f - (threshold.toFloat() / yMax).coerceIn(0f, 1f))
                    val thresholdMeasured = textMeasurer.measure(
                        text = "Junk limit: $threshold",
                        style = thresholdLabelStyle
                    )
                    val thresholdTextTopLeft = Offset(
                        x = (leftPad + plotWidth - thresholdMeasured.size.width - 2.dp.toPx()).coerceAtLeast(leftPad),
                        y = (thresholdY - thresholdMeasured.size.height - 3.dp.toPx()).coerceAtLeast(0f)
                    )

                    onDrawBehind {
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, topPad + plotHeight),
                            end = Offset(leftPad + plotWidth, topPad + plotHeight),
                            strokeWidth = gridStrokeWidth
                        )

                        cachedBars.forEach { bar ->
                            drawRoundRect(
                                color = bar.color,
                                topLeft = bar.topLeft,
                                size = bar.size,
                                cornerRadius = cornerRadius
                            )
                            drawText(
                                textLayoutResult = bar.valueLayout,
                                topLeft = bar.valueTopLeft
                            )
                            drawText(
                                textLayoutResult = bar.nameLayout,
                                topLeft = bar.nameTopLeft
                            )
                        }

                        drawLine(
                            color = thresholdLineColor,
                            start = Offset(leftPad, thresholdY),
                            end = Offset(leftPad + plotWidth, thresholdY),
                            strokeWidth = thresholdStrokeWidth,
                            pathEffect = thresholdDashEffect
                        )

                        drawText(
                            textLayoutResult = thresholdMeasured,
                            topLeft = thresholdTextTopLeft
                        )
                    }
                }
        )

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
