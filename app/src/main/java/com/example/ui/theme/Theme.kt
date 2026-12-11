package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ForensicSemanticColors(
    val authentic: Color,
    val authenticContainer: Color,
    val suspicious: Color,
    val suspiciousContainer: Color,
    val manipulated: Color,
    val manipulatedContainer: Color,
)

private val DarkForensicColors = ForensicSemanticColors(
    authentic = AuthenticGreen,
    authenticContainer = AuthenticGreenContainer,
    suspicious = SuspiciousAmber,
    suspiciousContainer = SuspiciousAmberContainer,
    manipulated = ManipulatedCrimson,
    manipulatedContainer = ManipulatedCrimsonContainer,
)

private val LightForensicColors = ForensicSemanticColors(
    authentic = Color(0xFF15803D),
    authenticContainer = Color(0xFFDCFCE7),
    suspicious = Color(0xFFB45309),
    suspiciousContainer = Color(0xFFFEF3C7),
    manipulated = Color(0xFFBE123C),
    manipulatedContainer = Color(0xFFFFE4E6),
)

val LocalForensicColors = staticCompositionLocalOf { DarkForensicColors }

private val VeriLensDarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = CyanOnPrimary,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanOnContainer,
    secondary = IndigoSecondary,
    onSecondary = IndigoOnSecondary,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = IndigoOnContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberOnContainer,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceHigh,
    surfaceContainerHigh = SlateSurfaceHighest,
    outline = SlateBorder,
    outlineVariant = Color(0xFF1E2F49),
    error = ManipulatedCrimson,
    onError = Color(0xFF420816),
    errorContainer = ManipulatedCrimsonContainer,
    onErrorContainer = Color(0xFFFFD9DF),
)

private val VeriLensLightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = CobaltSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = CobaltContainerLight,
    onSecondaryContainer = CobaltOnContainerLight,
    tertiary = AmberTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = AmberOnContainerLight,
    background = PaperBgLight,
    onBackground = TextPrimaryLight,
    surface = CardSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = CardSurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = CardSurfaceLight,
    surfaceContainer = CardSurfaceVariantLight,
    surfaceContainerHigh = Color(0xFFDCE7F4),
    outline = OutlineLight,
    outlineVariant = Color(0xFFDDE6F2),
    error = Color(0xFFBE123C),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF4C0519),
)

val VeriLensShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VeriLensTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) VeriLensDarkColorScheme else VeriLensLightColorScheme
    val forensicColors = if (darkTheme) DarkForensicColors else LightForensicColors

    CompositionLocalProvider(LocalForensicColors provides forensicColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VeriLensTypography,
            shapes = VeriLensShapes,
            content = content,
        )
    }
}
