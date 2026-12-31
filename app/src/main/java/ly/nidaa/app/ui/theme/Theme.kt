package ly.nidaa.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ly.nidaa.app.data.model.ThemeModeOption

/**
 * High-Contrast WCAG AAA 2027 Color Palette for Nidaa (نداء).
 * Dark Mode (زمرد الليل والعنبر):
 *   Background #061311 | Surface/Card #0E2420 (10% white border) | Accent #F2C96B
 *   Primary Text #F8FAF9 | Secondary Text #A7BDB7 | First Adhan (Fajr 1) #7FD1C8
 * Light Mode (الحجر الجيري والزمرد):
 *   Background #F7F6F2 | Surface/Card #FFFFFF (border #E2E5E2)
 *   Primary Text #0B201C | Accent #A67617
 */
object NidaaColors {
    // Dark Mode — Night Emerald & Amber
    val EmeraldDeep = Color(0xFF061311)
    val EmeraldSurface = Color(0xFF0E2420)
    val EmeraldCard = Color(0xFF0E2420)
    val EmeraldElevated = Color(0xFF15342E)
    val DarkBorder = Color(0x1AFFFFFF) // #FFFFFF at 10% opacity
    val DarkTextPrimary = Color(0xFFF8FAF9)
    val DarkTextSecondary = Color(0xFFA7BDB7)

    // Accents
    val Gold = Color(0xFFF2C96B)
    val GoldBright = Color(0xFFFFDF8E)
    val GoldDim = Color(0xFFB3914F)
    val FajrFirstTurquoise = Color(0xFF7FD1C8)
    val FajrFirstTurquoiseLight = Color(0xFF0D7D72)

    // Light Mode — Limestone & Emerald
    val LightBackground = Color(0xFFF7F6F2)
    val LightSurface = Color(0xFFFFFFFF)
    val LightBorder = Color(0xFFE2E5E2)
    val LightSurfaceVariant = Color(0xFFECEEEB)
    val LightText = Color(0xFF0B201C)
    val LightMuted = Color(0xFF435B55)
    val LightGoldAccent = Color(0xFFA67617)

    // Semantic Status
    val AlertGreen = Color(0xFF5AD2A4)
    val AlertAmber = Color(0xFFF2C96B)
    val AlertRed = Color(0xFFEF7B7B)
}

private val NidaaDarkScheme = darkColorScheme(
    primary = NidaaColors.Gold,
    onPrimary = NidaaColors.EmeraldDeep,
    primaryContainer = Color(0xFF283A26),
    onPrimaryContainer = NidaaColors.GoldBright,
    secondary = NidaaColors.FajrFirstTurquoise,
    onSecondary = NidaaColors.EmeraldDeep,
    secondaryContainer = NidaaColors.EmeraldElevated,
    onSecondaryContainer = NidaaColors.DarkTextPrimary,
    tertiary = NidaaColors.GoldBright,
    background = NidaaColors.EmeraldDeep,
    onBackground = NidaaColors.DarkTextPrimary,
    surface = NidaaColors.EmeraldSurface,
    onSurface = NidaaColors.DarkTextPrimary,
    surfaceVariant = NidaaColors.EmeraldElevated,
    onSurfaceVariant = NidaaColors.DarkTextSecondary,
    outline = Color(0x4DF2C96B),
    outlineVariant = NidaaColors.DarkBorder
)

private val NidaaLightScheme = lightColorScheme(
    primary = NidaaColors.LightGoldAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF5E6C4),
    onPrimaryContainer = Color(0xFF3E2900),
    secondary = NidaaColors.FajrFirstTurquoiseLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5EBE6),
    onSecondaryContainer = Color(0xFF062C25),
    background = NidaaColors.LightBackground,
    onBackground = NidaaColors.LightText,
    surface = NidaaColors.LightSurface,
    onSurface = NidaaColors.LightText,
    surfaceVariant = NidaaColors.LightSurfaceVariant,
    onSurfaceVariant = NidaaColors.LightMuted,
    outline = Color(0x4DA67617),
    outlineVariant = NidaaColors.LightBorder
)

/**
 * Clean offline system typography (no Google Downloadable Fonts) with Tabular Figures ("tnum")
 * enabled on numerical/display styles so countdown timers never jitter.
 */
private val NidaaTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium
    )
)

private val NidaaShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NidaaTheme(
    themeMode: ThemeModeOption = ThemeModeOption.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeModeOption.DARK -> true
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> NidaaDarkScheme
        else -> NidaaLightScheme
    }

    // Force authentic Arabic RTL layout across the entire app
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NidaaTypography,
            shapes = NidaaShapes,
            content = content
        )
    }
}
