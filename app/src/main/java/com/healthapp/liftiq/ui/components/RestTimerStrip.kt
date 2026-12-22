package com.healthapp.liftiq.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.data.timer.RestTimerState
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors

@Composable
fun RestTimerStrip(
    timerState: RestTimerState,
    defaultRestSeconds: Int,
    canPostPromotedNotifications: Boolean,
    hasNotificationPermission: Boolean,
    onSelectPreset: (Int) -> Unit,
    onStartPreset: (Int) -> Unit,
    onAddSeconds: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val readinessColors = MaterialTheme.readinessColors
    val progress = if (timerState.isRunning && timerState.totalSeconds > 0) {
        (timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    LiftCard(
        modifier = modifier,
        highlighted = timerState.isRunning
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val liveLabel = when {
                canPostPromotedNotifications -> "Live Updates"
                hasNotificationPermission -> "Notifications On"
                else -> "Live Updates Off"
            }
            val liveContainer = when {
                canPostPromotedNotifications -> readinessColors.optimalContainer
                hasNotificationPermission -> MaterialTheme.colorScheme.secondaryContainer
                else -> readinessColors.unknownContainer
            }
            val liveContent = when {
                canPostPromotedNotifications -> readinessColors.onOptimalContainer
                hasNotificationPermission -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> readinessColors.onUnknownContainer
            }

            SectionLabel(
                text = if (timerState.isRunning) "Rest timer" else "Rest timer ready",
                trailing = {
                    StatusPill(
                        label = liveLabel,
                        containerColor = liveContainer,
                        contentColor = liveContent,
                        icon = Icons.Rounded.NotificationsActive
                    )
                }
            )

            if (timerState.isRunning) {
                if (timerState.exerciseName.isNotBlank()) {
                    Text(
                        text = timerState.exerciseName + if (timerState.isPaused) " · Paused" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDurationMmSs(timerState.remainingSeconds),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (timerState.isPaused) {
                            readinessColors.moderate
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.semantics {
                            contentDescription = "Rest timer remaining ${timerState.remainingSeconds} seconds"
                        }
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onAddSeconds(15) },
                            shape = CircleShape,
                            modifier = Modifier.semantics {
                                contentDescription = "Add 15 seconds to rest timer"
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("15s")
                        }
                        FilledTonalIconButton(
                            onClick = onTogglePause,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.semantics {
                                contentDescription = if (timerState.isPaused) "Resume rest timer" else "Pause rest timer"
                            }
                        ) {
                            Icon(
                                imageVector = if (timerState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onStop,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = readinessColors.fatiguedContainer,
                                contentColor = readinessColors.onFatiguedContainer
                            ),
                            modifier = Modifier.semantics {
                                contentDescription = "Stop rest timer"
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (timerState.isPaused) readinessColors.moderate else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(60, 90, 120).forEach { seconds ->
                    FilterChip(
                        selected = defaultRestSeconds == seconds,
                        onClick = {
                            onSelectPreset(seconds)
                            onStartPreset(seconds)
                        },
                        shape = CircleShape,
                        label = {
                            Text(
                                text = "${seconds}s",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RestTimerStripActivePreview() {
    LiftIqTheme {
        RestTimerStrip(
            timerState = RestTimerState(
                isRunning = true,
                isPaused = false,
                exerciseName = "Bench Press",
                totalSeconds = 90,
                remainingSeconds = 62
            ),
            defaultRestSeconds = 90,
            canPostPromotedNotifications = true,
            hasNotificationPermission = true,
            onSelectPreset = {},
            onStartPreset = {},
            onAddSeconds = {},
            onTogglePause = {},
            onStop = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
