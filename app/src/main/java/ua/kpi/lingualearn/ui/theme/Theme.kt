package ua.kpi.lingualearn.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Розділ 3: стилізація. Власна схема Material 3: фіолетовий основний колір,
 * м'ятний і кораловий акценти, заокруглені форми та градієнти для головних карток.
 */

val Violet = Color(0xFF5B4CDB)
val VioletDeep = Color(0xFF3D2FB5)
val Indigo = Violet
val Teal = Color(0xFF12B886)
val Mint = Teal
val Coral = Color(0xFFFF7A59)
val Amber = Color(0xFFFFB020)
val Sky = Color(0xFF3B9EFF)
val Pink = Color(0xFFE64980)
val Success = Color(0xFF1E9E5A)
val SuccessContainer = Color(0xFFD3F5E1)
val Error = Color(0xFFD63A3A)
val ErrorContainer = Color(0xFFFFDEDB)

/** Градієнти для карток-«героїв» і плиток. */
object Gradients {
    val hero = Brush.linearGradient(listOf(Color(0xFF6A5AE0), Color(0xFF8E6CF0), Color(0xFFB07BF5)))
    val lesson = Brush.linearGradient(listOf(Color(0xFF12B886), Color(0xFF38D9A9)))
    val sunset = Brush.linearGradient(listOf(Color(0xFFFF7A59), Color(0xFFFFB020)))
    val ocean = Brush.linearGradient(listOf(Color(0xFF3B9EFF), Color(0xFF5B4CDB)))
    val berry = Brush.linearGradient(listOf(Color(0xFFE64980), Color(0xFF9C36B5)))
}

/** Набір кольорів для карток уроків і тем, щоб список не був одноманітним. */
val CardAccents = listOf(Violet, Teal, Coral, Sky, Pink, Amber)

private val LightColors = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E3FF),
    onPrimaryContainer = Color(0xFF1C1269),
    secondary = Teal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDF5E6),
    onSecondaryContainer = Color(0xFF00382A),
    tertiary = Coral,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE2D9),
    onTertiaryContainer = Color(0xFF4A1405),
    background = Color(0xFFF6F5FB),
    onBackground = Color(0xFF1B1A24),
    surface = Color(0xFFF6F5FB),
    onSurface = Color(0xFF1B1A24),
    surfaceVariant = Color(0xFFECEAF5),
    onSurfaceVariant = Color(0xFF5E5B70),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = Color(0xFFB9B5CC),
    outlineVariant = Color(0xFFE3E0EE),
    error = Error,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBDB2FF),
    onPrimary = Color(0xFF24127E),
    primaryContainer = VioletDeep,
    onPrimaryContainer = Color(0xFFE7E3FF),
    secondary = Color(0xFF63E6BE),
    onSecondary = Color(0xFF00382A),
    secondaryContainer = Color(0xFF0B5C45),
    tertiary = Color(0xFFFFA98F),
    tertiaryContainer = Color(0xFF7A2A14),
    background = Color(0xFF13121A),
    surface = Color(0xFF13121A),
    surfaceVariant = Color(0xFF2A2836),
    surfaceContainerLow = Color(0xFF1C1B25),
    surfaceContainer = Color(0xFF201F2A),
    surfaceContainerHigh = Color(0xFF24232F),
    surfaceContainerHighest = Color(0xFF2A2936),
    error = Color(0xFFFF8A80),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun LinguaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
