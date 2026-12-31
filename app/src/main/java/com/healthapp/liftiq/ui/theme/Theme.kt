package com.healthapp.liftiq.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.domain.model.ReadinessState

@Immutable
data class ReadinessColors(
    val optimal: Color,
    val optimalContainer: Color,
    val onOptimalContainer: Color,
    val moderate: Color,
    val moderateContainer: Color,
    val onModerateContainer: Color,
    val fatigued: Color,
    val fatiguedContainer: Color,
    val onFatiguedContainer: Color,
    val unknown: Color,
    val unknownContainer: Color,
    val onUnknownContainer: Color
) {
    fun accentFor(state: ReadinessState): Color = when (state) {
        ReadinessState.OPTIMAL -> optimal
        ReadinessState.MODERATE -> moderate
        ReadinessState.FATIGUED -> fatigued
        ReadinessState.UNKNOWN -> unknown
    }

    fun containerFor(state: ReadinessState): Color = when (state) {
        ReadinessState.OPTIMAL -> optimalContainer
        ReadinessState.MODERATE -> moderateContainer
        ReadinessState.FATIGUED -> fatiguedContainer
        ReadinessState.UNKNOWN -> unknownContainer
    }

    fun onContainerFor(state: ReadinessState): Color = when (state) {
        ReadinessState.OPTIMAL -> onOptimalContainer
        ReadinessState.MODERATE -> onModerateContainer
        ReadinessState.FATIGUED -> onFatiguedContainer
        ReadinessState.UNKNOWN -> onUnknownContainer
    }
}

private val BlackReadinessColors = ReadinessColors(
    optimal = OptimalGreen,
    optimalContainer = OptimalGreenContainer,
    onOptimalContainer = OnOptimalGreenContainer,
    moderate = ModerateAmber,
    moderateContainer = ModerateAmberContainer,
    onModerateContainer = OnModerateAmberContainer,
    fatigued = FatiguedRed,
    fatiguedContainer = FatiguedRedContainer,
    onFatiguedContainer = OnFatiguedRedContainer,
    unknown = UnknownZinc,
    unknownContainer = UnknownZincContainer,
    onUnknownContainer = OnUnknownZincContainer
)

val LocalReadinessColors = staticCompositionLocalOf { BlackReadinessColors }

val MaterialTheme.readinessColors: ReadinessColors
    @Composable
    @ReadOnlyComposable
    get() = LocalReadinessColors.current

private val LiftIqShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
private fun animatePaletteColor(
    targetValue: Color,
    label: String
): Color {
    val animated by animateColorAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = label
    )
    return animated
}

@Composable
fun LiftIqTheme(
    palette: LiftIqPalette = LiftIqPalette.VOLT_LIME,
    content: @Composable () -> Unit
) {
    val targetScheme = palette.toColorScheme()
    val animatedColorScheme = targetScheme.copy(
        primary = animatePaletteColor(targetScheme.primary, "palette_primary"),
        onPrimary = animatePaletteColor(targetScheme.onPrimary, "palette_onPrimary"),
        primaryContainer = animatePaletteColor(targetScheme.primaryContainer, "palette_primaryContainer"),
        onPrimaryContainer = animatePaletteColor(targetScheme.onPrimaryContainer, "palette_onPrimaryContainer"),
        secondary = animatePaletteColor(targetScheme.secondary, "palette_secondary"),
        onSecondary = animatePaletteColor(targetScheme.onSecondary, "palette_onSecondary"),
        secondaryContainer = animatePaletteColor(targetScheme.secondaryContainer, "palette_secondaryContainer"),
        onSecondaryContainer = animatePaletteColor(targetScheme.onSecondaryContainer, "palette_onSecondaryContainer"),
        tertiary = animatePaletteColor(targetScheme.tertiary, "palette_tertiary"),
        onTertiary = animatePaletteColor(targetScheme.onTertiary, "palette_onTertiary"),
        tertiaryContainer = animatePaletteColor(targetScheme.tertiaryContainer, "palette_tertiaryContainer"),
        onTertiaryContainer = animatePaletteColor(targetScheme.onTertiaryContainer, "palette_onTertiaryContainer"),
        background = animatePaletteColor(targetScheme.background, "palette_background"),
        onBackground = animatePaletteColor(targetScheme.onBackground, "palette_onBackground"),
        surface = animatePaletteColor(targetScheme.surface, "palette_surface"),
        onSurface = animatePaletteColor(targetScheme.onSurface, "palette_onSurface"),
        surfaceVariant = animatePaletteColor(targetScheme.surfaceVariant, "palette_surfaceVariant"),
        onSurfaceVariant = animatePaletteColor(targetScheme.onSurfaceVariant, "palette_onSurfaceVariant"),
        surfaceDim = animatePaletteColor(targetScheme.surfaceDim, "palette_surfaceDim"),
        surfaceBright = animatePaletteColor(targetScheme.surfaceBright, "palette_surfaceBright"),
        surfaceContainerLowest = animatePaletteColor(targetScheme.surfaceContainerLowest, "palette_surfaceContainerLowest"),
        surfaceContainerLow = animatePaletteColor(targetScheme.surfaceContainerLow, "palette_surfaceContainerLow"),
        surfaceContainer = animatePaletteColor(targetScheme.surfaceContainer, "palette_surfaceContainer"),
        surfaceContainerHigh = animatePaletteColor(targetScheme.surfaceContainerHigh, "palette_surfaceContainerHigh"),
        surfaceContainerHighest = animatePaletteColor(targetScheme.surfaceContainerHighest, "palette_surfaceContainerHighest"),
        outline = animatePaletteColor(targetScheme.outline, "palette_outline"),
        outlineVariant = animatePaletteColor(targetScheme.outlineVariant, "palette_outlineVariant"),
        inverseSurface = animatePaletteColor(targetScheme.inverseSurface, "palette_inverseSurface"),
        inverseOnSurface = animatePaletteColor(targetScheme.inverseOnSurface, "palette_inverseOnSurface"),
        inversePrimary = animatePaletteColor(targetScheme.inversePrimary, "palette_inversePrimary"),
        surfaceTint = animatePaletteColor(targetScheme.surfaceTint, "palette_surfaceTint")
    )

    CompositionLocalProvider(LocalReadinessColors provides BlackReadinessColors) {
        MaterialTheme(
            colorScheme = animatedColorScheme,
            typography = LiftIqTypography,
            shapes = LiftIqShapes,
            content = content
        )
    }
}
