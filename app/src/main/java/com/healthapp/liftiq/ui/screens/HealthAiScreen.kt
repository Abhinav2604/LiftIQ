package com.healthapp.liftiq.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.data.ai.CoachModelStatus
import com.healthapp.liftiq.data.ai.CoachResult
import com.healthapp.liftiq.data.health.HealthSdkStatus
import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.RecoverySource
import com.healthapp.liftiq.domain.model.TrainingGoal
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.ui.components.DataBackupCard
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.MetricTile
import com.healthapp.liftiq.ui.components.ReadinessBadge
import com.healthapp.liftiq.ui.components.SectionLabel
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.formatBytesMb
import com.healthapp.liftiq.ui.components.formatOneDecimal
import com.healthapp.liftiq.ui.components.formatWeightValue
import com.healthapp.liftiq.ui.components.formatWeightWithUnit
import com.healthapp.liftiq.ui.theme.LiftIqPalette
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import com.healthapp.liftiq.ui.viewmodel.CoachUiState
import com.healthapp.liftiq.ui.viewmodel.LiftIqUiState

@Composable
fun HealthAiScreen(
    uiState: LiftIqUiState,
    onRequestHealthPermissions: () -> Unit,
    onSyncHealthConnect: () -> Unit,
    onApplyManualRecovery: (weightKg: Double?, sleepHours: Double?, rhrBpm: Double?, baselineRhrBpm: Double?) -> Unit,
    onClearManualRecovery: () -> Unit,
    onCheckCoachStatus: () -> Unit,
    onDownloadCoachModel: () -> Unit,
    onGenerateCoachingNote: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTestLiveTimer: () -> Unit,
    onExportData: () -> Unit,
    onImportData: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onSelectPalette: (LiftIqPalette) -> Unit = {},
    onSelectWeightUnit: (WeightUnit) -> Unit = {},
    onSelectTrainingGoal: (TrainingGoal) -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "health_connect_card") {
            HealthConnectCard(
                uiState = uiState,
                onRequestHealthPermissions = onRequestHealthPermissions,
                onSyncHealthConnect = onSyncHealthConnect,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy
            )
        }

        item(key = "manual_override_card") {
            ManualRecoveryOverrideCard(
                recovery = uiState.recovery,
                weightUnit = uiState.weightUnit,
                isManualOverrideActive = uiState.isManualOverrideActive,
                onApplyManualRecovery = onApplyManualRecovery,
                onClearManualRecovery = onClearManualRecovery
            )
        }

        item(key = "training_preferences_card") {
            TrainingPreferencesCard(
                selectedWeightUnit = uiState.weightUnit,
                selectedTrainingGoal = uiState.trainingGoal,
                onSelectWeightUnit = onSelectWeightUnit,
                onSelectTrainingGoal = onSelectTrainingGoal
            )
        }

        item(key = "gemini_nano_card") {
            GeminiNanoCard(
                selectedExerciseName = uiState.selectedExercise?.name,
                coachUiState = uiState.coachUiState,
                onCheckCoachStatus = onCheckCoachStatus,
                onDownloadCoachModel = onDownloadCoachModel,
                onGenerateCoachingNote = onGenerateCoachingNote
            )
        }

        item(key = "color_palette_card") {
            ColorPaletteCard(
                selectedPalette = uiState.selectedPalette,
                onSelectPalette = onSelectPalette
            )
        }

        item(key = "live_updates_card") {
            LiveUpdatesCard(
                hasNotificationPermission = uiState.hasNotificationPermission,
                canPostPromotedNotifications = uiState.canPostPromotedNotifications,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onTestLiveTimer = onTestLiveTimer
            )
        }

        item(key = "data_backup_card") {
            DataBackupCard(
                dataTransferInProgress = uiState.dataTransferInProgress,
                onExportData = onExportData,
                onImportData = onImportData
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HealthConnectCard(
    uiState: LiftIqUiState,
    onRequestHealthPermissions: () -> Unit,
    onSyncHealthConnect: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    val readinessColors = MaterialTheme.readinessColors
    val recovery = uiState.recovery

    val (sdkLabel, sdkContainer, sdkContent) = when (uiState.healthSdkStatus) {
        HealthSdkStatus.AVAILABLE -> Triple(
            "SDK Available",
            readinessColors.optimalContainer,
            readinessColors.onOptimalContainer
        )
        HealthSdkStatus.UPDATE_REQUIRED -> Triple(
            "Update Required",
            readinessColors.moderateContainer,
            readinessColors.onModerateContainer
        )
        HealthSdkStatus.UNAVAILABLE -> Triple(
            "Unavailable",
            readinessColors.unknownContainer,
            readinessColors.onUnknownContainer
        )
    }

    LiftCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(
                text = "Health Connect",
                trailing = {
                    StatusPill(
                        label = sdkLabel,
                        containerColor = sdkContainer,
                        contentColor = sdkContent
                    )
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sourceText = when (recovery.source) {
                    RecoverySource.HEALTH_CONNECT -> "Source: Health Connect"
                    RecoverySource.MANUAL -> "Source: Manual Override"
                    RecoverySource.NONE -> "No recovery metrics synced yet"
                }
                Text(
                    text = sourceText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ReadinessBadge(state = uiState.recommendation.readinessState)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Weight",
                    value = recovery.latestWeightKg?.let { formatWeightWithUnit(it, uiState.weightUnit) } ?: "—",
                    icon = Icons.Rounded.MonitorWeight,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Sleep",
                    value = recovery.sleepHours?.let { "${formatOneDecimal(it)} hrs" } ?: "—",
                    icon = Icons.Rounded.Bedtime,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Resting HR",
                    value = recovery.restingHeartRateBpm?.let { "${formatOneDecimal(it)} bpm" } ?: "—",
                    icon = Icons.Rounded.MonitorHeart,
                    accentColor = readinessColors.accentFor(uiState.recommendation.readinessState),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "14d Baseline",
                    value = recovery.baselineRhrBpm?.let { "${formatOneDecimal(it)} bpm" } ?: "—",
                    icon = Icons.Rounded.MonitorHeart,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }

            val permissionSummary = when {
                uiState.canReadHealthRecovery && uiState.canWriteHealthWorkouts ->
                    "Recovery read & workout write-back ready."
                uiState.canReadHealthRecovery ->
                    "Recovery read granted · Workout write-back not granted."
                uiState.canWriteHealthWorkouts ->
                    "Workout write-back ready · Recovery read not granted."
                else -> null
            }
            if (permissionSummary != null) {
                Text(
                    text = permissionSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = if (uiState.hasHealthPermissions) {
                    onSyncHealthConnect
                } else {
                    onRequestHealthPermissions
                },
                enabled = uiState.healthSdkStatus == HealthSdkStatus.AVAILABLE,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (uiState.hasHealthPermissions) "Sync Health Connect" else "Connect / Sync Health Connect"
                )
            }

            TextButton(
                onClick = onOpenPrivacyPolicy,
                modifier = Modifier.align(Alignment.Start)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Policy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Privacy Policy & Health Connect Data")
            }
        }
    }
}

@Composable
private fun ManualRecoveryOverrideCard(
    recovery: RecoveryMetrics,
    weightUnit: WeightUnit,
    isManualOverrideActive: Boolean,
    onApplyManualRecovery: (weightKg: Double?, sleepHours: Double?, rhrBpm: Double?, baselineRhrBpm: Double?) -> Unit,
    onClearManualRecovery: () -> Unit
) {
    val readinessColors = MaterialTheme.readinessColors

    val recoverySyncKey =
        "${recovery.source.name}|${recovery.latestWeightKg}|${recovery.sleepHours}|${recovery.restingHeartRateBpm}|${recovery.baselineRhrBpm}"
    var weightText by rememberSaveable { mutableStateOf(recovery.latestWeightKg?.let { formatWeightValue(it, weightUnit) }.orEmpty()) }
    var sleepText by rememberSaveable { mutableStateOf(recovery.sleepHours?.let { formatOneDecimal(it) }.orEmpty()) }
    var rhrText by rememberSaveable { mutableStateOf(recovery.restingHeartRateBpm?.let { formatOneDecimal(it) }.orEmpty()) }
    var baselineText by rememberSaveable { mutableStateOf(recovery.baselineRhrBpm?.let { formatOneDecimal(it) }.orEmpty()) }
    var lastSyncedRecoveryKey by rememberSaveable { mutableStateOf(recoverySyncKey) }
    var lastSyncedWeightUnit by rememberSaveable { mutableStateOf(weightUnit) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(recoverySyncKey, weightUnit) {
        val recoveryChanged = recoverySyncKey != lastSyncedRecoveryKey
        val unitChanged = weightUnit != lastSyncedWeightUnit
        if (recoveryChanged) {
            weightText = recovery.latestWeightKg?.let { formatWeightValue(it, weightUnit) }.orEmpty()
            sleepText = recovery.sleepHours?.let { formatOneDecimal(it) }.orEmpty()
            rhrText = recovery.restingHeartRateBpm?.let { formatOneDecimal(it) }.orEmpty()
            baselineText = recovery.baselineRhrBpm?.let { formatOneDecimal(it) }.orEmpty()
            validationError = null
            lastSyncedRecoveryKey = recoverySyncKey
            lastSyncedWeightUnit = weightUnit
        } else if (unitChanged) {
            val matchesLastSyncedRecovery = recovery.latestWeightKg != null &&
                weightText == formatWeightValue(recovery.latestWeightKg, lastSyncedWeightUnit)
            val currentParsed = weightText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            weightText = when {
                matchesLastSyncedRecovery ->
                    formatWeightValue(recovery.latestWeightKg, weightUnit)
                currentParsed != null && currentParsed.isFinite() ->
                    formatWeightValue(lastSyncedWeightUnit.toKg(currentParsed), weightUnit)
                else -> ""
            }
            validationError = null
            lastSyncedWeightUnit = weightUnit
        }
    }

    val parsedWeight = weightText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
    val parsedSleep = sleepText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
    val parsedRhr = rhrText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
    val parsedBaseline = baselineText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()

    val minBodyWeight = weightUnit.minBodyWeightDisplay
    val maxBodyWeight = weightUnit.maxBodyWeightDisplay
    val weightRangeLabel = "${minBodyWeight.toInt()}–${maxBodyWeight.toInt()} ${weightUnit.symbol}"

    val weightInvalid = weightText.isNotBlank() &&
        (parsedWeight == null || !parsedWeight.isFinite() || parsedWeight !in minBodyWeight..maxBodyWeight)
    val sleepInvalid = sleepText.isNotBlank() &&
        (parsedSleep == null || !parsedSleep.isFinite() || parsedSleep !in 0.0..24.0)
    val rhrInvalid = rhrText.isNotBlank() &&
        (parsedRhr == null || !parsedRhr.isFinite() || parsedRhr !in 25.0..220.0)
    val baselineInvalid = baselineText.isNotBlank() &&
        (parsedBaseline == null || !parsedBaseline.isFinite() || parsedBaseline !in 25.0..220.0)

    LiftCard(highlighted = isManualOverrideActive) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(
                text = "Manual / emulator override",
                trailing = if (isManualOverrideActive) {
                    {
                        StatusPill(
                            label = "Active",
                            containerColor = readinessColors.moderateContainer,
                            contentColor = readinessColors.onModerateContainer
                        )
                    }
                } else null
            )

            Text(
                text = "Test Optimal, Moderate, or Fatigued readiness logic without wearable data.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        weightText = it
                        validationError = null
                    },
                    label = { Text("Weight (${weightUnit.symbol})") },
                    placeholder = { Text(weightRangeLabel) },
                    isError = weightInvalid,
                    supportingText = if (weightInvalid) {
                        { Text(weightRangeLabel) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sleepText,
                    onValueChange = {
                        sleepText = it
                        validationError = null
                    },
                    label = { Text("Sleep (hrs)") },
                    isError = sleepInvalid,
                    supportingText = if (sleepInvalid) {
                        { Text("0–24 hrs") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = rhrText,
                    onValueChange = {
                        rhrText = it
                        validationError = null
                    },
                    label = { Text("RHR (bpm)") },
                    isError = rhrInvalid,
                    supportingText = if (rhrInvalid) {
                        { Text("25–220 bpm") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = baselineText,
                    onValueChange = {
                        baselineText = it
                        validationError = null
                    },
                    label = { Text("Baseline RHR") },
                    isError = baselineInvalid,
                    supportingText = if (baselineInvalid) {
                        { Text("25–220 bpm") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            validationError?.let { errorText ->
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = readinessColors.fatigued
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        when {
                            weightInvalid -> validationError =
                                "Weight must be between ${minBodyWeight.toInt()} and ${maxBodyWeight.toInt()} ${weightUnit.symbol}."
                            sleepInvalid -> validationError = "Sleep must be between 0 and 24 hours."
                            rhrInvalid -> validationError = "Resting HR must be between 25 and 220 bpm."
                            baselineInvalid -> validationError = "Baseline RHR must be between 25 and 220 bpm."
                            else -> {
                                validationError = null
                                onApplyManualRecovery(
                                    parsedWeight?.let { weightUnit.toKg(it) },
                                    parsedSleep,
                                    parsedRhr,
                                    parsedBaseline
                                )
                            }
                        }
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Apply Override",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(
                    onClick = {
                        weightText = ""
                        sleepText = ""
                        rhrText = ""
                        baselineText = ""
                        validationError = null
                        onClearManualRecovery()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("Clear")
                }
            }
        }
    }
}

@Composable
private fun GeminiNanoCard(
    selectedExerciseName: String?,
    coachUiState: CoachUiState,
    onCheckCoachStatus: () -> Unit,
    onDownloadCoachModel: () -> Unit,
    onGenerateCoachingNote: () -> Unit
) {
    val readinessColors = MaterialTheme.readinessColors
    val (statusLabel, statusContainer, statusContent) = when (coachUiState.modelStatus) {
        CoachModelStatus.AVAILABLE -> Triple(
            "AVAILABLE",
            readinessColors.optimalContainer,
            readinessColors.onOptimalContainer
        )
        CoachModelStatus.DOWNLOADABLE -> Triple(
            "DOWNLOADABLE",
            readinessColors.moderateContainer,
            readinessColors.onModerateContainer
        )
        CoachModelStatus.DOWNLOADING -> Triple(
            "DOWNLOADING",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        CoachModelStatus.UNAVAILABLE -> Triple(
            "UNAVAILABLE",
            readinessColors.unknownContainer,
            readinessColors.onUnknownContainer
        )
    }

    LiftCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(
                text = "On-device Gemini Nano",
                trailing = {
                    StatusPill(
                        label = statusLabel,
                        containerColor = statusContainer,
                        contentColor = statusContent
                    )
                }
            )

            Text(
                text = "Runs private ML Kit GenAI Prompt coaching locally to explain your ${selectedExerciseName ?: "selected exercise"} target without leaving your device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (coachUiState.isDownloading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = if (coachUiState.downloadBytes > 0L) {
                            "Downloading model… ${formatBytesMb(coachUiState.downloadBytes)}"
                        } else {
                            "Preparing Gemini Nano download…"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            coachUiState.errorMessage?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = readinessColors.fatigued
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (coachUiState.modelStatus == CoachModelStatus.DOWNLOADABLE && !coachUiState.isDownloading) {
                    Button(
                        onClick = onDownloadCoachModel,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download Model")
                    }
                } else {
                    Button(
                        onClick = onGenerateCoachingNote,
                        enabled = !coachUiState.isGenerating,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        if (coachUiState.isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generating…")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate Coaching Note")
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCheckCoachStatus,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Gemini Nano status",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            coachUiState.latestResult?.let { result ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            label = if (result.generatedOnDevice) "On-device Gemini Nano" else "Smart fallback",
                            containerColor = if (result.generatedOnDevice) {
                                readinessColors.optimalContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (result.generatedOnDevice) {
                                readinessColors.onOptimalContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                        Text(
                            text = result.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        result.statusMessage?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveUpdatesCard(
    hasNotificationPermission: Boolean,
    canPostPromotedNotifications: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onTestLiveTimer: () -> Unit
) {
    val readinessColors = MaterialTheme.readinessColors

    LiftCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(text = "Android 16 live updates")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "POST_NOTIFICATIONS",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    label = if (hasNotificationPermission) "Granted" else "Not Granted",
                    containerColor = if (hasNotificationPermission) {
                        readinessColors.optimalContainer
                    } else {
                        readinessColors.fatiguedContainer
                    },
                    contentColor = if (hasNotificationPermission) {
                        readinessColors.onOptimalContainer
                    } else {
                        readinessColors.onFatiguedContainer
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Promoted Live Updates",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    label = when {
                        canPostPromotedNotifications -> "Enabled"
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA -> "Standard (API 36)"
                        else -> "Standard (< API 36)"
                    },
                    containerColor = if (canPostPromotedNotifications) {
                        readinessColors.optimalContainer
                    } else {
                        readinessColors.unknownContainer
                    },
                    contentColor = if (canPostPromotedNotifications) {
                        readinessColors.onOptimalContainer
                    } else {
                        readinessColors.onUnknownContainer
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!hasNotificationPermission) {
                    Button(
                        onClick = onRequestNotificationPermission,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Grant Permission")
                    }
                }
                OutlinedButton(
                    onClick = onTestLiveTimer,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test 30s Live Timer")
                }
            }
        }
    }
}

@Composable
private fun TrainingPreferencesCard(
    selectedWeightUnit: WeightUnit,
    selectedTrainingGoal: TrainingGoal,
    onSelectWeightUnit: (WeightUnit) -> Unit,
    onSelectTrainingGoal: (TrainingGoal) -> Unit
) {
    LiftCard {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionLabel(text = "Training Preferences")

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Weight Units",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Applies across workouts, routines, history, charts, and progression targets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WeightUnit.entries.forEach { unit ->
                        val isSelected = unit == selectedWeightUnit
                        Surface(
                            onClick = { onSelectWeightUnit(unit) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = unit.shortLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                                Text(
                                    text = unit.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Progression Goal",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrainingGoal.entries.forEach { goal ->
                        val isSelected = goal == selectedTrainingGoal
                        Surface(
                            onClick = { onSelectTrainingGoal(goal) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = goal.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = goal.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${goal.defaultWeeklyJunkThreshold} sets/wk cap",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (isSelected) {
                                    StatusPill(
                                        label = "Active",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorPaletteCard(
    selectedPalette: LiftIqPalette,
    onSelectPalette: (LiftIqPalette) -> Unit
) {
    LiftCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(text = "App Color Palette")

            Text(
                text = "Choose your accent and dark surface tone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiftIqPalette.entries.forEach { palette ->
                    val isSelected = palette == selectedPalette
                    Surface(
                        onClick = { onSelectPalette(palette) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentSwatch)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = palette.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = palette.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                StatusPill(
                                    label = "Active",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HealthAiScreenPreview() {
    LiftIqTheme {
        Surface(color = Color.Black) {
            HealthAiScreen(
                uiState = LiftIqUiState(
                    selectedExercise = StarterExercises.all.first(),
                    recovery = RecoveryMetrics(
                        latestWeightKg = 78.4,
                        sleepHours = 7.6,
                        restingHeartRateBpm = 54.0,
                        baselineRhrBpm = 55.2,
                        source = RecoverySource.HEALTH_CONNECT
                    ),
                    healthSdkStatus = HealthSdkStatus.AVAILABLE,
                    hasHealthPermissions = true,
                    coachUiState = CoachUiState(
                        modelStatus = CoachModelStatus.AVAILABLE,
                        latestResult = CoachResult(
                            text = "Solid recovery metrics today. Keep tempo controlled and aim for your target reps.",
                            generatedOnDevice = true
                        )
                    ),
                    hasNotificationPermission = true,
                    canPostPromotedNotifications = true
                ),
                onRequestHealthPermissions = {},
                onSyncHealthConnect = {},
                onApplyManualRecovery = { _, _, _, _ -> },
                onClearManualRecovery = {},
                onCheckCoachStatus = {},
                onDownloadCoachModel = {},
                onGenerateCoachingNote = {},
                onRequestNotificationPermission = {},
                onTestLiveTimer = {},
                onExportData = {},
                onImportData = {}
            )
        }
    }
}
