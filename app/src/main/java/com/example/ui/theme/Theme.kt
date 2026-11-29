package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class MakeItEasyPalette(
    val coral: Color = CoralPink,
    val softPink: Color = SoftPink,
    val warmCream: Color = WarmCream,
    val backgroundCream: Color = BackgroundCream,
    val softYellow: Color = SoftYellow,
    val softButter: Color = SoftButter,
    val orange: Color = WarmOrange,
    val softPeach: Color = SoftPeach,
    val lavender: Color = MutedLavender,
    val softLavender: Color = SoftLavender,
    val deepTeal: Color = DeepTeal,
    val darkTeal: Color = DarkTeal,
    val softMint: Color = SoftMint,
    val charcoal: Color = DarkCharcoal,
    val mutedText: Color = CharcoalMuted,
    val subtleOutline: Color = SubtleOutline,
    val white: Color = PureWhite,
    val softDanger: Color = SoftDanger,
    val danger: Color = DangerRed,
    val success: Color = SuccessGreen
)

val LocalMakeItEasyColors = staticCompositionLocalOf { MakeItEasyPalette() }

private val MakeItEasyLightColorScheme = lightColorScheme(
    primary = CoralPink,
    onPrimary = PureWhite,
    primaryContainer = SoftPink,
    onPrimaryContainer = DarkCharcoal,
    secondary = DarkTeal,
    onSecondary = PureWhite,
    secondaryContainer = SoftMint,
    onSecondaryContainer = DarkTeal,
    tertiary = MutedLavender,
    onTertiary = PureWhite,
    tertiaryContainer = SoftLavender,
    onTertiaryContainer = DarkCharcoal,
    background = BackgroundCream,
    onBackground = DarkCharcoal,
    surface = PureWhite,
    onSurface = DarkCharcoal,
    surfaceVariant = WarmCream,
    onSurfaceVariant = CharcoalMuted,
    outline = SubtleOutline,
    outlineVariant = Color(0xFFF3EAE0),
    error = DangerRed,
    onError = PureWhite,
    errorContainer = SoftDanger,
    onErrorContainer = DangerRed
)

val MakeItEasyShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun MakeItEasyTheme(
    content: @Composable () -> Unit
) {
    val palette = MakeItEasyPalette()
    CompositionLocalProvider(LocalMakeItEasyColors provides palette) {
        MaterialTheme(
            colorScheme = MakeItEasyLightColorScheme,
            typography = Typography,
            shapes = MakeItEasyShapes,
            content = content
        )
    }
}

object MakeItEasyThemeTokens {
    val colors: MakeItEasyPalette
        @Composable get() = LocalMakeItEasyColors.current
}
