package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
import com.example.data.preferences.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = DeepPurpleBright,
    onPrimary = Color(0xFF140829),
    primaryContainer = DeepPurpleContainerDark,
    onPrimaryContainer = LavenderSoft,
    secondary = LavenderSecondary,
    onSecondary = Color(0xFF1C1036),
    secondaryContainer = LavenderContainerDark,
    onSecondaryContainer = LavenderSoft,
    tertiary = StatusVerified,
    onTertiary = Color(0xFF042619),
    background = CharcoalBackground,
    onBackground = TextOnDark,
    surface = CharcoalSurface,
    onSurface = TextOnDark,
    surfaceVariant = DarkPurpleCard,
    onSurfaceVariant = TextSecondaryOnDark,
    surfaceContainerLowest = CharcoalBackground,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = DarkPurpleCard,
    surfaceContainerHigh = DarkPurpleCardHigh,
    surfaceContainerHighest = Color(0xFF2E244B),
    outline = DarkPurpleOutline,
    outlineVariant = DarkPurpleOutlineSubtle,
    error = StatusAlert,
    onError = Color(0xFF330610),
    errorContainer = Color(0xFF441322),
    onErrorContainer = Color(0xFFFFD9DF)
)

private val LightColorScheme = lightColorScheme(
    primary = LightPurplePrimary,
    onPrimary = Color.White,
    primaryContainer = LightPurpleContainer,
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = LightLavenderSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3EEFF),
    onSecondaryContainer = Color(0xFF3B1A7A),
    tertiary = StatusVerifiedLight,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = TextOnLight,
    surface = LightSurface,
    onSurface = TextOnLight,
    surfaceVariant = LightCardHigh,
    onSurfaceVariant = TextSecondaryOnLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF8FE),
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCardHigh,
    surfaceContainerHighest = Color(0xFFE3D9FA),
    outline = LightOutline,
    outlineVariant = Color(0xFFE6DDF7),
    error = StatusAlertLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E8),
    onErrorContainer = Color(0xFF5F0A1D)
)

val SaveYourselfShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Immutable
data class SemanticColors(
    val verified: Color,
    val warning: Color,
    val alert: Color,
    val info: Color,
    val isDark: Boolean
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        verified = StatusVerified,
        warning = StatusWarning,
        alert = StatusAlert,
        info = StatusInfo,
        isDark = true
    )
}

@Composable
fun SaveYourselfTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val semantics = if (useDarkTheme) {
        SemanticColors(
            verified = StatusVerified,
            warning = StatusWarning,
            alert = StatusAlert,
            info = StatusInfo,
            isDark = true
        )
    } else {
        SemanticColors(
            verified = StatusVerifiedLight,
            warning = StatusWarningLight,
            alert = StatusAlertLight,
            info = StatusInfoLight,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semantics) {
        MaterialTheme(
            colorScheme = colors,
            typography = SaveYourselfTypography,
            shapes = SaveYourselfShapes,
            content = content
        )
    }
}
