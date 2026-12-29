package com.healthapp.liftiq.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.SectionLabel
import com.healthapp.liftiq.ui.theme.LiftIqTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyRationaleScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Black,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Privacy & Health Data",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "HEALTH CONNECT & ON-DEVICE STORAGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close privacy details"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Black,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "health_connect_permissions") {
                LiftCard(contentPadding = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SectionLabel(text = "Health Connect Permissions")
                        Text(
                            text = "LiftIQ requests only the Health Connect access needed to adapt training loads and log completed workouts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        PermissionRow(
                            icon = Icons.Rounded.MonitorWeight,
                            title = "Read Weight (READ_WEIGHT)",
                            description = "Tracks bodyweight for recovery and load context."
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        PermissionRow(
                            icon = Icons.Rounded.Bedtime,
                            title = "Read Sleep (READ_SLEEP)",
                            description = "Evaluates nightly sleep duration for readiness recommendations."
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        PermissionRow(
                            icon = Icons.Rounded.MonitorHeart,
                            title = "Read Resting Heart Rate (READ_RESTING_HEART_RATE)",
                            description = "Compares daily RHR against baseline to adjust workout load."
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        PermissionRow(
                            icon = Icons.Rounded.FitnessCenter,
                            title = "Write Exercise (WRITE_EXERCISE)",
                            description = "Saves completed LiftIQ workouts (with at least 1 logged set) to Health Connect."
                        )
                    }
                }
            }

            item(key = "limited_use") {
                LiftCard(
                    highlighted = true,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "On-Device & Limited Use",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Your Health Connect data stays on your device, is never sold, and is never uploaded to LiftIQ servers. LiftIQ handles all Health Connect information in accordance with Google Play Health Connect Limited Use requirements.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "local_storage_backups") {
                LiftCard(contentPadding = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel(text = "Local Storage & Backups")
                        InfoRow(
                            icon = Icons.Rounded.Storage,
                            title = "Local SQLite Database",
                            description = "Workout history, routines, and custom exercises live in a local SQLite database on your device. Health and workout files are excluded from cloud backup (device-to-device transfer only). Manual JSON exports are unencrypted and saved only where you choose."
                        )
                    }
                }
            }

            item(key = "on_device_ai") {
                LiftCard(contentPadding = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel(text = "On-Device AI (Gemini Nano)")
                        InfoRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "ML Kit GenAI Prompt API",
                            description = "Coaching notes run locally on-device using Gemini Nano via the ML Kit GenAI Prompt API. Google Play Services may collect anonymized ML Kit diagnostics."
                        )
                    }
                }
            }

            item(key = "manage_delete") {
                LiftCard(contentPadding = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel(text = "Managing & Deleting Data")
                        InfoRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = "Control Your Permissions & History",
                            description = "Revoke Health Connect permissions anytime in Android Settings → Health Connect. To remove all local LiftIQ data, clear app storage in Android Settings or uninstall LiftIQ."
                        )
                    }
                }
            }

            item(key = "close_button") {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun PrivacyRationaleScreenPreview() {
    LiftIqTheme {
        PrivacyRationaleScreen(onClose = {})
    }
}
