package app.chef.cook

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/** Text on anything bright: the yolk button and the coloured tables under the dishes. */
val Ink = Color(0xFF2B1034)
private val Aubergine = Color(0xFF431A54)
private val Yolk = Color(0xFFFFC938)

// Aubergine is the kitchen, yolk is the next thing to tap (secondary), flame is only for a timer that needs an answer (error).
private val Light = lightColorScheme(
    primary = Aubergine, onPrimary = Color.White,
    primaryContainer = Color(0xFFE6D6EE), onPrimaryContainer = Ink,
    secondary = Yolk, onSecondary = Ink,
    secondaryContainer = Color(0xFFE8DAEE), onSecondaryContainer = Ink,
    tertiary = Aubergine, onTertiary = Color.White,
    background = Color.White, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceContainer = Color(0xFFF6F0F8), surfaceContainerHigh = Color(0xFFF6F0F8), surfaceContainerHighest = Color(0xFFEDE2F1),
    onSurfaceVariant = Color(0xFF6A5672), outline = Color(0xFF8D7896), outlineVariant = Color(0xFFE0D2E6),
    error = Color(0xFFC2331A), onError = Color.White,
)
private val Dark = darkColorScheme(
    primary = Yolk, onPrimary = Ink,
    primaryContainer = Color(0xFF5A3569), onPrimaryContainer = Color(0xFFF6EDF9),
    secondary = Yolk, onSecondary = Ink,
    secondaryContainer = Color(0xFF432850), onSecondaryContainer = Color(0xFFF6EDF9),
    tertiary = Color(0xFF50246A), onTertiary = Color.White,
    background = Color(0xFF180C1E), onBackground = Color(0xFFF6EDF9),
    surface = Color(0xFF180C1E), onSurface = Color(0xFFF6EDF9),
    surfaceContainer = Color(0xFF2A1833), surfaceContainerHigh = Color(0xFF2A1833), surfaceContainerHighest = Color(0xFF432850),
    onSurfaceVariant = Color(0xFFC3AECB), outline = Color(0xFF8D7896), outlineVariant = Color(0xFF452F50),
    error = Color(0xFFD13C20), onError = Color.White,
)

@OptIn(ExperimentalTextApi::class)
private fun family(file: Int, vararg weights: Int) = FontFamily(
    weights.map { Font(file, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) },
)

private val Gabarito = family(R.font.gabarito, 600, 700, 800)
private val Figtree = family(R.font.figtree, 400, 500, 600, 700)

private fun loud(size: Int, line: Int, weight: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = Gabarito, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight(weight),
    letterSpacing = spacing.sp, fontFeatureSettings = "tnum",
)
private fun plain(size: Int, line: Int, weight: Int) = TextStyle(
    fontFamily = Figtree, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight(weight),
    letterSpacing = 0.sp, fontFeatureSettings = "tnum",
)

// Sized to be read from across the counter.
private val Type = Typography(
    displayLarge = loud(76, 80, 700, -1.5), displayMedium = loud(40, 43, 800, -0.7), displaySmall = loud(36, 40, 700, -0.5),
    headlineLarge = loud(36, 39, 800, -0.6), headlineMedium = loud(28, 34, 600, -0.2), headlineSmall = loud(24, 28, 700),
    titleLarge = loud(21, 25, 700), titleMedium = plain(17, 23, 600), titleSmall = plain(15, 20, 600),
    bodyLarge = plain(18, 26, 400), bodyMedium = plain(16, 23, 400), bodySmall = plain(14, 19, 500),
    labelLarge = plain(17, 22, 700), labelMedium = plain(14, 17, 600), labelSmall = plain(13, 16, 600),
)

@Composable
fun ChefTheme(content: @Composable () -> Unit) =
    MaterialTheme(if (isSystemInDarkTheme()) Dark else Light, typography = Type, content = content)

/** Keeps the clock and battery readable on whatever is behind them. */
@Composable
fun StatusBarIcons(dark: Boolean = !isSystemInDarkTheme()) {
    val window = LocalActivity.current?.window ?: return
    SideEffect { WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = dark }
}
