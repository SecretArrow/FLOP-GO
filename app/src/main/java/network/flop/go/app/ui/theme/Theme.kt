package network.flop.go.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// ---- Brand palette -------------------------------------------------------
val LimeNeon = Color(0xFFC6FF00)
val CyanNeon = Color(0xFF00E5FF)
val VioletNeon = Color(0xFF7C4DFF)
val PinkNeon = Color(0xFFFF2E88)
val SuccessNeon = Color(0xFF00E676)
val WarningNeon = Color(0xFFFFB300)
val ErrorNeon = Color(0xFFFF5252)

val BgDark = Color(0xFF0A0E14)
val SurfaceDark = Color(0xFF141A24)
val Surface2Dark = Color(0xFF1C2530)
val OutlineDark = Color(0xFF2A3542)
val TextPrimaryDark = Color(0xFFEAF2F6)
val TextSecondaryDark = Color(0xFF8FA3B0)

val BgLight = Color(0xFFF7FAF9)
val SurfaceLight = Color(0xFFFFFFFF)
val Surface2Light = Color(0xFFE9F2EC)
val OutlineLight = Color(0xFFC9D8CF)
val TextPrimaryLight = Color(0xFF101820)
val TextSecondaryLight = Color(0xFF4F5F6A)
val LimeDark = Color(0xFF7CB800)

private val DarkColors = darkColorScheme(
    primary = LimeNeon,
    onPrimary = Color(0xFF0A0E14),
    primaryContainer = Color(0xFF324000),
    onPrimaryContainer = LimeNeon,
    secondary = CyanNeon,
    onSecondary = Color(0xFF00242B),
    secondaryContainer = Color(0xFF003441),
    onSecondaryContainer = CyanNeon,
    tertiary = VioletNeon,
    onTertiary = Color(0xFF160B40),
    tertiaryContainer = Color(0xFF2A1B6B),
    onTertiaryContainer = Color(0xFFB39DFF),
    background = BgDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = Surface2Dark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = ErrorNeon,
    onError = Color(0xFF220505),
    errorContainer = Color(0xFF4A1512),
    onErrorContainer = Color(0xFFFFB4AB),
    inverseSurface = Color(0xFFE5EBF0),
    inverseOnSurface = Color(0xFF141A24),
    scrim = Color(0xFF000000)
)

private val LightColors = lightColorScheme(
    primary = LimeDark,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4F5B0),
    onPrimaryContainer = Color(0xFF2E4400),
    secondary = Color(0xFF0089A8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB7ECF7),
    onSecondaryContainer = Color(0xFF00313D),
    tertiary = Color(0xFF5E3EE0),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE6DEFF),
    onTertiaryContainer = Color(0xFF1E1046),
    background = BgLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = Surface2Light,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = Color(0xFF101820),
    inverseOnSurface = Color(0xFFF1F6F3),
    scrim = Color(0xFF000000)
)

/** Semantic color extras exposed via [FlopExtraColors]. */
data class FlopExtraColors(
    val pink: Color,
    val success: Color,
    val warning: Color,
    val cyan: Color,
    val violet: Color,
    val onNeon: Color,
    val textSecondary: Color,
    val cardBorder: Color
)

private val DarkExtra = FlopExtraColors(
    pink = PinkNeon,
    success = SuccessNeon,
    warning = WarningNeon,
    cyan = CyanNeon,
    violet = VioletNeon,
    onNeon = Color(0xFF0A0E14),
    textSecondary = TextSecondaryDark,
    cardBorder = Color(0xFF243040)
)

private val LightExtra = FlopExtraColors(
    pink = Color(0xFFC2185B),
    success = Color(0xFF1B8A4E),
    warning = Color(0xFF9A6B00),
    cyan = Color(0xFF0089A8),
    violet = Color(0xFF5E3EE0),
    onNeon = Color(0xFFFFFFFF),
    textSecondary = TextSecondaryLight,
    cardBorder = OutlineLight
)

private val FlopShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Composition local for the extended semantic colors. */
private val LocalFlopExtraColors = compositionLocalOf { DarkExtra }

object FlopTheme {
    val extra: FlopExtraColors
        @Composable get() = LocalFlopExtraColors.current
}

@Composable
fun FLOPGoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val extras = if (darkTheme) DarkExtra else LightExtra
    CompositionLocalProvider(LocalFlopExtraColors provides extras) {
        MaterialTheme(
            colorScheme = colors,
            typography = Typography(),
            shapes = FlopShapes,
            content = content
        )
    }
}
