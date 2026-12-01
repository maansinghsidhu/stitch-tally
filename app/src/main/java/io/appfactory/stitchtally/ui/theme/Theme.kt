package io.appfactory.stitchtally.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val MerinoLightColors =
    lightColorScheme(
        primary = MadderRose,
        onPrimary = OnMadderRose,
        primaryContainer = RoseBlushContainer,
        onPrimaryContainer = OnRoseBlushContainer,
        secondary = EucalyptusSage,
        onSecondary = OnEucalyptusSage,
        secondaryContainer = SageWashContainer,
        onSecondaryContainer = OnSageWashContainer,
        tertiary = MarigoldOchre,
        onTertiary = OnMarigoldOchre,
        tertiaryContainer = BeeswaxContainer,
        onTertiaryContainer = OnBeeswaxContainer,
        background = MerinoCanvas,
        onBackground = EspressoInk,
        surface = MerinoCanvas,
        onSurface = EspressoInk,
        surfaceVariant = MerinoCard,
        onSurfaceVariant = WarmTaupeInk,
        surfaceContainerLow = MerinoCardLow,
        surfaceContainer = MerinoCard,
        surfaceContainerHigh = MerinoCardHigh,
        outline = LinenOutline,
        outlineVariant = LinenDivider,
        error = CarmineError,
        onError = OnCarmineError,
    )

private val IndigoDarkColors =
    darkColorScheme(
        primary = LuminousRose,
        onPrimary = OnLuminousRose,
        primaryContainer = VelvetMadderContainer,
        onPrimaryContainer = OnVelvetMadder,
        secondary = LuminousSage,
        onSecondary = OnLuminousSage,
        secondaryContainer = ForestSageContainer,
        onSecondaryContainer = OnForestSage,
        tertiary = BrassOchre,
        onTertiary = OnBrassOchre,
        tertiaryContainer = BurnishedAmberContainer,
        onTertiaryContainer = OnBurnishedAmber,
        background = IndigoLoomCanvas,
        onBackground = CreamWoolInk,
        surface = IndigoLoomCanvas,
        onSurface = CreamWoolInk,
        surfaceVariant = IndigoCard,
        onSurfaceVariant = LavenderLinenInk,
        surfaceContainerLow = IndigoCardLow,
        surfaceContainer = IndigoCard,
        surfaceContainerHigh = IndigoCardHigh,
        outline = LoomOutline,
        outlineVariant = LoomDivider,
        error = CoralError,
        onError = OnCoralError,
    )

@Composable
fun StitchTallyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> IndigoDarkColors
            else -> MerinoLightColors
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StitchTallyTypography,
        shapes = StitchTallyShapes,
        content = content,
    )
}

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    StitchTallyTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        content = content,
    )
}
