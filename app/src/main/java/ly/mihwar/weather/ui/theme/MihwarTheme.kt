package ly.mihwar.weather.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ly.mihwar.weather.data.model.WeatherMood

/**
 * Exact High-Contrast Color Tokens (WCAG AA/AAA floor >= 4.5:1).
 * Never uses dim low-contrast grey labels.
 */
object MihwarColors {
    // Base & High-Contrast Surfaces
    val BaseBackground = Color(0xFF070D14)
    val CardSurface = Color(0xCC0B141E)          // 80% opaque dark slate-emerald (Android 12+)
    val CardSurfaceLegacy = Color(0xD90B141E)    // 85% crisp opaque fallback (Android 8-11)
    val CardBorder = Color(0x29FFFFFF)           // 16% crisp translucent white border
    val ExpandedCardSurface = Color(0xE60C342F)  // Expanded / Active Bento surface

    // High-Contrast Text Hierarchy
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFDBE5F0)        // High-legibility silver-ice
    val TextMuted = Color(0xFFB0C2D4)            // Minimum WCAG-safe helper floor

    // Brand Accents
    val ShahatGold = Color(0xFFF5B971)
    val SeafoamMint = Color(0xFF7FD6C2)
    val EmeraldDark = Color(0xFF0C3B36)
    val EmeraldTeal = Color(0xFF165A52)

    // Contextual Alert Ribbons
    val AlertDanger = Color(0xFFFCA5A5)
    val AlertWarning = Color(0xFFF6C276)
    val AlertIce = Color(0xFF7DD3FC)

    val supportsNativeBlur: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val adaptiveCardSurface: Color
        get() = if (supportsNativeBlur) CardSurface else CardSurfaceLegacy
}

@Immutable
data class MoodPalette(
    val auroraTop: Color,
    val auroraMid: Color,
    val accent: Color,
    val onAccent: Color = Color(0xFF070D14),
    val hasSnowParticles: Boolean = false
)

fun WeatherMood.toPalette(): MoodPalette = when (this) {
    WeatherMood.SNOW_FROST -> MoodPalette(
        auroraTop = Color(0xFF0F2F47),
        auroraMid = Color(0xFF13404A),
        accent = Color(0xFF7DD3FC),
        hasSnowParticles = true
    )
    WeatherMood.RAIN_STORM -> MoodPalette(
        auroraTop = Color(0xFF0F294A),
        auroraMid = Color(0xFF134E4A),
        accent = Color(0xFF56CCF2)
    )
    WeatherMood.FOG_MIST -> MoodPalette(
        auroraTop = Color(0xFF0C3B36),
        auroraMid = Color(0xFF1D2B64),
        accent = Color(0xFF38E2C7)
    )
    WeatherMood.DUST_GHIBLI -> MoodPalette(
        auroraTop = Color(0xFF5C3317),
        auroraMid = Color(0xFF2B211A),
        accent = Color(0xFFF6C276)
    )
    WeatherMood.CLEAR_SUNNY -> MoodPalette(
        auroraTop = Color(0xFF0C3B36),
        auroraMid = Color(0xFF1E3A5F),
        accent = Color(0xFFF6C276)
    )
}

val LocalMoodPalette = staticCompositionLocalOf { WeatherMood.FOG_MIST.toPalette() }

private val MihwarShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun MihwarTheme(
    mood: WeatherMood = WeatherMood.FOG_MIST,
    content: @Composable () -> Unit
) {
    val palette = mood.toPalette()
    val scheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        secondary = MihwarColors.SeafoamMint,
        onSecondary = MihwarColors.BaseBackground,
        tertiary = MihwarColors.ShahatGold,
        background = MihwarColors.BaseBackground,
        onBackground = MihwarColors.TextPrimary,
        surface = MihwarColors.adaptiveCardSurface,
        onSurface = MihwarColors.TextPrimary,
        surfaceVariant = MihwarColors.ExpandedCardSurface,
        onSurfaceVariant = MihwarColors.TextSecondary,
        outline = MihwarColors.CardBorder
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalMoodPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MihwarTypography,
            shapes = MihwarShapes,
            content = content
        )
    }
}
