package com.healthapp.liftiq.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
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

private val BlackColorScheme = darkColorScheme(
    primary = VoltPrimary,
    onPrimary = OnVoltPrimary,
    primaryContainer = VoltContainer,
    onPrimaryContainer = OnVoltContainer,
    secondary = SecondarySilver,
    onSecondary = OnSecondaryBlack,
    secondaryContainer = SecondaryContainerBlack,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryZinc,
    onTertiary = OnTertiaryBlack,
    tertiaryContainer = TertiaryContainerBlack,
    onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorRed,
    onError = OnErrorBlack,
    errorContainer = ErrorContainerBlack,
    onErrorContainer = OnErrorContainerSoft,
    background = TrueBlack,
    onBackground = InkPrimary,
    surface = TrueBlack,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceContainerBlack,
    onSurfaceVariant = InkMuted,
    surfaceDim = TrueBlack,
    surfaceBright = SurfaceContainerHighestBlack,
    surfaceContainerLowest = TrueBlack,
    surfaceContainerLow = SurfaceContainerLowBlack,
    surfaceContainer = SurfaceContainerBlack,
    surfaceContainerHigh = SurfaceContainerHighBlack,
    surfaceContainerHighest = SurfaceContainerHighestBlack,
    outline = BorderStrong,
    outlineVariant = BorderHairline,
    inverseSurface = InverseSurfaceLight,
    inverseOnSurface = InverseOnSurfaceBlack,
    inversePrimary = InversePrimaryOlive,
    surfaceTint = TrueBlack,
    scrim = TrueBlack
)

private val LiftIqShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LiftIqTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalReadinessColors provides BlackReadinessColors) {
        MaterialTheme(
            colorScheme = BlackColorScheme,
            typography = LiftIqTypography,
            shapes = LiftIqShapes,
            content = content
        )
    }
}
